package ru.shpargalka.grade8.ui.sheets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import ru.shpargalka.grade8.data.model.Paragraph
import ru.shpargalka.grade8.data.quiz.BlitzMistake
import ru.shpargalka.grade8.data.quiz.BlitzQuestion
import ru.shpargalka.grade8.data.quiz.BlitzQuizEngine
import ru.shpargalka.grade8.data.quiz.BlitzQuizScope
import ru.shpargalka.grade8.ui.components.LiquidGlassSheet
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily
import kotlin.math.ceil

@Composable
fun BlitzQuizSheet(
    scope: BlitzQuizScope?,
    hazeState: HazeState,
    onBlitzCompleted: (testedParagraphIds: Set<String>, mistakeParagraphIds: Set<String>) -> Unit = { _, _ -> },
    onNavigateToParagraph: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val visible = scope != null
    val haptic = LocalHapticFeedback.current

    var isPickingParagraphs by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var activeTargets by remember { mutableStateOf<List<Paragraph>>(emptyList()) }

    var runSeed by remember { mutableIntStateOf(0) }
    var reportedCompletion by remember { mutableStateOf(false) }
    var questions by remember { mutableStateOf<List<BlitzQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var timedOut by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    val mistakes = remember { mutableStateListOf<BlitzMistake>() }

    // Timer state (15 seconds per question)
    var remainingFraction by remember { mutableFloatStateOf(1f) }
    var secondsLeft by remember { mutableIntStateOf(BlitzQuizEngine.SECONDS_PER_QUESTION) }

    fun startWithTargets(targets: List<Paragraph>, all: List<Paragraph>) {
        activeTargets = targets
        isPickingParagraphs = false
        reportedCompletion = false
        questions = BlitzQuizEngine.generate(
            targetParagraphs = targets,
            allParagraphs = all,
            count = BlitzQuizEngine.QUESTIONS_PER_BLITZ
        )
        currentIndex = 0
        selectedOption = null
        timedOut = false
        correctCount = 0
        mistakes.clear()
        remainingFraction = 1f
        secondsLeft = BlitzQuizEngine.SECONDS_PER_QUESTION
    }

    LaunchedEffect(scope) {
        if (scope != null) {
            pickerQuery = ""
            if (scope.showParagraphPicker && scope.targetParagraphs.size > 1) {
                isPickingParagraphs = true
                selectedIds = emptySet()
                questions = emptyList()
            } else {
                startWithTargets(scope.targetParagraphs, scope.allParagraphs)
            }
        }
    }

    LaunchedEffect(runSeed) {
        if (runSeed > 0 && scope != null && activeTargets.isNotEmpty() && !isPickingParagraphs) {
            startWithTargets(activeTargets, scope.allParagraphs)
        }
    }

    val isFinished = !isPickingParagraphs && questions.isNotEmpty() && currentIndex >= questions.size
    val currentQuestion = if (isPickingParagraphs) null else questions.getOrNull(currentIndex)
    val isLocked = selectedOption != null || timedOut

    LaunchedEffect(isFinished) {
        if (isFinished && !reportedCompletion) {
            reportedCompletion = true
            val testedIds = questions.map { it.paragraphId }.toSet()
            val mistakeIds = mistakes.map { it.question.paragraphId }.toSet()
            onBlitzCompleted(testedIds, mistakeIds)
        }
    }

    // 15-second smooth countdown timer for active question
    LaunchedEffect(visible, isPickingParagraphs, currentIndex, runSeed, isLocked, isFinished) {
        if (!visible || isPickingParagraphs || currentQuestion == null || isFinished || isLocked) {
            return@LaunchedEffect
        }
        val totalMs = BlitzQuizEngine.SECONDS_PER_QUESTION * 1000L
        val stepMs = 50L
        var elapsed = 0L
        remainingFraction = 1f
        secondsLeft = BlitzQuizEngine.SECONDS_PER_QUESTION

        while (elapsed < totalMs) {
            delay(stepMs)
            elapsed += stepMs
            val leftMs = (totalMs - elapsed).coerceAtLeast(0L)
            remainingFraction = leftMs.toFloat() / totalMs.toFloat()
            secondsLeft = ceil(leftMs / 1000.0).toInt()
        }

        // Time ran out -> mark mistake and lock
        timedOut = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        mistakes += BlitzMistake(question = currentQuestion, chosenAnswer = null)
    }

    // Auto-advance smoothly ~1s after answering or timing out
    LaunchedEffect(selectedOption, timedOut, currentIndex, isPickingParagraphs) {
        if (!visible || isPickingParagraphs || currentQuestion == null || !isLocked) return@LaunchedEffect
        delay(950L)
        currentIndex++
        selectedOption = null
        timedOut = false
        remainingFraction = 1f
        secondsLeft = BlitzQuizEngine.SECONDS_PER_QUESTION
    }

    val dynamicTitle = when {
        scope == null -> "Блиц-тест"
        isPickingParagraphs -> "${scope.title} • Выбор тем"
        activeTargets.size == 1 -> "Блиц • §${activeTargets.first().paragraphNumber}"
        else -> scope.title
    }

    val dynamicSubtitle = when {
        isPickingParagraphs -> "Выбери 1 или несколько заданных параграфов"
        isFinished -> formatSelectedSummary(activeTargets)
        questions.isNotEmpty() -> "Вопрос ${currentIndex + 1} из ${questions.size} • ${formatSelectedSummary(activeTargets)}"
        else -> null
    }

    LiquidGlassSheet(
        visible = visible,
        hazeState = hazeState,
        title = dynamicTitle,
        subtitle = dynamicSubtitle,
        maxHeightFraction = 0.90f,
        onDismiss = onDismiss
    ) {
        when {
            scope != null && isPickingParagraphs -> {
                BlitzParagraphPickerContent(
                    paragraphs = scope.targetParagraphs,
                    selectedIds = selectedIds,
                    query = pickerQuery,
                    onQueryChange = { pickerQuery = it },
                    onToggleParagraph = { id ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                    },
                    onSelectAll = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedIds = scope.targetParagraphs.map { it.id }.toSet()
                    },
                    onClearAll = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedIds = emptySet()
                    },
                    onStart = {
                        val picked = scope.targetParagraphs.filter { it.id in selectedIds }
                        if (picked.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            startWithTargets(picked, scope.allParagraphs)
                        }
                    }
                )
            }

            questions.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Недостаточно данных для генерации блиц-теста в этом разделе. Добавь параграфы в избранное или выбери предмет.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            isFinished -> {
                BlitzResultsContent(
                    correctCount = correctCount,
                    totalCount = questions.size,
                    mistakes = mistakes,
                    canChangeParagraphs = scope?.showParagraphPicker == true && (scope.targetParagraphs.size > 1),
                    onChangeParagraphs = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isPickingParagraphs = true
                    },
                    onGoToParagraph = { pid ->
                        onDismiss()
                        onNavigateToParagraph(pid)
                    },
                    onRestart = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        runSeed++
                    },
                    onClose = onDismiss
                )
            }

            currentQuestion != null -> {
                val timerColor = when {
                    secondsLeft <= 3 -> Color(0xFFF87171)
                    secondsLeft <= 6 -> Color(0xFFFBBF24)
                    else -> MaterialTheme.colorScheme.primary
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top smooth 15-second timer strip + seconds counter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { remainingFraction },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = timerColor,
                            trackColor = Color.White.copy(alpha = 0.10f),
                            strokeCap = StrokeCap.Round
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = timerColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${secondsLeft}с",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = timerColor
                            )
                        }
                    }

                    // Question glass card
                    AnimatedContent(
                        targetState = currentQuestion,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "blitz_question"
                    ) { q ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = q.type.promptHeader,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    Text(
                                        text = "§${q.paragraphNumber}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = Color.White.copy(alpha = 0.62f)
                                    )
                                }

                                Text(
                                    text = q.stimulus,
                                    style = if (q.useMonoStimulus) {
                                        MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        MaterialTheme.typography.titleLarge.copy(
                                            lineHeight = 25.sp
                                        )
                                    },
                                    color = Color.White
                                )
                            }

                            // 4 large glass capsule answer options
                            q.options.forEachIndexed { idx, optionText ->
                                val isCorrectOpt = idx == q.correctIndex
                                val isPicked = idx == selectedOption

                                val bgColor = when {
                                    !isLocked -> Color.White.copy(alpha = 0.07f)
                                    isCorrectOpt -> Color(0xFF22C55E).copy(alpha = 0.24f)
                                    isPicked && !isCorrectOpt -> Color(0xFFEF4444).copy(alpha = 0.24f)
                                    else -> Color.White.copy(alpha = 0.04f)
                                }

                                val borderColor = when {
                                    !isLocked -> Color.White.copy(alpha = 0.14f)
                                    isCorrectOpt -> Color(0xFF4ADE80)
                                    isPicked && !isCorrectOpt -> Color(0xFFF87171)
                                    else -> Color.White.copy(alpha = 0.08f)
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (isLocked && (isCorrectOpt || isPicked)) 1.2.dp else 0.7.dp,
                                            color = borderColor,
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .clickable(enabled = !isLocked) {
                                            selectedOption = idx
                                            if (isCorrectOpt) {
                                                correctCount++
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            } else {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                mistakes += BlitzMistake(question = q, chosenAnswer = optionText)
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = optionText,
                                        style = if (q.useMonoOptions) {
                                            MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            MaterialTheme.typography.bodyLarge.copy(
                                                lineHeight = 22.sp
                                            )
                                        },
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (isLocked && (isCorrectOpt || isPicked)) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = if (isCorrectOpt) Icons.Rounded.Check else Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = if (isCorrectOpt) Color(0xFF4ADE80) else Color(0xFFF87171),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlitzParagraphPickerContent(
    paragraphs: List<Paragraph>,
    selectedIds: Set<String>,
    query: String,
    onQueryChange: (String) -> Unit,
    onToggleParagraph: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearAll: () -> Unit,
    onStart: () -> Unit
) {
    val trimmed = query.trim()
    val filtered = remember(paragraphs, trimmed) {
        if (trimmed.isEmpty()) {
            paragraphs
        } else {
            paragraphs.filter { p ->
                p.title.contains(trimmed, ignoreCase = true) ||
                    p.paragraphNumber.toString() == trimmed ||
                    "§${p.paragraphNumber}".contains(trimmed, ignoreCase = true)
            }
        }
    }
    val selectedList = remember(paragraphs, selectedIds) {
        paragraphs.filter { it.id in selectedIds }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick search by § number or title
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "Найти параграф: 12, Ом, Пётр…",
                    color = Color.White.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Очистить",
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = MaterialTheme.colorScheme.primary
            )
        )

        // Quick helper pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectedIds.isEmpty()) {
                    "Отметь 1 или несколько параграфов"
                } else {
                    "Выбрано: ${formatSelectedSummary(selectedList)}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (selectedIds.isNotEmpty()) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.White.copy(alpha = 0.62f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (selectedIds.isNotEmpty()) {
                    Surface(
                        onClick = onClearAll,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = "Сбросить",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    Surface(
                        onClick = onSelectAll,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = "Выбрать все",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Multi-select paragraph list
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(filtered, key = { it.id }) { p ->
                val isSelected = p.id in selectedIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .border(
                            width = if (isSelected) 1.1.dp else 0.6.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onToggleParagraph(p.id) }
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Выбрано",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "§${p.paragraphNumber}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "§${p.paragraphNumber}. ${p.title}",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                lineHeight = 20.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Start Blitz Button
        val buttonLabel = when (selectedList.size) {
            0 -> "Выбери хотя бы 1 параграф"
            1 -> "Начать блиц по §${selectedList.first().paragraphNumber}"
            else -> "Начать блиц (${selectedList.size} ${paragraphsWord(selectedList.size)})"
        }

        Button(
            onClick = onStart,
            enabled = selectedList.isNotEmpty(),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = Color.White.copy(alpha = 0.08f),
                disabledContentColor = Color.White.copy(alpha = 0.42f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun BlitzResultsContent(
    correctCount: Int,
    totalCount: Int,
    mistakes: List<BlitzMistake>,
    canChangeParagraphs: Boolean,
    onChangeParagraphs: () -> Unit,
    onGoToParagraph: (String) -> Unit,
    onRestart: () -> Unit,
    onClose: () -> Unit
) {
    val grade = BlitzQuizEngine.calculateSchoolGrade(correctCount, totalCount)
    val gradeColor = when (grade) {
        5 -> Color(0xFF4ADE80)
        4 -> Color(0xFF60A5FA)
        3 -> Color(0xFFFBBF24)
        else -> Color(0xFFF87171)
    }
    val verdict = when (grade) {
        5 -> "Блестяще! Можно смело на контрольную."
        4 -> "Хороший результат! Осталась пара деталей."
        3 -> "Неплохо, но лучше повторить ошибки ниже."
        else -> "Самое время пробежаться по конспектам!"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Glowing School Grade Circle (5, 4, 3, 2)
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(gradeColor.copy(alpha = 0.32f), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(gradeColor.copy(alpha = 0.16f))
                    .border(1.6.dp, gradeColor.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$grade",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 42.sp
                    ),
                    color = gradeColor
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$correctCount из $totalCount",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = verdict,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center
            )
        }

        // Mistakes list with "Перейти к параграфу §..." button
        if (mistakes.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Разбор ошибок (${mistakes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )

                mistakes.forEach { m ->
                    val correctOpt = m.question.options[m.question.correctIndex]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = m.question.stimulus,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = if (m.chosenAnswer != null) {
                                "Твой ответ: ${m.chosenAnswer}"
                            } else {
                                "Время вышло"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFF87171)
                        )
                        Text(
                            text = "Правильно: $correctOpt",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = if (m.question.useMonoOptions) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color(0xFF4ADE80)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { onGoToParagraph(m.question.paragraphId) }
                            ) {
                                Text("Перейти к параграфу §${m.question.paragraphNumber}")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Action buttons
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRestart,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Пройти ещё раз",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            if (canChangeParagraphs) {
                FilledTonalButton(
                    onClick = onChangeParagraphs,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Выбрать другие параграфы")
                }
            }

            TextButton(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Закрыть")
            }
        }
    }
}

private fun formatSelectedSummary(targets: List<Paragraph>): String = when {
    targets.isEmpty() -> ""
    targets.size == 1 -> "§${targets.first().paragraphNumber}"
    targets.size <= 4 -> targets.joinToString(", ") { "§${it.paragraphNumber}" }
    else -> "${targets.size} ${paragraphsWord(targets.size)}"
}

private fun paragraphsWord(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "параграфов"
        mod10 == 1 -> "параграф"
        mod10 in 2..4 -> "параграфа"
        else -> "параграфов"
    }
}
