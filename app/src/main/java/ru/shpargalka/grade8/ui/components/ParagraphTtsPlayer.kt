package ru.shpargalka.grade8.ui.components

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.shpargalka.grade8.data.model.Paragraph
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily
import java.util.Locale

enum class TtsPlaybackState {
    IDLE,
    PLAYING,
    PAUSED
}

@Stable
class ParagraphTtsController(
    private val context: Context,
    private val mainScope: CoroutineScope
) {
    var playbackState by mutableStateOf(TtsPlaybackState.IDLE)
        private set
    var currentChunkIndex by mutableIntStateOf(0)
        private set
    var totalChunks by mutableIntStateOf(0)
        private set

    private var tts: TextToSpeech? = null
    private var isEngineReady = false
    private var isLanguageSupported = false
    private var pendingAutoStart = false
    private var chunks: List<String> = emptyList()
    private var sessionToken = 0

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                mainScope.launch {
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts ?: return@launch
                        val res = engine.setLanguage(Locale("ru", "RU"))
                        isLanguageSupported = res != TextToSpeech.LANG_MISSING_DATA &&
                            res != TextToSpeech.LANG_NOT_SUPPORTED
                        engine.setSpeechRate(1.02f)
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) = Unit

                            override fun onDone(utteranceId: String?) {
                                val parts = utteranceId?.split(":") ?: return
                                if (parts.size != 2) return
                                val token = parts[0].toIntOrNull() ?: return
                                val idx = parts[1].toIntOrNull() ?: return
                                mainScope.launch {
                                    if (token != sessionToken || playbackState != TtsPlaybackState.PLAYING) return@launch
                                    val next = idx + 1
                                    if (next < chunks.size) {
                                        currentChunkIndex = next
                                        speakChunk(next)
                                    } else {
                                        playbackState = TtsPlaybackState.IDLE
                                        currentChunkIndex = 0
                                    }
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                handleError(utteranceId)
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                handleError(utteranceId)
                            }
                        })
                        isEngineReady = true
                        if (pendingAutoStart) {
                            pendingAutoStart = false
                            startOrResume()
                        }
                    } else {
                        isEngineReady = false
                    }
                }
            }
        } catch (_: Throwable) {
            isEngineReady = false
        }
    }

    private fun handleError(utteranceId: String?) {
        val token = utteranceId?.substringBefore(":")?.toIntOrNull()
        mainScope.launch {
            if (token == sessionToken) {
                playbackState = TtsPlaybackState.IDLE
                currentChunkIndex = 0
            }
        }
    }

    fun bindParagraph(paragraph: Paragraph?) {
        stop()
        chunks = if (paragraph != null) buildSpeechChunks(paragraph) else emptyList()
        totalChunks = chunks.size
    }

    fun toggleListenOrPause() {
        when (playbackState) {
            TtsPlaybackState.IDLE -> startOrResume()
            TtsPlaybackState.PLAYING -> pause()
            TtsPlaybackState.PAUSED -> startOrResume()
        }
    }

    fun startOrResume() {
        if (chunks.isEmpty()) return
        if (!isEngineReady) {
            pendingAutoStart = true
            Toast.makeText(context, "Запуск синтеза речи…", Toast.LENGTH_SHORT).show()
            return
        }
        if (!isLanguageSupported) {
            Toast.makeText(context, "Установи русский голос в настройках синтеза речи Android", Toast.LENGTH_LONG).show()
            return
        }
        if (currentChunkIndex !in chunks.indices) {
            currentChunkIndex = 0
        }
        playbackState = TtsPlaybackState.PLAYING
        speakChunk(currentChunkIndex)
    }

    fun pause() {
        if (playbackState != TtsPlaybackState.PLAYING) return
        sessionToken++
        pendingAutoStart = false
        runCatching { tts?.stop() }
        playbackState = TtsPlaybackState.PAUSED
    }

    fun stop() {
        sessionToken++
        pendingAutoStart = false
        runCatching { tts?.stop() }
        playbackState = TtsPlaybackState.IDLE
        currentChunkIndex = 0
    }

    fun shutdown() {
        sessionToken++
        pendingAutoStart = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    private fun speakChunk(index: Int) {
        val engine = tts ?: return
        val text = chunks.getOrNull(index) ?: return
        sessionToken++
        val utteranceId = "$sessionToken:$index"
        val res = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        if (res == TextToSpeech.ERROR) {
            playbackState = TtsPlaybackState.IDLE
            Toast.makeText(context, "Не удалось озвучить параграф", Toast.LENGTH_SHORT).show()
        }
    }

    private fun buildSpeechChunks(p: Paragraph): List<String> = buildList {
        add(cleanForSpeech("Параграф ${p.paragraphNumber}. ${p.title}."))
        if (p.summary.isNotEmpty()) {
            add("Суть параграфа.")
            p.summary.forEach { add(cleanForSpeech(it)) }
        }
        if (p.definitions.isNotEmpty()) {
            add("Определения.")
            p.definitions.forEach { def ->
                add(cleanForSpeech("${def.term}. ${def.description}"))
            }
        }
    }

    private fun cleanForSpeech(raw: String): String = raw
        .replace("§", "параграф ")
        .replace("Δt", "дельта тэ")
        .replace("°С", " градусов Цельсия")
        .replace("°C", " градусов Цельсия")
        .replace("→", " переходит в ")
        .replace("⇒", ", отсюда ")
        .replace("≈", " приблизительно равно ")
        .replace("·", " умножить на ")
        .replace("—", ", ")
        .replace("–", " ")
        .trim()
}

@Composable
fun rememberParagraphTtsController(paragraph: Paragraph?): ParagraphTtsController {
    val context = LocalContext.current
    val controller = remember {
        ParagraphTtsController(context, CoroutineScope(Dispatchers.Main.immediate))
    }

    DisposableEffect(paragraph?.id) {
        controller.bindParagraph(paragraph)
        onDispose {
            controller.stop()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.shutdown()
        }
    }

    return controller
}

@Composable
fun ListenGlassButton(
    state: TtsPlaybackState,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isActive = state != TtsPlaybackState.IDLE

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(50),
        color = if (isActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier
                .border(
                    width = 0.6.dp,
                    color = if (isActive) Color.Transparent else Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = when (state) {
                    TtsPlaybackState.PLAYING -> Icons.Rounded.Pause
                    TtsPlaybackState.PAUSED -> Icons.Rounded.PlayArrow
                    TtsPlaybackState.IDLE -> Icons.Rounded.Headphones
                },
                contentDescription = "Слушать параграф",
                tint = if (isActive) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.90f),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = when (state) {
                    TtsPlaybackState.PLAYING -> "Пауза"
                    TtsPlaybackState.PAUSED -> "Продолжить"
                    TtsPlaybackState.IDLE -> "Слушать"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = if (isActive) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.90f)
            )
        }
    }
}

@Composable
fun TtsMiniPlayerBar(
    controller: ParagraphTtsController,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    AnimatedVisibility(
        visible = controller.playbackState != TtsPlaybackState.IDLE,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.07f))
                .border(0.7.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = if (controller.playbackState == TtsPlaybackState.PLAYING) {
                    "Читаю вслух • ${controller.currentChunkIndex + 1}/${controller.totalChunks}"
                } else {
                    "На паузе • ${controller.currentChunkIndex + 1}/${controller.totalChunks}"
                },
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp
                ),
                color = Color.White,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        controller.toggleListenOrPause()
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = if (controller.playbackState == TtsPlaybackState.PLAYING) {
                        Icons.Rounded.Pause
                    } else {
                        Icons.Rounded.PlayArrow
                    },
                    contentDescription = if (controller.playbackState == TtsPlaybackState.PLAYING) "Пауза" else "Продолжить",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    controller.stop()
                },
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "Остановить озвучку",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
