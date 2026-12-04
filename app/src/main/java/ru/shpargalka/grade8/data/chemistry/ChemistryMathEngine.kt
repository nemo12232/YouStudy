package ru.shpargalka.grade8.data.chemistry

import java.math.BigInteger
import kotlin.math.abs

data class ElementMassShare(
    val symbol: String,
    val nameRu: String,
    val atomCount: Int,
    val atomicMass: Double,
    val totalMass: Double,
    val massPercent: Double
)

data class MolarMassResult(
    val normalizedFormula: String,
    val molarMass: Double,
    val breakdown: List<ElementMassShare>
)

data class BalancedEquationResult(
    val formattedEquation: String,
    val coefficients: List<Int>
)

object ChemistryMathEngine {

    private val elementBySymbol: Map<String, ChemicalElement> by lazy {
        ChemistryReferenceData.elements.associateBy { it.symbol }
    }

    private fun elementAtomicMass(el: ChemicalElement): Double =
        el.roundedMass.replace(',', '.').toDouble()

    /**
     * Normalizes Unicode subscripts/superscripts and whitespace into parseable ASCII digits.
     */
    fun normalizeInput(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            sb.append(
                when (ch) {
                    '₀' -> '0'
                    '₁' -> '1'
                    '₂' -> '2'
                    '₃' -> '3'
                    '₄' -> '4'
                    '₅' -> '5'
                    '₆' -> '6'
                    '₇' -> '7'
                    '₈' -> '8'
                    '₉' -> '9'
                    '↑', '↓' -> ' '
                    else -> ch
                }
            )
        }
        return sb.toString().trim()
    }

    /**
     * Formats ASCII digits after letters or closing brackets as crisp Unicode subscripts (H2SO4 -> H₂SO₄).
     * Keeps leading stoichiometric coefficients normal (2H2O -> 2H₂O, CuSO4·5H2O -> CuSO₄·5H₂O).
     */
    fun toPrettyFormula(raw: String): String {
        val cleaned = normalizeInput(raw).replace(" ", "")
        val sb = StringBuilder(cleaned.length)
        var afterDot = false
        for (i in cleaned.indices) {
            val ch = cleaned[i]
            if (ch == '·' || ch == '*' || ch == '.') {
                sb.append('·')
                afterDot = true
                continue
            }
            if (ch.isDigit()) {
                val prev = if (i > 0) cleaned[i - 1] else ' '
                val isLeadingCoeff = i == 0 || afterDot || (prev.isDigit() && sb.lastOrNull()?.isDigit() == true)
                if (isLeadingCoeff) {
                    sb.append(ch)
                } else {
                    sb.append(digitToSubscript(ch))
                }
            } else {
                afterDot = false
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Parses a chemical formula including nested (), [], and hydrates (CuSO4·5H2O).
     * Returns map of element symbol -> atom count, or throws IllegalArgumentException on syntax error.
     */
    fun parseFormula(input: String): Map<String, Int> {
        val cleaned = normalizeInput(input).replace(" ", "")
        require(cleaned.isNotEmpty()) { "Введи химическую формулу (например, H₂SO₄)" }
        require(!cleaned.any { it in '\u0400'..'\u04FF' }) {
            "В химических формулах используй латинские буквы (например, H₂O или CaCO₃ вместо русских букв)"
        }

        // Split hydrates like CuSO4·5H2O or CuSO4*5H2O
        val parts = cleaned.split('·', '*')
        val totalCounts = linkedMapOf<String, Int>()

        for (part in parts) {
            require(part.isNotEmpty()) { "Некорректная запись кристаллогидрата" }
            var idx = 0
            var partMultiplier = 0L
            while (idx < part.length && part[idx].isDigit()) {
                partMultiplier = (partMultiplier * 10L + (part[idx] - '0')).coerceAtMost(100_000L)
                idx++
            }
            val multInt = if (partMultiplier == 0L) 1 else partMultiplier.toInt()
            require(multInt in 1..10_000) { "Слишком большой коэффициент в формуле" }
            val subCounts = parseSingleSpecies(part.substring(idx))
            for ((sym, cnt) in subCounts) {
                val sum = totalCounts.getOrDefault(sym, 0).toLong() + cnt.toLong() * multInt.toLong()
                require(sum <= 100_000L) { "Слишком большой индекс у элемента $sym" }
                totalCounts[sym] = sum.toInt()
            }
        }

        require(totalCounts.isNotEmpty()) { "Не найдены химические элементы" }
        return totalCounts
    }

    private fun parseSingleSpecies(s: String): Map<String, Int> {
        require(s.isNotEmpty()) { "Укажи формулу вещества" }
        var pos = 0

        fun parseGroup(closingChar: Char?): Map<String, Int> {
            val counts = linkedMapOf<String, Int>()
            while (pos < s.length) {
                val ch = s[pos]
                if (closingChar != null && ch == closingChar) {
                    pos++
                    return counts
                }
                when {
                    ch == '(' || ch == '[' -> {
                        val expectedClose = if (ch == '(') ')' else ']'
                        pos++
                        val inner = parseGroup(expectedClose)
                        require(inner.isNotEmpty()) { "Пустые скобки в формуле «$s»" }
                        val mult = readNumber(s, pos).also { pos = it.second }.first
                        for ((sym, cnt) in inner) {
                            val sum = counts.getOrDefault(sym, 0).toLong() + cnt.toLong() * mult.toLong()
                            require(sum <= 100_000L) { "Слишком большой индекс у элемента $sym" }
                            counts[sym] = sum.toInt()
                        }
                    }

                    ch in 'A'..'Z' -> {
                        val start = pos
                        pos++
                        while (pos < s.length && s[pos] in 'a'..'z') {
                            pos++
                        }
                        val symbol = s.substring(start, pos)
                        require(elementBySymbol.containsKey(symbol)) {
                            "Элемент «$symbol» не найден в Таблице Менделеева (проверь регистр: Cl, Fe, Na)"
                        }
                        val mult = readNumber(s, pos).also { pos = it.second }.first
                        val sum = counts.getOrDefault(symbol, 0).toLong() + mult.toLong()
                        require(sum <= 100_000L) { "Слишком большой индекс у элемента $symbol" }
                        counts[symbol] = sum.toInt()
                    }

                    ch in 'a'..'z' -> {
                        throw IllegalArgumentException("Символ элемента должен начинаться с заглавной латинской буквы (например, Fe, Cl, Na)")
                    }

                    else -> throw IllegalArgumentException("Неожиданный символ «$ch» в формуле «$s»")
                }
            }
            if (closingChar != null) {
                throw IllegalArgumentException("Не закрыта скобка «$closingChar»")
            }
            return counts
        }

        return parseGroup(null)
    }

    private fun readNumber(s: String, startPos: Int): Pair<Int, Int> {
        var pos = startPos
        var num = 0L
        while (pos < s.length && s[pos].isDigit()) {
            num = num * 10L + (s[pos] - '0')
            require(num <= 10_000L) { "Слишком большой индекс в формуле" }
            pos++
        }
        return (if (num == 0L) 1 else num.toInt()) to pos
    }

    /**
     * Calculates molar mass Mr (g/mol) and element mass fractions ω (%) from the local Periodic Table.
     */
    fun calculateMolarMass(rawFormula: String): Result<MolarMassResult> = runCatching {
        val counts = parseFormula(rawFormula)
        var totalMr = 0.0
        val temp = counts.map { (sym, cnt) ->
            val el = elementBySymbol.getValue(sym)
            val ar = elementAtomicMass(el)
            val partMass = ar * cnt
            totalMr += partMass
            Triple(el, cnt, partMass)
        }
        require(totalMr > 0.0) { "Нулевая молярная масса" }

        val breakdown = temp.map { (el, cnt, partMass) ->
            ElementMassShare(
                symbol = el.symbol,
                nameRu = el.nameRu,
                atomCount = cnt,
                atomicMass = elementAtomicMass(el),
                totalMass = partMass,
                massPercent = (partMass / totalMr) * 100.0
            )
        }

        MolarMassResult(
            normalizedFormula = toPrettyFormula(rawFormula),
            molarMass = totalMr,
            breakdown = breakdown
        )
    }

    /**
     * Balances a chemical reaction using exact Rational Gaussian Elimination (RREF over Q).
     * Supports arrows: ->, =>, →, =
     */
    fun balanceEquation(rawEquation: String): Result<BalancedEquationResult> = runCatching {
        val normalized = normalizeInput(rawEquation)
        require(normalized.isNotEmpty()) { "Введите уравнение реакции" }

        val arrowRegex = Regex("(->|=>|→|=)")
        val sides = normalized.split(arrowRegex)
        require(sides.size == 2) { "Укажите одну стрелку (->, → или =) между реагентами и продуктами" }

        val lhsRaw = sides[0].split('+').map { stripLeadingCoefficient(it.trim()) }.filter { it.isNotEmpty() }
        val rhsRaw = sides[1].split('+').map { stripLeadingCoefficient(it.trim()) }.filter { it.isNotEmpty() }
        require(lhsRaw.isNotEmpty() && rhsRaw.isNotEmpty()) { "Укажите вещества с обеих сторон реакции" }

        val allSpeciesRaw = lhsRaw + rhsRaw
        val speciesMaps = allSpeciesRaw.map { parseFormula(it) }
        val elements = speciesMaps.flatMap { it.keys }.distinct()

        val numRows = elements.size
        val numCols = allSpeciesRaw.size

        // Build matrix A (numRows x numCols): +count for LHS, -count for RHS
        val matrix = Array(numRows) { r ->
            val el = elements[r]
            Array(numCols) { c ->
                val cnt = speciesMaps[c][el] ?: 0
                val signed = if (c < lhsRaw.size) cnt else -cnt
                Rational.of(signed.toLong())
            }
        }

        // Gaussian elimination to Reduced Row Echelon Form (RREF)
        val pivotCols = mutableListOf<Int>()
        var pivotRow = 0
        for (col in 0 until numCols) {
            if (pivotRow >= numRows) break
            var sel = -1
            for (r in pivotRow until numRows) {
                if (!matrix[r][col].isZero) {
                    sel = r
                    break
                }
            }
            if (sel == -1) continue

            // Swap rows
            if (sel != pivotRow) {
                val tmp = matrix[pivotRow]
                matrix[pivotRow] = matrix[sel]
                matrix[sel] = tmp
            }

            // Normalize pivot row
            val pivotVal = matrix[pivotRow][col]
            for (c in col until numCols) {
                matrix[pivotRow][c] = matrix[pivotRow][c] / pivotVal
            }

            // Eliminate column in all other rows
            for (r in 0 until numRows) {
                if (r != pivotRow && !matrix[r][col].isZero) {
                    val factor = matrix[r][col]
                    for (c in col until numCols) {
                        matrix[r][c] = matrix[r][c] - factor * matrix[pivotRow][c]
                    }
                }
            }

            pivotCols.add(col)
            pivotRow++
        }

        val freeCols = (0 until numCols).filter { it !in pivotCols }
        require(freeCols.isNotEmpty()) { "Эту реакцию невозможно уравнять (нет нетривиального решения)" }
        require(freeCols.size == 1) { "Уравнение имеет бесконечно много независимых решений — проверь формулы веществ" }

        val freeCol = freeCols.first()
        val solution = Array(numCols) { Rational.ZERO }
        solution[freeCol] = Rational.ONE
        for (r in pivotCols.indices) {
            val pCol = pivotCols[r]
            solution[pCol] = -matrix[r][freeCol]
        }

        // Convert rational vector to smallest positive integers
        var lcmDen = BigInteger.ONE
        for (x in solution) {
            lcmDen = lcm(lcmDen, x.den)
        }
        val intVec = solution.map { (it.num * (lcmDen / it.den)) }
        val sign = if (intVec.all { it < BigInteger.ZERO }) BigInteger.valueOf(-1) else BigInteger.ONE
        val signedVec = intVec.map { it * sign }

        require(signedVec.all { it > BigInteger.ZERO }) {
            "Невозможно подобрать положительные коэффициенты — проверь элементы слева и справа"
        }

        var g = signedVec.first()
        for (v in signedVec.drop(1)) {
            g = g.gcd(v)
        }
        val coeffs = signedVec.map {
            val reduced = it / g
            require(reduced <= BigInteger.valueOf(100_000L)) {
                "Слишком большие коэффициенты — проверь правильность формул"
            }
            reduced.toInt()
        }

        // Double-check conservation of every element
        for (el in elements) {
            val lhsSum = lhsRaw.indices.sumOf { i -> (speciesMaps[i][el] ?: 0) * coeffs[i] }
            val rhsSum = rhsRaw.indices.sumOf { j -> (speciesMaps[lhsRaw.size + j][el] ?: 0) * coeffs[lhsRaw.size + j] }
            require(lhsSum == rhsSum) { "Ошибка проверки баланса для элемента $el" }
        }

        val lhsFormatted = lhsRaw.indices.joinToString(" + ") { i ->
            val c = coeffs[i]
            val f = toPrettyFormula(lhsRaw[i])
            if (c == 1) f else "$c$f"
        }
        val rhsFormatted = rhsRaw.indices.joinToString(" + ") { j ->
            val c = coeffs[lhsRaw.size + j]
            val f = toPrettyFormula(rhsRaw[j])
            if (c == 1) f else "$c$f"
        }

        BalancedEquationResult(
            formattedEquation = "$lhsFormatted → $rhsFormatted",
            coefficients = coeffs
        )
    }

    private fun stripLeadingCoefficient(species: String): String {
        var i = 0
        while (i < species.length && species[i].isDigit()) i++
        return species.substring(i).trim()
    }

    private fun lcm(a: BigInteger, b: BigInteger): BigInteger {
        if (a == BigInteger.ZERO || b == BigInteger.ZERO) return BigInteger.ZERO
        return (a / a.gcd(b) * b).abs()
    }

    private fun digitToSubscript(ch: Char): Char = when (ch) {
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
        else -> ch
    }

    private class Rational private constructor(val num: BigInteger, val den: BigInteger) {
        val isZero: Boolean get() = num == BigInteger.ZERO

        operator fun plus(other: Rational): Rational =
            create(num * other.den + other.num * den, den * other.den)

        operator fun minus(other: Rational): Rational =
            create(num * other.den - other.num * den, den * other.den)

        operator fun times(other: Rational): Rational =
            create(num * other.num, den * other.den)

        operator fun div(other: Rational): Rational =
            create(num * other.den, den * other.num)

        operator fun unaryMinus(): Rational = Rational(num.negate(), den)

        companion object {
            val ZERO = Rational(BigInteger.ZERO, BigInteger.ONE)
            val ONE = Rational(BigInteger.ONE, BigInteger.ONE)

            fun of(n: Long): Rational = Rational(BigInteger.valueOf(n), BigInteger.ONE)

            fun create(n: BigInteger, d: BigInteger): Rational {
                require(d != BigInteger.ZERO)
                if (n == BigInteger.ZERO) return ZERO
                val sign = if (d < BigInteger.ZERO) BigInteger.valueOf(-1) else BigInteger.ONE
                val sn = n * sign
                val sd = d * sign
                val g = sn.abs().gcd(sd)
                return Rational(sn / g, sd / g)
            }
        }
    }
}
