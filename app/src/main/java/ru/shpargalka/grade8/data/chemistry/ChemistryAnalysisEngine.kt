package ru.shpargalka.grade8.data.chemistry

import kotlin.math.abs

enum class ReactionType(val title: String, val schema: String, val shortInfo: String) {
    COMBINATION("Реакция соединения", "A + B → AB", "Из двух или нескольких веществ образуется одно сложное."),
    DECOMPOSITION("Реакция разложения", "AB → A + B", "Из одного сложного вещества образуются два или несколько новых."),
    SUBSTITUTION("Реакция замещения", "A + BC → AC + B", "Атомы простого вещества замещают атомы в сложном."),
    EXCHANGE("Реакция обмена", "AB + CD → AD + CB", "Два сложных вещества обмениваются своими составными частями."),
    COMPLEX("Сложная / ОВР реакция", "ОВР", "Окислительно-восстановительная или многостадийная реакция.")
}

data class ReactionFeasibility(
    val goes: Boolean,
    val title: String,
    val details: String
)

data class ReactionAnalysisResult(
    val balancedEquation: String,
    val reactionType: ReactionType,
    val isNeutralization: Boolean,
    val drivingForces: List<String>,
    val feasibility: ReactionFeasibility? = null
)

data class ElementValenceItem(
    val symbol: String,
    val subscriptText: String,
    val valenceRoman: String,
    val oxidationStateText: String
)

data class CompoundPassport(
    val compoundClass: String,
    val solubilityInfo: String
)

data class ValenceAnalysisResult(
    val prettyFormula: String,
    val elements: List<ElementValenceItem>,
    val explanationSteps: List<String>,
    val passport: CompoundPassport
)

object ChemistryAnalysisEngine {

    private val knownGases = setOf("H2", "O2", "N2", "Cl2", "CO2", "SO2", "H2S", "NH3", "NO", "NO2", "CO", "CH4")

    // Электрохимический ряд напряжений металлов (от Li к Au, водород H — граница для кислот)
    private val metalActivitySeries = listOf(
        "Li", "K", "Ba", "Ca", "Na", "Mg", "Al", "Mn", "Zn", "Cr",
        "Fe", "Co", "Ni", "Sn", "Pb", "H", "Cu", "Hg", "Ag", "Pt", "Au"
    )

    private val waterReactiveMetals = setOf("Li", "K", "Ba", "Ca", "Na")

    private val fixedOxidation: Map<String, Int> = mapOf(
        "F" to -1,
        "Li" to 1, "Na" to 1, "K" to 1, "Rb" to 1, "Cs" to 1, "Ag" to 1,
        "Be" to 2, "Mg" to 2, "Ca" to 2, "Sr" to 2, "Ba" to 2, "Zn" to 2,
        "Al" to 3
    )

    private val metalSymbols: Set<String> = ChemistryReferenceData.elements
        .filter {
            it.category in setOf(
                ElementCategory.ALKALI,
                ElementCategory.ALKALINE_EARTH,
                ElementCategory.TRANSITION,
                ElementCategory.OTHER_METAL,
                ElementCategory.AMPHOTERIC,
                ElementCategory.LANTHANIDE_ACTINIDE
            ) && it.symbol != "B" && it.symbol != "Si"
        }
        .map { it.symbol }
        .toSet()

    /**
     * Balances the equation, detects reaction type (+ neutralization), and checks driving forces (↓, ↑, H₂O).
     */
    fun analyzeReaction(rawEquation: String): Result<ReactionAnalysisResult> = runCatching {
        val balanced = ChemistryMathEngine.balanceEquation(rawEquation).getOrThrow()
        val normalized = ChemistryMathEngine.normalizeInput(rawEquation)
        val sides = normalized.split(Regex("(->|=>|→|=)"))
        val lhsSpecies = sides[0].split('+').map { stripCoeff(it.trim()) }.filter { it.isNotEmpty() }
        val rhsSpecies = sides[1].split('+').map { stripCoeff(it.trim()) }.filter { it.isNotEmpty() }

        val lhsMaps = lhsSpecies.map { ChemistryMathEngine.parseFormula(it) }
        val rhsMaps = rhsSpecies.map { ChemistryMathEngine.parseFormula(it) }

        val reactionType = when {
            lhsSpecies.size >= 2 && rhsSpecies.size == 1 -> ReactionType.COMBINATION
            lhsSpecies.size == 1 && rhsSpecies.size >= 2 -> ReactionType.DECOMPOSITION
            lhsSpecies.size == 2 && rhsSpecies.size == 2 -> {
                val lhsSimple = lhsMaps.count { it.size == 1 }
                val rhsSimple = rhsMaps.count { it.size == 1 }
                if (lhsSimple == 1 && rhsSimple == 1) ReactionType.SUBSTITUTION
                else if (lhsSimple == 0 && rhsSimple == 0) ReactionType.EXCHANGE
                else ReactionType.COMPLEX
            }
            else -> ReactionType.COMPLEX
        }

        val isNeutralization = reactionType == ReactionType.EXCHANGE &&
            lhsSpecies.any { isAcid(it) } &&
            lhsSpecies.any { isBase(it) }

        // Detect driving forces on RHS products: water, gases, unstable acids, and precipitates from Solubility Table
        val forces = mutableListOf<String>()
        for (prod in rhsSpecies) {
            val clean = prod.replace(" ", "")
            val pretty = ChemistryMathEngine.toPrettyFormula(clean)
            when (clean) {
                "H2O" -> forces += "Образуется вода (H₂O) — малодиссоциирующее вещество"
                "H2CO3" -> forces += "Неустойчивая H₂CO₃ распадается на воду H₂O и газ CO₂ ↑"
                "H2SO3" -> forces += "Неустойчивая H₂SO₃ распадается на воду H₂O и газ SO₂ ↑"
                "NH4OH", "NH3·H2O" -> forces += "Неустойчивый NH₄OH распадается на H₂O и газ NH₃ ↑"
                in knownGases -> forces += "Выделяется газ: $pretty ↑"
                else -> {
                    val sol = lookupSolubility(clean)
                    if (sol != null && sol.code == SolubilityCode.INSOLUBLE) {
                        forces += "Выпадает осадок: ${sol.formula} — ${sol.description.substringBefore(".")}"
                    } else if (sol != null && sol.code == SolubilityCode.SLIGHTLY) {
                        forces += "Малорастворимое вещество: $pretty (при высокой концентрации выпадает в осадок ↓)"
                    }
                }
            }
        }

        val distinctForces = forces.distinct()
        val feasibility = assessFeasibility(
            reactionType = reactionType,
            lhsSpecies = lhsSpecies,
            lhsMaps = lhsMaps,
            drivingForces = distinctForces
        )

        ReactionAnalysisResult(
            balancedEquation = balanced.formattedEquation,
            reactionType = reactionType,
            isNeutralization = isNeutralization,
            drivingForces = distinctForces,
            feasibility = feasibility
        )
    }

    private fun assessFeasibility(
        reactionType: ReactionType,
        lhsSpecies: List<String>,
        lhsMaps: List<Map<String, Int>>,
        drivingForces: List<String>
    ): ReactionFeasibility? {
        return when (reactionType) {
            ReactionType.SUBSTITUTION -> assessSubstitutionFeasibility(lhsSpecies, lhsMaps)
            ReactionType.EXCHANGE -> {
                if (drivingForces.isEmpty()) {
                    ReactionFeasibility(
                        goes = false,
                        title = "Пойдёт ли реакция? Нет",
                        details = "Реакция обмена не идёт до конца: все вещества остаются в растворе в виде ионов (нет осадка ↓, газа ↑ или воды H₂O)."
                    )
                } else {
                    ReactionFeasibility(
                        goes = true,
                        title = "Пойдёт ли реакция? Да (правило Бертолле)",
                        details = drivingForces.joinToString("; ")
                    )
                }
            }
            else -> null
        }
    }

    private fun assessSubstitutionFeasibility(
        lhsSpecies: List<String>,
        lhsMaps: List<Map<String, Int>>
    ): ReactionFeasibility? {
        val simpleIdx = lhsMaps.indexOfFirst { it.size == 1 }
        val compIdx = lhsMaps.indexOfFirst { it.size > 1 }
        if (simpleIdx < 0 || compIdx < 0) return null

        val freeSymbol = lhsMaps[simpleIdx].keys.first()
        if (freeSymbol !in metalSymbols) return null

        val compoundClean = lhsSpecies[compIdx].replace(" ", "")
        val compoundMap = lhsMaps[compIdx]
        val posFree = metalActivitySeries.indexOf(freeSymbol)
        val posH = metalActivitySeries.indexOf("H")

        // Металл + кислота (раствор)
        if (isAcid(compoundClean)) {
            if (posFree < 0) return null
            return if (posFree > posH) {
                ReactionFeasibility(
                    goes = false,
                    title = "Пойдёт ли реакция? Нет",
                    details = "Металл $freeSymbol стоит в ряду напряжений правее водорода (H) и не вытесняет его из кислот (исключения — концентрированные HNO₃ и H₂SO₄)."
                )
            } else if (freeSymbol == "Pb" && (compoundClean.contains("SO4") || compoundClean.contains("Cl"))) {
                ReactionFeasibility(
                    goes = true,
                    title = "Идёт слабо (пассивация)",
                    details = "Свинец (Pb) стоит до водорода (H), но поверхность покрывается малорастворимой солью, и реакция быстро затухает."
                )
            } else {
                ReactionFeasibility(
                    goes = true,
                    title = "Пойдёт ли реакция? Да",
                    details = "Металл $freeSymbol стоит до водорода (H) в электрохимическом ряду напряжений — вытесняет водород H₂ ↑ из раствора кислоты."
                )
            }
        }

        // Металл + раствор соли
        val targetMetal = compoundMap.keys.firstOrNull { it in metalSymbols } ?: return null
        val posTarget = metalActivitySeries.indexOf(targetMetal)
        if (posFree < 0 || posTarget < 0) return null

        if (freeSymbol in waterReactiveMetals) {
            return ReactionFeasibility(
                goes = false,
                title = "В водном растворе идёт иначе",
                details = "Активный металл $freeSymbol в водном растворе соли прежде всего реагирует с водой с образованием щёлочи и H₂ ↑, а не чистого $targetMetal."
            )
        }

        val saltSolubility = lookupSolubility(compoundClean)
        if (saltSolubility != null && saltSolubility.code == SolubilityCode.INSOLUBLE) {
            return ReactionFeasibility(
                goes = false,
                title = "Пойдёт ли реакция? Нет",
                details = "Соль ${ChemistryMathEngine.toPrettyFormula(compoundClean)} нерастворима в воде — реакция замещения в растворе не идёт."
            )
        }

        return when {
            posFree == posTarget -> ReactionFeasibility(
                goes = false,
                title = "Пойдёт ли реакция? Нет",
                details = "Металл $freeSymbol не может вытеснить сам себя из раствора соли."
            )
            posFree < posTarget -> ReactionFeasibility(
                goes = true,
                title = "Пойдёт ли реакция? Да",
                details = "$freeSymbol стоит левее $targetMetal в ряду напряжений металлов — более активный металл вытесняет $targetMetal из раствора соли."
            )
            else -> ReactionFeasibility(
                goes = false,
                title = "Пойдёт ли реакция? Нет",
                details = "$freeSymbol стоит правее $targetMetal в электрохимическом ряду напряжений и не способен вытеснить $targetMetal из раствора соли."
            )
        }
    }

    /**
     * Determines Roman valences, oxidation states, step-by-step explanation, and compound passport.
     */
    fun analyzeValence(rawFormula: String): Result<ValenceAnalysisResult> = runCatching {
        val clean = ChemistryMathEngine.normalizeInput(rawFormula).replace(" ", "")
        val counts = ChemistryMathEngine.parseFormula(clean)
        val pretty = ChemistryMathEngine.toPrettyFormula(clean)

        val oxMap = linkedMapOf<String, Int>()
        val steps = mutableListOf<String>()

        if (counts.size == 1) {
            val sym = counts.keys.first()
            oxMap[sym] = 0
            steps += "$sym — простое вещество, поэтому степень окисления равна 0."
        } else {
            // 1. Assign known fixed metals / F
            for (sym in counts.keys) {
                fixedOxidation[sym]?.let { ox ->
                    oxMap[sym] = ox
                    steps += "$sym имеет постоянную степень окисления ${formatOx(ox)} (валентность ${toRoman(abs(ox))})."
                }
            }

            // 2. Assign Oxygen (-2, except H2O2 / Na2O2 = -1, OF2 = +2)
            if ("O" in counts && "O" !in oxMap) {
                val oxO = when (clean) {
                    "H2O2", "Na2O2", "K2O2", "BaO2" -> -1
                    "OF2" -> 2
                    else -> -2
                }
                oxMap["O"] = oxO
                steps += "Кислород O почти всегда имеет степень окисления ${formatOx(oxO)} (валентность ${toRoman(abs(oxO))})."
            }

            // 3. Assign Hydrogen (+1, except metal hydrides like NaH, CaH2 -> -1)
            if ("H" in counts && "H" !in oxMap) {
                val isHydride = counts.size == 2 && counts.keys.any { it != "H" && it in metalSymbols }
                val oxH = if (isHydride) -1 else 1
                oxMap["H"] = oxH
                steps += if (isHydride) {
                    "В гидридах металлов водород H имеет степень окисления −1 (валентность I)."
                } else {
                    "Водород H в соединениях с неметаллами и кислотах имеет степень окисления +1 (валентность I)."
                }
            }

            // 4. Handle remaining unknowns (usually 1 unknown, or 2 in salts like FeSO4 / Cu(NO3)2)
            val remaining = counts.keys.filter { it !in oxMap }
            if (remaining.size == 1) {
                val unknown = remaining.first()
                val knownSum = oxMap.entries.sumOf { (k, v) -> v * counts.getValue(k) }
                val uCount = counts.getValue(unknown)
                require(uCount > 0 && knownSum % uCount == 0) {
                    "Не удаётся точно подобрать целую степень окисления для $unknown в «$pretty»"
                }
                val oxU = -knownSum / uCount
                oxMap[unknown] = oxU
                steps += "Сумма степеней окисления равна 0: ${formatOx(knownSum)} + $uCount·x = 0 ⇒ у $unknown степень окисления ${formatOx(oxU)} (валентность ${toRoman(abs(oxU))})."
            } else if (remaining.size == 2) {
                // E.g. FeSO4, Fe2(SO4)3, Cu(NO3)2, FeCl3 — resolve via anion charge if possible
                val anionMatch = matchKnownAnion(clean)
                if (anionMatch != null) {
                    val (anionEl, anionOx, anionCharge, anionCount) = anionMatch
                    val metal = remaining.firstOrNull { it != anionEl } ?: remaining.first()
                    val metalCount = counts.getValue(metal)
                    if (metalCount > 0 && (anionCharge * anionCount) % metalCount == 0) {
                        val metalOx = (anionCharge * anionCount) / metalCount
                        oxMap[metal] = metalOx
                        oxMap[anionEl] = anionOx
                        steps += "Кислотный остаток имеет заряд −$anionCharge, поэтому у $metal степень окисления ${formatOx(metalOx)} (валентность ${toRoman(abs(metalOx))})."
                        steps += "Внутри кислотного остатка у $anionEl степень окисления ${formatOx(anionOx)} (валентность ${toRoman(abs(anionOx))})."
                    }
                } else {
                    // Fallback: Cl/Br/I/S as -1/-2 when paired with a transition metal
                    val nonMetal = remaining.firstOrNull { it in setOf("Cl", "Br", "I", "S") }
                    if (nonMetal != null) {
                        val nmOx = if (nonMetal == "S") -2 else -1
                        oxMap[nonMetal] = nmOx
                        val other = remaining.first { it != nonMetal }
                        val otherCount = counts.getValue(other)
                        val knownSum = oxMap.entries.sumOf { (k, v) -> v * counts.getValue(k) }
                        if (otherCount > 0 && knownSum % otherCount == 0) {
                            val otherOx = -knownSum / otherCount
                            oxMap[other] = otherOx
                            steps += "$nonMetal в бинарной соли имеет степень окисления ${formatOx(nmOx)}, отсюда у $other: ${formatOx(otherOx)} (валентность ${toRoman(abs(otherOx))})."
                        }
                    }
                }
            }
        }

        val items = counts.map { (sym, cnt) ->
            val ox = oxMap[sym] ?: 0
            ElementValenceItem(
                symbol = sym,
                subscriptText = if (cnt == 1) "" else toSubscript(cnt),
                valenceRoman = if (ox == 0) "0" else toRoman(abs(ox)),
                oxidationStateText = formatOx(ox)
            )
        }

        val passport = buildPassport(clean, counts)
        ValenceAnalysisResult(
            prettyFormula = pretty,
            elements = items,
            explanationSteps = steps,
            passport = passport
        )
    }

    private fun buildPassport(clean: String, counts: Map<String, Int>): CompoundPassport {
        val compoundClass = when {
            counts.size == 1 -> "Простое вещество"
            clean == "H2O" -> "Вода (оксид водорода)"
            isBase(clean) -> {
                val isAmp = clean in setOf("Al(OH)3", "Zn(OH)2", "Be(OH)2", "Cr(OH)3")
                if (isAmp) "Амфотерный гидроксид" else "Основание"
            }
            isAcid(clean) -> "Кислота"
            counts.size == 2 && "O" in counts -> {
                val other = counts.keys.first { it != "O" }
                when {
                    other in setOf("Al", "Zn", "Be") -> "Амфотерный оксид"
                    other in metalSymbols -> "Основный оксид"
                    else -> "Кислотный оксид"
                }
            }
            "H" in counts && counts.keys.any { it in metalSymbols } && !clean.contains("NH4") -> "Кислая соль"
            else -> "Средняя соль"
        }

        val sol = lookupSolubility(clean)
        val solText = when {
            sol != null -> "${sol.code.fullLabel} (${sol.formula})"
            clean == "H2O" -> "Растворитель"
            clean in knownGases -> "Газ (при н. у.)"
            compoundClass.contains("оксид", ignoreCase = true) -> "Оксид (см. взаимодействие с водой)"
            else -> "См. таблицу растворимости"
        }

        return CompoundPassport(compoundClass = compoundClass, solubilityInfo = solText)
    }

    private fun isAcid(clean: String): Boolean =
        clean.startsWith("H") && clean != "H2O" && clean != "H2O2" && clean != "H2"

    private fun isBase(clean: String): Boolean =
        (clean.endsWith("OH") || clean.contains("(OH)")) && !clean.startsWith("H")

    private fun lookupSolubility(clean: String): SolubilitySelection? {
        val pretty = ChemistryMathEngine.toPrettyFormula(clean)
        for (aIdx in ChemistryReferenceData.anions.indices) {
            for (cIdx in ChemistryReferenceData.cations.indices) {
                val sel = ChemistryReferenceData.selectionFor(aIdx, cIdx)
                val baseFormula = sel.formula.removeSuffix(" ↓")
                if (baseFormula == pretty) return sel
            }
        }
        return null
    }

    private data class AnionInfo(val centralEl: String, val centralOx: Int, val charge: Int, val count: Int)

    private fun matchKnownAnion(clean: String): AnionInfo? {
        val patterns = listOf(
            Triple("SO4", "S" to 6, 2),
            Triple("SO3", "S" to 4, 2),
            Triple("NO3", "N" to 5, 1),
            Triple("CO3", "C" to 4, 2),
            Triple("SiO3", "Si" to 4, 2),
            Triple("PO4", "P" to 5, 3),
            Triple("MnO4", "Mn" to 7, 1)
        )
        for ((token, elOx, charge) in patterns) {
            val idx = clean.indexOf(token)
            if (idx >= 0) {
                val after = clean.substring(idx + token.length)
                val count = if (after.startsWith(")")) {
                    after.drop(1).takeWhile { it.isDigit() }.toIntOrNull() ?: 1
                } else 1
                return AnionInfo(elOx.first, elOx.second, charge, count)
            }
        }
        return null
    }

    private fun stripCoeff(s: String): String = s.dropWhile { it.isDigit() }.trim()

    private fun formatOx(ox: Int): String = when {
        ox > 0 -> "+$ox"
        ox < 0 -> "−${abs(ox)}"
        else -> "0"
    }

    private fun toRoman(n: Int): String = when (n) {
        1 -> "I"
        2 -> "II"
        3 -> "III"
        4 -> "IV"
        5 -> "V"
        6 -> "VI"
        7 -> "VII"
        8 -> "VIII"
        else -> n.toString()
    }

    private fun toSubscript(n: Int): String = n.toString().map {
        when (it) {
            '0' -> '₀'
            '1' -> '₁'
            '2' -> '₂'
            '3' -> '₃'
            '4' -> '₄'
            '5' -> '₅'
            '6' -> '₆'
            '7' -> '₇'
            '8' -> '₈'
            '9' -> '₉'
            else -> it
        }
    }.joinToString("")
}
