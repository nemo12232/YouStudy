package ru.shpargalka.grade8.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ProgressBackup(
    val version: Int = 1,
    val exportedAtMillis: Long = 0L,
    val learnedIds: Set<String> = emptySet(),
    val learnedTimestamps: Map<String, Long> = emptyMap(),
    val favoriteIds: Set<String> = emptySet(),
    val blitzMistakeIds: Set<String> = emptySet(),
    val personalNotes: Map<String, String> = emptyMap(),
    val lastOpenedId: String? = null
)

enum class ReviewReason(val label: String) {
    BLITZ_MISTAKE("Ошибки в блице"),
    SPACED_INTERVAL("Повторить (> 3 дн.)")
}

data class ReviewCandidate(
    val paragraph: Paragraph,
    val reason: ReviewReason
)

object SpacedRepetitionEngine {
    const val THREE_DAYS_MILLIS: Long = 3L * 24L * 60L * 60L * 1000L

    fun findDueForReview(
        paragraphs: List<Paragraph>,
        learnedIds: Set<String>,
        learnedTimestamps: Map<String, Long>,
        blitzMistakeIds: Set<String>,
        nowMillis: Long
    ): List<ReviewCandidate> {
        val result = mutableListOf<ReviewCandidate>()
        for (p in paragraphs) {
            when {
                p.id in blitzMistakeIds -> {
                    result += ReviewCandidate(p, ReviewReason.BLITZ_MISTAKE)
                }
                p.id in learnedIds -> {
                    val learnedAt = learnedTimestamps[p.id]
                    if (learnedAt != null && (nowMillis - learnedAt) >= THREE_DAYS_MILLIS) {
                        result += ReviewCandidate(p, ReviewReason.SPACED_INTERVAL)
                    }
                }
            }
        }
        return result
    }
}
