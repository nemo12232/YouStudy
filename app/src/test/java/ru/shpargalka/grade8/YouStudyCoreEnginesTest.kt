package ru.shpargalka.grade8

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.shpargalka.grade8.data.ai.LocalAiManager
import ru.shpargalka.grade8.data.calculator.PhysicsConstantsData
import ru.shpargalka.grade8.data.calculator.ThermalProcessEngine
import ru.shpargalka.grade8.data.chemistry.ChemistryAnalysisEngine
import ru.shpargalka.grade8.data.chemistry.ChemistryMathEngine
import ru.shpargalka.grade8.data.chemistry.ReactionType
import ru.shpargalka.grade8.data.model.AppUpdateParser
import ru.shpargalka.grade8.data.model.Paragraph
import ru.shpargalka.grade8.data.model.ProgressBackup
import ru.shpargalka.grade8.data.model.ReviewReason
import ru.shpargalka.grade8.data.model.SpacedRepetitionEngine
import ru.shpargalka.grade8.data.quiz.BlitzQuizEngine
import ru.shpargalka.grade8.data.solver.SmartSolverEngine
import java.io.File

class YouStudyCoreEnginesTest {

    private fun loadRealContent(): List<Paragraph> {
        val candidates = listOf(
            File("src/main/assets/content.json"),
            File("app/src/main/assets/content.json")
        )
        val file = candidates.first { it.exists() }
        val json = Json { ignoreUnknownKeys = true }
        return json.decodeFromString(file.readText(Charsets.UTF_8))
    }

    @Test
    fun testMolarMassAndMassFractions() {
        val h2so4 = ChemistryMathEngine.calculateMolarMass("H2SO4").getOrThrow()
        assertEquals("H₂SO₄", h2so4.normalizedFormula)
        assertEquals(98.0, h2so4.molarMass, 0.01)
        assertEquals(100.0, h2so4.breakdown.sumOf { it.massPercent }, 0.01)

        val al2so43 = ChemistryMathEngine.calculateMolarMass("Al2(SO4)3").getOrThrow()
        assertEquals("Al₂(SO₄)₃", al2so43.normalizedFormula)
        assertEquals(342.0, al2so43.molarMass, 0.01)

        val caoh2 = ChemistryMathEngine.calculateMolarMass("Ca(OH)2").getOrThrow()
        assertEquals("Ca(OH)₂", caoh2.normalizedFormula)
        assertEquals(74.0, caoh2.molarMass, 0.01)

        val hcl = ChemistryMathEngine.calculateMolarMass("HCl").getOrThrow()
        assertEquals(36.5, hcl.molarMass, 0.01)

        val hydrate = ChemistryMathEngine.calculateMolarMass("CuSO4·5H2O").getOrThrow()
        assertEquals(250.0, hydrate.molarMass, 0.01)
    }

    @Test
    fun testGaussianEquationBalancer() {
        val eq1 = ChemistryMathEngine.balanceEquation("Fe + O2 -> Fe2O3").getOrThrow()
        assertEquals("4Fe + 3O₂ → 2Fe₂O₃", eq1.formattedEquation)

        val eq2 = ChemistryMathEngine.balanceEquation("Al + H2SO4 -> Al2(SO4)3 + H2").getOrThrow()
        assertEquals("2Al + 3H₂SO₄ → Al₂(SO₄)₃ + 3H₂", eq2.formattedEquation)

        val eq3 = ChemistryMathEngine.balanceEquation("KMnO4 -> K2MnO4 + MnO2 + O2").getOrThrow()
        assertEquals("2KMnO₄ → K₂MnO₄ + MnO₂ + O₂", eq3.formattedEquation)

        val eq4 = ChemistryMathEngine.balanceEquation("KMnO4 + HCl -> KCl + MnCl2 + Cl2 + H2O").getOrThrow()
        assertEquals("2KMnO₄ + 16HCl → 2KCl + 2MnCl₂ + 5Cl₂ + 8H₂O", eq4.formattedEquation)

        val eq5 = ChemistryMathEngine.balanceEquation("Ca(OH)2 + H3PO4 -> Ca3(PO4)2 + H2O").getOrThrow()
        assertEquals("3Ca(OH)₂ + 2H₃PO₄ → Ca₃(PO₄)₂ + 6H₂O", eq5.formattedEquation)
    }

    @Test
    fun testHistoryTimelineOnRealContentJson() {
        val paragraphs = loadRealContent()
        assertEquals(136, paragraphs.size)

        val historyDates = paragraphs
            .filter { it.subject == "История" }
            .flatMap { it.dates }
            .sortedBy { BlitzQuizEngine.extractSortYear(it.year) }

        assertEquals(319, historyDates.size)
        val years = historyDates.map { BlitzQuizEngine.extractSortYear(it.year) }
        assertTrue(years.zipWithNext().all { (a, b) -> a <= b })
        assertTrue(years.first() in 1600..1700)
    }

    @Test
    fun testBlitzQuizGeneratorOnRealContentJson() {
        val all = loadRealContent()

        for (subject in listOf("Физика", "Химия", "История")) {
            val subjectParagraphs = all.filter { it.subject == subject }
            val questions = BlitzQuizEngine.generate(subjectParagraphs, all, count = 5)
            assertEquals("Expected 5 blitz questions for $subject", 5, questions.size)
            for (q in questions) {
                assertEquals(4, q.options.size)
                assertEquals(4, q.options.distinct().size)
                assertTrue(q.correctIndex in 0..3)
            }
        }

        // Verify EVERY single paragraph out of all 136 generates valid blitz questions
        for (p in all) {
            val qs = BlitzQuizEngine.generate(listOf(p), all, count = 5)
            assertTrue("Expected at least 1 blitz question for ${p.id}", qs.isNotEmpty())
            for (q in qs) {
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in 0..3)
            }
        }

        assertEquals(5, BlitzQuizEngine.calculateSchoolGrade(5, 5))
        assertEquals(4, BlitzQuizEngine.calculateSchoolGrade(4, 5))
        assertEquals(3, BlitzQuizEngine.calculateSchoolGrade(3, 5))
        assertEquals(2, BlitzQuizEngine.calculateSchoolGrade(2, 5))
    }

    @Test
    fun testSmartSolverPhysicsAndChemistry() {
        val heat = SmartSolverEngine.solve("m = 500 г, t1 = 10, t2 = 60, вода").getOrThrow()
        assertTrue(heat.answerLine.contains("105"))
        assertTrue(heat.siLines.any { it.contains("0,5 кг") })

        val ohm = SmartSolverEngine.solve("U = 220 В, R = 44 Ом").getOrThrow()
        assertTrue(ohm.answerLine.contains("I = 5 А"))

        val chem = SmartSolverEngine.solve("m(H2SO4) = 49 г").getOrThrow()
        assertTrue(chem.answerLine.contains("n = 0,5 моль"))
    }

    @Test
    fun testReactionAnalyzerAllFourTypesAndValences() {
        val comb = ChemistryAnalysisEngine.analyzeReaction("Fe + O2 -> Fe2O3").getOrThrow()
        assertEquals(ReactionType.COMBINATION, comb.reactionType)

        val decomp = ChemistryAnalysisEngine.analyzeReaction("CaCO3 -> CaO + CO2").getOrThrow()
        assertEquals(ReactionType.DECOMPOSITION, decomp.reactionType)
        assertTrue(decomp.drivingForces.any { it.contains("CO₂") })

        val subst = ChemistryAnalysisEngine.analyzeReaction("Zn + HCl -> ZnCl2 + H2").getOrThrow()
        assertEquals(ReactionType.SUBSTITUTION, subst.reactionType)
        assertTrue(subst.drivingForces.any { it.contains("H₂") })

        val neut = ChemistryAnalysisEngine.analyzeReaction("NaOH + H2SO4 -> Na2SO4 + H2O").getOrThrow()
        assertEquals(ReactionType.EXCHANGE, neut.reactionType)
        assertTrue(neut.isNeutralization)
        assertTrue(neut.drivingForces.any { it.contains("H₂O") })

        val precip = ChemistryAnalysisEngine.analyzeReaction("AgNO3 + NaCl -> AgCl + NaNO3").getOrThrow()
        assertEquals(ReactionType.EXCHANGE, precip.reactionType)
        assertTrue(precip.drivingForces.any { it.contains("AgCl") })

        val alSalt = ChemistryAnalysisEngine.analyzeValence("Al2(SO4)3").getOrThrow()
        assertEquals("III", alSalt.elements.first { it.symbol == "Al" }.valenceRoman)
        assertEquals("VI", alSalt.elements.first { it.symbol == "S" }.valenceRoman)
        assertEquals("II", alSalt.elements.first { it.symbol == "O" }.valenceRoman)

        val kmno4 = ChemistryAnalysisEngine.analyzeValence("KMnO4").getOrThrow()
        assertEquals("VII", kmno4.elements.first { it.symbol == "Mn" }.valenceRoman)
        assertEquals("+7", kmno4.elements.first { it.symbol == "Mn" }.oxidationStateText)

        val caoh2 = ChemistryAnalysisEngine.analyzeValence("Ca(OH)2").getOrThrow()
        assertEquals("Основание", caoh2.passport.compoundClass)
    }

    @Test
    fun testThermalProcessEngineAndHistoryCompareData() {
        val water = ThermalProcessEngine.substances.first { it.id == "water" }

        // Ice -10°C -> Steam +120°C (1 kg): 5 stages (heat ice, melt, heat water, boil, heat steam)
        val forward = ThermalProcessEngine.calculate(water, massKg = 1.0, t1 = -10.0, t2 = 120.0)
        assertEquals(5, forward.stages.size)
        assertEquals(6, forward.points.size)
        assertEquals(21000.0 + 340000.0 + 420000.0 + 2300000.0 + 40000.0, forward.totalQJoules, 1.0)

        // Reverse: Steam +120°C -> Ice -10°C (1 kg): negative symmetric total Q
        val reverse = ThermalProcessEngine.calculate(water, massKg = 1.0, t1 = 120.0, t2 = -10.0)
        assertEquals(5, reverse.stages.size)
        assertEquals(-forward.totalQJoules, reverse.totalQJoules, 1.0)

        // Lead melting: 20°C -> 400°C (0.5 kg) -> heat solid + melt + heat liquid (3 stages)
        val lead = ThermalProcessEngine.substances.first { it.id == "lead" }
        val leadRes = ThermalProcessEngine.calculate(lead, massKg = 0.5, t1 = 20.0, t2 = 400.0)
        assertEquals(3, leadRes.stages.size)

        // Verify iconic History comparison IDs exist in content.json
        val all = loadRealContent()
        val historyIds = all.filter { it.subject == "История" }.map { it.id }.toSet()
        for (reqId in listOf("history_5", "history_10", "history_19", "history_23", "history_38", "history_46", "history_49")) {
            assertTrue("Missing $reqId for comparator", reqId in historyIds)
        }
    }

    @Test
    fun testCrashProofInvalidInputs() {
        // 1. Empty, unknown elements, Cyrillic in chemistry formulas, unclosed brackets, huge subscripts
        assertTrue(ChemistryMathEngine.calculateMolarMass("").isFailure)
        assertTrue(ChemistryMathEngine.calculateMolarMass("Zz99").isFailure)
        assertTrue(ChemistryMathEngine.calculateMolarMass("Н2О").isFailure) // Cyrillic Н and О
        assertTrue(ChemistryMathEngine.calculateMolarMass("Al2(SO4").isFailure)
        assertTrue(ChemistryMathEngine.calculateMolarMass("Ca()2").isFailure)
        assertTrue(ChemistryMathEngine.calculateMolarMass("H999999999999999").isFailure)

        // 2. Bad equations in reaction balancer / analyzer
        assertTrue(ChemistryAnalysisEngine.analyzeReaction("").isFailure)
        assertTrue(ChemistryAnalysisEngine.analyzeReaction("Fe + O2").isFailure)
        assertTrue(ChemistryAnalysisEngine.analyzeReaction("Fe + O2 -> Au").isFailure)
        assertTrue(ChemistryAnalysisEngine.analyzeReaction("2 + O2 -> H2O").isFailure)

        // 3. Valence edge cases
        assertTrue(ChemistryAnalysisEngine.analyzeValence("Н2SO4").isFailure)
        assertTrue(ChemistryAnalysisEngine.analyzeValence("()").isFailure)

        // 4. Smart Solver division by zero & malformed input
        assertTrue(SmartSolverEngine.solve("").isFailure)
        assertTrue(SmartSolverEngine.solve("U = 220 В, R = 0 Ом").isFailure)
        assertTrue(SmartSolverEngine.solve("l = 10 м, S = 0 мм²").isFailure)
        assertTrue(SmartSolverEngine.solve("m(в-ва) = 20 г, m(р-ра) = 0 г").isFailure)
        assertTrue(SmartSolverEngine.solve("m(Неизвестно) = 10 г").isFailure)

        // 5. FormulaCalculatorEngine division by zero & huge exponent formatting
        val ohm = ru.shpargalka.grade8.data.calculator.FormulaCalculatorEngine.templates.first { it.id == "ohm_law" }
        val divZero = ru.shpargalka.grade8.data.calculator.FormulaCalculatorEngine.calculate(
            ohm, "I", mapOf("U" to "220", "R" to "0"), emptyMap()
        )
        assertEquals(null, divZero)
        assertEquals("—", ru.shpargalka.grade8.data.calculator.FormulaCalculatorEngine.formatNumber(Double.NaN))
        assertEquals("0", ru.shpargalka.grade8.data.calculator.FormulaCalculatorEngine.formatNumber(0.0))

        // 6. ThermalProcessEngine absolute zero & zero mass guard
        val water = ThermalProcessEngine.substances.first()
        var threw = false
        try {
            ThermalProcessEngine.calculate(water, 0.0, 10.0, 20.0)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun testSpacedRepetitionAndProgressBackup() {
        val all = loadRealContent()
        assertTrue(all.size >= 4)
        val p1 = all[0]
        val p2 = all[1]
        val p3 = all[2]
        val p4 = all[3]

        val now = 1_750_000_000_000L
        val oneDayMs = 24L * 60L * 60L * 1000L

        val candidates = SpacedRepetitionEngine.findDueForReview(
            paragraphs = listOf(p1, p2, p3, p4),
            learnedIds = setOf(p1.id, p2.id, p3.id),
            learnedTimestamps = mapOf(
                p1.id to (now - 5L * oneDayMs),
                p2.id to (now - 4L * oneDayMs),
                p3.id to (now - oneDayMs)
            ),
            blitzMistakeIds = setOf(p1.id),
            nowMillis = now
        )

        assertEquals(2, candidates.size)
        assertEquals(p1.id, candidates[0].paragraph.id)
        assertEquals(ReviewReason.BLITZ_MISTAKE, candidates[0].reason)
        assertEquals(p2.id, candidates[1].paragraph.id)
        assertEquals(ReviewReason.SPACED_INTERVAL, candidates[1].reason)

        val backup = ProgressBackup(
            version = 1,
            exportedAtMillis = now,
            learnedIds = setOf(p1.id, p2.id),
            learnedTimestamps = mapOf(p1.id to now - 5L * oneDayMs, p2.id to now - 4L * oneDayMs),
            favoriteIds = setOf(p3.id),
            blitzMistakeIds = setOf(p1.id),
            personalNotes = mapOf(p2.id to "Выучить определения к пятнице"),
            lastOpenedId = p2.id
        )
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }
        val encoded = json.encodeToString(ProgressBackup.serializer(), backup)
        val decoded = json.decodeFromString(ProgressBackup.serializer(), encoded)
        assertEquals(backup, decoded)
    }

    @Test
    fun testSmartSolverNaturalRussianAndOcrCleanup() {
        // 1. Textbook Russian heating sentence
        val heat = SmartSolverEngine.solve(
            "Какое количество теплоты необходимо для нагревания 500 г воды от 10 °C до 60 °C?"
        ).getOrThrow()
        assertTrue(heat.answerLine.contains("105000") || heat.answerLine.contains("105"))

        // 2. Noisy OCR Ohm's law (Latin B, Om)
        val ohm = SmartSolverEngine.solve(
            "Определите силу тока при напряжении 220 B и сопротивлении 44 Om"
        ).getOrThrow()
        assertTrue(ohm.answerLine.contains("5 А"))

        // 3. Noisy OCR chemistry with Cyrillic lookalikes + Latin r instead of г
        val chemOcr = SmartSolverEngine.solve("m(Н2SО4) = 49 r").getOrThrow()
        assertTrue(chemOcr.answerLine.contains("0.5 моль") || chemOcr.answerLine.contains("0,5 моль"))

        // 4. Natural chemistry phrase
        val chemSentence = SmartSolverEngine.solve("Найдите количество вещества в 49 г H2SO4").getOrThrow()
        assertTrue(chemSentence.answerLine.contains("0.5 моль") || chemSentence.answerLine.contains("0,5 моль"))

        // 5. Joule-Lenz natural phrase
        val joule = SmartSolverEngine.solve(
            "Сколько теплоты выделится при силе тока 2 A и сопротивлении 10 Ом за 5 минут?"
        ).getOrThrow()
        assertTrue(joule.answerLine.contains("12000") || joule.answerLine.contains("12 кДж"))
    }

    @Test
    fun testPhysicsConstantsReactionFeasibilityAndLocalAiPrompt() {
        // 1. Physics constants table -> thermal simulator linkage
        val thermalIds = ThermalProcessEngine.substances.map { it.id }.toSet()
        assertTrue(PhysicsConstantsData.entries.size >= 18)
        for (entry in PhysicsConstantsData.entries) {
            entry.thermalSubstanceId?.let { id ->
                assertTrue("Missing ThermalSubstance id=$id for ${entry.name}", id in thermalIds)
            }
        }
        val paraffin = PhysicsConstantsData.entries.first { it.id == "paraffin" }
        assertEquals("paraffin", paraffin.thermalSubstanceId)

        // 2. Substitution reaction feasibility (activity series)
        val cuHcl = ChemistryAnalysisEngine.analyzeReaction("Cu + HCl -> CuCl2 + H2").getOrThrow()
        assertEquals(ReactionType.SUBSTITUTION, cuHcl.reactionType)
        assertEquals(false, cuHcl.feasibility?.goes)

        val znHcl = ChemistryAnalysisEngine.analyzeReaction("Zn + HCl -> ZnCl2 + H2").getOrThrow()
        assertEquals(ReactionType.SUBSTITUTION, znHcl.reactionType)
        assertEquals(true, znHcl.feasibility?.goes)

        val feCuSo4 = ChemistryAnalysisEngine.analyzeReaction("Fe + CuSO4 -> FeSO4 + Cu").getOrThrow()
        assertEquals(true, feCuSo4.feasibility?.goes)

        val cuFeSo4 = ChemistryAnalysisEngine.analyzeReaction("Cu + FeSO4 -> CuSO4 + Fe").getOrThrow()
        assertEquals(false, cuFeSo4.feasibility?.goes)

        // 3. Exchange reaction feasibility (Berthollet's rule)
        val noExchange = ChemistryAnalysisEngine.analyzeReaction("NaCl + KNO3 -> NaNO3 + KCl").getOrThrow()
        assertEquals(ReactionType.EXCHANGE, noExchange.reactionType)
        assertEquals(false, noExchange.feasibility?.goes)
        assertTrue(
            noExchange.feasibility?.details?.contains(
                "Реакция обмена не идёт до конца: все вещества остаются в растворе в виде ионов"
            ) == true
        )

        val precipExchange = ChemistryAnalysisEngine.analyzeReaction("BaCl2 + Na2SO4 -> BaSO4 + NaCl").getOrThrow()
        assertEquals(ReactionType.EXCHANGE, precipExchange.reactionType)
        assertEquals(true, precipExchange.feasibility?.goes)

        // 4. Local AI prompt builder with paragraph context
        val sampleParagraph = loadRealContent().first()
        val aiCtx = LocalAiManager.contextFromParagraph(sampleParagraph)
        val qwenPrompt = LocalAiManager.buildChatPrompt("Qwen2.5-0.5B-Instruct_q8.task", aiCtx, "Объясни проще")
        assertTrue(qwenPrompt.contains("<|im_start|>system"))
        assertTrue(qwenPrompt.contains(sampleParagraph.title))
    }

    @Test
    fun testAppUpdateParserAndVersionComparison() {
        assertTrue(AppUpdateParser.isNewerVersion("v1.1", "1.0"))
        assertTrue(AppUpdateParser.isNewerVersion("v1.10", "1.2"))
        assertTrue(AppUpdateParser.isNewerVersion("2.0", "1.9.9"))
        assertEquals(false, AppUpdateParser.isNewerVersion("v1.0", "1.0"))
        assertEquals(false, AppUpdateParser.isNewerVersion("v0.9", "1.0"))

        val releaseJson = """
            {
              "tag_name": "v1.1",
              "body": "- Новые задачи\n- Ускорен офлайн OCR",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "YouStudy.apk",
                  "browser_download_url": "https://github.com/nemo12232/YouStudy/releases/download/v1.1/YouStudy.apk",
                  "size": 40299072
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateParser.parseReleaseJson(releaseJson, "1.0")
        assertEquals("v1.1", parsed?.tagName)
        assertEquals("1.1", parsed?.cleanVersion)
        assertEquals(
            "https://github.com/nemo12232/YouStudy/releases/download/v1.1/YouStudy.apk",
            parsed?.apkDownloadUrl
        )
        assertTrue(parsed?.releaseNotes?.contains("Новые задачи") == true)

        // Same version -> null (no update popup)
        assertEquals(null, AppUpdateParser.parseReleaseJson(releaseJson, "1.1"))
    }
}
