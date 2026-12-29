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
 * Screen navigation destinations.
 */
enum class AppScreen {
    HOME,
    EDITOR
}

/**
 * Auto-draft saving status.
 */
enum class DraftSaveStatus {
    IDLE,
    SAVING,
    SAVED
}

/**
 * Immutable snapshot of workspace state for Undo/Redo operations.
 */
data class WorkspaceSnapshot(
    val pages: List<PageItem>,
    val config: SheetConfig,
    val selectedPageId: String?,
    val documentName: String,
    val actionDescription: String
)

class PageWeaverViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : AndroidViewModel(application) {

    private val recentsDraftsManager = RecentsDraftsManager.getInstance(application)
    private val userPreferencesManager = UserPreferencesManager.getInstance(application)
    private val bitmapCache = PageBitmapCache.getInstance(application)

    // Global User Preferences
    val userPreferences: StateFlow<UserPreferences> = userPreferencesManager.userPreferences

    // Navigation state (backed by SavedStateHandle for process-death restoration)
    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen

    // Active draft ID (null if not yet saved)
    private val _currentDraftId = MutableStateFlow<String?>(savedStateHandle.get<String>(KEY_DRAFT_ID))
    val currentDraftId: StateFlow<String?> = _currentDraftId

    // Auto-draft status
    private val _draftSaveStatus = MutableStateFlow(DraftSaveStatus.IDLE)
    val draftSaveStatus: StateFlow<DraftSaveStatus> = _draftSaveStatus

    // Recents & Drafts flows
    val recents: StateFlow<List<RecentItem>> = recentsDraftsManager.recents
    val drafts: StateFlow<List<DraftItem>> = recentsDraftsManager.drafts

    // Live Storage Breakdown & Quota Tracking
    val storageMetrics: StateFlow<StorageMetrics> = StorageManager.storageMetrics

    // Workspace state
    private val _pages = MutableStateFlow<List<PageItem>>(emptyList())
    val pages: StateFlow<List<PageItem>> = _pages

    private val _config = MutableStateFlow(userPreferencesManager.getPreferences().toSheetConfig())
    val config: StateFlow<SheetConfig> = _config

    private val _selectedPageId = MutableStateFlow<String?>(savedStateHandle.get<String>(KEY_SELECTED_PAGE_ID))
    val selectedPageId: StateFlow<String?> = _selectedPageId

    // Multi-selection state
    private val _selectedPageIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedPageIds: StateFlow<Set<String>> = _selectedPageIds

    private val _documentName = MutableStateFlow(savedStateHandle.get<String>(KEY_DOC_NAME) ?: "Untitled Document")
    val documentName: StateFlow<String> = _documentName

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _statusMessage = MutableStateFlow<String?>("Workspace ready.")
    val statusMessage: StateFlow<String?> = _statusMessage

    // Preview Zoom level (0.6f .. 2.5f, default 1.0f)
    private val _previewZoom = MutableStateFlow(savedStateHandle.get<Float>(KEY_PREVIEW_ZOOM)?.coerceIn(0.6f, 2.5f) ?: 1.0f)
    val previewZoom: StateFlow<Float> = _previewZoom

    // Undo / Redo Stacks
    private val undoStack = mutableListOf<WorkspaceSnapshot>()
    private val redoStack = mutableListOf<WorkspaceSnapshot>()

    init {
        val restoredScreenName = savedStateHandle.get<String>(KEY_SCREEN)
        val restoredDraftId = savedStateHandle.get<String>(KEY_DRAFT_ID)

        // Auto-prune stale temporary cache and calculate initial storage metrics
        viewModelScope.launch {
            StorageManager.autoPruneCache(application)
            StorageManager.refreshMetrics(application, recents.value, drafts.value)
        }
        // Keep storage metrics in sync as drafts or recents change (coalesced with collectLatest)
        viewModelScope.launch {
            combine(recents, drafts) { r, d -> Pair(r, d) }.collectLatest { (r, d) ->
                delay(200)
                StorageManager.refreshMetrics(application, r, d)
            }
        }
        // Synchronize core navigation & workspace identifiers into SavedStateHandle for process death survival
        viewModelScope.launch {
            _currentScreen.collect { screen -> savedStateHandle[KEY_SCREEN] = screen.name }
        }
        viewModelScope.launch {
            _currentDraftId.collect { id -> savedStateHandle[KEY_DRAFT_ID] = id }
        }
        viewModelScope.launch {
            _documentName.collect { name -> savedStateHandle[KEY_DOC_NAME] = name }
        }
        viewModelScope.launch {
            _previewZoom.collect { zoom -> savedStateHandle[KEY_PREVIEW_ZOOM] = zoom }
        }
        viewModelScope.launch {
            _selectedPageId.collect { pid -> savedStateHandle[KEY_SELECTED_PAGE_ID] = pid }
        }
        // Populate bounded Memory+Disk LRU thumbnail cache as workspace pages change (collectLatest cancels stale sweeps)
        viewModelScope.launch(Dispatchers.IO) {
            _pages.collectLatest { currentPages ->
                currentPages.forEach { page ->
                    if (!page.isBlank && !page.bitmap.isRecycled) {
                        val variant = pageThumbVariant(page, 420)
                        val cacheId = "${page.id}_$variant"
                        val thumbKey = bitmapCache.keyForPage(cacheId, "thumb_420")
                        if (bitmapCache.getFromMemory(thumbKey) == null) {
                            runCatching { bitmapCache.putThumbnail(cacheId, page.effectiveBitmap, 420) }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }
                        }
                    }
                }
            }
        }
        // Restore active editor draft seamlessly after Android process death
        if (restoredScreenName == AppScreen.EDITOR.name && !restoredDraftId.isNullOrBlank()) {
            viewModelScope.launch {
                recentsDraftsManager.awaitInitialized()
                if (_pages.value.isEmpty()) {
                    val savedDraft = drafts.value.firstOrNull { it.id == restoredDraftId }
                    if (savedDraft != null) {
                        resumeDraft(savedDraft)
                    }
                }
            }
        }
    }

    private fun pageThumbVariant(page: PageItem, maxDimPx: Int): String {
        val rot = normalizeRotationDegrees(page.rotationDegrees)
        val cropKey = page.cropRect?.let {
            "${(it.left * 100).toInt()}_${(it.top * 100).toInt()}_${(it.right * 100).toInt()}_${(it.bottom * 100).toInt()}"
        } ?: "full"
        return "thumb_${maxDimPx}_r${rot}_c$cropKey"
    }

    suspend fun getCachedPageThumbnail(page: PageItem, maxDimPx: Int = 420): Bitmap? {
        if (page.isBlank || page.bitmap.isRecycled) return null
        val variant = pageThumbVariant(page, maxDimPx)
        val key = bitmapCache.keyForPage("${page.id}_$variant", "thumb_$maxDimPx")
        return bitmapCache.get(key, maxDimPx, maxDimPx)
            ?: bitmapCache.putThumbnail("${page.id}_$variant", page.effectiveBitmap, maxDimPx)
    }

    override fun onCleared() {
        super.onCleared()
        autoDraftJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        runCatching { com.example.print.PrintStationManager.stopDiscovery() }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }
        runCatching { com.example.print.EsclScannerManager.stopDiscovery() }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }
        bitmapCache.trimMemory(0.25f)
        runCatching { cachedSpoolFile?.delete() }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }
        cachedSpoolFile = null
        cachedSpoolSignature = 0
    }

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo

    // Auto-draft debounce job & serialization mutex
    private var autoDraftJob: Job? = null
    private val draftSaveMutex = Mutex()

    // Instant spool PDF cache keyed on (pages signature, effective config, filter, highRes)
    @Volatile
    private var cachedSpoolSignature: Int = 0
    @Volatile
    private var cachedSpoolFile: File? = null

    private fun computeSpoolSignature(
        pages: List<PageItem>,
        config: SheetConfig,
        filter: SheetExportFilter,
        highRes: Boolean,
        selectedOneBasedSheets: List<Int>? = null,
        pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.PRINT_MASTER
    ): Int {
        var h = config.hashCode()
        h = 31 * h + filter.hashCode()
        h = 31 * h + if (highRes) 1231 else 1237
        h = 31 * h + (selectedOneBasedSheets?.hashCode() ?: 0)
        h = 31 * h + pdfOptimizationPreset.hashCode()
        h = 31 * h + pages.size
        pages.forEach { p ->
            h = 31 * h + p.id.hashCode()
            h = 31 * h + p.rotationDegrees
            h = 31 * h + (p.cropRect?.hashCode() ?: 0)
            h = 31 * h + p.textEdits.hashCode()
            h = 31 * h + if (p.isBlank) 1 else 0
        }
        return h
    }

    /**
     * Persists individual print station settings for the active draft without altering global defaults.
     */
    fun updateDraftPrintSettings(settings: com.example.model.DraftPrintSettings) {
        val normalized = settings.copy(
            copies = settings.copies.coerceIn(1, 99),
            hasCustomSaved = true
        )
        if (_config.value.printSettings == normalized) return
        val updatedConfig = _config.value.copy(printSettings = normalized)
        _config.value = updatedConfig
        val activeDraftId = _currentDraftId.value
        if (activeDraftId != null) {
            recentsDraftsManager.updateDraftConfig(activeDraftId, updatedConfig)
        } else if (_pages.value.isNotEmpty()) {
            triggerAutoDraft()
        }
    }

    /**
     * Generates (or instantaneously reuses a cached) print-grade imposed PDF for Page Weaver's In-App Print Station.
     * Defaults to 300 DPI Print Master (or the draft's selected quality preset) with 100% native vector preservation.
     */
    suspend fun prepareSpoolPdfForPrintStation(
        context: Context,
        filter: SheetExportFilter = SheetExportFilter.ALL,
        isEcoModeOverride: Boolean? = null,
        selectedOneBasedSheets: List<Int>? = null,
        paperSizeOverride: PaperSize? = null,
        orientationOverride: SheetOrientation? = null,
        pdfOptimizationPreset: PdfOptimizationPreset = _config.value.printSettings.printQuality,
        printCropRect: CropRect? = null,
        layoutModeOverride: LayoutMode? = null,
        impositionOrderOverride: ImpositionOrder? = null,
        marginPtOverride: Float? = null,
        spacingPtOverride: Float? = null,
        showCutLinesOverride: Boolean? = null
    ): File? {
        val baseConfig = _config.value
        val effectiveMargin = marginPtOverride ?: baseConfig.marginPt
        val effectiveConfig = baseConfig.copy(
            isEcoMode = isEcoModeOverride ?: baseConfig.isEcoMode,
            paperSize = paperSizeOverride ?: baseConfig.paperSize,
            orientation = orientationOverride ?: baseConfig.orientation,
            layoutMode = layoutModeOverride ?: baseConfig.layoutMode,
            impositionOrder = impositionOrderOverride ?: baseConfig.impositionOrder,
            drawMargins = if (marginPtOverride != null) marginPtOverride > 0.1f else baseConfig.drawMargins,
            marginPt = effectiveMargin,
            spacingPt = spacingPtOverride ?: baseConfig.spacingPt,
            showCutLines = showCutLinesOverride ?: baseConfig.showCutLines
        )
        val hasPrintCrop = printCropRect != null && !printCropRect.isFull
        val (freshSheets, pagesSnapshot) = withContext(Dispatchers.Default) {
            val rawPages = _pages.value
            val printPages = if (hasPrintCrop) {
                rawPages.map { page ->
                    if (page.isBlank) page
                    else page.copy(
                        cropRect = CropRect.composePrintCrop(page.cropRect, printCropRect),
                        croppedBitmap = null
                    )
                }
            } else {
                rawPages
            }
            val sheets = if (printPages.isEmpty()) {
                emptyList()
            } else {
                PdfExporter.composeSheets(printPages, effectiveConfig)
            }
            sheets to printPages
        }
        if (freshSheets.isEmpty()) return null
        val targetSheets = if (!selectedOneBasedSheets.isNullOrEmpty()) {
            PdfExporter.filterSheetsBySequence(freshSheets, selectedOneBasedSheets)
        } else {
            PdfExporter.filterSheets(freshSheets, filter)
        }
        if (targetSheets.isEmpty()) return null

        val sig = computeSpoolSignature(
            pages = pagesSnapshot,
            config = effectiveConfig,
            filter = filter,
            highRes = true,
            selectedOneBasedSheets = selectedOneBasedSheets,
            pdfOptimizationPreset = pdfOptimizationPreset
        )
        val existing = cachedSpoolFile
        if (sig == cachedSpoolSignature && existing != null && existing.exists() && existing.length() > 0L) {
            return existing
        }

        val docTitle = getSuggestedExportFileName()
        val baseName = PrepressRenderCommons.sanitizeFileName(
            ExportFormat.stripKnownExtension(docTitle),
            fallback = "Document"
        )
        val suggestedName = "${baseName}${filter.fileSuffix}_station.pdf"
        val rendered = PdfExporter.exportToCachePdf(
            context = context,
            sheets = targetSheets,
            config = effectiveConfig,
            suggestedFileName = suggestedName,
            filter = SheetExportFilter.ALL,
            highResolutionMode = true,
            workspacePages = pagesSnapshot,
            pdfOptimizationPreset = pdfOptimizationPreset
        )
        if (rendered != null && rendered.exists() && rendered.length() > 0L) {
            val prev = cachedSpoolFile
            cachedSpoolSignature = sig
            cachedSpoolFile = rendered
            if (prev != null && prev.absolutePath != rendered.absolutePath) {
                runCatching { prev.delete() }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }
            }
        }
        return rendered
    }

    // Automatically recomputed sheets whenever pages or config changes
    val composedSheets: StateFlow<List<ComposedSheet>> = combine(_pages, _config) { pages, config ->
        PdfExporter.composeSheets(pages, config)
    }.flowOn(Dispatchers.Default)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==========================================
    // NAVIGATION & SESSION CONTROL
    // ==========================================

    fun navigateToHome() {
        if (_pages.value.isNotEmpty()) {
            saveCurrentAsDraft(silent = true)
        }
        _currentScreen.value = AppScreen.HOME
    }

    fun openEditor() {
        _currentScreen.value = AppScreen.EDITOR
    }

    // ==========================================
    // AUTO-DRAFTING
    // ==========================================

    private fun triggerAutoDraft() {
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

    fun saveCurrentAsDraft(silent: Boolean = false, onSaved: (() -> Unit)? = null) {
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

    fun resumeDraft(draft: DraftItem) {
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

    fun deleteDraft(draftId: String) {
        recentsDraftsManager.deleteDraft(draftId)
        if (_currentDraftId.value == draftId) {
            _currentDraftId.value = null
        }
        _statusMessage.value = "Draft deleted"
    }

    fun renameDraft(draftId: String, newTitle: String) {
        val clean = newTitle.trim().ifBlank { "Untitled Draft" }
        recentsDraftsManager.renameDraft(draftId, clean)
        if (_currentDraftId.value == draftId) {
            _documentName.value = clean
            _config.value = _config.value.copy(documentTitle = clean)
        }
    }

    fun removeRecent(recentId: String) {
        recentsDraftsManager.removeRecent(recentId)
        _statusMessage.value = "Removed from Recents"
    }

    fun renameRecent(recentId: String, newName: String) {
        recentsDraftsManager.renameRecent(recentId, newName)
    }

    fun openRecent(context: Context, item: RecentItem) {
        recentsDraftsManager.openRecentFile(context, item)
    }

    /**
     * Loads an exported recent imposition project back into the studio editor session.
     */
    fun editRecentInEditor(context: Context, item: RecentItem) {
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
                        triggerAutoDraft()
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

    fun shareRecent(context: Context, item: RecentItem) {
        recentsDraftsManager.shareRecentFile(context, item)
    }

    fun printRecent(context: Context, item: RecentItem) {
        printRecentWithFilter(context, item, SheetExportFilter.ALL)
    }

    fun printRecentWithFilter(
        context: Context,
        item: RecentItem,
        filter: SheetExportFilter = SheetExportFilter.ALL
    ) {
        viewModelScope.launch {
            val file = File(item.filePath)
            if (!file.exists()) {
                _statusMessage.value = "Cached PDF not found. Opening document to print..."
                openRecent(context, item)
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

    fun shareRecentWithFilter(
        context: Context,
        item: RecentItem,
        filter: SheetExportFilter = SheetExportFilter.ALL
    ) {
        viewModelScope.launch {
            val file = File(item.filePath)
            if (!file.exists()) {
                _statusMessage.value = "Cached PDF not found. Opening document..."
                openRecent(context, item)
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

    fun printDraftWithFilter(
        context: Context,
        draft: DraftItem,
        filter: SheetExportFilter = SheetExportFilter.ALL
    ) = prepareDraftAndDispatch(context, draft, filter, shareToPrinterApp = false)

    fun shareDraftWithFilter(
        context: Context,
        draft: DraftItem,
        filter: SheetExportFilter = SheetExportFilter.ALL
    ) = prepareDraftAndDispatch(context, draft, filter, shareToPrinterApp = true)

    /**
     * Renders a saved Draft directly into a spool PDF for PrintStationDialog on HomeScreen
     * without disrupting the current screen navigation.
     */
    suspend fun prepareDraftSpoolPdf(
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

    private fun prepareDraftAndDispatch(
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
                dispatchPdfPrintOrShare(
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

    fun refreshStorageMetrics() {
        viewModelScope.launch {
            StorageManager.refreshMetrics(getApplication(), recents.value, drafts.value)
        }
    }

    fun clearTemporaryCache(onComplete: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            withContext(Dispatchers.IO) { bitmapCache.clearAll() }
            val freed = StorageManager.clearTemporaryCache(app)
            StorageManager.refreshMetrics(app, recents.value, drafts.value)
            _statusMessage.value = "Temporary cache cleared: ${StorageMetrics.formatBytes(freed)} freed."
            onComplete?.invoke(freed)
        }
    }

    fun clearDownloadedApks(onComplete: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val freed = StorageManager.clearDownloadedApks(app)
            StorageManager.refreshMetrics(app, recents.value, drafts.value)
            _statusMessage.value = "Downloaded update APKs cleared: ${StorageMetrics.formatBytes(freed)} freed."
            onComplete?.invoke(freed)
        }
    }

    fun optimizeStorage(onComplete: ((Long) -> Unit)? = null) {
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

    fun clearAllRecentExports(onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            recentsDraftsManager.clearAllRecents()
            StorageManager.refreshMetrics(getApplication(), recents.value, drafts.value)
            _statusMessage.value = "Cleared all recent export files."
            onComplete?.invoke()
        }
    }

    fun clearAllDrafts(onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            recentsDraftsManager.clearAllDrafts()
            _currentDraftId.value = null
            StorageManager.refreshMetrics(getApplication(), recents.value, drafts.value)
            _statusMessage.value = "Cleared all saved drafts."
            onComplete?.invoke()
        }
    }

    fun clearAllStorage(onComplete: ((Long) -> Unit)? = null) {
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

    private fun takeSnapshot(actionDescription: String): WorkspaceSnapshot {
        return WorkspaceSnapshot(
            pages = _pages.value,
            config = _config.value,
            selectedPageId = _selectedPageId.value,
            documentName = _documentName.value,
            actionDescription = actionDescription
        )
    }

    private fun recordAction(actionDescription: String) {
        undoStack.add(takeSnapshot(actionDescription))
        val maxSnapshots = when {
            _pages.value.size > 40 -> 10
            _pages.value.size > 20 -> 16
            else -> 25
        }
        while (undoStack.size > maxSnapshots) {
            undoStack.removeAt(0)
        }
        redoStack.clear()
        updateUndoRedoStates()
        triggerAutoDraft()
    }

    private fun updateUndoRedoStates() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val currentSnapshot = takeSnapshot("Current State")
        redoStack.add(currentSnapshot)

        val previousSnapshot = undoStack.removeAt(undoStack.size - 1)
        val validIds = previousSnapshot.pages.map { it.id }.toSet()
        _pages.value = previousSnapshot.pages
        _config.value = previousSnapshot.config
        _selectedPageId.value = previousSnapshot.selectedPageId?.takeIf { it in validIds } ?: previousSnapshot.pages.firstOrNull()?.id
        _selectedPageIds.value = _selectedPageIds.value.filterTo(mutableSetOf()) { it in validIds }
        _documentName.value = previousSnapshot.documentName
        _statusMessage.value = "Undid: ${previousSnapshot.actionDescription}"

        updateUndoRedoStates()
        triggerAutoDraft()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val currentSnapshot = takeSnapshot("Current State")
        undoStack.add(currentSnapshot)

        val nextSnapshot = redoStack.removeAt(redoStack.size - 1)
        val validIds = nextSnapshot.pages.map { it.id }.toSet()
        _pages.value = nextSnapshot.pages
        _config.value = nextSnapshot.config
        _selectedPageId.value = nextSnapshot.selectedPageId?.takeIf { it in validIds } ?: nextSnapshot.pages.firstOrNull()?.id
        _selectedPageIds.value = _selectedPageIds.value.filterTo(mutableSetOf()) { it in validIds }
        _documentName.value = nextSnapshot.documentName
        _statusMessage.value = "Redid: ${nextSnapshot.actionDescription}"

        updateUndoRedoStates()
        triggerAutoDraft()
    }

    fun setDocumentName(newName: String) {
        val clean = ExportFormat.stripKnownExtension(newName.trim()).trim()
        if (clean.isNotBlank() && clean != _documentName.value) {
            recordAction("Rename document to $clean")
            _documentName.value = clean
            _config.value = _config.value.copy(documentTitle = clean)
        }
    }

    // ==========================================
    // WORKSPACE OPERATIONS & SESSION RESET
    // ==========================================

    /**
     * Atomically clears all prior session state (cancels pending auto-drafts, clears undo/redo stacks,
     * clears multi-selection, resets preview zoom and draft ID) and establishes a fresh document workspace.
     */
    private fun resetSessionState(
        newDocumentName: String,
        initialPages: List<PageItem>,
        newConfig: SheetConfig? = null,
        newDraftId: String? = null
    ) {
        autoDraftJob?.cancel()
        _draftSaveStatus.value = DraftSaveStatus.IDLE
        _currentDraftId.value = newDraftId
        undoStack.clear()
        redoStack.clear()
        updateUndoRedoStates()
        _selectedPageIds.value = emptySet()
        _selectedPageId.value = initialPages.firstOrNull()?.id
        _previewZoom.value = 1.0f
        _config.value = newConfig ?: userPreferencesManager.getPreferences().toSheetConfig(newDocumentName)
        _documentName.value = newDocumentName
        _pages.value = initialPages
    }

    fun loadSampleDocument() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val sample = withContext(Dispatchers.Default) {
                    PdfRendererHelper.generateSampleDocument(getApplication())
                }
                resetSessionState(
                    newDocumentName = "Sample Publication",
                    initialPages = sample,
                    newConfig = userPreferencesManager.getPreferences().toSheetConfig("Sample Publication"),
                    newDraftId = null
                )
                _currentScreen.value = AppScreen.EDITOR
                _statusMessage.value = "Loaded 8-page sample publication."
                triggerAutoDraft()
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _statusMessage.value = "Could not load sample publication."
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Copies ML Kit scanner content URIs to private cache on IO before opening/appending them.
     */
    fun importScannedUris(context: Context, rawUris: List<Uri>, isNewDocument: Boolean) {
        if (rawUris.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            _statusMessage.value = "Processing ${rawUris.size} scanned page(s)..."
            try {
                val appCtx = context.applicationContext
                val workers = com.example.util.PerformanceGovernor.currentProfile(appCtx).cpuWorkerCount.coerceIn(1, 6)
                val safeUris = withContext(Dispatchers.IO) {
                    com.example.util.ParallelComputeEngine.mapIndexedParallelOrdered(
                        items = rawUris,
                        concurrency = workers,
                        dispatcher = Dispatchers.IO
                    ) { _, uri ->
                        try {
                            val isPdf = uri.toString().contains(".pdf", ignoreCase = true)
                            val extension = if (isPdf) ".pdf" else ".jpg"
                            val scansDir = File(appCtx.cacheDir, "scanned_pages").apply { if (!exists()) mkdirs() }
                            val targetFile = File(scansDir, "scan_${System.currentTimeMillis()}_${UUID.randomUUID()}$extension")
                            appCtx.contentResolver.openInputStream(uri)?.use { input ->
                                java.io.FileOutputStream(targetFile).use { output ->
                                    input.copyTo(output)
                                }
                            }
                            if (targetFile.exists() && targetFile.length() > 0L) {
                                com.example.util.AndroidCompatUtils.safeFileProviderUri(appCtx, targetFile)
                                    ?: Uri.fromFile(targetFile)
                            } else uri
                        } catch (e: Exception) {
                            com.example.util.AppLogger.d("PageWeaverViewModel", "Failed to cache scanned URI locally; using original URI", e)
                            uri
                        }
                    }
                }
                if (isNewDocument) {
                    startNewDocumentWithUris(appCtx, safeUris)
                } else {
                    importDocuments(appCtx, safeUris, isNewDocument = false)
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _isLoading.value = false
                _statusMessage.value = "Failed to import scanned pages."
            }
        }
    }

    /**
     * Creates a brand new document from selected URIs, completely clearing any prior document
     * state, active drafts, undo history, and configuration.
     */
    fun startNewDocumentWithUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            _statusMessage.value = "Creating new document from ${uris.size} file(s)..."
            try {
                val importWorkers = com.example.util.PerformanceGovernor.currentProfile(context).cpuWorkerCount.coerceIn(1, 4)
                val perUriPages = com.example.util.ParallelComputeEngine.mapIndexedParallelOrdered(
                    items = uris,
                    concurrency = importWorkers,
                    dispatcher = Dispatchers.IO
                ) { _, uri ->
                    PdfRendererHelper.loadPagesFromUri(context, uri)
                }
                val imported = mutableListOf<PageItem>()
                var primaryDocName: String? = null
                for (pageList in perUriPages) {
                    if (primaryDocName == null && pageList.isNotEmpty()) {
                        primaryDocName = ExportFormat.stripKnownExtension(pageList.first().sourceName)
                    }
                    imported.addAll(pageList)
                }

                if (imported.isNotEmpty()) {
                    val resolvedTitle = primaryDocName ?: "New Document"
                    resetSessionState(
                        newDocumentName = resolvedTitle,
                        initialPages = imported,
                        newConfig = userPreferencesManager.getPreferences().toSheetConfig(resolvedTitle),
                        newDraftId = null
                    )
                    _currentScreen.value = AppScreen.EDITOR
                    _statusMessage.value = "New document created (${imported.size} pages)."
                    triggerAutoDraft()
                } else {
                    _statusMessage.value = "Could not decode pages from selected files."
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _statusMessage.value = "Could not decode pages from selected files."
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Starts a new blank document project with a clean workspace session.
     */
    fun startBlankDocument(title: String = "Untitled Document") {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val blankPage = PdfRendererHelper.createBlankPage()
                resetSessionState(
                    newDocumentName = title,
                    initialPages = listOf(blankPage),
                    newConfig = userPreferencesManager.getPreferences().toSheetConfig(title),
                    newDraftId = null
                )
                _currentScreen.value = AppScreen.EDITOR
                _statusMessage.value = "Started new blank document."
                triggerAutoDraft()
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Imports pages into the workspace. If [isNewDocument] is true, replaces existing pages;
     * otherwise appends to current pages.
     */
    fun importDocuments(context: Context, uris: List<Uri>, isNewDocument: Boolean = false) {
        if (isNewDocument) {
            startNewDocumentWithUris(context, uris)
            return
        }

        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            _statusMessage.value = "Adding ${uris.size} file(s) to document..."
            try {
                val importWorkers = com.example.util.PerformanceGovernor.currentProfile(context).cpuWorkerCount.coerceIn(1, 4)
                val perUriPages = com.example.util.ParallelComputeEngine.mapIndexedParallelOrdered(
                    items = uris,
                    concurrency = importWorkers,
                    dispatcher = Dispatchers.IO
                ) { _, uri ->
                    PdfRendererHelper.loadPagesFromUri(context, uri)
                }
                val imported = mutableListOf<PageItem>()
                var primaryDocName: String? = null
                for (pageList in perUriPages) {
                    if (primaryDocName == null && pageList.isNotEmpty()) {
                        primaryDocName = ExportFormat.stripKnownExtension(pageList.first().sourceName)
                    }
                    imported.addAll(pageList)
                }

                if (imported.isNotEmpty()) {
                    recordAction("Add ${imported.size} pages")
                    val updated = _pages.value + imported
                    _pages.value = updated
                    if (primaryDocName != null && (_pages.value.size == imported.size || _documentName.value == "Untitled Document")) {
                        _documentName.value = primaryDocName
                        _config.value = _config.value.copy(documentTitle = primaryDocName)
                    }
                    _selectedPageId.value = imported.first().id
                    _currentScreen.value = AppScreen.EDITOR
                    _statusMessage.value = "Added ${imported.size} pages (${updated.size} total in workspace)."
                    triggerAutoDraft()
                } else {
                    _statusMessage.value = "Could not decode pages from selected files."
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _statusMessage.value = "Could not decode pages from selected files."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectPage(pageId: String?) {
        _selectedPageId.value = pageId
        if (pageId != null) {
            _config.value = _config.value.copy(posterTargetPageId = pageId)
        }
    }

    fun togglePageSelection(pageId: String) {
        val current = _selectedPageIds.value.toMutableSet()
        if (current.contains(pageId)) {
            current.remove(pageId)
        } else {
            current.add(pageId)
        }
        _selectedPageIds.value = current
    }

    fun selectAllPages() {
        _selectedPageIds.value = _pages.value.map { it.id }.toSet()
    }

    fun clearMultiSelection() {
        _selectedPageIds.value = emptySet()
    }

    fun setMultiSelection(pageIds: Set<String>) {
        _selectedPageIds.value = pageIds
    }

    fun rotatePage(pageId: String) {
        rotatePages(listOf(pageId), 90)
    }

    fun rotatePages(pageIds: Collection<String>, degrees: Int = 90) {
        if (pageIds.isEmpty()) return
        val delta = normalizeRotationDegrees(degrees)
        if (delta == 0) return
        val current = _pages.value.toMutableList()
        val count = pageIds.size
        recordAction("Rotate $count page(s) by $degrees°")
        for (i in current.indices) {
            val page = current[i]
            if (pageIds.contains(page.id)) {
                val newRot = normalizeRotationDegrees(page.rotationDegrees + delta)
                val newCropRect = page.cropRect?.rotated(delta)
                val newTextEdits = if (page.textEdits.isNotEmpty()) {
                    page.textEdits.map { it.rotated(delta) }
                } else {
                    page.textEdits
                }
                val newCropped = if (page.croppedBitmap != null && !page.croppedBitmap.isRecycled) {
                    PdfRendererHelper.rotateBitmap(page.croppedBitmap, delta)
                } else null
                current[i] = page.copy(
                    rotationDegrees = newRot,
                    cropRect = newCropRect,
                    croppedBitmap = newCropped,
                    textEdits = newTextEdits
                )
            }
        }
        _pages.value = current
        _statusMessage.value = "Rotated $count page(s) by $degrees°"
        triggerAutoDraft()
    }

    fun rotateAllPages(degrees: Int = 90) {
        rotatePages(_pages.value.map { it.id }, degrees)
    }

    fun resetPagesOrientation(pageIds: Collection<String>) {
        if (pageIds.isEmpty()) return
        val current = _pages.value.toMutableList()
        recordAction("Reset orientation for ${pageIds.size} page(s)")
        for (i in current.indices) {
            val page = current[i]
            if (pageIds.contains(page.id)) {
                val reverseDelta = normalizeRotationDegrees(-page.rotationDegrees)
                val restoredCropRect = if (reverseDelta != 0) page.cropRect?.rotated(reverseDelta) else page.cropRect
                val restoredTextEdits = if (reverseDelta != 0 && page.textEdits.isNotEmpty()) {
                    page.textEdits.map { it.rotated(reverseDelta) }
                } else page.textEdits
                val restoredCropped = if (restoredCropRect != null && !restoredCropRect.isFull) {
                    PdfRendererHelper.cropBitmap(page.bitmap, restoredCropRect)
                } else null
                current[i] = page.copy(
                    rotationDegrees = 0,
                    cropRect = restoredCropRect,
                    croppedBitmap = restoredCropped,
                    textEdits = restoredTextEdits
                )
            }
        }
        _pages.value = current
        _statusMessage.value = "Reset orientation for ${pageIds.size} page(s)"
        triggerAutoDraft()
    }

    fun resetAllPagesOrientation() {
        resetPagesOrientation(_pages.value.map { it.id })
    }

    /**
     * Batch Auto-Rotate by Orientation Detection (Normalize Page Angles).
     * Scans imported pages, finds any pages that do not match the consensus (majority)
     * orientation, and rotates them 90° so all pages are uniformly aligned with 1 tap.
     */
    fun normalizePageOrientations(targetLandscape: Boolean? = null) {
        val current = _pages.value
        if (current.isEmpty()) return

        val landscapeCount = current.count { it.isLandscape }
        val portraitCount = current.size - landscapeCount

        val shouldBeLandscape = targetLandscape ?: (landscapeCount > portraitCount)
        val pagesToRotate = current.filter { it.isLandscape != shouldBeLandscape }

        if (pagesToRotate.isEmpty()) {
            _statusMessage.value = "All pages already aligned to ${if (shouldBeLandscape) "Landscape" else "Portrait"}"
            return
        }

        rotatePages(pagesToRotate.map { it.id }, 90)
        _statusMessage.value = "Auto-aligned ${pagesToRotate.size} page(s) to ${if (shouldBeLandscape) "Landscape" else "Portrait"}"
    }

    fun setPosterGrid(rows: Int, cols: Int) {
        val r = rows.coerceIn(1, 6)
        val c = cols.coerceIn(1, 6)
        recordAction("Set Poster Tiling (${c}×${r})")
        val current = _config.value
        val targetPageId = current.posterTargetPageId ?: _selectedPageId.value ?: _pages.value.firstOrNull()?.id
        _config.value = current.copy(
            layoutMode = LayoutMode.ONE_IN_ONE,
            posterGridRows = r,
            posterGridCols = c,
            impositionOrder = ImpositionOrder.POSTER_TILING,
            posterTargetPageId = targetPageId
        )
        _statusMessage.value = "Poster Tiling: ${c}×${r} Grid (${c * r} Sheets)"
    }

    fun setPagesOrientation(pageIds: Collection<String>, targetLandscape: Boolean) {
        if (pageIds.isEmpty()) return
        val current = _pages.value.toMutableList()
        val idSet = pageIds.toSet()
        val hasAnyChange = current.any { idSet.contains(it.id) && !it.isBlank && it.isLandscape != targetLandscape }
        if (!hasAnyChange) {
            _statusMessage.value = "Selected page(s) are already ${if (targetLandscape) "Landscape" else "Portrait"}"
            return
        }
        var modified = 0
        recordAction("Set orientation to ${if (targetLandscape) "Landscape" else "Portrait"}")
        for (i in current.indices) {
            val page = current[i]
            if (idSet.contains(page.id) && !page.isBlank) {
                if (page.isLandscape != targetLandscape) {
                    val newRot = normalizeRotationDegrees(page.rotationDegrees + 90)
                    val newCropRect = page.cropRect?.rotated(90)
                    val newTextEdits = if (page.textEdits.isNotEmpty()) {
                        page.textEdits.map { it.rotated(90) }
                    } else page.textEdits
                    val newCropped = if (page.croppedBitmap != null && !page.croppedBitmap.isRecycled) {
                        PdfRendererHelper.rotateBitmap(page.croppedBitmap, 90)
                    } else null
                    current[i] = page.copy(
                        rotationDegrees = newRot,
                        cropRect = newCropRect,
                        croppedBitmap = newCropped,
                        textEdits = newTextEdits
                    )
                    modified++
                }
            }
        }
        _pages.value = current
        _statusMessage.value = "Updated orientation for $modified page(s)"
        if (modified > 0) triggerAutoDraft()
    }

    fun movePage(fromIndex: Int, toIndex: Int) {
        val current = _pages.value.toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices && fromIndex != toIndex) {
            recordAction("Move page #${fromIndex + 1} to #${toIndex + 1}")
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            _pages.value = current
            _statusMessage.value = "Moved page to #${toIndex + 1}"
        }
    }

    fun movePages(movingIds: List<String>, toIndex: Int) {
        if (movingIds.isEmpty()) return
        val current = _pages.value.toMutableList()
        val movingPages = current.filter { movingIds.contains(it.id) }
        if (movingPages.isEmpty()) return

        recordAction("Move ${movingPages.size} page(s)")
        current.removeAll { movingIds.contains(it.id) }
        val target = toIndex.coerceIn(0, current.size)
        current.addAll(target, movingPages)
        _pages.value = current
        _statusMessage.value = "Moved ${movingPages.size} page(s) to position #${target + 1}"
    }

    fun reorderPages(newOrder: List<PageItem>, actionDescription: String = "Reorder pages") {
        if (newOrder.size != _pages.value.size) return
        recordAction(actionDescription)
        _pages.value = newOrder
        _statusMessage.value = "Page order updated"
    }

    fun moveSelectedPage(direction: Int) {
        val id = _selectedPageId.value ?: return
        val current = _pages.value
        val idx = current.indexOfFirst { it.id == id }
        if (idx != -1) {
            val newIdx = idx + direction
            if (newIdx in current.indices) {
                movePage(idx, newIdx)
            }
        }
    }

    fun duplicatePage(pageId: String) {
        duplicateSelectedPages(listOf(pageId))
    }

    fun duplicateSelectedPages(pageIds: Collection<String>) {
        if (pageIds.isEmpty()) return
        val current = _pages.value.toMutableList()
        val count = pageIds.size
        recordAction("Duplicate $count page(s)")
        val newPages = mutableListOf<PageItem>()
        var lastCreatedId: String? = null
        for (page in current) {
            newPages.add(page)
            if (pageIds.contains(page.id)) {
                val copy = page.copy(id = UUID.randomUUID().toString())
                newPages.add(copy)
                lastCreatedId = copy.id
            }
        }
        _pages.value = newPages
        if (lastCreatedId != null) {
            _selectedPageId.value = lastCreatedId
        }
        _statusMessage.value = "Duplicated $count page(s)"
    }

    /**
     * Splits wide 2-page landscape scans down the vertical center line
     * into two sequential portrait pages.
     */
    fun splitLandscapeSpreads(targetPageIds: Collection<String> = emptyList()) {
        val snapshot = _pages.value
        val candidateIds = if (targetPageIds.isNotEmpty()) targetPageIds.toSet() else snapshot.map { it.id }.toSet()
        val landscapeTargets = snapshot.filter { candidateIds.contains(it.id) && it.isLandscape && !it.isBlank }
        if (landscapeTargets.isEmpty()) {
            _statusMessage.value = "No landscape 2-page spreads found to split"
            return
        }
        val targetRotations = landscapeTargets.associate { it.id to it.rotationDegrees }
        val targetSet = targetRotations.keys
        viewModelScope.launch {
            val leftCrop = CropRect(0f, 0f, 0.5f, 1f)
            val rightCrop = CropRect(0.5f, 0f, 1f, 1f)
            val splitBitmaps: Map<String, Pair<Bitmap?, Bitmap?>> = withContext(Dispatchers.Default) {
                landscapeTargets.associate { page ->
                    val oriented = if (page.rotationDegrees != 0) {
                        PdfRendererHelper.rotateBitmap(page.bitmap, page.rotationDegrees)
                    } else {
                        page.bitmap
                    }
                    try {
                        val leftBmp = PdfRendererHelper.cropBitmap(oriented, leftCrop)
                        val rightBmp = PdfRendererHelper.cropBitmap(oriented, rightCrop)
                        page.id to Pair(leftBmp, rightBmp)
                    } finally {
                        if (oriented !== page.bitmap && !oriented.isRecycled) {
                            oriented.recycle()
                        }
                    }
                }
            }

            val latest = _pages.value
            var splitCount = 0
            val usedIds = HashSet<String>()
            val newPages = mutableListOf<PageItem>()
            for (page in latest) {
                if (targetSet.contains(page.id) &&
                    page.isLandscape &&
                    !page.isBlank &&
                    targetRotations[page.id] == page.rotationDegrees
                ) {
                    val halves = splitBitmaps[page.id]
                    usedIds.add(page.id)
                    val leftHalf = page.copy(
                        id = UUID.randomUUID().toString(),
                        cropRect = leftCrop,
                        croppedBitmap = halves?.first,
                        textEdits = remapTextEditsForCrop(page.textEdits, leftCrop)
                    )
                    val rightHalf = page.copy(
                        id = UUID.randomUUID().toString(),
                        cropRect = rightCrop,
                        croppedBitmap = halves?.second,
                        textEdits = remapTextEditsForCrop(page.textEdits, rightCrop)
                    )
                    newPages.add(leftHalf)
                    newPages.add(rightHalf)
                    splitCount++
                } else {
                    newPages.add(page)
                }
            }
            // Recycle any computed split bitmaps whose source page was removed or rotated concurrently
            for ((pageId, pair) in splitBitmaps) {
                if (pageId !in usedIds) {
                    val firstBmp = pair.first
                    if (firstBmp != null && !firstBmp.isRecycled) {
                        try { firstBmp.recycle() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PageWeaverViewModel", "Ignored Exception", ignoredEx) }
                    }
                    val secondBmp = pair.second
                    if (secondBmp != null && !secondBmp.isRecycled) {
                        try { secondBmp.recycle() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PageWeaverViewModel", "Ignored Exception", ignoredEx) }
                    }
                }
            }
            if (splitCount == 0) {
                _statusMessage.value = "No landscape 2-page spreads found to split"
                return@launch
            }
            recordAction("Split $splitCount landscape spread(s)")
            _pages.value = newPages
            _statusMessage.value = "Split $splitCount spread(s) into sequential portrait pages"
            triggerAutoDraft()
        }
    }

    fun insertBlankPage() {
        val id = _selectedPageId.value
        val current = _pages.value
        val index = if (id != null) current.indexOfFirst { it.id == id } else current.size - 1
        insertBlankPageAt(index + 1)
    }

    fun insertBlankPageAt(index: Int) {
        recordAction("Insert blank page")
        val current = _pages.value.toMutableList()
        val blank = PdfRendererHelper.createBlankPage()
        val safeIndex = index.coerceIn(0, current.size)
        current.add(safeIndex, blank)
        _pages.value = current
        _selectedPageId.value = blank.id
        _statusMessage.value = "Inserted blank page at #${safeIndex + 1}"
    }

    fun insertBlankPagesAtEnd(count: Int) {
        val safeCount = count.coerceIn(1, 32)
        recordAction("Insert $safeCount blank page(s)")
        val current = _pages.value.toMutableList()
        var lastBlankId: String? = null
        repeat(safeCount) {
            val blank = PdfRendererHelper.createBlankPage()
            current.add(blank)
            lastBlankId = blank.id
        }
        _pages.value = current
        if (lastBlankId != null) {
            _selectedPageId.value = lastBlankId
        }
        _statusMessage.value = "Added $safeCount blank page(s)"
    }

    fun deletePage(pageId: String) {
        deleteSelectedPages(listOf(pageId))
    }

    fun deleteSelectedPages(pageIds: Collection<String>) {
        if (pageIds.isEmpty()) return
        val current = _pages.value.toMutableList()
        val idSet = pageIds.toSet()
        val matchingIds = current.filter { idSet.contains(it.id) }.map { it.id }.toSet()
        if (matchingIds.isEmpty()) return
        if (current.size <= matchingIds.size) {
            _statusMessage.value = "Cannot delete all pages in document"
            return
        }
        val count = matchingIds.size
        recordAction("Delete $count page(s)")
        current.removeAll { matchingIds.contains(it.id) }
        val cfg = _config.value
        val prunedTransforms = cfg.cellTransforms.filterKeys { it !in matchingIds }
        val updatedPosterTarget = cfg.posterTargetPageId?.takeIf { it !in matchingIds }
        if (prunedTransforms.size != cfg.cellTransforms.size || updatedPosterTarget != cfg.posterTargetPageId) {
            _config.value = cfg.copy(
                cellTransforms = prunedTransforms,
                posterTargetPageId = updatedPosterTarget
            )
        }
        _pages.value = current
        _selectedPageIds.value = emptySet()
        _selectedPageId.value = current.firstOrNull()?.id
        _statusMessage.value = "Deleted $count page(s)"
        triggerAutoDraft()
    }

    fun cropPage(pageId: String, cropRect: CropRect) {
        viewModelScope.launch {
            val targetItem = _pages.value.firstOrNull { it.id == pageId } ?: return@launch
            val croppedBmp = if (cropRect.isFull) {
                null
            } else {
                withContext(Dispatchers.Default) {
                    val oriented = if (targetItem.rotationDegrees != 0) {
                        PdfRendererHelper.rotateBitmap(targetItem.bitmap, targetItem.rotationDegrees)
                    } else {
                        targetItem.bitmap
                    }
                    try {
                        PdfRendererHelper.cropBitmap(oriented, cropRect)
                    } finally {
                        if (oriented !== targetItem.bitmap && !oriented.isRecycled) {
                            oriented.recycle()
                        }
                    }
                }
            }

            val current = _pages.value.toMutableList()
            val index = current.indexOfFirst { it.id == pageId }
            if (index != -1) {
                val latestItem = current[index]
                if (!cropRect.isFull && latestItem.rotationDegrees != targetItem.rotationDegrees) {
                    if (croppedBmp != null && croppedBmp !== targetItem.bitmap && !croppedBmp.isRecycled) {
                        try { croppedBmp.recycle() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PageWeaverViewModel", "Ignored Exception", ignoredEx) }
                    }
                    return@launch
                }
                recordAction("Crop page #${index + 1}")
                val targetCrop: CropRect? = if (cropRect.isFull) null else cropRect
                val remappedEdits = remapTextEditsForCropChange(
                    edits = latestItem.textEdits,
                    oldCrop = latestItem.cropRect,
                    newCrop = targetCrop
                )
                if (cropRect.isFull) {
                    current[index] = latestItem.copy(
                        cropRect = null,
                        croppedBitmap = null,
                        textEdits = remappedEdits
                    )
                    _pages.value = current
                    _statusMessage.value = "Reset crop for page #${index + 1}"
                } else {
                    current[index] = latestItem.copy(
                        cropRect = cropRect,
                        croppedBitmap = croppedBmp,
                        textEdits = remappedEdits
                    )
                    _pages.value = current
                    val keptPercent = ((cropRect.widthFrac * cropRect.heightFrac) * 100).toInt()
                    _statusMessage.value = "Cropped page #${index + 1} (retaining $keptPercent%)"
                }
                triggerAutoDraft()
            } else if (croppedBmp != null && croppedBmp !== targetItem.bitmap && !croppedBmp.isRecycled) {
                try { croppedBmp.recycle() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PageWeaverViewModel", "Ignored Exception", ignoredEx) }
            }
        }
    }

    fun cropAllPages(cropRect: CropRect) {
        viewModelScope.launch {
            val snapshot = _pages.value
            if (snapshot.isEmpty()) return@launch
            val snapshotRotations = snapshot.associate { it.id to it.rotationDegrees }
            val croppedById: Map<String, Bitmap?> = if (cropRect.isFull) {
                emptyMap()
            } else {
                withContext(Dispatchers.Default) {
                    snapshot.associate { item ->
                        if (item.isBlank) {
                            item.id to null
                        } else {
                            val oriented = if (item.rotationDegrees != 0) {
                                PdfRendererHelper.rotateBitmap(item.bitmap, item.rotationDegrees)
                            } else {
                                item.bitmap
                            }
                            try {
                                item.id to PdfRendererHelper.cropBitmap(oriented, cropRect)
                            } finally {
                                if (oriented !== item.bitmap && !oriented.isRecycled) {
                                    oriented.recycle()
                                }
                            }
                        }
                    }
                }
            }

            val latestPages = _pages.value
            val appliedIds = HashSet<String>()
            recordAction("Crop all pages")
            val updated = latestPages.map { item ->
                if (item.isBlank) item
                else if (cropRect.isFull) {
                    item.copy(
                        cropRect = null,
                        croppedBitmap = null,
                        textEdits = remapTextEditsForCropChange(item.textEdits, item.cropRect, null)
                    )
                } else if (snapshotRotations[item.id] == item.rotationDegrees && croppedById.containsKey(item.id)) {
                    appliedIds.add(item.id)
                    item.copy(
                        cropRect = cropRect,
                        croppedBitmap = croppedById[item.id],
                        textEdits = remapTextEditsForCropChange(item.textEdits, item.cropRect, cropRect)
                    )
                } else {
                    item
                }
            }
            for ((pageId, bmp) in croppedById) {
                if (pageId !in appliedIds && bmp != null && !bmp.isRecycled) {
                    try { bmp.recycle() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PageWeaverViewModel", "Ignored Exception", ignoredEx) }
                }
            }
            _pages.value = updated
            val keptPercent = ((cropRect.widthFrac * cropRect.heightFrac) * 100).toInt()
            _statusMessage.value = if (cropRect.isFull) "Reset crop on all pages" else "Cropped all ${updated.size} pages ($keptPercent% kept)"
        }
    }

    fun resetCrop(pageId: String) {
        cropPage(pageId, CropRect.FULL)
    }

    fun clearAll(context: Context? = null) {
        if (_pages.value.isEmpty()) return
        autoDraftJob?.cancel()
        recordAction("Clear all pages")
        _pages.value = emptyList()
        _selectedPageId.value = null
        _selectedPageIds.value = emptySet()
        _currentDraftId.value = null
        _previewZoom.value = 1.0f
        _statusMessage.value = "Workspace cleared."
    }

    fun setLayoutMode(mode: LayoutMode) {
        val current = _config.value
        recordAction("Set layout to ${mode.label}")
        val newImposition = if (current.impositionOrder == ImpositionOrder.POSTER_TILING ||
            current.impositionOrder == ImpositionOrder.POSTER_TILING_ALL ||
            current.impositionOrder == ImpositionOrder.MINI_ZINE_8) {
            ImpositionOrder.SEQUENTIAL
        } else {
            current.impositionOrder
        }
        _config.value = current.copy(
            layoutMode = mode,
            impositionOrder = newImposition
        )
        _statusMessage.value = "Layout: ${mode.label}"
    }

    fun setImpositionOrder(order: ImpositionOrder) {
        val current = _config.value
        if (current.impositionOrder != order) {
            recordAction("Set imposition to ${order.label}")
            val newLayoutMode = when (order) {
                ImpositionOrder.BOOKLET -> LayoutMode.TWO_IN_ONE
                ImpositionOrder.MINI_ZINE_8 -> LayoutMode.EIGHT_IN_ONE
                ImpositionOrder.POSTER_TILING, ImpositionOrder.POSTER_TILING_ALL -> LayoutMode.ONE_IN_ONE
                else -> current.layoutMode
            }
            val targetPageId = if (order == ImpositionOrder.POSTER_TILING) {
                _selectedPageId.value ?: _pages.value.firstOrNull()?.id
            } else current.posterTargetPageId

            _config.value = current.copy(
                impositionOrder = order,
                layoutMode = newLayoutMode,
                posterTargetPageId = targetPageId
            )
            _statusMessage.value = "Imposition: ${order.label}"
        }
    }

    fun setMargins(marginPt: Float) {
        if (!marginPt.isFinite()) return
        val safeMargin = marginPt.coerceIn(0f, 144f)
        _config.value = _config.value.copy(
            marginPt = safeMargin,
            drawMargins = safeMargin > 0.1f
        )
        triggerAutoDraft()
    }

    fun setGutter(spacingPt: Float) {
        if (!spacingPt.isFinite()) return
        val safeSpacing = spacingPt.coerceIn(0f, 72f)
        _config.value = _config.value.copy(spacingPt = safeSpacing)
        triggerAutoDraft()
    }

    fun setMarginsAndGutter(marginPt: Float, spacingPt: Float) {
        if (!marginPt.isFinite() || !spacingPt.isFinite()) return
        val safeMargin = marginPt.coerceIn(0f, 144f)
        val safeSpacing = spacingPt.coerceIn(0f, 72f)
        recordAction("Adjust spacing (Margin ${safeMargin.toInt()}pt, Gutter ${safeSpacing.toInt()}pt)")
        _config.value = _config.value.copy(
            marginPt = safeMargin,
            spacingPt = safeSpacing,
            drawMargins = safeMargin > 0.1f
        )
        _statusMessage.value = "Margin: ${safeMargin.toInt()}pt • Gutter: ${safeSpacing.toInt()}pt"
    }

    fun setCustomGrid(cols: Int, rows: Int) {
        val safeCols = cols.coerceIn(1, 8)
        val safeRows = rows.coerceIn(1, 8)
        recordAction("Set Custom Grid (${safeCols}×${safeRows})")
        _config.value = _config.value.copy(
            layoutMode = LayoutMode.CUSTOM_GRID,
            customCols = safeCols,
            customRows = safeRows
        )
        _statusMessage.value = "Custom Grid: ${safeCols}×${safeRows} (${safeCols * safeRows}-Up)"
    }

    fun setBookletCreep(creepPt: Float) {
        val safeCreep = creepPt.coerceIn(0f, 20f)
        recordAction("Set Booklet Creep to ${String.format(java.util.Locale.US, "%.1f", safeCreep)}pt")
        _config.value = _config.value.copy(creepPt = safeCreep)
        _statusMessage.value = "Creep Compensation: ${String.format(java.util.Locale.US, "%.1f", safeCreep)}pt (${String.format(java.util.Locale.US, "%.2f", safeCreep / 2.83465f)}mm)"
    }

    fun toggleCmykSimulation() {
        val next = !_config.value.cmykSimulationMode
        recordAction(if (next) "Enable CMYK Proofing" else "Disable CMYK Proofing")
        _config.value = _config.value.copy(cmykSimulationMode = next)
        _statusMessage.value = if (next) "CMYK Proofing Simulation: ON" else "CMYK Proofing Simulation: OFF"
    }

    fun setBatesNumbering(
        enabled: Boolean,
        prefix: String = "DOC-",
        startNumber: Int = 1,
        digits: Int = 5
    ) {
        recordAction(if (enabled) "Enable Bates Stamping" else "Disable Bates Stamping")
        _config.value = _config.value.copy(
            showBatesNumbering = enabled,
            batesPrefix = prefix,
            batesStartNumber = startNumber,
            batesDigits = digits
        )
        _statusMessage.value = if (enabled) "Bates Stamping: ON (${prefix}${startNumber.toString().padStart(digits, '0')})" else "Bates Stamping: OFF"
    }

    fun reverseAllPages() {
        if (_pages.value.size <= 1) return
        recordAction("Reverse Page Order")
        _pages.value = _pages.value.reversed()
        _statusMessage.value = "Reversed page order (${_pages.value.size} pages)"
    }

    fun setExpandOddFinalPage(enabled: Boolean) {
        if (_config.value.expandOddFinalPage != enabled) {
            recordAction(if (enabled) "Enable Smart Odd Page Fit" else "Disable Smart Odd Page Fit")
            _config.value = _config.value.copy(expandOddFinalPage = enabled)
            _statusMessage.value = if (enabled) "Smart Odd Page: ON (Solo pages fill full sheet)" else "Smart Odd Page: OFF (Normal grid cell)"
        }
    }

    fun toggleExpandOddFinalPage() {
        setExpandOddFinalPage(!_config.value.expandOddFinalPage)
    }

    fun setRotateExpandedOddPage(enabled: Boolean) {
        if (_config.value.rotateExpandedOddPage != enabled) {
            _config.value = _config.value.copy(rotateExpandedOddPage = enabled)
            _statusMessage.value = if (enabled) "Auto-rotate odd page: ON" else "Auto-rotate odd page: OFF"
        }
    }

    fun updateConfig(newConfig: SheetConfig) {
        recordAction("Update sheet settings")
        _config.value = newConfig
        _statusMessage.value = "Updated sheet configuration"
    }

    fun updatePdfMetadata(
        title: String,
        author: String,
        keywords: String,
        subject: String,
        sanitizeMetadata: Boolean,
        saveAsDefaults: Boolean
    ) {
        val cleanTitle = title.trim()
        val cleanAuthor = author.trim()
        val cleanKeywords = keywords.trim()
        val cleanSubject = subject.trim()

        if (_pages.value.isNotEmpty()) {
            recordAction("Update PDF metadata")
            _config.value = _config.value.copy(
                documentTitle = cleanTitle.ifBlank { _documentName.value },
                pdfAuthor = cleanAuthor,
                pdfKeywords = cleanKeywords,
                pdfSubject = cleanSubject,
                sanitizeMetadata = sanitizeMetadata
            )
            if (cleanTitle.isNotBlank() && cleanTitle != _documentName.value) {
                _documentName.value = cleanTitle
            }
            triggerAutoDraft()
        }

        if (saveAsDefaults) {
            val currentPrefs = userPreferencesManager.getPreferences()
            userPreferencesManager.savePreferences(
                currentPrefs.copy(
                    defaultPdfAuthor = cleanAuthor,
                    defaultPdfKeywords = cleanKeywords,
                    defaultPdfSubject = cleanSubject,
                    defaultSanitizeMetadata = sanitizeMetadata
                )
            )
        }
        _statusMessage.value = if (saveAsDefaults) {
            "PDF metadata updated & saved as defaults"
        } else {
            "PDF metadata updated for document"
        }
    }

    fun toggleSheetOrientation(sheetIndex: Int) {
        val current = _config.value
        val (defW, defH) = current.getEffectiveDimensions()
        val defaultOrient = if (defW > defH) SheetOrientation.LANDSCAPE else SheetOrientation.PORTRAIT
        val currentOrient = current.perSheetOrientation[sheetIndex] ?: defaultOrient
        val newOrient = if (currentOrient == SheetOrientation.LANDSCAPE) SheetOrientation.PORTRAIT else SheetOrientation.LANDSCAPE

        val updatedMap = current.perSheetOrientation.toMutableMap()
        updatedMap[sheetIndex] = newOrient
        recordAction("Set Sheet #${sheetIndex + 1} to ${newOrient.label}")
        _config.value = current.copy(perSheetOrientation = updatedMap)
        _statusMessage.value = "Sheet #${sheetIndex + 1} orientation: ${newOrient.label}"
    }

    fun setSheetOrientation(sheetIndex: Int, orientation: SheetOrientation) {
        val current = _config.value
        val updatedMap = current.perSheetOrientation.toMutableMap()
        updatedMap[sheetIndex] = orientation
        recordAction("Set Sheet #${sheetIndex + 1} to ${orientation.label}")
        _config.value = current.copy(perSheetOrientation = updatedMap)
        _statusMessage.value = "Sheet #${sheetIndex + 1} orientation: ${orientation.label}"
    }

    fun resetAllSheetOrientations() {
        if (_config.value.perSheetOrientation.isNotEmpty()) {
            recordAction("Reset all sheet orientations")
            _config.value = _config.value.copy(perSheetOrientation = emptyMap())
            _statusMessage.value = "Reset all sheet orientations to document default"
        }
    }

    fun zoomIn() {
        _previewZoom.value = (_previewZoom.value + 0.15f).coerceAtMost(2.5f)
    }

    fun zoomOut() {
        _previewZoom.value = (_previewZoom.value - 0.15f).coerceAtLeast(0.6f)
    }

    fun resetZoom() {
        _previewZoom.value = 1.0f
    }

    fun getSuggestedExportFileName(format: ExportFormat = ExportFormat.PDF): String {
        val base = PrepressRenderCommons.sanitizeFileName(
            ExportFormat.stripKnownExtension(_documentName.value.ifBlank { "Document" }),
            fallback = "Document"
        )
        val methodTag = getDivisionMethodLabel()
        return "$base - $methodTag.${format.extension}"
    }

    fun getDivisionMethodLabel(): String {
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
    private suspend fun buildFreshExportSnapshot(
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
    private suspend fun recordExportedRecent(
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

    private fun deleteStagedTempIfDistinct(stagedFile: File?, persistedFile: File?) {
        if (stagedFile == null) return
        val stagedPath = runCatching { stagedFile.canonicalPath }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }.getOrDefault(stagedFile.absolutePath)
        val persistedPath = persistedFile?.let { runCatching { it.canonicalPath }.onFailure { com.example.util.AppLogger.d("PageWeaverViewModel", "Operation failed", it) }.getOrDefault(it.absolutePath) }
        if (stagedPath != persistedPath) {
            try { stagedFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PageWeaverViewModel", "Ignored Exception", ignoredEx) }
        }
    }

    fun exportToUri(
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
                val (sheets, pagesSnapshot) = buildFreshExportSnapshot(effectiveConfig)
                val targetSheets = MultiFormatExporter.resolveTargetSheets(sheets, filter, options)
                if (targetSheets.isEmpty()) {
                    _statusMessage.value = "No pages available to export."
                    return@launch
                }

                val baseName = fileName?.takeIf { it.isNotBlank() } ?: getSuggestedExportFileName(options.format)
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
                        persistedRecentFile = recordExportedRecent(
                            context = context,
                            fileName = resolvedName,
                            sourceFile = staged,
                            divisionMethod = "${getDivisionMethodLabel()} • $formatLabel",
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
                deleteStagedTempIfDistinct(stagedFile, persistedRecentFile)
                _isLoading.value = false
                onResult(success)
            }
        }
    }

    /**
     * Zero-permission 1-tap Quick Save via scoped MediaStore (Downloads/PageWeaver or Pictures/PageWeaver).
     */
    fun quickSaveToDevice(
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
                val (sheets, pagesSnapshot) = buildFreshExportSnapshot(effectiveConfig)
                val targetSheets = MultiFormatExporter.resolveTargetSheets(sheets, filter, options)
                if (targetSheets.isEmpty()) {
                    result = MultiFormatExporter.QuickSaveResult(success = false, errorMessage = "No pages available to export.")
                    _statusMessage.value = result.errorMessage
                    return@launch
                }

                val baseName = fileName?.takeIf { it.isNotBlank() } ?: getSuggestedExportFileName(options.format)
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
                        persistedRecentFile = recordExportedRecent(
                            context = context,
                            fileName = resolvedName,
                            sourceFile = stagedFile,
                            divisionMethod = "${getDivisionMethodLabel()} • $formatLabel",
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
                deleteStagedTempIfDistinct(stagedFile, persistedRecentFile)
                _isLoading.value = false
                onResult(result)
            }
        }
    }

    fun shareExportedPdf(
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
                val (sheets, pagesSnapshot) = buildFreshExportSnapshot(effectiveConfig)
                val targetSheets = MultiFormatExporter.resolveTargetSheets(sheets, filter, options)
                if (targetSheets.isNotEmpty()) {
                    val baseName = fileName?.takeIf { it.isNotBlank() } ?: getSuggestedExportFileName(options.format)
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
                        readyFile = recordExportedRecent(
                            context = context,
                            fileName = resolvedName,
                            sourceFile = file,
                            divisionMethod = "${getDivisionMethodLabel()} • $formatLabel",
                            sheetCount = targetSheets.size
                        )
                    }
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                com.example.util.AppLogger.w("PageWeaverViewModel", "File preparation failed", t)
                readyFile = null
            } finally {
                deleteStagedTempIfDistinct(tempExportFile, readyFile)
                _isLoading.value = false
                onFileReady(readyFile)
            }
        }
    }

    /**
     * Unified PDF render + Recents recording + dispatch helper for both Android PrintManager
     * and third-party printer app share flows.
     */
    private suspend fun dispatchPdfPrintOrShare(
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
                val fileToUse = recordExportedRecent(
                    context = context,
                    fileName = suggestedName,
                    sourceFile = file,
                    divisionMethod = getDivisionMethodLabel(),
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
            deleteStagedTempIfDistinct(tempExportFile, persistedFile)
            _isLoading.value = false
            onComplete?.invoke(dispatched)
        }
    }

    fun printExportedPdf(
        context: Context,
        filter: SheetExportFilter = SheetExportFilter.ALL,
        overrideConfig: SheetConfig? = null,
        fileName: String? = null,
        options: ExportOptions? = null,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val effectiveConfig = overrideConfig ?: _config.value
            val (freshSheets, pagesSnapshot) = buildFreshExportSnapshot(effectiveConfig)
            dispatchPdfPrintOrShare(
                context = context,
                sheets = freshSheets,
                config = effectiveConfig,
                docTitle = fileName?.takeIf { it.isNotBlank() } ?: getSuggestedExportFileName(),
                filter = filter,
                shareToPrinterApp = false,
                workspacePages = pagesSnapshot,
                options = options,
                onComplete = onComplete
            )
        }
    }

    fun shareExportedPdfForPrinting(
        context: Context,
        filter: SheetExportFilter = SheetExportFilter.ALL,
        overrideConfig: SheetConfig? = null,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val effectiveConfig = overrideConfig ?: _config.value
            val (freshSheets, pagesSnapshot) = buildFreshExportSnapshot(effectiveConfig)
            dispatchPdfPrintOrShare(
                context = context,
                sheets = freshSheets,
                config = effectiveConfig,
                docTitle = getSuggestedExportFileName(),
                filter = filter,
                shareToPrinterApp = true,
                workspacePages = pagesSnapshot,
                onComplete = onComplete
            )
        }
    }

    fun printOddSheets(context: Context, onComplete: ((Boolean) -> Unit)? = null) =
        printExportedPdf(context, SheetExportFilter.FRONT_ONLY, onComplete = onComplete)

    fun printEvenSheets(context: Context, onComplete: ((Boolean) -> Unit)? = null) =
        printExportedPdf(context, SheetExportFilter.BACK_ONLY, onComplete = onComplete)

    fun printAlternateSheets(context: Context, onComplete: ((Boolean) -> Unit)? = null) =
        printExportedPdf(context, SheetExportFilter.REVERSE_BACK_ONLY, onComplete = onComplete)

    /**
     * Prints a custom 1-based sheet sequence (e.g., 1, 2, 5, 7, 10) in exact user-specified order.
     */
    fun printCustomSheetSequence(
        context: Context,
        oneBasedSequence: List<Int>,
        sequenceLabel: String = "",
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val config = _config.value
            val (allSheets, pagesSnapshot) = buildFreshExportSnapshot(config)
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
            val docTitle = getSuggestedExportFileName()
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
                    val fileToPrint = recordExportedRecent(
                        context = context,
                        fileName = suggestedName,
                        sourceFile = file,
                        divisionMethod = getDivisionMethodLabel(),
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
                deleteStagedTempIfDistinct(tempExportFile, persistedFile)
                _isLoading.value = false
                onComplete?.invoke(dispatched)
            }
        }
    }

    fun directSharePdf(context: Context, filter: SheetExportFilter = SheetExportFilter.ALL) {
        viewModelScope.launch {
            val effectiveConfig = _config.value
            val (sheets, pagesSnapshot) = buildFreshExportSnapshot(effectiveConfig)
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
                val suggestedName = getSuggestedExportFileName()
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
                    val fileToShare = recordExportedRecent(
                        context = context,
                        fileName = suggestedName,
                        sourceFile = file,
                        divisionMethod = getDivisionMethodLabel(),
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
                deleteStagedTempIfDistinct(tempExportFile, persistedFile)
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
    fun saveUserPreferences(
        newPreferences: UserPreferences,
        applyToCurrent: Boolean = false,
        applyToAllDrafts: Boolean = false
    ) {
        userPreferencesManager.savePreferences(newPreferences)
        
        if (applyToCurrent && _pages.value.isNotEmpty()) {
            recordAction("Apply updated preferences to workspace")
            val updatedConfig = newPreferences.applyToSheetConfig(_config.value)
            _config.value = updatedConfig
            triggerAutoDraft()
        }

        if (applyToAllDrafts) {
            recentsDraftsManager.applyUserPreferencesToAllDrafts(newPreferences)
            _statusMessage.value = "Saved preferences & updated all existing projects."
        } else if (applyToCurrent) {
            _statusMessage.value = "Preferences saved & applied to current workspace."
        } else {
            _statusMessage.value = "Default project preferences saved."
        }
    }

    /**
     * Applies the saved user preferences across all old/existing drafts.
     */
    fun applyPreferencesToAllDrafts() {
        val currentPrefs = userPreferencesManager.getPreferences()
        recentsDraftsManager.applyUserPreferencesToAllDrafts(currentPrefs)
        if (_pages.value.isNotEmpty()) {
            recordAction("Apply default preferences")
            _config.value = currentPrefs.applyToSheetConfig(_config.value)
            triggerAutoDraft()
        }
        _statusMessage.value = "Applied default preferences to all projects & drafts."
    }

    /**
     * Applies default user preferences to the current workspace project.
     */
    fun applyPreferencesToCurrentProject() {
        val currentPrefs = userPreferencesManager.getPreferences()
        val updatedConfig = currentPrefs.applyToSheetConfig(_config.value)
        recordAction("Apply default preferences")
        _config.value = updatedConfig
        _statusMessage.value = "Applied user preferences to current project"
        triggerAutoDraft()
    }

    /**
     * Updates an existing old project/draft's configuration directly.
     */
    fun updateDraftConfig(draftId: String, newConfig: SheetConfig) {
        recentsDraftsManager.updateDraftConfig(draftId, newConfig)
        if (_currentDraftId.value == draftId) {
            _config.value = newConfig.copy(documentTitle = _documentName.value)
        }
        _statusMessage.value = "Project specifications updated."
    }

    /**
     * Resets user preferences back to factory defaults.
     */
    fun resetUserPreferencesToDefaults() {
        val defaults = userPreferencesManager.resetToDefaults()
        _statusMessage.value = "Reset preferences to factory defaults."
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    // ==========================================
    // INTERACTIVE CELL TRANSFORMS & SWAPPING
    // ==========================================

    /**
     * Updates pinch-to-scale and drag-to-pan transforms for a specific page placed in a sheet cell.
     */
    fun updateCellTransform(pageId: String, scaleDelta: Float, panXDelta: Float, panYDelta: Float) {
        if (!scaleDelta.isFinite() || !panXDelta.isFinite() || !panYDelta.isFinite()) return
        val currentMap = _config.value.cellTransforms.toMutableMap()
        val existing = currentMap[pageId] ?: CellTransform()
        val newScale = (existing.scale * scaleDelta).coerceIn(0.25f, 4.0f)
        val newOffsetX = (existing.offsetXPt + panXDelta).coerceIn(-400f, 400f)
        val newOffsetY = (existing.offsetYPt + panYDelta).coerceIn(-400f, 400f)
        currentMap[pageId] = CellTransform(scale = newScale, offsetXPt = newOffsetX, offsetYPt = newOffsetY)
        _config.value = _config.value.copy(cellTransforms = currentMap)
        triggerAutoDraft()
    }

    /**
     * Resets any cell zoom and pan adjustments for a page.
     */
    fun resetCellTransform(pageId: String) {
        if (!_config.value.cellTransforms.containsKey(pageId)) return
        recordAction("Reset page cell fit")
        val currentMap = _config.value.cellTransforms.toMutableMap()
        currentMap.remove(pageId)
        _config.value = _config.value.copy(cellTransforms = currentMap)
        triggerAutoDraft()
    }

    /**
     * Swaps two pages' sequence positions across the document imposition.
     */
    fun swapPages(sourcePageId: String, targetPageId: String) {
        if (sourcePageId == targetPageId) return
        val current = _pages.value.toMutableList()
        val sourceIndex = current.indexOfFirst { it.id == sourcePageId }
        val targetIndex = current.indexOfFirst { it.id == targetPageId }
        if (sourceIndex != -1 && targetIndex != -1) {
            recordAction("Swap page positions")
            val temp = current[sourceIndex]
            current[sourceIndex] = current[targetIndex]
            current[targetIndex] = temp
            _pages.value = current
            triggerAutoDraft()
            _statusMessage.value = "Swapped page positions"
        }
    }



    // ==========================================
    // OCR & INLINE TEXT EDITING
    // ==========================================

    fun addOrUpdateTextEdit(pageId: String, block: PdfEditableTextBlock) {
        if (_pages.value.none { it.id == pageId }) return
        recordAction("Edit page text")
        val current = _pages.value.map { page ->
            if (page.id == pageId) {
                val updatedEdits = page.textEdits.filter { it.id != block.id } + block
                page.copy(textEdits = updatedEdits)
            } else page
        }
        _pages.value = current
        triggerAutoDraft()
        _statusMessage.value = "Text edited on page"
    }

    fun removeTextEdit(pageId: String, blockId: String) {
        val targetPage = _pages.value.firstOrNull { it.id == pageId } ?: return
        if (targetPage.textEdits.none { it.id == blockId }) return
        recordAction("Delete text edit")
        val current = _pages.value.map { page ->
            if (page.id == pageId) {
                page.copy(textEdits = page.textEdits.filter { it.id != blockId })
            } else page
        }
        _pages.value = current
        triggerAutoDraft()
        _statusMessage.value = "Restored original text"
    }

    // ==========================================
    // SPEAKER NOTES & GOOGLE DOCS COMMENTS
    // ==========================================

    fun updatePageSpeakerNotes(pageId: String, notes: String) {
        val targetPage = _pages.value.firstOrNull { it.id == pageId } ?: return
        val normalized = notes.trim()
        if (targetPage.speakerNotes == normalized) return
        recordAction("Update speaker notes")
        _pages.value = _pages.value.map { page ->
            if (page.id == pageId) page.copy(speakerNotes = normalized) else page
        }
        triggerAutoDraft()
        _statusMessage.value = if (normalized.isNotEmpty()) "Speaker notes saved" else "Speaker notes cleared"
    }

    fun addPageComment(pageId: String, text: String, author: String = "You") {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _pages.value.none { it.id == pageId }) return
        recordAction("Add comment")
        val comment = com.example.model.PageComment(
            author = author.ifBlank { "You" },
            text = trimmed
        )
        _pages.value = _pages.value.map { page ->
            if (page.id == pageId) page.copy(comments = listOf(comment) + page.comments) else page
        }
        triggerAutoDraft()
        _statusMessage.value = "Comment added"
    }

    fun toggleResolvePageComment(pageId: String, commentId: String) {
        val targetPage = _pages.value.firstOrNull { it.id == pageId } ?: return
        if (targetPage.comments.none { it.id == commentId }) return
        recordAction("Toggle comment status")
        _pages.value = _pages.value.map { page ->
            if (page.id == pageId) {
                page.copy(
                    comments = page.comments.map { c ->
                        if (c.id == commentId) c.copy(isResolved = !c.isResolved) else c
                    }
                )
            } else page
        }
        triggerAutoDraft()
    }

    fun deletePageComment(pageId: String, commentId: String) {
        val targetPage = _pages.value.firstOrNull { it.id == pageId } ?: return
        if (targetPage.comments.none { it.id == commentId }) return
        recordAction("Delete comment")
        _pages.value = _pages.value.map { page ->
            if (page.id == pageId) {
                page.copy(comments = page.comments.filter { it.id != commentId })
            } else page
        }
        triggerAutoDraft()
        _statusMessage.value = "Comment deleted"
    }

    companion object {
        private const val KEY_SCREEN = "saved_app_screen"
        private const val KEY_DRAFT_ID = "saved_draft_id"
        private const val KEY_DOC_NAME = "saved_doc_name"
        private const val KEY_PREVIEW_ZOOM = "saved_preview_zoom"
        private const val KEY_SELECTED_PAGE_ID = "saved_selected_page_id"

        /**
         * Projects normalized page text edits when a page's crop changes from [oldCrop] to [newCrop],
         * preserving original IDs and rotation so edits stay anchored to exact page pixels across
         * repeated crops and crop resets.
         */
        internal fun remapTextEditsForCropChange(
            edits: List<PdfEditableTextBlock>,
            oldCrop: CropRect?,
            newCrop: CropRect?
        ): List<PdfEditableTextBlock> {
            if (edits.isEmpty()) return edits
            val oldIsFull = oldCrop == null || oldCrop.isFull
            val newIsFull = newCrop == null || newCrop.isFull
            if (oldIsFull && newIsFull) return edits
            if (oldCrop == newCrop) return edits
            return edits.mapNotNull { it.remappedForCropChange(oldCrop, newCrop) }
        }

        /**
         * Projects normalized page text edits through a sub-crop rectangle (such as a split-spread
         * left or right half), dropping edits that fall completely outside the cropped region.
         */
        internal fun remapTextEditsForCrop(
            edits: List<PdfEditableTextBlock>,
            cropRect: CropRect
        ): List<PdfEditableTextBlock> {
            if (edits.isEmpty() || cropRect.isFull) return edits
            return edits.mapNotNull { edit ->
                edit.remappedForCropChange(oldCrop = null, newCrop = cropRect)
                    ?.copy(id = UUID.randomUUID().toString())
            }
        }
    }
}
