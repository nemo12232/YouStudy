package ru.shpargalka.grade8.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.shpargalka.grade8.data.model.DateItem
import ru.shpargalka.grade8.data.model.FormulaItem
import ru.shpargalka.grade8.data.model.Paragraph
import ru.shpargalka.grade8.data.model.ProgressBackup
import ru.shpargalka.grade8.data.model.ReviewCandidate
import ru.shpargalka.grade8.data.model.SpacedRepetitionEngine
import ru.shpargalka.grade8.data.quiz.BlitzQuizEngine
import ru.shpargalka.grade8.data.repository.ContentRepository
import ru.shpargalka.grade8.data.storage.ProgressStore

enum class BottomTab(val label: String) {
    TOPICS("Темы"),
    FORMULAS("Формулы"),
    DATES("Даты")
}

enum class TopicFilter(val label: String) {
    ALL("Все"),
    PHYSICS("Физика"),
    CHEMISTRY("Химия"),
    HISTORY("История"),
    TO_LEARN("Выучить"),
    FAVORITES("Избранное")
}

enum class FormulaFilter(val label: String) {
    ALL("Все"),
    PHYSICS("Физика"),
    CHEMISTRY("Химия")
}

enum class DateChapterFilter(val label: String, val range: IntRange) {
    ALL("Все эпохи", 1..99),
    PETER("Пётр I", 1..18),
    PALACE("Перевороты", 19..22),
    CATHERINE("Екатерина II и Павел I", 23..40),
    CULTURE("Культура XVIII в.", 41..45),
    ALEXANDER("Александр I", 46..54)
}

enum class FlashcardKind(val label: String) {
    DEFINITION("Термин"),
    FORMULA("Формула"),
    DATE("Дата")
}

data class Flashcard(
    val id: String,
    val paragraphId: String,
    val subject: String,
    val paragraphNumber: Int,
    val kind: FlashcardKind,
    val prompt: String,
    val answer: String,
    val useMonoPrompt: Boolean
)

data class QuizState(
    val isOpen: Boolean = false,
    val paragraphId: String = "",
    val paragraphNumber: Int = 0,
    val subject: String = "",
    val paragraphTitle: String = "",
    val cards: List<Flashcard> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val knownCount: Int = 0,
    val mistakes: List<Flashcard> = emptyList()
) {
    val isFinished: Boolean
        get() = cards.isNotEmpty() && currentIndex >= cards.size

    val currentCard: Flashcard?
        get() = cards.getOrNull(currentIndex)
}

data class FormulaEntry(
    val paragraph: Paragraph,
    val item: FormulaItem
)

data class DateEntry(
    val paragraph: Paragraph,
    val item: DateItem
)

data class SearchHit(
    val paragraph: Paragraph,
    val matchReason: String,
    val highlightSnippet: String
)

data class AppUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val paragraphs: List<Paragraph> = emptyList(),
    val learnedIds: Set<String> = emptySet(),
    val learnedTimestamps: Map<String, Long> = emptyMap(),
    val favoriteIds: Set<String> = emptySet(),
    val blitzMistakeIds: Set<String> = emptySet(),
    val personalNotes: Map<String, String> = emptyMap(),
    val lastOpenedId: String? = null,
    val selectedTab: BottomTab = BottomTab.TOPICS,
    val topicFilter: TopicFilter = TopicFilter.ALL,
    val formulaFilter: FormulaFilter = FormulaFilter.ALL,
    val dateFilter: DateChapterFilter = DateChapterFilter.ALL,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<SearchHit> = emptyList(),
    val quizState: QuizState = QuizState()
) {
    val lastOpenedParagraph: Paragraph?
        get() = lastOpenedId?.let { id -> paragraphs.firstOrNull { it.id == id } }

    val dueForReview: List<ReviewCandidate>
        get() = SpacedRepetitionEngine.findDueForReview(
            paragraphs = paragraphs,
            learnedIds = learnedIds,
            learnedTimestamps = learnedTimestamps,
            blitzMistakeIds = blitzMistakeIds,
            nowMillis = System.currentTimeMillis()
        )

    val filteredParagraphs: List<Paragraph>
        get() = when (topicFilter) {
            TopicFilter.ALL -> paragraphs
            TopicFilter.PHYSICS -> paragraphs.filter { it.subject == "Физика" }
            TopicFilter.CHEMISTRY -> paragraphs.filter { it.subject == "Химия" }
            TopicFilter.HISTORY -> paragraphs.filter { it.subject == "История" }
            TopicFilter.TO_LEARN -> paragraphs.filter { it.id !in learnedIds }
            TopicFilter.FAVORITES -> paragraphs.filter { it.id in favoriteIds }
        }

    val filteredFormulas: List<FormulaEntry>
        get() = paragraphs
            .asSequence()
            .filter {
                when (formulaFilter) {
                    FormulaFilter.ALL -> it.formulas.isNotEmpty()
                    FormulaFilter.PHYSICS -> it.subject == "Физика" && it.formulas.isNotEmpty()
                    FormulaFilter.CHEMISTRY -> it.subject == "Химия" && it.formulas.isNotEmpty()
                }
            }
            .flatMap { p -> p.formulas.map { FormulaEntry(p, it) } }
            .toList()

    val filteredDates: List<DateEntry>
        get() = paragraphs
            .asSequence()
            .filter { it.subject == "История" && it.paragraphNumber in dateFilter.range }
            .flatMap { p -> p.dates.map { DateEntry(p, it) } }
            .sortedWith(
                compareBy<DateEntry> { BlitzQuizEngine.extractSortYear(it.item.year) }
                    .thenBy { it.paragraph.paragraphNumber }
            )
            .toList()
}

private val subjectOrder = mapOf(
    "Физика" to 0,
    "Химия" to 1,
    "История" to 2
)

class ShpargalkaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ContentRepository(application.applicationContext)
    private val progressStore = ProgressStore(application.applicationContext)

    private val _paragraphs = MutableStateFlow<List<Paragraph>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _selectedTab = MutableStateFlow(BottomTab.TOPICS)
    private val _topicFilter = MutableStateFlow(TopicFilter.ALL)
    private val _formulaFilter = MutableStateFlow(FormulaFilter.ALL)
    private val _dateFilter = MutableStateFlow(DateChapterFilter.ALL)
    private val _isSearchOpen = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _quizState = MutableStateFlow(QuizState())

    private val navFilterFlow = combine(
        _selectedTab,
        _topicFilter,
        _formulaFilter,
        _dateFilter
    ) { tab, topic, formula, date ->
        NavFilterState(tab, topic, formula, date)
    }

    private val coreProgressFlow = combine(
        progressStore.learnedIdsFlow,
        progressStore.learnedTimestampsFlow,
        progressStore.favoriteIdsFlow
    ) { learned, timestamps, favs ->
        Triple(learned, timestamps, favs)
    }

    private val extendedProgressFlow = combine(
        progressStore.blitzMistakeIdsFlow,
        progressStore.personalNotesFlow,
        progressStore.lastOpenedIdFlow
    ) { mistakes, notes, lastOpened ->
        ExtendedProgressState(mistakes, notes, lastOpened)
    }

    private val userProgressFlow = combine(
        coreProgressFlow,
        extendedProgressFlow
    ) { core, ext ->
        UserProgressBundle(
            learnedIds = core.first,
            learnedTimestamps = core.second,
            favoriteIds = core.third,
            blitzMistakeIds = ext.blitzMistakeIds,
            personalNotes = ext.personalNotes,
            lastOpenedId = ext.lastOpenedId
        )
    }

    private val overlaysFlow = combine(
        _isSearchOpen,
        _searchQuery,
        _quizState
    ) { searchOpen, query, quiz ->
        OverlayState(searchOpen, query, quiz)
    }

    val uiState: StateFlow<AppUiState> = combine(
        _isLoading,
        _errorMessage,
        _paragraphs,
        userProgressFlow,
        navFilterFlow,
        overlaysFlow
    ) { values ->
        val isLoading = values[0] as Boolean
        val error = values[1] as String?
        @Suppress("UNCHECKED_CAST")
        val paragraphs = values[2] as List<Paragraph>
        val progress = values[3] as UserProgressBundle
        val nav = values[4] as NavFilterState
        val overlays = values[5] as OverlayState

        val trimmed = overlays.searchQuery.trim()
        val hits = if (trimmed.isEmpty()) {
            emptyList()
        } else {
            paragraphs.mapNotNull { paragraph -> findSearchHit(paragraph, trimmed) }
        }

        AppUiState(
            isLoading = isLoading,
            errorMessage = error,
            paragraphs = paragraphs,
            learnedIds = progress.learnedIds,
            learnedTimestamps = progress.learnedTimestamps,
            favoriteIds = progress.favoriteIds,
            blitzMistakeIds = progress.blitzMistakeIds,
            personalNotes = progress.personalNotes,
            lastOpenedId = progress.lastOpenedId,
            selectedTab = nav.tab,
            topicFilter = nav.topicFilter,
            formulaFilter = nav.formulaFilter,
            dateFilter = nav.dateFilter,
            isSearchOpen = overlays.isSearchOpen,
            searchQuery = overlays.searchQuery,
            searchResults = hits,
            quizState = overlays.quizState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState()
    )

    init {
        viewModelScope.launch {
            runCatching { repository.loadParagraphs() }
                .onSuccess { list ->
                    _paragraphs.value = list.sortedWith(
                        compareBy<Paragraph> { subjectOrder[it.subject] ?: 99 }
                            .thenBy { it.paragraphNumber }
                    )
                    _isLoading.value = false
                }
                .onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "Не удалось загрузить content.json"
                    _isLoading.value = false
                }
        }
    }

    fun selectTab(tab: BottomTab) {
        _selectedTab.value = tab
    }

    fun selectTopicFilter(filter: TopicFilter) {
        _topicFilter.value = filter
    }

    fun selectFormulaFilter(filter: FormulaFilter) {
        _formulaFilter.value = filter
    }

    fun selectDateFilter(filter: DateChapterFilter) {
        _dateFilter.value = filter
    }

    fun openSearch() {
        _isSearchOpen.value = true
    }

    fun closeSearch() {
        _isSearchOpen.value = false
        _searchQuery.value = ""
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun toggleLearned(paragraphId: String) {
        viewModelScope.launch {
            progressStore.toggleLearned(paragraphId)
        }
    }

    fun markLearned(paragraphId: String) {
        viewModelScope.launch {
            progressStore.markLearned(paragraphId)
        }
    }

    fun toggleFavorite(paragraphId: String) {
        viewModelScope.launch {
            progressStore.toggleFavorite(paragraphId)
        }
    }

    fun markLastOpened(paragraphId: String) {
        viewModelScope.launch {
            progressStore.setLastOpened(paragraphId)
        }
    }

    fun savePersonalNote(paragraphId: String, note: String) {
        viewModelScope.launch {
            progressStore.savePersonalNote(paragraphId, note)
        }
    }

    fun recordBlitzResult(testedParagraphIds: Set<String>, mistakeParagraphIds: Set<String>) {
        viewModelScope.launch {
            progressStore.recordBlitzResult(testedParagraphIds, mistakeParagraphIds)
        }
    }

    suspend fun exportBackupJson(): String = progressStore.exportBackupJson()

    suspend fun importBackupJson(rawJson: String): Result<ProgressBackup> =
        progressStore.importBackupJson(rawJson)

    fun startParagraphQuiz(paragraphId: String) {
        val p = _paragraphs.value.firstOrNull { it.id == paragraphId } ?: return
        val deck = buildList {
            p.definitions.forEachIndexed { idx, d ->
                add(
                    Flashcard(
                        id = "${p.id}_def_$idx",
                        paragraphId = p.id,
                        subject = p.subject,
                        paragraphNumber = p.paragraphNumber,
                        kind = FlashcardKind.DEFINITION,
                        prompt = d.term,
                        answer = d.description,
                        useMonoPrompt = false
                    )
                )
            }
            p.formulas.forEachIndexed { idx, f ->
                add(
                    Flashcard(
                        id = "${p.id}_form_$idx",
                        paragraphId = p.id,
                        subject = p.subject,
                        paragraphNumber = p.paragraphNumber,
                        kind = FlashcardKind.FORMULA,
                        prompt = f.formula,
                        answer = f.explanation,
                        useMonoPrompt = true
                    )
                )
            }
            p.dates.forEachIndexed { idx, dt ->
                add(
                    Flashcard(
                        id = "${p.id}_date_$idx",
                        paragraphId = p.id,
                        subject = p.subject,
                        paragraphNumber = p.paragraphNumber,
                        kind = FlashcardKind.DATE,
                        prompt = dt.year,
                        answer = dt.event,
                        useMonoPrompt = true
                    )
                )
            }
        }.shuffled()

        _quizState.value = QuizState(
            isOpen = true,
            paragraphId = p.id,
            paragraphNumber = p.paragraphNumber,
            subject = p.subject,
            paragraphTitle = p.title,
            cards = deck,
            currentIndex = 0,
            isFlipped = false,
            knownCount = 0,
            mistakes = emptyList()
        )
    }

    fun restartParagraphQuiz() {
        val pid = _quizState.value.paragraphId
        if (pid.isNotEmpty()) {
            startParagraphQuiz(pid)
        }
    }

    fun flipQuizCard() {
        val current = _quizState.value
        if (!current.isFinished) {
            _quizState.value = current.copy(isFlipped = !current.isFlipped)
        }
    }

    fun answerQuizCard(known: Boolean) {
        val current = _quizState.value
        val card = current.currentCard ?: return
        _quizState.value = current.copy(
            currentIndex = current.currentIndex + 1,
            isFlipped = false,
            knownCount = if (known) current.knownCount + 1 else current.knownCount,
            mistakes = if (known) current.mistakes else current.mistakes + card
        )
    }

    fun retryQuizMistakes() {
        val current = _quizState.value
        if (current.mistakes.isEmpty()) return
        _quizState.value = current.copy(
            cards = current.mistakes.shuffled(),
            currentIndex = 0,
            isFlipped = false,
            knownCount = 0,
            mistakes = emptyList()
        )
    }

    fun closeQuiz() {
        _quizState.value = _quizState.value.copy(isOpen = false)
    }

    fun siblingsForParagraph(paragraphId: String): List<Paragraph> {
        val current = _paragraphs.value.firstOrNull { it.id == paragraphId } ?: return emptyList()
        return _paragraphs.value
            .filter { it.subject == current.subject }
            .sortedBy { it.paragraphNumber }
    }

    private fun findSearchHit(p: Paragraph, query: String): SearchHit? {
        if (p.title.contains(query, ignoreCase = true) ||
            "§ ${p.paragraphNumber}".contains(query, ignoreCase = true) ||
            "§${p.paragraphNumber}".contains(query, ignoreCase = true)
        ) {
            return SearchHit(p, "Тема", paragraphTeaser(p))
        }

        val defMatch = p.definitions.firstOrNull {
            it.term.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
        }
        if (defMatch != null) {
            return SearchHit(p, "Термин", "${defMatch.term} — ${defMatch.description}")
        }

        val formulaMatch = p.formulas.firstOrNull {
            it.formula.contains(query, ignoreCase = true) ||
                it.explanation.contains(query, ignoreCase = true)
        }
        if (formulaMatch != null) {
            return SearchHit(p, "Формула", "${formulaMatch.formula} • ${formulaMatch.explanation}")
        }

        val dateMatch = p.dates.firstOrNull {
            it.year.contains(query, ignoreCase = true) ||
                it.event.contains(query, ignoreCase = true)
        }
        if (dateMatch != null) {
            return SearchHit(p, "Дата", "${dateMatch.year} — ${dateMatch.event}")
        }

        val summaryMatch = p.summary.firstOrNull { it.contains(query, ignoreCase = true) }
        if (summaryMatch != null) {
            return SearchHit(p, "Конспект", summaryMatch)
        }

        val tipMatch = p.examTips.firstOrNull { it.contains(query, ignoreCase = true) }
        if (tipMatch != null) {
            return SearchHit(p, "К самостоятельной", tipMatch)
        }

        return null
    }
}

private data class NavFilterState(
    val tab: BottomTab,
    val topicFilter: TopicFilter,
    val formulaFilter: FormulaFilter,
    val dateFilter: DateChapterFilter
)

private data class ExtendedProgressState(
    val blitzMistakeIds: Set<String>,
    val personalNotes: Map<String, String>,
    val lastOpenedId: String?
)

private data class UserProgressBundle(
    val learnedIds: Set<String>,
    val learnedTimestamps: Map<String, Long>,
    val favoriteIds: Set<String>,
    val blitzMistakeIds: Set<String>,
    val personalNotes: Map<String, String>,
    val lastOpenedId: String?
)

private data class OverlayState(
    val isSearchOpen: Boolean,
    val searchQuery: String,
    val quizState: QuizState
)

fun paragraphTeaser(p: Paragraph): String {
    p.formulas.firstOrNull()?.let { return it.formula }
    p.dates.firstOrNull()?.let { return "${it.year} — ${it.event}" }
    p.definitions.firstOrNull()?.let { return "${it.term}: ${it.description}" }
    return p.summary.firstOrNull().orEmpty()
}
