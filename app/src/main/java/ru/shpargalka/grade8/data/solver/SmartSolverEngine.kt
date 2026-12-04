package ru.shpargalka.grade8.data.solver

import ru.shpargalka.grade8.data.calculator.FormulaCalculatorEngine
import ru.shpargalka.grade8.data.chemistry.ChemistryMathEngine
import kotlin.math.abs

data class SubstanceConstants(
    val displayName: String,
    val keywords: List<String>,
    val c: Double? = null,           // Дж/(кг·°С)
    val lambda: Double? = null,      // Дж/кг (плавление)
    val lVapor: Double? = null,      // Дж/кг (парообразование)
    val qFuel: Double? = null,       // Дж/кг (сгорание)
    val density: Double? = null,     // кг/м³
    val resistivity: Double? = null  // Ом·мм²/м
)

data class SmartSolution(
    val title: String,
    val givenLines: List<String>,
    val siLines: List<String>,
    val formulaLine: String,
    val stepsLines: List<String>,
    val answerLine: String
) {
    fun toNotebookText(): String = buildString {
        appendLine("Дано:")
        givenLines.forEach { appendLine("  $it") }
        if (siLines.isNotEmpty()) {
            appendLine("СИ:")
            siLines.forEach { appendLine("  $it") }
        }
        appendLine("Формула:")
        appendLine("  $formulaLine")
        appendLine("Решение:")
        stepsLines.forEach { appendLine("  $it") }
        append("Ответ: $answerLine")
    }
}

object SmartSolverEngine {

    private val substances: List<SubstanceConstants> = listOf(
        SubstanceConstants("воды", listOf("вода", "воды", "воду", "водой", "h2o"), c = 4200.0, lVapor = 2.3e6, density = 1000.0),
        SubstanceConstants("льда", listOf("лёд", "лед", "льда", "льду"), c = 2100.0, lambda = 3.4e5, density = 900.0),
        SubstanceConstants("алюминия", listOf("алюминий", "алюминия", "алюминиев"), c = 920.0, lambda = 3.9e5, density = 2700.0, resistivity = 0.028),
        SubstanceConstants("меди", listOf("медь", "меди", "медн"), c = 400.0, lambda = 2.1e5, density = 8900.0, resistivity = 0.017),
        SubstanceConstants("железа", listOf("железо", "железа", "железн"), c = 460.0, lambda = 2.7e5, density = 7800.0, resistivity = 0.10),
        SubstanceConstants("стали", listOf("сталь", "стали", "стальн"), c = 500.0, density = 7800.0, resistivity = 0.12),
        SubstanceConstants("свинца", listOf("свинец", "свинца", "свинцов"), c = 140.0, lambda = 2.5e4, density = 11300.0, resistivity = 0.21),
        SubstanceConstants("серебра", listOf("серебро", "серебра", "серебрян"), c = 250.0, lambda = 8.7e4, density = 10500.0, resistivity = 0.016),
        SubstanceConstants("нихрома", listOf("нихром", "нихрома", "нихромов"), density = 8400.0, resistivity = 1.1),
        SubstanceConstants("вольфрама", listOf("вольфрам", "вольфрама", "вольфрамов"), c = 140.0, density = 19300.0, resistivity = 0.055),
        SubstanceConstants("спирта", listOf("спирт", "спирта"), c = 2500.0, lVapor = 9.0e5, qFuel = 2.7e7, density = 800.0),
        SubstanceConstants("бензина", listOf("бензин", "бензина"), qFuel = 4.6e7, density = 710.0),
        SubstanceConstants("керосина", listOf("керосин", "керосина"), c = 2100.0, qFuel = 4.6e7, density = 800.0),
        SubstanceConstants("угля", listOf("уголь", "угля", "каменный уголь"), qFuel = 2.7e7),
        SubstanceConstants("дров", listOf("дрова", "дров", "сухие дрова"), qFuel = 1.0e7)
    )

    private data class ParsedQuantity(
        val key: String,
        val rawValue: Double,
        val rawUnit: String,
        val siValue: Double,
        val siUnit: String,
        val formulaArg: String? = null
    )

    fun solve(rawCondition: String): Result<SmartSolution> = runCatching {
        val text = normalizeOcrInput(rawCondition)
        require(text.isNotEmpty()) { "Введи известные величины из условия задачи" }

        val lower = text.lowercase()
        val substance = substances.firstOrNull { sub -> sub.keywords.any { lower.contains(it) } }
        val quantities = parseQuantities(text).toMutableMap()
        fillNaturalLanguageQuantities(text, lower, quantities)

        // 1. Chemistry: m(Formula) = ... or V(Formula) = ... or n(Formula) = ...
        val chemFormulaQty = quantities.values.firstOrNull { !it.formulaArg.isNullOrBlank() }
        if (chemFormulaQty != null) {
            return@runCatching solveChemistryWithFormula(chemFormulaQty)
        }

        // 2. Chemistry: mass fraction in solution m(в-ва) and m(р-ра)
        if (quantities.containsKey("mv") && quantities.containsKey("mr")) {
            return@runCatching solveMassFraction(quantities.getValue("mv"), quantities.getValue("mr"))
        }

        // 3. Physics: Melting (плавление) or Vaporization (кипение/парообразование) or Fuel (сгорание)
        if (quantities.containsKey("m") && (lower.contains("плав") || lower.contains("кристалл") || quantities.containsKey("lam"))) {
            return@runCatching solvePhaseChange(quantities, substance, isMelting = true)
        }
        if (quantities.containsKey("m") && (lower.contains("пар") || lower.contains("кип") || lower.contains("конденс"))) {
            return@runCatching solvePhaseChange(quantities, substance, isMelting = false)
        }
        if (quantities.containsKey("m") && (lower.contains("сгор") || lower.contains("топлив") || quantities.containsKey("q_fuel") || (substance?.qFuel != null && !quantities.containsKey("t1")))) {
            return@runCatching solveFuelCombustion(quantities, substance)
        }

        // 4. Physics: Heating / Cooling Q = c·m·Δt
        if (quantities.containsKey("m") && (quantities.containsKey("dt") || (quantities.containsKey("t1") && quantities.containsKey("t2")))) {
            return@runCatching solveHeating(quantities, substance)
        }

        // 5. Physics: Conductor resistance R = ρ·l / S
        if (quantities.containsKey("l") && quantities.containsKey("S")) {
            return@runCatching solveConductorResistance(quantities, substance)
        }

        // 6. Physics: Joule-Lenz Q = I²·R·t
        if (quantities.containsKey("I") && quantities.containsKey("R") && quantities.containsKey("t")) {
            return@runCatching solveJouleLenz(quantities)
        }

        // 7. Physics: Electric work A = U·I·t
        if (quantities.containsKey("U") && quantities.containsKey("I") && quantities.containsKey("t")) {
            return@runCatching solveElectricWork(quantities)
        }

        // 8. Physics: Ohm's law (U & R -> I & P; I & R -> U & P; U & I -> R & P)
        if ((quantities.containsKey("U") && quantities.containsKey("R")) ||
            (quantities.containsKey("I") && quantities.containsKey("R")) ||
            (quantities.containsKey("U") && quantities.containsKey("I"))
        ) {
            return@runCatching solveOhmsLaw(quantities)
        }

        // 9. Physics: Ampere force F = B·I·l
        if (quantities.containsKey("B") && quantities.containsKey("I") && quantities.containsKey("l")) {
            return@runCatching solveAmpereForce(quantities)
        }

        // 10. Physics: Magnetic flux Φ = B·S
        if (quantities.containsKey("B") && quantities.containsKey("S")) {
            return@runCatching solveMagneticFlux(quantities)
        }

        throw IllegalArgumentException(
            "Не хватило данных для подбора формулы. Попробуй пример вида: «m = 500 г, t1 = 10, t2 = 60, вода», «U = 220 В, R = 44 Ом» или «m(H2SO4) = 49 г»."
        )
    }

    private fun parseQuantities(text: String): Map<String, ParsedQuantity> {
        val result = linkedMapOf<String, ParsedQuantity>()
        // Matches: m(H2SO4) = 49 г, t1 = 10 °C, S = 0.5 мм², R = 44 Ом, m(в-ва) = 20 г
        val regex = Regex(
            """([A-Za-zА-Яа-яΔρλΦ][A-Za-zА-Яа-я0-9₁₂]*(?:\s*\([^)]+\))?)\s*=\s*(-?\d+(?:[.,]\d+)?)\s*([A-Za-zА-Яа-я°²³·/]+)?"""
        )

        for (match in regex.findAll(text)) {
            val rawName = match.groupValues[1].trim()
            val num = match.groupValues[2].replace(',', '.').toDoubleOrNull() ?: continue
            val rawUnit = match.groupValues[3].trim()

            // Check if rawName has formula/qualifier in parentheses e.g. m(H2SO4), V(CO2), m(в-ва)
            val parenMatch = Regex("""^([A-Za-zА-Яа-я]+)\s*\(([^)]+)\)$""").find(rawName)
            if (parenMatch != null) {
                val baseVar = parenMatch.groupValues[1]
                val inner = parenMatch.groupValues[2].trim()
                val innerLow = inner.lowercase()
                when {
                    innerLow.contains("в-ва") || innerLow.contains("вещ") -> {
                        val (si, siU) = convertMassChem(num, rawUnit)
                        result["mv"] = ParsedQuantity("mv", num, rawUnit.ifEmpty { "г" }, si, siU)
                    }
                    innerLow.contains("р-ра") || innerLow.contains("раств") -> {
                        val (si, siU) = convertMassChem(num, rawUnit)
                        result["mr"] = ParsedQuantity("mr", num, rawUnit.ifEmpty { "г" }, si, siU)
                    }
                    else -> {
                        val normalizedFormula = normalizeFormulaFromOcr(inner)
                        val (si, siU) = when (baseVar) {
                            "m" -> convertMassChem(num, rawUnit)
                            "V" -> convertVolumeChem(num, rawUnit)
                            else -> num to rawUnit.ifEmpty { "моль" }
                        }
                        result[baseVar] = ParsedQuantity(baseVar, num, rawUnit.ifEmpty { siU }, si, siU, formulaArg = normalizedFormula)
                    }
                }
                continue
            }

            when (rawName.lowercase()) {
                "m" -> {
                    val (si, siU) = convertMassPhysics(num, rawUnit)
                    result["m"] = ParsedQuantity("m", num, rawUnit.ifEmpty { "кг" }, si, siU)
                }
                "т" -> {
                    val uLow = rawUnit.lowercase()
                    if (uLow in setOf("г", "кг", "мг", "т")) {
                        val (si, siU) = convertMassPhysics(num, rawUnit)
                        result["m"] = ParsedQuantity("m", num, rawUnit, si, siU)
                    } else {
                        val (si, siU) = convertTime(num, rawUnit)
                        result["t"] = ParsedQuantity("t", num, rawUnit.ifEmpty { "с" }, si, siU)
                    }
                }
                "t1", "t₁", "т1" -> result["t1"] = ParsedQuantity("t1", num, rawUnit.ifEmpty { "°С" }, num, "°С")
                "t2", "t₂", "т2" -> result["t2"] = ParsedQuantity("t2", num, rawUnit.ifEmpty { "°С" }, num, "°С")
                "dt", "Δt" -> result["dt"] = ParsedQuantity("dt", num, rawUnit.ifEmpty { "°С" }, num, "°С")
                "c" -> result["c"] = ParsedQuantity("c", num, rawUnit.ifEmpty { "Дж/(кг·°С)" }, num, "Дж/(кг·°С)")
                "q" -> {
                    val (si, siU) = convertEnergy(num, rawUnit)
                    result["Q"] = ParsedQuantity("Q", num, rawUnit.ifEmpty { "Дж" }, si, siU)
                }
                "u" -> {
                    val (si, siU) = convertVoltage(num, rawUnit)
                    result["U"] = ParsedQuantity("U", num, rawUnit.ifEmpty { "В" }, si, siU)
                }
                "i" -> {
                    val (si, siU) = convertCurrent(num, rawUnit)
                    result["I"] = ParsedQuantity("I", num, rawUnit.ifEmpty { "А" }, si, siU)
                }
                "r" -> {
                    val (si, siU) = convertResistance(num, rawUnit)
                    result["R"] = ParsedQuantity("R", num, rawUnit.ifEmpty { "Ом" }, si, siU)
                }
                "t" -> {
                    val (si, siU) = convertTime(num, rawUnit)
                    result["t"] = ParsedQuantity("t", num, rawUnit.ifEmpty { "с" }, si, siU)
                }
                "l" -> {
                    val (si, siU) = convertLength(num, rawUnit)
                    result["l"] = ParsedQuantity("l", num, rawUnit.ifEmpty { "м" }, si, siU)
                }
                "s" -> {
                    val (si, siU) = convertAreaMm2(num, rawUnit)
                    result["S"] = ParsedQuantity("S", num, rawUnit.ifEmpty { "мм²" }, si, siU)
                }
                "b" -> {
                    val (si, siU) = convertMagnetic(num, rawUnit)
                    result["B"] = ParsedQuantity("B", num, rawUnit.ifEmpty { "Тл" }, si, siU)
                }
            }
        }
        return result
    }

    private fun normalizeOcrInput(raw: String): String {
        return raw
            .replace('\r', ' ')
            .replace('\n', ' ')
            .replace(Regex("""[ \t]{2,}"""), " ")
            // OCR numeric-unit lookalikes (e.g. 500 r -> 500 г, 220 B -> 220 В, 44 Om/0м -> 44 Ом)
            .replace(Regex("""(\d+(?:[.,]\d+)?)\s*r(?=[\s,;.)?!]|$)"""), "$1 г")
            .replace(Regex("""(\d+(?:[.,]\d+)?)\s*B(?=[\s,;.)?!]|$)"""), "$1 В")
            .replace(Regex("""(\d+(?:[.,]\d+)?)\s*[кk](?:0м|Om|OM|ОМ)(?=[\s,;.)?!]|$)"""), "$1 кОм")
            .replace(Regex("""(\d+(?:[.,]\d+)?)\s*(?:0м|0М|Om|OM|ОМ)(?=[\s,;.)?!]|$)"""), "$1 Ом")
            .replace(Regex("""(\d+(?:[.,]\d+)?)\s*[AА](?=[\s,;.)?!]|$)"""), "$1 А")
            .replace(Regex("""°\s*[CСcс]|град\.?\s*[CСcс]"""), "°С")
            .replace(Regex("""мм\s*2\b""", RegexOption.IGNORE_CASE), "мм²")
            .replace(Regex("""см\s*2\b""", RegexOption.IGNORE_CASE), "см²")
            .replace(Regex("""м\s*2\b""", RegexOption.IGNORE_CASE), "м²")
            .trim()
    }

    private fun normalizeFormulaFromOcr(token: String): String {
        val mapped = buildString(token.length) {
            for (ch in token.trim()) {
                append(
                    when (ch) {
                        'А' -> 'A'
                        'В' -> 'B'
                        'С' -> 'C'
                        'Е' -> 'E'
                        'Н' -> 'H'
                        'К' -> 'K'
                        'М' -> 'M'
                        'О' -> 'O'
                        'Р' -> 'P'
                        'Т' -> 'T'
                        'Х' -> 'X'
                        'а' -> 'a'
                        'е' -> 'e'
                        'о' -> 'o'
                        'р' -> 'p'
                        'с' -> 'c'
                        'х' -> 'x'
                        else -> ch
                    }
                )
            }
        }
        return if (mapped != token && ChemistryMathEngine.calculateMolarMass(mapped).isSuccess) {
            mapped
        } else {
            token.trim()
        }
    }

    private val namedChemSubstances: List<Pair<List<String>, String>> = listOf(
        listOf("серной кислот", "серная кислот") to "H2SO4",
        listOf("соляной кислот", "хлороводород") to "HCl",
        listOf("азотной кислот") to "HNO3",
        listOf("углекисл") to "CO2",
        listOf("карбонат кальц", "мел") to "CaCO3",
        listOf("гидроксид натр", "щелоч") to "NaOH",
        listOf("хлорид натр", "поваренн") to "NaCl",
        listOf("аммиак") to "NH3"
    )

    private fun fillNaturalLanguageQuantities(
        text: String,
        lower: String,
        quantities: MutableMap<String, ParsedQuantity>
    ) {
        val hasThermalHints = lower.contains("нагре") || lower.contains("охлад") ||
            lower.contains("плав") || lower.contains("кип") || lower.contains("сгор")
        val hasChemKeywords = lower.contains("моль") || lower.contains("молекул") ||
            lower.contains("веществ") || lower.contains("н. у.") || lower.contains("н.у.")

        // 1. Chemistry formula in free Russian text: "49 г H2SO4", "11.2 л CO2", "2 моль CaCO3"
        if (!quantities.values.any { !it.formulaArg.isNullOrBlank() }) {
            Regex("""(\d+(?:[.,]\d+)?)\s*(мг|г|кг|мл|л|моль)\s+(?:вещества\s+)?([A-Za-zА-Яа-я][A-Za-zА-Яа-я0-9()₀-₉]{1,22})""")
                .findAll(text)
                .firstOrNull { match ->
                    val candidate = normalizeFormulaFromOcr(match.groupValues[3])
                    ChemistryMathEngine.calculateMolarMass(candidate).isSuccess
                }?.let { match ->
                    val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val unit = match.groupValues[2].lowercase()
                    val candidate = normalizeFormulaFromOcr(match.groupValues[3])
                    if (num != null) {
                        when (unit) {
                            "мл", "л" -> {
                                val (si, siU) = convertVolumeChem(num, unit)
                                quantities["V"] = ParsedQuantity("V", num, unit, si, siU, formulaArg = candidate)
                            }
                            "моль" -> {
                                quantities["n"] = ParsedQuantity("n", num, "моль", num, "моль", formulaArg = candidate)
                            }
                            else -> {
                                val (si, siU) = convertMassChem(num, unit)
                                quantities["m"] = ParsedQuantity("m", num, unit, si, siU, formulaArg = candidate)
                            }
                        }
                    }
                }
        }

        // 2. Named substance in Russian with explicit chemistry intent
        if (!quantities.values.any { !it.formulaArg.isNullOrBlank() } && !hasThermalHints && hasChemKeywords) {
            val matchedFormula = namedChemSubstances.firstOrNull { (keys, _) ->
                keys.any { lower.contains(it) }
            }?.second
            if (matchedFormula != null) {
                Regex("""(\d+(?:[.,]\d+)?)\s*(мг|г|кг)\b""").find(text)?.let { mMatch ->
                    val num = mMatch.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val unit = mMatch.groupValues[2].lowercase()
                    if (num != null) {
                        val (si, siU) = convertMassChem(num, unit)
                        quantities["m"] = ParsedQuantity("m", num, unit, si, siU, formulaArg = matchedFormula)
                    }
                }
            }
        }

        // 3. Natural Russian temperature range: "от 10 °С до 60 °С"
        if (!quantities.containsKey("t1") && !quantities.containsKey("t2")) {
            Regex("""от\s+(-?\d+(?:[.,]\d+)?)\s*(?:°\s*[СC])?\s+до\s+(-?\d+(?:[.,]\d+)?)""", RegexOption.IGNORE_CASE)
                .find(text)?.let { match ->
                    val t1 = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val t2 = match.groupValues[2].replace(',', '.').toDoubleOrNull()
                    if (t1 != null && t2 != null) {
                        quantities["t1"] = ParsedQuantity("t1", t1, "°С", t1, "°С")
                        quantities["t2"] = ParsedQuantity("t2", t2, "°С", t2, "°С")
                    }
                }
        }
        if (!quantities.containsKey("t1") && !quantities.containsKey("dt")) {
            Regex("""на\s+(-?\d+(?:[.,]\d+)?)\s*°\s*[СC]""", RegexOption.IGNORE_CASE)
                .find(text)?.let { match ->
                    val dt = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    if (dt != null) {
                        quantities["dt"] = ParsedQuantity("dt", dt, "°С", dt, "°С")
                    }
                }
        }

        // 4. Natural Physics quantities with units
        if (!quantities.containsKey("m")) {
            Regex("""(\d+(?:[.,]\d+)?)\s*(мг|г|кг|т)(?=[\s,;.)?!]|$)""", RegexOption.IGNORE_CASE)
                .find(text)?.let { match ->
                    val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val unit = match.groupValues[2].lowercase()
                    if (num != null) {
                        val (si, siU) = convertMassPhysics(num, unit)
                        quantities["m"] = ParsedQuantity("m", num, unit, si, siU)
                    }
                }
        }
        if (!quantities.containsKey("U")) {
            Regex("""(\d+(?:[.,]\d+)?)\s*(кВ|мВ|В)(?=[\s,;.)?!]|$)""")
                .find(text)?.let { match ->
                    val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val unit = match.groupValues[2]
                    if (num != null) {
                        val (si, siU) = convertVoltage(num, unit)
                        quantities["U"] = ParsedQuantity("U", num, unit, si, siU)
                    }
                }
        }
        if (!quantities.containsKey("R")) {
            Regex("""(\d+(?:[.,]\d+)?)\s*(МОм|кОм|Ом)(?=[\s,;.)?!]|$)""", RegexOption.IGNORE_CASE)
                .find(text)?.let { match ->
                    val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val unit = match.groupValues[2]
                    if (num != null) {
                        val (si, siU) = convertResistance(num, unit)
                        quantities["R"] = ParsedQuantity("R", num, unit, si, siU)
                    }
                }
        }
        if (!quantities.containsKey("I")) {
            Regex("""(\d+(?:[.,]\d+)?)\s*(мА|кА|А)(?=[\s,;.)?!]|$)""")
                .find(text)?.let { match ->
                    val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val unit = match.groupValues[2]
                    if (num != null) {
                        val (si, siU) = convertCurrent(num, unit)
                        quantities["I"] = ParsedQuantity("I", num, unit, si, siU)
                    }
                }
        }
        if (!quantities.containsKey("t")) {
            Regex("""(?:за\s+)?(\d+(?:[.,]\d+)?)\s*(мин(?:ут[аы]?)?|сек(?:унд[аы]?)?|час(?:а|ов)?)(?=[\s,;.)?!]|$)""", RegexOption.IGNORE_CASE)
                .find(text)?.let { match ->
                    val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val rawU = match.groupValues[2].lowercase()
                    val unit = when {
                        rawU.startsWith("мин") -> "мин"
                        rawU.startsWith("час") -> "ч"
                        else -> "с"
                    }
                    if (num != null) {
                        val (si, siU) = convertTime(num, unit)
                        quantities["t"] = ParsedQuantity("t", num, unit, si, siU)
                    }
                }
        }
        if (!quantities.containsKey("S")) {
            Regex("""(\d+(?:[.,]\d+)?)\s*(мм²|см²|м²)(?=[\s,;.)?!]|$)""", RegexOption.IGNORE_CASE)
                .find(text)?.let { match ->
                    val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val unit = match.groupValues[2].lowercase()
                    if (num != null) {
                        val (si, siU) = convertAreaMm2(num, unit)
                        quantities["S"] = ParsedQuantity("S", num, unit, si, siU)
                    }
                }
        }
        if (!quantities.containsKey("l")) {
            Regex("""длин\S*\s+(?:провода\s+|проводника\s+)?(\d+(?:[.,]\d+)?)\s*(км|м|см|мм)(?=[\s,;.)?!]|$)""", RegexOption.IGNORE_CASE)
                .find(text)?.let { match ->
                    val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val unit = match.groupValues[2].lowercase()
                    if (num != null) {
                        val (si, siU) = convertLength(num, unit)
                        quantities["l"] = ParsedQuantity("l", num, unit, si, siU)
                    }
                }
        }
        if (!quantities.containsKey("B")) {
            Regex("""(\d+(?:[.,]\d+)?)\s*(мТл|Тл)(?=[\s,;.)?!]|$)""", RegexOption.IGNORE_CASE)
                .find(text)?.let { match ->
                    val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()
                    val unit = match.groupValues[2]
                    if (num != null) {
                        val (si, siU) = convertMagnetic(num, unit)
                        quantities["B"] = ParsedQuantity("B", num, unit, si, siU)
                    }
                }
        }
    }

    private fun solveHeating(q: Map<String, ParsedQuantity>, sub: SubstanceConstants?): SmartSolution {
        val m = q.getValue("m")
        val cVal = q["c"]?.siValue ?: sub?.c ?: 4200.0
        val cName = if (q.containsKey("c")) "c" else "c(${sub?.displayName ?: "воды"})"
        val dt = q["dt"]?.siValue ?: abs(q.getValue("t2").siValue - q.getValue("t1").siValue)
        val qAns = cVal * m.siValue * dt

        val given = buildList {
            add("m = ${fmt(m.rawValue)} ${m.rawUnit}")
            if (q.containsKey("t1") && q.containsKey("t2")) {
                add("t₁ = ${fmt(q.getValue("t1").rawValue)} °С")
                add("t₂ = ${fmt(q.getValue("t2").rawValue)} °С")
            } else {
                add("Δt = ${fmt(dt)} °С")
            }
            add("$cName = ${fmt(cVal)} Дж/(кг·°С)  (табл.)")
        }
        val si = buildList {
            if (m.rawUnit != "кг") add("m = ${fmt(m.siValue)} кг")
        }
        val formula = if (q.containsKey("t1") && q.containsKey("t2")) "Q = c · m · (t₂ − t₁)" else "Q = c · m · Δt"
        val step = "Q = ${fmt(cVal)} · ${fmt(m.siValue)} · ${fmt(dt)} = ${fmt(qAns)} Дж"
        val answer = if (qAns >= 1000.0) "Q = ${fmt(qAns)} Дж = ${fmt(qAns / 1000.0)} кДж" else "Q = ${fmt(qAns)} Дж"

        return SmartSolution("Нагревание / охлаждение", given, si, formula, listOf(step), answer)
    }

    private fun solvePhaseChange(q: Map<String, ParsedQuantity>, sub: SubstanceConstants?, isMelting: Boolean): SmartSolution {
        val m = q.getValue("m")
        val coeff = if (isMelting) (sub?.lambda ?: 3.4e5) else (sub?.lVapor ?: 2.3e6)
        val sym = if (isMelting) "λ" else "L"
        val subName = sub?.displayName ?: if (isMelting) "льда" else "воды"
        val qAns = coeff * m.siValue

        val given = listOf(
            "m = ${fmt(m.rawValue)} ${m.rawUnit}",
            "$sym($subName) = ${fmt(coeff)} Дж/кг  (табл.)"
        )
        val si = if (m.rawUnit != "кг") listOf("m = ${fmt(m.siValue)} кг") else emptyList()
        val formula = "Q = $sym · m"
        val step = "Q = ${fmt(coeff)} · ${fmt(m.siValue)} = ${fmt(qAns)} Дж"
        val answer = "Q = ${fmt(qAns)} Дж = ${fmt(qAns / 1000.0)} кДж"
        return SmartSolution(if (isMelting) "Плавление / отвердевание" else "Парообразование / конденсация", given, si, formula, listOf(step), answer)
    }

    private fun solveFuelCombustion(q: Map<String, ParsedQuantity>, sub: SubstanceConstants?): SmartSolution {
        val m = q.getValue("m")
        val qFuel = sub?.qFuel ?: 4.6e7
        val subName = sub?.displayName ?: "бензина"
        val qAns = qFuel * m.siValue
        val given = listOf(
            "m = ${fmt(m.rawValue)} ${m.rawUnit}",
            "q($subName) = ${fmt(qFuel)} Дж/кг  (табл.)"
        )
        val si = if (m.rawUnit != "кг") listOf("m = ${fmt(m.siValue)} кг") else emptyList()
        val step = "Q = ${fmt(qFuel)} · ${fmt(m.siValue)} = ${fmt(qAns)} Дж"
        val answer = "Q = ${fmt(qAns / 1e6)} МДж (${fmt(qAns)} Дж)"
        return SmartSolution("Сгорание топлива", given, si, "Q = q · m", listOf(step), answer)
    }

    private fun solveOhmsLaw(q: Map<String, ParsedQuantity>): SmartSolution {
        val u = q["U"]
        val i = q["I"]
        val r = q["R"]
        val given = buildList {
            u?.let { add("U = ${fmt(it.rawValue)} ${it.rawUnit}") }
            i?.let { add("I = ${fmt(it.rawValue)} ${it.rawUnit}") }
            r?.let { add("R = ${fmt(it.rawValue)} ${it.rawUnit}") }
        }
        val si = buildList {
            if (u != null && u.rawUnit != "В") add("U = ${fmt(u.siValue)} В")
            if (i != null && i.rawUnit != "А") add("I = ${fmt(i.siValue)} А")
            if (r != null && r.rawUnit != "Ом") add("R = ${fmt(r.siValue)} Ом")
        }
        return when {
            u != null && r != null -> {
                require(abs(r.siValue) > 1e-12) { "Сопротивление R не может быть равно 0 (короткое замыкание!)" }
                val iVal = u.siValue / r.siValue
                val pVal = u.siValue * iVal
                SmartSolution(
                    title = "Закон Ома для участка цепи",
                    givenLines = given,
                    siLines = si,
                    formulaLine = "I = U / R;   P = U · I",
                    stepsLines = listOf(
                        "I = ${fmt(u.siValue)} / ${fmt(r.siValue)} = ${fmt(iVal)} А",
                        "P = ${fmt(u.siValue)} · ${fmt(iVal)} = ${fmt(pVal)} Вт"
                    ),
                    answerLine = "I = ${fmt(iVal)} А  (P = ${fmt(pVal)} Вт)"
                )
            }
            i != null && r != null -> {
                val uVal = i.siValue * r.siValue
                val pVal = uVal * i.siValue
                SmartSolution(
                    title = "Закон Ома для участка цепи",
                    givenLines = given,
                    siLines = si,
                    formulaLine = "U = I · R;   P = U · I",
                    stepsLines = listOf(
                        "U = ${fmt(i.siValue)} · ${fmt(r.siValue)} = ${fmt(uVal)} В",
                        "P = ${fmt(uVal)} · ${fmt(i.siValue)} = ${fmt(pVal)} Вт"
                    ),
                    answerLine = "U = ${fmt(uVal)} В  (P = ${fmt(pVal)} Вт)"
                )
            }
            else -> {
                val uVal = u!!.siValue
                val iVal = i!!.siValue
                require(abs(iVal) > 1e-12) { "Сила тока I не может быть равна 0 при расчёте сопротивления" }
                val rVal = uVal / iVal
                val pVal = uVal * iVal
                SmartSolution(
                    title = "Закон Ома и мощность тока",
                    givenLines = given,
                    siLines = si,
                    formulaLine = "R = U / I;   P = U · I",
                    stepsLines = listOf(
                        "R = ${fmt(uVal)} / ${fmt(iVal)} = ${fmt(rVal)} Ом",
                        "P = ${fmt(uVal)} · ${fmt(iVal)} = ${fmt(pVal)} Вт"
                    ),
                    answerLine = "R = ${fmt(rVal)} Ом  (P = ${fmt(pVal)} Вт)"
                )
            }
        }
    }

    private fun solveConductorResistance(q: Map<String, ParsedQuantity>, sub: SubstanceConstants?): SmartSolution {
        val l = q.getValue("l")
        val s = q.getValue("S")
        require(abs(s.siValue) > 1e-12) { "Площадь сечения S должна быть больше 0" }
        val rho = sub?.resistivity ?: 0.017
        val subName = sub?.displayName ?: "меди"
        val rAns = rho * l.siValue / s.siValue

        val given = listOf(
            "l = ${fmt(l.rawValue)} ${l.rawUnit}",
            "S = ${fmt(s.rawValue)} ${s.rawUnit}",
            "ρ($subName) = ${fmt(rho)} Ом·мм²/м  (табл.)"
        )
        val si = buildList {
            if (l.rawUnit != "м") add("l = ${fmt(l.siValue)} м")
            if (s.rawUnit != "мм²") add("S = ${fmt(s.siValue)} мм²")
        }
        val step = "R = ${fmt(rho)} · ${fmt(l.siValue)} / ${fmt(s.siValue)} = ${fmt(rAns)} Ом"
        return SmartSolution("Сопротивление проводника", given, si, "R = ρ · l / S", listOf(step), "R = ${fmt(rAns)} Ом")
    }

    private fun solveJouleLenz(q: Map<String, ParsedQuantity>): SmartSolution {
        val i = q.getValue("I")
        val r = q.getValue("R")
        val t = q.getValue("t")
        val ans = i.siValue * i.siValue * r.siValue * t.siValue
        val given = listOf("I = ${fmt(i.rawValue)} ${i.rawUnit}", "R = ${fmt(r.rawValue)} ${r.rawUnit}", "t = ${fmt(t.rawValue)} ${t.rawUnit}")
        val si = buildList {
            if (i.rawUnit != "А") add("I = ${fmt(i.siValue)} А")
            if (r.rawUnit != "Ом") add("R = ${fmt(r.siValue)} Ом")
            if (t.rawUnit != "с") add("t = ${fmt(t.siValue)} с")
        }
        val step = "Q = ${fmt(i.siValue)}² · ${fmt(r.siValue)} · ${fmt(t.siValue)} = ${fmt(ans)} Дж"
        val ansLine = if (ans >= 1000.0) "Q = ${fmt(ans)} Дж = ${fmt(ans / 1000.0)} кДж" else "Q = ${fmt(ans)} Дж"
        return SmartSolution("Закон Джоуля—Ленца", given, si, "Q = I² · R · t", listOf(step), ansLine)
    }

    private fun solveElectricWork(q: Map<String, ParsedQuantity>): SmartSolution {
        val u = q.getValue("U")
        val i = q.getValue("I")
        val t = q.getValue("t")
        val ans = u.siValue * i.siValue * t.siValue
        val given = listOf("U = ${fmt(u.rawValue)} ${u.rawUnit}", "I = ${fmt(i.rawValue)} ${i.rawUnit}", "t = ${fmt(t.rawValue)} ${t.rawUnit}")
        val si = buildList {
            if (u.rawUnit != "В") add("U = ${fmt(u.siValue)} В")
            if (i.rawUnit != "А") add("I = ${fmt(i.siValue)} А")
            if (t.rawUnit != "с") add("t = ${fmt(t.siValue)} с")
        }
        val step = "A = ${fmt(u.siValue)} · ${fmt(i.siValue)} · ${fmt(t.siValue)} = ${fmt(ans)} Дж"
        val ansLine = if (ans >= 1000.0) "A = ${fmt(ans)} Дж = ${fmt(ans / 1000.0)} кДж" else "A = ${fmt(ans)} Дж"
        return SmartSolution("Работа электрического тока", given, si, "A = U · I · t", listOf(step), ansLine)
    }

    private fun solveAmpereForce(q: Map<String, ParsedQuantity>): SmartSolution {
        val b = q.getValue("B")
        val i = q.getValue("I")
        val l = q.getValue("l")
        val ans = b.siValue * i.siValue * l.siValue
        val given = listOf("B = ${fmt(b.rawValue)} ${b.rawUnit}", "I = ${fmt(i.rawValue)} ${i.rawUnit}", "l = ${fmt(l.rawValue)} ${l.rawUnit}")
        val si = buildList {
            if (b.rawUnit != "Тл") add("B = ${fmt(b.siValue)} Тл")
            if (i.rawUnit != "А") add("I = ${fmt(i.siValue)} А")
            if (l.rawUnit != "м") add("l = ${fmt(l.siValue)} м")
        }
        return SmartSolution("Сила Ампера", given, si, "Fₐ = B · I · l", listOf("Fₐ = ${fmt(b.siValue)} · ${fmt(i.siValue)} · ${fmt(l.siValue)} = ${fmt(ans)} Н"), "Fₐ = ${fmt(ans)} Н")
    }

    private fun solveMagneticFlux(q: Map<String, ParsedQuantity>): SmartSolution {
        val b = q.getValue("B")
        val s = q.getValue("S")
        val sM2 = s.siValue * 1e-6 // since convertAreaMm2 stores mm²
        val ans = b.siValue * sM2
        val given = listOf("B = ${fmt(b.rawValue)} ${b.rawUnit}", "S = ${fmt(s.rawValue)} ${s.rawUnit}")
        val si = buildList {
            if (b.rawUnit != "Тл") add("B = ${fmt(b.siValue)} Тл")
            add("S = ${fmt(sM2)} м²")
        }
        return SmartSolution("Магнитный поток", given, si, "Φ = B · S", listOf("Φ = ${fmt(b.siValue)} · ${fmt(sM2)} = ${fmt(ans)} Вб"), "Φ = ${fmt(ans)} Вб")
    }

    private fun solveChemistryWithFormula(qty: ParsedQuantity): SmartSolution {
        val rawFormula = qty.formulaArg!!
        val mrRes = ChemistryMathEngine.calculateMolarMass(rawFormula).getOrThrow()
        val fPretty = mrRes.normalizedFormula
        val mr = mrRes.molarMass

        return when (qty.key) {
            "m" -> {
                val n = qty.siValue / mr
                val particles = n * 6.02e23
                val given = listOf(
                    "m($fPretty) = ${fmt(qty.rawValue)} ${qty.rawUnit}",
                    "M($fPretty) = ${fmt(mr)} г/моль  (по табл. Менделеева)"
                )
                val si = if (qty.rawUnit != "г") listOf("m($fPretty) = ${fmt(qty.siValue)} г") else emptyList()
                SmartSolution(
                    title = "Количество вещества $fPretty",
                    givenLines = given,
                    siLines = si,
                    formulaLine = "n = m / M;   N = n · Nₐ",
                    stepsLines = listOf(
                        "n = ${fmt(qty.siValue)} / ${fmt(mr)} = ${fmt(n)} моль",
                        "N = ${fmt(n)} · 6,02·10²³ = ${fmt(particles)} молекул"
                    ),
                    answerLine = "n = ${fmt(n)} моль  (N = ${fmt(particles)})"
                )
            }
            "V" -> {
                val n = qty.siValue / 22.4
                val mass = n * mr
                val given = listOf(
                    "V($fPretty) = ${fmt(qty.rawValue)} ${qty.rawUnit} (н. у.)",
                    "Vₘ = 22,4 л/моль",
                    "M($fPretty) = ${fmt(mr)} г/моль"
                )
                val si = if (qty.rawUnit != "л") listOf("V($fPretty) = ${fmt(qty.siValue)} л") else emptyList()
                SmartSolution(
                    title = "Молярный объём и масса $fPretty",
                    givenLines = given,
                    siLines = si,
                    formulaLine = "n = V / Vₘ;   m = n · M",
                    stepsLines = listOf(
                        "n = ${fmt(qty.siValue)} / 22,4 = ${fmt(n)} моль",
                        "m = ${fmt(n)} · ${fmt(mr)} = ${fmt(mass)} г"
                    ),
                    answerLine = "n = ${fmt(n)} моль,  m = ${fmt(mass)} г"
                )
            }
            else -> {
                val mass = qty.siValue * mr
                val vol = qty.siValue * 22.4
                SmartSolution(
                    title = "Масса и объём $fPretty",
                    givenLines = listOf("n($fPretty) = ${fmt(qty.siValue)} моль", "M($fPretty) = ${fmt(mr)} г/моль"),
                    siLines = emptyList(),
                    formulaLine = "m = n · M;   V(н. у.) = n · Vₘ",
                    stepsLines = listOf(
                        "m = ${fmt(qty.siValue)} · ${fmt(mr)} = ${fmt(mass)} г",
                        "V = ${fmt(qty.siValue)} · 22,4 = ${fmt(vol)} л"
                    ),
                    answerLine = "m = ${fmt(mass)} г  (для газа V = ${fmt(vol)} л)"
                )
            }
        }
    }

    private fun solveMassFraction(mv: ParsedQuantity, mr: ParsedQuantity): SmartSolution {
        require(abs(mr.siValue) > 1e-12) { "Масса раствора m(р-ра) должна быть больше 0" }
        require(mv.siValue >= 0.0 && mv.siValue <= mr.siValue) { "Масса растворённого вещества не может превышать массу раствора" }
        val omega = (mv.siValue / mr.siValue) * 100.0
        val given = listOf("m(в-ва) = ${fmt(mv.rawValue)} ${mv.rawUnit}", "m(р-ра) = ${fmt(mr.rawValue)} ${mr.rawUnit}")
        val si = buildList {
            if (mv.rawUnit != "г") add("m(в-ва) = ${fmt(mv.siValue)} г")
            if (mr.rawUnit != "г") add("m(р-ра) = ${fmt(mr.siValue)} г")
        }
        val step = "ω = (${fmt(mv.siValue)} / ${fmt(mr.siValue)}) · 100% = ${fmt(omega)}%"
        return SmartSolution("Массовая доля в растворе", given, si, "ω = (m(в-ва) / m(р-ра)) · 100%", listOf(step), "ω = ${fmt(omega)}%")
    }

    private fun convertMassPhysics(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "г" -> (v * 0.001) to "кг"
        "мг" -> (v * 1e-6) to "кг"
        "т" -> (v * 1000.0) to "кг"
        else -> v to "кг"
    }

    private fun convertMassChem(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "кг" -> (v * 1000.0) to "г"
        "мг" -> (v * 0.001) to "г"
        else -> v to "г"
    }

    private fun convertVolumeChem(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "мл", "см³", "см3" -> (v * 0.001) to "л"
        "м³", "м3" -> (v * 1000.0) to "л"
        else -> v to "л"
    }

    private fun convertEnergy(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "кдж" -> (v * 1000.0) to "Дж"
        "мдж" -> (v * 1e6) to "Дж"
        else -> v to "Дж"
    }

    private fun convertVoltage(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "кв" -> (v * 1000.0) to "В"
        "мв" -> (v * 0.001) to "В"
        else -> v to "В"
    }

    private fun convertCurrent(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "ма" -> (v * 0.001) to "А"
        "ка" -> (v * 1000.0) to "А"
        else -> v to "А"
    }

    private fun convertResistance(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "ком" -> (v * 1000.0) to "Ом"
        "мом" -> (v * 1e6) to "Ом"
        else -> v to "Ом"
    }

    private fun convertTime(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "мин" -> (v * 60.0) to "с"
        "ч" -> (v * 3600.0) to "с"
        else -> v to "с"
    }

    private fun convertLength(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "км" -> (v * 1000.0) to "м"
        "см" -> (v * 0.01) to "м"
        "мм" -> (v * 0.001) to "м"
        else -> v to "м"
    }

    private fun convertAreaMm2(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "см²", "см2" -> (v * 100.0) to "мм²"
        "м²", "м2" -> (v * 1e6) to "мм²"
        else -> v to "мм²"
    }

    private fun convertMagnetic(v: Double, u: String): Pair<Double, String> = when (u.lowercase()) {
        "мтл" -> (v * 0.001) to "Тл"
        else -> v to "Тл"
    }

    private fun fmt(v: Double): String = FormulaCalculatorEngine.formatNumber(v)
}
