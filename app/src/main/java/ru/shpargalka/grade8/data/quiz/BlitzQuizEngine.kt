package ru.shpargalka.grade8.data.quiz

import ru.shpargalka.grade8.data.model.Paragraph
import kotlin.math.abs

enum class BlitzQuestionType(val promptHeader: String) {
    DEFINITION("Выбери определение термина"),
    FORMULA("Какая формула соответствует величине?"),
    DATE("Что произошло в этом году?")
}

data class BlitzQuestion(
    val id: String,
    val paragraphId: String,
    val paragraphNumber: Int,
    val subject: String,
    val type: BlitzQuestionType,
    val stimulus: String,
    val useMonoStimulus: Boolean,
    val useMonoOptions: Boolean,
    val options: List<String>,
    val correctIndex: Int
)

data class BlitzMistake(
    val question: BlitzQuestion,
    val chosenAnswer: String? // null if time ran out
)

data class BlitzQuizScope(
    val title: String,
    val targetParagraphs: List<Paragraph>,
    val allParagraphs: List<Paragraph>,
    val showParagraphPicker: Boolean = false
)

object BlitzQuizEngine {

    const val QUESTIONS_PER_BLITZ = 5
    const val SECONDS_PER_QUESTION = 15

    /**
     * Generates up to 5 multiple-choice questions alternating between definition, formula, and date
     * question types. Each question has 1 correct answer and 3 plausible distractors sampled from
     * neighboring paragraphs of the same subject.
     */
    fun generate(
        targetParagraphs: List<Paragraph>,
        allParagraphs: List<Paragraph>,
        count: Int = QUESTIONS_PER_BLITZ
    ): List<BlitzQuestion> {
        if (targetParagraphs.isEmpty()) return emptyList()

        val bySubject = allParagraphs.groupBy { it.subject }

        val defCandidates = mutableListOf<BlitzQuestion>()
        val formulaCandidates = mutableListOf<BlitzQuestion>()
        val dateCandidates = mutableListOf<BlitzQuestion>()

        for (p in targetParagraphs) {
            val sameSubject = bySubject[p.subject].orEmpty()
            // Sort other paragraphs by proximity to p.paragraphNumber so distractors come from neighboring topics
            val neighbors = sameSubject
                .filter { it.id != p.id }
                .sortedBy { abs(it.paragraphNumber - p.paragraphNumber) }
            val fallbackPool = allParagraphs.filter { it.id != p.id }

            // 1. Definition questions
            p.definitions.forEachIndexed { idx, def ->
                val correct = shortenOption(def.description)
                val distractors = pickDistractors(
                    correct = correct,
                    primaryPool = neighbors.flatMap { it.definitions }.map { shortenOption(it.description) },
                    secondaryPool = sameSubject.flatMap { it.definitions }.map { shortenOption(it.description) } +
                        fallbackPool.flatMap { it.definitions }.map { shortenOption(it.description) }
                )
                if (distractors.size == 3) {
                    val opts = (distractors + correct).shuffled()
                    defCandidates += BlitzQuestion(
                        id = "${p.id}_bdef_$idx",
                        paragraphId = p.id,
                        paragraphNumber = p.paragraphNumber,
                        subject = p.subject,
                        type = BlitzQuestionType.DEFINITION,
                        stimulus = def.term,
                        useMonoStimulus = false,
                        useMonoOptions = false,
                        options = opts,
                        correctIndex = opts.indexOf(correct)
                    )
                }
            }

            // 2. Formula questions (Physics / Chemistry)
            p.formulas.forEachIndexed { idx, f ->
                val correct = f.formula.trim()
                val distractors = pickDistractors(
                    correct = correct,
                    primaryPool = neighbors.flatMap { it.formulas }.map { it.formula.trim() },
                    secondaryPool = sameSubject.flatMap { it.formulas }.map { it.formula.trim() } +
                        fallbackPool.flatMap { it.formulas }.map { it.formula.trim() }
                )
                if (distractors.size == 3) {
                    val opts = (distractors + correct).shuffled()
                    formulaCandidates += BlitzQuestion(
                        id = "${p.id}_bform_$idx",
                        paragraphId = p.id,
                        paragraphNumber = p.paragraphNumber,
                        subject = p.subject,
                        type = BlitzQuestionType.FORMULA,
                        stimulus = shortenStimulus(f.explanation),
                        useMonoStimulus = false,
                        useMonoOptions = true,
                        options = opts,
                        correctIndex = opts.indexOf(correct)
                    )
                }
            }

            // 3. Date questions (History)
            p.dates.forEachIndexed { idx, dt ->
                val correct = shortenOption(dt.event)
                val distractors = pickDistractors(
                    correct = correct,
                    primaryPool = neighbors.flatMap { it.dates }.map { shortenOption(it.event) },
                    secondaryPool = sameSubject.flatMap { it.dates }.map { shortenOption(it.event) }
                )
                if (distractors.size == 3) {
                    val opts = (distractors + correct).shuffled()
                    dateCandidates += BlitzQuestion(
                        id = "${p.id}_bdate_$idx",
                        paragraphId = p.id,
                        paragraphNumber = p.paragraphNumber,
                        subject = p.subject,
                        type = BlitzQuestionType.DATE,
                        stimulus = dt.year,
                        useMonoStimulus = true,
                        useMonoOptions = false,
                        options = opts,
                        correctIndex = opts.indexOf(correct)
                    )
                }
            }
        }

        // Interleave question types (round-robin) so the blitz alternates nicely between types
        val queues = listOf(
            defCandidates.shuffled().toMutableList(),
            formulaCandidates.shuffled().toMutableList(),
            dateCandidates.shuffled().toMutableList()
        ).filter { it.isNotEmpty() }.shuffled()

        val result = mutableListOf<BlitzQuestion>()
        var madeProgress = true
        while (result.size < count && madeProgress) {
            madeProgress = false
            for (q in queues) {
                if (result.size >= count) break
                if (q.isNotEmpty()) {
                    result += q.removeAt(0)
                    madeProgress = true
                }
            }
        }
        return result
    }

    fun calculateSchoolGrade(correct: Int, total: Int): Int {
        if (total <= 0) return 2
        val ratio = correct.toDouble() / total.toDouble()
        return when {
            ratio >= 0.90 -> 5
            ratio >= 0.70 -> 4
            ratio >= 0.50 -> 3
            else -> 2
        }
    }

    /**
     * Extracts the earliest 4-digit year for clean chronological timeline sorting.
     */
    fun extractSortYear(yearStr: String): Int {
        val match = Regex("\\d{4}").find(yearStr)
        return match?.value?.toIntOrNull() ?: 9999
    }

    private fun pickDistractors(
        correct: String,
        primaryPool: List<String>,
        secondaryPool: List<String>
    ): List<String> {
        val picked = linkedSetOf<String>()
        // Prioritize nearby paragraphs (top 24 shuffled for variety while staying close in topic)
        val nearbySample = primaryPool
            .asSequence()
            .filter { it.isNotBlank() && !it.equals(correct, ignoreCase = true) }
            .distinct()
            .take(24)
            .toList()
            .shuffled()

        for (candidate in nearbySample) {
            if (picked.size >= 3) break
            picked += candidate
        }

        if (picked.size < 3) {
            for (candidate in secondaryPool.shuffled()) {
                if (picked.size >= 3) break
                if (candidate.isNotBlank() && !candidate.equals(correct, ignoreCase = true)) {
                    picked += candidate
                }
            }
        }
        return picked.toList()
    }

    private fun shortenOption(text: String): String {
        val trimmed = text.trim()
        return if (trimmed.length <= 135) trimmed else trimmed.take(132).substringBeforeLast(' ') + "…"
    }

    private fun shortenStimulus(text: String): String {
        val trimmed = text.trim()
        return if (trimmed.length <= 180) trimmed else trimmed.take(176).substringBeforeLast(' ') + "…"
    }
}
