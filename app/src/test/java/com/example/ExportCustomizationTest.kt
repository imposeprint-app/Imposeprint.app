package com.example

import com.example.model.ComposedSheet
import com.example.model.ExportFormat
import com.example.model.ExportFormatCategory
import com.example.model.ExportImageColorMode
import com.example.model.ExportOptions
import com.example.model.HtmlExportTheme
import com.example.model.PageComment
import com.example.model.PptxSlideAspect
import com.example.model.SheetConfig
import com.example.model.SheetSelectionMode
import com.example.util.MultiFormatExporter
import com.example.util.NativeOfficeCodeExporter
import com.example.util.SheetExportFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class ExportCustomizationTest {

    private fun makeDummySheets(count: Int): List<ComposedSheet> {
        return (1..count).map { idx ->
            ComposedSheet(
                sheetIndex = idx - 1,
                totalSheets = count,
                sheetWidth = 595f,
                sheetHeight = 842f,
                cells = emptyList()
            )
        }
    }

    private fun makeSampleStructuredPages(): List<NativeOfficeCodeExporter.StructuredOfficePage> {
        return listOf(
            NativeOfficeCodeExporter.StructuredOfficePage(
                pageIndex = 1,
                title = "Quarterly Report",
                widthPt = 595f,
                heightPt = 842f,
                textBlocks = listOf(
                    NativeOfficeCodeExporter.StructuredTextBlock(
                        text = "Executive Summary",
                        isHeading = true,
                        isBold = true,
                        fontSizePt = 18f
                    ),
                    NativeOfficeCodeExporter.StructuredTextBlock(
                        text = "Revenue grew 24% across all regions — exceeding target.",
                        fontSizePt = 11f
                    ),
                    NativeOfficeCodeExporter.StructuredTextBlock(
                        text = "Key milestone reached in Q4",
                        isBullet = true,
                        fontSizePt = 11f
                    )
                ),
                speakerNotes = "Emphasize the Q4 growth chart during review.",
                comments = listOf(
                    PageComment(author = "Alex", text = "Double check final margin numbers.")
                )
            ),
            NativeOfficeCodeExporter.StructuredOfficePage(
                pageIndex = 2,
                title = "Appendix",
                widthPt = 595f,
                heightPt = 842f,
                textBlocks = listOf(
                    NativeOfficeCodeExporter.StructuredTextBlock(
                        text = "Methodology Notes",
                        isHeading = true,
                        isBold = true,
                        fontSizePt = 16f
                    ),
                    NativeOfficeCodeExporter.StructuredTextBlock(
                        text = "Data aggregated from verified print logs.",
                        fontSizePt = 11f
                    )
                )
            )
        )
    }

    @Test
    fun parseSheetRange_handlesRangesSingletonsReverseAndDeduplication() {
        assertEquals(listOf(0, 1, 2, 4), ExportOptions.parseSheetRange("1-3, 5", 8))
        assertEquals(listOf(3, 2, 1), ExportOptions.parseSheetRange("4-2", 6))
        assertEquals(listOf(0, 2), ExportOptions.parseSheetRange("1, 3, 1, 99, -2, abc", 4))
        assertEquals(emptyList<Int>(), ExportOptions.parseSheetRange("", 5))
        assertEquals(emptyList<Int>(), ExportOptions.parseSheetRange("10-12", 5))
    }

    @Test
    fun resolveTargetSheets_appliesAllCurrentAndCustomRangeModes() {
        val sheets = makeDummySheets(6)

        val allRes = MultiFormatExporter.resolveTargetSheets(
            sheets = sheets,
            filter = SheetExportFilter.ALL,
            options = ExportOptions(format = ExportFormat.PDF, sheetSelectionMode = SheetSelectionMode.ALL_SHEETS)
        )
        assertEquals(6, allRes.size)

        val currentRes = MultiFormatExporter.resolveTargetSheets(
            sheets = sheets,
            filter = SheetExportFilter.ALL,
            options = ExportOptions(
                format = ExportFormat.DOCX,
                sheetSelectionMode = SheetSelectionMode.CURRENT_SHEET,
                selectedSheetIndex = 2
            )
        )
        assertEquals(1, currentRes.size)
        assertEquals(2, currentRes.first().sheetIndex)

        val rangeRes = MultiFormatExporter.resolveTargetSheets(
            sheets = sheets,
            filter = SheetExportFilter.ALL,
            options = ExportOptions(
                format = ExportFormat.HTML,
                sheetSelectionMode = SheetSelectionMode.CUSTOM_RANGE,
                sheetRangeSpec = "2-4, 6"
            )
        )
        assertEquals(listOf(1, 2, 3, 5), rangeRes.map { it.sheetIndex })
    }

    @Test
    fun buildOutputFileName_handlesBlankFallbackDateStampAndNewFormats() {
        val blankPdf = MultiFormatExporter.buildOutputFileName("   ", ExportFormat.PDF, 3, false)
        assertEquals("ImposePrint_Document.pdf", blankPdf)

        val mdName = MultiFormatExporter.buildOutputFileName("Notes.docx", ExportFormat.MARKDOWN, 2, false)
        assertEquals("Notes.md", mdName)

        val rtfName = MultiFormatExporter.buildOutputFileName("Contract", ExportFormat.RTF, 2, false)
        assertEquals("Contract.rtf", rtfName)

        val jsonName = MultiFormatExporter.buildOutputFileName("Data", ExportFormat.JSON, 1, false)
        assertEquals("Data.json", jsonName)

        val htmlName = MultiFormatExporter.buildOutputFileName("Handout", ExportFormat.HTML, 2, false)
        assertEquals("Handout.html", htmlName)

        val multiImageZip = MultiFormatExporter.buildOutputFileName("Album", ExportFormat.PNG, 4, false)
        assertEquals("Album.zip", multiImageZip)

        val stampedOnce = MultiFormatExporter.buildOutputFileName("Report", ExportFormat.PDF, 1, false, appendDateStamp = true)
        assertTrue(stampedOnce.matches(Regex("""Report_\d{4}-\d{2}-\d{2}\.pdf""")))
        // Idempotent if called again with already-stamped filename
        val stampedTwice = MultiFormatExporter.buildOutputFileName(stampedOnce, ExportFormat.PDF, 1, false, appendDateStamp = true)
        assertEquals(stampedOnce, stampedTwice)
    }

    @Test
    fun formatCategories_groupAllThirteenFormatsCleanly() {
        assertEquals(ExportFormatCategory.PDF, ExportFormat.PDF.category)
        assertEquals(listOf(ExportFormat.JPG, ExportFormat.PNG, ExportFormat.WEBP, ExportFormat.BMP, ExportFormat.TIFF), ExportFormat.IMAGE_FORMATS)
        assertEquals(listOf(ExportFormat.DOCX, ExportFormat.PPTX, ExportFormat.RTF), ExportFormat.OFFICE_FORMATS)
        assertEquals(listOf(ExportFormat.HTML, ExportFormat.MARKDOWN, ExportFormat.TXT, ExportFormat.JSON), ExportFormat.WEB_TEXT_FORMATS)
        ExportFormat.OFFICE_FORMATS.forEach { assertEquals(ExportFormatCategory.OFFICE, it.category) }
        ExportFormat.WEB_TEXT_FORMATS.forEach { assertEquals(ExportFormatCategory.WEB_TEXT, it.category) }
    }

    @Test
    fun writeRtfDocument_respectsTogglesAndEscapesUnicode() {
        val pages = makeSampleStructuredPages()
        val withExtras = File.createTempFile("pw_test_on_", ".rtf")
        val withoutExtras = File.createTempFile("pw_test_off_", ".rtf")
        try {
            NativeOfficeCodeExporter.writeRtfDocument(
                pages = pages,
                title = "Quarterly Report",
                outFile = withExtras,
                authorName = "Jane Doe",
                includeComments = true,
                includeSpeakerNotes = true,
                insertPageBreaks = true
            )
            val textOn = withExtras.readText()
            assertTrue(textOn.startsWith("{\\rtf1"))
            assertTrue(textOn.contains("Jane Doe"))
            assertTrue(textOn.contains("Executive Summary"))
            assertTrue(textOn.contains("Emphasize the Q4 growth chart"))
            assertTrue(textOn.contains("Double check final margin numbers"))
            assertTrue(textOn.contains("\\page"))
            // Em-dash should be escaped as \u8212?
            assertTrue(textOn.contains("\\u8212?"))

            NativeOfficeCodeExporter.writeRtfDocument(
                pages = pages,
                title = "Quarterly Report",
                outFile = withoutExtras,
                authorName = "",
                includeComments = false,
                includeSpeakerNotes = false,
                insertPageBreaks = false
            )
            val textOff = withoutExtras.readText()
            assertFalse(textOff.contains("Emphasize the Q4 growth chart"))
            assertFalse(textOff.contains("Double check final margin numbers"))
            assertFalse(textOff.contains("\\page"))
        } finally {
            withExtras.delete()
            withoutExtras.delete()
        }
    }

    @Test
    fun writeNativeDocxAndPptx_applyCustomAuthorAspectAndContentToggles() {
        val pages = makeSampleStructuredPages()
        val docxFile = File.createTempFile("pw_custom_", ".docx")
        val pptxFile = File.createTempFile("pw_custom_", ".pptx")
        try {
            NativeOfficeCodeExporter.writeNativeDocxPackage(
                pages = pages,
                title = "Board Deck",
                outFile = docxFile,
                authorName = "Custom Author",
                includeComments = false,
                includeSpeakerNotes = false,
                insertPageBreaks = false
            )
            ZipFile(docxFile).use { zip ->
                val coreXml = zip.getInputStream(zip.getEntry("docProps/core.xml")).bufferedReader().readText()
                val docXml = zip.getInputStream(zip.getEntry("word/document.xml")).bufferedReader().readText()
                assertTrue(coreXml.contains("Custom Author"))
                assertFalse(docXml.contains("Double check final margin numbers"))
                assertFalse(docXml.contains("Emphasize the Q4 growth chart"))
                assertFalse(docXml.contains("w:type=\"page\""))
            }

            NativeOfficeCodeExporter.writeNativePptxPackage(
                pages = pages,
                title = "Board Deck",
                outFile = pptxFile,
                authorName = "Custom Presenter",
                slideAspect = PptxSlideAspect.CLASSIC_4_3,
                includeComments = false,
                includeSpeakerNotes = false
            )
            ZipFile(pptxFile).use { zip ->
                val presXml = zip.getInputStream(zip.getEntry("ppt/presentation.xml")).bufferedReader().readText()
                val coreXml = zip.getInputStream(zip.getEntry("docProps/core.xml")).bufferedReader().readText()
                assertTrue(coreXml.contains("Custom Presenter"))
                assertTrue(presXml.contains("cx=\"${PptxSlideAspect.CLASSIC_4_3.widthEmu}\""))
                assertTrue(presXml.contains("cy=\"${PptxSlideAspect.CLASSIC_4_3.heightEmu}\""))
                assertEquals(null, zip.getEntry("ppt/notesSlides/notesSlide1.xml"))
            }
        } finally {
            docxFile.delete()
            pptxFile.delete()
        }
    }

    @Test
    fun webAndTextGenerators_produceValidHtmlMarkdownAndJson() {
        val pages = makeSampleStructuredPages()
        val html = MultiFormatExporter.buildHtmlDocumentString(
            title = "Web Handout",
            author = "Ada",
            pages = pages,
            sheetImageDataUris = emptyList(),
            options = ExportOptions(
                format = ExportFormat.HTML,
                htmlTheme = HtmlExportTheme.STUDIO_DARK,
                embedHtmlVisuals = false,
                includeComments = true,
                includeSpeakerNotes = true
            )
        )
        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("--bg:#0b1120"))
        assertTrue(html.contains("Executive Summary"))
        assertTrue(html.contains("Emphasize the Q4 growth chart"))
        assertTrue(html.contains("Double check final margin numbers"))

        val md = MultiFormatExporter.buildMarkdownDocumentString(
            title = "Web Handout",
            author = "Ada",
            pages = pages,
            options = ExportOptions(
                format = ExportFormat.MARKDOWN,
                includePageHeaders = true,
                includeComments = false,
                includeSpeakerNotes = true
            )
        )
        assertTrue(md.contains("# Web Handout"))
        assertTrue(md.contains("## Executive Summary"))
        assertTrue(md.contains("- Key milestone reached in Q4"))
        assertTrue(md.contains("Speaker Notes"))
        assertFalse(md.contains("Double check final margin numbers"))

        val json = MultiFormatExporter.buildJsonDocumentString(
            title = "Web Handout",
            author = "Ada",
            config = SheetConfig(),
            sheetCount = 2,
            pages = pages,
            options = ExportOptions(
                format = ExportFormat.JSON,
                imageColorMode = ExportImageColorMode.GRAYSCALE,
                includeComments = true,
                includeSpeakerNotes = false
            )
        )
        assertTrue(json.trim().startsWith("{"))
        assertTrue(json.trim().endsWith("}"))
        assertTrue(json.contains("\"title\": \"Web Handout\""))
        assertTrue(json.contains("\"author\": \"Ada\""))
        assertTrue(json.contains("\"comments\":"))
        assertFalse(json.contains("\"speakerNotes\":"))
    }

    @Test
    fun htmlExport_respectsIncludePageHeadersToggleForTocAndHeaders() {
        val pages = makeSampleStructuredPages()
        val withHeaders = MultiFormatExporter.buildHtmlDocumentString(
            title = "Course Packet",
            author = "Ada",
            pages = pages,
            sheetImageDataUris = emptyList(),
            options = ExportOptions(
                format = ExportFormat.HTML,
                includePageHeaders = true,
                embedHtmlVisuals = false
            )
        )
        assertTrue(withHeaders.contains("<nav class=\"toc\""))
        assertTrue(withHeaders.contains("<h2 class=\"page-label\">"))

        val withoutHeaders = MultiFormatExporter.buildHtmlDocumentString(
            title = "Course Packet",
            author = "Ada",
            pages = pages,
            sheetImageDataUris = emptyList(),
            options = ExportOptions(
                format = ExportFormat.HTML,
                includePageHeaders = false,
                embedHtmlVisuals = false
            )
        )
        assertFalse(withoutHeaders.contains("<nav class=\"toc\""))
        assertFalse(withoutHeaders.contains("<h2 class=\"page-label\">"))
        assertTrue(withoutHeaders.contains("Executive Summary"))
    }

    @Test
    fun customRange_singleMatchImageResolvesSingleExtensionAndDuplexFilterComposesCleanly() {
        val sheets = makeDummySheets(6)
        val frontRange = MultiFormatExporter.resolveTargetSheets(
            sheets = sheets,
            filter = SheetExportFilter.FRONT_ONLY, // sheets 0, 2, 4 -> 3 filtered sheets
            options = ExportOptions(
                format = ExportFormat.JPG,
                sheetSelectionMode = SheetSelectionMode.CUSTOM_RANGE,
                sheetRangeSpec = "2"
            )
        )
        assertEquals(1, frontRange.size)
        assertEquals(2, frontRange.first().sheetIndex)
        assertEquals("jpg", ExportFormat.JPG.resolveOutputExtension(frontRange.size, singleSheetOnly = false))
        assertEquals("image/jpeg", ExportFormat.JPG.resolveOutputMimeType(frontRange.size, singleSheetOnly = false))

        val twoFronts = MultiFormatExporter.resolveTargetSheets(
            sheets = sheets,
            filter = SheetExportFilter.FRONT_ONLY,
            options = ExportOptions(
                format = ExportFormat.JPG,
                sheetSelectionMode = SheetSelectionMode.CUSTOM_RANGE,
                sheetRangeSpec = "1, 3"
            )
        )
        assertEquals(2, twoFronts.size)
        assertEquals("zip", ExportFormat.JPG.resolveOutputExtension(twoFronts.size, singleSheetOnly = false))
        assertEquals("application/zip", ExportFormat.JPG.resolveOutputMimeType(twoFronts.size, singleSheetOnly = false))
    }

    @Test
    fun writeNativePptx_isolatesCommentsAndSpeakerNotesIndependently() {
        val pages = makeSampleStructuredPages()
        val commentsOnlyFile = File.createTempFile("pw_pptx_comments_", ".pptx")
        try {
            NativeOfficeCodeExporter.writeNativePptxPackage(
                pages = pages,
                title = "Review Deck",
                outFile = commentsOnlyFile,
                authorName = "Reviewer",
                slideAspect = PptxSlideAspect.WIDESCREEN_16_9,
                includeComments = true,
                includeSpeakerNotes = false
            )
            ZipFile(commentsOnlyFile).use { zip ->
                val notesXml = zip.getInputStream(zip.getEntry("ppt/notesSlides/notesSlide1.xml")).bufferedReader().readText()
                assertTrue(notesXml.contains("Double check final margin numbers"))
                assertFalse(notesXml.contains("Emphasize the Q4 growth chart"))
            }
        } finally {
            commentsOnlyFile.delete()
        }
    }
}

