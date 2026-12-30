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
import androidx.compose.foundation.layout.BoxWithConstraints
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


@Composable
internal fun PdfEditorSavingsOverlay(
    pagesCount: Int,
    composedSheets: List<com.example.model.ComposedSheet>,
    config: SheetConfig,
    userPrefs: com.example.model.UserPreferences,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    snackbarHostState: SnackbarHostState,
    onUpdateConfig: (SheetConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
            PrintSavingsDialog(
                originalPageCount = pagesCount,
                composedSheetCount = composedSheets.size,
                layoutLabel = config.layoutMode.label,
                composedSheets = composedSheets,
                isEcoMode = config.isEcoMode,
                currencySymbol = userPrefs.defaultCurrencySymbol,
                initialCostPerSheet = userPrefs.defaultCostPerSheet,
                config = config,
                onToggleEcoMode = {
                    onUpdateConfig(config.copy(isEcoMode = !config.isEcoMode))
                },
                onUpdateConfig = { updatedConfig ->
                    onUpdateConfig(updatedConfig)
                },
                onDismiss = onDismiss,
                onShareSummary = { shareText ->
                    try {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, com.example.util.LocaleHelper.translate("PDF Imposition Savings Report"))
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, com.example.util.LocaleHelper.translate("Share Savings Report")))
                    } catch (_: Exception) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(com.example.util.LocaleHelper.translate("No sharing app available on this device."))
                        }
                    }
                }
            )

}

@Composable
internal fun PdfEditorCelebrationOverlay(
    celebrationFileName: String,
    celebrationUri: Uri?,
    celebrationFile: File?,
    composedSheetCount: Int,
    pageCount: Int,
    config: SheetConfig,
    activeExportOptions: ExportOptions,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    snackbarHostState: SnackbarHostState,
    onShareViaViewModel: (String, (File?) -> Unit) -> Unit,
    onPrint: () -> Unit,
    onSaveToDrive: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
            FreshOffThePressCelebrationDialog(
                fileName = celebrationFileName,
                sheetCount = composedSheetCount,
                pageCount = pageCount,
                config = config,
                exportedUri = celebrationUri,
                exportedFile = celebrationFile,
                onOpenPdf = {
                    onDismiss()
                    val targetCelebrationFile = celebrationFile
                    val resolvedMime = celebrationUri?.let { uri ->
                        runCatching { context.contentResolver.getType(uri) }.onFailure { com.example.util.AppLogger.d("PdfEditorScreen", "Operation failed", it) }.getOrNull()
                    }?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
                        ?: ExportFormat.getMimeTypeForFileName(celebrationFileName).takeIf { it != "application/octet-stream" }
                        ?: activeExportOptions.format.mimeType
                    val targetUri = celebrationUri
                    if (targetUri != null) {
                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(targetUri, resolvedMime)
                            clipData = ClipData.newRawUri(celebrationFileName, targetUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            if (AndroidCompatUtils.findActivity(context) == null) {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        }
                        val opened = AndroidCompatUtils.safeStartActivity(context, viewIntent) ||
                            AndroidCompatUtils.safeStartActivity(
                                context,
                                Intent.createChooser(
                                    viewIntent,
                                    com.example.util.LocaleHelper.translate("Open Exported File")
                                ).apply {
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    if (AndroidCompatUtils.findActivity(context) == null) {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                }
                            )
                        if (!opened) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(com.example.util.LocaleHelper.translate("No external viewer installed for this file type."))
                            }
                        }
                    } else if (targetCelebrationFile != null) {
                        com.example.util.PdfPrintHelper.sharePdfFile(
                            context = context,
                            file = targetCelebrationFile,
                            chooserTitle = com.example.util.LocaleHelper.translate("Open Exported File")
                        )
                    }
                },
                onShare = {
                    onDismiss()
                    val targetCelebrationFile = celebrationFile
                    if (targetCelebrationFile != null) {
                        com.example.util.PdfPrintHelper.sharePdfFile(
                            context = context,
                            file = targetCelebrationFile,
                            chooserTitle = com.example.util.LocaleHelper.translate("Share Exported File")
                        )
                    } else {
                        onShareViaViewModel(celebrationFileName) { file ->
                            if (file != null) {
                                com.example.util.PdfPrintHelper.sharePdfFile(
                                    context = context,
                                    file = file,
                                    chooserTitle = com.example.util.LocaleHelper.translate("Share Exported File")
                                )
                            }
                        }
                    }
                },
                onPrint = {
                    onDismiss()
                    onPrint()
                },
                onSaveToDrive = {
                    onDismiss()
                    onSaveToDrive(celebrationFileName)
                },
                onDismiss = { onDismiss() }
            )

}

@Composable
internal fun PdfEditorWorkspaceTourOverlay(
    documentName: String,
    pageCount: Int,
    sheetCount: Int,
    config: SheetConfig,
    isWorkspaceTourReplay: Boolean,
    userPrefsManager: UserPreferencesManager,
    onLoadSamplePublication: () -> Unit,
    onUpdateConfig: (SheetConfig) -> Unit,
    onOpenLiveSchematics: () -> Unit,
    onOpenQuickPrintFilter: () -> Unit,
    onFinish: () -> Unit
) {
            WorkspaceInteractiveTourOverlay(
                documentName = documentName,
                pageCount = pageCount,
                sheetCount = sheetCount,
                config = config,
                isReplay = isWorkspaceTourReplay,
                onMarkShownOnce = {
                    if (!isWorkspaceTourReplay) {
                        userPrefsManager.markWorkspaceTutorialCompleted()
                    }
                },
                onLoadSamplePublication = {
                    onLoadSamplePublication()
                },
                onApplyLayoutDivision = { mode, order ->
                    onUpdateConfig(
                        config.copy(
                            layoutMode = mode,
                            impositionOrder = order
                        )
                    )
                },
                onApplyMarginsDemo = { enabled ->
                    onUpdateConfig(
                        if (enabled) {
                            config.copy(
                                drawMargins = true,
                                marginPt = 12f,
                                spacingPt = 10f,
                                showCutLines = true
                            )
                        } else {
                            config.copy(
                                drawMargins = false,
                                marginPt = 0f,
                                spacingPt = 0f,
                                showCutLines = false
                            )
                        }
                    )
                },
                onOpenLiveSchematics = {
                    onOpenLiveSchematics()
                },
                onOpenQuickPrintFilter = {
                    onOpenQuickPrintFilter()
                },
                onFinish = {
                    onFinish()
                }
            )

}

@Composable
internal fun EditorBookletSignatureBanner(
    missingPages: Int,
    compact: Boolean,
    cornerRadius: androidx.compose.ui.unit.Dp,
    onAddBlankPages: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 2.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (compact) {
                    "${com.example.util.tr("Booklet signature needs a multiple of 4 pages")} (+$missingPages)"
                } else {
                    "${com.example.util.tr("Booklet signature needs a multiple of 4 pages")} (+$missingPages ${com.example.util.tr("needed")})"
                },
                style = MaterialTheme.typography.bodySmall,
                fontSize = if (compact) 11.sp else 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
            TextButton(
                onClick = onAddBlankPages,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    "+${com.example.util.tr("Add")} $missingPages ${com.example.util.tr("Blank")}",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 11.sp else 11.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
