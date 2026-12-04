package ru.shpargalka.grade8.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.mutableStateMapOf
import ru.shpargalka.grade8.data.model.Paragraph
import ru.shpargalka.grade8.data.model.ProgressBackup
import ru.shpargalka.grade8.data.model.ReviewCandidate
import ru.shpargalka.grade8.data.model.ReviewReason
import ru.shpargalka.grade8.data.quiz.BlitzQuizScope
import ru.shpargalka.grade8.data.updater.AppUpdateManager
import ru.shpargalka.grade8.ui.AppUiState
import ru.shpargalka.grade8.ui.BottomTab
import ru.shpargalka.grade8.ui.DateChapterFilter
import ru.shpargalka.grade8.ui.FormulaEntry
import ru.shpargalka.grade8.ui.FormulaFilter
import ru.shpargalka.grade8.ui.TopicFilter
import ru.shpargalka.grade8.ui.components.FrostedGlassContainer
import ru.shpargalka.grade8.ui.components.GraphiteCard
import ru.shpargalka.grade8.ui.components.TimelineCheckModeBar
import ru.shpargalka.grade8.ui.components.TimelineDateRow
import ru.shpargalka.grade8.ui.components.YouStudyCardSpacing
import ru.shpargalka.grade8.ui.components.squishClickable
import ru.shpargalka.grade8.ui.paragraphTeaser
import ru.shpargalka.grade8.ui.sheets.AboutSheet
import ru.shpargalka.grade8.ui.sheets.AppMenuSheet
import ru.shpargalka.grade8.ui.sheets.AppUpdateSheet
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
import ru.shpargalka.grade8.ui.theme.GraphiteInactivePill
import ru.shpargalka.grade8.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    uiState: AppUiState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onSelectTab: (BottomTab) -> Unit,
    onSelectTopicFilter: (TopicFilter) -> Unit,
    onSelectFormulaFilter: (FormulaFilter) -> Unit,
    onSelectDateFilter: (DateChapterFilter) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onParagraphClick: (String) -> Unit,
    onBlitzCompleted: (testedParagraphIds: Set<String>, mistakeParagraphIds: Set<String>) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: suspend (String) -> Result<ProgressBackup>
) {
    val hazeState = remember { HazeState() }
    val homeContext = LocalContext.current
    val updateState by AppUpdateManager.state.collectAsState()
    var showChemSheet by remember { mutableStateOf(false) }
    var showPhysicsConstantsSheet by remember { mutableStateOf(false) }
    var preselectedThermalSubstanceId by remember { mutableStateOf<String?>(null) }
    var showSiSheet by remember { mutableStateOf(false) }
    var showSmartSolver by remember { mutableStateOf(false) }
    var showThermalSheet by remember { mutableStateOf(false) }
    var showHistoryCompare by remember { mutableStateOf(false) }
    var showLocalAiSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var calcRequest by remember { mutableStateOf<CalculatorRequest?>(null) }
    var blitzScope by remember { mutableStateOf<BlitzQuizScope?>(null) }
    var isTimelineCheckMode by remember { mutableStateOf(false) }
    val revealedTimelineKeys = remember { mutableStateMapOf<String, Boolean>() }

    val showChemHeaderAction = (uiState.selectedTab == BottomTab.TOPICS && uiState.topicFilter == TopicFilter.CHEMISTRY) ||
        (uiState.selectedTab == BottomTab.FORMULAS && uiState.formulaFilter == FormulaFilter.CHEMISTRY)

    val showSiHeaderAction = (uiState.selectedTab == BottomTab.TOPICS && uiState.topicFilter == TopicFilter.PHYSICS) ||
        (uiState.selectedTab == BottomTab.FORMULAS && uiState.formulaFilter == FormulaFilter.PHYSICS)

    val showHistoryCompareAction = (uiState.selectedTab == BottomTab.TOPICS && uiState.topicFilter == TopicFilter.HISTORY) ||
        (uiState.selectedTab == BottomTab.DATES)

    val showBlitzHeaderAction = when (uiState.selectedTab) {
        BottomTab.TOPICS -> uiState.topicFilter in setOf(
            TopicFilter.PHYSICS,
            TopicFilter.CHEMISTRY,
            TopicFilter.HISTORY,
            TopicFilter.FAVORITES
        )
        BottomTab.FORMULAS -> uiState.formulaFilter != FormulaFilter.ALL
        BottomTab.DATES -> true
    }

    fun launchHeaderBlitz() {
        val (title, targets) = when (uiState.selectedTab) {
            BottomTab.TOPICS -> when (uiState.topicFilter) {
                TopicFilter.PHYSICS -> "Блиц • Физика" to uiState.paragraphs.filter { it.subject == "Физика" }
                TopicFilter.CHEMISTRY -> "Блиц • Химия" to uiState.paragraphs.filter { it.subject == "Химия" }
                TopicFilter.HISTORY -> "Блиц • История" to uiState.paragraphs.filter { it.subject == "История" }
                TopicFilter.FAVORITES -> "Блиц • Избранное" to uiState.paragraphs.filter { it.id in uiState.favoriteIds }
                else -> "Блиц • 8 класс" to uiState.paragraphs
            }
            BottomTab.FORMULAS -> when (uiState.formulaFilter) {
                FormulaFilter.PHYSICS -> "Блиц • Физика" to uiState.paragraphs.filter { it.subject == "Физика" }
                FormulaFilter.CHEMISTRY -> "Блиц • Химия" to uiState.paragraphs.filter { it.subject == "Химия" }
                FormulaFilter.ALL -> "Блиц • Формулы" to uiState.paragraphs.filter { it.formulas.isNotEmpty() }
            }
            BottomTab.DATES -> "Блиц • История" to uiState.paragraphs.filter {
                it.subject == "История" && it.paragraphNumber in uiState.dateFilter.range
            }
        }
        blitzScope = BlitzQuizScope(
            title = title,
            targetParagraphs = targets,
            allParagraphs = uiState.paragraphs,
            showParagraphPicker = true
        )
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Exact heights for top blurred header & bottom floating pill bar so cards scroll smoothly beneath them
    val topHeaderHeight = statusBarTop + 114.dp
    val bottomBarClearance = navBarBottom + 96.dp
    val reviewCandidates = remember(uiState.dueForReview, uiState.topicFilter) {
        when (uiState.topicFilter) {
            TopicFilter.PHYSICS -> uiState.dueForReview.filter { it.paragraph.subject == "Физика" }
            TopicFilter.CHEMISTRY -> uiState.dueForReview.filter { it.paragraph.subject == "Химия" }
            TopicFilter.HISTORY -> uiState.dueForReview.filter { it.paragraph.subject == "История" }
            TopicFilter.ALL -> uiState.dueForReview
            TopicFilter.TO_LEARN, TopicFilter.FAVORITES -> emptyList()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GraphiteBackground)
    ) {
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            // Scrollable content marked as Haze blur source
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(state = hazeState),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = topHeaderHeight + 6.dp,
                    bottom = bottomBarClearance
                ),
                verticalArrangement = Arrangement.spacedBy(YouStudyCardSpacing)
            ) {
                if (uiState.errorMessage != null) {
                    item {
                        GraphiteCard(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                }

                when (uiState.selectedTab) {
                    BottomTab.TOPICS -> {
                        val lastOpened = uiState.lastOpenedParagraph
                        if (lastOpened != null && (
                                uiState.topicFilter == TopicFilter.ALL ||
                                    lastOpened.subject == uiState.topicFilter.label
                                )
                        ) {
                            item(key = "continue_reading_card") {
                                GraphiteCard(
                                    onClick = { onParagraphClick(lastOpened.id) },
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 15.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.History,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Продолжить чтение • ${lastOpened.subject}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "§${lastOpened.paragraphNumber}. ${lastOpened.title}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = "Открыть",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (reviewCandidates.isNotEmpty()) {
                            item(key = "review_today_card") {
                                ReviewTodayCard(
                                    candidates = reviewCandidates,
                                    onParagraphClick = onParagraphClick,
                                    onStartBlitzClick = {
                                        blitzScope = BlitzQuizScope(
                                            title = "Блиц • Повторение",
                                            targetParagraphs = reviewCandidates.map { it.paragraph },
                                            allParagraphs = uiState.paragraphs,
                                            showParagraphPicker = false
                                        )
                                    },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        if (uiState.topicFilter == TopicFilter.PHYSICS) {
                            item(key = "physics_tools_row") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GraphiteCard(
                                        onClick = { showSmartSolver = true },
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(11.dp),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AutoFixHigh,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(9.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Решатель",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "Дано → СИ",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    GraphiteCard(
                                        onClick = { showThermalSheet = true },
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.30f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(11.dp),
                                                color = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Thermostat,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onTertiary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(9.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Теплота",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "График t(Q)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.78f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "physics_constants_banner") {
                                GraphiteCard(
                                    onClick = { showPhysicsConstantsSheet = true },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(11.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.TableChart,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Таблицы констант",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Справочник c, λ, L, q, ρ с подстановкой в расчёт",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else if (uiState.topicFilter == TopicFilter.CHEMISTRY) {
                            item(key = "smart_solver_banner") {
                                GraphiteCard(
                                    onClick = { showSmartSolver = true },
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoFixHigh,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Умный решатель задач",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = "Дано → СИ → Формула → Решение для тетради",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.topicFilter == TopicFilter.HISTORY) {
                            item(key = "history_timeline_banner") {
                                GraphiteCard(
                                    onClick = { onSelectTab(BottomTab.DATES) },
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Timeline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Лента времени (XVIII — нач. XIX в.)",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = "Хронология всех событий + режим проверки дат",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        val list = uiState.filteredParagraphs
                        if (list.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = when (uiState.topicFilter) {
                                        TopicFilter.TO_LEARN -> "Все темы выучены!"
                                        TopicFilter.FAVORITES -> "В избранном пока пусто"
                                        else -> "Список пуст"
                                    },
                                    subtitle = when (uiState.topicFilter) {
                                        TopicFilter.TO_LEARN -> "Ты прошёл все 136 параграфов за 8 класс. Отличный результат!"
                                        TopicFilter.FAVORITES -> "Открой любой параграф и нажми значок звёздочки в правом верхнем углу, чтобы сохранить его сюда."
                                        else -> "Попробуй выбрать другую вкладку сверху."
                                    }
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { paragraph ->
                                ParagraphListRow(
                                    paragraph = paragraph,
                                    isLearned = paragraph.id in uiState.learnedIds,
                                    isFavorite = paragraph.id in uiState.favoriteIds,
                                    showSubjectTag = uiState.topicFilter == TopicFilter.ALL ||
                                        uiState.topicFilter == TopicFilter.TO_LEARN ||
                                        uiState.topicFilter == TopicFilter.FAVORITES,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    onClick = { onParagraphClick(paragraph.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }

                    BottomTab.FORMULAS -> {
                        val formulas = uiState.filteredFormulas
                        items(
                            items = formulas,
                            key = { "${it.paragraph.id}_f_${it.item.formula.hashCode()}_${it.item.explanation.hashCode()}" }
                        ) { entry ->
                            FormulaReferenceCard(
                                entry = entry,
                                onCalculateClick = {
                                    calcRequest = CalculatorRequest(
                                        sourceFormula = entry.item.formula,
                                        subject = entry.paragraph.subject,
                                        paragraphNumber = entry.paragraph.paragraphNumber
                                    )
                                },
                                onClick = { onParagraphClick(entry.paragraph.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    BottomTab.DATES -> {
                        val dates = uiState.filteredDates
                        item(key = "timeline_check_bar") {
                            TimelineCheckModeBar(
                                isCheckMode = isTimelineCheckMode,
                                revealedCount = revealedTimelineKeys.values.count { it },
                                onToggleCheckMode = { enabled ->
                                    isTimelineCheckMode = enabled
                                    if (!enabled) revealedTimelineKeys.clear()
                                },
                                onResetRevealed = { revealedTimelineKeys.clear() },
                                modifier = Modifier
                                    .animateItem()
                                    .padding(bottom = 4.dp)
                            )
                        }
                        itemsIndexed(
                            items = dates,
                            key = { idx, entry -> "${entry.paragraph.id}_tl_${idx}_${entry.item.year.hashCode()}" }
                        ) { idx, entry ->
                            val itemKey = "${entry.paragraph.id}_${idx}_${entry.item.year}"
                            Box(modifier = Modifier.animateItem()) {
                                TimelineDateRow(
                                    entry = entry,
                                    isFirst = idx == 0,
                                    isLast = idx == dates.lastIndex,
                                    isCheckMode = isTimelineCheckMode,
                                    isRevealed = revealedTimelineKeys[itemKey] == true,
                                    onReveal = { revealedTimelineKeys[itemKey] = true },
                                    onOpenParagraph = { onParagraphClick(entry.paragraph.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Frosted Glass Header (YouStudy + Blitz / Chem / SI / Compare pills + Progress Pill + Horizontal Pill Tabs)
        TopFrostedHeader(
            hazeState = hazeState,
            learnedCount = uiState.learnedIds.size,
            totalCount = uiState.paragraphs.size,
            showChemButton = showChemHeaderAction,
            showPhysicsConstantsButton = showSiHeaderAction,
            showSiButton = showSiHeaderAction,
            showHistoryCompareButton = showHistoryCompareAction,
            showBlitzButton = showBlitzHeaderAction,
            onOpenChemSheet = { showChemSheet = true },
            onOpenPhysicsConstantsSheet = { showPhysicsConstantsSheet = true },
            onOpenSiSheet = { showSiSheet = true },
            onOpenHistoryCompare = { showHistoryCompare = true },
            onOpenBlitz = { launchHeaderBlitz() },
            onOpenAiSheet = { showLocalAiSheet = true },
            onOpenMenu = { showMenuSheet = true },
            onOpenAbout = { showAboutSheet = true },
            selectedTab = uiState.selectedTab,
            topicFilter = uiState.topicFilter,
            formulaFilter = uiState.formulaFilter,
            dateFilter = uiState.dateFilter,
            onSelectTopicFilter = onSelectTopicFilter,
            onSelectFormulaFilter = onSelectFormulaFilter,
            onSelectDateFilter = onSelectDateFilter,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Bottom Floating Pill Navigation Bar + Separate Glass Search Circle (1-to-1 YouGram layout)
        BottomFloatingBar(
            hazeState = hazeState,
            selectedTab = uiState.selectedTab,
            onSelectTab = onSelectTab,
            onSearchClick = onOpenSearch,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        )

        // Instant Global Search Overlay
        AnimatedVisibility(
            visible = uiState.isSearchOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SearchOverlay(
                query = uiState.searchQuery,
                results = uiState.searchResults,
                learnedIds = uiState.learnedIds,
                onQueryChange = onSearchQueryChange,
                onClose = onCloseSearch,
                onResultClick = { id ->
                    onCloseSearch()
                    onParagraphClick(id)
                }
            )
        }

        // Liquid Glass Chemistry Reference Sheet (live-blurred over HomeScreen via shared hazeState)
        ChemistryReferenceSheet(
            visible = showChemSheet,
            hazeState = hazeState,
            onDismiss = { showChemSheet = false }
        )

        // Liquid Glass Physics SI Unit Converter Sheet (live-blurred over HomeScreen via shared hazeState)
        SiConverterSheet(
            visible = showSiSheet,
            hazeState = hazeState,
            onDismiss = { showSiSheet = false }
        )

        // Liquid Glass Smart Task Solver Sheet (Physics & Chemistry)
        SmartSolverSheet(
            visible = showSmartSolver,
            subjectHint = if (uiState.topicFilter == TopicFilter.CHEMISTRY || uiState.formulaFilter == FormulaFilter.CHEMISTRY) "Химия" else "Физика",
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

        // Liquid Glass Optional Local AI Sheet (Install Manager + Offline Chat)
        LocalAiSheet(
            visible = showLocalAiSheet,
            hazeState = hazeState,
            aiContext = null,
            onDismiss = { showLocalAiSheet = false }
        )

        // Liquid Glass Rulers & Eras Comparator Sheet (History)
        HistoryCompareSheet(
            visible = showHistoryCompare,
            historyParagraphs = uiState.paragraphs.filter { it.subject == "История" },
            hazeState = hazeState,
            onOpenParagraph = onParagraphClick,
            onDismiss = { showHistoryCompare = false }
        )

        // Liquid Glass Formula Calculator Sheet (live-blurred over HomeScreen via shared hazeState)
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
            onNavigateToParagraph = onParagraphClick,
            onDismiss = { blitzScope = null }
        )

        // Liquid Glass App Menu & Progress Backup Sheet (Export / Import JSON)
        AppMenuSheet(
            visible = showMenuSheet,
            hazeState = hazeState,
            learnedCount = uiState.learnedIds.size,
            totalCount = uiState.paragraphs.size,
            favoritesCount = uiState.favoriteIds.size,
            notesCount = uiState.personalNotes.size,
            reviewCount = uiState.dueForReview.size,
            onExportJson = onExportJson,
            onImportJson = onImportJson,
            onDismiss = { showMenuSheet = false }
        )

        // Liquid Glass About Project Sheet
        AboutSheet(
            visible = showAboutSheet,
            hazeState = hazeState,
            onDismiss = { showAboutSheet = false }
        )

        // Liquid Glass In-App OTA Update Sheet (GitHub Releases)
        AppUpdateSheet(
            state = updateState,
            hazeState = hazeState,
            onUpdateClick = { info ->
                AppUpdateManager.startDownloadAndInstall(homeContext, info)
            },
            onDismiss = { AppUpdateManager.dismissUpdate() }
        )
    }
}

@Composable
private fun TopFrostedHeader(
    hazeState: HazeState,
    learnedCount: Int,
    totalCount: Int,
    showChemButton: Boolean,
    showPhysicsConstantsButton: Boolean,
    showSiButton: Boolean,
    showHistoryCompareButton: Boolean,
    showBlitzButton: Boolean,
    onOpenChemSheet: () -> Unit,
    onOpenPhysicsConstantsSheet: () -> Unit,
    onOpenSiSheet: () -> Unit,
    onOpenHistoryCompare: () -> Unit,
    onOpenBlitz: () -> Unit,
    onOpenAiSheet: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenAbout: () -> Unit,
    selectedTab: BottomTab,
    topicFilter: TopicFilter,
    formulaFilter: FormulaFilter,
    dateFilter: DateChapterFilter,
    onSelectTopicFilter: (TopicFilter) -> Unit,
    onSelectFormulaFilter: (FormulaFilter) -> Unit,
    onSelectDateFilter: (DateChapterFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    FrostedGlassContainer(
        hazeState = hazeState,
        shape = RoundedCornerShape(0.dp),
        drawBorder = false,
        tintAlpha = 0.72f,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            // Header row: YouStudy on left, scrollable compact action pills + AI + progress/menu pill on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "YouStudy",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                ) {
                    if (showChemButton) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .squishClickable(onClick = onOpenChemSheet)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = "Химический справочник",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Таблицы",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    if (showPhysicsConstantsButton) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .squishClickable(onClick = onOpenPhysicsConstantsSheet)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TableChart,
                                    contentDescription = "Справочник табличных констант",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Таблицы",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    if (showSiButton) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .squishClickable(onClick = onOpenSiSheet)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Конвертер единиц СИ",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "СИ",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    if (showHistoryCompareButton) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .squishClickable(onClick = onOpenHistoryCompare)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                    contentDescription = "Сравнить правителей и эпохи",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Сравнить",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    if (showBlitzButton) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .squishClickable(onClick = onOpenBlitz)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Блиц-тест",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Блиц",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    // Local AI button in main screen header
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .squishClickable(onClick = onOpenAiSheet)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Локальный ИИ",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ИИ",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .squishClickable(onClick = onOpenMenu)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$learnedCount/$totalCount",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Меню и прогресс",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Info icon pinned to the top-right corner of HomeScreen header
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .squishClickable(onClick = onOpenAbout)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "О проекте",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Horizontal pill tabs directly beneath the header (YouGram folder-tabs geometry)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedTab) {
                    BottomTab.TOPICS -> {
                        items(TopicFilter.entries, key = { it.name }) { filter ->
                            FilterPillChip(
                                label = filter.label,
                                selected = filter == topicFilter,
                                onClick = { onSelectTopicFilter(filter) }
                            )
                        }
                    }

                    BottomTab.FORMULAS -> {
                        items(FormulaFilter.entries, key = { it.name }) { filter ->
                            FilterPillChip(
                                label = filter.label,
                                selected = filter == formulaFilter,
                                onClick = { onSelectFormulaFilter(filter) }
                            )
                        }
                    }

                    BottomTab.DATES -> {
                        items(DateChapterFilter.entries, key = { it.name }) { filter ->
                            FilterPillChip(
                                label = filter.label,
                                selected = filter == dateFilter,
                                onClick = { onSelectDateFilter(filter) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        GraphiteInactivePill
    }
    val textColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .squishClickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ParagraphListRow(
    paragraph: Paragraph,
    isLearned: Boolean,
    isFavorite: Boolean,
    showSubjectTag: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeCount = if (paragraph.subject == "История") {
        paragraph.dates.size + paragraph.definitions.size
    } else {
        paragraph.formulas.size + paragraph.definitions.size
    }
    val teaser = remember(paragraph.id) { paragraphTeaser(paragraph) }
    val isFormulaTeaser = paragraph.formulas.isNotEmpty()

    GraphiteCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: 44.dp circular tinted avatar badge (§1, §2...) with Shared Element transition
            with(sharedTransitionScope) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "badge_${paragraph.id}"),
                            animatedVisibilityScope = animatedVisibilityScope,
                            boundsTransform = { _, _ ->
                                spring(dampingRatio = 0.82f, stiffness = 350f)
                            }
                        )
                        .size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "§${paragraph.paragraphNumber}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (paragraph.paragraphNumber >= 10) 13.sp else 14.sp
                            ),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(13.dp))

            // Center: bold title + muted teaser line
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "В избранном",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    with(sharedTransitionScope) {
                        Text(
                            text = paragraph.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.sharedBounds(
                                sharedContentState = rememberSharedContentState(key = "title_${paragraph.id}"),
                                animatedVisibilityScope = animatedVisibilityScope,
                                boundsTransform = { _, _ ->
                                    spring(dampingRatio = 0.82f, stiffness = 350f)
                                }
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = teaser,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = if (isFormulaTeaser) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                        fontSize = if (isFormulaTeaser) 12.5.sp else 13.5.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right: optional subtle subject tag + compact counter pill or learned checkmark
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (showSubjectTag) {
                    Text(
                        text = paragraph.subject,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                }

                if (isLearned) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Выучено",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = badgeCount.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormulaReferenceCard(
    entry: FormulaEntry,
    onCalculateClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    GraphiteCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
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
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${entry.paragraph.subject} • §${entry.paragraph.paragraphNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .squishClickable(onClick = onCalculateClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = "Рассчитать",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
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

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            clipboard.setText(AnnotatedString(entry.item.formula))
                            Toast.makeText(context, "Формула скопирована", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Копировать формулу",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = entry.item.formula,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = entry.item.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BottomFloatingBar(
    hazeState: HazeState,
    selectedTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left: Single floating frosted capsule with inner active pill (YouGram style)
        FrostedGlassContainer(
            hazeState = hazeState,
            shape = RoundedCornerShape(50),
            tintAlpha = 0.72f,
            modifier = Modifier
                .weight(1f)
                .height(62.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BottomTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val icon = bottomTabIcon(tab)
                    val tabWeight by animateFloatAsState(
                        targetValue = if (isSelected) 1.55f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = 380f
                        ),
                        label = "bottom_tab_weight"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(tabWeight)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                }
                            )
                            .squishClickable { onSelectTab(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                                },
                                modifier = Modifier.size(22.dp)
                            )
                            if (isSelected) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right: Separate circular frosted glass Search button (exact YouGram bottom-right loupe)
        FrostedGlassContainer(
            hazeState = hazeState,
            shape = CircleShape,
            tintAlpha = 0.72f,
            onClick = onSearchClick,
            modifier = Modifier.size(62.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Поиск",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }
}

@Composable
private fun ReviewTodayCard(
    candidates: List<ReviewCandidate>,
    onParagraphClick: (String) -> Unit,
    onStartBlitzClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mistakeCount = candidates.count { it.reason == ReviewReason.BLITZ_MISTAKE }
    val spacedCount = candidates.count { it.reason == ReviewReason.SPACED_INTERVAL }
    val subtitleText = when {
        mistakeCount > 0 && spacedCount > 0 -> "$mistakeCount с ошибками · $spacedCount старше 3 дн."
        mistakeCount > 0 -> "Есть ошибки в недавнем блиц-тесте"
        else -> "Пройдены более 3 дней назад"
    }

    GraphiteCard(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.34f),
        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.34f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Повторить сегодня",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = candidates.size.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .squishClickable(onClick = onStartBlitzClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Повторить в блице",
                            tint = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Блиц",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onTertiary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(candidates, key = { it.paragraph.id }) { item ->
                    val isMistake = item.reason == ReviewReason.BLITZ_MISTAKE
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isMistake) {
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.40f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            }
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .squishClickable { onParagraphClick(item.paragraph.id) }
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(min = 132.dp, max = 188.dp)
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "§${item.paragraph.paragraphNumber}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isMistake) "Ошибка" else "> 3 дн.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMistake) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = item.paragraph.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    title: String,
    subtitle: String
) {
    GraphiteCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun bottomTabIcon(tab: BottomTab): ImageVector = when (tab) {
    BottomTab.TOPICS -> Icons.AutoMirrored.Rounded.MenuBook
    BottomTab.FORMULAS -> Icons.Rounded.Functions
    BottomTab.DATES -> Icons.Rounded.CalendarMonth
}
