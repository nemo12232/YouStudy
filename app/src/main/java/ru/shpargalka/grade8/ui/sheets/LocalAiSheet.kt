package ru.shpargalka.grade8.ui.sheets

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import ru.shpargalka.grade8.data.ai.LocalAiManager
import ru.shpargalka.grade8.data.ai.LocalAiModelState
import ru.shpargalka.grade8.data.ai.LocalAiPromptContext
import ru.shpargalka.grade8.ui.components.LiquidGlassSheet
import ru.shpargalka.grade8.ui.components.squishClickable
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily

private data class AiChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

@Composable
fun LocalAiSheet(
    visible: Boolean,
    hazeState: HazeState,
    aiContext: LocalAiPromptContext?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val modelState by LocalAiManager.modelState.collectAsState()

    var showManagerOverride by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            LocalAiManager.refreshModelState(context)
            showManagerOverride = aiContext == null
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            LocalAiManager.startImportModel(context, uri)
        }
    }

    val subtitle = when {
        modelState !is LocalAiModelState.Installed -> "Опциональный офлайн-помощник MediaPipe GenAI"
        aiContext != null && !showManagerOverride -> aiContext.title
        else -> "Локальная модель готова к работе без интернета"
    }

    LiquidGlassSheet(
        visible = visible,
        hazeState = hazeState,
        title = "Локальный ИИ",
        subtitle = subtitle,
        maxHeightFraction = 0.88f,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = 350f
                    )
                )
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            when (val state = modelState) {
                is LocalAiModelState.Installed -> {
                    if (showManagerOverride) {
                        InstalledModelManagerCard(
                            state = state,
                            hasChatContext = true,
                            onOpenChat = { showManagerOverride = false },
                            onDeleteModel = {
                                coroutineScope.launch {
                                    LocalAiManager.deleteModel(context)
                                    Toast.makeText(context, "Модель удалена", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    } else {
                        LocalAiMiniChat(
                            aiContext = aiContext,
                            onOpenSettings = { showManagerOverride = true },
                            onStartDownloadOrPick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showManagerOverride = true
                            }
                        )
                    }
                }

                else -> {
                    InstallModelCard(
                        modelState = state,
                        onDownloadClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            LocalAiManager.startDownloadModel(context)
                        },
                        onCancelDownload = {
                            LocalAiManager.cancelDownload()
                        },
                        onPickFileClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            openDocumentLauncher.launch(arrayOf("*/*"))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun InstallModelCard(
    modelState: LocalAiModelState,
    onDownloadClick: () -> Unit,
    onCancelDownload: () -> Unit,
    onPickFileClick: () -> Unit
) {
    val isDownloading = modelState is LocalAiModelState.Downloading

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Модель не установлена",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "APK остаётся лёгким — файл хранится отдельно",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
        }

        Text(
            text = "Локальный ИИ отвечает на вопросы по параграфу и помогает с задачами полностью без интернета. Требуется ~6 ГБ ОЗУ и 750 МБ памяти",
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = Color.White.copy(alpha = 0.88f)
        )

        if (modelState is LocalAiModelState.Downloading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = modelState.statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onCancelDownload) {
                        Text(
                            text = "Отмена",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                val progress = modelState.progress
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        if (modelState is LocalAiModelState.Error) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF3A1F23).copy(alpha = 0.72f))
                    .border(0.8.dp, Color(0xFFE89B9B).copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFFFD0D0),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = modelState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFD0D0)
                )
            }
        }

        Button(
            onClick = onDownloadClick,
            enabled = !isDownloading,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Скачать модель (~750 МБ)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        OutlinedButton(
            onClick = onPickFileClick,
            enabled = !isDownloading,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Выбрать файл (.task / .bin)",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }
}

@Composable
private fun InstalledModelManagerCard(
    state: LocalAiModelState.Installed,
    hasChatContext: Boolean,
    onOpenChat: () -> Unit,
    onDeleteModel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.8.dp, Color(0xFF4ADE80).copy(alpha = 0.38f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF22C55E).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ИИ готов (Офлайн)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF4ADE80)
                )
                Text(
                    text = "${state.fileName} • ${state.sizeMb} МБ",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = "Модель инициализируется только при открытии чата и полностью работает без доступа к сети.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.82f)
        )

        if (hasChatContext) {
            Button(
                onClick = onOpenChat,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Открыть мини-чат ИИ",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        OutlinedButton(
            onClick = onDeleteModel,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = Color(0xFFFFB4AB),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Удалить модель",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFFFB4AB)
            )
        }
    }
}

@Composable
private fun LocalAiMiniChat(
    aiContext: LocalAiPromptContext?,
    onOpenSettings: () -> Unit,
    onStartDownloadOrPick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val messages = remember(aiContext?.title) { mutableStateListOf<AiChatMessage>() }
    var inputText by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }

    val quickChips = remember(aiContext?.isTaskMode) {
        listOf(
            "Объясни проще" to "Объясни это максимально просто и понятно для 8 класса с жизненным примером.",
            "Вопрос для проверки" to "Задай один короткий вопрос для самопроверки по этой теме.",
            "Решить задачу" to if (aiContext?.isTaskMode == true) {
                "Помоги пошагово решить и объяснить эту задачу."
            } else {
                "Придумай одну типовую задачу по этой теме и кратко покажи решение."
            }
        )
    }

    fun sendMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || isGenerating) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        inputText = ""

        val userMsgId = System.currentTimeMillis()
        val aiMsgId = userMsgId + 1L
        messages += AiChatMessage(userMsgId, isUser = true, text = trimmed)
        messages += AiChatMessage(aiMsgId, isUser = false, text = "Инициализирую модель...")

        coroutineScope.launch {
            isGenerating = true
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))

            LocalAiManager.generateReply(
                context = context,
                promptContext = aiContext,
                userMessage = trimmed,
                onPartialUpdate = { streamed ->
                    val idx = messages.indexOfFirst { it.id == aiMsgId }
                    if (idx >= 0) {
                        messages[idx] = messages[idx].copy(text = streamed.ifBlank { "Формулирую ответ..." })
                    }
                }
            ).onSuccess { finalReply ->
                val idx = messages.indexOfFirst { it.id == aiMsgId }
                if (idx >= 0) {
                    messages[idx] = messages[idx].copy(text = finalReply, isError = false)
                }
            }.onFailure { err ->
                val idx = messages.indexOfFirst { it.id == aiMsgId }
                if (idx >= 0) {
                    messages[idx] = messages[idx].copy(
                        text = err.message ?: "Не удалось получить ответ от локальной модели.",
                        isError = true
                    )
                }
                onStartDownloadOrPick.let { /* error rendered in bubble */ }
            }
            isGenerating = false
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Attached context header + quick reset/settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = aiContext?.title ?: "Общий режим · 8 класс",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (messages.isNotEmpty() && !isGenerating) {
                IconButton(
                    onClick = { messages.clear() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Очистить чат",
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Управление моделью",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Prompt quick chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickChips.forEach { (title, prompt) ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.09f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .squishClickable(enabled = !isGenerating) {
                            sendMessage(prompt)
                        }
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Chat log box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 170.dp, max = 300.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
        ) {
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Выбери быстрый вопрос сверху или напиши свой — контекст уже передан модели.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.56f)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (msg.isUser) 16.dp else 4.dp,
                                            bottomEnd = if (msg.isUser) 4.dp else 16.dp
                                        )
                                    )
                                    .background(
                                        when {
                                            msg.isError -> Color(0xFF3A1F23).copy(alpha = 0.8f)
                                            msg.isUser -> MaterialTheme.colorScheme.primary
                                            else -> Color.White.copy(alpha = 0.09f)
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                    color = when {
                                        msg.isError -> Color(0xFFFFD0D0)
                                        msg.isUser -> MaterialTheme.colorScheme.onPrimary
                                        else -> Color.White.copy(alpha = 0.94f)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Input row + send button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = "Спросить ИИ по теме...",
                        color = Color.White.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (!isGenerating && inputText.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        }
                    )
                    .alpha(if (isGenerating) 0.75f else 1f)
                    .squishClickable(enabled = !isGenerating && inputText.isNotBlank()) {
                        sendMessage(inputText)
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Отправить",
                        tint = if (inputText.isNotBlank()) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            Color.White.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
