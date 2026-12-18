package com.example

import android.graphics.Bitmap
import com.example.model.CropRect
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.util.PdfExporter
import com.example.util.SheetExportFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageImpositionEngineTest {

    private fun createDummyBitmap(): Bitmap {
        return try {
            val unsafeField = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe")
            unsafeField.isAccessible = true
            val unsafe = unsafeField.get(null)
            val allocateInstance = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
            allocateInstance.invoke(unsafe, Bitmap::class.java) as Bitmap
        } catch (_: Exception) {
            Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
    }

    private fun createMockPage(index: Int, name: String = "TestDoc"): PageItem {
        val bmp = createDummyBitmap()
        return PageItem(
            id = "mock_p_$index",
            sourceName = name,
            originalPageIndex = index,
            bitmap = bmp,
            pdfPageWidthPt = 595,
            pdfPageHeightPt = 842
        )
    }

    private fun createMockPages(count: Int): List<PageItem> {
        return (0 until count).map { createMockPage(it) }
    }

    @Test
    fun testEmptyPagesProducesEmptySheets() {
        val config = SheetConfig()
        val sheets = PdfExporter.composeSheets(emptyList(), config)
        assertTrue(sheets.isEmpty())
    }

    @Test
    fun testOneInOneLayout() {
        val pages = createMockPages(5)
        val config = SheetConfig(layoutMode = LayoutMode.ONE_IN_ONE)
        val sheets = PdfExporter.composeSheets(pages, config)

        assertEquals(5, sheets.size)
        for (i in 0 until 5) {
            assertEquals(1, sheets[i].cells.size)
            assertEquals("mock_p_$i", sheets[i].cells[0].pageItem?.id)
        }
    }

    @Test
    fun testTwoInOneLayout() {
        val pages = createMockPages(6)
        val config = SheetConfig(layoutMode = LayoutMode.TWO_IN_ONE)
        val sheets = PdfExporter.composeSheets(pages, config)

        assertEquals(3, sheets.size)
        assertEquals(2, sheets[0].cells.size)
        assertEquals("mock_p_0", sheets[0].cells[0].pageItem?.id)
        assertEquals("mock_p_1", sheets[0].cells[1].pageItem?.id)
        assertEquals("mock_p_2", sheets[1].cells[0].pageItem?.id)
        assertEquals("mock_p_3", sheets[1].cells[1].pageItem?.id)
    }

    @Test
    fun testFourInOneLayout() {
        val pages = createMockPages(10)
        val config = SheetConfig(layoutMode = LayoutMode.FOUR_IN_ONE)
        val sheets = PdfExporter.composeSheets(pages, config)

        // 10 pages in 4-up requires 3 sheets
        assertEquals(3, sheets.size)
        assertEquals(4, sheets[0].cells.size)
        assertEquals(4, sheets[1].cells.size)
        assertEquals(4, sheets[2].cells.size)

        // Sheet 3 should have 2 pages and 2 empty slots
        assertNotNull(sheets[2].cells[0].pageItem)
        assertNotNull(sheets[2].cells[1].pageItem)
        assertEquals(null, sheets[2].cells[2].pageItem)
        assertEquals(null, sheets[2].cells[3].pageItem)
    }

    @Test
    fun testCustomGridMatrix() {
        val pages = createMockPages(15)
        val config = SheetConfig(
            layoutMode = LayoutMode.CUSTOM_GRID,
            customCols = 3,
            customRows = 2 // 6 pages per sheet
        )
        val sheets = PdfExporter.composeSheets(pages, config)

        // 15 pages with 6 per sheet = 3 sheets
        assertEquals(3, sheets.size)
        assertEquals(6, sheets[0].cells.size)
        assertEquals(6, sheets[1].cells.size)
        assertEquals(6, sheets[2].cells.size)

        assertEquals("mock_p_0", sheets[0].cells[0].pageItem?.id)
        assertEquals("mock_p_5", sheets[0].cells[5].pageItem?.id)
        assertEquals("mock_p_6", sheets[1].cells[0].pageItem?.id)
    }

    @Test
    fun testBookletSaddleStitchImpositionEightPages() {
        // Standard 8-page booklet signatures
        // Sheet 0 Front: [P8, P1], Sheet 1 Back: [P2, P7]
        // Sheet 2 Front: [P6, P3], Sheet 3 Back: [P4, P5]
        val pages = createMockPages(8)
        val config = SheetConfig(
            layoutMode = LayoutMode.TWO_IN_ONE,
            impositionOrder = ImpositionOrder.BOOKLET
        )
        val sheets = PdfExporter.composeSheets(pages, config)

        assertEquals(4, sheets.size) // 8 pages / 2 per sheet = 4 spreads

        // Sheet 0 Front spread: [Page 8, Page 1]
        assertEquals("mock_p_7", sheets[0].cells[0].pageItem?.id)
        assertEquals("mock_p_0", sheets[0].cells[1].pageItem?.id)

        // Sheet 1 Back spread: [Page 2, Page 7]
        assertEquals("mock_p_1", sheets[1].cells[0].pageItem?.id)
        assertEquals("mock_p_6", sheets[1].cells[1].pageItem?.id)

        // Sheet 2 Front spread: [Page 6, Page 3]
        assertEquals("mock_p_5", sheets[2].cells[0].pageItem?.id)
        assertEquals("mock_p_2", sheets[2].cells[1].pageItem?.id)

        // Sheet 3 Back spread: [Page 4, Page 5]
        assertEquals("mock_p_3", sheets[3].cells[0].pageItem?.id)
        assertEquals("mock_p_4", sheets[3].cells[1].pageItem?.id)
    }

    @Test
    fun testBookletAutoPaddingToMultipleOfFour() {
        // 5 pages must be padded to 8 pages (next multiple of 4)
        val pages = createMockPages(5)
        val config = SheetConfig(
            layoutMode = LayoutMode.TWO_IN_ONE,
            impositionOrder = ImpositionOrder.BOOKLET
        )
        val sheets = PdfExporter.composeSheets(pages, config)

        assertEquals(4, sheets.size)
        // Outer back cover (slot 0 on sheet 0) was index 7 which is empty filler
        assertEquals(null, sheets[0].cells[0].pageItem)
        // Front cover (slot 1 on sheet 0) was index 0 (page 1)
        assertEquals("mock_p_0", sheets[0].cells[1].pageItem?.id)
    }

    @Test
    fun testBookletCreepCompensation() {
        val pages = createMockPages(8)
        val configWithoutCreep = SheetConfig(
            layoutMode = LayoutMode.TWO_IN_ONE,
            impositionOrder = ImpositionOrder.BOOKLET,
            creepPt = 0f
        )
        val configWithCreep = SheetConfig(
            layoutMode = LayoutMode.TWO_IN_ONE,
            impositionOrder = ImpositionOrder.BOOKLET,
            creepPt = 6f
        )

        val sheetsWithout = PdfExporter.composeSheets(pages, configWithoutCreep)
        val sheetsWith = PdfExporter.composeSheets(pages, configWithCreep)

        // Sheet 0 has creep shift 0
        assertEquals(sheetsWithout[0].cells[0].boundsLeft, sheetsWith[0].cells[0].boundsLeft, 0.01f)

        // Inner sheets (e.g. Sheet 3) must be shifted towards spine
        val innerWithout = sheetsWithout[3].cells[0].boundsLeft
        val innerWith = sheetsWith[3].cells[0].boundsLeft
        assertTrue("Inner booklet sheet bounds must shift with creep compensation", innerWith > innerWithout)
    }

    @Test
    fun testCutAndStackImposition() {
        val pages = createMockPages(8)
        val config = SheetConfig(
            layoutMode = LayoutMode.TWO_IN_ONE,
            impositionOrder = ImpositionOrder.CUT_AND_STACK
        )
        val sheets = PdfExporter.composeSheets(pages, config)

        // 8 pages with 2-in-1 = 4 sheets.
        // Stack 1 (left side): P1, P2, P3, P4
        // Stack 2 (right side): P5, P6, P7, P8
        assertEquals(4, sheets.size)
        assertEquals("mock_p_0", sheets[0].cells[0].pageItem?.id)
        assertEquals("mock_p_4", sheets[0].cells[1].pageItem?.id)

        assertEquals("mock_p_1", sheets[1].cells[0].pageItem?.id)
        assertEquals("mock_p_5", sheets[1].cells[1].pageItem?.id)

        assertEquals("mock_p_2", sheets[2].cells[0].pageItem?.id)
        assertEquals("mock_p_6", sheets[2].cells[1].pageItem?.id)

        assertEquals("mock_p_3", sheets[3].cells[0].pageItem?.id)
        assertEquals("mock_p_7", sheets[3].cells[1].pageItem?.id)
    }

    @Test
    fun testStepAndRepeatImposition() {
        val pages = createMockPages(2)
        val config = SheetConfig(
            layoutMode = LayoutMode.FOUR_IN_ONE,
            impositionOrder = ImpositionOrder.STEP_AND_REPEAT
        )
        val sheets = PdfExporter.composeSheets(pages, config)

        // Each page repeats across all 4 slots of its own sheet
        assertEquals(2, sheets.size)
        for (slot in 0 until 4) {
            assertEquals("mock_p_0", sheets[0].cells[slot].pageItem?.id)
            assertEquals("mock_p_1", sheets[1].cells[slot].pageItem?.id)
        }
    }

    @Test
    fun testMiniZineEightFoldImposition() {
        val pages = createMockPages(8)
        val config = SheetConfig(
            layoutMode = LayoutMode.EIGHT_IN_ONE,
            impositionOrder = ImpositionOrder.MINI_ZINE_8
        )
        val sheets = PdfExporter.composeSheets(pages, config)

        // 8 pages fit on 1 sheet
        assertEquals(1, sheets.size)
        val cells = sheets[0].cells
        assertEquals(8, cells.size)

        // Top row (cells 0..3) must have rotation offset 180° for folding
        for (i in 0..3) {
            assertEquals(180, cells[i].rotationOffset)
        }
        // Bottom row (cells 4..7) must have rotation offset 0°
        for (i in 4..7) {
            assertEquals(0, cells[i].rotationOffset)
        }
    }

    @Test
    fun testDuplexExportFilterSplitsCorrectly() {
        val pages = createMockPages(12)
        val config = SheetConfig(layoutMode = LayoutMode.TWO_IN_ONE)
        val sheets = PdfExporter.composeSheets(pages, config) // 6 sheets total (indices 0..5)

        val allSheets = PdfExporter.filterSheets(sheets, SheetExportFilter.ALL)
        assertEquals(6, allSheets.size)

        val frontSheets = PdfExporter.filterSheets(sheets, SheetExportFilter.FRONT_ONLY)
        // Indices 0, 2, 4 (3 sheets)
        assertEquals(3, frontSheets.size)
        assertEquals(0, frontSheets[0].sheetIndex)
        assertEquals(2, frontSheets[1].sheetIndex)
        assertEquals(4, frontSheets[2].sheetIndex)

        val backSheets = PdfExporter.filterSheets(sheets, SheetExportFilter.BACK_ONLY)
        // Indices 1, 3, 5 (3 sheets)
        assertEquals(3, backSheets.size)
        assertEquals(1, backSheets[0].sheetIndex)
        assertEquals(3, backSheets[1].sheetIndex)
        assertEquals(5, backSheets[2].sheetIndex)

        val reverseBackSheets = PdfExporter.filterSheets(sheets, SheetExportFilter.REVERSE_BACK_ONLY)
        // Indices 5, 3, 1 (3 sheets in reverse order for manual duplex re-feed)
        assertEquals(3, reverseBackSheets.size)
        assertEquals(5, reverseBackSheets[0].sheetIndex)
        assertEquals(3, reverseBackSheets[1].sheetIndex)
        assertEquals(1, reverseBackSheets[2].sheetIndex)
    }

    @Test
    fun testCropRectValidation() {
        val full = CropRect.FULL
        assertTrue(full.isFull)
        assertEquals(0, full.leftPercent)
        assertEquals(0, full.topPercent)
        assertEquals(0, full.rightPercent)
        assertEquals(0, full.bottomPercent)

        val trimmed = CropRect(left = 0.05f, top = 0.10f, right = 0.95f, bottom = 0.90f)
        assertFalse(trimmed.isFull)
        assertEquals(5, trimmed.leftPercent)
        assertEquals(10, trimmed.topPercent)
        assertEquals(5, trimmed.rightPercent)
        assertEquals(10, trimmed.bottomPercent)
    }

    @Test
    fun testOddFinalPageExpansion() {
        val pages = createMockPages(3)
        
        // When expandOddFinalPage is false (standard default)
        val standardConfig = SheetConfig(layoutMode = LayoutMode.TWO_IN_ONE, expandOddFinalPage = false)
        val standardSheets = PdfExporter.composeSheets(pages, standardConfig)
        assertEquals(2, standardSheets.size)
        assertFalse(standardSheets[1].isOddExpanded)
        assertEquals(2, standardSheets[1].cells.size)
        assertNotNull(standardSheets[1].cells[0].pageItem)
        assertEquals(null, standardSheets[1].cells[1].pageItem)

        // When expandOddFinalPage is true (optional user setting)
        val expandedConfig = SheetConfig(layoutMode = LayoutMode.TWO_IN_ONE, expandOddFinalPage = true, rotateExpandedOddPage = false)
        val expandedSheets = PdfExporter.composeSheets(pages, expandedConfig)
        assertEquals(2, expandedSheets.size)
        assertTrue(expandedSheets[1].isOddExpanded)
        assertEquals(1, expandedSheets[1].cells.size)
        assertTrue(expandedSheets[1].cells[0].isExpandedFullSheet)
        assertEquals("mock_p_2", expandedSheets[1].cells[0].pageItem?.id)
    }

    @Test
    fun testApplyPdfMetadataAndSecurityWritesAndSanitizesDocumentInfo() {
        val tempFile = java.io.File.createTempFile("pageweaver_meta_test", ".pdf")
        try {
            com.tom_roush.pdfbox.pdmodel.PDDocument().use { doc ->
                doc.addPage(com.tom_roush.pdfbox.pdmodel.PDPage())
                doc.save(tempFile)
            }

            val customMetaConfig = SheetConfig(
                documentTitle = "Spring Catalog 2026",
                pdfAuthor = "Adhiraj Publishing",
                pdfSubject = "Print-Ready 4-Up Proof",
                pdfKeywords = "catalog, prepress, saddle-stitch",
                pdfCreator = "ImposePrint",
                sanitizeMetadata = false
            )
            assertTrue(PdfExporter.shouldPostProcessPdf(customMetaConfig))
            PdfExporter.applyPdfMetadataAndSecurity(tempFile, customMetaConfig)

            com.tom_roush.pdfbox.pdmodel.PDDocument.load(tempFile).use { reloaded ->
                val info = reloaded.documentInformation
                assertEquals("Spring Catalog 2026", info.title)
                assertEquals("Adhiraj Publishing", info.author)
                assertEquals("Print-Ready 4-Up Proof", info.subject)
                assertEquals("catalog, prepress, saddle-stitch", info.keywords)
                assertEquals("ImposePrint", info.creator)
                assertEquals("ImposePrint PDF Engine", info.producer)
            }

            val sanitizedConfig = customMetaConfig.copy(sanitizeMetadata = true)
            PdfExporter.applyPdfMetadataAndSecurity(tempFile, sanitizedConfig)

            com.tom_roush.pdfbox.pdmodel.PDDocument.load(tempFile).use { sanitized ->
                val info = sanitized.documentInformation
                assertEquals("", info.title ?: "")
                assertEquals("", info.author ?: "")
                assertEquals("", info.subject ?: "")
                assertEquals("", info.keywords ?: "")
                assertEquals("", info.creator ?: "")
                assertEquals("", info.producer ?: "")
            }
        } finally {
            tempFile.delete()
        }
    }
}
