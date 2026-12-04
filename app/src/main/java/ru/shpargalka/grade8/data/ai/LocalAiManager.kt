@file:Suppress("DEPRECATION")

package ru.shpargalka.grade8.data.ai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.ProgressListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.shpargalka.grade8.data.model.Paragraph
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface LocalAiModelState {
    data object NotInstalled : LocalAiModelState

    data class Downloading(
        val progress: Float?,
        val downloadedMb: Int,
        val totalMb: Int,
        val statusText: String
    ) : LocalAiModelState

    data class Installed(
        val fileName: String,
        val sizeMb: Int,
        val filePath: String
    ) : LocalAiModelState

    data class Error(
        val message: String
    ) : LocalAiModelState
}

data class LocalAiPromptContext(
    val title: String,
    val body: String,
    val isTaskMode: Boolean = false
)

object LocalAiManager {

    private const val MODELS_DIR_NAME = "models"
    private const val DEFAULT_MODEL_FILE = "Qwen2.5-0.5B-Instruct_q8.task"
    private const val DEFAULT_MODEL_URL =
        "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/resolve/main/Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task"
    private const val MIN_VALID_MODEL_BYTES = 1_000_000L
    private val ALLOWED_EXTENSIONS = setOf("task", "bin", "tflite", "litertlm")

    private val _modelState = MutableStateFlow<LocalAiModelState>(LocalAiModelState.NotInstalled)
    val modelState: StateFlow<LocalAiModelState> = _modelState.asStateFlow()

    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val transferMutex = Mutex()
    private val inferenceMutex = Mutex()

    @Volatile
    private var cancelDownloadRequested = false

    private var llmInference: LlmInference? = null
    private var loadedModelPath: String? = null

    fun modelsDir(context: Context): File =
        File(context.applicationContext.filesDir, MODELS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun refreshModelState(context: Context) {
        val current = _modelState.value
        if (current is LocalAiModelState.Downloading) return

        val file = findInstalledModelFile(context)
        _modelState.value = if (file != null) {
            LocalAiModelState.Installed(
                fileName = file.name,
                sizeMb = (file.length() / (1024L * 1024L)).toInt().coerceAtLeast(1),
                filePath = file.absolutePath
            )
        } else {
            LocalAiModelState.NotInstalled
        }
    }

    fun findInstalledModelFile(context: Context): File? {
        val dir = modelsDir(context)
        return dir.listFiles()
            ?.filter { file ->
                file.isFile &&
                    !file.name.endsWith(".tmp") &&
                    file.length() >= MIN_VALID_MODEL_BYTES &&
                    file.extension.lowercase() in ALLOWED_EXTENSIONS
            }
            ?.maxByOrNull { it.lastModified() }
    }

    fun cancelDownload() {
        cancelDownloadRequested = true
    }

    fun startDownloadModel(context: Context) {
        managerScope.launch {
            runCatching { downloadDefaultModel(context) }
        }
    }

    fun startImportModel(context: Context, uri: Uri) {
        managerScope.launch {
            runCatching { importModelFromUri(context, uri) }
        }
    }

    suspend fun downloadDefaultModel(context: Context) {
        val appContext = context.applicationContext
        if (transferMutex.isLocked) return

        transferMutex.withLock {
            cancelDownloadRequested = false
            withContext(Dispatchers.IO) {
                val dir = modelsDir(appContext)
                val targetFile = File(dir, DEFAULT_MODEL_FILE)
                val tempFile = File(dir, "$DEFAULT_MODEL_FILE.tmp")
                var connection: HttpURLConnection? = null

                try {
                    _modelState.value = LocalAiModelState.Downloading(
                        progress = null,
                        downloadedMb = 0,
                        totalMb = 521,
                        statusText = "Подключение к серверу моделей..."
                    )

                    connection = openConnectionFollowingRedirects(DEFAULT_MODEL_URL)
                    val code = connection.responseCode
                    if (code !in 200..299) {
                        throw IllegalStateException("Сервер вернул код HTTP $code")
                    }

                    val contentLength = connection.contentLengthLong
                    val expectedTotalMb = if (contentLength > 0) {
                        (contentLength / (1024L * 1024L)).toInt().coerceAtLeast(1)
                    } else {
                        521
                    }

                    var downloaded = 0L
                    var lastEmitTime = 0L
                    val buffer = ByteArray(32 * 1024)

                    connection.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            while (true) {
                                if (cancelDownloadRequested) {
                                    throw CancellationException("Загрузка отменена")
                                }
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastEmitTime >= 180L) {
                                    lastEmitTime = now
                                    val downMb = (downloaded / (1024L * 1024L)).toInt()
                                    val frac = if (contentLength > 0) {
                                        (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                                    } else null
                                    _modelState.value = LocalAiModelState.Downloading(
                                        progress = frac,
                                        downloadedMb = downMb,
                                        totalMb = expectedTotalMb,
                                        statusText = "Загрузка модели ($downMb / $expectedTotalMb МБ)..."
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (tempFile.length() < 10_000_000L) {
                        throw IllegalStateException("Скачанный файл повреждён или слишком мал")
                    }

                    closeEngine()
                    clearOtherModels(dir, keepName = tempFile.name)
                    if (targetFile.exists()) targetFile.delete()
                    check(tempFile.renameTo(targetFile)) {
                        "Не удалось сохранить файл модели в память устройства"
                    }

                    _modelState.value = LocalAiModelState.Installed(
                        fileName = targetFile.name,
                        sizeMb = (targetFile.length() / (1024L * 1024L)).toInt().coerceAtLeast(1),
                        filePath = targetFile.absolutePath
                    )
                } catch (c: CancellationException) {
                    tempFile.delete()
                    refreshModelState(appContext)
                    throw c
                } catch (t: Throwable) {
                    tempFile.delete()
                    _modelState.value = LocalAiModelState.Error(
                        t.message ?: "Ошибка при загрузке модели. Проверь интернет и свободное место."
                    )
                } finally {
                    connection?.disconnect()
                }
            }
        }
    }

    suspend fun importModelFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        if (transferMutex.isLocked) return

        transferMutex.withLock {
            withContext(Dispatchers.IO) {
                val dir = modelsDir(appContext)
                var tempFile: File? = null
                try {
                    val rawName = resolveDisplayName(appContext, uri) ?: "local_model.task"
                    val cleanName = rawName.replace(Regex("""[^\w.\-]"""), "_")
                    val ext = cleanName.substringAfterLast('.', "").lowercase()
                    require(ext in ALLOWED_EXTENSIONS) {
                        "Выбери файл модели с расширением .task или .bin"
                    }

                    tempFile = File(dir, "$cleanName.tmp")
                    val targetFile = File(dir, cleanName)
                    var copied = 0L
                    var lastEmit = 0L
                    val buf = ByteArray(32 * 1024)

                    _modelState.value = LocalAiModelState.Downloading(
                        progress = null,
                        downloadedMb = 0,
                        totalMb = 0,
                        statusText = "Копирование файла модели..."
                    )

                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                                copied += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmit >= 180L) {
                                    lastEmit = now
                                    val downMb = (copied / (1024L * 1024L)).toInt()
                                    _modelState.value = LocalAiModelState.Downloading(
                                        progress = null,
                                        downloadedMb = downMb,
                                        totalMb = downMb,
                                        statusText = "Импорт модели ($downMb МБ)..."
                                    )
                                }
                            }
                            output.flush()
                        }
                    } ?: error("Не удалось открыть выбранный файл")

                    require(tempFile.length() >= MIN_VALID_MODEL_BYTES) {
                        "Выбранный файл слишком мал для локальной ИИ-модели"
                    }

                    closeEngine()
                    clearOtherModels(dir, keepName = tempFile.name)
                    if (targetFile.exists()) targetFile.delete()
                    check(tempFile.renameTo(targetFile)) {
                        "Не удалось сохранить файл модели"
                    }

                    _modelState.value = LocalAiModelState.Installed(
                        fileName = targetFile.name,
                        sizeMb = (targetFile.length() / (1024L * 1024L)).toInt().coerceAtLeast(1),
                        filePath = targetFile.absolutePath
                    )
                } catch (t: Throwable) {
                    tempFile?.delete()
                    _modelState.value = LocalAiModelState.Error(
                        t.message ?: "Не удалось импортировать файл модели"
                    )
                }
            }
        }
    }

    suspend fun deleteModel(context: Context) {
        val appContext = context.applicationContext
        transferMutex.withLock {
            withContext(Dispatchers.IO) {
                inferenceMutex.withLock {
                    closeEngine()
                }
                modelsDir(appContext).listFiles()?.forEach { it.delete() }
                _modelState.value = LocalAiModelState.NotInstalled
            }
        }
    }

    /**
     * Initializes MediaPipe LlmInference lazily on first chat request and streams partial tokens.
     */
    suspend fun generateReply(
        context: Context,
        promptContext: LocalAiPromptContext?,
        userMessage: String,
        onPartialUpdate: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        inferenceMutex.withLock {
            runCatching {
                val modelFile = findInstalledModelFile(context)
                    ?: error("Модель локального ИИ не установлена")

                val engine = getOrCreateEngine(context.applicationContext, modelFile.absolutePath)
                val formattedPrompt = buildChatPrompt(
                    modelName = modelFile.name,
                    promptContext = promptContext,
                    userMessage = userMessage
                )

                val fullText = generateStreaming(engine, formattedPrompt, onPartialUpdate)
                    .trim()
                    .ifEmpty { "Модель не вернула ответ. Попробуй переформулировать вопрос." }
                fullText
            }
        }
    }

    private fun getOrCreateEngine(appContext: Context, modelPath: String): LlmInference {
        val current = llmInference
        if (current != null && loadedModelPath == modelPath) {
            return current
        }
        closeEngine()
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(1024)
            .setMaxTopK(40)
            .build()
        val created = try {
            LlmInference.createFromOptions(appContext, options)
        } catch (t: Throwable) {
            throw IllegalStateException(
                "Не удалось запустить локальную модель (${t.message ?: "несовместимый формат или нехватка ОЗУ"}).",
                t
            )
        }
        llmInference = created
        loadedModelPath = modelPath
        return created
    }

    private suspend fun generateStreaming(
        engine: LlmInference,
        prompt: String,
        onPartialUpdate: (String) -> Unit
    ): String = suspendCancellableCoroutine { cont ->
        val accumulated = StringBuilder()
        val listener = ProgressListener<String> { partialResult, done ->
            if (!partialResult.isNullOrEmpty()) {
                accumulated.append(partialResult)
                onPartialUpdate(accumulated.toString())
            }
            if (done && cont.isActive) {
                cont.resume(accumulated.toString())
            }
        }

        val future = engine.generateResponseAsync(prompt, listener)
        future.addListener(
            {
                if (cont.isActive) {
                    try {
                        val finalRes = future.get()
                        val best = if (finalRes.isNullOrBlank()) accumulated.toString() else finalRes
                        cont.resume(best)
                    } catch (t: Throwable) {
                        cont.resumeWithException(t)
                    }
                }
            },
            Runnable::run
        )

        cont.invokeOnCancellation {
            future.cancel(true)
        }
    }

    fun closeEngine() {
        try {
            llmInference?.close()
        } catch (_: Throwable) {
        }
        llmInference = null
        loadedModelPath = null
    }

    private fun openConnectionFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "YouStudy-Android/2.0")
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val next = conn.getHeaderField("Location")
                    ?: throw IllegalStateException("Пустой адрес перенаправления")
                conn.disconnect()
                currentUrl = URL(URL(currentUrl), next).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Слишком много перенаправлений при скачивании модели")
    }

    private fun clearOtherModels(dir: File, keepName: String) {
        dir.listFiles()?.forEach { file ->
            if (file.name != keepName && file.extension.lowercase() in ALLOWED_EXTENSIONS) {
                file.delete()
            }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    internal fun buildChatPrompt(
        modelName: String,
        promptContext: LocalAiPromptContext?,
        userMessage: String
    ): String {
        val systemInstruction = buildString {
            appendLine("Ты умный школьный помощник YouStudy для 8 класса по физике, химии и истории.")
            appendLine("Отвечай кратко, точно и понятно на русском языке.")
            if (promptContext != null && promptContext.body.isNotBlank()) {
                appendLine("Контекст («${promptContext.title}»):")
                append(promptContext.body.take(1800))
            }
        }.trim()

        val isGemma = modelName.contains("gemma", ignoreCase = true)
        return if (isGemma) {
            "<start_of_turn>user\n$systemInstruction\n\nЗапрос ученика: $userMessage<end_of_turn>\n<start_of_turn>model\n"
        } else {
            "<|im_start|>system\n$systemInstruction<|im_end|>\n<|im_start|>user\n$userMessage<|im_end|>\n<|im_start|>assistant\n"
        }
    }

    fun contextFromParagraph(paragraph: Paragraph): LocalAiPromptContext {
        val body = buildString {
            appendLine("${paragraph.subject}, §${paragraph.paragraphNumber}: ${paragraph.title}")
            if (paragraph.summary.isNotEmpty()) {
                appendLine("Суть: ${paragraph.summary.joinToString(" ")}")
            }
            if (paragraph.definitions.isNotEmpty()) {
                appendLine(
                    "Определения: " + paragraph.definitions.joinToString("; ") {
                        "${it.term} — ${it.description}"
                    }
                )
            }
            if (paragraph.formulas.isNotEmpty()) {
                appendLine(
                    "Формулы: " + paragraph.formulas.joinToString("; ") {
                        "${it.formula} (${it.explanation})"
                    }
                )
            }
            if (paragraph.dates.isNotEmpty()) {
                appendLine(
                    "Даты: " + paragraph.dates.joinToString("; ") {
                        "${it.year} — ${it.event}"
                    }
                )
            }
        }.trim()
        return LocalAiPromptContext(
            title = "§${paragraph.paragraphNumber}. ${paragraph.title}",
            body = body,
            isTaskMode = false
        )
    }

    fun contextFromSolver(conditionText: String, solutionSummary: String?): LocalAiPromptContext {
        val body = buildString {
            appendLine("Условие задачи: ${conditionText.trim()}")
            if (!solutionSummary.isNullOrBlank()) {
                appendLine("Текущий разбор:")
                append(solutionSummary.take(900))
            }
        }.trim()
        return LocalAiPromptContext(
            title = "Задача из Решателя",
            body = body,
            isTaskMode = true
        )
    }
}
