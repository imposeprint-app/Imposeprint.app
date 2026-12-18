package com.example

import com.example.model.CropRect
import com.example.util.DeskewTransform
import com.example.util.DocumentImageProcessor
import com.example.util.OcrCandidateLine
import com.example.util.OcrImageEnhancer
import com.example.util.RawPdfSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

class PdfOcrAndEditHelperTest {

    @Test
    fun testFusePrefersIntactHigherConfidenceOverClippedTileDuplicate() {
        val clippedPass = OcrCandidateLine(
            text = "lnvoice Tota",
            nLeft = 0.10f,
            nTop = 0.39f,
            nRight = 0.45f,
            nBottom = 0.42f,
            confidence = 0.88f,
            clippedOnInternalEdge = true
        )
        val intactMiddleTilePass = OcrCandidateLine(
            text = "Invoice Total: $148.50",
            nLeft = 0.10f,
            nTop = 0.392f,
            nRight = 0.56f,
            nBottom = 0.422f,
            confidence = 0.91f,
            clippedOnInternalEdge = false
        )

        val fused = OcrImageEnhancer.fuseOcrCandidateLines(listOf(clippedPass, intactMiddleTilePass))
        assertEquals(1, fused.size)
        assertEquals("Invoice Total: $148.50", fused.first().text)
    }

    @Test
    fun testInverseRotateNormalizedBoxRecovers90And270Correctly() {
        // Point near top-left in 90 deg CW rotated view corresponds to bottom-left before rotation?
        // Wait: rotating a box at [0.1, 0.2, 0.3, 0.4] CW by 90 deg puts it at:
        // remap(0.1, 0.2, 0.3, 0.4, 90) -> left=0.6, top=0.1, right=0.8, bottom=0.3
        val remapped90 = OcrImageEnhancer.remapNormalizedBox(0.10f, 0.20f, 0.30f, 0.40f, 90, null)!!
        val restored = OcrImageEnhancer.inverseRotateNormalizedBox(
            remapped90.left,
            remapped90.top,
            remapped90.right,
            remapped90.bottom,
            90
        )
        assertEquals(0.10f, restored.left, 0.001f)
        assertEquals(0.20f, restored.top, 0.001f)
        assertEquals(0.30f, restored.right, 0.001f)
        assertEquals(0.40f, restored.bottom, 0.001f)

        val remapped270 = OcrImageEnhancer.remapNormalizedBox(0.15f, 0.25f, 0.45f, 0.65f, 270, null)!!
        val restored270 = OcrImageEnhancer.inverseRotateNormalizedBox(
            remapped270.left,
            remapped270.top,
            remapped270.right,
            remapped270.bottom,
            270
        )
        assertEquals(0.15f, restored270.left, 0.001f)
        assertEquals(0.25f, restored270.top, 0.001f)
        assertEquals(0.45f, restored270.right, 0.001f)
        assertEquals(0.65f, restored270.bottom, 0.001f)
    }

    @Test
    fun testRemapNormalizedBoxClipsAndDropsOutsideCropRect() {
        val crop = CropRect(left = 0.2f, top = 0.2f, right = 0.8f, bottom = 0.8f)

        val outside = OcrImageEnhancer.remapNormalizedBox(0.02f, 0.05f, 0.15f, 0.12f, 0, crop)
        assertNull(outside)

        val centered = OcrImageEnhancer.remapNormalizedBox(0.35f, 0.35f, 0.65f, 0.65f, 0, crop)
        assertNotNull(centered)
        assertEquals(0.25f, centered!!.left, 0.002f)
        assertEquals(0.25f, centered.top, 0.002f)
        assertEquals(0.75f, centered.right, 0.002f)
        assertEquals(0.75f, centered.bottom, 0.002f)
    }

    @Test
    fun testCoalescePdfSpansMergesSameLineAndKeepsColumnsSeparate() {
        val spans = listOf(
            RawPdfSpan("Item", 0.08f, 0.10f, 0.15f, 0.125f, 11f, true, false, false, "Helvetica-Bold"),
            RawPdfSpan("Description", 0.162f, 0.10f, 0.30f, 0.125f, 11f, true, false, false, "Helvetica-Bold"),
            RawPdfSpan("$24.00", 0.78f, 0.10f, 0.88f, 0.125f, 11f, false, false, false, "Helvetica")
        )

        val coalesced = OcrImageEnhancer.coalescePdfSpans(spans)
        assertEquals(2, coalesced.size)
        assertEquals("Item Description", coalesced[0].text)
        assertTrue(coalesced[0].isBold)
        assertEquals("$24.00", coalesced[1].text)
    }

    @Test
    fun testReadableUnicodeFilterRejectsGarbledCmapJunk() {
        val garbled = listOf(
            RawPdfSpan("\uFFFD\uFFFD\uE001\uE002\uFFFD\u0007", 0.1f, 0.1f, 0.5f, 0.13f, 12f, false, false, false, null)
        )
        val clean = listOf(
            RawPdfSpan("Quarterly Balance Sheet 2026", 0.1f, 0.1f, 0.5f, 0.13f, 12f, false, false, false, null)
        )

        assertFalse(OcrImageEnhancer.isReadableUnicodeYield(garbled))
        assertTrue(OcrImageEnhancer.isReadableUnicodeYield(clean))
    }

    @Test
    fun testTwoColumnReadingOrderSortsLeftColumnBeforeRightColumn() {
        val lines = listOf(
            // Left col (4 lines)
            OcrCandidateLine("Left 1", 0.05f, 0.15f, 0.44f, 0.18f, 0.95f),
            OcrCandidateLine("Right 1", 0.55f, 0.15f, 0.92f, 0.18f, 0.95f),
            OcrCandidateLine("Left 2", 0.05f, 0.22f, 0.44f, 0.25f, 0.95f),
            OcrCandidateLine("Right 2", 0.55f, 0.22f, 0.92f, 0.25f, 0.95f),
            OcrCandidateLine("Left 3", 0.05f, 0.29f, 0.44f, 0.32f, 0.95f),
            OcrCandidateLine("Right 3", 0.55f, 0.29f, 0.92f, 0.32f, 0.95f),
            OcrCandidateLine("Left 4", 0.05f, 0.36f, 0.44f, 0.39f, 0.95f),
            OcrCandidateLine("Right 4", 0.55f, 0.36f, 0.92f, 0.39f, 0.95f)
        )

        val ordered = OcrImageEnhancer.sortReadingOrder(lines)
        assertEquals(
            listOf("Left 1", "Left 2", "Left 3", "Left 4", "Right 1", "Right 2", "Right 3", "Right 4"),
            ordered.map { it.text }
        )
    }

    @Test
    fun testComputeOtsuThresholdSeparatesBimodalInkAndPaper() {
        val hist = IntArray(256)
        hist[35] = 2000
        hist[235] = 8000
        val threshold = DocumentImageProcessor.computeOtsuThreshold(hist, 10000)
        assertTrue("Expected threshold cleanly between 35 and 235, got $threshold", threshold in 40..225)
    }

    @Test
    fun testAdaptiveBinarizationHandlesShadowedGradientDocument() {
        val w = 240
        val h = 160
        val lum = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                // Strong shadow across left side (lum ~115) brightening to 245 on right side
                val paperBg = 115 + ((x * 130) / w)
                val inLeftStroke = x in 24..72 && (y in 32..37 || y in 66..71)
                val inRightStroke = x in 150..210 && (y in 32..37 || y in 66..71)
                lum[y * w + x] = when {
                    inLeftStroke -> (paperBg - 68).coerceAtLeast(10)
                    inRightStroke -> (paperBg - 95).coerceAtLeast(10)
                    else -> paperBg
                }
            }
        }

        val mask = DocumentImageProcessor.computeAdaptiveBinaryMask(lum, w, h)
        // Shadowed left ink bar must threshold to ink (0), bright right ink bar to ink (0), blank paper to 255
        assertEquals(0, mask[34 * w + 48])
        assertEquals(0, mask[68 * w + 180])
        assertEquals(255, mask[12 * w + 48])
        assertEquals(255, mask[120 * w + 180])
    }

    @Test
    fun testEstimateSkewFromLuminanceDetectsTiltedLinesAndIgnoresStraight() {
        val w = 320
        val h = 320
        val straightLum = IntArray(w * h) { 245 }
        val tiltedLum = IntArray(w * h) { 245 }

        // Draw straight horizontal text bands -> expected ~0 deg
        for (band in listOf(70, 120, 170, 220, 260)) {
            for (dy in 0..4) {
                for (x in 30..280) {
                    straightLum[(band + dy) * w + x] = 20
                }
            }
        }
        assertEquals(0f, DocumentImageProcessor.estimateSkewFromLuminance(straightLum, w, h), 0.1f)

        // Draw lines tilted clockwise by +6 degrees (dy/dx = tan(+6 deg)) -> correction should be ~ -6 deg
        val slope = tan(Math.toRadians(6.0))
        val cx = w * 0.5
        for (band in listOf(70, 120, 170, 220, 260)) {
            for (x in 30..280) {
                val yCenter = band + ((x - cx) * slope).roundToInt()
                for (dy in 0..4) {
                    val y = yCenter + dy
                    if (y in 10 until h - 10) {
                        tiltedLum[y * w + x] = 20
                    }
                }
            }
        }
        val estimatedCorrection = DocumentImageProcessor.estimateSkewFromLuminance(tiltedLum, w, h)
        assertTrue(
            "Expected negative correction near -6 deg, got $estimatedCorrection",
            abs(estimatedCorrection - (-6.0f)) <= 1.0f
        )
    }

    @Test
    fun testUnskewNormalizedBoxInvertsAffineRotation() {
        val srcW = 1000
        val srcH = 1400
        val angleDeg = -6.0f
        val radAbs = Math.toRadians(abs(angleDeg).toDouble())
        val dstW = (srcW * abs(cos(radAbs)) + srcH * abs(sin(radAbs))).roundToInt()
        val dstH = (srcW * abs(sin(radAbs)) + srcH * abs(cos(radAbs))).roundToInt()
        val transform = DeskewTransform(srcW, srcH, dstW, dstH, angleDeg)

        // Center point [0.45..0.55, 0.45..0.55] rotated around center stays centered around 0.5
        val centerBox = DocumentImageProcessor.unskewNormalizedBox(0.45f, 0.45f, 0.55f, 0.55f, transform)
        assertEquals(0.5f, (centerBox.left + centerBox.right) * 0.5f, 0.01f)
        assertEquals(0.5f, (centerBox.top + centerBox.bottom) * 0.5f, 0.01f)

        // Forward transform of point (200, 300) by angleDeg = -6 deg should invert cleanly back near (0.2, 0.214)
        val fwdRad = Math.toRadians(angleDeg.toDouble())
        val dx = (dstW * 0.5) + ((200.0 - srcW * 0.5) * cos(fwdRad) - (300.0 - srcH * 0.5) * sin(fwdRad))
        val dy = (dstH * 0.5) + ((200.0 - srcW * 0.5) * sin(fwdRad) + (300.0 - srcH * 0.5) * cos(fwdRad))
        val tinyBox = DocumentImageProcessor.unskewNormalizedBox(
            (dx / dstW).toFloat(),
            (dy / dstH).toFloat(),
            ((dx + 4.0) / dstW).toFloat(),
            ((dy + 4.0) / dstH).toFloat(),
            transform
        )
        assertEquals(0.20f, tinyBox.left, 0.01f)
        assertEquals(300f / 1400f, tinyBox.top, 0.01f)
    }

    @Test
    fun testComputeExportTargetLongEdgePxScalesForPrintClarity() {
        val singleUp = com.example.util.PdfRendererHelper.computeExportTargetLongEdgePx(1)
        val twoUp = com.example.util.PdfRendererHelper.computeExportTargetLongEdgePx(2)
        val fourUp = com.example.util.PdfRendererHelper.computeExportTargetLongEdgePx(4)
        val eightUp = com.example.util.PdfRendererHelper.computeExportTargetLongEdgePx(8)

        assertTrue("1-Up export must be print-DPI (>= 2800px), got $singleUp", singleUp >= 2800)
        assertTrue("2-Up export must stay sharp (>= 2000px), got $twoUp", twoUp >= 2000)
        assertTrue(singleUp > twoUp && twoUp > fourUp && fourUp > eightUp)
        assertTrue("8-Up export must stay legible (>= 1200px), got $eightUp", eightUp >= 1200)
    }

    @Test
    fun testSavedPageDraftPreservesPdfPathAndTextEdits() {
        val edit = com.example.model.PdfEditableTextBlock(
            id = "e1",
            text = "Revised Clause",
            normalizedLeft = 0.1f,
            normalizedTop = 0.2f,
            normalizedRight = 0.6f,
            normalizedBottom = 0.25f,
            isBold = true,
            sourceTag = "OCR"
        )
        val draftPage = com.example.model.SavedPageDraft(
            id = "p1",
            sourceName = "Contract.pdf",
            originalPageIndex = 2,
            imageFileName = "page_2_p1.jpg",
            pdfFilePath = "/data/user/0/app/files/drafts/source_0_Contract.pdf",
            pdfPageWidthPt = 612,
            pdfPageHeightPt = 792,
            textEdits = listOf(edit)
        )

        assertEquals("/data/user/0/app/files/drafts/source_0_Contract.pdf", draftPage.pdfFilePath)
        assertEquals(612, draftPage.pdfPageWidthPt)
        assertEquals(792, draftPage.pdfPageHeightPt)
        assertEquals(1, draftPage.textEdits.size)
        assertEquals("Revised Clause", draftPage.textEdits.first().text)
    }
}
