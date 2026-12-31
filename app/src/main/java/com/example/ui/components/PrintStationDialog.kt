package com.example.ui.components

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.LocalStudioAdaptiveMetrics
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.ensureWcagContrastOver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ComposedSheet
import com.example.model.CropRect
import com.example.model.DraftPrintSettings
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaperSize
import com.example.model.PdfOptimizationPreset
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.print.LocalLanTlsPinStore
import com.example.print.PreflightQuickAction
import com.example.print.PrintPreflightEngine
import com.example.print.PrintQueueNotificationHelper
import com.example.print.PrintRecipe
import com.example.print.PrintRecipeStore
import com.example.print.PrintStationColorMode
import com.example.print.PrintStationDuplexMode
import com.example.print.PrintStationJob
import com.example.print.PrintStationJobSource
import com.example.print.PrintStationJobStatus
import com.example.print.PrintStationManager
import com.example.print.PrintStationPrinter
import com.example.print.PrintStationProtocol
import com.example.print.PrintStationQuality
import com.example.print.PrinterErrorCatalog
import com.example.print.PrinterLiveStatus
import com.example.ui.theme.ExpressiveAlertDialog
import com.example.ui.theme.LocalIsLightCanvasTone
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.util.PdfExporter
import com.example.util.PdfPrintHelper
import com.example.util.SheetExportFilter
import com.example.util.WifiPromptPurpose
import com.example.util.WifiRequiredPromptDialog
import com.example.util.WifiTurnOnHelper
import com.example.util.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PrintStationRoute {
    OPTIONS,
    CROP_LAYOUT,
    PRINTERS,
    QUEUE
}

private enum class PrintOptionsTab {
    QUICK,
    PAPER_CROP,
    QUEUE
}

private enum class PrintStationPreset(val label: String) {
    PRINT_MASTER("Normal"),
    ECO_BW("Eco B&W"),
    BOOKLET("Booklet Duplex"),
    SINGLE_SIDED("Single-Sided"),
    ARCHIVAL("Best Quality")
}

// PrintStationPalette moved to PrintStationSubViews.kt

/**
 * Page Weaver In-App Print Station styled with Apple iOS 26 Expressive button & layout arrangement,
 * natively harmonized with Page Weaver's active theme, high-DPI 300/360 DPI print rendering,
 * and automatic per-draft print settings persistence.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrintStationDialog(
    documentName: String,
    config: SheetConfig,
    pages: List<PageItem> = emptyList(),
    sheets: List<ComposedSheet> = emptyList(),
    sheetCount: Int = sheets.size,
    draftKey: String = documentName,
    savedPrintSettings: DraftPrintSettings = config.printSettings,
    initialFilter: SheetExportFilter = SheetExportFilter.ALL,
    hasActiveDocument: Boolean = sheetCount > 0,
    openQueueDirectly: Boolean = false,
    onSavePrintSettings: (DraftPrintSettings) -> Unit = {},
    onPrepareSpoolPdf: suspend (
        filter: SheetExportFilter,
        colorMode: PrintStationColorMode,
        selectedOneBasedSheets: List<Int>?,
        paperSizeOverride: PaperSize?,
        orientationOverride: SheetOrientation?,
        qualityPreset: PdfOptimizationPreset,
        printCropRect: CropRect?,
        layoutModeOverride: LayoutMode?,
        impositionOrderOverride: ImpositionOrder?,
        marginPtOverride: Float?,
        spacingPtOverride: Float?,
        showCutLinesOverride: Boolean?
    ) -> File?,
    onLaunchSystemSpooler: (filter: SheetExportFilter) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val palette = rememberPrintStationPalette()
    val reducedMotion = rememberIsReducedMotionEnabled()

    var pendingWifiPrintAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingWifiSystemFallbackAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showWifiPromptDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Discovery initializes PrintStationManager asynchronously on Dispatchers.IO so the sheet opens with 0ms UI stall.
        PrintStationManager.startDiscovery(context)
    }
    DisposableEffect(Unit) {
        onDispose {
            PrintStationManager.stopDiscovery()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                PrintStationManager.refreshInstalledPrintPlugins(context, force = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val printers by PrintStationManager.printers.collectAsStateWithLifecycle()
    val jobs by PrintStationManager.jobs.collectAsStateWithLifecycle()
    val isScanning by PrintStationManager.isScanning.collectAsStateWithLifecycle()
    val installedPlugins by PrintStationManager.installedPlugins.collectAsStateWithLifecycle()
    val installedPrintApps by PrintStationManager.installedPrintApps.collectAsStateWithLifecycle()
    val printerCapabilitiesMap by PrintStationManager.printerCapabilities.collectAsStateWithLifecycle()
    val scanningCapIds by PrintStationManager.scanningCapabilityPrinterIds.collectAsStateWithLifecycle()

    // Hydrate per-draft settings once per draftKey (prevents re-reading SharedPreferences on every drag frame)
    val effectiveSaved = remember(draftKey) {
        if (savedPrintSettings.hasCustomSaved) {
            savedPrintSettings
        } else {
            PrintStationSessionBackup.load(context, draftKey) ?: savedPrintSettings
        }
    }
    val useSaved = effectiveSaved.hasCustomSaved

    var currentRoute by rememberSaveable(draftKey, hasActiveDocument, openQueueDirectly) {
        mutableStateOf(
            when {
                hasActiveDocument -> PrintStationRoute.OPTIONS
                else -> PrintStationRoute.QUEUE
            }
        )
    }
    var activeOptionsTab by rememberSaveable(draftKey, openQueueDirectly) {
        mutableStateOf(
            if (openQueueDirectly) PrintOptionsTab.QUEUE else PrintOptionsTab.QUICK
        )
    }
    var selectedPrinterId by remember(draftKey) {
        mutableStateOf(
            if (useSaved && effectiveSaved.printerId.isNotBlank() &&
                effectiveSaved.printerId != PrintStationManager.IN_APP_STATION_ID
            ) {
                effectiveSaved.printerId
            } else {
                PrintStationManager.printers.value.firstOrNull { !it.isSystemPluginBackend }?.id
                    ?: PrintStationManager.IN_APP_STATION_ID
            }
        )
    }
    var userExplicitlyChoseSystemSpooler by remember(draftKey) { mutableStateOf(false) }

    LaunchedEffect(draftKey) {
        if (hasActiveDocument && !openQueueDirectly && !userExplicitlyChoseSystemSpooler && !WifiTurnOnHelper.isWifiEnabled(context)) {
            pendingWifiPrintAction = { PrintStationManager.startDiscovery(context) }
            pendingWifiSystemFallbackAction = {
                selectedPrinterId = PrintStationManager.systemPluginBackendPrinter.id
            }
            showWifiPromptDialog = true
        }
    }

    // Automatically select the first discovered Wi-Fi / LAN printer for silent background printing
    // unless the user explicitly chose the Android Print Spooler fallback.
    LaunchedEffect(printers, draftKey) {
        if (!userExplicitlyChoseSystemSpooler) {
            val currentMatch = printers.find { it.id == selectedPrinterId && !it.isSystemPluginBackend }
            if (currentMatch == null) {
                val firstLan = printers.firstOrNull { !it.isSystemPluginBackend }
                if (firstLan != null) {
                    selectedPrinterId = firstLan.id
                }
            }
        }
    }

    val selectedPrinter = remember(printers, selectedPrinterId) {
        printers.find { it.id == selectedPrinterId }
            ?: printers.firstOrNull { !it.isSystemPluginBackend }
            ?: PrintStationManager.systemPluginBackendPrinter
    }
    val selectedCaps = printerCapabilitiesMap[selectedPrinter.id]
    val isScanningSelectedCaps = selectedPrinter.id in scanningCapIds
    val canDoubleSided = selectedCaps?.duplexKnownUnsupported != true
    val canColor = selectedCaps?.supportsColor != false

    // Automatically scan real hardware capabilities whenever the active network printer changes
    LaunchedEffect(selectedPrinter.id, selectedPrinter.host, selectedPrinter.port) {
        if (!selectedPrinter.isSystemPluginBackend && selectedPrinter.host.isNotBlank()) {
            PrintStationManager.scanPrinterCapabilitiesAsync(context, selectedPrinter)
        }
    }

    var activePreset by remember(draftKey) {
        mutableStateOf(
            if (useSaved) {
                runCatching { PrintStationPreset.valueOf(effectiveSaved.presetId) }.onFailure { com.example.util.AppLogger.d("PrintStationDialog", "Operation failed", it) }
                    .getOrDefault(PrintStationPreset.PRINT_MASTER)
            } else {
                when {
                    config.impositionOrder == ImpositionOrder.BOOKLET -> PrintStationPreset.BOOKLET
                    config.isEcoMode -> PrintStationPreset.ECO_BW
                    else -> PrintStationPreset.PRINT_MASTER
                }
            }
        )
    }
    var copies by remember(draftKey) {
        mutableIntStateOf(if (useSaved) effectiveSaved.copies.coerceIn(1, 99) else 1)
    }
    var isBlackAndWhite by remember(draftKey) {
        mutableStateOf(if (useSaved) effectiveSaved.isBlackAndWhite else config.isEcoMode)
    }
    var isDoubleSided by remember(draftKey) {
        mutableStateOf(
            if (useSaved) effectiveSaved.isDoubleSided
            else (config.impositionOrder == ImpositionOrder.BOOKLET || sheetCount > 1)
        )
    }
    var duplexEdge by remember(draftKey) {
        mutableStateOf(
            if (useSaved) {
                runCatching { PrintStationDuplexMode.valueOf(effectiveSaved.duplexEdgeName) }.onFailure { com.example.util.AppLogger.d("PrintStationDialog", "Operation failed", it) }
                    .getOrDefault(PrintStationDuplexMode.LONG_EDGE)
                    .let { if (it == PrintStationDuplexMode.SIMPLEX) PrintStationDuplexMode.LONG_EDGE else it }
            } else if (config.impositionOrder == ImpositionOrder.BOOKLET) {
                PrintStationDuplexMode.SHORT_EDGE
            } else {
                PrintStationDuplexMode.LONG_EDGE
            }
        )
    }
    var selectedPaperSize by remember(draftKey) {
        mutableStateOf(
            if (useSaved) effectiveSaved.paperSizeOverride ?: config.paperSize
            else config.paperSize
        )
    }
    var selectedOrientation by remember(draftKey) {
        mutableStateOf(
            if (useSaved) effectiveSaved.orientationOverride ?: config.orientation
            else config.orientation
        )
    }
    var selectedQuality by remember(draftKey) {
        mutableStateOf(
            if (useSaved) PrintStationQuality.fromPreset(effectiveSaved.printQuality)
            else PrintStationQuality.NORMAL
        )
    }
    var selectedFilter by remember(draftKey) {
        mutableStateOf(
            if (useSaved && initialFilter == SheetExportFilter.ALL) {
                runCatching { SheetExportFilter.valueOf(effectiveSaved.sheetFilterName) }.onFailure { com.example.util.AppLogger.d("PrintStationDialog", "Operation failed", it) }
                    .getOrDefault(initialFilter)
            } else {
                initialFilter
            }
        )
    }

    // Print-Only Crop & Layout overrides (strictly scoped to Print Station preview & print PDF)
    var printCropRect by remember(draftKey) {
        mutableStateOf(if (useSaved) (effectiveSaved.printCropRect ?: CropRect.FULL) else CropRect.FULL)
    }
    var printLayoutModeOverride by remember(draftKey) {
        mutableStateOf(if (useSaved) effectiveSaved.printLayoutModeOverride else null)
    }
    var printImpositionOrderOverride by remember(draftKey) {
        mutableStateOf(if (useSaved) effectiveSaved.printImpositionOrderOverride else null)
    }
    var printMarginPtOverride by remember(draftKey) {
        mutableStateOf(if (useSaved) effectiveSaved.printMarginPtOverride else null)
    }
    var printSpacingPtOverride by remember(draftKey) {
        mutableStateOf(if (useSaved) effectiveSaved.printSpacingPtOverride else null)
    }
    var printShowCutLinesOverride by remember(draftKey) {
        mutableStateOf(if (useSaved) effectiveSaved.printShowCutLinesOverride else null)
    }

    // Dynamically enforce individual printer hardware capabilities once scanned
    LaunchedEffect(canDoubleSided, canColor) {
        if (!canDoubleSided && isDoubleSided) {
            isDoubleSided = false
        }
        if (!canColor && !isBlackAndWhite) {
            isBlackAndWhite = true
        }
    }

    val hasPrintCropOrLayoutOverride = !printCropRect.isFull ||
        printLayoutModeOverride != null ||
        printImpositionOrderOverride != null ||
        printMarginPtOverride != null ||
        printSpacingPtOverride != null ||
        printShowCutLinesOverride != null

    val effectivePreviewPages = remember(pages, printCropRect) {
        if (printCropRect.isFull || pages.isEmpty()) {
            pages
        } else {
            pages.map { page ->
                if (page.isBlank) page
                else page.copy(
                    cropRect = CropRect.composePrintCrop(page.cropRect, printCropRect),
                    croppedBitmap = null
                )
            }
        }
    }

    // Recompute live preview sheets when paper, orientation, or print-only crop/layout differs from editor
    val previewConfig = remember(
        config,
        isBlackAndWhite,
        selectedPaperSize,
        selectedOrientation,
        printLayoutModeOverride,
        printImpositionOrderOverride,
        printMarginPtOverride,
        printSpacingPtOverride,
        printShowCutLinesOverride
    ) {
        config.copy(
            isEcoMode = isBlackAndWhite,
            paperSize = selectedPaperSize,
            orientation = selectedOrientation,
            layoutMode = printLayoutModeOverride ?: config.layoutMode,
            impositionOrder = printImpositionOrderOverride ?: config.impositionOrder,
            drawMargins = if (printMarginPtOverride != null) (printMarginPtOverride ?: 0f) > 0.1f else config.drawMargins,
            marginPt = printMarginPtOverride ?: config.marginPt,
            spacingPt = printSpacingPtOverride ?: config.spacingPt,
            showCutLines = printShowCutLinesOverride ?: config.showCutLines
        )
    }
    val needsRecompose = selectedPaperSize != config.paperSize ||
        selectedOrientation != config.orientation ||
        hasPrintCropOrLayoutOverride
    val liveSheets by produceState(
        sheets,
        effectivePreviewPages,
        sheets,
        previewConfig,
        needsRecompose
    ) {
        value = if (effectivePreviewPages.isNotEmpty() && needsRecompose) {
            withContext(Dispatchers.Default) {
                PdfExporter.composeSheets(effectivePreviewPages, previewConfig)
            }
        } else {
            sheets
        }
    }
    val totalEffectiveSheets = remember(liveSheets.size, sheetCount) {
        if (liveSheets.isNotEmpty()) liveSheets.size else sheetCount
    }

    var excludedSheetNumbers by remember(draftKey) {
        mutableStateOf(
            if (useSaved) effectiveSaved.excludedSheetNumbers.filterTo(mutableSetOf()) { it in 1..totalEffectiveSheets }
            else emptySet()
        )
    }
    LaunchedEffect(totalEffectiveSheets) {
        if (excludedSheetNumbers.any { it !in 1..totalEffectiveSheets }) {
            excludedSheetNumbers = excludedSheetNumbers.filterTo(mutableSetOf()) { it in 1..totalEffectiveSheets }
        }
    }
    var hasUserModifiedSettings by remember(draftKey) { mutableStateOf(useSaved) }

    var expandRangePicker by remember { mutableStateOf(false) }
    var expandPaperPicker by remember { mutableStateOf(false) }
    var expandOrientationPicker by remember { mutableStateOf(false) }
    var expandPresetPicker by remember { mutableStateOf(false) }
    var showAddPrinterDialog by remember { mutableStateOf(false) }
    var pendingCancelJob by remember { mutableStateOf<PrintStationJob?>(null) }
    var isPreparingJob by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var savedRecipes by remember { mutableStateOf(PrintRecipeStore.loadAll(context)) }
    var activeRecipeId by remember(draftKey) { mutableStateOf<String?>(null) }
    var showSaveRecipeDialog by remember { mutableStateOf(false) }
    var showManualDuplexDialog by remember { mutableStateOf(false) }
    var isManualDuplexPrinting by remember { mutableStateOf(false) }
    var manualDuplexStatus by remember { mutableStateOf<String?>(null) }

    val requestPrintNotificationPermission = rememberPrintNotificationPermissionRequester()

    val resolvedDraftDpi = selectedCaps?.resolveDpiForQuality(PrintStationQuality.DRAFT) ?: PrintStationQuality.DRAFT.dpi
    val resolvedNormalDpi = selectedCaps?.resolveDpiForQuality(PrintStationQuality.NORMAL) ?: PrintStationQuality.NORMAL.dpi
    val resolvedBestDpi = selectedCaps?.resolveDpiForQuality(PrintStationQuality.BEST) ?: PrintStationQuality.BEST.dpi
    val resolvedActiveDpi = when (selectedQuality) {
        PrintStationQuality.DRAFT -> resolvedDraftDpi
        PrintStationQuality.NORMAL -> resolvedNormalDpi
        PrintStationQuality.BEST -> resolvedBestDpi
    }

    val colorMode = if (isBlackAndWhite || !canColor) PrintStationColorMode.MONOCHROME else PrintStationColorMode.COLOR
    val effectiveDuplexMode = if (!isDoubleSided || !canDoubleSided) PrintStationDuplexMode.SIMPLEX else duplexEdge

    val preflightReport = remember(
        totalEffectiveSheets,
        pages.size,
        previewConfig.impositionOrder,
        selectedPaperSize,
        colorMode,
        effectiveDuplexMode,
        selectedPrinter,
        selectedCaps
    ) {
        PrintPreflightEngine.evaluate(
            sheetCount = totalEffectiveSheets,
            sourcePageCount = pages.size,
            impositionOrder = previewConfig.impositionOrder,
            paperSize = selectedPaperSize,
            colorMode = colorMode,
            duplexMode = effectiveDuplexMode,
            printer = selectedPrinter,
            capabilities = selectedCaps
        )
    }

    fun buildCurrentDraftPrintSettings(): DraftPrintSettings = DraftPrintSettings(
        printerId = selectedPrinterId,
        presetId = activePreset.name,
        copies = copies.coerceIn(1, 99),
        isDoubleSided = isDoubleSided && canDoubleSided,
        duplexEdgeName = duplexEdge.name,
        isBlackAndWhite = isBlackAndWhite || !canColor,
        paperSizeOverride = selectedPaperSize,
        orientationOverride = selectedOrientation,
        printQuality = selectedQuality.optimizationPreset,
        sheetFilterName = selectedFilter.name,
        excludedSheetNumbers = excludedSheetNumbers,
        printCropRect = printCropRect.takeIf { !it.isFull },
        printLayoutModeOverride = printLayoutModeOverride,
        printImpositionOrderOverride = printImpositionOrderOverride,
        printMarginPtOverride = printMarginPtOverride,
        printSpacingPtOverride = printSpacingPtOverride,
        printShowCutLinesOverride = printShowCutLinesOverride,
        hasCustomSaved = true
    )

    // Automatically save print settings individually for this draft (and session backup for accidental close)
    LaunchedEffect(
        hasUserModifiedSettings,
        selectedPrinterId,
        activePreset,
        copies,
        isDoubleSided,
        duplexEdge,
        isBlackAndWhite,
        selectedPaperSize,
        selectedOrientation,
        selectedQuality,
        selectedFilter,
        excludedSheetNumbers,
        printCropRect,
        printLayoutModeOverride,
        printImpositionOrderOverride,
        printMarginPtOverride,
        printSpacingPtOverride,
        printShowCutLinesOverride
    ) {
        if (hasUserModifiedSettings && hasActiveDocument) {
            // Debounce rapid drag/slider updates (220ms) so Touch-Drag Crop stays 60/120 FPS;
            // DisposableEffect below guarantees a synchronous flush if the sheet closes immediately.
            delay(220L)
            val current = buildCurrentDraftPrintSettings()
            onSavePrintSettings(current)
            PrintStationSessionBackup.save(context, draftKey, current)
        }
    }

    // Synchronous flush on dispose so an accidental/immediate Back close never drops the latest crop or option edit
    val latestShouldPersist by rememberUpdatedState(hasUserModifiedSettings && hasActiveDocument)
    val latestSettingsSnapshot by rememberUpdatedState(buildCurrentDraftPrintSettings())
    val latestOnSave by rememberUpdatedState(onSavePrintSettings)
    DisposableEffect(draftKey) {
        onDispose {
            if (latestShouldPersist) {
                latestOnSave(latestSettingsSnapshot)
                PrintStationSessionBackup.save(context, draftKey, latestSettingsSnapshot)
            }
        }
    }

    val activeOneBasedSheets = remember(totalEffectiveSheets, selectedFilter, excludedSheetNumbers) {
        if (totalEffectiveSheets <= 0) emptyList()
        else {
            selectedFilter.resolvePageIndices(totalEffectiveSheets)
                .map { it + 1 }
                .filterNot { it in excludedSheetNumbers }
        }
    }

    val rangeSummaryText = remember(totalEffectiveSheets, selectedFilter, excludedSheetNumbers, activeOneBasedSheets) {
        when {
            totalEffectiveSheets <= 0 -> "None"
            excludedSheetNumbers.isEmpty() -> when (selectedFilter) {
                SheetExportFilter.ALL -> "All Sheets (1–$totalEffectiveSheets)"
                SheetExportFilter.FRONT_ONLY -> "Odd Sheets (${activeOneBasedSheets.size})"
                SheetExportFilter.BACK_ONLY -> "Even Sheets (${activeOneBasedSheets.size})"
                SheetExportFilter.REVERSE_BACK_ONLY -> "Reverse Even (${activeOneBasedSheets.size})"
            }
            activeOneBasedSheets.isEmpty() -> "No sheets selected"
            else -> formatCompactRangeSummary(activeOneBasedSheets)
        }
    }

    val activeQueueCount = remember(jobs) {
        jobs.count { it.status == PrintStationJobStatus.QUEUED || it.status == PrintStationJobStatus.PRINTING }
    }

    // Hoisted @Composable strings for non-composable callbacks
    val msgScanningLan = tr("Scanning local Wi-Fi / LAN for printers...")
    val msgOpenPrintSettingsFallback = tr("Open Android Settings → Connected devices → Printing")
    val msgRenderFailed = tr("Failed to render high-quality PDF for Print Station")
    val msgStageFailed = tr("Could not stage job in Print Station")
    val msgSpooledReady = tr("High-quality PDF ready in Print Station Queue")
    val msgSelectLanOrSpooler = tr("Select a Wi-Fi printer or add its IP to print silently in background")
    val msgOpenedSpooler = tr("Opened Android Print Spooler")
    val msgSpoolFileMissing = tr("Spool PDF file is unavailable")
    val msgAddedPrinterPrefix = tr("Added printer")
    val msgNoSheetsSelected = tr("Select at least one sheet to print")
    val msgResetDraftSettings = tr("Reset print settings for this draft")

    fun triggerPrintDispatch() {
        if (isPreparingJob) return
        if (!hasActiveDocument || activeOneBasedSheets.isEmpty()) {
            feedbackBanner = false to msgNoSheetsSelected
            return
        }
        // Never ambush the user with Android's System Print Menu unless they explicitly chose it
        val effectivePrinter = if (selectedPrinter.isSystemPluginBackend && !userExplicitlyChoseSystemSpooler) {
            printers.firstOrNull { !it.isSystemPluginBackend } ?: run {
                if (!WifiTurnOnHelper.isWifiEnabled(context)) {
                    pendingWifiPrintAction = {
                        PrintStationManager.startDiscovery(context)
                        triggerPrintDispatch()
                    }
                    pendingWifiSystemFallbackAction = {
                        userExplicitlyChoseSystemSpooler = true
                        selectedPrinterId = PrintStationManager.systemPluginBackendPrinter.id
                        onLaunchSystemSpooler(selectedFilter)
                    }
                    showWifiPromptDialog = true
                    return
                }
                feedbackBanner = false to msgSelectLanOrSpooler
                currentRoute = PrintStationRoute.PRINTERS
                return
            }
        } else {
            selectedPrinter
        }

        if (!effectivePrinter.isSystemPluginBackend && !WifiTurnOnHelper.isWifiEnabled(context)) {
            pendingWifiPrintAction = {
                PrintStationManager.startDiscovery(context)
                triggerPrintDispatch()
            }
            pendingWifiSystemFallbackAction = {
                userExplicitlyChoseSystemSpooler = true
                selectedPrinterId = PrintStationManager.systemPluginBackendPrinter.id
                onLaunchSystemSpooler(selectedFilter)
            }
            showWifiPromptDialog = true
            return
        }

        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        hasUserModifiedSettings = true
        if (selectedPrinterId != effectivePrinter.id) {
            selectedPrinterId = effectivePrinter.id
        }
        onSavePrintSettings(buildCurrentDraftPrintSettings())
        isPreparingJob = true
        feedbackBanner = null
        requestPrintNotificationPermission {
            coroutineScope.launch {
                try {
                    val customSelection = if (excludedSheetNumbers.isNotEmpty()) activeOneBasedSheets else null
                    val pdfFile = onPrepareSpoolPdf(
                        selectedFilter,
                        colorMode,
                        customSelection,
                        selectedPaperSize,
                        selectedOrientation,
                        selectedQuality.optimizationPreset,
                        printCropRect.takeIf { !it.isFull },
                        printLayoutModeOverride,
                        printImpositionOrderOverride,
                        printMarginPtOverride,
                        printSpacingPtOverride,
                        printShowCutLinesOverride
                    )
                    if (pdfFile == null || !pdfFile.exists()) {
                        feedbackBanner = false to msgRenderFailed
                    } else {
                        val jobSource = if (effectivePrinter.isSystemPluginBackend) {
                            PrintStationJobSource.SYSTEM_PLUGIN
                        } else {
                            PrintStationJobSource.IN_APP
                        }
                        val job = withContext(Dispatchers.IO) {
                            PrintStationManager.enqueueFromFile(
                                context = context,
                                sourcePdfFile = pdfFile,
                                title = "${documentName.ifBlank { "Document" }}${selectedFilter.jobTitleSuffix}",
                                printer = effectivePrinter,
                                source = jobSource,
                                copies = copies,
                                colorMode = colorMode,
                                duplexMode = effectiveDuplexMode,
                                quality = selectedQuality,
                                sheetFilter = selectedFilter,
                                paperSize = selectedPaperSize,
                                orientation = selectedOrientation,
                                pageCountHint = activeOneBasedSheets.size
                            )
                        }
                        if (job == null) {
                            feedbackBanner = false to msgStageFailed
                        } else if (effectivePrinter.isSystemPluginBackend) {
                            activeOptionsTab = PrintOptionsTab.QUEUE
                            val launched = PrintStationManager.handoffJobToSystemSpooler(context, job)
                            feedbackBanner = if (launched) {
                                true to msgOpenedSpooler
                            } else {
                                false to msgSpoolFileMissing
                            }
                        } else {
                            activeOptionsTab = PrintOptionsTab.QUEUE
                            PrintStationManager.launchDispatchAsync(
                                context = context,
                                job = job,
                                targetPrinter = effectivePrinter
                            ) { res ->
                                feedbackBanner = res.success to res.message
                            }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    feedbackBanner = false to (t.localizedMessage ?: msgRenderFailed)
                } finally {
                    isPreparingJob = false
                }
            }
        }
    }

    FullScreenStudioDialog(
        onDismissRequest = onDismiss,
        onBackOverride = if (currentRoute != PrintStationRoute.OPTIONS && hasActiveDocument) {
            { currentRoute = PrintStationRoute.OPTIONS }
        } else {
            null
        },
        modifier = Modifier.testTag("print_station_dialog")
    ) { dismissAnimated ->
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        val adaptive = LocalStudioAdaptiveMetrics.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isLandscapeWide = maxWidth > maxHeight && maxWidth >= 540.dp
            val isCompactHeight = maxHeight < 440.dp || adaptive.isCompactHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscapeWide) 1040.dp else 680.dp)
                    .padding(top = if (isCompactHeight) (statusBarTop * 0.5f) + 2.dp else statusBarTop + 6.dp)
            ) {
                // =============================================================
                // PRINT STATION FLOATING HEADER (iOS 26 layout in active theme)
                // Left: Circular Close / Back Button (StudioCircleActionButton)
                // Center: Title + Per-Draft Saved Subtitle
                // Right: Primary Print Pill / Action Pill
                // =============================================================
                if (!isCompactHeight) {
                    Spacer(Modifier.height(6.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = if (isCompactHeight) 2.dp else 4.dp)
                        .defaultMinSize(minHeight = if (isCompactHeight) 44.dp else 52.dp)
                ) {
                    // Left: iOS 26 Floating Glass Orb (Close × on root, < Back on sub-pages)
                    if (currentRoute == PrintStationRoute.OPTIONS || !hasActiveDocument) {
                        Ios26GlassIconOrb(
                            icon = Icons.Default.Close,
                            contentDescription = tr("Cancel"),
                            palette = palette,
                            onClick = dismissAnimated,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .testTag("print_station_close_button")
                        )
                    } else {
                        Ios26GlassIconOrb(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = tr("Back to Print Options"),
                            palette = palette,
                            onClick = { currentRoute = PrintStationRoute.OPTIONS },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .testTag("print_station_back_to_options")
                        )
                    }

                    // Center: iOS 26 Bold Sheet Title + Per-Draft Persistence Subtitle
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 96.dp)
                    ) {
                        Text(
                            text = when (currentRoute) {
                                PrintStationRoute.OPTIONS -> tr("Print Options")
                                PrintStationRoute.CROP_LAYOUT -> tr("Print Crop & Layout")
                                PrintStationRoute.PRINTERS -> tr("Printers")
                                PrintStationRoute.QUEUE -> tr("Print Queue")
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (currentRoute == PrintStationRoute.OPTIONS && hasActiveDocument) {
                            Text(
                                text = if (hasUserModifiedSettings) tr("Saved for this draft") else "${selectedQuality.shortLabel} • $resolvedActiveDpi DPI",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Medium,
                                color = if (hasUserModifiedSettings) palette.accent else palette.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (currentRoute == PrintStationRoute.CROP_LAYOUT) {
                            Text(
                                text = tr("Print PDF only • Auto-saved"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Medium,
                                color = palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right: iOS 26 Signature Floating Glass Accent Pill (Print / Done / Scan / Clear)
                    when (currentRoute) {
                        PrintStationRoute.OPTIONS -> {
                            val canPrint = !isPreparingJob && hasActiveDocument && activeOneBasedSheets.isNotEmpty()
                            Ios26PrimaryPrintPill(
                                label = tr("Print"),
                                enabled = canPrint,
                                isLoading = isPreparingJob,
                                palette = palette,
                                onClick = { triggerPrintDispatch() },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .testTag("print_station_send_button")
                            )
                        }

                        PrintStationRoute.CROP_LAYOUT -> {
                            val doneInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = { currentRoute = PrintStationRoute.OPTIONS },
                                interactionSource = doneInteraction,
                                shape = CircleShape,
                                color = palette.accent,
                                border = null,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .minimumInteractiveComponentSize()
                                    .defaultMinSize(minHeight = 42.dp)
                                    .tactileSpringPress(doneInteraction, pressedScale = 0.92f)
                                    .testTag("print_crop_layout_done_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = tr("Done"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.onAccent
                                    )
                                }
                            }
                        }

                        PrintStationRoute.PRINTERS -> {
                            Ios26GlassIconOrb(
                                icon = Icons.Default.Refresh,
                                contentDescription = tr("Scan LAN printers"),
                                palette = palette,
                                isLoading = isScanning,
                                tint = palette.accent,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!WifiTurnOnHelper.isWifiEnabled(context)) {
                                        pendingWifiPrintAction = {
                                            PrintStationManager.startDiscovery(context)
                                            feedbackBanner = true to msgScanningLan
                                        }
                                        pendingWifiSystemFallbackAction = null
                                        showWifiPromptDialog = true
                                    } else {
                                        PrintStationManager.startDiscovery(context)
                                        feedbackBanner = true to msgScanningLan
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .testTag("print_station_scan_printers_button")
                            )
                        }

                        PrintStationRoute.QUEUE -> {
                            val hasClearable = jobs.any {
                                it.status == PrintStationJobStatus.COMPLETED ||
                                    it.status == PrintStationJobStatus.CANCELED ||
                                    it.status == PrintStationJobStatus.FAILED
                            }
                            if (hasClearable) {
                                val clearInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = { PrintStationManager.clearCompletedJobs(context) },
                                    interactionSource = clearInteraction,
                                    shape = CircleShape,
                                    color = palette.glassOrbBg,
                                    border = BorderStroke(1.dp, palette.glassOrbBorder),
                                    shadowElevation = if (LocalMaterialBlurEnabled.current) 0.dp else 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .minimumInteractiveComponentSize()
                                        .defaultMinSize(minHeight = 42.dp)
                                        .tactileSpringPress(clearInteraction, pressedScale = 0.92f)
                                        .testTag("print_station_clear_completed_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteSweep,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = tr("Clear"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val printSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
                val isViewingQueue = (currentRoute == PrintStationRoute.OPTIONS && activeOptionsTab == PrintOptionsTab.QUEUE) ||
                    currentRoute == PrintStationRoute.QUEUE
                val suppressRedundantQueueErrorBanner = isViewingQueue && feedbackBanner?.let { (isOk, msg) ->
                    !isOk && jobs.any { job ->
                        job.status == PrintStationJobStatus.FAILED && job.statusDetail == msg
                    }
                } == true
                // Status Feedback Capsule Banner (suppressed on Queue when the failed job card below already shows the exact error)
                AnimatedVisibility(
                    visible = feedbackBanner != null && !suppressRedundantQueueErrorBanner,
                    enter = expressiveSpringExpand(reducedMotion, printSpeedScale),
                    exit = expressiveSpringShrink(reducedMotion, printSpeedScale)
                ) {
                    feedbackBanner?.let { (isOk, msg) ->
                        val tint = if (isOk) palette.positive else palette.danger
                        Surface(
                            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                            color = tint.copy(alpha = if (palette.isDark) 0.18f else 0.12f),
                            border = BorderStroke(0.9.dp, tint.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.primaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { feedbackBanner = null }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Dismiss"),
                                        tint = palette.secondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // =============================================================
                // IN-SHEET iOS 26 NAVIGATION STACK (Options -> Printers / Queue)
                // =============================================================
                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = {
                        val pushing = targetState != PrintStationRoute.OPTIONS
                        com.example.ui.theme.expressiveContentTransform(
                            reducedMotion = reducedMotion,
                            speedScale = printSpeedScale,
                            slideDirection = if (pushing) 1 else -1
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "ios26_print_nav"
                ) { route ->
                    when (route) {
                        PrintStationRoute.OPTIONS -> {
                            val cropLayoutSummary = remember(
                                printCropRect,
                                printLayoutModeOverride,
                                printImpositionOrderOverride,
                                printMarginPtOverride,
                                printSpacingPtOverride,
                                printShowCutLinesOverride
                            ) {
                                val parts = mutableListOf<String>()
                                if (!printCropRect.isFull) parts.add("Cropped")
                                printLayoutModeOverride?.let { parts.add(it.label.substringBefore(" (")) }
                                printImpositionOrderOverride?.let { parts.add(it.label) }
                                if (printMarginPtOverride != null || printSpacingPtOverride != null || printShowCutLinesOverride != null) {
                                    parts.add("Custom")
                                }
                                if (parts.isEmpty()) "Match Editor" else parts.joinToString(" • ")
                            }
                            val printerHardwareAlert = remember(selectedPrinter.brand, selectedCaps?.stateReasons) {
                                if (selectedCaps != null && selectedCaps.stateReasons.isNotEmpty()) {
                                    PrinterErrorCatalog.diagnoseStateReasons(
                                        reasons = selectedCaps.stateReasons,
                                        brand = selectedPrinter.brand
                                    )
                                } else null
                            }
                            val queueTabLabel = if (activeQueueCount > 0) {
                                "${tr("Queue")} ($activeQueueCount)"
                            } else if (jobs.isNotEmpty()) {
                                "${tr("Queue")} (${jobs.size})"
                            } else {
                                tr("Queue")
                            }

                            val renderPreviewAndPreflightItems: @Composable (Boolean) -> Unit = { forLandscapeLeftPane ->
                                Column(verticalArrangement = Arrangement.spacedBy(if (forLandscapeLeftPane) 10.dp else 14.dp)) {
                                    if (liveSheets.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${activeOneBasedSheets.size} ${if (activeOneBasedSheets.size == 1) tr("sheet") else tr("sheets")} × $copies • ${selectedPaperSize.name} • $resolvedActiveDpi DPI",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.secondaryText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (excludedSheetNumbers.isNotEmpty()) {
                                                    Surface(
                                                        onClick = {
                                                            excludedSheetNumbers = emptySet()
                                                            hasUserModifiedSettings = true
                                                        },
                                                        shape = CircleShape,
                                                        color = palette.accentContainer
                                                    ) {
                                                        Text(
                                                            text = tr("Select All"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.accent,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                itemsIndexed(
                                                    items = liveSheets,
                                                    key = { idx, s -> "${s.sheetIndex}_${idx}_${selectedPaperSize.name}_${selectedOrientation.name}" }
                                                ) { index, sheet ->
                                                    val sheetNumber = index + 1
                                                    val inFilterPass = remember(selectedFilter, totalEffectiveSheets, index) {
                                                        index in selectedFilter.resolvePageIndices(totalEffectiveSheets)
                                                    }
                                                    val isChecked = inFilterPass && sheetNumber !in excludedSheetNumbers
                                                    val aspect = if (sheet.sheetWidth > 0f && sheet.sheetHeight > 0f) {
                                                        (sheet.sheetWidth / sheet.sheetHeight).coerceIn(0.40f, 2.40f)
                                                    } else {
                                                        0.72f
                                                    }
                                                    val cardHeight = when {
                                                        forLandscapeLeftPane && isCompactHeight -> 110.dp
                                                        forLandscapeLeftPane -> 144.dp
                                                        isCompactHeight -> 96.dp
                                                        else -> 136.dp
                                                    }
                                                    val cardWidth = cardHeight * aspect

                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier.width(cardWidth)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(width = cardWidth, height = cardHeight)
                                                                .shadow(
                                                                    elevation = if (isChecked) 8.dp else 2.dp,
                                                                    shape = RoundedCornerShape(12.dp),
                                                                    spotColor = Color.Black.copy(alpha = 0.22f)
                                                                )
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(Color.White)
                                                                .border(
                                                                    width = if (isChecked) 1.8.dp else 0.9.dp,
                                                                    color = if (isChecked) palette.accent.copy(alpha = 0.78f) else palette.hairline,
                                                                    shape = RoundedCornerShape(12.dp)
                                                                )
                                                                .clickable {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    hasUserModifiedSettings = true
                                                                    if (!inFilterPass) {
                                                                        selectedFilter = SheetExportFilter.ALL
                                                                        excludedSheetNumbers = excludedSheetNumbers - sheetNumber
                                                                    } else {
                                                                        excludedSheetNumbers = if (sheetNumber in excludedSheetNumbers) {
                                                                            excludedSheetNumbers - sheetNumber
                                                                        } else {
                                                                            excludedSheetNumbers + sheetNumber
                                                                        }
                                                                    }
                                                                }
                                                                .testTag("ios_print_sheet_card_$sheetNumber")
                                                        ) {
                                                            Ios26SheetLiveCanvas(
                                                                sheet = sheet,
                                                                config = previewConfig,
                                                                isMonochrome = isBlackAndWhite,
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .alpha(if (isChecked) 1f else 0.34f)
                                                            )

                                                            Surface(
                                                                shape = CircleShape,
                                                                color = Color.Black.copy(alpha = 0.48f),
                                                                modifier = Modifier
                                                                    .align(Alignment.TopStart)
                                                                    .padding(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = "$sheetNumber",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color.White,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }

                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomEnd)
                                                                    .padding(6.dp)
                                                                    .size(22.dp)
                                                                    .shadow(if (isChecked) 3.dp else 0.dp, CircleShape)
                                                                    .clip(CircleShape)
                                                                    .background(
                                                                        if (isChecked) palette.accent else Color.Black.copy(alpha = 0.28f)
                                                                    )
                                                                    .border(1.4.dp, Color.White, CircleShape)
                                                            ) {
                                                                if (isChecked) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Check,
                                                                        contentDescription = tr("Included"),
                                                                        tint = palette.onAccent,
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    PrintPreflightCard(
                                        report = preflightReport,
                                        onQuickAction = { action ->
                                            when (action) {
                                                PreflightQuickAction.SWITCH_MONOCHROME -> {
                                                    hasUserModifiedSettings = true
                                                    isBlackAndWhite = true
                                                }
                                                PreflightQuickAction.OPEN_MANUAL_DUPLEX -> {
                                                    manualDuplexStatus = null
                                                    showManualDuplexDialog = true
                                                }
                                                PreflightQuickAction.SCAN_CAPABILITIES -> {
                                                    PrintStationManager.scanPrinterCapabilitiesAsync(
                                                        context = context,
                                                        printer = selectedPrinter,
                                                        forceRefresh = true
                                                    )
                                                }
                                                PreflightQuickAction.NONE -> Unit
                                            }
                                        }
                                    )
                                }
                            }

                            @Composable
                            fun PrintOptionsControlsColumn(
                                includePreviewInQuickTab: Boolean,
                                modifier: Modifier = Modifier
                            ) {
                                Column(modifier = modifier) {
                                    // Pinned 3-Tab Print Station Switcher: Quick · Paper & Crop · Queue
                                    Ios26SegmentedControl(
                                        options = listOf(
                                            PrintOptionsTab.QUICK to tr("Quick"),
                                            PrintOptionsTab.PAPER_CROP to tr("Paper & Crop"),
                                            PrintOptionsTab.QUEUE to queueTabLabel
                                        ),
                                        selected = activeOptionsTab,
                                        palette = palette,
                                        onSelect = { tab ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeOptionsTab = tab
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                horizontal = if (includePreviewInQuickTab) 16.dp else 4.dp,
                                                vertical = if (isCompactHeight) 4.dp else 6.dp
                                            )
                                            .testTag("print_station_options_tabs")
                                    )

                                    LazyColumn(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentPadding = PaddingValues(
                                            horizontal = if (includePreviewInQuickTab) 16.dp else 4.dp,
                                            vertical = if (isCompactHeight) 6.dp else 10.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
                                    ) {
                                        when (activeOptionsTab) {
                                            // =====================================================
                                            // TAB 1: QUICK (Everyday 80% Controls in 1 Calm View)
                                            // =====================================================
                                            PrintOptionsTab.QUICK -> {
                                                printStationQuickItems(
                                                    context = context,
                                                    palette = palette,
                                                    haptic = haptic,
                                                    includePreviewInQuickTab = includePreviewInQuickTab,
                                                    renderPreviewAndPreflightItems = renderPreviewAndPreflightItems,
                                                    selectedPrinter = selectedPrinter,
                                                    selectedCaps = selectedCaps,
                                                    isScanning = isScanning,
                                                    isScanningSelectedCaps = isScanningSelectedCaps,
                                                    userExplicitlyChoseSystemSpooler = userExplicitlyChoseSystemSpooler,
                                                    printerHardwareAlert = printerHardwareAlert,
                                                    savedRecipes = savedRecipes,
                                                    activeRecipeId = activeRecipeId,
                                                    copies = copies,
                                                    selectedQuality = selectedQuality,
                                                    resolvedDraftDpi = resolvedDraftDpi,
                                                    resolvedNormalDpi = resolvedNormalDpi,
                                                    resolvedBestDpi = resolvedBestDpi,
                                                    resolvedActiveDpi = resolvedActiveDpi,
                                                    canColor = canColor,
                                                    isBlackAndWhite = isBlackAndWhite,
                                                    canDoubleSided = canDoubleSided,
                                                    isDoubleSided = isDoubleSided,
                                                    duplexEdge = duplexEdge,
                                                    totalEffectiveSheets = totalEffectiveSheets,
                                                    reducedMotion = reducedMotion,
                                                    onOpenPrinters = { currentRoute = PrintStationRoute.PRINTERS },
                                                    onApplyRecipe = { recipe ->
                                                        hasUserModifiedSettings = true
                                                        activeRecipeId = recipe.id
                                                        copies = recipe.copies
                                                        selectedQuality = recipe.quality
                                                        isBlackAndWhite = recipe.colorMode == PrintStationColorMode.MONOCHROME || !canColor
                                                        if (recipe.duplexMode != PrintStationDuplexMode.SIMPLEX && canDoubleSided) {
                                                            isDoubleSided = true
                                                            duplexEdge = recipe.duplexMode
                                                        } else {
                                                            isDoubleSided = false
                                                        }
                                                        selectedPaperSize = recipe.paperSize
                                                        selectedOrientation = recipe.orientation
                                                        if (recipe.layoutMode != null) {
                                                            printLayoutModeOverride = recipe.layoutMode
                                                        }
                                                        feedbackBanner = true to "${com.example.util.LocaleHelper.translate("Applied recipe")}: ${com.example.util.LocaleHelper.translate(recipe.name)}"
                                                    },
                                                    onDeleteCustomRecipe = { recipeId ->
                                                        savedRecipes = PrintRecipeStore.deleteCustom(context, recipeId)
                                                        if (activeRecipeId == recipeId) activeRecipeId = null
                                                    },
                                                    onRequestSaveRecipe = { showSaveRecipeDialog = true },
                                                    onChangeCopies = { next ->
                                                        hasUserModifiedSettings = true
                                                        copies = next
                                                    },
                                                    onSelectQuality = { quality ->
                                                        hasUserModifiedSettings = true
                                                        selectedQuality = quality
                                                    },
                                                    onSetBlackAndWhite = { bw ->
                                                        hasUserModifiedSettings = true
                                                        isBlackAndWhite = bw
                                                    },
                                                    onSetDoubleSided = { ds ->
                                                        hasUserModifiedSettings = true
                                                        isDoubleSided = ds
                                                    },
                                                    onSelectDuplexEdge = { edge ->
                                                        hasUserModifiedSettings = true
                                                        duplexEdge = edge
                                                    },
                                                    onOpenManualDuplex = {
                                                        manualDuplexStatus = null
                                                        showManualDuplexDialog = true
                                                    }
                                                )
                                            }

                                        // =====================================================
                                        // TAB 2: PAPER & CROP (Layout Override, Range, Media)
                                        // =====================================================
                                        PrintOptionsTab.PAPER_CROP -> {
                                            printStationPaperCropItems(
                                                palette = palette,
                                                haptic = haptic,
                                                cropLayoutSummary = cropLayoutSummary,
                                                hasPrintCropOrLayoutOverride = hasPrintCropOrLayoutOverride,
                                                rangeSummaryText = rangeSummaryText,
                                                totalEffectiveSheets = totalEffectiveSheets,
                                                selectedFilter = selectedFilter,
                                                excludedSheetNumbers = excludedSheetNumbers,
                                                selectedPaperSize = selectedPaperSize,
                                                selectedOrientation = selectedOrientation,
                                                hasActiveDocument = hasActiveDocument,
                                                isPreparingJob = isPreparingJob,
                                                hasUserModifiedSettings = hasUserModifiedSettings,
                                                onOpenCropLayout = { currentRoute = PrintStationRoute.CROP_LAYOUT },
                                                onSelectFilter = { filter ->
                                                    hasUserModifiedSettings = true
                                                    selectedFilter = filter
                                                    excludedSheetNumbers = emptySet()
                                                },
                                                onSelectPaperSize = { size ->
                                                    hasUserModifiedSettings = true
                                                    selectedPaperSize = size
                                                },
                                                onSelectOrientation = { ori ->
                                                    hasUserModifiedSettings = true
                                                    selectedOrientation = ori
                                                },
                                                onOpenSystemSpooler = {
                                                    if (hasUserModifiedSettings) {
                                                        onSavePrintSettings(buildCurrentDraftPrintSettings())
                                                    }
                                                    requestPrintNotificationPermission {
                                                        onLaunchSystemSpooler(selectedFilter)
                                                    }
                                                },
                                                onResetOverrides = {
                                                    selectedPrinterId = PrintStationManager.IN_APP_STATION_ID
                                                    activePreset = PrintStationPreset.PRINT_MASTER
                                                    copies = 1
                                                    isBlackAndWhite = config.isEcoMode
                                                    isDoubleSided = config.impositionOrder == ImpositionOrder.BOOKLET || totalEffectiveSheets > 1
                                                    duplexEdge = if (config.impositionOrder == ImpositionOrder.BOOKLET) {
                                                        PrintStationDuplexMode.SHORT_EDGE
                                                    } else {
                                                        PrintStationDuplexMode.LONG_EDGE
                                                    }
                                                    selectedPaperSize = config.paperSize
                                                    selectedOrientation = config.orientation
                                                    selectedQuality = PrintStationQuality.NORMAL
                                                    selectedFilter = SheetExportFilter.ALL
                                                    excludedSheetNumbers = emptySet()
                                                    printCropRect = CropRect.FULL
                                                    printLayoutModeOverride = null
                                                    printImpositionOrderOverride = null
                                                    printMarginPtOverride = null
                                                    printSpacingPtOverride = null
                                                    printShowCutLinesOverride = null
                                                    hasUserModifiedSettings = false
                                                    onSavePrintSettings(DraftPrintSettings(hasCustomSaved = false))
                                                    PrintStationSessionBackup.clear(context, draftKey)
                                                    feedbackBanner = true to msgResetDraftSettings
                                                }
                                            )
                                        }

                                        // =====================================================
                                        // TAB 3: QUEUE (Live Print Jobs · Reprint · Cancel)
                                        // =====================================================
                                        PrintOptionsTab.QUEUE -> {
                                            printStationInlineQueueItems(
                                                context = context,
                                                jobs = jobs,
                                                selectedPrinter = selectedPrinter,
                                                userExplicitlyChoseSystemSpooler = userExplicitlyChoseSystemSpooler,
                                                palette = palette,
                                                msgOpenedSpooler = msgOpenedSpooler,
                                                msgSpoolFileMissing = msgSpoolFileMissing,
                                                onRequestPrintNotificationPermission = requestPrintNotificationPermission,
                                                onFeedbackBanner = { feedbackBanner = it },
                                                onPendingCancelJob = { pendingCancelJob = it },
                                                onRequireWifiPrompt = { retryWifi, fallbackSystem ->
                                                    pendingWifiPrintAction = retryWifi
                                                    pendingWifiSystemFallbackAction = fallbackSystem
                                                    showWifiPromptDialog = true
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isLandscapeWide) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.42f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    renderPreviewAndPreflightItems(true)
                                }
                                PrintOptionsControlsColumn(
                                    includePreviewInQuickTab = false,
                                    modifier = Modifier
                                        .weight(0.58f)
                                        .fillMaxHeight()
                                )
                            }
                        } else {
                            PrintOptionsControlsColumn(
                                includePreviewInQuickTab = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                        PrintStationRoute.CROP_LAYOUT -> {
                            val firstDragPage = remember(pages) {
                                pages.firstOrNull { !it.isBlank } ?: pages.firstOrNull()
                            }
                            PrintOnlyCropLayoutView(
                                previewSheet = liveSheets.firstOrNull(),
                                sourcePageForDragCrop = firstDragPage,
                                previewConfig = previewConfig,
                                baseConfig = config,
                                isMonochrome = isBlackAndWhite || !canColor,
                                printCropRect = printCropRect,
                                layoutModeOverride = printLayoutModeOverride,
                                impositionOrderOverride = printImpositionOrderOverride,
                                marginPtOverride = printMarginPtOverride,
                                spacingPtOverride = printSpacingPtOverride,
                                showCutLinesOverride = printShowCutLinesOverride,
                                accent = palette.accent,
                                onAccent = palette.onAccent,
                                accentContainer = palette.accentContainer,
                                cardBg = palette.groupCardBg,
                                cardBorder = palette.groupBorder,
                                trackBg = palette.controlTrackBg,
                                hairline = palette.hairline,
                                primaryText = palette.primaryText,
                                secondaryText = palette.secondaryText,
                                isDark = palette.isDark,
                                onCropChange = {
                                    hasUserModifiedSettings = true
                                    printCropRect = it
                                },
                                onLayoutModeChange = {
                                    hasUserModifiedSettings = true
                                    printLayoutModeOverride = it
                                },
                                onImpositionOrderChange = {
                                    hasUserModifiedSettings = true
                                    printImpositionOrderOverride = it
                                },
                                onMarginChange = {
                                    hasUserModifiedSettings = true
                                    printMarginPtOverride = it
                                },
                                onSpacingChange = {
                                    hasUserModifiedSettings = true
                                    printSpacingPtOverride = it
                                },
                                onShowCutLinesChange = {
                                    hasUserModifiedSettings = true
                                    printShowCutLinesOverride = it
                                },
                                onResetAll = {
                                    hasUserModifiedSettings = true
                                    printCropRect = CropRect.FULL
                                    printLayoutModeOverride = null
                                    printImpositionOrderOverride = null
                                    printMarginPtOverride = null
                                    printSpacingPtOverride = null
                                    printShowCutLinesOverride = null
                                }
                            )
                        }

                        PrintStationRoute.PRINTERS -> {
                            PrintStationPrintersRoute(
                                printers = printers,
                                selectedPrinter = selectedPrinter,
                                selectedPrinterId = selectedPrinterId,
                                installedPlugins = installedPlugins,
                                installedPrintApps = installedPrintApps,
                                printerCapabilitiesMap = printerCapabilitiesMap,
                                isScanning = isScanning,
                                userExplicitlyChoseSystemSpooler = userExplicitlyChoseSystemSpooler,
                                palette = palette,
                                msgOpenPrintSettingsFallback = msgOpenPrintSettingsFallback,
                                onSelectLanPrinter = { id ->
                                    hasUserModifiedSettings = true
                                    userExplicitlyChoseSystemSpooler = false
                                    selectedPrinterId = id
                                    currentRoute = PrintStationRoute.OPTIONS
                                },
                                onSelectSystemSpooler = { id ->
                                    hasUserModifiedSettings = true
                                    userExplicitlyChoseSystemSpooler = true
                                    selectedPrinterId = id
                                    currentRoute = PrintStationRoute.OPTIONS
                                },
                                onManualPrinterRemoved = { removedId ->
                                    if (selectedPrinterId == removedId) {
                                        selectedPrinterId = printers
                                            .firstOrNull { !it.isSystemPluginBackend && it.id != removedId }
                                            ?.id ?: PrintStationManager.IN_APP_STATION_ID
                                    }
                                },
                                onOpenAddPrinter = { showAddPrinterDialog = true }
                            )
                        }

                        PrintStationRoute.QUEUE -> {
                            PrintStationQueueRoute(
                                jobs = jobs,
                                selectedPrinter = selectedPrinter,
                                userExplicitlyChoseSystemSpooler = userExplicitlyChoseSystemSpooler,
                                palette = palette,
                                msgOpenedSpooler = msgOpenedSpooler,
                                msgSpoolFileMissing = msgSpoolFileMissing,
                                onRequestPrintNotificationPermission = requestPrintNotificationPermission,
                                onFeedbackBanner = { feedbackBanner = it },
                                onPendingCancelJob = { pendingCancelJob = it },
                                onRequireWifiPrompt = { retryWifi, fallbackSystem ->
                                    pendingWifiPrintAction = retryWifi
                                    pendingWifiSystemFallbackAction = fallbackSystem
                                    showWifiPromptDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Save Custom Print Recipe Dialog
    if (showSaveRecipeDialog) {
        PrintStationSaveRecipeOverlay(
            copies = copies, selectedQuality = selectedQuality, colorMode = colorMode,
            effectiveDuplexMode = effectiveDuplexMode, selectedPaperSize = selectedPaperSize,
            selectedOrientation = selectedOrientation, printLayoutModeOverride = printLayoutModeOverride,
            onSaved = { recipes, nr ->
                savedRecipes = recipes; activeRecipeId = nr.id; showSaveRecipeDialog = false
                feedbackBanner = true to "${com.example.util.LocaleHelper.translate("Saved recipe")}: ${nr.name}"
            },
            onDismiss = { showSaveRecipeDialog = false }
        )
    }

    // Guided Manual Duplex 2-Step Wizard Dialog (ideal for simplex Wi-Fi printers)
    if (showManualDuplexDialog) {
        PrintStationManualDuplexOverlay(
            documentName = documentName,
            selectedPrinter = selectedPrinter,
            printers = printers,
            userExplicitlyChoseSystemSpooler = userExplicitlyChoseSystemSpooler,
            activeOneBasedSheets = activeOneBasedSheets,
            totalEffectiveSheets = totalEffectiveSheets,
            previewConfig = previewConfig,
            duplexEdge = duplexEdge,
            copies = copies,
            colorMode = colorMode,
            selectedQuality = selectedQuality,
            selectedPaperSize = selectedPaperSize,
            selectedOrientation = selectedOrientation,
            msgRenderFailed = msgRenderFailed,
            msgStageFailed = msgStageFailed,
            msgOpenedSpooler = msgOpenedSpooler,
            msgSpoolFileMissing = msgSpoolFileMissing,
            onPrepareSpoolPdf = { sheetsForPass ->
                onPrepareSpoolPdf(
                    SheetExportFilter.ALL, colorMode, sheetsForPass, selectedPaperSize,
                    selectedOrientation, selectedQuality.optimizationPreset,
                    printCropRect.takeIf { !it.isFull }, printLayoutModeOverride,
                    printImpositionOrderOverride, printMarginPtOverride,
                    printSpacingPtOverride, printShowCutLinesOverride
                )
            },
            onRequestPrintNotificationPermission = requestPrintNotificationPermission,
            onRequireWifiPrompt = { retryWifi, fallbackSystem ->
                pendingWifiPrintAction = retryWifi
                pendingWifiSystemFallbackAction = fallbackSystem
                showWifiPromptDialog = true
            },
            onFallbackSystemSpooler = { passFilter ->
                userExplicitlyChoseSystemSpooler = true
                selectedPrinterId = PrintStationManager.systemPluginBackendPrinter.id
                onLaunchSystemSpooler(passFilter)
            },
            onFeedbackBanner = { feedbackBanner = it },
            onDismiss = { showManualDuplexDialog = false }
        )
    }

    // Cancel Print Job Confirmation Dialog (stops local transfer + sends real IPP Cancel-Job to printer)
    pendingCancelJob?.let { jobToCancel ->
        PrintStationCancelJobDialog(jobToCancel, palette, { pendingCancelJob = null }, { feedbackBanner = it })
    }

    if (showAddPrinterDialog) {
        PrintStationAddPrinterOverlay(
            palette = palette, msgAddedPrinterPrefix = msgAddedPrinterPrefix,
            onPrinterAdded = { added ->
                hasUserModifiedSettings = true; userExplicitlyChoseSystemSpooler = false
                selectedPrinterId = added.id; currentRoute = PrintStationRoute.OPTIONS
            },
            onFeedbackBanner = { feedbackBanner = it },
            onDismiss = { showAddPrinterDialog = false }
        )
    }

    if (showWifiPromptDialog) {
        PrintStationWifiPromptOverlay(
            pendingWifiPrintAction = pendingWifiPrintAction,
            pendingWifiSystemFallbackAction = pendingWifiSystemFallbackAction,
            onSetUserChoseSystemSpooler = { userExplicitlyChoseSystemSpooler = it },
            onClearAndDismiss = { showWifiPromptDialog = false; pendingWifiPrintAction = null; pendingWifiSystemFallbackAction = null }
        )
    }
}

// Helper palette, controls, queue card, and dialog moved to PrintStationSubViews.kt
