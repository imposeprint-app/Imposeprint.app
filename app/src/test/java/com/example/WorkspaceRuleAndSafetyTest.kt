package com.example

import com.example.model.SheetConfig
import com.example.ui.components.WorkspaceRuleOperations
import com.example.util.PdfPrintHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceRuleAndSafetyTest {

    @Test
    fun applyMarginPresetMm_enablesMarginsAndConvertsMillimetersToPoints() {
        val base = SheetConfig(drawMargins = false, marginPt = 0f)
        val updated = WorkspaceRuleOperations.applyMarginPresetMm(base, 10f)

        assertTrue(updated.drawMargins)
        assertEquals(28.3465f, updated.marginPt, 0.05f)
    }

    @Test
    fun applyMarginPresetMm_zeroDisablesDrawMargins() {
        val base = SheetConfig(drawMargins = true, marginPt = 24f)
        val updated = WorkspaceRuleOperations.applyMarginPresetMm(base, 0f)

        assertFalse(updated.drawMargins)
        assertEquals(0f, updated.marginPt, 0.001f)
    }

    @Test
    fun applyGutterPresetMm_clampsToValidPointRange() {
        val base = SheetConfig(spacingPt = 0f)
        val moderate = WorkspaceRuleOperations.applyGutterPresetMm(base, 5f)
        val clamped = WorkspaceRuleOperations.applyGutterPresetMm(base, 999f)

        assertEquals(14.17325f, moderate.spacingPt, 0.05f)
        assertEquals(96f, clamped.spacingPt, 0.001f)
    }

    @Test
    fun resetMargins_clearsMarginGutterAndSafeZone() {
        val base = SheetConfig(
            drawMargins = true,
            marginPt = 30f,
            spacingPt = 16f,
            safeMarginPt = 12f,
            showSafeZoneGuide = true
        )
        val reset = WorkspaceRuleOperations.resetMargins(base)

        assertFalse(reset.drawMargins)
        assertEquals(0f, reset.marginPt, 0.001f)
        assertEquals(0f, reset.spacingPt, 0.001f)
        assertEquals(0f, reset.safeMarginPt, 0.001f)
        assertFalse(reset.showSafeZoneGuide)
    }

    @Test
    fun resetBleedAndMarks_clearsAllPrepressMarkOverrides() {
        val base = SheetConfig(
            showCutLines = true,
            bleedPt = 9f,
            showBleedGuide = true,
            cropMarkOffsetPt = 10f,
            cropMarkLengthPt = 20f,
            cropMarkWeightPt = 1.5f,
            showPrinterSlug = true,
            creepPt = 3f,
            duplexBackOffsetXMm = 2.5f,
            duplexBackOffsetYMm = -1.5f,
            cmykSimulationMode = true
        )
        val reset = WorkspaceRuleOperations.resetBleedAndMarks(base)

        assertFalse(reset.showCutLines)
        assertEquals(0f, reset.bleedPt, 0.001f)
        assertFalse(reset.showBleedGuide)
        assertEquals(4f, reset.cropMarkOffsetPt, 0.001f)
        assertEquals(12f, reset.cropMarkLengthPt, 0.001f)
        assertEquals(0.75f, reset.cropMarkWeightPt, 0.001f)
        assertFalse(reset.showPrinterSlug)
        assertEquals(0f, reset.creepPt, 0.001f)
        assertEquals(0f, reset.duplexBackOffsetXMm, 0.001f)
        assertEquals(0f, reset.duplexBackOffsetYMm, 0.001f)
        assertFalse(reset.cmykSimulationMode)
    }

    @Test
    fun pdfPrintHelper_currentActivityClearsCleanly() {
        PdfPrintHelper.currentActivity = null
        assertNull(PdfPrintHelper.currentActivity)
    }
}
