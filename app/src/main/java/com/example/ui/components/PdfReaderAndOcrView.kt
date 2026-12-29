package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.example.ui.theme.ExpressiveMotion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.zIndex
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.liquidMagneticMotion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.PageItem
import com.example.model.PdfEditableTextBlock
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.expressiveDialogMotion
import androidx.compose.ui.draw.drawBehind
import com.example.ui.theme.predictiveBackTransform
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.OcrImageEnhancer
import com.example.util.OcrRecognitionReport
import com.example.util.OcrScanMode
import com.example.util.PdfOcrAndEditHelper
import com.example.util.tr
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Dedicated PDF Reader & OCR Font-Matched Text Editor.
 * Displays documents cleanly without covering untouched text, allows OCR detection,
 * and blends edited text seamlessly into the local paper background.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfReaderAndOcrView(
    pages: List<PageItem>,
    onSaveTextEdit: (pageId: String, block: PdfEditableTextBlock) -> Unit,
    onRemoveTextEdit: (pageId: String, blockId: String) -> Unit,
    onBackToImpose: () -> Unit,
    modifier: Modifier = Modifier,
    documentName: String = "",
    onOpenSettings: (() -> Unit)? = null,
    onToggleFocusMode: (() -> Unit)? = null,
    isFocusMode: Boolean = false,
    onDirectPrint: (() -> Unit)? = null,
    onDirectPrintDoublePress: (() -> Unit)? = null,
    onDirectPrintLongPress: (() -> Unit)? = null,
    onExportClick: (() -> Unit)? = null,
    onUpdateSpeakerNotes: (pageId: String, notes: String) -> Unit = { _, _ -> },
    onAddPageComment: (pageId: String, text: String, author: String) -> Unit = { _, _, _ -> },
    onToggleResolveComment: (pageId: String, commentId: String) -> Unit = { _, _ -> },
    onDeletePageComment: (pageId: String, commentId: String) -> Unit = { _, _ -> }
) {
    if (pages.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = tr("No document loaded for reading and OCR."),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val isLargeText = LocalDensity.current.fontScale >= 1.25f

    var selectedPageIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(pages.size) {
        if (selectedPageIndex > pages.lastIndex) {
            selectedPageIndex = pages.lastIndex.coerceAtLeast(0)
        }
    }
    val safePageIndex = selectedPageIndex.coerceIn(0, pages.lastIndex)
    val currentPage = pages[safePageIndex]

    var isOcrScanning by remember { mutableStateOf(false) }
    var scanMode by remember { mutableStateOf(OcrScanMode.AUTO_HYBRID) }
    var enableDeskew by remember { mutableStateOf(true) }
    var enableBinarize by remember { mutableStateOf(true) }
    val pageGeomKey = Triple(currentPage.id, currentPage.rotationDegrees, currentPage.cropRect)
    val ocrReportCache = remember { mutableStateMapOf<Triple<String, Int, com.example.model.CropRect?>, OcrRecognitionReport>() }
    var detectedBlocks by remember(pageGeomKey) {
        mutableStateOf(ocrReportCache[pageGeomKey]?.blocks ?: emptyList())
    }
    var lastOcrReport by remember(pageGeomKey) {
        mutableStateOf(ocrReportCache[pageGeomKey])
    }
    var activeEditingBlock by remember(pageGeomKey) { mutableStateOf<PdfEditableTextBlock?>(null) }
    var showEditSheet by remember(pageGeomKey) { mutableStateOf(false) }
    var showRegionGuides by remember { mutableStateOf(true) }
    var showFullscreenPage by remember { mutableStateOf(false) }

    // Auto-extract editable text regions immediately when opening any page in Read & Edit mode
    LaunchedEffect(pageGeomKey) {
        val cached = ocrReportCache[pageGeomKey]
        if (cached != null) {
            lastOcrReport = cached
            detectedBlocks = cached.blocks
        } else if (!currentPage.isBlank) {
            // Brief debounce so fast page-flipping skips redundant OCR passes on intermediate pages
            kotlinx.coroutines.delay(120L)
            isOcrScanning = true
            try {
                val report = PdfOcrAndEditHelper.recognizePageDetailed(
                    context = context,
                    page = currentPage,
                    scanMode = scanMode,
                    enableDeskew = enableDeskew,
                    enableBinarize = enableBinarize
                )
                ocrReportCache[pageGeomKey] = report
                lastOcrReport = report
                detectedBlocks = report.blocks
                if (report.blocks.isNotEmpty()) {
                    showRegionGuides = true
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep manual scan & tap-anywhere editing available even if auto-scan fails
            } finally {
                isOcrScanning = false
            }
        }
    }

    // --- Microsoft Word & Adobe PDF Reader Intelligence State ---
    var readerViewMode by remember { mutableStateOf(com.example.util.ReaderViewMode.SINGLE_PAGE) }
    var readerColorTheme by remember { mutableStateOf(com.example.util.ReaderColorTheme.ORIGINAL) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchMatches by remember { mutableStateOf<List<com.example.util.PdfSearchMatch>>(emptyList()) }
    var activeMatchIndex by remember { mutableIntStateOf(0) }
    val pageIdsSignature = remember(pages) { pages.map { it.id to it.textEdits.hashCode() } }
    var cachedPageTexts by remember(pageIdsSignature) { mutableStateOf<List<String>?>(null) }
    var isLoadingPageTexts by remember { mutableStateOf(false) }
    var isReadAloudOpen by remember { mutableStateOf(false) }
    var bookmarkedPages by remember(pages.firstOrNull()?.id) { mutableStateOf<Set<Int>>(emptySet()) }
    val primaryPdfPath = pages.firstOrNull { !it.pdfFilePath.isNullOrBlank() }?.pdfFilePath
    var documentOutline by remember(primaryPdfPath) {
        mutableStateOf<List<com.example.util.DocumentOutlineEntry>>(emptyList())
    }
    var showOutlineSheet by remember { mutableStateOf(false) }
    var showPresentationMode by remember { mutableStateOf(false) }
    var showNotesCommentsSheet by remember { mutableStateOf(false) }

    // Close active Reader overlay bars (Search / Read Aloud) on back swipe before leaving Reader mode
    com.example.ui.theme.SafePredictiveBackHandler(
        enabled = (isSearchOpen || isReadAloudOpen) &&
            !showFullscreenPage &&
            !showEditSheet &&
            !showOutlineSheet &&
            !showPresentationMode &&
            !showNotesCommentsSheet
    ) {
        if (isSearchOpen) {
            isSearchOpen = false
            searchQuery = ""
        } else if (isReadAloudOpen) {
            isReadAloudOpen = false
        }
    }

    LaunchedEffect(primaryPdfPath) {
        documentOutline = com.example.util.PdfReaderIntelligence.extractOutline(context, primaryPdfPath)
    }

    LaunchedEffect(readerViewMode, isReadAloudOpen, showOutlineSheet, pageIdsSignature) {
        val needsText = readerViewMode == com.example.util.ReaderViewMode.LIQUID_REFLOW ||
            isReadAloudOpen ||
            showOutlineSheet
        if (needsText && cachedPageTexts == null && !isLoadingPageTexts) {
            isLoadingPageTexts = true
            try {
                cachedPageTexts = com.example.util.PdfReaderIntelligence.extractAllPageTextsParallel(context, pages)
            } finally {
                isLoadingPageTexts = false
            }
        }
    }

    LaunchedEffect(isSearchOpen, searchQuery, pageIdsSignature) {
        if (!isSearchOpen || searchQuery.isBlank()) {
            searchMatches = emptyList()
            activeMatchIndex = 0
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        kotlinx.coroutines.delay(160L)
        try {
            val (texts, found) = com.example.util.PdfReaderIntelligence.searchDocumentParallel(
                context = context,
                pages = pages,
                query = searchQuery,
                cachedPageTexts = cachedPageTexts
            )
            cachedPageTexts = texts
            searchMatches = found
            activeMatchIndex = 0
            found.firstOrNull()?.let { firstMatch ->
                if (firstMatch.pageIndex in pages.indices) {
                    selectedPageIndex = firstMatch.pageIndex
                }
            }
        } finally {
            isSearching = false
        }
    }

    val currentPageEffectiveText = remember(cachedPageTexts, safePageIndex, lastOcrReport, currentPage.textEdits) {
        val extracted = cachedPageTexts?.getOrNull(safePageIndex).orEmpty()
        val ocrText = lastOcrReport?.fullText.orEmpty()
        val editsText = currentPage.textEdits.joinToString("\n") { it.text.trim() }
        when {
            extracted.isNotBlank() -> extracted
            ocrText.isNotBlank() -> ocrText
            else -> editsText
        }
    }
    val currentPageReflowParagraphs = remember(currentPageEffectiveText, safePageIndex) {
        com.example.util.PdfReaderIntelligence.buildReflowParagraphs(currentPageEffectiveText, safePageIndex)
    }
    val readAloudParagraphs = remember(cachedPageTexts, safePageIndex, currentPageReflowParagraphs) {
        val allTexts = cachedPageTexts
        if (allTexts.isNullOrEmpty()) {
            currentPageReflowParagraphs
        } else {
            buildList {
                for (idx in safePageIndex until allTexts.size) {
                    val pageText = if (idx == safePageIndex && allTexts[idx].isBlank()) {
                        currentPageEffectiveText
                    } else {
                        allTexts[idx]
                    }
                    addAll(com.example.util.PdfReaderIntelligence.buildReflowParagraphs(pageText, idx))
                }
            }
        }
    }
    val documentStats = remember(pages, cachedPageTexts) {
        val vectorCount = pages.count { !it.isBlank && !it.pdfFilePath.isNullOrBlank() }
        com.example.util.PdfReaderIntelligence.computeDocumentStats(
            pageCount = pages.size,
            vectorPageCount = vectorCount,
            pageTexts = cachedPageTexts.orEmpty()
        )
    }

    val applyBlockEdit: (PdfEditableTextBlock) -> Unit = { updated ->
        onSaveTextEdit(currentPage.id, updated)
        val mergedBlocks = if (detectedBlocks.any { it.id == updated.id }) {
            detectedBlocks.map { if (it.id == updated.id) updated else it }
        } else {
            detectedBlocks + updated
        }
        detectedBlocks = mergedBlocks
        val updatedReport = lastOcrReport?.copy(
            blocks = mergedBlocks,
            fullText = OcrImageEnhancer.formatRecognizedTextParagraphs(mergedBlocks)
        )
        lastOcrReport = updatedReport
        if (updatedReport != null) {
            ocrReportCache[pageGeomKey] = updatedReport
        }
        // Keep Liquid Reflow / Search text in sync with live edits
        cachedPageTexts = cachedPageTexts?.toMutableList()?.also { list ->
            if (safePageIndex in list.indices) {
                list[safePageIndex] = OcrImageEnhancer.formatRecognizedTextParagraphs(mergedBlocks)
            }
        }
    }

    val addCustomTextBlock: () -> Unit = {
        val existingCount = currentPage.textEdits.size + detectedBlocks.size
        val topOffset = (0.12f + (existingCount % 8) * 0.08f).coerceIn(0.08f, 0.82f)
        val newBlock = PdfEditableTextBlock(
            id = java.util.UUID.randomUUID().toString(),
            text = "New Text",
            normalizedLeft = 0.12f,
            normalizedTop = topOffset,
            normalizedRight = 0.88f,
            normalizedBottom = (topOffset + 0.06f).coerceAtMost(0.94f),
            fontSizePt = 14f,
            isBold = false,
            textColorHex = "#111827",
            backgroundColorHex = "#FFFFFF",
            isSerif = false
        )
        activeEditingBlock = newBlock
        showEditSheet = true
    }

    val copiedToastText = tr("Copied recognised text to clipboard")
    val copyAllRecognisedText: () -> Unit = {
        val editsById = currentPage.textEdits.associateBy { it.id }
        val mergedBlocks = buildList {
            detectedBlocks.forEach { block -> add(editsById[block.id] ?: block) }
            val existingIds = detectedBlocks.mapTo(HashSet()) { it.id }
            currentPage.textEdits.forEach { edit ->
                if (edit.id !in existingIds) add(edit)
            }
        }
        val textToCopy = if (currentPage.textEdits.isNotEmpty() && mergedBlocks.isNotEmpty()) {
            OcrImageEnhancer.formatRecognizedTextParagraphs(mergedBlocks)
        } else {
            lastOcrReport?.fullText?.takeIf { it.isNotBlank() }
                ?: OcrImageEnhancer.formatRecognizedTextParagraphs(mergedBlocks)
        }
        if (textToCopy.isNotBlank()) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("ImposePrint OCR Text", textToCopy))
            Toast.makeText(context, copiedToastText, Toast.LENGTH_SHORT).show()
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val availableWidth = maxWidth
        val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
        val recognisedToastSuffix = tr("text lines recognised — tap any line to edit")
        val noTextFoundToast = tr("No printed text found on this page — opening manual text box")
        val currentPageGeomState = androidx.compose.runtime.rememberUpdatedState(pageGeomKey)
        val triggerOcrScan: () -> Unit = {
            if (!isOcrScanning) {
                val targetPage = currentPage
                val scannedGeomKey = Triple(targetPage.id, targetPage.rotationDegrees, targetPage.cropRect)
                coroutineScope.launch {
                    isOcrScanning = true
                    try {
                        val report = PdfOcrAndEditHelper.recognizePageDetailed(
                            context = context,
                            page = targetPage,
                            scanMode = scanMode,
                            enableDeskew = enableDeskew,
                            enableBinarize = enableBinarize
                        )
                        if (currentPageGeomState.value == scannedGeomKey) {
                            ocrReportCache[scannedGeomKey] = report
                            lastOcrReport = report
                            detectedBlocks = report.blocks
                            if (report.blocks.isNotEmpty()) {
                                showRegionGuides = true
                                val confPct = (report.avgConfidence * 100f).roundToInt()
                                Toast.makeText(
                                    context,
                                    "${report.blocks.size} $recognisedToastSuffix (${report.engineUsed.label} • $confPct%)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    noTextFoundToast,
                                    Toast.LENGTH_SHORT
                                ).show()
                                addCustomTextBlock()
                            }
                        }
                    } catch (ce: kotlinx.coroutines.CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        if (currentPageGeomState.value == scannedGeomKey) {
                            Toast.makeText(
                                context,
                                noTextFoundToast,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } finally {
                        isOcrScanning = false
                    }
                }
            }
        }

        OcrExpressiveWorkspace(
                pages = pages,
                selectedPageIndex = safePageIndex,
                currentPage = currentPage,
                documentName = documentName,
                isLandscape = isLandscape,
                isOcrScanning = isOcrScanning,
                scanMode = scanMode,
                enableDeskew = enableDeskew,
                enableBinarize = enableBinarize,
                showRegionGuides = showRegionGuides,
                detectedBlocks = detectedBlocks,
                ocrReport = lastOcrReport,
                isFocusMode = isFocusMode,
                onBackToImpose = onBackToImpose,
                onTriggerOcrScan = triggerOcrScan,
                onCycleScanMode = {
                    scanMode = when (scanMode) {
                        OcrScanMode.AUTO_HYBRID -> OcrScanMode.DEEP_HD
                        OcrScanMode.DEEP_HD -> if (currentPage.pdfFilePath != null) OcrScanMode.PDF_VECTOR_ONLY else OcrScanMode.AUTO_HYBRID
                        OcrScanMode.PDF_VECTOR_ONLY -> OcrScanMode.AUTO_HYBRID
                    }
                },
                onToggleDeskewBinarize = {
                    val bothOn = enableDeskew && enableBinarize
                    enableDeskew = !bothOn
                    enableBinarize = !bothOn
                },
                onToggleGuides = { showRegionGuides = !showRegionGuides },
                onAddCustomTextBlock = addCustomTextBlock,
                onSelectBlock = { block ->
                    activeEditingBlock = block
                    showEditSheet = true
                },
                onCopyAll = copyAllRecognisedText,
                onPreviousPage = { if (safePageIndex > 0) selectedPageIndex = safePageIndex - 1 },
                onNextPage = { if (safePageIndex < pages.lastIndex) selectedPageIndex = safePageIndex + 1 },
                onExpandPage = { showFullscreenPage = true },
                onOpenSettings = onOpenSettings,
                onToggleFocusMode = onToggleFocusMode,
                onDirectPrint = onDirectPrint,
                onDirectPrintDoublePress = onDirectPrintDoublePress,
                onDirectPrintLongPress = onDirectPrintLongPress,
                onExportClick = onExportClick,
                pageCanvasContent = { pageForCanvas, blocksForCanvas ->
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(if (isLandscape) 2.dp else 6.dp)
                    ) {
                        ReaderWordAdobeToolbarStrip(
                            viewMode = readerViewMode,
                            colorTheme = readerColorTheme,
                            isSearchOpen = isSearchOpen,
                            isReadAloudOpen = isReadAloudOpen,
                            isCurrentPageBookmarked = safePageIndex in bookmarkedPages,
                            bookmarkCount = bookmarkedPages.size,
                            outlineCount = documentOutline.size,
                            onCycleViewMode = { readerViewMode = readerViewMode.next() },
                            onCycleColorTheme = { readerColorTheme = readerColorTheme.next() },
                            onToggleSearch = {
                                isSearchOpen = !isSearchOpen
                                if (!isSearchOpen) searchQuery = ""
                            },
                            onToggleReadAloud = { isReadAloudOpen = !isReadAloudOpen },
                            onToggleBookmarkCurrentPage = {
                                bookmarkedPages = if (safePageIndex in bookmarkedPages) {
                                    bookmarkedPages - safePageIndex
                                } else {
                                    bookmarkedPages + safePageIndex
                                }
                            },
                            onOpenOutlineAndStats = { showOutlineSheet = true },
                            hasSpeakerNotes = currentPage.speakerNotes.isNotBlank(),
                            commentCount = currentPage.comments.size,
                            onOpenPresentationMode = { showPresentationMode = true },
                            onOpenNotesAndComments = { showNotesCommentsSheet = true }
                        )

                        val readerReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
                        val readerSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
                        AnimatedVisibility(
                            visible = isSearchOpen,
                            enter = com.example.ui.theme.expressiveSpringExpand(readerReducedMotion, readerSpeedScale),
                            exit = com.example.ui.theme.expressiveSpringShrink(readerReducedMotion, readerSpeedScale)
                        ) {
                            ReaderFindInDocumentBar(
                                query = searchQuery,
                                isSearching = isSearching,
                                matches = searchMatches,
                                activeMatchIndex = activeMatchIndex,
                                onQueryChange = { searchQuery = it },
                                onPreviousMatch = {
                                    if (searchMatches.isNotEmpty()) {
                                        val prev = if (activeMatchIndex <= 0) searchMatches.lastIndex else activeMatchIndex - 1
                                        activeMatchIndex = prev
                                        val targetPage = searchMatches[prev].pageIndex
                                        if (targetPage in pages.indices) selectedPageIndex = targetPage
                                    }
                                },
                                onNextMatch = {
                                    if (searchMatches.isNotEmpty()) {
                                        val next = if (activeMatchIndex >= searchMatches.lastIndex) 0 else activeMatchIndex + 1
                                        activeMatchIndex = next
                                        val targetPage = searchMatches[next].pageIndex
                                        if (targetPage in pages.indices) selectedPageIndex = targetPage
                                    }
                                },
                                onClose = {
                                    isSearchOpen = false
                                    searchQuery = ""
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = isReadAloudOpen,
                            enter = com.example.ui.theme.expressiveSpringExpand(readerReducedMotion, readerSpeedScale),
                            exit = com.example.ui.theme.expressiveSpringShrink(readerReducedMotion, readerSpeedScale)
                        ) {
                            ReaderReadAloudBar(
                                paragraphs = readAloudParagraphs,
                                onActivePageChange = { targetIdx ->
                                    if (targetIdx in pages.indices) selectedPageIndex = targetIdx
                                },
                                onClose = { isReadAloudOpen = false }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (readerViewMode) {
                                com.example.util.ReaderViewMode.SINGLE_PAGE -> {
                                    DocumentCanvasView(
                                        currentPage = pageForCanvas,
                                        detectedBlocks = blocksForCanvas,
                                        showRegionGuides = showRegionGuides,
                                        colorTheme = readerColorTheme,
                                        onSelectBlock = { block ->
                                            activeEditingBlock = block
                                            showEditSheet = true
                                        },
                                        onTapEmptySpot = { normX, normY, sampledPaperHex ->
                                            val width = 0.56f
                                            val height = 0.055f
                                            val left = (normX - width * 0.35f).coerceIn(0.04f, 1f - width)
                                            val top = (normY - height * 0.5f).coerceIn(0.03f, 1f - height)
                                            activeEditingBlock = PdfEditableTextBlock(
                                                id = java.util.UUID.randomUUID().toString(),
                                                text = "",
                                                normalizedLeft = left,
                                                normalizedTop = top,
                                                normalizedRight = (left + width).coerceAtMost(0.96f),
                                                normalizedBottom = (top + height).coerceAtMost(0.96f),
                                                fontSizePt = 14f,
                                                isBold = false,
                                                textColorHex = "#111827",
                                                backgroundColorHex = sampledPaperHex,
                                                isSerif = false
                                            )
                                            showEditSheet = true
                                        },
                                        onMoveTextEdit = { moved ->
                                            applyBlockEdit(moved)
                                        }
                                    )
                                }
                                com.example.util.ReaderViewMode.CONTINUOUS_SCROLL -> {
                                    ReaderContinuousScrollView(
                                        pages = pages,
                                        selectedPageIndex = safePageIndex,
                                        colorTheme = readerColorTheme,
                                        onPageVisible = { visibleIdx ->
                                            if (visibleIdx in pages.indices) selectedPageIndex = visibleIdx
                                        },
                                        onTapPage = { tappedIdx ->
                                            if (tappedIdx in pages.indices) selectedPageIndex = tappedIdx
                                            readerViewMode = com.example.util.ReaderViewMode.SINGLE_PAGE
                                        }
                                    )
                                }
                                com.example.util.ReaderViewMode.LIQUID_REFLOW -> {
                                    ReaderLiquidReflowView(
                                        paragraphs = currentPageReflowParagraphs,
                                        isLoadingText = isLoadingPageTexts,
                                        colorTheme = readerColorTheme,
                                        onRunOcrForPage = triggerOcrScan,
                                        onEditParagraph = { para, idx ->
                                            val needle = para.text.trim()
                                            val matched = currentPage.textEdits.firstOrNull {
                                                it.text.trim().equals(needle, ignoreCase = true) ||
                                                    needle.contains(it.text.trim(), ignoreCase = true)
                                            } ?: detectedBlocks.firstOrNull {
                                                it.text.trim().equals(needle, ignoreCase = true) ||
                                                    needle.contains(it.text.trim(), ignoreCase = true) ||
                                                    it.text.trim().contains(needle.take(24), ignoreCase = true)
                                            }
                                            if (matched != null) {
                                                activeEditingBlock = matched
                                            } else {
                                                val topPos = (0.08f + (idx % 10) * 0.082f).coerceIn(0.06f, 0.84f)
                                                activeEditingBlock = PdfEditableTextBlock(
                                                    id = java.util.UUID.randomUUID().toString(),
                                                    text = needle,
                                                    normalizedLeft = 0.08f,
                                                    normalizedTop = topPos,
                                                    normalizedRight = 0.92f,
                                                    normalizedBottom = (topPos + 0.07f).coerceAtMost(0.95f),
                                                    fontSizePt = if (para.isHeading) 18f else 13f,
                                                    isBold = para.isHeading,
                                                    textColorHex = "#111827",
                                                    backgroundColorHex = "#FFFFFF",
                                                    isSerif = false
                                                )
                                            }
                                            showEditSheet = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            )

        if (showOutlineSheet) {
            ReaderOutlineBookmarksSheet(
                outline = documentOutline,
                bookmarkedPages = bookmarkedPages,
                stats = documentStats,
                onJumpToPage = { idx ->
                    if (idx in pages.indices) selectedPageIndex = idx
                },
                onRemoveBookmark = { idx ->
                    bookmarkedPages = bookmarkedPages - idx
                },
                onDismiss = { showOutlineSheet = false }
            )
        }

        if (showPresentationMode) {
            PresentationSlideshowDialog(
                pages = pages,
                initialPageIndex = safePageIndex,
                documentName = documentName,
                onUpdateSpeakerNotes = onUpdateSpeakerNotes,
                onDismiss = { showPresentationMode = false }
            )
        }

        if (showNotesCommentsSheet) {
            ReaderNotesAndCommentsSheet(
                page = currentPage,
                pageNumber = safePageIndex + 1,
                totalPages = pages.size,
                onUpdateSpeakerNotes = { notes -> onUpdateSpeakerNotes(currentPage.id, notes) },
                onAddComment = { text, author -> onAddPageComment(currentPage.id, text, author) },
                onToggleResolveComment = { commentId -> onToggleResolveComment(currentPage.id, commentId) },
                onDeleteComment = { commentId -> onDeletePageComment(currentPage.id, commentId) },
                onDismiss = { showNotesCommentsSheet = false }
            )
        }

        if (showFullscreenPage) {
            OcrFullscreenPageDialog(
                currentPage = currentPage,
                pageIndex = safePageIndex,
                totalPages = pages.size,
                documentName = documentName,
                detectedBlocks = detectedBlocks,
                showRegionGuides = showRegionGuides,
                onToggleGuides = { showRegionGuides = !showRegionGuides },
                onSelectBlock = { block ->
                    activeEditingBlock = block
                    showEditSheet = true
                },
                onPreviousPage = { if (safePageIndex > 0) selectedPageIndex = safePageIndex - 1 },
                onNextPage = { if (safePageIndex < pages.lastIndex) selectedPageIndex = safePageIndex + 1 },
                onDismiss = { showFullscreenPage = false },
                pageCanvasContent = { pageForCanvas, blocksForCanvas ->
                    DocumentCanvasView(
                        currentPage = pageForCanvas,
                        detectedBlocks = blocksForCanvas,
                        showRegionGuides = showRegionGuides,
                        colorTheme = readerColorTheme,
                        onSelectBlock = { block ->
                            activeEditingBlock = block
                            showEditSheet = true
                        },
                        onTapEmptySpot = { normX, normY, sampledPaperHex ->
                            val width = 0.56f
                            val height = 0.055f
                            val left = (normX - width * 0.35f).coerceIn(0.04f, 1f - width)
                            val top = (normY - height * 0.5f).coerceIn(0.03f, 1f - height)
                            activeEditingBlock = PdfEditableTextBlock(
                                id = java.util.UUID.randomUUID().toString(),
                                text = "",
                                normalizedLeft = left,
                                normalizedTop = top,
                                normalizedRight = (left + width).coerceAtMost(0.96f),
                                normalizedBottom = (top + height).coerceAtMost(0.96f),
                                fontSizePt = 14f,
                                isBold = false,
                                textColorHex = "#111827",
                                backgroundColorHex = sampledPaperHex,
                                isSerif = false
                            )
                            showEditSheet = true
                        },
                        onMoveTextEdit = { moved ->
                            applyBlockEdit(moved)
                        }
                    )
                }
            )
        }

        // --- Modal Text Block Editor (Wide 2-Column Dialog in Landscape, BottomSheet in Portrait) ---
        val currentEditingBlock = activeEditingBlock
        if (showEditSheet && currentEditingBlock != null) {
            val block = currentEditingBlock
            var editedText by remember(block.id) { mutableStateOf(block.text) }
            var isBold by remember(block.id) { mutableStateOf(block.isBold) }
            var isItalic by remember(block.id) { mutableStateOf(block.isItalic) }
            var isSerif by remember(block.id) { mutableStateOf(block.isSerif) }
            var textColorHex by remember(block.id) { mutableStateOf(block.textColorHex) }
            var backgroundColorHex by remember(block.id) { mutableStateOf(block.backgroundColorHex) }
            var fontSizePt by remember(block.id) { mutableFloatStateOf(block.fontSizePt.coerceIn(7f, 48f)) }
            val buildUpdatedBlock: () -> PdfEditableTextBlock = {
                val origPt = block.fontSizePt.coerceIn(7f, 48f)
                val scaleFactor = (fontSizePt / origPt).coerceIn(0.55f, 2.4f)
                val oldH = (block.normalizedBottom - block.normalizedTop).coerceAtLeast(0.02f)
                val newH = (oldH * scaleFactor).coerceIn(0.022f, 0.35f)
                val centerY = (block.normalizedTop + block.normalizedBottom) * 0.5f
                val newTop = (centerY - newH * 0.5f).coerceIn(0.01f, 1f - newH)
                block.copy(
                    text = editedText,
                    normalizedTop = newTop,
                    normalizedBottom = (newTop + newH).coerceAtMost(0.99f),
                    fontSizePt = fontSizePt,
                    isBold = isBold,
                    isItalic = isItalic,
                    isSerif = isSerif,
                    textColorHex = textColorHex,
                    backgroundColorHex = backgroundColorHex
                )
            }
            val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current

            val isLightToneSheet = com.example.ui.theme.LocalIsLiquidLightTone.current
            val sheetTitleColor = if (isLiquid && !isLightToneSheet) Color.White else MaterialTheme.colorScheme.onSurface
            val sheetSpecularRim = com.example.ui.theme.rememberUnifiedSpecularRim(isLightTone = isLightToneSheet, strong = true)

            if (isLandscape) {
                val editDialogController = com.example.ui.theme.rememberExpressiveDialogController()
                val editPredictiveBackState = com.example.ui.theme.rememberPredictiveBackState()
                val isM3BlurDialog = !isLiquid && com.example.ui.theme.LocalMaterialBlurEnabled.current
                val editBlurPx = com.example.ui.theme.LocalMaterialBlurRadius.current.toInt().coerceIn(12, 48)
                Dialog(
                    onDismissRequest = { editDialogController.dismiss { showEditSheet = false } },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false
                    )
                ) {
                    val dialogView = androidx.compose.ui.platform.LocalView.current
                    androidx.compose.runtime.SideEffect {
                        val dialogWindow = (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
                        runCatching { dialogWindow?.setDimAmount(0f) }
                        com.example.ui.theme.applyAndroid16DialogWindowBlur(
                            window = dialogWindow,
                            enabled = isLiquid || isM3BlurDialog,
                            blurRadiusPx = editBlurPx
                        )
                    }
                    com.example.ui.theme.SafePredictiveBackHandler(
                        enabled = true,
                        state = editPredictiveBackState
                    ) {
                        editDialogController.dismissFromPredictiveBack { showEditSheet = false }
                    }
                    val baseScrim = if (isLiquid || isM3BlurDialog) 0.24f else 0.44f
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val scrimAlpha = (baseScrim *
                                    editDialogController.alpha.value.coerceIn(0f, 1f) *
                                    com.example.ui.theme.PredictiveBackMath.computeScrimAlphaMultiplier(
                                        editPredictiveBackState.visualProgress
                                    )).coerceIn(0f, 0.55f)
                                if (scrimAlpha > 0.005f) {
                                    drawRect(Color.Black.copy(alpha = scrimAlpha))
                                }
                            }
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                                onClick = { editDialogController.dismiss { showEditSheet = false } }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                    com.example.ui.theme.ExpressiveModalSurface(
                        cornerRadius = 26.dp,
                        strongRim = true,
                        modifier = Modifier
                            .fillMaxWidth(0.90f)
                            .widthIn(max = 720.dp)
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .expressiveDialogMotion(editDialogController)
                            .predictiveBackTransform(editPredictiveBackState, clipCorners = false)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .imePadding()
                                .padding(horizontal = 20.dp, vertical = 16.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tr("Edit Text Block"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = sheetTitleColor,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { editDialogController.dismiss { showEditSheet = false } },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = tr("Close"), tint = sheetTitleColor)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                OutlinedTextField(
                                    value = editedText,
                                    onValueChange = { editedText = it },
                                    label = { Text(tr("Text content")) },
                                    minLines = 4,
                                    maxLines = 6,
                                    modifier = Modifier.weight(1.2f),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Column(
                                    modifier = Modifier.weight(0.85f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = isBold,
                                            onClick = { isBold = !isBold },
                                            colors = themedFilterChipColors(accent = colorful.cyan),
                                            border = themedFilterChipBorder(isBold, colorful.cyan),
                                            leadingIcon = { Icon(Icons.Default.FormatBold, contentDescription = null) },
                                            label = { Text(tr("Bold"), maxLines = 1) }
                                        )
                                        FilterChip(
                                            selected = isItalic,
                                            onClick = { isItalic = !isItalic },
                                            colors = themedFilterChipColors(accent = colorful.violet),
                                            border = themedFilterChipBorder(isItalic, colorful.violet),
                                            leadingIcon = { Icon(Icons.Default.FormatItalic, contentDescription = null) },
                                            label = { Text(tr("Italic"), maxLines = 1) }
                                        )
                                        FilterChip(
                                            selected = isSerif,
                                            onClick = { isSerif = !isSerif },
                                            colors = themedFilterChipColors(accent = colorful.amber),
                                            border = themedFilterChipBorder(isSerif, colorful.amber),
                                            leadingIcon = { Icon(Icons.Default.FormatSize, contentDescription = null) },
                                            label = { Text(if (isSerif) tr("Serif") else tr("Sans"), maxLines = 1) }
                                        )
                                    }

                                    val inkSwatches = remember(block.textColorHex) {
                                        listOf(block.textColorHex, "#111827", "#1D4ED8", "#DC2626", "#059669", "#FFFFFF")
                                            .distinct()
                                            .take(5)
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        itemVerticalAlignment = Alignment.CenterVertically
                                    ) {
                                        inkSwatches.forEach { hex ->
                                            val swatchColor = runCatching {
                                                Color(android.graphics.Color.parseColor(hex))
                                            }.getOrDefault(Color.Black)
                                            val isSelectedHex = textColorHex.equals(hex, ignoreCase = true)
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColor, CircleShape)
                                                    .border(
                                                        BorderStroke(
                                                            width = if (isSelectedHex) 2.5.dp else 1.dp,
                                                            color = if (isSelectedHex) colorful.cyan else MaterialTheme.colorScheme.outlineVariant
                                                        ),
                                                        shape = CircleShape
                                                    )
                                                    .clickable { textColorHex = hex }
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${tr("Size")}: ${fontSizePt.roundToInt()} pt",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = sheetTitleColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilledTonalIconButton(
                                            onClick = { fontSizePt = (fontSizePt - 2f).coerceAtLeast(7f) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .testTag("edit_block_size_minus")
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = tr("Decrease text size"), modifier = Modifier.size(18.dp))
                                        }
                                        FilledTonalIconButton(
                                            onClick = { fontSizePt = (fontSizePt + 2f).coerceAtMost(48f) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .testTag("edit_block_size_plus")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = tr("Increase text size"), modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    val bgSwatches = remember(block.backgroundColorHex) {
                                        listOf(
                                            block.backgroundColorHex to "Paper",
                                            "#00000000" to "Clear",
                                            "#FFFFFF" to "White",
                                            "#FEF9C3" to "Tint"
                                        ).distinctBy { it.first.uppercase() }
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        bgSwatches.forEach { (bgHex, bgLabel) ->
                                            val isSelectedBg = backgroundColorHex.equals(bgHex, ignoreCase = true)
                                            FilterChip(
                                                selected = isSelectedBg,
                                                onClick = { backgroundColorHex = bgHex },
                                                colors = themedFilterChipColors(accent = colorful.emerald),
                                                border = themedFilterChipBorder(isSelectedBg, colorful.emerald),
                                                label = { Text(tr(bgLabel), maxLines = 1) }
                                            )
                                        }
                                    }

                                    if (currentPage.textEdits.any { it.id == block.id }) {
                                        FilledTonalButton(
                                            onClick = {
                                                onRemoveTextEdit(currentPage.id, block.id)
                                                showEditSheet = false
                                            },
                                            colors = themedOutlinedButtonColors(accent = colorful.coral),
                                            border = themedOutlinedButtonBorder(accent = colorful.coral),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, tint = colorful.coral)
                                                Text(tr("Revert"), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            applyBlockEdit(buildUpdatedBlock())
                                            showEditSheet = false
                                        },
                                        colors = themedButtonColors(accent = colorful.emerald),
                                        border = themedButtonBorder(accent = colorful.emerald),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null)
                                            Text(tr("Apply Edit"), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            } else {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                val isM3BlurSheet = !isLiquid && com.example.ui.theme.LocalMaterialBlurEnabled.current
                val sheetBlurPx = com.example.ui.theme.LocalMaterialBlurRadius.current.toInt().coerceIn(12, 48)
                val sheetShape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomEnd = 0.dp,
                    bottomStart = 0.dp
                )
                ModalBottomSheet(
                    onDismissRequest = { showEditSheet = false },
                    sheetState = sheetState,
                    shape = sheetShape,
                    containerColor = when {
                        isLiquid -> Color.Transparent
                        isM3BlurSheet -> com.example.ui.theme.themedFloatingGlassTintColor(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            isFloatingBar = false
                        )
                        isPureWhite -> Color.White
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    tonalElevation = if (isLiquid || isM3BlurSheet) 0.dp else 6.dp,
                    dragHandle = null
                ) {
                    val sheetView = androidx.compose.ui.platform.LocalView.current
                    androidx.compose.runtime.SideEffect {
                        val sheetWindow = (sheetView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
                        com.example.ui.theme.applyAndroid16DialogWindowBlur(
                            window = sheetWindow,
                            enabled = isLiquid || isM3BlurSheet,
                            blurRadiusPx = sheetBlurPx
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isLiquid) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .zIndex(0f)
                                    .clip(sheetShape)
                                    .background(
                                        if (isLightToneSheet) Color.White.copy(alpha = 0.72f)
                                        else Color(0xFF0F172A).copy(alpha = 0.68f)
                                    )
                                    .liquidFrostedPanel(
                                        cornerRadius = 28.dp,
                                        blurRadius = 45f,
                                        borderAlpha = 0.35f
                                    )
                                    .border(1.2.dp, sheetSpecularRim, sheetShape)
                            )
                        } else if (isM3BlurSheet) {
                            com.example.ui.theme.Material3ExpressiveBlurBackdrop(
                                modifier = Modifier
                                    .matchParentSize()
                                    .zIndex(0f),
                                cornerRadius = 28.dp,
                                baseColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                accentColor = MaterialTheme.colorScheme.primary,
                                useBackgroundOnly = true
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(1f)
                                .imePadding()
                                .navigationBarsPadding()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tr("Edit Text Block"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = sheetTitleColor,
                                    modifier = Modifier.weight(1f)
                                )

                                IconButton(
                                    onClick = { showEditSheet = false },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = tr("Close"), tint = sheetTitleColor)
                                }
                            }

                            OutlinedTextField(
                                value = editedText,
                                onValueChange = { editedText = it },
                                label = { Text(tr("Text content")) },
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = isBold,
                                    onClick = { isBold = !isBold },
                                    colors = themedFilterChipColors(accent = colorful.cyan),
                                    border = themedFilterChipBorder(isBold, colorful.cyan),
                                    leadingIcon = { Icon(Icons.Default.FormatBold, contentDescription = null) },
                                    label = { Text(tr("Bold"), maxLines = 1) }
                                )

                                FilterChip(
                                    selected = isItalic,
                                    onClick = { isItalic = !isItalic },
                                    colors = themedFilterChipColors(accent = colorful.violet),
                                    border = themedFilterChipBorder(isItalic, colorful.violet),
                                    leadingIcon = { Icon(Icons.Default.FormatItalic, contentDescription = null) },
                                    label = { Text(tr("Italic"), maxLines = 1) }
                                )

                                FilterChip(
                                    selected = isSerif,
                                    onClick = { isSerif = !isSerif },
                                    colors = themedFilterChipColors(accent = colorful.amber),
                                    border = themedFilterChipBorder(isSerif, colorful.amber),
                                    leadingIcon = { Icon(Icons.Default.FormatSize, contentDescription = null) },
                                    label = { Text(if (isSerif) tr("Serif") else tr("Sans"), maxLines = 1) }
                                )
                            }

                            val portraitSwatches = remember(block.textColorHex) {
                                listOf(block.textColorHex, "#111827", "#1D4ED8", "#DC2626", "#059669", "#FFFFFF")
                                    .distinct()
                                    .take(6)
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("Ink"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                portraitSwatches.forEach { hex ->
                                    val swatchColor = runCatching {
                                        Color(android.graphics.Color.parseColor(hex))
                                    }.getOrDefault(Color.Black)
                                    val isSelectedHex = textColorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor, CircleShape)
                                            .border(
                                                BorderStroke(
                                                    width = if (isSelectedHex) 2.5.dp else 1.dp,
                                                    color = if (isSelectedHex) colorful.cyan else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                shape = CircleShape
                                            )
                                            .clickable { textColorHex = hex }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${tr("Text Size")}: ${fontSizePt.roundToInt()} pt",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = sheetTitleColor,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalIconButton(
                                    onClick = { fontSizePt = (fontSizePt - 2f).coerceAtLeast(7f) },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("edit_block_size_minus_portrait")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = tr("Decrease text size"))
                                }
                                FilledTonalIconButton(
                                    onClick = { fontSizePt = (fontSizePt + 2f).coerceAtMost(48f) },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("edit_block_size_plus_portrait")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = tr("Increase text size"))
                                }
                            }

                            val portraitBgSwatches = remember(block.backgroundColorHex) {
                                listOf(
                                    block.backgroundColorHex to "Paper Match",
                                    "#00000000" to "Transparent",
                                    "#FFFFFF" to "White",
                                    "#FEF9C3" to "Highlight"
                                ).distinctBy { it.first.uppercase() }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("Fill"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                portraitBgSwatches.forEach { (bgHex, bgLabel) ->
                                    val isSelectedBg = backgroundColorHex.equals(bgHex, ignoreCase = true)
                                    FilterChip(
                                        selected = isSelectedBg,
                                        onClick = { backgroundColorHex = bgHex },
                                        colors = themedFilterChipColors(accent = colorful.emerald),
                                        border = themedFilterChipBorder(isSelectedBg, colorful.emerald),
                                        label = { Text(tr(bgLabel), maxLines = 1) }
                                    )
                                }
                            }

                            Text(
                                text = tr("Tip: Tap anywhere on the page to edit or place text, and long-press & drag edited text to reposition it."),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val hasExistingEdit = currentPage.textEdits.any { it.id == block.id }
                            val revertEditButton: @Composable (Modifier) -> Unit = { btnModifier ->
                                FilledTonalButton(
                                    onClick = {
                                        onRemoveTextEdit(currentPage.id, block.id)
                                        showEditSheet = false
                                    },
                                    colors = themedOutlinedButtonColors(accent = colorful.coral),
                                    border = themedOutlinedButtonBorder(accent = colorful.coral),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = btnModifier.defaultMinSize(minHeight = 48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = colorful.coral)
                                        Text(tr("Revert"), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            val applyEditButton: @Composable (Modifier) -> Unit = { btnModifier ->
                                Button(
                                    onClick = {
                                        applyBlockEdit(buildUpdatedBlock())
                                        showEditSheet = false
                                    },
                                    colors = themedButtonColors(accent = colorful.emerald),
                                    border = themedButtonBorder(accent = colorful.emerald),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = btnModifier.defaultMinSize(minHeight = 48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                        Text(tr("Apply Edit"), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            if (isLargeText && hasExistingEdit) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    applyEditButton(Modifier.fillMaxWidth())
                                    revertEditButton(Modifier.fillMaxWidth())
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (hasExistingEdit) {
                                        revertEditButton(Modifier.weight(1f))
                                    }
                                    applyEditButton(Modifier.weight(1f))
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentCanvasView(
    currentPage: PageItem,
    detectedBlocks: List<PdfEditableTextBlock>,
    showRegionGuides: Boolean,
    colorTheme: com.example.util.ReaderColorTheme = com.example.util.ReaderColorTheme.ORIGINAL,
    onSelectBlock: (PdfEditableTextBlock) -> Unit,
    onTapEmptySpot: ((normX: Float, normY: Float, sampledPaperHex: String) -> Unit)? = null,
    onMoveTextEdit: ((PdfEditableTextBlock) -> Unit)? = null
) {
    val pageKey = Triple(currentPage.id, currentPage.rotationDegrees, currentPage.cropRect)
    var hdDisplayBitmap by remember(pageKey, currentPage.pdfFilePath) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    var zoomScale by remember(pageKey) { mutableFloatStateOf(1f) }
    var panOffset by remember(pageKey) { mutableStateOf(Offset.Zero) }
    var sharpZoomTile by remember(pageKey) {
        mutableStateOf<Pair<com.example.model.CropRect, android.graphics.Bitmap>?>(null)
    }
    val activeColorFilter = remember(colorTheme) { readerColorFilterForTheme(colorTheme) }

    androidx.compose.runtime.LaunchedEffect(pageKey, currentPage.pdfFilePath) {
        if (!currentPage.isBlank && !currentPage.pdfFilePath.isNullOrBlank()) {
            val maxEdge = com.example.util.PerformanceGovernor.currentProfile().let { p ->
                if (p.isLowRamDevice) 1800 else 2600
            }
            val rendered = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.util.PdfRendererHelper.renderHighResPageBitmapForExport(
                    page = currentPage,
                    maxLongEdgePx = maxEdge,
                    renderMode = android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                )
            }
            if (rendered != null) {
                if (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive != true) {
                    if (!rendered.isRecycled) rendered.recycle()
                } else {
                    hdDisplayBitmap = rendered
                }
            }
        }
    }

    androidx.compose.runtime.DisposableEffect(pageKey, currentPage.pdfFilePath) {
        onDispose {
            hdDisplayBitmap = null
            sharpZoomTile = null
        }
    }

    val bmp = hdDisplayBitmap?.takeIf { !it.isRecycled } ?: currentPage.effectiveBitmap
    val latestEdits by rememberUpdatedState(currentPage.textEdits)
    val latestDetected by rememberUpdatedState(detectedBlocks)
    val latestOnSelectBlock by rememberUpdatedState(onSelectBlock)
    val latestOnTapEmpty by rememberUpdatedState(onTapEmptySpot)
    val latestOnMoveEdit by rememberUpdatedState(onMoveTextEdit)

    if (!bmp.isRecycled) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val pageAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
            val boxAspect = maxWidth / maxHeight
            val renderW = if (boxAspect > pageAspect) maxHeight * pageAspect else maxWidth
            val renderH = if (boxAspect > pageAspect) maxHeight else maxWidth / pageAspect
            val renderWPx = with(density) { renderW.toPx().coerceAtLeast(1f) }
            val renderHPx = with(density) { renderH.toPx().coerceAtLeast(1f) }

            // Progressive Sharp Pinch-to-Zoom: re-renders the exact visible PDF vector region
            // directly from native PDF code after zoom/pan settles above 1.45x.
            androidx.compose.runtime.LaunchedEffect(pageKey, zoomScale, panOffset, renderWPx, renderHPx) {
                if (zoomScale <= 1.45f || currentPage.isBlank || currentPage.pdfFilePath.isNullOrBlank()) {
                    sharpZoomTile = null
                    return@LaunchedEffect
                }
                kotlinx.coroutines.delay(160L)
                val halfVisW = 0.5f / zoomScale
                val halfVisH = 0.5f / zoomScale
                val centerU = (0.5f - panOffset.x / (renderWPx * zoomScale)).coerceIn(0f, 1f)
                val centerV = (0.5f - panOffset.y / (renderHPx * zoomScale)).coerceIn(0f, 1f)
                val region = com.example.model.CropRect(
                    left = (centerU - halfVisW).coerceIn(0f, 0.96f),
                    top = (centerV - halfVisH).coerceIn(0f, 0.96f),
                    right = (centerU + halfVisW).coerceIn(0.04f, 1f),
                    bottom = (centerV + halfVisH).coerceIn(0.04f, 1f)
                )
                val tileTarget = com.example.util.PerformanceGovernor.currentProfile().let { p ->
                    if (p.isLowRamDevice) 1400 else 2000
                }
                val tileBmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.util.PdfRendererHelper.renderPdfZoomedViewportRegion(
                        page = currentPage,
                        viewportRegion = region,
                        targetLongEdgePx = tileTarget
                    )
                }
                if (tileBmp != null) {
                    if (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == true) {
                        sharpZoomTile = region to tileBmp
                    } else if (!tileBmp.isRecycled) {
                        tileBmp.recycle()
                    }
                }
            }

            val hitSlopNormX = with(density) { (18.dp.toPx() / renderWPx).coerceIn(0.015f, 0.08f) }
            val hitSlopNormY = with(density) { (18.dp.toPx() / renderHPx).coerceIn(0.015f, 0.08f) }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(renderW, renderH)
                    .pointerInput(pageKey, renderWPx, renderHPx) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (zoomScale * zoom).coerceIn(1f, 4.5f)
                            zoomScale = nextScale
                            if (nextScale <= 1.02f) {
                                panOffset = Offset.Zero
                            } else {
                                val maxPanX = (renderWPx * (nextScale - 1f)) * 0.5f
                                val maxPanY = (renderHPx * (nextScale - 1f)) * 0.5f
                                panOffset = Offset(
                                    x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                    y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                                )
                            }
                        }
                    }
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(pageKey, renderWPx, renderHPx, bmp) {
                            detectTapGestures { tapOffset ->
                                val normX = (tapOffset.x / renderWPx).coerceIn(0f, 1f)
                                val normY = (tapOffset.y / renderHPx).coerceIn(0f, 1f)

                                // 1. Hit-test applied edits first (with generous touch slop)
                                val hitEdit = latestEdits.firstOrNull { b ->
                                    normX >= (b.normalizedLeft - hitSlopNormX) &&
                                        normX <= (b.normalizedRight + hitSlopNormX) &&
                                        normY >= (b.normalizedTop - hitSlopNormY) &&
                                        normY <= (b.normalizedBottom + hitSlopNormY)
                                }
                                if (hitEdit != null) {
                                    latestOnSelectBlock(hitEdit)
                                    return@detectTapGestures
                                }

                                // 2. Hit-test detected OCR / PDF vector text blocks (with generous touch slop)
                                val hitDetected = latestDetected
                                    .filter { b ->
                                        normX >= (b.normalizedLeft - hitSlopNormX) &&
                                            normX <= (b.normalizedRight + hitSlopNormX) &&
                                            normY >= (b.normalizedTop - hitSlopNormY) &&
                                            normY <= (b.normalizedBottom + hitSlopNormY)
                                    }
                                    .minByOrNull { b ->
                                        val cx = (b.normalizedLeft + b.normalizedRight) * 0.5f
                                        val cy = (b.normalizedTop + b.normalizedBottom) * 0.5f
                                        val dx = cx - normX
                                        val dy = cy - normY
                                        dx * dx + dy * dy
                                    }
                                if (hitDetected != null) {
                                    latestOnSelectBlock(hitDetected)
                                    return@detectTapGestures
                                }

                                // 3. Tap anywhere on an unscanned/blank area -> sample local paper color & create editable text box right here!
                                val sampledHex = if (!bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
                                    runCatching {
                                        val px = (normX * (bmp.width - 1)).roundToInt().coerceIn(0, bmp.width - 1)
                                        val py = (normY * (bmp.height - 1)).roundToInt().coerceIn(0, bmp.height - 1)
                                        val argb = bmp.getPixel(px, py)
                                        String.format(java.util.Locale.US, "#%06X", argb and 0xFFFFFF)
                                    }.getOrDefault("#FFFFFF")
                                } else {
                                    "#FFFFFF"
                                }
                                latestOnTapEmpty?.invoke(normX, normY, sampledHex)
                            }
                        }
                        .testTag("document_editable_canvas")
                ) {
                    val readerImageBmp = remember(bmp) { bmp.asImageBitmap() }
                    Image(
                        bitmap = readerImageBmp,
                        contentDescription = tr("Page Document"),
                        contentScale = ContentScale.FillBounds,
                        colorFilter = activeColorFilter,
                        filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )

                    val activeTile = sharpZoomTile
                    if (activeTile != null && zoomScale > 1.45f && !activeTile.second.isRecycled) {
                        val (tileRect, tileBmp) = activeTile
                        val tileImg = remember(tileBmp) { tileBmp.asImageBitmap() }
                        val tileW = renderW * (tileRect.right - tileRect.left).coerceAtLeast(0.02f)
                        val tileH = renderH * (tileRect.bottom - tileRect.top).coerceAtLeast(0.02f)
                        Image(
                            bitmap = tileImg,
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            colorFilter = activeColorFilter,
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                            modifier = Modifier
                                .offset(x = renderW * tileRect.left, y = renderH * tileRect.top)
                                .size(width = tileW, height = tileH)
                        )
                    }

                    // Render applied text edits seamlessly blended with sampled paper tone, ink & rotation.
                    // Tap to edit content/style; long-press and drag directly on screen to reposition!
                    val currentFontScale = LocalDensity.current.fontScale.coerceAtLeast(0.5f)
                    val effectivePageHeightPt = remember(
                        currentPage.pdfPageWidthPt,
                        currentPage.pdfPageHeightPt,
                        currentPage.rotationDegrees,
                        currentPage.cropRect
                    ) {
                        val baseH = if (currentPage.pdfPageHeightPt > 0 && currentPage.pdfPageWidthPt > 0) {
                            if (currentPage.rotationDegrees % 180 != 0) currentPage.pdfPageWidthPt.toFloat()
                            else currentPage.pdfPageHeightPt.toFloat()
                        } else {
                            842f
                        }
                        (baseH * (currentPage.cropRect?.heightFrac ?: 1f)).coerceAtLeast(72f)
                    }
                    val dpPerPoint = (renderH.value / effectivePageHeightPt).coerceAtLeast(0.02f)
                    val guideStrokeW = if (renderW < 240.dp) 0.5.dp else 1.dp

                    for (edit in currentPage.textEdits) {
                        var dragDeltaPx by remember(edit.id, edit.normalizedLeft, edit.normalizedTop) {
                            mutableStateOf(Offset.Zero)
                        }
                        val bLeft = renderW * edit.normalizedLeft + with(density) { dragDeltaPx.x.toDp() }
                        val bTop = renderH * edit.normalizedTop + with(density) { dragDeltaPx.y.toDp() }
                        val bWidth = (renderW * (edit.normalizedRight - edit.normalizedLeft)).coerceAtLeast(2.dp)
                        val bHeight = (renderH * (edit.normalizedBottom - edit.normalizedTop)).coerceAtLeast(2.dp)
                        val editRot = com.example.model.normalizeRotationDegrees(edit.rotationDegrees)
                        val isQuarterRot = editRot == 90 || editRot == 270
                        val localW = (if (isQuarterRot) bHeight else bWidth).coerceAtLeast(2.dp)
                        val localH = (if (isQuarterRot) bWidth else bHeight).coerceAtLeast(2.dp)
                        val centerX = bLeft + bWidth / 2f
                        val centerY = bTop + bHeight / 2f
                        val paperColor = try {
                            Color(android.graphics.Color.parseColor(edit.backgroundColorHex))
                        } catch (_: Exception) {
                            Color.White
                        }
                        val inkColor = try {
                            Color(android.graphics.Color.parseColor(edit.textColorHex))
                        } catch (_: Exception) {
                            Color.Black
                        }
                        val targetPt = edit.fontSizePt.takeIf { it > 0.5f }
                            ?: ((localH.value / dpPerPoint) * 0.78f)
                        val scaledFontSp = ((targetPt * dpPerPoint) / currentFontScale).coerceIn(1.2f, 120f).sp

                        Box(
                            modifier = Modifier
                                .offset(x = centerX - localW / 2f, y = centerY - localH / 2f)
                                .size(width = localW, height = localH)
                                .graphicsLayer {
                                    rotationZ = editRot.toFloat()
                                }
                                .background(paperColor)
                                .then(
                                    if (showRegionGuides) {
                                        Modifier.border(
                                            guideStrokeW,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                            RoundedCornerShape(2.dp)
                                        )
                                    } else Modifier
                                )
                                .pointerInput(edit.id, edit.normalizedLeft, edit.normalizedTop, renderWPx, renderHPx) {
                                    detectDragGesturesAfterLongPress(
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragDeltaPx += dragAmount
                                        },
                                        onDragEnd = {
                                            val dxNorm = dragDeltaPx.x / renderWPx
                                            val dyNorm = dragDeltaPx.y / renderHPx
                                            dragDeltaPx = Offset.Zero
                                            val w = (edit.normalizedRight - edit.normalizedLeft).coerceAtLeast(0.015f)
                                            val h = (edit.normalizedBottom - edit.normalizedTop).coerceAtLeast(0.01f)
                                            val nextLeft = (edit.normalizedLeft + dxNorm).coerceIn(0.005f, (1f - w).coerceAtLeast(0.005f))
                                            val nextTop = (edit.normalizedTop + dyNorm).coerceIn(0.005f, (1f - h).coerceAtLeast(0.005f))
                                            latestOnMoveEdit?.invoke(
                                                edit.copy(
                                                    normalizedLeft = nextLeft,
                                                    normalizedTop = nextTop,
                                                    normalizedRight = (nextLeft + w).coerceAtMost(0.995f),
                                                    normalizedBottom = (nextTop + h).coerceAtMost(0.995f)
                                                )
                                            )
                                        },
                                        onDragCancel = {
                                            dragDeltaPx = Offset.Zero
                                        }
                                    )
                                }
                                .clickable { onSelectBlock(edit) },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = edit.text,
                                color = inkColor,
                                fontFamily = if (edit.isSerif) FontFamily.Serif else FontFamily.SansSerif,
                                fontWeight = if (edit.isBold) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (edit.isItalic) FontStyle.Italic else FontStyle.Normal,
                                fontSize = scaledFontSp,
                                lineHeight = (scaledFontSp.value * 1.05f).sp,
                                style = androidx.compose.material3.LocalTextStyle.current.copy(
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 3,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }

                    // Highlighted clickable hitboxes over untouched text (locked exactly to true coordinates even in small preview)
                    for (block in detectedBlocks) {
                        val isAlreadyEdited = currentPage.textEdits.any { it.id == block.id }
                        if (!isAlreadyEdited) {
                            val bLeft = renderW * block.normalizedLeft
                            val bTop = renderH * block.normalizedTop
                            val bWidth = (renderW * (block.normalizedRight - block.normalizedLeft)).coerceAtLeast(2.dp)
                            val bHeight = (renderH * (block.normalizedBottom - block.normalizedTop)).coerceAtLeast(2.dp)

                            Box(
                                modifier = Modifier
                                    .offset(x = bLeft, y = bTop)
                                    .size(width = bWidth, height = bHeight)
                                    .then(
                                        if (showRegionGuides) {
                                            Modifier
                                                .background(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                                    RoundedCornerShape(1.dp)
                                                )
                                                .border(
                                                    guideStrokeW,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                    RoundedCornerShape(1.dp)
                                                )
                                        } else Modifier
                                    )
                                    .clickable { onSelectBlock(block) }
                            )
                        }
                    }
                }
            }

            if (zoomScale > 1.05f) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                            sharpZoomTile = null
                        }
                        .testTag("reader_zoom_reset_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = "${"%.1f".format(java.util.Locale.US, zoomScale)}x • 1x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}
