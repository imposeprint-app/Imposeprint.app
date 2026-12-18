package com.example

import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.util.ImpactGrade
import com.example.util.ImpactOptimizationAction
import com.example.util.PrintImpactEngine
import com.example.util.PrinterProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrintImpactEngineTest {

    @Test
    fun testPaperSizeAndGsmCalibratesPhysicalMass() {
        val a4Config = SheetConfig(
            paperSize = PaperSize.A4,
            paperStockGsm = 80,
            layoutMode = LayoutMode.TWO_IN_ONE
        )
        val a3HeavyConfig = SheetConfig(
            paperSize = PaperSize.A3,
            paperStockGsm = 160,
            layoutMode = LayoutMode.TWO_IN_ONE
        )

        val reportA4 = PrintImpactEngine.calculate(
            originalPageCount = 8,
            composedSheetSides = 4,
            config = a4Config,
            isDuplexPrinting = false
        )
        val reportA3Heavy = PrintImpactEngine.calculate(
            originalPageCount = 8,
            composedSheetSides = 4,
            config = a3HeavyConfig,
            isDuplexPrinting = false
        )

        // A4 80gsm is ~5g per sheet; A3 160gsm is ~4x heavier (~20g per sheet)
        assertEquals(4.99, reportA4.gramsPerPhysicalSheet, 0.1)
        assertEquals(19.95, reportA3Heavy.gramsPerPhysicalSheet, 0.2)
        assertTrue(reportA3Heavy.paperGramsSaved > reportA4.paperGramsSaved * 3.5)
        assertTrue(reportA3Heavy.co2GramsSaved > reportA4.co2GramsSaved * 3.0)
    }

    @Test
    fun testDuplexHalvesPhysicalSheetsAndBoostsEcoScore() {
        val config = SheetConfig(
            paperSize = PaperSize.A4,
            paperStockGsm = 80,
            layoutMode = LayoutMode.FOUR_IN_ONE,
            isEcoMode = true
        )

        val simplexReport = PrintImpactEngine.calculate(
            originalPageCount = 16,
            composedSheetSides = 4,
            config = config,
            isDuplexPrinting = false
        )
        val duplexReport = PrintImpactEngine.calculate(
            originalPageCount = 16,
            composedSheetSides = 4,
            config = config,
            isDuplexPrinting = true
        )

        assertEquals(4, simplexReport.physicalSheetsUsed)
        assertEquals(12, simplexReport.physicalSheetsSaved)

        assertEquals(2, duplexReport.physicalSheetsUsed)
        assertEquals(14, duplexReport.physicalSheetsSaved)
        assertTrue(duplexReport.ecoScore > simplexReport.ecoScore)
        assertEquals(ImpactGrade.A_PLUS, duplexReport.grade)
    }

    @Test
    fun testCopiesMultiplierScalesRunVolume() {
        val config = SheetConfig(
            paperSize = PaperSize.LETTER,
            layoutMode = LayoutMode.TWO_IN_ONE
        )

        val singleCopy = PrintImpactEngine.calculate(
            originalPageCount = 10,
            composedSheetSides = 5,
            config = config,
            copies = 1,
            isDuplexPrinting = false
        )
        val hundredCopies = PrintImpactEngine.calculate(
            originalPageCount = 10,
            composedSheetSides = 5,
            config = config,
            copies = 100,
            isDuplexPrinting = false
        )

        assertEquals(singleCopy.physicalSheetsUsed * 100, hundredCopies.physicalSheetsUsed)
        assertEquals(singleCopy.physicalSheetsSaved * 100, hundredCopies.physicalSheetsSaved)
        assertEquals(singleCopy.waterLitersSaved * 100.0, hundredCopies.waterLitersSaved, 0.1)
        assertEquals(singleCopy.totalMoneySaved * 100f, hundredCopies.totalMoneySaved, 0.05f)
    }

    @Test
    fun testPosterExpansionDoesNotReportFakePaperSavings() {
        val posterConfig = SheetConfig(
            layoutMode = LayoutMode.ONE_IN_ONE,
            impositionOrder = ImpositionOrder.POSTER_TILING
        )

        val report = PrintImpactEngine.calculate(
            originalPageCount = 1,
            composedSheetSides = 4,
            config = posterConfig,
            isDuplexPrinting = false
        )

        assertTrue(report.isExpansionMode)
        assertEquals(0, report.physicalSheetsSaved)
        assertEquals(3, report.extraSheetsExpanded)
    }

    @Test
    fun testRecommendationsDetectHighInkAndSingleSidedRuns() {
        val unoptimized = SheetConfig(
            layoutMode = LayoutMode.ONE_IN_ONE,
            isEcoMode = false
        )

        val report = PrintImpactEngine.calculate(
            originalPageCount = 12,
            composedSheetSides = 12,
            config = unoptimized,
            rawInkCoveragePercent = 34f,
            isDuplexPrinting = false,
            printerProfile = PrinterProfile.INKJET
        )

        assertFalse(report.recommendations.isEmpty())
        val actions = report.recommendations.mapNotNull { it.action }
        assertTrue(ImpactOptimizationAction.ENABLE_ECO_TONER in actions)
        assertTrue(ImpactOptimizationAction.ENABLE_DUPLEX in actions)
        assertTrue(ImpactOptimizationAction.SWITCH_TO_2_IN_1 in actions)
        assertTrue(report.ecoScore < 50)
    }
}
