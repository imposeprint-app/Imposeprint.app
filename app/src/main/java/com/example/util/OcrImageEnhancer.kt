package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import com.example.model.CropRect
import com.example.model.PdfEditableTextBlock
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class OcrScanMode(val label: String) {
    AUTO_HYBRID("Auto Smart"),
    DEEP_HD("Deep HD"),
    PDF_VECTOR_ONLY("PDF Vector")
}

enum class OcrEngineTier(val label: String) {
    PDF_VECTOR("PDF Vector"),
    MLKIT_HD("HD OCR"),
    MLKIT_ENHANCED_TILED("Deep HD Tiled"),
    MLKIT_ROTATION_RECOVERED("Auto-Rotated OCR"),
    HYBRID_VECTOR_PLUS_OCR("Hybrid Vector + OCR"),
    LOCAL_CONTRAST_FALLBACK("Local Layout")
}

data class OcrRecognitionReport(
    val blocks: List<PdfEditableTextBlock>,
    val engineUsed: OcrEngineTier,
    val avgConfidence: Float,
    val recoveredRotationDeg: Int = 0,
    val enhancementApplied: Boolean = false,
    val tilePassesRun: Int = 1,
    val fullText: String = "",
    val deskewAngleDeg: Float = 0f,
    val binarizationApplied: Boolean = false
)

internal data class NormalizedBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

internal data class OcrTileRegion(
    val leftFrac: Float,
    val topFrac: Float,
    val rightFrac: Float,
    val bottomFrac: Float,
    val touchesInternalTopCut: Boolean = false,
    val touchesInternalBottomCut: Boolean = false,
    val touchesInternalLeftCut: Boolean = false,
    val touchesInternalRightCut: Boolean = false
) {
    val widthFrac: Float get() = (rightFrac - leftFrac).coerceAtLeast(0.01f)
    val heightFrac: Float get() = (bottomFrac - topFrac).coerceAtLeast(0.01f)
}

internal data class OcrCandidateLine(
    val text: String,
    val nLeft: Float,
    val nTop: Float,
    val nRight: Float,
    val nBottom: Float,
    val confidence: Float,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isSerif: Boolean = false,
    val fontSizePt: Float = 0f,
    val fontName: String? = null,
    val clippedOnInternalEdge: Boolean = false,
    val sourceTag: String = "OCR",
    val rotationDegrees: Int = 0
)

internal data class OcrPassMetrics(
    val lineCount: Int,
    val alnumCharCount: Int,
    val avgConfidence: Float,
    val garbleRatio: Float,
    val minRelativeLineHeight: Float
)

internal data class RawPdfSpan(
    val text: String,
    val nLeft: Float,
    val nTop: Float,
    val nRight: Float,
    val nBottom: Float,
    val fontSizePt: Float,
    val isBold: Boolean,
    val isItalic: Boolean,
    val isSerif: Boolean,
    val fontName: String?,
    val rotationDegrees: Int = 0
)

object OcrImageEnhancer {

    const val MAX_OCR_DIMENSION_PX = 3072
    const val MIN_SHORT_SIDE_PX = 920

    internal fun computeOptimalPdfOcrDensity(pageWidthPt: Int, pageHeightPt: Int): Float {
        val longEdge = max(pageWidthPt, pageHeightPt).coerceAtLeast(100).toFloat()
        return (2600f / longEdge).coerceIn(2.0f, 3.8f)
    }

    /**
     * Normalizes any Bitmap (HARDWARE, RGB_565, tiny thumbnails, or oversized scans)
     * into a crisp software ARGB_8888 Bitmap sized for strong glyph recognition.
     */
    fun prepareSafeOcrBitmap(
        source: Bitmap,
        maxDimLimit: Int = MAX_OCR_DIMENSION_PX,
        minShortDim: Int = MIN_SHORT_SIDE_PX
    ): Bitmap? {
        if (source.isRecycled || source.width <= 0 || source.height <= 0) return null
        return try {
            val maxDim = max(source.width, source.height)
            val minDim = min(source.width, source.height)
            val scale = when {
                maxDim > maxDimLimit -> maxDimLimit.toFloat() / maxDim.toFloat()
                minDim < minShortDim -> {
                    val upScale = (minShortDim.toFloat() / minDim.toFloat()).coerceAtMost(2.5f)
                    val maxAllowed = maxDimLimit.toFloat() / maxDim.toFloat()
                    min(upScale, maxAllowed).coerceAtLeast(1f)
                }
                else -> 1f
            }
            val targetW = (source.width * scale).roundToInt().coerceAtLeast(64)
            val targetH = (source.height * scale).roundToInt().coerceAtLeast(64)

            val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                source.config == Bitmap.Config.HARDWARE
            val needsCopy = isHardware || source.config != Bitmap.Config.ARGB_8888 || abs(scale - 1f) > 0.01f

            if (!needsCopy) {
                source
            } else {
                val safeSource = if (isHardware || source.config != Bitmap.Config.ARGB_8888) {
                    source.copy(Bitmap.Config.ARGB_8888, false) ?: return null
                } else {
                    source
                }
                if (targetW == safeSource.width && targetH == safeSource.height) {
                    safeSource
                } else {
                    try {
                        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(out)
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                        canvas.drawBitmap(
                            safeSource,
                            null,
                            Rect(0, 0, targetW, targetH),
                            paint
                        )
                        out
                    } finally {
                        if (safeSource !== source && !safeSource.isRecycled) {
                            safeSource.recycle()
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            AppLogger.w("OcrImageEnhancer", "Document image enhancement failed", t)
            null
        }
    }

    /**
     * Fast single-buffer document scan enhancer:
     * 1. Auto-detects dark-mode / inverted slides and normalizes polarity
     * 2. Estimates a smoothed 16x16 local background illumination field to erase camera shadows & warm paper tint
     * 3. Applies percentile contrast stretching with dark-ink boost curve
     * 4. Applies a 3x3 unsharp mask to sharpen soft or compressed glyphs
     */
    fun enhanceDocumentBitmap(
        source: Bitmap,
        highContrastBinarize: Boolean = false
    ): Bitmap? {
        if (source.isRecycled || source.width < 16 || source.height < 16) return null
        val w = source.width
        val h = source.height
        val total = w * h
        return try {
            val pixels = IntArray(total)
            source.getPixels(pixels, 0, w, 0, 0, w, h)
            val lum = IntArray(total)

            val sampleHist = IntArray(256)
            var sampleTotal = 0
            for (i in 0 until total) {
                val px = pixels[i]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                val y = (77 * r + 150 * g + 29 * b) shr 8
                lum[i] = y
                if ((i and 7) == 0) {
                    sampleHist[y]++
                    sampleTotal++
                }
            }

            // Detect dark-background / light-ink slides (e.g. terminal screenshots, night-mode PDFs)
            val p20 = percentileFromHistogram(sampleHist, sampleTotal, 0.20f)
            val p85 = percentileFromHistogram(sampleHist, sampleTotal, 0.85f)
            if (p85 < 135 && p20 < 75) {
                for (i in 0 until total) {
                    lum[i] = 255 - lum[i]
                }
            }

            // 16x16 illumination field estimating local bright paper tone per cell
            val gridCols = 16
            val gridRows = 16
            val bgGrid = FloatArray(gridCols * gridRows)
            val cellHist = IntArray(256)
            for (gr in 0 until gridRows) {
                val yStart = (gr * h) / gridRows
                val yEnd = (((gr + 1) * h) / gridRows).coerceAtLeast(yStart + 1)
                val stepY = max(1, (yEnd - yStart) / 14)
                for (gc in 0 until gridCols) {
                    val xStart = (gc * w) / gridCols
                    val xEnd = (((gc + 1) * w) / gridCols).coerceAtLeast(xStart + 1)
                    val stepX = max(1, (xEnd - xStart) / 14)
                    cellHist.fill(0)
                    var cCount = 0
                    var y = yStart
                    while (y < yEnd) {
                        val rowOffset = y * w
                        var x = xStart
                        while (x < xEnd) {
                            cellHist[lum[rowOffset + x]]++
                            cCount++
                            x += stepX
                        }
                        y += stepY
                    }
                    bgGrid[gr * gridCols + gc] =
                        percentileFromHistogram(cellHist, cCount, 0.88f).coerceAtLeast(64).toFloat()
                }
            }

            // Smooth the 16x16 illumination grid with 3x3 box pass to prevent tile boundaries
            val smoothedGrid = FloatArray(gridCols * gridRows)
            for (gr in 0 until gridRows) {
                for (gc in 0 until gridCols) {
                    var sum = 0f
                    var cnt = 0
                    for (dy in -1..1) {
                        val ny = (gr + dy).coerceIn(0, gridRows - 1)
                        for (dx in -1..1) {
                            val nx = (gc + dx).coerceIn(0, gridCols - 1)
                            sum += bgGrid[ny * gridCols + nx]
                            cnt++
                        }
                    }
                    smoothedGrid[gr * gridCols + gc] = (sum / cnt).coerceAtLeast(48f)
                }
            }

            // Bilinearly divide out uneven lighting / shadows
            val flattened = IntArray(total)
            val stretchHist = IntArray(256)
            var stretchSamples = 0
            val scaleX = (gridCols - 1).toFloat() / max(1, w - 1)
            val scaleY = (gridRows - 1).toFloat() / max(1, h - 1)

            for (y in 0 until h) {
                val fy = y * scaleY
                val gy0 = fy.toInt().coerceIn(0, gridRows - 1)
                val gy1 = (gy0 + 1).coerceAtMost(gridRows - 1)
                val ty = fy - gy0
                val oneMinusTy = 1f - ty
                val rowOff = y * w

                for (x in 0 until w) {
                    val fx = x * scaleX
                    val gx0 = fx.toInt().coerceIn(0, gridCols - 1)
                    val gx1 = (gx0 + 1).coerceAtMost(gridCols - 1)
                    val tx = fx - gx0

                    val b00 = smoothedGrid[gy0 * gridCols + gx0]
                    val b10 = smoothedGrid[gy0 * gridCols + gx1]
                    val b01 = smoothedGrid[gy1 * gridCols + gx0]
                    val b11 = smoothedGrid[gy1 * gridCols + gx1]
                    val localBg = ((b00 * (1f - tx) + b10 * tx) * oneMinusTy +
                        (b01 * (1f - tx) + b11 * tx) * ty).coerceAtLeast(48f)

                    val idx = rowOff + x
                    val norm = ((lum[idx] * 240f) / localBg).roundToInt().coerceIn(0, 255)
                    flattened[idx] = norm
                    if ((idx and 3) == 0) {
                        stretchHist[norm]++
                        stretchSamples++
                    }
                }
            }

            // Contrast LUT from percentile bounds
            val lowBound = percentileFromHistogram(stretchHist, stretchSamples, 0.015f)
            val highBound = percentileFromHistogram(stretchHist, stretchSamples, 0.96f)
                .coerceAtLeast(lowBound + 24)
            val lut = IntArray(256)
            val span = (highBound - lowBound).toFloat().coerceAtLeast(16f)
            for (v in 0..255) {
                val norm = ((v - lowBound) / span).coerceIn(0f, 1f)
                val mapped = if (highContrastBinarize) {
                    when {
                        norm < 0.56f -> (norm * 0.25f).pow(1.4f)
                        norm > 0.78f -> 1f
                        else -> ((norm - 0.56f) / 0.22f).coerceIn(0f, 1f)
                    }
                } else {
                    // Slight ink darkening in midtones keeps faint hairlines readable
                    norm.pow(1.18f)
                }
                lut[v] = (mapped * 255f).roundToInt().coerceIn(0, 255)
            }

            for (i in 0 until total) {
                flattened[i] = lut[flattened[i]]
            }

            // 3x3 Unsharp mask convolution & pack into ARGB_8888 buffer (reusing dead input pixels buffer)
            val outPixels = pixels
            for (y in 0 until h) {
                val rowOff = y * w
                if (y == 0 || y == h - 1) {
                    for (x in 0 until w) {
                        val v = flattened[rowOff + x]
                        outPixels[rowOff + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
                    }
                } else {
                    outPixels[rowOff] = (0xFF shl 24) or (flattened[rowOff] shl 16) or (flattened[rowOff] shl 8) or flattened[rowOff]
                    for (x in 1 until w - 1) {
                        val idx = rowOff + x
                        val center = flattened[idx]
                        val avgNeighbors = (flattened[idx - 1] + flattened[idx + 1] + flattened[idx - w] + flattened[idx + w]) shr 2
                        val sharp = (center + (((center - avgNeighbors) * 3) shr 2)).coerceIn(0, 255)
                        outPixels[idx] = (0xFF shl 24) or (sharp shl 16) or (sharp shl 8) or sharp
                    }
                    val last = rowOff + w - 1
                    val vl = flattened[last]
                    outPixels[last] = (0xFF shl 24) or (vl shl 16) or (vl shl 8) or vl
                }
            }

            Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
        } catch (t: Throwable) {
            AppLogger.w("OcrImageEnhancer", "Document bitmap enhancement failed", t)
            null
        }
    }

    private fun percentileFromHistogram(hist: IntArray, total: Int, fraction: Float): Int {
        if (total <= 0) return 128
        val target = (total * fraction.coerceIn(0f, 1f)).roundToInt().coerceIn(1, total)
        var acc = 0
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= target) return i
        }
        return 255
    }

    /**
     * Generates overlapping high-resolution strip or column tiles so ML Kit's internal
     * neural detector sees higher effective pixel density per character on dense pages.
     */
    internal fun createOverlappingBandTiles(width: Int, height: Int, denseMode: Boolean): List<OcrTileRegion> {
        if (width <= 0 || height <= 0) return emptyList()
        val aspect = width.toFloat() / height.toFloat()
        return when {
            aspect > 1.18f -> {
                // Wide 2-page spread or landscape sheet -> left & right overlapping panels
                listOf(
                    OcrTileRegion(0f, 0f, 0.56f, 1f, touchesInternalRightCut = true),
                    OcrTileRegion(0.44f, 0f, 1f, 1f, touchesInternalLeftCut = true)
                )
            }
            denseMode || height > (width * 1.28f) -> {
                // Tall / dense portrait document -> 3 overlapping horizontal bands
                listOf(
                    OcrTileRegion(0f, 0f, 1f, 0.42f, touchesInternalBottomCut = true),
                    OcrTileRegion(0f, 0.30f, 1f, 0.72f, touchesInternalTopCut = true, touchesInternalBottomCut = true),
                    OcrTileRegion(0f, 0.58f, 1f, 1f, touchesInternalTopCut = true)
                )
            }
            else -> {
                // Standard aspect -> 2 overlapping top/bottom halves
                listOf(
                    OcrTileRegion(0f, 0f, 1f, 0.56f, touchesInternalBottomCut = true),
                    OcrTileRegion(0f, 0.44f, 1f, 1f, touchesInternalTopCut = true)
                )
            }
        }
    }

    internal fun cropBitmapToTile(source: Bitmap, tile: OcrTileRegion): Bitmap? {
        if (source.isRecycled) return null
        val w = source.width
        val h = source.height
        if (w < 32 || h < 32) return null
        val left = (tile.leftFrac * w).roundToInt().coerceIn(0, max(0, w - 32))
        val top = (tile.topFrac * h).roundToInt().coerceIn(0, max(0, h - 32))
        val right = (tile.rightFrac * w).roundToInt().coerceIn(left + 32, w)
        val bottom = (tile.bottomFrac * h).roundToInt().coerceIn(top + 32, h)
        return try {
            Bitmap.createBitmap(source, left, top, right - left, bottom - top)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Transforms a normalized bounding box detected in a clockwise-rotated image back into
     * the upright 0° image coordinate frame.
     */
    internal fun inverseRotateNormalizedBox(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        appliedRotationDegrees: Int
    ): NormalizedBox {
        val rot = ((appliedRotationDegrees % 360) + 360) % 360
        val (l, t, r, b) = when (rot) {
            90 -> listOf(top, 1f - right, bottom, 1f - left)
            180 -> listOf(1f - right, 1f - bottom, 1f - left, 1f - top)
            270 -> listOf(1f - bottom, left, 1f - top, right)
            else -> listOf(left, top, right, bottom)
        }
        val safeL = min(l, r).coerceIn(0f, 1f)
        val safeR = max(l, r).coerceIn(safeL, 1f)
        val safeT = min(t, b).coerceIn(0f, 1f)
        val safeB = max(t, b).coerceIn(safeT, 1f)
        return NormalizedBox(safeL, safeT, safeR, safeB)
    }

    /**
     * Maps a normalized box in uncropped/unrotated PDF page coordinates through PageItem rotation
     * and cropRect into the effectiveBitmap normalized space. Returns null if cropped outside viewport.
     */
    internal fun remapNormalizedBox(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        pageRotationDegrees: Int,
        cropRect: CropRect?
    ): NormalizedBox? {
        val rot = ((pageRotationDegrees % 360) + 360) % 360
        val (rl, rt, rr, rb) = when (rot) {
            90 -> listOf(1f - bottom, left, 1f - top, right)
            180 -> listOf(1f - right, 1f - bottom, 1f - left, 1f - top)
            270 -> listOf(top, 1f - right, bottom, 1f - left)
            else -> listOf(left, top, right, bottom)
        }
        var nL = min(rl, rr).coerceIn(0f, 1f)
        var nR = max(rl, rr).coerceIn(0f, 1f)
        var nT = min(rt, rb).coerceIn(0f, 1f)
        var nB = max(rt, rb).coerceIn(0f, 1f)

        if (cropRect != null && !cropRect.isFull) {
            if (nR <= cropRect.left || nL >= cropRect.right || nB <= cropRect.top || nT >= cropRect.bottom) {
                return null
            }
            nL = ((max(nL, cropRect.left) - cropRect.left) / cropRect.widthFrac).coerceIn(0f, 1f)
            nR = ((min(nR, cropRect.right) - cropRect.left) / cropRect.widthFrac).coerceIn(nL, 1f)
            nT = ((max(nT, cropRect.top) - cropRect.top) / cropRect.heightFrac).coerceIn(0f, 1f)
            nB = ((min(nB, cropRect.bottom) - cropRect.top) / cropRect.heightFrac).coerceIn(nT, 1f)
        }

        if (nR - nL <= 0.002f || nB - nT <= 0.002f) return null
        return NormalizedBox(nL, nT, nR, nB)
    }

    internal fun evaluateOcrPass(lines: List<OcrCandidateLine>): OcrPassMetrics {
        if (lines.isEmpty()) {
            return OcrPassMetrics(0, 0, 0f, 1f, 1f)
        }
        var alnum = 0
        var confWeightedSum = 0f
        var charWeightSum = 0
        var suspiciousCount = 0
        var minH = 1f

        for (line in lines) {
            val clean = line.text.trim()
            val len = clean.length.coerceAtLeast(1)
            var lineAlnum = 0
            for (ch in clean) {
                if (ch.isLetterOrDigit()) lineAlnum++
            }
            alnum += lineAlnum
            confWeightedSum += line.confidence.coerceIn(0f, 1f) * len
            charWeightSum += len
            if (lineAlnum == 0 || (len <= 2 && line.confidence < 0.7f)) {
                suspiciousCount++
            }
            val h = (line.nBottom - line.nTop).coerceAtLeast(0.002f)
            if (h < minH) minH = h
        }
        val avgConf = if (charWeightSum > 0) confWeightedSum / charWeightSum else 0f
        val garble = suspiciousCount.toFloat() / lines.size.toFloat()
        return OcrPassMetrics(
            lineCount = lines.size,
            alnumCharCount = alnum,
            avgConfidence = avgConf,
            garbleRatio = garble,
            minRelativeLineHeight = minH
        )
    }

    internal fun isReadableUnicodeYield(spans: List<RawPdfSpan>): Boolean {
        if (spans.isEmpty()) return false
        var totalNonSpace = 0
        var replacementOrPrivate = 0
        var readableCount = 0
        for (span in spans) {
            for (ch in span.text) {
                if (ch.isWhitespace()) continue
                totalNonSpace++
                val code = ch.code
                val isBad = ch == '\uFFFD' ||
                    (code in 0xE000..0xF8FF) ||
                    (code < 0x20)
                if (isBad) {
                    replacementOrPrivate++
                } else if (ch.isLetterOrDigit() || ch in ".,;:!?()[]/-+%$&@'\"") {
                    readableCount++
                }
            }
        }
        if (totalNonSpace == 0) return false
        val badRatio = replacementOrPrivate.toFloat() / totalNonSpace.toFloat()
        val readableRatio = readableCount.toFloat() / totalNonSpace.toFloat()
        return badRatio < 0.18f && readableRatio >= 0.45f
    }

    /**
     * Coalesces fragmented PDFBox character/word chunks on shared baselines into clean,
     * editable visual lines while preserving multi-column splits and font styling.
     */
    internal fun coalescePdfSpans(spans: List<RawPdfSpan>): List<OcrCandidateLine> {
        if (spans.isEmpty()) return emptyList()
        val sorted = spans.sortedWith(
            compareBy<RawPdfSpan>(
                { ((it.nTop + it.nBottom) * 0.5f * 160f).roundToInt() },
                { it.nLeft }
            )
        )

        val groups = mutableListOf<MutableList<RawPdfSpan>>()
        for (span in sorted) {
            val clean = span.text.trim()
            if (clean.isEmpty()) continue
            val spanCenterY = (span.nTop + span.nBottom) * 0.5f
            val spanH = (span.nBottom - span.nTop).coerceAtLeast(0.006f)

            // Search recent active groups so multi-column PDFs with slight vertical baseline jitter still coalesce cleanly
            val matchingGroup = groups.asReversed().take(6).firstOrNull { candidateGroup ->
                val tail = candidateGroup.last()
                val tailCenterY = (tail.nTop + tail.nBottom) * 0.5f
                val tailH = (tail.nBottom - tail.nTop).coerceAtLeast(0.006f)
                val minH = min(spanH, tailH)
                val sameBaseline = abs(spanCenterY - tailCenterY) <= minH * 0.55f
                val gap = span.nLeft - tail.nRight
                val approxCharW = (tailH * 0.65f).coerceIn(0.004f, 0.025f)
                val sameLineSegment = gap in (-approxCharW * 0.8f)..(approxCharW * 2.8f).coerceAtMost(0.055f)
                val compatibleSize = max(span.fontSizePt, tail.fontSizePt) /
                    min(span.fontSizePt, tail.fontSizePt).coerceAtLeast(1f) <= 1.38f
                sameBaseline && sameLineSegment && compatibleSize
            }

            if (matchingGroup != null) {
                matchingGroup.add(span)
            } else {
                groups.add(mutableListOf(span))
            }
        }

        return groups.mapNotNull { rawGroup ->
            if (rawGroup.isEmpty()) return@mapNotNull null
            val group = if (rawGroup.size > 1) rawGroup.sortedBy { it.nLeft } else rawGroup
            val sb = StringBuilder()
            var nL = 1f
            var nT = 1f
            var nR = 0f
            var nB = 0f
            var fontSizeWeighted = 0f
            var charSum = 0
            var boldChars = 0
            var italicChars = 0
            var serifChars = 0
            var primaryFont: String? = null

            for ((idx, item) in group.withIndex()) {
                val t = item.text.trim()
                if (t.isEmpty()) continue
                if (idx > 0 && sb.isNotEmpty()) {
                    val prev = group[idx - 1]
                    val gap = item.nLeft - prev.nRight
                    val avgH = ((prev.nBottom - prev.nTop) + (item.nBottom - item.nTop)) * 0.5f
                    if (gap > avgH * 0.18f && !sb.endsWith(" ")) {
                        sb.append(' ')
                    }
                }
                sb.append(t)
                nL = min(nL, item.nLeft)
                nT = min(nT, item.nTop)
                nR = max(nR, item.nRight)
                nB = max(nB, item.nBottom)
                val len = t.length
                fontSizeWeighted += item.fontSizePt * len
                charSum += len
                if (item.isBold) boldChars += len
                if (item.isItalic) italicChars += len
                if (item.isSerif) serifChars += len
                if (primaryFont == null && !item.fontName.isNullOrBlank()) {
                    primaryFont = item.fontName
                }
            }

            val mergedText = sb.toString().trim()
            if (mergedText.isEmpty() || charSum == 0) return@mapNotNull null
            OcrCandidateLine(
                text = mergedText,
                nLeft = nL.coerceIn(0f, 1f),
                nTop = nT.coerceIn(0f, 1f),
                nRight = nR.coerceIn(nL, 1f),
                nBottom = nB.coerceIn(nT, 1f),
                confidence = 0.99f,
                isBold = boldChars >= (charSum * 0.5f),
                isItalic = italicChars >= (charSum * 0.5f),
                isSerif = serifChars >= (charSum * 0.5f),
                fontSizePt = (fontSizeWeighted / charSum).coerceIn(4f, 120f),
                fontName = primaryFont,
                sourceTag = "PDF Vector",
                rotationDegrees = group.first().rotationDegrees
            )
        }
    }

    /**
     * Fuses candidate lines across multiple OCR passes (Raw, Shadow-Flattened, Overlapping Tiles, Vector)
     * by eliminating edge-clipped duplicates and keeping the highest-confidence, cleanest recognition per region,
     * then ordering lines naturally (with automatic 2-column reading-order detection).
     */
    internal fun fuseOcrCandidateLines(candidates: List<OcrCandidateLine>): List<OcrCandidateLine> {
        if (candidates.isEmpty()) return emptyList()

        val scored = candidates.mapNotNull { c ->
            val cleaned = cleanOcrLineText(c.text)
            if (cleaned.isEmpty()) return@mapNotNull null
            val alnum = cleaned.count { it.isLetterOrDigit() }
            if (alnum == 0 && c.confidence < 0.72f) return@mapNotNull null

            val cleanWordRatio = alnum.toFloat() / cleaned.length.coerceAtLeast(1)
            val edgePenalty = if (c.clippedOnInternalEdge) 0.28f else 0f
            val lengthBonus = (cleaned.length.coerceAtMost(48) / 48f) * 0.12f
            val score = c.confidence + (cleanWordRatio * 0.18f) + lengthBonus - edgePenalty
            c.copy(text = cleaned) to score
        }.sortedByDescending { it.second }

        val accepted = mutableListOf<Pair<OcrCandidateLine, Float>>()
        for ((cand, score) in scored) {
            var suppressed = false
            for (i in accepted.indices) {
                val (existing, existingScore) = accepted[i]
                if (areSameLineRegion(existing, cand)) {
                    // Replace only if new candidate has significantly more readable chars and comparable confidence
                    val existingAlnum = existing.text.count { it.isLetterOrDigit() }
                    val candAlnum = cand.text.count { it.isLetterOrDigit() }
                    val muchBetterYield = !cand.clippedOnInternalEdge &&
                        candAlnum > existingAlnum + 3 &&
                        cand.confidence >= existing.confidence - 0.08f &&
                        score >= existingScore - 0.12f
                    if (muchBetterYield) {
                        accepted[i] = cand to score
                    }
                    suppressed = true
                    break
                }
            }
            if (!suppressed) {
                accepted.add(cand to score)
            }
        }

        val fused = accepted.map { it.first }
        return sortReadingOrder(fused)
    }

    private fun areSameLineRegion(a: OcrCandidateLine, b: OcrCandidateLine): Boolean {
        val overlapL = max(a.nLeft, b.nLeft)
        val overlapR = min(a.nRight, b.nRight)
        val overlapT = max(a.nTop, b.nTop)
        val overlapB = min(a.nBottom, b.nBottom)
        if (overlapR <= overlapL || overlapB <= overlapT) return false

        val interW = overlapR - overlapL
        val interH = overlapB - overlapT
        val minH = min(a.nBottom - a.nTop, b.nBottom - b.nTop).coerceAtLeast(0.002f)
        val minW = min(a.nRight - a.nLeft, b.nRight - b.nLeft).coerceAtLeast(0.002f)

        val yOverlapRatio = interH / minH
        val xOverlapRatio = interW / minW
        if (yOverlapRatio >= 0.48f && xOverlapRatio >= 0.42f) return true

        val interArea = interW * interH
        val areaA = (a.nRight - a.nLeft) * (a.nBottom - a.nTop)
        val areaB = (b.nRight - b.nLeft) * (b.nBottom - b.nTop)
        val union = (areaA + areaB - interArea).coerceAtLeast(1e-6f)
        return (interArea / union) >= 0.36f
    }

    internal fun sortReadingOrder(lines: List<OcrCandidateLine>): List<OcrCandidateLine> {
        if (lines.size <= 3) {
            return lines.sortedWith(compareBy({ it.nTop }, { it.nLeft }))
        }
        // Detect clean 2-column page layout so Column 1 reads cleanly before Column 2.
        // Partition exhaustively so lines whose edges land inside the narrow center gutter are never dropped.
        val leftCol = mutableListOf<OcrCandidateLine>()
        val rightCol = mutableListOf<OcrCandidateLine>()
        val spanning = mutableListOf<OcrCandidateLine>()
        var strictLeftCount = 0
        var strictRightCount = 0
        for (line in lines) {
            when {
                line.nRight <= 0.485f -> {
                    leftCol.add(line)
                    strictLeftCount++
                }
                line.nLeft >= 0.515f -> {
                    rightCol.add(line)
                    strictRightCount++
                }
                line.nLeft < 0.485f && line.nRight > 0.515f -> {
                    spanning.add(line)
                }
                else -> {
                    val centerX = (line.nLeft + line.nRight) * 0.5f
                    if (centerX < 0.50f) {
                        leftCol.add(line)
                    } else {
                        rightCol.add(line)
                    }
                }
            }
        }

        val isTwoColumn = strictLeftCount >= 4 && strictRightCount >= 4 && spanning.size <= (lines.size / 3)
        if (isTwoColumn) {
            val colStartTop = minOf(leftCol.minOf { it.nTop }, rightCol.minOf { it.nTop })
            val headerSpans = spanning.filter { it.nTop < colStartTop }
                .sortedWith(compareBy({ it.nTop }, { it.nLeft }))
            val footerSpans = spanning.filter { it.nTop >= colStartTop }
                .sortedWith(compareBy({ it.nTop }, { it.nLeft }))
            return headerSpans +
                leftCol.sortedWith(compareBy({ it.nTop }, { it.nLeft })) +
                rightCol.sortedWith(compareBy({ it.nTop }, { it.nLeft })) +
                footerSpans
        }

        // Quantize row baseline into thin horizontal buckets so left-to-right columns on same line align
        return lines.sortedWith(
            compareBy<OcrCandidateLine>(
                { (((it.nTop + it.nBottom) * 0.5f) * 90f).roundToInt() },
                { it.nLeft }
            )
        )
    }

    private fun cleanOcrLineText(raw: String): String {
        val collapsed = raw.trim().replace(Regex("\\s{2,}"), " ")
        return collapsed
    }

    internal fun formatRecognizedTextParagraphs(blocks: List<PdfEditableTextBlock>): String {
        if (blocks.isEmpty()) return ""
        val sb = StringBuilder()
        for (i in blocks.indices) {
            val curr = blocks[i]
            if (i > 0) {
                val prev = blocks[i - 1]
                val lineH = (prev.normalizedBottom - prev.normalizedTop).coerceAtLeast(0.012f)
                val vGap = curr.normalizedTop - prev.normalizedBottom
                val isColumnJump = curr.normalizedTop < prev.normalizedTop - 0.1f
                if (isColumnJump || vGap > lineH * 1.15f) {
                    sb.append("\n\n")
                } else {
                    sb.append("\n")
                }
            }
            sb.append(curr.text)
        }
        return sb.toString()
    }
}
