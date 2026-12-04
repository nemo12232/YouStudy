package ru.shpargalka.grade8.data.calculator

enum class PhysicsConstantCategory(val label: String) {
    ALL("Все"),
    METALS("Металлы"),
    LIQUIDS_GASES("Жидкости и газы"),
    FUELS("Топливо")
}

data class PhysicsConstantEntry(
    val id: String,
    val name: String,
    val category: PhysicsConstantCategory,
    val c: String,
    val density: String,
    val tMelt: String? = null,
    val lambda: String? = null,
    val tBoil: String? = null,
    val lVapor: String? = null,
    val qFuel: String? = null,
    val thermalSubstanceId: String? = null
) {
    fun toCopySummary(): String = buildString {
        appendLine(name)
        appendLine("  c = $c Дж/(кг·°С)")
        appendLine("  ρ = $density кг/м³")
        tMelt?.let { appendLine("  t(пл) = $it °С") }
        lambda?.let { appendLine("  λ = $it Дж/кг") }
        tBoil?.let { appendLine("  t(кип) = $it °С") }
        lVapor?.let { appendLine("  L = $it Дж/кг") }
        qFuel?.let { append("  q = $it Дж/кг") }
    }.trim()
}

object PhysicsConstantsData {
    val entries: List<PhysicsConstantEntry> = listOf(
        PhysicsConstantEntry(
            id = "water",
            name = "Вода",
            category = PhysicsConstantCategory.LIQUIDS_GASES,
            c = "4200",
            density = "1000",
            tMelt = "0",
            lambda = "3,4·10⁵",
            tBoil = "100",
            lVapor = "2,3·10⁶",
            thermalSubstanceId = "water"
        ),
        PhysicsConstantEntry(
            id = "ice",
            name = "Лёд",
            category = PhysicsConstantCategory.LIQUIDS_GASES,
            c = "2100",
            density = "900",
            tMelt = "0",
            lambda = "3,4·10⁵",
            tBoil = "100",
            lVapor = "2,3·10⁶",
            thermalSubstanceId = "water"
        ),
        PhysicsConstantEntry(
            id = "steam",
            name = "Водяной пар",
            category = PhysicsConstantCategory.LIQUIDS_GASES,
            c = "2000",
            density = "0,59 (100 °C)",
            tBoil = "100",
            lVapor = "2,3·10⁶",
            thermalSubstanceId = "water"
        ),
        PhysicsConstantEntry(
            id = "iron",
            name = "Железо",
            category = PhysicsConstantCategory.METALS,
            c = "460",
            density = "7800",
            tMelt = "1539",
            lambda = "2,7·10⁵",
            tBoil = "2860",
            lVapor = "6,1·10⁶",
            thermalSubstanceId = "iron"
        ),
        PhysicsConstantEntry(
            id = "steel",
            name = "Сталь",
            category = PhysicsConstantCategory.METALS,
            c = "500",
            density = "7800",
            tMelt = "1400",
            lambda = "8,4·10⁴",
            tBoil = "2750",
            lVapor = "6,3·10⁶",
            thermalSubstanceId = "steel"
        ),
        PhysicsConstantEntry(
            id = "cast_iron",
            name = "Чугун",
            category = PhysicsConstantCategory.METALS,
            c = "540",
            density = "7000",
            tMelt = "1200",
            lambda = "9,6·10⁴",
            tBoil = "2750",
            lVapor = "6,3·10⁶",
            thermalSubstanceId = "steel"
        ),
        PhysicsConstantEntry(
            id = "copper",
            name = "Медь",
            category = PhysicsConstantCategory.METALS,
            c = "400",
            density = "8900",
            tMelt = "1085",
            lambda = "2,1·10⁵",
            tBoil = "2562",
            lVapor = "4,8·10⁶",
            thermalSubstanceId = "copper"
        ),
        PhysicsConstantEntry(
            id = "aluminum",
            name = "Алюминий",
            category = PhysicsConstantCategory.METALS,
            c = "920",
            density = "2700",
            tMelt = "660",
            lambda = "3,9·10⁵",
            tBoil = "2519",
            lVapor = "1,05·10⁷",
            thermalSubstanceId = "aluminum"
        ),
        PhysicsConstantEntry(
            id = "lead",
            name = "Свинец",
            category = PhysicsConstantCategory.METALS,
            c = "140",
            density = "11300",
            tMelt = "327",
            lambda = "2,5·10⁴",
            tBoil = "1749",
            lVapor = "8,6·10⁵",
            thermalSubstanceId = "lead"
        ),
        PhysicsConstantEntry(
            id = "silver",
            name = "Серебро",
            category = PhysicsConstantCategory.METALS,
            c = "250",
            density = "10500",
            tMelt = "962",
            lambda = "8,7·10⁴",
            tBoil = "2162",
            lVapor = "2,3·10⁶",
            thermalSubstanceId = "silver"
        ),
        PhysicsConstantEntry(
            id = "brass",
            name = "Латунь",
            category = PhysicsConstantCategory.METALS,
            c = "400",
            density = "8500",
            tMelt = "900",
            lambda = "1,7·10⁵"
        ),
        PhysicsConstantEntry(
            id = "zinc",
            name = "Цинк",
            category = PhysicsConstantCategory.METALS,
            c = "400",
            density = "7100",
            tMelt = "420",
            lambda = "1,12·10⁵",
            tBoil = "907",
            lVapor = "1,76·10⁶"
        ),
        PhysicsConstantEntry(
            id = "mercury",
            name = "Ртуть",
            category = PhysicsConstantCategory.METALS,
            c = "140",
            density = "13600",
            tMelt = "−39",
            lambda = "1,2·10⁴",
            tBoil = "357",
            lVapor = "2,9·10⁵"
        ),
        PhysicsConstantEntry(
            id = "alcohol",
            name = "Спирт",
            category = PhysicsConstantCategory.LIQUIDS_GASES,
            c = "2500",
            density = "800",
            tMelt = "−114",
            lambda = "1,1·10⁵",
            tBoil = "78",
            lVapor = "9,0·10⁵",
            qFuel = "2,7·10⁷",
            thermalSubstanceId = "alcohol"
        ),
        PhysicsConstantEntry(
            id = "kerosene",
            name = "Керосин",
            category = PhysicsConstantCategory.LIQUIDS_GASES,
            c = "2100",
            density = "800",
            tMelt = "−60",
            tBoil = "180",
            lVapor = "2,9·10⁵",
            qFuel = "4,6·10⁷",
            thermalSubstanceId = "kerosene"
        ),
        PhysicsConstantEntry(
            id = "paraffin",
            name = "Парафин",
            category = PhysicsConstantCategory.LIQUIDS_GASES,
            c = "2900",
            density = "900",
            tMelt = "54",
            lambda = "1,5·10⁵",
            tBoil = "370",
            lVapor = "3,0·10⁵",
            thermalSubstanceId = "paraffin"
        ),
        PhysicsConstantEntry(
            id = "ether",
            name = "Эфир",
            category = PhysicsConstantCategory.LIQUIDS_GASES,
            c = "2350",
            density = "710",
            tMelt = "−116",
            tBoil = "35",
            lVapor = "4,0·10⁵"
        ),
        PhysicsConstantEntry(
            id = "air",
            name = "Воздух",
            category = PhysicsConstantCategory.LIQUIDS_GASES,
            c = "1000",
            density = "1,29",
            tMelt = "−213",
            tBoil = "−194"
        ),
        PhysicsConstantEntry(
            id = "gasoline",
            name = "Бензин",
            category = PhysicsConstantCategory.FUELS,
            c = "2100",
            density = "710",
            qFuel = "4,6·10⁷"
        ),
        PhysicsConstantEntry(
            id = "coal",
            name = "Каменный уголь",
            category = PhysicsConstantCategory.FUELS,
            c = "1300",
            density = "1350",
            qFuel = "2,7·10⁷"
        ),
        PhysicsConstantEntry(
            id = "firewood",
            name = "Сухие дрова",
            category = PhysicsConstantCategory.FUELS,
            c = "2400",
            density = "600",
            qFuel = "1,0·10⁷"
        ),
        PhysicsConstantEntry(
            id = "natural_gas",
            name = "Природный газ",
            category = PhysicsConstantCategory.FUELS,
            c = "2200",
            density = "0,80",
            qFuel = "4,4·10⁷"
        ),
        PhysicsConstantEntry(
            id = "peat",
            name = "Торф",
            category = PhysicsConstantCategory.FUELS,
            c = "1900",
            density = "400",
            qFuel = "1,4·10⁷"
        )
    )
}
