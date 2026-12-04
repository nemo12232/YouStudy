package ru.shpargalka.grade8

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.shpargalka.grade8.data.updater.AppUpdateManager
import ru.shpargalka.grade8.ui.ShpargalkaViewModel
import ru.shpargalka.grade8.ui.screens.HomeScreen
import ru.shpargalka.grade8.ui.screens.ParagraphScreen
import ru.shpargalka.grade8.ui.theme.YouStudyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            YouStudyTheme {
                YouStudyApp()
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun YouStudyApp(
    viewModel: ShpargalkaViewModel = viewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AppUpdateManager.checkForUpdatesOnLaunch(context, BuildConfig.VERSION_NAME)
    }
    val offsetSpring = remember {
        spring<IntOffset>(dampingRatio = 0.82f, stiffness = 350f)
    }
    val floatSpring = remember {
        spring<Float>(dampingRatio = 0.82f, stiffness = 350f)
    }

    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = "home",
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = offsetSpring
                ) + scaleIn(
                    initialScale = 0.96f,
                    animationSpec = floatSpring
                ) + fadeIn(animationSpec = floatSpring)
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    targetOffset = { it / 4 },
                    animationSpec = offsetSpring
                ) + scaleOut(
                    targetScale = 0.96f,
                    animationSpec = floatSpring
                ) + fadeOut(animationSpec = floatSpring)
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    initialOffset = { it / 4 },
                    animationSpec = offsetSpring
                ) + scaleIn(
                    initialScale = 0.96f,
                    animationSpec = floatSpring
                ) + fadeIn(animationSpec = floatSpring)
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = offsetSpring
                ) + scaleOut(
                    targetScale = 0.96f,
                    animationSpec = floatSpring
                ) + fadeOut(animationSpec = floatSpring)
            }
        ) {
            composable("home") {
                HomeScreen(
                    uiState = uiState,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this,
                    onSelectTab = viewModel::selectTab,
                    onSelectTopicFilter = viewModel::selectTopicFilter,
                    onSelectFormulaFilter = viewModel::selectFormulaFilter,
                    onSelectDateFilter = viewModel::selectDateFilter,
                    onOpenSearch = viewModel::openSearch,
                    onCloseSearch = viewModel::closeSearch,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onParagraphClick = { paragraphId ->
                        navController.navigate("paragraph/$paragraphId")
                    },
                    onBlitzCompleted = viewModel::recordBlitzResult,
                    onExportJson = viewModel::exportBackupJson,
                    onImportJson = viewModel::importBackupJson
                )
            }

            composable(
                route = "paragraph/{paragraphId}",
                arguments = listOf(navArgument("paragraphId") { type = NavType.StringType })
            ) { backStackEntry ->
                val paragraphId = backStackEntry.arguments?.getString("paragraphId").orEmpty()
                val siblingParagraphs = remember(paragraphId, uiState.paragraphs) {
                    viewModel.siblingsForParagraph(paragraphId)
                }

                ParagraphScreen(
                    siblingParagraphs = siblingParagraphs,
                    initialParagraphId = paragraphId,
                    allParagraphs = uiState.paragraphs,
                    learnedIds = uiState.learnedIds,
                    favoriteIds = uiState.favoriteIds,
                    personalNotes = uiState.personalNotes,
                    quizState = uiState.quizState,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this,
                    onBackClick = {
                        viewModel.closeQuiz()
                        navController.popBackStack()
                    },
                    onCurrentParagraphChanged = { activeId ->
                        viewModel.markLastOpened(activeId)
                    },
                    onNavigateToParagraph = { targetId ->
                        if (targetId != paragraphId) {
                            viewModel.closeQuiz()
                            navController.navigate("paragraph/$targetId") {
                                popUpTo("home") { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    },
                    onToggleLearned = viewModel::toggleLearned,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onSavePersonalNote = viewModel::savePersonalNote,
                    onBlitzCompleted = viewModel::recordBlitzResult,
                    onStartQuiz = viewModel::startParagraphQuiz,
                    onFlipQuizCard = viewModel::flipQuizCard,
                    onAnswerQuizCard = viewModel::answerQuizCard,
                    onRetryQuizMistakes = viewModel::retryQuizMistakes,
                    onRestartQuiz = viewModel::restartParagraphQuiz,
                    onMarkLearnedAndCloseQuiz = { activeId ->
                        viewModel.markLearned(activeId)
                        viewModel.closeQuiz()
                    },
                    onCloseQuiz = viewModel::closeQuiz
                )
            }
        }
    }
}
