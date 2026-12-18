package com.example

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.os.Build
import com.example.model.CropRect
import com.example.model.ExportFormat
import com.example.model.ExportOptions
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaperSize
import com.example.model.PdfEditableTextBlock
import com.example.model.PrepressPresetProfile
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import com.example.model.WorkspaceLayoutConfig
import com.example.model.WorkspaceModuleId
import com.example.ui.PageWeaverViewModel
import com.example.ui.components.DragHandleType
import com.example.ui.components.WorkspaceRuleOperations
import com.example.ui.components.WorkspaceRuleTab
import com.example.ui.components.applyCropDrag
import com.example.util.AndroidCompatUtils
import com.example.util.DevicePerformanceTier
import com.example.util.DocumentImageProcessor
import com.example.util.DocumentImportConverter
import com.example.util.InAppUpdaterManager
import com.example.util.LocaleHelper
import com.example.util.MultiFormatExporter
import com.example.util.OcrCandidateLine
import com.example.util.OcrImageEnhancer
import com.example.util.ParallelComputeEngine
import com.example.util.PdfCodeOptimizer
import com.example.util.PdfExporter
import com.example.util.PdfPrintHelper
import com.example.util.PdfReaderIntelligence
import com.example.util.PdfRendererHelper
import com.example.util.PerformanceGovernor
import com.example.util.PrepressRenderCommons
import com.example.util.PrintImpactEngine
import com.example.util.PrintSequenceParser
import com.example.util.RawPdfSpan
import com.example.util.SheetExportFilter
import com.example.util.UserPreferencesManager
import com.example.util.VectorPdfWriter
import com.example.util.WifiTurnOnHelper
import com.example.util.WorkspaceBitmapBufferResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipInputStream

class BugFixRegressionTest {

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

    private fun createMockPages(count: Int): List<PageItem> {
        val bmp = createDummyBitmap()
        return (0 until count).map { idx ->
            PageItem(
                id = "p_$idx",
                sourceName = "Doc.pdf",
                originalPageIndex = idx,
                bitmap = bmp,
                pdfPageWidthPt = 595,
                pdfPageHeightPt = 842
            )
        }
    }

    @Test
    fun twoColumnOcrReadingOrder_neverDropsGutterZoneLines() {
        val lines = listOf(
            OcrCandidateLine("Header Span", 0.10f, 0.04f, 0.90f, 0.08f, 0.95f),
            OcrCandidateLine("L1", 0.05f, 0.14f, 0.45f, 0.17f, 0.95f),
            OcrCandidateLine("L2", 0.05f, 0.20f, 0.45f, 0.23f, 0.95f),
            OcrCandidateLine("L3", 0.05f, 0.26f, 0.45f, 0.29f, 0.95f),
            OcrCandidateLine("L4", 0.05f, 0.32f, 0.45f, 0.35f, 0.95f),
            // Line ending inside (0.485, 0.515) previously fell through all three filter predicates
            OcrCandidateLine("L5 Gutter Edge", 0.06f, 0.38f, 0.502f, 0.41f, 0.95f),
            OcrCandidateLine("R1", 0.54f, 0.14f, 0.94f, 0.17f, 0.95f),
            OcrCandidateLine("R2", 0.54f, 0.20f, 0.94f, 0.23f, 0.95f),
            OcrCandidateLine("R3", 0.54f, 0.26f, 0.94f, 0.29f, 0.95f),
            OcrCandidateLine("R4", 0.54f, 0.32f, 0.94f, 0.35f, 0.95f),
            // Line starting inside (0.485, 0.515) previously fell through all three filter predicates
            OcrCandidateLine("R5 Gutter Edge", 0.498f, 0.38f, 0.93f, 0.41f, 0.95f)
        )

        val ordered = OcrImageEnhancer.sortReadingOrder(lines)
        assertEquals("Every input OCR line must be preserved", lines.size, ordered.size)
        assertEquals(
            listOf(
                "Header Span",
                "L1", "L2", "L3", "L4", "L5 Gutter Edge",
                "R1", "R2", "R3", "R4", "R5 Gutter Edge"
            ),
            ordered.map { it.text }
        )
    }

    @Test
    fun miniZine8_preservesAllPagesAcrossMultipleSignatures() {
        val pages = createMockPages(12)
        val config = SheetConfig(
            layoutMode = LayoutMode.EIGHT_IN_ONE,
            impositionOrder = ImpositionOrder.MINI_ZINE_8
        )

        val sheets = PdfExporter.composeSheets(pages, config)
        assertEquals(2, sheets.size)

        val placedIds = sheets.flatMap { sheet -> sheet.cells.mapNotNull { it.pageItem?.id } }
        assertEquals(12, placedIds.size)
        assertEquals((0 until 12).map { "p_$it" }.toSet(), placedIds.toSet())

        // Second sheet should hold pages 8..11 in its bottom row [P9, P10, P11, P12]
        assertEquals("p_8", sheets[1].cells[4].pageItem?.id)
        assertEquals("p_9", sheets[1].cells[5].pageItem?.id)
        assertEquals("p_10", sheets[1].cells[6].pageItem?.id)
        assertEquals("p_11", sheets[1].cells[7].pageItem?.id)
    }

    @Test
    fun bookletCreep_alignsFrontAndBackOfSamePhysicalLeaf() {
        // 4-page booklet = 1 physical sheet (2 sides) -> 0 creep on both front and back
        val fourPages = createMockPages(4)
        val configNoCreep = SheetConfig(
            layoutMode = LayoutMode.TWO_IN_ONE,
            impositionOrder = ImpositionOrder.BOOKLET,
            creepPt = 0f
        )
        val configWithCreep = configNoCreep.copy(creepPt = 6f)

        val base4 = PdfExporter.composeSheets(fourPages, configNoCreep)
        val creep4 = PdfExporter.composeSheets(fourPages, configWithCreep)
        assertEquals(base4[0].cells[0].boundsLeft, creep4[0].cells[0].boundsLeft, 0.001f)
        assertEquals(base4[1].cells[0].boundsLeft, creep4[1].cells[0].boundsLeft, 0.001f)

        // 12-page booklet = 3 physical leaves (6 sides): leaf 0 -> 0pt, leaf 1 -> 3pt, leaf 2 -> 6pt
        val twelvePages = createMockPages(12)
        val base12 = PdfExporter.composeSheets(twelvePages, configNoCreep)
        val creep12 = PdfExporter.composeSheets(twelvePages, configWithCreep)
        assertEquals(6, creep12.size)

        // Leaf 0: sheet 0 (front) and sheet 1 (back) both have 0 shift
        assertEquals(0f, creep12[0].cells[0].boundsLeft - base12[0].cells[0].boundsLeft, 0.01f)
        assertEquals(0f, creep12[1].cells[0].boundsLeft - base12[1].cells[0].boundsLeft, 0.01f)

        // Leaf 1: sheet 2 (front) and sheet 3 (back) both have 3pt shift
        assertEquals(3f, creep12[2].cells[0].boundsLeft - base12[2].cells[0].boundsLeft, 0.01f)
        assertEquals(3f, creep12[3].cells[0].boundsLeft - base12[3].cells[0].boundsLeft, 0.01f)
        assertEquals(-3f, creep12[2].cells[1].boundsLeft - base12[2].cells[1].boundsLeft, 0.01f)
        assertEquals(-3f, creep12[3].cells[1].boundsLeft - base12[3].cells[1].boundsLeft, 0.01f)

        // Leaf 2: sheet 4 (front) and sheet 5 (back) both have 6pt shift
        assertEquals(6f, creep12[4].cells[0].boundsLeft - base12[4].cells[0].boundsLeft, 0.01f)
        assertEquals(6f, creep12[5].cells[0].boundsLeft - base12[5].cells[0].boundsLeft, 0.01f)
    }

    @Test
    fun composeSheets_populatesTotalPagesAndClampsPosterTilingMargins() {
        val pages = createMockPages(8)
        val fourUpSheets = PdfExporter.composeSheets(
            pages,
            SheetConfig(layoutMode = LayoutMode.FOUR_IN_ONE)
        )
        assertEquals(2, fourUpSheets.size)
        assertTrue(fourUpSheets.all { it.totalPages == 8 && it.effectiveTotalPages == 8 })

        val extremeMarginPoster = SheetConfig(
            paperSize = PaperSize.A4,
            impositionOrder = ImpositionOrder.POSTER_TILING,
            posterGridCols = 2,
            posterGridRows = 2,
            drawMargins = true,
            marginPt = 9999f
        )
        val posterSheets = PdfExporter.composeSheets(pages, extremeMarginPoster)
        assertEquals(4, posterSheets.size)
        posterSheets.forEach { sheet ->
            val cell = sheet.cells.single()
            assertTrue("Cell right must remain > left", cell.boundsRight > cell.boundsLeft)
            assertTrue("Cell bottom must remain > top", cell.boundsBottom > cell.boundsTop)
            assertEquals(8, sheet.effectiveTotalPages)
        }

        val extremeMarginPosterAll = extremeMarginPoster.copy(
            impositionOrder = ImpositionOrder.POSTER_TILING_ALL
        )
        val posterAllSheets = PdfExporter.composeSheets(pages.take(2), extremeMarginPosterAll)
        assertEquals(8, posterAllSheets.size)
        posterAllSheets.forEach { sheet ->
            val cell = sheet.cells.single()
            assertTrue("Cell right must remain > left", cell.boundsRight > cell.boundsLeft)
            assertTrue("Cell bottom must remain > top", cell.boundsBottom > cell.boundsTop)
            assertEquals(2, sheet.effectiveTotalPages)
        }
    }

    @Test
    fun workspaceLayoutConfig_neverMinimizesLastRemainingModule() {
        // Minimize SHEET_CANVAS first, then three more modules, leaving only TOP_HEADER visible
        var cfg = WorkspaceLayoutConfig.DEFAULT
            .deleteModule(WorkspaceModuleId.SHEET_CANVAS)
            .deleteModule(WorkspaceModuleId.MODE_SWITCHER)
            .deleteModule(WorkspaceModuleId.PAGES_STRIP)
            .deleteModule(WorkspaceModuleId.BOTTOM_DOCK)

        assertEquals(WorkspaceModuleId.entries.size - 1, cfg.minimizedModules.size)
        assertFalse(cfg.isMinimized(WorkspaceModuleId.TOP_HEADER))

        // Attempting to minimize the final remaining visible module must be blocked
        val blockedDelete = cfg.deleteModule(WorkspaceModuleId.TOP_HEADER)
        assertEquals(cfg, blockedDelete)
        assertFalse(blockedDelete.isMinimized(WorkspaceModuleId.TOP_HEADER))

        val blockedToggle = cfg.toggleMinimized(WorkspaceModuleId.TOP_HEADER)
        assertEquals(cfg, blockedToggle)
        assertFalse(blockedToggle.isMinimized(WorkspaceModuleId.TOP_HEADER))
    }

    @Test
    fun localeHelper_normalizesRegionalAndInvalidLocaleTags() {
        assertEquals("pt", LocaleHelper.normalizeSupportedLocaleTag("pt-BR"))
        assertEquals("zh", LocaleHelper.normalizeSupportedLocaleTag("zh_CN"))
        assertEquals("es", LocaleHelper.normalizeSupportedLocaleTag("ES-mx"))
        assertEquals("en", LocaleHelper.normalizeSupportedLocaleTag(""))
        assertEquals("en", LocaleHelper.normalizeSupportedLocaleTag("system", allowSystemFallback = false))
        assertEquals("en", LocaleHelper.normalizeSupportedLocaleTag("xx-INVALID"))
    }

    @Test
    fun printImpactEngine_stepAndRepeatFallbackAndPosterPeakEcoLabel() {
        // Step & Repeat without composedSheets still accounts for all filled slots per sheet
        val stepRepeatConfig = SheetConfig(
            layoutMode = LayoutMode.EIGHT_IN_ONE,
            impositionOrder = ImpositionOrder.STEP_AND_REPEAT
        )
        val stepRepeatReport = PrintImpactEngine.calculate(
            originalPageCount = 2,
            composedSheetSides = 2,
            config = stepRepeatConfig,
            composedSheets = emptyList(),
            isDuplexPrinting = false
        )
        assertEquals(16, stepRepeatReport.baselinePhysicalSheets)
        assertEquals(2, stepRepeatReport.physicalSheetsUsed)
        assertEquals(14, stepRepeatReport.physicalSheetsSaved)
        assertEquals(100f, stepRepeatReport.slotUtilizationPercent, 0.01f)
        // Peak Eco scenario for 2-page Step & Repeat must reflect 2 sheet sides (1 duplex sheet), not hardcoded 1 side
        val stepPeakScenario = stepRepeatReport.scenarios.last()
        assertEquals(1, stepPeakScenario.physicalSheets)

        // 4-page Step & Repeat -> 4 sheet sides -> 2 duplex physical sheets at Peak Eco
        val stepRepeat4Report = PrintImpactEngine.calculate(
            originalPageCount = 4,
            composedSheetSides = 4,
            config = stepRepeatConfig,
            composedSheets = emptyList(),
            isDuplexPrinting = false
        )
        assertEquals(2, stepRepeat4Report.scenarios.last().physicalSheets)

        // Poster Tiling Peak Eco label must reflect 1-Up rather than falsely claiming 2-Up
        val posterConfig = SheetConfig(
            layoutMode = LayoutMode.ONE_IN_ONE,
            impositionOrder = ImpositionOrder.POSTER_TILING,
            posterGridCols = 2,
            posterGridRows = 2
        )
        val posterReport = PrintImpactEngine.calculate(
            originalPageCount = 1,
            composedSheetSides = 4,
            config = posterConfig,
            composedSheets = emptyList(),
            isDuplexPrinting = false
        )
        assertTrue(
            "Poster Peak Eco label should show 1-Up, got: ${posterReport.scenarios.last().name}",
            posterReport.scenarios.last().name.contains("1-Up")
        )
    }

    @Test
    fun exportFormat_stripKnownExtensionHandlesMultiFormatRecents() {
        assertEquals("Quarterly_Report", ExportFormat.stripKnownExtension("Quarterly_Report.pdf"))
        assertEquals("Quarterly_Report", ExportFormat.stripKnownExtension("Quarterly_Report.PDF"))
        assertEquals("Deck_v2", ExportFormat.stripKnownExtension("Deck_v2.pptx"))
        assertEquals("Notes", ExportFormat.stripKnownExtension("Notes.docx"))
        assertEquals("Sheets_Bundle", ExportFormat.stripKnownExtension("Sheets_Bundle.zip"))
        assertEquals("Release v0.90", ExportFormat.stripKnownExtension("Release v0.90"))
    }

    @Test
    fun multiFormatExporter_docxUsesUniqueDrawingIdsFitsMixedOrientationAndSanitizesXml() {
        val tempDocx = File.createTempFile("pageweaver_test_", ".docx")
        try {
            val sheets = listOf(
                MultiFormatExporter.DocxSheetMedia(
                    index = 1,
                    jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
                    widthPt = 595f,
                    heightPt = 842f
                ),
                MultiFormatExporter.DocxSheetMedia(
                    index = 2,
                    jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
                    widthPt = 842f,
                    heightPt = 595f
                )
            )
            val dirtyTitle = "Q4 Report\u0000\u0007 & <Draft>"
            MultiFormatExporter.writeDocxPackage(sheets, dirtyTitle, tempDocx)

            val xmlByName = mutableMapOf<String, String>()
            ZipInputStream(tempDocx.inputStream()).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (entry.name.endsWith(".xml")) {
                        xmlByName[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                    }
                    zis.closeEntry()
                }
            }

            val docXml = xmlByName["word/document.xml"]
            assertNotNull("word/document.xml must be present", docXml)
            val idMatches = Regex("""<(?:wp:docPr|pic:cNvPr)\s+id="(\d+)"""").findAll(docXml!!).map { it.groupValues[1] }.toList()
            assertEquals("Two sheets should produce 4 drawing/pic IDs", 4, idMatches.size)
            assertEquals("All OOXML drawing/pic IDs must be unique", 4, idMatches.toSet().size)

            // Every inline extent width must fit inside the portrait page content width (595 - 36 = 559pt -> 7099300 EMU)
            val maxAllowedCx = ((595f - 36f) * 12700f).toLong() + 1L
            val cxMatches = Regex("""<wp:extent\s+cx="(\d+)"\s+cy="(\d+)"""").findAll(docXml).toList()
            assertEquals(2, cxMatches.size)
            cxMatches.forEach { m ->
                val cx = m.groupValues[1].toLong()
                assertTrue("DOCX drawing cx ($cx) must fit inside page content width ($maxAllowedCx)", cx <= maxAllowedCx)
            }

            val coreXml = xmlByName["docProps/core.xml"] ?: ""
            assertFalse("Illegal XML 1.0 NUL control char must be stripped", coreXml.contains('\u0000'))
            assertFalse("Illegal XML 1.0 BEL control char must be stripped", coreXml.contains('\u0007'))
            assertTrue("Escaped title must be preserved", coreXml.contains("Q4 Report &amp; &lt;Draft&gt;"))
        } finally {
            tempDocx.delete()
        }
    }

    @Test
    fun documentImportConverter_csvHandlesQuotedCommasAndEscapedQuotes() {
        val row = "\"Smith, John\", \"1,200.50\", \"He said \"\"Hi\"\"\", Plain"
        val parsed = DocumentImportConverter.splitDelimitedLine(row, ',')
        assertEquals(
            listOf("Smith, John", "1,200.50", "He said \"Hi\"", "Plain"),
            parsed
        )
    }

    @Test
    fun printSequenceParser_enforcesExpansionCapAndClampsMaxDisplay() {
        val huge = PrintSequenceParser.parseCustomSequence("1-500, 1-500, 1-500, 1-500, 1-500", totalSheets = 500)
        assertFalse("Pathological multi-thousand expansion must be rejected", huge.isValid)
        assertNotNull(huge.errorMessage)

        val summaryZero = PrintSequenceParser.formatPreviewSummary(listOf(1, 2, 3), maxDisplay = 0)
        assertEquals("1, … (+2)", summaryZero)
    }

    @Test
    fun pdfRendererHelper_computeAspectPreservingRenderSize_preservesWideAndTallRatios() {
        // Landscape A3 (1191x842 pt) at 2.0x capped at 2000x2800 must stay ~1.4145, not squash to 2000x1684
        val (w, h) = PdfRendererHelper.computeAspectPreservingRenderSize(
            pageW = 1191,
            pageH = 842,
            density = 2.0f,
            minEdge = 200,
            maxW = 2000,
            maxH = 2800
        )
        assertTrue("Width $w must not exceed maxW", w <= 2000)
        assertTrue("Height $h must not exceed maxH", h <= 2800)
        val origAspect = 1191f / 842f
        val renderedAspect = w.toFloat() / h.toFloat()
        assertEquals("Landscape A3 aspect ratio must be preserved", origAspect, renderedAspect, 0.01f)

        // Wide panorama (1000x50 pt) must preserve 20:1 ratio without violating maxW
        val (pw, ph) = PdfRendererHelper.computeAspectPreservingRenderSize(
            pageW = 1000,
            pageH = 50,
            density = 2.0f,
            minEdge = 200,
            maxW = 2000,
            maxH = 2800
        )
        assertEquals(2000, pw)
        assertEquals(100, ph)
    }

    @Test
    fun inAppUpdaterManager_compareVersionsHandlesPrefixedTags() {
        assertEquals("0.91", InAppUpdaterManager.cleanVersionString("ImposePrint-v0.91"))
        assertEquals("0.91", InAppUpdaterManager.cleanVersionString("ImposePrint-v0.91-beta2"))
        assertEquals("0.91", InAppUpdaterManager.cleanVersionString("PageWeaver-v0.91"))
        assertEquals("1.2.3", InAppUpdaterManager.cleanVersionString("android-v1.2.3-rc1"))
        assertEquals("0.90", InAppUpdaterManager.cleanVersionString("v0.90-pre-release"))
        assertEquals("0.90", InAppUpdaterManager.cleanVersionString("0.90 pre-release"))

        assertTrue(
            "Prefixed tag ImposePrint-v0.91 must be newer than 0.90 pre-release",
            InAppUpdaterManager.compareVersions("ImposePrint-v0.91", "0.90 pre-release") > 0
        )
        assertTrue(
            "Prefixed tag android-v1.0.0 must be newer than v0.90-pre-release",
            InAppUpdaterManager.compareVersions("android-v1.0.0", "v0.90-pre-release") > 0
        )
        assertEquals(
            "v0.90-pre-release and 0.90 pre-release must compare equal",
            0,
            InAppUpdaterManager.compareVersions("v0.90-pre-release", "0.90 pre-release")
        )
    }

    @Test
    fun pdfPreviewCrop_lockedAspectRatioMaintainsRatioAtDocumentEdges() {
        val imageW = 600f
        val imageH = 800f
        val targetRatio = 16f / 9f
        val start = CropRect(left = 0.10f, top = 0.30f, right = 0.70f, bottom = 0.553125f)

        // Drag TOP_LEFT far past the left and top edges with locked 16:9 ratio
        val cornerResult = applyCropDrag(
            current = start,
            dragHandle = DragHandleType.TOP_LEFT,
            dx = -0.8f,
            dy = -0.8f,
            imageW = imageW,
            imageH = imageH,
            targetRatio = targetRatio
        )
        assertTrue(cornerResult.left >= 0f && cornerResult.top >= 0f)
        assertTrue(cornerResult.right <= 1f && cornerResult.bottom <= 1f)
        val cornerActualRatio = (cornerResult.widthFrac * imageW) / (cornerResult.heightFrac * imageH)
        assertEquals("Corner drag at document border must preserve 16:9 ratio", targetRatio, cornerActualRatio, 0.01f)

        // Drag EDGE_TOP far past the top edge with locked 16:9 ratio
        val edgeResult = applyCropDrag(
            current = start,
            dragHandle = DragHandleType.EDGE_TOP,
            dx = 0f,
            dy = -0.9f,
            imageW = imageW,
            imageH = imageH,
            targetRatio = targetRatio
        )
        assertTrue(edgeResult.left >= 0f && edgeResult.top >= 0f)
        assertTrue(edgeResult.right <= 1f && edgeResult.bottom <= 1f)
        val edgeActualRatio = (edgeResult.widthFrac * imageW) / (edgeResult.heightFrac * imageH)
        assertEquals("Edge drag at document border must preserve 16:9 ratio", targetRatio, edgeActualRatio, 0.01f)
    }

    @Test
    fun pdfExporter_twoInOneRespectsSpacingPtAndDoesNotZeroGutter() {
        val pages = createMockPages(2)

        // 2x1 Side-by-Side (rows == 1) must preserve exact 24pt horizontal gutter
        val horizontalConfig = SheetConfig(
            layoutMode = LayoutMode.TWO_IN_ONE,
            paperSize = PaperSize.A4,
            drawMargins = true,
            marginPt = 20f,
            spacingPt = 24f
        )
        val hSheets = PdfExporter.composeSheets(pages, horizontalConfig)
        assertEquals(1, hSheets.size)
        val hCells = hSheets[0].cells
        assertEquals(2, hCells.size)
        val horizontalGap = hCells[1].boundsLeft - hCells[0].boundsRight
        assertEquals("2-in-1 horizontal layout must honor spacingPt", 24f, horizontalGap, 0.01f)

        // 1x2 Vertical Stack (cols == 1) must preserve exact 18pt vertical gutter
        val verticalConfig = SheetConfig(
            layoutMode = LayoutMode.TWO_IN_ONE_VERTICAL,
            paperSize = PaperSize.A4,
            drawMargins = true,
            marginPt = 16f,
            spacingPt = 18f
        )
        val vSheets = PdfExporter.composeSheets(pages, verticalConfig)
        assertEquals(1, vSheets.size)
        val vCells = vSheets[0].cells
        assertEquals(2, vCells.size)
        val verticalGap = vCells[1].boundsTop - vCells[0].boundsBottom
        assertEquals("2-in-1 vertical layout must honor spacingPt", 18f, verticalGap, 0.01f)
    }

    @Test
    fun prepressPresetProfile_applyToEnablesDrawMarginsWhenMarginPositive() {
        val base = SheetConfig(drawMargins = false, marginPt = 0f)
        for (preset in PrepressPresetProfile.BUILTIN_PRESETS) {
            val applied = preset.applyTo(base)
            assertEquals("Preset ${preset.id} must enable drawMargins when marginPt > 0", preset.marginPt > 0f, applied.drawMargins)
            assertEquals("Preset ${preset.id} effectiveMargin must equal marginPt", preset.marginPt, applied.effectiveMargin, 0.001f)
        }

        val zeroMarginPreset = PrepressPresetProfile.BUILTIN_PRESETS.first().copy(marginPt = 0f)
        val zeroApplied = zeroMarginPreset.applyTo(base.copy(drawMargins = true, marginPt = 12f))
        assertFalse("Zero-margin preset must disable drawMargins", zeroApplied.drawMargins)
        assertEquals(0f, zeroApplied.effectiveMargin, 0.001f)
    }

    @Test
    fun ocrImageEnhancer_coalescePdfSpansHandlesTwoColumnBaselineJitter() {
        // Column 1 word 1 (y ~ 0.200), Column 2 word 1 (y ~ 0.200), Column 1 word 2 with slight jitter (y ~ 0.204)
        val spans = listOf(
            RawPdfSpan(text = "Quarterly", nLeft = 0.08f, nTop = 0.190f, nRight = 0.20f, nBottom = 0.210f, fontSizePt = 12f, isBold = false, isItalic = false, isSerif = false, fontName = "Helvetica"),
            RawPdfSpan(text = "Revenue", nLeft = 0.55f, nTop = 0.190f, nRight = 0.67f, nBottom = 0.210f, fontSizePt = 12f, isBold = false, isItalic = false, isSerif = false, fontName = "Helvetica"),
            RawPdfSpan(text = "Report", nLeft = 0.212f, nTop = 0.194f, nRight = 0.30f, nBottom = 0.214f, fontSizePt = 12f, isBold = false, isItalic = false, isSerif = false, fontName = "Helvetica"),
            RawPdfSpan(text = "Summary", nLeft = 0.682f, nTop = 0.194f, nRight = 0.79f, nBottom = 0.214f, fontSizePt = 12f, isBold = false, isItalic = false, isSerif = false, fontName = "Helvetica")
        )
        val lines = OcrImageEnhancer.coalescePdfSpans(spans)
        assertEquals("Two-column spans with minor baseline jitter should coalesce into 2 lines", 2, lines.size)
        assertEquals(listOf("Quarterly Report", "Revenue Summary"), lines.map { it.text })
    }

    @Test
    fun userPreferences_sanitizeFiniteFloatRejectsNaNAndOutOfRangeValues() {
        assertEquals(1.0f, UserPreferencesManager.sanitizeFiniteFloat(Double.NaN, 1.0f, 0.5f, 2.5f), 0.0001f)
        assertEquals(1.0f, UserPreferencesManager.sanitizeFiniteFloat(Double.POSITIVE_INFINITY, 1.0f, 0.5f, 2.5f), 0.0001f)
        assertEquals(1.0f, UserPreferencesManager.sanitizeFiniteFloat(Double.NEGATIVE_INFINITY, 1.0f, 0.5f, 2.5f), 0.0001f)
        assertEquals(0f, UserPreferencesManager.sanitizeFiniteFloat(-25.0, 4.0f, 0f, 144f), 0.0001f)
        assertEquals(144f, UserPreferencesManager.sanitizeFiniteFloat(999.0, 4.0f, 0f, 144f), 0.0001f)
        assertEquals(18.5f, UserPreferencesManager.sanitizeFiniteFloat(18.5, 4.0f, 0f, 144f), 0.0001f)
    }

    @Test
    fun pageWeaverViewModel_remapTextEditsForCropSplitsLeftAndRightHalvesAccurately() {
        val leftCrop = CropRect(0f, 0f, 0.5f, 1f)
        val rightCrop = CropRect(0.5f, 0f, 1f, 1f)
        val leftEdit = PdfEditableTextBlock(
            id = "e-left",
            text = "Left Chapter",
            normalizedLeft = 0.10f,
            normalizedTop = 0.20f,
            normalizedRight = 0.35f,
            normalizedBottom = 0.30f
        )
        val rightEdit = PdfEditableTextBlock(
            id = "e-right",
            text = "Right Chapter",
            normalizedLeft = 0.60f,
            normalizedTop = 0.40f,
            normalizedRight = 0.85f,
            normalizedBottom = 0.50f
        )

        val remappedLeft = PageWeaverViewModel.remapTextEditsForCrop(listOf(leftEdit, rightEdit), leftCrop)
        assertEquals("Left half must keep only left-side edits", 1, remappedLeft.size)
        assertEquals("Left Chapter", remappedLeft[0].text)
        assertEquals(0.20f, remappedLeft[0].normalizedLeft, 0.001f)
        assertEquals(0.70f, remappedLeft[0].normalizedRight, 0.001f)
        assertTrue("Remapped edit must receive a distinct ID", remappedLeft[0].id != leftEdit.id)

        val remappedRight = PageWeaverViewModel.remapTextEditsForCrop(listOf(leftEdit, rightEdit), rightCrop)
        assertEquals("Right half must keep only right-side edits", 1, remappedRight.size)
        assertEquals("Right Chapter", remappedRight[0].text)
        assertEquals(0.20f, remappedRight[0].normalizedLeft, 0.001f)
        assertEquals(0.70f, remappedRight[0].normalizedRight, 0.001f)
    }

    @Test
    fun pdfPrintHelper_computePassRenderSizePreservesAspectRatioAndHandlesBadInputs() {
        // Wide architectural sheet (3000x1000 pt) at 2x capped at 3600x4800 must stay 3:1 (3600x1200)
        val (w, h) = PdfPrintHelper.computePassRenderSize(3000, 1000, scale = 2.0f, maxWidth = 3600, maxHeight = 4800)
        assertEquals(3600, w)
        assertEquals(1200, h)

        // Tall banner (800x4000 pt) at 2x capped at 3600x4800 must stay 1:5 (960x4800)
        val (tw, th) = PdfPrintHelper.computePassRenderSize(800, 4000, scale = 2.0f, maxWidth = 3600, maxHeight = 4800)
        assertEquals(960, tw)
        assertEquals(4800, th)

        // Non-positive or NaN inputs must clamp safely without crashing
        val (sw, sh) = PdfPrintHelper.computePassRenderSize(0, -10, scale = Float.NaN)
        assertTrue(sw >= 1 && sh >= 1)
    }

    @Test
    fun documentImageProcessor_computeAdaptiveBinaryMaskGuardsInvalidDimensions() {
        assertEquals(0, DocumentImageProcessor.computeAdaptiveBinaryMask(IntArray(0), 0, 10).size)
        assertEquals(0, DocumentImageProcessor.computeAdaptiveBinaryMask(IntArray(16), -4, 4).size)
        assertEquals(0, DocumentImageProcessor.computeAdaptiveBinaryMask(IntArray(16), 4, -4).size)
        assertEquals(0f, DocumentImageProcessor.estimateSkewFromLuminance(IntArray(10), 20, 20), 0.0001f)
    }

    @Test
    fun pdfEditableTextBlock_rotatedTracksOrientationAndRoundTripsExactCoordinates() {
        val original = PdfEditableTextBlock(
            id = "rot-1",
            text = "Invoice #4021",
            normalizedLeft = 0.12f,
            normalizedTop = 0.25f,
            normalizedRight = 0.48f,
            normalizedBottom = 0.31f,
            rotationDegrees = 0
        )

        val r90 = original.rotated(90)
        assertEquals(90, r90.rotationDegrees)
        assertEquals(1f - original.normalizedBottom, r90.normalizedLeft, 0.0001f)
        assertEquals(original.normalizedLeft, r90.normalizedTop, 0.0001f)
        assertEquals(1f - original.normalizedTop, r90.normalizedRight, 0.0001f)
        assertEquals(original.normalizedRight, r90.normalizedBottom, 0.0001f)

        val r180 = r90.rotated(90)
        assertEquals(180, r180.rotationDegrees)

        val r270 = r180.rotated(90)
        assertEquals(270, r270.rotationDegrees)

        val r360 = r270.rotated(90)
        assertEquals(0, r360.rotationDegrees)
        assertEquals(original.normalizedLeft, r360.normalizedLeft, 0.0001f)
        assertEquals(original.normalizedTop, r360.normalizedTop, 0.0001f)
        assertEquals(original.normalizedRight, r360.normalizedRight, 0.0001f)
        assertEquals(original.normalizedBottom, r360.normalizedBottom, 0.0001f)
    }

    @Test
    fun pageWeaverViewModel_remapTextEditsForCropChangeRoundTripsAndPreservesIdentity() {
        val insideEdit = PdfEditableTextBlock(
            id = "keep-1",
            text = "Pinned Note",
            normalizedLeft = 0.30f,
            normalizedTop = 0.40f,
            normalizedRight = 0.60f,
            normalizedBottom = 0.50f,
            rotationDegrees = 90
        )
        val outsideEdit = PdfEditableTextBlock(
            id = "drop-1",
            text = "Header Outside Crop",
            normalizedLeft = 0.02f,
            normalizedTop = 0.02f,
            normalizedRight = 0.15f,
            normalizedBottom = 0.08f
        )

        val cropA = CropRect(left = 0.20f, top = 0.20f, right = 0.80f, bottom = 0.80f)
        val afterCrop = PageWeaverViewModel.remapTextEditsForCropChange(
            edits = listOf(insideEdit, outsideEdit),
            oldCrop = null,
            newCrop = cropA
        )
        assertEquals("Edit outside crop must be dropped", 1, afterCrop.size)
        val cropped = afterCrop.single()
        assertEquals("ID must be preserved across crop updates", insideEdit.id, cropped.id)
        assertEquals("Rotation must be preserved across crop updates", 90, cropped.rotationDegrees)
        assertEquals((0.30f - 0.20f) / 0.60f, cropped.normalizedLeft, 0.0005f)
        assertEquals((0.40f - 0.20f) / 0.60f, cropped.normalizedTop, 0.0005f)
        assertEquals((0.60f - 0.20f) / 0.60f, cropped.normalizedRight, 0.0005f)
        assertEquals((0.50f - 0.20f) / 0.60f, cropped.normalizedBottom, 0.0005f)

        // Resetting crop back to full page must restore exact original page coordinates
        val afterReset = PageWeaverViewModel.remapTextEditsForCropChange(
            edits = afterCrop,
            oldCrop = cropA,
            newCrop = null
        )
        assertEquals(1, afterReset.size)
        val restored = afterReset.single()
        assertEquals(insideEdit.normalizedLeft, restored.normalizedLeft, 0.0005f)
        assertEquals(insideEdit.normalizedTop, restored.normalizedTop, 0.0005f)
        assertEquals(insideEdit.normalizedRight, restored.normalizedRight, 0.0005f)
        assertEquals(insideEdit.normalizedBottom, restored.normalizedBottom, 0.0005f)
        assertEquals(insideEdit.rotationDegrees, restored.rotationDegrees)
    }

    @Test
    fun multiFormatExporter_pptxWritesValidNonCorruptOoxmlPackage() {
        val tempPptx = File.createTempFile("pageweaver_test_", ".pptx")
        try {
            val sheets = listOf(
                MultiFormatExporter.DocxSheetMedia(
                    index = 1,
                    jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
                    widthPt = 960f,
                    heightPt = 540f
                ),
                MultiFormatExporter.DocxSheetMedia(
                    index = 2,
                    jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
                    widthPt = 960f,
                    heightPt = 540f
                )
            )
            MultiFormatExporter.writePptxPackage(sheets, tempPptx, title = "Q4 Deck & <Review>")

            val entries = mutableMapOf<String, ByteArray>()
            ZipInputStream(tempPptx.inputStream()).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    entries[entry.name] = zis.readBytes()
                    zis.closeEntry()
                }
            }

            val requiredParts = listOf(
                "[Content_Types].xml",
                "_rels/.rels",
                "docProps/core.xml",
                "docProps/app.xml",
                "ppt/presentation.xml",
                "ppt/_rels/presentation.xml.rels",
                "ppt/presProps.xml",
                "ppt/viewProps.xml",
                "ppt/tableStyles.xml",
                "ppt/theme/theme1.xml",
                "ppt/slideMasters/slideMaster1.xml",
                "ppt/slideMasters/_rels/slideMaster1.xml.rels",
                "ppt/slideLayouts/slideLayout1.xml",
                "ppt/slideLayouts/_rels/slideLayout1.xml.rels",
                "ppt/slides/slide1.xml",
                "ppt/slides/_rels/slide1.xml.rels",
                "ppt/slides/slide2.xml",
                "ppt/slides/_rels/slide2.xml.rels",
                "ppt/media/slide_1.jpg",
                "ppt/media/slide_2.jpg"
            )
            for (part in requiredParts) {
                assertTrue("PPTX package missing required OOXML part: $part", entries.containsKey(part))
                assertTrue("PPTX part $part must be non-empty", (entries[part]?.size ?: 0) > 0)
            }

            val presXml = entries["ppt/presentation.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("presentation.xml must reference numeric slide master rId1", presXml.contains("""r:id="rId1""""))
            assertTrue("presentation.xml must reference numeric slide 1 rId5", presXml.contains("""r:id="rId5""""))
            assertTrue("presentation.xml must reference numeric slide 2 rId6", presXml.contains("""r:id="rId6""""))

            val masterXml = entries["ppt/slideMasters/slideMaster1.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("slideMaster1.xml must declare p:clrMap", masterXml.contains("<p:clrMap "))
            assertTrue("slideMaster1.xml must declare p:txStyles", masterXml.contains("<p:txStyles>"))

            val masterRels = entries["ppt/slideMasters/_rels/slideMaster1.xml.rels"]!!.toString(Charsets.UTF_8)
            assertTrue("slideMaster1 rels must link theme1.xml", masterRels.contains("../theme/theme1.xml"))

            val layoutXml = entries["ppt/slideLayouts/slideLayout1.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("slideLayout1.xml must include p:clrMapOvr", layoutXml.contains("<p:clrMapOvr>"))

            val slide1Xml = entries["ppt/slides/slide1.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("slide1.xml must include p:clrMapOvr", slide1Xml.contains("<p:clrMapOvr>"))
            assertTrue("slide1.xml must include picLocks", slide1Xml.contains("""noChangeAspect="1""""))

            val coreXml = entries["docProps/core.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("core.xml must escape title XML", coreXml.contains("Q4 Deck &amp; &lt;Review&gt;"))
        } finally {
            tempPptx.delete()
        }
    }

    @Test
    fun multiFormatExporter_mergeOcrBlocksWithUserEditsReplacesAndInsertsInReadingOrder() {
        val ocrHeader = PdfEditableTextBlock(
            id = "ocr-1",
            text = "Draft Contract",
            normalizedLeft = 0.10f,
            normalizedTop = 0.08f,
            normalizedRight = 0.50f,
            normalizedBottom = 0.13f
        )
        val ocrBody = PdfEditableTextBlock(
            id = "ocr-2",
            text = "Original body paragraph",
            normalizedLeft = 0.10f,
            normalizedTop = 0.25f,
            normalizedRight = 0.85f,
            normalizedBottom = 0.30f
        )
        val editedHeader = PdfEditableTextBlock(
            id = "user-replace-1",
            text = "Final Signed Contract",
            normalizedLeft = 0.10f,
            normalizedTop = 0.08f,
            normalizedRight = 0.52f,
            normalizedBottom = 0.13f
        )
        val addedFooterNote = PdfEditableTextBlock(
            id = "user-add-1",
            text = "Approved on 2026-11-27",
            normalizedLeft = 0.10f,
            normalizedTop = 0.80f,
            normalizedRight = 0.60f,
            normalizedBottom = 0.85f
        )

        val analysis = MultiFormatExporter.mergeOcrBlocksWithUserEdits(
            ocrBlocks = listOf(ocrHeader, ocrBody),
            userEdits = listOf(editedHeader, addedFooterNote)
        )

        assertEquals(3, analysis.mergedBlocks.size)
        assertEquals(
            listOf("Final Signed Contract", "Original body paragraph", "Approved on 2026-11-27"),
            analysis.mergedBlocks.map { it.text }
        )
        assertEquals(listOf("Draft Contract" to "Final Signed Contract"), analysis.replacedEdits)
        assertEquals(listOf("Approved on 2026-11-27"), analysis.addedEdits)
        assertTrue(analysis.formattedFullText.contains("Final Signed Contract"))
        assertTrue(analysis.formattedFullText.contains("Original body paragraph"))
        assertTrue(analysis.formattedFullText.contains("Approved on 2026-11-27"))
        assertFalse("Replaced original OCR text must not remain in merged full text", analysis.formattedFullText.contains("Draft Contract"))
    }

    @Test
    fun exportOptions_qualityControlEnabledAcrossImageAndOfficeFormatsAndScalesDpi() {
        assertTrue(ExportFormat.JPG.supportsQualityControl)
        assertTrue(ExportFormat.PNG.supportsQualityControl)
        assertTrue(ExportFormat.WEBP.supportsQualityControl)
        assertTrue(ExportFormat.DOCX.supportsQualityControl)
        assertTrue(ExportFormat.PPTX.supportsQualityControl)
        assertFalse(ExportFormat.TXT.supportsQualityControl)

        val low = ExportOptions.forQuality(ExportFormat.JPG, quality = 30)
        val med = ExportOptions.forQuality(ExportFormat.WEBP, quality = 75)
        val high = ExportOptions.forQuality(ExportFormat.PPTX, quality = 100)

        assertEquals(30, low.imageQuality)
        assertEquals(75, med.imageQuality)
        assertEquals(100, high.imageQuality)
        assertTrue("DPI scale must increase from 30% to 75%", med.imageDpiScale > low.imageDpiScale)
        assertTrue("DPI scale must increase from 75% to 100%", high.imageDpiScale > med.imageDpiScale)
        assertEquals(1.5f, low.imageDpiScale, 0.001f)
        assertEquals(4.2f, high.imageDpiScale, 0.001f)
        assertTrue("100% quality target DPI should reach print quality (~300 DPI)", ExportOptions.computeTargetDpi(100) >= 300)
    }

    @Test
    fun pdfRendererHelper_computePdfRegionMatrixValuesMapsRotatedAndCroppedCornersExactly() {
        fun transformPoint(m: FloatArray, x: Float, y: Float): Pair<Float, Float> {
            return (m[0] * x + m[1] * y + m[2]) to (m[3] * x + m[4] * y + m[5])
        }

        val pageW = 600f
        val pageH = 800f
        val targetW = 1200
        val targetH = 1600

        // 0 deg with crop [0.25..0.75] x [0.25..0.75]
        val crop = CropRect(0.25f, 0.25f, 0.75f, 0.75f)
        val m0 = PdfRendererHelper.computePdfRegionMatrixValues(pageW, pageH, targetW, targetH, 0, crop)
        val (tl0x, tl0y) = transformPoint(m0, 150f, 200f)
        val (br0x, br0y) = transformPoint(m0, 450f, 600f)
        assertEquals(0f, tl0x, 0.01f)
        assertEquals(0f, tl0y, 0.01f)
        assertEquals(targetW.toFloat(), br0x, 0.01f)
        assertEquals(targetH.toFloat(), br0y, 0.01f)

        // 90 deg CW full page: original bottom-left (0, pageH) -> (0, 0); original top-right (pageW, 0) -> (targetW, targetH)
        val m90 = PdfRendererHelper.computePdfRegionMatrixValues(pageW, pageH, 1600, 1200, 90, null)
        val (tl90x, tl90y) = transformPoint(m90, 0f, pageH)
        val (br90x, br90y) = transformPoint(m90, pageW, 0f)
        assertEquals(0f, tl90x, 0.01f)
        assertEquals(0f, tl90y, 0.01f)
        assertEquals(1600f, br90x, 0.01f)
        assertEquals(1200f, br90y, 0.01f)

        // 90 deg CW with crop [0.25..0.75] x [0.5..1.0] (orientedW=800, orientedH=600)
        // Oriented (200, 300) -> original PDF (x=300, y=600); oriented (600, 600) -> original PDF (x=600, y=200)
        val m90Crop = PdfRendererHelper.computePdfRegionMatrixValues(
            pageW, pageH, 800, 600, 90, CropRect(0.25f, 0.50f, 0.75f, 1.0f)
        )
        val (c90tlx, c90tly) = transformPoint(m90Crop, 300f, 600f)
        val (c90brx, c90bry) = transformPoint(m90Crop, 600f, 200f)
        assertEquals(0f, c90tlx, 0.01f)
        assertEquals(0f, c90tly, 0.01f)
        assertEquals(800f, c90brx, 0.01f)
        assertEquals(600f, c90bry, 0.01f)

        // 180 deg full page: (pageW, pageH) -> (0, 0); (0, 0) -> (targetW, targetH)
        val m180 = PdfRendererHelper.computePdfRegionMatrixValues(pageW, pageH, targetW, targetH, 180, null)
        val (tl180x, tl180y) = transformPoint(m180, pageW, pageH)
        val (br180x, br180y) = transformPoint(m180, 0f, 0f)
        assertEquals(0f, tl180x, 0.01f)
        assertEquals(0f, tl180y, 0.01f)
        assertEquals(targetW.toFloat(), br180x, 0.01f)
        assertEquals(targetH.toFloat(), br180y, 0.01f)

        // 270 deg CW full page: (pageW, 0) -> (0, 0); (0, pageH) -> (1600, 1200)
        val m270 = PdfRendererHelper.computePdfRegionMatrixValues(pageW, pageH, 1600, 1200, 270, null)
        val (tl270x, tl270y) = transformPoint(m270, pageW, 0f)
        val (br270x, br270y) = transformPoint(m270, 0f, pageH)
        assertEquals(0f, tl270x, 0.01f)
        assertEquals(0f, tl270y, 0.01f)
        assertEquals(1600f, br270x, 0.01f)
        assertEquals(1200f, br270y, 0.01f)

        // Sub-crop composition for poster tile inside cropped page
        val combined = PdfRendererHelper.composeSubCrop(
            baseCrop = CropRect(0.20f, 0.10f, 0.80f, 0.90f),
            subCrop = CropRect(0.50f, 0.00f, 1.00f, 0.50f)
        )
        assertEquals(0.50f, combined.left, 0.001f)
        assertEquals(0.10f, combined.top, 0.001f)
        assertEquals(0.80f, combined.right, 0.001f)
        assertEquals(0.50f, combined.bottom, 0.001f)
    }

    @Test
    fun multiFormatExporter_highQualityPptxAndDocxEmbedLosslessPngSlides() {
        assertTrue(MultiFormatExporter.shouldUseLosslessPngForOffice(90))
        assertTrue(MultiFormatExporter.shouldUseLosslessPngForOffice(92))
        assertTrue(MultiFormatExporter.shouldUseLosslessPngForOffice(100))
        assertFalse(MultiFormatExporter.shouldUseLosslessPngForOffice(85))

        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val sheet = MultiFormatExporter.DocxSheetMedia(
            index = 1,
            jpegBytes = pngHeader,
            widthPt = 960f,
            heightPt = 540f,
            isPng = true
        )

        val tempPptx = File.createTempFile("pageweaver_png_test_", ".pptx")
        val tempDocx = File.createTempFile("pageweaver_png_test_", ".docx")
        try {
            MultiFormatExporter.writePptxPackage(listOf(sheet), tempPptx, title = "Sharp Deck")
            val pptxEntries = mutableMapOf<String, ByteArray>()
            ZipInputStream(tempPptx.inputStream()).use { zis ->
                while (true) {
                    val e = zis.nextEntry ?: break
                    pptxEntries[e.name] = zis.readBytes()
                    zis.closeEntry()
                }
            }
            assertTrue("PPTX must embed slide_1.png", pptxEntries.containsKey("ppt/media/slide_1.png"))
            val slideRels = pptxEntries["ppt/slides/_rels/slide1.xml.rels"]!!.toString(Charsets.UTF_8)
            assertTrue("PPTX slide rels must target slide_1.png", slideRels.contains("../media/slide_1.png"))

            MultiFormatExporter.writeDocxPackage(listOf(sheet), "Sharp Doc", tempDocx)
            val docxEntries = mutableMapOf<String, ByteArray>()
            ZipInputStream(tempDocx.inputStream()).use { zis ->
                while (true) {
                    val e = zis.nextEntry ?: break
                    docxEntries[e.name] = zis.readBytes()
                    zis.closeEntry()
                }
            }
            assertTrue("DOCX must embed sheet_1.png", docxEntries.containsKey("word/media/sheet_1.png"))
            val docRels = docxEntries["word/_rels/document.xml.rels"]!!.toString(Charsets.UTF_8)
            assertTrue("DOCX rels must target sheet_1.png", docRels.contains("media/sheet_1.png"))
            val docTypes = docxEntries["[Content_Types].xml"]!!.toString(Charsets.UTF_8)
            assertTrue("DOCX content types must register image/png", docTypes.contains("""Extension="png""""))
        } finally {
            tempPptx.delete()
            tempDocx.delete()
        }
    }

    @Test
    fun exportOptions_highResolutionPdfModeDefaultsOnAndScalesNativeMetrics() {
        val defaultOpts = ExportOptions()
        assertTrue("High-Resolution PDF Mode must default to enabled", defaultOpts.highResolutionPdf)

        val highResOpts = ExportOptions.forQuality(ExportFormat.PDF, quality = 92, highResolutionPdf = true)
        val compactOpts = ExportOptions.forQuality(ExportFormat.PDF, quality = 92, highResolutionPdf = false)
        assertTrue(highResOpts.highResolutionPdf)
        assertFalse(compactOpts.highResolutionPdf)

        assertEquals(360f, ExportOptions.computePdfRasterDpi(true), 0.01f)
        assertEquals(220f, ExportOptions.computePdfRasterDpi(false), 0.01f)
        assertEquals(4800, ExportOptions.computePdfMaxLongEdgePx(true))
        assertEquals(2400, ExportOptions.computePdfMaxLongEdgePx(false))
        assertEquals(5.0f, ExportOptions.computePdfNativeBitmapScale(true), 0.001f)
        assertTrue(
            "High-Res native bitmap scale must exceed Compact scale",
            ExportOptions.computePdfNativeBitmapScale(true) > ExportOptions.computePdfNativeBitmapScale(false)
        )
    }

    @Test
    fun vectorPdfWriter_highResolutionModePreservesNativeBitmapsAndComputesExactCellPixels() {
        // Full A4 sheet (595 x 842 pt) at 360 DPI (5.0x) -> 2975 x 4210 px in High-Res Mode
        val (hrW, hrH) = VectorPdfWriter.computeNativePdfTargetDimensions(
            drawWidthPt = 595f,
            drawHeightPt = 842f,
            highResolutionMode = true
        )
        assertEquals(2975, hrW)
        assertEquals(4210, hrH)

        // Same A4 sheet in Compact Mode (220 DPI, capped at 2400px long edge) preserves exact A4 aspect ratio
        val (cmpW, cmpH) = VectorPdfWriter.computeNativePdfTargetDimensions(
            drawWidthPt = 595f,
            drawHeightPt = 842f,
            highResolutionMode = false
        )
        assertEquals(2400, cmpH)
        assertEquals(595f / 842f, cmpW.toFloat() / cmpH.toFloat(), 0.005f)
        assertTrue("High-Res target width must exceed Compact target width", hrW > cmpW)
        assertTrue("High-Res target height must exceed Compact target height", hrH > cmpH)

        // Native 3000 x 4000 camera scan placed in a smaller N-Up cell (1200px target):
        // High-Res Mode preserves all 3000 x 4000 native pixels without downscaling!
        val (preservedW, preservedH) = VectorPdfWriter.computeNativeRasterPreservationSize(
            srcWidth = 3000,
            srcHeight = 4000,
            targetCellLongEdgePx = 1200,
            highResolutionMode = true
        )
        assertEquals(3000, preservedW)
        assertEquals(4000, preservedH)

        // Compact Mode scales the same 3000 x 4000 scan down to 900 x 1200 for compact PDFs
        val (compactW, compactH) = VectorPdfWriter.computeNativeRasterPreservationSize(
            srcWidth = 3000,
            srcHeight = 4000,
            targetCellLongEdgePx = 1200,
            highResolutionMode = false
        )
        assertEquals(900, compactW)
        assertEquals(1200, compactH)

        // Oversized 6000 x 4000 image in High-Res Mode clamps proportionally to 4800 x 3200
        val (clampedW, clampedH) = VectorPdfWriter.computeNativeRasterPreservationSize(
            srcWidth = 6000,
            srcHeight = 4000,
            targetCellLongEdgePx = 1200,
            highResolutionMode = true
        )
        assertEquals(4800, clampedW)
        assertEquals(3200, clampedH)
    }

    @Test
    fun prepressRenderCommons_sanitizesFilenamesAndBuildsDeterministicQrMatrix() {
        assertEquals("Q4_Report_2026", PrepressRenderCommons.sanitizeFileName("  Q4/Report:2026  "))
        assertEquals("Document", PrepressRenderCommons.sanitizeFileName("   "))
        assertEquals("Fallback", PrepressRenderCommons.sanitizeFileName("", fallback = "Fallback"))
        assertEquals("page_42-a.pdf", PrepressRenderCommons.sanitizePathSegment("page 42-a.pdf"))
        assertEquals("item", PrepressRenderCommons.sanitizePathSegment("   "))

        assertNull("Blank QR payload must return null", PrepressRenderCommons.buildQrMatrix("   "))
        val m1 = PrepressRenderCommons.buildQrMatrix("https://pageweaver.example/doc-42")
        val m2 = PrepressRenderCommons.buildQrMatrix("https://pageweaver.example/doc-42")
        assertNotNull(m1)
        assertNotNull(m2)
        val matrix1 = m1!!
        val matrix2 = m2!!
        assertEquals(21, matrix1.size)
        assertTrue(matrix1.all { it.size == 21 })
        // Top-left, top-right, bottom-left finder corners + center dot must be solid
        assertTrue(matrix1[0][0] && matrix1[3][3])
        assertTrue(matrix1[0][14] && matrix1[3][17])
        assertTrue(matrix1[14][0] && matrix1[17][3])
        // Timing patterns along row 6 and col 6 must alternate cleanly
        assertTrue(matrix1[6][8] && !matrix1[6][9] && matrix1[6][10])
        assertTrue(matrix1[8][6] && !matrix1[9][6] && matrix1[10][6])
        // Deterministic output across repeated invocations
        for (r in 0 until 21) {
            for (c in 0 until 21) {
                assertEquals("QR cell ($r,$c) must be deterministic", matrix1[r][c], matrix2[r][c])
            }
        }
    }

    @Test
    fun sheetExportFilter_resolvesPageIndicesCyclesAndProvidesConsistentSuffixes() {
        assertEquals(listOf(0, 1, 2, 3, 4), SheetExportFilter.ALL.resolvePageIndices(5))
        assertEquals(listOf(0, 2, 4), SheetExportFilter.FRONT_ONLY.resolvePageIndices(5))
        assertEquals(listOf(1, 3), SheetExportFilter.BACK_ONLY.resolvePageIndices(5))
        assertEquals(listOf(3, 1), SheetExportFilter.REVERSE_BACK_ONLY.resolvePageIndices(5))
        assertTrue(SheetExportFilter.ALL.resolvePageIndices(0).isEmpty())
        assertTrue(SheetExportFilter.BACK_ONLY.resolvePageIndices(1).isEmpty())

        assertEquals(SheetExportFilter.FRONT_ONLY, SheetExportFilter.ALL.nextFilter())
        assertEquals(SheetExportFilter.BACK_ONLY, SheetExportFilter.FRONT_ONLY.nextFilter())
        assertEquals(SheetExportFilter.REVERSE_BACK_ONLY, SheetExportFilter.BACK_ONLY.nextFilter())
        assertEquals(SheetExportFilter.ALL, SheetExportFilter.REVERSE_BACK_ONLY.nextFilter())

        assertEquals("", SheetExportFilter.ALL.fileSuffix)
        assertEquals("_Odd_Pass1", SheetExportFilter.FRONT_ONLY.fileSuffix)
        assertEquals("_Even_Pass2", SheetExportFilter.BACK_ONLY.fileSuffix)
        assertEquals("_Alt_ReverseEven", SheetExportFilter.REVERSE_BACK_ONLY.fileSuffix)

        assertEquals("", SheetExportFilter.ALL.jobTitleSuffix)
        assertEquals(" (Pass 1 - Odd)", SheetExportFilter.FRONT_ONLY.jobTitleSuffix)
        assertEquals(" (Pass 2 - Even)", SheetExportFilter.BACK_ONLY.jobTitleSuffix)
        assertEquals(" (Pass 2 - Alternate)", SheetExportFilter.REVERSE_BACK_ONLY.jobTitleSuffix)
    }

    @Test
    fun workspaceBitmapBufferResolver_selectsHighResBuffersOverPreviewTextures() {
        // Image page with live in-memory high-res buffer must prefer WORKSPACE_HIGH_RES_BUFFER over preview
        assertEquals(
            WorkspaceBitmapBufferResolver.BufferSourceKind.WORKSPACE_HIGH_RES_BUFFER,
            WorkspaceBitmapBufferResolver.selectBestBufferStrategy(
                hasWorkspaceHighResBuffer = true,
                highResLongEdgePx = 4032,
                previewLongEdgePx = 1600,
                hasSourceImageFile = true,
                hasBackingPdf = false,
                preferVectorPdfRaster = true
            )
        )

        // When in-memory high-res buffer is trimmed for memory, fall back to FULL_RES_SOURCE_IMAGE on disk
        assertEquals(
            WorkspaceBitmapBufferResolver.BufferSourceKind.FULL_RES_SOURCE_IMAGE,
            WorkspaceBitmapBufferResolver.selectBestBufferStrategy(
                hasWorkspaceHighResBuffer = false,
                highResLongEdgePx = 0,
                previewLongEdgePx = 1600,
                hasSourceImageFile = true,
                hasBackingPdf = false,
                preferVectorPdfRaster = true
            )
        )

        // PDF-backed pages with preferVectorPdfRaster=true prioritize exact native vector PDF rasterization
        assertEquals(
            WorkspaceBitmapBufferResolver.BufferSourceKind.EXACT_PDF_VECTOR_RASTER,
            WorkspaceBitmapBufferResolver.selectBestBufferStrategy(
                hasWorkspaceHighResBuffer = true,
                highResLongEdgePx = 2400,
                previewLongEdgePx = 1200,
                hasSourceImageFile = false,
                hasBackingPdf = true,
                preferVectorPdfRaster = true
            )
        )

        // PDF-backed page when vector raster is not preferred still uses live workspace high-res buffer first
        assertEquals(
            WorkspaceBitmapBufferResolver.BufferSourceKind.WORKSPACE_HIGH_RES_BUFFER,
            WorkspaceBitmapBufferResolver.selectBestBufferStrategy(
                hasWorkspaceHighResBuffer = true,
                highResLongEdgePx = 3000,
                previewLongEdgePx = 1500,
                hasSourceImageFile = false,
                hasBackingPdf = true,
                preferVectorPdfRaster = false
            )
        )

        // Fallback order when only native workspace bitmap exists vs empty preview
        assertEquals(
            WorkspaceBitmapBufferResolver.BufferSourceKind.WORKSPACE_NATIVE_BITMAP,
            WorkspaceBitmapBufferResolver.selectBestBufferStrategy(
                hasWorkspaceHighResBuffer = false,
                highResLongEdgePx = 0,
                previewLongEdgePx = 1200,
                hasSourceImageFile = false,
                hasBackingPdf = false,
                preferVectorPdfRaster = true
            )
        )
        assertEquals(
            WorkspaceBitmapBufferResolver.BufferSourceKind.PREVIEW_FALLBACK,
            WorkspaceBitmapBufferResolver.selectBestBufferStrategy(
                hasWorkspaceHighResBuffer = false,
                highResLongEdgePx = 0,
                previewLongEdgePx = 0,
                hasSourceImageFile = false,
                hasBackingPdf = false,
                preferVectorPdfRaster = true
            )
        )
    }

    @Test
    fun workspaceBitmapBufferResolver_computesExactHighResCropAndPreviewBounds() {
        // 4000 x 3000 high-res buffer cropped to center 50% -> exact [1000, 750, 2000, 1500]
        val centerRect = WorkspaceBitmapBufferResolver.computeHighResCropPixelRect(
            srcWidth = 4000,
            srcHeight = 3000,
            cropRect = CropRect(left = 0.25f, top = 0.25f, right = 0.75f, bottom = 0.75f)
        )
        assertEquals(1000, centerRect[0])
        assertEquals(750, centerRect[1])
        assertEquals(2000, centerRect[2])
        assertEquals(1500, centerRect[3])

        // Full or null crop preserves entire native pixel buffer
        val fullRect = WorkspaceBitmapBufferResolver.computeHighResCropPixelRect(
            srcWidth = 4000,
            srcHeight = 3000,
            cropRect = null
        )
        assertEquals(0, fullRect[0])
        assertEquals(0, fullRect[1])
        assertEquals(4000, fullRect[2])
        assertEquals(3000, fullRect[3])

        // Preview texture scaling caps long edge at 1600px while preserving aspect ratio
        val (previewW, previewH) = WorkspaceBitmapBufferResolver.computePreviewTextureDimensions(
            srcWidth = 4000,
            srcHeight = 3000
        )
        assertEquals(1600, previewW)
        assertEquals(1200, previewH)

        // Smaller images are never upscaled for preview textures
        val (smallW, smallH) = WorkspaceBitmapBufferResolver.computePreviewTextureDimensions(
            srcWidth = 1000,
            srcHeight = 750
        )
        assertEquals(1000, smallW)
        assertEquals(750, smallH)
    }

    @Test
    fun workspaceBitmapBufferResolver_bypassesPreviewDownscaleInHighResModeOnly() {
        // High-res mode bypasses preview progressive downscaling for native buffers <= 4800px
        assertTrue(
            WorkspaceBitmapBufferResolver.shouldBypassPreviewDownscale(
                srcWidth = 3600,
                srcHeight = 2700,
                targetWidth = 1200,
                targetHeight = 900,
                highResolutionMode = true
            )
        )
        // Compact mode allows progressive downscaling
        assertFalse(
            WorkspaceBitmapBufferResolver.shouldBypassPreviewDownscale(
                srcWidth = 3600,
                srcHeight = 2700,
                targetWidth = 1200,
                targetHeight = 900,
                highResolutionMode = false
            )
        )
        // Oversized buffers exceeding the 4800px cap still allow safe bounding
        assertFalse(
            WorkspaceBitmapBufferResolver.shouldBypassPreviewDownscale(
                srcWidth = 6000,
                srcHeight = 4000,
                targetWidth = 1200,
                targetHeight = 800,
                highResolutionMode = true
            )
        )
    }

    @Test
    fun workspaceRuleTab_includesImpositionDefaultsTabInLivePreviewStudio() {
        assertTrue(WorkspaceRuleTab.entries.contains(WorkspaceRuleTab.IMPOSITION_DEFAULTS))
        assertEquals("Imposition Defaults", WorkspaceRuleTab.IMPOSITION_DEFAULTS.title)
        assertEquals("Defaults", WorkspaceRuleTab.IMPOSITION_DEFAULTS.shortLabel)
    }

    @Test
    fun workspaceRuleOperations_resetImpositionDefaultsPreservesNonImpositionPrefs() {
        val customized = UserPreferences.DEFAULT.copy(
            defaultLayoutMode = LayoutMode.EIGHT_IN_ONE,
            defaultImpositionOrder = ImpositionOrder.BOOKLET,
            defaultPaperSize = PaperSize.A3,
            defaultOrientation = SheetOrientation.LANDSCAPE,
            defaultMarginPt = 36f,
            defaultSpacingPt = 24f,
            defaultShowCutLines = true,
            defaultShowBleedGuide = true,
            defaultBleedPt = 18f,
            defaultWatermarkText = "DRAFT",
            // Non-imposition preferences that MUST survive an imposition defaults reset:
            liquidGlowPreset = "rose_quartz",
            uiFontScale = 1.15f,
            defaultPdfAuthor = "Studio Team"
        )

        val reset = WorkspaceRuleOperations.resetImpositionDefaults(customized)
        assertEquals(UserPreferences.DEFAULT.defaultLayoutMode, reset.defaultLayoutMode)
        assertEquals(UserPreferences.DEFAULT.defaultImpositionOrder, reset.defaultImpositionOrder)
        assertEquals(UserPreferences.DEFAULT.defaultPaperSize, reset.defaultPaperSize)
        assertEquals(UserPreferences.DEFAULT.defaultOrientation, reset.defaultOrientation)
        assertEquals(UserPreferences.DEFAULT.defaultMarginPt, reset.defaultMarginPt, 0.001f)
        assertEquals(UserPreferences.DEFAULT.defaultSpacingPt, reset.defaultSpacingPt, 0.001f)
        assertEquals(UserPreferences.DEFAULT.defaultShowCutLines, reset.defaultShowCutLines)
        assertEquals(UserPreferences.DEFAULT.defaultShowBleedGuide, reset.defaultShowBleedGuide)
        assertEquals(UserPreferences.DEFAULT.defaultBleedPt, reset.defaultBleedPt, 0.001f)
        assertEquals(UserPreferences.DEFAULT.defaultWatermarkText, reset.defaultWatermarkText)

        // Theme, typography, and PDF metadata must remain intact
        assertEquals("rose_quartz", reset.liquidGlowPreset)
        assertEquals(1.15f, reset.uiFontScale, 0.001f)
        assertEquals("Studio Team", reset.defaultPdfAuthor)
    }

    @Test
    fun composeSubCrop_handlesExtremeRightBottomEdgesWithoutThrowing() {
        val nearEdgeBase = CropRect(left = 0.90f, top = 0.90f, right = 1.0f, bottom = 1.0f)
        val nearEdgeSub = CropRect(left = 0.995f, top = 0.995f, right = 1.0f, bottom = 1.0f)

        val composed = PdfRendererHelper.composeSubCrop(nearEdgeBase, nearEdgeSub)
        assertTrue("left must be <= 0.999f", composed.left <= 0.999f)
        assertTrue("top must be <= 0.999f", composed.top <= 0.999f)
        assertTrue("right must exceed left", composed.right > composed.left)
        assertTrue("bottom must exceed top", composed.bottom > composed.top)
        assertTrue("right must be <= 1f", composed.right <= 1f)
        assertTrue("bottom must be <= 1f", composed.bottom <= 1f)

        assertEquals(CropRect.FULL, PdfRendererHelper.composeSubCrop(null, null))
        assertEquals(nearEdgeSub, PdfRendererHelper.composeSubCrop(null, nearEdgeSub))
        assertEquals(nearEdgeBase, PdfRendererHelper.composeSubCrop(nearEdgeBase, null))
    }

    @Test
    fun androidCompatUtils_capabilityMatrixSpansAndroid8ToAndroid16() {
        assertEquals(26, AndroidCompatUtils.MIN_SUPPORTED_API)

        // Android 8.0 / 8.1 / 9 (API 26–28)
        for (api in 26..28) {
            assertFalse("API $api must use app-scoped external fallback, not scoped MediaStore", AndroidCompatUtils.supportsScopedMediaStore(api))
            assertFalse("API $api must use legacy WebP enum", AndroidCompatUtils.supportsWebpLossyLosslessApi(api))
            assertFalse("API $api has no Material You dynamic color", AndroidCompatUtils.supportsDynamicColor(api))
            assertFalse("API $api has no RenderEffect hardware blur", AndroidCompatUtils.supportsHardwareBlur(api))
            assertFalse("API $api has no AGSL RuntimeShader", AndroidCompatUtils.supportsAgslShaders(api))
            assertFalse("API $api has no predictive back", AndroidCompatUtils.supportsPredictiveBack(api))
        }

        // Android 10 (API 29)
        assertTrue(AndroidCompatUtils.supportsScopedMediaStore(29))
        assertFalse(AndroidCompatUtils.supportsWebpLossyLosslessApi(29))
        assertFalse(AndroidCompatUtils.supportsDynamicColor(29))

        // Android 11 (API 30)
        assertTrue(AndroidCompatUtils.supportsScopedMediaStore(30))
        assertTrue(AndroidCompatUtils.supportsWebpLossyLosslessApi(30))
        assertFalse(AndroidCompatUtils.supportsDynamicColor(30))

        // Android 12 / 12L (API 31–32)
        assertTrue(AndroidCompatUtils.supportsDynamicColor(31))
        assertTrue(AndroidCompatUtils.supportsHardwareBlur(31))
        assertFalse(AndroidCompatUtils.supportsAgslShaders(32))
        assertFalse(AndroidCompatUtils.supportsPredictiveBack(32))

        // Android 13 through Android 16 (API 33–36)
        for (api in 33..36) {
            assertTrue("API $api supports scoped MediaStore", AndroidCompatUtils.supportsScopedMediaStore(api))
            assertTrue("API $api supports WebP lossy/lossless API", AndroidCompatUtils.supportsWebpLossyLosslessApi(api))
            assertTrue("API $api supports dynamic color", AndroidCompatUtils.supportsDynamicColor(api))
            assertTrue("API $api supports hardware blur", AndroidCompatUtils.supportsHardwareBlur(api))
            assertTrue("API $api supports AGSL RuntimeShader", AndroidCompatUtils.supportsAgslShaders(api))
            assertTrue("API $api supports predictive back", AndroidCompatUtils.supportsPredictiveBack(api))
        }
    }

    @Test
    @Suppress("DEPRECATION")
    fun androidCompatUtils_trimMemoryAndHeapCeilingsScaleSafely() {
        assertEquals(0.0f, AndroidCompatUtils.resolveRecommendedMemoryTrimFraction(ComponentCallbacks2.TRIM_MEMORY_COMPLETE), 0.001f)
        assertEquals(0.15f, AndroidCompatUtils.resolveRecommendedMemoryTrimFraction(ComponentCallbacks2.TRIM_MEMORY_MODERATE), 0.001f)
        assertEquals(0.25f, AndroidCompatUtils.resolveRecommendedMemoryTrimFraction(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND), 0.001f)
        assertEquals(0.35f, AndroidCompatUtils.resolveRecommendedMemoryTrimFraction(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN), 0.001f)
        assertEquals(0.10f, AndroidCompatUtils.resolveRecommendedMemoryTrimFraction(ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL), 0.001f)
        assertEquals(0.30f, AndroidCompatUtils.resolveRecommendedMemoryTrimFraction(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW), 0.001f)
        assertEquals(0.50f, AndroidCompatUtils.resolveRecommendedMemoryTrimFraction(ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE), 0.001f)

        val mb = 1024L * 1024L
        assertEquals(3200, AndroidCompatUtils.resolveMaxRasterEdgeForHeap(128L * mb, isLowRamDevice = true))
        assertEquals(3200, AndroidCompatUtils.resolveMaxRasterEdgeForHeap(192L * mb, isLowRamDevice = false))
        assertEquals(3200, AndroidCompatUtils.resolveMaxRasterEdgeForHeap(512L * mb, isLowRamDevice = true))
        assertEquals(3800, AndroidCompatUtils.resolveMaxRasterEdgeForHeap(256L * mb, isLowRamDevice = false))
        assertEquals(4500, AndroidCompatUtils.resolveMaxRasterEdgeForHeap(512L * mb, isLowRamDevice = false))
    }

    @Test
    fun androidCompatUtils_buildUniqueFileNameAvoidsCollisionsCaseInsensitively() {
        val existing = setOf("Report.pdf", "report_1.pdf", "Report_2.PDF")
        assertEquals(
            "Report_3.pdf",
            AndroidCompatUtils.buildUniqueFileName(existing, "Report", "pdf")
        )
        assertEquals(
            "Invoice_Q4.png",
            AndroidCompatUtils.buildUniqueFileName(emptySet(), "Invoice/Q4", ".png")
        )
        assertEquals(
            "ImposePrint_Document.pdf",
            AndroidCompatUtils.buildUniqueFileName(emptySet(), "   ", "pdf")
        )
    }

    @Test
    fun performanceGovernor_resolvesAllCoreFastAndLowRamProfilesCorrectly() {
        val mb = 1024L * 1024L

        // Default ALL_CORE_FAST on an older 8-core 2GB low-RAM device must use all cores for speed
        // while still protecting memory with RGB_565 previews and tight disk cache.
        val lowRamFast = PerformanceGovernor.resolveHardwareProfile(
            selectedTier = DevicePerformanceTier.ALL_CORE_FAST,
            cpuCores = 8,
            totalRamMb = 2048L,
            availableRamMb = 512L,
            isLowRamDevice = true,
            freeStorageMb = 800L
        )
        assertEquals(8, lowRamFast.cpuWorkerCount)
        assertTrue("Low-RAM device should use RGB_565 previews", lowRamFast.useRgb565Previews)
        assertTrue("Low-RAM device should keep disk cache <= 48 MB", lowRamFast.recommendedDiskCacheBytes <= 48L * mb)
        assertTrue("Low-RAM device should disable heavy AGSL shaders", lowRamFast.disableHeavyShaders)

        // LITE_ECO caps workers gently and forces RGB_565 + shader bypass
        val liteEco = PerformanceGovernor.resolveHardwareProfile(
            selectedTier = DevicePerformanceTier.LITE_ECO,
            cpuCores = 8,
            totalRamMb = 6144L,
            availableRamMb = 3072L,
            isLowRamDevice = false,
            freeStorageMb = 20_480L
        )
        assertTrue(liteEco.cpuWorkerCount <= 4)
        assertTrue(liteEco.useRgb565Previews)
        assertTrue(liteEco.disableHeavyShaders)

        // Dynamic disk cache scales down aggressively on tight storage
        val tightDisk = PerformanceGovernor.computeDynamicDiskCacheBytes(freeStorageMb = 400L, selectedTier = DevicePerformanceTier.ALL_CORE_FAST)
        val roomyDisk = PerformanceGovernor.computeDynamicDiskCacheBytes(freeStorageMb = 32_768L, selectedTier = DevicePerformanceTier.ALL_CORE_FAST)
        assertTrue("Tight storage must cap disk cache lower than roomy storage", tightDisk < roomyDisk)
        assertTrue("Tight storage cap should be <= 24 MB", tightDisk <= 24L * mb)
    }

    @Test
    fun parallelComputeEngine_preservesExactOrderAcrossMultiCoreWorkersAndStrips() = kotlinx.coroutines.runBlocking {
        val inputs = (0 until 64).toList()
        val outputs = ParallelComputeEngine.mapIndexedParallelOrdered(
            items = inputs,
            concurrency = 4
        ) { idx, value ->
            // Vary small compute work so tasks finish out of order; output MUST remain strictly ordered
            val spin = (64 - idx) * 5
            var acc = value
            for (k in 0 until spin) acc += (k and 1)
            idx to value * 3
        }
        assertEquals(inputs.size, outputs.size)
        for (i in inputs.indices) {
            assertEquals(i to (i * 3), outputs[i])
        }

        // Parallel horizontal strip processing must touch every row exactly once
        val height = 317
        val rowCounts = java.util.concurrent.atomic.AtomicIntegerArray(height)
        ParallelComputeEngine.forEachParallelStrips(totalRows = height, concurrency = 4) { startRow, endRow ->
            for (y in startRow until endRow) {
                rowCounts.incrementAndGet(y)
            }
        }
        for (y in 0 until height) {
            assertEquals("Row $y must be processed exactly once", 1, rowCounts.get(y))
        }
    }

    @Test
    fun pdfCodeOptimizer_winAnsiEcoGrayAndContentClassificationBehaveAccurately() {
        assertTrue(PdfCodeOptimizer.canEncodeWithWinAnsi("Hello World! 123 (Page 1/4) — © 2026"))
        assertFalse(PdfCodeOptimizer.canEncodeWithWinAnsi("日本語テキスト"))
        assertFalse(PdfCodeOptimizer.canEncodeWithWinAnsi("Привет мир"))

        // Eco Mode lifts pure black (0,0,0) to dark toner-saving charcoal (~0.24..0.38) while keeping white bright
        val ecoBlack = PdfCodeOptimizer.convertRgbToEcoGray(0f, 0f, 0f)
        val ecoWhite = PdfCodeOptimizer.convertRgbToEcoGray(1f, 1f, 1f)
        assertTrue("Eco black must be lighter than pure black to save toner", ecoBlack in 0.20f..0.42f)
        assertTrue("Eco white must remain near white", ecoWhite >= 0.98f)
        val ecoCmykBlack = PdfCodeOptimizer.convertCmykToEcoGray(0f, 0f, 0f, 1f)
        assertTrue("Eco CMYK black must save toner", ecoCmykBlack in 0.20f..0.42f)

        // Monochrome scan classification (mostly black & white pixels)
        val monoPixels = IntArray(400) { i -> if (i % 7 == 0) 0xFF101010.toInt() else 0xFFFFFFFF.toInt() }
        assertEquals(
            PdfCodeOptimizer.RasterContentKind.MONOCHROME_TEXT_SCAN,
            PdfCodeOptimizer.classifySampledPixels(monoPixels)
        )

        // Natural photo classification (many unique saturated hues)
        val photoPixels = IntArray(600) { i ->
            val r = (i * 37) % 256
            val g = (i * 73 + 40) % 256
            val b = (i * 113 + 90) % 256
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        assertEquals(
            PdfCodeOptimizer.RasterContentKind.CONTINUOUS_PHOTO,
            PdfCodeOptimizer.classifySampledPixels(photoPixels)
        )
    }

    @Test
    fun pdfReaderIntelligence_searchReflowAndDocumentStatsWorkAccurately() {
        val pageTexts = listOf(
            "EXECUTIVE SUMMARY\nThis quarterly report details our PDF vector engine performance across Android devices.\nVector code stays razor sharp at any zoom level.",
            "ARCHITECTURE\nMulti-core CPU workers accelerate document search and rendering.\nSearch matches highlight every occurrence cleanly."
        )

        val matches = PdfReaderIntelligence.findMatchesInPageTexts(pageTexts, "vector")
        assertEquals(2, matches.size)
        assertEquals(0, matches[0].pageIndex)
        assertEquals(0, matches[1].pageIndex)
        assertTrue(matches[0].snippet.lowercase().contains("vector"))

        val searchMatches = PdfReaderIntelligence.findMatchesInPageTexts(pageTexts, "search")
        assertEquals(2, searchMatches.size)
        assertEquals(1, searchMatches[0].pageIndex)

        val paragraphs = PdfReaderIntelligence.buildReflowParagraphs(pageTexts[0], pageIndex = 0)
        assertTrue("Reflow must produce heading + body paragraphs", paragraphs.size >= 2)
        assertTrue("All-caps short title should be flagged as heading", paragraphs.first().isHeading)

        val stats = PdfReaderIntelligence.computeDocumentStats(
            pageCount = 2,
            vectorPageCount = 2,
            pageTexts = pageTexts
        )
        assertEquals(2, stats.pageCount)
        assertEquals(2, stats.vectorPageCount)
        assertTrue("Word count must be > 25", stats.wordCount > 25)
        assertEquals(1, stats.estimatedReadMinutes)
    }

    @Test
    fun nativeDocxExporter_writesEditableOoxmlCodeStylesNumberingAndCommentsRoundTrip() {
        val tempDocx = File.createTempFile("native_docx_test_", ".docx")
        try {
            val fakeJpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
            val pages = listOf(
                com.example.util.NativeOfficeCodeExporter.StructuredOfficePage(
                    pageIndex = 1,
                    title = "Quarterly Review",
                    widthPt = 595f,
                    heightPt = 842f,
                    textBlocks = listOf(
                        com.example.util.NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Q4 Engineering Roadmap",
                            isHeading = true,
                            headingLevel = 1,
                            isBold = true,
                            fontSizePt = 20f
                        ),
                        com.example.util.NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Multi-core native OOXML export avoids flat page screenshots.",
                            fontSizePt = 11f
                        ),
                        com.example.util.NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Zero-rasterization OOXML DOCX paragraphs",
                            isBullet = true,
                            fontSizePt = 11f
                        )
                    ),
                    embeddedImages = listOf(
                        com.example.util.NativeOfficeCodeExporter.ExtractedOfficeImage(
                            bytes = fakeJpg,
                            extension = "jpg",
                            widthPx = 640,
                            heightPx = 360
                        )
                    ),
                    speakerNotes = "Highlight the 85% file size savings on older Android devices.",
                    comments = listOf(
                        com.example.model.PageComment(
                            author = "Alex",
                            text = "Looks great & ready for DOCX review!",
                            isResolved = false
                        ),
                        com.example.model.PageComment(
                            author = "Sam",
                            text = "Updated chart caption",
                            isResolved = true
                        )
                    )
                )
            )

            com.example.util.NativeOfficeCodeExporter.writeNativeDocxPackage(
                pages = pages,
                title = "Q4 Roadmap",
                outFile = tempDocx
            )

            assertTrue("Generated DOCX must exist and be non-empty", tempDocx.exists() && tempDocx.length() > 500L)
            val entries = DocumentImportConverter.readZipEntriesSafe(tempDocx.readBytes())
            assertTrue(entries.containsKey("[Content_Types].xml"))
            assertTrue(entries.containsKey("word/styles.xml"))
            assertTrue(entries.containsKey("word/numbering.xml"))
            assertTrue(entries.containsKey("word/comments.xml"))
            assertTrue(entries.containsKey("word/document.xml"))
            assertTrue(entries.containsKey("word/media/img_1.jpg"))

            val docXml = entries["word/document.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("DOCX must emit real Heading1 style", docXml.contains("""w:val="Heading1""""))
            assertTrue("DOCX must emit real bullet list numbering", docXml.contains("<w:numPr>"))
            assertTrue("DOCX must contain editable heading text", docXml.contains("Q4 Engineering Roadmap"))
            assertTrue("DOCX must anchor inline comment range", docXml.contains("""<w:commentRangeStart w:id="0"/>"""))
            assertTrue("DOCX must include speaker notes callout", docXml.contains("Highlight the 85% file size savings"))

            // Validate well-formed XML via standard JDK DOM parser
            val dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            val parsedDoc = dbf.newDocumentBuilder().parse(java.io.ByteArrayInputStream(entries["word/document.xml"]!!))
            val textNodes = parsedDoc.getElementsByTagNameNS("*", "t")
            val allText = (0 until textNodes.length).joinToString(" ") { textNodes.item(it).textContent ?: "" }
            assertTrue("DOM-parsed DOCX must recover heading text", allText.contains("Q4 Engineering Roadmap"))
            assertTrue("DOM-parsed DOCX must recover bullet text", allText.contains("Zero-rasterization"))

            // Verify DocumentImportConverter.parseDocxComments round-trips comments & resolved status cleanly
            val parsedComments = DocumentImportConverter.parseDocxComments(entries)
            assertEquals(2, parsedComments.size)
            assertEquals("Alex", parsedComments[0].author)
            assertFalse(parsedComments[0].isResolved)
            assertTrue(parsedComments[0].text.contains("DOCX review"))
            assertEquals("Sam", parsedComments[1].author)
            assertTrue(parsedComments[1].isResolved)
            assertEquals("Updated chart caption", parsedComments[1].text)
        } finally {
            tempDocx.delete()
        }
    }

    @Test
    fun nativePptxExporter_writesEditableSlidesNotesSlidesAndHybridScanFallbackRoundTrip() {
        val tempPptx = File.createTempFile("native_pptx_test_", ".pptx")
        try {
            val fakeJpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
            val pages = listOf(
                com.example.util.NativeOfficeCodeExporter.StructuredOfficePage(
                    pageIndex = 1,
                    title = "Deck Slide 1",
                    widthPt = 960f,
                    heightPt = 540f,
                    textBlocks = listOf(
                        com.example.util.NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Multi-Core Document Engine",
                            isHeading = true,
                            headingLevel = 1,
                            isBold = true,
                            fontSizePt = 26f
                        ),
                        com.example.util.NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Editable native PPTX slide deck text frames",
                            isBullet = true,
                            fontSizePt = 15f
                        ),
                        com.example.util.NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Embedded speaker notes teleprompter",
                            isBullet = true,
                            fontSizePt = 15f
                        )
                    ),
                    speakerNotes = "Pause 3 seconds before revealing benchmark numbers."
                ),
                // Slide 2: textless camera scan page -> Smart Hybrid visual snapshot fallback
                com.example.util.NativeOfficeCodeExporter.StructuredOfficePage(
                    pageIndex = 2,
                    title = "Scanned Whiteboard",
                    widthPt = 960f,
                    heightPt = 540f,
                    textBlocks = emptyList(),
                    fallbackSnapshot = com.example.util.NativeOfficeCodeExporter.ExtractedOfficeImage(
                        bytes = fakeJpg,
                        extension = "jpg",
                        widthPx = 1200,
                        heightPx = 800
                    )
                )
            )

            com.example.util.NativeOfficeCodeExporter.writeNativePptxPackage(
                pages = pages,
                title = "Engine Architecture",
                outFile = tempPptx
            )

            assertTrue("Generated PPTX must exist", tempPptx.exists() && tempPptx.length() > 1000L)
            val entries = DocumentImportConverter.readZipEntriesSafe(tempPptx.readBytes())
            assertTrue(entries.containsKey("ppt/slides/slide1.xml"))
            assertTrue(entries.containsKey("ppt/slides/slide2.xml"))
            assertTrue(entries.containsKey("ppt/notesMasters/notesMaster1.xml"))
            assertTrue(entries.containsKey("ppt/notesSlides/notesSlide1.xml"))
            assertFalse("Slide without notes should not create unnecessary notesSlide2", entries.containsKey("ppt/notesSlides/notesSlide2.xml"))

            val slide1Xml = entries["ppt/slides/slide1.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("Slide 1 must emit editable txBody shapes", slide1Xml.contains("<p:txBody>"))
            assertTrue("Slide 1 must emit native bullet char", slide1Xml.contains("""<a:buChar char="•"/>"""))
            assertTrue("Slide 1 must contain editable title", slide1Xml.contains("Multi-Core Document Engine"))

            val slide2Xml = entries["ppt/slides/slide2.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("Textless scanned slide 2 must gracefully embed visual fallback picture", slide2Xml.contains("<p:pic>"))

            // Validate slide1.xml & notesSlide1.xml are well-formed XML via standard JDK DOM parser
            val dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            val slide1Dom = dbf.newDocumentBuilder().parse(java.io.ByteArrayInputStream(entries["ppt/slides/slide1.xml"]!!))
            val slide1TextNodes = slide1Dom.getElementsByTagNameNS("*", "t")
            val slide1Texts = (0 until slide1TextNodes.length).map { slide1TextNodes.item(it).textContent ?: "" }
            assertTrue(slide1Texts.any { it.contains("Multi-Core Document Engine") })
            assertTrue(slide1Texts.any { it.contains("Editable native PPTX") })

            // Verify DocumentImportConverter.parsePptxSlideNotes round-trips speaker notes cleanly
            val slide1Notes = DocumentImportConverter.parsePptxSlideNotes(entries, slideNum = 1)
            val slide2Notes = DocumentImportConverter.parsePptxSlideNotes(entries, slideNum = 2)
            assertTrue("Slide 1 speaker notes must round-trip cleanly", slide1Notes.contains("Pause 3 seconds"))
            assertFalse("Slide-number field must not leak into speaker notes", slide1Notes.trim() == "1")
            assertEquals("", slide2Notes)
        } finally {
            tempPptx.delete()
        }
    }

    @Test
    fun nativeOfficeClassifier_detectsHeadingsBulletsAndMergesWrappedBodyLines() {
        val rawBlocks = listOf(
            PdfEditableTextBlock(
                text = "Annual Report",
                normalizedLeft = 0.08f, normalizedTop = 0.05f, normalizedRight = 0.60f, normalizedBottom = 0.10f,
                fontSizePt = 22f, isBold = true
            ),
            PdfEditableTextBlock(
                text = "This paragraph wraps cleanly across",
                normalizedLeft = 0.08f, normalizedTop = 0.14f, normalizedRight = 0.90f, normalizedBottom = 0.16f,
                fontSizePt = 11f
            ),
            PdfEditableTextBlock(
                text = "two consecutive lines of body text.",
                normalizedLeft = 0.08f, normalizedTop = 0.165f, normalizedRight = 0.72f, normalizedBottom = 0.185f,
                fontSizePt = 11f
            ),
            PdfEditableTextBlock(
                text = "• First native bullet item",
                normalizedLeft = 0.10f, normalizedTop = 0.22f, normalizedRight = 0.80f, normalizedBottom = 0.24f,
                fontSizePt = 11f
            )
        )

        val structured = com.example.util.NativeOfficeCodeExporter.classifyEditableBlocks(rawBlocks)
        assertEquals(3, structured.size)
        assertTrue(structured[0].isHeading && structured[0].headingLevel == 1)
        assertEquals("This paragraph wraps cleanly across two consecutive lines of body text.", structured[1].text)
        assertTrue(structured[2].isBullet)
        assertEquals("First native bullet item", structured[2].text)
    }

    @Test
    fun officeExportIntegrityEstimator_ordersSizesAndCountsCommentsAndSpeakerNotes() {
        val bmp = createDummyBitmap()
        val vectorPage = PageItem(
            id = "office_p1",
            sourceName = "Report.pdf",
            originalPageIndex = 0,
            bitmap = bmp,
            pdfFilePath = "/tmp/report.pdf",
            speakerNotes = "Talk through Q4 KPIs",
            comments = listOf(
                com.example.model.PageComment(author = "You", text = "Double-check table 2"),
                com.example.model.PageComment(author = "Alex", text = "Approved")
            )
        )
        val scanPage = PageItem(
            id = "office_p2",
            sourceName = "Scan.jpg",
            originalPageIndex = 0,
            bitmap = bmp,
            pdfFilePath = null
        )
        val sheets = listOf(
            com.example.model.ComposedSheet(
                sheetIndex = 0,
                totalSheets = 2,
                cells = listOf(com.example.model.SheetCell(0, vectorPage, 0f, 0f, 595f, 842f)),
                sheetWidth = 595f,
                sheetHeight = 842f
            ),
            com.example.model.ComposedSheet(
                sheetIndex = 1,
                totalSheets = 2,
                cells = listOf(com.example.model.SheetCell(0, scanPage, 0f, 0f, 595f, 842f)),
                sheetWidth = 595f,
                sheetHeight = 842f
            )
        )

        val pureText = ExportOptions.estimateOfficeExportIntegrity(sheets, ExportFormat.DOCX, com.example.model.OfficeExportMode.PURE_EDITABLE_TEXT)
        val hybrid = ExportOptions.estimateOfficeExportIntegrity(sheets, ExportFormat.DOCX, com.example.model.OfficeExportMode.SMART_HYBRID)
        val snapshot = ExportOptions.estimateOfficeExportIntegrity(sheets, ExportFormat.DOCX, com.example.model.OfficeExportMode.VISUAL_SNAPSHOT)

        assertEquals(1, hybrid.editableTextPageCount)
        assertEquals(1, hybrid.imageOnlyPageCount)
        assertEquals(2, hybrid.commentCount)
        assertEquals(1, hybrid.speakerNoteCount)
        assertTrue("Pure Text estimate must be smaller than Smart Hybrid", pureText.estimatedBytes < hybrid.estimatedBytes)
        assertTrue("Smart Hybrid estimate must be much smaller than Visual Snapshot", hybrid.estimatedBytes < snapshot.estimatedBytes)
    }

    @Test
    fun performanceGovernor_currentProfileNonBlocking_tracksActiveTierAndShaderPolicy() {
        val previousTier = PerformanceGovernor.getActiveTier()
        try {
            PerformanceGovernor.setActiveTier(DevicePerformanceTier.ALL_CORE_FAST)
            val fastProfile = PerformanceGovernor.currentProfileNonBlocking()
            assertEquals(DevicePerformanceTier.ALL_CORE_FAST, fastProfile.selectedTier)
            assertTrue(fastProfile.cpuWorkerCount >= 1)
            assertTrue(fastProfile.recommendedMemoryCacheKb >= 6 * 1024)
            assertTrue(fastProfile.recommendedDiskCacheBytes >= 6L * 1024L * 1024L)

            PerformanceGovernor.setActiveTier(DevicePerformanceTier.LITE_ECO)
            val liteProfile = PerformanceGovernor.currentProfileNonBlocking()
            assertEquals(DevicePerformanceTier.LITE_ECO, liteProfile.selectedTier)
            assertTrue(liteProfile.disableHeavyShaders)
            assertTrue(liteProfile.useRgb565Previews)
        } finally {
            PerformanceGovernor.setActiveTier(previousTier)
        }
    }

    @Test
    fun wifiTurnOnHelper_resolvesAvailabilityAndSettingsPanelBySdk() {
        assertTrue(WifiTurnOnHelper.resolveWifiAvailability(wifiManagerEnabled = true, hasWifiTransport = false))
        assertTrue(WifiTurnOnHelper.resolveWifiAvailability(wifiManagerEnabled = true, hasWifiTransport = true))
        assertFalse(WifiTurnOnHelper.resolveWifiAvailability(wifiManagerEnabled = false, hasWifiTransport = false))
        assertFalse(WifiTurnOnHelper.resolveWifiAvailability(wifiManagerEnabled = false, hasWifiTransport = true))
        assertTrue(WifiTurnOnHelper.resolveWifiAvailability(wifiManagerEnabled = null, hasWifiTransport = true))
        assertFalse(WifiTurnOnHelper.resolveWifiAvailability(wifiManagerEnabled = null, hasWifiTransport = false))

        assertEquals(
            android.provider.Settings.Panel.ACTION_WIFI,
            WifiTurnOnHelper.resolveWifiSettingsAction(Build.VERSION_CODES.Q)
        )
        assertEquals(
            android.provider.Settings.Panel.ACTION_WIFI,
            WifiTurnOnHelper.resolveWifiSettingsAction(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        )
        assertEquals(
            android.provider.Settings.ACTION_WIFI_SETTINGS,
            WifiTurnOnHelper.resolveWifiSettingsAction(Build.VERSION_CODES.P)
        )
    }
}



