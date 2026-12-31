package com.example.ui

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberIsReducedMotionEnabled
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import com.example.model.BackgroundInfographicTelemetry
import com.example.model.ComposedSheet
import com.example.model.UserPreferences
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import com.example.model.ExpressiveMorphConfig
import com.example.model.ExpressiveMorphUiSection
import com.example.model.ImpositionOrder
import com.example.model.WorkspaceBarItem
import com.example.model.WorkspaceButtonGroup
import com.example.model.WorkspaceElementSize
import com.example.model.WorkspaceLayoutConfig
import com.example.model.WorkspaceModuleId
import com.example.model.WorkspaceModuleSize
import com.example.ui.components.ExpressiveMorphPillButton
import com.example.ui.components.ExpressiveShapeMorphControlsDialog
import com.example.ui.components.HomeBarCustomizerDialog
import com.example.ui.components.WorkspaceAddPaletteDrawer
import com.example.ui.components.WorkspaceDragDropHost
import com.example.ui.components.WorkspaceDragPayload
import com.example.ui.components.WorkspaceDropZoneId
import com.example.ui.components.WorkspaceEditFloatingBar
import com.example.ui.components.WorkspaceEditModeBackdrop
import com.example.ui.components.WorkspaceEditableModuleSlot
import com.example.ui.components.rememberWorkspaceDragDropState
import com.example.model.BarCustomizerScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.PageItem
import com.example.model.SheetOrientation
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Layers
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.LocalBackdropHazeState
import com.example.ui.theme.LocalBackgroundHazeState
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.SafePredictiveBackHandler
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.liveRoundedCornerClip
import com.example.ui.theme.predictiveBackTransform
import com.example.ui.theme.rememberPredictiveBackState
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFloatingGlassTintColor
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.example.ui.components.ExportWorkflowDialog
import com.example.ui.components.ImpositionInspectorPanel
import com.example.ui.components.PrintStationDialog
import com.example.ui.components.PrinterScannerDialog
import com.example.ui.components.ScanSourceChooserDialog
import com.example.ui.components.QuickPrintSequencePopup
import com.example.ui.components.MetadataSettingsScreen
import com.example.ui.components.OriginalPageStrip
import com.example.ui.components.PageCropDialog
import com.example.ui.components.PageOrganiserDialog
import com.example.ui.components.FreshOffThePressCelebrationDialog
import com.example.ui.components.PdfReaderAndOcrView
import com.example.ui.components.PrintSavingsDialog
import com.example.ui.components.rememberPrintNotificationPermissionRequester
import com.example.ui.components.SheetCanvasView
import com.example.ui.components.EditorExpressiveBottomDock
import com.example.ui.components.EditorExpressiveModeSwitcher
import com.example.ui.components.EditorExpressivePagesStrip
import com.example.ui.components.EditorExpressiveTopCard
import com.example.ui.components.EditorExpressiveLandscapeTopBar
import com.example.ui.components.EditorWorkflowStepperBar
import com.example.ui.components.ExpressiveHeaderBackdrop
import com.example.ui.components.StudioSettingsDialog
import com.example.ui.components.WorkspaceInteractiveTourOverlay
import com.example.ui.components.WorkspaceRuleControlStudio
import com.example.ui.components.WorkspaceRuleTab
import com.example.model.ExportFormat
import com.example.model.ExportOptions
import com.example.model.SheetConfig
import com.example.util.AndroidCompatUtils
import com.example.util.DocumentImportConverter
import com.example.util.MultiFormatExporter
import com.example.util.SheetExportFilter
import com.example.util.ThemePreferences
import com.example.util.UserPreferencesManager
import com.example.util.WifiPromptPurpose
import com.example.util.WifiRequiredPromptDialog
import com.example.util.WifiTurnOnHelper
import kotlinx.coroutines.launch
import android.content.Intent
import java.io.File


/**
 * Dialog and modal workflow hosts extracted from [PdfEditorScreen] for maintainability.
 */
@Composable
internal fun PdfEditorCropDialogHost(
    viewModel: PageWeaverViewModel,
    pages: List<PageItem>,
    activeCropPage: PageItem,
    onSelectCropPage: (PageItem) -> Unit,
    onCropApplied: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val pageToCrop = pages.firstOrNull { it.id == activeCropPage.id } ?: activeCropPage
    val pageIndex = pages.indexOfFirst { it.id == pageToCrop.id }.coerceAtLeast(0)
    PageCropDialog(
        page = pageToCrop,
        pageIndex = pageIndex,
        totalPages = pages.size,
        allPages = pages,
        onPageSelected = onSelectCropPage,
        onApplyCrop = { cropRect, applyToAll ->
            if (applyToAll) {
                viewModel.cropAllPages(cropRect)
                onCropApplied(pages.map { it.id }.toSet())
            } else {
                viewModel.cropPage(pageToCrop.id, cropRect)
                onCropApplied(setOf(pageToCrop.id))
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
internal fun PdfEditorOrganiserDialogHost(
    viewModel: PageWeaverViewModel,
    pages: List<PageItem>,
    composedSheets: List<ComposedSheet>,
    config: SheetConfig,
    canUndo: Boolean,
    canRedo: Boolean,
    onScanPages: () -> Unit,
    onImportPdfs: () -> Unit,
    onImportImages: () -> Unit,
    onDismiss: () -> Unit
) {
    PageOrganiserDialog(
        pages = pages,
        composedSheets = composedSheets,
        config = config,
        canUndo = canUndo,
        canRedo = canRedo,
        onUndo = { viewModel.undo() },
        onRedo = { viewModel.redo() },
        onMovePage = { from, to -> viewModel.movePage(from, to) },
        onMovePages = { movingIds, toIndex -> viewModel.movePages(movingIds, toIndex) },
        onRotatePages = { ids, deg -> viewModel.rotatePages(ids, deg) },
        onRotateAll = { deg -> viewModel.rotateAllPages(deg) },
        onResetOrientation = { ids -> viewModel.resetPagesOrientation(ids) },
        onSetOrientation = { ids, isLandscape -> viewModel.setPagesOrientation(ids, isLandscape) },
        onDuplicatePages = { ids -> viewModel.duplicateSelectedPages(ids) },
        onDeletePages = { ids -> viewModel.deleteSelectedPages(ids) },
        onInsertBlankAt = { idx -> viewModel.insertBlankPageAt(idx) },
        onScanPages = onScanPages,
        onImportPdfs = onImportPdfs,
        onImportImages = onImportImages,
        onSelectPage = { viewModel.selectPage(it) },
        onToggleSheetOrientation = { viewModel.toggleSheetOrientation(it) },
        onDismiss = onDismiss
    )
}

@Composable
internal fun PdfEditorSettingsDialogHost(
    context: Context,
    viewModel: PageWeaverViewModel,
    userPrefs: UserPreferences,
    draftsCount: Int,
    initialTab: Int,
    infographicTelemetry: BackgroundInfographicTelemetry,
    onOpenBarCustomizer: (BarCustomizerScope) -> Unit,
    onOpenMetadataSettings: () -> Unit,
    onReplayWorkspaceTutorial: () -> Unit,
    onDismiss: () -> Unit
) {
    val themePrefs = remember { ThemePreferences.getInstance(context) }
    val isDynamicTheme by themePrefs.dynamicThemeEnabled.collectAsStateWithLifecycle()
    val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle()
    val selectedThemeId by themePrefs.selectedThemeId.collectAsStateWithLifecycle()
    val storageMetrics by viewModel.storageMetrics.collectAsStateWithLifecycle()

    StudioSettingsDialog(
        currentThemeMode = themeMode,
        selectedThemeId = selectedThemeId,
        isDynamicTheme = isDynamicTheme,
        userPreferences = userPrefs,
        hasCurrentProject = true,
        draftsCount = draftsCount,
        initialTab = initialTab,
        infographicTelemetry = infographicTelemetry,
        storageMetrics = storageMetrics,
        onSelectThemeMode = { themePrefs.setThemeMode(it) },
        onSelectThemeId = { themePrefs.setThemeId(it) },
        onToggleDynamicTheme = { themePrefs.setDynamicThemeEnabled(it) },
        onSavePreferences = { newPrefs, applyToCurrent, applyToAllDrafts ->
            viewModel.saveUserPreferences(
                newPreferences = newPrefs,
                applyToCurrent = applyToCurrent,
                applyToAllDrafts = applyToAllDrafts
            )
        },
        onClearTemporaryCache = { viewModel.clearTemporaryCache() },
        onOptimizeStorage = { viewModel.optimizeStorage() },
        onClearAllRecents = { viewModel.clearAllRecentExports() },
        onClearAllDrafts = { viewModel.clearAllDrafts() },
        onClearDownloadedApks = { viewModel.clearDownloadedApks() },
        onClearAllStorage = { viewModel.clearAllStorage() },
        onOpenBarCustomizer = onOpenBarCustomizer,
        onOpenMetadataSettings = onOpenMetadataSettings,
        onReplayWorkspaceTutorial = onReplayWorkspaceTutorial,
        onDismiss = onDismiss
    )
}

@Composable
internal fun PdfEditorExportWorkflowDialogHost(
    context: Context,
    viewModel: PageWeaverViewModel,
    pages: List<PageItem>,
    composedSheets: List<ComposedSheet>,
    config: SheetConfig,
    isLoading: Boolean,
    exportError: String?,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    snackbarHostState: SnackbarHostState,
    requestPrintNotificationPermission: ((() -> Unit) -> Unit),
    onSetExportError: (String?) -> Unit,
    onSetExportState: (SheetExportFilter, ExportOptions, SheetConfig, String) -> Unit,
    onExportSaved: (String, Uri?, File?) -> Unit,
    onLaunchCreateDocument: (CreateTypedDocumentRequest) -> Unit,
    onOpenSavingsReport: () -> Unit,
    onOpenBleedMarksConfig: () -> Unit,
    onOpenMetadataSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    ExportWorkflowDialog(
        suggestedFileName = viewModel.getSuggestedExportFileName(),
        divisionMethod = viewModel.getDivisionMethodLabel(),
        pageCount = pages.size,
        sheetCount = composedSheets.size,
        config = config,
        isExporting = isLoading,
        exportError = exportError,
        composedSheets = composedSheets,
        onQuickSaveToDevice = { fileName, filter, options, effectiveConfig ->
            onSetExportError(null)
            val selectedSheetsCount = MultiFormatExporter.resolveTargetSheets(composedSheets, filter, options).size
            if (selectedSheetsCount == 0) {
                onSetExportError(com.example.util.LocaleHelper.translate("No sheets match the selected range."))
                return@ExportWorkflowDialog
            }
            val resolvedName = MultiFormatExporter.buildOutputFileName(
                baseName = fileName,
                format = options.format,
                sheetCount = selectedSheetsCount,
                singleSheetOnly = options.singleSheetOnly,
                appendDateStamp = options.appendDateStamp
            )
            onSetExportState(filter, options, effectiveConfig, resolvedName)
            viewModel.quickSaveToDevice(
                context = context,
                filter = filter,
                fileName = fileName,
                options = options,
                overrideConfig = effectiveConfig
            ) { result ->
                if (result.success) {
                    onSetExportError(null)
                    onExportSaved(result.savedFileName.ifBlank { resolvedName }, result.savedUri, null)
                    if (result.displayLocation.isNotBlank()) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Saved to ${result.displayLocation}")
                        }
                    }
                } else {
                    onSetExportError(
                        result.errorMessage
                            ?: com.example.util.LocaleHelper.translate("Could not save file to device storage.")
                    )
                }
            }
        },
        onSaveToDevice = { fileName, filter, options, effectiveConfig ->
            onSetExportError(null)
            val selectedSheetsCount = MultiFormatExporter.resolveTargetSheets(composedSheets, filter, options).size
            if (selectedSheetsCount == 0) {
                onSetExportError(com.example.util.LocaleHelper.translate("No sheets match the selected range."))
                return@ExportWorkflowDialog
            }
            val resolvedName = MultiFormatExporter.buildOutputFileName(
                baseName = fileName,
                format = options.format,
                sheetCount = selectedSheetsCount,
                singleSheetOnly = options.singleSheetOnly,
                appendDateStamp = options.appendDateStamp
            )
            onSetExportState(filter, options, effectiveConfig, resolvedName)
            val mimeType = options.format.resolveOutputMimeType(selectedSheetsCount, options.singleSheetOnly)
            onLaunchCreateDocument(CreateTypedDocumentRequest(fileName = resolvedName, mimeType = mimeType))
        },
        onShare = { fileName, filter, options, effectiveConfig ->
            onSetExportError(null)
            val selectedSheetsCount = MultiFormatExporter.resolveTargetSheets(composedSheets, filter, options).size
            if (selectedSheetsCount == 0) {
                onSetExportError(com.example.util.LocaleHelper.translate("No sheets match the selected range."))
                return@ExportWorkflowDialog
            }
            val resolvedName = MultiFormatExporter.buildOutputFileName(
                baseName = fileName,
                format = options.format,
                sheetCount = selectedSheetsCount,
                singleSheetOnly = options.singleSheetOnly,
                appendDateStamp = options.appendDateStamp
            )
            onSetExportState(filter, options, effectiveConfig, resolvedName)
            viewModel.shareExportedPdf(
                context = context,
                filter = filter,
                fileName = fileName,
                options = options,
                overrideConfig = effectiveConfig
            ) { file ->
                if (file != null) {
                    onSetExportError(null)
                    onExportSaved(file.name, null, file)
                } else {
                    onSetExportError(com.example.util.LocaleHelper.translate("Failed to export file for sharing."))
                }
            }
        },
        onPrint = { fileName, filter, options, effectiveConfig ->
            onSetExportError(null)
            val selectedSheetsCount = MultiFormatExporter.resolveTargetSheets(composedSheets, filter, options).size
            if (selectedSheetsCount == 0) {
                onSetExportError(com.example.util.LocaleHelper.translate("No sheets match the selected range."))
                return@ExportWorkflowDialog
            }
            val resolvedName = MultiFormatExporter.buildOutputFileName(
                baseName = fileName,
                format = ExportFormat.PDF,
                sheetCount = selectedSheetsCount,
                singleSheetOnly = options.singleSheetOnly,
                appendDateStamp = options.appendDateStamp
            )
            onSetExportState(filter, options, effectiveConfig, resolvedName)
            requestPrintNotificationPermission {
                viewModel.printExportedPdf(
                    context = context,
                    filter = filter,
                    overrideConfig = effectiveConfig,
                    fileName = fileName,
                    options = options
                ) { success ->
                    if (success) {
                        onSetExportError(null)
                        onDismiss()
                    } else {
                        onSetExportError(com.example.util.LocaleHelper.translate("Print service could not be initialized."))
                    }
                }
            }
        },
        onSaveToDrafts = {
            viewModel.saveCurrentAsDraft(silent = false) { onDismiss() }
        },
        onOpenSavingsReport = onOpenSavingsReport,
        onOpenBleedMarksConfig = onOpenBleedMarksConfig,
        onOpenMetadataSettings = onOpenMetadataSettings,
        onUpdateConfig = { updatedConfig -> viewModel.updateConfig(updatedConfig) },
        onDismiss = onDismiss
    )
}

@Composable
internal fun PdfEditorMetadataDialogHost(
    viewModel: PageWeaverViewModel,
    config: SheetConfig,
    documentName: String,
    userPrefs: UserPreferences,
    onDismiss: () -> Unit
) {
    MetadataSettingsScreen(
        initialTitle = config.documentTitle,
        activeDocumentName = documentName,
        initialAuthor = config.pdfAuthor,
        initialKeywords = config.pdfKeywords,
        initialSubject = config.pdfSubject,
        initialSanitizeMetadata = config.sanitizeMetadata,
        isGlobalDefaultsMode = false,
        defaultAuthor = userPrefs.defaultPdfAuthor,
        defaultKeywords = userPrefs.defaultPdfKeywords,
        defaultSubject = userPrefs.defaultPdfSubject,
        onSaveMetadata = { title, author, keywords, subject, sanitize, saveDefaults ->
            viewModel.updatePdfMetadata(
                title = title,
                author = author,
                keywords = keywords,
                subject = subject,
                sanitizeMetadata = sanitize,
                saveAsDefaults = saveDefaults
            )
        },
        onDismiss = onDismiss
    )
}

@Composable
internal fun PdfEditorPrintStationDialogHost(
    context: Context,
    viewModel: PageWeaverViewModel,
    documentName: String,
    config: SheetConfig,
    pages: List<PageItem>,
    composedSheets: List<ComposedSheet>,
    currentDraftId: String?,
    activeExportFilter: SheetExportFilter,
    requestPrintNotificationPermission: ((() -> Unit) -> Unit),
    onDismiss: () -> Unit
) {
    PrintStationDialog(
        documentName = documentName,
        config = config,
        pages = pages,
        sheets = composedSheets,
        sheetCount = composedSheets.size,
        draftKey = currentDraftId ?: documentName,
        savedPrintSettings = config.printSettings,
        initialFilter = activeExportFilter,
        hasActiveDocument = composedSheets.isNotEmpty(),
        onSavePrintSettings = { updated -> viewModel.updateDraftPrintSettings(updated) },
        onPrepareSpoolPdf = { filter, colorMode, selectedSheets, paperOverride, orientationOverride, qualityPreset, printCropRect, layoutModeOverride, impositionOrderOverride, marginPtOverride, spacingPtOverride, showCutLinesOverride ->
            viewModel.prepareSpoolPdfForPrintStation(
                context = context,
                filter = filter,
                isEcoModeOverride = colorMode == com.example.print.PrintStationColorMode.MONOCHROME,
                selectedOneBasedSheets = selectedSheets,
                paperSizeOverride = paperOverride,
                orientationOverride = orientationOverride,
                pdfOptimizationPreset = qualityPreset,
                printCropRect = printCropRect,
                layoutModeOverride = layoutModeOverride,
                impositionOrderOverride = impositionOrderOverride,
                marginPtOverride = marginPtOverride,
                spacingPtOverride = spacingPtOverride,
                showCutLinesOverride = showCutLinesOverride
            )
        },
        onLaunchSystemSpooler = { filter ->
            onDismiss()
            requestPrintNotificationPermission {
                viewModel.printExportedPdf(context, filter) {}
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
internal fun PdfEditorQuickPrintDialogHost(
    context: Context,
    viewModel: PageWeaverViewModel,
    totalSheets: Int,
    runEditorPrintWithWifiCheck: (() -> Unit) -> Unit,
    requestPrintNotificationPermission: ((() -> Unit) -> Unit),
    onDismiss: () -> Unit
) {
    QuickPrintSequencePopup(
        totalSheets = totalSheets,
        onPrintOdd = {
            runEditorPrintWithWifiCheck {
                requestPrintNotificationPermission {
                    viewModel.printOddSheets(context) {}
                }
            }
        },
        onPrintEven = {
            runEditorPrintWithWifiCheck {
                requestPrintNotificationPermission {
                    viewModel.printEvenSheets(context) {}
                }
            }
        },
        onPrintCustomSequence = { sequence, label ->
            runEditorPrintWithWifiCheck {
                requestPrintNotificationPermission {
                    viewModel.printCustomSheetSequence(
                        context = context,
                        oneBasedSequence = sequence,
                        sequenceLabel = label
                    )
                }
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
internal fun PdfEditorPrinterScannerDialogHost(
    context: Context,
    viewModel: PageWeaverViewModel,
    isNewDocument: Boolean,
    onDismiss: () -> Unit
) {
    PrinterScannerDialog(
        onImportScannedFiles = { files ->
            if (files.isNotEmpty()) {
                viewModel.importScannedUris(
                    context = context,
                    rawUris = files.map { file ->
                        com.example.util.AndroidCompatUtils.safeFileProviderUri(context, file)
                            ?: Uri.fromFile(file)
                    },
                    isNewDocument = isNewDocument
                )
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
internal fun BoxScope.PdfEditorFocusModePill(
    isFocusMode: Boolean,
    onExitFocusMode: () -> Unit
) {
        val focusReducedMotion = rememberIsReducedMotionEnabled()
        val focusSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
        AnimatedVisibility(
            visible = isFocusMode,
            enter = if (focusReducedMotion || focusSpeedScale <= 0f) {
                androidx.compose.animation.EnterTransition.None
            } else {
                fadeIn(animationSpec = ExpressiveMotion.scaledTween(130, focusSpeedScale, false)) +
                    scaleIn(initialScale = 0.86f, animationSpec = ExpressiveMotion.scaledSpring(0.80f, 620f, focusSpeedScale, false)) +
                    slideInVertically(animationSpec = ExpressiveMotion.scaledSpring(0.86f, 560f, focusSpeedScale, false)) { it / 2 }
            },
            exit = if (focusReducedMotion || focusSpeedScale <= 0f) {
                androidx.compose.animation.ExitTransition.None
            } else {
                fadeOut(animationSpec = ExpressiveMotion.scaledTween(105, focusSpeedScale, false)) +
                    scaleOut(targetScale = 0.88f, animationSpec = ExpressiveMotion.scaledTween(115, focusSpeedScale, false)) +
                    slideOutVertically(animationSpec = ExpressiveMotion.scaledTween(120, focusSpeedScale, false)) { it / 2 }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
        ) {
            val focusIsLightTone = com.example.ui.theme.LocalIsLightCanvasTone.current
            val focusBlurActive = com.example.ui.theme.LocalMaterialBlurEnabled.current
            val focusSpecularRim = rememberUnifiedSpecularRim(isLightTone = focusIsLightTone, strong = true)
            val focusContainerColor = if (focusBlurActive) {
                themedFloatingGlassTintColor(MaterialTheme.colorScheme.primaryContainer, isFloatingBar = true)
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
            val focusContentColor = with(com.example.ui.theme.ContrastEngine) {
                    val container = MaterialTheme.colorScheme.primaryContainer
                    val a = (container.alpha * 255f + 0.5f).toInt()
                    val r = (container.red * 255f + 0.5f).toInt()
                    val g = (container.green * 255f + 0.5f).toInt()
                    val b = (container.blue * 255f + 0.5f).toInt()
                    Color(bestContrastingInkArgb(packArgb(a, r, g, b)))
                }
            Surface(
                onClick = { onExitFocusMode() },
                shape = CircleShape,
                color = focusContainerColor,
                contentColor = focusContentColor,
                shadowElevation = if (focusBlurActive) 0.dp else 6.dp,
                border = BorderStroke(
                    1.1.dp,
                    if (focusBlurActive) focusSpecularRim else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                ),
                modifier = Modifier.android16BackdropBlur(
                    cornerRadius = 28.dp,
                    shape = CircleShape,
                    isButton = true
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Visibility,
                        contentDescription = null,
                        tint = focusContentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        com.example.util.tr("Exit Focus Mode"),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        color = focusContentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
}
