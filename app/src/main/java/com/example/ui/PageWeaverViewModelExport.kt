package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.model.CellTransform
import com.example.model.ComposedSheet
import com.example.model.CropRect
import com.example.model.DraftItem
import com.example.model.ExportFormat
import com.example.model.ExportOptions
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaperSize
import com.example.model.PdfEditableTextBlock
import com.example.model.PdfOptimizationPreset
import com.example.model.RecentItem
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import com.example.model.normalizeRotationDegrees
import com.example.util.MultiFormatExporter
import com.example.util.OcrImageEnhancer
import com.example.util.PageBitmapCache
import com.example.util.PdfExporter
import com.example.util.PdfPrintHelper
import com.example.util.PdfRendererHelper
import com.example.util.PrepressRenderCommons
import com.example.util.RecentsDraftsManager
import com.example.util.SheetExportFilter
import com.example.util.StorageManager
import com.example.util.StorageMetrics
import com.example.util.UserPreferencesManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID


/**
 * Export, print, share, and recents persistence operations for [PageWeaverViewModel].
 */
internal fun PageWeaverViewModel.getSuggestedExportFileNameImpl(format: ExportFormat = ExportFormat.PDF): String {
    val base = PrepressRenderCommons.sanitizeFileName(
        ExportFormat.stripKnownExtension(_documentName.value.ifBlank { "Document" }),
        fallback = "Document"
    )
    val methodTag = getDivisionMethodLabelImpl()
    return "$base - $methodTag.${format.extension}"
}

internal fun PageWeaverViewModel.getDivisionMethodLabelImpl(): String {
    val cfg = _config.value
    return when (cfg.impositionOrder) {
        ImpositionOrder.BOOKLET -> "Booklet Saddle-Stitch"
        ImpositionOrder.MINI_ZINE_8 -> "Mini Zine (8-Page)"
        ImpositionOrder.CUT_AND_STACK -> "${cfg.layoutMode.label} Cut & Stack"
        ImpositionOrder.STEP_AND_REPEAT -> "${cfg.layoutMode.label} Step & Repeat"
        ImpositionOrder.POSTER_TILING -> "Poster Tiling ${cfg.posterGridCols}x${cfg.posterGridRows}"
        ImpositionOrder.POSTER_TILING_ALL -> "Poster Tiling All ${cfg.posterGridCols}x${cfg.posterGridRows}"
        ImpositionOrder.SEQUENTIAL -> "${cfg.layoutMode.label} Sequential"
    }
}

// ==========================================
// EXPORT WORKFLOW & RECENTS INTEGRATION
// ==========================================

/**
 * Always recomposes sheets synchronously from an atomic snapshot of [_pages] and [effectiveConfig]
 * so backgrounded SAF pickers (>5s WhileSubscribed timeout) or rapid config updates
 * never produce empty, stale, or mismatched sheet/buffer states during export, share, or print.
 */
internal suspend fun PageWeaverViewModel.buildFreshExportSnapshotImpl(
    effectiveConfig: SheetConfig
): Pair<List<ComposedSheet>, List<PageItem>> =
    withContext(Dispatchers.Default) {
        val pagesSnapshot = _pages.value
        val sheets = if (pagesSnapshot.isEmpty()) {
            emptyList()
        } else {
            PdfExporter.composeSheets(pagesSnapshot, effectiveConfig)
        }
        sheets to pagesSnapshot
    }

/**
 * Records an exported file in Recents, optionally prunes old cache files, refreshes storage
 * metrics, and returns the persisted [File] (falling back to [sourceFile] if copy fell back).
 */
internal suspend fun PageWeaverViewModel.recordExportedRecentImpl(
    context: Context,
    fileName: String,
    sourceFile: File,
    divisionMethod: String,
    sheetCount: Int,
    pruneCache: Boolean = false
): File {
    val recentItem = recentsDraftsManager.addRecent(
        fileName = fileName,
        sourceFile = sourceFile,
        divisionMethod = divisionMethod,
        pageCount = _pages.value.size,
        sheetCount = sheetCount
    )
    if (pruneCache) {
        StorageManager.autoPruneCache(context)
    }
    StorageManager.refreshMetrics(context, recents.value, drafts.value)
    val persisted = File(recentItem.filePath)
    return if (persisted.exists() && persisted.length() > 0L) persisted else sourceFile
}

internal fun PageWeaverViewModel.deleteStagedTempIfDistinctImpl(stagedFile: File?, persistedFile: File?) {
    if (stagedFile == null) return
    val stagedPath = runCatching { stagedFile.canonicalPath }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }.getOrDefault(stagedFile.absolutePath)
    val persistedPath = persistedFile?.let { runCatching { it.canonicalPath }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }.getOrDefault(it.absolutePath) }
    if (stagedPath != persistedPath) {
        try { stagedFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PageWeaverViewModel", "Ignored Exception", ignoredEx) }
    }
}

internal fun PageWeaverViewModel.exportToUriImpl(
    context: Context,
    uri: Uri,
    filter: SheetExportFilter = SheetExportFilter.ALL,
    fileName: String? = null,
    options: ExportOptions = ExportOptions(),
    overrideConfig: SheetConfig? = null,
    onResult: (Boolean) -> Unit
) {
    viewModelScope.launch {
        _isLoading.value = true
        val formatLabel = options.format.shortLabel
        _statusMessage.value = "Generating $formatLabel export..."
        var success = false
        var stagedFile: File? = null
        var persistedRecentFile: File? = null
        try {
            val effectiveConfig = overrideConfig ?: _config.value
            val (sheets, pagesSnapshot) = buildFreshExportSnapshotImpl(effectiveConfig)
            val targetSheets = MultiFormatExporter.resolveTargetSheets(sheets, filter, options)
            if (targetSheets.isEmpty()) {
                _statusMessage.value = "No pages available to export."
                return@launch
            }

            val baseName = fileName?.takeIf { it.isNotBlank() } ?: getSuggestedExportFileNameImpl(options.format)
            // Render ONCE to a staged file, stream to SAF, and reuse that exact file for Recents
            val (ok, staged) = MultiFormatExporter.exportToUriWithStaging(
                context = context,
                sheets = targetSheets,
                config = effectiveConfig,
                outputUri = uri,
                filter = SheetExportFilter.ALL,
                options = options,
                suggestedBaseName = baseName,
                workspacePages = pagesSnapshot,
                sheetsAlreadyFiltered = true
            )
            success = ok
            stagedFile = staged
            if (success) {
                _statusMessage.value = "Successfully exported $formatLabel!"
                if (staged != null && staged.exists()) {
                    val resolvedName = MultiFormatExporter.buildOutputFileName(
                        baseName = baseName,
                        format = options.format,
                        sheetCount = targetSheets.size,
                        singleSheetOnly = options.singleSheetOnly,
                        appendDateStamp = options.appendDateStamp
                    )
                    persistedRecentFile = recordExportedRecentImpl(
                        context = context,
                        fileName = resolvedName,
                        sourceFile = staged,
                        divisionMethod = "${getDivisionMethodLabelImpl()} • $formatLabel",
                        sheetCount = targetSheets.size,
                        pruneCache = true
                    )
                }
            } else {
                _statusMessage.value = "Failed to export $formatLabel."
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            com.example.util.AppLogger.w("PageWeaverViewModel", "Export operation failed", t)
            success = false
            _statusMessage.value = "Failed to export $formatLabel."
        } finally {
            deleteStagedTempIfDistinctImpl(stagedFile, persistedRecentFile)
            _isLoading.value = false
            onResult(success)
        }
    }
}

/**
 * Zero-permission 1-tap Quick Save via scoped MediaStore (Downloads/PageWeaver or Pictures/PageWeaver).
 */
internal fun PageWeaverViewModel.quickSaveToDeviceImpl(
    context: Context,
    filter: SheetExportFilter = SheetExportFilter.ALL,
    fileName: String? = null,
    options: ExportOptions = ExportOptions(),
    overrideConfig: SheetConfig? = null,
    onResult: (MultiFormatExporter.QuickSaveResult) -> Unit
) {
    viewModelScope.launch {
        _isLoading.value = true
        val formatLabel = options.format.shortLabel
        _statusMessage.value = "Saving $formatLabel to device..."
        var result = MultiFormatExporter.QuickSaveResult(success = false, errorMessage = "Export failed")
        var stagedFile: File? = null
        var persistedRecentFile: File? = null
        try {
            val effectiveConfig = overrideConfig ?: _config.value
            val (sheets, pagesSnapshot) = buildFreshExportSnapshotImpl(effectiveConfig)
            val targetSheets = MultiFormatExporter.resolveTargetSheets(sheets, filter, options)
            if (targetSheets.isEmpty()) {
                result = MultiFormatExporter.QuickSaveResult(success = false, errorMessage = "No pages available to export.")
                _statusMessage.value = result.errorMessage
                return@launch
            }

            val baseName = fileName?.takeIf { it.isNotBlank() } ?: getSuggestedExportFileNameImpl(options.format)
            // Single-pass MediaStore save + staged cache file reuse for Recents (no second render)
            val rawResult = MultiFormatExporter.quickSaveToDeviceMediaStore(
                context = context,
                sheets = targetSheets,
                config = effectiveConfig,
                suggestedBaseName = baseName,
                filter = SheetExportFilter.ALL,
                options = options,
                keepStagedCacheFile = true,
                workspacePages = pagesSnapshot,
                sheetsAlreadyFiltered = true
            )
            stagedFile = rawResult.stagedCacheFile
            result = rawResult.copy(stagedCacheFile = null)
            if (result.success) {
                _statusMessage.value = "Saved to ${result.displayLocation}!"
                if (stagedFile != null && stagedFile.exists()) {
                    val resolvedName = MultiFormatExporter.buildOutputFileName(
                        baseName = baseName,
                        format = options.format,
                        sheetCount = targetSheets.size,
                        singleSheetOnly = options.singleSheetOnly,
                        appendDateStamp = options.appendDateStamp
                    )
                    persistedRecentFile = recordExportedRecentImpl(
                        context = context,
                        fileName = resolvedName,
                        sourceFile = stagedFile,
                        divisionMethod = "${getDivisionMethodLabelImpl()} • $formatLabel",
                        sheetCount = targetSheets.size,
                        pruneCache = true
                    )
                }
            } else {
                _statusMessage.value = result.errorMessage ?: "Failed to save $formatLabel."
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            com.example.util.AppLogger.w("PageWeaverViewModel", "Quick save operation failed", t)
            result = MultiFormatExporter.QuickSaveResult(
                success = false,
                errorMessage = t.localizedMessage ?: "Failed to save $formatLabel."
            )
            _statusMessage.value = result.errorMessage
        } finally {
            deleteStagedTempIfDistinctImpl(stagedFile, persistedRecentFile)
            _isLoading.value = false
            onResult(result)
        }
    }
}

internal fun PageWeaverViewModel.shareExportedPdfImpl(
    context: Context,
    filter: SheetExportFilter = SheetExportFilter.ALL,
    fileName: String? = null,
    options: ExportOptions = ExportOptions(),
    overrideConfig: SheetConfig? = null,
    onFileReady: (File?) -> Unit
) {
    viewModelScope.launch {
        _isLoading.value = true
        val formatLabel = options.format.shortLabel
        _statusMessage.value = "Preparing $formatLabel for sharing..."
        var readyFile: File? = null
        var tempExportFile: File? = null
        try {
            val effectiveConfig = overrideConfig ?: _config.value
            val (sheets, pagesSnapshot) = buildFreshExportSnapshotImpl(effectiveConfig)
            val targetSheets = MultiFormatExporter.resolveTargetSheets(sheets, filter, options)
            if (targetSheets.isNotEmpty()) {
                val baseName = fileName?.takeIf { it.isNotBlank() } ?: getSuggestedExportFileNameImpl(options.format)
                val resolvedName = MultiFormatExporter.buildOutputFileName(
                    baseName = baseName,
                    format = options.format,
                    sheetCount = targetSheets.size,
                    singleSheetOnly = options.singleSheetOnly,
                    appendDateStamp = options.appendDateStamp
                )
                val file = MultiFormatExporter.exportToCacheFile(
                    context = context,
                    sheets = targetSheets,
                    config = effectiveConfig,
                    suggestedBaseName = baseName,
                    filter = SheetExportFilter.ALL,
                    options = options,
                    workspacePages = pagesSnapshot,
                    sheetsAlreadyFiltered = true
                )
                tempExportFile = file
                if (file != null && file.exists()) {
                    readyFile = recordExportedRecentImpl(
                        context = context,
                        fileName = resolvedName,
                        sourceFile = file,
                        divisionMethod = "${getDivisionMethodLabelImpl()} • $formatLabel",
                        sheetCount = targetSheets.size
                    )
                }
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            com.example.util.AppLogger.w("PageWeaverViewModel", "File preparation failed", t)
            readyFile = null
        } finally {
            deleteStagedTempIfDistinctImpl(tempExportFile, readyFile)
            _isLoading.value = false
            onFileReady(readyFile)
        }
    }
}

/**
 * Unified PDF render + Recents recording + dispatch helper for both Android PrintManager
 * and third-party printer app share flows.
 */
internal suspend fun PageWeaverViewModel.dispatchPdfPrintOrShareImpl(
    context: Context,
    sheets: List<ComposedSheet>,
    config: SheetConfig,
    docTitle: String,
    filter: SheetExportFilter,
    shareToPrinterApp: Boolean,
    workspacePages: List<PageItem> = _pages.value,
    options: ExportOptions? = null,
    onComplete: ((Boolean) -> Unit)? = null
) {
    if (sheets.isEmpty()) {
        _statusMessage.value = if (shareToPrinterApp) "No pages to send" else "No pages to print"
        onComplete?.invoke(false)
        return
    }
    val targetSheets = if (options != null) {
        MultiFormatExporter.resolveTargetSheets(sheets, filter, options)
    } else {
        PdfExporter.filterSheets(sheets, filter)
    }
    if (targetSheets.isEmpty()) {
        _statusMessage.value = "No sheets match selection (${filter.label})"
        onComplete?.invoke(false)
        return
    }
    _isLoading.value = true
    _statusMessage.value = if (shareToPrinterApp) {
        "Rendering ${filter.label} for printer app..."
    } else {
        "Preparing ${filter.label} (${targetSheets.size} sheets) for printing..."
    }
    var dispatched = false
    var tempExportFile: File? = null
    var persistedFile: File? = null
    try {
        val baseName = PrepressRenderCommons.sanitizeFileName(
            ExportFormat.stripKnownExtension(docTitle),
            fallback = "Document"
        )
        val suggestedName = if (options != null && options.appendDateStamp) {
            MultiFormatExporter.buildOutputFileName(
                baseName = "${baseName}${filter.fileSuffix}",
                format = ExportFormat.PDF,
                sheetCount = targetSheets.size,
                singleSheetOnly = options.singleSheetOnly,
                appendDateStamp = true
            )
        } else {
            "${baseName}${filter.fileSuffix}.pdf"
        }
        val highResFlag = options?.highResolutionPdf ?: true
        val effectivePrintPreset = options?.pdfOptimizationPreset ?: config.printSettings.printQuality
        val spoolSig = if (options == null) {
            computeSpoolSignature(
                pages = workspacePages,
                config = config,
                filter = filter,
                highRes = highResFlag,
                pdfOptimizationPreset = effectivePrintPreset
            )
        } else {
            0
        }
        val cachedHit = if (spoolSig != 0 && spoolSig == cachedSpoolSignature) {
            cachedSpoolFile?.takeIf { it.exists() && it.length() > 0L }
        } else {
            null
        }
        val file = cachedHit ?: PdfExporter.exportToCachePdf(
            context = context,
            sheets = targetSheets,
            config = config,
            suggestedFileName = suggestedName,
            filter = SheetExportFilter.ALL,
            highResolutionMode = highResFlag,
            workspacePages = workspacePages,
            pdfOptimizationPreset = effectivePrintPreset
        )?.also { generated ->
            if (spoolSig != 0 && generated.exists() && generated.length() > 0L) {
                val prev = cachedSpoolFile
                cachedSpoolSignature = spoolSig
                cachedSpoolFile = generated
                if (prev != null && prev.absolutePath != generated.absolutePath) {
                    runCatching { prev.delete() }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }
                }
            }
        }
        tempExportFile = if (spoolSig != 0) null else file
        if (file != null && file.exists()) {
            val fileToUse = recordExportedRecentImpl(
                context = context,
                fileName = suggestedName,
                sourceFile = file,
                divisionMethod = getDivisionMethodLabelImpl(),
                sheetCount = targetSheets.size
            )
            persistedFile = fileToUse
            if (shareToPrinterApp) {
                dispatched = PdfPrintHelper.shareOrViewPdfFile(
                    context = context,
                    file = fileToUse,
                    chooserTitle = "Send ${filter.label} to Printer App"
                )
                if (dispatched) {
                    _statusMessage.value = "Opened printer app chooser for ${filter.label}"
                }
            } else {
                dispatched = PdfPrintHelper.printPdfFile(
                    context = context,
                    file = fileToUse,
                    jobName = ExportFormat.stripKnownExtension(suggestedName).replace("_", " "),
                    paperSize = config.printSettings.paperSizeOverride ?: config.paperSize,
                    orientation = config.printSettings.orientationOverride ?: config.orientation,
                    isBooklet = config.impositionOrder == ImpositionOrder.BOOKLET,
                    isEcoMode = if (config.printSettings.hasCustomSaved) config.printSettings.isBlackAndWhite else config.isEcoMode,
                    forceSimplex = filter != SheetExportFilter.ALL || (config.printSettings.hasCustomSaved && !config.printSettings.isDoubleSided),
                    dpi = effectivePrintPreset.targetDpi.toInt()
                )
                _statusMessage.value = if (dispatched) {
                    "Print ready: ${filter.label} (${targetSheets.size} sheets)"
                } else {
                    "Unable to dispatch print job"
                }
            }
        } else {
            _statusMessage.value = if (shareToPrinterApp) {
                "Failed to render PDF pass"
            } else {
                "Failed to render PDF for printing"
            }
        }
    } catch (t: Throwable) {
        if (t is CancellationException) throw t
        dispatched = false
        _statusMessage.value = if (shareToPrinterApp) {
            "Failed to render PDF pass"
        } else {
            "Failed to render PDF for printing"
        }
    } finally {
        deleteStagedTempIfDistinctImpl(tempExportFile, persistedFile)
        _isLoading.value = false
        onComplete?.invoke(dispatched)
    }
}

internal fun PageWeaverViewModel.printExportedPdfImpl(
    context: Context,
    filter: SheetExportFilter = SheetExportFilter.ALL,
    overrideConfig: SheetConfig? = null,
    fileName: String? = null,
    options: ExportOptions? = null,
    onComplete: ((Boolean) -> Unit)? = null
) {
    viewModelScope.launch {
        val effectiveConfig = overrideConfig ?: _config.value
        val (freshSheets, pagesSnapshot) = buildFreshExportSnapshotImpl(effectiveConfig)
        dispatchPdfPrintOrShareImpl(
            context = context,
            sheets = freshSheets,
            config = effectiveConfig,
            docTitle = fileName?.takeIf { it.isNotBlank() } ?: getSuggestedExportFileNameImpl(),
            filter = filter,
            shareToPrinterApp = false,
            workspacePages = pagesSnapshot,
            options = options,
            onComplete = onComplete
        )
    }
}

internal fun PageWeaverViewModel.shareExportedPdfForPrintingImpl(
    context: Context,
    filter: SheetExportFilter = SheetExportFilter.ALL,
    overrideConfig: SheetConfig? = null,
    onComplete: ((Boolean) -> Unit)? = null
) {
    viewModelScope.launch {
        val effectiveConfig = overrideConfig ?: _config.value
        val (freshSheets, pagesSnapshot) = buildFreshExportSnapshotImpl(effectiveConfig)
        dispatchPdfPrintOrShareImpl(
            context = context,
            sheets = freshSheets,
            config = effectiveConfig,
            docTitle = getSuggestedExportFileNameImpl(),
            filter = filter,
            shareToPrinterApp = true,
            workspacePages = pagesSnapshot,
            onComplete = onComplete
        )
    }
}

internal fun PageWeaverViewModel.printOddSheetsImpl(context: Context, onComplete: ((Boolean) -> Unit)? = null) =
    printExportedPdfImpl(context, SheetExportFilter.FRONT_ONLY, onComplete = onComplete)

internal fun PageWeaverViewModel.printEvenSheetsImpl(context: Context, onComplete: ((Boolean) -> Unit)? = null) =
    printExportedPdfImpl(context, SheetExportFilter.BACK_ONLY, onComplete = onComplete)

internal fun PageWeaverViewModel.printAlternateSheetsImpl(context: Context, onComplete: ((Boolean) -> Unit)? = null) =
    printExportedPdfImpl(context, SheetExportFilter.REVERSE_BACK_ONLY, onComplete = onComplete)

/**
 * Prints a custom 1-based sheet sequence (e.g., 1, 2, 5, 7, 10) in exact user-specified order.
 */
internal fun PageWeaverViewModel.printCustomSheetSequenceImpl(
    context: Context,
    oneBasedSequence: List<Int>,
    sequenceLabel: String = "",
    onComplete: ((Boolean) -> Unit)? = null
) {
    viewModelScope.launch {
        val config = _config.value
        val (allSheets, pagesSnapshot) = buildFreshExportSnapshotImpl(config)
        if (allSheets.isEmpty()) {
            _statusMessage.value = "No pages to print"
            onComplete?.invoke(false)
            return@launch
        }
        val selectedSheets = PdfExporter.filterSheetsBySequence(allSheets, oneBasedSequence)
        if (selectedSheets.isEmpty()) {
            _statusMessage.value = "No sheets match custom sequence"
            onComplete?.invoke(false)
            return@launch
        }
        val docTitle = getSuggestedExportFileNameImpl()
        val readableLabel = sequenceLabel.ifBlank {
            com.example.util.PrintSequenceParser.formatPreviewSummary(oneBasedSequence, maxDisplay = 6)
        }
        _isLoading.value = true
        _statusMessage.value = "Preparing custom sheets ($readableLabel) for printing..."
        var dispatched = false
        var tempExportFile: File? = null
        var persistedFile: File? = null
        try {
            val baseName = PrepressRenderCommons.sanitizeFileName(
                ExportFormat.stripKnownExtension(docTitle),
                fallback = "Document"
            )
            val safeSeqTag = oneBasedSequence.take(6).joinToString("-")
            val suggestedName = "${baseName}_Seq_${safeSeqTag}.pdf"
            val customPrintPreset = config.printSettings.printQuality
            val file = PdfExporter.exportToCachePdf(
                context = context,
                sheets = selectedSheets,
                config = config,
                suggestedFileName = suggestedName,
                filter = SheetExportFilter.ALL,
                highResolutionMode = true,
                workspacePages = pagesSnapshot,
                pdfOptimizationPreset = customPrintPreset
            )
            tempExportFile = file
            if (file != null && file.exists()) {
                val fileToPrint = recordExportedRecentImpl(
                    context = context,
                    fileName = suggestedName,
                    sourceFile = file,
                    divisionMethod = getDivisionMethodLabelImpl(),
                    sheetCount = selectedSheets.size
                )
                persistedFile = fileToPrint
                dispatched = PdfPrintHelper.printPdfFile(
                    context = context,
                    file = fileToPrint,
                    jobName = "$baseName (Sheets $readableLabel)",
                    paperSize = config.printSettings.paperSizeOverride ?: config.paperSize,
                    orientation = config.printSettings.orientationOverride ?: config.orientation,
                    isBooklet = config.impositionOrder == ImpositionOrder.BOOKLET,
                    isEcoMode = if (config.printSettings.hasCustomSaved) config.printSettings.isBlackAndWhite else config.isEcoMode,
                    forceSimplex = true,
                    dpi = customPrintPreset.targetDpi.toInt()
                )
                _statusMessage.value = if (dispatched) {
                    "Print ready: Sheets $readableLabel (${selectedSheets.size} sheets)"
                } else {
                    "Unable to dispatch print job"
                }
            } else {
                _statusMessage.value = "Failed to render custom PDF sequence"
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            dispatched = false
            _statusMessage.value = "Failed to render custom PDF sequence"
        } finally {
            deleteStagedTempIfDistinctImpl(tempExportFile, persistedFile)
            _isLoading.value = false
            onComplete?.invoke(dispatched)
        }
    }
}

internal fun PageWeaverViewModel.directSharePdfImpl(context: Context, filter: SheetExportFilter = SheetExportFilter.ALL) {
    viewModelScope.launch {
        val effectiveConfig = _config.value
        val (sheets, pagesSnapshot) = buildFreshExportSnapshotImpl(effectiveConfig)
        if (sheets.isEmpty()) {
            _statusMessage.value = "No pages to share"
            return@launch
        }
        val filteredSheets = PdfExporter.filterSheets(sheets, filter)
        if (filteredSheets.isEmpty()) {
            _statusMessage.value = "No sheets match filter (${filter.label})"
            return@launch
        }
        _isLoading.value = true
        _statusMessage.value = "Preparing PDF for sharing..."
        var tempExportFile: File? = null
        var persistedFile: File? = null
        try {
            val suggestedName = getSuggestedExportFileNameImpl()
            val file = PdfExporter.exportToCachePdf(
                context = context,
                sheets = sheets,
                config = effectiveConfig,
                suggestedFileName = suggestedName,
                filter = filter,
                workspacePages = pagesSnapshot
            )
            tempExportFile = file
            if (file != null && file.exists()) {
                val fileToShare = recordExportedRecentImpl(
                    context = context,
                    fileName = suggestedName,
                    sourceFile = file,
                    divisionMethod = getDivisionMethodLabelImpl(),
                    sheetCount = filteredSheets.size,
                    pruneCache = true
                )
                persistedFile = fileToShare
                PdfPrintHelper.sharePdfFile(context, fileToShare, "Share Imposition PDF")
            } else {
                _statusMessage.value = "Failed to generate PDF for sharing"
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            _statusMessage.value = "Failed to generate PDF for sharing"
        } finally {
            deleteStagedTempIfDistinctImpl(tempExportFile, persistedFile)
            _isLoading.value = false
        }
    }
}

// ==========================================
// USER PREFERENCES & PROJECT DEFAULTS
// ==========================================

/**
 * Saves user preferences and optionally applies them to the current open project
 * and/or all existing saved drafts.
 */
