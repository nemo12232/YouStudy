package ru.shpargalka.grade8.data.calculator

import kotlin.math.abs

data class ThermalSubstance(
    val id: String,
    val name: String,
    val cSolid: Double,    // Дж/(кг·°С)
    val cLiquid: Double,   // Дж/(кг·°С)
    val cGas: Double,      // Дж/(кг·°С)
    val tMelt: Double,     // °С
    val lambda: Double,    // Дж/кг
    val tBoil: Double,     // °С
    val lVapor: Double     // Дж/кг
)

data class ThermalStage(
    val index: Int,
    val title: String,
    val formula: String,
    val calculation: String,
    val qJoules: Double,
    val tStart: Double,
    val tEnd: Double
)

data class ThermalGraphPoint(
    val cumulativeAbsQ: Double,
    val temperature: Double,
    val label: String
)

data class ThermalProcessResult(
    val substance: ThermalSubstance,
    val massKg: Double,
    val t1: Double,
    val t2: Double,
    val stages: List<ThermalStage>,
    val totalQJoules: Double,
    val points: List<ThermalGraphPoint>
) {
    fun toCopyText(): String = buildString {
        appendLine("Тепловой расчёт: ${substance.name}")
        appendLine("Дано: m = ${FormulaCalculatorEngine.formatNumber(massKg)} кг, t₁ = ${fmtT(t1)} °С, t₂ = ${fmtT(t2)} °С")
        appendLine("Этапы:")
        stages.forEach { st ->
            appendLine("  ${st.index}) ${st.title}: ${st.formula} = ${st.calculation}")
        }
        val sign = if (totalQJoules < 0) "−" else ""
        val absQ = abs(totalQJoules)
        append("Итого: Q(общ) = $sign${FormulaCalculatorEngine.formatNumber(absQ)} Дж = $sign${FormulaCalculatorEngine.formatNumber(absQ / 1000.0)} кДж")
    }

    private fun fmtT(t: Double): String = FormulaCalculatorEngine.formatNumber(t)
}

object ThermalProcessEngine {

    val substances: List<ThermalSubstance> = listOf(
        ThermalSubstance(
            id = "water",
            name = "Вода / Лёд",
            cSolid = 2100.0,
            cLiquid = 4200.0,
            cGas = 2000.0,
            tMelt = 0.0,
            lambda = 3.4e5,
            tBoil = 100.0,
            lVapor = 2.3e6
        ),
        ThermalSubstance(
            id = "iron",
            name = "Железо",
            cSolid = 460.0,
            cLiquid = 820.0,
            cGas = 460.0,
            tMelt = 1539.0,
            lambda = 2.7e5,
            tBoil = 2860.0,
            lVapor = 6.1e6
        ),
        ThermalSubstance(
            id = "copper",
            name = "Медь",
            cSolid = 400.0,
            cLiquid = 495.0,
            cGas = 400.0,
            tMelt = 1085.0,
            lambda = 2.1e5,
            tBoil = 2562.0,
            lVapor = 4.8e6
        ),
        ThermalSubstance(
            id = "aluminum",
            name = "Алюминий",
            cSolid = 920.0,
            cLiquid = 1080.0,
            cGas = 920.0,
            tMelt = 660.0,
            lambda = 3.9e5,
            tBoil = 2519.0,
            lVapor = 1.05e7
        ),
        ThermalSubstance(
            id = "lead",
            name = "Свинец",
            cSolid = 140.0,
            cLiquid = 140.0,
            cGas = 140.0,
            tMelt = 327.0,
            lambda = 2.5e4,
            tBoil = 1749.0,
            lVapor = 8.6e5
        ),
        ThermalSubstance(
            id = "alcohol",
            name = "Спирт",
            cSolid = 2000.0,
            cLiquid = 2500.0,
            cGas = 1600.0,
            tMelt = -114.0,
            lambda = 1.1e5,
            tBoil = 78.0,
            lVapor = 9.0e5
        ),
        ThermalSubstance(
            id = "paraffin",
            name = "Парафин",
            cSolid = 2900.0,
            cLiquid = 2900.0,
            cGas = 2200.0,
            tMelt = 54.0,
            lambda = 1.5e5,
            tBoil = 370.0,
            lVapor = 3.0e5
        ),
        ThermalSubstance(
            id = "steel",
            name = "Сталь",
            cSolid = 500.0,
            cLiquid = 820.0,
            cGas = 500.0,
            tMelt = 1400.0,
            lambda = 8.4e4,
            tBoil = 2750.0,
            lVapor = 6.3e6
        ),
        ThermalSubstance(
            id = "silver",
            name = "Серебро",
            cSolid = 250.0,
            cLiquid = 280.0,
            cGas = 250.0,
            tMelt = 962.0,
            lambda = 8.7e4,
            tBoil = 2162.0,
            lVapor = 2.3e6
        ),
        ThermalSubstance(
            id = "kerosene",
            name = "Керосин",
            cSolid = 1800.0,
            cLiquid = 2100.0,
            cGas = 1700.0,
            tMelt = -60.0,
            lambda = 1.0e5,
            tBoil = 180.0,
            lVapor = 2.9e5
        )
    )

    fun calculate(substance: ThermalSubstance, massKg: Double, t1: Double, t2: Double): ThermalProcessResult {
        require(massKg.isFinite() && massKg > 0.0) { "Масса должна быть больше 0" }
        require(t1.isFinite() && t2.isFinite()) { "Укажи корректную температуру" }
        require(t1 in -273.15..100_000.0 && t2 in -273.15..100_000.0) {
            "Температура не может быть ниже абсолютного нуля (−273,15 °C)"
        }
        val stages = mutableListOf<ThermalStage>()
        val points = mutableListOf<ThermalGraphPoint>()
        var cumQ = 0.0
        var stepIdx = 1

        fun fmt(v: Double) = FormulaCalculatorEngine.formatNumber(v)
        fun fmtParen(v: Double) = if (v < 0) "(${fmt(v)})" else fmt(v)
        fun fmtQ(v: Double) = if (abs(v) >= 1000.0) "${fmt(v)} Дж (${fmt(v / 1000.0)} кДж)" else "${fmt(v)} Дж"

        points += ThermalGraphPoint(0.0, t1, "${fmt(t1)}°")

        if (abs(t2 - t1) < 1e-6) {
            stages += ThermalStage(
                index = 1,
                title = "Температура не меняется",
                formula = "Q = c·m·Δt",
                calculation = "0 Дж",
                qJoules = 0.0,
                tStart = t1,
                tEnd = t2
            )
            points += ThermalGraphPoint(1.0, t2, "${fmt(t2)}°")
            return ThermalProcessResult(substance, massKg, t1, t2, stages, 0.0, points)
        }

        if (t2 > t1) {
            var cur = t1

            // 1. Solid heating up to min(t2, tMelt)
            if (cur < substance.tMelt) {
                val target = minOf(t2, substance.tMelt)
                val q = substance.cSolid * massKg * (target - cur)
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Нагревание твёрдого тела",
                    formula = "Q = c(тв)·m·(tₖ − tₙ)",
                    calculation = "${fmt(substance.cSolid)}·${fmt(massKg)}·(${fmt(target)} − ${fmtParen(cur)}) = ${fmtQ(q)}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = target
                )
                points += ThermalGraphPoint(cumQ, target, "${fmt(target)}°")
                cur = target
            }

            // 2. Melting at tMelt if t2 > tMelt
            if (cur == substance.tMelt && t2 > substance.tMelt) {
                val q = substance.lambda * massKg
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Плавление при ${fmt(substance.tMelt)} °С",
                    formula = "Q = λ·m",
                    calculation = "${fmt(substance.lambda)}·${fmt(massKg)} = ${fmtQ(q)}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = cur
                )
                points += ThermalGraphPoint(cumQ, cur, "${fmt(cur)}°")
            }

            // 3. Liquid heating up to min(t2, tBoil)
            if (cur < substance.tBoil && t2 > cur) {
                val target = minOf(t2, substance.tBoil)
                val q = substance.cLiquid * massKg * (target - cur)
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Нагревание жидкости",
                    formula = "Q = c(ж)·m·(tₖ − tₙ)",
                    calculation = "${fmt(substance.cLiquid)}·${fmt(massKg)}·(${fmt(target)} − ${fmtParen(cur)}) = ${fmtQ(q)}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = target
                )
                points += ThermalGraphPoint(cumQ, target, "${fmt(target)}°")
                cur = target
            }

            // 4. Vaporization at tBoil if t2 > tBoil
            if (cur == substance.tBoil && t2 > substance.tBoil) {
                val q = substance.lVapor * massKg
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Парообразование при ${fmt(substance.tBoil)} °С",
                    formula = "Q = L·m",
                    calculation = "${fmt(substance.lVapor)}·${fmt(massKg)} = ${fmtQ(q)}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = cur
                )
                points += ThermalGraphPoint(cumQ, cur, "${fmt(cur)}°")
            }

            // 5. Gas/vapor heating above tBoil
            if (t2 > cur) {
                val q = substance.cGas * massKg * (t2 - cur)
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Нагревание пара (газа)",
                    formula = "Q = c(п)·m·(tₖ − tₙ)",
                    calculation = "${fmt(substance.cGas)}·${fmt(massKg)}·(${fmt(t2)} − ${fmtParen(cur)}) = ${fmtQ(q)}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = t2
                )
                points += ThermalGraphPoint(cumQ, t2, "${fmt(t2)}°")
            }
        } else {
            // Reverse process: cooling, condensation, crystallization (Q < 0)
            var cur = t1

            // 1. Gas cooling down to max(t2, tBoil)
            if (cur > substance.tBoil) {
                val target = maxOf(t2, substance.tBoil)
                val q = substance.cGas * massKg * (target - cur)
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Охлаждение пара (газа)",
                    formula = "Q = c(п)·m·(tₖ − tₙ)",
                    calculation = "${fmt(substance.cGas)}·${fmt(massKg)}·(${fmt(target)} − ${fmtParen(cur)}) = −${fmtQ(abs(q))}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = target
                )
                points += ThermalGraphPoint(cumQ, target, "${fmt(target)}°")
                cur = target
            }

            // 2. Condensation at tBoil if t2 < tBoil
            if (cur == substance.tBoil && t2 < substance.tBoil) {
                val q = -substance.lVapor * massKg
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Конденсация при ${fmt(substance.tBoil)} °С",
                    formula = "Q = −L·m",
                    calculation = "−${fmt(substance.lVapor)}·${fmt(massKg)} = −${fmtQ(abs(q))}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = cur
                )
                points += ThermalGraphPoint(cumQ, cur, "${fmt(cur)}°")
            }

            // 3. Liquid cooling down to max(t2, tMelt)
            if (cur > substance.tMelt && t2 < cur) {
                val target = maxOf(t2, substance.tMelt)
                val q = substance.cLiquid * massKg * (target - cur)
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Охлаждение жидкости",
                    formula = "Q = c(ж)·m·(tₖ − tₙ)",
                    calculation = "${fmt(substance.cLiquid)}·${fmt(massKg)}·(${fmt(target)} − ${fmtParen(cur)}) = −${fmtQ(abs(q))}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = target
                )
                points += ThermalGraphPoint(cumQ, target, "${fmt(target)}°")
                cur = target
            }

            // 4. Crystallization at tMelt if t2 < tMelt
            if (cur == substance.tMelt && t2 < substance.tMelt) {
                val q = -substance.lambda * massKg
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Кристаллизация при ${fmt(substance.tMelt)} °С",
                    formula = "Q = −λ·m",
                    calculation = "−${fmt(substance.lambda)}·${fmt(massKg)} = −${fmtQ(abs(q))}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = cur
                )
                points += ThermalGraphPoint(cumQ, cur, "${fmt(cur)}°")
            }

            // 5. Solid cooling below tMelt
            if (t2 < cur) {
                val q = substance.cSolid * massKg * (t2 - cur)
                cumQ += abs(q)
                stages += ThermalStage(
                    index = stepIdx++,
                    title = "Охлаждение твёрдого тела",
                    formula = "Q = c(тв)·m·(tₖ − tₙ)",
                    calculation = "${fmt(substance.cSolid)}·${fmt(massKg)}·(${fmt(t2)} − ${fmtParen(cur)}) = −${fmtQ(abs(q))}",
                    qJoules = q,
                    tStart = cur,
                    tEnd = t2
                )
                points += ThermalGraphPoint(cumQ, t2, "${fmt(t2)}°")
            }
        }

        val totalQ = stages.sumOf { it.qJoules }
        return ThermalProcessResult(
            substance = substance,
            massKg = massKg,
            t1 = t1,
            t2 = t2,
            stages = stages,
            totalQJoules = totalQ,
            points = points
        )
    }
}
