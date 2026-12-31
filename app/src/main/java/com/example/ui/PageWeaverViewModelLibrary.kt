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
 * Drafts, recents, and storage management actions extracted from [PageWeaverViewModel].
 */
internal fun PageWeaverViewModel.triggerAutoDraftImpl() {
    if (_pages.value.isEmpty()) return
    autoDraftJob?.cancel()
    autoDraftJob = viewModelScope.launch {
        delay(1600) // Debounce delay
        val pagesSnapshot = _pages.value
        if (pagesSnapshot.isEmpty()) return@launch
        val configSnapshot = _config.value
        val titleSnapshot = _documentName.value
        val sheetCount = composedSheets.value.size.takeIf { it > 0 }
            ?: withContext(Dispatchers.Default) {
                PdfExporter.composeSheets(pagesSnapshot, configSnapshot).size
            }
        _draftSaveStatus.value = DraftSaveStatus.SAVING
        try {
            val draft = draftSaveMutex.withLock {
                recentsDraftsManager.saveDraft(
                    existingDraftId = _currentDraftId.value,
                    title = titleSnapshot,
                    pages = pagesSnapshot,
                    config = configSnapshot,
                    sheetCount = sheetCount
                )
            }
            _currentDraftId.value = draft.id
            _draftSaveStatus.value = DraftSaveStatus.SAVED
            delay(2200)
            if (_draftSaveStatus.value == DraftSaveStatus.SAVED) {
                _draftSaveStatus.value = DraftSaveStatus.IDLE
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            _draftSaveStatus.value = DraftSaveStatus.IDLE
        }
    }
}

internal fun PageWeaverViewModel.saveCurrentAsDraftImpl(silent: Boolean = false, onSaved: (() -> Unit)? = null) {
    if (_pages.value.isEmpty()) {
        onSaved?.invoke()
        return
    }
    autoDraftJob?.cancel()
    viewModelScope.launch {
        val pagesSnapshot = _pages.value
        if (pagesSnapshot.isEmpty()) {
            onSaved?.invoke()
            return@launch
        }
        val configSnapshot = _config.value
        val titleSnapshot = _documentName.value
        val sheetCount = composedSheets.value.size.takeIf { it > 0 }
            ?: withContext(Dispatchers.Default) {
                PdfExporter.composeSheets(pagesSnapshot, configSnapshot).size
            }
        _draftSaveStatus.value = DraftSaveStatus.SAVING
        try {
            val draft = draftSaveMutex.withLock {
                recentsDraftsManager.saveDraft(
                    existingDraftId = _currentDraftId.value,
                    title = titleSnapshot,
                    pages = pagesSnapshot,
                    config = configSnapshot,
                    sheetCount = sheetCount
                )
            }
            _currentDraftId.value = draft.id
            _draftSaveStatus.value = DraftSaveStatus.SAVED
            if (!silent) {
                _statusMessage.value = "Saved to Drafts"
            }
            onSaved?.invoke()
            delay(2000)
            if (_draftSaveStatus.value == DraftSaveStatus.SAVED) {
                _draftSaveStatus.value = DraftSaveStatus.IDLE
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            _draftSaveStatus.value = DraftSaveStatus.IDLE
            if (!silent) {
                _statusMessage.value = "Could not save draft."
            }
        }
    }
}

internal fun PageWeaverViewModel.resumeDraftImpl(draft: DraftItem) {
    viewModelScope.launch {
        _isLoading.value = true
        _statusMessage.value = "Restoring draft: ${draft.title}..."
        try {
            val loadedPages = recentsDraftsManager.restoreDraftPages(draft)
            resetSessionState(
                newDocumentName = draft.title,
                initialPages = loadedPages,
                newConfig = draft.config,
                newDraftId = draft.id
            )
            _currentScreen.value = AppScreen.EDITOR
            _statusMessage.value = "Draft restored (${loadedPages.size} pages)."
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            _statusMessage.value = "Could not restore draft."
        } finally {
            _isLoading.value = false
        }
    }
}

internal fun PageWeaverViewModel.deleteDraftImpl(draftId: String) {
    recentsDraftsManager.deleteDraft(draftId)
    if (_currentDraftId.value == draftId) {
        _currentDraftId.value = null
    }
    _statusMessage.value = "Draft deleted"
}

internal fun PageWeaverViewModel.renameDraftImpl(draftId: String, newTitle: String) {
    val clean = newTitle.trim().ifBlank { "Untitled Draft" }
    recentsDraftsManager.renameDraft(draftId, clean)
    if (_currentDraftId.value == draftId) {
        _documentName.value = clean
        _config.value = _config.value.copy(documentTitle = clean)
    }
}

internal fun PageWeaverViewModel.removeRecentImpl(recentId: String) {
    recentsDraftsManager.removeRecent(recentId)
    _statusMessage.value = "Removed from Recents"
}

internal fun PageWeaverViewModel.renameRecentImpl(recentId: String, newName: String) {
    recentsDraftsManager.renameRecent(recentId, newName)
}

internal fun PageWeaverViewModel.openRecentImpl(context: Context, item: RecentItem) {
    recentsDraftsManager.openRecentFile(context, item)
}

/**
 * Loads an exported recent imposition project back into the studio editor session.
 */
internal fun PageWeaverViewModel.editRecentInEditorImpl(context: Context, item: RecentItem) {
    val file = File(item.filePath)
    if (file.exists()) {
        val uri = try {
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            com.example.util.AppLogger.d("PageWeaverViewModel", "FileProvider URI fallback for recent file", e)
            Uri.fromFile(file)
        }
        viewModelScope.launch {
            _isLoading.value = true
            _statusMessage.value = "Opening ${item.fileName} in Studio..."
            try {
                val pageList = PdfRendererHelper.loadPagesFromUri(context, uri)
                if (pageList.isNotEmpty()) {
                    resetSessionState(
                        newDocumentName = ExportFormat.stripKnownExtension(item.fileName),
                        initialPages = pageList,
                        newConfig = userPreferencesManager.getPreferences().toSheetConfig(),
                        newDraftId = null
                    )
                    _currentScreen.value = AppScreen.EDITOR
                    _statusMessage.value = "Opened ${item.fileName} in Studio (${pageList.size} pages)."
                    triggerAutoDraftImpl()
                } else {
                    _statusMessage.value = "Could not decode pages from ${item.fileName}."
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _statusMessage.value = "Could not open ${item.fileName}."
            } finally {
                _isLoading.value = false
            }
        }
    } else {
        _statusMessage.value = "PDF file not found at ${item.filePath}"
    }
}

internal fun PageWeaverViewModel.shareRecentImpl(context: Context, item: RecentItem) {
    recentsDraftsManager.shareRecentFile(context, item)
}

internal fun PageWeaverViewModel.printRecentImpl(context: Context, item: RecentItem) {
    printRecentWithFilterImpl(context, item, SheetExportFilter.ALL)
}

internal fun PageWeaverViewModel.printRecentWithFilterImpl(
    context: Context,
    item: RecentItem,
    filter: SheetExportFilter = SheetExportFilter.ALL
) {
    viewModelScope.launch {
        val file = File(item.filePath)
        if (!file.exists()) {
            _statusMessage.value = "Cached PDF not found. Opening document to print..."
            openRecentImpl(context, item)
            return@launch
        }
        val isPdf = file.name.endsWith(".pdf", ignoreCase = true) ||
            item.fileName.endsWith(".pdf", ignoreCase = true)
        if (!isPdf) {
            if (filter != SheetExportFilter.ALL) {
                _statusMessage.value = "Duplex sheet filters are only available for PDF files."
                return@launch
            }
            val opened = PdfPrintHelper.shareOrViewPdfFile(
                context = context,
                file = file,
                chooserTitle = "Print ${item.fileName}"
            )
            _statusMessage.value = if (opened) {
                "Opened ${item.fileName} for printing"
            } else {
                "Unable to dispatch print job"
            }
            return@launch
        }
        _isLoading.value = true
        _statusMessage.value = "Preparing ${item.fileName} (${filter.label}) for printing..."
        try {
            val success = withContext(Dispatchers.IO) {
                PdfPrintHelper.printPdfFileWithFilter(
                    context = context,
                    file = file,
                    jobName = ExportFormat.stripKnownExtension(item.fileName),
                    filter = filter,
                    paperSize = _config.value.paperSize,
                    orientation = _config.value.orientation,
                    isBooklet = item.divisionMethod.contains("Booklet", ignoreCase = true),
                    isEcoMode = _config.value.isEcoMode
                )
            }
            _statusMessage.value = if (success) {
                "Print ready: ${item.fileName} (${filter.label})"
            } else if (filter != SheetExportFilter.ALL) {
                "No sheets match ${filter.label} in ${item.fileName}"
            } else {
                "Unable to dispatch print job"
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            _statusMessage.value = "Unable to dispatch print job"
        } finally {
            _isLoading.value = false
        }
    }
}

internal fun PageWeaverViewModel.shareRecentWithFilterImpl(
    context: Context,
    item: RecentItem,
    filter: SheetExportFilter = SheetExportFilter.ALL
) {
    viewModelScope.launch {
        val file = File(item.filePath)
        if (!file.exists()) {
            _statusMessage.value = "Cached PDF not found. Opening document..."
            openRecentImpl(context, item)
            return@launch
        }
        val isPdf = file.name.endsWith(".pdf", ignoreCase = true) ||
            item.fileName.endsWith(".pdf", ignoreCase = true)
        if (!isPdf && filter != SheetExportFilter.ALL) {
            _statusMessage.value = "Duplex sheet filters are only available for PDF files."
            return@launch
        }
        _isLoading.value = true
        _statusMessage.value = "Preparing ${item.fileName} for printer app..."
        try {
            var emptyPass = false
            val success = withContext(Dispatchers.IO) {
                if (filter == SheetExportFilter.ALL) {
                    PdfPrintHelper.shareOrViewPdfFile(
                        context = context,
                        file = file,
                        chooserTitle = "Send ${item.fileName} to Printer App"
                    )
                } else {
                    val passFile = PdfPrintHelper.extractFilteredPassFile(context, file, filter)
                    if (passFile == null) {
                        emptyPass = true
                        false
                    } else {
                        PdfPrintHelper.shareOrViewPdfFile(
                            context = context,
                            file = passFile,
                            chooserTitle = "Send ${item.fileName} (${filter.label}) to Printer App"
                        )
                    }
                }
            }
            _statusMessage.value = when {
                success -> "Opened printer app chooser for ${item.fileName}"
                emptyPass -> "No sheets match ${filter.label} in ${item.fileName}"
                else -> "No printer app or viewer available"
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            _statusMessage.value = "No printer app or viewer available"
        } finally {
            _isLoading.value = false
        }
    }
}

internal fun PageWeaverViewModel.printDraftWithFilterImpl(
    context: Context,
    draft: DraftItem,
    filter: SheetExportFilter = SheetExportFilter.ALL
) = prepareDraftAndDispatchImpl(context, draft, filter, shareToPrinterApp = false)

internal fun PageWeaverViewModel.shareDraftWithFilterImpl(
    context: Context,
    draft: DraftItem,
    filter: SheetExportFilter = SheetExportFilter.ALL
) = prepareDraftAndDispatchImpl(context, draft, filter, shareToPrinterApp = true)

/**
 * Renders a saved Draft directly into a spool PDF for PrintStationDialog on HomeScreen
 * without disrupting the current screen navigation.
 */
internal suspend fun PageWeaverViewModel.prepareDraftSpoolPdfImpl(
    context: Context,
    draft: DraftItem,
    filter: SheetExportFilter = SheetExportFilter.ALL,
    colorMode: com.example.print.PrintStationColorMode = com.example.print.PrintStationColorMode.COLOR,
    selectedOneBasedSheets: List<Int>? = null,
    paperSizeOverride: com.example.model.PaperSize? = null,
    orientationOverride: com.example.model.SheetOrientation? = null,
    qualityPreset: com.example.model.PdfOptimizationPreset = com.example.model.PdfOptimizationPreset.PRINT_MASTER,
    printCropRect: com.example.model.CropRect? = null,
    layoutModeOverride: com.example.model.LayoutMode? = null,
    impositionOrderOverride: com.example.model.ImpositionOrder? = null,
    marginPtOverride: Float? = null,
    spacingPtOverride: Float? = null,
    showCutLinesOverride: Boolean? = null
): File? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val loadedPages = recentsDraftsManager.restoreDraftPages(draft)
    if (loadedPages.isEmpty()) return@withContext null
    val effectivePages = if (printCropRect != null && !printCropRect.isFull) {
        loadedPages.map { page ->
            if (page.isBlank) page
            else page.copy(
                cropRect = com.example.model.CropRect.composePrintCrop(page.cropRect, printCropRect),
                croppedBitmap = null
            )
        }
    } else {
        loadedPages
    }
    val effectiveConfig = draft.config.copy(
        isEcoMode = colorMode == com.example.print.PrintStationColorMode.MONOCHROME,
        paperSize = paperSizeOverride ?: draft.config.paperSize,
        orientation = orientationOverride ?: draft.config.orientation,
        layoutMode = layoutModeOverride ?: draft.config.layoutMode,
        impositionOrder = impositionOrderOverride ?: draft.config.impositionOrder,
        drawMargins = if (marginPtOverride != null) marginPtOverride > 0.1f else draft.config.drawMargins,
        marginPt = marginPtOverride ?: draft.config.marginPt,
        spacingPt = spacingPtOverride ?: draft.config.spacingPt,
        showCutLines = showCutLinesOverride ?: draft.config.showCutLines
    )
    val composed = PdfExporter.composeSheets(effectivePages, effectiveConfig)
    val sheetsToRender = if (!selectedOneBasedSheets.isNullOrEmpty()) {
        selectedOneBasedSheets.mapNotNull { oneBased -> composed.getOrNull(oneBased - 1) }
    } else {
        composed
    }
    if (sheetsToRender.isEmpty()) return@withContext null
    val effectiveFilter = if (!selectedOneBasedSheets.isNullOrEmpty()) SheetExportFilter.ALL else filter
    PdfExporter.exportToCachePdf(
        context = context,
        sheets = sheetsToRender,
        config = effectiveConfig,
        suggestedFileName = "${draft.title}_print.pdf",
        filter = effectiveFilter,
        highResolutionMode = true,
        workspacePages = effectivePages,
        pdfOptimizationPreset = qualityPreset
    )
}

internal fun PageWeaverViewModel.prepareDraftAndDispatchImpl(
    context: Context,
    draft: DraftItem,
    filter: SheetExportFilter,
    shareToPrinterApp: Boolean
) {
    viewModelScope.launch {
        _isLoading.value = true
        _statusMessage.value = if (shareToPrinterApp) {
            "Preparing draft ${draft.title}..."
        } else {
            "Preparing draft ${draft.title} for print..."
        }
        try {
            val loadedPages = recentsDraftsManager.restoreDraftPages(draft)
            resetSessionState(
                newDocumentName = draft.title,
                initialPages = loadedPages,
                newConfig = draft.config,
                newDraftId = draft.id
            )
            val sheets = PdfExporter.composeSheets(loadedPages, draft.config)
            _currentScreen.value = AppScreen.EDITOR
            _isLoading.value = false
            dispatchPdfPrintOrShareImpl(
                context = context,
                sheets = sheets,
                config = draft.config,
                docTitle = draft.title,
                filter = filter,
                shareToPrinterApp = shareToPrinterApp
            )
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            _isLoading.value = false
            _statusMessage.value = if (shareToPrinterApp) {
                "Failed to share draft"
            } else {
                "Failed to prepare draft for print"
            }
        }
    }
}

// ==========================================
// STORAGE & CACHE MANAGEMENT
// ==========================================

internal fun PageWeaverViewModel.refreshStorageMetricsImpl() {
    viewModelScope.launch {
        StorageManager.refreshMetrics(getApplication(), recents.value, drafts.value)
    }
}

internal fun PageWeaverViewModel.clearTemporaryCacheImpl(onComplete: ((Long) -> Unit)? = null) {
    viewModelScope.launch {
        val app = getApplication<Application>()
        withContext(Dispatchers.IO) { bitmapCache.clearAll() }
        val freed = StorageManager.clearTemporaryCache(app)
        StorageManager.refreshMetrics(app, recents.value, drafts.value)
        _statusMessage.value = "Temporary cache cleared: ${StorageMetrics.formatBytes(freed)} freed."
        onComplete?.invoke(freed)
    }
}

internal fun PageWeaverViewModel.clearDownloadedApksImpl(onComplete: ((Long) -> Unit)? = null) {
    viewModelScope.launch {
        val app = getApplication<Application>()
        val freed = StorageManager.clearDownloadedApks(app)
        StorageManager.refreshMetrics(app, recents.value, drafts.value)
        _statusMessage.value = "Downloaded update APKs cleared: ${StorageMetrics.formatBytes(freed)} freed."
        onComplete?.invoke(freed)
    }
}

internal fun PageWeaverViewModel.optimizeStorageImpl(onComplete: ((Long) -> Unit)? = null) {
    viewModelScope.launch {
        _isLoading.value = true
        _statusMessage.value = "Optimizing storage & compacting drafts..."
        var totalFreed = 0L
        try {
            val app = getApplication<Application>()
            totalFreed += StorageManager.cleanOrphanedRecents(app, recents.value)
            totalFreed += StorageManager.cleanOrphanedDraftFiles(app, drafts.value)
            totalFreed += StorageManager.compactDraftImages(app)
            StorageManager.autoPruneCache(app)
            StorageManager.refreshMetrics(app, recents.value, drafts.value)
            _statusMessage.value = "Storage optimized: ${StorageMetrics.formatBytes(totalFreed)} reclaimed!"
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            _statusMessage.value = "Storage optimization encountered an issue."
        } finally {
            _isLoading.value = false
            onComplete?.invoke(totalFreed)
        }
    }
}

internal fun PageWeaverViewModel.clearAllRecentExportsImpl(onComplete: (() -> Unit)? = null) {
    viewModelScope.launch {
        recentsDraftsManager.clearAllRecents()
        StorageManager.refreshMetrics(getApplication(), recents.value, drafts.value)
        _statusMessage.value = "Cleared all recent export files."
        onComplete?.invoke()
    }
}

internal fun PageWeaverViewModel.clearAllDraftsImpl(onComplete: (() -> Unit)? = null) {
    viewModelScope.launch {
        recentsDraftsManager.clearAllDrafts()
        _currentDraftId.value = null
        StorageManager.refreshMetrics(getApplication(), recents.value, drafts.value)
        _statusMessage.value = "Cleared all saved drafts."
        onComplete?.invoke()
    }
}

internal fun PageWeaverViewModel.clearAllStorageImpl(onComplete: ((Long) -> Unit)? = null) {
    viewModelScope.launch {
        _isLoading.value = true
        _statusMessage.value = "Purging all app storage..."
        var freed = 0L
        try {
            val app = getApplication<Application>()
            withContext(Dispatchers.IO) { bitmapCache.clearAll() }
            freed = StorageManager.clearAllStorage(app, recentsDraftsManager)
            _currentDraftId.value = null
            _statusMessage.value = "All storage purged: ${StorageMetrics.formatBytes(freed)} freed."
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            _statusMessage.value = "Could not purge all storage."
        } finally {
            _isLoading.value = false
            onComplete?.invoke(freed)
        }
    }
}

// ==========================================
// UNDO / REDO
// ==========================================

