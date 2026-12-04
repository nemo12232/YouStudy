package ru.shpargalka.grade8.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch
import ru.shpargalka.grade8.data.ai.LocalAiManager
import ru.shpargalka.grade8.data.model.Paragraph
import ru.shpargalka.grade8.data.quiz.BlitzQuizScope
import ru.shpargalka.grade8.ui.QuizState
import ru.shpargalka.grade8.ui.components.FrostedGlassContainer
import ru.shpargalka.grade8.ui.components.GraphiteCard
import ru.shpargalka.grade8.ui.components.ListenGlassButton
import ru.shpargalka.grade8.ui.components.TtsMiniPlayerBar
import ru.shpargalka.grade8.ui.components.YouStudyCardSpacing
import ru.shpargalka.grade8.ui.components.rememberParagraphTtsController
import ru.shpargalka.grade8.ui.components.squishClickable
import ru.shpargalka.grade8.ui.sheets.BlitzQuizSheet
import ru.shpargalka.grade8.ui.sheets.CalculatorRequest
import ru.shpargalka.grade8.ui.sheets.ChemistryReferenceSheet
import ru.shpargalka.grade8.ui.sheets.FormulaCalculatorSheet
import ru.shpargalka.grade8.ui.sheets.HistoryCompareSheet
import ru.shpargalka.grade8.ui.sheets.LocalAiSheet
import ru.shpargalka.grade8.ui.sheets.PhysicsConstantsSheet
import ru.shpargalka.grade8.ui.sheets.SiConverterSheet
import ru.shpargalka.grade8.ui.sheets.SmartSolverSheet
import ru.shpargalka.grade8.ui.sheets.ThermalProcessSheet
import ru.shpargalka.grade8.ui.theme.GraphiteBackground
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ParagraphScreen(
    siblingParagraphs: List<Paragraph>,
    initialParagraphId: String,
    allParagraphs: List<Paragraph>,
    learnedIds: Set<String>,
    favoriteIds: Set<String>,
    personalNotes: Map<String, String>,
    quizState: QuizState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBackClick: () -> Unit,
    onCurrentParagraphChanged: (String) -> Unit,
    onNavigateToParagraph: (String) -> Unit,
    onToggleLearned: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSavePersonalNote: (String, String) -> Unit,
    onBlitzCompleted: (testedParagraphIds: Set<String>, mistakeParagraphIds: Set<String>) -> Unit,
    onStartQuiz: (String) -> Unit,
    onFlipQuizCard: () -> Unit,
    onAnswerQuizCard: (Boolean) -> Unit,
    onRetryQuizMistakes: () -> Unit,
    onRestartQuiz: () -> Unit,
    onMarkLearnedAndCloseQuiz: (String) -> Unit,
    onCloseQuiz: () -> Unit
) {
    val hazeState = remember { HazeState() }
    val coroutineScope = rememberCoroutineScope()
    val initialIndex = remember(initialParagraphId, siblingParagraphs) {
        siblingParagraphs.indexOfFirst { it.id == initialParagraphId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { siblingParagraphs.size.coerceAtLeast(1) }
    )
    val currentParagraph = siblingParagraphs.getOrNull(pagerState.currentPage)
    val ttsController = rememberParagraphTtsController(currentParagraph)

    LaunchedEffect(initialParagraphId, siblingParagraphs) {
        val target = siblingParagraphs.indexOfFirst { it.id == initialParagraphId }
        if (target >= 0 && target != pagerState.currentPage && siblingParagraphs.isNotEmpty()) {
            pagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(currentParagraph?.id) {
        currentParagraph?.id?.let(onCurrentParagraphChanged)
    }

    val pageScrollProgress = remember { mutableStateMapOf<String, Float>() }
    var showChemSheet by remember { mutableStateOf(false) }
    var showPhysicsConstantsSheet by remember { mutableStateOf(false) }
    var preselectedThermalSubstanceId by remember { mutableStateOf<String?>(null) }
    var showSiSheet by remember { mutableStateOf(false) }
    var showSmartSolver by remember { mutableStateOf(false) }
    var showThermalSheet by remember { mutableStateOf(false) }
    var showHistoryCompare by remember { mutableStateOf(false) }
    var showLocalAiSheet by remember { mutableStateOf(false) }
    var isCompactMode by remember { mutableStateOf(false) }
    var calcRequest by remember { mutableStateOf<CalculatorRequest?>(null) }
    var blitzScope by remember { mutableStateOf<BlitzQuizScope?>(null) }
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val handleNavigateToParagraph: (String) -> Unit = { targetId ->
        val sameSubjectIndex = siblingParagraphs.indexOfFirst { it.id == targetId }
        if (sameSubjectIndex >= 0) {
            coroutineScope.launch {
                pagerState.animateScrollToPage(
                    page = sameSubjectIndex,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
                )
            }
        } else {
            onNavigateToParagraph(targetId)
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarClearance = statusBarTop + 74.dp
    val bottomBarClearance = navBarBottom + 96.dp

    val currentIsLearned = currentParagraph != null && currentParagraph.id in learnedIds
    val currentIsFavorite = currentParagraph != null && currentParagraph.id in favoriteIds
    val hasPrev = siblingParagraphs.isNotEmpty() && pagerState.currentPage > 0
    val hasNext = siblingParagraphs.isNotEmpty() && pagerState.currentPage < siblingParagraphs.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GraphiteBackground)
    ) {
        if (siblingParagraphs.isEmpty() || currentParagraph == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Параграф не найден",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            HorizontalPager(
                state = pagerState,
                key = { idx -> siblingParagraphs[idx].id },
                modifier = Modifier
                    .fillMaxSize()
                    .haze(state = hazeState)
            ) { pageIndex ->
                val paragraph = siblingParagraphs[pageIndex]
                val isActivePage = pageIndex == pagerState.currentPage
                val isLearned = paragraph.id in learnedIds
                val savedNote = personalNotes[paragraph.id].orEmpty()
                val isHistory = paragraph.subject.equals("История", ignoreCase = true)
                val termHighlights = remember(paragraph.id) {
                    paragraph.definitions
                        .map { it.term.substringBefore("(").trim() }
                        .filter { it.length >= 4 }
                }
                val listState = rememberLazyListState()
                val scrollFraction by remember {
                    derivedStateOf {
                        val info = listState.layoutInfo
                        val visible = info.visibleItemsInfo
                        if (info.totalItemsCount == 0 || visible.isEmpty()) {
                            0f
                        } else if (!listState.canScrollForward && listState.canScrollBackward) {
                            1f
                        } else if (!listState.canScrollBackward) {
                            0f
                        } else {
                            val avgItemHeight = visible.sumOf { it.size }.toFloat() / visible.size.coerceAtLeast(1)
                            val estimatedTotal = (avgItemHeight * info.totalItemsCount).coerceAtLeast(1f)
                            val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                            val maxScroll = (estimatedTotal - viewport).coerceAtLeast(1f)
                            val firstVisible = visible.first()
                            val scrolled = firstVisible.index * avgItemHeight - firstVisible.offset
                            (scrolled / maxScroll).coerceIn(0f, 1f)
                        }
                    }
                }

                LaunchedEffect(paragraph.id, scrollFraction) {
                    pageScrollProgress[paragraph.id] = scrollFraction
                }

                var showSummary by remember(paragraph.id, isCompactMode) { mutableStateOf(!isCompactMode) }
                var showDefinitions by remember(paragraph.id) { mutableStateOf(true) }
                var showFormulas by remember(paragraph.id) { mutableStateOf(true) }
                var showDates by remember(paragraph.id) { mutableStateOf(true) }
                var showExamTips by remember(paragraph.id) { mutableStateOf(true) }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = topBarClearance + 10.dp,
                        bottom = bottomBarClearance
                    ),
                    verticalArrangement = Arrangement.spacedBy(YouStudyCardSpacing)
                ) {
                    // Hero title card
                    item(key = "hero_${paragraph.id}") {
                        GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .animateContentSize(
                                        animationSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = 360f
                                        )
                                    )
                                    .padding(horizontal = 18.dp, vertical = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val badgeModifier = if (isActivePage) {
                                        with(sharedTransitionScope) {
                                            Modifier.sharedBounds(
                                                sharedContentState = rememberSharedContentState(key = "badge_${paragraph.id}"),
                                                animatedVisibilityScope = animatedVisibilityScope,
                                                boundsTransform = { _, _ ->
                                                    spring(dampingRatio = 0.82f, stiffness = 350f)
                                                }
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = badgeModifier
                                    ) {
                                        Text(
                                            text = "§${paragraph.paragraphNumber}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                                    ) {
                                        Text(
                                            text = paragraph.subject,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    if (isLearned) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Выучено",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.weight(1f))

                                    if (isActivePage) {
                                        ListenGlassButton(
                                            state = ttsController.playbackState,
                                            onClick = { ttsController.toggleListenOrPause() }
                                        )
                                    }
                                }

                                if (isActivePage) {
                                    TtsMiniPlayerBar(
                                        controller = ttsController,
                                        modifier = Modifier.padding(top = 10.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                val titleModifier = if (isActivePage) {
                                    with(sharedTransitionScope) {
                                        Modifier.sharedBounds(
                                            sharedContentState = rememberSharedContentState(key = "title_${paragraph.id}"),
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            boundsTransform = { _, _ ->
                                                spring(dampingRatio = 0.82f, stiffness = 350f)
                                            }
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                                Text(
                                    text = paragraph.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = titleModifier
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                // Compact mode segmented toggle: «Полный конспект» | «Только главное»
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (!isCompactMode) MaterialTheme.colorScheme.primary else Color.Transparent
                                            )
                                            .squishClickable {
                                                if (isCompactMode) {
                                                    isCompactMode = false
                                                }
                                            }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Полный конспект",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (!isCompactMode) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (!isCompactMode) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (isCompactMode) MaterialTheme.colorScheme.primary else Color.Transparent
                                            )
                                            .squishClickable {
                                                if (!isCompactMode) {
                                                    isCompactMode = true
                                                }
                                            }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Только главное",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isCompactMode) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (isCompactMode) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Dual Quick Practice Row: «Блиц-тест» (на оценку 5/4/3/2) + «Карточки §N»
                    val questionCount = paragraph.definitions.size +
                        paragraph.formulas.size +
                        paragraph.dates.size
                    if (questionCount > 0) {
                        item(key = "practice_row_${paragraph.id}") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GraphiteCard(
                                    onClick = {
                                        blitzScope = BlitzQuizScope(
                                            title = "Блиц • §${paragraph.paragraphNumber}",
                                            targetParagraphs = listOf(paragraph),
                                            allParagraphs = allParagraphs
                                        )
                                    },
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 13.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(11.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bolt,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Блиц-тест",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "На оценку • 15с",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                GraphiteCard(
                                    onClick = { onStartQuiz(paragraph.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 13.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(11.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Style,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Карточки",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "$questionCount ${questionsWord(questionCount)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1. Суть параграфа (сворачиваемый блок с animateContentSize(spring))
                    if (paragraph.summary.isNotEmpty()) {
                        item(key = "section_summary_${paragraph.id}") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(
                                        animationSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = 350f
                                        )
                                    ),
                                verticalArrangement = Arrangement.spacedBy(YouStudyCardSpacing)
                            ) {
                                SectionLabel(
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    title = "Суть параграфа",
                                    expanded = showSummary,
                                    onToggle = { showSummary = !showSummary }
                                )

                                if (showSummary) {
                                    GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            val highlightColor = MaterialTheme.colorScheme.primary
                                            val formulaColor = MaterialTheme.colorScheme.tertiary

                                            paragraph.summary.forEachIndexed { index, point ->
                                                val styledPoint = remember(point, termHighlights, highlightColor, formulaColor) {
                                                    highlightTermsAndFormulas(
                                                        text = point,
                                                        terms = termHighlights,
                                                        termColor = highlightColor,
                                                        formulaColor = formulaColor
                                                    )
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        modifier = Modifier.padding(top = 3.dp)
                                                    ) {
                                                        Text(
                                                            text = "${index + 1}",
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontFamily = JetBrainsMonoFamily,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Text(
                                                        text = styledPoint,
                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                            lineHeight = 26.sp
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Определения (раздельные плашки с акцентной левой полосой 4.dp)
                    if (paragraph.definitions.isNotEmpty()) {
                        item(key = "section_defs_${paragraph.id}") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(
                                        animationSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = 350f
                                        )
                                    ),
                                verticalArrangement = Arrangement.spacedBy(YouStudyCardSpacing)
                            ) {
                                SectionLabel(
                                    icon = Icons.Rounded.BookmarkBorder,
                                    title = "Определения",
                                    expanded = showDefinitions,
                                    onToggle = { showDefinitions = !showDefinitions }
                                )

                                if (showDefinitions) {
                                    paragraph.definitions.forEach { def ->
                                        GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(IntrinsicSize.Min)
                                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                // Crisp 4.dp left accent bar
                                                Box(
                                                    modifier = Modifier
                                                        .width(4.dp)
                                                        .fillMaxHeight()
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = def.term,
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Spacer(modifier = Modifier.height(5.dp))
                                                    Text(
                                                        text = def.description,
                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                            lineHeight = 24.sp
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3A. Формулы и реакции (JetBrains Mono + Unicode + кнопка копирования с вибрацией)
                    if (!isHistory && paragraph.formulas.isNotEmpty()) {
                        item(key = "section_formulas_${paragraph.id}") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(
                                        animationSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = 350f
                                        )
                                    ),
                                verticalArrangement = Arrangement.spacedBy(YouStudyCardSpacing)
                            ) {
                                SectionLabel(
                                    icon = Icons.Rounded.Functions,
                                    title = "Формулы и реакции",
                                    expanded = showFormulas,
                                    onToggle = { showFormulas = !showFormulas }
                                )

                                if (showFormulas) {
                                    paragraph.formulas.forEach { item ->
                                        GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    ) {
                                                        Text(
                                                            text = item.formula,
                                                            style = MaterialTheme.typography.titleMedium.copy(
                                                                fontFamily = JetBrainsMonoFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 15.sp,
                                                                lineHeight = 22.sp
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                        )
                                                    }

                                                    Spacer(modifier = Modifier.width(8.dp))

                                                    IconButton(
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            clipboard.setText(AnnotatedString(item.formula))
                                                            Toast.makeText(
                                                                context,
                                                                "Скопировано: ${item.formula}",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        },
                                                        modifier = Modifier.size(38.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.ContentCopy,
                                                            contentDescription = "Копировать формулу",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(10.dp))

                                                Text(
                                                    text = item.explanation,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        lineHeight = 24.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )

                                                Spacer(modifier = Modifier.height(10.dp))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(50))
                                                            .squishClickable {
                                                                calcRequest = CalculatorRequest(
                                                                    sourceFormula = item.formula,
                                                                    subject = paragraph.subject,
                                                                    paragraphNumber = paragraph.paragraphNumber
                                                                )
                                                            }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Calculate,
                                                                contentDescription = "Рассчитать",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Text(
                                                                text = "Рассчитать",
                                                                style = MaterialTheme.typography.labelMedium.copy(
                                                                    fontWeight = FontWeight.SemiBold
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface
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

                    // 3B. Ключевые даты и события (История — JetBrains Mono + кнопка копирования с вибрацией)
                    if (paragraph.dates.isNotEmpty()) {
                        item(key = "section_dates_${paragraph.id}") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(
                                        animationSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = 350f
                                        )
                                    ),
                                verticalArrangement = Arrangement.spacedBy(YouStudyCardSpacing)
                            ) {
                                SectionLabel(
                                    icon = Icons.Rounded.CalendarMonth,
                                    title = "Ключевые даты и события",
                                    expanded = showDates,
                                    onToggle = { showDates = !showDates }
                                )

                                if (showDates) {
                                    paragraph.dates.forEach { dateItem ->
                                        GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = MaterialTheme.colorScheme.secondaryContainer
                                                    ) {
                                                        Text(
                                                            text = dateItem.year,
                                                            style = MaterialTheme.typography.labelLarge.copy(
                                                                fontFamily = JetBrainsMonoFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.5.sp
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = dateItem.event,
                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                            lineHeight = 24.sp
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(6.dp))

                                                IconButton(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        clipboard.setText(
                                                            AnnotatedString("${dateItem.year} — ${dateItem.event}")
                                                        )
                                                        Toast.makeText(
                                                            context,
                                                            "Дата скопирована",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    },
                                                    modifier = Modifier.size(38.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ContentCopy,
                                                        contentDescription = "Копировать дату",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. «Будет на самостоятельной!» — выделенная карточка tertiaryContainer с иконкой молнии
                    if (paragraph.examTips.isNotEmpty()) {
                        item(key = "section_exam_${paragraph.id}") {
                            Spacer(modifier = Modifier.height(6.dp))
                            GraphiteCard(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .animateContentSize(
                                            animationSpec = spring(
                                                dampingRatio = 0.82f,
                                                stiffness = 350f
                                            )
                                        )
                                        .padding(horizontal = 18.dp, vertical = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .squishClickable { showExamTips = !showExamTips }
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.14f),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bolt,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "Будет на самостоятельной!",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = if (showExamTips) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (showExamTips) "Свернуть" else "Развернуть",
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.78f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    if (showExamTips) {
                                        paragraph.examTips.forEach { tip ->
                                            Row(verticalAlignment = Alignment.Top) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bolt,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier
                                                        .padding(top = 4.dp)
                                                        .size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = tip,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        lineHeight = 24.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Личная заметка ученика (подсказки учителя / домашнее задание в DataStore)
                    item(key = "section_note_${paragraph.id}") {
                        PersonalNoteCard(
                            paragraphId = paragraph.id,
                            savedNote = savedNote,
                            onSaveNote = { text ->
                                onSavePersonalNote(paragraph.id, text)
                                Toast.makeText(
                                    context,
                                    if (text.isBlank()) "Заметка очищена" else "Заметка сохранена",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                }
            }
        }

        // Top Frosted Glass Bar + Smooth 2.dp Reading Progress Bar
        val targetReadingProgress = currentParagraph?.let { pageScrollProgress[it.id] } ?: 0f
        val animatedReadingProgress by animateFloatAsState(
            targetValue = targetReadingProgress,
            animationSpec = spring(
                dampingRatio = 0.88f,
                stiffness = 420f
            ),
            label = "reading_progress"
        )

        FrostedGlassContainer(
            hazeState = hazeState,
            shape = RoundedCornerShape(0.dp),
            drawBorder = false,
            tintAlpha = 0.72f,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (currentParagraph != null) {
                            "§${currentParagraph.paragraphNumber}. ${currentParagraph.title}"
                        } else {
                            "Шпаргалка"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (currentParagraph != null) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 228.dp)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showLocalAiSheet = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Локальный ИИ по параграфу",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (currentParagraph.subject.equals("Химия", ignoreCase = true)) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showChemSheet = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Science,
                                        contentDescription = "Химический справочник",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (currentParagraph.subject.equals("Физика", ignoreCase = true)) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showPhysicsConstantsSheet = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TableChart,
                                        contentDescription = "Таблицы констант",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showThermalSheet = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Thermostat,
                                        contentDescription = "Калькулятор тепловых процессов",
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showSiSheet = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = "Конвертер единиц СИ",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (currentParagraph.subject.equals("История", ignoreCase = true)) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showHistoryCompare = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                        contentDescription = "Сравнить правителей и эпохи",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (!currentParagraph.subject.equals("История", ignoreCase = true)) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showSmartSolver = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = "Умный решатель задач",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isCompactMode = !isCompactMode
                                }
                            ) {
                                Icon(
                                    imageVector = if (isCompactMode) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                                    contentDescription = if (isCompactMode) "Показать полный конспект" else "Только главное",
                                    tint = if (isCompactMode) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    blitzScope = BlitzQuizScope(
                                        title = "Блиц • §${currentParagraph.paragraphNumber}",
                                        targetParagraphs = listOf(currentParagraph),
                                        allParagraphs = allParagraphs
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Блиц-тест по §${currentParagraph.paragraphNumber}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleFavorite(currentParagraph.id)
                                    Toast.makeText(
                                        context,
                                        if (currentIsFavorite) "Убрано из избранного" else "Добавлено в избранное",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            ) {
                                Icon(
                                    imageVector = if (currentIsFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = if (currentIsFavorite) "Убрать из избранного" else "В избранное",
                                    tint = if (currentIsFavorite) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedReadingProgress)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }

        // Bottom Floating Frosted Capsule: [ Пред. ] [ Выучено ] [ След. ]
        if (currentParagraph != null) {
            FrostedGlassContainer(
                hazeState = hazeState,
                shape = RoundedCornerShape(50),
                tintAlpha = 0.72f,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .height(62.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // [ Пред. ]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .alpha(if (hasPrev) 1f else 0.35f)
                            .squishClickable(enabled = hasPrev) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        page = (pagerState.currentPage - 1).coerceAtLeast(0),
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Предыдущий параграф",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Пред.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }

                    // [ Выучено ]
                    Box(
                        modifier = Modifier
                            .weight(1.4f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (currentIsLearned) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            )
                            .squishClickable {
                                onToggleLearned(currentParagraph.id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (currentIsLearned) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (currentIsLearned) "Выучено" else "Выучить",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (currentIsLearned) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                maxLines = 1
                            )
                        }
                    }

                    // [ След. ]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .alpha(if (hasNext) 1f else 0.35f)
                            .squishClickable(enabled = hasNext) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        page = (pagerState.currentPage + 1).coerceAtMost(siblingParagraphs.lastIndex),
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "След.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Следующий параграф",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Per-Paragraph Test Overlay
        AnimatedVisibility(
            visible = currentParagraph != null && quizState.isOpen && quizState.paragraphId == currentParagraph.id,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val activeParagraphId = currentParagraph?.id.orEmpty()
            QuizOverlay(
                quizState = quizState,
                isParagraphLearned = currentIsLearned,
                onFlipCard = onFlipQuizCard,
                onAnswer = onAnswerQuizCard,
                onRetryMistakes = onRetryQuizMistakes,
                onRestart = onRestartQuiz,
                onMarkLearnedAndClose = { onMarkLearnedAndCloseQuiz(activeParagraphId) },
                onClose = onCloseQuiz
            )
        }

        // Liquid Glass Chemistry Reference Sheet (live-blurred over ParagraphScreen via shared hazeState)
        ChemistryReferenceSheet(
            visible = showChemSheet,
            hazeState = hazeState,
            onDismiss = { showChemSheet = false }
        )

        // Liquid Glass Physics SI Unit Converter Sheet (live-blurred over ParagraphScreen via shared hazeState)
        SiConverterSheet(
            visible = showSiSheet,
            hazeState = hazeState,
            onDismiss = { showSiSheet = false }
        )

        // Liquid Glass Smart Task Solver Sheet (Physics & Chemistry)
        SmartSolverSheet(
            visible = showSmartSolver,
            subjectHint = currentParagraph?.subject ?: "Физика",
            hazeState = hazeState,
            onDismiss = { showSmartSolver = false }
        )

        // Liquid Glass Thermal Process Calculator + Graph Sheet (Physics)
        ThermalProcessSheet(
            visible = showThermalSheet,
            hazeState = hazeState,
            preselectedSubstanceId = preselectedThermalSubstanceId,
            onDismiss = {
                showThermalSheet = false
                preselectedThermalSubstanceId = null
            }
        )

        // Liquid Glass Physics Table of Constants (c, λ, L, q, ρ)
        PhysicsConstantsSheet(
            visible = showPhysicsConstantsSheet,
            hazeState = hazeState,
            onSendToThermalCalculator = { substanceId ->
                preselectedThermalSubstanceId = substanceId
                showThermalSheet = true
            },
            onDismiss = { showPhysicsConstantsSheet = false }
        )

        // Liquid Glass Optional Local AI Sheet (Mini-Chat with Paragraph Context)
        LocalAiSheet(
            visible = showLocalAiSheet,
            hazeState = hazeState,
            aiContext = remember(currentParagraph?.id) {
                currentParagraph?.let { LocalAiManager.contextFromParagraph(it) }
            },
            onDismiss = { showLocalAiSheet = false }
        )

        // Liquid Glass Rulers & Eras Comparator Sheet (History)
        HistoryCompareSheet(
            visible = showHistoryCompare,
            historyParagraphs = allParagraphs.filter { it.subject == "История" },
            hazeState = hazeState,
            onOpenParagraph = handleNavigateToParagraph,
            onDismiss = { showHistoryCompare = false }
        )

        // Liquid Glass Formula Calculator Sheet (live-blurred over ParagraphScreen via shared hazeState)
        FormulaCalculatorSheet(
            request = calcRequest,
            hazeState = hazeState,
            onDismiss = { calcRequest = null }
        )

        // Liquid Glass Blitz Test Sheet (5 multiple-choice questions, 15s timer, grade 5/4/3/2)
        BlitzQuizSheet(
            scope = blitzScope,
            hazeState = hazeState,
            onBlitzCompleted = onBlitzCompleted,
            onNavigateToParagraph = handleNavigateToParagraph,
            onDismiss = { blitzScope = null }
        )
    }
}

@Composable
private fun PersonalNoteCard(
    paragraphId: String,
    savedNote: String,
    onSaveNote: (String) -> Unit
) {
    var draft by remember(paragraphId) { mutableStateOf(savedNote) }
    LaunchedEffect(savedNote) {
        draft = savedNote
    }
    val hasChanges = draft.trim() != savedNote.trim()
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = 350f
                )
            ),
        verticalArrangement = Arrangement.spacedBy(YouStudyCardSpacing)
    ) {
        SectionLabel(
            icon = Icons.Rounded.EditNote,
            title = "Личная заметка"
        )

        GraphiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Подсказка учителя, ДЗ или свои пометки",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (!hasChanges && savedNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Сохранено",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            text = "Например: выучить формулу наизусть к пятнице...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    minLines = 2,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.30f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (draft.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                draft = ""
                                onSaveNote("")
                            }
                        ) {
                            Text(
                                text = "Очистить",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (hasChanges) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .squishClickable(enabled = hasChanges) {
                                onSaveNote(draft)
                            }
                    ) {
                        Text(
                            text = "Сохранить",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (hasChanges) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun questionsWord(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "вопросов"
        mod10 == 1 -> "вопрос"
        mod10 in 2..4 -> "вопроса"
        else -> "вопросов"
    }
}

@Composable
private fun SectionLabel(
    icon: ImageVector,
    title: String,
    expanded: Boolean? = null,
    onToggle: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .let { base ->
                if (onToggle != null) base.squishClickable(onClick = onToggle) else base
            }
            .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (expanded != null) {
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Свернуть раздел" else "Развернуть раздел",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private val inlineFormulaRegex = Regex(
    """([A-ZА-Я][a-zа-я]?[₀-₉²³⁴⁵⁶⁷⁸⁹⁺⁻]+(?:\([A-Z][a-z]?[₀-₉]*\)[₀-₉]*)?|\b\d{4}(?:–\d{4})?\s*гг?\.?|[A-Za-zА-Яа-яα-ωΑ-Ω]\s*=\s*[^.,;)]+)"""
)

/**
 * Highlights key paragraph terms and inline chemical/physical formulas or historical years
 * cleanly inside the summary text.
 */
private fun highlightTermsAndFormulas(
    text: String,
    terms: List<String>,
    termColor: Color,
    formulaColor: Color
): AnnotatedString = buildAnnotatedString {
    append(text)

    // 1. Highlight inline formulas & historical years in JetBrains Mono
    inlineFormulaRegex.findAll(text).forEach { match ->
        addStyle(
            style = SpanStyle(
                color = formulaColor,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Medium
            ),
            start = match.range.first,
            end = match.range.last + 1
        )
    }

    // 2. Highlight matching definition terms (first occurrence per term to keep text clean & readable)
    val lower = text.lowercase()
    for (term in terms) {
        val stem = term.lowercase().let { if (it.length > 6) it.dropLast(2) else it }
        if (stem.length < 4) continue
        val idx = lower.indexOf(stem)
        if (idx >= 0) {
            // Extend to full word end
            var end = idx + stem.length
            while (end < text.length && (text[end].isLetterOrDigit() || text[end] == '-')) {
                end++
            }
            addStyle(
                style = SpanStyle(
                    color = termColor,
                    fontWeight = FontWeight.SemiBold
                ),
                start = idx,
                end = end
            )
        }
    }
}
