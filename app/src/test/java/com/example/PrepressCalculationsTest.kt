package com.example

import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrepressCalculationsTest {

    @Test
    fun testBleedAndMarginMmConversions() {
        val config = SheetConfig(
            bleedPt = 8.50395f, // ~3.0mm
            safeMarginPt = 14.17325f, // ~5.0mm
            cropMarkOffsetPt = 5.6693f, // ~2.0mm
            cropMarkLengthPt = 28.3465f // ~10.0mm
        )

        assertEquals(3.0f, config.bleedMm, 0.05f)
        assertEquals(5.0f, config.safeMarginMm, 0.05f)
        assertEquals(2.0f, config.cropMarkOffsetMm, 0.05f)
        assertEquals(10.0f, config.cropMarkLengthMm, 0.05f)
    }

    @Test
    fun testSpineThicknessCalculation() {
        val configStandard = SheetConfig(paperStockGsm = 80)
        // 40 pages on 80gsm = (40 / 2) * (80 / 800) = 20 * 0.1 = 2.0mm
        assertEquals(2.0f, configStandard.calculateSpineThicknessMm(40), 0.01f)

        val configHeavy = SheetConfig(paperStockGsm = 120)
        // 40 pages on 120gsm = (40 / 2) * (120 / 800) = 20 * 0.15 = 3.0mm
        assertEquals(3.0f, configHeavy.calculateSpineThicknessMm(40), 0.01f)
    }

    @Test
    fun testBatesNumberingStringFormatting() {
        val config = SheetConfig(
            showBatesNumbering = true,
            batesPrefix = "EXHIBIT-",
            batesStartNumber = 42,
            batesDigits = 6
        )

        val batesStr = "${config.batesPrefix}${config.batesStartNumber.toString().padStart(config.batesDigits, '0')}"
        assertEquals("EXHIBIT-000042", batesStr)
    }

    @Test
    fun testPaperDimensionsOrientation() {
        val a4ConfigPortrait = SheetConfig(
            paperSize = PaperSize.A4,
            orientation = SheetOrientation.PORTRAIT
        )
        val (wP, hP) = a4ConfigPortrait.getEffectiveDimensions()
        assertTrue(hP > wP)
        assertEquals(595.28f, wP, 0.01f)
        assertEquals(841.89f, hP, 0.01f)

        val a4ConfigLandscape = SheetConfig(
            paperSize = PaperSize.A4,
            orientation = SheetOrientation.LANDSCAPE
        )
        val (wL, hL) = a4ConfigLandscape.getEffectiveDimensions()
        assertTrue(wL > hL)
        assertEquals(841.89f, wL, 0.01f)
        assertEquals(595.28f, hL, 0.01f)
    }
}
