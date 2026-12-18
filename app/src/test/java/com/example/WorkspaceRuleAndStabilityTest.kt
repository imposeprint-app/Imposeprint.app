package com.example

import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.ui.components.WorkspaceRuleOperations
import com.example.util.PdfPrintHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceRuleAndStabilityTest {

    @Test
    fun applyMarginPresetMm_enablesMarginsWhenPositive_andDisablesWhenZero() {
        val base = SheetConfig(drawMargins = false, marginPt = 0f)

        val withMargin = WorkspaceRuleOperations.applyMarginPresetMm(base, 10f)
        assertTrue(withMargin.drawMargins)
        assertEquals(28.3465f, withMargin.marginPt, 0.05f)
        assertEquals(28.3465f, withMargin.effectiveMargin, 0.05f)

        val zeroed = WorkspaceRuleOperations.applyMarginPresetMm(withMargin, 0f)
        assertFalse(zeroed.drawMargins)
        assertEquals(0f, zeroed.marginPt, 0.001f)
        assertEquals(0f, zeroed.effectiveMargin, 0.001f)
    }

    @Test
    fun applyGutterPresetMm_clampsIntoSafeRange() {
        val base = SheetConfig()
        assertEquals(0f, WorkspaceRuleOperations.applyGutterPresetMm(base, -5f).spacingPt, 0.001f)
        assertEquals(14.173f, WorkspaceRuleOperations.applyGutterPresetMm(base, 5f).spacingPt, 0.05f)
        assertEquals(96f, WorkspaceRuleOperations.applyGutterPresetMm(base, 100f).spacingPt, 0.001f)
    }

    @Test
    fun resetMargins_restoresZeroMarginsAndGutter() {
        val modified = SheetConfig(
            drawMargins = true,
            marginPt = 36f,
            spacingPt = 18f,
            safeMarginPt = 12f,
            showSafeZoneGuide = true
        )
        val reset = WorkspaceRuleOperations.resetMargins(modified)
        assertFalse(reset.drawMargins)
        assertEquals(0f, reset.marginPt, 0.001f)
        assertEquals(0f, reset.spacingPt, 0.001f)
        assertEquals(0f, reset.safeMarginPt, 0.001f)
        assertFalse(reset.showSafeZoneGuide)
    }

    @Test
    fun resetBleedAndMarks_clearsBleedCutLinesAndGuides() {
        val modified = SheetConfig(
            bleedPt = 8.5f,
            showBleedGuide = true,
            showCutLines = true,
            showPrinterSlug = true,
            creepPt = 2.5f,
            duplexBackOffsetXMm = 1.5f,
            duplexBackOffsetYMm = -0.8f,
            cmykSimulationMode = true
        )
        val reset = WorkspaceRuleOperations.resetBleedAndMarks(modified)
        assertEquals(0f, reset.bleedPt, 0.001f)
        assertFalse(reset.showBleedGuide)
        assertFalse(reset.showCutLines)
        assertFalse(reset.showPrinterSlug)
        assertEquals(0f, reset.creepPt, 0.001f)
        assertEquals(0f, reset.duplexBackOffsetXMm, 0.001f)
        assertEquals(0f, reset.duplexBackOffsetYMm, 0.001f)
        assertFalse(reset.cmykSimulationMode)
    }

    @Test
    fun pdfPrintHelper_currentActivity_clearsCleanly() {
        PdfPrintHelper.currentActivity = null
        assertNull(PdfPrintHelper.currentActivity)
    }

    @Test
    fun sheetConfig_dimensionsRespectPaperAndOrientation() {
        val portraitA4 = SheetConfig(paperSize = PaperSize.A4, orientation = SheetOrientation.PORTRAIT)
        val (pw, ph) = portraitA4.getEffectiveDimensions()
        assertTrue(ph > pw)

        val landscapeA4 = portraitA4.copy(orientation = SheetOrientation.LANDSCAPE)
        val (lw, lh) = landscapeA4.getEffectiveDimensions()
        assertTrue(lw > lh)
    }
}
