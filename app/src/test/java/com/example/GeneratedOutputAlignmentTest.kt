package com.example

import android.graphics.Bitmap
import com.example.model.CropRect
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaperSize
import com.example.model.PdfEditableTextBlock
import com.example.model.SheetConfig
import com.example.util.DocumentImportConverter
import com.example.util.NativeOfficeCodeExporter
import com.example.util.PdfCodeOptimizer
import com.example.util.PdfExporter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class GeneratedOutputAlignmentTest {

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

    @Test
    fun nativeOfficeAlignment_detectsCenterRightLeftAndPreventsCrossColumnMerge() {
        assertEquals(
            NativeOfficeCodeExporter.OfficeTextAlign.CENTER,
            NativeOfficeCodeExporter.detectHorizontalAlignment(0.26f, 0.74f)
        )
        assertEquals(
            NativeOfficeCodeExporter.OfficeTextAlign.RIGHT,
            NativeOfficeCodeExporter.detectHorizontalAlignment(0.62f, 0.92f)
        )
        assertEquals(
            NativeOfficeCodeExporter.OfficeTextAlign.LEFT,
            NativeOfficeCodeExporter.detectHorizontalAlignment(0.08f, 0.88f)
        )

        val blocks = listOf(
            PdfEditableTextBlock(
                text = "Centered Cover Title",
                normalizedLeft = 0.25f, normalizedTop = 0.08f, normalizedRight = 0.75f, normalizedBottom = 0.12f,
                fontSizePt = 20f, isBold = true
            ),
            PdfEditableTextBlock(
                text = "Left column line",
                normalizedLeft = 0.08f, normalizedTop = 0.20f, normalizedRight = 0.45f, normalizedBottom = 0.22f,
                fontSizePt = 11f
            ),
            PdfEditableTextBlock(
                text = "Indented column line",
                normalizedLeft = 0.24f, normalizedTop = 0.225f, normalizedRight = 0.90f, normalizedBottom = 0.245f,
                fontSizePt = 11f
            ),
            PdfEditableTextBlock(
                text = "October 12, 2026",
                normalizedLeft = 0.65f, normalizedTop = 0.28f, normalizedRight = 0.92f, normalizedBottom = 0.30f,
                fontSizePt = 11f
            )
        )

        val classified = NativeOfficeCodeExporter.classifyEditableBlocks(blocks)
        assertEquals(4, classified.size)
        assertEquals(NativeOfficeCodeExporter.OfficeTextAlign.CENTER, classified[0].alignment)
        assertEquals(NativeOfficeCodeExporter.OfficeTextAlign.LEFT, classified[1].alignment)
        // Indented line must NOT be merged with left column line
        assertEquals("Indented column line", classified[2].text)
        assertTrue("Indented block should preserve positive indentFrac", classified[2].indentFrac > 0.15f)
        assertEquals(NativeOfficeCodeExporter.OfficeTextAlign.RIGHT, classified[3].alignment)
    }

    @Test
    fun docxAspectPreservingImageSize_neverDistortsWideBannerOrTallGraphic() {
        // Ultra-wide 10:1 banner inside 487 x 722 pt box
        val (bannerW, bannerH) = NativeOfficeCodeExporter.computeAspectPreservingDocxSizePt(
            imgW = 2000f, imgH = 200f, maxW = 487f, maxH = 722f
        )
        assertEquals(10f, bannerW / bannerH, 0.01f)
        assertTrue(bannerW <= 487.01f && bannerH <= 722.01f)

        // Tall 1:10 sidebar graphic
        val (tallW, tallH) = NativeOfficeCodeExporter.computeAspectPreservingDocxSizePt(
            imgW = 120f, imgH = 1200f, maxW = 487f, maxH = 722f
        )
        assertEquals(0.1f, tallW / tallH, 0.005f)
        assertTrue(tallW <= 487.01f && tallH <= 722.01f)
    }

    @Test
    fun nativeDocxExporter_emitsParagraphAlignmentsIndentationAndPreservedImageAspect() {
        val outDocx = File.createTempFile("align_docx_", ".docx")
        try {
            val fakeJpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
            val pages = listOf(
                NativeOfficeCodeExporter.StructuredOfficePage(
                    pageIndex = 1,
                    title = "Alignment Spec",
                    widthPt = 595f,
                    heightPt = 842f,
                    textBlocks = listOf(
                        NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Centered Report Heading",
                            isHeading = true,
                            headingLevel = 1,
                            isBold = true,
                            fontSizePt = 20f,
                            alignment = NativeOfficeCodeExporter.OfficeTextAlign.CENTER
                        ),
                        NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Indented quotation paragraph",
                            fontSizePt = 11f,
                            alignment = NativeOfficeCodeExporter.OfficeTextAlign.LEFT,
                            indentFrac = 0.14f
                        ),
                        NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Signed on December 12",
                            fontSizePt = 11f,
                            alignment = NativeOfficeCodeExporter.OfficeTextAlign.RIGHT
                        )
                    ),
                    embeddedImages = listOf(
                        NativeOfficeCodeExporter.ExtractedOfficeImage(
                            bytes = fakeJpg,
                            extension = "jpg",
                            widthPx = 1000,
                            heightPx = 100
                        )
                    )
                )
            )
            NativeOfficeCodeExporter.writeNativeDocxPackage(pages, "Alignment Spec", outDocx)
            val entries = DocumentImportConverter.readZipEntriesSafe(outDocx.readBytes())
            val docXml = entries["word/document.xml"]!!.toString(Charsets.UTF_8)

            assertTrue("DOCX must emit centered alignment", docXml.contains("""<w:jc w:val="center"/>"""))
            assertTrue("DOCX must emit right alignment", docXml.contains("""<w:jc w:val="right"/>"""))
            assertTrue("DOCX must emit left indent twips", docXml.contains("<w:ind w:left="))

            // Verify 10:1 banner extent preserves 10:1 ratio cleanly
            val extRegex = Regex("""<wp:extent cx="(\d+)" cy="(\d+)"/>""")
            val match = extRegex.find(docXml)
            assertTrue("DOCX image must emit wp:extent", match != null)
            val cx = match!!.groupValues[1].toDouble()
            val cy = match.groupValues[2].toDouble()
            assertEquals(10.0, cx / cy, 0.05)

            // Verify DOCX XML structure via standard JDK DOM parser
            val dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            val dom = dbf.newDocumentBuilder().parse(java.io.ByteArrayInputStream(entries["word/document.xml"]!!))
            val pNodes = dom.getElementsByTagNameNS("*", "p")
            val jcByParagraph = (0 until pNodes.length).map { i ->
                val pEl = pNodes.item(i) as org.w3c.dom.Element
                val txt = pEl.textContent ?: ""
                val jcNodes = pEl.getElementsByTagNameNS("*", "jc")
                val jcVal = if (jcNodes.length > 0) {
                    (jcNodes.item(0) as? org.w3c.dom.Element)?.getAttribute("w:val") ?: ""
                } else ""
                txt to jcVal
            }
            assertEquals("center", jcByParagraph.first { it.first.contains("Centered Report Heading") }.second)
            assertEquals("right", jcByParagraph.first { it.first.contains("Signed on December 12") }.second)
        } finally {
            outDocx.delete()
        }
    }

    @Test
    fun nativePptxExporter_emitsAutofitUniformInsetsCoverCenteringAndNotesPlaceholderTransforms() {
        val outPptx = File.createTempFile("align_pptx_", ".pptx")
        try {
            val fakeJpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
            val pages = listOf(
                // Cover / title-only slide
                NativeOfficeCodeExporter.StructuredOfficePage(
                    pageIndex = 1,
                    title = "Annual Review 2026",
                    widthPt = 960f,
                    heightPt = 540f,
                    textBlocks = listOf(
                        NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Annual Review 2026",
                            isHeading = true,
                            headingLevel = 1,
                            isBold = true,
                            fontSizePt = 28f
                        )
                    ),
                    speakerNotes = "Welcome everyone to the Q4 review."
                ),
                // Slide with body + 1 side image
                NativeOfficeCodeExporter.StructuredOfficePage(
                    pageIndex = 2,
                    title = "Key Metrics",
                    widthPt = 960f,
                    heightPt = 540f,
                    textBlocks = listOf(
                        NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Key Metrics",
                            isHeading = true,
                            headingLevel = 1,
                            isBold = true,
                            fontSizePt = 24f
                        ),
                        NativeOfficeCodeExporter.StructuredTextBlock(
                            text = "Latency dropped 42%",
                            isBullet = true,
                            fontSizePt = 15f
                        )
                    ),
                    embeddedImages = listOf(
                        NativeOfficeCodeExporter.ExtractedOfficeImage(
                            bytes = fakeJpg,
                            extension = "jpg",
                            widthPx = 800,
                            heightPx = 600
                        )
                    )
                )
            )
            NativeOfficeCodeExporter.writeNativePptxPackage(pages, "Alignment Deck", outPptx)
            val entries = DocumentImportConverter.readZipEntriesSafe(outPptx.readBytes())

            val slide1Xml = entries["ppt/slides/slide1.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("Title-only cover slide must center title horizontally", slide1Xml.contains("""algn="ctr""""))
            assertTrue("Title frame must enable normAutofit", slide1Xml.contains("<a:normAutofit/>"))
            assertTrue("Slide must have uniform left inset", slide1Xml.contains("""lIns="91440""""))
            assertTrue("Slide must include right-aligned slide number footer", slide1Xml.contains("SlideFooter 1"))

            val slide2Xml = entries["ppt/slides/slide2.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("Slide 2 must contain picture", slide2Xml.contains("<p:pic>"))
            // Verify single image is symmetrically centered inside body region
            val picXfrm = Regex("""<p:pic>.*?<a:off x="(\d+)" y="(\d+)"/><a:ext cx="(\d+)" cy="(\d+)"/>""").find(slide2Xml)
            assertTrue("Slide 2 picture must have explicit xfrm", picXfrm != null)
            val picY = picXfrm!!.groupValues[2].toLong()
            val picCy = picXfrm.groupValues[4].toLong()
            val bodyTop = 365760L + 960120L + 182880L
            val slideCy = 6858000L
            val bodyHeight = slideCy - bodyTop - 548640L
            val topPad = picY - bodyTop
            val bottomPad = (bodyTop + bodyHeight) - (picY + picCy)
            assertTrue("Single image should be symmetrically vertically centered (top=$topPad, bottom=$bottomPad)", abs(topPad - bottomPad) <= 2L)

            val notesXml = entries["ppt/notesSlides/notesSlide1.xml"]!!.toString(Charsets.UTF_8)
            assertTrue("Notes slide must define explicit placeholder transforms", notesXml.contains("""<a:off x="685800" y="4114800"/>"""))
        } finally {
            outPptx.delete()
        }
    }

    @Test
    fun wrapTextLines_preservesTableWhitespacePaddingWhenRequested() {
        val tableRow = "Item        Qty     Price"
        val preserved = DocumentImportConverter.wrapTextLines(
            text = tableRow,
            maxWidthPt = 500f,
            preserveWhitespace = true,
            measureWidth = { it.length * 5.5f }
        )
        assertEquals(listOf(tableRow), preserved)

        // And when a padded table line exceeds maxWidth, it wraps without collapsing internal spaces
        val wrapped = DocumentImportConverter.wrapTextLines(
            text = tableRow,
            maxWidthPt = 80f,
            preserveWhitespace = true,
            measureWidth = { it.length * 5.5f }
        )
        assertTrue("Long monospace row should wrap into multiple lines", wrapped.size >= 2)
        assertEquals(tableRow, wrapped.joinToString(""))
    }

    @Test
    fun directNativePageClone_rejectsMismatchedPaperSizeAndCropSoPagesCenterOnChosenSheet() {
        val tempPdf = File.createTempFile("slide_16_9_", ".pdf")
        try {
            PDDocument().use { doc ->
                doc.addPage(PDPage(PDRectangle(960f, 540f)))
                doc.save(tempPdf)
            }
            val bmp = createDummyBitmap()
            val slidePage = PageItem(
                id = "slide_1",
                sourceName = "Deck.pdf",
                originalPageIndex = 0,
                bitmap = bmp,
                pdfFilePath = tempPdf.absolutePath,
                pdfPageWidthPt = 960,
                pdfPageHeightPt = 540
            )
            val a4Config = SheetConfig(
                paperSize = PaperSize.A4,
                layoutMode = LayoutMode.ONE_IN_ONE,
                impositionOrder = ImpositionOrder.SEQUENTIAL,
                drawMargins = false,
                marginPt = 0f,
                showCutLines = false,
                showSheetPageNumbers = false,
                showOriginalBadge = false,
                showPrinterSlug = false,
                showBatesNumbering = false
            )
            val sheets = PdfExporter.composeSheets(listOf(slidePage), a4Config)
            assertFalse(
                "16:9 slide exported onto A4 portrait must NOT bypass sheet centering via raw clone",
                PdfCodeOptimizer.canUseDirectNativePageClone(sheets, a4Config, mapOf(slidePage.id to slidePage))
            )

            // Matching A4 portrait page with no crop SHOULD still use ultra-fast direct clone
            val a4Page = slidePage.copy(id = "a4_1", pdfPageWidthPt = 595, pdfPageHeightPt = 842)
            val a4Sheets = PdfExporter.composeSheets(listOf(a4Page), a4Config)
            assertTrue(
                "Matching 1-Up A4 PDF page should still qualify for fast direct clone",
                PdfCodeOptimizer.canUseDirectNativePageClone(a4Sheets, a4Config, mapOf(a4Page.id to a4Page))
            )

            // Cropped A4 page should route through centered vector sheet imposition
            val croppedA4 = a4Page.copy(cropRect = CropRect(0.1f, 0.1f, 0.9f, 0.9f))
            val croppedSheets = PdfExporter.composeSheets(listOf(croppedA4), a4Config)
            assertFalse(
                "Cropped 1-Up page must route through centered vector imposition to match preview",
                PdfCodeOptimizer.canUseDirectNativePageClone(croppedSheets, a4Config, mapOf(croppedA4.id to croppedA4))
            )
        } finally {
            tempPdf.delete()
        }
    }
}
