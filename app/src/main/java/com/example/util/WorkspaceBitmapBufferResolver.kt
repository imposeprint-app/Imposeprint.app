package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.example.model.CropRect
import com.example.model.ExportOptions
import com.example.model.PageItem
import com.example.model.normalizeRotationDegrees
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Resolves the highest-fidelity bitmap buffer for any workspace [PageItem] during PDF and
 * multi-format exports, strictly bypassing downscaled UI preview textures (`croppedBitmap` /
 * display-density preview bitmaps) whenever a higher-resolution workspace buffer, untouched
 * source image file, or backing vector PDF is available.
 */
object WorkspaceBitmapBufferResolver {

    const val DEFAULT_PREVIEW_MAX_EDGE_PX = 1600

    enum class BufferSourceKind {
        WORKSPACE_HIGH_RES_BUFFER,
        FULL_RES_SOURCE_IMAGE,
        EXACT_PDF_VECTOR_RASTER,
        WORKSPACE_NATIVE_BITMAP,
        PREVIEW_FALLBACK
    }

    data class ResolvedBitmapBuffer(
        val bitmap: Bitmap,
        val ownedByCaller: Boolean,
        val sourceKind: BufferSourceKind
    ) {
        fun recycleIfOwned() {
            if (ownedByCaller && !bitmap.isRecycled) {
                try {
                    bitmap.recycle()
                } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("WorkspaceBitmapBufferResolver", "Ignored Throwable", ignoredEx) }
            }
        }
    }

    /**
     * Pure strategy selector (Android-free for JVM unit testing) that guarantees export pipelines
     * prefer native high-resolution workspace buffers or exact vector PDF rasterization over
     * downscaled preview textures.
     */
    internal fun selectBestBufferStrategy(
        hasWorkspaceHighResBuffer: Boolean,
        highResLongEdgePx: Int,
        previewLongEdgePx: Int,
        hasSourceImageFile: Boolean,
        hasBackingPdf: Boolean,
        preferVectorPdfRaster: Boolean
    ): BufferSourceKind {
        if (preferVectorPdfRaster && hasBackingPdf) {
            return BufferSourceKind.EXACT_PDF_VECTOR_RASTER
        }
        if (hasWorkspaceHighResBuffer && highResLongEdgePx > 0 && highResLongEdgePx >= previewLongEdgePx) {
            return BufferSourceKind.WORKSPACE_HIGH_RES_BUFFER
        }
        if (hasSourceImageFile) {
            return BufferSourceKind.FULL_RES_SOURCE_IMAGE
        }
        if (hasBackingPdf) {
            return BufferSourceKind.EXACT_PDF_VECTOR_RASTER
        }
        if (previewLongEdgePx > 0) {
            return BufferSourceKind.WORKSPACE_NATIVE_BITMAP
        }
        return BufferSourceKind.PREVIEW_FALLBACK
    }

    /**
     * Computes exact pixel bounds `[left, top, width, height]` inside a high-resolution buffer
     * of size `[srcWidth] x [srcHeight]` for a normalized [cropRect].
     */
    internal fun computeHighResCropPixelRect(
        srcWidth: Int,
        srcHeight: Int,
        cropRect: CropRect?
    ): IntArray {
        val safeW = srcWidth.coerceAtLeast(1)
        val safeH = srcHeight.coerceAtLeast(1)
        val effCrop = cropRect?.takeIf { !it.isFull } ?: return intArrayOf(0, 0, safeW, safeH)
        if (safeW <= 2 || safeH <= 2) return intArrayOf(0, 0, safeW, safeH)

        val left = (effCrop.left * safeW).roundToInt().coerceIn(0, safeW - 2)
        val top = (effCrop.top * safeH).roundToInt().coerceIn(0, safeH - 2)
        val right = (effCrop.right * safeW).roundToInt().coerceIn(left + 2, safeW)
        val bottom = (effCrop.bottom * safeH).roundToInt().coerceIn(top + 2, safeH)
        return intArrayOf(left, top, (right - left).coerceIn(1, safeW - left), (bottom - top).coerceIn(1, safeH - top))
    }

    /**
     * Computes preview-texture pixel dimensions for UI rendering while leaving the full-resolution
     * workspace bitmap buffer untouched for exports.
     */
    internal fun computePreviewTextureDimensions(
        srcWidth: Int,
        srcHeight: Int,
        maxPreviewEdgePx: Int = DEFAULT_PREVIEW_MAX_EDGE_PX
    ): Pair<Int, Int> {
        val safeW = srcWidth.coerceAtLeast(1)
        val safeH = srcHeight.coerceAtLeast(1)
        val cap = maxPreviewEdgePx.coerceAtLeast(256)
        val maxEdge = max(safeW, safeH)
        if (maxEdge <= cap) return safeW to safeH
        val scale = cap.toFloat() / maxEdge.toFloat()
        return Pair(
            (safeW * scale).roundToInt().coerceAtLeast(1),
            (safeH * scale).roundToInt().coerceAtLeast(1)
        )
    }

    /**
     * Determines whether an export Canvas draw call should bypass preview-oriented progressive
     * downscaling and preserve the full high-resolution bitmap buffer directly.
     */
    internal fun shouldBypassPreviewDownscale(
        srcWidth: Int,
        srcHeight: Int,
        targetWidth: Int,
        targetHeight: Int,
        highResolutionMode: Boolean
    ): Boolean {
        if (!highResolutionMode) return false
        val maxSrc = max(srcWidth, srcHeight)
        return maxSrc <= ExportOptions.PDF_HIGH_RES_MAX_LONG_EDGE_PX &&
            (srcWidth >= targetWidth || srcHeight >= targetHeight)
    }

    /**
     * Resolves the freshest workspace [PageItem] state from [workspacePageLookup] while preserving
     * any sheet-cell-specific geometry overrides if the ID matches.
     */
    fun resolveAuthoritativePage(
        pageItem: PageItem,
        workspacePageLookup: Map<String, PageItem>
    ): PageItem {
        val live = workspacePageLookup[pageItem.id] ?: return pageItem
        if (live === pageItem) return live
        return if (live.rotationDegrees == pageItem.rotationDegrees && live.cropRect == pageItem.cropRect) {
            live
        } else {
            pageItem.copy(
                highResBitmap = pageItem.highResBitmap ?: live.highResBitmap,
                sourceImagePath = pageItem.sourceImagePath ?: live.sourceImagePath,
                pdfFilePath = pageItem.pdfFilePath ?: live.pdfFilePath
            )
        }
    }

    /**
     * Returns the true oriented (rotated + cropped) visual dimensions of [pageItem] using the
     * highest-resolution workspace buffer or PDF page box so layout aspect math never drifts
     * due to preview texture rounding.
     */
    fun resolveOrientedAspectDimensions(
        pageItem: PageItem,
        workspacePageLookup: Map<String, PageItem> = emptyMap()
    ): Pair<Float, Float> {
        val page = resolveAuthoritativePage(pageItem, workspacePageLookup)
        val rot = normalizeRotationDegrees(page.rotationDegrees)
        val baseBmp = page.exportBaseBitmap
        val rawW: Float
        val rawH: Float
        if (!baseBmp.isRecycled && baseBmp.width > 0 && baseBmp.height > 0) {
            rawW = baseBmp.width.toFloat()
            rawH = baseBmp.height.toFloat()
        } else if (page.pdfPageWidthPt > 0 && page.pdfPageHeightPt > 0) {
            rawW = page.pdfPageWidthPt.toFloat()
            rawH = page.pdfPageHeightPt.toFloat()
        } else {
            val eff = page.effectiveBitmap
            return eff.width.coerceAtLeast(1).toFloat() to eff.height.coerceAtLeast(1).toFloat()
        }
        val orientedW = if (rot == 90 || rot == 270) rawH else rawW
        val orientedH = if (rot == 90 || rot == 270) rawW else rawH
        val effCrop = page.cropRect?.takeIf { !it.isFull }
        val finalW = (orientedW * (effCrop?.widthFrac ?: 1f)).coerceAtLeast(1f)
        val finalH = (orientedH * (effCrop?.heightFrac ?: 1f)).coerceAtLeast(1f)
        return finalW to finalH
    }

    /**
     * Resolves a crisp, export-ready high-resolution bitmap buffer for [pageItem] directly from
     * the workspace state, bypassing downscaled preview textures (`croppedBitmap` / preview
     * bitmaps) whenever a higher-resolution workspace buffer, source image file, or backing
     * vector PDF exists.
     *
     * Callers MUST invoke [ResolvedBitmapBuffer.recycleIfOwned] in a `finally` block.
     */
    fun resolvePageBufferForExport(
        pageItem: PageItem,
        targetWidthPx: Int,
        targetHeightPx: Int,
        highResolutionMode: Boolean = true,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        subCrop: CropRect? = null,
        preferVectorPdfRaster: Boolean = true
    ): ResolvedBitmapBuffer? {
        val page = resolveAuthoritativePage(pageItem, workspacePageLookup)
        if (page.isBlank) return null

        val rot = normalizeRotationDegrees(page.rotationDegrees)
        val combinedCrop = PdfRendererHelper.composeSubCrop(page.cropRect, subCrop).takeIf { !it.isFull }

        val validHighRes = page.highResBitmap?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
        val validPreviewBase = page.bitmap.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
        val highResLongEdge = validHighRes?.let { max(it.width, it.height) } ?: 0
        val previewLongEdge = validPreviewBase?.let { max(it.width, it.height) } ?: 0

        val sourceImageFile = page.sourceImagePath
            ?.takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }

        val backingPdfFile = page.pdfFilePath
            ?.takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }

        val strategy = selectBestBufferStrategy(
            hasWorkspaceHighResBuffer = validHighRes != null,
            highResLongEdgePx = highResLongEdge,
            previewLongEdgePx = previewLongEdge,
            hasSourceImageFile = sourceImageFile != null,
            hasBackingPdf = backingPdfFile != null,
            preferVectorPdfRaster = preferVectorPdfRaster
        )

        // 1. Exact native vector-to-pixel PDF rasterization (when requested for PDF-backed pages)
        if (strategy == BufferSourceKind.EXACT_PDF_VECTOR_RASTER && backingPdfFile != null) {
            val rendered = PdfRendererHelper.renderPdfPageRegionToExactBitmap(
                pdfFile = backingPdfFile,
                pageIndex = page.originalPageIndex,
                targetWidth = targetWidthPx.coerceAtLeast(16),
                targetHeight = targetHeightPx.coerceAtLeast(16),
                rotationDegrees = rot,
                cropRect = combinedCrop
            ) ?: if (subCrop == null || subCrop.isFull) {
                PdfRendererHelper.renderHighResPageBitmapForExport(
                    page = page,
                    maxLongEdgePx = max(targetWidthPx, targetHeightPx).coerceAtLeast(800)
                )
            } else {
                null
            }
            if (rendered != null && !rendered.isRecycled) {
                return ResolvedBitmapBuffer(
                    bitmap = rendered,
                    ownedByCaller = true,
                    sourceKind = BufferSourceKind.EXACT_PDF_VECTOR_RASTER
                )
            }
        }

        // 2. Direct in-memory high-resolution workspace bitmap buffer (bypasses preview texture & croppedBitmap)
        if (validHighRes != null) {
            val extracted = extractOrientedCroppedBuffer(validHighRes, rot, combinedCrop)
            if (extracted != null) {
                return ResolvedBitmapBuffer(
                    bitmap = extracted.first,
                    ownedByCaller = extracted.second,
                    sourceKind = BufferSourceKind.WORKSPACE_HIGH_RES_BUFFER
                )
            }
        }

        // 3. Full-resolution source image file on disk (when highResBitmap was trimmed for memory)
        if (sourceImageFile != null) {
            val maxEdge = ExportOptions.computePdfMaxLongEdgePx(highResolutionMode)
            val decoded = decodeFullResImageFile(sourceImageFile, maxEdge)
            if (decoded != null && !decoded.isRecycled) {
                val extracted = extractOrientedCroppedBuffer(decoded, rot, combinedCrop)
                if (extracted != null) {
                    if (extracted.first !== decoded && !decoded.isRecycled) {
                        try { decoded.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("WorkspaceBitmapBufferResolver", "Ignored Throwable", ignoredEx) }
                    }
                    return ResolvedBitmapBuffer(
                        bitmap = extracted.first,
                        ownedByCaller = true,
                        sourceKind = BufferSourceKind.FULL_RES_SOURCE_IMAGE
                    )
                } else {
                    try { decoded.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("WorkspaceBitmapBufferResolver", "Ignored Throwable", ignoredEx) }
                }
            }
        }

        // 4. Secondary fallback to backing vector PDF if strategy prioritized workspace buffer but it failed
        if (strategy != BufferSourceKind.EXACT_PDF_VECTOR_RASTER && backingPdfFile != null) {
            val rendered = PdfRendererHelper.renderPdfPageRegionToExactBitmap(
                pdfFile = backingPdfFile,
                pageIndex = page.originalPageIndex,
                targetWidth = targetWidthPx.coerceAtLeast(16),
                targetHeight = targetHeightPx.coerceAtLeast(16),
                rotationDegrees = rot,
                cropRect = combinedCrop
            )
            if (rendered != null && !rendered.isRecycled) {
                return ResolvedBitmapBuffer(
                    bitmap = rendered,
                    ownedByCaller = true,
                    sourceKind = BufferSourceKind.EXACT_PDF_VECTOR_RASTER
                )
            }
        }

        // 5. Direct workspace native bitmap (bypassing preview croppedBitmap if present)
        if (validPreviewBase != null) {
            val extracted = extractOrientedCroppedBuffer(validPreviewBase, rot, combinedCrop)
            if (extracted != null) {
                return ResolvedBitmapBuffer(
                    bitmap = extracted.first,
                    ownedByCaller = extracted.second,
                    sourceKind = BufferSourceKind.WORKSPACE_NATIVE_BITMAP
                )
            }
        }

        // 6. Final safety fallback to page.effectiveBitmap
        val eff = page.effectiveBitmap
        if (eff.isRecycled || eff.width <= 0 || eff.height <= 0) return null
        val effSub = subCrop?.takeIf { !it.isFull }
        if (effSub != null) {
            val rect = computeHighResCropPixelRect(eff.width, eff.height, effSub)
            val sliced = runCatching {
                Bitmap.createBitmap(eff, rect[0], rect[1], rect[2], rect[3])
            }.onFailure { com.example.util.AppLogger.d("WorkspaceBitmapBufferResolver", "Operation failed", it) }.getOrNull()
            if (sliced != null && !sliced.isRecycled) {
                return ResolvedBitmapBuffer(
                    bitmap = sliced,
                    ownedByCaller = sliced !== eff,
                    sourceKind = BufferSourceKind.PREVIEW_FALLBACK
                )
            }
        }
        return ResolvedBitmapBuffer(
            bitmap = eff,
            ownedByCaller = false,
            sourceKind = BufferSourceKind.PREVIEW_FALLBACK
        )
    }

    /**
     * Applies clockwise [rotationDegrees] and [cropRect] directly to a full-resolution [source]
     * bitmap without downscaling. Returns `Pair(resultBitmap, ownedByCaller)`.
     */
    private fun extractOrientedCroppedBuffer(
        source: Bitmap,
        rotationDegrees: Int,
        cropRect: CropRect?
    ): Pair<Bitmap, Boolean>? {
        if (source.isRecycled || source.width <= 0 || source.height <= 0) return null
        val rot = normalizeRotationDegrees(rotationDegrees)
        val effCrop = cropRect?.takeIf { !it.isFull }
        if (rot == 0 && effCrop == null) {
            return source to false
        }
        return try {
            val oriented = if (rot != 0) {
                PdfRendererHelper.rotateBitmap(source, rot)
            } else {
                source
            }
            if (effCrop == null) {
                oriented to (oriented !== source)
            } else {
                val rect = computeHighResCropPixelRect(oriented.width, oriented.height, effCrop)
                val cropped = Bitmap.createBitmap(oriented, rect[0], rect[1], rect[2], rect[3])
                if (oriented !== source && cropped !== oriented && !oriented.isRecycled) {
                    oriented.recycle()
                }
                cropped to (cropped !== source)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeFullResImageFile(file: File, maxLongEdgePx: Int): Bitmap? {
        return try {
            val safeCap = maxLongEdgePx.coerceIn(1024, ExportOptions.PDF_HIGH_RES_MAX_LONG_EDGE_PX)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return PdfRendererHelper.decodeBaselineTiffFile(file, safeCap)
            }

            var inSampleSize = 1
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            while (maxDim / (inSampleSize * 2) >= safeCap) {
                inSampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = try {
                BitmapFactory.decodeFile(file.absolutePath, opts)
            } catch (_: OutOfMemoryError) {
                opts.inSampleSize = (inSampleSize * 2).coerceAtLeast(2)
                BitmapFactory.decodeFile(file.absolutePath, opts)
            } ?: return null

            applyFileExifOrientation(file, decoded)
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyFileExifOrientation(file: File, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
                else -> return bitmap
            }
            val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (transformed !== bitmap && !bitmap.isRecycled) {
                bitmap.recycle()
            }
            transformed
        } catch (_: Throwable) {
            bitmap
        }
    }
}
