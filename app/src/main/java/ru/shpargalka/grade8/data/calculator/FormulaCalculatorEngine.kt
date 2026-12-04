package ru.shpargalka.grade8.data.calculator

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

data class UnitOption(
    val label: String,
    val toBaseFactor: Double
)

data class FormulaVar(
    val key: String,
    val symbol: String,
    val name: String,
    val baseUnit: String,
    val units: List<UnitOption>,
    val defaultValue: String = ""
)

data class CalculationResult(
    val derivedFormula: String,
    val answerLine: String,
    val steps: List<String>,
    val fullCopyText: String
)

data class FormulaTemplate(
    val id: String,
    val subject: String,
    val title: String,
    val displayFormula: String,
    val variables: List<FormulaVar>,
    val solve: (targetKey: String, siValues: Map<String, Double>) -> Pair<String, Double>?
)

object FormulaCalculatorEngine {

    private val massPhysicsUnits = listOf(UnitOption("кг", 1.0), UnitOption("г", 0.001))
    private val massChemUnits = listOf(UnitOption("г", 1.0), UnitOption("кг", 1000.0), UnitOption("мг", 0.001))
    private val energyUnits = listOf(UnitOption("Дж", 1.0), UnitOption("кДж", 1000.0), UnitOption("МДж", 1e6))
    private val timeUnits = listOf(UnitOption("с", 1.0), UnitOption("мин", 60.0), UnitOption("ч", 3600.0))
    private val lengthUnits = listOf(UnitOption("м", 1.0), UnitOption("см", 0.01), UnitOption("мм", 0.001))
    private val areaSiUnits = listOf(UnitOption("м²", 1.0), UnitOption("см²", 1e-4), UnitOption("мм²", 1e-6))
    private val currentUnits = listOf(UnitOption("А", 1.0), UnitOption("мА", 0.001))
    private val voltageUnits = listOf(UnitOption("В", 1.0), UnitOption("кВ", 1000.0), UnitOption("мВ", 0.001))
    private val resistanceUnits = listOf(UnitOption("Ом", 1.0), UnitOption("кОм", 1000.0))
    private val powerUnits = listOf(UnitOption("Вт", 1.0), UnitOption("кВт", 1000.0))
    private val chargeUnits = listOf(UnitOption("Кл", 1.0), UnitOption("мкКл", 1e-6), UnitOption("нКл", 1e-9))
    private val magneticUnits = listOf(UnitOption("Тл", 1.0), UnitOption("мТл", 0.001))
    private val volumeChemUnits = listOf(UnitOption("л", 1.0), UnitOption("мл", 0.001), UnitOption("м³", 1000.0))

    val templates: List<FormulaTemplate> = listOf(
        // 1. Q = c·m·Δt
        FormulaTemplate(
            id = "heat_cmdt",
            subject = "Физика",
            title = "Количество теплоты (нагревание)",
            displayFormula = "Q = c·m·Δt",
            variables = listOf(
                FormulaVar("Q", "Q", "Количество теплоты", "Дж", energyUnits),
                FormulaVar("c", "c", "Удельная теплоёмкость", "Дж/(кг·°С)", listOf(UnitOption("Дж/(кг·°С)", 1.0)), "4200"),
                FormulaVar("m", "m", "Масса тела", "кг", massPhysicsUnits),
                FormulaVar("dt", "Δt", "Изменение температуры", "°С", listOf(UnitOption("°С", 1.0)))
            ),
            solve = { target, v ->
                when (target) {
                    "Q" -> "Q = c · m · Δt" to (v.getValue("c") * v.getValue("m") * v.getValue("dt"))
                    "c" -> safeDiv("c = Q / (m · Δt)", v.getValue("Q"), v.getValue("m") * v.getValue("dt"))
                    "m" -> safeDiv("m = Q / (c · Δt)", v.getValue("Q"), v.getValue("c") * v.getValue("dt"))
                    "dt" -> safeDiv("Δt = Q / (c · m)", v.getValue("Q"), v.getValue("c") * v.getValue("m"))
                    else -> null
                }
            }
        ),
        // 2. Q = q·m
        FormulaTemplate(
            id = "heat_fuel",
            subject = "Физика",
            title = "Сгорание топлива",
            displayFormula = "Q = q·m",
            variables = listOf(
                FormulaVar("Q", "Q", "Количество теплоты", "Дж", energyUnits),
                FormulaVar("q", "q", "Удельная теплота сгорания", "Дж/кг", listOf(UnitOption("Дж/кг", 1.0), UnitOption("МДж/кг", 1e6))),
                FormulaVar("m", "m", "Масса топлива", "кг", massPhysicsUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "Q" -> "Q = q · m" to (v.getValue("q") * v.getValue("m"))
                    "q" -> safeDiv("q = Q / m", v.getValue("Q"), v.getValue("m"))
                    "m" -> safeDiv("m = Q / q", v.getValue("Q"), v.getValue("q"))
                    else -> null
                }
            }
        ),
        // 3. Q = λ·m
        FormulaTemplate(
            id = "heat_melt",
            subject = "Физика",
            title = "Плавление / отвердевание",
            displayFormula = "Q = λ·m",
            variables = listOf(
                FormulaVar("Q", "Q", "Количество теплоты", "Дж", energyUnits),
                FormulaVar("lam", "λ", "Удельная теплота плавления", "Дж/кг", listOf(UnitOption("Дж/кг", 1.0), UnitOption("кДж/кг", 1000.0)), "340000"),
                FormulaVar("m", "m", "Масса вещества", "кг", massPhysicsUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "Q" -> "Q = λ · m" to (v.getValue("lam") * v.getValue("m"))
                    "lam" -> safeDiv("λ = Q / m", v.getValue("Q"), v.getValue("m"))
                    "m" -> safeDiv("m = Q / λ", v.getValue("Q"), v.getValue("lam"))
                    else -> null
                }
            }
        ),
        // 4. Q = L·m
        FormulaTemplate(
            id = "heat_vapor",
            subject = "Физика",
            title = "Парообразование / конденсация",
            displayFormula = "Q = L·m",
            variables = listOf(
                FormulaVar("Q", "Q", "Количество теплоты", "Дж", energyUnits),
                FormulaVar("L", "L", "Удельная теплота парообразования", "Дж/кг", listOf(UnitOption("Дж/кг", 1.0), UnitOption("МДж/кг", 1e6)), "2300000"),
                FormulaVar("m", "m", "Масса жидкости / пара", "кг", massPhysicsUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "Q" -> "Q = L · m" to (v.getValue("L") * v.getValue("m"))
                    "L" -> safeDiv("L = Q / m", v.getValue("Q"), v.getValue("m"))
                    "m" -> safeDiv("m = Q / L", v.getValue("Q"), v.getValue("L"))
                    else -> null
                }
            }
        ),
        // 5. φ = (ρ / ρ₀)·100%
        FormulaTemplate(
            id = "humidity",
            subject = "Физика",
            title = "Относительная влажность воздуха",
            displayFormula = "φ = (ρ / ρ₀)·100%",
            variables = listOf(
                FormulaVar("phi", "φ", "Относительная влажность", "%", listOf(UnitOption("%", 1.0))),
                FormulaVar("rho", "ρ", "Плотность водяного пара", "г/м³", listOf(UnitOption("г/м³", 1.0))),
                FormulaVar("rho0", "ρ₀", "Плотность насыщенного пара", "г/м³", listOf(UnitOption("г/м³", 1.0)))
            ),
            solve = { target, v ->
                when (target) {
                    "phi" -> safeDiv("φ = (ρ / ρ₀) · 100%", v.getValue("rho") * 100.0, v.getValue("rho0"))
                    "rho" -> "ρ = (φ · ρ₀) / 100%" to (v.getValue("phi") * v.getValue("rho0") / 100.0)
                    "rho0" -> safeDiv("ρ₀ = (ρ · 100%) / φ", v.getValue("rho") * 100.0, v.getValue("phi"))
                    else -> null
                }
            }
        ),
        // 6. η = (A(пол) / Q₁)·100%
        FormulaTemplate(
            id = "efficiency",
            subject = "Физика",
            title = "КПД теплового двигателя",
            displayFormula = "η = (A(пол) / Q₁)·100%",
            variables = listOf(
                FormulaVar("eta", "η", "КПД двигателя", "%", listOf(UnitOption("%", 1.0))),
                FormulaVar("A", "A(пол)", "Полезная работа", "Дж", energyUnits),
                FormulaVar("Q1", "Q₁", "Затраченная теплота", "Дж", energyUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "eta" -> safeDiv("η = (A(пол) / Q₁) · 100%", v.getValue("A") * 100.0, v.getValue("Q1"))
                    "A" -> "A(пол) = (η · Q₁) / 100%" to (v.getValue("eta") * v.getValue("Q1") / 100.0)
                    "Q1" -> safeDiv("Q₁ = (A(пол) · 100%) / η", v.getValue("A") * 100.0, v.getValue("eta"))
                    else -> null
                }
            }
        ),
        // 7. Закон Кулона
        FormulaTemplate(
            id = "coulomb",
            subject = "Физика",
            title = "Закон Кулона",
            displayFormula = "F = k·|q₁|·|q₂| / r²",
            variables = listOf(
                FormulaVar("F", "F", "Сила взаимодействия", "Н", listOf(UnitOption("Н", 1.0), UnitOption("мН", 0.001))),
                FormulaVar("q1", "q₁", "Заряд 1", "Кл", chargeUnits),
                FormulaVar("q2", "q₂", "Заряд 2", "Кл", chargeUnits),
                FormulaVar("r", "r", "Расстояние между зарядами", "м", lengthUnits)
            ),
            solve = { target, v ->
                val k = 9e9
                when (target) {
                    "F" -> safeDiv("F = k·|q₁|·|q₂| / r²  (k = 9·10⁹)", k * abs(v.getValue("q1")) * abs(v.getValue("q2")), v.getValue("r").pow(2))
                    "q1" -> safeDiv("|q₁| = F·r² / (k·|q₂|)", v.getValue("F") * v.getValue("r").pow(2), k * abs(v.getValue("q2")))
                    "q2" -> safeDiv("|q₂| = F·r² / (k·|q₁|)", v.getValue("F") * v.getValue("r").pow(2), k * abs(v.getValue("q1")))
                    "r" -> {
                        val f = v.getValue("F")
                        if (f <= 0.0) null else "r = √(k·|q₁|·|q₂| / F)" to sqrt(k * abs(v.getValue("q1")) * abs(v.getValue("q2")) / f)
                    }
                    else -> null
                }
            }
        ),
        // 8. q = N·e
        FormulaTemplate(
            id = "charge_ne",
            subject = "Физика",
            title = "Заряд и число электронов",
            displayFormula = "q = N·e",
            variables = listOf(
                FormulaVar("q", "q", "Электрический заряд", "Кл", chargeUnits),
                FormulaVar("N", "N", "Число электронов", "шт.", listOf(UnitOption("шт.", 1.0)))
            ),
            solve = { target, v ->
                val e = 1.6e-19
                when (target) {
                    "q" -> "q = N · e  (e = 1,6·10⁻¹⁹ Кл)" to (v.getValue("N") * e)
                    "N" -> "N = q / e  (e = 1,6·10⁻¹⁹ Кл)" to (abs(v.getValue("q")) / e)
                    else -> null
                }
            }
        ),
        // 9. I = q / t
        FormulaTemplate(
            id = "current_qt",
            subject = "Физика",
            title = "Сила тока",
            displayFormula = "I = q / t",
            variables = listOf(
                FormulaVar("I", "I", "Сила тока", "А", currentUnits),
                FormulaVar("q", "q", "Заряд", "Кл", chargeUnits),
                FormulaVar("t", "t", "Время", "с", timeUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "I" -> safeDiv("I = q / t", v.getValue("q"), v.getValue("t"))
                    "q" -> "q = I · t" to (v.getValue("I") * v.getValue("t"))
                    "t" -> safeDiv("t = q / I", v.getValue("q"), v.getValue("I"))
                    else -> null
                }
            }
        ),
        // 10. U = A / q
        FormulaTemplate(
            id = "voltage_aq",
            subject = "Физика",
            title = "Электрическое напряжение",
            displayFormula = "U = A / q",
            variables = listOf(
                FormulaVar("U", "U", "Напряжение", "В", voltageUnits),
                FormulaVar("A", "A", "Работа тока", "Дж", energyUnits),
                FormulaVar("q", "q", "Заряд", "Кл", chargeUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "U" -> safeDiv("U = A / q", v.getValue("A"), v.getValue("q"))
                    "A" -> "A = U · q" to (v.getValue("U") * v.getValue("q"))
                    "q" -> safeDiv("q = A / U", v.getValue("A"), v.getValue("U"))
                    else -> null
                }
            }
        ),
        // 11. Закон Ома I = U / R
        FormulaTemplate(
            id = "ohm_law",
            subject = "Физика",
            title = "Закон Ома для участка цепи",
            displayFormula = "I = U / R",
            variables = listOf(
                FormulaVar("I", "I", "Сила тока", "А", currentUnits),
                FormulaVar("U", "U", "Напряжение", "В", voltageUnits),
                FormulaVar("R", "R", "Сопротивление", "Ом", resistanceUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "I" -> safeDiv("I = U / R", v.getValue("U"), v.getValue("R"))
                    "U" -> "U = I · R" to (v.getValue("I") * v.getValue("R"))
                    "R" -> safeDiv("R = U / I", v.getValue("U"), v.getValue("I"))
                    else -> null
                }
            }
        ),
        // 12. R = ρ·l / S
        FormulaTemplate(
            id = "resistance_rls",
            subject = "Физика",
            title = "Сопротивление проводника",
            displayFormula = "R = ρ·l / S",
            variables = listOf(
                FormulaVar("R", "R", "Сопротивление", "Ом", resistanceUnits),
                FormulaVar("rho", "ρ", "Удельное сопротивление", "Ом·м", listOf(UnitOption("Ом·мм²/м", 1e-6), UnitOption("Ом·м", 1.0)), "0.017"),
                FormulaVar("l", "l", "Длина проводника", "м", lengthUnits),
                FormulaVar("S", "S", "Площадь сечения", "м²", listOf(UnitOption("мм²", 1e-6), UnitOption("см²", 1e-4), UnitOption("м²", 1.0)))
            ),
            solve = { target, v ->
                when (target) {
                    "R" -> safeDiv("R = ρ · l / S", v.getValue("rho") * v.getValue("l"), v.getValue("S"))
                    "rho" -> safeDiv("ρ = R · S / l", v.getValue("R") * v.getValue("S"), v.getValue("l"))
                    "l" -> safeDiv("l = R · S / ρ", v.getValue("R") * v.getValue("S"), v.getValue("rho"))
                    "S" -> safeDiv("S = ρ · l / R", v.getValue("rho") * v.getValue("l"), v.getValue("R"))
                    else -> null
                }
            }
        ),
        // 13. Последовательное соединение
        FormulaTemplate(
            id = "series_r",
            subject = "Физика",
            title = "Последовательное соединение",
            displayFormula = "R = R₁ + R₂",
            variables = listOf(
                FormulaVar("R", "R", "Общее сопротивление", "Ом", resistanceUnits),
                FormulaVar("R1", "R₁", "Сопротивление 1", "Ом", resistanceUnits),
                FormulaVar("R2", "R₂", "Сопротивление 2", "Ом", resistanceUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "R" -> "R = R₁ + R₂" to (v.getValue("R1") + v.getValue("R2"))
                    "R1" -> "R₁ = R − R₂" to (v.getValue("R") - v.getValue("R2"))
                    "R2" -> "R₂ = R − R₁" to (v.getValue("R") - v.getValue("R1"))
                    else -> null
                }
            }
        ),
        // 14. Параллельное соединение
        FormulaTemplate(
            id = "parallel_r",
            subject = "Физика",
            title = "Параллельное соединение",
            displayFormula = "1/R = 1/R₁ + 1/R₂",
            variables = listOf(
                FormulaVar("R", "R", "Общее сопротивление", "Ом", resistanceUnits),
                FormulaVar("R1", "R₁", "Сопротивление 1", "Ом", resistanceUnits),
                FormulaVar("R2", "R₂", "Сопротивление 2", "Ом", resistanceUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "R" -> safeDiv("R = (R₁ · R₂) / (R₁ + R₂)", v.getValue("R1") * v.getValue("R2"), v.getValue("R1") + v.getValue("R2"))
                    "R1" -> safeDiv("R₁ = (R · R₂) / (R₂ − R)", v.getValue("R") * v.getValue("R2"), v.getValue("R2") - v.getValue("R"))
                    "R2" -> safeDiv("R₂ = (R · R₁) / (R₁ − R)", v.getValue("R") * v.getValue("R1"), v.getValue("R1") - v.getValue("R"))
                    else -> null
                }
            }
        ),
        // 15. A = U·I·t
        FormulaTemplate(
            id = "work_uit",
            subject = "Физика",
            title = "Работа электрического тока",
            displayFormula = "A = U·I·t",
            variables = listOf(
                FormulaVar("A", "A", "Работа тока", "Дж", energyUnits),
                FormulaVar("U", "U", "Напряжение", "В", voltageUnits),
                FormulaVar("I", "I", "Сила тока", "А", currentUnits),
                FormulaVar("t", "t", "Время", "с", timeUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "A" -> "A = U · I · t" to (v.getValue("U") * v.getValue("I") * v.getValue("t"))
                    "U" -> safeDiv("U = A / (I · t)", v.getValue("A"), v.getValue("I") * v.getValue("t"))
                    "I" -> safeDiv("I = A / (U · t)", v.getValue("A"), v.getValue("U") * v.getValue("t"))
                    "t" -> safeDiv("t = A / (U · I)", v.getValue("A"), v.getValue("U") * v.getValue("I"))
                    else -> null
                }
            }
        ),
        // 16. P = U·I
        FormulaTemplate(
            id = "power_ui",
            subject = "Физика",
            title = "Мощность электрического тока",
            displayFormula = "P = U·I",
            variables = listOf(
                FormulaVar("P", "P", "Мощность", "Вт", powerUnits),
                FormulaVar("U", "U", "Напряжение", "В", voltageUnits),
                FormulaVar("I", "I", "Сила тока", "А", currentUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "P" -> "P = U · I" to (v.getValue("U") * v.getValue("I"))
                    "U" -> safeDiv("U = P / I", v.getValue("P"), v.getValue("I"))
                    "I" -> safeDiv("I = P / U", v.getValue("P"), v.getValue("U"))
                    else -> null
                }
            }
        ),
        // 17. Закон Джоуля—Ленца Q = I²·R·t
        FormulaTemplate(
            id = "joule_lenz",
            subject = "Физика",
            title = "Закон Джоуля—Ленца",
            displayFormula = "Q = I²·R·t",
            variables = listOf(
                FormulaVar("Q", "Q", "Количество теплоты", "Дж", energyUnits),
                FormulaVar("I", "I", "Сила тока", "А", currentUnits),
                FormulaVar("R", "R", "Сопротивление", "Ом", resistanceUnits),
                FormulaVar("t", "t", "Время", "с", timeUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "Q" -> "Q = I² · R · t" to (v.getValue("I").pow(2) * v.getValue("R") * v.getValue("t"))
                    "I" -> {
                        val denom = v.getValue("R") * v.getValue("t")
                        if (denom <= 0.0 || v.getValue("Q") < 0.0) null else "I = √(Q / (R · t))" to sqrt(v.getValue("Q") / denom)
                    }
                    "R" -> safeDiv("R = Q / (I² · t)", v.getValue("Q"), v.getValue("I").pow(2) * v.getValue("t"))
                    "t" -> safeDiv("t = Q / (I² · R)", v.getValue("Q"), v.getValue("I").pow(2) * v.getValue("R"))
                    else -> null
                }
            }
        ),
        // 18. Сила Ампера F = B·I·l
        FormulaTemplate(
            id = "ampere_force",
            subject = "Физика",
            title = "Сила Ампера",
            displayFormula = "Fₐ = B·I·l",
            variables = listOf(
                FormulaVar("F", "Fₐ", "Сила Ампера", "Н", listOf(UnitOption("Н", 1.0), UnitOption("мН", 0.001))),
                FormulaVar("B", "B", "Магнитная индукция", "Тл", magneticUnits),
                FormulaVar("I", "I", "Сила тока", "А", currentUnits),
                FormulaVar("l", "l", "Длина проводника", "м", lengthUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "F" -> "Fₐ = B · I · l" to (v.getValue("B") * v.getValue("I") * v.getValue("l"))
                    "B" -> safeDiv("B = Fₐ / (I · l)", v.getValue("F"), v.getValue("I") * v.getValue("l"))
                    "I" -> safeDiv("I = Fₐ / (B · l)", v.getValue("F"), v.getValue("B") * v.getValue("l"))
                    "l" -> safeDiv("l = Fₐ / (B · I)", v.getValue("F"), v.getValue("B") * v.getValue("I"))
                    else -> null
                }
            }
        ),
        // 19. Магнитный поток Φ = B·S
        FormulaTemplate(
            id = "magnetic_flux",
            subject = "Физика",
            title = "Магнитный поток",
            displayFormula = "Φ = B·S",
            variables = listOf(
                FormulaVar("Phi", "Φ", "Магнитный поток", "Вб", listOf(UnitOption("Вб", 1.0), UnitOption("мВб", 0.001))),
                FormulaVar("B", "B", "Магнитная индукция", "Тл", magneticUnits),
                FormulaVar("S", "S", "Площадь контура", "м²", areaSiUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "Phi" -> "Φ = B · S" to (v.getValue("B") * v.getValue("S"))
                    "B" -> safeDiv("B = Φ / S", v.getValue("Phi"), v.getValue("S"))
                    "S" -> safeDiv("S = Φ / B", v.getValue("Phi"), v.getValue("B"))
                    else -> null
                }
            }
        ),
        // 20. Химия: n = m / M
        FormulaTemplate(
            id = "chem_moles_mass",
            subject = "Химия",
            title = "Количество вещества (через массу)",
            displayFormula = "n = m / M",
            variables = listOf(
                FormulaVar("n", "n", "Количество вещества", "моль", listOf(UnitOption("моль", 1.0), UnitOption("ммоль", 0.001))),
                FormulaVar("m", "m", "Масса вещества", "г", massChemUnits),
                FormulaVar("M", "M", "Молярная масса", "г/моль", listOf(UnitOption("г/моль", 1.0)))
            ),
            solve = { target, v ->
                when (target) {
                    "n" -> safeDiv("n = m / M", v.getValue("m"), v.getValue("M"))
                    "m" -> "m = n · M" to (v.getValue("n") * v.getValue("M"))
                    "M" -> safeDiv("M = m / n", v.getValue("m"), v.getValue("n"))
                    else -> null
                }
            }
        ),
        // 21. Химия: n = V / Vₘ
        FormulaTemplate(
            id = "chem_molar_vol",
            subject = "Химия",
            title = "Молярный объём газа (н. у.)",
            displayFormula = "n = V / Vₘ",
            variables = listOf(
                FormulaVar("n", "n", "Количество вещества газа", "моль", listOf(UnitOption("моль", 1.0))),
                FormulaVar("V", "V", "Объём газа (н. у.)", "л", volumeChemUnits)
            ),
            solve = { target, v ->
                val vm = 22.4
                when (target) {
                    "n" -> "n = V / Vₘ  (Vₘ = 22,4 л/моль)" to (v.getValue("V") / vm)
                    "V" -> "V = n · Vₘ  (Vₘ = 22,4 л/моль)" to (v.getValue("n") * vm)
                    else -> null
                }
            }
        ),
        // 22. Химия: ω = (m(в-ва) / m(р-ра)) · 100%
        FormulaTemplate(
            id = "chem_mass_fraction",
            subject = "Химия",
            title = "Массовая доля в растворе",
            displayFormula = "ω = (m(в-ва) / m(р-ра))·100%",
            variables = listOf(
                FormulaVar("w", "ω", "Массовая доля", "%", listOf(UnitOption("%", 1.0))),
                FormulaVar("mv", "m(в-ва)", "Масса растворённого вещества", "г", massChemUnits),
                FormulaVar("mr", "m(р-ра)", "Масса всего раствора", "г", massChemUnits)
            ),
            solve = { target, v ->
                when (target) {
                    "w" -> safeDiv("ω = (m(в-ва) / m(р-ра)) · 100%", v.getValue("mv") * 100.0, v.getValue("mr"))
                    "mv" -> "m(в-ва) = (ω · m(р-ра)) / 100%" to (v.getValue("w") * v.getValue("mr") / 100.0)
                    "mr" -> safeDiv("m(р-ра) = (m(в-ва) · 100%) / ω", v.getValue("mv") * 100.0, v.getValue("w"))
                    else -> null
                }
            }
        ),
        // 23. Химия: n = N / Nₐ
        FormulaTemplate(
            id = "chem_avogadro",
            subject = "Химия",
            title = "Число частиц (постоянная Авогадро)",
            displayFormula = "n = N / Nₐ",
            variables = listOf(
                FormulaVar("n", "n", "Количество вещества", "моль", listOf(UnitOption("моль", 1.0))),
                FormulaVar("N", "N", "Число частиц (×10²³)", "·10²³ шт.", listOf(UnitOption("·10²³", 1e23), UnitOption("шт.", 1.0)))
            ),
            solve = { target, v ->
                val na = 6.02e23
                when (target) {
                    "n" -> "n = N / Nₐ  (Nₐ = 6,02·10²³ моль⁻¹)" to (v.getValue("N") / na)
                    "N" -> "N = n · Nₐ  (Nₐ = 6,02·10²³ моль⁻¹)" to (v.getValue("n") * na)
                    else -> null
                }
            }
        )
    )

    fun resolveForCard(formulaText: String, subject: String, paragraphNumber: Int): FormulaTemplate {
        val f = formulaText.replace(" ", "")
        return when {
            f.contains("c·m") || f.contains("Δt") -> byId("heat_cmdt")
            f.contains("q·m") -> byId("heat_fuel")
            f.contains("λ·m") || f.contains("λ=") -> byId("heat_melt")
            f.contains("L·m") || f.contains("L=") -> byId("heat_vapor")
            f.contains("ρ₀") || f.contains("φ=") -> byId("humidity")
            f.contains("η=") -> byId("efficiency")
            f.contains("q₁") && f.contains("r²") -> byId("coulomb")
            f.contains("N·e") || f.contains("qₑ") -> byId("charge_ne")
            f.contains("I=q/t") || f.contains("q=I·t") -> byId("current_qt")
            f.contains("U=A/q") || f.contains("A=U·q") -> byId("voltage_aq")
            f.contains("I=U/R") || f.contains("U=I·R") || f.contains("R=U/I") -> byId("ohm_law")
            f.contains("ρ·l/S") || f.contains("ρ·l") -> byId("resistance_rls")
            f.contains("1/R=") -> byId("parallel_r")
            f.contains("R₁+R₂") -> byId("series_r")
            f.contains("I²·R·t") -> byId("joule_lenz")
            f.contains("U·I·t") -> byId("work_uit")
            f.contains("P=U·I") || f.contains("P=A/t") -> byId("power_ui")
            f.contains("B·I·l") || f.contains("Fₘₐₓ") -> byId("ampere_force")
            f.contains("Φ=B·S") || f.contains("B·S") -> byId("magnetic_flux")
            f.contains("Vₘ") || f.contains("22,4") -> byId("chem_molar_vol")
            f.contains("Nₐ") || f.contains("6,02") -> byId("chem_avogadro")
            f.contains("ω") && f.contains("р-ра") -> byId("chem_mass_fraction")
            f.contains("m/M") || f.contains("n·M") -> byId("chem_moles_mass")
            subject.equals("Химия", ignoreCase = true) -> when {
                paragraphNumber == 19 -> byId("chem_molar_vol")
                paragraphNumber == 22 -> byId("chem_mass_fraction")
                else -> byId("chem_moles_mass")
            }
            paragraphNumber <= 12 -> byId("heat_cmdt")
            paragraphNumber == 13 -> byId("heat_fuel")
            paragraphNumber <= 17 -> byId("heat_melt")
            paragraphNumber <= 22 -> byId("heat_vapor")
            paragraphNumber <= 26 -> byId("efficiency")
            paragraphNumber <= 37 -> byId("coulomb")
            paragraphNumber == 38 -> byId("current_qt")
            paragraphNumber == 39 -> byId("voltage_aq")
            paragraphNumber <= 43 -> byId("ohm_law")
            paragraphNumber == 44 -> byId("series_r")
            paragraphNumber == 45 -> byId("parallel_r")
            paragraphNumber == 46 -> byId("power_ui")
            paragraphNumber <= 49 -> byId("joule_lenz")
            paragraphNumber <= 57 -> byId("ampere_force")
            else -> byId("magnetic_flux")
        }
    }

    fun calculate(
        template: FormulaTemplate,
        targetKey: String,
        rawInputs: Map<String, String>,
        selectedUnits: Map<String, UnitOption>
    ): CalculationResult? {
        val targetVar = template.variables.firstOrNull { it.key == targetKey } ?: return null
        val siValues = mutableMapOf<String, Double>()
        val givenLines = mutableListOf<String>()
        val siLines = mutableListOf<String>()

        for (v in template.variables) {
            if (v.key == targetKey) continue
            val raw = rawInputs[v.key]?.trim()?.replace(',', '.') ?: return null
            if (raw.isEmpty()) return null
            val parsed = raw.toDoubleOrNull()?.takeIf { it.isFinite() } ?: return null
            val unit = selectedUnits[v.key] ?: v.units.first()
            val siVal = (parsed * unit.toBaseFactor).takeIf { it.isFinite() } ?: return null
            siValues[v.key] = siVal

            givenLines += "${v.symbol} = ${formatNumber(parsed)} ${unit.label}"
            if (unit.toBaseFactor != 1.0) {
                siLines += "${v.symbol} = ${formatNumber(parsed)} ${unit.label} = ${formatNumber(siVal)} ${v.baseUnit}"
            }
        }

        val (derivedFormula, rawResult) = template.solve(targetKey, siValues) ?: return null
        if (rawResult.isNaN() || rawResult.isInfinite()) return null

        val answerUnit = selectedUnits[targetKey] ?: targetVar.units.first()
        val displayResult = if (answerUnit.toBaseFactor != 0.0) {
            rawResult / answerUnit.toBaseFactor
        } else {
            rawResult
        }

        val answerLine = "${targetVar.symbol} = ${formatNumber(displayResult)} ${answerUnit.label}"
        val steps = buildList {
            if (siLines.isNotEmpty()) {
                add("СИ: " + siLines.joinToString("; "))
            }
            add("Формула: $derivedFormula")
            if (answerUnit.toBaseFactor != 1.0) {
                add("В СИ: ${targetVar.symbol} = ${formatNumber(rawResult)} ${targetVar.baseUnit}")
            }
        }

        val fullCopyText = buildString {
            appendLine("Расчёт: ${template.title}")
            appendLine("Дано:")
            givenLines.forEach { appendLine("  $it") }
            if (siLines.isNotEmpty()) {
                appendLine("Перевод в СИ:")
                siLines.forEach { appendLine("  $it") }
            }
            appendLine("Решение:")
            appendLine("  $derivedFormula")
            append("Ответ: $answerLine")
        }

        return CalculationResult(
            derivedFormula = derivedFormula,
            answerLine = answerLine,
            steps = steps,
            fullCopyText = fullCopyText
        )
    }

    private fun byId(id: String): FormulaTemplate =
        templates.first { it.id == id }

    private fun safeDiv(formula: String, num: Double, den: Double): Pair<String, Double>? =
        if (abs(den) < 1e-30) null else formula to (num / den)

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        if (abs(value) < 1e-300) return "0"
        val a = abs(value)
        return if (a >= 1e6 || a < 1e-3) {
            val exp = floor(log10(a)).toInt()
            val mantissa = value / 10.0.pow(exp)
            val mStr = "%.3f".format(mantissa).trimEnd('0').trimEnd('.', ',').replace('.', ',')
            "$mStr·10${toSuperscript(exp)}"
        } else {
            val rounded = "%.4f".format(value).trimEnd('0').trimEnd('.', ',').replace('.', ',')
            if (rounded == "-0" || rounded.isEmpty()) "0" else rounded
        }
    }

    private fun toSuperscript(n: Int): String = n.toString().map {
        when (it) {
            '-' -> '⁻'
            '0' -> '⁰'
            '1' -> '¹'
            '2' -> '²'
            '3' -> '³'
            '4' -> '⁴'
            '5' -> '⁵'
            '6' -> '⁶'
            '7' -> '⁷'
            '8' -> '⁸'
            '9' -> '⁹'
            else -> it
        }
    }.joinToString("")
}
