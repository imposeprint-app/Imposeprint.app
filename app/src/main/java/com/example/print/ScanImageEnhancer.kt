package com.example.print

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import com.example.util.AppLogger
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class ScanEnhancementResult(
    val deskewAngleDegrees: Float = 0f,
    val trimmedMargins: Boolean = false,
    val enhancedPaperWhite: Boolean = false
) {
    fun toSummaryLabel(): String {
        val parts = mutableListOf<String>()
        if (abs(deskewAngleDegrees) >= 0.35f) {
            parts.add("Deskewed ${"%.1f".format(abs(deskewAngleDegrees))}°")
        }
        if (trimmedMargins) {
            parts.add("Margins cleaned")
        }
        if (enhancedPaperWhite) {
            parts.add("Contrast boosted")
        }
        return parts.joinToString(" • ")
    }
}

internal data class NormalizedBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val isTrimmed: Boolean get() = left > 0.012f || top > 0.012f || right < 0.988f || bottom < 0.988f
}

/**
 * Pure Kotlin / Android Bitmap post-processor for Wi-Fi Printer Scans (eSCL / AirScan).
 *
 * Performs three fast, non-destructive document-cleanup stages right after a flatbed or ADF scan:
 * 1. Auto-Deskew via horizontal projection profile variance maximization (-6° to +6°).
 * 2. Flatbed Lid Shadow & Excessive Margin Cleanup (removes dark scanner edges & trims dead borders
 *    while preserving a balanced document margin).
 * 3. Gentle Paper White-Point Normalization (brightens gray scan backgrounds without clipping photos).
 */
object ScanImageEnhancer {
    private const val TAG = "ScanImageEnhancer"

    fun enhanceScannedFile(file: File): ScanEnhancementResult {
        if (!file.exists() || !file.name.endsWith(".jpg", ignoreCase = true)) {
            return ScanEnhancementResult()
        }
        var working: Bitmap? = null
        try {
            // Decode safely (cap huge >4000px scans only if memory-tight, normally keep full 300-600 DPI)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW < 120 || rawH < 120) return ScanEnhancementResult()

            val sample = if (max(rawW, rawH) > 4200) 2 else 1
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            working = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return ScanEnhancementResult()

            // Step 1: Downsample to ~360px analysis luminance buffer for fast skew estimation
            val analysis1 = downsampleToLuma(working, targetWidth = 360)
            val skewDeg = estimateSkewAngleFromLuma(analysis1.luma, analysis1.width, analysis1.height)
            var appliedDeskew = 0f

            if (abs(skewDeg) >= 0.4f) {
                val rotated = rotateBitmapWhiteFill(working, -skewDeg)
                if (rotated !== working) {
                    working.recycle()
                    working = rotated
                    appliedDeskew = skewDeg
                }
            }

            // Step 2: Detect flatbed shadow borders & excessive outer margins after deskew
            val analysis2 = downsampleToLuma(working, targetWidth = 360)
            val bounds = detectContentBoundsFromLuma(analysis2.luma, analysis2.width, analysis2.height)
            var didTrim = false

            if (bounds.isTrimmed) {
                val cropL = (bounds.left * working.width).roundToInt().coerceIn(0, working.width - 10)
                val cropT = (bounds.top * working.height).roundToInt().coerceIn(0, working.height - 10)
                val cropR = (bounds.right * working.width).roundToInt().coerceIn(cropL + 10, working.width)
                val cropB = (bounds.bottom * working.height).roundToInt().coerceIn(cropT + 10, working.height)
                val cropW = cropR - cropL
                val cropH = cropB - cropT
                if (cropW >= (working.width * 0.50f).toInt() && cropH >= (working.height * 0.50f).toInt()) {
                    val cropped = Bitmap.createBitmap(working, cropL, cropT, cropW, cropH)
                    if (cropped !== working) {
                        working.recycle()
                        working = cropped
                        didTrim = true
                    }
                }
            }

            // Step 3: Gentle paper white-point cleanup if background looks gray/dingy (185..238)
            val bgWhite = estimatePaperWhiteLuma(analysis2.luma)
            var didWhiten = false
            if (bgWhite in 182..238) {
                val polished = normalizePaperWhite(working, bgWhite)
                if (polished !== working) {
                    working.recycle()
                    working = polished
                    didWhiten = true
                }
            }

            if (appliedDeskew != 0f || didTrim || didWhiten) {
                val tmp = File(file.parentFile, "${file.name}.clean.tmp")
                FileOutputStream(tmp).use { out ->
                    working.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                if (tmp.exists() && tmp.length() > 1024L) {
                    if (!tmp.renameTo(file)) {
                        tmp.copyTo(file, overwrite = true)
                        tmp.delete()
                    }
                }
            }

            return ScanEnhancementResult(
                deskewAngleDegrees = appliedDeskew,
                trimmedMargins = didTrim,
                enhancedPaperWhite = didWhiten
            )
        } catch (t: Throwable) {
            AppLogger.w(TAG, "Scan image enhancement skipped: ${t.localizedMessage}")
            return ScanEnhancementResult()
        } finally {
            try {
                working?.recycle()
            } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("ScanImageEnhancer", "Ignored Throwable", ignoredEx) }
        }
    }

    private data class LumaBuffer(val luma: IntArray, val width: Int, val height: Int)

    private fun downsampleToLuma(src: Bitmap, targetWidth: Int): LumaBuffer {
        val w = min(src.width, targetWidth).coerceAtLeast(32)
        val h = ((src.height.toFloat() / src.width.toFloat()) * w).roundToInt().coerceAtLeast(32)
        val scaled = if (src.width == w && src.height == h) src else Bitmap.createScaledBitmap(src, w, h, true)
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== src) scaled.recycle()

        val luma = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            luma[i] = (77 * r + 150 * g + 29 * b) shr 8
        }
        return LumaBuffer(luma, w, h)
    }

    /**
     * Estimates document tilt angle in degrees (-6.0°..+6.0°) using horizontal projection profile
     * variance maximization over foreground ink pixels.
     *
     * Positive returned angle means the page content is tilted clockwise (so rotate by `-angle`
     * to straighten it horizontally).
     */
    internal fun estimateSkewAngleFromLuma(luma: IntArray, width: Int, height: Int): Float {
        if (width < 40 || height < 40 || luma.size < width * height) return 0f

        // Ignore outer 8% perimeter so scanner lid borders never bias skew detection
        val xStart = (width * 0.08f).toInt()
        val xEnd = (width * 0.92f).toInt()
        val yStart = (height * 0.08f).toInt()
        val yEnd = (height * 0.92f).toInt()

        // Adaptive ink threshold relative to paper white
        val paperWhite = estimatePaperWhiteLuma(luma)
        val inkThreshold = (paperWhite - 38).coerceIn(90, 210)

        // Collect foreground ink points (full vertical sampling y+=1 avoids 0-degree even-row aliasing)
        val maxPts = ((xEnd - xStart) / 2 + 2) * (yEnd - yStart)
        val ptsX = IntArray(maxPts)
        val ptsY = IntArray(maxPts)
        var ptCount = 0
        val cx = width / 2f
        val cy = height / 2f

        var y = yStart
        while (y < yEnd) {
            val rowOff = y * width
            var x = xStart
            while (x < xEnd) {
                if (luma[rowOff + x] < inkThreshold && ptCount < ptsX.size) {
                    ptsX[ptCount] = x
                    ptsY[ptCount] = y
                    ptCount++
                }
                x += 2
            }
            y += 1
        }

        // Need enough ink points to estimate skew reliably, and not a solid black/photo image (>45% dark)
        val interiorSamples = ((xEnd - xStart) / 2) * (yEnd - yStart)
        if (ptCount < 80 || ptCount > interiorSamples * 0.45f) return 0f

        fun scoreAngle(angleDeg: Float): Double {
            val rad = -angleDeg * PI / 180.0
            val sinA = sin(rad).toFloat()
            val cosA = cos(rad).toFloat()
            val bins = IntArray(height)
            for (i in 0 until ptCount) {
                val dx = ptsX[i] - cx
                val dy = ptsY[i] - cy
                val projY = (dx * sinA + dy * cosA + cy).roundToInt()
                if (projY in 0 until height) {
                    bins[projY]++
                }
            }
            // Classic Radon / horizontal projection variance: peaks sharply when text lines align horizontally
            var energy = 0.0
            for (r in 0 until height) {
                val v = bins[r].toDouble()
                energy += v * v
            }
            return energy
        }

        val zeroScore = scoreAngle(0f)
        if (zeroScore <= 1.0) return 0f

        var bestAngle = 0f
        var bestScore = zeroScore

        // Coarse sweep: -6.0° to +6.0° in 0.5° increments
        var a = -6.0f
        while (a <= 6.01f) {
            val s = scoreAngle(a)
            if (s > bestScore) {
                bestScore = s
                bestAngle = a
            }
            a += 0.5f
        }

        // Fine sweep around coarse winner: +/- 0.6° in 0.15° increments
        var fine = (bestAngle - 0.6f).coerceAtLeast(-6.5f)
        val fineEnd = (bestAngle + 0.6f).coerceAtMost(6.5f)
        while (fine <= fineEnd + 0.01f) {
            val s = scoreAngle(fine)
            if (s > bestScore) {
                bestScore = s
                bestAngle = fine
            }
            fine += 0.15f
        }

        // Require meaningful improvement (>= 8%) over 0° so straight pages are never nudged
        return if (bestScore >= zeroScore * 1.08 && abs(bestAngle) >= 0.4f) {
            bestAngle
        } else {
            0f
        }
    }

    /**
     * Detects dark flatbed scanner-lid borders and oversized empty margins on a luminance grid,
     * returning clean normalized bounds with a balanced ~2.5% breathing margin around document content.
     */
    internal fun detectContentBoundsFromLuma(luma: IntArray, width: Int, height: Int): NormalizedBounds {
        if (width < 40 || height < 40 || luma.size < width * height) {
            return NormalizedBounds(0f, 0f, 1f, 1f)
        }

        val paperWhite = estimatePaperWhiteLuma(luma)
        val darkLidThresh = 105
        val inkThresh = (paperWhite - 32).coerceIn(95, 215)

        fun rowMeanAndDarkRatio(r: Int, x0: Int, x1: Int): Pair<Int, Float> {
            val off = r * width
            var sum = 0
            var ink = 0
            val count = (x1 - x0).coerceAtLeast(1)
            for (x in x0 until x1) {
                val v = luma[off + x]
                sum += v
                if (v < inkThresh) ink++
            }
            return (sum / count) to (ink.toFloat() / count)
        }

        fun colMeanAndDarkRatio(c: Int, y0: Int, y1: Int): Pair<Int, Float> {
            var sum = 0
            var ink = 0
            val count = (y1 - y0).coerceAtLeast(1)
            for (y in y0 until y1) {
                val v = luma[y * width + c]
                sum += v
                if (v < inkThresh) ink++
            }
            return (sum / count) to (ink.toFloat() / count)
        }

        val maxTrimX = (width * 0.28f).toInt()
        val maxTrimY = (height * 0.28f).toInt()

        // Stage A: Strip continuous dark scanner-lid shadows along the perimeter
        var top = 0
        while (top < maxTrimY) {
            val (mean, _) = rowMeanAndDarkRatio(top, width / 6, (width * 5) / 6)
            if (mean < darkLidThresh) top++ else break
        }
        var bottom = height - 1
        while (bottom > height - 1 - maxTrimY && bottom > top + 20) {
            val (mean, _) = rowMeanAndDarkRatio(bottom, width / 6, (width * 5) / 6)
            if (mean < darkLidThresh) bottom-- else break
        }
        var left = 0
        while (left < maxTrimX) {
            val (mean, _) = colMeanAndDarkRatio(left, height / 6, (height * 5) / 6)
            if (mean < darkLidThresh) left++ else break
        }
        var right = width - 1
        while (right > width - 1 - maxTrimX && right > left + 20) {
            val (mean, _) = colMeanAndDarkRatio(right, height / 6, (height * 5) / 6)
            if (mean < darkLidThresh) right-- else break
        }

        val hadDarkBorder = top > 2 || left > 2 || bottom < height - 3 || right < width - 3

        // Stage B: Trim excessive blank outer white margins (only beyond a generous 5% margin)
        val innerX0 = left + (width * 0.02f).toInt()
        val innerX1 = (right - (width * 0.02f).toInt()).coerceAtLeast(innerX0 + 10)
        val innerY0 = top + (height * 0.02f).toInt()
        val innerY1 = (bottom - (height * 0.02f).toInt()).coerceAtLeast(innerY0 + 10)

        var contentTop = top
        while (contentTop < min(top + maxTrimY, bottom - 20)) {
            val (_, inkRatio) = rowMeanAndDarkRatio(contentTop, innerX0, innerX1)
            if (inkRatio < 0.006f) contentTop++ else break
        }
        var contentBottom = bottom
        while (contentBottom > max(bottom - maxTrimY, contentTop + 20)) {
            val (_, inkRatio) = rowMeanAndDarkRatio(contentBottom, innerX0, innerX1)
            if (inkRatio < 0.006f) contentBottom-- else break
        }
        var contentLeft = left
        while (contentLeft < min(left + maxTrimX, right - 20)) {
            val (_, inkRatio) = colMeanAndDarkRatio(contentLeft, innerY0, innerY1)
            if (inkRatio < 0.006f) contentLeft++ else break
        }
        var contentRight = right
        while (contentRight > max(right - maxTrimX, contentLeft + 20)) {
            val (_, inkRatio) = colMeanAndDarkRatio(contentRight, innerY0, innerY1)
            if (inkRatio < 0.006f) contentRight-- else break
        }

        // Preserve a clean 2.5% breathing margin around detected ink
        val padX = (width * 0.025f).roundToInt()
        val padY = (height * 0.025f).roundToInt()

        val finalL = if (contentLeft - padX > left + (width * 0.04f).toInt()) (contentLeft - padX).coerceAtLeast(left) else left
        val finalT = if (contentTop - padY > top + (height * 0.04f).toInt()) (contentTop - padY).coerceAtLeast(top) else top
        val finalR = if (contentRight + padX < right - (width * 0.04f).toInt()) (contentRight + padX).coerceAtMost(right) else right
        val finalB = if (contentBottom + padY < bottom - (height * 0.04f).toInt()) (contentBottom + padY).coerceAtMost(bottom) else bottom

        // Safety check: if page is nearly blank or over-trimmed, fall back to dark-border-only trim
        val outW = (finalR - finalL + 1).toFloat() / width
        val outH = (finalB - finalT + 1).toFloat() / height
        if (outW < 0.55f || outH < 0.55f) {
            return if (hadDarkBorder) {
                NormalizedBounds(
                    left = (left.toFloat() / width).coerceIn(0f, 0.30f),
                    top = (top.toFloat() / height).coerceIn(0f, 0.30f),
                    right = ((right + 1).toFloat() / width).coerceIn(0.70f, 1f),
                    bottom = ((bottom + 1).toFloat() / height).coerceIn(0.70f, 1f)
                )
            } else {
                NormalizedBounds(0f, 0f, 1f, 1f)
            }
        }

        return NormalizedBounds(
            left = (finalL.toFloat() / width).coerceIn(0f, 0.32f),
            top = (finalT.toFloat() / height).coerceIn(0f, 0.32f),
            right = ((finalR + 1).toFloat() / width).coerceIn(0.68f, 1f),
            bottom = ((finalB + 1).toFloat() / height).coerceIn(0.68f, 1f)
        )
    }

    private fun estimatePaperWhiteLuma(luma: IntArray): Int {
        val hist = IntArray(256)
        for (v in luma) {
            hist[v.coerceIn(0, 255)]++
        }
        val target = (luma.size * 0.85f).toInt()
        var acc = 0
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= target) return i
        }
        return 245
    }

    private fun rotateBitmapWhiteFill(src: Bitmap, degrees: Float): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val matrix = Matrix().apply {
            postRotate(degrees, src.width / 2f, src.height / 2f)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(src, matrix, paint)
        return out
    }

    private fun normalizePaperWhite(src: Bitmap, paperWhite: Int): Bitmap {
        // Stretch paperWhite -> 252 while keeping dark ink anchored near 0
        val scale = (252f / paperWhite.coerceAtLeast(180)).coerceIn(1.03f, 1.32f)
        val translate = -6f * (scale - 1f)
        val cm = ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }
}
