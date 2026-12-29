package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.model.PageItem
import com.example.model.normalizeRotationDegrees
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object PdfRendererHelper {

    suspend fun loadPagesFromUri(context: Context, uri: Uri): List<PageItem> = withContext(Dispatchers.IO) {
        val contentResolver = context.contentResolver
        val mimeType = try { contentResolver.getType(uri) ?: "" } catch (_: Exception) { "" }
        val fileName = getFileName(context, uri)
        val uriStr = uri.toString().lowercase()

        val isPdf = mimeType.contains("pdf", ignoreCase = true) ||
                fileName.endsWith(".pdf", ignoreCase = true) ||
                uriStr.contains(".pdf") ||
                isPdfStream(context, uri)

        if (isPdf) {
            val pdfPages = renderPdfUri(context, uri, fileName)
            if (pdfPages.isNotEmpty()) {
                return@withContext pdfPages
            }
        }

        // Convert Office / Presentation / Spreadsheet / Text documents (.docx, .doc, .pptx, .ppt, .xlsx, .odt, .rtf, .csv, .md, .txt, .html)
        if (DocumentImportConverter.isConvertibleDocument(mimeType, fileName)) {
            val convertedPages = DocumentImportConverter.convertUriToPages(context, uri, fileName, mimeType)
            if (convertedPages.isNotEmpty()) {
                return@withContext convertedPages
            }
        }

        // Try image decode (with EXIF auto-orientation)
        val imagePages = renderImageUri(context, uri, fileName)
        if (imagePages.isNotEmpty()) {
            return@withContext imagePages
        }

        // Fallback to multi-format document converter for providers returning generic MIME types (e.g., application/octet-stream)
        val fallbackDocPages = DocumentImportConverter.convertUriToPages(context, uri, fileName, mimeType)
        if (fallbackDocPages.isNotEmpty()) {
            return@withContext fallbackDocPages
        }

        // Fallback to PDF if not detected earlier
        if (!isPdf) {
            val fallbackPdfPages = renderPdfUri(context, uri, fileName)
            if (fallbackPdfPages.isNotEmpty()) {
                return@withContext fallbackPdfPages
            }
        }

        emptyList()
    }

    private fun isPdfStream(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(4)
                val read = stream.read(header)
                read == 4 && header[0] == '%'.code.toByte() && header[1] == 'P'.code.toByte() && header[2] == 'D'.code.toByte() && header[3] == 'F'.code.toByte()
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun renderPdfUri(context: Context, uri: Uri, fileName: String): List<PageItem> {
        // Copy stream to persistent cache file so native PDF code & ShardedPdfRendererPool can access it directly
        val pdfFile = File(context.cacheDir, "imported_${UUID.randomUUID()}.pdf")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(pdfFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (!pdfFile.exists() || pdfFile.length() == 0L) {
                runCatching { pdfFile.delete() }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }
                return emptyList()
            }
            val displayDocName = if (fileName.isBlank() || fileName == "Document") "Scanned Document.pdf" else fileName
            val rendered = renderPdfFileParallel(context, pdfFile, displayDocName)
            if (rendered.isEmpty()) {
                runCatching { pdfFile.delete() }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }
            }
            return rendered
        } catch (ce: kotlinx.coroutines.CancellationException) {
            runCatching { pdfFile.delete() }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("PdfRendererHelper", "PDF operation failed", t)
            runCatching { pdfFile.delete() }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }
            return emptyList()
        }
    }

    /**
     * Multi-core PDF preview renderer backed by [ShardedPdfRendererPool].
     * Uses all available CPU cores concurrently (bounded by [PerformanceGovernor]) to decode
     * lightweight screen previews (`RGB_565` on low/mid-RAM devices or large PDFs to cut heap by 50%)
     * while preserving [pdfFile] untouched for 100% vector PDF-code export and sharp zoom re-renders.
     */
    suspend fun renderPdfFileParallel(
        context: Context,
        pdfFile: File,
        displayDocName: String
    ): List<PageItem> {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) return emptyList()
        val profile = PerformanceGovernor.currentProfile(context)
        val pool = ShardedPdfRendererPool.open(pdfFile, desiredHandles = profile.pdfRendererPoolSize)
            ?: return emptyList()

        return try {
            val pageCount = pool.pageCount
            if (pageCount <= 0) return emptyList()

            val baseDensity = when {
                pageCount > 40 -> 1.15f
                pageCount > 20 -> 1.35f
                pageCount > 8 -> 1.55f
                else -> 1.85f
            }
            val densityScale = if (profile.isLowRamDevice) 0.85f else 1.0f
            val density = (baseDensity * densityScale).coerceIn(0.85f, 2.0f)
            val useRgb565 = profile.useRgb565Previews || pageCount > 24
            val preferredConfig = if (useRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            val maxEdgeW = profile.previewMaxEdgePx.coerceIn(900, 1800)
            val maxEdgeH = (maxEdgeW * 1.42f).toInt().coerceIn(1100, 2400)

            val rendered = ParallelComputeEngine.mapRangeParallelOrdered(
                count = pageCount,
                concurrency = profile.pdfRendererPoolSize
            ) { pageIndex ->
                pool.withPage(pageIndex) { page ->
                    val pageW = page.width.coerceAtLeast(1)
                    val pageH = page.height.coerceAtLeast(1)
                    val (targetWidth, targetHeight) = computeAspectPreservingRenderSize(
                        pageW = pageW,
                        pageH = pageH,
                        density = density,
                        minEdge = 180,
                        maxW = maxEdgeW,
                        maxH = maxEdgeH
                    )

                    val bitmap = try {
                        Bitmap.createBitmap(targetWidth, targetHeight, preferredConfig)
                    } catch (_: OutOfMemoryError) {
                        try {
                            Bitmap.createBitmap(
                                (targetWidth * 0.65f).toInt().coerceAtLeast(140),
                                (targetHeight * 0.65f).toInt().coerceAtLeast(140),
                                Bitmap.Config.RGB_565
                            )
                        } catch (_: OutOfMemoryError) {
                            Bitmap.createBitmap(100, 100, Bitmap.Config.RGB_565)
                        }
                    }
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    PageItem(
                        id = UUID.randomUUID().toString(),
                        sourceName = displayDocName,
                        originalPageIndex = pageIndex,
                        bitmap = bitmap,
                        pdfFilePath = pdfFile.absolutePath,
                        pdfPageWidthPt = pageW,
                        pdfPageHeightPt = pageH
                    )
                }
            }
            rendered.filterNotNull()
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("PdfRendererHelper", "PDF render error", t)
            emptyList()
        } finally {
            pool.close()
        }
    }

    internal fun computeAspectPreservingRenderSize(
        pageW: Int,
        pageH: Int,
        density: Float,
        minEdge: Int = 200,
        maxW: Int = 2000,
        maxH: Int = 2800
    ): Pair<Int, Int> {
        val safeW = pageW.coerceAtLeast(1).toFloat()
        val safeH = pageH.coerceAtLeast(1).toFloat()
        val safeMaxW = maxW.coerceAtLeast(1).toFloat()
        val safeMaxH = maxH.coerceAtLeast(1).toFloat()
        val desiredScale = density.coerceAtLeast(0.1f)
        val maxScale = minOf(safeMaxW / safeW, safeMaxH / safeH)
        var scale = minOf(desiredScale, maxScale)
        if (minEdge > 0) {
            val minScaleForEdge = minEdge.toFloat() / minOf(safeW, safeH)
            if (scale < minScaleForEdge) {
                scale = minOf(minScaleForEdge, maxScale)
            }
        }
        val targetW = (safeW * scale).toInt().coerceIn(1, maxW.coerceAtLeast(1))
        val targetH = (safeH * scale).toInt().coerceIn(1, maxH.coerceAtLeast(1))
        return targetW to targetH
    }

    private fun renderImageUri(context: Context, uri: Uri, fileName: String): List<PageItem> {
        return try {
            val profile = PerformanceGovernor.currentProfile(context)
            // Preserve the untouched full-resolution source image file on disk so PDF exports
            // can always read native pixels even if memory pressure trims in-memory buffers.
            val ext = fileName.substringAfterLast('.', "img")
                .lowercase()
                .filter { it.isLetterOrDigit() }
                .takeIf { it.isNotBlank() && it.length <= 5 } ?: "img"
            val copiedSourceFile = File(context.cacheDir, "imported_img_${UUID.randomUUID()}.$ext")
            val copiedOk = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(copiedSourceFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
                copiedSourceFile.exists() && copiedSourceFile.length() > 0L
            }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }.getOrDefault(false)
            val persistedSourcePath = if (copiedOk) copiedSourceFile.absolutePath else {
                runCatching { copiedSourceFile.delete() }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }
                null
            }

            val maxHighResCeiling = minOf(
                com.example.model.ExportOptions.PDF_HIGH_RES_MAX_LONG_EDGE_PX,
                AndroidCompatUtils.resolveMaxRasterEdgeForHeap(
                    maxHeapBytes = Runtime.getRuntime().maxMemory(),
                    isLowRamDevice = profile.isLowRamDevice
                )
            )

            // First decode bounds to prevent OOM on ultra-huge camera captures
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (persistedSourcePath != null) {
                BitmapFactory.decodeFile(persistedSourcePath, boundsOptions)
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }
            }

            val decodedBitmap: Bitmap? = if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                // Android's BitmapFactory does not decode TIFF on many devices; fall back to pure-Kotlin Baseline TIFF decoder
                if (persistedSourcePath != null) {
                    decodeBaselineTiffFile(File(persistedSourcePath), maxHighResCeiling)
                } else {
                    val rawBytes = runCatching {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }.getOrNull()
                    rawBytes?.let { decodeBaselineTiffBytesToBitmap(it, maxHighResCeiling) }
                }
            } else {
                // Decode high-resolution workspace buffer up to the device-safe print ceiling
                var inSampleSize = 1
                val maxDimension = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
                while (maxDimension / inSampleSize > maxHighResCeiling) {
                    inSampleSize *= 2
                }

                val opaqueImageExt = ext == "jpg" || ext == "jpeg" || ext == "bmp" || ext == "tif" || ext == "tiff"
                val decodeOptions = BitmapFactory.Options().apply {
                    this.inSampleSize = inSampleSize
                    inPreferredConfig = if (profile.useRgb565Previews && opaqueImageExt) {
                        Bitmap.Config.RGB_565
                    } else {
                        Bitmap.Config.ARGB_8888
                    }
                }

                try {
                    if (persistedSourcePath != null) {
                        BitmapFactory.decodeFile(persistedSourcePath, decodeOptions)
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream, null, decodeOptions)
                        }
                    }
                } catch (_: OutOfMemoryError) {
                    decodeOptions.inSampleSize = (inSampleSize * 2).coerceAtLeast(2)
                    decodeOptions.inPreferredConfig = Bitmap.Config.RGB_565
                    if (persistedSourcePath != null) {
                        BitmapFactory.decodeFile(persistedSourcePath, decodeOptions)
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream, null, decodeOptions)
                        }
                    }
                }
            }

            if (decodedBitmap != null) {
                val highResOriented = applyExifOrientation(context, uri, persistedSourcePath, decodedBitmap)
                // Create a lightweight preview texture sized to the active PerformanceGovernor profile
                // for smooth 60fps workspace UI rendering while retaining high-res backing on disk/RAM.
                val (prevW, prevH) = WorkspaceBitmapBufferResolver.computePreviewTextureDimensions(
                    srcWidth = highResOriented.width,
                    srcHeight = highResOriented.height,
                    maxPreviewEdgePx = profile.previewMaxEdgePx
                )
                val needsSeparatePreview = prevW < highResOriented.width || prevH < highResOriented.height
                val previewBitmap = if (needsSeparatePreview) {
                    runCatching {
                        Bitmap.createScaledBitmap(highResOriented, prevW, prevH, true)
                    }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }.getOrDefault(highResOriented)
                } else {
                    highResOriented
                }

                // Keep highResBitmap directly in workspace RAM whenever heap headroom is comfortable
                val runtime = Runtime.getRuntime()
                val freeHeadroom = runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory())
                val highResBytes = highResOriented.allocationByteCount.toLong()
                val keepInMemoryHighRes = !needsSeparatePreview ||
                    persistedSourcePath == null ||
                    (!profile.isLowRamDevice && highResBytes < (freeHeadroom / 4L))

                val workspaceHighResBuffer = if (keepInMemoryHighRes) {
                    highResOriented
                } else {
                    if (highResOriented !== previewBitmap && !highResOriented.isRecycled) {
                        highResOriented.recycle()
                    }
                    null
                }

                val displayName = if (fileName.isBlank() || fileName == "Document") "Scanned Page" else fileName
                listOf(
                    PageItem(
                        id = UUID.randomUUID().toString(),
                        sourceName = displayName,
                        originalPageIndex = 0,
                        bitmap = previewBitmap,
                        highResBitmap = workspaceHighResBuffer,
                        sourceImagePath = persistedSourcePath
                    )
                )
            } else {
                if (persistedSourcePath != null) runCatching { File(persistedSourcePath).delete() }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }
                emptyList()
            }
        } catch (t: Throwable) {
            AppLogger.w("PdfRendererHelper", "PDF render error", t)
            emptyList()
        }
    }

    /**
     * Pure-Kotlin uncompressed Baseline TIFF 6.0 decoder (Little-Endian `II` and Big-Endian `MM`,
     * 8-bit Grayscale / RGB / RGBA, single or multi-strip). Enables seamless round-trip import of
     * exported `.tif`/`.tiff` files across all Android 8–16 devices without native library bloat.
     */
    internal fun decodeBaselineTiffPixels(
        bytes: ByteArray,
        maxLongEdgePx: Int = 4800
    ): Triple<Int, Int, IntArray>? {
        if (bytes.size < 16) return null
        val isLittleEndian = when {
            bytes[0] == 'I'.code.toByte() && bytes[1] == 'I'.code.toByte() -> true
            bytes[0] == 'M'.code.toByte() && bytes[1] == 'M'.code.toByte() -> false
            else -> return null
        }

        fun readU16(off: Int): Int {
            if (off < 0 || off + 2 > bytes.size) return -1
            val b0 = bytes[off].toInt() and 0xFF
            val b1 = bytes[off + 1].toInt() and 0xFF
            return if (isLittleEndian) b0 or (b1 shl 8) else (b0 shl 8) or b1
        }

        fun readU32(off: Int): Long {
            if (off < 0 || off + 4 > bytes.size) return -1L
            val b0 = (bytes[off].toInt() and 0xFF).toLong()
            val b1 = (bytes[off + 1].toInt() and 0xFF).toLong()
            val b2 = (bytes[off + 2].toInt() and 0xFF).toLong()
            val b3 = (bytes[off + 3].toInt() and 0xFF).toLong()
            return if (isLittleEndian) {
                b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
            } else {
                (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
            }
        }

        if (readU16(2) != 42) return null
        val ifdOffset = readU32(4).toInt()
        if (ifdOffset < 8 || ifdOffset + 2 > bytes.size) return null

        val entryCount = readU16(ifdOffset)
        if (entryCount <= 0 || ifdOffset + 2 + entryCount * 12 > bytes.size) return null

        fun readTagValues(type: Int, count: Int, valueFieldOffset: Int): IntArray {
            if (count <= 0 || count > 65536) return IntArray(0)
            val elemSize = when (type) {
                1 -> 1 // BYTE
                3 -> 2 // SHORT
                4 -> 4 // LONG
                else -> return IntArray(0)
            }
            val totalBytes = count * elemSize
            val dataOffset = if (totalBytes <= 4) {
                valueFieldOffset
            } else {
                readU32(valueFieldOffset).toInt()
            }
            if (dataOffset < 0 || dataOffset + totalBytes > bytes.size) return IntArray(0)
            return IntArray(count) { idx ->
                val pos = dataOffset + idx * elemSize
                when (type) {
                    1 -> bytes[pos].toInt() and 0xFF
                    3 -> readU16(pos)
                    4 -> readU32(pos).toInt()
                    else -> 0
                }
            }
        }

        var width = 0
        var height = 0
        var compression = 1
        var photometric = 2
        var samplesPerPixel = 1
        var rowsPerStrip = 0
        var bitsPerSample = IntArray(0)
        var stripOffsets = IntArray(0)
        var stripByteCounts = IntArray(0)

        for (i in 0 until entryCount) {
            val entryOff = ifdOffset + 2 + i * 12
            val tag = readU16(entryOff)
            val type = readU16(entryOff + 2)
            val count = readU32(entryOff + 4).toInt()
            val valOff = entryOff + 8
            when (tag) {
                256 -> width = readTagValues(type, count, valOff).firstOrNull() ?: 0
                257 -> height = readTagValues(type, count, valOff).firstOrNull() ?: 0
                258 -> bitsPerSample = readTagValues(type, count, valOff)
                259 -> compression = readTagValues(type, count, valOff).firstOrNull() ?: 1
                262 -> photometric = readTagValues(type, count, valOff).firstOrNull() ?: 2
                273 -> stripOffsets = readTagValues(type, count, valOff)
                277 -> samplesPerPixel = readTagValues(type, count, valOff).firstOrNull() ?: 1
                278 -> rowsPerStrip = readTagValues(type, count, valOff).firstOrNull() ?: 0
                279 -> stripByteCounts = readTagValues(type, count, valOff)
            }
        }

        if (width !in 1..16384 || height !in 1..16384) return null
        if (compression != 1) return null // Uncompressed Baseline TIFF only
        if (samplesPerPixel != 1 && samplesPerPixel != 3 && samplesPerPixel != 4) return null
        if (bitsPerSample.isNotEmpty() && bitsPerSample.any { it != 8 }) return null
        if (stripOffsets.isEmpty()) return null

        val effectiveRowsPerStrip = if (rowsPerStrip <= 0 || rowsPerStrip > height) height else rowsPerStrip
        val safeEdge = maxLongEdgePx.coerceIn(256, 8192)
        val longEdge = maxOf(width, height)
        val step = if (longEdge > safeEdge) ((longEdge + safeEdge - 1) / safeEdge).coerceAtLeast(1) else 1
        val outW = ((width + step - 1) / step).coerceAtLeast(1)
        val outH = ((height + step - 1) / step).coerceAtLeast(1)
        if (outW.toLong() * outH.toLong() > 24_000_000L) return null

        val rowStrideBytes = width * samplesPerPixel
        val pixels = IntArray(outW * outH)
        var outY = 0
        var srcY = 0
        while (srcY < height && outY < outH) {
            val stripIndex = srcY / effectiveRowsPerStrip
            if (stripIndex >= stripOffsets.size) return null
            val rowInStrip = srcY % effectiveRowsPerStrip
            val stripStart = stripOffsets[stripIndex]
            val rowOffset = stripStart + rowInStrip * rowStrideBytes
            if (rowOffset < 0 || rowOffset + rowStrideBytes > bytes.size) return null
            if (stripByteCounts.size > stripIndex && stripByteCounts[stripIndex] > 0) {
                if (rowInStrip * rowStrideBytes + rowStrideBytes > stripByteCounts[stripIndex]) return null
            }

            val dstRowBase = outY * outW
            var outX = 0
            var srcX = 0
            while (srcX < width && outX < outW) {
                val pxOff = rowOffset + srcX * samplesPerPixel
                val argb = when (samplesPerPixel) {
                    1 -> {
                        val raw = bytes[pxOff].toInt() and 0xFF
                        val lum = if (photometric == 0) 255 - raw else raw
                        (0xFF shl 24) or (lum shl 16) or (lum shl 8) or lum
                    }
                    3 -> {
                        val r = bytes[pxOff].toInt() and 0xFF
                        val g = bytes[pxOff + 1].toInt() and 0xFF
                        val b = bytes[pxOff + 2].toInt() and 0xFF
                        (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                    else -> {
                        val r = bytes[pxOff].toInt() and 0xFF
                        val g = bytes[pxOff + 1].toInt() and 0xFF
                        val b = bytes[pxOff + 2].toInt() and 0xFF
                        val a = bytes[pxOff + 3].toInt() and 0xFF
                        (a shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
                pixels[dstRowBase + outX] = argb
                srcX += step
                outX++
            }
            srcY += step
            outY++
        }
        return Triple(outW, outH, pixels)
    }

    internal fun decodeBaselineTiffBytesToBitmap(bytes: ByteArray, maxLongEdgePx: Int = 4800): Bitmap? {
        return try {
            val (w, h, pixels) = decodeBaselineTiffPixels(bytes, maxLongEdgePx) ?: return null
            Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        } catch (_: Throwable) {
            null
        }
    }

    internal fun decodeBaselineTiffFile(file: File, maxLongEdgePx: Int = 4800): Bitmap? {
        return try {
            if (!file.exists() || file.length() <= 16L || file.length() > 96L * 1024L * 1024L) return null
            val bytes = file.readBytes()
            decodeBaselineTiffBytesToBitmap(bytes, maxLongEdgePx)
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyExifOrientation(
        context: Context,
        uri: Uri,
        persistedSourcePath: String?,
        bitmap: Bitmap
    ): Bitmap {
        return try {
            val orientation = if (!persistedSourcePath.isNullOrBlank()) {
                ExifInterface(persistedSourcePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }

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

    private fun getFileName(context: Context, uri: Uri): String {
        var name = "Document"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && cursor.moveToFirst()) {
                    val candidate = cursor.getString(nameIndex)
                    if (!candidate.isNullOrBlank()) {
                        name = candidate
                    }
                }
            }
        } catch (e: Exception) {
            name = uri.lastPathSegment ?: "Document"
        }
        return name
    }

    fun rotateBitmap(source: Bitmap, degrees: Int): Bitmap {
        val normalized = normalizeRotationDegrees(degrees)
        if (normalized == 0) return source
        val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    fun cropBitmap(source: Bitmap, cropRect: com.example.model.CropRect): Bitmap {
        if (cropRect.isFull) return source
        return try {
            val srcW = source.width
            val srcH = source.height
            if (srcW <= 2 || srcH <= 2) return source

            val leftPx = (cropRect.left * srcW).toInt().coerceIn(0, srcW - 2)
            val topPx = (cropRect.top * srcH).toInt().coerceIn(0, srcH - 2)
            val rightPx = (cropRect.right * srcW).toInt().coerceIn(leftPx + 2, srcW)
            val bottomPx = (cropRect.bottom * srcH).toInt().coerceIn(topPx + 2, srcH)

            val widthPx = (rightPx - leftPx).coerceIn(2, srcW - leftPx)
            val heightPx = (bottomPx - topPx).coerceIn(2, srcH - topPx)

            Bitmap.createBitmap(source, leftPx, topPx, widthPx, heightPx)
        } catch (t: Throwable) {
            AppLogger.w("PdfRendererHelper", "Bitmap transform error", t)
            source
        }
    }

    /**
     * Auto-detects empty/white margins around text/graphics on a bitmap and returns a tight CropRect.
     */
    fun autoTrimMargins(bitmap: Bitmap): com.example.model.CropRect {
        if (bitmap.isRecycled || bitmap.width <= 2 || bitmap.height <= 2) return com.example.model.CropRect.FULL
        val w = bitmap.width
        val h = bitmap.height
        val pixels = try {
            IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
        } catch (_: OutOfMemoryError) {
            return com.example.model.CropRect.FULL
        }

        var top = 0
        var bottom = h - 1
        var left = 0
        var right = w - 1
        var foundContent = false

        fun isContentPixel(pixel: Int): Boolean {
            val a = (pixel ushr 24) and 0xFF
            if (a <= 30) return false
            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF
            return r < 240 || g < 240 || b < 240
        }

        topLoop@ for (y in 0 until h step 2) {
            val rowOffset = y * w
            for (x in 0 until w step 4) {
                if (isContentPixel(pixels[rowOffset + x])) {
                    top = y
                    foundContent = true
                    break@topLoop
                }
            }
        }
        if (!foundContent) return com.example.model.CropRect.FULL

        bottomLoop@ for (y in h - 1 downTo top step 2) {
            val rowOffset = y * w
            for (x in 0 until w step 4) {
                if (isContentPixel(pixels[rowOffset + x])) {
                    bottom = y
                    break@bottomLoop
                }
            }
        }

        leftLoop@ for (x in 0 until w step 2) {
            for (y in top..bottom step 4) {
                if (isContentPixel(pixels[y * w + x])) {
                    left = x
                    break@leftLoop
                }
            }
        }

        rightLoop@ for (x in w - 1 downTo left step 2) {
            for (y in top..bottom step 4) {
                if (isContentPixel(pixels[y * w + x])) {
                    right = x
                    break@rightLoop
                }
            }
        }

        if (top >= bottom || left >= right) return com.example.model.CropRect.FULL

        val padX = (w * 0.015f).toInt()
        val padY = (h * 0.015f).toInt()
        val cropLeft = ((left - padX).coerceAtLeast(0)).toFloat() / w
        val cropTop = ((top - padY).coerceAtLeast(0)).toFloat() / h
        val cropRight = ((right + padX).coerceAtMost(w)).toFloat() / w
        val cropBottom = ((bottom + padY).coerceAtMost(h)).toFloat() / h

        if (cropRight - cropLeft < 0.02f || cropBottom - cropTop < 0.02f) return com.example.model.CropRect.FULL
        return com.example.model.CropRect(cropLeft, cropTop, cropRight, cropBottom)
    }

    /**
     * Ensures a valid File is available for the given PageItem so PdfRenderer can open it.
     * If the PageItem already points to an imported PDF file on disk, that file is returned.
     * Otherwise, a vector 1-page PDF document is generated on the fly into the app's cache directory.
     */
    fun ensurePdfFileForPage(context: Context, page: PageItem): File {
        if (page.pdfFilePath != null) {
            val file = File(page.pdfFilePath)
            if (file.exists() && file.length() > 0) return file
        }

        val cacheFile = File(context.cacheDir, "page_pdf_${page.id}.pdf")
        if (cacheFile.exists() && cacheFile.length() > 0) return cacheFile

        if (page.bitmap.isRecycled) return cacheFile

        val tmpFile = File(context.cacheDir, "page_pdf_${page.id}.pdf.tmp")
        var pdfDoc: PdfDocument? = null
        try {
            pdfDoc = PdfDocument()
            val w = page.bitmap.width.coerceAtLeast(300)
            val h = page.bitmap.height.coerceAtLeast(300)
            val pageInfo = PdfDocument.PageInfo.Builder(w, h, 1).create()
            val docPage = pdfDoc.startPage(pageInfo)
            docPage.canvas.drawColor(Color.WHITE)
            docPage.canvas.drawBitmap(page.bitmap, 0f, 0f, null)
            pdfDoc.finishPage(docPage)

            FileOutputStream(tmpFile).use { out ->
                pdfDoc.writeTo(out)
            }
            if (tmpFile.exists() && tmpFile.length() > 0L) {
                if (!tmpFile.renameTo(cacheFile)) {
                    tmpFile.copyTo(cacheFile, overwrite = true)
                    tmpFile.delete()
                }
            }
        } catch (t: Throwable) {
            AppLogger.w("PdfRendererHelper", "PDF file write error", t)
            runCatching { tmpFile.delete() }.onFailure { com.example.util.AppLogger.d("PdfRendererHelper", "Operation failed", it) }
        } finally {
            try { pdfDoc?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfRendererHelper", "Ignored Exception", ignoredEx) }
        }
        return cacheFile
    }

    /**
     * Renders a specific page of a PDF document using Android's PdfRenderer at the requested density/zoom.
     * Returns a Pair of the rendered Bitmap and the original page dimensions in points (width, height).
     */
    fun renderPageWithPdfRenderer(
        pdfFile: File,
        pageIndex: Int,
        densityMultiplier: Float = 2.0f,
        rotationDegrees: Int = 0,
        renderMode: Int = PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
    ): Pair<Bitmap, Pair<Int, Int>>? {
        if (!pdfFile.exists() || pdfFile.length() <= 0) return null
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        var page: PdfRenderer.Page? = null
        return try {
            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null

            page = renderer.openPage(pageIndex)
            val pageW = page.width.coerceAtLeast(1)
            val pageH = page.height.coerceAtLeast(1)

            val maxW = if (renderMode == PdfRenderer.Page.RENDER_MODE_FOR_PRINT) 4600 else 3600
            val maxH = if (renderMode == PdfRenderer.Page.RENDER_MODE_FOR_PRINT) 5600 else 4400
            val initialSize = computeAspectPreservingRenderSize(
                pageW = pageW,
                pageH = pageH,
                density = densityMultiplier,
                minEdge = 200,
                maxW = maxW,
                maxH = maxH
            )
            var targetW = initialSize.first
            var targetH = initialSize.second

            val rawBitmap = try {
                Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            } catch (_: OutOfMemoryError) {
                targetW = (targetW * 0.7f).toInt().coerceAtLeast(200)
                targetH = (targetH * 0.7f).toInt().coerceAtLeast(200)
                try {
                    Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                } catch (_: OutOfMemoryError) {
                    Bitmap.createBitmap((targetW * 0.65f).toInt().coerceAtLeast(160), (targetH * 0.65f).toInt().coerceAtLeast(160), Bitmap.Config.RGB_565)
                }
            }
            val canvas = Canvas(rawBitmap)
            canvas.drawColor(Color.WHITE)

            page.render(rawBitmap, null, null, renderMode)

            val normalizedRot = normalizeRotationDegrees(rotationDegrees)
            val finalBmp = if (normalizedRot != 0) {
                val rotated = rotateBitmap(rawBitmap, normalizedRot)
                if (rotated !== rawBitmap && !rawBitmap.isRecycled) {
                    rawBitmap.recycle()
                }
                rotated
            } else {
                rawBitmap
            }

            val orientedDims = if (normalizedRot == 90 || normalizedRot == 270) {
                Pair(pageH, pageW)
            } else {
                Pair(pageW, pageH)
            }
            Pair(finalBmp, orientedDims)
        } catch (t: Throwable) {
            AppLogger.w("PdfRendererHelper", "PDF page render error", t)
            null
        } finally {
            try { page?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfRendererHelper", "Ignored Exception", ignoredEx) }
            try { renderer?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfRendererHelper", "Ignored Exception", ignoredEx) }
            try { pfd?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfRendererHelper", "Ignored Exception", ignoredEx) }
        }
    }

    /**
     * Computes an optimal pixel budget for the long edge of each PDF page rendered during export,
     * balancing crisp 250–300 DPI print clarity with fast, OOM-safe memory usage across N-Up grids.
     */
    fun computeExportTargetLongEdgePx(cellCountOnSheet: Int, qualityScale: Float = 1.0f): Int {
        val base = when {
            cellCountOnSheet <= 1 -> 3400
            cellCountOnSheet <= 2 -> 2600
            cellCountOnSheet <= 4 -> 2000
            cellCountOnSheet <= 6 -> 1650
            else -> 1400
        }
        return (base * qualityScale.coerceIn(0.6f, 1.35f)).toInt().coerceIn(900, 4400)
    }

    /**
     * Composes a normalized sub-region [subCrop] inside an optional [baseCrop] (both in oriented
     * page coordinates [0..1]) into a single combined [com.example.model.CropRect].
     */
    internal fun composeSubCrop(
        baseCrop: com.example.model.CropRect?,
        subCrop: com.example.model.CropRect?
    ): com.example.model.CropRect {
        val effBase = baseCrop?.takeIf { !it.isFull }
        val effSub = subCrop?.takeIf { !it.isFull }
        if (effBase == null) return effSub ?: com.example.model.CropRect.FULL
        if (effSub == null) return effBase
        val l = (effBase.left + effSub.left * effBase.widthFrac).coerceIn(0f, 0.999f)
        val t = (effBase.top + effSub.top * effBase.heightFrac).coerceIn(0f, 0.999f)
        val r = (effBase.left + effSub.right * effBase.widthFrac).coerceIn(l + 0.001f, 1f)
        val b = (effBase.top + effSub.bottom * effBase.heightFrac).coerceIn(t + 0.001f, 1f)
        return com.example.model.CropRect(l, t, r, b)
    }

    /**
     * Computes the 3x3 affine Matrix values mapping PDF page points (0..pageW, 0..pageH) through
     * clockwise [rotationDegrees] and oriented [cropRect] directly onto exact destination bitmap
     * pixel coordinates (0..targetWidth, 0..targetHeight) with zero intermediate resampling.
     */
    internal fun computePdfRegionMatrixValues(
        pageW: Float,
        pageH: Float,
        targetWidth: Int,
        targetHeight: Int,
        rotationDegrees: Int = 0,
        cropRect: com.example.model.CropRect? = null
    ): FloatArray {
        val safePageW = pageW.coerceAtLeast(1f)
        val safePageH = pageH.coerceAtLeast(1f)
        val safeTargetW = targetWidth.coerceAtLeast(1).toFloat()
        val safeTargetH = targetHeight.coerceAtLeast(1).toFloat()
        val rot = normalizeRotationDegrees(rotationDegrees)
        val orientedW = if (rot == 90 || rot == 270) safePageH else safePageW
        val orientedH = if (rot == 90 || rot == 270) safePageW else safePageH

        val effCrop = cropRect?.takeIf { !it.isFull }
        val cropL = effCrop?.left ?: 0f
        val cropT = effCrop?.top ?: 0f
        val cropW = effCrop?.widthFrac ?: 1f
        val cropH = effCrop?.heightFrac ?: 1f

        val sx = safeTargetW / (cropW * orientedW)
        val sy = safeTargetH / (cropH * orientedH)
        val txCrop = -cropL * orientedW * sx
        val tyCrop = -cropT * orientedH * sy

        return when (rot) {
            90 -> floatArrayOf(
                0f, -sx, safePageH * sx + txCrop,
                sy, 0f, tyCrop,
                0f, 0f, 1f
            )
            180 -> floatArrayOf(
                -sx, 0f, safePageW * sx + txCrop,
                0f, -sy, safePageH * sy + tyCrop,
                0f, 0f, 1f
            )
            270 -> floatArrayOf(
                0f, sx, txCrop,
                -sy, 0f, safePageW * sy + tyCrop,
                0f, 0f, 1f
            )
            else -> floatArrayOf(
                sx, 0f, txCrop,
                0f, sy, tyCrop,
                0f, 0f, 1f
            )
        }
    }

    /**
     * Renders a PDF page directly from vector paths into a single Bitmap of exact pixel dimensions
     * ([targetWidth] x [targetHeight]) applying [rotationDegrees] and [cropRect] natively via an
     * affine transform matrix. Eliminates bilinear resampling blur, full-page crop waste, and OOMs.
     */
    fun renderPdfPageRegionToExactBitmap(
        pdfFile: File,
        pageIndex: Int,
        targetWidth: Int,
        targetHeight: Int,
        rotationDegrees: Int = 0,
        cropRect: com.example.model.CropRect? = null,
        renderMode: Int = PdfRenderer.Page.RENDER_MODE_FOR_PRINT
    ): Bitmap? {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) return null
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        var page: PdfRenderer.Page? = null
        return try {
            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null

            page = renderer.openPage(pageIndex)
            val pageW = page.width.coerceAtLeast(1).toFloat()
            val pageH = page.height.coerceAtLeast(1).toFloat()

            val maxEdge = 4800
            val rawW = targetWidth.coerceAtLeast(16)
            val rawH = targetHeight.coerceAtLeast(16)
            val clamp = if (maxOf(rawW, rawH) > maxEdge) maxEdge.toFloat() / maxOf(rawW, rawH).toFloat() else 1f
            var outW = (rawW * clamp).toInt().coerceAtLeast(16)
            var outH = (rawH * clamp).toInt().coerceAtLeast(16)

            val bitmap = try {
                Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            } catch (_: OutOfMemoryError) {
                outW = (outW * 0.75f).toInt().coerceAtLeast(16)
                outH = (outH * 0.75f).toInt().coerceAtLeast(16)
                try {
                    Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                } catch (_: OutOfMemoryError) {
                    outW = (outW * 0.70f).toInt().coerceAtLeast(16)
                    outH = (outH * 0.70f).toInt().coerceAtLeast(16)
                    Bitmap.createBitmap(outW, outH, Bitmap.Config.RGB_565)
                }
            }

            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)

            val matrix = Matrix().apply {
                setValues(
                    computePdfRegionMatrixValues(
                        pageW = pageW,
                        pageH = pageH,
                        targetWidth = bitmap.width,
                        targetHeight = bitmap.height,
                        rotationDegrees = rotationDegrees,
                        cropRect = cropRect
                    )
                )
            }
            page.render(bitmap, null, matrix, renderMode)
            bitmap
        } catch (t: Throwable) {
            AppLogger.w("PdfRendererHelper", "PDF page render error", t)
            null
        } finally {
            try { page?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfRendererHelper", "Ignored Exception", ignoredEx) }
            try { renderer?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfRendererHelper", "Ignored Exception", ignoredEx) }
            try { pfd?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfRendererHelper", "Ignored Exception", ignoredEx) }
        }
    }

    /**
     * Renders a crisp high-DPI bitmap directly from the original vector PDF backing [page],
     * preserving the page's rotation and crop geometry so OCR Reader previews and exported PDFs
     * never degrade to low-DPI preview thumbnails.
     *
     * Returns null if [page] has no valid backing PDF file (callers should fall back to [PageItem.effectiveBitmap]).
     * The caller owns the returned Bitmap and should recycle it when finished.
     */
    fun renderHighResPageBitmapForExport(
        page: PageItem,
        maxLongEdgePx: Int = 3400,
        renderMode: Int = PdfRenderer.Page.RENDER_MODE_FOR_PRINT
    ): Bitmap? {
        if (page.isBlank) return null
        val path = page.pdfFilePath ?: return null
        val pdfFile = File(path)
        if (!pdfFile.exists() || pdfFile.length() <= 0L) return null

        val rot = normalizeRotationDegrees(page.rotationDegrees)
        val baseW = page.pdfPageWidthPt.takeIf { it > 0 }?.toFloat()
            ?: page.bitmap.width.coerceAtLeast(1).toFloat()
        val baseH = page.pdfPageHeightPt.takeIf { it > 0 }?.toFloat()
            ?: page.bitmap.height.coerceAtLeast(1).toFloat()
        val orientedW = if (rot == 90 || rot == 270) baseH else baseW
        val orientedH = if (rot == 90 || rot == 270) baseW else baseH
        val effCrop = page.cropRect?.takeIf { !it.isFull }
        val visibleW = orientedW * (effCrop?.widthFrac ?: 1f)
        val visibleH = orientedH * (effCrop?.heightFrac ?: 1f)
        val longVis = maxOf(visibleW, visibleH).coerceAtLeast(1f)
        val targetLong = maxLongEdgePx.coerceIn(400, 4800).toFloat()
        val scale = targetLong / longVis
        val targetW = (visibleW * scale).toInt().coerceAtLeast(16)
        val targetH = (visibleH * scale).toInt().coerceAtLeast(16)

        return renderPdfPageRegionToExactBitmap(
            pdfFile = pdfFile,
            pageIndex = page.originalPageIndex,
            targetWidth = targetW,
            targetHeight = targetH,
            rotationDegrees = rot,
            cropRect = effCrop,
            renderMode = renderMode
        )
    }

    /**
     * Progressive sharp pinch-to-zoom renderer (Adobe Acrobat style):
     * Re-renders only the zoomed viewport slice directly from the PDF's native vector instructions
     * so zoomed-in text stays razor-sharp without allocating a huge full-page 8K bitmap in RAM.
     */
    fun renderPdfZoomedViewportRegion(
        page: PageItem,
        viewportRegion: com.example.model.CropRect,
        targetLongEdgePx: Int = 1800
    ): Bitmap? {
        if (page.isBlank) return null
        val path = page.pdfFilePath ?: return null
        val pdfFile = File(path)
        if (!pdfFile.exists() || pdfFile.length() <= 0L) return null

        val rot = normalizeRotationDegrees(page.rotationDegrees)
        val combinedCrop = composeSubCrop(page.cropRect, viewportRegion)
        val baseW = page.pdfPageWidthPt.takeIf { it > 0 }?.toFloat()
            ?: page.bitmap.width.coerceAtLeast(1).toFloat()
        val baseH = page.pdfPageHeightPt.takeIf { it > 0 }?.toFloat()
            ?: page.bitmap.height.coerceAtLeast(1).toFloat()
        val orientedW = if (rot == 90 || rot == 270) baseH else baseW
        val orientedH = if (rot == 90 || rot == 270) baseW else baseH
        val regionW = (orientedW * combinedCrop.widthFrac).coerceAtLeast(1f)
        val regionH = (orientedH * combinedCrop.heightFrac).coerceAtLeast(1f)
        val scale = targetLongEdgePx.coerceIn(600, 2600).toFloat() / maxOf(regionW, regionH)
        val outW = (regionW * scale).toInt().coerceAtLeast(32)
        val outH = (regionH * scale).toInt().coerceAtLeast(32)

        return renderPdfPageRegionToExactBitmap(
            pdfFile = pdfFile,
            pageIndex = page.originalPageIndex,
            targetWidth = outW,
            targetHeight = outH,
            rotationDegrees = rot,
            cropRect = combinedCrop,
            renderMode = PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
        )
    }

    /**
     * Performs a high-precision crop on the PDF page rendered directly through PdfRenderer.
     */
    fun renderCroppedBitmapFromPdf(
        context: Context,
        page: PageItem,
        cropRect: com.example.model.CropRect,
        densityMultiplier: Float = 2.0f
    ): Bitmap {
        val normalizedRot = normalizeRotationDegrees(page.rotationDegrees)
        if (cropRect.isFull) {
            return if (normalizedRot != 0) {
                rotateBitmap(page.bitmap, normalizedRot)
            } else {
                page.bitmap
            }
        }

        val pdfFile = ensurePdfFileForPage(context, page)
        val rendered = renderPageWithPdfRenderer(
            pdfFile = pdfFile,
            pageIndex = page.originalPageIndex,
            densityMultiplier = densityMultiplier,
            rotationDegrees = normalizedRot
        )

        return if (rendered != null) {
            val cropped = cropBitmap(rendered.first, cropRect)
            if (cropped !== rendered.first && !rendered.first.isRecycled) {
                rendered.first.recycle()
            }
            cropped
        } else {
            val oriented = if (normalizedRot != 0) {
                rotateBitmap(page.bitmap, normalizedRot)
            } else {
                page.bitmap
            }
            val cropped = cropBitmap(oriented, cropRect)
            if (oriented !== page.bitmap && cropped !== oriented && !oriented.isRecycled) {
                oriented.recycle()
            }
            cropped
        }
    }

    fun createBlankPage(): PageItem {
        val w = 595
        val h = 842
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        return PageItem(
            id = UUID.randomUUID().toString(),
            sourceName = "Blank",
            originalPageIndex = 0,
            bitmap = bmp,
            isBlank = true
        )
    }

    /**
     * Generates an 8-page sample publication detailing Page Weaver's features and architecture.
     */
    fun generateSampleDocument(context: Context? = null): List<PageItem> {
        val samplePages = mutableListOf<PageItem>()

        data class PageContent(
            val title: String,
            val subtitle: String,
            val accentColor: Int,
            val sections: List<Pair<String, List<String>>>,
            val calloutText: String
        )

        val pagesData = listOf(
            PageContent(
                title = "IMPOSEPRINT",
                subtitle = "Comprehensive Architecture & Feature Manual",
                accentColor = Color.rgb(15, 23, 42), // Slate Dark
                sections = listOf(
                    "Welcome to ImposePrint" to listOf(
                        "ImposePrint is a professional mobile print prepress and imposition layout engine.",
                        "Easily assemble multi-page documents into booklets, multi-up gang runs, and cut-and-stack sheets.",
                        "Designed for publishers, print shops, zine makers, educators, and design professionals."
                    ),
                    "Core Capabilities at a Glance" to listOf(
                        "• Multi-Up Grids: 1-Up, 2-Up Side-by-Side, 4-Up Quad, and 8-Up Octo layouts.",
                        "• Saddle-Stitch Booklets: Automatic signature pairing for fold-and-staple binding.",
                        "• Precision Crop Studio: 8-point drag handles, aspect locks, and margin presets.",
                        "• Prepress Bleed & Marks: Configurable bleed, crop marks, safe zones, and cut lines.",
                        "• Instant Live Workspace: Hardware-accelerated interactive sheet canvas with zoom & pan."
                    )
                ),
                calloutText = "Interactive 8-Page Sample Document • Generated by ImposePrint Engine"
            ),
            PageContent(
                title = "1. Core Overview & Engine",
                subtitle = "Hardware-Accelerated Mobile Prepress",
                accentColor = Color.rgb(2, 132, 199), // Sky Blue
                sections = listOf(
                    "Native Android PdfRenderer Integration" to listOf(
                        "• High-fidelity vector PDF rendering directly using Android's native graphics subsystem.",
                        "• Automatic high-resolution vector rendering under the hood for razor-sharp visual previews.",
                        "• Zero quality degradation when importing multi-page PDFs or high-resolution images."
                    ),
                    "Non-Destructive Workflow Architecture" to listOf(
                        "• All rotations, crops, reorderings, and margins are computed mathematically without modifying source files.",
                        "• Persistent Auto-Drafts keep your workspace safe across app lifecycles.",
                        "• Full Undo and Redo stack for seamless experimentation."
                    )
                ),
                calloutText = "Engine Feature: 100% Vector Quality & Native Android Subsystem Integration"
            ),
            PageContent(
                title = "2. Layout Modes & Paper Grids",
                subtitle = "Flexible Sheet Schemes for Any Print Medium",
                accentColor = Color.rgb(16, 185, 129), // Emerald
                sections = listOf(
                    "Supported Grid Schemes" to listOf(
                        "• 1-Up Single: 1:1 direct page placement with custom outer margins and frame centering.",
                        "• 2-Up Side-by-Side: Dual spread rendering ideal for booklets, brochures, and folios.",
                        "• 4-Up Quad Grid: 2×2 layout for flyers, postcards, handouts, and catalog sheets.",
                        "• 8-Up Octo Sheet: 4×2 compact layout for mass miniature prints, vouchers, and flashcards."
                    ),
                    "Standard Paper Size Presets" to listOf(
                        "• ISO Standards: A4 (210×297mm), A3 (297×420mm).",
                        "• North American Standards: US Letter (8.5×11\"), US Legal (8.5×14\"), Tabloid (11×17\").",
                        "• Dynamic Sheet Orientation: Instant toggle between Portrait and Landscape per sheet."
                    )
                ),
                calloutText = "Pro Tip: Switch paper sizes in the Sheet Setup dialog to immediately re-impose sheets."
            ),
            PageContent(
                title = "3. Booklet & Imposition Ordering",
                subtitle = "Automated Signature & Pagination Geometry",
                accentColor = Color.rgb(245, 158, 11), // Amber
                sections = listOf(
                    "Imposition Ordering Strategies" to listOf(
                        "• Standard Sequential: Normal reading order (Page 1, 2, 3, 4...) for standard multi-up handouts.",
                        "• Saddle-Stitch Signature: Pairs outer and inner pages ([N, 1], [2, N-1], [N-2, 3]) for folding booklets.",
                        "• Cut & Stack: Arranges pages across sheets so that once sliced with a guillotine, stacks assemble sequentially.",
                        "• Step & Repeat: Replicates a single page across all slots on a sheet for batch badge/card printing."
                    ),
                    "Booklet Binding Made Simple" to listOf(
                        "• Print double-sided (duplex short-edge or long-edge), fold down the middle, and staple along the spine.",
                        "• Automatic blank page padding ensures page counts match standard 4-page signature multiples."
                    )
                ),
                calloutText = "Imposition Geometry: Saddle-stitch, Cut & Stack, and Step & Repeat supported out of the box."
            ),
            PageContent(
                title = "4. Precision Crop Studio",
                subtitle = "Interactive Touch Grips & Margin Presets",
                accentColor = Color.rgb(147, 51, 234), // Purple
                sections = listOf(
                    "Visual Drag-and-Drop Cropping" to listOf(
                        "• 8 Touch Grips: 4 corner handles and 4 edge drag pills for fluid boundary adjustments.",
                        "• Rule-of-Thirds Grid: Subtle 3×3 grid guidelines for balanced compositional framing.",
                        "• Live Dimension Readouts: Displays active crop area in points, millimeters, and page percentage."
                    ),
                    "Aspect Ratios & Quick Presets" to listOf(
                        "• Aspect Ratio Locks: Freeform, Original Document Ratio, 1:1 Square, 4:3, 16:9, and A4/ISO.",
                        "• Margin Presets: Full Page, 5% Margin, 10% Margin, 15% Margin, Header & Footer, Spine Gutter.",
                        "• Micro-Nudge Steppers: ±1% precision buttons for exact edge fine-tuning."
                    )
                ),
                calloutText = "Crop Feature: Non-destructive vector cropping with real-time live preview."
            ),
            PageContent(
                title = "5. Prepress, Bleed & Crop Marks",
                subtitle = "Commercial Printing & Guillotine Alignment",
                accentColor = Color.rgb(225, 29, 72), // Rose
                sections = listOf(
                    "Commercial Bleed Calibration" to listOf(
                        "• Configurable Bleed Margin: Presets for 0mm, 3mm (standard), 5mm, 1/8\" (9pt), and fine slider up to 36pt.",
                        "• Prevents unsightly white slivers along trimmed edges during high-speed cutting.",
                        "• Safe Zone Margin Guide: Dashed inner guide ensures critical body text is never cut off."
                    ),
                    "Printer Marks & Cut Guides" to listOf(
                        "• Corner Crop Marks: High-contrast corner hairpins with customizable offset distance, length, and weight.",
                        "• Center Fold & Cut Lines: Dashed guide lines indicating exact fold spines and guillotine cuts.",
                        "• Slug & Page Information: Optional document title, timestamp, and sheet numbering in margin slug."
                    )
                ),
                calloutText = "Prepress Standards: Industry-compliant bleed margins and crop marks for offset/digital printing."
            ),
            PageContent(
                title = "6. Page Organizer & Studio Tools",
                subtitle = "Effortless Reordering, Batch Selection & Editing",
                accentColor = Color.rgb(14, 165, 233), // Cyan
                sections = listOf(
                    "Interactive Original Page Strip" to listOf(
                        "• Quick thumbnail carousel with live drag-and-drop reordering and auto-edge scrolling.",
                        "• Multi-Select Mode: Select multiple pages simultaneously for bulk rotation, duplication, or deletion.",
                        "• Quick Actions: Single-tap 90° clockwise and counter-clockwise rotations."
                    ),
                    "Full Organiser Studio" to listOf(
                        "• Grid View: 3-column overview of all imported pages for rapid document reorganization.",
                        "• Insert Blank Pages: Easily balance booklet signatures or add divider sheets.",
                        "• Multi-Format Importer: Seamlessly combine PDFs and camera/gallery images into a single project."
                    )
                ),
                calloutText = "Workflow Power: Reorder pages on the fly with drag-and-drop auto-scroll."
            ),
            PageContent(
                title = "7. Export Engine & Paper Savings",
                subtitle = "Print Dispatch, PDF Export & Eco Analytics",
                accentColor = Color.rgb(71, 85, 105), // Slate
                sections = listOf(
                    "Versatile Export Capabilities" to listOf(
                        "• Print-Ready Vector PDF: High-DPI export with embedded color profiles and trim geometry.",
                        "• Visual Output Filters: Original Full Color, Grayscale Mono, High-Contrast B&W, and Blueprint Invert.",
                        "• Android Print Service: Direct wireless IPP/IPPS printing and Android system print drivers.",
                        "• One-Tap Sharing: Share exported documents via email, messaging, or cloud drive."
                    ),
                    "Interactive Print & Paper Savings" to listOf(
                        "• Paper Reduction Metrics: Calculates exact percentage of physical paper sheets saved by multi-up imposition.",
                        "• Cost Estimator: Real-time dollar savings based on customizable per-sheet print costs.",
                        "• Environmental Impact: Estimated water volume and carbon footprint (CO₂) avoided."
                    )
                ),
                calloutText = "Eco-Friendly: Cut paper waste by up to 75% using intelligent multi-up imposition."
            )
        )

        val pdfDoc = if (context != null) PdfDocument() else null

        val sansRegular = android.graphics.Typeface.SANS_SERIF
        val sansBold = android.graphics.Typeface.create(sansRegular, android.graphics.Typeface.BOLD)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            isFakeBoldText = true
            isSubpixelText = true
            typeface = sansBold
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(224, 242, 254)
            isSubpixelText = true
            typeface = sansRegular
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(56, 189, 248)
            textSize = 10.5f
            isFakeBoldText = true
        }
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            style = Paint.Style.FILL
        }
        val editionTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f
            isFakeBoldText = true
            isSubpixelText = true
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 165, 233)
            style = Paint.Style.FILL
        }
        val calloutTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 11.5f
            isFakeBoldText = true
            isSubpixelText = true
            textAlign = Paint.Align.CENTER
        }
        val measureBulletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            isSubpixelText = true
            typeface = sansRegular
        }
        val activeBulletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            isSubpixelText = true
            typeface = sansRegular
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
        }
        val secHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 14.5f
            isFakeBoldText = true
            isSubpixelText = true
            typeface = sansBold
        }
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 245, 249)
            strokeWidth = 1.5f
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val calloutBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
        }
        val calloutBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 1.8f
            style = Paint.Style.STROKE
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            textSize = 10f
            isSubpixelText = true
            textAlign = Paint.Align.RIGHT
        }
        val appFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            textSize = 10f
            isSubpixelText = true
            textAlign = Paint.Align.LEFT
        }
        val badgeRect = RectF()
        val editionRect = RectF()
        val calloutRect = RectF()
        val cardRect = RectF()

        data class MeasuredItem(
            val isBullet: Boolean,
            val lines: List<String>,
            val indentX: Float,
            val itemHeight: Float
        )

        data class MeasuredSection(
            val title: String,
            val items: List<MeasuredItem>,
            val cardHeight: Float
        )

        data class SectionsLayoutResult(
            val sections: List<MeasuredSection>,
            val bulletSize: Float,
            val lineHeight: Float,
            val cardGap: Float
        )

        // High-precision text wrapping utility for Android Canvas rendering
        fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
            if (maxWidth <= 0f || text.isEmpty()) return listOf(text)
            val lines = mutableListOf<String>()
            val paragraphs = text.split("\n")
            for (para in paragraphs) {
                val words = para.split(" ")
                var currentLine = StringBuilder()
                for (word in words) {
                    if (word.isEmpty()) continue
                    val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                    if (paint.measureText(testLine) <= maxWidth) {
                        currentLine = StringBuilder(testLine)
                    } else {
                        if (currentLine.isNotEmpty()) {
                            lines.add(currentLine.toString())
                            currentLine = StringBuilder()
                        }
                        if (paint.measureText(word) > maxWidth) {
                            var chunk = StringBuilder()
                            for (char in word) {
                                if (paint.measureText(chunk.toString() + char) <= maxWidth) {
                                    chunk.append(char)
                                } else {
                                    if (chunk.isNotEmpty()) lines.add(chunk.toString())
                                    chunk = StringBuilder().append(char)
                                }
                            }
                            if (chunk.isNotEmpty()) currentLine = chunk
                        } else {
                            currentLine = StringBuilder(word)
                        }
                    }
                }
                if (currentLine.isNotEmpty()) {
                    lines.add(currentLine.toString())
                }
            }
            return if (lines.isEmpty()) listOf("") else lines
        }

        for (i in pagesData.indices) {
            val data = pagesData[i]
            val baseW = 595f
            val baseH = 842f
            val renderScale = 2.0f
            val pixelW = (baseW * renderScale).toInt()
            val pixelH = (baseH * renderScale).toInt()
            val bitmap = Bitmap.createBitmap(pixelW, pixelH, Bitmap.Config.ARGB_8888)

            fun drawSamplePageToCanvas(canvas: Canvas) {
                canvas.drawColor(Color.rgb(248, 250, 252)) // Clean paper background

                val isCover = (i == 0)
                val accentColor = data.accentColor

                val bannerHeight = if (isCover) 220f else 112f
                bannerPaint.color = accentColor
                canvas.drawRect(0f, 0f, baseW, bannerHeight, bannerPaint)

                titlePaint.textSize = if (isCover) 27f else 21f
                subtitlePaint.textSize = if (isCover) 14.5f else 12.5f

                if (isCover) {
                    val badgeText = "OFFICIAL USER MANUAL"
                    val badgeTextW = badgeTextPaint.measureText(badgeText)
                    badgeRect.set(40f, 28f, 40f + badgeTextW + 22f, 50f)
                    canvas.drawRoundRect(badgeRect, 8f, 8f, badgeBgPaint)
                    canvas.drawText(badgeText, 51f, 43f, badgeTextPaint)

                    val coverTitleLines = wrapText(data.title, titlePaint, baseW - 80f)
                    var coverTitleY = 88f
                    for (tLine in coverTitleLines) {
                        canvas.drawText(tLine, 40f, coverTitleY, titlePaint)
                        coverTitleY += titlePaint.textSize * 1.18f
                    }

                    val coverSubLines = wrapText(data.subtitle, subtitlePaint, baseW - 80f)
                    var coverSubY = coverTitleY + 2f
                    for (sLine in coverSubLines) {
                        canvas.drawText(sLine, 40f, coverSubY, subtitlePaint)
                        coverSubY += subtitlePaint.textSize * 1.22f
                    }

                    val editionText = "Version 2.0 • Imposition & Prepress Engine"
                    val editionW = editionTextPaint.measureText(editionText) + 24f
                    val editionY = (coverSubY + 8f).coerceIn(150f, 182f)
                    editionRect.set(40f, editionY, 40f + editionW, editionY + 26f)
                    canvas.drawRoundRect(editionRect, 10f, 10f, pillPaint)
                    canvas.drawText(editionText, 52f, editionY + 17f, editionTextPaint)
                } else {
                    val maxHeaderW = baseW - 64f
                    val headTitleLines = wrapText(data.title, titlePaint, maxHeaderW)
                    var headY = if (headTitleLines.size > 1) 38f else 46f
                    for (tLine in headTitleLines) {
                        canvas.drawText(tLine, 32f, headY, titlePaint)
                        headY += titlePaint.textSize * 1.15f
                    }
                    val headSubLines = wrapText(data.subtitle, subtitlePaint, maxHeaderW)
                    var subHeadY = headY + 3f
                    for (sLine in headSubLines) {
                        canvas.drawText(sLine, 32f, subHeadY, subtitlePaint)
                        subHeadY += subtitlePaint.textSize * 1.2f
                    }
                }

                val maxCalloutW = (baseW - 60f) - 36f
                val calloutLines = wrapText(data.calloutText, calloutTextPaint, maxCalloutW)
                val calloutLineH = calloutTextPaint.textSize * 1.32f
                val calloutTextTotalH = calloutLines.size * calloutLineH
                val calloutBoxH = maxOf(46f, calloutTextTotalH + 18f)
                val calloutBoxBottom = baseH - 34f
                val calloutBoxTop = calloutBoxBottom - calloutBoxH
                calloutRect.set(30f, calloutBoxTop, baseW - 30f, calloutBoxBottom)

                val startY = if (isCover) 238f else 126f
                val maxCardsBottom = calloutBoxTop - 12f
                val availableVerticalForCards = (maxCardsBottom - startY).coerceAtLeast(150f)

                fun computeSectionsLayout(
                    bulletTextSize: Float,
                    lineHeight: Float,
                    itemSpacing: Float,
                    cardGap: Float
                ): Pair<List<MeasuredSection>, Float> {
                    measureBulletPaint.textSize = bulletTextSize
                    val secList = mutableListOf<MeasuredSection>()
                    var totalHeight = 0f

                    for ((secIndex, section) in data.sections.withIndex()) {
                        val secTitle = section.first
                        val bulletPoints = section.second
                        val measuredItems = mutableListOf<MeasuredItem>()
                        var itemsHeight = 0f

                        for (bullet in bulletPoints) {
                            val isBullet = bullet.startsWith("•")
                            val cleanText = if (isBullet) bullet.removePrefix("•").trim() else bullet.trim()
                            val indentX = if (isBullet) 62f else 48f
                            val maxItemW = (baseW - 30f) - indentX - 16f
                            val wrappedLines = wrapText(cleanText, measureBulletPaint, maxItemW)
                            val itemH = (wrappedLines.size * lineHeight) + itemSpacing
                            itemsHeight += itemH
                            measuredItems.add(
                                MeasuredItem(
                                    isBullet = isBullet,
                                    lines = wrappedLines,
                                    indentX = indentX,
                                    itemHeight = itemH
                                )
                            )
                        }

                        val cardHeight = 44f + itemsHeight + 16f
                        secList.add(MeasuredSection(secTitle, measuredItems, cardHeight))
                        totalHeight += cardHeight
                        if (secIndex < data.sections.size - 1) {
                            totalHeight += cardGap
                        }
                    }
                    return Pair(secList, totalHeight)
                }

                val baseBulletSize = 12f
                val baseLineHeight = baseBulletSize * 1.34f
                val baseItemSpacing = 5.5f
                val baseCardGap = 12f

                val (initialSections, initialHeight) = computeSectionsLayout(
                    baseBulletSize,
                    baseLineHeight,
                    baseItemSpacing,
                    baseCardGap
                )

                val layoutResult = if (initialHeight > availableVerticalForCards) {
                    val compactionRatio = (availableVerticalForCards / initialHeight).coerceIn(0.72f, 1.0f)
                    val adjustedSize = (baseBulletSize * compactionRatio).coerceAtLeast(9.5f)
                    val adjustedLineH = (baseLineHeight * compactionRatio).coerceAtLeast(12.5f)
                    val adjustedItemSpacing = (baseItemSpacing * compactionRatio).coerceAtLeast(2.5f)
                    val adjustedGap = (baseCardGap * compactionRatio).coerceAtLeast(6f)
                    val (compactedSecs, _) = computeSectionsLayout(
                        adjustedSize,
                        adjustedLineH,
                        adjustedItemSpacing,
                        adjustedGap
                    )
                    SectionsLayoutResult(compactedSecs, adjustedSize, adjustedLineH, adjustedGap)
                } else {
                    SectionsLayoutResult(initialSections, baseBulletSize, baseLineHeight, baseCardGap)
                }

                val activeSections = layoutResult.sections
                val activeBulletSize = layoutResult.bulletSize
                val activeLineHeight = layoutResult.lineHeight
                val activeCardGap = layoutResult.cardGap

                activeBulletPaint.textSize = activeBulletSize
                secHeaderPaint.color = accentColor
                dotPaint.color = accentColor
                calloutBorderPaint.color = accentColor

                var currentY = startY

                for (sec in activeSections) {
                    cardRect.set(30f, currentY, baseW - 30f, currentY + sec.cardHeight)
                    canvas.drawRoundRect(cardRect, 14f, 14f, cardPaint)
                    canvas.drawRoundRect(cardRect, 14f, 14f, cardBorderPaint)

                    canvas.drawText(sec.title, 48f, currentY + 26f, secHeaderPaint)
                    canvas.drawLine(48f, currentY + 34f, baseW - 48f, currentY + 34f, divPaint)

                    var itemY = currentY + 48f
                    for (item in sec.items) {
                        if (item.isBullet) {
                            canvas.drawCircle(50f, itemY - (activeBulletSize * 0.32f), 2.8f, dotPaint)
                        }
                        for (line in item.lines) {
                            canvas.drawText(line, item.indentX, itemY, activeBulletPaint)
                            itemY += activeLineHeight
                        }
                        itemY += (item.itemHeight - (item.lines.size * activeLineHeight))
                    }

                    currentY += sec.cardHeight + activeCardGap
                }

                canvas.drawRoundRect(calloutRect, 10f, 10f, calloutBgPaint)
                canvas.drawRoundRect(calloutRect, 10f, 10f, calloutBorderPaint)

                var calloutTextY = calloutRect.centerY() - (calloutTextTotalH / 2f) + (calloutTextPaint.textSize * 0.85f)
                for (cLine in calloutLines) {
                    canvas.drawText(cLine, baseW / 2f, calloutTextY, calloutTextPaint)
                    calloutTextY += calloutLineH
                }

                canvas.drawText("Page ${i + 1} of ${pagesData.size}", baseW - 32f, baseH - 18f, footerPaint)
                canvas.drawText("ImposePrint • Architecture Manual", 32f, baseH - 18f, appFooterPaint)
            }

            val previewCanvas = Canvas(bitmap)
            previewCanvas.scale(renderScale, renderScale)
            drawSamplePageToCanvas(previewCanvas)

            if (pdfDoc != null) {
                val pInfo = PdfDocument.PageInfo.Builder(595, 842, i + 1).create()
                val p = pdfDoc.startPage(pInfo)
                // Draw directly as crisp native vectors into the backing PDF so 300+ DPI exports stay razor-sharp
                drawSamplePageToCanvas(p.canvas)
                pdfDoc.finishPage(p)
            }

            samplePages.add(
                PageItem(
                    id = "sample_p_$i",
                    sourceName = "PDF Imposition Guide",
                    originalPageIndex = i,
                    bitmap = bitmap,
                    pdfPageWidthPt = 595,
                    pdfPageHeightPt = 842
                )
            )
        }

        if (context != null && pdfDoc != null) {
            try {
                val file = File(context.cacheDir, "sample_publication_${System.currentTimeMillis()}.pdf")
                FileOutputStream(file).use { out ->
                    pdfDoc.writeTo(out)
                }
                return samplePages.map { it.copy(pdfFilePath = file.absolutePath) }
            } catch (e: Exception) {
                AppLogger.w("PdfRendererHelper", "PDF cleanup/close error", e)
            } finally {
                try { pdfDoc.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfRendererHelper", "Ignored Exception", ignoredEx) }
            }
        }

        return samplePages
    }
}
