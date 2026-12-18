package com.example

import androidx.activity.BackEventCompat
import com.example.ui.theme.PredictiveBackMath
import com.example.ui.theme.PredictiveBackState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PredictiveBackMotionTest {

    @Test
    fun scaleInterpolatesAndClampsOutOfRangeProgress() {
        assertEquals(1.0f, PredictiveBackMath.computeScale(0f), 0.0001f)
        assertEquals(0.95f, PredictiveBackMath.computeScale(0.5f), 0.0001f)
        assertEquals(0.90f, PredictiveBackMath.computeScale(1f), 0.0001f)
        assertEquals(1.0f, PredictiveBackMath.computeScale(-0.4f), 0.0001f)
        assertEquals(0.90f, PredictiveBackMath.computeScale(2.5f), 0.0001f)
    }

    @Test
    fun reducedMotionLimitsScaleAndDisablesHorizontalShift() {
        assertEquals(0.96f, PredictiveBackMath.computeScale(1f, reducedMotion = true), 0.0001f)
        assertEquals(0f, PredictiveBackMath.computeTranslationXDp(1f, BackEventCompat.EDGE_LEFT, reducedMotion = true), 0.0001f)
    }

    @Test
    fun translationRespectsLeftAndRightSwipeEdges() {
        val leftShift = PredictiveBackMath.computeTranslationXDp(1f, BackEventCompat.EDGE_LEFT)
        val rightShift = PredictiveBackMath.computeTranslationXDp(1f, BackEventCompat.EDGE_RIGHT)
        assertTrue(leftShift > 0f)
        assertTrue(rightShift < 0f)
        assertEquals(-leftShift, rightShift, 0.0001f)
    }

    @Test
    fun predictiveBackStateUpdatesClampsAndResetsCleanly() {
        val state = PredictiveBackState()
        assertFalse(state.isActive)
        state.update(0.6f, BackEventCompat.EDGE_RIGHT)
        assertTrue(state.isActive)
        assertEquals(0.6f, state.progress, 0.0001f)
        assertEquals(BackEventCompat.EDGE_RIGHT, state.swipeEdge)

        state.reset()
        assertFalse(state.isActive)
        assertEquals(0f, state.progress, 0.0001f)
    }

    @Test
    fun deceleratedCurvePivotVerticalTrackingAndScrimBehavePerMaterialSpec() {
        // Decelerated progress should rise quickly near start and plateau cleanly at 1.0
        assertEquals(0f, PredictiveBackMath.easeProgress(0f), 0.0001f)
        assertEquals(1f, PredictiveBackMath.easeProgress(1f), 0.0001f)
        assertTrue(PredictiveBackMath.easeProgress(0.25f) > 0.5f)

        // Opposite-edge transform pivot
        assertTrue(PredictiveBackMath.computeTransformOriginX(BackEventCompat.EDGE_LEFT) > 0.5f)
        assertTrue(PredictiveBackMath.computeTransformOriginX(BackEventCompat.EDGE_RIGHT) < 0.5f)

        // Vertical thumb tracking stays clamped & disables under reduced motion
        val downShift = PredictiveBackMath.computeTranslationYDp(0.5f, 1f, reducedMotion = false)
        val upShift = PredictiveBackMath.computeTranslationYDp(-0.5f, 1f, reducedMotion = false)
        assertTrue(downShift > 0f && downShift <= 18f)
        assertEquals(-downShift, upShift, 0.0001f)
        assertEquals(0f, PredictiveBackMath.computeTranslationYDp(1f, 1f, reducedMotion = true), 0.0001f)

        // Scrim alpha multiplier dims backdrop cleanly as user pulls back
        assertEquals(1f, PredictiveBackMath.computeScrimAlphaMultiplier(0f), 0.0001f)
        assertTrue(PredictiveBackMath.computeScrimAlphaMultiplier(1f) < 0.6f)

        // Commit freezes pose rather than snapping to 0 before dismiss
        val state = PredictiveBackState()
        state.update(0.75f, BackEventCompat.EDGE_LEFT)
        state.markCommitted()
        assertTrue(state.isCommitted)
        assertTrue(state.isActive)
        assertEquals(0.75f, state.visualProgress, 0.0001f)
    }

    @Test
    fun allImageFormatsAreGroupedInOnePlaceWithValidMimeAndExtensions() {
        val imageFormats = com.example.model.ExportFormat.IMAGE_FORMATS
        assertEquals(
            listOf(
                com.example.model.ExportFormat.JPG,
                com.example.model.ExportFormat.PNG,
                com.example.model.ExportFormat.WEBP,
                com.example.model.ExportFormat.BMP,
                com.example.model.ExportFormat.TIFF
            ),
            imageFormats
        )
        imageFormats.forEach { fmt ->
            assertTrue("${fmt.name} should be marked as image format", fmt.isImageFormat)
            assertEquals(com.example.model.ExportFormatCategory.IMAGE, fmt.category)
        }
        assertTrue(com.example.model.ExportFormat.PNG.isLosslessImage)
        assertTrue(com.example.model.ExportFormat.BMP.isLosslessImage)
        assertTrue(com.example.model.ExportFormat.TIFF.isLosslessImage)
        assertFalse(com.example.model.ExportFormat.JPG.isLosslessImage)

        assertEquals(com.example.model.ExportFormat.BMP, com.example.model.ExportFormat.fromFileName("sheet.bmp"))
        assertEquals(com.example.model.ExportFormat.TIFF, com.example.model.ExportFormat.fromFileName("sheet.tif"))
        assertEquals(com.example.model.ExportFormat.TIFF, com.example.model.ExportFormat.fromFileName("sheet.tiff"))
        assertEquals("image/bmp", com.example.model.ExportFormat.getMimeTypeForFileName("sheet.bmp"))
        assertEquals("image/tiff", com.example.model.ExportFormat.getMimeTypeForFileName("sheet.tif"))
    }

    @Test
    fun pureKotlinBmpAndTiffEncodersEmitSpecCompliantHeadersAndPixels() {
        val width = 3
        val height = 2
        // Distinct RGB pixels: Red, Green, Blue on row 0; White, Yellow, Cyan on row 1
        val pixels = intArrayOf(
            0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt(),
            0xFFFFFFFF.toInt(), 0xFFFFFF00.toInt(), 0xFF00FFFF.toInt()
        )

        val bmp = com.example.util.MultiFormatExporter.encodeRgbPixelsToBmp(pixels, width, height, dpi = 300)
        // BMP magic "BM", 54-byte header + 2 rows * 12-byte 4-byte-aligned stride = 78 bytes
        assertEquals('B'.code.toByte(), bmp[0])
        assertEquals('M'.code.toByte(), bmp[1])
        assertEquals(78, bmp.size)
        // Bottom row (row 1) is stored first in bottom-up DIB: first pixel is White (FF, FF, FF)
        assertEquals(0xFF.toByte(), bmp[54])
        assertEquals(0xFF.toByte(), bmp[55])
        assertEquals(0xFF.toByte(), bmp[56])
        // Top row (row 0) starts at offset 54 + 12 = 66: first pixel is Red -> BGR (00, 00, FF)
        assertEquals(0x00.toByte(), bmp[66])
        assertEquals(0x00.toByte(), bmp[67])
        assertEquals(0xFF.toByte(), bmp[68])

        val tiff = com.example.util.MultiFormatExporter.encodeRgbPixelsToTiff(pixels, width, height, dpi = 300)
        // Little-endian Baseline TIFF header: "II", 42, IFD offset 8
        assertEquals('I'.code.toByte(), tiff[0])
        assertEquals('I'.code.toByte(), tiff[1])
        assertEquals(42.toByte(), tiff[2])
        assertEquals(0.toByte(), tiff[3])
        // 180-byte header/IFD/metadata + 3*2*3 = 18 RGB pixel bytes = 198 bytes
        assertEquals(198, tiff.size)
        // Top-down RGB strip starts at offset 180: first pixel is Red -> RGB (FF, 00, 00)
        assertEquals(0xFF.toByte(), tiff[180])
        assertEquals(0x00.toByte(), tiff[181])
        assertEquals(0x00.toByte(), tiff[182])

        // Round-trip decode via pure-Kotlin Baseline TIFF decoder must match original width, height & exact pixels
        val decoded = com.example.util.PdfRendererHelper.decodeBaselineTiffPixels(tiff)
        assertTrue("Baseline TIFF round-trip decode should succeed", decoded != null)
        val (decW, decH, decPixels) = decoded!!
        assertEquals(width, decW)
        assertEquals(height, decH)
        assertEquals(pixels.size, decPixels.size)
        for (i in pixels.indices) {
            assertEquals("Pixel mismatch at index $i", pixels[i], decPixels[i])
        }
    }

    @Test
    fun parallelComputeEngineReusesCachedDispatchersPerConcurrency() {
        val d4First = com.example.util.ParallelComputeEngine.cpuDispatcher(4)
        val d4Second = com.example.util.ParallelComputeEngine.cpuDispatcher(4)
        assertTrue("Expected cached dispatcher instance to be reused", d4First === d4Second)

        val d2First = com.example.util.ParallelComputeEngine.cpuDispatcher(2)
        val d2Second = com.example.util.ParallelComputeEngine.cpuDispatcher(2)
        assertTrue("Expected cached dispatcher instance for concurrency=2 to be reused", d2First === d2Second)
    }
}
