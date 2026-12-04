package ru.shpargalka.grade8.data.chemistry

enum class ElementCategory(val label: String) {
    NONMETAL("Неметалл"),
    NOBLE_GAS("Благородный газ"),
    ALKALI("Щелочной металл"),
    ALKALINE_EARTH("Щёлочноземельный металл"),
    AMPHOTERIC("Амфотерный / полуметалл"),
    TRANSITION("Переходный металл"),
    HALOGEN("Галоген"),
    OTHER_METAL("Металл"),
    LANTHANIDE_ACTINIDE("Лантаноид / Актиноид")
}

data class ChemicalElement(
    val number: Int,
    val symbol: String,
    val nameRu: String,
    val exactMass: String,
    val roundedMass: String,
    val period: Int,
    val group: String,
    val row: Int, // 1..7 main table, 8 lanthanides, 9 actinides
    val col: Int, // 1..18
    val oxidationStates: String,
    val category: ElementCategory
)

enum class SolubilityCode(val shortLabel: String, val fullLabel: String) {
    SOLUBLE("Р", "Растворимо в воде"),
    SLIGHTLY("М", "Малорастворимо в воде"),
    INSOLUBLE("Н", "Нерастворимо в воде (осадок ↓)"),
    DECOMPOSES("—", "Разлагается водой или не существует")
}

data class IonDef(
    val symbol: String,      // Display symbol e.g. "NH₄⁺"
    val baseFormula: String, // Formula part e.g. "NH₄"
    val charge: Int,         // Absolute charge 1, 2, 3
    val isPolyatomic: Boolean
)

data class SolubilitySelection(
    val cation: IonDef,
    val anion: IonDef,
    val code: SolubilityCode,
    val formula: String,
    val description: String
)

object ChemistryReferenceData {

    val elements: List<ChemicalElement> = listOf(
        // Period 1
        ChemicalElement(1, "H", "Водород", "1,008", "1", 1, "IА (VIIА)", 1, 1, "−1, +1", ElementCategory.NONMETAL),
        ChemicalElement(2, "He", "Гелий", "4,0026", "4", 1, "VIIIА", 1, 18, "0", ElementCategory.NOBLE_GAS),

        // Period 2
        ChemicalElement(3, "Li", "Литий", "6,941", "7", 2, "IА", 2, 1, "+1", ElementCategory.ALKALI),
        ChemicalElement(4, "Be", "Бериллий", "9,012", "9", 2, "IIА", 2, 2, "+2", ElementCategory.AMPHOTERIC),
        ChemicalElement(5, "B", "Бор", "10,811", "11", 2, "IIIА", 2, 13, "+3", ElementCategory.AMPHOTERIC),
        ChemicalElement(6, "C", "Углерод", "12,011", "12", 2, "IVА", 2, 14, "−4, +2, +4", ElementCategory.NONMETAL),
        ChemicalElement(7, "N", "Азот", "14,007", "14", 2, "VА", 2, 15, "−3, +1, +2, +3, +4, +5", ElementCategory.NONMETAL),
        ChemicalElement(8, "O", "Кислород", "15,999", "16", 2, "VIА", 2, 16, "−2 (в H₂O₂: −1; с F: +2)", ElementCategory.NONMETAL),
        ChemicalElement(9, "F", "Фтор", "18,998", "19", 2, "VIIА", 2, 17, "−1 (всегда)", ElementCategory.HALOGEN),
        ChemicalElement(10, "Ne", "Неон", "20,180", "20", 2, "VIIIА", 2, 18, "0", ElementCategory.NOBLE_GAS),

        // Period 3
        ChemicalElement(11, "Na", "Натрий", "22,990", "23", 3, "IА", 3, 1, "+1", ElementCategory.ALKALI),
        ChemicalElement(12, "Mg", "Магний", "24,305", "24", 3, "IIА", 3, 2, "+2", ElementCategory.ALKALINE_EARTH),
        ChemicalElement(13, "Al", "Алюминий", "26,982", "27", 3, "IIIА", 3, 13, "+3", ElementCategory.AMPHOTERIC),
        ChemicalElement(14, "Si", "Кремний", "28,086", "28", 3, "IVА", 3, 14, "−4, +2, +4", ElementCategory.NONMETAL),
        ChemicalElement(15, "P", "Фосфор", "30,974", "31", 3, "VА", 3, 15, "−3, +3, +5", ElementCategory.NONMETAL),
        ChemicalElement(16, "S", "Сера", "32,065", "32", 3, "VIА", 3, 16, "−2, +4, +6", ElementCategory.NONMETAL),
        ChemicalElement(17, "Cl", "Хлор", "35,453", "35,5", 3, "VIIА", 3, 17, "−1, +1, +3, +5, +7", ElementCategory.HALOGEN),
        ChemicalElement(18, "Ar", "Аргон", "39,948", "40", 3, "VIIIА", 3, 18, "0", ElementCategory.NOBLE_GAS),

        // Period 4
        ChemicalElement(19, "K", "Калий", "39,098", "39", 4, "IА", 4, 1, "+1", ElementCategory.ALKALI),
        ChemicalElement(20, "Ca", "Кальций", "40,078", "40", 4, "IIА", 4, 2, "+2", ElementCategory.ALKALINE_EARTH),
        ChemicalElement(21, "Sc", "Скандий", "44,956", "45", 4, "IIIБ", 4, 3, "+3", ElementCategory.TRANSITION),
        ChemicalElement(22, "Ti", "Титан", "47,867", "48", 4, "IVБ", 4, 4, "+2, +3, +4", ElementCategory.TRANSITION),
        ChemicalElement(23, "V", "Ванадий", "50,942", "51", 4, "VБ", 4, 5, "+2, +3, +4, +5", ElementCategory.TRANSITION),
        ChemicalElement(24, "Cr", "Хром", "51,996", "52", 4, "VIБ", 4, 6, "+2, +3, +6", ElementCategory.TRANSITION),
        ChemicalElement(25, "Mn", "Марганец", "54,938", "55", 4, "VIIБ", 4, 7, "+2, +4, +6, +7", ElementCategory.TRANSITION),
        ChemicalElement(26, "Fe", "Железо", "55,845", "56", 4, "VIIIБ", 4, 8, "+2, +3 (+6)", ElementCategory.TRANSITION),
        ChemicalElement(27, "Co", "Кобальт", "58,933", "59", 4, "VIIIБ", 4, 9, "+2, +3", ElementCategory.TRANSITION),
        ChemicalElement(28, "Ni", "Никель", "58,693", "59", 4, "VIIIБ", 4, 10, "+2, +3", ElementCategory.TRANSITION),
        ChemicalElement(29, "Cu", "Медь", "63,546", "64", 4, "IБ", 4, 11, "+1, +2", ElementCategory.TRANSITION),
        ChemicalElement(30, "Zn", "Цинк", "65,38", "65", 4, "IIБ", 4, 12, "+2", ElementCategory.AMPHOTERIC),
        ChemicalElement(31, "Ga", "Галлий", "69,723", "70", 4, "IIIА", 4, 13, "+3", ElementCategory.OTHER_METAL),
        ChemicalElement(32, "Ge", "Германий", "72,64", "73", 4, "IVА", 4, 14, "+2, +4", ElementCategory.AMPHOTERIC),
        ChemicalElement(33, "As", "Мышьяк", "74,922", "75", 4, "VА", 4, 15, "−3, +3, +5", ElementCategory.NONMETAL),
        ChemicalElement(34, "Se", "Селен", "78,96", "79", 4, "VIА", 4, 16, "−2, +4, +6", ElementCategory.NONMETAL),
        ChemicalElement(35, "Br", "Бром", "79,904", "80", 4, "VIIА", 4, 17, "−1, +1, +3, +5, +7", ElementCategory.HALOGEN),
        ChemicalElement(36, "Kr", "Криптон", "83,798", "84", 4, "VIIIА", 4, 18, "0 (+2)", ElementCategory.NOBLE_GAS),

        // Period 5
        ChemicalElement(37, "Rb", "Рубидий", "85,468", "85", 5, "IА", 5, 1, "+1", ElementCategory.ALKALI),
        ChemicalElement(38, "Sr", "Стронций", "87,62", "88", 5, "IIА", 5, 2, "+2", ElementCategory.ALKALINE_EARTH),
        ChemicalElement(39, "Y", "Иттрий", "88,906", "89", 5, "IIIБ", 5, 3, "+3", ElementCategory.TRANSITION),
        ChemicalElement(40, "Zr", "Цирконий", "91,224", "91", 5, "IVБ", 5, 4, "+4", ElementCategory.TRANSITION),
        ChemicalElement(41, "Nb", "Ниобий", "92,906", "93", 5, "VБ", 5, 5, "+3, +5", ElementCategory.TRANSITION),
        ChemicalElement(42, "Mo", "Молибден", "95,96", "96", 5, "VIБ", 5, 6, "+2, +4, +6", ElementCategory.TRANSITION),
        ChemicalElement(43, "Tc", "Технеций", "98", "98", 5, "VIIБ", 5, 7, "+4, +7", ElementCategory.TRANSITION),
        ChemicalElement(44, "Ru", "Рутений", "101,07", "101", 5, "VIIIБ", 5, 8, "+3, +4, +8", ElementCategory.TRANSITION),
        ChemicalElement(45, "Rh", "Родий", "102,906", "103", 5, "VIIIБ", 5, 9, "+3", ElementCategory.TRANSITION),
        ChemicalElement(46, "Pd", "Палладий", "106,42", "106", 5, "VIIIБ", 5, 10, "+2, +4", ElementCategory.TRANSITION),
        ChemicalElement(47, "Ag", "Серебро", "107,868", "108", 5, "IБ", 5, 11, "+1", ElementCategory.TRANSITION),
        ChemicalElement(48, "Cd", "Кадмий", "112,411", "112", 5, "IIБ", 5, 12, "+2", ElementCategory.TRANSITION),
        ChemicalElement(49, "In", "Индий", "114,818", "115", 5, "IIIА", 5, 13, "+3", ElementCategory.OTHER_METAL),
        ChemicalElement(50, "Sn", "Олово", "118,710", "119", 5, "IVА", 5, 14, "+2, +4", ElementCategory.OTHER_METAL),
        ChemicalElement(51, "Sb", "Сурьма", "121,760", "122", 5, "VА", 5, 15, "−3, +3, +5", ElementCategory.AMPHOTERIC),
        ChemicalElement(52, "Te", "Теллур", "127,60", "128", 5, "VIА", 5, 16, "−2, +4, +6", ElementCategory.NONMETAL),
        ChemicalElement(53, "I", "Йод", "126,904", "127", 5, "VIIА", 5, 17, "−1, +1, +5, +7", ElementCategory.HALOGEN),
        ChemicalElement(54, "Xe", "Ксенон", "131,293", "131", 5, "VIIIА", 5, 18, "0, +2, +4, +6", ElementCategory.NOBLE_GAS),

        // Period 6
        ChemicalElement(55, "Cs", "Цезий", "132,905", "133", 6, "IА", 6, 1, "+1", ElementCategory.ALKALI),
        ChemicalElement(56, "Ba", "Барий", "137,327", "137", 6, "IIА", 6, 2, "+2", ElementCategory.ALKALINE_EARTH),
        ChemicalElement(57, "La", "Лантан", "138,905", "139", 6, "IIIБ", 6, 3, "+3", ElementCategory.LANTHANIDE_ACTINIDE),
        ChemicalElement(72, "Hf", "Гафний", "178,49", "178", 6, "IVБ", 6, 4, "+4", ElementCategory.TRANSITION),
        ChemicalElement(73, "Ta", "Тантал", "180,948", "181", 6, "VБ", 6, 5, "+5", ElementCategory.TRANSITION),
        ChemicalElement(74, "W", "Вольфрам", "183,84", "184", 6, "VIБ", 6, 6, "+2, +4, +6", ElementCategory.TRANSITION),
        ChemicalElement(75, "Re", "Рений", "186,207", "186", 6, "VIIБ", 6, 7, "+4, +7", ElementCategory.TRANSITION),
        ChemicalElement(76, "Os", "Осмий", "190,23", "190", 6, "VIIIБ", 6, 8, "+4, +8", ElementCategory.TRANSITION),
        ChemicalElement(77, "Ir", "Иридий", "192,217", "192", 6, "VIIIБ", 6, 9, "+3, +4", ElementCategory.TRANSITION),
        ChemicalElement(78, "Pt", "Платина", "195,084", "195", 6, "VIIIБ", 6, 10, "+2, +4", ElementCategory.TRANSITION),
        ChemicalElement(79, "Au", "Золото", "196,967", "197", 6, "IБ", 6, 11, "+1, +3", ElementCategory.TRANSITION),
        ChemicalElement(80, "Hg", "Ртуть", "200,59", "201", 6, "IIБ", 6, 12, "+1, +2", ElementCategory.TRANSITION),
        ChemicalElement(81, "Tl", "Таллий", "204,383", "204", 6, "IIIА", 6, 13, "+1, +3", ElementCategory.OTHER_METAL),
        ChemicalElement(82, "Pb", "Свинец", "207,2", "207", 6, "IVА", 6, 14, "+2, +4", ElementCategory.OTHER_METAL),
        ChemicalElement(83, "Bi", "Висмут", "208,980", "209", 6, "VА", 6, 15, "+3, +5", ElementCategory.OTHER_METAL),
        ChemicalElement(84, "Po", "Полоний", "209", "209", 6, "VIА", 6, 16, "−2, +2, +4", ElementCategory.OTHER_METAL),
        ChemicalElement(85, "At", "Астат", "210", "210", 6, "VIIА", 6, 17, "−1, +1, +5", ElementCategory.HALOGEN),
        ChemicalElement(86, "Rn", "Радон", "222", "222", 6, "VIIIА", 6, 18, "0", ElementCategory.NOBLE_GAS),

        // Period 7 (key elements)
        ChemicalElement(87, "Fr", "Франций", "223", "223", 7, "IА", 7, 1, "+1", ElementCategory.ALKALI),
        ChemicalElement(88, "Ra", "Радий", "226", "226", 7, "IIА", 7, 2, "+2", ElementCategory.ALKALINE_EARTH),
        ChemicalElement(89, "Ac", "Актиний", "227", "227", 7, "IIIБ", 7, 3, "+3", ElementCategory.LANTHANIDE_ACTINIDE),
        ChemicalElement(92, "U", "Уран", "238,029", "238", 7, "IIIБ (Акт.)", 7, 6, "+3, +4, +6", ElementCategory.LANTHANIDE_ACTINIDE),
        ChemicalElement(94, "Pu", "Плутоний", "244", "244", 7, "IIIБ (Акт.)", 7, 8, "+3, +4, +6", ElementCategory.LANTHANIDE_ACTINIDE),
        ChemicalElement(101, "Md", "Менделевий", "258", "258", 7, "IIIБ (Акт.)", 7, 15, "+2, +3", ElementCategory.LANTHANIDE_ACTINIDE),
        ChemicalElement(118, "Og", "Оганесон", "294", "294", 7, "VIIIА", 7, 18, "0", ElementCategory.NOBLE_GAS)
    )

    val cations: List<IonDef> = listOf(
        IonDef("H⁺", "H", 1, false),
        IonDef("Li⁺", "Li", 1, false),
        IonDef("K⁺", "K", 1, false),
        IonDef("Na⁺", "Na", 1, false),
        IonDef("NH₄⁺", "NH₄", 1, true),
        IonDef("Ba²⁺", "Ba", 2, false),
        IonDef("Ca²⁺", "Ca", 2, false),
        IonDef("Mg²⁺", "Mg", 2, false),
        IonDef("Al³⁺", "Al", 3, false),
        IonDef("Zn²⁺", "Zn", 2, false),
        IonDef("Fe²⁺", "Fe", 2, false),
        IonDef("Fe³⁺", "Fe", 3, false),
        IonDef("Cu²⁺", "Cu", 2, false),
        IonDef("Ag⁺", "Ag", 1, false),
        IonDef("Pb²⁺", "Pb", 2, false)
    )

    val anions: List<IonDef> = listOf(
        IonDef("OH⁻", "OH", 1, true),
        IonDef("F⁻", "F", 1, false),
        IonDef("Cl⁻", "Cl", 1, false),
        IonDef("Br⁻", "Br", 1, false),
        IonDef("I⁻", "I", 1, false),
        IonDef("S²⁻", "S", 2, false),
        IonDef("SO₃²⁻", "SO₃", 2, true),
        IonDef("SO₄²⁻", "SO₄", 2, true),
        IonDef("NO₃⁻", "NO₃", 1, true),
        IonDef("CO₃²⁻", "CO₃", 2, true),
        IonDef("SiO₃²⁻", "SiO₃", 2, true),
        IonDef("PO₄³⁻", "PO₄", 3, true)
    )

    // Matrix[anionIndex][cationIndex] — standard Russian school solubility table
    // Cations order: H, Li, K, Na, NH4, Ba, Ca, Mg, Al, Zn, Fe2, Fe3, Cu, Ag, Pb
    private val rawMatrix: List<String> = listOf(
        /* OH-   */ "Р Р Р Р Р Р М Н Н Н Н Н Н — Н",
        /* F-    */ "Р М Р Р Р М Н Н М Р Н Н Р Р Н",
        /* Cl-   */ "Р Р Р Р Р Р Р Р Р Р Р Р Р Н М",
        /* Br-   */ "Р Р Р Р Р Р Р Р Р Р Р Р Р Н М",
        /* I-    */ "Р Р Р Р Р Р Р Р Р Р Р — — Н М",
        /* S2-   */ "Р Р Р Р Р Р М — — Н Н — Н Н Н",
        /* SO3 2-*/ "Р Р Р Р Р Н Н М — Н Н — — Н Н",
        /* SO4 2-*/ "Р Р Р Р Р Н М Р Р Р Р Р Р М Н",
        /* NO3-  */ "Р Р Р Р Р Р Р Р Р Р Р Р Р Р Р",
        /* CO3 2-*/ "Р М Р Р Р Н Н Н — Н Н — — Н Н",
        /* SiO32-*/ "Н Н Р Р — Н Н Н Н Н Н — Н — Н",
        /* PO4 3-*/ "Р Н Р Р Р Н Н Н Н Н Н Н Н Н Н"
    )

    private val specialNotes: Map<String, String> = mapOf(
        "H₂O" to "Вода — универсальный растворитель, нейтральная среда.",
        "NH₃·H₂O" to "Водный раствор аммиака (слабое летучее основание с резким запахом).",
        "AgOH" to "Неустойчив, мгновенно разлагается на бурый осадок Ag₂O ↓ и воду.",
        "AgCl" to "Белый творожистый осадок (качественная реакция на Cl⁻ и Ag⁺), нерастворим в кислотах.",
        "AgBr" to "Светло-жёлтый творожистый осадок (качественная реакция на Br⁻).",
        "AgI" to "Ярко-жёлтый осадок (качественная реакция на I⁻).",
        "BaSO₄" to "Белый кристаллический осадок (качественная реакция на SO₄²⁻ и Ba²⁺), нерастворим в кислотах.",
        "CaSO₄" to "Малорастворимый белый осадок (гипс).",
        "PbSO₄" to "Белый нерастворимый осадок.",
        "Ca(OH)₂" to "Гашёная известь (известковая вода) — малорастворимое основание, щёлочь.",
        "Mg(OH)₂" to "Белый осадок (нерастворимое основание).",
        "Al(OH)₃" to "Белый студенистый амфотерный осадок (растворяется и в кислотах, и в щелочах).",
        "Zn(OH)₂" to "Белый студенистый амфотерный осадок (растворяется и в кислотах, и в щелочах).",
        "Fe(OH)₂" to "Серо-зелёный осадок, на воздухе быстро окисляется и буреет до Fe(OH)₃.",
        "Fe(OH)₃" to "Бурый (рыжий) студенистый осадок (качественная реакция на Fe³⁺).",
        "Cu(OH)₂" to "Голубой студенистый осадок (качественная реакция на Cu²⁺).",
        "CaCO₃" to "Белый осадок (мел, мрамор, известняк); бурно реагирует с кислотами с выделением CO₂↑.",
        "BaCO₃" to "Белый осадок, растворяется в кислотах с выделением CO₂↑.",
        "H₂CO₃" to "Угольная кислота — слабая и неустойчивая, сразу распадается: H₂O + CO₂↑.",
        "H₂SO₃" to "Сернистая кислота — неустойчивая, распадается: H₂O + SO₂↑ (резкий запах).",
        "H₂SiO₃" to "Кремниевая кислота — единственная нерастворимая кислота (бесцветный студенистый гель).",
        "CuS" to "Чёрный осадок, нерастворимый в разбавленных кислотах.",
        "PbS" to "Чёрный блестящий осадок (качественная реакция на S²⁻ и Pb²⁺).",
        "Ag₂S" to "Чёрный осадок (именно он вызывает потемнение серебра).",
        "FeS" to "Чёрный осадок, реагирует с кислотами с выделением H₂S↑ (запах тухлых яиц).",
        "ZnS" to "Белый осадок сульфида цинка.",
        "PbI₂" to "Золотисто-жёлтый кристаллический осадок («золотой дождь»).",
        "Ag₃PO₄" to "Ярко-жёлтый осадок (качественная реакция на фосфат-ион PO₄³⁻).",
        "Al₂S₃" to "Полностью разлагается водой (гидролиз): Al₂S₃ + 6H₂O → 2Al(OH)₃↓ + 3H₂S↑.",
        "Al₂(CO₃)₃" to "В водном растворе полностью гидролизуется до Al(OH)₃↓ и CO₂↑.",
        "Fe₂(CO₃)₃" to "В водном растворе полностью гидролизуется до Fe(OH)₃↓ и CO₂↑."
    )

    fun solubilityAt(anionIndex: Int, cationIndex: Int): SolubilityCode {
        val tokens = rawMatrix[anionIndex].split(" ")
        return when (tokens[cationIndex]) {
            "Р" -> SolubilityCode.SOLUBLE
            "М" -> SolubilityCode.SLIGHTLY
            "Н" -> SolubilityCode.INSOLUBLE
            else -> SolubilityCode.DECOMPOSES
        }
    }

    fun selectionFor(anionIndex: Int, cationIndex: Int): SolubilitySelection {
        val cation = cations[cationIndex]
        val anion = anions[anionIndex]
        val code = solubilityAt(anionIndex, cationIndex)
        val rawFormula = buildCompoundFormula(cation, anion)
        val displayFormula = if (code == SolubilityCode.INSOLUBLE) "$rawFormula ↓" else rawFormula
        val note = specialNotes[rawFormula] ?: when (code) {
            SolubilityCode.SOLUBLE -> "Хорошо растворимое в воде вещество (диссоциирует на ионы)."
            SolubilityCode.SLIGHTLY -> "Малорастворимое вещество; при высоких концентрациях выпадает в осадок."
            SolubilityCode.INSOLUBLE -> "Нерастворимое в воде вещество, выпадает в осадок."
            SolubilityCode.DECOMPOSES -> "В водной среде не существует или полностью разлагается водой (гидролиз)."
        }
        return SolubilitySelection(
            cation = cation,
            anion = anion,
            code = code,
            formula = displayFormula,
            description = note
        )
    }

    private fun buildCompoundFormula(cation: IonDef, anion: IonDef): String {
        if (cation.baseFormula == "H" && anion.baseFormula == "OH") return "H₂O"
        if (cation.baseFormula == "NH₄" && anion.baseFormula == "OH") return "NH₃·H₂O"

        val gcd = gcd(cation.charge, anion.charge)
        val catCount = anion.charge / gcd
        val anCount = cation.charge / gcd

        val catPart = formatPart(cation.baseFormula, catCount, cation.isPolyatomic)
        val anPart = formatPart(anion.baseFormula, anCount, anion.isPolyatomic)
        return "$catPart$anPart"
    }

    private fun formatPart(base: String, count: Int, polyatomic: Boolean): String {
        if (count == 1) return base
        val sub = toSubscript(count)
        return if (polyatomic) "($base)$sub" else "$base$sub"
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

    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
}
