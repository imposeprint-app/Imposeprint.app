package com.example

import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.util.IncomingShareHelper
import com.example.util.PdfPrintHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SharesheetAndPrintOrientationTest {

    @Test
    fun incomingShareHelper_extractsNoUrisForNullIntentAndFormatsSizesCleanly() {
        assertTrue(IncomingShareHelper.extractIncomingUris(null).isEmpty())
        assertEquals("512 B", IncomingShareHelper.formatReadableFileSize(512))
        assertEquals("2.0 KB", IncomingShareHelper.formatReadableFileSize(2048))
        assertEquals("1.50 MB", IncomingShareHelper.formatReadableFileSize(1572864L))
    }

    @Test
    fun pdfPrintHelper_handlesMissingFilesGracefullyDuringOrientationInspection() {
        val missing = File("/tmp/nonexistent_page_weaver_test_${System.nanoTime()}.pdf")
        assertNull(PdfPrintHelper.getPdfFirstPageIsLandscape(missing))
        assertEquals(0, PdfPrintHelper.getPdfPageCount(missing))
    }

    @Test
    fun sheetConfig_autoOrientationResolvesNaturalDimensionsByGridGeometry() {
        // 2-in-1 side-by-side (2 cols x 1 row) resolves AUTO -> Landscape sheet
        val twoUp = SheetConfig(
            layoutMode = LayoutMode.TWO_IN_ONE,
            paperSize = PaperSize.A4,
            orientation = SheetOrientation.AUTO
        )
        val (w2, h2) = twoUp.getEffectiveDimensions()
        assertTrue("2-Up AUTO width ($w2) must exceed height ($h2)", w2 > h2)

        // 1-in-1 (1 col x 1 row) resolves AUTO -> Portrait sheet by default
        val oneUp = SheetConfig(
            layoutMode = LayoutMode.ONE_IN_ONE,
            paperSize = PaperSize.A4,
            orientation = SheetOrientation.AUTO
        )
        val (w1, h1) = oneUp.getEffectiveDimensions()
        assertTrue("1-Up AUTO height ($h1) must exceed width ($w1)", h1 > w1)

        // Explicit Landscape forces w > h even for 1-in-1
        val oneUpLandscape = oneUp.copy(orientation = SheetOrientation.LANDSCAPE)
        val (wl, hl) = oneUpLandscape.getEffectiveDimensions()
        assertTrue(wl > hl)
    }
}
