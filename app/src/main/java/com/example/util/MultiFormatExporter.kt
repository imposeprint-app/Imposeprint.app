package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import com.example.model.ComposedSheet
import com.example.model.ExportFormat
import com.example.model.ExportImageColorMode
import com.example.model.ExportOptions
import com.example.model.HtmlExportTheme
import com.example.model.OfficeExportMode
import com.example.model.PageItem
import com.example.model.PdfEditableTextBlock
import com.example.model.PptxSlideAspect
import com.example.model.SheetConfig
import com.example.model.SheetSelectionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Multi-format export engine supporting PDF, JPG, PNG, WebP, DOCX, PPTX, and TXT.
 * Handles SAF output URIs (with reliable temp-file buffering & "wt" truncation),
 * zero-permission scoped MediaStore Quick Save (Downloads & Pictures on API 29+),
 * and cache file generation for Share & Recents.
 */
object MultiFormatExporter {

    data class QuickSaveResult(
        val success: Boolean,
        val displayLocation: String = "",
        val savedUri: Uri? = null,
        val savedFileName: String = "",
        val savedCount: Int = 0,
        val errorMessage: String? = null,
        val stagedCacheFile: File? = null
    )

    /**
     * Resolves the subset of sheets to export according to duplex [filter] and [options]
     * (All Sheets, Current Sheet, or Custom Range like "1-3, 5").
     */
    fun resolveTargetSheets(
        sheets: List<ComposedSheet>,
        filter: SheetExportFilter,
        options: ExportOptions
    ): List<ComposedSheet> {
        val filtered = PdfExporter.filterSheets(sheets, filter)
        if (filtered.isEmpty()) return emptyList()
        return when (options.effectiveSheetSelectionMode) {
            SheetSelectionMode.CURRENT_SHEET -> {
                val idx = options.selectedSheetIndex.coerceIn(0, filtered.lastIndex)
                listOf(filtered[idx])
            }
            SheetSelectionMode.CUSTOM_RANGE -> {
                val indices = ExportOptions.parseSheetRange(options.sheetRangeSpec, filtered.size)
                if (indices.isEmpty()) emptyList() else indices.map { filtered[it] }
            }
            SheetSelectionMode.ALL_SHEETS -> filtered
        }
    }

    /**
     * Builds a sanitized output filename with the exact extension for the chosen format & sheet count.
     */
    fun buildOutputFileName(
        baseName: String,
        format: ExportFormat,
        sheetCount: Int,
        singleSheetOnly: Boolean,
        appendDateStamp: Boolean = false
    ): String {
        val cleanedBase = PrepressRenderCommons.sanitizeFileName(
            ExportFormat.stripKnownExtension(baseName),
            fallback = "ImposePrint_Document"
        )
        val stampedBase = if (appendDateStamp) {
            val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            if (cleanedBase.endsWith("_$stamp")) cleanedBase else "${cleanedBase}_$stamp"
        } else {
            cleanedBase
        }
        val ext = format.resolveOutputExtension(sheetCount, singleSheetOnly)
        return "$stampedBase.$ext"
    }

    /**
     * Exports composed sheets to a SAF [outputUri] in any supported [ExportFormat].
     * Always buffers to a verified local temp file first before writing to SAF to avoid
     * 0-byte or truncated files on cloud storage providers (Google Drive, OneDrive, etc.).
     */
    suspend fun exportToUri(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        outputUri: Uri,
        filter: SheetExportFilter = SheetExportFilter.ALL,
        options: ExportOptions = ExportOptions(),
        workspacePages: List<PageItem> = emptyList()
    ): Boolean {
        val (ok, stagedFile) = exportToUriWithStaging(
            context = context,
            sheets = sheets,
            config = config,
            outputUri = outputUri,
            filter = filter,
            options = options,
            suggestedBaseName = config.documentTitle.ifBlank { "Document" },
            workspacePages = workspacePages
        )
        if (stagedFile != null) {
            try { stagedFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("MultiFormatExporter", "Ignored Exception", ignoredEx) }
        }
        return ok
    }

    /**
     * Renders the document ONCE to a local staged cache file, copies it reliably to [outputUri],
     * and returns `Pair(true, stagedFile)` on success so callers (e.g. Recents registration) can
     * reuse the exact rendered bytes without re-rendering the entire document a second time.
     * Caller owns deleting the returned file when non-null.
     */
    suspend fun exportToUriWithStaging(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        outputUri: Uri,
        filter: SheetExportFilter = SheetExportFilter.ALL,
        options: ExportOptions = ExportOptions(),
        suggestedBaseName: String = config.documentTitle.ifBlank { "Document" },
        workspacePages: List<PageItem> = emptyList(),
        sheetsAlreadyFiltered: Boolean = false
    ): Pair<Boolean, File?> = withContext(Dispatchers.IO) {
        val targetSheets = if (sheetsAlreadyFiltered) sheets else resolveTargetSheets(sheets, filter, options)
        if (targetSheets.isEmpty()) return@withContext false to null

        val stagedFile = exportToCacheFile(
            context = context,
            sheets = targetSheets,
            config = config,
            suggestedBaseName = suggestedBaseName,
            filter = SheetExportFilter.ALL,
            options = options,
            tempPrefix = "saf_export_",
            workspacePages = workspacePages,
            sheetsAlreadyFiltered = true
        ) ?: return@withContext false to null

        try {
            if (!stagedFile.exists() || stagedFile.length() <= 0L) {
                try { stagedFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("MultiFormatExporter", "Ignored Exception", ignoredEx) }
                return@withContext false to null
            }
            val outStream = openReliableOutputStream(context, outputUri)
            if (outStream == null) {
                try { stagedFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("MultiFormatExporter", "Ignored Exception", ignoredEx) }
                return@withContext false to null
            }
            outStream.use { out ->
                stagedFile.inputStream().use { input ->
                    input.copyTo(out)
                }
                out.flush()
            }
            true to stagedFile
        } catch (ce: kotlinx.coroutines.CancellationException) {
            try { stagedFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("MultiFormatExporter", "Ignored Exception", ignoredEx) }
            throw ce
        } catch (e: Exception) {
            AppLogger.w("MultiFormatExporter", "Staged export failed", e)
            try { stagedFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("MultiFormatExporter", "Ignored Exception", ignoredEx) }
            false to null
        }
    }

    /**
     * Exports composed sheets to a cache file (for Share, Recents history, or SAF staging).
     */
    suspend fun exportToCacheFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        suggestedBaseName: String,
        filter: SheetExportFilter = SheetExportFilter.ALL,
        options: ExportOptions = ExportOptions(),
        tempPrefix: String = "export_",
        workspacePages: List<PageItem> = emptyList(),
        sheetsAlreadyFiltered: Boolean = false
    ): File? = withContext(Dispatchers.IO) {
        val targetSheets = if (sheetsAlreadyFiltered) sheets else resolveTargetSheets(sheets, filter, options)
        if (targetSheets.isEmpty()) return@withContext null

        if (options.format == ExportFormat.PDF) {
            return@withContext PdfExporter.exportToCachePdf(
                context = context,
                sheets = targetSheets,
                config = config,
                suggestedFileName = buildOutputFileName(
                    baseName = suggestedBaseName,
                    format = ExportFormat.PDF,
                    sheetCount = targetSheets.size,
                    singleSheetOnly = options.singleSheetOnly,
                    appendDateStamp = options.appendDateStamp
                ),
                filter = SheetExportFilter.ALL,
                highResolutionMode = options.highResolutionPdf,
                workspacePages = workspacePages,
                pdfOptimizationPreset = options.pdfOptimizationPreset
            )
        }

        val workspacePageLookup = if (workspacePages.isNotEmpty()) {
            workspacePages.associateBy { it.id }
        } else {
            emptyMap()
        }
        val finalName = buildOutputFileName(
            baseName = suggestedBaseName,
            format = options.format,
            sheetCount = targetSheets.size,
            singleSheetOnly = options.singleSheetOnly,
            appendDateStamp = options.appendDateStamp
        )
        val outFile = File(AndroidCompatUtils.sharedExportsDir(context), "${tempPrefix}${System.currentTimeMillis()}_$finalName")
        if (outFile.exists()) outFile.delete()
        val workerConcurrency = PerformanceGovernor.currentProfile(context).cpuWorkerCount

        val ok = when {
            options.format.isImageFormat -> {
                writeImagesToFile(targetSheets, config, options, outFile, workspacePageLookup, workerConcurrency)
            }
            options.format == ExportFormat.DOCX -> {
                writeDocxToFile(context, targetSheets, config, options, outFile, workspacePageLookup, workerConcurrency)
            }
            options.format == ExportFormat.PPTX -> {
                writePptxToFile(context, targetSheets, config, options, outFile, workspacePageLookup, workerConcurrency)
            }
            options.format == ExportFormat.RTF -> {
                writeRtfToFile(context, targetSheets, config, options, outFile, workspacePageLookup, workerConcurrency)
            }
            options.format == ExportFormat.HTML -> {
                writeHtmlToFile(context, targetSheets, config, options, outFile, workspacePageLookup, workerConcurrency)
            }
            options.format == ExportFormat.MARKDOWN -> {
                writeMarkdownToFile(context, targetSheets, config, options, outFile, workspacePageLookup, workerConcurrency)
            }
            options.format == ExportFormat.JSON -> {
                writeJsonToFile(context, targetSheets, config, options, outFile, workspacePageLookup, workerConcurrency)
            }
            options.format == ExportFormat.TXT -> {
                writeTxtToFile(context, targetSheets, config, options, outFile, workspacePageLookup, workerConcurrency)
            }
            else -> false
        }

        if (ok && outFile.exists() && outFile.length() > 0L) {
            outFile
        } else {
            try { outFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("MultiFormatExporter", "Ignored Exception", ignoredEx) }
            null
        }
    }

    /**
     * Zero-permission Quick Save supporting Android 8 (API 26) through Android 16 (API 36+):
     * - Android 10+ (API 29+): uses scoped MediaStore into `Pictures/PageWeaver/` (images)
     *   or `Downloads/PageWeaver/` (PDF / Office / Web & Text).
     * - Android 8–9 (API 26–28): saves cleanly without broad storage permissions into app-scoped
     *   external storage (`Pictures/PageWeaver` or `Documents/PageWeaver`) and returns a shareable
     *   FileProvider `content://` URI.
     */
    suspend fun quickSaveToDeviceMediaStore(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        suggestedBaseName: String,
        filter: SheetExportFilter = SheetExportFilter.ALL,
        options: ExportOptions = ExportOptions(),
        keepStagedCacheFile: Boolean = false,
        workspacePages: List<PageItem> = emptyList(),
        sheetsAlreadyFiltered: Boolean = false
    ): QuickSaveResult = withContext(Dispatchers.IO) {
        val targetSheets = if (sheetsAlreadyFiltered) sheets else resolveTargetSheets(sheets, filter, options)
        if (targetSheets.isEmpty()) {
            return@withContext QuickSaveResult(
                success = false,
                errorMessage = "No sheets available to export."
            )
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return@withContext quickSaveLegacyAppExternal(
                context = context,
                targetSheets = targetSheets,
                config = config,
                suggestedBaseName = suggestedBaseName,
                options = options,
                keepStagedCacheFile = keepStagedCacheFile,
                workspacePages = workspacePages
            )
        }

        val workspacePageLookup = if (workspacePages.isNotEmpty()) {
            workspacePages.associateBy { it.id }
        } else {
            emptyMap()
        }
        val rawCleanedBase = PrepressRenderCommons.sanitizeFileName(
            ExportFormat.stripKnownExtension(suggestedBaseName),
            fallback = "ImposePrint_Document"
        )
        val cleanedBase = if (options.appendDateStamp) {
            val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            if (rawCleanedBase.endsWith("_$stamp")) rawCleanedBase else "${rawCleanedBase}_$stamp"
        } else {
            rawCleanedBase
        }

        try {
            // Image formats -> save individual crisp images directly to Pictures/PageWeaver (with Downloads fallback for WebP/strict OEMs).
            // When keepStagedCacheFile is true, tee the already-encoded bytes into a single cache image or ZIP bundle so Recents
            // never needs a second full-document render pass.
            if (options.format.isImageFormat) {
                var savedCount = 0
                var firstUri: Uri? = null
                var lastFileName = ""
                var usedDownloadsFallback = false
                val stagedFile: File? = if (keepStagedCacheFile) {
                    val stagedName = buildOutputFileName(cleanedBase, options.format, targetSheets.size, options.singleSheetOnly, appendDateStamp = false)
                    File(AndroidCompatUtils.sharedExportsDir(context), "qsave_${System.currentTimeMillis()}_$stagedName").also {
                        if (it.exists()) it.delete()
                    }
                } else null
                var stagedZipOut: ZipOutputStream? = null
                var stagedSingleWritten = false
                try {
                    if (stagedFile != null && targetSheets.size > 1) {
                        stagedZipOut = ZipOutputStream(FileOutputStream(stagedFile))
                    }
                    // Render and encode sheets concurrently across all CPU cores in bounded chunks so peak RAM stays flat
                    val workerCount = PerformanceGovernor.currentProfile(context).cpuWorkerCount
                    val chunkSize = workerCount.coerceIn(1, 6)
                    for (chunkStart in targetSheets.indices step chunkSize) {
                        val chunkEnd = minOf(chunkStart + chunkSize, targetSheets.size)
                        val chunkSlice = targetSheets.subList(chunkStart, chunkEnd)
                        val encodedChunk = ParallelComputeEngine.mapIndexedParallelOrdered(
                            items = chunkSlice,
                            concurrency = workerCount
                        ) { localIdx, sheet ->
                            val bmp = renderSheetToBitmap(sheet, config, options.imageDpiScale, workspacePageLookup, options.imageColorMode)
                            try {
                                (chunkStart + localIdx) to encodeBitmapToBytes(bmp, options.format, options.imageQuality)
                            } finally {
                                if (!bmp.isRecycled) bmp.recycle()
                            }
                        }

                        for ((idx, encodedBytes) in encodedChunk) {
                            if (encodedBytes == null) continue
                            val suffix = if (targetSheets.size > 1) "_sheet_${idx + 1}" else ""
                            val fileName = "${cleanedBase}${suffix}.${options.format.extension}"

                            val galleryValues = ContentValues().apply {
                                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                                put(MediaStore.MediaColumns.MIME_TYPE, options.format.mimeType)
                                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ImposePrint")
                                put(MediaStore.MediaColumns.IS_PENDING, 1)
                            }
                            var targetUri = runCatching {
                                context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, galleryValues)
                            }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }.getOrNull()
                            var activeValues = galleryValues

                            if (targetUri == null) {
                                val downloadValues = ContentValues().apply {
                                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                                    put(MediaStore.MediaColumns.MIME_TYPE, options.format.mimeType)
                                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ImposePrint")
                                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                                }
                                targetUri = runCatching {
                                    context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, downloadValues)
                                }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }.getOrNull()
                                if (targetUri != null) {
                                    usedDownloadsFallback = true
                                    activeValues = downloadValues
                                }
                            }

                            val uri = targetUri ?: continue
                            try {
                                val outStream = context.contentResolver.openOutputStream(uri)
                                    ?: throw IllegalStateException("Unable to open gallery output stream")
                                outStream.use { out ->
                                    out.write(encodedBytes)
                                    out.flush()
                                }
                                activeValues.clear()
                                activeValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                                context.contentResolver.update(uri, activeValues, null, null)
                                if (firstUri == null) firstUri = uri
                                lastFileName = fileName
                                savedCount++

                                // Tee the already-encoded image bytes into the staged Recents file without re-rendering
                                if (stagedZipOut != null) {
                                    runCatching {
                                        val entryName = String.format(Locale.US, "sheet_%03d.%s", idx + 1, options.format.extension)
                                        stagedZipOut.putNextEntry(ZipEntry(entryName))
                                        stagedZipOut.write(encodedBytes)
                                        stagedZipOut.closeEntry()
                                    }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                                } else if (stagedFile != null && !stagedSingleWritten) {
                                    stagedSingleWritten = runCatching {
                                        FileOutputStream(stagedFile).use { out ->
                                            out.write(encodedBytes)
                                            out.flush()
                                        }
                                        true
                                    }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }.getOrDefault(false)
                                }
                            } catch (e: Exception) {
                                runCatching { context.contentResolver.delete(uri, null, null) }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                                throw e
                            }
                        }
                    }
                    runCatching {
                        stagedZipOut?.finish()
                        stagedZipOut?.close()
                        stagedZipOut = null
                    }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                } catch (t: Throwable) {
                    try { stagedFile?.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("MultiFormatExporter", "Ignored Exception", ignoredEx) }
                    throw t
                } finally {
                    runCatching { stagedZipOut?.close() }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                }
                val validStaged = if (savedCount > 0 && stagedFile != null && stagedFile.exists() && stagedFile.length() > 0L) {
                    stagedFile
                } else {
                    try { stagedFile?.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("MultiFormatExporter", "Ignored Exception", ignoredEx) }
                    null
                }
                return@withContext if (savedCount > 0) {
                    val location = if (usedDownloadsFallback) "Downloads/ImposePrint" else "Pictures/ImposePrint"
                    QuickSaveResult(
                        success = true,
                        displayLocation = location,
                        savedUri = firstUri,
                        savedFileName = if (savedCount == 1) lastFileName else "$cleanedBase ($savedCount ${options.format.shortLabel} images)",
                        savedCount = savedCount,
                        stagedCacheFile = validStaged
                    )
                } else {
                    QuickSaveResult(success = false, errorMessage = "Could not save ${options.format.shortLabel} images to device storage.")
                }
            }

            // Document formats (PDF, Office, Web & Text) -> save directly to Downloads/ImposePrint
            val fileName = buildOutputFileName(cleanedBase, options.format, targetSheets.size, options.singleSheetOnly, appendDateStamp = false)
            val cacheFile = exportToCacheFile(
                context = context,
                sheets = targetSheets,
                config = config,
                suggestedBaseName = cleanedBase,
                filter = SheetExportFilter.ALL,
                options = options.copy(appendDateStamp = false),
                tempPrefix = "qsave_",
                workspacePages = workspacePages,
                sheetsAlreadyFiltered = true
            ) ?: return@withContext QuickSaveResult(success = false, errorMessage = "Failed to generate ${options.format.shortLabel} file.")

            var handOffCacheFile = false
            try {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, options.format.mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ImposePrint")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                var uri = runCatching {
                    context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }.getOrNull()

                // Some OEM MediaStore providers reject OOXML MIME types; retry with generic binary MIME so the .pptx/.docx extension is preserved
                if (uri == null) {
                    values.put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                    uri = runCatching {
                        context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }.getOrNull()
                }

                if (uri == null) {
                    return@withContext QuickSaveResult(success = false, errorMessage = "Could not create ${options.format.shortLabel} file in Downloads.")
                }

                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        cacheFile.inputStream().use { input -> input.copyTo(out) }
                        out.flush()
                    } ?: throw IllegalStateException("Unable to open output stream for Downloads.")
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                    handOffCacheFile = keepStagedCacheFile && cacheFile.exists() && cacheFile.length() > 0L
                    QuickSaveResult(
                        success = true,
                        displayLocation = "Downloads/ImposePrint",
                        savedUri = uri,
                        savedFileName = fileName,
                        savedCount = 1,
                        stagedCacheFile = if (handOffCacheFile) cacheFile else null
                    )
                } catch (e: Exception) {
                    runCatching { context.contentResolver.delete(uri, null, null) }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                    throw e
                }
            } finally {
                if (!handOffCacheFile) {
                    try { cacheFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("MultiFormatExporter", "Ignored Exception", ignoredEx) }
                }
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Quick save failed", t)
            QuickSaveResult(
                success = false,
                errorMessage = t.localizedMessage ?: "Failed to save ${options.format.shortLabel} file."
            )
        }
    }

    /**
     * Android 8.0–9.0 (API 26–28) zero-permission Quick Save into app-scoped external storage
     * (`Android/data/<pkg>/files/Pictures/PageWeaver` or `Documents/PageWeaver`) with FileProvider URI.
     */
    private suspend fun quickSaveLegacyAppExternal(
        context: Context,
        targetSheets: List<ComposedSheet>,
        config: SheetConfig,
        suggestedBaseName: String,
        options: ExportOptions,
        keepStagedCacheFile: Boolean,
        workspacePages: List<PageItem>
    ): QuickSaveResult {
        val workspacePageLookup = if (workspacePages.isNotEmpty()) {
            workspacePages.associateBy { it.id }
        } else {
            emptyMap()
        }
        val rawCleanedBase = PrepressRenderCommons.sanitizeFileName(
            ExportFormat.stripKnownExtension(suggestedBaseName),
            fallback = "ImposePrint_Document"
        )
        val cleanedBase = if (options.appendDateStamp) {
            val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            if (rawCleanedBase.endsWith("_$stamp")) rawCleanedBase else "${rawCleanedBase}_$stamp"
        } else {
            rawCleanedBase
        }
        val envType = if (options.format.isImageFormat) {
            Environment.DIRECTORY_PICTURES
        } else {
            Environment.DIRECTORY_DOCUMENTS
        }
        val rootDir = context.getExternalFilesDir(envType)
            ?: context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: context.filesDir
        val outDir = File(rootDir, "ImposePrint").apply {
            if (!exists()) mkdirs()
        }
        val locationLabel = if (options.format.isImageFormat) {
            "App Pictures/ImposePrint"
        } else {
            "App Documents/ImposePrint"
        }

        return try {
            if (options.format.isImageFormat) {
                var savedCount = 0
                var firstUri: Uri? = null
                var lastFileName = ""
                val stagedFile: File? = if (keepStagedCacheFile) {
                    val stagedName = buildOutputFileName(cleanedBase, options.format, targetSheets.size, options.singleSheetOnly, appendDateStamp = false)
                    File(AndroidCompatUtils.sharedExportsDir(context), "qsave_${System.currentTimeMillis()}_$stagedName").also {
                        if (it.exists()) it.delete()
                    }
                } else null
                var stagedZipOut: ZipOutputStream? = null
                var stagedSingleWritten = false
                try {
                    if (stagedFile != null && targetSheets.size > 1) {
                        stagedZipOut = ZipOutputStream(FileOutputStream(stagedFile))
                    }
                    val workerCount = PerformanceGovernor.currentProfile(context).cpuWorkerCount
                    val chunkSize = workerCount.coerceIn(1, 6)
                    for (chunkStart in targetSheets.indices step chunkSize) {
                        val chunkEnd = minOf(chunkStart + chunkSize, targetSheets.size)
                        val chunkSlice = targetSheets.subList(chunkStart, chunkEnd)
                        val encodedChunk = ParallelComputeEngine.mapIndexedParallelOrdered(
                            items = chunkSlice,
                            concurrency = workerCount
                        ) { localIdx, sheet ->
                            val bmp = renderSheetToBitmap(sheet, config, options.imageDpiScale, workspacePageLookup, options.imageColorMode)
                            try {
                                (chunkStart + localIdx) to encodeBitmapToBytes(bmp, options.format, options.imageQuality)
                            } finally {
                                if (!bmp.isRecycled) bmp.recycle()
                            }
                        }

                        for ((idx, encodedBytes) in encodedChunk) {
                            if (encodedBytes == null) continue
                            val suffix = if (targetSheets.size > 1) "_sheet_${idx + 1}" else ""
                            val destFile = AndroidCompatUtils.resolveUniqueFile(
                                dir = outDir,
                                baseName = "${cleanedBase}${suffix}",
                                extension = options.format.extension
                            )
                            FileOutputStream(destFile).use { out ->
                                out.write(encodedBytes)
                                out.flush()
                            }
                            val contentUri = AndroidCompatUtils.safeFileProviderUri(context, destFile)
                            if (firstUri == null) firstUri = contentUri
                            lastFileName = destFile.name
                            savedCount++

                            if (stagedZipOut != null) {
                                runCatching {
                                    val entryName = String.format(Locale.US, "sheet_%03d.%s", idx + 1, options.format.extension)
                                    stagedZipOut.putNextEntry(ZipEntry(entryName))
                                    stagedZipOut.write(encodedBytes)
                                    stagedZipOut.closeEntry()
                                }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                            } else if (stagedFile != null && !stagedSingleWritten) {
                                stagedSingleWritten = runCatching {
                                    FileOutputStream(stagedFile).use { out ->
                                        out.write(encodedBytes)
                                        out.flush()
                                    }
                                    true
                                }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }.getOrDefault(false)
                            }
                        }
                    }
                    runCatching {
                        stagedZipOut?.finish()
                        stagedZipOut?.close()
                        stagedZipOut = null
                    }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                } catch (t: Throwable) {
                    runCatching { stagedFile?.delete() }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                    throw t
                } finally {
                    runCatching { stagedZipOut?.close() }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                }
                val validStaged = if (savedCount > 0 && stagedFile != null && stagedFile.exists() && stagedFile.length() > 0L) {
                    stagedFile
                } else {
                    runCatching { stagedFile?.delete() }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                    null
                }
                if (savedCount > 0) {
                    QuickSaveResult(
                        success = true,
                        displayLocation = locationLabel,
                        savedUri = firstUri,
                        savedFileName = if (savedCount == 1) lastFileName else "$cleanedBase ($savedCount ${options.format.shortLabel} images)",
                        savedCount = savedCount,
                        stagedCacheFile = validStaged
                    )
                } else {
                    QuickSaveResult(success = false, errorMessage = "Could not save ${options.format.shortLabel} images to device storage.")
                }
            } else {
                val cacheFile = exportToCacheFile(
                    context = context,
                    sheets = targetSheets,
                    config = config,
                    suggestedBaseName = cleanedBase,
                    filter = SheetExportFilter.ALL,
                    options = options.copy(appendDateStamp = false),
                    tempPrefix = "qsave_",
                    workspacePages = workspacePages,
                    sheetsAlreadyFiltered = true
                ) ?: return QuickSaveResult(success = false, errorMessage = "Failed to generate ${options.format.shortLabel} file.")

                var handOffCacheFile = false
                try {
                    val outExt = options.format.resolveOutputExtension(targetSheets.size, options.singleSheetOnly)
                    val destFile = AndroidCompatUtils.resolveUniqueFile(outDir, cleanedBase, outExt)
                    cacheFile.inputStream().use { input ->
                        FileOutputStream(destFile).use { out ->
                            input.copyTo(out)
                            out.flush()
                        }
                    }
                    val contentUri = AndroidCompatUtils.safeFileProviderUri(context, destFile)
                    handOffCacheFile = keepStagedCacheFile && cacheFile.exists() && cacheFile.length() > 0L
                    QuickSaveResult(
                        success = true,
                        displayLocation = locationLabel,
                        savedUri = contentUri,
                        savedFileName = destFile.name,
                        savedCount = 1,
                        stagedCacheFile = if (handOffCacheFile) cacheFile else null
                    )
                } finally {
                    if (!handOffCacheFile) {
                        runCatching { cacheFile.delete() }.onFailure { com.example.util.AppLogger.d("MultiFormatExporter", "Operation failed", it) }
                    }
                }
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Quick save failed", t)
            QuickSaveResult(
                success = false,
                errorMessage = t.localizedMessage ?: "Failed to save ${options.format.shortLabel} file."
            )
        }
    }

    internal fun openReliableOutputStream(context: Context, uri: Uri): OutputStream? {
        return try {
            context.contentResolver.openOutputStream(uri, "wt")
        } catch (_: Exception) {
            try {
                context.contentResolver.openOutputStream(uri, "w")
            } catch (_: Exception) {
                context.contentResolver.openOutputStream(uri)
            }
        }
    }

    // =========================================================================
    // HIGH-RES SHEET RASTERIZER
    // =========================================================================

    private fun renderSheetToBitmap(
        sheet: ComposedSheet,
        config: SheetConfig,
        dpiScale: Float,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        colorMode: ExportImageColorMode = ExportImageColorMode.ORIGINAL
    ): Bitmap {
        val activeCellCount = sheet.cells.count { it.pageItem != null && !it.pageItem.isBlank }
        val multiUpBoost = if (activeCellCount >= 4 && dpiScale >= 3.0f) 1.12f else 1.0f
        val safeScale = (dpiScale * multiUpBoost).coerceIn(1.4f, 4.6f)
        val rawW = (sheet.sheetWidth * safeScale).toInt().coerceAtLeast(100)
        val rawH = (sheet.sheetHeight * safeScale).toInt().coerceAtLeast(100)
        // High-resolution print ceiling scaled safely to the device's heap tier (API 26–36)
        val maxEdge = AndroidCompatUtils.resolveMaxRasterEdgeForHeap(
            maxHeapBytes = Runtime.getRuntime().maxMemory(),
            isLowRamDevice = false
        )
        val clampFactor = if (maxOf(rawW, rawH) > maxEdge) {
            maxEdge.toFloat() / maxOf(rawW, rawH).toFloat()
        } else 1f
        val finalScale = safeScale * clampFactor
        val bmpW = (sheet.sheetWidth * finalScale).toInt().coerceAtLeast(100)
        val bmpH = (sheet.sheetHeight * finalScale).toInt().coerceAtLeast(100)

        val bitmap = try {
            Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        } catch (_: OutOfMemoryError) {
            try {
                Bitmap.createBitmap((bmpW * 0.78f).toInt().coerceAtLeast(100), (bmpH * 0.78f).toInt().coerceAtLeast(100), Bitmap.Config.ARGB_8888)
            } catch (_: OutOfMemoryError) {
                Bitmap.createBitmap((bmpW * 0.60f).toInt().coerceAtLeast(100), (bmpH * 0.60f).toInt().coerceAtLeast(100), Bitmap.Config.RGB_565)
            }
        }
        val actualScale = bitmap.width.toFloat() / sheet.sheetWidth.coerceAtLeast(1f)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        // Resolve full-resolution workspace bitmap buffers or exact 1:1 vector PDF cells directly
        PdfExporter.drawSheetToCanvas(
            canvas = canvas,
            sheet = sheet,
            config = config,
            scale = actualScale,
            isExport = true,
            highResBitmapOverrides = emptyMap(),
            streamExactPdfCells = true,
            workspacePageLookup = workspacePageLookup,
            bypassPreviewDownscale = false
        )

        if (colorMode != ExportImageColorMode.ORIGINAL) {
            val matrix = ColorMatrix().apply {
                setSaturation(0f)
                if (colorMode == ExportImageColorMode.HIGH_CONTRAST_BW) {
                    val contrast = 1.65f
                    val translate = (-0.5f * contrast + 0.5f) * 255f + 12f
                    postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                contrast, 0f, 0f, 0f, translate,
                                0f, contrast, 0f, 0f, translate,
                                0f, 0f, contrast, 0f, translate,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
            }
            val filterPaint = Paint().apply {
                colorFilter = ColorMatrixColorFilter(matrix)
            }
            canvas.drawBitmap(bitmap, 0f, 0f, filterPaint)
        }
        return bitmap
    }

    private fun encodeBitmapToBytes(
        bitmap: Bitmap,
        format: ExportFormat,
        quality: Int
    ): ByteArray? {
        val q = quality.coerceIn(ExportOptions.MIN_QUALITY, ExportOptions.MAX_QUALITY)
        if (format == ExportFormat.BMP || format == ExportFormat.TIFF) {
            val w = bitmap.width
            val h = bitmap.height
            if (w <= 0 || h <= 0) return null
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val targetDpi = ExportOptions.computeTargetDpi(q)
            return if (format == ExportFormat.BMP) {
                encodeRgbPixelsToBmp(pixels, w, h, targetDpi)
            } else {
                encodeRgbPixelsToTiff(pixels, w, h, targetDpi)
            }
        }
        val baos = ByteArrayOutputStream()
        val ok = when (format) {
            ExportFormat.PNG -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
            ExportFormat.WEBP -> {
                var encoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val webpFmt = if (q >= 100) {
                        Bitmap.CompressFormat.WEBP_LOSSLESS
                    } else {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    }
                    bitmap.compress(webpFmt, q, baos)
                } else {
                    @Suppress("DEPRECATION")
                    bitmap.compress(Bitmap.CompressFormat.WEBP, q, baos)
                }
                if (!encoded || baos.size() == 0) {
                    baos.reset()
                    @Suppress("DEPRECATION")
                    encoded = bitmap.compress(Bitmap.CompressFormat.WEBP, q, baos)
                }
                encoded
            }
            else -> bitmap.compress(Bitmap.CompressFormat.JPEG, q, baos)
        }
        if (!ok || baos.size() == 0) return null
        return baos.toByteArray()
    }

    /**
     * Pure-Kotlin uncompressed 24-bit Windows BMP (DIB BITMAPINFOHEADER) encoder with DPI metadata.
     * Works identically on Android 8–16 and JVM unit tests with zero native codec dependencies.
     */
    internal fun encodeRgbPixelsToBmp(
        pixels: IntArray,
        width: Int,
        height: Int,
        dpi: Int = 300
    ): ByteArray {
        require(width > 0 && height > 0 && pixels.size >= width * height)
        val rowStride = (width * 3 + 3) and 3.inv()
        val pixelDataSize = rowStride * height
        val fileSize = 54 + pixelDataSize
        val pixelsPerMeter = (dpi.coerceIn(72, 1200) * 39.3701).toInt()
        val out = ByteArray(fileSize)

        // BITMAPFILEHEADER (14 bytes)
        out[0] = 'B'.code.toByte()
        out[1] = 'M'.code.toByte()
        writeLe32(out, 2, fileSize)
        writeLe32(out, 10, 54) // Pixel data offset

        // BITMAPINFOHEADER (40 bytes)
        writeLe32(out, 14, 40) // Header size
        writeLe32(out, 18, width)
        writeLe32(out, 22, height) // Bottom-up DIB
        writeLe16(out, 26, 1) // Color planes
        writeLe16(out, 28, 24) // Bits per pixel (24-bit BGR)
        writeLe32(out, 30, 0) // BI_RGB uncompressed
        writeLe32(out, 34, pixelDataSize)
        writeLe32(out, 38, pixelsPerMeter)
        writeLe32(out, 42, pixelsPerMeter)

        // Bottom-up BGR scanlines
        var dstRowOffset = 54
        for (y in height - 1 downTo 0) {
            val srcRow = y * width
            var dst = dstRowOffset
            for (x in 0 until width) {
                val argb = pixels[srcRow + x]
                out[dst] = (argb and 0xFF).toByte()          // B
                out[dst + 1] = ((argb ushr 8) and 0xFF).toByte() // G
                out[dst + 2] = ((argb ushr 16) and 0xFF).toByte() // R
                dst += 3
            }
            dstRowOffset += rowStride
        }
        return out
    }

    /**
     * Pure-Kotlin Baseline TIFF 6.0 encoder (Little-Endian, 24-bit uncompressed RGB, single strip)
     * with embedded XResolution / YResolution rational DPI tags for print-shop pipelines.
     */
    internal fun encodeRgbPixelsToTiff(
        pixels: IntArray,
        width: Int,
        height: Int,
        dpi: Int = 300
    ): ByteArray {
        require(width > 0 && height > 0 && pixels.size >= width * height)
        val entryCount = 12
        val headerSize = 8
        val ifdOffset = headerSize
        val ifdSize = 2 + (entryCount * 12) + 4 // 150 bytes
        val extraOffset = ifdOffset + ifdSize    // 158
        val bitsPerSampleOffset = extraOffset    // 6 bytes (3 x SHORT)
        val xResOffset = bitsPerSampleOffset + 6 // 8 bytes (RATIONAL)
        val yResOffset = xResOffset + 8          // 8 bytes (RATIONAL)
        val stripOffset = yResOffset + 8         // 180
        val stripByteCount = width * height * 3
        val totalSize = stripOffset + stripByteCount
        val out = ByteArray(totalSize)

        // TIFF Header: Little-endian "II", magic 42, first IFD offset = 8
        out[0] = 'I'.code.toByte()
        out[1] = 'I'.code.toByte()
        writeLe16(out, 2, 42)
        writeLe32(out, 4, ifdOffset)

        // IFD entries (sorted strictly ascending by TIFF tag ID per Baseline TIFF 6.0 spec)
        writeLe16(out, ifdOffset, entryCount)
        var pos = ifdOffset + 2
        fun writeIfdEntry(tag: Int, type: Int, count: Int, valueOrOffset: Int) {
            writeLe16(out, pos, tag)
            writeLe16(out, pos + 2, type)
            writeLe32(out, pos + 4, count)
            writeLe32(out, pos + 8, valueOrOffset)
            pos += 12
        }
        val safeDpi = dpi.coerceIn(72, 1200)
        writeIfdEntry(256, 4, 1, width)                  // ImageWidth (LONG)
        writeIfdEntry(257, 4, 1, height)                 // ImageLength (LONG)
        writeIfdEntry(258, 3, 3, bitsPerSampleOffset)    // BitsPerSample (3x SHORT -> 8,8,8)
        writeIfdEntry(259, 3, 1, 1)                      // Compression = 1 (None)
        writeIfdEntry(262, 3, 1, 2)                      // PhotometricInterpretation = 2 (RGB)
        writeIfdEntry(273, 4, 1, stripOffset)            // StripOffsets (LONG)
        writeIfdEntry(277, 3, 1, 3)                      // SamplesPerPixel = 3
        writeIfdEntry(278, 4, 1, height)                 // RowsPerStrip = height
        writeIfdEntry(279, 4, 1, stripByteCount)         // StripByteCounts (LONG)
        writeIfdEntry(282, 5, 1, xResOffset)             // XResolution (RATIONAL)
        writeIfdEntry(283, 5, 1, yResOffset)             // YResolution (RATIONAL)
        writeIfdEntry(296, 3, 1, 2)                      // ResolutionUnit = 2 (Inch)
        writeLe32(out, pos, 0) // Next IFD offset = 0

        // Out-of-line tag values
        writeLe16(out, bitsPerSampleOffset, 8)
        writeLe16(out, bitsPerSampleOffset + 2, 8)
        writeLe16(out, bitsPerSampleOffset + 4, 8)
        writeLe32(out, xResOffset, safeDpi)
        writeLe32(out, xResOffset + 4, 1)
        writeLe32(out, yResOffset, safeDpi)
        writeLe32(out, yResOffset + 4, 1)

        // Top-down RGB pixel strip
        var dst = stripOffset
        for (i in 0 until width * height) {
            val argb = pixels[i]
            out[dst] = ((argb ushr 16) and 0xFF).toByte() // R
            out[dst + 1] = ((argb ushr 8) and 0xFF).toByte() // G
            out[dst + 2] = (argb and 0xFF).toByte() // B
            dst += 3
        }
        return out
    }

    private fun writeLe16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    private fun writeLe32(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun compressBitmapToStream(
        bitmap: Bitmap,
        format: ExportFormat,
        quality: Int,
        out: OutputStream
    ): Boolean {
        val bytes = encodeBitmapToBytes(bitmap, format, quality) ?: return false
        out.write(bytes)
        return true
    }

    // =========================================================================
    // 1. IMAGE (JPG / PNG / WebP) WRITER (SINGLE FILE OR ZIP BUNDLE)
    // =========================================================================

    private suspend fun writeImagesToFile(
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            if (sheets.size == 1) {
                val bmp = renderSheetToBitmap(sheets.first(), config, options.imageDpiScale, workspacePageLookup, options.imageColorMode)
                try {
                    val ok = FileOutputStream(outFile).use { out ->
                        val written = compressBitmapToStream(bmp, options.format, options.imageQuality, out)
                        out.flush()
                        written
                    }
                    ok
                } finally {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            } else {
                var writtenEntries = 0
                val chunkSize = workerConcurrency.coerceIn(1, 6)
                ZipOutputStream(FileOutputStream(outFile)).use { zos ->
                    for (chunkStart in sheets.indices step chunkSize) {
                        val chunkEnd = minOf(chunkStart + chunkSize, sheets.size)
                        val slice = sheets.subList(chunkStart, chunkEnd)
                        val encoded = ParallelComputeEngine.mapIndexedParallelOrdered(
                            items = slice,
                            concurrency = workerConcurrency
                        ) { localIdx, sheet ->
                            val bmp = renderSheetToBitmap(sheet, config, options.imageDpiScale, workspacePageLookup, options.imageColorMode)
                            try {
                                (chunkStart + localIdx) to encodeBitmapToBytes(bmp, options.format, options.imageQuality)
                            } finally {
                                if (!bmp.isRecycled) bmp.recycle()
                            }
                        }
                        for ((index, bytes) in encoded) {
                            if (bytes != null) {
                                val entryName = String.format(Locale.US, "sheet_%03d.%s", index + 1, options.format.extension)
                                zos.putNextEntry(ZipEntry(entryName))
                                zos.write(bytes)
                                zos.closeEntry()
                                writtenEntries++
                            }
                        }
                    }
                    zos.finish()
                }
                writtenEntries > 0
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    // =========================================================================
    // 2. DOCX (OOXML WORD DOCUMENT) WRITER
    // =========================================================================

    internal fun shouldUseLosslessPngForOffice(quality: Int): Boolean {
        return quality.coerceIn(ExportOptions.MIN_QUALITY, ExportOptions.MAX_QUALITY) >= 90
    }

    /**
     * Shared multi-core rasterization and PNG/JPEG encoding loop for OOXML office exports (DOCX & PPTX).
     */
    private suspend fun renderSheetsToOfficeMedia(
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        includeTextNotes: Boolean,
        formatLabel: String,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): List<DocxSheetMedia> {
        val quality = options.imageQuality.coerceIn(ExportOptions.MIN_QUALITY, ExportOptions.MAX_QUALITY)
        val usePng = shouldUseLosslessPngForOffice(quality)
        return ParallelComputeEngine.mapIndexedParallelOrdered(
            items = sheets,
            concurrency = workerConcurrency
        ) { idx, sheet ->
            val bmp = renderSheetToBitmap(sheet, config, options.imageDpiScale, workspacePageLookup)
            try {
                val baos = ByteArrayOutputStream()
                val compressed = if (usePng) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
                } else {
                    bmp.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                }
                if (!compressed || baos.size() == 0) {
                    throw IllegalStateException("Failed to encode $formatLabel sheet ${idx + 1} image")
                }
                val notes = if (includeTextNotes) {
                    sheet.cells.mapNotNull { it.pageItem }
                        .flatMap { it.textEdits }
                        .map { it.text.trim() }
                        .filter { it.isNotEmpty() }
                } else emptyList()
                DocxSheetMedia(
                    index = idx + 1,
                    jpegBytes = baos.toByteArray(),
                    widthPt = sheet.sheetWidth,
                    heightPt = sheet.sheetHeight,
                    extractedTextLines = notes,
                    isPng = usePng
                )
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    private fun resolveExportAuthor(config: SheetConfig): String {
        if (config.sanitizeMetadata) return ""
        return config.pdfAuthor.trim().ifBlank { "ImposePrint" }
    }

    private suspend fun writeDocxToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Document" }
            val authorName = resolveExportAuthor(config)
            if (options.officeExportMode == OfficeExportMode.VISUAL_SNAPSHOT) {
                val mediaItems = renderSheetsToOfficeMedia(
                    sheets = sheets,
                    config = config,
                    options = options,
                    includeTextNotes = true,
                    formatLabel = "DOCX",
                    workspacePageLookup = workspacePageLookup,
                    workerConcurrency = workerConcurrency
                )
                writeDocxPackage(mediaItems, title, outFile, authorName = authorName, insertPageBreaks = options.insertPageBreaks)
            } else {
                PdfOcrAndEditHelper.initIfNeeded(context)
                val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                    sheets = sheets,
                    mode = options.officeExportMode,
                    imageQuality = options.imageQuality,
                    workspacePageLookup = workspacePageLookup,
                    workerConcurrency = workerConcurrency
                ) { page ->
                    val snapBmp = page.effectiveBitmap
                    NativeOfficeCodeExporter.encodeBitmapForOffice(snapBmp, options.imageQuality)
                }
                if (structuredPages.isEmpty()) return false
                NativeOfficeCodeExporter.writeNativeDocxPackage(
                    pages = structuredPages,
                    title = title,
                    outFile = outFile,
                    authorName = authorName,
                    includeComments = options.includeComments,
                    includeSpeakerNotes = options.includeSpeakerNotes,
                    insertPageBreaks = options.insertPageBreaks
                )
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    internal data class DocxSheetMedia(
        val index: Int,
        val jpegBytes: ByteArray,
        val widthPt: Float,
        val heightPt: Float,
        val extractedTextLines: List<String> = emptyList(),
        val isPng: Boolean = false
    ) {
        val mediaExtension: String get() = if (isPng) "png" else "jpg"
    }

    internal fun writeDocxPackage(
        sheets: List<DocxSheetMedia>,
        title: String,
        outFile: File,
        authorName: String = "ImposePrint",
        insertPageBreaks: Boolean = true
    ) {
        val firstW = sheets.firstOrNull()?.widthPt ?: 595f
        val firstH = sheets.firstOrNull()?.heightPt ?: 842f
        val pgWTwips = (firstW * 20f).toInt().coerceAtLeast(2880)
        val pgHTwips = (firstH * 20f).toInt().coerceAtLeast(2880)
        val isLandscape = firstW > firstH

        val relsXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
            sheets.forEach { s ->
                append("""<Relationship Id="rId${s.index}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/sheet_${s.index}.${s.mediaExtension}"/>""")
            }
            append("""</Relationships>""")
        }

        val bodyXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """)
            append("""xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" """)
            append("""xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" """)
            append("""xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" """)
            append("""xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
            append("<w:body>")

            val pageContentMaxW = (firstW - 36f).coerceAtLeast(200f)
            val pageContentMaxH = (firstH - 36f).coerceAtLeast(200f)

            sheets.forEachIndexed { idx, s ->
                // Convert points to EMUs (1 pt = 12700 EMU), proportionally fitting mixed-orientation sheets inside page margins
                val sheetW = s.widthPt.coerceAtLeast(1f)
                val sheetH = s.heightPt.coerceAtLeast(1f)
                val fitScale = minOf(pageContentMaxW / sheetW, pageContentMaxH / sheetH)
                val fittedW = (sheetW * fitScale).coerceAtLeast(100f)
                val fittedH = (sheetH * fitScale).coerceAtLeast(100f)
                val cx = (fittedW * 12700f).toLong()
                val cy = (fittedH * 12700f).toLong()
                val docPrId = idx * 2 + 1
                val picNvId = idx * 2 + 2

                append("<w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr><w:r><w:drawing>")
                append("""<wp:inline distT="0" distB="0" distL="0" distR="0">""")
                append("""<wp:extent cx="$cx" cy="$cy"/>""")
                append("""<wp:docPr id="$docPrId" name="Sheet ${s.index}"/>""")
                append("""<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
                append("""<pic:pic>""")
                append("""<pic:nvPicPr><pic:cNvPr id="$picNvId" name="sheet_${s.index}.${s.mediaExtension}"/><pic:cNvPicPr/></pic:nvPicPr>""")
                append("""<pic:blipFill><a:blip r:embed="rId${s.index}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""")
                append("""<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>""")
                append("""</pic:pic></a:graphicData></a:graphic></wp:inline>""")
                append("</w:drawing></w:r></w:p>")

                // Include any inline text edits as selectable Word paragraphs below if desired?
                // Keep page layout clean; only add page break between sheets.
                if (insertPageBreaks && idx < sheets.lastIndex) {
                    append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                }
            }

            append("<w:sectPr>")
            append("""<w:pgSz w:w="$pgWTwips" w:h="$pgHTwips"${if (isLandscape) """ w:orient="landscape"""" else ""}/>""")
            append("""<w:pgMar w:top="360" w:right="360" w:bottom="360" w:left="360" w:header="240" w:footer="240" w:gutter="0"/>""")
            append("</w:sectPr></w:body></w:document>")
        }

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Default Extension="jpg" ContentType="image/jpeg"/>
  <Default Extension="png" ContentType="image/png"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
</Relationships>"""

        val corePropsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/">
  <dc:title>${escapeXml(title)}</dc:title>
  <dc:creator>${escapeXml(authorName)}</dc:creator>
</cp:coreProperties>"""

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipString(zos, "[Content_Types].xml", contentTypesXml)
            putZipString(zos, "_rels/.rels", rootRelsXml)
            putZipString(zos, "docProps/core.xml", corePropsXml)
            putZipString(zos, "word/_rels/document.xml.rels", relsXml)
            putZipString(zos, "word/document.xml", bodyXml)
            sheets.forEach { s ->
                zos.putNextEntry(ZipEntry("word/media/sheet_${s.index}.${s.mediaExtension}"))
                zos.write(s.jpegBytes)
                zos.closeEntry()
            }
            zos.finish()
        }
    }

    // =========================================================================
    // 3. PPTX (OOXML POWERPOINT DECK) WRITER
    // =========================================================================

    private suspend fun writePptxToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Presentation" }
            val authorName = resolveExportAuthor(config)
            if (options.officeExportMode == OfficeExportMode.VISUAL_SNAPSHOT) {
                val mediaItems = renderSheetsToOfficeMedia(
                    sheets = sheets,
                    config = config,
                    options = options,
                    includeTextNotes = false,
                    formatLabel = "PPTX",
                    workspacePageLookup = workspacePageLookup,
                    workerConcurrency = workerConcurrency
                )
                writePptxPackage(
                    sheets = mediaItems,
                    outFile = outFile,
                    title = title,
                    authorName = authorName,
                    slideAspect = options.pptxSlideAspect
                )
            } else {
                PdfOcrAndEditHelper.initIfNeeded(context)
                val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                    sheets = sheets,
                    mode = options.officeExportMode,
                    imageQuality = options.imageQuality,
                    workspacePageLookup = workspacePageLookup,
                    workerConcurrency = workerConcurrency
                ) { page ->
                    val snapBmp = page.effectiveBitmap
                    NativeOfficeCodeExporter.encodeBitmapForOffice(snapBmp, options.imageQuality)
                }
                if (structuredPages.isEmpty()) return false
                NativeOfficeCodeExporter.writeNativePptxPackage(
                    pages = structuredPages,
                    title = title,
                    outFile = outFile,
                    authorName = authorName,
                    slideAspect = options.pptxSlideAspect,
                    includeComments = options.includeComments,
                    includeSpeakerNotes = options.includeSpeakerNotes
                )
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    internal fun writePptxPackage(
        sheets: List<DocxSheetMedia>,
        outFile: File,
        title: String = "ImposePrint Presentation",
        authorName: String = "ImposePrint",
        slideAspect: PptxSlideAspect = PptxSlideAspect.MATCH_SHEET
    ) {
        val firstW = sheets.firstOrNull()?.widthPt ?: 960f
        val firstH = sheets.firstOrNull()?.heightPt ?: 540f
        // PowerPoint valid slide range: 1 inch (914400 EMU) to 56 inches (51206400 EMU)
        val (slideCx, slideCy) = when (slideAspect) {
            PptxSlideAspect.WIDESCREEN_16_9 -> slideAspect.widthEmu to slideAspect.heightEmu
            PptxSlideAspect.CLASSIC_4_3 -> slideAspect.widthEmu to slideAspect.heightEmu
            PptxSlideAspect.MATCH_SHEET -> (firstW * 12700f).toLong().coerceIn(914400L, 51206400L) to
                (firstH * 12700f).toLong().coerceIn(914400L, 51206400L)
        }

        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val isoNow = isoFormat.format(Date())

        val contentTypesXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            append("""<Default Extension="xml" ContentType="application/xml"/>""")
            append("""<Default Extension="jpg" ContentType="image/jpeg"/>""")
            append("""<Default Extension="jpeg" ContentType="image/jpeg"/>""")
            append("""<Default Extension="png" ContentType="image/png"/>""")
            append("""<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
            append("""<Override PartName="/ppt/presProps.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presProps+xml"/>""")
            append("""<Override PartName="/ppt/viewProps.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.viewProps+xml"/>""")
            append("""<Override PartName="/ppt/tableStyles.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.tableStyles+xml"/>""")
            append("""<Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>""")
            append("""<Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>""")
            append("""<Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>""")
            sheets.forEach { s ->
                append("""<Override PartName="/ppt/slides/slide${s.index}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
            }
            append("""<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>""")
            append("""<Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>""")
            append("""</Types>""")
        }

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
</Relationships>"""

        val corePropsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:dcmitype="http://purl.org/dc/dcmitype/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
  <dc:title>${escapeXml(title)}</dc:title>
  <dc:creator>${escapeXml(authorName)}</dc:creator>
  <cp:lastModifiedBy>${escapeXml(authorName)}</cp:lastModifiedBy>
  <cp:revision>1</cp:revision>
  <dcterms:created xsi:type="dcterms:W3CDTF">$isoNow</dcterms:created>
  <dcterms:modified xsi:type="dcterms:W3CDTF">$isoNow</dcterms:modified>
</cp:coreProperties>"""

        val appPropsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties" xmlns:vt="http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes">
  <Application>ImposePrint</Application>
  <PresentationFormat>Custom</PresentationFormat>
  <Slides>${sheets.size}</Slides>
  <Notes>0</Notes>
  <HiddenSlides>0</HiddenSlides>
  <ScaleCrop>false</ScaleCrop>
  <LinksUpToDate>false</LinksUpToDate>
  <SharedDoc>false</SharedDoc>
  <HyperlinksChanged>false</HyperlinksChanged>
</Properties>"""

        val presRelsXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
            append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="slideMasters/slideMaster1.xml"/>""")
            append("""<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/presProps" Target="presProps.xml"/>""")
            append("""<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/viewProps" Target="viewProps.xml"/>""")
            append("""<Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/tableStyles" Target="tableStyles.xml"/>""")
            sheets.forEachIndexed { idx, s ->
                val relNum = 5 + idx
                append("""<Relationship Id="rId$relNum" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${s.index}.xml"/>""")
            }
            append("""</Relationships>""")
        }

        val presentationXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" saveSubsetFonts="1">""")
            append("""<p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst>""")
            append("<p:sldIdLst>")
            sheets.forEachIndexed { idx, _ ->
                val relNum = 5 + idx
                append("""<p:sldId id="${256 + idx}" r:id="rId$relNum"/>""")
            }
            append("</p:sldIdLst>")
            append("""<p:sldSz cx="$slideCx" cy="$slideCy" type="custom"/>""")
            append("""<p:notesSz cx="6858000" cy="9144000"/>""")
            append("""<p:defaultTextStyle><a:defPPr><a:defRPr lang="en-US"/></a:defPPr></p:defaultTextStyle>""")
            append("</p:presentation>")
        }

        val presPropsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentationPr xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"/>"""

        val viewPropsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:viewPr xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:normalViewPr><p:restoredLeft sz="15620"/><p:restoredTop sz="94660"/></p:normalViewPr>
  <p:slideViewPr><p:cSldViewPr><p:cViewPr varScale="1"><p:scale><a:sx n="100" d="100"/><a:sy n="100" d="100"/></p:scale><p:origin x="0" y="0"/></p:cViewPr></p:cSldViewPr></p:slideViewPr>
  <p:gridSpacing cx="72008" cy="72008"/>
</p:viewPr>"""

        val tableStylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:tblStyleLst xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" def="{5C22544A-7EE6-4342-B048-85BDC9FD1C3A}"/>"""

        val themeXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="Office Theme">
  <a:themeElements>
    <a:clrScheme name="Office">
      <a:dk1><a:sysClr val="windowText" lastClr="000000"/></a:dk1>
      <a:lt1><a:sysClr val="window" lastClr="FFFFFF"/></a:lt1>
      <a:dk2><a:srgbClr val="1F497D"/></a:dk2>
      <a:lt2><a:srgbClr val="EEECE1"/></a:lt2>
      <a:accent1><a:srgbClr val="4F81BD"/></a:accent1>
      <a:accent2><a:srgbClr val="C0504D"/></a:accent2>
      <a:accent3><a:srgbClr val="9BBB59"/></a:accent3>
      <a:accent4><a:srgbClr val="8064A2"/></a:accent4>
      <a:accent5><a:srgbClr val="4BACC6"/></a:accent5>
      <a:accent6><a:srgbClr val="F79646"/></a:accent6>
      <a:hlink><a:srgbClr val="0000FF"/></a:hlink>
      <a:folHlink><a:srgbClr val="800080"/></a:folHlink>
    </a:clrScheme>
    <a:fontScheme name="Office">
      <a:majorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:majorFont>
      <a:minorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:minorFont>
    </a:fontScheme>
    <a:fmtScheme name="Office">
      <a:fillStyleLst>
        <a:solidFill><a:schemeClr val="phClr"/></a:solidFill>
        <a:solidFill><a:schemeClr val="phClr"/></a:solidFill>
        <a:solidFill><a:schemeClr val="phClr"/></a:solidFill>
      </a:fillStyleLst>
      <a:lnStyleLst>
        <a:ln w="9525"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln>
        <a:ln w="25400"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln>
        <a:ln w="38100"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln>
      </a:lnStyleLst>
      <a:effectStyleLst>
        <a:effectStyle><a:effectLst/></a:effectStyle>
        <a:effectStyle><a:effectLst/></a:effectStyle>
        <a:effectStyle><a:effectLst/></a:effectStyle>
      </a:effectStyleLst>
      <a:bgFillStyleLst>
        <a:solidFill><a:schemeClr val="phClr"/></a:solidFill>
        <a:solidFill><a:schemeClr val="phClr"/></a:solidFill>
        <a:solidFill><a:schemeClr val="phClr"/></a:solidFill>
      </a:bgFillStyleLst>
    </a:fmtScheme>
  </a:themeElements>
  <a:objectDefaults/>
  <a:extraClrSchemeLst/>
</a:theme>"""

        val slideMasterXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:bg><p:bgPr><a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill><a:effectLst/></p:bgPr></p:bg>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
    </p:spTree>
  </p:cSld>
  <p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>
  <p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst>
  <p:txStyles>
    <p:titleStyle><a:lvl1pPr><a:defRPr sz="4400" lang="en-US"/></a:lvl1pPr></p:titleStyle>
    <p:bodyStyle><a:lvl1pPr><a:defRPr sz="3200" lang="en-US"/></a:lvl1pPr></p:bodyStyle>
    <p:otherStyle><a:defPPr><a:defRPr lang="en-US"/></a:defPPr></p:otherStyle>
  </p:txStyles>
</p:sldMaster>"""

        val slideMasterRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
</Relationships>"""

        val slideLayoutXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank" preserve="1">
  <p:cSld name="Blank">
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
    </p:spTree>
  </p:cSld>
  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
</p:sldLayout>"""

        val slideLayoutRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/>
</Relationships>"""

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipString(zos, "[Content_Types].xml", contentTypesXml)
            putZipString(zos, "_rels/.rels", rootRelsXml)
            putZipString(zos, "docProps/core.xml", corePropsXml)
            putZipString(zos, "docProps/app.xml", appPropsXml)
            putZipString(zos, "ppt/presentation.xml", presentationXml)
            putZipString(zos, "ppt/_rels/presentation.xml.rels", presRelsXml)
            putZipString(zos, "ppt/presProps.xml", presPropsXml)
            putZipString(zos, "ppt/viewProps.xml", viewPropsXml)
            putZipString(zos, "ppt/tableStyles.xml", tableStylesXml)
            putZipString(zos, "ppt/theme/theme1.xml", themeXml)
            putZipString(zos, "ppt/slideMasters/slideMaster1.xml", slideMasterXml)
            putZipString(zos, "ppt/slideMasters/_rels/slideMaster1.xml.rels", slideMasterRelsXml)
            putZipString(zos, "ppt/slideLayouts/slideLayout1.xml", slideLayoutXml)
            putZipString(zos, "ppt/slideLayouts/_rels/slideLayout1.xml.rels", slideLayoutRelsXml)

            sheets.forEach { s ->
                val imgAspect = (s.widthPt / s.heightPt.coerceAtLeast(1f)).coerceAtLeast(0.1f)
                val slideAspect = slideCx.toFloat() / slideCy.toFloat()
                val drawCx: Long
                val drawCy: Long
                if (imgAspect > slideAspect) {
                    drawCx = slideCx
                    drawCy = (slideCx / imgAspect).toLong().coerceAtLeast(1L)
                } else {
                    drawCy = slideCy
                    drawCx = (slideCy * imgAspect).toLong().coerceAtLeast(1L)
                }
                val offX = ((slideCx - drawCx) / 2L).coerceAtLeast(0L)
                val offY = ((slideCy - drawCy) / 2L).coerceAtLeast(0L)

                val slideXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      <p:pic>
        <p:nvPicPr><p:cNvPr id="2" name="Sheet ${s.index}"/><p:cNvPicPr><a:picLocks noChangeAspect="1"/></p:cNvPicPr><p:nvPr/></p:nvPicPr>
        <p:blipFill><a:blip r:embed="rId2"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>
        <p:spPr>
          <a:xfrm><a:off x="$offX" y="$offY"/><a:ext cx="$drawCx" cy="$drawCy"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
        </p:spPr>
      </p:pic>
    </p:spTree>
  </p:cSld>
  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
</p:sld>"""

                val slideRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/slide_${s.index}.${s.mediaExtension}"/>
</Relationships>"""

                putZipString(zos, "ppt/slides/slide${s.index}.xml", slideXml)
                putZipString(zos, "ppt/slides/_rels/slide${s.index}.xml.rels", slideRelsXml)
                zos.putNextEntry(ZipEntry("ppt/media/slide_${s.index}.${s.mediaExtension}"))
                zos.write(s.jpegBytes)
                zos.closeEntry()
            }
            zos.finish()
        }
    }

    // =========================================================================
    // 4. PLAIN TEXT (.TXT) OCR + USER TEXT EDITS ANALYZER
    // =========================================================================

    internal data class MergedPageTextAnalysis(
        val mergedBlocks: List<PdfEditableTextBlock>,
        val formattedFullText: String,
        val replacedEdits: List<Pair<String, String>>,
        val addedEdits: List<String>
    )

    /**
     * Merges recognized OCR/PDF blocks on a page with user-authored [userEdits].
     * Edits matching an OCR block by ID or spatial overlap replace the original text in-place;
     * newly added custom text blocks are inserted in natural reading order.
     */
    internal fun mergeOcrBlocksWithUserEdits(
        ocrBlocks: List<PdfEditableTextBlock>,
        userEdits: List<PdfEditableTextBlock>
    ): MergedPageTextAnalysis {
        if (ocrBlocks.isEmpty() && userEdits.isEmpty()) {
            return MergedPageTextAnalysis(emptyList(), "", emptyList(), emptyList())
        }

        val remainingEdits = userEdits.toMutableList()
        val replacedEdits = mutableListOf<Pair<String, String>>()
        val merged = mutableListOf<PdfEditableTextBlock>()

        for (ocr in ocrBlocks) {
            val matchedIdx = remainingEdits.indexOfFirst { edit ->
                edit.id == ocr.id || blocksSignificantlyOverlap(ocr, edit)
            }
            if (matchedIdx >= 0) {
                val edit = remainingEdits.removeAt(matchedIdx)
                val cleanNew = edit.text.trim()
                val cleanOld = ocr.text.trim()
                if (cleanNew.isNotEmpty()) {
                    merged.add(edit)
                }
                if (cleanNew != cleanOld) {
                    replacedEdits.add(cleanOld to cleanNew)
                }
            } else {
                merged.add(ocr)
            }
        }

        val addedEdits = mutableListOf<String>()
        for (extra in remainingEdits) {
            val clean = extra.text.trim()
            if (clean.isNotEmpty()) {
                merged.add(extra)
                addedEdits.add(clean)
            }
        }

        val ordered = merged.sortedWith(
            compareBy<PdfEditableTextBlock>(
                { (((it.normalizedTop + it.normalizedBottom) * 0.5f) * 90f).toInt() },
                { it.normalizedLeft }
            )
        )
        val formatted = OcrImageEnhancer.formatRecognizedTextParagraphs(ordered)
        return MergedPageTextAnalysis(
            mergedBlocks = ordered,
            formattedFullText = formatted,
            replacedEdits = replacedEdits,
            addedEdits = addedEdits
        )
    }

    private fun blocksSignificantlyOverlap(a: PdfEditableTextBlock, b: PdfEditableTextBlock): Boolean {
        val interL = max(a.normalizedLeft, b.normalizedLeft)
        val interR = min(a.normalizedRight, b.normalizedRight)
        val interT = max(a.normalizedTop, b.normalizedTop)
        val interB = min(a.normalizedBottom, b.normalizedBottom)
        if (interR <= interL || interB <= interT) return false

        val interArea = (interR - interL) * (interB - interT)
        val areaA = (a.normalizedRight - a.normalizedLeft).coerceAtLeast(1e-4f) *
            (a.normalizedBottom - a.normalizedTop).coerceAtLeast(1e-4f)
        val areaB = (b.normalizedRight - b.normalizedLeft).coerceAtLeast(1e-4f) *
            (b.normalizedBottom - b.normalizedTop).coerceAtLeast(1e-4f)
        val union = (areaA + areaB - interArea).coerceAtLeast(1e-6f)
        val iou = interArea / union
        val minCover = interArea / min(areaA, areaB).coerceAtLeast(1e-6f)
        return iou >= 0.25f || minCover >= 0.45f
    }

    private suspend fun writeRtfToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Document" }
            PdfOcrAndEditHelper.initIfNeeded(context)
            val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                sheets = sheets,
                mode = OfficeExportMode.PURE_EDITABLE_TEXT,
                imageQuality = options.imageQuality,
                workspacePageLookup = workspacePageLookup,
                workerConcurrency = workerConcurrency
            ) { null }
            if (structuredPages.isEmpty()) return false
            NativeOfficeCodeExporter.writeRtfDocument(
                pages = structuredPages,
                title = title,
                outFile = outFile,
                authorName = resolveExportAuthor(config),
                includeComments = options.includeComments,
                includeSpeakerNotes = options.includeSpeakerNotes,
                insertPageBreaks = options.insertPageBreaks
            )
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    // =========================================================================
    // 5. STANDALONE HTML5 WEB DOCUMENT WRITER
    // =========================================================================

    private suspend fun writeHtmlToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Document" }
            PdfOcrAndEditHelper.initIfNeeded(context)
            val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                sheets = sheets,
                mode = OfficeExportMode.PURE_EDITABLE_TEXT,
                imageQuality = options.imageQuality,
                workspacePageLookup = workspacePageLookup,
                workerConcurrency = workerConcurrency
            ) { null }

            val sheetDataUris: List<String> = if (options.embedHtmlVisuals) {
                val htmlScale = options.imageDpiScale.coerceIn(1.3f, 2.8f)
                val q = options.imageQuality.coerceIn(55, 92)
                ParallelComputeEngine.mapIndexedParallelOrdered(
                    items = sheets,
                    concurrency = workerConcurrency
                ) { _, sheet ->
                    val bmp = renderSheetToBitmap(sheet, config, htmlScale, workspacePageLookup, ExportImageColorMode.ORIGINAL)
                    try {
                        val baos = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, q, baos)
                        "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                }
            } else emptyList()

            val html = buildHtmlDocumentString(
                title = title,
                author = resolveExportAuthor(config),
                pages = structuredPages,
                sheetImageDataUris = sheetDataUris,
                options = options
            )
            FileOutputStream(outFile).use { out ->
                out.write(html.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    internal fun buildHtmlDocumentString(
        title: String,
        author: String,
        pages: List<NativeOfficeCodeExporter.StructuredOfficePage>,
        sheetImageDataUris: List<String>,
        options: ExportOptions
    ): String {
        val safeTitle = escapeXml(title.ifBlank { "ImposePrint Document" })
        val themeCss = when (options.htmlTheme) {
            HtmlExportTheme.PAPER_LIGHT -> """
                :root { --bg:#f8fafc; --card:#ffffff; --fg:#0f172a; --muted:#475569; --accent:#2563eb; --border:#e2e8f0; --note-bg:#f1f5f9; }
            """.trimIndent()
            HtmlExportTheme.STUDIO_DARK -> """
                :root { --bg:#0b1120; --card:#111827; --fg:#f8fafc; --muted:#94a3b8; --accent:#38bdf8; --border:#1f2937; --note-bg:#1e293b; }
            """.trimIndent()
            HtmlExportTheme.AUTO -> """
                :root { --bg:#f8fafc; --card:#ffffff; --fg:#0f172a; --muted:#475569; --accent:#2563eb; --border:#e2e8f0; --note-bg:#f1f5f9; }
                @media (prefers-color-scheme: dark) {
                  :root { --bg:#0b1120; --card:#111827; --fg:#f8fafc; --muted:#94a3b8; --accent:#38bdf8; --border:#1f2937; --note-bg:#1e293b; }
                }
            """.trimIndent()
        }
        return buildString {
            appendLine("<!DOCTYPE html>")
            appendLine("<html lang=\"en\">")
            appendLine("<head>")
            appendLine("  <meta charset=\"UTF-8\"/>")
            appendLine("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"/>")
            if (author.isNotBlank()) {
                appendLine("  <meta name=\"author\" content=\"${escapeXml(author)}\"/>")
            }
            appendLine("  <title>$safeTitle</title>")
            appendLine("  <style>")
            appendLine("    $themeCss")
            appendLine("    * { box-sizing: border-box; }")
            appendLine("    body { margin:0; padding:24px 16px 48px; background:var(--bg); color:var(--fg); font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif; line-height:1.6; }")
            appendLine("    main { max-width:920px; margin:0 auto; }")
            appendLine("    header.doc-header { border-bottom:1px solid var(--border); padding-bottom:16px; margin-bottom:24px; }")
            appendLine("    header.doc-header h1 { margin:0 0 6px; font-size:1.75rem; }")
            appendLine("    .meta { color:var(--muted); font-size:0.875rem; }")
            appendLine("    nav.toc { display:flex; flex-wrap:wrap; gap:8px; margin:16px 0 24px; }")
            appendLine("    nav.toc a { color:var(--accent); text-decoration:none; border:1px solid var(--border); padding:4px 10px; border-radius:999px; font-size:0.82rem; background:var(--card); }")
            appendLine("    section.card { background:var(--card); border:1px solid var(--border); border-radius:16px; padding:20px; margin-bottom:20px; box-shadow:0 4px 16px rgba(0,0,0,0.04); }")
            appendLine("    section.card h2.page-label { margin:0 0 12px; font-size:0.95rem; color:var(--accent); letter-spacing:0.02em; }")
            appendLine("    img.sheet-visual { width:100%; height:auto; border-radius:10px; border:1px solid var(--border); display:block; margin-bottom:14px; }")
            appendLine("    .callout { background:var(--note-bg); border-left:3px solid var(--accent); padding:10px 14px; border-radius:8px; margin-top:12px; font-size:0.92rem; }")
            appendLine("    .comments ul { margin:6px 0 0; padding-left:20px; }")
            appendLine("    @media print { body { background:#fff; color:#000; padding:0; } nav.toc { display:none; } section.card { break-inside:avoid; box-shadow:none; border:none; padding:0; margin-bottom:18px; } }")
            appendLine("  </style>")
            appendLine("</head>")
            appendLine("<body><main>")
            appendLine("  <header class=\"doc-header\">")
            appendLine("    <h1>$safeTitle</h1>")
            val metaBits = buildList {
                if (author.isNotBlank()) add("Author: ${escapeXml(author)}")
                if (sheetImageDataUris.isNotEmpty()) add("${sheetImageDataUris.size} sheets")
                if (pages.isNotEmpty()) add("${pages.size} pages")
            }
            if (metaBits.isNotEmpty()) {
                appendLine("    <div class=\"meta\">${metaBits.joinToString(" &middot; ")}</div>")
            }
            appendLine("  </header>")

            val sectionCount = maxOf(sheetImageDataUris.size, pages.size)
            if (sectionCount > 1 && options.includePageHeaders) {
                appendLine("  <nav class=\"toc\" aria-label=\"Sections\">")
                if (sheetImageDataUris.isNotEmpty()) {
                    sheetImageDataUris.indices.forEach { idx ->
                        appendLine("    <a href=\"#sheet-${idx + 1}\">Sheet ${idx + 1}</a>")
                    }
                } else {
                    pages.forEach { p ->
                        appendLine("    <a href=\"#page-${p.pageIndex}\">Page ${p.pageIndex}</a>")
                    }
                }
                appendLine("  </nav>")
            }

            if (sheetImageDataUris.isNotEmpty()) {
                sheetImageDataUris.forEachIndexed { idx, dataUri ->
                    appendLine("  <section class=\"card\" id=\"sheet-${idx + 1}\">")
                    if (options.includePageHeaders) {
                        appendLine("    <h2 class=\"page-label\">Sheet ${idx + 1}</h2>")
                    }
                    appendLine("    <img class=\"sheet-visual\" src=\"$dataUri\" alt=\"Sheet ${idx + 1}\"/>")
                    appendLine("  </section>")
                }
            }

            pages.forEach { page ->
                val hasBody = page.textBlocks.isNotEmpty() ||
                    (options.includeSpeakerNotes && page.speakerNotes.isNotBlank()) ||
                    (options.includeComments && page.comments.any { it.text.isNotBlank() })
                if (!hasBody && sheetImageDataUris.isNotEmpty()) return@forEach

                appendLine("  <section class=\"card\" id=\"page-${page.pageIndex}\">")
                if (options.includePageHeaders) {
                    appendLine("    <h2 class=\"page-label\">Page ${page.pageIndex}: ${escapeXml(page.title)}</h2>")
                }
                var inList = false
                for (block in page.textBlocks) {
                    if (block.isBullet) {
                        if (!inList) {
                            appendLine("    <ul>")
                            inList = true
                        }
                        val clean = block.text.replaceFirst(Regex("^[•\\-*▪▸◦]\\s*"), "")
                        appendLine("      <li>${escapeXml(clean)}</li>")
                    } else {
                        if (inList) {
                            appendLine("    </ul>")
                            inList = false
                        }
                        if (block.isHeading) {
                            val lvl = (block.headingLevel.coerceIn(1, 3) + 1).coerceAtMost(4)
                            appendLine("    <h$lvl>${escapeXml(block.text)}</h$lvl>")
                        } else {
                            var inner = escapeXml(block.text)
                            if (block.isItalic) inner = "<em>$inner</em>"
                            if (block.isBold) inner = "<strong>$inner</strong>"
                            appendLine("    <p>$inner</p>")
                        }
                    }
                }
                if (inList) appendLine("    </ul>")

                if (options.includeSpeakerNotes && page.speakerNotes.isNotBlank()) {
                    appendLine("    <div class=\"callout\"><strong>Speaker Notes:</strong> ${escapeXml(page.speakerNotes)}</div>")
                }
                if (options.includeComments) {
                    val comments = page.comments.filter { it.text.isNotBlank() }
                    if (comments.isNotEmpty()) {
                        appendLine("    <div class=\"callout comments\"><strong>Review Comments</strong><ul>")
                        comments.forEach { c ->
                            val status = if (c.isResolved) " <em>[Resolved]</em>" else ""
                            appendLine("      <li><strong>${escapeXml(c.author.ifBlank { "Reviewer" })}</strong>$status: ${escapeXml(c.text.trim())}</li>")
                        }
                        appendLine("    </ul></div>")
                    }
                }
                appendLine("  </section>")
            }

            appendLine("</main></body></html>")
        }
    }

    // =========================================================================
    // 6. MARKDOWN (.MD) WRITER (Notion / Obsidian / GitHub Ready)
    // =========================================================================

    private suspend fun writeMarkdownToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Document" }
            PdfOcrAndEditHelper.initIfNeeded(context)
            val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                sheets = sheets,
                mode = OfficeExportMode.PURE_EDITABLE_TEXT,
                imageQuality = options.imageQuality,
                workspacePageLookup = workspacePageLookup,
                workerConcurrency = workerConcurrency
            ) { null }
            val md = buildMarkdownDocumentString(
                title = title,
                author = resolveExportAuthor(config),
                pages = structuredPages,
                options = options
            )
            FileOutputStream(outFile).use { out ->
                out.write(md.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    internal fun buildMarkdownDocumentString(
        title: String,
        author: String,
        pages: List<NativeOfficeCodeExporter.StructuredOfficePage>,
        options: ExportOptions
    ): String = buildString {
        appendLine("# ${title.ifBlank { "ImposePrint Document" }}")
        if (author.isNotBlank() && options.includePageHeaders) {
            appendLine()
            appendLine("_Author: ${author}_")
        }
        appendLine()

        if (pages.isEmpty()) {
            appendLine("_No readable text content found in the selected sheets._")
            return@buildString
        }

        pages.forEachIndexed { idx, page ->
            if (options.includePageHeaders) {
                if (idx > 0) {
                    appendLine("---")
                    appendLine()
                }
                appendLine("## Page ${page.pageIndex}: ${page.title}")
                appendLine()
            } else if (idx > 0) {
                appendLine()
            }

            if (page.textBlocks.isNotEmpty()) {
                for (block in page.textBlocks) {
                    if (block.isHeading) {
                        val hashes = "#".repeat((block.headingLevel.coerceIn(1, 3) + 1).coerceAtMost(4))
                        appendLine("$hashes ${block.text}")
                        appendLine()
                    } else if (block.isBullet) {
                        val clean = block.text.replaceFirst(Regex("^[•\\-*▪▸◦]\\s*"), "")
                        appendLine("- $clean")
                    } else {
                        val styled = when {
                            block.isBold && block.isItalic -> "***${block.text}***"
                            block.isBold -> "**${block.text}**"
                            block.isItalic -> "*${block.text}*"
                            else -> block.text
                        }
                        appendLine(styled)
                        appendLine()
                    }
                }
            } else {
                appendLine("_Image-only page (no selectable text extracted)._")
                appendLine()
            }

            if (options.includeSpeakerNotes && page.speakerNotes.isNotBlank()) {
                appendLine("> **Speaker Notes:** ${page.speakerNotes.replace("\n", "\n> ")}")
                appendLine()
            }

            if (options.includeComments) {
                val comments = page.comments.filter { it.text.isNotBlank() }
                if (comments.isNotEmpty()) {
                    appendLine("### Review Comments")
                    comments.forEach { c ->
                        val box = if (c.isResolved) "[x]" else "[ ]"
                        appendLine("- $box **${c.author.ifBlank { "Reviewer" }}**: ${c.text.trim()}")
                    }
                    appendLine()
                }
            }
        }
    }

    // =========================================================================
    // 7. STRUCTURED JSON (.JSON) WRITER (Pure-Kotlin UTF-8 Serializer)
    // =========================================================================

    private suspend fun writeJsonToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Document" }
            PdfOcrAndEditHelper.initIfNeeded(context)
            val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                sheets = sheets,
                mode = OfficeExportMode.PURE_EDITABLE_TEXT,
                imageQuality = options.imageQuality,
                workspacePageLookup = workspacePageLookup,
                workerConcurrency = workerConcurrency
            ) { null }
            val json = buildJsonDocumentString(
                title = title,
                author = resolveExportAuthor(config),
                config = config,
                sheetCount = sheets.size,
                pages = structuredPages,
                options = options
            )
            FileOutputStream(outFile).use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    internal fun buildJsonDocumentString(
        title: String,
        author: String,
        config: SheetConfig,
        sheetCount: Int,
        pages: List<NativeOfficeCodeExporter.StructuredOfficePage>,
        options: ExportOptions
    ): String {
        val isoNow = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        return buildString {
            appendLine("{")
            appendLine("  \"title\": \"${escapeJson(title.ifBlank { "ImposePrint Document" })}\",")
            appendLine("  \"author\": \"${escapeJson(author)}\",")
            appendLine("  \"exportedAt\": \"$isoNow\",")
            appendLine("  \"layout\": {")
            appendLine("    \"mode\": \"${escapeJson(config.layoutMode.label)}\",")
            appendLine("    \"imposition\": \"${escapeJson(config.impositionOrder.label)}\",")
            appendLine("    \"paperSize\": \"${escapeJson(config.paperSize.name)}\",")
            appendLine("    \"sheetCount\": $sheetCount")
            appendLine("  },")
            appendLine("  \"pages\": [")
            pages.forEachIndexed { pIdx, page ->
                appendLine("    {")
                appendLine("      \"pageIndex\": ${page.pageIndex},")
                appendLine("      \"title\": \"${escapeJson(page.title)}\",")
                appendLine("      \"widthPt\": ${"%.1f".format(Locale.US, page.widthPt)},")
                appendLine("      \"heightPt\": ${"%.1f".format(Locale.US, page.heightPt)},")
                if (options.includeSpeakerNotes) {
                    appendLine("      \"speakerNotes\": \"${escapeJson(page.speakerNotes)}\",")
                }
                if (options.includeComments) {
                    val activeComments = page.comments.filter { it.text.isNotBlank() }
                    append("      \"comments\": [")
                    if (activeComments.isNotEmpty()) {
                        appendLine()
                        activeComments.forEachIndexed { cIdx, c ->
                            val comma = if (cIdx < activeComments.lastIndex) "," else ""
                            appendLine("        {\"author\": \"${escapeJson(c.author)}\", \"text\": \"${escapeJson(c.text.trim())}\", \"resolved\": ${c.isResolved}}$comma")
                        }
                        append("      ")
                    }
                    appendLine("],")
                }
                append("      \"blocks\": [")
                if (page.textBlocks.isNotEmpty()) {
                    appendLine()
                    page.textBlocks.forEachIndexed { bIdx, b ->
                        val comma = if (bIdx < page.textBlocks.lastIndex) "," else ""
                        val type = when {
                            b.isHeading -> "heading_${b.headingLevel.coerceIn(1, 3)}"
                            b.isBullet -> "bullet"
                            else -> "paragraph"
                        }
                        appendLine("        {\"type\": \"$type\", \"text\": \"${escapeJson(b.text)}\", \"bold\": ${b.isBold}, \"italic\": ${b.isItalic}}$comma")
                    }
                    append("      ")
                }
                appendLine("]")
                val pageComma = if (pIdx < pages.lastIndex) "," else ""
                appendLine("    }$pageComma")
            }
            appendLine("  ]")
            appendLine("}")
        }
    }

    internal fun escapeJson(input: String): String {
        val sb = StringBuilder(input.length + 8)
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    // =========================================================================
    // 8. PLAIN TEXT (.TXT) PARALLEL OCR + USER TEXT EDITS WRITER
    // =========================================================================

    private suspend fun writeTxtToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val uniquePages = linkedMapOf<String, PageItem>()
            for (sheet in sheets) {
                for (cell in sheet.cells) {
                    val raw = cell.pageItem ?: continue
                    if (!raw.isBlank) {
                        val resolved = workspacePageLookup[raw.id] ?: raw
                        uniquePages.putIfAbsent(resolved.id, resolved)
                    }
                }
            }
            val orderedPages = uniquePages.values.toList()

            val reports = if (orderedPages.isEmpty()) {
                emptyList()
            } else {
                ParallelComputeEngine.mapIndexedParallelOrdered(
                    items = orderedPages,
                    concurrency = workerConcurrency.coerceIn(1, 4)
                ) { _, page ->
                    try {
                        PdfOcrAndEditHelper.recognizePageDetailed(
                            context = context,
                            page = page,
                            scanMode = OcrScanMode.AUTO_HYBRID,
                            enableDeskew = true,
                            enableBinarize = true
                        )
                    } catch (ce: kotlinx.coroutines.CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        OcrRecognitionReport(
                            blocks = emptyList(),
                            engineUsed = OcrEngineTier.LOCAL_CONTRAST_FALLBACK,
                            avgConfidence = 0f
                        )
                    }
                }
            }

            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val sb = StringBuilder()
            if (options.includePageHeaders) {
                sb.appendLine(config.documentTitle.ifBlank { "ImposePrint Document" })
                sb.appendLine("=".repeat(56))
                if (options.includeOcrDiagnostics) {
                    sb.appendLine("OCR & Text Analysis Export")
                    sb.appendLine("Generated: $timestamp | Pages Analyzed: ${orderedPages.size}")
                }
                sb.appendLine()
            }

            if (orderedPages.isEmpty()) {
                sb.appendLine("No content pages were available for text extraction.")
            } else {
                orderedPages.forEachIndexed { pageIdx, page ->
                    val report = reports.getOrNull(pageIdx) ?: OcrRecognitionReport(
                        blocks = emptyList(),
                        engineUsed = OcrEngineTier.LOCAL_CONTRAST_FALLBACK,
                        avgConfidence = 0f
                    )
                    val analysis = mergeOcrBlocksWithUserEdits(report.blocks, page.textEdits)
                    val confidencePct = (report.avgConfidence * 100f).toInt().coerceIn(0, 100)

                    if (options.includePageHeaders) {
                        sb.appendLine("=== Page ${pageIdx + 1}: ${page.displayTitle} ===")
                        if (options.includeOcrDiagnostics) {
                            sb.appendLine(
                                "OCR Engine: ${report.engineUsed.label} (${confidencePct}% confidence) | " +
                                    "Detected Lines: ${report.blocks.size} | User Edits: ${page.textEdits.size}"
                            )
                        }
                        sb.appendLine("-".repeat(56))
                    }

                    if (analysis.formattedFullText.isNotBlank()) {
                        sb.appendLine(analysis.formattedFullText)
                    } else if (options.includePageHeaders || options.includeOcrDiagnostics) {
                        sb.appendLine("[No readable text detected on this page]")
                    }

                    if (options.includeSpeakerNotes && page.speakerNotes.isNotBlank()) {
                        sb.appendLine()
                        sb.appendLine("Speaker Notes: ${page.speakerNotes.trim()}")
                    }

                    if (options.includeComments) {
                        val comments = page.comments.filter { it.text.isNotBlank() }
                        if (comments.isNotEmpty()) {
                            sb.appendLine()
                            sb.appendLine("Review Comments:")
                            comments.forEach { c ->
                                val status = if (c.isResolved) " [Resolved]" else ""
                                sb.appendLine("  - ${c.author.ifBlank { "Reviewer" }}$status: ${c.text.trim()}")
                            }
                        }
                    }

                    if (options.includeOcrDiagnostics && (analysis.replacedEdits.isNotEmpty() || analysis.addedEdits.isNotEmpty())) {
                        sb.appendLine()
                        sb.appendLine("[User Text Edits & Additions]")
                        analysis.replacedEdits.forEach { (oldText, newText) ->
                            if (newText.isBlank()) {
                                sb.appendLine("  - Removed: \"$oldText\"")
                            } else {
                                sb.appendLine("  * Edited: \"$oldText\" -> \"$newText\"")
                            }
                        }
                        analysis.addedEdits.forEach { added ->
                            sb.appendLine("  + Added: \"$added\"")
                        }
                    }
                    sb.appendLine()
                }
            }

            FileOutputStream(outFile).use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppLogger.w("MultiFormatExporter", "Export write error", e)
            false
        }
    }

    private fun putZipString(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    internal fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val code = ch.code
            val validXml10 = code == 0x9 || code == 0xA || code == 0xD ||
                (code in 0x20..0xD7FF) || (code in 0xE000..0xFFFD)
            if (!validXml10) continue
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
