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
import com.example.ui.theme.liquidFrostedPanel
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
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import android.content.Intent
import java.io.File

enum class EditorMode {
    IMPOSE,
    READ_AND_EDIT_OCR
}

private data class CreateTypedDocumentRequest(
    val fileName: String,
    val mimeType: String
)

private class CreateTypedDocumentContract :
    ActivityResultContract<CreateTypedDocumentRequest, Uri?>() {
    override fun createIntent(context: Context, input: CreateTypedDocumentRequest): Intent {
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = input.mimeType
            putExtra(Intent.EXTRA_TITLE, input.fileName)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK) intent?.data else null
    }
}

@Composable
fun PdfEditorScreen(
    viewModel: PageWeaverViewModel,
    windowSizeClass: WindowSizeClass? = null,
    onBackToHome: () -> Unit,
    onLaunchScanner: () -> Unit = {},
    onOpenSmartCopy: () -> Unit = {},
    forceShowWorkspaceTutorial: Boolean = false,
    onWorkspaceTutorialConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userPrefsManager = remember { UserPreferencesManager.getInstance(context) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val requestPrintNotificationPermission = rememberPrintNotificationPermissionRequester()

    val pages by viewModel.pages.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val selectedPageId by viewModel.selectedPageId.collectAsStateWithLifecycle()
    val selectedPageIds by viewModel.selectedPageIds.collectAsStateWithLifecycle()
    val documentName by viewModel.documentName.collectAsStateWithLifecycle()
    val currentDraftId by viewModel.currentDraftId.collectAsStateWithLifecycle()
    val draftSaveStatus by viewModel.draftSaveStatus.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val composedSheets by viewModel.composedSheets.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val userPrefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()

    // Dialog & Surface States
    var showCropDialog by remember { mutableStateOf(false) }
    var cropTargetPage by remember { mutableStateOf<PageItem?>(null) }
    var recentlyCroppedPageIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var cropLandingNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(cropLandingNonce) {
        if (cropLandingNonce > 0) {
            kotlinx.coroutines.delay(1350)
            recentlyCroppedPageIds = emptySet()
        }
    }
    var showReorderDialog by rememberSaveable { mutableStateOf(false) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var settingsSheetInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var activeRuleStudioTab by rememberSaveable { mutableStateOf<WorkspaceRuleTab?>(null) }
    var showBarCustomizerSheet by rememberSaveable { mutableStateOf(false) }
    var barCustomizerInitialScope by rememberSaveable { mutableStateOf(BarCustomizerScope.WORKSPACE) }
    var isFocusMode by rememberSaveable { mutableStateOf(false) }
    var showExportWorkflow by rememberSaveable { mutableStateOf(false) }
    var showMetadataSettings by rememberSaveable { mutableStateOf(false) }
    var showSavingsDialog by rememberSaveable { mutableStateOf(false) }
    var showPrintStation by rememberSaveable { mutableStateOf(false) }
    var showQuickPrintPopup by rememberSaveable { mutableStateOf(false) }
    var showScanSourceChooser by rememberSaveable { mutableStateOf(false) }
    var showPrinterScannerDialog by rememberSaveable { mutableStateOf(false) }
    var pendingWifiPrintAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showEditorWifiPrompt by remember { mutableStateOf(false) }
    val handleScanRequest: () -> Unit = { showScanSourceChooser = true }
    fun runEditorPrintWithWifiCheck(action: () -> Unit) {
        if (WifiTurnOnHelper.isWifiEnabled(context)) {
            action()
        } else {
            pendingWifiPrintAction = action
            showEditorWifiPrompt = true
        }
    }
    var showWorkspaceTour by remember {
        mutableStateOf(!userPrefsManager.hasCompletedWorkspaceTutorial() || forceShowWorkspaceTutorial)
    }
    var isWorkspaceTourReplay by remember {
        mutableStateOf(forceShowWorkspaceTutorial && userPrefsManager.hasCompletedWorkspaceTutorial())
    }
    val currentOnWorkspaceTutorialConsumed by rememberUpdatedState(onWorkspaceTutorialConsumed)
    LaunchedEffect(forceShowWorkspaceTutorial) {
        if (forceShowWorkspaceTutorial) {
            isWorkspaceTourReplay = userPrefsManager.hasCompletedWorkspaceTutorial()
            showWorkspaceTour = true
            currentOnWorkspaceTutorialConsumed()
        }
    }
    var activeExportFilter by rememberSaveable { mutableStateOf(SheetExportFilter.ALL) }
    var activeExportFileName by rememberSaveable { mutableStateOf("") }
    var activeExportOptions by remember { mutableStateOf(ExportOptions()) }
    var activeExportConfig by remember { mutableStateOf<SheetConfig?>(null) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var showCustomGridDialog by rememberSaveable { mutableStateOf(false) }
    var editorMode by rememberSaveable { mutableStateOf(EditorMode.IMPOSE) }
    var showCelebrationDialog by remember { mutableStateOf(false) }
    var celebrationFileName by remember { mutableStateOf("") }
    var celebrationUri by remember { mutableStateOf<Uri?>(null) }
    var celebrationFile by remember { mutableStateOf<File?>(null) }

    // Multi-file Pickers: Add pages to current workspace (PDFs, Images, or mixed)
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importDocuments(context, uris, isNewDocument = false)
        }
    }

    val importPdfsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importDocuments(context, uris, isNewDocument = false)
        }
    }

    val importImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importDocuments(context, uris, isNewDocument = false)
        }
    }

    // New Document File Picker: Starts fresh new workspace
    val newDocumentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.startNewDocumentWithUris(context, uris)
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = CreateTypedDocumentContract()
    ) { uri: Uri? ->
        if (uri != null) {
            val targetName = activeExportFileName.ifBlank {
                viewModel.getSuggestedExportFileName(activeExportOptions.format)
            }
            viewModel.exportToUri(
                context = context,
                uri = uri,
                filter = activeExportFilter,
                fileName = targetName,
                options = activeExportOptions,
                overrideConfig = activeExportConfig
            ) { success ->
                if (success) {
                    exportError = null
                    showExportWorkflow = false
                    celebrationFileName = targetName
                    celebrationUri = uri
                    celebrationFile = null
                    showCelebrationDialog = true
                } else {
                    exportError = com.example.util.LocaleHelper.translate("Could not write file to chosen storage location.")
                }
            }
        }
    }

    val launchImportPdfs: () -> Unit = {
        AndroidCompatUtils.safeLaunchActivityResult(
            context = context,
            fallbackMessage = com.example.util.LocaleHelper.translate("No document picker app is available on this device.")
        ) {
            importPdfsLauncher.launch(DocumentImportConverter.SUPPORTED_DOCUMENT_MIME_TYPES)
        }
    }
    val launchImportImages: () -> Unit = {
        val launched = AndroidCompatUtils.safeLaunchActivityResult(
            context = context,
            onError = {}
        ) {
            importImagesLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        if (!launched) {
            AndroidCompatUtils.safeLaunchActivityResult(
                context = context,
                fallbackMessage = com.example.util.LocaleHelper.translate("No photo or document picker app is available on this device.")
            ) {
                importPdfsLauncher.launch(arrayOf("image/*"))
            }
        }
    }
    val launchPdfPicker: () -> Unit = {
        AndroidCompatUtils.safeLaunchActivityResult(
            context = context,
            fallbackMessage = com.example.util.LocaleHelper.translate("No document picker app is available on this device.")
        ) {
            pdfPickerLauncher.launch(DocumentImportConverter.SUPPORTED_DOCUMENT_MIME_TYPES)
        }
    }
    val launchNewDocumentPicker: () -> Unit = {
        AndroidCompatUtils.safeLaunchActivityResult(
            context = context,
            fallbackMessage = com.example.util.LocaleHelper.translate("No document picker app is available on this device.")
        ) {
            newDocumentPickerLauncher.launch(DocumentImportConverter.SUPPORTED_DOCUMENT_MIME_TYPES)
        }
    }
    val launchCreateDocument: (CreateTypedDocumentRequest) -> Unit = { request ->
        val launched = AndroidCompatUtils.safeLaunchActivityResult(
            context = context,
            fallbackMessage = com.example.util.LocaleHelper.translate("No file manager is available to save files on this device.")
        ) {
            createDocumentLauncher.launch(request)
        }
        if (!launched) {
            exportError = com.example.util.LocaleHelper.translate("No file manager is available to save files on this device.")
        }
    }

    var isInspectorCollapsed by remember { mutableStateOf(false) }
    var isWorkspaceArrangeMode by remember { mutableStateOf(false) }
    var showWorkspaceAddDrawer by remember { mutableStateOf(false) }
    var showShapeControlsDialog by remember { mutableStateOf(false) }
    val workspaceDragState = rememberWorkspaceDragDropState()
    val workspaceLayout = userPrefs.workspaceLayoutConfig
    val expressiveMorphConfig = userPrefs.expressiveMorphConfig

    val updateExpressiveMorphConfig: (ExpressiveMorphConfig) -> Unit = { nextMorph ->
        viewModel.saveUserPreferences(
            newPreferences = userPrefs.copy(expressiveMorphConfig = nextMorph),
            applyToCurrent = false,
            applyToAllDrafts = false
        )
    }
    val onToggleElementMorphBlock: (String) -> Unit = { key ->
        updateExpressiveMorphConfig(expressiveMorphConfig.toggleElementBlocked(key))
    }
    val onToggleSectionMorphBlock: (ExpressiveMorphUiSection) -> Unit = { section ->
        updateExpressiveMorphConfig(expressiveMorphConfig.toggleSectionBlocked(section))
    }

    LaunchedEffect(isWorkspaceArrangeMode) {
        if (!isWorkspaceArrangeMode) {
            showWorkspaceAddDrawer = false
            workspaceDragState.cancelDrag()
        }
    }

    val updateWorkspacePrefs: (List<String>, List<String>, WorkspaceLayoutConfig) -> Unit =
        { nextTop, nextBottom, nextLayout ->
            viewModel.saveUserPreferences(
                newPreferences = userPrefs.copy(
                    workspaceTopBarActions = nextTop,
                    workspaceBottomBarActions = nextBottom,
                    workspaceLayoutConfig = nextLayout
                ),
                applyToCurrent = false,
                applyToAllDrafts = false
            )
        }
    val updateWorkspaceLayout: (WorkspaceLayoutConfig) -> Unit = { nextLayout ->
        updateWorkspacePrefs(userPrefs.workspaceTopBarActions, userPrefs.workspaceBottomBarActions, nextLayout)
    }
    val onDeleteTopAction: (String) -> Unit = { actionId ->
        val nextTop = userPrefs.workspaceTopBarActions.filterNot { it == actionId }
        updateWorkspacePrefs(nextTop, userPrefs.workspaceBottomBarActions, workspaceLayout)
    }
    val onDeleteBottomAction: (String) -> Unit = { actionId ->
        val nextBottom = userPrefs.workspaceBottomBarActions.filterNot { it == actionId }
        updateWorkspacePrefs(userPrefs.workspaceTopBarActions, nextBottom, workspaceLayout)
    }
    val onResizeElement: (String, Float, Float, WorkspaceElementSize) -> Unit = { elementKey, dxDp, dyDp, baseSize ->
        updateWorkspaceLayout(workspaceLayout.resizeElement(elementKey, dxDp, dyDp, baseSize))
    }
    val onResizeModulePanel: (WorkspaceModuleId, Float) -> Unit = { moduleId, dyDp ->
        if (moduleId == WorkspaceModuleId.SHEET_CANVAS) {
            updateWorkspaceLayout(workspaceLayout.adjustCanvasWeight(workspaceLayout.canvasWeight + dyDp * 0.004f))
        } else {
            val current = workspaceLayout.sizeOf(moduleId)
            val nextSize = if (dyDp > 0f) {
                when (current) {
                    WorkspaceModuleSize.COMPACT -> WorkspaceModuleSize.NORMAL
                    WorkspaceModuleSize.NORMAL -> WorkspaceModuleSize.EXPANDED
                    WorkspaceModuleSize.EXPANDED -> WorkspaceModuleSize.EXPANDED
                }
            } else {
                when (current) {
                    WorkspaceModuleSize.EXPANDED -> WorkspaceModuleSize.NORMAL
                    WorkspaceModuleSize.NORMAL -> WorkspaceModuleSize.COMPACT
                    WorkspaceModuleSize.COMPACT -> WorkspaceModuleSize.COMPACT
                }
            }
            if (nextSize != current) {
                updateWorkspaceLayout(workspaceLayout.setSize(moduleId, nextSize))
            }
        }
    }
    val handleWorkspaceDrop: (WorkspaceDragPayload, WorkspaceDropZoneId) -> Unit = { payload, target ->
        when (payload) {
            is WorkspaceDragPayload.ActionButton -> {
                val rawId = payload.actionId.removePrefix("top_").removePrefix("bottom_")
                val item = WorkspaceBarItem.fromId(rawId)
                var nextTop = userPrefs.workspaceTopBarActions
                var nextBottom = userPrefs.workspaceBottomBarActions
                when (target) {
                    WorkspaceDropZoneId.TOP_BAR_ACTIONS -> {
                        if (item == null || item.isTopBarAllowed) {
                            if (rawId !in nextTop) nextTop = nextTop + rawId
                            if (payload.sourceZone == WorkspaceDropZoneId.BOTTOM_DOCK_ACTIONS) {
                                nextBottom = nextBottom.filterNot { it == rawId }
                            }
                        }
                    }
                    WorkspaceDropZoneId.BOTTOM_DOCK_ACTIONS -> {
                        if (item == null || item.isBottomBarAllowed) {
                            if (rawId !in nextBottom) nextBottom = nextBottom + rawId
                            if (payload.sourceZone == WorkspaceDropZoneId.TOP_BAR_ACTIONS) {
                                nextTop = nextTop.filterNot { it == rawId }
                            }
                        }
                    }
                    else -> Unit
                }
                updateWorkspacePrefs(nextTop, nextBottom, workspaceLayout)
            }

            is WorkspaceDragPayload.ActionGroup -> {
                var nextTop = userPrefs.workspaceTopBarActions
                var nextBottom = userPrefs.workspaceBottomBarActions
                when (target) {
                    WorkspaceDropZoneId.TOP_BAR_ACTIONS -> {
                        val addable = payload.group.itemIds.filter { id ->
                            val item = WorkspaceBarItem.fromId(id)
                            (item == null || item.isTopBarAllowed) && id !in nextTop
                        }
                        nextTop = nextTop + addable
                    }
                    WorkspaceDropZoneId.BOTTOM_DOCK_ACTIONS -> {
                        val addable = payload.group.itemIds.filter { id ->
                            val item = WorkspaceBarItem.fromId(id)
                            (item == null || item.isBottomBarAllowed) && id !in nextBottom
                        }
                        nextBottom = nextBottom + addable
                    }
                    else -> Unit
                }
                updateWorkspacePrefs(nextTop, nextBottom, workspaceLayout)
            }

            is WorkspaceDragPayload.ModulePanel -> {
                val slotIdx = target.slotIndexOrNull()
                if (slotIdx != null) {
                    updateWorkspaceLayout(workspaceLayout.moveModuleToIndex(payload.moduleId, slotIdx))
                }
            }
        }
    }
    val onQuickAddButton: (WorkspaceBarItem) -> Unit = { item ->
        var nextTop = userPrefs.workspaceTopBarActions
        var nextBottom = userPrefs.workspaceBottomBarActions
        val inTop = item.id in nextTop
        val inBottom = item.id in nextBottom
        when {
            !inTop && item.isTopBarAllowed && !workspaceLayout.isMinimized(WorkspaceModuleId.TOP_HEADER) -> {
                nextTop = nextTop + item.id
            }
            !inBottom && item.isBottomBarAllowed -> {
                nextBottom = nextBottom + item.id
            }
            !inTop && item.isTopBarAllowed -> {
                nextTop = nextTop + item.id
            }
        }
        updateWorkspacePrefs(nextTop, nextBottom, workspaceLayout)
    }
    val onQuickAddGroup: (WorkspaceButtonGroup) -> Unit = { group ->
        var nextTop = userPrefs.workspaceTopBarActions
        var nextBottom = userPrefs.workspaceBottomBarActions
        val preferBottom = !workspaceLayout.isMinimized(WorkspaceModuleId.BOTTOM_DOCK)
        if (preferBottom) {
            val addable = group.itemIds.filter { id ->
                val item = WorkspaceBarItem.fromId(id)
                (item == null || item.isBottomBarAllowed) && id !in nextBottom
            }
            nextBottom = nextBottom + addable
        } else {
            val addable = group.itemIds.filter { id ->
                val item = WorkspaceBarItem.fromId(id)
                (item == null || item.isTopBarAllowed) && id !in nextTop
            }
            nextTop = nextTop + addable
        }
        updateWorkspacePrefs(nextTop, nextBottom, workspaceLayout)
    }
    val onResetWorkspace: () -> Unit = {
        updateWorkspacePrefs(
            WorkspaceBarItem.DEFAULT_TOP_BAR,
            WorkspaceBarItem.DEFAULT_BOTTOM_BAR,
            WorkspaceLayoutConfig.DEFAULT
        )
    }
    val canResetWorkspace = workspaceLayout != WorkspaceLayoutConfig.DEFAULT ||
        userPrefs.workspaceTopBarActions != WorkspaceBarItem.DEFAULT_TOP_BAR ||
        userPrefs.workspaceBottomBarActions != WorkspaceBarItem.DEFAULT_BOTTOM_BAR

    // Prioritized, crash-safe Predictive Back handlers:
    // 1) Sub-overlays / Edit Mode Add Drawer / Edit Mode / Focus Mode / OCR Reader dismiss cleanly without leaving the workspace.
    // 2) Main Workspace Editor previews a live seekable back animation and auto-saves draft before returning to Home.
    val hasEditorSubOverlay = showCelebrationDialog ||
        showMetadataSettings ||
        showCropDialog ||
        showReorderDialog ||
        activeRuleStudioTab != null ||
        showBarCustomizerSheet ||
        showShapeControlsDialog ||
        showWorkspaceAddDrawer ||
        showSettingsSheet ||
        showExportWorkflow ||
        showSavingsDialog ||
        showPrintStation ||
        showQuickPrintPopup ||
        showEditorWifiPrompt ||
        showCustomGridDialog ||
        isWorkspaceArrangeMode ||
        workspaceLayout.engagedModule != null ||
        isFocusMode ||
        editorMode == EditorMode.READ_AND_EDIT_OCR

    val subOverlayPredictiveBackState = rememberPredictiveBackState()

    // When no inline editor overlay is active, leave Predictive Back to NavHost so Android 14+
    // natively scrubs the Editor -> Home transition and reveals HomeScreen live underneath.
    SafePredictiveBackHandler(
        enabled = hasEditorSubOverlay,
        state = subOverlayPredictiveBackState
    ) {
        when {
            showEditorWifiPrompt -> {
                showEditorWifiPrompt = false
                pendingWifiPrintAction = null
            }
            showCelebrationDialog -> showCelebrationDialog = false
            showPrintStation -> showPrintStation = false
            showQuickPrintPopup -> showQuickPrintPopup = false
            showCustomGridDialog -> showCustomGridDialog = false
            showMetadataSettings -> showMetadataSettings = false
            showCropDialog -> {
                showCropDialog = false
                cropTargetPage = null
            }
            showReorderDialog -> showReorderDialog = false
            activeRuleStudioTab != null -> activeRuleStudioTab = null
            showShapeControlsDialog -> showShapeControlsDialog = false
            showWorkspaceAddDrawer -> showWorkspaceAddDrawer = false
            showBarCustomizerSheet -> showBarCustomizerSheet = false
            showSettingsSheet -> showSettingsSheet = false
            showExportWorkflow -> showExportWorkflow = false
            showSavingsDialog -> showSavingsDialog = false
            isWorkspaceArrangeMode -> isWorkspaceArrangeMode = false
            workspaceLayout.engagedModule != null -> updateWorkspaceLayout(workspaceLayout.copy(engagedModule = null))
            isFocusMode -> isFocusMode = false
            editorMode == EditorMode.READ_AND_EDIT_OCR -> editorMode = EditorMode.IMPOSE
        }
    }

    // Status notifications
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            if (msg.isNotBlank() && !msg.contains("Auto-save", ignoreCase = true)) {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(com.example.util.LocaleHelper.translate(msg))
            }
        }
    }

    val rootEditorBackCornerDpProvider = remember(subOverlayPredictiveBackState) {
        {
            com.example.ui.theme.PredictiveBackMath.computeCornerRadiusDp(
                subOverlayPredictiveBackState.visualProgress
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .predictiveBackTransform(subOverlayPredictiveBackState, clipCorners = false)
            .liveRoundedCornerClip(rootEditorBackCornerDpProvider)
            .then(
                if (com.example.ui.theme.LocalIsLiquidTheme.current) {
                    val liquidPalette = com.example.ui.theme.getMeshGlowPalette(com.example.ui.theme.LocalLiquidGlowPreset.current)
                    Modifier.background(liquidPalette.baseBackground)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.background)
                }
            )
    ) {
        val availableWidth = maxWidth
        val availableHeight = maxHeight
        val isLandscape = availableWidth > availableHeight
        val isWideScreen = availableWidth >= 600.dp || isLandscape
        val isCompactLandscapeHeight = isLandscape && availableHeight < 440.dp

        val editorBgHazeState = rememberHazeState()
        val editorBackdropHazeState = rememberHazeState()
        val editorWindowBlurReady = com.example.ui.theme.LocalWindowBlurReady.current
        val editorDisableHeavyShaders = com.example.ui.theme.LocalDisableHeavyShaders.current
        val editorBlurCaptureActive = (com.example.ui.theme.LocalIsLiquidTheme.current || com.example.ui.theme.LocalMaterialBlurEnabled.current) &&
            editorWindowBlurReady && !editorDisableHeavyShaders
        val editorInfographicTelemetry = remember(pages.size, composedSheets.size) {
            val totalPages = pages.size
            val totalSheets = composedSheets.size
            val savedPct = if (totalPages > 0 && totalSheets > 0 && totalPages > totalSheets) {
                (((totalPages - totalSheets).toFloat() / totalPages.toFloat()) * 100f).toInt().coerceIn(1, 95)
            } else {
                0
            }
            com.example.model.BackgroundInfographicTelemetry(
                totalDocs = if (totalPages > 0) 1 else 0,
                totalPages = totalPages,
                totalSheets = totalSheets,
                paperSavedPercent = savedPct
            )
        }

        val editorBackCornerDpProvider = remember(subOverlayPredictiveBackState) {
            {
                com.example.ui.theme.PredictiveBackMath.computeCornerRadiusDp(
                    subOverlayPredictiveBackState.visualProgress
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .liveRoundedCornerClip(editorBackCornerDpProvider)
                .then(
                    if (editorBlurCaptureActive) {
                        Modifier
                            .hazeSource(editorBgHazeState, zIndex = 0f)
                            .hazeSource(editorBackdropHazeState, zIndex = 0f)
                    } else {
                        Modifier
                    }
                )
        ) {
            if (com.example.ui.theme.LocalIsLiquidTheme.current) {
                com.example.ui.theme.LiveLiquidMeshBackground(
                    modifier = Modifier.fillMaxSize(),
                    preset = com.example.ui.theme.LocalLiquidGlowPreset.current,
                    intensity = com.example.ui.theme.LocalLiquidGlowIntensity.current,
                    tiltOffset = com.example.ui.theme.LocalLiquidTiltOffset.current
                )
            } else {
                ExpressiveHeaderBackdrop(modifier = Modifier.fillMaxSize())
            }

            com.example.ui.theme.PageWeaverInfographicBackdrop(
                target = com.example.model.BackgroundInfographicTarget.EDITOR,
                telemetry = editorInfographicTelemetry,
                modifier = Modifier.fillMaxSize()
            )
        }

        CompositionLocalProvider(
            LocalBackgroundHazeState provides editorBgHazeState,
            LocalBackdropHazeState provides editorBackdropHazeState
        ) {
        WorkspaceDragDropHost(
            dragState = workspaceDragState,
            modifier = Modifier.fillMaxSize()
        ) {
            WorkspaceEditModeBackdrop(visible = isWorkspaceArrangeMode && !isFocusMode)

            Column(modifier = Modifier.fillMaxSize()) {
            val reducedMotion = rememberIsReducedMotionEnabled()
            val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()

            if (isWideScreen) {
                val expressiveSubtitle = remember(config.layoutMode, config.paperSize, pages.size, composedSheets.size, draftSaveStatus) {
                    val saveLabel = when (draftSaveStatus) {
                        DraftSaveStatus.SAVING -> com.example.util.LocaleHelper.translate("Saving...")
                        DraftSaveStatus.SAVED -> com.example.util.LocaleHelper.translate("Saved")
                        DraftSaveStatus.IDLE -> "${pages.size}p ➔ ${composedSheets.size}sh"
                    }
                    "${config.layoutMode.label} • ${config.paperSize.name} • $saveLabel"
                }
                val isBookletExp = config.impositionOrder == ImpositionOrder.BOOKLET
                val missingBookletExp = if (isBookletExp && pages.isNotEmpty()) (4 - (pages.size % 4)) % 4 else 0
                val showBookletExp = isBookletExp && missingBookletExp > 0 && !isFocusMode
                val colorfulExp = LocalThemeColorfulPalette.current

                AnimatedVisibility(
                    visible = !isFocusMode && editorMode != EditorMode.READ_AND_EDIT_OCR,
                    enter = expressiveSpringExpand(reducedMotion, speedScale),
                    exit = expressiveSpringShrink(reducedMotion, speedScale)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        AnimatedVisibility(
                            visible = !workspaceLayout.isMinimized(WorkspaceModuleId.TOP_HEADER),
                            enter = expressiveSpringExpand(reducedMotion, speedScale),
                            exit = expressiveSpringShrink(reducedMotion, speedScale)
                        ) {
                            WorkspaceEditableModuleSlot(
                                moduleId = WorkspaceModuleId.TOP_HEADER,
                                slotIndex = 0,
                                layoutConfig = workspaceLayout,
                                isEditMode = isWorkspaceArrangeMode,
                                dragState = workspaceDragState,
                                onDeleteModule = { updateWorkspaceLayout(workspaceLayout.deleteModule(WorkspaceModuleId.TOP_HEADER)) },
                                onResizePanelDeltaDp = { dy -> onResizeModulePanel(WorkspaceModuleId.TOP_HEADER, dy) },
                                onDropPayload = handleWorkspaceDrop,
                                isSectionMorphBlocked = !expressiveMorphConfig.enabled || expressiveMorphConfig.isSectionBlocked(ExpressiveMorphUiSection.TOP_BAR),
                                onToggleSectionMorphBlock = { onToggleSectionMorphBlock(ExpressiveMorphUiSection.TOP_BAR) }
                            ) {
                                EditorExpressiveLandscapeTopBar(
                                    documentName = documentName,
                                    subtitle = expressiveSubtitle,
                                    canUndo = canUndo,
                                    canRedo = canRedo,
                                    topBarActions = userPrefs.workspaceTopBarActions,
                                    isFocusMode = isFocusMode,
                                    editorMode = editorMode,
                                    onSelectMode = { editorMode = it },
                                    onBack = {
                                        onBackToHome()
                                    },
                                    onRenameDocument = { viewModel.setDocumentName(it) },
                                    onOpenSettings = {
                                        settingsSheetInitialTab = 0
                                        showSettingsSheet = true
                                    },
                                    onToggleFocusMode = { isFocusMode = !isFocusMode },
                                    onDirectPrint = {
                                        showPrintStation = true
                                    },
                                    onDirectPrintDoublePress = {
                                        runEditorPrintWithWifiCheck {
                                            requestPrintNotificationPermission {
                                                viewModel.printExportedPdf(context, activeExportFilter) {}
                                            }
                                        }
                                    },
                                    onDirectPrintLongPress = {
                                        showQuickPrintPopup = true
                                    },
                                    onUndo = { viewModel.undo() },
                                    onRedo = { viewModel.redo() },
                                    onExportClick = {
                                        exportError = null
                                        showExportWorkflow = true
                                    },
                                    onToggleEditorMode = {
                                        editorMode = if (editorMode == EditorMode.IMPOSE) EditorMode.READ_AND_EDIT_OCR else EditorMode.IMPOSE
                                    },
                                    onOpenOrganiser = { showReorderDialog = true },
                                    onScanPages = handleScanRequest,
                                    onImportPdfs = launchImportPdfs,
                                    onImportImages = launchImportImages,
                                    onOpenBleedMarks = {
                                        activeRuleStudioTab = WorkspaceRuleTab.BLEED_MARKS
                                    },
                                    onOpenSavings = { showSavingsDialog = true },
                                    onOpenCustomGrid = { showCustomGridDialog = true },
                                    onSaveDraft = { viewModel.saveCurrentAsDraft(silent = false) },
                                    onNewDocument = launchNewDocumentPicker,
                                    onRotatePage = {
                                        val targetId = selectedPageId ?: pages.firstOrNull()?.id
                                        if (targetId != null) viewModel.rotatePage(targetId)
                                    },
                                    onCropPage = {
                                        val target = pages.find { it.id == selectedPageId } ?: pages.firstOrNull()
                                        if (target != null) {
                                            cropTargetPage = target
                                            showCropDialog = true
                                        }
                                    },
                                    onInsertBlankPage = {
                                        val targetIdx = pages.indexOfFirst { it.id == selectedPageId }.takeIf { it >= 0 } ?: pages.size
                                        viewModel.insertBlankPageAt(targetIdx)
                                    },
                                    onOpenBarCustomizer = {
                                        isWorkspaceArrangeMode = true
                                        showWorkspaceAddDrawer = true
                                    },
                                    onOpenMetadataSettings = { showMetadataSettings = true },
                                    isArrangeMode = isWorkspaceArrangeMode,
                                    onToggleArrangeMode = { isWorkspaceArrangeMode = !isWorkspaceArrangeMode },
                                    onOpenArrangeSheet = {
                                        isWorkspaceArrangeMode = true
                                        showWorkspaceAddDrawer = true
                                    },
                                    moduleSize = workspaceLayout.sizeOf(WorkspaceModuleId.TOP_HEADER),
                                    includeStatusBarInset = false
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                            contentAlignment = Alignment.Center
                        ) {
                            WorkspaceEditFloatingBar(
                                visible = isWorkspaceArrangeMode,
                                isAddDrawerOpen = showWorkspaceAddDrawer,
                                canReset = canResetWorkspace,
                                onToggleAddDrawer = { showWorkspaceAddDrawer = !showWorkspaceAddDrawer },
                                onResetWorkspace = onResetWorkspace,
                                onDone = { isWorkspaceArrangeMode = false },
                                morphConfig = expressiveMorphConfig,
                                onOpenShapeControls = { showShapeControlsDialog = true }
                            )
                        }

                        AnimatedVisibility(
                            visible = showBookletExp,
                            enter = expressiveSpringExpand(reducedMotion, speedScale),
                            exit = expressiveSpringShrink(reducedMotion, speedScale)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${com.example.util.tr("Booklet signature needs a multiple of 4 pages")} (+$missingBookletExp ${com.example.util.tr("needed")})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    TextButton(
                                        onClick = {
                                            viewModel.insertBlankPagesAtEnd(missingBookletExp)
                                        }
                                    ) {
                                        Text(
                                            "+${com.example.util.tr("Add")} $missingBookletExp ${com.example.util.tr("Blank")}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = pages.isNotEmpty() && !isWorkspaceArrangeMode && !isFocusMode && !isCompactLandscapeHeight,
                            enter = expressiveSpringExpand(reducedMotion, speedScale),
                            exit = expressiveSpringShrink(reducedMotion, speedScale)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                    .padding(horizontal = 12.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EditorWorkflowStepperBar(
                                    onScanPages = handleScanRequest,
                                    onOpenOrganiser = { showReorderDialog = true },
                                    onCropPage = {
                                        val target = pages.find { it.id == selectedPageId } ?: pages.firstOrNull()
                                        if (target != null) {
                                            cropTargetPage = target
                                            showCropDialog = true
                                        }
                                    },
                                    onOpenOcrReader = { editorMode = EditorMode.READ_AND_EDIT_OCR },
                                    onOpenPaperLayout = { activeRuleStudioTab = WorkspaceRuleTab.PAPER_LAYOUT },
                                    onOpenBleedMarks = { activeRuleStudioTab = WorkspaceRuleTab.BLEED_MARKS },
                                    onOpenCustomGrid = { showCustomGridDialog = true },
                                    onOpenPrintStation = { showPrintStation = true },
                                    onOpenSmartCopy = onOpenSmartCopy,
                                    onOpenExport = {
                                        exportError = null
                                        showExportWorkflow = true
                                    },
                                    onOpenSavings = { showSavingsDialog = true },
                                    modifier = Modifier.widthIn(max = 680.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = editorMode,
                transitionSpec = {
                    com.example.ui.theme.expressiveContentTransform(
                        reducedMotion = reducedMotion,
                        speedScale = speedScale,
                        slideDirection = if (targetState == EditorMode.READ_AND_EDIT_OCR) 1 else -1
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "editor_mode_transition"
            ) { currentMode ->
            if (currentMode == EditorMode.READ_AND_EDIT_OCR) {
                PdfReaderAndOcrView(
                    pages = pages,
                    onSaveTextEdit = { pageId, block -> viewModel.addOrUpdateTextEdit(pageId, block) },
                    onRemoveTextEdit = { pageId, blockId -> viewModel.removeTextEdit(pageId, blockId) },
                    onBackToImpose = { editorMode = EditorMode.IMPOSE },
                    documentName = documentName,
                    onOpenSettings = {
                        settingsSheetInitialTab = 2
                        showSettingsSheet = true
                    },
                    onToggleFocusMode = { isFocusMode = !isFocusMode },
                    isFocusMode = isFocusMode,
                    onDirectPrint = {
                        showPrintStation = true
                    },
                    onDirectPrintDoublePress = {
                        runEditorPrintWithWifiCheck {
                            requestPrintNotificationPermission {
                                viewModel.printExportedPdf(context, activeExportFilter) {}
                            }
                        }
                    },
                    onDirectPrintLongPress = {
                        showQuickPrintPopup = true
                    },
                    onExportClick = {
                        exportError = null
                        showExportWorkflow = true
                    },
                    onUpdateSpeakerNotes = { pageId, notes -> viewModel.updatePageSpeakerNotes(pageId, notes) },
                    onAddPageComment = { pageId, text, author -> viewModel.addPageComment(pageId, text, author) },
                    onToggleResolveComment = { pageId, commentId -> viewModel.toggleResolvePageComment(pageId, commentId) },
                    onDeletePageComment = { pageId, commentId -> viewModel.deletePageComment(pageId, commentId) },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isWideScreen) {
                // WIDE SCREEN & LANDSCAPE LAYOUT: Modular 3-Column Studio with Left/Right Swap, Resizing & Minimise
                val studioBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val inspectorComposable: @Composable () -> Unit = {
                    AnimatedVisibility(
                        visible = !isFocusMode && !workspaceLayout.isMinimized(WorkspaceModuleId.BOTTOM_DOCK),
                        enter = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.EnterTransition.None
                            else slideInHorizontally(
                                animationSpec = ExpressiveMotion.scaledSpring(0.64f, 460f, speedScale, false)
                            ) {
                                if (workspaceLayout.inspectorOnLeft) -it else it
                            } + fadeIn(animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, speedScale, false)),
                        exit = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.ExitTransition.None
                            else slideOutHorizontally(
                                animationSpec = ExpressiveMotion.scaledSpring(0.64f, 460f, speedScale, false)
                            ) {
                                if (workspaceLayout.inspectorOnLeft) -it else it
                            } + fadeOut(animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, speedScale, false))
                    ) {
                        val preferredWideWidth = workspaceLayout.inspectorWidthDp.dp.coerceIn(
                            if (isCompactLandscapeHeight) 204.dp else 240.dp,
                            (availableWidth * if (isCompactLandscapeHeight) 0.36f else 0.44f).coerceAtLeast(if (isCompactLandscapeHeight) 210.dp else 260.dp)
                        )
                        val targetInspectorWidth = when {
                            isInspectorCollapsed -> if (isCompactLandscapeHeight) 48.dp else 56.dp
                            else -> preferredWideWidth
                        }
                        val inspectorWidth by animateDpAsState(
                            targetValue = targetInspectorWidth,
                            animationSpec = ExpressiveMotion.scaledSpring(0.62f, 460f, speedScale, reducedMotion),
                            label = "inspector_width"
                        )
                        WorkspaceEditableModuleSlot(
                            moduleId = WorkspaceModuleId.BOTTOM_DOCK,
                            slotIndex = 3,
                            layoutConfig = workspaceLayout,
                            isEditMode = isWorkspaceArrangeMode,
                            dragState = workspaceDragState,
                            onDeleteModule = { updateWorkspaceLayout(workspaceLayout.deleteModule(WorkspaceModuleId.BOTTOM_DOCK)) },
                            onResizePanelDeltaDp = { dy -> onResizeModulePanel(WorkspaceModuleId.BOTTOM_DOCK, dy) },
                            onDropPayload = handleWorkspaceDrop,
                            isSectionMorphBlocked = !expressiveMorphConfig.enabled || expressiveMorphConfig.isSectionBlocked(ExpressiveMorphUiSection.BOTTOM_DOCK),
                            onToggleSectionMorphBlock = { onToggleSectionMorphBlock(ExpressiveMorphUiSection.BOTTOM_DOCK) },
                            modifier = Modifier
                                .width(inspectorWidth)
                                .fillMaxHeight()
                        ) {
                            ImpositionInspectorPanel(
                                config = config,
                                onSelectLayoutMode = { viewModel.setLayoutMode(it) },
                                onSelectImpositionOrder = { viewModel.setImpositionOrder(it) },
                                onSelectPaperSize = { viewModel.updateConfig(config.copy(paperSize = it)) },
                                onSelectOrientation = { viewModel.updateConfig(config.copy(orientation = it)) },
                                onMarginChange = { viewModel.setMargins(it) },
                                onGutterChange = { viewModel.setGutter(it) },
                                onToggleSafeZone = { viewModel.updateConfig(config.copy(showSafeZoneGuide = !config.showSafeZoneGuide)) },
                                onToggleBleed = { viewModel.updateConfig(config.copy(showBleedGuide = !config.showBleedGuide)) },
                                onToggleCropMarks = { viewModel.updateConfig(config.copy(showCutLines = !config.showCutLines)) },
                                onSetPosterGrid = { rows, cols -> viewModel.setPosterGrid(rows, cols) },
                                onRotate = {
                                    val targetId = selectedPageId ?: pages.firstOrNull()?.id
                                    if (targetId != null) viewModel.rotatePage(targetId)
                                },
                                onCrop = {
                                    val target = pages.find { it.id == selectedPageId } ?: pages.firstOrNull()
                                    if (target != null) {
                                        cropTargetPage = target
                                        showCropDialog = true
                                    }
                                },
                                onReorder = { showReorderDialog = true },
                                onDuplicate = {
                                    val targetId = selectedPageId ?: pages.firstOrNull()?.id
                                    if (targetId != null) viewModel.duplicatePage(targetId)
                                },
                                onDelete = {
                                    val targetId = selectedPageId ?: pages.firstOrNull()?.id
                                    if (targetId != null && pages.size > 1) viewModel.deletePage(targetId)
                                },
                                onInsertBlank = {
                                    val targetIdx = pages.indexOfFirst { it.id == selectedPageId }.takeIf { it >= 0 } ?: pages.size
                                    viewModel.insertBlankPageAt(targetIdx)
                                },
                                onScanPages = handleScanRequest,
                                onImportPdfs = launchImportPdfs,
                                onImportImages = launchImportImages,
                                onOpenFullSettings = {
                                    settingsSheetInitialTab = 0
                                    showSettingsSheet = true
                                },
                                onOpenMarginsControl = {
                                    activeRuleStudioTab = WorkspaceRuleTab.MARGINS
                                },
                                onOpenBleedMarks = {
                                    activeRuleStudioTab = WorkspaceRuleTab.BLEED_MARKS
                                },
                                onOpenCustomGrid = {
                                    showCustomGridDialog = true
                                },
                                onOpenBarCustomizer = {
                                    isWorkspaceArrangeMode = true
                                    showWorkspaceAddDrawer = true
                                },
                                onOpenMetadataSettings = {
                                    showMetadataSettings = true
                                },
                                onApplyPreset = { preset ->
                                    viewModel.updateConfig(preset.applyTo(config))
                                },
                                userPreferences = userPrefs,
                                draftsCount = drafts.size,
                                onSaveUserPreferences = { newPrefs, applyCurrent, applyDrafts ->
                                    viewModel.saveUserPreferences(
                                        newPreferences = newPrefs,
                                        applyToCurrent = applyCurrent,
                                        applyToAllDrafts = applyDrafts
                                    )
                                },
                                hasSelectedPage = selectedPageId != null,
                                canDelete = pages.size > 1,
                                isCollapsed = isInspectorCollapsed,
                                onToggleCollapse = { isInspectorCollapsed = !isInspectorCollapsed },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isFocusMode || workspaceLayout.isMinimized(WorkspaceModuleId.TOP_HEADER)) {
                                Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            } else Modifier
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(
                            start = if (isCompactLandscapeHeight) 6.dp else 10.dp,
                            end = if (isCompactLandscapeHeight) 6.dp else 10.dp,
                            top = if (isCompactLandscapeHeight) 0.dp else 2.dp,
                            bottom = studioBottomInset + if (isCompactLandscapeHeight) 4.dp else 8.dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscapeHeight) 6.dp else 8.dp)
                ) {
                    if (workspaceLayout.inspectorOnLeft) {
                        inspectorComposable()
                    }

                    AnimatedVisibility(
                        visible = !isFocusMode && !workspaceLayout.isMinimized(WorkspaceModuleId.PAGES_STRIP),
                        enter = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.EnterTransition.None
                            else slideInHorizontally(
                                animationSpec = ExpressiveMotion.scaledSpring(0.64f, 460f, speedScale, false)
                            ) { -it } + fadeIn(animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, speedScale, false)),
                        exit = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.ExitTransition.None
                            else slideOutHorizontally(
                                animationSpec = ExpressiveMotion.scaledSpring(0.64f, 460f, speedScale, false)
                            ) { -it } + fadeOut(animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, speedScale, false))
                    ) {
                        WorkspaceEditableModuleSlot(
                            moduleId = WorkspaceModuleId.PAGES_STRIP,
                            slotIndex = 1,
                            layoutConfig = workspaceLayout,
                            isEditMode = isWorkspaceArrangeMode,
                            dragState = workspaceDragState,
                            onDeleteModule = { updateWorkspaceLayout(workspaceLayout.deleteModule(WorkspaceModuleId.PAGES_STRIP)) },
                            onResizePanelDeltaDp = { dy -> onResizeModulePanel(WorkspaceModuleId.PAGES_STRIP, dy) },
                            onDropPayload = handleWorkspaceDrop,
                            isSectionMorphBlocked = !expressiveMorphConfig.enabled || expressiveMorphConfig.isSectionBlocked(ExpressiveMorphUiSection.PAGES_STRIP),
                            onToggleSectionMorphBlock = { onToggleSectionMorphBlock(ExpressiveMorphUiSection.PAGES_STRIP) },
                            fillContentWidth = false,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier.then(
                                    if (editorBlurCaptureActive) Modifier.hazeSource(editorBackdropHazeState, zIndex = 1f) else Modifier
                                )
                            ) {
                                OriginalPageStrip(
                                    pages = pages,
                                    selectedPageId = selectedPageId,
                                    selectedPageIds = selectedPageIds,
                                    isVerticalSidebar = true,
                                    onSelectPage = { viewModel.selectPage(it) },
                                    onTogglePageSelection = { viewModel.togglePageSelection(it) },
                                    onSelectAllPages = { viewModel.selectAllPages() },
                                    onClearPageSelection = { viewModel.clearMultiSelection() },
                                    onImportMore = launchPdfPicker,
                                    onScanPages = handleScanRequest,
                                    onImportPdfs = launchImportPdfs,
                                    onImportImages = launchImportImages,
                                    onMovePage = { from, to -> viewModel.movePage(from, to) },
                                    onMovePages = { movingIds, to -> viewModel.movePages(movingIds, to) },
                                    onRotatePage = { viewModel.rotatePage(it) },
                                    onRotateSelectedPages = { viewModel.rotatePages(selectedPageIds, it) },
                                    onDuplicateSelectedPages = { viewModel.duplicateSelectedPages(selectedPageIds) },
                                    onDeleteSelectedPages = { viewModel.deleteSelectedPages(selectedPageIds) },
                                    onInsertBlankAt = { viewModel.insertBlankPageAt(it) },
                                    onOpenOrganiser = { showReorderDialog = true },
                                    onSplitSpreads = { viewModel.splitLandscapeSpreads() },
                                    onNormalizeOrientations = { viewModel.normalizePageOrientations() },
                                    highlightedPageIds = recentlyCroppedPageIds,
                                    highlightNonce = cropLandingNonce
                                )
                            }
                        }
                    }

                    // Center Column: Full-Height Sheet Canvas
                    WorkspaceEditableModuleSlot(
                        moduleId = WorkspaceModuleId.SHEET_CANVAS,
                        slotIndex = 2,
                        layoutConfig = workspaceLayout,
                        isEditMode = isWorkspaceArrangeMode && !isFocusMode,
                        dragState = workspaceDragState,
                        onDeleteModule = { updateWorkspaceLayout(workspaceLayout.deleteModule(WorkspaceModuleId.SHEET_CANVAS)) },
                        onResizePanelDeltaDp = { dy -> onResizeModulePanel(WorkspaceModuleId.SHEET_CANVAS, dy) },
                        onDropPayload = handleWorkspaceDrop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (editorBlurCaptureActive) Modifier.hazeSource(editorBackdropHazeState, zIndex = 1f) else Modifier)
                        ) {
                            SheetCanvasView(
                                sheets = composedSheets,
                                config = config,
                                onImportClick = launchNewDocumentPicker,
                                onLoadSampleClick = { viewModel.loadSampleDocument() },
                                onToggleSheetOrientation = { viewModel.toggleSheetOrientation(it) },
                                onOpenBleedMarksConfig = {
                                    activeRuleStudioTab = WorkspaceRuleTab.BLEED_MARKS
                                },
                                onOpenLiveSchematics = {
                                    activeRuleStudioTab = WorkspaceRuleTab.MARGINS
                                },
                                onOpenImpositionDefaults = {
                                    activeRuleStudioTab = WorkspaceRuleTab.IMPOSITION_DEFAULTS
                                },
                                onToggleSafeZoneGuide = {
                                    viewModel.updateConfig(config.copy(showSafeZoneGuide = !config.showSafeZoneGuide))
                                },
                                onToggleBleedGuide = {
                                    viewModel.updateConfig(config.copy(showBleedGuide = !config.showBleedGuide))
                                },
                                onToggleCutLines = {
                                    viewModel.updateConfig(config.copy(showCutLines = !config.showCutLines))
                                },
                                onUpdateCellTransform = { pageId, scaleDelta, panX, panY ->
                                    viewModel.updateCellTransform(pageId, scaleDelta, panX, panY)
                                },
                                onResetCellTransform = { pageId ->
                                    viewModel.resetCellTransform(pageId)
                                },
                                onSwapPages = { sourceId, targetId ->
                                    viewModel.swapPages(sourceId, targetId)
                                },
                                onSelectPage = { pageId ->
                                    viewModel.selectPage(pageId)
                                },
                                selectedPageId = selectedPageId,
                                highlightedPageIds = recentlyCroppedPageIds,
                                highlightNonce = cropLandingNonce
                            )
                        }
                    }

                    if (!workspaceLayout.inspectorOnLeft) {
                        inspectorComposable()
                    }
                }
            } else {
                // MODULAR MATERIAL 3 EXPRESSIVE PORTRAIT WORKSPACE:
                // Every section (Top Header, Mode Switcher, Pages Strip, Sheet Canvas, Bottom Dock) can be
                // freely reorganised, rearranged, resized, minimised into restore pills, and engaged!
                val expressiveSubtitle = remember(
                    config.layoutMode,
                    config.impositionOrder,
                    config.posterGridCols,
                    config.posterGridRows,
                    config.paperSize,
                    draftSaveStatus
                ) {
                    val saveLabel = when (draftSaveStatus) {
                        DraftSaveStatus.SAVING -> com.example.util.LocaleHelper.translate("Saving...")
                        DraftSaveStatus.SAVED -> com.example.util.LocaleHelper.translate("Saved")
                        DraftSaveStatus.IDLE -> com.example.util.LocaleHelper.translate("Auto-save active")
                    }
                    val modeLabel = when (config.impositionOrder) {
                        ImpositionOrder.POSTER_TILING -> "${com.example.util.LocaleHelper.translate("Split 1 to N")} (${config.posterGridCols}×${config.posterGridRows})"
                        ImpositionOrder.POSTER_TILING_ALL -> "${com.example.util.LocaleHelper.translate("Split N")} (${config.posterGridCols}×${config.posterGridRows})"
                        ImpositionOrder.BOOKLET -> com.example.util.LocaleHelper.translate("Booklet")
                        ImpositionOrder.MINI_ZINE_8 -> com.example.util.LocaleHelper.translate("Mini-Zine")
                        ImpositionOrder.CUT_AND_STACK -> com.example.util.LocaleHelper.translate("Cut & Stack")
                        ImpositionOrder.STEP_AND_REPEAT -> com.example.util.LocaleHelper.translate("Step & Repeat")
                        ImpositionOrder.SEQUENTIAL -> config.layoutMode.label
                    }
                    "$modeLabel • ${config.paperSize.name} • $saveLabel"
                }
                val isBookletExp = config.impositionOrder == ImpositionOrder.BOOKLET
                val missingBookletExp = if (isBookletExp && pages.isNotEmpty()) (4 - (pages.size % 4)) % 4 else 0
                val showBookletExp = isBookletExp && missingBookletExp > 0 && !isFocusMode
                val orderedModules = remember(workspaceLayout.moduleOrder) { workspaceLayout.normalizedOrder() }
                val isCanvasVisible = isFocusMode || !workspaceLayout.isMinimized(WorkspaceModuleId.SHEET_CANVAS)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    if (!isFocusMode) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            WorkspaceEditFloatingBar(
                                visible = isWorkspaceArrangeMode,
                                isAddDrawerOpen = showWorkspaceAddDrawer,
                                canReset = canResetWorkspace,
                                onToggleAddDrawer = { showWorkspaceAddDrawer = !showWorkspaceAddDrawer },
                                onResetWorkspace = onResetWorkspace,
                                onDone = { isWorkspaceArrangeMode = false },
                                morphConfig = expressiveMorphConfig,
                                onOpenShapeControls = { showShapeControlsDialog = true }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showBookletExp,
                        enter = expressiveSpringExpand(reducedMotion, speedScale),
                        exit = expressiveSpringShrink(reducedMotion, speedScale)
                    ) {
                        EditorBookletSignatureBanner(
                            missingPages = missingBookletExp,
                            compact = false,
                            cornerRadius = 16.dp,
                            onAddBlankPages = {
                                viewModel.insertBlankPagesAtEnd(missingBookletExp)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }

                    orderedModules.forEachIndexed { modIndex, moduleId ->
                        when (moduleId) {
                            WorkspaceModuleId.TOP_HEADER -> {
                                AnimatedVisibility(
                                    visible = !isFocusMode && !workspaceLayout.isMinimized(WorkspaceModuleId.TOP_HEADER),
                                    enter = expressiveSpringExpand(reducedMotion, speedScale),
                                    exit = expressiveSpringShrink(reducedMotion, speedScale)
                                ) {
                                    WorkspaceEditableModuleSlot(
                                        moduleId = WorkspaceModuleId.TOP_HEADER,
                                        slotIndex = modIndex,
                                        layoutConfig = workspaceLayout,
                                        isEditMode = isWorkspaceArrangeMode,
                                        dragState = workspaceDragState,
                                        onDeleteModule = { updateWorkspaceLayout(workspaceLayout.deleteModule(WorkspaceModuleId.TOP_HEADER)) },
                                        onResizePanelDeltaDp = { dy -> onResizeModulePanel(WorkspaceModuleId.TOP_HEADER, dy) },
                                        onDropPayload = handleWorkspaceDrop,
                                        isSectionMorphBlocked = !expressiveMorphConfig.enabled || expressiveMorphConfig.isSectionBlocked(ExpressiveMorphUiSection.TOP_BAR),
                                        onToggleSectionMorphBlock = { onToggleSectionMorphBlock(ExpressiveMorphUiSection.TOP_BAR) }
                                    ) {
                                        EditorExpressiveTopCard(
                                            documentName = documentName,
                                            subtitle = expressiveSubtitle,
                                            canUndo = canUndo,
                                            canRedo = canRedo,
                                            topBarActions = userPrefs.workspaceTopBarActions,
                                            isFocusMode = isFocusMode,
                                            editorMode = editorMode,
                                            onBack = {
                                                onBackToHome()
                                            },
                                            onRenameDocument = { viewModel.setDocumentName(it) },
                                            onOpenSettings = {
                                                settingsSheetInitialTab = 0
                                                showSettingsSheet = true
                                            },
                                            onToggleFocusMode = { isFocusMode = !isFocusMode },
                                            onDirectPrint = {
                                                showPrintStation = true
                                            },
                                            onDirectPrintDoublePress = {
                                                runEditorPrintWithWifiCheck {
                                                    requestPrintNotificationPermission {
                                                        viewModel.printExportedPdf(context, activeExportFilter) {}
                                                    }
                                                }
                                            },
                                            onDirectPrintLongPress = {
                                                showQuickPrintPopup = true
                                            },
                                            onUndo = { viewModel.undo() },
                                            onRedo = { viewModel.redo() },
                                            onExportClick = {
                                                exportError = null
                                                showExportWorkflow = true
                                            },
                                            onToggleEditorMode = {
                                                editorMode = if (editorMode == EditorMode.IMPOSE) EditorMode.READ_AND_EDIT_OCR else EditorMode.IMPOSE
                                            },
                                            onOpenOrganiser = { showReorderDialog = true },
                                            onScanPages = handleScanRequest,
                                            onImportPdfs = launchImportPdfs,
                                            onImportImages = launchImportImages,
                                            onOpenBleedMarks = {
                                                activeRuleStudioTab = WorkspaceRuleTab.BLEED_MARKS
                                            },
                                            onOpenSavings = { showSavingsDialog = true },
                                            onOpenCustomGrid = { showCustomGridDialog = true },
                                            onSaveDraft = { viewModel.saveCurrentAsDraft(silent = false) },
                                            onNewDocument = launchNewDocumentPicker,
                                            onRotatePage = {
                                                val targetId = selectedPageId ?: pages.firstOrNull()?.id
                                                if (targetId != null) viewModel.rotatePage(targetId)
                                            },
                                            onCropPage = {
                                                val target = pages.find { it.id == selectedPageId } ?: pages.firstOrNull()
                                                if (target != null) {
                                                    cropTargetPage = target
                                                    showCropDialog = true
                                                }
                                            },
                                            onInsertBlankPage = {
                                                val targetIdx = pages.indexOfFirst { it.id == selectedPageId }.takeIf { it >= 0 } ?: pages.size
                                                viewModel.insertBlankPageAt(targetIdx)
                                            },
                                            onOpenBarCustomizer = {
                                                isWorkspaceArrangeMode = true
                                                showWorkspaceAddDrawer = true
                                            },
                                            onOpenMetadataSettings = { showMetadataSettings = true },
                                            isArrangeMode = isWorkspaceArrangeMode,
                                            onToggleArrangeMode = { isWorkspaceArrangeMode = !isWorkspaceArrangeMode },
                                            onOpenArrangeSheet = {
                                                isWorkspaceArrangeMode = true
                                                showWorkspaceAddDrawer = true
                                            },
                                            layoutConfig = workspaceLayout,
                                            dragState = workspaceDragState,
                                            onDeleteTopAction = onDeleteTopAction,
                                            onResizeElement = onResizeElement,
                                            onDropPayload = handleWorkspaceDrop,
                                            morphConfig = expressiveMorphConfig,
                                            onToggleElementMorphBlock = onToggleElementMorphBlock,
                                            moduleSize = workspaceLayout.sizeOf(WorkspaceModuleId.TOP_HEADER),
                                            applyStatusBarInset = false,
                                            compactSingleRow = false
                                        )
                                    }
                                }
                            }

                            WorkspaceModuleId.MODE_SWITCHER -> {
                                AnimatedVisibility(
                                    visible = !isFocusMode && !workspaceLayout.isMinimized(WorkspaceModuleId.MODE_SWITCHER),
                                    enter = expressiveSpringExpand(reducedMotion, speedScale),
                                    exit = expressiveSpringShrink(reducedMotion, speedScale)
                                ) {
                                    WorkspaceEditableModuleSlot(
                                        moduleId = WorkspaceModuleId.MODE_SWITCHER,
                                        slotIndex = modIndex,
                                        layoutConfig = workspaceLayout,
                                        isEditMode = isWorkspaceArrangeMode,
                                        dragState = workspaceDragState,
                                        onDeleteModule = { updateWorkspaceLayout(workspaceLayout.deleteModule(WorkspaceModuleId.MODE_SWITCHER)) },
                                        onResizePanelDeltaDp = { dy -> onResizeModulePanel(WorkspaceModuleId.MODE_SWITCHER, dy) },
                                        onDropPayload = handleWorkspaceDrop,
                                        isSectionMorphBlocked = !expressiveMorphConfig.enabled || expressiveMorphConfig.isSectionBlocked(ExpressiveMorphUiSection.MODE_SWITCHER),
                                        onToggleSectionMorphBlock = { onToggleSectionMorphBlock(ExpressiveMorphUiSection.MODE_SWITCHER) }
                                    ) {
                                        EditorExpressiveModeSwitcher(
                                            editorMode = editorMode,
                                            onSelectMode = { editorMode = it },
                                            moduleSize = workspaceLayout.sizeOf(WorkspaceModuleId.MODE_SWITCHER)
                                        )
                                    }
                                }
                            }

                            WorkspaceModuleId.PAGES_STRIP -> {
                                AnimatedVisibility(
                                    visible = !isFocusMode && !workspaceLayout.isMinimized(WorkspaceModuleId.PAGES_STRIP),
                                    enter = expressiveSpringExpand(reducedMotion, speedScale),
                                    exit = expressiveSpringShrink(reducedMotion, speedScale)
                                ) {
                                    WorkspaceEditableModuleSlot(
                                        moduleId = WorkspaceModuleId.PAGES_STRIP,
                                        slotIndex = modIndex,
                                        layoutConfig = workspaceLayout,
                                        isEditMode = isWorkspaceArrangeMode,
                                        dragState = workspaceDragState,
                                        onDeleteModule = { updateWorkspaceLayout(workspaceLayout.deleteModule(WorkspaceModuleId.PAGES_STRIP)) },
                                        onResizePanelDeltaDp = { dy -> onResizeModulePanel(WorkspaceModuleId.PAGES_STRIP, dy) },
                                        onDropPayload = handleWorkspaceDrop,
                                        isSectionMorphBlocked = !expressiveMorphConfig.enabled || expressiveMorphConfig.isSectionBlocked(ExpressiveMorphUiSection.PAGES_STRIP),
                                        onToggleSectionMorphBlock = { onToggleSectionMorphBlock(ExpressiveMorphUiSection.PAGES_STRIP) }
                                    ) {
                                        EditorExpressivePagesStrip(
                                            pages = pages,
                                            selectedPageId = selectedPageId,
                                            onSelectPage = { viewModel.selectPage(it) },
                                            onRotatePage = { viewModel.rotatePage(it) },
                                            onMovePage = { from, to -> viewModel.movePage(from, to) },
                                            onImportPdfs = launchImportPdfs,
                                            onImportImages = launchImportImages,
                                            onScanPages = handleScanRequest,
                                            onInsertBlank = {
                                                val targetIdx = pages.indexOfFirst { it.id == selectedPageId }.takeIf { it >= 0 } ?: pages.size
                                                viewModel.insertBlankPageAt(targetIdx)
                                            },
                                            onOpenOrganiser = { showReorderDialog = true },
                                            onSplitSpreads = { viewModel.splitLandscapeSpreads() },
                                            onNormalizeOrientations = { viewModel.normalizePageOrientations() },
                                            highlightedPageIds = recentlyCroppedPageIds,
                                            highlightNonce = cropLandingNonce,
                                            defaultExpanded = availableHeight >= 860.dp && androidx.compose.ui.platform.LocalDensity.current.fontScale < 1.25f,
                                            moduleSize = workspaceLayout.sizeOf(WorkspaceModuleId.PAGES_STRIP)
                                        )
                                    }
                                }
                            }

                            WorkspaceModuleId.SHEET_CANVAS -> {
                                if (isCanvasVisible) {
                                    WorkspaceEditableModuleSlot(
                                        moduleId = WorkspaceModuleId.SHEET_CANVAS,
                                        slotIndex = modIndex,
                                        layoutConfig = workspaceLayout,
                                        isEditMode = isWorkspaceArrangeMode && !isFocusMode,
                                        dragState = workspaceDragState,
                                        onDeleteModule = { updateWorkspaceLayout(workspaceLayout.deleteModule(WorkspaceModuleId.SHEET_CANVAS)) },
                                        onResizePanelDeltaDp = { dy -> onResizeModulePanel(WorkspaceModuleId.SHEET_CANVAS, dy) },
                                        onDropPayload = handleWorkspaceDrop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(workspaceLayout.canvasWeight.coerceIn(0.65f, 2.20f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .then(if (editorBlurCaptureActive) Modifier.hazeSource(editorBackdropHazeState, zIndex = 1f) else Modifier)
                                                .padding(horizontal = 8.dp)
                                        ) {
                                            SheetCanvasView(
                                                sheets = composedSheets,
                                                config = config,
                                                onImportClick = launchNewDocumentPicker,
                                                onLoadSampleClick = { viewModel.loadSampleDocument() },
                                                onToggleSheetOrientation = { viewModel.toggleSheetOrientation(it) },
                                                onOpenBleedMarksConfig = {
                                                    activeRuleStudioTab = WorkspaceRuleTab.BLEED_MARKS
                                                },
                                                onOpenLiveSchematics = {
                                                    activeRuleStudioTab = WorkspaceRuleTab.MARGINS
                                                },
                                                onOpenImpositionDefaults = {
                                                    activeRuleStudioTab = WorkspaceRuleTab.IMPOSITION_DEFAULTS
                                                },
                                                onToggleSafeZoneGuide = {
                                                    viewModel.updateConfig(config.copy(showSafeZoneGuide = !config.showSafeZoneGuide))
                                                },
                                                onToggleBleedGuide = {
                                                    viewModel.updateConfig(config.copy(showBleedGuide = !config.showBleedGuide))
                                                },
                                                onToggleCutLines = {
                                                    viewModel.updateConfig(config.copy(showCutLines = !config.showCutLines))
                                                },
                                                onUpdateCellTransform = { pageId, scaleDelta, panX, panY ->
                                                    viewModel.updateCellTransform(pageId, scaleDelta, panX, panY)
                                                },
                                                onResetCellTransform = { pageId ->
                                                    viewModel.resetCellTransform(pageId)
                                                },
                                                onSwapPages = { sourceId, targetId ->
                                                    viewModel.swapPages(sourceId, targetId)
                                                },
                                                onSelectPage = { pageId ->
                                                    viewModel.selectPage(pageId)
                                                },
                                                selectedPageId = selectedPageId,
                                                highlightedPageIds = recentlyCroppedPageIds,
                                                highlightNonce = cropLandingNonce
                                            )
                                        }
                                    }
                                }
                            }

                            WorkspaceModuleId.BOTTOM_DOCK -> {
                                AnimatedVisibility(
                                    visible = !isFocusMode && !workspaceLayout.isMinimized(WorkspaceModuleId.BOTTOM_DOCK),
                                    enter = if (reducedMotion || speedScale <= 0f) {
                                        androidx.compose.animation.EnterTransition.None
                                    } else {
                                        slideInVertically(
                                            animationSpec = ExpressiveMotion.scaledSpring(0.68f, 360f, speedScale, false)
                                        ) { it / 2 } +
                                            fadeIn(animationSpec = ExpressiveMotion.scaledSpring(0.90f, 540f, speedScale, false))
                                    },
                                    exit = if (reducedMotion || speedScale <= 0f) {
                                        androidx.compose.animation.ExitTransition.None
                                    } else {
                                        slideOutVertically(
                                            animationSpec = ExpressiveMotion.scaledSpring(0.68f, 360f, speedScale, false)
                                        ) { it / 2 } +
                                            fadeOut(animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, speedScale, false))
                                    }
                                ) {
                                    WorkspaceEditableModuleSlot(
                                        moduleId = WorkspaceModuleId.BOTTOM_DOCK,
                                        slotIndex = modIndex,
                                        layoutConfig = workspaceLayout,
                                        isEditMode = isWorkspaceArrangeMode,
                                        dragState = workspaceDragState,
                                        onDeleteModule = { updateWorkspaceLayout(workspaceLayout.deleteModule(WorkspaceModuleId.BOTTOM_DOCK)) },
                                        onResizePanelDeltaDp = { dy -> onResizeModulePanel(WorkspaceModuleId.BOTTOM_DOCK, dy) },
                                        onDropPayload = handleWorkspaceDrop,
                                        isSectionMorphBlocked = !expressiveMorphConfig.enabled || expressiveMorphConfig.isSectionBlocked(ExpressiveMorphUiSection.BOTTOM_DOCK),
                                        onToggleSectionMorphBlock = { onToggleSectionMorphBlock(ExpressiveMorphUiSection.BOTTOM_DOCK) }
                                    ) {
                                        EditorExpressiveBottomDock(
                                            config = config,
                                            canDelete = pages.size > 1,
                                            bottomBarActions = userPrefs.workspaceBottomBarActions,
                                            onSelectLayoutMode = { viewModel.setLayoutMode(it) },
                                            onSelectImpositionOrder = { viewModel.setImpositionOrder(it) },
                                            onSelectPaperSize = { viewModel.updateConfig(config.copy(paperSize = it)) },
                                            onToggleOrientation = {
                                                val nextOrientation = when (config.orientation) {
                                                    SheetOrientation.PORTRAIT -> SheetOrientation.LANDSCAPE
                                                    SheetOrientation.LANDSCAPE -> SheetOrientation.PORTRAIT
                                                    SheetOrientation.AUTO -> if (config.paperSize.widthPt > config.paperSize.heightPt) SheetOrientation.PORTRAIT else SheetOrientation.LANDSCAPE
                                                }
                                                viewModel.updateConfig(config.copy(orientation = nextOrientation))
                                            },
                                            onSetPosterGrid = { rows, cols -> viewModel.setPosterGrid(rows, cols) },
                                            onRotate = {
                                                val targetId = selectedPageId ?: pages.firstOrNull()?.id
                                                if (targetId != null) viewModel.rotatePage(targetId)
                                            },
                                            onCrop = {
                                                val target = pages.find { it.id == selectedPageId } ?: pages.firstOrNull()
                                                if (target != null) {
                                                    cropTargetPage = target
                                                    showCropDialog = true
                                                }
                                            },
                                            onOrganise = { showReorderDialog = true },
                                            onDuplicate = {
                                                val targetId = selectedPageId ?: pages.firstOrNull()?.id
                                                if (targetId != null) viewModel.duplicatePage(targetId)
                                            },
                                            onInsertBlank = {
                                                val targetIdx = pages.indexOfFirst { it.id == selectedPageId }.takeIf { it >= 0 } ?: pages.size
                                                viewModel.insertBlankPageAt(targetIdx)
                                            },
                                            onDelete = {
                                                val targetId = selectedPageId ?: pages.firstOrNull()?.id
                                                if (targetId != null && pages.size > 1) viewModel.deletePage(targetId)
                                            },
                                            onOpenCustomGrid = { showCustomGridDialog = true },
                                            onOpenFullSettings = {
                                                settingsSheetInitialTab = 0
                                                showSettingsSheet = true
                                            },
                                            onOpenMarginsControl = {
                                                activeRuleStudioTab = WorkspaceRuleTab.MARGINS
                                            },
                                            onOpenLiveSchematics = {
                                                activeRuleStudioTab = WorkspaceRuleTab.MARGINS
                                            },
                                            onExportClick = {
                                                exportError = null
                                                showExportWorkflow = true
                                            },
                                            onDirectPrint = {
                                                showPrintStation = true
                                            },
                                            onDirectPrintDoublePress = {
                                                runEditorPrintWithWifiCheck {
                                                    requestPrintNotificationPermission {
                                                        viewModel.printExportedPdf(context, activeExportFilter) {}
                                                    }
                                                }
                                            },
                                            onDirectPrintLongPress = {
                                                showQuickPrintPopup = true
                                            },
                                            onToggleFocusMode = { isFocusMode = !isFocusMode },
                                            onToggleEditorMode = {
                                                editorMode = if (editorMode == EditorMode.IMPOSE) EditorMode.READ_AND_EDIT_OCR else EditorMode.IMPOSE
                                            },
                                            onScanPages = handleScanRequest,
                                            onImportPdfs = launchImportPdfs,
                                            onImportImages = launchImportImages,
                                            onOpenBleedMarks = {
                                                activeRuleStudioTab = WorkspaceRuleTab.BLEED_MARKS
                                            },
                                            onOpenSavings = { showSavingsDialog = true },
                                            onSaveDraft = { viewModel.saveCurrentAsDraft(silent = false) },
                                            onNewDocument = launchNewDocumentPicker,
                                            onOpenBarCustomizer = {
                                                isWorkspaceArrangeMode = true
                                                showWorkspaceAddDrawer = true
                                            },
                                            onOpenMetadataSettings = { showMetadataSettings = true },
                                            isArrangeMode = isWorkspaceArrangeMode,
                                            layoutConfig = workspaceLayout,
                                            dragState = workspaceDragState,
                                            onDeleteBottomAction = onDeleteBottomAction,
                                            onResizeElement = onResizeElement,
                                            onDropPayload = handleWorkspaceDrop,
                                            morphConfig = expressiveMorphConfig,
                                            onToggleElementMorphBlock = onToggleElementMorphBlock,
                                            moduleSize = workspaceLayout.sizeOf(WorkspaceModuleId.BOTTOM_DOCK),
                                            applyNavBarInset = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isCanvasVisible) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            }
            }

            // Safety-net subtle floating Edit pill whenever the Top Bar was deleted so the user can always re-enter Edit Mode
            if (!isFocusMode && !isWorkspaceArrangeMode && workspaceLayout.isMinimized(WorkspaceModuleId.TOP_HEADER)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 8.dp, end = 12.dp)
                        .zIndex(15f)
                ) {
                    ExpressiveMorphPillButton(
                        label = com.example.util.tr("Edit"),
                        icon = Icons.Default.Edit,
                        isSelected = true,
                        elementKey = "floating_restore_edit_btn",
                        minHeight = 40.dp,
                        onClick = { isWorkspaceArrangeMode = true },
                        modifier = Modifier.testTag("workspace_floating_edit_button")
                    )
                }
            }

            // Draggable Edit Mode "+ Add" Palette Drawer (keeps live Main Workspace visible above for direct drag & drop)
            WorkspaceAddPaletteDrawer(
                visible = isWorkspaceArrangeMode && showWorkspaceAddDrawer && !isFocusMode,
                topBarActions = userPrefs.workspaceTopBarActions,
                bottomBarActions = userPrefs.workspaceBottomBarActions,
                layoutConfig = workspaceLayout,
                dragState = workspaceDragState,
                onDropPayload = handleWorkspaceDrop,
                onQuickAddButton = onQuickAddButton,
                onQuickAddGroup = onQuickAddGroup,
                onQuickRestoreModule = { modId -> updateWorkspaceLayout(workspaceLayout.restoreModule(modId)) },
                onClose = { showWorkspaceAddDrawer = false },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(20f)
            )
        }

        // Floating Exit Focus Mode Pill when Focus Mode is active
        val focusReducedMotion = rememberIsReducedMotionEnabled()
        val focusSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
        AnimatedVisibility(
            visible = isFocusMode,
            enter = if (focusReducedMotion || focusSpeedScale <= 0f) {
                androidx.compose.animation.EnterTransition.None
            } else {
                fadeIn(animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, focusSpeedScale, false)) +
                    scaleIn(initialScale = 0.82f, animationSpec = ExpressiveMotion.scaledSpring(0.46f, 520f, focusSpeedScale, false)) +
                    slideInVertically(animationSpec = ExpressiveMotion.scaledSpring(0.64f, 460f, focusSpeedScale, false)) { it / 2 }
            },
            exit = if (focusReducedMotion || focusSpeedScale <= 0f) {
                androidx.compose.animation.ExitTransition.None
            } else {
                fadeOut(animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, focusSpeedScale, false)) +
                    scaleOut(targetScale = 0.86f, animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, focusSpeedScale, false)) +
                    slideOutVertically(animationSpec = ExpressiveMotion.scaledSpring(0.64f, 460f, focusSpeedScale, false)) { it / 2 }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
        ) {
            val focusIsLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
            val focusIsLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
            val focusBlurActive = focusIsLiquid || com.example.ui.theme.LocalMaterialBlurEnabled.current
            val focusSpecularRim = rememberUnifiedSpecularRim(isLightTone = focusIsLightTone, strong = true)
            val focusContainerColor = if (focusBlurActive) {
                themedFloatingGlassTintColor(MaterialTheme.colorScheme.primaryContainer, isFloatingBar = true)
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
            val focusContentColor = if (focusIsLiquid) {
                if (focusIsLightTone) Color(0xFF090D16) else Color(0xFFF8FAFC)
            } else {
                with(com.example.ui.theme.ContrastEngine) {
                    val container = MaterialTheme.colorScheme.primaryContainer
                    val a = (container.alpha * 255f + 0.5f).toInt()
                    val r = (container.red * 255f + 0.5f).toInt()
                    val g = (container.green * 255f + 0.5f).toInt()
                    val b = (container.blue * 255f + 0.5f).toInt()
                    Color(bestContrastingInkArgb(packArgb(a, r, g, b)))
                }
            }
            Surface(
                onClick = { isFocusMode = false },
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

        val snackbarBottomPadding by animateDpAsState(
            targetValue = if (isWideScreen || isFocusMode) 24.dp else 128.dp,
            animationSpec = ExpressiveMotion.defaultSpatialDp,
            label = "snackbar_bottom_padding"
        )
        // Floating Snackbar Host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = snackbarBottomPadding)
        )

        // ==========================================
        // DIALOGS & EXPRESSIVE SURFACES
        // ==========================================

        // 1. Interactive Aspect Crop Dialog
        val activeCropPage = cropTargetPage
        if (showCropDialog && activeCropPage != null) {
            val pageToCrop = pages.firstOrNull { it.id == activeCropPage.id } ?: activeCropPage
            val pageIndex = pages.indexOfFirst { it.id == pageToCrop.id }.coerceAtLeast(0)
            PageCropDialog(
                page = pageToCrop,
                pageIndex = pageIndex,
                totalPages = pages.size,
                allPages = pages,
                onPageSelected = { cropTargetPage = it },
                onApplyCrop = { cropRect, applyToAll ->
                    if (applyToAll) {
                        viewModel.cropAllPages(cropRect)
                        recentlyCroppedPageIds = pages.map { it.id }.toSet()
                    } else {
                        viewModel.cropPage(pageToCrop.id, cropRect)
                        recentlyCroppedPageIds = setOf(pageToCrop.id)
                    }
                    cropLandingNonce++
                    showCropDialog = false
                    cropTargetPage = null
                },
                onDismiss = {
                    showCropDialog = false
                    cropTargetPage = null
                }
            )
        }

        // 2. Advanced Page Organiser & Layout Studio
        if (showReorderDialog) {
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
                onScanPages = handleScanRequest,
                onImportPdfs = launchImportPdfs,
                onImportImages = launchImportImages,
                onSelectPage = { viewModel.selectPage(it) },
                onToggleSheetOrientation = { viewModel.toggleSheetOrientation(it) },
                onDismiss = { showReorderDialog = false }
            )
        }

        // 3. Global & Studio Preferences Dialog
        if (showSettingsSheet) {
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
                draftsCount = drafts.size,
                initialTab = settingsSheetInitialTab,
                infographicTelemetry = editorInfographicTelemetry,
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
                onOpenBarCustomizer = { scope ->
                    showSettingsSheet = false
                    if (scope == BarCustomizerScope.WORKSPACE) {
                        isWorkspaceArrangeMode = true
                        showWorkspaceAddDrawer = true
                    } else {
                        barCustomizerInitialScope = BarCustomizerScope.HOME
                        showBarCustomizerSheet = true
                    }
                },
                onOpenMetadataSettings = {
                    showMetadataSettings = true
                },
                onReplayWorkspaceTutorial = {
                    showSettingsSheet = false
                    isWorkspaceTourReplay = true
                    viewModel.loadSampleDocument()
                    showWorkspaceTour = true
                },
                onDismiss = { showSettingsSheet = false }
            )
        }

        // Main Menu Top & Bottom Bars Customizer
        if (showBarCustomizerSheet) {
            HomeBarCustomizerDialog(
                userPreferences = userPrefs,
                initialScope = barCustomizerInitialScope,
                onSavePreferences = { newPrefs ->
                    viewModel.saveUserPreferences(
                        newPreferences = newPrefs,
                        applyToCurrent = false,
                        applyToAllDrafts = false
                    )
                },
                onDismissRequest = { showBarCustomizerSheet = false }
            )
        }


        // Dynamic Material 3 Expressive Shape Controls (Global Stop + Block UI Sections & Buttons)
        if (showShapeControlsDialog) {
            ExpressiveShapeMorphControlsDialog(
                morphConfig = expressiveMorphConfig,
                onUpdateConfig = updateExpressiveMorphConfig,
                onDismiss = { showShapeControlsDialog = false }
            )
        }

        // 4. Export Workflow Dialog (Save, Share, Print)
        if (showExportWorkflow) {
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
                    exportError = null
                    activeExportFilter = filter
                    activeExportOptions = options
                    activeExportConfig = effectiveConfig
                    val selectedSheetsCount = MultiFormatExporter.resolveTargetSheets(composedSheets, filter, options).size
                    if (selectedSheetsCount == 0) {
                        exportError = com.example.util.LocaleHelper.translate("No sheets match the selected range.")
                        return@ExportWorkflowDialog
                    }
                    val resolvedName = MultiFormatExporter.buildOutputFileName(
                        baseName = fileName,
                        format = options.format,
                        sheetCount = selectedSheetsCount,
                        singleSheetOnly = options.singleSheetOnly,
                        appendDateStamp = options.appendDateStamp
                    )
                    activeExportFileName = resolvedName
                    viewModel.quickSaveToDevice(
                        context = context,
                        filter = filter,
                        fileName = fileName,
                        options = options,
                        overrideConfig = effectiveConfig
                    ) { result ->
                        if (result.success) {
                            exportError = null
                            showExportWorkflow = false
                            celebrationFileName = result.savedFileName.ifBlank { resolvedName }
                            celebrationUri = result.savedUri
                            celebrationFile = null
                            showCelebrationDialog = true
                            if (result.displayLocation.isNotBlank()) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Saved to ${result.displayLocation}")
                                }
                            }
                        } else {
                            exportError = result.errorMessage
                                ?: com.example.util.LocaleHelper.translate("Could not save file to device storage.")
                        }
                    }
                },
                onSaveToDevice = { fileName, filter, options, effectiveConfig ->
                    exportError = null
                    activeExportFilter = filter
                    activeExportOptions = options
                    activeExportConfig = effectiveConfig
                    val selectedSheetsCount = MultiFormatExporter.resolveTargetSheets(composedSheets, filter, options).size
                    if (selectedSheetsCount == 0) {
                        exportError = com.example.util.LocaleHelper.translate("No sheets match the selected range.")
                        return@ExportWorkflowDialog
                    }
                    val resolvedName = MultiFormatExporter.buildOutputFileName(
                        baseName = fileName,
                        format = options.format,
                        sheetCount = selectedSheetsCount,
                        singleSheetOnly = options.singleSheetOnly,
                        appendDateStamp = options.appendDateStamp
                    )
                    activeExportFileName = resolvedName
                    val mimeType = options.format.resolveOutputMimeType(selectedSheetsCount, options.singleSheetOnly)
                    launchCreateDocument(
                        CreateTypedDocumentRequest(
                            fileName = resolvedName,
                            mimeType = mimeType
                        )
                    )
                },
                onShare = { fileName, filter, options, effectiveConfig ->
                    exportError = null
                    activeExportFilter = filter
                    activeExportOptions = options
                    activeExportConfig = effectiveConfig
                    val selectedSheetsCount = MultiFormatExporter.resolveTargetSheets(composedSheets, filter, options).size
                    if (selectedSheetsCount == 0) {
                        exportError = com.example.util.LocaleHelper.translate("No sheets match the selected range.")
                        return@ExportWorkflowDialog
                    }
                    activeExportFileName = MultiFormatExporter.buildOutputFileName(
                        baseName = fileName,
                        format = options.format,
                        sheetCount = selectedSheetsCount,
                        singleSheetOnly = options.singleSheetOnly,
                        appendDateStamp = options.appendDateStamp
                    )
                    viewModel.shareExportedPdf(
                        context = context,
                        filter = filter,
                        fileName = fileName,
                        options = options,
                        overrideConfig = effectiveConfig
                    ) { file ->
                        if (file != null) {
                            exportError = null
                            showExportWorkflow = false
                            celebrationFileName = file.name
                            celebrationFile = file
                            celebrationUri = null
                            showCelebrationDialog = true
                        } else {
                            exportError = com.example.util.LocaleHelper.translate("Failed to export file for sharing.")
                        }
                    }
                },
                onPrint = { fileName, filter, options, effectiveConfig ->
                    exportError = null
                    activeExportFilter = filter
                    activeExportOptions = options
                    activeExportConfig = effectiveConfig
                    val selectedSheetsCount = MultiFormatExporter.resolveTargetSheets(composedSheets, filter, options).size
                    if (selectedSheetsCount == 0) {
                        exportError = com.example.util.LocaleHelper.translate("No sheets match the selected range.")
                        return@ExportWorkflowDialog
                    }
                    activeExportFileName = MultiFormatExporter.buildOutputFileName(
                        baseName = fileName,
                        format = ExportFormat.PDF,
                        sheetCount = selectedSheetsCount,
                        singleSheetOnly = options.singleSheetOnly,
                        appendDateStamp = options.appendDateStamp
                    )
                    requestPrintNotificationPermission {
                        viewModel.printExportedPdf(
                            context = context,
                            filter = filter,
                            overrideConfig = effectiveConfig,
                            fileName = fileName,
                            options = options
                        ) { success ->
                            if (success) {
                                exportError = null
                                showExportWorkflow = false
                            } else {
                                exportError = com.example.util.LocaleHelper.translate("Print service could not be initialized.")
                            }
                        }
                    }
                },
                onSaveToDrafts = {
                    viewModel.saveCurrentAsDraft(silent = false) {
                        showExportWorkflow = false
                    }
                },
                onOpenSavingsReport = {
                    showSavingsDialog = true
                },
                onOpenBleedMarksConfig = {
                    showExportWorkflow = false
                    activeRuleStudioTab = WorkspaceRuleTab.BLEED_MARKS
                },
                onOpenMetadataSettings = {
                    showMetadataSettings = true
                },
                onUpdateConfig = { updatedConfig ->
                    viewModel.updateConfig(updatedConfig)
                },
                onDismiss = {
                    exportError = null
                    showExportWorkflow = false
                }
            )
        }

        // 4b. Dedicated PDF Metadata Settings Screen
        if (showMetadataSettings) {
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
                onDismiss = { showMetadataSettings = false }
            )
        }

        // 5. Print & Paper Cost Savings Analytics Dialog
        if (showSavingsDialog) {
            PrintSavingsDialog(
                originalPageCount = pages.size,
                composedSheetCount = composedSheets.size,
                layoutLabel = config.layoutMode.label,
                composedSheets = composedSheets,
                isEcoMode = config.isEcoMode,
                currencySymbol = userPrefs.defaultCurrencySymbol,
                initialCostPerSheet = userPrefs.defaultCostPerSheet,
                config = config,
                onToggleEcoMode = {
                    viewModel.updateConfig(config.copy(isEcoMode = !config.isEcoMode))
                },
                onUpdateConfig = { updatedConfig ->
                    viewModel.updateConfig(updatedConfig)
                },
                onDismiss = { showSavingsDialog = false },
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

        // 6. Custom N-Up Grid Matrix Dialog (Full-Screen Studio)
        if (showCustomGridDialog) {
            com.example.ui.components.CustomGridDialog(
                initialCols = config.customCols,
                initialRows = config.customRows,
                onApply = { cols, rows ->
                    viewModel.setCustomGrid(cols, rows)
                },
                onDismiss = { showCustomGridDialog = false }
            )
        }

        // 7. Dedicated Full-Screen Workspace Rule Control Studio (Margins, Bleed & Marks, Paper, Pagination, Imposition Defaults)
        val activeRuleTab = activeRuleStudioTab
        if (activeRuleTab != null) {
            WorkspaceRuleControlStudio(
                initialTab = activeRuleTab,
                config = config,
                pageCount = pages.size,
                onUpdateConfig = { updated -> viewModel.updateConfig(updated) },
                onOpenGlobalSettings = {
                    activeRuleStudioTab = null
                    settingsSheetInitialTab = 0
                    showSettingsSheet = true
                },
                userPreferences = userPrefs,
                draftsCount = drafts.size,
                onSaveUserPreferences = { newPrefs, applyCurrent, applyDrafts ->
                    viewModel.saveUserPreferences(
                        newPreferences = newPrefs,
                        applyToCurrent = applyCurrent,
                        applyToAllDrafts = applyDrafts
                    )
                },
                onOpenMetadataSettings = {
                    activeRuleStudioTab = null
                    showMetadataSettings = true
                },
                onDismiss = { activeRuleStudioTab = null }
            )
        }



        // 12. Fresh Off the Press Export Celebration Dialog
        if (showCelebrationDialog) {
            FreshOffThePressCelebrationDialog(
                fileName = celebrationFileName,
                sheetCount = composedSheets.size,
                pageCount = pages.size,
                config = config,
                exportedUri = celebrationUri,
                exportedFile = celebrationFile,
                onOpenPdf = {
                    showCelebrationDialog = false
                    val targetCelebrationFile = celebrationFile
                    val resolvedMime = celebrationUri?.let { uri ->
                        runCatching { context.contentResolver.getType(uri) }.getOrNull()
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
                    showCelebrationDialog = false
                    val targetCelebrationFile = celebrationFile
                    if (targetCelebrationFile != null) {
                        com.example.util.PdfPrintHelper.sharePdfFile(
                            context = context,
                            file = targetCelebrationFile,
                            chooserTitle = com.example.util.LocaleHelper.translate("Share Exported File")
                        )
                    } else {
                        viewModel.shareExportedPdf(
                            context = context,
                            filter = activeExportFilter,
                            fileName = activeExportFileName.ifBlank { celebrationFileName },
                            options = activeExportOptions,
                            overrideConfig = activeExportConfig
                        ) { file ->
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
                    showCelebrationDialog = false
                    runEditorPrintWithWifiCheck {
                        requestPrintNotificationPermission {
                            viewModel.printExportedPdf(
                                context = context,
                                filter = activeExportFilter,
                                overrideConfig = activeExportConfig,
                                fileName = activeExportFileName.ifBlank { celebrationFileName },
                                options = activeExportOptions
                            ) {}
                        }
                    }
                },
                onSaveToDrive = {
                    showCelebrationDialog = false
                    val targetName = celebrationFileName.ifBlank {
                        viewModel.getSuggestedExportFileName(activeExportOptions.format)
                    }
                    activeExportFileName = targetName
                    launchCreateDocument(
                        CreateTypedDocumentRequest(
                            fileName = targetName,
                            mimeType = ExportFormat.getMimeTypeForFileName(targetName)
                        )
                    )
                },
                onDismiss = { showCelebrationDialog = false }
            )
        }

        // In-App Print Station (iOS 26 style in Page Weaver theme, triggered by single-pressing any Print button)
        if (showPrintStation) {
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
                onSavePrintSettings = { updated ->
                    viewModel.updateDraftPrintSettings(updated)
                },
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
                    showPrintStation = false
                    requestPrintNotificationPermission {
                        viewModel.printExportedPdf(context, filter) {}
                    }
                },
                onDismiss = { showPrintStation = false }
            )
        }

        // Scan Source Chooser (Phone Camera ML Kit vs Wi-Fi Printer Scanner AirScan/eSCL)
        if (showScanSourceChooser) {
            ScanSourceChooserDialog(
                onChoosePhoneCamera = { onLaunchScanner() },
                onChoosePrinterScanner = { showPrinterScannerDialog = true },
                onDismiss = { showScanSourceChooser = false }
            )
        }

        // Built-in Wi-Fi Printer Scanner (eSCL / AirScan / Mopria Scan)
        if (showPrinterScannerDialog) {
            PrinterScannerDialog(
                onImportScannedFiles = { files ->
                    if (files.isNotEmpty()) {
                        viewModel.importScannedUris(
                            context = context,
                            rawUris = files.map { Uri.fromFile(it) },
                            isNewDocument = pages.isEmpty()
                        )
                    }
                },
                onDismiss = { showPrinterScannerDialog = false }
            )
        }

        // Quick Print Filter Popup (triggered by long-pressing any Print button)
        if (showQuickPrintPopup) {
            QuickPrintSequencePopup(
                totalSheets = composedSheets.size,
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
                onDismiss = { showQuickPrintPopup = false }
            )
        }

        if (showEditorWifiPrompt) {
            WifiRequiredPromptDialog(
                purpose = WifiPromptPurpose.PRINT,
                secondaryActionLabel = com.example.util.tr("Save as PDF / Continue"),
                onSecondaryAction = {
                    val action = pendingWifiPrintAction
                    showEditorWifiPrompt = false
                    pendingWifiPrintAction = null
                    action?.invoke()
                },
                onWifiEnabled = {
                    val action = pendingWifiPrintAction
                    showEditorWifiPrompt = false
                    pendingWifiPrintAction = null
                    action?.invoke()
                },
                onDismiss = {
                    showEditorWifiPrompt = false
                    pendingWifiPrintAction = null
                }
            )
        }

        // First-Entry Main Workspace Interactive Tools & Page Division Tour (uses Sample Publication live)
        val hideTourWhileInspectingSubSheet = activeRuleStudioTab != null || showPrintStation || showQuickPrintPopup || showSettingsSheet || showExportWorkflow || showScanSourceChooser || showPrinterScannerDialog
        if (showWorkspaceTour && !isLoading && !hideTourWhileInspectingSubSheet) {
            WorkspaceInteractiveTourOverlay(
                documentName = documentName,
                pageCount = pages.size,
                sheetCount = composedSheets.size,
                config = config,
                isReplay = isWorkspaceTourReplay,
                onMarkShownOnce = {
                    if (!isWorkspaceTourReplay) {
                        userPrefsManager.markWorkspaceTutorialCompleted()
                    }
                },
                onLoadSamplePublication = {
                    viewModel.loadSampleDocument()
                },
                onApplyLayoutDivision = { mode, order ->
                    viewModel.updateConfig(
                        config.copy(
                            layoutMode = mode,
                            impositionOrder = order
                        )
                    )
                },
                onApplyMarginsDemo = { enabled ->
                    viewModel.updateConfig(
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
                    activeRuleStudioTab = WorkspaceRuleTab.PAPER_LAYOUT
                },
                onOpenQuickPrintFilter = {
                    showQuickPrintPopup = true
                },
                onFinish = {
                    userPrefsManager.markWorkspaceTutorialCompleted()
                    showWorkspaceTour = false
                    isWorkspaceTourReplay = false
                }
            )
        }
        }
    }
}

@Composable
private fun EditorBookletSignatureBanner(
    missingPages: Int,
    compact: Boolean,
    cornerRadius: androidx.compose.ui.unit.Dp,
    onAddBlankPages: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(cornerRadius),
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
