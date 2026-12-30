package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.model.PaperSize
import com.example.model.SheetOrientation
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Metadata describing a file received via Android Sharesheet (ACTION_SEND,
 * ACTION_SEND_MULTIPLE) or VIEW intent after safely staging a byte-identical copy
 * in private app cache.
 */
data class StagedIncomingFile(
    val file: File,
    val sourceUri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isPdf: Boolean,
    val isImage: Boolean,
    val isConvertibleDocument: Boolean,
    val pixelWidth: Int = 0,
    val pixelHeight: Int = 0,
    val pageCount: Int = 0,
    val firstPageIsLandscape: Boolean = false
) {
    val fileUri: Uri get() = Uri.fromFile(file)
}

object IncomingShareHelper {

    private const val STAGED_DIR_NAME = "shared_imports"
    private const val MAX_STAGED_AGE_MS = 24L * 60L * 60L * 1000L

    /**
     * Extracts incoming URIs from Android ACTION_SEND, ACTION_SEND_MULTIPLE, or ACTION_VIEW intents.
     * Returns an empty list for launcher / non-share intents (e.g. ACTION_MAIN).
     */
    fun extractIncomingUris(intent: Intent?): List<Uri> {
        if (intent == null) return emptyList()
        val action = intent.action ?: return emptyList()
        val collected = LinkedHashSet<Uri>()

        when (action) {
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (streamUri != null) collected.add(streamUri)
                collectFromClipData(intent, collected)
                if (collected.isEmpty()) {
                    intent.data?.let { collected.add(it) }
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                @Suppress("DEPRECATION")
                val streamList: ArrayList<Uri>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                streamList?.forEach { collected.add(it) }
                collectFromClipData(intent, collected)
            }

            Intent.ACTION_VIEW -> {
                intent.data?.let { collected.add(it) }
                collectFromClipData(intent, collected)
            }

            else -> return emptyList()
        }

        return collected.toList()
    }

    private fun collectFromClipData(intent: Intent, target: MutableSet<Uri>) {
        val clip = intent.clipData ?: return
        for (i in 0 until clip.itemCount) {
            val uri = clip.getItemAt(i)?.uri
            if (uri != null) {
                target.add(uri)
            }
        }
    }

    /**
     * Copies incoming URIs verbatim into app cache before temporary URI permissions expire,
     * preserving original bytes, pixel dimensions, EXIF metadata, and PDF structure.
     */
    fun stageIncomingUris(context: Context, uris: List<Uri>): List<StagedIncomingFile> {
        if (uris.isEmpty()) return emptyList()
        val stagingRoot = File(context.cacheDir, STAGED_DIR_NAME).apply { mkdirs() }
        pruneOldStagedFiles(stagingRoot)

        val result = mutableListOf<StagedIncomingFile>()
        for (uri in uris) {
            try {
                val resolvedName = resolveDisplayName(context, uri)
                val resolvedMime = resolveMimeType(context, uri, resolvedName)
                val safeName = sanitizeFilename(resolvedName)
                val destDir = File(stagingRoot, UUID.randomUUID().toString().take(8)).apply { mkdirs() }
                val destFile = File(destDir, safeName)

                val copiedBytes = copyUriVerbatim(context, uri, destFile)
                if (copiedBytes <= 0L || !destFile.exists()) {
                    runCatching { destDir.deleteRecursively() }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }
                    continue
                }

                val lowerMime = resolvedMime.lowercase()
                val lowerName = safeName.lowercase()
                val isPdf = lowerMime == "application/pdf" || lowerName.endsWith(".pdf")
                val isImage = !isPdf && (
                    lowerMime.startsWith("image/") ||
                        lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
                        lowerName.endsWith(".png") || lowerName.endsWith(".webp") ||
                        lowerName.endsWith(".bmp") || lowerName.endsWith(".heic") ||
                        lowerName.endsWith(".heif") || lowerName.endsWith(".gif")
                    )
                val isConvertible = !isPdf && !isImage &&
                    DocumentImportConverter.isConvertibleDocument(resolvedMime, safeName)

                var pageCount = 0
                var firstPageLandscape = false
                var pixelWidth = 0
                var pixelHeight = 0

                if (isPdf) {
                    runCatching {
                        ParcelFileDescriptor.open(destFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                            PdfRenderer(pfd).use { renderer ->
                                pageCount = renderer.pageCount
                                if (pageCount > 0) {
                                    renderer.openPage(0).use { page ->
                                        pixelWidth = page.width
                                        pixelHeight = page.height
                                        firstPageLandscape = page.width > page.height
                                    }
                                }
                            }
                        }
                    }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }
                } else if (isImage) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(destFile.absolutePath, opts)
                    var w = opts.outWidth.coerceAtLeast(0)
                    var h = opts.outHeight.coerceAtLeast(0)
                    val rotated = runCatching {
                        val exif = ExifInterface(destFile.absolutePath)
                        val o = exif.getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                        o == ExifInterface.ORIENTATION_ROTATE_90 ||
                            o == ExifInterface.ORIENTATION_ROTATE_270 ||
                            o == ExifInterface.ORIENTATION_TRANSPOSE ||
                            o == ExifInterface.ORIENTATION_TRANSVERSE
                    }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }.getOrDefault(false)
                    if (rotated && w > 0 && h > 0) {
                        val tmp = w
                        w = h
                        h = tmp
                    }
                    pixelWidth = w
                    pixelHeight = h
                    firstPageLandscape = w > h
                    pageCount = 1
                }

                result += StagedIncomingFile(
                    file = destFile,
                    sourceUri = uri,
                    displayName = resolvedName,
                    mimeType = resolvedMime,
                    sizeBytes = copiedBytes,
                    isPdf = isPdf,
                    isImage = isImage,
                    isConvertibleDocument = isConvertible,
                    pixelWidth = pixelWidth,
                    pixelHeight = pixelHeight,
                    pageCount = pageCount,
                    firstPageIsLandscape = firstPageLandscape
                )
            } catch (ignoredEx: Throwable) {
            // Skip unreadable/revoked URI entries without crashing the app
            com.example.util.AppLogger.d("IncomingShareHelper", "Ignored Throwable", ignoredEx)
        }
        }
        return result
    }

    /**
     * Prints staged file(s) directly at their original aspect ratio, orientation, and quality.
     */
    fun printStagedFilesOriginal(context: Context, stagedFiles: List<StagedIncomingFile>): Boolean {
        if (stagedFiles.isEmpty()) return false
        val first = stagedFiles.first()
        if (stagedFiles.size == 1 && first.isPdf) {
            return PdfPrintHelper.printPdfFile(
                context = context,
                file = first.file,
                jobName = first.displayName.substringBeforeLast('.').ifBlank { "Shared Document" },
                paperSize = PaperSize.A4,
                orientation = SheetOrientation.AUTO,
                forceSimplex = true,
                dpi = 300
            )
        }
        if (stagedFiles.size == 1 && first.isImage) {
            return PdfPrintHelper.printImageFileAsOriginalPdf(
                context = context,
                imageFile = first.file,
                jobName = first.displayName.substringBeforeLast('.').ifBlank { "Shared Photo" }
            )
        }
        // Multiple images -> compose multi-page PDF preserving each image's original aspect & orientation
        if (stagedFiles.all { it.isImage }) {
            return printMultipleImagesAsOriginalPdf(
                context = context,
                images = stagedFiles.map { it.file },
                jobName = first.displayName.substringBeforeLast('.').ifBlank { "Shared Photos" }
            )
        }
        // Fallback: if first item is a PDF, print it directly; otherwise wrap images/PDFs
        val firstPdf = stagedFiles.firstOrNull { it.isPdf }
        if (firstPdf != null) {
            return PdfPrintHelper.printPdfFile(
                context = context,
                file = firstPdf.file,
                jobName = firstPdf.displayName.substringBeforeLast('.').ifBlank { "Shared Document" },
                paperSize = PaperSize.A4,
                orientation = SheetOrientation.AUTO,
                forceSimplex = true,
                dpi = 300
            )
        }
        val firstImage = stagedFiles.firstOrNull { it.isImage }
        if (firstImage != null) {
            return PdfPrintHelper.printImageFileAsOriginalPdf(
                context = context,
                imageFile = firstImage.file,
                jobName = firstImage.displayName.substringBeforeLast('.')
            )
        }
        return false
    }

    private fun printMultipleImagesAsOriginalPdf(
        context: Context,
        images: List<File>,
        jobName: String
    ): Boolean {
        if (images.isEmpty()) return false
        return try {
            val outPdf = File(AndroidCompatUtils.sharedExportsDir(context), "share_multi_print_${UUID.randomUUID()}.pdf")
            val doc = PdfDocument()
            var pagesWritten = 0
            try {
                for (imgFile in images) {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(imgFile.absolutePath, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) continue

                    var sample = 1
                    val maxDim = 2800
                    while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                        sample *= 2
                    }
                    val decoded = BitmapFactory.decodeFile(
                        imgFile.absolutePath,
                        BitmapFactory.Options().apply {
                            inSampleSize = sample
                            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                        }
                    ) ?: continue

                    val exifMatrix = runCatching {
                        val exif = ExifInterface(imgFile.absolutePath)
                        PdfPrintHelper.exifOrientationMatrix(
                            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                        )
                    }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }.getOrNull()

                    val bmp = if (exifMatrix != null) {
                        android.graphics.Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, exifMatrix, true).also {
                            if (it !== decoded) decoded.recycle()
                        }
                    } else {
                        decoded
                    }

                    val longPt = 842f
                    val scale = longPt / maxOf(bmp.width, bmp.height).toFloat()
                    val pw = (bmp.width * scale).toInt().coerceAtLeast(72)
                    val ph = (bmp.height * scale).toInt().coerceAtLeast(72)

                    val pageInfo = PdfDocument.PageInfo.Builder(pw, ph, pagesWritten + 1).create()
                    val page = doc.startPage(pageInfo)
                    page.canvas.drawColor(android.graphics.Color.WHITE)
                    page.canvas.drawBitmap(
                        bmp,
                        null,
                        android.graphics.RectF(0f, 0f, pw.toFloat(), ph.toFloat()),
                        android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
                    )
                    doc.finishPage(page)
                    bmp.recycle()
                    pagesWritten++
                }
                if (pagesWritten == 0) {
                    runCatching { outPdf.delete() }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }
                    return false
                }
                FileOutputStream(outPdf).use { fos ->
                    doc.writeTo(fos)
                    fos.flush()
                }
            } catch (writeErr: Throwable) {
                runCatching { outPdf.delete() }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }
                throw writeErr
            } finally {
                runCatching { doc.close() }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }
            }

            PdfPrintHelper.printPdfFile(
                context = context,
                file = outPdf,
                jobName = jobName,
                paperSize = PaperSize.A4,
                orientation = SheetOrientation.AUTO,
                forceSimplex = true,
                dpi = 300
            )
        } catch (_: Throwable) {
            false
        }
    }

    private fun copyUriVerbatim(context: Context, uri: Uri, dest: File): Long {
        var total = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output ->
                val buffer = ByteArray(65536)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    total += read
                }
                output.flush()
            }
        } ?: return 0L
        return total
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                val candidate = cursor.getString(idx)
                                if (!candidate.isNullOrBlank()) return candidate
                            }
                        }
                    }
            }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Shared File" } ?: "Shared File"
    }

    private fun resolveMimeType(context: Context, uri: Uri, fileName: String): String {
        val resolverType = runCatching { context.contentResolver.getType(uri) }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }.getOrNull()
        if (!resolverType.isNullOrBlank() && resolverType != "application/octet-stream") {
            return resolverType
        }
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".heic") || lower.endsWith(".heif") -> "image/heif"
            lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            lower.endsWith(".pptx") -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            lower.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            lower.endsWith(".txt") || lower.endsWith(".md") || lower.endsWith(".log") -> "text/plain"
            lower.endsWith(".csv") -> "text/csv"
            lower.endsWith(".html") || lower.endsWith(".htm") -> "text/html"
            lower.endsWith(".rtf") -> "application/rtf"
            else -> resolverType ?: "application/octet-stream"
        }
    }

    private fun sanitizeFilename(raw: String): String {
        val cleaned = raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        return cleaned.ifBlank { "shared_document_${System.currentTimeMillis()}" }
    }

    private fun pruneOldStagedFiles(dir: File) {
        val cutoff = System.currentTimeMillis() - MAX_STAGED_AGE_MS
        runCatching {
            dir.listFiles()?.forEach { child ->
                if (child.lastModified() < cutoff) {
                    child.deleteRecursively()
                }
            }
        }.onFailure { com.example.util.AppLogger.d("IncomingShareHelper", "Operation failed", it) }
    }

    fun formatReadableFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(java.util.Locale.US, "%.2f MB", mb)
    }
}
