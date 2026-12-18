package com.example

import com.example.model.CropRect
import com.example.model.ExportFormat
import com.example.model.PdfEditableTextBlock
import com.example.model.normalizeRotationDegrees
import com.example.util.DocumentImportConverter
import com.example.util.MultiFormatExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RotationAndFormatsTest {

    @Test
    fun normalizeRotationDegrees_handlesPositiveNegativeAndMultiples() {
        assertEquals(0, normalizeRotationDegrees(0))
        assertEquals(90, normalizeRotationDegrees(90))
        assertEquals(180, normalizeRotationDegrees(180))
        assertEquals(270, normalizeRotationDegrees(270))
        assertEquals(0, normalizeRotationDegrees(360))
        assertEquals(270, normalizeRotationDegrees(-90))
        assertEquals(180, normalizeRotationDegrees(-180))
        assertEquals(90, normalizeRotationDegrees(-270))
        assertEquals(270, normalizeRotationDegrees(-450))
        assertEquals(0, normalizeRotationDegrees(720))
    }

    @Test
    fun cropRectRotated_transformsCoordinatesAndRoundTrips() {
        val original = CropRect(left = 0.10f, top = 0.20f, right = 0.60f, bottom = 0.50f)

        // 90° clockwise: (x, y) -> (1 - y, x)
        val rot90 = original.rotated(90)
        assertEquals(0.50f, rot90.left, 0.0001f)
        assertEquals(0.10f, rot90.top, 0.0001f)
        assertEquals(0.80f, rot90.right, 0.0001f)
        assertEquals(0.60f, rot90.bottom, 0.0001f)

        // Four 90° rotations return to original
        val fullTurn = original.rotated(90).rotated(90).rotated(90).rotated(90)
        assertEquals(original.left, fullTurn.left, 0.0001f)
        assertEquals(original.top, fullTurn.top, 0.0001f)
        assertEquals(original.right, fullTurn.right, 0.0001f)
        assertEquals(original.bottom, fullTurn.bottom, 0.0001f)

        // +90 followed by -90 returns to original
        val cancelOut = original.rotated(90).rotated(-90)
        assertEquals(original.left, cancelOut.left, 0.0001f)
        assertEquals(original.top, cancelOut.top, 0.0001f)
        assertEquals(original.right, cancelOut.right, 0.0001f)
        assertEquals(original.bottom, cancelOut.bottom, 0.0001f)
    }

    @Test
    fun editableTextBlockRotated_roundTripsCleanly() {
        val block = PdfEditableTextBlock(
            id = "b1",
            text = "Hello World",
            normalizedLeft = 0.15f,
            normalizedTop = 0.25f,
            normalizedRight = 0.55f,
            normalizedBottom = 0.35f
        )

        val roundTrip = block.rotated(90).rotated(90).rotated(180)
        assertEquals(block.normalizedLeft, roundTrip.normalizedLeft, 0.0001f)
        assertEquals(block.normalizedTop, roundTrip.normalizedTop, 0.0001f)
        assertEquals(block.normalizedRight, roundTrip.normalizedRight, 0.0001f)
        assertEquals(block.normalizedBottom, roundTrip.normalizedBottom, 0.0001f)
    }

    @Test
    fun exportFormat_stripsExtensionsAndResolvesMimeTypes() {
        assertEquals("Quarterly_Report", ExportFormat.stripKnownExtension("Quarterly_Report.docx"))
        assertEquals("Deck_v2", ExportFormat.stripKnownExtension("Deck_v2.pptx"))
        assertEquals("Photo_Scan", ExportFormat.stripKnownExtension("Photo_Scan.jpeg"))
        assertEquals("Imposed_Booklet", ExportFormat.stripKnownExtension("Imposed_Booklet.pdf"))

        assertEquals("application/pdf", ExportFormat.getMimeTypeForFileName("book.pdf"))
        assertEquals("image/jpeg", ExportFormat.getMimeTypeForFileName("sheet.jpg"))
        assertEquals("image/png", ExportFormat.getMimeTypeForFileName("sheet.png"))
        assertEquals("image/webp", ExportFormat.getMimeTypeForFileName("sheet.webp"))
        assertEquals(ExportFormat.DOCX.mimeType, ExportFormat.getMimeTypeForFileName("doc.docx"))
        assertEquals(ExportFormat.PPTX.mimeType, ExportFormat.getMimeTypeForFileName("slides.pptx"))
        assertEquals("text/plain", ExportFormat.getMimeTypeForFileName("notes.txt"))
        assertEquals("application/zip", ExportFormat.getMimeTypeForFileName("sheets.zip"))

        // Multi-sheet image resolves to zip unless singleSheetOnly is true
        assertEquals("zip", ExportFormat.JPG.resolveOutputExtension(sheetCount = 3, singleSheetOnly = false))
        assertEquals("application/zip", ExportFormat.JPG.resolveOutputMimeType(sheetCount = 3, singleSheetOnly = false))
        assertEquals("jpg", ExportFormat.JPG.resolveOutputExtension(sheetCount = 3, singleSheetOnly = true))
        assertEquals("image/jpeg", ExportFormat.JPG.resolveOutputMimeType(sheetCount = 3, singleSheetOnly = true))
        assertEquals("png", ExportFormat.PNG.resolveOutputExtension(sheetCount = 1, singleSheetOnly = false))
    }

    @Test
    fun docxAndPptxPackages_areValidZipAndParseableByImporter() {
        val dummyJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
        val sheets = listOf(
            MultiFormatExporter.DocxSheetMedia(
                index = 1,
                jpegBytes = dummyJpeg,
                widthPt = 595f,
                heightPt = 842f,
                extractedTextLines = listOf("Project Summary", "Page 1 content")
            ),
            MultiFormatExporter.DocxSheetMedia(
                index = 2,
                jpegBytes = dummyJpeg,
                widthPt = 595f,
                heightPt = 842f,
                extractedTextLines = listOf("Appendix Notes")
            )
        )

        val docxFile = File.createTempFile("test_export_", ".docx")
        val pptxFile = File.createTempFile("test_export_", ".pptx")
        try {
            MultiFormatExporter.writeDocxPackage(sheets, "Test Document", docxFile)
            assertTrue(docxFile.exists() && docxFile.length() > 0)
            val docxEntries = DocumentImportConverter.readZipEntriesSafe(docxFile.readBytes())
            assertTrue(docxEntries.containsKey("[Content_Types].xml"))
            assertTrue(docxEntries.containsKey("_rels/.rels"))
            assertTrue(docxEntries.containsKey("word/document.xml"))
            assertTrue(docxEntries.containsKey("word/_rels/document.xml.rels"))
            assertTrue(docxEntries.containsKey("word/media/sheet_1.jpg"))
            assertTrue(docxEntries.containsKey("word/media/sheet_2.jpg"))
            val docXml = String(docxEntries.getValue("word/document.xml"), Charsets.UTF_8)
            val docRels = String(docxEntries.getValue("word/_rels/document.xml.rels"), Charsets.UTF_8)
            assertTrue(docXml.contains("r:embed=\"rId1\""))
            assertTrue(docXml.contains("r:embed=\"rId2\""))
            assertTrue(docRels.contains("Target=\"media/sheet_1.jpg\""))
            assertTrue(docRels.contains("Target=\"media/sheet_2.jpg\""))

            MultiFormatExporter.writePptxPackage(sheets, pptxFile)
            assertTrue(pptxFile.exists() && pptxFile.length() > 0)
            val pptxEntries = DocumentImportConverter.readZipEntriesSafe(pptxFile.readBytes())
            assertTrue(pptxEntries.containsKey("[Content_Types].xml"))
            assertTrue(pptxEntries.containsKey("ppt/presentation.xml"))
            assertTrue(pptxEntries.containsKey("ppt/slides/slide1.xml"))
            assertTrue(pptxEntries.containsKey("ppt/slides/slide2.xml"))
            assertTrue(pptxEntries.containsKey("ppt/slides/_rels/slide1.xml.rels"))
            assertTrue(pptxEntries.containsKey("ppt/slides/_rels/slide2.xml.rels"))
            assertTrue(pptxEntries.containsKey("ppt/media/slide_1.jpg"))
            assertTrue(pptxEntries.containsKey("ppt/media/slide_2.jpg"))
            val slide1Xml = String(pptxEntries.getValue("ppt/slides/slide1.xml"), Charsets.UTF_8)
            assertTrue(slide1Xml.contains("r:embed=\"rId2\""))
            assertFalse(slide1Xml.isBlank())
        } finally {
            docxFile.delete()
            pptxFile.delete()
        }
    }
}
