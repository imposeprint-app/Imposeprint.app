package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class DeskewTransform(
    val srcWidth: Int,
    val srcHeight: Int,
    val dstWidth: Int,
    val dstHeight: Int,
    val correctionAngleDeg: Float
)

internal data class PreprocessedOcrResult(
    val deskewedBitmap: Bitmap?,
    val binarizedBitmap: Bitmap?,
    val deskewTransform: DeskewTransform?,
    val binarizationApplied: Boolean
)

/**
 * Native Android Bitmap & pixel-buffer document image processing pipeline providing:
 * 1. Global Otsu + Integral-Image Adaptive Local Thresholding (Binarization)
 * 2. Projection-Profile Variance Deskewing via native Canvas + Matrix affine transform
 * 3. Exact inverse-affine bounding box projection back to original image space
 */
object DocumentImageProcessor {

    private const val MIN_MEANINGFUL_SKEW_DEG = 0.6f
    private const val MAX_DESKEW_SWEEP_DEG = 15.0f

    /**
     * Computes the optimal global binary threshold separating dark foreground ink
     * from bright paper background using Otsu's between-class variance maximization.
     */
    internal fun computeOtsuThreshold(histogram: IntArray, totalPixels: Int): Int {
        if (totalPixels <= 0) return 128
        var totalWeightedSum = 0.0
        for (i in 0..255) {
            totalWeightedSum += i.toDouble() * histogram[i]
        }

        var sumBg = 0.0
        var weightBg = 0
        var maxBetweenVariance = -1.0
        var bestThresholdSum = 0L
        var bestThresholdCount = 0

        for (t in 0..255) {
            weightBg += histogram[t]
            if (weightBg == 0) continue
            val weightFg = totalPixels - weightBg
            if (weightFg == 0) break

            sumBg += t.toDouble() * histogram[t]
            val meanBg = sumBg / weightBg
            val meanFg = (totalWeightedSum - sumBg) / weightFg
            val diff = meanBg - meanFg
            val betweenVariance = weightBg.toDouble() * weightFg.toDouble() * diff * diff
            if (betweenVariance > maxBetweenVariance + 1e-6) {
                maxBetweenVariance = betweenVariance
                bestThresholdSum = t.toLong()
                bestThresholdCount = 1
            } else if (abs(betweenVariance - maxBetweenVariance) <= 1e-6) {
                bestThresholdSum += t
                bestThresholdCount++
            }
        }
        val bestThreshold = if (bestThresholdCount > 0) {
            (bestThresholdSum / bestThresholdCount).toInt()
        } else {
            128
        }
        return bestThreshold.coerceIn(28, 228)
    }

    /**
     * Performs Bradley-style 2D integral-image adaptive thresholding fused with an Otsu
     * global boundary and local-contrast anti-speckle guard to binarize uneven-lighting scans
     * cleanly into 0 (ink) or 255 (paper).
     */
    internal fun computeAdaptiveBinaryMask(
        lum: IntArray,
        width: Int,
        height: Int,
        sensitivity: Float = 0.14f,
        minContrastDelta: Int = 14
    ): IntArray {
        if (width <= 0 || height <= 0) return IntArray(0)
        val totalLong = width.toLong() * height.toLong()
        if (totalLong > Int.MAX_VALUE.toLong()) return IntArray(0)
        val total = totalLong.toInt()
        if (width <= 1 || height <= 1 || lum.size < total) return IntArray(total) { 255 }

        val hist = IntArray(256)
        for (i in 0 until total) {
            hist[lum[i].coerceIn(0, 255)]++
        }
        val otsu = computeOtsuThreshold(hist, total)

        // Build 2D summed-area table (1-indexed dimensions: (width + 1) x (height + 1))
        val stride = width + 1
        val integral = LongArray((height + 1) * stride)
        for (y in 0 until height) {
            var rowAcc = 0L
            val lumRowOff = y * width
            val prevIntOff = y * stride
            val currIntOff = (y + 1) * stride
            for (x in 0 until width) {
                rowAcc += lum[lumRowOff + x].coerceIn(0, 255)
                integral[currIntOff + x + 1] = integral[prevIntOff + x + 1] + rowAcc
            }
        }

        val radius = (min(width, height) / 36).coerceIn(10, 44)
        val factor = (1.0f - sensitivity.coerceIn(0.05f, 0.35f))
        val deepInkFloor = (otsu * 0.45f).roundToInt().coerceIn(16, 62)
        val out = IntArray(total)

        ParallelComputeEngine.forEachParallelStrips(
            totalRows = height,
            minRowsPerStrip = 64
        ) { startY, endY ->
            for (y in startY until endY) {
                val y1 = max(0, y - radius)
                val y2 = min(height - 1, y + radius)
                val rowOff = y * width
                val topOff = y1 * stride
                val botOff = (y2 + 1) * stride
                val winH = (y2 - y1 + 1)

                for (x in 0 until width) {
                    val x1 = max(0, x - radius)
                    val x2 = min(width - 1, x + radius)
                    val area = ((x2 - x1 + 1) * winH).coerceAtLeast(1)
                    val sum = integral[botOff + x2 + 1] -
                        integral[topOff + x2 + 1] -
                        integral[botOff + x1] +
                        integral[topOff + x1]
                    val localMean = (sum / area).toInt()
                    val px = lum[rowOff + x].coerceIn(0, 255)

                    val adaptiveCutoff = (localMean * factor).roundToInt()
                    val strongLocalDrop = (localMean - px) >= minContrastDelta
                    val isInk = (px < adaptiveCutoff && strongLocalDrop) || px < deepInkFloor
                    out[rowOff + x] = if (isInk) 0 else 255
                }
            }
        }
        return out
    }

    /**
     * Converts an Android Bitmap to a crisp binary (black ink on pure white paper) ARGB_8888 Bitmap
     * using native pixel buffers, optional background flattening, Otsu global threshold, and
     * integral-image adaptive local thresholding.
     */
    fun binarizeBitmapNative(
        source: Bitmap,
        sensitivity: Float = 0.14f
    ): Bitmap? {
        if (source.isRecycled || source.width < 16 || source.height < 16) return null
        val w = source.width
        val h = source.height
        val total = w * h
        var softwareCopy: Bitmap? = null
        return try {
            val readable = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                source.config == Bitmap.Config.HARDWARE
            ) {
                source.copy(Bitmap.Config.ARGB_8888, false)?.also { softwareCopy = it } ?: return null
            } else {
                source
            }
            val pixels = IntArray(total)
            readable.getPixels(pixels, 0, w, 0, 0, w, h)
            val lum = IntArray(total)
            ParallelComputeEngine.forEachParallelStrips(totalRows = h, minRowsPerStrip = 64) { startY, endY ->
                val startIdx = startY * w
                val endIdx = endY * w
                for (i in startIdx until endIdx) {
                    val px = pixels[i]
                    val r = (px ushr 16) and 0xFF
                    val g = (px ushr 8) and 0xFF
                    val b = px and 0xFF
                    lum[i] = (77 * r + 150 * g + 29 * b) shr 8
                }
            }

            val sampleHist = IntArray(256)
            var sampleCount = 0
            var idx = 0
            while (idx < total) {
                sampleHist[lum[idx]]++
                sampleCount++
                idx += 8
            }

            // Flip polarity automatically for light-on-dark slides/screens before thresholding
            val darkPct = percentileFromHist(sampleHist, sampleCount, 0.20f)
            val brightPct = percentileFromHist(sampleHist, sampleCount, 0.85f)
            if (brightPct < 135 && darkPct < 75) {
                ParallelComputeEngine.forEachParallelStrips(totalRows = h, minRowsPerStrip = 64) { startY, endY ->
                    val startIdx = startY * w
                    val endIdx = endY * w
                    for (i in startIdx until endIdx) {
                        lum[i] = 255 - lum[i]
                    }
                }
            }

            val binary = computeAdaptiveBinaryMask(lum, w, h, sensitivity = sensitivity)
            ParallelComputeEngine.forEachParallelStrips(totalRows = h, minRowsPerStrip = 64) { startY, endY ->
                val startIdx = startY * w
                val endIdx = endY * w
                for (i in startIdx until endIdx) {
                    pixels[i] = if (binary[i] == 0) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        } catch (t: Throwable) {
            AppLogger.w("DocumentImageProcessor", "Binarization failed", t)
            null
        } finally {
            val copy = softwareCopy
            if (copy != null && !copy.isRecycled) {
                try { copy.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("DocumentImageProcessor", "Ignored Throwable", ignoredEx) }
            }
        }
    }

    /**
     * Estimates the rotation correction angle in degrees [-15..+15] required to level skewed text lines
     * by maximizing the variance of rotated horizontal ink projection profiles.
     */
    internal fun estimateSkewFromLuminance(lum: IntArray, width: Int, height: Int): Float {
        if (width < 32 || height < 32 || lum.size < width * height) return 0f

        val total = width * height
        val hist = IntArray(256)
        for (i in 0 until total) {
            hist[lum[i].coerceIn(0, 255)]++
        }
        val threshold = min(computeOtsuThreshold(hist, total), 210)

        // Collect subsampled active dark ink coordinates so sweeps remain ultra-fast
        val stride = max(1, max(width, height) / 360)
        val inkX = ArrayList<Float>(4096)
        val inkY = ArrayList<Float>(4096)
        val cx = width * 0.5f
        val cy = height * 0.5f

        val marginX = (width * 0.04f).toInt()
        val marginY = (height * 0.04f).toInt()
        var y = marginY
        while (y < height - marginY) {
            val rowOff = y * width
            var x = marginX
            while (x < width - marginX) {
                if (lum[rowOff + x] < threshold) {
                    inkX.add(x - cx)
                    inkY.add(y - cy)
                }
                x += stride
            }
            y += stride
        }

        if (inkX.size < 45 || inkX.size > (total / (stride * stride)) * 0.72f) {
            return 0f
        }

        val numBins = (height / max(2, stride)).coerceIn(80, 420)
        val binScale = numBins.toFloat() / height.toFloat().coerceAtLeast(1f)
        val bins = IntArray(numBins)

        fun scoreAngle(angleDeg: Float): Double {
            bins.fill(0)
            val rad = Math.toRadians(angleDeg.toDouble())
            val sinA = sin(rad).toFloat()
            val cosA = cos(rad).toFloat()
            val halfBins = numBins * 0.5f

            for (i in inkX.indices) {
                val rotY = inkX[i] * sinA + inkY[i] * cosA
                val bin = (rotY * binScale + halfBins).roundToInt()
                if (bin in 0 until numBins) {
                    bins[bin]++
                }
            }
            var sumSq = 0.0
            for (c in bins) {
                if (c > 0) {
                    val d = c.toDouble()
                    sumSq += d * d
                }
            }
            return sumSq
        }

        val zeroScore = scoreAngle(0f)
        var bestCoarseAngle = 0f
        var bestCoarseScore = zeroScore

        var a = -MAX_DESKEW_SWEEP_DEG
        while (a <= MAX_DESKEW_SWEEP_DEG + 0.01f) {
            val s = scoreAngle(a)
            if (s > bestCoarseScore) {
                bestCoarseScore = s
                bestCoarseAngle = a
            }
            a += 1.0f
        }

        var bestFineAngle = bestCoarseAngle
        var bestFineScore = bestCoarseScore
        var fine = (bestCoarseAngle - 1.25f).coerceAtLeast(-MAX_DESKEW_SWEEP_DEG)
        val fineEnd = (bestCoarseAngle + 1.25f).coerceAtMost(MAX_DESKEW_SWEEP_DEG)
        while (fine <= fineEnd + 0.01f) {
            val s = scoreAngle(fine)
            if (s > bestFineScore) {
                bestFineScore = s
                bestFineAngle = fine
            }
            fine += 0.25f
        }

        if (abs(bestFineAngle) < MIN_MEANINGFUL_SKEW_DEG) return 0f
        // Require a clear projection-profile sharpness gain over 0 deg to avoid noisy over-rotation
        if (zeroScore > 0.0 && bestFineScore < zeroScore * 1.03) return 0f
        return bestFineAngle
    }

    fun estimateSkewAngleDegrees(source: Bitmap): Float {
        if (source.isRecycled || source.width < 64 || source.height < 64) return 0f
        val maxSide = max(source.width, source.height)
        val sampleScale = if (maxSide > 420) 420f / maxSide.toFloat() else 1f
        val sw = (source.width * sampleScale).roundToInt()
        val sh = (source.height * sampleScale).roundToInt()
        if (sw < 32 || sh < 32) return 0f

        var downsampled: Bitmap? = null
        var softwareCopy: Bitmap? = null
        return try {
            val readableSource = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                source.config == Bitmap.Config.HARDWARE
            ) {
                source.copy(Bitmap.Config.ARGB_8888, false)?.also { softwareCopy = it } ?: return 0f
            } else {
                source
            }
            val probe = if (sw == readableSource.width && sh == readableSource.height) {
                readableSource
            } else {
                downsampled = Bitmap.createScaledBitmap(readableSource, sw, sh, true)
                downsampled
            }
            val total = sw * sh
            val pixels = IntArray(total)
            probe.getPixels(pixels, 0, sw, 0, 0, sw, sh)
            val lum = IntArray(total)
            for (i in 0 until total) {
                val px = pixels[i]
                lum[i] = (77 * ((px ushr 16) and 0xFF) +
                    150 * ((px ushr 8) and 0xFF) +
                    29 * (px and 0xFF)) shr 8
            }
            estimateSkewFromLuminance(lum, sw, sh)
        } catch (t: Throwable) {
            AppLogger.w("DocumentImageProcessor", "Skew estimation failed", t)
            0f
        } finally {
            if (downsampled != null && downsampled !== source && downsampled !== softwareCopy && !downsampled.isRecycled) {
                try { downsampled.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("DocumentImageProcessor", "Ignored Throwable", ignoredEx) }
            }
            val copy = softwareCopy
            if (copy != null && !copy.isRecycled) {
                try { copy.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("DocumentImageProcessor", "Ignored Throwable", ignoredEx) }
            }
        }
    }

    /**
     * Rotates the Bitmap by [correctionAngleDeg] around its center using native Android Canvas
     * and Matrix, expanding bounds slightly if needed so edge margins are never cropped.
     */
    internal fun deskewBitmapNative(
        source: Bitmap,
        correctionAngleDeg: Float
    ): Pair<Bitmap, DeskewTransform>? {
        if (source.isRecycled || abs(correctionAngleDeg) < MIN_MEANINGFUL_SKEW_DEG) return null
        val srcW = source.width
        val srcH = source.height
        val rad = Math.toRadians(abs(correctionAngleDeg).toDouble())
        val cosA = abs(cos(rad)).toFloat()
        val sinA = abs(sin(rad)).toFloat()
        val dstW = (srcW * cosA + srcH * sinA).roundToInt().coerceIn(srcW, (srcW * 1.35f).roundToInt())
        val dstH = (srcW * sinA + srcH * cosA).roundToInt().coerceIn(srcH, (srcH * 1.35f).roundToInt())

        return try {
            val out = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.WHITE)
            val matrix = Matrix().apply {
                postTranslate(-srcW * 0.5f, -srcH * 0.5f)
                postRotate(correctionAngleDeg)
                postTranslate(dstW * 0.5f, dstH * 0.5f)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(source, matrix, paint)
            out to DeskewTransform(srcW, srcH, dstW, dstH, correctionAngleDeg)
        } catch (t: Throwable) {
            AppLogger.w("DocumentImageProcessor", "Deskew failed", t)
            null
        }
    }

    /**
     * Projects a normalized [0..1] bounding box detected on a deskewed bitmap back into the
     * original unrotated image coordinate frame.
     */
    internal fun unskewNormalizedBox(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        transform: DeskewTransform?
    ): NormalizedBox {
        if (transform == null || abs(transform.correctionAngleDeg) < MIN_MEANINGFUL_SKEW_DEG) {
            return NormalizedBox(
                left.coerceIn(0f, 1f),
                top.coerceIn(0f, 1f),
                right.coerceIn(left.coerceIn(0f, 1f), 1f),
                bottom.coerceIn(top.coerceIn(0f, 1f), 1f)
            )
        }

        val rad = Math.toRadians((-transform.correctionAngleDeg).toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val dstCx = transform.dstWidth * 0.5f
        val dstCy = transform.dstHeight * 0.5f
        val srcCx = transform.srcWidth * 0.5f
        val srcCy = transform.srcHeight * 0.5f
        val invSrcW = 1f / transform.srcWidth.toFloat().coerceAtLeast(1f)
        val invSrcH = 1f / transform.srcHeight.toFloat().coerceAtLeast(1f)

        val cornersX = floatArrayOf(
            left * transform.dstWidth,
            right * transform.dstWidth,
            right * transform.dstWidth,
            left * transform.dstWidth
        )
        val cornersY = floatArrayOf(
            top * transform.dstHeight,
            top * transform.dstHeight,
            bottom * transform.dstHeight,
            bottom * transform.dstHeight
        )

        var minNx = 1f
        var maxNx = 0f
        var minNy = 1f
        var maxNy = 0f

        for (i in 0 until 4) {
            val vx = cornersX[i] - dstCx
            val vy = cornersY[i] - dstCy
            val sx = srcCx + (vx * cosA - vy * sinA)
            val sy = srcCy + (vx * sinA + vy * cosA)
            val nx = (sx * invSrcW).coerceIn(0f, 1f)
            val ny = (sy * invSrcH).coerceIn(0f, 1f)
            if (nx < minNx) minNx = nx
            if (nx > maxNx) maxNx = nx
            if (ny < minNy) minNy = ny
            if (ny > maxNy) maxNy = ny
        }

        val safeL = min(minNx, maxNx).coerceIn(0f, 1f)
        val safeR = max(minNx, maxNx).coerceIn(safeL, 1f)
        val safeT = min(minNy, maxNy).coerceIn(0f, 1f)
        val safeB = max(minNy, maxNy).coerceIn(safeT, 1f)
        return NormalizedBox(safeL, safeT, safeR, safeB)
    }

    /**
     * Runs the document deskew + adaptive binarization pipeline on [source].
     * Caller owns recycling returned bitmaps when they are distinct from [source].
     */
    internal fun preparePreprocessedBitmaps(
        source: Bitmap,
        enableDeskew: Boolean,
        enableBinarize: Boolean
    ): PreprocessedOcrResult {
        val skewCorrection = if (enableDeskew) estimateSkewAngleDegrees(source) else 0f
        val deskewPair = if (abs(skewCorrection) >= MIN_MEANINGFUL_SKEW_DEG) {
            deskewBitmapNative(source, skewCorrection)
        } else {
            null
        }

        val workingSource = deskewPair?.first ?: source
        val binarized = if (enableBinarize) {
            binarizeBitmapNative(workingSource)
        } else {
            null
        }

        return PreprocessedOcrResult(
            deskewedBitmap = deskewPair?.first,
            binarizedBitmap = binarized,
            deskewTransform = deskewPair?.second,
            binarizationApplied = binarized != null
        )
    }

    private fun percentileFromHist(hist: IntArray, total: Int, fraction: Float): Int {
        if (total <= 0) return 128
        val target = (total * fraction.coerceIn(0f, 1f)).roundToInt().coerceIn(1, total)
        var acc = 0
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= target) return i
        }
        return 255
    }
}
