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
import androidx.compose.material.icons.filled.Send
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
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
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

private data class PrintStationPalette(
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val positive: Color,
    val danger: Color,
    val pluginBadge: Color,
    val groupCardBg: Color,
    val groupBorder: Brush,
    val glassOrbBg: Color,
    val glassOrbBorder: Brush,
    val controlTrackBg: Color,
    val controlThumbBg: Color,
    val hairline: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val isDark: Boolean,
    val isLiquid: Boolean,
    val isLightTone: Boolean,
    val isPureWhite: Boolean
)

/**
 * Page Weaver In-App Print Station styled with Apple iOS 26 Liquid Glass button & layout arrangement,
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

    val printers by PrintStationManager.printers.collectAsStateWithLifecycle()
    val jobs by PrintStationManager.jobs.collectAsStateWithLifecycle()
    val isScanning by PrintStationManager.isScanning.collectAsStateWithLifecycle()
    val installedPlugins by PrintStationManager.installedPlugins.collectAsStateWithLifecycle()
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
                runCatching { PrintStationPreset.valueOf(effectiveSaved.presetId) }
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
                runCatching { PrintStationDuplexMode.valueOf(effectiveSaved.duplexEdgeName) }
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
                runCatching { SheetExportFilter.valueOf(effectiveSaved.sheetFilterName) }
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
        requestPrintNotificationPermission {
            isPreparingJob = true
            feedbackBanner = null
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
                                border = if (palette.isLiquid) BorderStroke(1.dp, palette.glassOrbBorder) else null,
                                shadowElevation = if (palette.isLiquid) 0.dp else 2.dp,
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
                                    shadowElevation = if (palette.isLiquid || LocalMaterialBlurEnabled.current) 0.dp else 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .minimumInteractiveComponentSize()
                                        .defaultMinSize(minHeight = 42.dp)
                                        .tactileSpringPress(clearInteraction, pressedScale = 0.92f)
                                        .clip(CircleShape)
                                        .then(
                                            if (palette.isLiquid || LocalMaterialBlurEnabled.current) {
                                                Modifier.android16BackdropBlur(
                                                    cornerRadius = 21.dp,
                                                    shape = CircleShape,
                                                    useBackgroundOnly = true,
                                                    isButton = true
                                                )
                                            } else Modifier
                                        )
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
                            shape = RoundedCornerShape(18.dp),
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
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr("Dismiss"),
                                    tint = palette.secondaryText,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(18.dp)
                                        .clickable { feedbackBanner = null }
                                )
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
                                if (printLayoutModeOverride != null) parts.add(printLayoutModeOverride!!.label.substringBefore(" ("))
                                if (printImpositionOrderOverride != null) parts.add(printImpositionOrderOverride!!.label)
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
                                                if (includePreviewInQuickTab) {
                                                    item(key = "ios26_preview_and_preflight") {
                                                        renderPreviewAndPreflightItems(false)
                                                    }
                                                }

                                                // Printer Card + Live Ink/Paper Telemetry & Hardware Alerts
                                                item(key = "ios26_group_printer") {
                                                    Ios26GroupedSection(palette = palette) {
                                                    Ios26DisclosureRow(
                                                        label = tr("Printer"),
                                                        value = when {
                                                            !selectedPrinter.isSystemPluginBackend -> selectedPrinter.name
                                                            userExplicitlyChoseSystemSpooler -> selectedPrinter.name
                                                            isScanning -> tr("Searching Wi-Fi...")
                                                            else -> tr("Select Printer")
                                                        },
                                                        palette = palette,
                                                        leadingIcon = if (selectedPrinter.isSystemPluginBackend) Icons.Default.Print else Icons.Default.Send,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            currentRoute = PrintStationRoute.PRINTERS
                                                        },
                                                        modifier = Modifier.testTag("ios_print_row_printer")
                                                    )

                                                    if (!selectedPrinter.isSystemPluginBackend) {
                                                        val isTlsActive = selectedPrinter.isEncrypted || selectedCaps?.isEncryptedConnection == true
                                                        val capSummary = when {
                                                            isScanningSelectedCaps -> tr("Scanning printer capabilities...")
                                                            selectedCaps != null && selectedCaps.isScanned -> {
                                                                val colorTag = if (selectedCaps.supportsColor) tr("Color") else tr("Mono only")
                                                                val duplexTag = if (selectedCaps.duplexKnownUnsupported) tr("Single-sided") else tr("Duplex")
                                                                val dpiTag = "${resolvedDraftDpi}/${resolvedNormalDpi}/${resolvedBestDpi} DPI"
                                                                "$colorTag • $duplexTag • $dpiTag"
                                                            }
                                                            else -> selectedPrinter.endpointLabel
                                                        }
                                                        Ios26InsetDivider(palette.hairline)
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                PrinterLiveStatusBadge(
                                                                    status = selectedCaps?.liveStatus ?: PrinterLiveStatus.UNKNOWN,
                                                                    positiveColor = palette.positive,
                                                                    dangerColor = palette.danger,
                                                                    secondaryText = palette.secondaryText
                                                                )

                                                                Surface(
                                                                    shape = CircleShape,
                                                                    color = if (isTlsActive) palette.positive.copy(alpha = 0.16f) else palette.controlTrackBg
                                                                ) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Default.Lock,
                                                                            contentDescription = null,
                                                                            tint = if (isTlsActive) palette.positive else palette.secondaryText,
                                                                            modifier = Modifier.size(11.dp)
                                                                        )
                                                                        Text(
                                                                            text = if (isTlsActive) tr("TLS Pin") else tr("LAN"),
                                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = if (isTlsActive) palette.positive else palette.secondaryText
                                                                        )
                                                                    }
                                                                }

                                                                Spacer(modifier = Modifier.weight(1f))

                                                                Surface(
                                                                    onClick = {
                                                                        PrintStationManager.scanPrinterCapabilitiesAsync(
                                                                            context = context,
                                                                            printer = selectedPrinter,
                                                                            forceRefresh = true
                                                                        )
                                                                    },
                                                                    enabled = !isScanningSelectedCaps,
                                                                    shape = CircleShape,
                                                                    color = palette.accentContainer,
                                                                    modifier = Modifier.testTag("print_station_rescan_caps_button")
                                                                ) {
                                                                    Box(
                                                                        contentAlignment = Alignment.Center,
                                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                                    ) {
                                                                        if (isScanningSelectedCaps) {
                                                                            CircularProgressIndicator(
                                                                                strokeWidth = 1.8.dp,
                                                                                color = palette.accent,
                                                                                modifier = Modifier.size(13.dp)
                                                                            )
                                                                        } else {
                                                                            Row(
                                                                                verticalAlignment = Alignment.CenterVertically,
                                                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                                            ) {
                                                                                Icon(
                                                                                    imageVector = Icons.Default.Refresh,
                                                                                    contentDescription = tr("Rescan Capabilities"),
                                                                                    tint = palette.accent,
                                                                                    modifier = Modifier.size(13.dp)
                                                                                )
                                                                                Text(
                                                                                    text = tr("Scan"),
                                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                                                    fontWeight = FontWeight.SemiBold,
                                                                                    color = palette.accent
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            Text(
                                                                text = capSummary,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = palette.secondaryText,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )

                                                            if (selectedCaps != null) {
                                                                PrinterSuppliesAndTraysPanel(
                                                                    capabilities = selectedCaps,
                                                                    accent = palette.accent,
                                                                    positiveColor = palette.positive,
                                                                    dangerColor = palette.danger,
                                                                    trackBg = palette.controlTrackBg,
                                                                    hairline = palette.hairline,
                                                                    primaryText = palette.primaryText,
                                                                    secondaryText = palette.secondaryText,
                                                                    isDark = palette.isDark
                                                                )
                                                            }

                                                            if (printerHardwareAlert != null) {
                                                                val alertTint = if (printerHardwareAlert.isWarningOnly) palette.accent else palette.danger
                                                                Surface(
                                                                    shape = RoundedCornerShape(14.dp),
                                                                    color = alertTint.copy(alpha = 0.13f),
                                                                    border = BorderStroke(0.8.dp, alertTint.copy(alpha = 0.35f)),
                                                                    modifier = Modifier.fillMaxWidth()
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Default.Warning,
                                                                            contentDescription = null,
                                                                            tint = alertTint,
                                                                            modifier = Modifier.size(16.dp)
                                                                        )
                                                                        Column(modifier = Modifier.weight(1f)) {
                                                                            Text(
                                                                                text = "[${printerHardwareAlert.code}] ${printerHardwareAlert.title}",
                                                                                style = MaterialTheme.typography.labelSmall,
                                                                                fontWeight = FontWeight.Bold,
                                                                                color = alertTint
                                                                            )
                                                                            Text(
                                                                                text = "${printerHardwareAlert.meaning} ${printerHardwareAlert.actionHint}",
                                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                                                color = palette.primaryText.copy(alpha = 0.85f)
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Reusable 1-Tap Print Recipes (replaces old duplicate Presets dropdown)
                                            item(key = "print_station_recipes_strip") {
                                                PrintRecipesStrip(
                                                    recipes = savedRecipes,
                                                    activeRecipeId = activeRecipeId,
                                                    onApplyRecipe = { recipe ->
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                                            duplexEdge = recipe.duplexMode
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
                                                    onRequestSaveRecipe = { showSaveRecipeDialog = true }
                                                )
                                            }

                                            // Everyday Core Controls: Copies · Quality · Color/B&W · Double-Sided / Manual Flip
                                            item(key = "ios26_group_quick_controls") {
                                                Ios26GroupedSection(palette = palette) {
                                                    // Copies Stepper
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = 56.dp)
                                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = tr("Copies"),
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            fontWeight = FontWeight.Medium,
                                                            color = palette.primaryText
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                        ) {
                                                            Text(
                                                                text = copies.toString(),
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = palette.accent
                                                            )
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = palette.controlTrackBg,
                                                                border = BorderStroke(
                                                                    width = 1.dp,
                                                                    brush = if (palette.isLiquid) palette.glassOrbBorder else Brush.linearGradient(listOf(palette.hairline, palette.hairline))
                                                                )
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    modifier = Modifier.height(38.dp)
                                                                ) {
                                                                    Box(
                                                                        contentAlignment = Alignment.Center,
                                                                        modifier = Modifier
                                                                            .width(48.dp)
                                                                            .fillMaxHeight()
                                                                            .clickable(enabled = copies > 1) {
                                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                                hasUserModifiedSettings = true
                                                                                copies = (copies - 1).coerceAtLeast(1)
                                                                            }
                                                                            .testTag("print_station_copies_minus")
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Default.Remove,
                                                                            contentDescription = tr("Decrease copies"),
                                                                            tint = if (copies > 1) palette.primaryText else palette.secondaryText.copy(alpha = 0.35f),
                                                                            modifier = Modifier.size(18.dp)
                                                                        )
                                                                    }
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .width(0.8.dp)
                                                                            .height(18.dp)
                                                                            .background(palette.hairline)
                                                                    )
                                                                    Box(
                                                                        contentAlignment = Alignment.Center,
                                                                        modifier = Modifier
                                                                            .width(48.dp)
                                                                            .fillMaxHeight()
                                                                            .clickable(enabled = copies < 99) {
                                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                                hasUserModifiedSettings = true
                                                                                copies = (copies + 1).coerceAtMost(99)
                                                                            }
                                                                            .testTag("print_station_copies_plus")
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Default.Add,
                                                                            contentDescription = tr("Increase copies"),
                                                                            tint = if (copies < 99) palette.primaryText else palette.secondaryText.copy(alpha = 0.35f),
                                                                            modifier = Modifier.size(18.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }

                                                    Ios26InsetDivider(palette.hairline)

                                                    // Print Quality (Draft / Normal / Best)
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Star,
                                                                    contentDescription = null,
                                                                    tint = palette.accent,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                                Text(
                                                                    text = tr("Print Quality"),
                                                                    style = MaterialTheme.typography.bodyLarge,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = palette.primaryText
                                                                )
                                                            }
                                                            Text(
                                                                text = "$resolvedActiveDpi DPI",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = palette.accent
                                                            )
                                                        }

                                                        Ios26SegmentedControl(
                                                            options = listOf(
                                                                PrintStationQuality.DRAFT to "${tr("Draft")} ($resolvedDraftDpi)",
                                                                PrintStationQuality.NORMAL to "${tr("Normal")} ($resolvedNormalDpi)",
                                                                PrintStationQuality.BEST to "${tr("Best")} ($resolvedBestDpi)"
                                                            ),
                                                            selected = selectedQuality,
                                                            palette = palette,
                                                            onSelect = { quality ->
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                hasUserModifiedSettings = true
                                                                selectedQuality = quality
                                                            },
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("ios_print_quality_segmented")
                                                        )
                                                    }

                                                    Ios26InsetDivider(palette.hairline)

                                                    Ios26SwitchRow(
                                                        label = tr("Black & White"),
                                                        subtitle = if (!canColor) tr("Monochrome printer (Color unavailable)") else null,
                                                        checked = isBlackAndWhite || !canColor,
                                                        enabled = canColor,
                                                        palette = palette,
                                                        onCheckedChange = {
                                                            hasUserModifiedSettings = true
                                                            isBlackAndWhite = it
                                                        },
                                                        modifier = Modifier.testTag("ios_print_switch_bw")
                                                    )

                                                    Ios26InsetDivider(palette.hairline)

                                                    Ios26SwitchRow(
                                                        label = tr("Double-Sided"),
                                                        subtitle = if (!canDoubleSided) tr("Single-sided printer • Use Guided 2-Sided below") else null,
                                                        checked = isDoubleSided && canDoubleSided,
                                                        enabled = canDoubleSided,
                                                        palette = palette,
                                                        onCheckedChange = {
                                                            hasUserModifiedSettings = true
                                                            isDoubleSided = it
                                                        },
                                                        modifier = Modifier.testTag("ios_print_switch_duplex")
                                                    )

                                                    AnimatedVisibility(
                                                        visible = isDoubleSided && canDoubleSided,
                                                        enter = expressiveSpringExpand(reducedMotion),
                                                        exit = expressiveSpringShrink(reducedMotion)
                                                    ) {
                                                        Column {
                                                            Ios26InsetDivider(palette.hairline)
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                            ) {
                                                                Text(
                                                                    text = tr("Flip"),
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    color = palette.secondaryText,
                                                                    modifier = Modifier.weight(0.38f)
                                                                )
                                                                Ios26SegmentedControl(
                                                                    options = listOf(
                                                                        PrintStationDuplexMode.LONG_EDGE to tr("Long Edge"),
                                                                        PrintStationDuplexMode.SHORT_EDGE to tr("Short Edge")
                                                                    ),
                                                                    selected = duplexEdge,
                                                                    palette = palette,
                                                                    onSelect = {
                                                                        hasUserModifiedSettings = true
                                                                        duplexEdge = it
                                                                    },
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    AnimatedVisibility(
                                                        visible = totalEffectiveSheets >= 2 && (!canDoubleSided || !isDoubleSided),
                                                        enter = expressiveSpringExpand(reducedMotion),
                                                        exit = expressiveSpringShrink(reducedMotion)
                                                    ) {
                                                        Column {
                                                            Ios26InsetDivider(palette.hairline)
                                                            Ios26DisclosureRow(
                                                                label = tr("Guided Manual 2-Sided"),
                                                                value = tr("2-Step Flip"),
                                                                palette = palette,
                                                                highlightValue = true,
                                                                onClick = {
                                                                    manualDuplexStatus = null
                                                                    showManualDuplexDialog = true
                                                                },
                                                                modifier = Modifier.testTag("ios_print_manual_duplex_row")
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // =====================================================
                                        // TAB 2: PAPER & CROP (Layout Override, Range, Media)
                                        // =====================================================
                                        PrintOptionsTab.PAPER_CROP -> {
                                            item(key = "ios26_paper_crop_hero") {
                                                Ios26GroupedSection(palette = palette) {
                                                    Ios26DisclosureRow(
                                                        label = tr("Print Crop & Layout"),
                                                        value = tr(cropLayoutSummary),
                                                        palette = palette,
                                                        leadingIcon = Icons.Default.Crop,
                                                        highlightValue = hasPrintCropOrLayoutOverride,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            currentRoute = PrintStationRoute.CROP_LAYOUT
                                                        },
                                                        modifier = Modifier.testTag("ios_print_row_crop_layout")
                                                    )
                                                }
                                            }

                                            item(key = "ios26_paper_range_media") {
                                                Ios26GroupedSection(palette = palette) {
                                                    // Sheet Range
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = tr("Page Range"),
                                                                style = MaterialTheme.typography.bodyLarge,
                                                                fontWeight = FontWeight.Medium,
                                                                color = palette.primaryText
                                                            )
                                                            Text(
                                                                text = rangeSummaryText,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = palette.accent
                                                            )
                                                        }
                                                        FlowRow(
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("ios_print_row_range")
                                                        ) {
                                                            SheetExportFilter.entries.forEach { filter ->
                                                                val count = if (totalEffectiveSheets > 0) {
                                                                    filter.resolvePageIndices(totalEffectiveSheets).size
                                                                } else 0
                                                                Ios26PillChip(
                                                                    label = "${tr(filter.label)} ($count)",
                                                                    selected = selectedFilter == filter && excludedSheetNumbers.isEmpty(),
                                                                    palette = palette,
                                                                    onClick = {
                                                                        hasUserModifiedSettings = true
                                                                        selectedFilter = filter
                                                                        excludedSheetNumbers = emptySet()
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Ios26InsetDivider(palette.hairline)

                                                    // Paper Size
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = tr("Paper Size"),
                                                                style = MaterialTheme.typography.bodyLarge,
                                                                fontWeight = FontWeight.Medium,
                                                                color = palette.primaryText
                                                            )
                                                            Text(
                                                                text = selectedPaperSize.name,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = palette.accent
                                                            )
                                                        }
                                                        FlowRow(
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("ios_print_row_paper")
                                                        ) {
                                                            PaperSize.entries.forEach { size ->
                                                                Ios26PillChip(
                                                                    label = size.name,
                                                                    selected = selectedPaperSize == size,
                                                                    palette = palette,
                                                                    onClick = {
                                                                        hasUserModifiedSettings = true
                                                                        selectedPaperSize = size
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Ios26InsetDivider(palette.hairline)

                                                    // Orientation
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = tr("Orientation"),
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            fontWeight = FontWeight.Medium,
                                                            color = palette.primaryText
                                                        )
                                                        Ios26SegmentedControl(
                                                            options = SheetOrientation.entries.map { it to tr(it.label) },
                                                            selected = selectedOrientation,
                                                            palette = palette,
                                                            onSelect = {
                                                                hasUserModifiedSettings = true
                                                                selectedOrientation = it
                                                            },
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("ios_print_row_orientation")
                                                        )
                                                    }
                                                }
                                            }

                                            // System Print Spooler + Reset Draft Settings
                                            item(key = "ios26_paper_utilities") {
                                                Ios26GroupedSection(palette = palette) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = 54.dp)
                                                            .clickable(enabled = hasActiveDocument && !isPreparingJob) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                if (hasUserModifiedSettings) {
                                                                    onSavePrintSettings(buildCurrentDraftPrintSettings())
                                                                }
                                                                requestPrintNotificationPermission {
                                                                    onLaunchSystemSpooler(selectedFilter)
                                                                }
                                                            }
                                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                                            .testTag("print_station_system_spooler_button"),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = tr("Open Android Print Spooler"),
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            fontWeight = FontWeight.Medium,
                                                            color = if (hasActiveDocument) palette.accent else palette.secondaryText.copy(alpha = 0.5f)
                                                        )
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                            contentDescription = null,
                                                            tint = palette.accent.copy(alpha = 0.65f),
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }

                                                    if (hasUserModifiedSettings && hasActiveDocument) {
                                                        Ios26InsetDivider(palette.hairline)
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .defaultMinSize(minHeight = 50.dp)
                                                                .clickable {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                                                .testTag("ios_print_reset_draft_button"),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = tr("Reset Print Overrides for Draft"),
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = palette.danger
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Default.Refresh,
                                                                contentDescription = null,
                                                                tint = palette.danger,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // =====================================================
                                        // TAB 3: QUEUE (Live Print Jobs · Reprint · Cancel)
                                        // =====================================================
                                        PrintOptionsTab.QUEUE -> {
                                            val hasClearable = jobs.any {
                                                it.status == PrintStationJobStatus.COMPLETED ||
                                                    it.status == PrintStationJobStatus.CANCELED ||
                                                    it.status == PrintStationJobStatus.FAILED
                                            }
                                            if (hasClearable) {
                                                item(key = "inline_queue_clear_row") {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = if (jobs.size == 1) {
                                                                "1 ${tr("job in history")}"
                                                            } else {
                                                                "${jobs.size} ${tr("jobs in history")}"
                                                            },
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = palette.secondaryText
                                                        )
                                                        Surface(
                                                            onClick = { PrintStationManager.clearCompletedJobs(context) },
                                                            shape = CircleShape,
                                                            color = palette.accentContainer,
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .testTag("print_station_clear_completed_button")
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.DeleteSweep,
                                                                    contentDescription = null,
                                                                    tint = palette.accent,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                                Text(
                                                                    text = tr("Clear Finished"),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = palette.accent
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (jobs.isEmpty()) {
                                                item(key = "inline_queue_empty") {
                                                    Ios26GroupedSection(palette = palette) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 24.dp, vertical = 32.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = palette.accentContainer,
                                                                modifier = Modifier.size(56.dp)
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Print,
                                                                        contentDescription = null,
                                                                        tint = palette.accent,
                                                                        modifier = Modifier.size(26.dp)
                                                                    )
                                                                }
                                                            }
                                                            Text(
                                                                text = tr("No Print Jobs Yet"),
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = palette.primaryText
                                                            )
                                                            Text(
                                                                text = tr("Tap Print above to send this document to your printer. Live progress, Cancel, and 1-tap Reprint appear here."),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = palette.secondaryText,
                                                                textAlign = TextAlign.Center
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                items(
                                                    items = jobs,
                                                    key = { "tab_job_${it.id}" },
                                                    contentType = { "print_queue_job" }
                                                ) { job ->
                                                    Ios26PrintQueueJobCard(
                                                        job = job,
                                                        selectedPrinter = selectedPrinter,
                                                        palette = palette,
                                                        onDispatch = {
                                                            fun runDispatch() {
                                                                requestPrintNotificationPermission {
                                                                    if (selectedPrinter.isSystemPluginBackend) {
                                                                        val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                                                        feedbackBanner = if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing
                                                                    } else {
                                                                        PrintStationManager.launchDispatchAsync(
                                                                            context = context,
                                                                            job = job,
                                                                            targetPrinter = selectedPrinter
                                                                        ) { res ->
                                                                            feedbackBanner = res.success to res.message
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            val needsWifiForReprint = !selectedPrinter.isSystemPluginBackend ||
                                                                (job.printerId != PrintStationManager.IN_APP_STATION_ID && !userExplicitlyChoseSystemSpooler)
                                                            if (needsWifiForReprint && !WifiTurnOnHelper.isWifiEnabled(context)) {
                                                                pendingWifiPrintAction = {
                                                                    PrintStationManager.startDiscovery(context)
                                                                    runDispatch()
                                                                }
                                                                pendingWifiSystemFallbackAction = {
                                                                    requestPrintNotificationPermission {
                                                                        val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                                                        feedbackBanner = if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing
                                                                    }
                                                                }
                                                                showWifiPromptDialog = true
                                                            } else {
                                                                runDispatch()
                                                            }
                                                        },
                                                        onSystemSpooler = {
                                                            requestPrintNotificationPermission {
                                                                val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                                                feedbackBanner = if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing
                                                            }
                                                        },
                                                        onSharePdf = {
                                                            val file = File(job.filePath)
                                                            if (file.exists()) {
                                                                PdfPrintHelper.shareOrViewPdfFile(context, file, job.title)
                                                            }
                                                        },
                                                        onCancel = { pendingCancelJob = job },
                                                        onReprint = {
                                                            fun runReprint() {
                                                                requestPrintNotificationPermission {
                                                                    PrintStationManager.reprintJob(
                                                                        context = context,
                                                                        job = job,
                                                                        fallbackPrinter = selectedPrinter
                                                                    ) { res ->
                                                                        feedbackBanner = res.success to res.message
                                                                    }
                                                                }
                                                            }
                                                            val needsWifiForReprint = !selectedPrinter.isSystemPluginBackend ||
                                                                (job.printerId != PrintStationManager.IN_APP_STATION_ID && !userExplicitlyChoseSystemSpooler)
                                                            if (needsWifiForReprint && !WifiTurnOnHelper.isWifiEnabled(context)) {
                                                                pendingWifiPrintAction = {
                                                                    PrintStationManager.startDiscovery(context)
                                                                    runReprint()
                                                                }
                                                                pendingWifiSystemFallbackAction = {
                                                                    requestPrintNotificationPermission {
                                                                        val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                                                        feedbackBanner = if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing
                                                                    }
                                                                }
                                                                showWifiPromptDialog = true
                                                            } else {
                                                                runReprint()
                                                            }
                                                        },
                                                        onResetTlsPin = {
                                                            if (job.remoteHost.isNotBlank()) {
                                                                LocalLanTlsPinStore.clearPinnedFingerprint(context, job.remoteHost)
                                                                feedbackBanner = true to "Cleared saved TLS certificate pin for ${job.remoteHost}. Tap Send to reconnect."
                                                            }
                                                        },
                                                        onDelete = { PrintStationManager.deleteJob(context, job.id) }
                                                    )
                                                }
                                            }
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
                            val systemBackend = printers.firstOrNull { it.isSystemPluginBackend }
                                ?: PrintStationManager.systemPluginBackendPrinter
                            val lanPrinters = printers.filter { !it.isSystemPluginBackend }
                            val detectedPluginsSummary = if (installedPlugins.isNotEmpty()) {
                                "${tr("Opens Android Print Menu")} • ${installedPlugins.joinToString(", ") { it.label }}"
                            } else {
                                systemBackend.endpointLabel
                            }

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                item(key = "lan_printers_section_header") {
                                    Text(
                                        text = tr("SILENT WI-FI / DIRECT PRINTERS"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = palette.secondaryText,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }

                                item(key = "lan_printers_list") {
                                    Ios26GroupedSection(palette = palette) {
                                        if (lanPrinters.isEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 58.dp)
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                if (isScanning) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        strokeWidth = 2.dp,
                                                        color = palette.accent
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Send,
                                                        contentDescription = null,
                                                        tint = palette.secondaryText,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Text(
                                                    text = if (isScanning) {
                                                        tr("Searching Wi-Fi for IPP / Network printers...")
                                                    } else {
                                                        tr("No Wi-Fi printers found yet. Ensure your printer is on the same Wi-Fi or add its IP below.")
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.secondaryText
                                                )
                                            }
                                        } else {
                                            lanPrinters.forEachIndexed { idx, printer ->
                                                val isSelected = printer.id == selectedPrinter.id
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = 62.dp)
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            hasUserModifiedSettings = true
                                                            userExplicitlyChoseSystemSpooler = false
                                                            selectedPrinterId = printer.id
                                                            currentRoute = PrintStationRoute.OPTIONS
                                                        }
                                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                                        .testTag("print_station_printer_${printer.id}"),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isSelected) palette.accentContainer else palette.controlTrackBg,
                                                        modifier = Modifier.size(38.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.Send,
                                                                contentDescription = null,
                                                                tint = if (isSelected) palette.accent else palette.secondaryText,
                                                                modifier = Modifier.size(19.dp)
                                                            )
                                                        }
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        val pCaps = printerCapabilitiesMap[printer.id]
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Text(
                                                                text = printer.name,
                                                                style = MaterialTheme.typography.bodyLarge,
                                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                                color = palette.primaryText,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f, fill = false)
                                                            )
                                                            if (printer.isEncrypted || pCaps?.isEncryptedConnection == true) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Lock,
                                                                    contentDescription = tr("TLS Encrypted"),
                                                                    tint = palette.positive,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                            }
                                                        }
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            if (pCaps != null && pCaps.isScanned) {
                                                                PrinterLiveStatusBadge(
                                                                    status = pCaps.liveStatus,
                                                                    positiveColor = palette.positive,
                                                                    dangerColor = palette.danger,
                                                                    secondaryText = palette.secondaryText,
                                                                    compact = true
                                                                )
                                                            }
                                                            Text(
                                                                text = if (pCaps != null && pCaps.isScanned) {
                                                                    val colorTxt = if (pCaps.supportsColor) "Color" else "Mono"
                                                                    val dupTxt = if (pCaps.duplexKnownUnsupported) "1-Sided" else "Duplex"
                                                                    val trayNote = pCaps.paperTrays.firstOrNull()?.let { t ->
                                                                        if (t.isEmpty) " • Paper Empty"
                                                                        else if (t.mediaLabel.isNotBlank()) " • ${t.mediaLabel}"
                                                                        else ""
                                                                    }.orEmpty()
                                                                    "$colorTxt • $dupTxt$trayNote"
                                                                } else {
                                                                    printer.endpointLabel
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = palette.secondaryText,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f, fill = false)
                                                            )
                                                        }
                                                    }
                                                    if (printer.isManual) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = tr("Remove printer"),
                                                            tint = palette.danger.copy(alpha = 0.88f),
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .size(34.dp)
                                                                .clip(CircleShape)
                                                                .clickable {
                                                                    PrintStationManager.removeManualPrinter(context, printer.id)
                                                                    if (selectedPrinterId == printer.id) {
                                                                        selectedPrinterId = printers
                                                                            .firstOrNull { !it.isSystemPluginBackend && it.id != printer.id }
                                                                            ?.id ?: PrintStationManager.IN_APP_STATION_ID
                                                                    }
                                                                }
                                                                .padding(7.dp)
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .size(24.dp)
                                                                .clip(CircleShape)
                                                                .background(palette.accent)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = tr("Selected"),
                                                                tint = palette.onAccent,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (idx < lanPrinters.lastIndex) {
                                                    Ios26InsetDivider(palette.hairline)
                                                }
                                            }
                                        }
                                        Ios26InsetDivider(palette.hairline)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 54.dp)
                                                .clickable { showAddPrinterDialog = true }
                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                                .testTag("print_station_add_printer_button"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = tr("Add Network Printer (IP / Port)"),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = palette.accent,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                item(key = "system_plugins_section_header") {
                                    Text(
                                        text = tr("ANDROID SYSTEM PRINT MENU (FALLBACK)"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = palette.secondaryText,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }

                                item(key = "system_plugins_group") {
                                    val isBackendSelected = systemBackend.id == selectedPrinter.id && userExplicitlyChoseSystemSpooler
                                    Ios26GroupedSection(palette = palette) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 64.dp)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    hasUserModifiedSettings = true
                                                    userExplicitlyChoseSystemSpooler = true
                                                    selectedPrinterId = systemBackend.id
                                                    currentRoute = PrintStationRoute.OPTIONS
                                                }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("print_station_printer_${systemBackend.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isBackendSelected) palette.accentContainer else palette.controlTrackBg,
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Print,
                                                        contentDescription = null,
                                                        tint = if (isBackendSelected) palette.accent else palette.secondaryText,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = systemBackend.name,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = if (isBackendSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = palette.primaryText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = detectedPluginsSummary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.secondaryText,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isBackendSelected) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.accent)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = tr("Selected"),
                                                        tint = palette.onAccent,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Ios26InsetDivider(palette.hairline)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 58.dp)
                                                .clickable {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Settings.ACTION_PRINT_SETTINGS).apply {
                                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            }
                                                        )
                                                    }.onFailure {
                                                        Toast.makeText(
                                                            context,
                                                            msgOpenPrintSettingsFallback,
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("print_station_system_settings_button"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Settings,
                                                contentDescription = null,
                                                tint = palette.secondaryText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tr("Manage Android Print Plugins"),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = palette.primaryText
                                                )
                                                Text(
                                                    text = if (installedPlugins.isNotEmpty()) {
                                                        "${installedPlugins.size} ${tr("installed plugins on this device")}"
                                                    } else {
                                                        tr("Configure Installed Print Services or Save as PDF")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.secondaryText
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = palette.secondaryText.copy(alpha = 0.55f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        PrintStationRoute.QUEUE -> {
                            if (jobs.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.accentContainer,
                                            modifier = Modifier.size(68.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Print,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = tr("No Print Jobs"),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primaryText
                                        )
                                        Text(
                                            text = tr("Jobs prepared in ImposePrint Print Station appear here."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.secondaryText,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = jobs,
                                        key = { it.id },
                                        contentType = { "print_queue_job" }
                                    ) { job ->
                                        Ios26PrintQueueJobCard(
                                            job = job,
                                            selectedPrinter = selectedPrinter,
                                            palette = palette,
                                            onDispatch = {
                                                fun runDispatch() {
                                                    requestPrintNotificationPermission {
                                                        if (selectedPrinter.isSystemPluginBackend) {
                                                            val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                                            feedbackBanner = if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing
                                                        } else {
                                                            PrintStationManager.launchDispatchAsync(
                                                                context = context,
                                                                job = job,
                                                                targetPrinter = selectedPrinter
                                                            ) { res ->
                                                                feedbackBanner = res.success to res.message
                                                            }
                                                        }
                                                    }
                                                }
                                                val needsWifiForReprint = !selectedPrinter.isSystemPluginBackend ||
                                                    (job.printerId != PrintStationManager.IN_APP_STATION_ID && !userExplicitlyChoseSystemSpooler)
                                                if (needsWifiForReprint && !WifiTurnOnHelper.isWifiEnabled(context)) {
                                                    pendingWifiPrintAction = {
                                                        PrintStationManager.startDiscovery(context)
                                                        runDispatch()
                                                    }
                                                    pendingWifiSystemFallbackAction = {
                                                        requestPrintNotificationPermission {
                                                            val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                                            feedbackBanner = if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing
                                                        }
                                                    }
                                                    showWifiPromptDialog = true
                                                } else {
                                                    runDispatch()
                                                }
                                            },
                                            onSystemSpooler = {
                                                requestPrintNotificationPermission {
                                                    val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                                    feedbackBanner = if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing
                                                }
                                            },
                                            onSharePdf = {
                                                val file = File(job.filePath)
                                                if (file.exists()) {
                                                    PdfPrintHelper.shareOrViewPdfFile(context, file, job.title)
                                                }
                                            },
                                            onCancel = { pendingCancelJob = job },
                                            onReprint = {
                                                fun runReprint() {
                                                    requestPrintNotificationPermission {
                                                        PrintStationManager.reprintJob(
                                                            context = context,
                                                            job = job,
                                                            fallbackPrinter = selectedPrinter
                                                        ) { res ->
                                                            feedbackBanner = res.success to res.message
                                                        }
                                                    }
                                                }
                                                val needsWifiForReprint = !selectedPrinter.isSystemPluginBackend ||
                                                    (job.printerId != PrintStationManager.IN_APP_STATION_ID && !userExplicitlyChoseSystemSpooler)
                                                if (needsWifiForReprint && !WifiTurnOnHelper.isWifiEnabled(context)) {
                                                    pendingWifiPrintAction = {
                                                        PrintStationManager.startDiscovery(context)
                                                        runReprint()
                                                    }
                                                    pendingWifiSystemFallbackAction = {
                                                        requestPrintNotificationPermission {
                                                            val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                                            feedbackBanner = if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing
                                                        }
                                                    }
                                                    showWifiPromptDialog = true
                                                } else {
                                                    runReprint()
                                                }
                                            },
                                            onResetTlsPin = {
                                                if (job.remoteHost.isNotBlank()) {
                                                    LocalLanTlsPinStore.clearPinnedFingerprint(context, job.remoteHost)
                                                    feedbackBanner = true to "Cleared saved TLS certificate pin for ${job.remoteHost}. Tap Send to reconnect."
                                                }
                                            },
                                            onDelete = { PrintStationManager.deleteJob(context, job.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Save Custom Print Recipe Dialog
    if (showSaveRecipeDialog) {
        val previewSummary = PrintRecipe(
            name = "Custom",
            copies = copies,
            quality = selectedQuality,
            colorMode = colorMode,
            duplexMode = effectiveDuplexMode,
            paperSize = selectedPaperSize,
            orientation = selectedOrientation,
            layoutMode = printLayoutModeOverride
        ).summaryTag()
        SavePrintRecipeDialog(
            summaryPreview = previewSummary,
            onSave = { recipeName ->
                val newRecipe = PrintRecipe(
                    name = recipeName,
                    copies = copies,
                    quality = selectedQuality,
                    colorMode = colorMode,
                    duplexMode = effectiveDuplexMode,
                    paperSize = selectedPaperSize,
                    orientation = selectedOrientation,
                    layoutMode = printLayoutModeOverride,
                    isBuiltIn = false
                )
                savedRecipes = PrintRecipeStore.saveCustom(context, newRecipe)
                activeRecipeId = newRecipe.id
                showSaveRecipeDialog = false
                feedbackBanner = true to "${com.example.util.LocaleHelper.translate("Saved recipe")}: $recipeName"
            },
            onDismiss = { showSaveRecipeDialog = false }
        )
    }

    // Guided Manual Duplex 2-Step Wizard Dialog (ideal for simplex Wi-Fi printers)
    if (showManualDuplexDialog) {
        fun dispatchManualDuplexPass(passFilter: SheetExportFilter, reverseOrder: Boolean, label: String) {
            if (isManualDuplexPrinting) return
            val effectivePrinter = if (selectedPrinter.isSystemPluginBackend && !userExplicitlyChoseSystemSpooler) {
                printers.firstOrNull { !it.isSystemPluginBackend } ?: selectedPrinter
            } else {
                selectedPrinter
            }
            val selectedSheetsForPass = activeOneBasedSheets.filter { sheetNum ->
                when (passFilter) {
                    SheetExportFilter.FRONT_ONLY -> sheetNum % 2 == 1
                    SheetExportFilter.BACK_ONLY, SheetExportFilter.REVERSE_BACK_ONLY -> sheetNum % 2 == 0
                    else -> true
                }
            }.let { list -> if (reverseOrder) list.reversed() else list }

            if (selectedSheetsForPass.isEmpty()) {
                manualDuplexStatus = com.example.util.LocaleHelper.translate("No sheets in this pass.")
                return
            }

            if (!effectivePrinter.isSystemPluginBackend && !WifiTurnOnHelper.isWifiEnabled(context)) {
                pendingWifiPrintAction = {
                    PrintStationManager.startDiscovery(context)
                    dispatchManualDuplexPass(passFilter, reverseOrder, label)
                }
                pendingWifiSystemFallbackAction = {
                    userExplicitlyChoseSystemSpooler = true
                    selectedPrinterId = PrintStationManager.systemPluginBackendPrinter.id
                    onLaunchSystemSpooler(passFilter)
                }
                showWifiPromptDialog = true
                return
            }

            requestPrintNotificationPermission {
                isManualDuplexPrinting = true
                manualDuplexStatus = "${com.example.util.LocaleHelper.translate("Preparing")} $label..."
                coroutineScope.launch {
                    try {
                        val pdfFile = onPrepareSpoolPdf(
                            SheetExportFilter.ALL,
                            colorMode,
                            selectedSheetsForPass,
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
                            manualDuplexStatus = msgRenderFailed
                        } else {
                            val job = withContext(Dispatchers.IO) {
                                PrintStationManager.enqueueFromFile(
                                    context = context,
                                    sourcePdfFile = pdfFile,
                                    title = "${documentName.ifBlank { "Document" }} ($label)",
                                    printer = effectivePrinter,
                                    source = if (effectivePrinter.isSystemPluginBackend) PrintStationJobSource.SYSTEM_PLUGIN else PrintStationJobSource.IN_APP,
                                    copies = copies,
                                    colorMode = colorMode,
                                    duplexMode = PrintStationDuplexMode.SIMPLEX,
                                    quality = selectedQuality,
                                    sheetFilter = passFilter,
                                    paperSize = selectedPaperSize,
                                    orientation = selectedOrientation,
                                    pageCountHint = selectedSheetsForPass.size
                                )
                            }
                            if (job == null) {
                                manualDuplexStatus = msgStageFailed
                            } else if (effectivePrinter.isSystemPluginBackend) {
                                val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                manualDuplexStatus = if (ok) "$label: $msgOpenedSpooler" else msgSpoolFileMissing
                            } else {
                                PrintStationManager.launchDispatchAsync(
                                    context = context,
                                    job = job,
                                    targetPrinter = effectivePrinter
                                ) { res ->
                                    manualDuplexStatus = "$label: ${res.message}"
                                    feedbackBanner = res.success to res.message
                                }
                                manualDuplexStatus = "$label ${com.example.util.LocaleHelper.translate("sent to")} ${effectivePrinter.name}"
                            }
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (t: Throwable) {
                        manualDuplexStatus = t.localizedMessage ?: msgRenderFailed
                    } finally {
                        isManualDuplexPrinting = false
                    }
                }
            }
        }

        GuidedManualDuplexDialog(
            printerName = selectedPrinter.name,
            totalSheets = activeOneBasedSheets.size.coerceAtLeast(totalEffectiveSheets),
            initialShortEdgeFlip = previewConfig.impositionOrder == ImpositionOrder.BOOKLET || duplexEdge == PrintStationDuplexMode.SHORT_EDGE,
            isPrintingStep = isManualDuplexPrinting,
            stepStatusMessage = manualDuplexStatus,
            onPrintFrontPass = { _ ->
                dispatchManualDuplexPass(SheetExportFilter.FRONT_ONLY, false, com.example.util.LocaleHelper.translate("Front Sides"))
            },
            onPrintBackPass = { _, reverseBack ->
                val filter = if (reverseBack) SheetExportFilter.REVERSE_BACK_ONLY else SheetExportFilter.BACK_ONLY
                dispatchManualDuplexPass(filter, reverseBack, com.example.util.LocaleHelper.translate("Back Sides"))
            },
            onDismiss = { showManualDuplexDialog = false }
        )
    }

    // Cancel Print Job Confirmation Dialog (stops local transfer + sends real IPP Cancel-Job to printer)
    pendingCancelJob?.let { jobToCancel ->
        ExpressiveAlertDialog(
            onDismissRequest = { pendingCancelJob = null },
            cornerRadius = 26.dp,
            title = {
                Text(
                    text = tr("Cancel Print Job?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (jobToCancel.remoteJobId > 0) {
                        "${tr("Stop printing")} \"${jobToCancel.title}\" ${tr("on")} ${jobToCancel.printerName} (IPP Job #${jobToCancel.remoteJobId})?"
                    } else {
                        "${tr("Cancel")} \"${jobToCancel.title}\" ${tr("from the Print Queue")}?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingCancelJob = null
                        PrintStationManager.cancelJob(context, jobToCancel.id) { ok, msg ->
                            feedbackBanner = ok to msg
                        }
                    },
                    modifier = Modifier.testTag("print_queue_confirm_cancel_button")
                ) {
                    Text(
                        text = tr("Cancel Print"),
                        color = palette.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingCancelJob = null },
                    modifier = Modifier.testTag("print_queue_keep_printing_button")
                ) {
                    Text(tr("Keep Printing"))
                }
            }
        )
    }

    if (showAddPrinterDialog) {
        AddManualPrinterDialog(
            palette = palette,
            onAdd = { name, host, port, protocol, resourcePath ->
                val added = PrintStationManager.addManualPrinter(
                    context = context,
                    name = name,
                    host = host,
                    port = port,
                    protocol = protocol,
                    resourcePath = resourcePath
                )
                if (added != null) {
                    hasUserModifiedSettings = true
                    userExplicitlyChoseSystemSpooler = false
                    selectedPrinterId = added.id
                    feedbackBanner = true to "$msgAddedPrinterPrefix: ${added.name}"
                    currentRoute = PrintStationRoute.OPTIONS
                }
                showAddPrinterDialog = false
            },
            onDismiss = { showAddPrinterDialog = false }
        )
    }

    if (showWifiPromptDialog) {
        val fallbackAction = pendingWifiSystemFallbackAction
        WifiRequiredPromptDialog(
            purpose = WifiPromptPurpose.PRINT,
            secondaryActionLabel = if (fallbackAction != null) tr("Save as PDF / System Print") else null,
            onSecondaryAction = if (fallbackAction != null) {
                {
                    userExplicitlyChoseSystemSpooler = true
                    showWifiPromptDialog = false
                    pendingWifiPrintAction = null
                    pendingWifiSystemFallbackAction = null
                    fallbackAction()
                }
            } else {
                null
            },
            onWifiEnabled = {
                val action = pendingWifiPrintAction
                showWifiPromptDialog = false
                pendingWifiPrintAction = null
                pendingWifiSystemFallbackAction = null
                userExplicitlyChoseSystemSpooler = false
                PrintStationManager.startDiscovery(context)
                action?.invoke()
            },
            onDismiss = {
                showWifiPromptDialog = false
                pendingWifiPrintAction = null
                pendingWifiSystemFallbackAction = null
            }
        )
    }
}

@Composable
private fun rememberPrintStationPalette(): PrintStationPalette {
    val scheme = MaterialTheme.colorScheme
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val isDark = if (isLiquid) !isLightTone else scheme.background.luminance() < 0.45f
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    val accent = scheme.primary.ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val onAccent = accent.bestContrastingForeground(scheme.onPrimary)
    val accentContainer = if (isLiquid) accent.copy(alpha = if (isDark) 0.24f else 0.14f) else scheme.primaryContainer
    val positive = (if (isDark) colorful.emerald else Color(0xFF047857))
        .ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val danger = scheme.error.ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val pluginBadge = scheme.tertiary.ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)

    // 100% opaque tonal M3 Expressive / Full Dark / Full Light surfaces; glass ONLY in Liquid Glass mode
    val groupCardBg = com.example.ui.theme.themedSettingsCardColor()
    val solidBorderColor = com.example.ui.theme.themedSettingsBorderColor()
    val groupBorder = if (isLiquid) {
        specularRim
    } else {
        Brush.linearGradient(listOf(solidBorderColor, solidBorderColor))
    }
    val glassOrbBg = com.example.ui.theme.themedSettingsSubCardColor()
    val glassOrbBorder = if (isLiquid) {
        specularRim
    } else {
        Brush.linearGradient(listOf(solidBorderColor, solidBorderColor))
    }
    val controlTrackBg = com.example.ui.theme.themedSettingsSubCardColor()
    val controlThumbBg = when {
        isLiquid && isLightTone -> Color.White.copy(alpha = 0.88f)
        isLiquid -> accent.copy(alpha = 0.30f)
        isPureWhite -> Color.White
        else -> scheme.surfaceContainerLowest
    }
    val hairline = com.example.ui.theme.themedSettingsBorderColor()
    val primaryText = if (isLiquid && !isLightTone) Color.White else scheme.onSurface
    val secondaryText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else scheme.onSurfaceVariant

    return PrintStationPalette(
        accent = accent,
        onAccent = onAccent,
        accentContainer = accentContainer,
        positive = positive,
        danger = danger,
        pluginBadge = pluginBadge,
        groupCardBg = groupCardBg,
        groupBorder = groupBorder,
        glassOrbBg = glassOrbBg,
        glassOrbBorder = glassOrbBorder,
        controlTrackBg = controlTrackBg,
        controlThumbBg = controlThumbBg,
        hairline = hairline,
        primaryText = primaryText,
        secondaryText = secondaryText,
        isDark = isDark,
        isLiquid = isLiquid,
        isLightTone = isLightTone,
        isPureWhite = isPureWhite
    )
}

@Composable
private fun Ios26GlassIconOrb(
    icon: ImageVector,
    contentDescription: String,
    palette: PrintStationPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    tint: Color = palette.primaryText
) {
    if (isLoading) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.size(48.dp)
        ) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = palette.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    } else {
        // Uses Page Weaver's canonical StudioCircleActionButton:
        // 100% opaque M3 Expressive morphing button by default, frosted glass orb ONLY in Liquid Glass mode.
        StudioCircleActionButton(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            tint = tint,
            size = 44.dp,
            iconSize = 20.dp,
            modifier = modifier
        )
    }
}

@Composable
private fun Ios26PrimaryPrintPill(
    label: String,
    enabled: Boolean,
    isLoading: Boolean,
    palette: PrintStationPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = if (enabled) palette.accent else palette.controlTrackBg
    val fgColor = if (enabled) palette.onAccent else palette.secondaryText.copy(alpha = 0.62f)
    val borderStroke = if (palette.isLiquid) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (enabled) 0.45f else 0.14f),
                    bgColor.copy(alpha = 0.25f)
                )
            )
        )
    } else if (!enabled) {
        BorderStroke(1.dp, palette.hairline)
    } else {
        null
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = bgColor,
        border = borderStroke,
        shadowElevation = if (enabled && !palette.isLiquid) 3.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .tactileSpringPress(
                interactionSource = interactionSource,
                enabled = enabled,
                pressedScale = 0.92f
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = fgColor,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Print,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}

@Composable
private fun Ios26SheetLiveCanvas(
    sheet: ComposedSheet,
    config: SheetConfig,
    isMonochrome: Boolean,
    modifier: Modifier = Modifier
) {
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    Box(modifier = modifier.background(Color.White)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w > 2f && h > 2f && sheet.sheetWidth > 0f && sheet.sheetHeight > 0f) {
                val scaleX = w / sheet.sheetWidth
                val scaleY = h / sheet.sheetHeight
                val scale = minOf(scaleX, scaleY)
                val offsetX = (w - sheet.sheetWidth * scale) / 2f
                val offsetY = (h - sheet.sheetHeight * scale) / 2f
                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.translate(offsetX, offsetY)
                PdfExporter.drawSheetToCanvas(
                    canvas = drawContext.canvas.nativeCanvas,
                    sheet = sheet,
                    config = config,
                    scale = scale,
                    isExport = false
                )
                drawContext.canvas.nativeCanvas.restore()
                if (isMonochrome) {
                    drawRect(
                        color = Color(0xFF1F2937).copy(alpha = 0.04f),
                        colorFilter = grayscaleFilter
                    )
                }
            }
        }
    }
}

@Composable
private fun Ios26GroupedSection(
    palette: PrintStationPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    // Delegates directly to Page Weaver's canonical StudioGlassCard:
    // 100% opaque tonal M3 Expressive / Full Dark / Full Light cards normally,
    // and authentic Liquid Glass frosted refraction strictly when Liquid Glass mode is enabled.
    StudioGlassCard(
        cornerRadius = 24.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun Ios26InsetDivider(color: Color) {
    HorizontalDivider(
        thickness = 0.6.dp,
        color = color,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun Ios26DisclosureRow(
    label: String,
    value: String,
    palette: PrintStationPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    highlightValue: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (leadingIcon != null) {
            Surface(
                shape = CircleShape,
                color = palette.accentContainer,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlightValue) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlightValue) palette.accent else palette.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 200.dp)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.secondaryText.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun Ios26SwitchRow(
    label: String,
    checked: Boolean,
    palette: PrintStationPalette,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    subtitle: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .alpha(if (enabled) 1f else 0.56f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = palette.primaryText
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                checkedBorderColor = palette.accent,
                uncheckedThumbColor = palette.primaryText.copy(alpha = 0.85f),
                uncheckedTrackColor = palette.controlTrackBg,
                uncheckedBorderColor = palette.hairline
            )
        )
    }
}

@Composable
private fun <T> Ios26SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    palette: PrintStationPalette,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val isGlassBlur = palette.isLiquid || LocalMaterialBlurEnabled.current
    Surface(
        shape = CircleShape,
        color = palette.controlTrackBg,
        border = BorderStroke(0.8.dp, palette.hairline),
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (isGlassBlur) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 22.dp,
                        shape = CircleShape,
                        useBackgroundOnly = true
                    )
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val segInteraction = remember { MutableInteractionSource() }
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) palette.controlThumbBg else Color.Transparent,
                    border = if (isSelected) BorderStroke(0.9.dp, palette.glassOrbBorder) else null,
                    shadowElevation = if (isSelected && !palette.isDark && !isGlassBlur) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minHeight = 36.dp)
                        .tactileSpringPress(
                            interactionSource = segInteraction,
                            pressedScale = 0.93f
                        )
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = segInteraction,
                            indication = null
                        ) { onSelect(value) }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) palette.accent else palette.primaryText.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Ios26PillChip(
    label: String,
    selected: Boolean,
    palette: PrintStationPalette,
    onClick: () -> Unit
) {
    val chipInteraction = remember { MutableInteractionSource() }
    val isGlassBlur = palette.isLiquid || LocalMaterialBlurEnabled.current
    Surface(
        shape = CircleShape,
        color = if (selected) palette.accentContainer else palette.controlTrackBg,
        border = if (selected) BorderStroke(1.2.dp, palette.accent) else BorderStroke(0.7.dp, palette.hairline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 38.dp)
            .tactileSpringPress(
                interactionSource = chipInteraction,
                pressedScale = 0.92f
            )
            .clip(CircleShape)
            .then(
                if (!selected && isGlassBlur) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 19.dp,
                        shape = CircleShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else Modifier
            )
            .clickable(
                interactionSource = chipInteraction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.accent else palette.primaryText,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ios26PrintQueueJobCard(
    job: PrintStationJob,
    selectedPrinter: PrintStationPrinter,
    palette: PrintStationPalette,
    onDispatch: () -> Unit,
    onSystemSpooler: () -> Unit,
    onSharePdf: () -> Unit,
    onCancel: () -> Unit,
    onReprint: () -> Unit,
    onResetTlsPin: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (job.status) {
        PrintStationJobStatus.QUEUED -> palette.accent
        PrintStationJobStatus.PRINTING -> palette.accent
        PrintStationJobStatus.COMPLETED -> palette.positive
        PrintStationJobStatus.FAILED -> palette.danger
        PrintStationJobStatus.CANCELED -> palette.secondaryText
    }
    val animatedProgress by animateFloatAsState(
        targetValue = job.progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 380f),
        label = "ios26_job_progress_${job.id}"
    )
    val timeText = remember(job.createdAtMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(job.createdAtMs))
    }
    val sizeKb = remember(job.fileSizeBytes) {
        if (job.fileSizeBytes >= 1024 * 1024) {
            String.format(Locale.US, "%.1f MB", job.fileSizeBytes / (1024f * 1024f))
        } else {
            "${(job.fileSizeBytes / 1024L).coerceAtLeast(1L)} KB"
        }
    }
    val canRemoteCancel = job.remoteJobId > 0 && job.remoteHost.isNotBlank() &&
        (job.status == PrintStationJobStatus.PRINTING || job.status == PrintStationJobStatus.COMPLETED)

    Ios26GroupedSection(palette = palette) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${job.printerName} • ${job.pageCount}p × ${job.copies} • ${job.quality.shortLabel} • $sizeKb • $timeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (job.errorCode.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = palette.danger.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = job.errorCode,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = palette.danger,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (job.source == PrintStationJobSource.SYSTEM_PLUGIN) {
                    Surface(
                        shape = CircleShape,
                        color = palette.pluginBadge.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = tr("Plugin"),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = palette.pluginBadge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = tr(job.status.label),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = job.statusDetail,
                style = MaterialTheme.typography.bodySmall,
                color = if (job.status == PrintStationJobStatus.FAILED) palette.danger else palette.secondaryText
            )

            if (job.status == PrintStationJobStatus.PRINTING) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = palette.accent,
                    trackColor = palette.controlTrackBg
                )
            }
        }

        Ios26InsetDivider(palette.hairline)

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (job.status == PrintStationJobStatus.PRINTING || job.status == PrintStationJobStatus.QUEUED) {
                Ios26QueueActionPill(
                    label = if (job.status == PrintStationJobStatus.PRINTING) tr("Cancel Printing") else tr("Cancel Job"),
                    textColor = palette.danger,
                    bgColor = palette.danger.copy(alpha = 0.12f),
                    onClick = onCancel
                )
            }
            if (job.status != PrintStationJobStatus.PRINTING) {
                if (canRemoteCancel) {
                    Ios26QueueActionPill(
                        label = tr("Cancel on Printer"),
                        textColor = palette.danger,
                        bgColor = palette.danger.copy(alpha = 0.12f),
                        onClick = onCancel
                    )
                }
                if ((job.errorCode == "TLS-PIN" || job.errorCode == "TLS Handshake Error") && job.remoteHost.isNotBlank()) {
                    Ios26QueueActionPill(
                        label = tr("Reset TLS Pin"),
                        textColor = palette.accent,
                        bgColor = palette.accentContainer,
                        icon = Icons.Default.Lock,
                        onClick = onResetTlsPin
                    )
                }
                if (job.status == PrintStationJobStatus.COMPLETED ||
                    job.status == PrintStationJobStatus.CANCELED ||
                    job.status == PrintStationJobStatus.FAILED
                ) {
                    Ios26QueueActionPill(
                        label = tr("Reprint"),
                        textColor = palette.onAccent,
                        bgColor = palette.accent,
                        icon = Icons.Default.Refresh,
                        onClick = onReprint
                    )
                } else if (!selectedPrinter.isSystemPluginBackend) {
                    Ios26QueueActionPill(
                        label = "${tr("Send to")} ${selectedPrinter.name}",
                        textColor = palette.onAccent,
                        bgColor = palette.accent,
                        onClick = onDispatch
                    )
                }
                Ios26QueueActionPill(
                    label = tr("Print via Plugin"),
                    textColor = palette.accent,
                    bgColor = palette.accentContainer,
                    onClick = onSystemSpooler
                )
                Ios26QueueActionPill(
                    label = tr("Share"),
                    textColor = palette.primaryText,
                    bgColor = palette.controlTrackBg,
                    icon = Icons.Default.Share,
                    onClick = onSharePdf
                )
                Ios26QueueActionPill(
                    label = tr("Delete"),
                    textColor = palette.danger,
                    bgColor = palette.danger.copy(alpha = 0.12f),
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun Ios26QueueActionPill(
    label: String,
    textColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val pillInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = pillInteraction,
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 36.dp)
            .widthIn(max = 220.dp)
            .tactileSpringPress(
                interactionSource = pillInteraction,
                pressedScale = 0.92f
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddManualPrinterDialog(
    palette: PrintStationPalette,
    onAdd: (name: String, host: String, port: Int, protocol: PrintStationProtocol, resourcePath: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var protocol by remember { mutableStateOf(PrintStationProtocol.IPP) }
    var portText by remember { mutableStateOf("631") }
    var resourcePath by remember { mutableStateOf("/ipp/print") }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        cornerRadius = 26.dp,
        title = { Text(tr("Add Network Printer"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Ios26SegmentedControl(
                    options = listOf(
                        PrintStationProtocol.IPP to "IPP (:631)",
                        PrintStationProtocol.IPPS to "IPPS (:443)",
                        PrintStationProtocol.RAW_9100 to "Raw (:9100)"
                    ),
                    selected = protocol,
                    palette = palette,
                    onSelect = {
                        protocol = it
                        portText = it.defaultPort.toString()
                    }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Printer Name")) },
                    placeholder = { Text("Office LaserJet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text(tr("IP Address or Hostname")) },
                    placeholder = { Text("192.168.1.50") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text(tr("Port")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (protocol == PrintStationProtocol.IPP || protocol == PrintStationProtocol.IPPS) {
                    OutlinedTextField(
                        value = resourcePath,
                        onValueChange = { resourcePath = it },
                        label = { Text(tr("IPP Resource Path")) },
                        placeholder = { Text("/ipp/print") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: protocol.defaultPort
                    onAdd(name, host, port, protocol, resourcePath)
                },
                enabled = host.isNotBlank()
            ) {
                Text(tr("Add"), color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel"))
            }
        }
    )
}

private fun formatCompactRangeSummary(sortedOneBased: List<Int>): String {
    if (sortedOneBased.isEmpty()) return "None"
    val ranges = mutableListOf<String>()
    var start = sortedOneBased.first()
    var prev = start
    for (i in 1 until sortedOneBased.size) {
        val curr = sortedOneBased[i]
        if (curr == prev + 1) {
            prev = curr
        } else {
            ranges.add(if (start == prev) "$start" else "$start–$prev")
            start = curr
            prev = curr
        }
    }
    ranges.add(if (start == prev) "$start" else "$start–$prev")
    val joined = ranges.take(4).joinToString(", ")
    return if (ranges.size > 4) "Sheets $joined…" else "Sheets $joined"
}
