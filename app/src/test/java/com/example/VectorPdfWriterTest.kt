package com.example

import android.graphics.Bitmap
import com.example.model.CropRect
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.SheetConfig
import com.example.util.PdfExporter
import com.example.util.VectorPdfWriter
import com.tom_roush.pdfbox.multipdf.LayerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VectorPdfWriterTest {

    private fun createSampleVectorPdf(pageCount: Int, rotateSecondPage: Boolean = false): File {
        val f = File.createTempFile("src_vector_", ".pdf")
        PDDocument().use { doc ->
            for (i in 0 until pageCount) {
                val page = PDPage(PDRectangle.A4)
                if (rotateSecondPage && i == 1) {
                    page.rotation = 90
                }
                doc.addPage(page)
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.OVERWRITE, true, true).use { cs ->
                    cs.setStrokingColor(0.1f, 0.2f, 0.6f)
                    cs.setLineWidth(2f)
                    cs.addRect(40f, 40f, 515f, 762f)
                    cs.stroke()
                    // Draw a dense vector grid to mimic real vector page artwork
                    for (line in 0 until 20) {
                        val y = 80f + line * 34f
                        cs.moveTo(60f, y)
                        cs.lineTo(535f, y)
                    }
                    cs.stroke()
                }
            }
            doc.save(f)
        }
        return f
    }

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
    fun vectorImposition_preservesSmallFileSizeAndPageGeometry() {
        val srcPdf = createSampleVectorPdf(pageCount = 4, rotateSecondPage = true)
        val outPdf = File.createTempFile("out_vector_2up_", ".pdf")
        try {
            val stubBmp = createDummyBitmap()
            val pages = (0 until 4).map { idx ->
                PageItem(
                    id = "p_$idx",
                    sourceName = "Sample.pdf",
                    originalPageIndex = idx,
                    bitmap = stubBmp,
                    pdfFilePath = srcPdf.absolutePath,
                    pdfPageWidthPt = 595,
                    pdfPageHeightPt = 842,
                    rotationDegrees = if (idx == 2) 90 else 0,
                    cropRect = if (idx == 3) CropRect(0.1f, 0.1f, 0.9f, 0.9f) else null
                )
            }
            val config = SheetConfig(
                layoutMode = LayoutMode.TWO_IN_ONE,
                impositionOrder = ImpositionOrder.SEQUENTIAL,
                documentTitle = "Compact Vector Export",
                showCutLines = true,
                showSheetPageNumbers = false,
                showPrinterSlug = false
            )
            val sheets = PdfExporter.composeSheets(pages, config)
            assertEquals(2, sheets.size)

            val ok = VectorPdfWriter.writeSheetsToPdfFile(
                context = null,
                sheets = sheets,
                config = config,
                outFile = outPdf
            )
            assertTrue("VectorPdfWriter should succeed", ok)
            assertTrue("Output PDF must exist and be non-empty", outPdf.exists() && outPdf.length() > 0L)

            // Verify file size stays ultra-compact (kilobytes, NOT multi-megabyte rasterized bitmaps!)
            assertTrue(
                "Expected compact vector PDF (< 120 KB), got ${outPdf.length()} bytes",
                outPdf.length() < 120_000L
            )

            // Verify PDFBox can read back the output cleanly with exact sheet count & metadata
            PDDocument.load(outPdf).use { resultDoc ->
                assertEquals(2, resultDoc.numberOfPages)
                assertEquals("Compact Vector Export", resultDoc.documentInformation.title)
            }
        } finally {
            srcPdf.delete()
            outPdf.delete()
        }
    }

    @Test
    fun stepAndRepeat_reusesSingleVectorFormXObjectWithoutBloatingSize() {
        val srcPdf = createSampleVectorPdf(pageCount = 1)
        val outPdf = File.createTempFile("out_step_repeat_", ".pdf")
        try {
            val stubBmp = createDummyBitmap()
            val pages = listOf(
                PageItem(
                    id = "card_1",
                    sourceName = "Card.pdf",
                    originalPageIndex = 0,
                    bitmap = stubBmp,
                    pdfFilePath = srcPdf.absolutePath,
                    pdfPageWidthPt = 595,
                    pdfPageHeightPt = 842
                )
            )
            val config = SheetConfig(
                layoutMode = LayoutMode.EIGHT_IN_ONE,
                impositionOrder = ImpositionOrder.STEP_AND_REPEAT,
                showCutLines = true
            )
            val sheets = PdfExporter.composeSheets(pages, config)
            assertEquals(1, sheets.size)
            assertEquals(8, sheets.first().cells.size)

            val ok = VectorPdfWriter.writeSheetsToPdfFile(
                context = null,
                sheets = sheets,
                config = config,
                outFile = outPdf
            )
            assertTrue(ok)
            // Repeating 1 page 8 times should still be tiny (< 60 KB) because the Form XObject is shared!
            assertTrue(
                "Expected deduplicated Step & Repeat vector PDF (< 60 KB), got ${outPdf.length()} bytes",
                outPdf.length() < 60_000L
            )
        } finally {
            srcPdf.delete()
            outPdf.delete()
        }
    }

    @Test
    fun computeFormVisualBounds_handlesRotatedSourcePageAndOffsetCropBox() {
        val srcPdf = File.createTempFile("src_crop_rot_", ".pdf")
        try {
            PDDocument().use { doc ->
                val page = PDPage(PDRectangle(50f, 100f, 400f, 600f))
                page.rotation = 90
                doc.addPage(page)
                doc.save(srcPdf)
            }
            PDDocument.load(srcPdf).use { srcDoc ->
                PDDocument().use { outDoc ->
                    val form = LayerUtility(outDoc).importPageAsForm(srcDoc, 0)
                    val srcRot = srcDoc.getPage(0).rotation
                    val bounds = VectorPdfWriter.computeFormVisualBounds(form, srcRot)
                    val diag = "srcRot=$srcRot bbox=${form.bBox} matrix=${form.matrix} bounds=$bounds"
                    val isQuarterExtra = bounds.extraSourceRotationDeg == 90 || bounds.extraSourceRotationDeg == 270
                    val effectiveW = if (isQuarterExtra) bounds.height else bounds.width
                    val effectiveH = if (isQuarterExtra) bounds.width else bounds.height
                    assertEquals(diag, 600f, effectiveW, 1.0f)
                    assertEquals(diag, 400f, effectiveH, 1.0f)
                }
            }
        } finally {
            srcPdf.delete()
        }
    }
}
