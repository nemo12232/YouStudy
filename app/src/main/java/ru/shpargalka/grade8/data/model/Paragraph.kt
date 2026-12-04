package ru.shpargalka.grade8.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Paragraph(
    val id: String,
    val subject: String,
    val paragraphNumber: Int,
    val title: String,
    val summary: List<String> = emptyList(),
    val definitions: List<DefinitionItem> = emptyList(),
    val formulas: List<FormulaItem> = emptyList(),
    val dates: List<DateItem> = emptyList(),
    val examTips: List<String> = emptyList()
)

@Serializable
data class DefinitionItem(
    val term: String,
    val description: String
)

@Serializable
data class FormulaItem(
    val formula: String,
    val explanation: String
)

@Serializable
data class DateItem(
    val year: String,
    val event: String
)

enum class SubjectType(val title: String, val subtitle: String) {
    PHYSICS("Физика", "Тепловые, электрические и магнитные явления"),
    CHEMISTRY("Химия", "Вещества, реакции, классы соединений и строение атома"),
    HISTORY("История", "История России XVIII — начала XIX века");

    companion object {
        fun fromTitle(title: String): SubjectType? =
            entries.firstOrNull { it.title.equals(title, ignoreCase = true) }
    }
}
