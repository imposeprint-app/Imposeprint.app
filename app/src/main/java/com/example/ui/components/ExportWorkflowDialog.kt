package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.zIndex
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.liquidFrostedPanel
import com.example.model.ComposedSheet
import com.example.model.ExportFormat
import com.example.model.ExportImageColorMode
import com.example.model.ExportOptions
import com.example.model.HtmlExportTheme
import com.example.model.OfficeExportMode
import com.example.model.PaginationStyle
import com.example.model.PdfOptimizationPreset
import com.example.model.PptxSlideAspect
import com.example.model.SheetConfig
import com.example.model.SheetSelectionMode
import com.example.model.WatermarkPosition
import com.example.ui.theme.ExpressiveButtonGroup
import com.example.ui.theme.ExpressiveMorphButton
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.LocalIsCustomTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeCardContainer
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedDialogContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.MultiFormatExporter
import com.example.util.PdfExporter
import com.example.util.SheetExportFilter
import com.example.util.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportWorkflowDialog(
    suggestedFileName: String,
    divisionMethod: String,
    pageCount: Int,
    sheetCount: Int,
    config: SheetConfig,
    isExporting: Boolean,
    exportError: String?,
    composedSheets: List<ComposedSheet> = emptyList(),
    onQuickSaveToDevice: (String, SheetExportFilter, ExportOptions, SheetConfig) -> Unit,
    onSaveToDevice: (String, SheetExportFilter, ExportOptions, SheetConfig) -> Unit,
    onShare: (String, SheetExportFilter, ExportOptions, SheetConfig) -> Unit,
    onPrint: (String, SheetExportFilter, ExportOptions, SheetConfig) -> Unit,
    onSaveToDrafts: () -> Unit,
    onOpenSavingsReport: () -> Unit,
    onOpenBleedMarksConfig: () -> Unit = {},
    onOpenMetadataSettings: () -> Unit = {},
    onUpdateConfig: (SheetConfig) -> Unit = {},
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var exportFileName by remember(suggestedFileName) {
        mutableStateOf(ExportFormat.stripKnownExtension(suggestedFileName))
    }
    var selectedFormat by remember { mutableStateOf(ExportFormat.PDF) }
    var imageQuality by remember { mutableIntStateOf(92) }
    var sheetSelectionMode by remember { mutableStateOf(SheetSelectionMode.ALL_SHEETS) }
    var sheetRangeSpec by remember { mutableStateOf("") }
    var imageColorMode by remember { mutableStateOf(ExportImageColorMode.ORIGINAL) }
    var pdfOptimizationPreset by remember { mutableStateOf(PdfOptimizationPreset.FEATHERLIGHT_CLEAR) }
    var officeExportMode by remember { mutableStateOf(OfficeExportMode.SMART_HYBRID) }
    var pptxSlideAspect by remember { mutableStateOf(PptxSlideAspect.WIDESCREEN_16_9) }
    var includeComments by remember { mutableStateOf(true) }
    var includeSpeakerNotes by remember { mutableStateOf(true) }
    var insertPageBreaks by remember { mutableStateOf(true) }
    var htmlTheme by remember { mutableStateOf(HtmlExportTheme.AUTO) }
    var embedHtmlVisuals by remember { mutableStateOf(true) }
    var includePageHeaders by remember { mutableStateOf(true) }
    var includeOcrDiagnostics by remember { mutableStateOf(false) }
    var appendDateStamp by remember { mutableStateOf(false) }
    var highResolutionPdf by remember { mutableStateOf(false) }
    var is3DPreviewMode by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(SheetExportFilter.ALL) }
    var previewSheetIndex by remember { mutableIntStateOf(0) }
    var showFullscreenViewer by remember { mutableStateOf(false) }
    var previewWithMarks by remember(config.showCutLines) { mutableStateOf(config.showCutLines) }
    var showBleedAndSafeGuides by remember(config.showBleedGuide, config.showSafeZoneGuide) {
        mutableStateOf(config.showBleedGuide || config.showSafeZoneGuide)
    }
    var showSheetPageNumbers by remember(config.showSheetPageNumbers) { mutableStateOf(config.showSheetPageNumbers) }
    var showPrinterSlug by remember(config.showPrinterSlug) { mutableStateOf(config.showPrinterSlug) }
    var cmykSimulationMode by remember(config.cmykSimulationMode) { mutableStateOf(config.cmykSimulationMode) }
    var showBatesNumbering by remember(config.showBatesNumbering) { mutableStateOf(config.showBatesNumbering) }
    var paginationStyle by remember(config.paginationStyle) { mutableStateOf(config.paginationStyle) }
    var isSimulatingTrimCut by remember { mutableStateOf(false) }

    val filteredSheets = remember(composedSheets, selectedFilter) {
        PdfExporter.filterSheets(composedSheets, selectedFilter)
    }

    val activeSheetCount = filteredSheets.size
    LaunchedEffect(activeSheetCount) {
        if (activeSheetCount <= 1 && sheetSelectionMode != SheetSelectionMode.ALL_SHEETS) {
            sheetSelectionMode = SheetSelectionMode.ALL_SHEETS
        }
    }
    val safePreviewIndex = if (activeSheetCount > 0) previewSheetIndex.coerceIn(0, activeSheetCount - 1) else 0
    val activeSheet = filteredSheets.getOrNull(safePreviewIndex)
    val currentExportOptions = remember(
        selectedFormat, imageQuality, sheetSelectionMode, sheetRangeSpec, safePreviewIndex,
        highResolutionPdf, pdfOptimizationPreset, imageColorMode, officeExportMode,
        pptxSlideAspect, includeComments, includeSpeakerNotes, insertPageBreaks,
        htmlTheme, embedHtmlVisuals, includePageHeaders, includeOcrDiagnostics, appendDateStamp
    ) {
        ExportOptions.forQuality(
            format = selectedFormat,
            quality = imageQuality,
            singleSheetOnly = sheetSelectionMode == SheetSelectionMode.CURRENT_SHEET,
            selectedSheetIndex = safePreviewIndex,
            highResolutionPdf = highResolutionPdf,
            pdfOptimizationPreset = pdfOptimizationPreset,
            officeExportMode = officeExportMode,
            sheetSelectionMode = sheetSelectionMode,
            sheetRangeSpec = sheetRangeSpec,
            imageColorMode = imageColorMode,
            pptxSlideAspect = pptxSlideAspect,
            includeComments = includeComments,
            includeSpeakerNotes = includeSpeakerNotes,
            insertPageBreaks = insertPageBreaks,
            htmlTheme = htmlTheme,
            embedHtmlVisuals = embedHtmlVisuals,
            includePageHeaders = includePageHeaders,
            includeOcrDiagnostics = includeOcrDiagnostics,
            appendDateStamp = appendDateStamp
        )
    }
    val exportTargetSheets = remember(composedSheets, selectedFilter, currentExportOptions) {
        MultiFormatExporter.resolveTargetSheets(composedSheets, selectedFilter, currentExportOptions)
    }
    val exportSheetCount = exportTargetSheets.size
    val safExtensionLabel = ".${selectedFormat.resolveOutputExtension(exportSheetCount, currentExportOptions.singleSheetOnly)}"
    val displayExtensionLabel = safExtensionLabel
    val initialSuggestedBase = remember(suggestedFileName) {
        ExportFormat.stripKnownExtension(suggestedFileName).trim().ifBlank { "ImposePrint_Document" }
    }
    val safeBaseFileName = ExportFormat.stripKnownExtension(exportFileName).trim().ifBlank { "ImposePrint_Document" }

    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isCustomTheme = LocalIsCustomTheme.current
    val colorful = LocalThemeColorfulPalette.current

    // Hoisted Export Prepress State (shared between main studio and fullscreen proof viewer)
    var watermarkPreset by remember { mutableStateOf(config.watermarkText) }
    var watermarkPosition by remember(config.watermarkPosition) { mutableStateOf(config.watermarkPosition) }
    var watermarkOpacity by remember(config.watermarkOpacity) { mutableFloatStateOf(config.watermarkOpacity.coerceIn(0.10f, 0.60f)) }
    var paperGsm by remember { mutableIntStateOf(config.paperStockGsm) }
    var creepAdjustedInDialog by remember { mutableStateOf(false) }
    var showPrepressBar by remember { mutableStateOf(false) }
    var portraitExportTab by remember { mutableIntStateOf(0) } // 0 = Sheet Preview, 1 = Format & Prepress
    var enablePassword by remember { mutableStateOf(config.pdfPassword.isNotBlank()) }
    var pdfPasswordText by remember { mutableStateOf(config.pdfPassword) }
    var sanitizeMetadata by remember(config.sanitizeMetadata) { mutableStateOf(config.sanitizeMetadata) }
    var isEcoTonerMode by remember { mutableStateOf(config.isEcoMode) }
    var duplexOffsetXMm by remember { mutableFloatStateOf(config.duplexBackOffsetXMm) }
    var duplexOffsetYMm by remember { mutableFloatStateOf(config.duplexBackOffsetYMm) }
    var qrStampText by remember { mutableStateOf(config.qrStampText) }
    var signatureStampText by remember { mutableStateOf(config.signatureStampText) }

    val activePrepressCount = remember(
        watermarkPreset, isEcoTonerMode, enablePassword, pdfPasswordText, sanitizeMetadata,
        qrStampText, signatureStampText, duplexOffsetXMm, duplexOffsetYMm, paperGsm,
        previewWithMarks, showBleedAndSafeGuides, showSheetPageNumbers, showPrinterSlug,
        cmykSimulationMode, showBatesNumbering, paginationStyle
    ) {
        var count = 0
        if (watermarkPreset.isNotBlank()) count++
        if (isEcoTonerMode) count++
        if (enablePassword && pdfPasswordText.isNotBlank()) count++
        if (sanitizeMetadata) count++
        if (qrStampText.isNotBlank()) count++
        if (signatureStampText.isNotBlank()) count++
        if (duplexOffsetXMm != 0f || duplexOffsetYMm != 0f) count++
        if (paperGsm != 80) count++
        if (previewWithMarks || showBleedAndSafeGuides || showPrinterSlug || showSheetPageNumbers || showBatesNumbering || cmykSimulationMode || paginationStyle != PaginationStyle.NONE) count++
        count
    }

    val calculatedSpineMm = ((pageCount / 2f) * (paperGsm / 800f)).coerceAtLeast(0.1f)
    val calculatedCreepPt = calculatedSpineMm * 0.72f
    val estimatedInkPercent = remember(exportTargetSheets, isEcoTonerMode) {
        PdfExporter.estimateInkCoveragePercent(exportTargetSheets, isEcoTonerMode)
    }

    val effectiveExportConfig = remember(
        config, watermarkPreset, watermarkPosition, watermarkOpacity,
        paperGsm, calculatedCreepPt, creepAdjustedInDialog,
        enablePassword, pdfPasswordText, sanitizeMetadata, isEcoTonerMode,
        duplexOffsetXMm, duplexOffsetYMm, qrStampText, signatureStampText,
        safeBaseFileName, initialSuggestedBase,
        previewWithMarks, showBleedAndSafeGuides, showSheetPageNumbers, showPrinterSlug,
        cmykSimulationMode, showBatesNumbering, paginationStyle
    ) {
        val resolvedTitle = when {
            config.documentTitle.isBlank() ||
                config.documentTitle == "Untitled Document" ||
                config.documentTitle == initialSuggestedBase -> safeBaseFileName
            else -> config.documentTitle
        }
        val effectiveBleedPt = if (showBleedAndSafeGuides && config.bleedPt <= 0f) 8.5f else config.bleedPt
        val effectiveSafeMarginPt = if (showBleedAndSafeGuides && config.safeMarginPt <= 0f) 14.17f else config.safeMarginPt
        val effectiveCreepPt = if (creepAdjustedInDialog) {
            if (paperGsm == 80 && config.creepPt == 0f) 0f else calculatedCreepPt
        } else {
            config.creepPt
        }
        config.copy(
            documentTitle = resolvedTitle,
            watermarkText = watermarkPreset,
            watermarkPosition = watermarkPosition,
            watermarkOpacity = watermarkOpacity,
            paperStockGsm = paperGsm,
            creepPt = effectiveCreepPt,
            isEcoMode = isEcoTonerMode,
            duplexBackOffsetXMm = duplexOffsetXMm,
            duplexBackOffsetYMm = duplexOffsetYMm,
            qrStampText = qrStampText.trim(),
            signatureStampText = signatureStampText.trim(),
            sanitizeMetadata = sanitizeMetadata,
            pdfPassword = if (enablePassword) pdfPasswordText.trim() else "",
            showCutLines = previewWithMarks,
            bleedPt = effectiveBleedPt,
            safeMarginPt = effectiveSafeMarginPt,
            showBleedGuide = showBleedAndSafeGuides,
            showSafeZoneGuide = showBleedAndSafeGuides,
            showSheetPageNumbers = showSheetPageNumbers,
            showPrinterSlug = showPrinterSlug,
            cmykSimulationMode = cmykSimulationMode,
            showBatesNumbering = showBatesNumbering,
            paginationStyle = paginationStyle
        )
    }

    val pdfIntegritySummary = remember(exportTargetSheets, effectiveExportConfig, pdfOptimizationPreset) {
        ExportOptions.estimatePdfExportIntegrity(
            sheets = exportTargetSheets,
            config = effectiveExportConfig,
            preset = pdfOptimizationPreset
        )
    }

    val officeIntegritySummary = remember(exportTargetSheets, selectedFormat, officeExportMode) {
        if (selectedFormat.isOfficeFormat) {
            ExportOptions.estimateOfficeExportIntegrity(
                sheets = exportTargetSheets,
                format = selectedFormat,
                mode = officeExportMode
            )
        } else null
    }

    val qualityShortSummary = remember(
        selectedFormat, imageQuality, imageColorMode, pdfOptimizationPreset,
        pdfIntegritySummary, officeExportMode, officeIntegritySummary, htmlTheme, embedHtmlVisuals
    ) {
        when {
            selectedFormat == ExportFormat.PDF -> {
                val vectorTag = if (pdfIntegritySummary.isPureVectorPdf) "Vector" else pdfOptimizationPreset.shortLabel
                "$vectorTag • ~${pdfIntegritySummary.formatEstimatedSize()}"
            }
            selectedFormat.isOfficeFormat && officeIntegritySummary != null -> {
                val modeTag = if (selectedFormat == ExportFormat.RTF) "Rich Text" else officeExportMode.shortLabel
                "$modeTag • ~${officeIntegritySummary.formatEstimatedSize()}"
            }
            selectedFormat.isImageFormat -> {
                val dpi = ExportOptions.computeTargetDpi(imageQuality)
                val colorTag = if (imageColorMode != ExportImageColorMode.ORIGINAL) " • ${imageColorMode.shortLabel}" else ""
                val qTag = if (selectedFormat.isLosslessImage) "${com.example.util.LocaleHelper.translate("Lossless")} • $dpi DPI" else "$imageQuality% • $dpi DPI"
                "$qTag$colorTag"
            }
            selectedFormat == ExportFormat.HTML -> {
                val vis = if (embedHtmlVisuals) "Visuals ON" else "Text Only"
                "${htmlTheme.shortLabel} • $vis"
            }
            else -> com.example.util.LocaleHelper.translate(selectedFormat.displayName)
        }
    }

    FullScreenStudioDialog(
        onDismissRequest = onDismiss
    ) { _ ->
        val isM3BlurActive = !isLiquid && com.example.ui.theme.LocalMaterialBlurEnabled.current
        val liquidTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
        val liquidSubTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.70f) else MaterialTheme.colorScheme.onSurfaceVariant
        val liquidFieldBg = when {
            isLiquid -> if (isLightTone) Color.Black.copy(alpha = 0.04f) else Color(0xFF020617).copy(alpha = 0.65f)
            isM3BlurActive -> com.example.ui.theme.themedSettingsSubCardColor()
            isPureWhite -> Color.White
            else -> MaterialTheme.colorScheme.surface
        }
        val liquidCardBg = when {
            isLiquid -> if (isLightTone) Color.Black.copy(alpha = 0.04f) else Color(0xFF090D16).copy(alpha = 0.85f)
            isM3BlurActive -> com.example.ui.theme.themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainer)
            isPureWhite -> Color.White
            isCustomTheme -> LocalThemeCardContainer.current
            else -> MaterialTheme.colorScheme.surfaceContainer
        }
        val liquidCardBorder = when {
            isLiquid -> if (isLightTone) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.25f)
            isPureWhite -> Color(0xFFE2E8F0)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        }
        val liquidAccentText = colorful.cyan.ensureWcagContrastOver(
            background = if (isLiquid) {
                if (isLightTone) Color(0xFFF1F5F9) else Color(0xFF0F172A)
            } else {
                MaterialTheme.colorScheme.surface
            },
            minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
        val exportChipColors = when {
            isLiquid -> FilterChipDefaults.filterChipColors(
                containerColor = if (isLightTone) Color.Black.copy(alpha = 0.05f) else Color(0xFF0F172A).copy(alpha = 0.65f),
                labelColor = liquidTextColor,
                iconColor = liquidTextColor,
                selectedContainerColor = Color.Transparent,
                selectedLabelColor = liquidAccentText,
                selectedLeadingIconColor = liquidAccentText
            )
            else -> themedFilterChipColors(accent = colorful.cyan)
        }
        val exportChipBorder = if (isLiquid) {
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false,
                borderColor = if (isLightTone) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.30f),
                selectedBorderColor = liquidAccentText
            )
        } else null
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            val isLandscapeStudio = maxWidth > maxHeight && maxWidth >= 560.dp
            val isCompactLandscapeHeight = isLandscapeStudio && maxHeight < 440.dp

            // FullScreenStudioDialog already renders the blurred previous-screen backdrop when Blur is ON.
            if (!isLiquid && !isPureWhite && !isM3BlurActive) {
                ExpressiveHeaderBackdrop(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f)
                )
            }

            val togglePreviewMarks = {
                val next = !previewWithMarks
                previewWithMarks = next
                onUpdateConfig(effectiveExportConfig.copy(showCutLines = next))
            }

            val headerSubtitle = "${tr(config.layoutMode.label)} • $pageCount ${tr("pages")} ➔ $exportSheetCount ${if (exportSheetCount == 1) tr("sheet") else tr("sheets")}"
                val cycleDuplexFilter: () -> Unit = {
                    selectedFilter = selectedFilter.nextFilter()
                    previewSheetIndex = 0
                }

                val expressivePreviewContent: @Composable () -> Unit = {
                    val previewReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
                    val previewSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = is3DPreviewMode,
                            transitionSpec = {
                                com.example.ui.theme.expressiveContentTransform(
                                    reducedMotion = previewReducedMotion,
                                    speedScale = previewSpeedScale,
                                    slideDirection = if (targetState) 1 else -1
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                            label = "export_expressive_preview_mode"
                        ) { mode3D ->
                            if (mode3D) {
                                val distinct3DPages = remember(composedSheets) {
                                    composedSheets.flatMap { it.cells }.mapNotNull { it.pageItem }.distinctBy { it.id }
                                }
                                Booklet3DFlipEmbeddedView(pages = distinct3DPages)
                            } else if (activeSheet != null) {
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val sheetAspect = (activeSheet.sheetWidth / activeSheet.sheetHeight).coerceAtLeast(0.1f)
                                    val boxAspect = maxWidth / maxHeight
                                    val renderW = if (boxAspect > sheetAspect) maxHeight * sheetAspect else maxWidth
                                    val renderH = if (boxAspect > sheetAspect) maxHeight else maxWidth / sheetAspect

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color.White,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier.size(renderW, renderH)
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawIntoCanvas { canvas ->
                                                val scale = size.width / activeSheet.sheetWidth
                                                PdfExporter.drawSheetToCanvas(
                                                    canvas = canvas.nativeCanvas,
                                                    sheet = activeSheet,
                                                    config = effectiveExportConfig,
                                                    scale = scale,
                                                    isExport = false
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        tr("No sheets generated"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = liquidSubTextColor
                                    )
                                }
                            }
                        }

                        if (isSimulatingTrimCut) {
                            val trimSheetAspect = if (activeSheet != null && activeSheet.sheetHeight > 0f) {
                                (activeSheet.sheetWidth / activeSheet.sheetHeight).coerceAtLeast(0.1f)
                            } else 0.707f
                            GuillotineTrimOverlay(
                                trimFraction = 0.5f,
                                cropRect = com.example.model.CropRect(0.06f, 0.06f, 0.94f, 0.94f),
                                documentAspectRatio = trimSheetAspect,
                                onAnimationComplete = { isSimulatingTrimCut = false }
                            )
                        }
                    }
                }

                val prepressFieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = liquidTextColor,
                    unfocusedTextColor = liquidTextColor,
                    focusedContainerColor = liquidFieldBg,
                    unfocusedContainerColor = liquidFieldBg,
                    focusedBorderColor = if (isLiquid) liquidAccentText else MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = liquidCardBorder
                )

                val expressivePrepressControlsContent: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Watermark Stamp (Presets + Custom Text + Position + Opacity)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    tr("Watermark Stamp"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = liquidTextColor
                                )
                                if (watermarkPreset.isNotBlank()) {
                                    Text(
                                        "${(watermarkOpacity * 100f).roundToInt()}% • ${tr(watermarkPosition.label)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = liquidSubTextColor,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("", "CONFIDENTIAL", "DRAFT", "COPY", "URGENT", "SAMPLE").forEach { preset ->
                                    val isSel = watermarkPreset == preset
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            watermarkPreset = preset
                                        },
                                        colors = exportChipColors,
                                        border = exportChipBorder ?: themedFilterChipBorder(isSel, colorful.amber),
                                        label = {
                                            Text(
                                                if (preset.isEmpty()) tr("None") else tr(preset),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = watermarkPreset,
                                onValueChange = { watermarkPreset = it },
                                label = { Text(tr("Custom Watermark Text"), fontSize = 12.sp) },
                                placeholder = { Text(tr("Type any custom stamp text…"), fontSize = 12.sp, color = liquidSubTextColor) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = prepressFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("export_custom_watermark_input")
                            )
                            AnimatedVisibility(
                                visible = watermarkPreset.isNotBlank(),
                                enter = expressiveSpringExpand(),
                                exit = expressiveSpringShrink()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        WatermarkPosition.entries.forEach { pos ->
                                            val isSel = watermarkPosition == pos
                                            FilterChip(
                                                selected = isSel,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    watermarkPosition = pos
                                                },
                                                colors = exportChipColors,
                                                border = exportChipBorder ?: themedFilterChipBorder(isSel, colorful.amber),
                                                label = { Text(tr(pos.label), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = tr("Opacity"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = liquidSubTextColor
                                        )
                                        Slider(
                                            value = watermarkOpacity,
                                            onValueChange = { watermarkOpacity = it.coerceIn(0.10f, 0.60f) },
                                            valueRange = 0.10f..0.60f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = MaterialTheme.colorScheme.primary,
                                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                                inactiveTrackColor = liquidCardBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 40.dp)
                                                .testTag("export_watermark_opacity_slider")
                                        )
                                        Text(
                                            text = "${(watermarkOpacity * 100f).roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = liquidTextColor
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = liquidCardBorder.copy(alpha = 0.5f))

                        // 2. Print Marks, Guides & Page Labels
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                tr("Print Marks & Page Labels"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = liquidTextColor
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = previewWithMarks,
                                    onClick = { togglePreviewMarks() },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(previewWithMarks, colorful.cyan),
                                    label = { Text(tr("Crop & Cut Marks"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                                FilterChip(
                                    selected = showBleedAndSafeGuides,
                                    onClick = { showBleedAndSafeGuides = !showBleedAndSafeGuides },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(showBleedAndSafeGuides, colorful.cyan),
                                    label = { Text(tr("Bleed & Safe Guides"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                                FilterChip(
                                    selected = showSheetPageNumbers,
                                    onClick = { showSheetPageNumbers = !showSheetPageNumbers },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(showSheetPageNumbers, colorful.cyan),
                                    label = { Text(tr("Sheet Numbers"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                                FilterChip(
                                    selected = showPrinterSlug,
                                    onClick = { showPrinterSlug = !showPrinterSlug },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(showPrinterSlug, colorful.cyan),
                                    label = { Text(tr("Printer Slug Bar"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                                FilterChip(
                                    selected = cmykSimulationMode,
                                    onClick = { cmykSimulationMode = !cmykSimulationMode },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(cmykSimulationMode, colorful.violet),
                                    label = { Text(tr("CMYK Proof"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                                FilterChip(
                                    selected = showBatesNumbering,
                                    onClick = { showBatesNumbering = !showBatesNumbering },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(showBatesNumbering, colorful.violet),
                                    label = { Text(tr("Bates #"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PaginationStyle.entries.forEach { style ->
                                    val isSel = paginationStyle == style
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            paginationStyle = style
                                        },
                                        colors = exportChipColors,
                                        border = exportChipBorder ?: themedFilterChipBorder(isSel, colorful.emerald),
                                        label = { Text(tr(style.label), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = liquidCardBorder.copy(alpha = 0.5f))

                        // 3. Paper Stock & Booklet Creep
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    tr("Paper Stock & Creep"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = liquidTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${"%.1f".format(Locale.US, calculatedSpineMm)}mm • ${"%.1f".format(Locale.US, calculatedCreepPt)}pt",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = liquidSubTextColor,
                                    maxLines = 1
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(70, 80, 100, 115, 150, 200).forEach { gsm ->
                                    val isSel = paperGsm == gsm
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            paperGsm = gsm
                                            creepAdjustedInDialog = true
                                        },
                                        colors = exportChipColors,
                                        border = exportChipBorder ?: themedFilterChipBorder(isSel, colorful.cyan),
                                        label = { Text("${gsm} ${tr("gsm")}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = liquidCardBorder.copy(alpha = 0.5f))

                        // 4. Duplex Back Alignment Offset (Full X & Y Axes + Reset)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    tr("Duplex Back Alignment"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = liquidTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "X ${"%.1f".format(Locale.US, duplexOffsetXMm)}mm • Y ${"%.1f".format(Locale.US, duplexOffsetYMm)}mm",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = liquidSubTextColor,
                                        maxLines = 1
                                    )
                                    if (duplexOffsetXMm != 0f || duplexOffsetYMm != 0f) {
                                        Text(
                                            text = tr("Reset"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clickable {
                                                    duplexOffsetXMm = 0f
                                                    duplexOffsetYMm = 0f
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(-2.0f, -1.0f, -0.5f, 0.0f, 0.5f, 1.0f, 2.0f).forEach { offsetMm ->
                                    val isSel = duplexOffsetXMm == offsetMm
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            duplexOffsetXMm = offsetMm
                                        },
                                        colors = exportChipColors,
                                        border = exportChipBorder ?: themedFilterChipBorder(isSel, colorful.violet),
                                        label = { Text("X ${if (offsetMm > 0) "+" else ""}${offsetMm}mm", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(-2.0f, -1.0f, -0.5f, 0.0f, 0.5f, 1.0f, 2.0f).forEach { offsetMm ->
                                    val isSel = duplexOffsetYMm == offsetMm
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            duplexOffsetYMm = offsetMm
                                        },
                                        colors = exportChipColors,
                                        border = exportChipBorder ?: themedFilterChipBorder(isSel, colorful.violet),
                                        label = { Text("Y ${if (offsetMm > 0) "+" else ""}${offsetMm}mm", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = liquidCardBorder.copy(alpha = 0.5f))

                        // 5. Stamps, Metadata & Security (with editable QR, Approval & AES-128 Passcode fields)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                tr("Stamps, Privacy & Security"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = liquidTextColor
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = qrStampText.isNotBlank(),
                                    onClick = {
                                        qrStampText = if (qrStampText.isBlank()) "https://pageweaver.app/${safeBaseFileName.take(16)}" else ""
                                    },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(qrStampText.isNotBlank(), colorful.emerald),
                                    label = { Text(if (qrStampText.isNotBlank()) tr("QR Stamp ON") else tr("QR Code Stamp"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                                FilterChip(
                                    selected = signatureStampText.isNotBlank(),
                                    onClick = {
                                        signatureStampText = if (signatureStampText.isBlank()) "APPROVED FOR PRINT" else ""
                                    },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(signatureStampText.isNotBlank(), colorful.emerald),
                                    label = { Text(if (signatureStampText.isNotBlank()) tr("Approval Stamp ON") else tr("Approval Stamp"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                                FilterChip(
                                    selected = sanitizeMetadata,
                                    onClick = { sanitizeMetadata = !sanitizeMetadata },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(sanitizeMetadata, colorful.amber),
                                    label = { Text(if (sanitizeMetadata) tr("Strip Metadata ON") else tr("Strip Metadata"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                                val passwordActive = enablePassword && pdfPasswordText.isNotBlank()
                                val passwordChipLabel = when {
                                    passwordActive -> tr("PDF Password ON")
                                    enablePassword -> tr("Enter PDF Passcode")
                                    else -> tr("PDF Password")
                                }
                                FilterChip(
                                    selected = enablePassword,
                                    onClick = { enablePassword = !enablePassword },
                                    colors = exportChipColors,
                                    border = exportChipBorder ?: themedFilterChipBorder(enablePassword, colorful.coral),
                                    label = { Text(passwordChipLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                                )
                            }

                            AnimatedVisibility(
                                visible = qrStampText.isNotBlank(),
                                enter = expressiveSpringExpand(),
                                exit = expressiveSpringShrink()
                            ) {
                                OutlinedTextField(
                                    value = qrStampText,
                                    onValueChange = { qrStampText = it },
                                    label = { Text(tr("QR Stamp Link or Label"), fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = prepressFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("export_qr_stamp_input")
                                )
                            }

                            AnimatedVisibility(
                                visible = signatureStampText.isNotBlank(),
                                enter = expressiveSpringExpand(),
                                exit = expressiveSpringShrink()
                            ) {
                                OutlinedTextField(
                                    value = signatureStampText,
                                    onValueChange = { signatureStampText = it },
                                    label = { Text(tr("Approval Stamp Label"), fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = prepressFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("export_approval_stamp_input")
                                )
                            }

                            AnimatedVisibility(
                                visible = enablePassword,
                                enter = expressiveSpringExpand(),
                                exit = expressiveSpringShrink()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = pdfPasswordText,
                                        onValueChange = { pdfPasswordText = it },
                                        label = { Text(tr("128-Bit AES PDF Passcode"), fontSize = 12.sp) },
                                        placeholder = { Text(tr("Enter document passcode"), fontSize = 12.sp, color = liquidSubTextColor) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = prepressFieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("export_pdf_password_input")
                                    )
                                    val passwordHint = when {
                                        selectedFormat != ExportFormat.PDF -> tr("Password encryption applies to PDF exports only.")
                                        pdfPasswordText.isBlank() -> tr("Enter a passcode to enable 128-bit AES PDF encryption.")
                                        else -> null
                                    }
                                    if (passwordHint != null) {
                                        Text(
                                            text = passwordHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = liquidSubTextColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val expressivePrepressDrawer: @Composable (Dp) -> Unit = { drawerHeight ->
                    ExportGlassSurface(
                        cornerRadius = 20.dp,
                        strongRim = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(drawerHeight)
                    ) {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            expressivePrepressControlsContent()
                        }
                    }
                }

                com.example.ui.theme.ProvideClampedFontScale(maxScale = 1.18f) {
                    if (isLandscapeStudio) {
                        // EXPRESSIVE & LIQUID GLASS LANDSCAPE 2-PANE EXPORT STUDIO
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1f)
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                .padding(
                                    start = if (isCompactLandscapeHeight) 10.dp else 14.dp,
                                    end = if (isCompactLandscapeHeight) 10.dp else 14.dp,
                                    top = if (isCompactLandscapeHeight) 6.dp else 12.dp,
                                    bottom = navBarInset + if (isCompactLandscapeHeight) 4.dp else 10.dp
                                ),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscapeHeight) 10.dp else 14.dp)
                        ) {
                            // LEFT PANE: Preview Controls + Dark/Glass Framed Showcase + Sheet Pills
                            Column(
                                modifier = Modifier
                                    .weight(1.02f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscapeHeight) 6.dp else 10.dp)
                            ) {
                                ExportExpressivePreviewControlsRow(
                                    is3DPreviewMode = is3DPreviewMode,
                                    previewWithMarks = previewWithMarks,
                                    isSimulatingTrimCut = isSimulatingTrimCut,
                                    onSelect2D = { is3DPreviewMode = false },
                                    onSelect3D = { is3DPreviewMode = true },
                                    onToggleMarks = togglePreviewMarks,
                                    onOpenFullscreen = { showFullscreenViewer = true },
                                    onToggleTrimSimulation = { isSimulatingTrimCut = !isSimulatingTrimCut }
                                )

                                ExportExpressivePreviewFrame(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    expressivePreviewContent()
                                }

                                if (!is3DPreviewMode && activeSheetCount > 1) {
                                    ExportExpressiveSheetSelectorRow(
                                        filteredSheets = filteredSheets,
                                        selectedIndex = safePreviewIndex,
                                        onSelectSheet = { previewSheetIndex = it }
                                    )
                                }
                            }

                            // RIGHT PANE: Floating Header + Filename + Prepress Pills + Floating Delivery Dock
                            Column(
                                modifier = Modifier
                                    .weight(0.98f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscapeHeight) 6.dp else 10.dp)
                            ) {
                                ExportExpressiveHeaderCapsule(
                                    subtitle = headerSubtitle,
                                    selectedFormat = selectedFormat,
                                    onDismiss = onDismiss
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompactLandscapeHeight) 6.dp else 10.dp)
                                ) {
                                    ExportExpressiveFilenamePill(
                                        value = exportFileName,
                                        onValueChange = { exportFileName = it },
                                        extensionLabel = displayExtensionLabel,
                                        appendDateStamp = appendDateStamp,
                                        onToggleAppendDateStamp = { appendDateStamp = !appendDateStamp }
                                    )

                                    ExportFormatSelectorPanel(
                                        selectedFormat = selectedFormat,
                                        onSelectFormat = { selectedFormat = it },
                                        imageQuality = imageQuality,
                                        onSelectQuality = { imageQuality = it },
                                        sheetSelectionMode = sheetSelectionMode,
                                        onSelectSheetSelectionMode = { sheetSelectionMode = it },
                                        sheetRangeSpec = sheetRangeSpec,
                                        onSheetRangeSpecChange = { sheetRangeSpec = it },
                                        selectedFilter = selectedFilter,
                                        onSelectFilter = {
                                            selectedFilter = it
                                            previewSheetIndex = 0
                                        },
                                        activeSheetCount = activeSheetCount,
                                        exportSheetCount = exportSheetCount,
                                        currentSheetNumber = safePreviewIndex + 1,
                                        highResolutionPdf = highResolutionPdf,
                                        onToggleHighResolutionPdf = { highResolutionPdf = it },
                                        pdfOptimizationPreset = pdfOptimizationPreset,
                                        onSelectPdfOptimizationPreset = { preset ->
                                            pdfOptimizationPreset = preset
                                            highResolutionPdf = preset != PdfOptimizationPreset.FEATHERLIGHT_CLEAR
                                        },
                                        pdfIntegritySummary = pdfIntegritySummary,
                                        imageColorMode = imageColorMode,
                                        onSelectImageColorMode = { imageColorMode = it },
                                        officeExportMode = officeExportMode,
                                        onSelectOfficeExportMode = { officeExportMode = it },
                                        pptxSlideAspect = pptxSlideAspect,
                                        onSelectPptxSlideAspect = { pptxSlideAspect = it },
                                        includeComments = includeComments,
                                        onToggleIncludeComments = { includeComments = it },
                                        includeSpeakerNotes = includeSpeakerNotes,
                                        onToggleIncludeSpeakerNotes = { includeSpeakerNotes = it },
                                        insertPageBreaks = insertPageBreaks,
                                        onToggleInsertPageBreaks = { insertPageBreaks = it },
                                        htmlTheme = htmlTheme,
                                        onSelectHtmlTheme = { htmlTheme = it },
                                        embedHtmlVisuals = embedHtmlVisuals,
                                        onToggleEmbedHtmlVisuals = { embedHtmlVisuals = it },
                                        includePageHeaders = includePageHeaders,
                                        onToggleIncludePageHeaders = { includePageHeaders = it },
                                        includeOcrDiagnostics = includeOcrDiagnostics,
                                        onToggleIncludeOcrDiagnostics = { includeOcrDiagnostics = it },
                                        officeIntegritySummary = officeIntegritySummary
                                    )

                                    ExportExpressivePrepressPillsRow(
                                        estimatedInkPercent = estimatedInkPercent,
                                        isEcoTonerMode = isEcoTonerMode,
                                        watermarkPreset = watermarkPreset,
                                        paperGsm = paperGsm,
                                        calculatedSpineMm = calculatedSpineMm,
                                        showPrepressBar = showPrepressBar,
                                        hasMetadata = config.pdfAuthor.isNotBlank() || config.pdfKeywords.isNotBlank() || config.pdfSubject.isNotBlank(),
                                        sanitizeMetadata = sanitizeMetadata,
                                        pdfAuthor = config.pdfAuthor,
                                        onTogglePrepressBar = { showPrepressBar = !showPrepressBar },
                                        onToggleEcoToner = {
                                            isEcoTonerMode = !isEcoTonerMode
                                            onUpdateConfig(effectiveExportConfig.copy(isEcoMode = isEcoTonerMode))
                                        },
                                        onOpenMetadataSettings = onOpenMetadataSettings
                                    )

                                    AnimatedVisibility(
                                        visible = showPrepressBar,
                                        enter = expressiveSpringExpand(),
                                        exit = expressiveSpringShrink()
                                    ) {
                                        expressivePrepressDrawer(if (isCompactLandscapeHeight) 168.dp else 220.dp)
                                    }
                                }

                                ExportExpressiveDeliveryDock(
                                    activeSheetCount = activeSheetCount,
                                    exportSheetCount = exportSheetCount,
                                    selectedFilter = selectedFilter,
                                    selectedFormat = selectedFormat,
                                    isExporting = isExporting,
                                    exportError = exportError,
                                    onCycleDuplexFilter = cycleDuplexFilter,
                                    onSavePdf = {
                                        onUpdateConfig(effectiveExportConfig)
                                        onQuickSaveToDevice(safeBaseFileName, selectedFilter, currentExportOptions, effectiveExportConfig)
                                    },
                                    onSaveToDrive = {
                                        onUpdateConfig(effectiveExportConfig)
                                        onSaveToDevice("$safeBaseFileName$safExtensionLabel", selectedFilter, currentExportOptions, effectiveExportConfig)
                                    },
                                    onShare = {
                                        onUpdateConfig(effectiveExportConfig)
                                        onShare(safeBaseFileName, selectedFilter, currentExportOptions, effectiveExportConfig)
                                    },
                                    onPrint = {
                                        onUpdateConfig(effectiveExportConfig)
                                        onPrint(safeBaseFileName, selectedFilter, currentExportOptions, effectiveExportConfig)
                                    },
                                    onSaveDraft = onSaveToDrafts,
                                    onRetryExport = {
                                        onUpdateConfig(effectiveExportConfig)
                                        onQuickSaveToDevice(safeBaseFileName, selectedFilter, currentExportOptions, effectiveExportConfig)
                                    }
                                )
                            }
                        }
                    } else {
                        // EXPRESSIVE & LIQUID GLASS PORTRAIT EXPORT & DELIVERY (Clean 2-Tab Layout)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1f)
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = navBarInset + 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExportExpressiveHeaderCapsule(
                                subtitle = headerSubtitle,
                                selectedFormat = selectedFormat,
                                onDismiss = onDismiss
                            )

                            ExportExpressiveFilenamePill(
                                value = exportFileName,
                                onValueChange = { exportFileName = it },
                                extensionLabel = displayExtensionLabel,
                                appendDateStamp = appendDateStamp,
                                onToggleAppendDateStamp = { appendDateStamp = !appendDateStamp }
                            )

                            ExportSectionTabSwitcher(
                                selectedTab = portraitExportTab,
                                formatSummary = selectedFormat.shortLabel,
                                activePrepressCount = activePrepressCount,
                                onSelectTab = { portraitExportTab = it }
                            )

                            AnimatedContent(
                                targetState = portraitExportTab,
                                transitionSpec = {
                                    val dir = if (targetState > initialState) 1 else -1
                                    (slideInHorizontally(animationSpec = ExpressiveMotion.defaultSpatialIntOffset) { dir * it / 6 } +
                                        fadeIn(animationSpec = ExpressiveMotion.fastSpatial)) togetherWith (
                                        slideOutHorizontally(animationSpec = ExpressiveMotion.defaultSpatialIntOffset) { -dir * it / 6 } +
                                            fadeOut(animationSpec = ExpressiveMotion.fastSpatial)
                                        )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                label = "export_portrait_tab_content"
                            ) { activeExportTab ->
                                if (activeExportTab == 0) {
                                    // TAB 0: Uncluttered Full-Height Sheet Preview
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ExportCompactSummaryChipBar(
                                            formatLabel = selectedFormat.shortLabel,
                                            qualitySummary = qualityShortSummary,
                                            inkPercent = estimatedInkPercent,
                                            watermarkPreset = watermarkPreset,
                                            onEditSettings = { portraitExportTab = 1 }
                                        )

                                        ExportExpressivePreviewControlsRow(
                                            is3DPreviewMode = is3DPreviewMode,
                                            previewWithMarks = previewWithMarks,
                                            isSimulatingTrimCut = isSimulatingTrimCut,
                                            onSelect2D = { is3DPreviewMode = false },
                                            onSelect3D = { is3DPreviewMode = true },
                                            onToggleMarks = togglePreviewMarks,
                                            onOpenFullscreen = { showFullscreenViewer = true },
                                            onToggleTrimSimulation = { isSimulatingTrimCut = !isSimulatingTrimCut }
                                        )

                                        ExportExpressivePreviewFrame(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                        ) {
                                            expressivePreviewContent()
                                        }

                                        if (!is3DPreviewMode && activeSheetCount > 1) {
                                            ExportExpressiveSheetSelectorRow(
                                                filteredSheets = filteredSheets,
                                                selectedIndex = safePreviewIndex,
                                                onSelectSheet = { previewSheetIndex = it }
                                            )
                                        }
                                    }
                                } else {
                                    // TAB 1: Clean Scrollable Format, Quality & Prepress Cards
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ExportGlassSurface(
                                            cornerRadius = 20.dp,
                                            strongRim = false,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = tr("Output Format & Customization"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = liquidTextColor
                                                )
                                                ExportFormatSelectorPanel(
                                                    selectedFormat = selectedFormat,
                                                    onSelectFormat = { selectedFormat = it },
                                                    imageQuality = imageQuality,
                                                    onSelectQuality = { imageQuality = it },
                                                    sheetSelectionMode = sheetSelectionMode,
                                                    onSelectSheetSelectionMode = { sheetSelectionMode = it },
                                                    sheetRangeSpec = sheetRangeSpec,
                                                    onSheetRangeSpecChange = { sheetRangeSpec = it },
                                                    selectedFilter = selectedFilter,
                                                    onSelectFilter = {
                                                        selectedFilter = it
                                                        previewSheetIndex = 0
                                                    },
                                                    activeSheetCount = activeSheetCount,
                                                    exportSheetCount = exportSheetCount,
                                                    currentSheetNumber = safePreviewIndex + 1,
                                                    highResolutionPdf = highResolutionPdf,
                                                    onToggleHighResolutionPdf = { highResolutionPdf = it },
                                                    pdfOptimizationPreset = pdfOptimizationPreset,
                                                    onSelectPdfOptimizationPreset = { preset ->
                                                        pdfOptimizationPreset = preset
                                                        highResolutionPdf = preset != PdfOptimizationPreset.FEATHERLIGHT_CLEAR
                                                    },
                                                    pdfIntegritySummary = pdfIntegritySummary,
                                                    imageColorMode = imageColorMode,
                                                    onSelectImageColorMode = { imageColorMode = it },
                                                    officeExportMode = officeExportMode,
                                                    onSelectOfficeExportMode = { officeExportMode = it },
                                                    pptxSlideAspect = pptxSlideAspect,
                                                    onSelectPptxSlideAspect = { pptxSlideAspect = it },
                                                    includeComments = includeComments,
                                                    onToggleIncludeComments = { includeComments = it },
                                                    includeSpeakerNotes = includeSpeakerNotes,
                                                    onToggleIncludeSpeakerNotes = { includeSpeakerNotes = it },
                                                    insertPageBreaks = insertPageBreaks,
                                                    onToggleInsertPageBreaks = { insertPageBreaks = it },
                                                    htmlTheme = htmlTheme,
                                                    onSelectHtmlTheme = { htmlTheme = it },
                                                    embedHtmlVisuals = embedHtmlVisuals,
                                                    onToggleEmbedHtmlVisuals = { embedHtmlVisuals = it },
                                                    includePageHeaders = includePageHeaders,
                                                    onToggleIncludePageHeaders = { includePageHeaders = it },
                                                    includeOcrDiagnostics = includeOcrDiagnostics,
                                                    onToggleIncludeOcrDiagnostics = { includeOcrDiagnostics = it },
                                                    officeIntegritySummary = officeIntegritySummary
                                                )
                                            }
                                        }

                                        ExportGlassSurface(
                                            cornerRadius = 20.dp,
                                            strongRim = false,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 12.dp, start = 12.dp, end = 12.dp, bottom = 4.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = tr("Prepress, Stamps & Security"),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = liquidTextColor
                                                    )
                                                    ExportExpressivePrepressPillsRow(
                                                        estimatedInkPercent = estimatedInkPercent,
                                                        isEcoTonerMode = isEcoTonerMode,
                                                        watermarkPreset = watermarkPreset,
                                                        paperGsm = paperGsm,
                                                        calculatedSpineMm = calculatedSpineMm,
                                                        showPrepressBar = true,
                                                        hasMetadata = config.pdfAuthor.isNotBlank() || config.pdfKeywords.isNotBlank() || config.pdfSubject.isNotBlank(),
                                                        sanitizeMetadata = sanitizeMetadata,
                                                        pdfAuthor = config.pdfAuthor,
                                                        onTogglePrepressBar = { showPrepressBar = !showPrepressBar },
                                                        onToggleEcoToner = {
                                                            isEcoTonerMode = !isEcoTonerMode
                                                            onUpdateConfig(effectiveExportConfig.copy(isEcoMode = isEcoTonerMode))
                                                        },
                                                        onOpenMetadataSettings = onOpenMetadataSettings,
                                                        isDrawerInline = true
                                                    )
                                                }
                                                expressivePrepressControlsContent()
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                }
                            }

                            ExportExpressiveDeliveryDock(
                                activeSheetCount = activeSheetCount,
                                exportSheetCount = exportSheetCount,
                                selectedFilter = selectedFilter,
                                selectedFormat = selectedFormat,
                                isExporting = isExporting,
                                exportError = exportError,
                                onCycleDuplexFilter = cycleDuplexFilter,
                                onSavePdf = {
                                    onUpdateConfig(effectiveExportConfig)
                                    onQuickSaveToDevice(safeBaseFileName, selectedFilter, currentExportOptions, effectiveExportConfig)
                                },
                                onSaveToDrive = {
                                    onUpdateConfig(effectiveExportConfig)
                                    onSaveToDevice("$safeBaseFileName$safExtensionLabel", selectedFilter, currentExportOptions, effectiveExportConfig)
                                },
                                onShare = {
                                    onUpdateConfig(effectiveExportConfig)
                                    onShare(safeBaseFileName, selectedFilter, currentExportOptions, effectiveExportConfig)
                                },
                                onPrint = {
                                    onUpdateConfig(effectiveExportConfig)
                                    onPrint(safeBaseFileName, selectedFilter, currentExportOptions, effectiveExportConfig)
                                },
                                onSaveDraft = onSaveToDrafts,
                                onRetryExport = {
                                    onUpdateConfig(effectiveExportConfig)
                                    onQuickSaveToDevice(safeBaseFileName, selectedFilter, currentExportOptions, effectiveExportConfig)
                                }
                            )
                        }
                    }
                }
        }
    }

    // ==============================================================
    // 6. FULLSCREEN PINCH-TO-ZOOM INSPECTION MODAL
    // ==============================================================
    if (showFullscreenViewer && activeSheet != null) {
        FullScreenStudioDialog(
            onDismissRequest = { showFullscreenViewer = false }
        ) { dismissFullscreen ->
            var zoomScale by remember { mutableFloatStateOf(1f) }
            var panOffset by remember { mutableStateOf(Offset.Zero) }

            val isLightToneFullscreen = com.example.ui.theme.LocalIsLiquidLightTone.current
            val fsTitleColor = if (isLiquid && !isLightToneFullscreen) Color.White else MaterialTheme.colorScheme.onSurface
            val fsSubColor = if (isLiquid && !isLightToneFullscreen) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Transparent
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Fullscreen Top Inspection Bar
                    com.example.ui.theme.ProvideClampedFontScale(maxScale = 1.20f) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    when {
                                        isLiquid -> if (isLightToneFullscreen) Color.White.copy(alpha = 0.72f) else Color(0xFF0F172A).copy(alpha = 0.80f)
                                        isPureWhite -> Color.White
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { dismissFullscreen() },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = tr("Close Viewer"), tint = fsTitleColor)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${tr("PDF Proof Inspection")} — ${tr("Sheet")} ${safePreviewIndex + 1} ${tr("of")} $activeSheetCount",
                                        color = fsTitleColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${tr(activeSheet.orientationLabel)} • ${config.paperSize.name} • ${activeSheet.cells.count { it.pageItem != null }} ${tr("pages placed")}",
                                        color = fsSubColor,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            ExpressiveMorphSurface(
                                onClick = {
                                    val next = !previewWithMarks
                                    previewWithMarks = next
                                    onUpdateConfig(effectiveExportConfig.copy(showCutLines = next))
                                },
                                isSelected = previewWithMarks,
                                shape = RoundedCornerShape(12.dp),
                                color = if (previewWithMarks) {
                                    colorful.emerald.copy(alpha = 0.18f)
                                } else {
                                    com.example.ui.theme.themedSettingsSubCardColor()
                                },
                                contentColor = if (previewWithMarks) colorful.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (previewWithMarks) colorful.emerald.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (previewWithMarks) colorful.emerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                                    )
                                    Text(
                                        text = if (previewWithMarks) tr("Marks ON") else tr("Marks OFF"),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            ExpressiveMorphSurface(
                                onClick = { zoomScale = (zoomScale + 0.5f).coerceIn(1f, 5f) },
                                shape = CircleShape,
                                color = com.example.ui.theme.themedSettingsSubCardColor(),
                                contentColor = colorful.cyan
                            ) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = tr("Zoom In"), tint = colorful.cyan, modifier = Modifier.size(20.dp))
                                }
                            }
                            ExpressiveMorphSurface(
                                onClick = {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                },
                                shape = CircleShape,
                                color = com.example.ui.theme.themedSettingsSubCardColor(),
                                contentColor = colorful.amber
                            ) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.ZoomOut, contentDescription = tr("Reset Zoom"), tint = colorful.amber, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                    }

                    // Pan & Zoomable Canvas Area
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (zoomScale * zoom).coerceIn(1f, 5f)
                                    zoomScale = nextScale
                                    if (nextScale <= 1.01f) {
                                        panOffset = Offset.Zero
                                    } else {
                                        val maxPanX = (size.width * (nextScale - 1f)) * 0.55f
                                        val maxPanY = (size.height * (nextScale - 1f)) * 0.55f
                                        val raw = panOffset + pan
                                        panOffset = Offset(
                                            x = raw.x.coerceIn(-maxPanX, maxPanX),
                                            y = raw.y.coerceIn(-maxPanY, maxPanY)
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val sheetAspect = if (activeSheet.sheetHeight > 0f) activeSheet.sheetWidth / activeSheet.sheetHeight else 1.414f
                            val containerAspect = maxWidth / maxHeight

                            val targetWidth = if (containerAspect > sheetAspect) maxHeight * sheetAspect else maxWidth
                            val targetHeight = if (containerAspect > sheetAspect) maxHeight else maxWidth / sheetAspect

                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color.White,
                                shadowElevation = 16.dp,
                                modifier = Modifier
                                    .size(width = targetWidth, height = targetHeight)
                                    .graphicsLayer {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawIntoCanvas { canvas ->
                                        val scale = size.width / activeSheet.sheetWidth
                                        PdfExporter.drawSheetToCanvas(
                                            canvas = canvas.nativeCanvas,
                                            sheet = activeSheet,
                                            config = effectiveExportConfig,
                                            scale = scale,
                                            isExport = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Stepper in Fullscreen
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                when {
                                    isLiquid -> if (isLightToneFullscreen) Color.White.copy(alpha = 0.72f) else Color(0xFF0F172A).copy(alpha = 0.80f)
                                    isPureWhite -> Color.White
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            )
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveMorphSurface(
                            onClick = {
                                if (safePreviewIndex > 0) {
                                    previewSheetIndex = safePreviewIndex - 1
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }
                            },
                            enabled = safePreviewIndex > 0,
                            shape = RoundedCornerShape(14.dp),
                            color = if (safePreviewIndex > 0) MaterialTheme.colorScheme.primaryContainer else themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                            contentColor = if (safePreviewIndex > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Previous"), fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(
                            text = "${safePreviewIndex + 1} / $activeSheetCount",
                            color = fsTitleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )

                        ExpressiveMorphSurface(
                            onClick = {
                                if (safePreviewIndex < activeSheetCount - 1) {
                                    previewSheetIndex = safePreviewIndex + 1
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }
                            },
                            enabled = safePreviewIndex < activeSheetCount - 1,
                            shape = RoundedCornerShape(14.dp),
                            color = if (safePreviewIndex < activeSheetCount - 1) MaterialTheme.colorScheme.primaryContainer else themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                            contentColor = if (safePreviewIndex < activeSheetCount - 1) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("Next"), fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

