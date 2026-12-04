package ru.shpargalka.grade8.data.updater

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.shpargalka.grade8.data.model.AppUpdateInfo
import ru.shpargalka.grade8.data.model.AppUpdateParser
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

sealed interface AppUpdateUiState {
    data object Hidden : AppUpdateUiState
    data class Available(val info: AppUpdateInfo) : AppUpdateUiState
    data class Downloading(
        val info: AppUpdateInfo,
        val progressPercent: Int?,
        val downloadedMb: Float,
        val totalMb: Float
    ) : AppUpdateUiState
    data class Error(
        val info: AppUpdateInfo,
        val message: String
    ) : AppUpdateUiState
}

object AppUpdateManager {

    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/nemo12232/YouStudy/releases/latest"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val checkedOnce = AtomicBoolean(false)
    private val downloadMutex = Mutex()

    @Volatile
    private var cancelRequested = false

    private val _state = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Hidden)
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    fun checkForUpdatesOnLaunch(context: Context, currentVersion: String) {
        if (!checkedOnce.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                cleanupUpdatesCache(appContext)
                val body = fetchReleaseJson()
                val updateInfo = AppUpdateParser.parseReleaseJson(body, currentVersion)
                if (updateInfo != null && _state.value is AppUpdateUiState.Hidden) {
                    _state.value = AppUpdateUiState.Available(updateInfo)
                }
            }
        }
    }

    fun dismissUpdate() {
        val current = _state.value
        if (current is AppUpdateUiState.Downloading) {
            cancelRequested = true
        }
        _state.value = AppUpdateUiState.Hidden
    }

    fun startDownloadAndInstall(context: Context, info: AppUpdateInfo) {
        if (downloadMutex.isLocked) return
        val appContext = context.applicationContext
        scope.launch {
            downloadMutex.withLock {
                cancelRequested = false
                withContext(Dispatchers.IO) {
                    val updatesDir = File(appContext.cacheDir, "updates").apply {
                        if (!exists()) mkdirs()
                    }
                    val safeVer = info.cleanVersion.replace(Regex("""[^\w.\-]"""), "_")
                    val targetApk = File(updatesDir, "YouStudy-$safeVer.apk")
                    val tempApk = File(updatesDir, "YouStudy-$safeVer.apk.tmp")
                    var connection: HttpURLConnection? = null

                    try {
                        _state.value = AppUpdateUiState.Downloading(
                            info = info,
                            progressPercent = 0,
                            downloadedMb = 0f,
                            totalMb = (info.apkSizeBytes / (1024f * 1024f)).coerceAtLeast(0f)
                        )

                        connection = openConnectionFollowingRedirects(info.apkDownloadUrl)
                        val code = connection.responseCode
                        if (code !in 200..299) {
                            throw IllegalStateException("Сервер вернул код HTTP $code")
                        }

                        val totalBytes = connection.contentLengthLong.takeIf { it > 0L }
                            ?: info.apkSizeBytes.takeIf { it > 0L }
                            ?: -1L
                        val totalMb = if (totalBytes > 0L) totalBytes / (1024f * 1024f) else 0f

                        var downloaded = 0L
                        var lastEmit = 0L
                        val buffer = ByteArray(32 * 1024)

                        connection.inputStream.use { input ->
                            FileOutputStream(tempApk).use { output ->
                                while (true) {
                                    if (cancelRequested) {
                                        throw CancellationException("Обновление отменено")
                                    }
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    output.write(buffer, 0, read)
                                    downloaded += read

                                    val now = System.currentTimeMillis()
                                    if (now - lastEmit >= 120L) {
                                        lastEmit = now
                                        val percent = if (totalBytes > 0L) {
                                            ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                        } else null
                                        _state.value = AppUpdateUiState.Downloading(
                                            info = info,
                                            progressPercent = percent,
                                            downloadedMb = downloaded / (1024f * 1024f),
                                            totalMb = totalMb
                                        )
                                    }
                                }
                                output.flush()
                            }
                        }

                        if (tempApk.length() < 100_000L) {
                            throw IllegalStateException("Скачанный файл обновления повреждён")
                        }

                        if (targetApk.exists()) targetApk.delete()
                        check(tempApk.renameTo(targetApk)) {
                            "Не удалось сохранить APK обновления"
                        }

                        _state.value = AppUpdateUiState.Downloading(
                            info = info,
                            progressPercent = 100,
                            downloadedMb = targetApk.length() / (1024f * 1024f),
                            totalMb = targetApk.length() / (1024f * 1024f)
                        )

                        withContext(Dispatchers.Main) {
                            launchApkInstaller(appContext, targetApk)
                            _state.value = AppUpdateUiState.Available(info)
                        }
                    } catch (_: CancellationException) {
                        tempApk.delete()
                        _state.value = AppUpdateUiState.Hidden
                    } catch (t: Throwable) {
                        tempApk.delete()
                        _state.value = AppUpdateUiState.Error(
                            info = info,
                            message = t.message ?: "Не удалось скачать обновление"
                        )
                    } finally {
                        connection?.disconnect()
                    }
                }
            }
        }
    }

    private fun launchApkInstaller(context: Context, apkFile: File) {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }

    private fun fetchReleaseJson(): String {
        val conn = (URL(LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "YouStudy-Android")
        }
        return try {
            val code = conn.responseCode
            check(code in 200..299) { "HTTP $code" }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openConnectionFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "YouStudy-Android")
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
        throw IllegalStateException("Слишком много перенаправлений при загрузке APK")
    }

    private fun cleanupUpdatesCache(context: Context) {
        val updatesDir = File(context.cacheDir, "updates")
        if (!updatesDir.exists()) return
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        updatesDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".tmp") || file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }
}
