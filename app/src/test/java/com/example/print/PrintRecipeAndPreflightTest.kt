package com.example.print

import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.SheetOrientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrintRecipeAndPreflightTest {

    private val sampleLanPrinter = PrintStationPrinter(
        id = "lan_hp_410",
        name = "HP Ink Tank Wireless 410",
        description = "Wi-Fi IPP",
        protocol = PrintStationProtocol.IPP,
        host = "192.168.1.50",
        port = 631
    )

    @Test
    fun recipeSerialization_roundTripsAllFields() {
        val original = listOf(
            PrintRecipe(
                id = "custom_1",
                name = "A5 Zine Draft",
                subtitle = "Fast booklet test",
                copies = 3,
                quality = PrintStationQuality.DRAFT,
                colorMode = PrintStationColorMode.MONOCHROME,
                duplexMode = PrintStationDuplexMode.SHORT_EDGE,
                paperSize = PaperSize.LETTER,
                orientation = SheetOrientation.LANDSCAPE,
                layoutMode = LayoutMode.TWO_IN_ONE,
                isBuiltIn = false
            )
        )
        val json = PrintRecipeStore.serializeList(original)
        val decoded = PrintRecipeStore.deserializeList(json)
        assertEquals(1, decoded.size)
        assertEquals("custom_1", decoded.first().id)
        assertEquals("A5 Zine Draft", decoded.first().name)
        assertEquals(3, decoded.first().copies)
        assertEquals(PrintStationQuality.DRAFT, decoded.first().quality)
        assertEquals(PrintStationColorMode.MONOCHROME, decoded.first().colorMode)
        assertEquals(PrintStationDuplexMode.SHORT_EDGE, decoded.first().duplexMode)
        assertEquals(PaperSize.LETTER, decoded.first().paperSize)
        assertEquals(SheetOrientation.LANDSCAPE, decoded.first().orientation)
        assertEquals(LayoutMode.TWO_IN_ONE, decoded.first().layoutMode)
    }

    @Test
    fun preflight_allClearWhenPrinterReadyAndMatchesJob() {
        val caps = IppPrinterCapabilities(
            colorSupported = true,
            sidesSupported = setOf("one-sided", "two-sided-long-edge"),
            mediaReady = listOf("iso_a4_210x297mm"),
            inkSupplies = listOf(PrinterInkSupply(name = "Black", levelPercent = 72)),
            paperTrays = listOf(PrinterPaperTray(name = "Main Tray", isEmpty = false)),
            printerState = 3,
            scannedAtMs = 1_000L
        )
        val report = PrintPreflightEngine.evaluate(
            sheetCount = 4,
            sourcePageCount = 8,
            impositionOrder = ImpositionOrder.BOOKLET,
            paperSize = PaperSize.A4,
            colorMode = PrintStationColorMode.COLOR,
            duplexMode = PrintStationDuplexMode.LONG_EDGE,
            printer = sampleLanPrinter,
            capabilities = caps
        )
        assertTrue(report.isAllClear)
        assertEquals(PreflightSeverity.OK, report.highestSeverity)
    }

    @Test
    fun preflight_detectsEmptyInkAndEmptyTrayAsAlert() {
        val caps = IppPrinterCapabilities(
            colorSupported = true,
            inkSupplies = listOf(PrinterInkSupply(name = "Cyan", levelPercent = 0)),
            paperTrays = listOf(PrinterPaperTray(name = "Main Tray", isEmpty = true)),
            printerState = 5,
            stateReasons = setOf("media-empty-error"),
            scannedAtMs = 1_000L
        )
        val report = PrintPreflightEngine.evaluate(
            sheetCount = 2,
            sourcePageCount = 2,
            impositionOrder = ImpositionOrder.SEQUENTIAL,
            paperSize = PaperSize.A4,
            colorMode = PrintStationColorMode.COLOR,
            duplexMode = PrintStationDuplexMode.SIMPLEX,
            printer = sampleLanPrinter,
            capabilities = caps
        )
        assertFalse(report.isAllClear)
        assertEquals(PreflightSeverity.ALERT, report.highestSeverity)
        assertTrue(report.issues.any { it.id == "ink_empty" })
        assertTrue(report.issues.any { it.id == "tray_empty" })
    }

    @Test
    fun preflight_recommendsGuidedManualDuplexAndMonochromeAndBookletPadding() {
        val caps = IppPrinterCapabilities(
            colorSupported = false,
            sidesSupported = setOf("one-sided"),
            mediaReady = listOf("na_letter_8.5x11in"),
            inkSupplies = listOf(PrinterInkSupply(name = "Black", levelPercent = 9)),
            printerState = 3,
            scannedAtMs = 1_000L
        )
        val report = PrintPreflightEngine.evaluate(
            sheetCount = 2,
            sourcePageCount = 6,
            impositionOrder = ImpositionOrder.BOOKLET,
            paperSize = PaperSize.A4,
            colorMode = PrintStationColorMode.COLOR,
            duplexMode = PrintStationDuplexMode.SIMPLEX,
            printer = sampleLanPrinter,
            capabilities = caps
        )
        assertEquals(PreflightSeverity.WARNING, report.highestSeverity)
        assertTrue(report.issues.any { it.id == "booklet_padding" })
        assertTrue(report.issues.any { it.id == "ink_low" })
        assertTrue(report.issues.any { it.id == "paper_mismatch" })
        assertTrue(report.issues.any { it.quickAction == PreflightQuickAction.SWITCH_MONOCHROME })
        assertTrue(report.issues.any { it.quickAction == PreflightQuickAction.OPEN_MANUAL_DUPLEX })
    }
}
