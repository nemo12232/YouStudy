package ru.shpargalka.grade8.ui.sheets

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import ru.shpargalka.grade8.data.ai.LocalAiManager
import ru.shpargalka.grade8.data.ocr.OfflineOcrEngine
import ru.shpargalka.grade8.data.solver.SmartSolverEngine
import ru.shpargalka.grade8.ui.components.LiquidGlassSheet
import ru.shpargalka.grade8.ui.components.squishClickable
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily

@Composable
fun SmartSolverSheet(
    visible: Boolean,
    subjectHint: String,
    hazeState: HazeState,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val defaultInput = if (subjectHint.equals("Химия", ignoreCase = true)) {
        "m(H2SO4) = 49 г"
    } else {
        "m = 500 г, t1 = 10, t2 = 60, вода"
    }

    var conditionInput by remember { mutableStateOf(defaultInput) }
    var isRecognizing by remember { mutableStateOf(false) }
    var ocrError by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showAiSheet by remember { mutableStateOf(false) }

    LaunchedEffect(visible, subjectHint) {
        if (visible) {
            conditionInput = defaultInput
            ocrError = null
        } else {
            showAiSheet = false
        }
    }

    fun runOcr(uri: Uri) {
        coroutineScope.launch {
            isRecognizing = true
            ocrError = null
            OfflineOcrEngine.recognizeFromUri(context, uri)
                .onSuccess { recognized ->
                    conditionInput = recognized
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                .onFailure { err ->
                    ocrError = err.message ?: "Не удалось распознать текст с фото"
                }
            isRecognizing = false
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val uri = pendingCameraUri
        if (saved && uri != null) {
            runOcr(uri)
        }
    }

    fun launchCameraCapture() {
        runCatching {
            OfflineOcrEngine.createCameraPhotoUri(context)
        }.onSuccess { uri ->
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            ocrError = err.message ?: "Не удалось открыть камеру"
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            ocrError = "Нет доступа к камере. Можно выбрать готовое фото из галереи."
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runOcr(uri)
        }
    }

    val examples = remember(subjectHint) {
        if (subjectHint.equals("Химия", ignoreCase = true)) {
            listOf(
                "m(H2SO4) = 49 г",
                "V(CO2) = 11.2 л",
                "m(в-ва) = 20 г, m(р-ра) = 200 г",
                "m(CaCO3) = 50 г"
            )
        } else {
            listOf(
                "m = 500 г, t1 = 10, t2 = 60, вода",
                "U = 220 В, R = 44 Ом",
                "I = 2 А, R = 10 Ом, t = 5 мин",
                "l = 100 м, S = 0.5 мм², медь",
                "m = 2 кг, лёд, плавление"
            )
        }
    }

    val solutionResult = remember(conditionInput) {
        if (conditionInput.isBlank()) null else SmartSolverEngine.solve(conditionInput)
    }

    LiquidGlassSheet(
        visible = visible,
        hazeState = hazeState,
        title = "Умный решатель задач",
        subtitle = "Автоперевод в СИ, табличные константы и оформление",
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Two Liquid Glass OCR action buttons: Сфоткать (Камера) + Из галереи (Фото)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OcrGlassActionButton(
                    icon = Icons.Rounded.PhotoCamera,
                    label = "Сфоткать",
                    subtitle = "Камера",
                    enabled = !isRecognizing,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            launchCameraCapture()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                OcrGlassActionButton(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = "Из галереи",
                    subtitle = "Выбрать фото",
                    enabled = !isRecognizing,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    onClick = {
                        pickMediaLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(visible = isRecognizing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .border(
                            0.9.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Распознаю условие задачи (RU + формулы)...",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }

            if (ocrError != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF3A1F23).copy(alpha = 0.72f))
                        .border(
                            0.9.dp,
                            Color(0xFFE89B9B).copy(alpha = 0.35f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = ocrError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFD0D0)
                    )
                }
            }

            OutlinedTextField(
                value = conditionInput,
                onValueChange = { conditionInput = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Введи условие или сфотографируй задачу...",
                        color = Color.White.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                trailingIcon = {
                    if (conditionInput.isNotEmpty()) {
                        IconButton(onClick = { conditionInput = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Очистить",
                                tint = Color.White.copy(alpha = 0.62f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(18.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = Color.White
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.09f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.07f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )

            // Quick example chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                examples.forEach { sample ->
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            conditionInput = sample
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = sample,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp
                            ),
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Notebook-ready solution glass card
            solutionResult?.onSuccess { sol ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(
                            0.9.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            RoundedCornerShape(22.dp)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = sol.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    NotebookSection("Дано:", sol.givenLines)

                    if (sol.siLines.isNotEmpty()) {
                        NotebookSection("СИ:", sol.siLines)
                    }

                    NotebookSection("Формула:", listOf(sol.formulaLine))
                    NotebookSection("Решение:", sol.stepsLines)

                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )

                    Text(
                        text = "Ответ: ${sol.answerLine}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF4ADE80)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            clipboard.setText(AnnotatedString(sol.toNotebookText()))
                            Toast.makeText(context, "Решение для тетради скопировано", Toast.LENGTH_SHORT).show()
                        },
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
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Скопировать оформление",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }?.onFailure { err ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(14.dp)
                ) {
                    Text(
                        text = err.message ?: "Не удалось распознать условие",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE89B9B)
                    )
                }
            }

            // Glass button to open optional Local AI mini-chat with the current / recognized problem
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(
                        0.8.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        RoundedCornerShape(18.dp)
                    )
                    .squishClickable { showAiSheet = true }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Спросить локальный ИИ",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    Text(
                        text = "Поможет разобрать текст или решить сложную задачу офлайн",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    LocalAiSheet(
        visible = showAiSheet,
        hazeState = hazeState,
        aiContext = remember(conditionInput, solutionResult) {
            LocalAiManager.contextFromSolver(
                conditionText = conditionInput,
                solutionSummary = solutionResult?.getOrNull()?.toNotebookText()
            )
        },
        onDismiss = { showAiSheet = false }
    )
}

@Composable
private fun NotebookSection(header: String, lines: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White.copy(alpha = 0.62f)
        )
        lines.forEach { line ->
            Text(
                text = "  $line",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                ),
                color = Color.White
            )
        }
    }
}

@Composable
private fun OcrGlassActionButton(
    icon: ImageVector,
    label: String,
    subtitle: String,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .border(
                width = 0.9.dp,
                color = Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(18.dp)
            )
            .alpha(if (enabled) 1f else 0.5f)
            .squishClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accentColor.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1
            )
        }
    }
}
