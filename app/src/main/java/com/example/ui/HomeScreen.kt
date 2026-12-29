package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import coil3.compose.AsyncImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import com.example.model.SheetConfig
import com.example.model.UserPreferences
import com.example.model.HomeBarItem
import com.example.ui.theme.SafePredictiveBackHandler
import com.example.ui.components.CompactSignatureWeave
import com.example.ui.components.DraftPreferencesDialog
import com.example.ui.components.PrepressGlossaryDialog
import com.example.ui.components.GlossaryCategory
import com.example.ui.components.HomePrinterCommandBar
import com.example.ui.components.PrintStationDialog
import com.example.ui.components.PrinterScannerDialog
import com.example.ui.components.ScanSourceChooserDialog
import com.example.ui.components.HomeBarCustomizerDialog
import com.example.ui.components.EmptyCollectionBadgeGraphic
import com.example.ui.components.ExpressiveHeaderBackdrop
import com.example.ui.components.ExpressiveGlassHeader
import com.example.ui.components.PageWeaverIcons
import com.example.ui.components.StudioLaunchCard
import com.example.ui.components.StudioOverviewStrip
import com.example.ui.components.ExpressiveFloatingBottomBar
import com.example.ui.components.ExpressiveLandscapeNavigationRail
import com.example.util.SheetExportFilter
import com.example.util.WifiPromptPurpose
import com.example.util.WifiRequiredPromptDialog
import com.example.util.WifiTurnOnHelper
import com.example.model.ImpositionOrder
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DraftItem
import com.example.model.RecentItem
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import com.example.ui.theme.liquidGlassBackdrop
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.liquidParallax
import com.example.ui.theme.ensureGlassLegibility
import com.example.ui.theme.LiquidDropdownMenu
import com.example.ui.theme.LiquidDropdownMenuItem
import com.example.ui.theme.liquidMenuItemColors
import com.example.ui.theme.LocalIsCustomTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalLiquidTiltOffset
import com.example.ui.theme.LocalLiquidParallaxMultiplier
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.ExpressiveMorphButton
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveStaggeredReveal
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.theme.LocalBackdropHazeState
import com.example.ui.theme.LocalBackgroundHazeState
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedDialogContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedFloatingGlassTintColor
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.RecentsDraftsManager
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HomeTab {
    RECENTS,
    DRAFTS
}

enum class ProjectCategoryFilter(val label: String) {
    ALL("All"),
    BOOKLETS("Booklets"),
    GRID_N_UP("2-Up / 4-Up"),
    CARDS("Step & Repeat")
}

enum class ProjectSortOrder(val label: String) {
    DATE_DESC("Newest First"),
    NAME_ASC("A to Z"),
    PAGES_DESC("Most Pages")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    recents: List<RecentItem>,
    drafts: List<DraftItem>,
    userPreferences: UserPreferences,
    onImportDocument: () -> Unit,
    onImportImages: () -> Unit,
    onScanDocumentUris: (List<Uri>) -> Unit = {},
    onScanDocument: () -> Unit = {},
    onOpenSmartCopy: () -> Unit = {},
    onPrepareDraftSpoolPdf: suspend (
        draft: DraftItem,
        filter: SheetExportFilter,
        colorMode: com.example.print.PrintStationColorMode,
        selectedOneBasedSheets: List<Int>?,
        paperSizeOverride: com.example.model.PaperSize?,
        orientationOverride: com.example.model.SheetOrientation?,
        qualityPreset: com.example.model.PdfOptimizationPreset,
        printCropRect: com.example.model.CropRect?,
        layoutModeOverride: com.example.model.LayoutMode?,
        impositionOrderOverride: com.example.model.ImpositionOrder?,
        marginPtOverride: Float?,
        spacingPtOverride: Float?,
        showCutLinesOverride: Boolean?
    ) -> File? = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> null },
    onStartBlankDocument: () -> Unit = {},
    onLoadSample: () -> Unit,
    onOpenRecent: (RecentItem) -> Unit,
    onEditRecent: (RecentItem) -> Unit = {},
    onShareRecent: (RecentItem) -> Unit,
    onPrintRecent: (RecentItem) -> Unit = {},
    onPrintRecentWithFilter: (RecentItem, SheetExportFilter) -> Unit = { _, _ -> },
    onShareRecentWithFilter: (RecentItem, SheetExportFilter) -> Unit = { _, _ -> },
    onPrintDraftWithFilter: (DraftItem, SheetExportFilter) -> Unit = { _, _ -> },
    onShareDraftWithFilter: (DraftItem, SheetExportFilter) -> Unit = { _, _ -> },
    onRenameRecent: (String, String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onResumeDraft: (DraftItem) -> Unit,
    onRenameDraft: (String, String) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onSaveUserPreferences: (UserPreferences, applyToCurrent: Boolean, applyToAllDrafts: Boolean) -> Unit,
    onUpdateDraftConfig: (String, SheetConfig) -> Unit,
    onApplyUserPreferencesToDraft: (DraftItem) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBackgroundInfographics: () -> Unit = {},
    onOpenStorage: () -> Unit = {},
    onOpenBarCustomizer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.RECENTS) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(ProjectCategoryFilter.ALL) }
    var sortOrder by rememberSaveable { mutableStateOf(ProjectSortOrder.DATE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var showFilterSortMenu by remember { mutableStateOf(false) }
    var showGlossaryDialog by remember { mutableStateOf(false) }
    var showCreateSurface by remember { mutableStateOf(false) }
    var editingDraftTarget by remember { mutableStateOf<DraftItem?>(null) }
    // Dialog state for Direct Printing
    var printingRecentTarget by remember { mutableStateOf<RecentItem?>(null) }
    var printingDraftTarget by remember { mutableStateOf<DraftItem?>(null) }
    // Dialog state for renaming
    var renameTargetRecent by remember { mutableStateOf<RecentItem?>(null) }
    var renameTargetDraft by remember { mutableStateOf<DraftItem?>(null) }
    var renameInputText by remember { mutableStateOf("") }

    // Intercept back gestures ONLY when transient Home UI (Search, Filter/Sort, sheets, dialogs) is open.
    var showHomePrintStation by remember { mutableStateOf(false) }
    var openHomePrintQueueDirectly by remember { mutableStateOf(false) }
    var showHomeScanSourceChooser by remember { mutableStateOf(false) }
    var showHomePrinterScanner by remember { mutableStateOf(false) }
    var pendingWifiPrintAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showHomeWifiPrompt by remember { mutableStateOf(false) }

    val handleHomeScanRequest: () -> Unit = { showHomeScanSourceChooser = true }
    fun runHomePrintWithWifiCheck(action: () -> Unit) {
        if (WifiTurnOnHelper.isWifiEnabled(context)) {
            action()
        } else {
            pendingWifiPrintAction = action
            showHomeWifiPrompt = true
        }
    }

    // When idle, this handler is disabled so Android's native Predictive Back-to-Home animation runs cleanly.
    val hasHomeTransientUi = showCreateSurface ||
        showFilterSortMenu ||
        showSortMenu ||
        showGlossaryDialog ||
        showHomePrintStation ||
        showHomeScanSourceChooser ||
        showHomePrinterScanner ||
        showHomeWifiPrompt ||
        editingDraftTarget != null ||
        printingRecentTarget != null ||
        printingDraftTarget != null ||
        renameTargetRecent != null ||
        renameTargetDraft != null ||
        isSearchActive ||
        searchQuery.isNotEmpty()

    SafePredictiveBackHandler(enabled = hasHomeTransientUi) {
        when {
            showHomeWifiPrompt -> {
                showHomeWifiPrompt = false
                pendingWifiPrintAction = null
            }
            renameTargetRecent != null -> renameTargetRecent = null
            renameTargetDraft != null -> renameTargetDraft = null
            showHomePrinterScanner -> showHomePrinterScanner = false
            showHomeScanSourceChooser -> showHomeScanSourceChooser = false
            showHomePrintStation -> {
                showHomePrintStation = false
                openHomePrintQueueDirectly = false
            }
            printingRecentTarget != null -> printingRecentTarget = null
            printingDraftTarget != null -> printingDraftTarget = null
            editingDraftTarget != null -> editingDraftTarget = null
            showGlossaryDialog -> showGlossaryDialog = false
            showCreateSurface -> showCreateSurface = false
            showFilterSortMenu -> showFilterSortMenu = false
            showSortMenu -> showSortMenu = false
            isSearchActive || searchQuery.isNotEmpty() -> {
                isSearchActive = false
                searchQuery = ""
            }
        }
    }

    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val filteredRecents = remember(recents, searchQuery, selectedCategory, sortOrder) {
        val list = recents.filter {
            (searchQuery.isBlank() ||
                it.fileName.contains(searchQuery, ignoreCase = true) ||
                it.divisionMethod.contains(searchQuery, ignoreCase = true)) &&
                matchesCategoryFilter(it.divisionMethod, selectedCategory)
        }
        when (sortOrder) {
            ProjectSortOrder.DATE_DESC -> list.sortedByDescending { it.timestamp }
            ProjectSortOrder.NAME_ASC -> list.sortedBy { it.fileName.lowercase(Locale.getDefault()) }
            ProjectSortOrder.PAGES_DESC -> list.sortedByDescending { it.pageCount }
        }
    }

    val filteredDrafts = remember(drafts, searchQuery, selectedCategory, sortOrder) {
        val list = drafts.filter {
            (searchQuery.isBlank() ||
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.divisionMethod.contains(searchQuery, ignoreCase = true)) &&
                matchesCategoryFilter(it.divisionMethod, selectedCategory)
        }
        when (sortOrder) {
            ProjectSortOrder.DATE_DESC -> list.sortedByDescending { it.lastModified }
            ProjectSortOrder.NAME_ASC -> list.sortedBy { it.title.lowercase(Locale.getDefault()) }
            ProjectSortOrder.PAGES_DESC -> list.sortedByDescending { it.pageCount }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (com.example.ui.theme.LocalIsLiquidTheme.current) {
                    val liquidPalette = com.example.ui.theme.getMeshGlowPalette(com.example.ui.theme.LocalLiquidGlowPreset.current)
                    Modifier.background(liquidPalette.baseBackground)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.background)
                }
            )
    ) {
        val isLandscape = maxWidth > maxHeight
        val isCompactLandscapeHeight = isLandscape && maxHeight < 440.dp
        val isLiquidNow = com.example.ui.theme.LocalIsLiquidTheme.current
        val themePrefs = remember(context) { com.example.util.ThemePreferences.getInstance(context) }
        val onToggleVisualStyle: () -> Unit = remember(isLiquidNow, themePrefs) {
            {
                if (isLiquidNow) {
                    themePrefs.setThemeId("material_expressive")
                    themePrefs.setBrightnessOverride("light")
                } else {
                    themePrefs.setThemeMode(com.example.util.AppThemeMode.TONAL_GLOW)
                    themePrefs.setLiquidGlowPreset("liquid_glass")
                    themePrefs.setBrightnessOverride("dark")
                }
            }
        }

        val homeBgHazeState = rememberHazeState()
        val homeContentHazeState = rememberHazeState()
        val windowBlurReady = com.example.ui.theme.LocalWindowBlurReady.current
        val disableHeavyShaders = com.example.ui.theme.LocalDisableHeavyShaders.current
        val homeBlurCaptureActive = (isLiquidNow || com.example.ui.theme.LocalMaterialBlurEnabled.current) &&
            windowBlurReady && !disableHeavyShaders

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (homeBlurCaptureActive) {
                        Modifier
                            .hazeSource(homeBgHazeState, zIndex = 0f)
                            .hazeSource(homeContentHazeState, zIndex = 0f)
                    } else {
                        Modifier
                    }
                )
        ) {
            if (isLiquidNow) {
                com.example.ui.theme.LiveLiquidMeshBackground(
                    modifier = Modifier.fillMaxSize(),
                    preset = com.example.ui.theme.LocalLiquidGlowPreset.current,
                    intensity = com.example.ui.theme.LocalLiquidGlowIntensity.current,
                    tiltOffset = androidx.compose.ui.geometry.Offset.Zero
                )
            } else {
                ExpressiveHeaderBackdrop(modifier = Modifier.fillMaxSize())
            }

            val homeInfographicTelemetry = remember(recents, drafts) {
                val totalDocs = recents.size + drafts.size
                val totalPages = recents.sumOf { it.pageCount } + drafts.sumOf { it.pageCount }
                val totalSheets = recents.sumOf { it.sheetCount } + drafts.sumOf { it.sheetCount }
                val savedPct = if (totalPages > 0 && totalSheets > 0 && totalPages > totalSheets) {
                    (((totalPages - totalSheets).toFloat() / totalPages.toFloat()) * 100f).toInt().coerceIn(1, 95)
                } else {
                    0
                }
                com.example.model.BackgroundInfographicTelemetry(
                    totalDocs = totalDocs,
                    totalPages = totalPages,
                    totalSheets = totalSheets,
                    paperSavedPercent = savedPct
                )
            }
            com.example.ui.theme.PageWeaverInfographicBackdrop(
                target = com.example.model.BackgroundInfographicTarget.HOME,
                telemetry = homeInfographicTelemetry,
                modifier = Modifier.fillMaxSize()
            )
        }

        CompositionLocalProvider(
            LocalBackgroundHazeState provides homeBgHazeState,
            LocalBackdropHazeState provides homeContentHazeState
        ) {
        if (isLandscape) {
            // LANDSCAPE / WIDE-SCREEN STUDIO (MATERIAL 3 EXPRESSIVE & LIQUID GLASS):
            // Floating Left Capsule Rail + Unified Expressive Glass Header + Adaptive 2-Pane Split Dashboard
            val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
            val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
            val isPureWhite = LocalIsPureWhiteTheme.current
            val colorful = LocalThemeColorfulPalette.current
            val draftManager = remember(context) { RecentsDraftsManager.getInstance(context) }
            val hasActiveFilterOrSearch = searchQuery.isNotBlank() || selectedCategory != ProjectCategoryFilter.ALL
            val homeReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(top = statusBarInset, bottom = navBarInset)
            ) {
                ExpressiveLandscapeNavigationRail(
                    selectedTab = selectedTab,
                    recentsCount = recents.size,
                    draftsCount = drafts.size,
                    bottomBarActions = userPreferences.homeBottomBarActions,
                    onSelectRecents = { selectedTab = HomeTab.RECENTS },
                    onSelectDrafts = { selectedTab = HomeTab.DRAFTS },
                    onOpenCreate = { showCreateSurface = true },
                    onOpenSettings = onOpenSettings,
                    onToggleVisualStyle = onToggleVisualStyle,
                    onStartSearch = { isSearchActive = true },
                    selectedCategory = selectedCategory,
                    sortOrder = sortOrder,
                    onSelectCategory = { selectedCategory = it },
                    onSelectSort = { sortOrder = it },
                    onDirectPrint = {
                        showHomePrintStation = true
                    },
                    onOpenHandbook = { showGlossaryDialog = true },
                    onOpenStorage = onOpenStorage,
                    onScanDocument = handleHomeScanRequest,
                    onImportDocument = onImportDocument,
                    onImportImages = onImportImages,
                    onLoadSample = onLoadSample,
                    onStartBlankDocument = onStartBlankDocument,
                    onOpenBarCustomizer = onOpenBarCustomizer,
                    modifier = Modifier.padding(
                        start = if (isCompactLandscapeHeight) 8.dp else 12.dp,
                        top = if (isCompactLandscapeHeight) 4.dp else 8.dp,
                        bottom = if (isCompactLandscapeHeight) 6.dp else 10.dp
                    )
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    ExpressiveGlassHeader(
                        isSearchActive = isSearchActive,
                        searchQuery = searchQuery,
                        selectedTab = selectedTab,
                        selectedCategory = selectedCategory,
                        sortOrder = sortOrder,
                        showFilterSortMenu = showFilterSortMenu,
                        topBarActions = userPreferences.homeTopBarActions,
                        bottomBarActions = userPreferences.homeBottomBarActions,
                        onCloseSearch = {
                            isSearchActive = false
                            searchQuery = ""
                        },
                        onSearchChange = { searchQuery = it },
                        onClearSearch = { searchQuery = "" },
                        onStartSearch = { isSearchActive = true },
                        onOpenFilterMenu = { showFilterSortMenu = true },
                        onDismissFilterMenu = { showFilterSortMenu = false },
                        onSelectCategory = { selectedCategory = it },
                        onSelectSort = { sortOrder = it },
                        onToggleVisualStyle = onToggleVisualStyle,
                        onOpenBackgroundInfographics = onOpenBackgroundInfographics,
                        onOpenBarCustomizer = onOpenBarCustomizer,
                        onOpenSettings = onOpenSettings,
                        onOpenStorage = onOpenStorage,
                        onDirectPrint = {
                            showHomePrintStation = true
                        },
                        onDirectPrintDoublePress = {
                            if (recents.isNotEmpty()) {
                                runHomePrintWithWifiCheck { onPrintRecentWithFilter(recents.first(), SheetExportFilter.ALL) }
                            } else if (drafts.isNotEmpty()) {
                                runHomePrintWithWifiCheck { onPrintDraftWithFilter(drafts.first(), SheetExportFilter.ALL) }
                            } else {
                                onLoadSample()
                            }
                        },
                        onOpenHandbook = { showGlossaryDialog = true },
                        onScanDocument = handleHomeScanRequest,
                        onImportDocument = onImportDocument,
                        onImportImages = onImportImages,
                        onLoadSample = onLoadSample,
                        onStartBlankDocument = onStartBlankDocument,
                        onSelectRecents = { selectedTab = HomeTab.RECENTS },
                        onSelectDrafts = { selectedTab = HomeTab.DRAFTS },
                        onOpenCreate = { showCreateSurface = true }
                    )

                    val homeSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
                    AnimatedVisibility(
                        visible = selectedCategory != ProjectCategoryFilter.ALL,
                        enter = expressiveSpringExpand(homeReducedMotion, homeSpeedScale),
                        exit = expressiveSpringShrink(homeReducedMotion, homeSpeedScale)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = true,
                                onClick = { selectedCategory = ProjectCategoryFilter.ALL },
                                label = { Text("${com.example.util.tr("Filter:")} ${com.example.util.tr(selectedCategory.label)} ✕", fontSize = 11.5.sp) },
                                colors = themedFilterChipColors(),
                                border = themedFilterChipBorder(true),
                                modifier = Modifier.defaultMinSize(minHeight = 32.dp)
                            )
                        }
                    }

                    // Adaptive 2-Pane Split Studio Content
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = if (isCompactLandscapeHeight) 10.dp else 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscapeHeight) 10.dp else 16.dp)
                    ) {
                        // Left Pane: Compact Studio Launch & Library Summary
                        if (!hasActiveFilterOrSearch) {
                            Column(
                                modifier = Modifier
                                    .weight(if (isCompactLandscapeHeight) 0.92f else 0.86f)
                                    .fillMaxHeight()
                                    .then(if (homeBlurCaptureActive) Modifier.hazeSource(homeContentHazeState, zIndex = 1f) else Modifier)
                                    .verticalScroll(rememberScrollState())
                                    .padding(top = 4.dp, bottom = if (isCompactLandscapeHeight) 10.dp else 18.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscapeHeight) 8.dp else 12.dp)
                            ) {
                                HomePrinterCommandBar(
                                    onOpenPrintQueue = {
                                        openHomePrintQueueDirectly = true
                                        showHomePrintStation = true
                                    },
                                    onOpenPrinters = {
                                        openHomePrintQueueDirectly = false
                                        showHomePrintStation = true
                                    },
                                    onOpenSmartCopy = onOpenSmartCopy,
                                    onOpenPrinterScanner = { showHomePrinterScanner = true }
                                )
                                StudioLaunchCard(
                                    onImportFiles = onImportDocument,
                                    onImportPhotos = onImportImages,
                                    onScanDocument = handleHomeScanRequest,
                                    onStartBlank = onStartBlankDocument,
                                    onOpenCreateSheet = { showCreateSurface = true },
                                    onOpenSmartCopy = onOpenSmartCopy,
                                    recents = recents,
                                    drafts = drafts,
                                    onOpenStorage = onOpenStorage
                                )
                            }
                        }

                        // Right Pane: Scrollable Documents Feed (Recents / Drafts)
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                com.example.ui.theme.expressiveContentTransform(
                                    reducedMotion = homeReducedMotion,
                                    speedScale = homeSpeedScale,
                                    slideDirection = if (targetState == HomeTab.DRAFTS) 1 else -1
                                )
                            },
                            modifier = Modifier
                                .weight(1.08f)
                                .fillMaxHeight(),
                            label = "new_home_landscape_tab_transition"
                        ) { activeHomeTab ->
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (homeBlurCaptureActive) Modifier.hazeSource(homeContentHazeState, zIndex = 1f) else Modifier),
                                contentPadding = PaddingValues(top = 4.dp, bottom = if (isCompactLandscapeHeight) 10.dp else 22.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscapeHeight) 8.dp else 12.dp)
                            ) {
                                item(key = "landscape_docs_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val headerTitle = if (activeHomeTab == HomeTab.RECENTS) {
                                            com.example.util.tr("Recent Exports")
                                        } else {
                                            com.example.util.tr("Saved Drafts")
                                        }
                                        val activeCount = if (activeHomeTab == HomeTab.RECENTS) filteredRecents.size else filteredDrafts.size
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = headerTitle,
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onBackground
                                            )
                                            if (activeCount > 0) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = activeCount.toString(),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        TextButton(
                                            onClick = {
                                                if (hasActiveFilterOrSearch) {
                                                    searchQuery = ""
                                                    selectedCategory = ProjectCategoryFilter.ALL
                                                } else {
                                                    onLoadSample()
                                                }
                                            },
                                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                        ) {
                                            Text(
                                                text = if (hasActiveFilterOrSearch) com.example.util.tr("Clear") else com.example.util.tr("Try Sample"),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }

                                when (activeHomeTab) {
                                    HomeTab.RECENTS -> {
                                        if (filteredRecents.isEmpty()) {
                                            item(key = "landscape_recents_empty") {
                                                Surface(
                                                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                                                    color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLowest),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.24f)
                                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .android16BackdropBlur(cornerRadius = 22.dp, useBackgroundOnly = true)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (hasActiveFilterOrSearch) Icons.Default.Search else Icons.Default.History,
                                                            contentDescription = null,
                                                            tint = if (isLiquid && !isLightTone) Color.White else colorful.primary,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = com.example.util.tr(if (hasActiveFilterOrSearch) "No Matching Exports" else "No Recent Exports Yet"),
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
                                                            )
                                                            Text(
                                                                text = com.example.util.tr(if (hasActiveFilterOrSearch) "Try clearing search or filters." else "Exported PDFs and booklets will appear right here."),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            items(filteredRecents, key = { "landscape_recent_${it.id}" }, contentType = { "recent_card" }) { item ->
                                                Box(
                                                    modifier = Modifier.animateItem(
                                                        placementSpec = ExpressiveMotion.defaultSpatialIntOffset
                                                    )
                                                ) {
                                                    RecentItemCard(
                                                        item = item,
                                                        onOpen = { onOpenRecent(item) },
                                                        onEdit = { onEditRecent(item) },
                                                        onShare = { onShareRecent(item) },
                                                        onPrint = { printingRecentTarget = item },
                                                        onRename = {
                                                            renameTargetRecent = item
                                                            renameInputText = com.example.model.ExportFormat.stripKnownExtension(item.fileName)
                                                        },
                                                        onRemove = { onRemoveRecent(item.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    HomeTab.DRAFTS -> {
                                        if (filteredDrafts.isEmpty()) {
                                            item(key = "landscape_drafts_empty") {
                                                Surface(
                                                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                                                    color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLowest),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.24f)
                                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .android16BackdropBlur(cornerRadius = 22.dp, useBackgroundOnly = true)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        val activeLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
                                                        val liquidBadgeAccent = remember(activeLiquidPreset) {
                                                            com.example.ui.theme.getMeshGlowPalette(activeLiquidPreset).primary
                                                        }
                                                        EmptyCollectionBadgeGraphic(
                                                            isSearchEmpty = hasActiveFilterOrSearch,
                                                            accent = if (isLiquid && !isLightTone) liquidBadgeAccent else colorful.emerald,
                                                            size = 42.dp
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = com.example.util.tr(if (hasActiveFilterOrSearch) "No Matching Drafts" else "No Saved Drafts"),
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
                                                            )
                                                            Text(
                                                                text = com.example.util.tr(if (hasActiveFilterOrSearch) "Try clearing search or filters." else "Unfinished projects and OCR edits auto-save here."),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            items(filteredDrafts, key = { "landscape_draft_${it.id}" }, contentType = { "draft_card" }) { draft ->
                                                Box(
                                                    modifier = Modifier.animateItem(
                                                        placementSpec = ExpressiveMotion.defaultSpatialIntOffset
                                                    )
                                                ) {
                                                    DraftItemCard(
                                                        draft = draft,
                                                        thumbFile = draftManager.getDraftThumbnailFile(draft),
                                                        onResume = { onResumeDraft(draft) },
                                                        onRename = {
                                                            renameTargetDraft = draft
                                                            renameInputText = draft.title
                                                        },
                                                        onPrint = { printingDraftTarget = draft },
                                                        onDelete = { onDeleteDraft(draft.id) },
                                                        onEditPreferences = { editingDraftTarget = draft },
                                                        onApplyDefaults = { onApplyUserPreferencesToDraft(draft) }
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
            }
        } else {
            // PORTRAIT MODE: Material 3 Expressive & Liquid Glass Unified Flow + Floating Capsule Nav
            val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
            val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
            val isPureWhite = LocalIsPureWhiteTheme.current
            val colorful = LocalThemeColorfulPalette.current
            val draftManager = remember(context) { RecentsDraftsManager.getInstance(context) }
            val hasActiveFilterOrSearch = searchQuery.isNotBlank() || selectedCategory != ProjectCategoryFilter.ALL

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusBarInset)
            ) {
                ExpressiveGlassHeader(
                    isSearchActive = isSearchActive,
                    searchQuery = searchQuery,
                    selectedTab = selectedTab,
                    selectedCategory = selectedCategory,
                    sortOrder = sortOrder,
                    showFilterSortMenu = showFilterSortMenu,
                    topBarActions = userPreferences.homeTopBarActions,
                    bottomBarActions = userPreferences.homeBottomBarActions,
                    onCloseSearch = {
                        isSearchActive = false
                        searchQuery = ""
                    },
                    onSearchChange = { searchQuery = it },
                    onClearSearch = { searchQuery = "" },
                    onStartSearch = { isSearchActive = true },
                    onOpenFilterMenu = { showFilterSortMenu = true },
                    onDismissFilterMenu = { showFilterSortMenu = false },
                    onSelectCategory = { selectedCategory = it },
                    onSelectSort = { sortOrder = it },
                    onToggleVisualStyle = onToggleVisualStyle,
                    onOpenBackgroundInfographics = onOpenBackgroundInfographics,
                    onOpenBarCustomizer = onOpenBarCustomizer,
                    onOpenSettings = onOpenSettings,
                    onOpenStorage = onOpenStorage,
                    onDirectPrint = {
                        showHomePrintStation = true
                    },
                    onDirectPrintDoublePress = {
                        if (recents.isNotEmpty()) {
                            runHomePrintWithWifiCheck { onPrintRecentWithFilter(recents.first(), SheetExportFilter.ALL) }
                        } else if (drafts.isNotEmpty()) {
                            runHomePrintWithWifiCheck { onPrintDraftWithFilter(drafts.first(), SheetExportFilter.ALL) }
                        } else {
                            onLoadSample()
                        }
                    },
                    onOpenHandbook = { showGlossaryDialog = true },
                    onScanDocument = handleHomeScanRequest,
                    onImportDocument = onImportDocument,
                    onImportImages = onImportImages,
                    onLoadSample = onLoadSample,
                    onStartBlankDocument = onStartBlankDocument,
                    onSelectRecents = { selectedTab = HomeTab.RECENTS },
                    onSelectDrafts = { selectedTab = HomeTab.DRAFTS },
                    onOpenCreate = { showCreateSurface = true }
                )

                val homeReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
                val homeSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
                AnimatedVisibility(
                    visible = selectedCategory != ProjectCategoryFilter.ALL,
                    enter = expressiveSpringExpand(homeReducedMotion, homeSpeedScale),
                    exit = expressiveSpringShrink(homeReducedMotion, homeSpeedScale)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = true,
                            onClick = { selectedCategory = ProjectCategoryFilter.ALL },
                            label = { Text("${com.example.util.tr("Filter:")} ${com.example.util.tr(selectedCategory.label)} ✕", fontSize = 11.5.sp) },
                            colors = themedFilterChipColors(),
                            border = themedFilterChipBorder(true),
                            modifier = Modifier.defaultMinSize(minHeight = 32.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        com.example.ui.theme.expressiveContentTransform(
                            reducedMotion = homeReducedMotion,
                            speedScale = homeSpeedScale,
                            slideDirection = if (targetState == HomeTab.DRAFTS) 1 else -1
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    label = "new_home_tab_transition"
                ) { activeHomeTab ->
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (homeBlurCaptureActive) Modifier.hazeSource(homeContentHazeState, zIndex = 1f) else Modifier),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 6.dp,
                            bottom = 118.dp + navBarInset
                        ),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (activeHomeTab == HomeTab.RECENTS && !hasActiveFilterOrSearch) {
                            item(key = "home_printer_command_bar") {
                                HomePrinterCommandBar(
                                    onOpenPrintQueue = {
                                        openHomePrintQueueDirectly = true
                                        showHomePrintStation = true
                                    },
                                    onOpenPrinters = {
                                        openHomePrintQueueDirectly = false
                                        showHomePrintStation = true
                                    },
                                    onOpenSmartCopy = onOpenSmartCopy,
                                    onOpenPrinterScanner = { showHomePrinterScanner = true },
                                    modifier = Modifier
                                        .widthIn(max = 600.dp)
                                        .animateItem(placementSpec = ExpressiveMotion.defaultSpatialIntOffset)
                                )
                            }

                            item(key = "studio_launch_card") {
                                StudioLaunchCard(
                                    onImportFiles = onImportDocument,
                                    onImportPhotos = onImportImages,
                                    onScanDocument = handleHomeScanRequest,
                                    onStartBlank = onStartBlankDocument,
                                    onOpenCreateSheet = { showCreateSurface = true },
                                    onOpenSmartCopy = onOpenSmartCopy,
                                    recents = recents,
                                    drafts = drafts,
                                    onOpenStorage = onOpenStorage,
                                    modifier = Modifier
                                        .widthIn(max = 600.dp)
                                        .animateItem(placementSpec = ExpressiveMotion.defaultSpatialIntOffset)
                                )
                            }
                        }

                        // Section Header for Documents (Recents or Drafts)
                        item(key = "documents_section_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp)
                                    .animateItem(placementSpec = ExpressiveMotion.defaultSpatialIntOffset)
                                    .padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val headerTitle = if (activeHomeTab == HomeTab.RECENTS) {
                                com.example.util.tr("Recent Exports")
                            } else {
                                com.example.util.tr("Saved Drafts")
                            }
                            val activeCount = if (activeHomeTab == HomeTab.RECENTS) filteredRecents.size else filteredDrafts.size
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = headerTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                                if (activeCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = activeCount.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = {
                                    if (hasActiveFilterOrSearch) {
                                        searchQuery = ""
                                        selectedCategory = ProjectCategoryFilter.ALL
                                    } else {
                                        onLoadSample()
                                    }
                                }
                            ) {
                                Text(
                                    text = if (hasActiveFilterOrSearch) com.example.util.tr("Clear") else com.example.util.tr("Try Sample"),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    when (activeHomeTab) {
                        HomeTab.RECENTS -> {
                            if (filteredRecents.isEmpty()) {
                                item(key = "recents_empty_inline") {
                                    Surface(
                                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                                        color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLowest),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.24f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 600.dp)
                                            .animateItem(placementSpec = ExpressiveMotion.defaultSpatialIntOffset)
                                            .android16BackdropBlur(cornerRadius = 22.dp, useBackgroundOnly = true)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (hasActiveFilterOrSearch) Icons.Default.Search else Icons.Default.History,
                                                contentDescription = null,
                                                tint = if (isLiquid && !isLightTone) Color.White else colorful.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = com.example.util.tr(if (hasActiveFilterOrSearch) "No Matching Exports" else "No Recent Exports Yet"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = com.example.util.tr(if (hasActiveFilterOrSearch) "Try clearing search or filters." else "Exported PDFs and booklets will appear right here."),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(filteredRecents, key = { "recent_${it.id}" }, contentType = { "recent_card" }) { item ->
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 600.dp)
                                            .animateItem(placementSpec = ExpressiveMotion.defaultSpatialIntOffset)
                                    ) {
                                        RecentItemCard(
                                            item = item,
                                            onOpen = { onOpenRecent(item) },
                                            onEdit = { onEditRecent(item) },
                                            onShare = { onShareRecent(item) },
                                            onPrint = { printingRecentTarget = item },
                                            onRename = {
                                                renameTargetRecent = item
                                                renameInputText = com.example.model.ExportFormat.stripKnownExtension(item.fileName)
                                            },
                                            onRemove = { onRemoveRecent(item.id) }
                                        )
                                    }
                                }
                            }
                        }

                        HomeTab.DRAFTS -> {
                            if (filteredDrafts.isEmpty()) {
                                item(key = "drafts_empty_inline") {
                                    Surface(
                                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                                        color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLowest),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.24f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 600.dp)
                                            .android16BackdropBlur(cornerRadius = 22.dp, useBackgroundOnly = true)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            val activeLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
                                            val liquidBadgeAccent = remember(activeLiquidPreset) {
                                                com.example.ui.theme.getMeshGlowPalette(activeLiquidPreset).primary
                                            }
                                            EmptyCollectionBadgeGraphic(
                                                isSearchEmpty = hasActiveFilterOrSearch,
                                                accent = if (isLiquid && !isLightTone) liquidBadgeAccent else colorful.emerald,
                                                size = 42.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = com.example.util.tr(if (hasActiveFilterOrSearch) "No Matching Drafts" else "No Saved Drafts"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = com.example.util.tr(if (hasActiveFilterOrSearch) "Try clearing search or filters." else "Unfinished projects and OCR edits auto-save here."),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(filteredDrafts, key = { "draft_${it.id}" }, contentType = { "draft_card" }) { draft ->
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 600.dp)
                                            .animateItem(placementSpec = ExpressiveMotion.defaultSpatialIntOffset)
                                    ) {
                                        DraftItemCard(
                                            draft = draft,
                                            thumbFile = draftManager.getDraftThumbnailFile(draft),
                                            onResume = { onResumeDraft(draft) },
                                            onRename = {
                                                renameTargetDraft = draft
                                                renameInputText = draft.title
                                            },
                                            onPrint = { printingDraftTarget = draft },
                                            onDelete = { onDeleteDraft(draft.id) },
                                            onEditPreferences = { editingDraftTarget = draft },
                                            onApplyDefaults = { onApplyUserPreferencesToDraft(draft) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }

            // FULL-WIDTH FLOATING BOTTOM CAPSULE BAR (Material 3 Expressive / Liquid Glass)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .padding(bottom = navBarInset),
                contentAlignment = Alignment.Center
            ) {
                ExpressiveFloatingBottomBar(
                    selectedTab = selectedTab,
                    recentsCount = recents.size,
                    draftsCount = drafts.size,
                    bottomBarActions = userPreferences.homeBottomBarActions,
                    onSelectRecents = { selectedTab = HomeTab.RECENTS },
                    onSelectDrafts = { selectedTab = HomeTab.DRAFTS },
                    onOpenCreate = { showCreateSurface = true },
                    onOpenSettings = onOpenSettings,
                    onStartSearch = { isSearchActive = true },
                    onOpenFilterMenu = { showFilterSortMenu = true },
                    selectedCategory = selectedCategory,
                    sortOrder = sortOrder,
                    onSelectCategory = { selectedCategory = it },
                    onSelectSort = { sortOrder = it },
                    onDirectPrint = {
                        showHomePrintStation = true
                    },
                    onOpenHandbook = { showGlossaryDialog = true },
                    onOpenStorage = onOpenStorage,
                    onScanDocument = handleHomeScanRequest,
                    onImportDocument = onImportDocument,
                    onImportImages = onImportImages,
                    onLoadSample = onLoadSample,
                    onStartBlankDocument = onStartBlankDocument,
                    onOpenBarCustomizer = onOpenBarCustomizer,
                    modifier = Modifier.widthIn(max = 520.dp)
                )
            }
        }
        }
    }

        // =========================================================
        // EXPRESSIVE CREATION SURFACE (M3 Floating Sheet)
        // Options: Import Document, Import Pictures, Start Blank, Load Sample File
        // =========================================================
        if (showCreateSurface) {
            val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
            val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
            val materialBlurEnabled = com.example.ui.theme.LocalMaterialBlurEnabled.current
            val isM3BlurActive = !isLiquid && materialBlurEnabled
            val colorful = LocalThemeColorfulPalette.current
            val sheetContainerColor = when {
                isLiquid -> Color.Transparent
                isM3BlurActive -> themedFloatingGlassTintColor(themedDialogContainerColor(), isFloatingBar = true)
                else -> themedDialogContainerColor()
            }
            val titleColor = if (isLiquid) {
                if (isLightTone) Color(0xFF0F172A) else Color(0xFFF8FAFC)
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            val subtitleColor = if (isLiquid) {
                if (isLightTone) Color(0xFF334155) else Color(0xFFCBD5E1)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }

            val createSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showCreateSurface = false },
                sheetState = createSheetState,
                sheetMaxWidth = Dp.Unspecified,
                shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomEnd = 0.dp,
                    bottomStart = 0.dp
                ),
                containerColor = sheetContainerColor,
                tonalElevation = if (isLiquid || isM3BlurActive) 0.dp else 8.dp,
                dragHandle = if (isLiquid) null else {
                    {
                        Surface(
                            modifier = Modifier
                                .padding(top = 10.dp, bottom = 2.dp)
                                .size(width = 36.dp, height = 4.dp),
                            shape = RoundedCornerShape(2.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        ) {}
                    }
                }
            ) {
                val sheetView = androidx.compose.ui.platform.LocalView.current
                val sheetBlurPx = com.example.ui.theme.LocalMaterialBlurRadius.current.toInt().coerceIn(12, 48)
                SideEffect {
                    val sheetWindow = (sheetView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
                    com.example.ui.theme.applyAndroid16DialogWindowBlur(
                        window = sheetWindow,
                        enabled = isLiquid || materialBlurEnabled,
                        blurRadiusPx = sheetBlurPx
                    )
                }
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isLandscapeSheet = maxWidth > maxHeight && maxWidth >= 500.dp
                    val isCompactHeightSheet = maxHeight < 440.dp
                    if (isLiquid) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .zIndex(0f)
                                .clip(
                                    dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(
                                        topStart = 28.dp,
                                        topEnd = 28.dp,
                                        bottomEnd = 0.dp,
                                        bottomStart = 0.dp
                                    )
                                )
                        ) {
                            com.example.ui.theme.LiveLiquidMeshBackground(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = if (isLightTone) 0.42f else 0.36f },
                                overlayAmbientOnly = true
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .liquidFrostedPanel(
                                        cornerRadius = 28.dp,
                                        borderAlpha = 0.38f,
                                        isButton = false
                                    )
                            )
                        }
                    } else if (isM3BlurActive) {
                        com.example.ui.theme.Material3ExpressiveBlurBackdrop(
                            modifier = Modifier
                                .matchParentSize()
                                .zIndex(0f),
                            cornerRadius = 28.dp,
                            baseColor = themedDialogContainerColor(),
                            accentColor = colorful.primary,
                            useBackgroundOnly = true,
                            blurRadius = 28.dp
                        )
                    }
                    val optionCardBg = com.example.ui.theme.themedSettingsCardColor()

                    val scanCard: @Composable () -> Unit = {
                        ExpressiveCreationOptionCard(
                            title = com.example.util.tr("Scan Physical Pages"),
                            subtitle = com.example.util.tr("Camera or Wi-Fi scanner"),
                            icon = Icons.Default.DocumentScanner,
                            iconTint = colorful.cyan,
                            containerColor = optionCardBg,
                            onClick = {
                                showCreateSurface = false
                                handleHomeScanRequest()
                            }
                        )
                    }
                    val pdfCard: @Composable () -> Unit = {
                        ExpressiveCreationOptionCard(
                            title = com.example.util.tr("Import Documents & Slides"),
                            subtitle = com.example.util.tr("PDF, DOCX, PPTX, XLSX & Text"),
                            icon = Icons.Default.PictureAsPdf,
                            iconTint = colorful.coral,
                            containerColor = optionCardBg,
                            onClick = {
                                showCreateSurface = false
                                onImportDocument()
                            }
                        )
                    }
                    val imagesCard: @Composable () -> Unit = {
                        ExpressiveCreationOptionCard(
                            title = com.example.util.tr("Import Pictures & Images"),
                            subtitle = com.example.util.tr("Photos into PDF pages"),
                            icon = Icons.Default.Image,
                            iconTint = colorful.emerald,
                            containerColor = optionCardBg,
                            onClick = {
                                showCreateSurface = false
                                onImportImages()
                            }
                        )
                    }
                    val blankCard: @Composable () -> Unit = {
                        ExpressiveCreationOptionCard(
                            title = com.example.util.tr("Blank Project"),
                            subtitle = com.example.util.tr("Fresh workspace layout"),
                            icon = Icons.AutoMirrored.Filled.NoteAdd,
                            iconTint = colorful.amber,
                            containerColor = optionCardBg,
                            onClick = {
                                showCreateSurface = false
                                onStartBlankDocument()
                            }
                        )
                    }
                    val sampleCard: @Composable () -> Unit = {
                        ExpressiveCreationOptionCard(
                            title = com.example.util.tr("Sample Publication"),
                            subtitle = com.example.util.tr("8-page test project"),
                            icon = PageWeaverIcons.SamplePublication,
                            iconTint = colorful.violet,
                            containerColor = optionCardBg,
                            onClick = {
                                showCreateSurface = false
                                onLoadSample()
                            }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(1f)
                            .then(
                                if (isLandscapeSheet) {
                                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                } else Modifier
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = if (isCompactHeightSheet) 16.dp else 20.dp)
                            .padding(bottom = navBarInset + if (isCompactHeightSheet || isLandscapeSheet) 10.dp else 16.dp, top = if (isLiquid) 10.dp else 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = com.example.util.tr("New Project"),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = titleColor
                                )
                                Text(
                                    text = com.example.util.tr("Choose a source to start"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subtitleColor
                                )
                            }
                            IconButton(
                                onClick = { showCreateSurface = false },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = com.example.util.tr("Close"),
                                    tint = subtitleColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isCompactHeightSheet || isLandscapeSheet) 8.dp else 12.dp))

                        if (isLandscapeSheet) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        ExpressiveStaggeredReveal(delayMillis = 0) { scanCard() }
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        ExpressiveStaggeredReveal(delayMillis = 45) { pdfCard() }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        ExpressiveStaggeredReveal(delayMillis = 90) { imagesCard() }
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        ExpressiveStaggeredReveal(delayMillis = 135) { blankCard() }
                                    }
                                }
                                ExpressiveStaggeredReveal(delayMillis = 180) { sampleCard() }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExpressiveStaggeredReveal(delayMillis = 0) { scanCard() }
                                ExpressiveStaggeredReveal(delayMillis = 45) { pdfCard() }
                                ExpressiveStaggeredReveal(delayMillis = 90) { imagesCard() }
                                ExpressiveStaggeredReveal(delayMillis = 135) { blankCard() }
                                ExpressiveStaggeredReveal(delayMillis = 180) { sampleCard() }
                            }
                        }
                    }
                }
            }
        }

        // Rename Recent Dialog
        renameTargetRecent?.let { recentItem ->
            com.example.ui.theme.ExpressiveAlertDialog(
                onDismissRequest = { renameTargetRecent = null },
                title = { Text(com.example.util.tr("Rename File"), fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = renameInputText,
                        onValueChange = { renameInputText = it },
                        singleLine = true,
                        label = { Text(com.example.util.tr("Filename")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (renameInputText.isNotBlank()) {
                                onRenameRecent(recentItem.id, renameInputText.trim())
                            }
                            renameTargetRecent = null
                        },
                        colors = themedButtonColors(),
                        border = themedButtonBorder(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(com.example.util.tr("Rename"), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { renameTargetRecent = null },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(com.example.util.tr("Cancel"))
                    }
                }
            )
        }

        // Rename Draft Dialog
        renameTargetDraft?.let { draftItem ->
            com.example.ui.theme.ExpressiveAlertDialog(
                onDismissRequest = { renameTargetDraft = null },
                title = { Text(com.example.util.tr("Rename Draft"), fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = renameInputText,
                        onValueChange = { renameInputText = it },
                        singleLine = true,
                        label = { Text(com.example.util.tr("Draft Title")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (renameInputText.isNotBlank()) {
                                onRenameDraft(draftItem.id, renameInputText.trim())
                            }
                            renameTargetDraft = null
                        },
                        colors = themedButtonColors(),
                        border = themedButtonBorder(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(com.example.util.tr("Rename"), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { renameTargetDraft = null },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(com.example.util.tr("Cancel"))
                    }
                }
            )
        }

        // Edit Old Project Specifications Dialog
        editingDraftTarget?.let { targetDraft ->
            DraftPreferencesDialog(
                draft = targetDraft,
                globalPreferences = userPreferences,
                onSaveConfig = onUpdateDraftConfig,
                onDismiss = { editingDraftTarget = null }
            )
        }

        // Unified Print Station for Recent Exports
        printingRecentTarget?.let { target ->
            PrintStationDialog(
                documentName = target.fileName,
                config = SheetConfig(
                    impositionOrder = if (target.divisionMethod.contains("Booklet", ignoreCase = true)) {
                        ImpositionOrder.BOOKLET
                    } else {
                        ImpositionOrder.SEQUENTIAL
                    }
                ),
                sheetCount = target.sheetCount.coerceAtLeast(1),
                draftKey = "recent_${target.id}",
                initialFilter = SheetExportFilter.ALL,
                hasActiveDocument = File(target.filePath).exists(),
                onPrepareSpoolPdf = { filter, _, _, _, _, _, _, _, _, _, _, _ ->
                    val src = File(target.filePath)
                    if (!src.exists()) null
                    else if (filter == SheetExportFilter.ALL) src
                    else com.example.util.PdfPrintHelper.extractFilteredPassFile(context, src, filter)
                },
                onLaunchSystemSpooler = { filter ->
                    printingRecentTarget = null
                    onPrintRecentWithFilter(target, filter)
                },
                onDismiss = { printingRecentTarget = null }
            )
        }

        // Unified Print Station for Saved Drafts
        printingDraftTarget?.let { draft ->
            PrintStationDialog(
                documentName = draft.title,
                config = draft.config,
                sheetCount = draft.sheetCount.coerceAtLeast(1),
                draftKey = draft.id,
                savedPrintSettings = draft.config.printSettings,
                initialFilter = SheetExportFilter.ALL,
                hasActiveDocument = true,
                onSavePrintSettings = { updated ->
                    onUpdateDraftConfig(draft.id, draft.config.copy(printSettings = updated))
                },
                onPrepareSpoolPdf = { filter, colorMode, selectedSheets, paperOverride, orientOverride, qualityPreset, cropRect, layoutOverride, orderOverride, marginOverride, spacingOverride, cutLinesOverride ->
                    onPrepareDraftSpoolPdf(
                        draft,
                        filter,
                        colorMode,
                        selectedSheets,
                        paperOverride,
                        orientOverride,
                        qualityPreset,
                        cropRect,
                        layoutOverride,
                        orderOverride,
                        marginOverride,
                        spacingOverride,
                        cutLinesOverride
                    )
                },
                onLaunchSystemSpooler = { filter ->
                    printingDraftTarget = null
                    onPrintDraftWithFilter(draft, filter)
                },
                onDismiss = { printingDraftTarget = null }
            )
        }

        // In-App Print Station Hub (opened on Home Print button or Printer Command Bar Queue)
        if (showHomePrintStation) {
            val latestRecent = recents.firstOrNull { File(it.filePath).exists() }
            PrintStationDialog(
                documentName = latestRecent?.fileName ?: "",
                config = SheetConfig(
                    impositionOrder = if (latestRecent?.divisionMethod?.contains("Booklet", ignoreCase = true) == true) {
                        ImpositionOrder.BOOKLET
                    } else {
                        ImpositionOrder.SEQUENTIAL
                    }
                ),
                sheetCount = latestRecent?.sheetCount ?: 0,
                draftKey = latestRecent?.id ?: "home_station",
                initialFilter = SheetExportFilter.ALL,
                hasActiveDocument = latestRecent != null,
                openQueueDirectly = openHomePrintQueueDirectly,
                onPrepareSpoolPdf = { filter, _, _, _, _, _, _, _, _, _, _, _ ->
                    val recent = latestRecent ?: return@PrintStationDialog null
                    val src = File(recent.filePath)
                    if (!src.exists()) null
                    else if (filter == SheetExportFilter.ALL) src
                    else com.example.util.PdfPrintHelper.extractFilteredPassFile(context, src, filter)
                },
                onLaunchSystemSpooler = { filter ->
                    showHomePrintStation = false
                    openHomePrintQueueDirectly = false
                    if (latestRecent != null) {
                        onPrintRecentWithFilter(latestRecent, filter)
                    } else if (drafts.isNotEmpty()) {
                        onPrintDraftWithFilter(drafts.first(), filter)
                    }
                },
                onDismiss = {
                    showHomePrintStation = false
                    openHomePrintQueueDirectly = false
                }
            )
        }

        // Home Scan Source Chooser (Phone Camera vs Wi-Fi Printer Scanner)
        if (showHomeScanSourceChooser) {
            ScanSourceChooserDialog(
                onChoosePhoneCamera = {
                    showHomeScanSourceChooser = false
                    onScanDocument()
                },
                onChoosePrinterScanner = {
                    showHomeScanSourceChooser = false
                    showHomePrinterScanner = true
                },
                onDismiss = { showHomeScanSourceChooser = false }
            )
        }

        // Home Wi-Fi Printer Scanner (starts a brand-new document from flatbed/ADF scans)
        if (showHomePrinterScanner) {
            PrinterScannerDialog(
                onImportScannedFiles = { files ->
                    showHomePrinterScanner = false
                    if (files.isNotEmpty()) {
                        onScanDocumentUris(files.map { file ->
                            com.example.util.AndroidCompatUtils.safeFileProviderUri(context, file)
                                ?: Uri.fromFile(file)
                        })
                    }
                },
                onDismiss = { showHomePrinterScanner = false }
            )
        }

        // Accessible Prepress Handbook & Glossary Sheet
        if (showGlossaryDialog) {
            PrepressGlossaryDialog(
                initialCategory = GlossaryCategory.ALL,
                onDismiss = { showGlossaryDialog = false }
            )
        }

        if (showHomeWifiPrompt) {
            WifiRequiredPromptDialog(
                purpose = WifiPromptPurpose.PRINT,
                secondaryActionLabel = com.example.util.tr("Save as PDF / Continue"),
                onSecondaryAction = {
                    val action = pendingWifiPrintAction
                    showHomeWifiPrompt = false
                    pendingWifiPrintAction = null
                    action?.invoke()
                },
                onWifiEnabled = {
                    val action = pendingWifiPrintAction
                    showHomeWifiPrompt = false
                    pendingWifiPrintAction = null
                    action?.invoke()
                },
                onDismiss = {
                    showHomeWifiPrompt = false
                    pendingWifiPrintAction = null
                }
            )
        }
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentItemCard(
    item: RecentItem,
    onOpen: () -> Unit,
    onEdit: () -> Unit = {},
    onShare: () -> Unit,
    onPrint: (() -> Unit)? = null,
    onRename: () -> Unit,
    onRemove: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    var showMenu by remember { mutableStateOf(false) }

    val formattedDate = remember(item.timestamp) {
        SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val isPressed by cardInteraction.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 16.dp else 20.dp,
        animationSpec = ExpressiveMotion.fastSpatialDp,
        label = "recent_card_corner"
    )
    val scaleValue by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "recent_card_scale"
    )

    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isM3BlurActive = !isLiquid && com.example.ui.theme.LocalMaterialBlurEnabled.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isPressed)
    val recentCardBackdrop = when {
        isLiquid -> Color.Transparent
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val recentCardBorder = when {
        isLiquid || isM3BlurActive -> BorderStroke(1.dp, specularRim)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scaleValue)
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
            .combinedClickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpen()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showMenu = true
                }
            )
            .testTag("recent_item_${item.id}")
    ) {
        // LAYER 0: Frosted Glass / Backing plate (Middle UI translucent layer driven by live sliders)
        Box(
            modifier = Modifier
                .matchParentSize()
                .zIndex(0f)
                .then(
                    when {
                        isLiquid -> Modifier.liquidGlassBackdrop(
                            cornerRadius = cornerRadius,
                            isActive = isPressed,
                            isButton = false,
                            tiltOffset = androidx.compose.ui.geometry.Offset.Zero,
                            useBackgroundOnly = true
                        )
                        isM3BlurActive -> Modifier.android16BackdropBlur(
                            cornerRadius = cornerRadius,
                            useBackgroundOnly = true,
                            isButton = false
                        )
                        else -> Modifier
                    }
                )
                .background(recentCardBackdrop, dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
                .border(border = recentCardBorder, shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
        )

        // LAYER 1: Foreground Content
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // PDF Document Icon Thumbnail
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isPureWhite) colorful.rose.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = if (isPureWhite) colorful.rose else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Info column
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = com.example.util.tr(item.divisionMethod),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "• ${item.pageCount} ${com.example.util.tr("pages")} (${item.sheetCount} ${com.example.util.tr("sheets")})",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$formattedDate • ${item.fileSizeFormatted}",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Contextual Menu (Essentials only)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = com.example.util.tr("Options"),
                            tint = colorful.sky
                        )
                    }

                    LiquidDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Edit in Studio")) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colorful.cyan) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Open Document (PDF, Docs, PPT)")) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = colorful.sky) },
                            onClick = {
                                showMenu = false
                                onOpen()
                            }
                        )
                        if (onPrint != null) {
                            LiquidDropdownMenuItem(
                                text = { Text(com.example.util.tr("Direct Print")) },
                                leadingIcon = { Icon(Icons.Default.Print, contentDescription = null, tint = colorful.emerald) },
                                onClick = {
                                    showMenu = false
                                    onPrint()
                                }
                            )
                        }
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Share")) },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = colorful.violet) },
                            onClick = {
                                showMenu = false
                                onShare()
                            }
                        )
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Rename")) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colorful.amber) },
                            onClick = {
                                showMenu = false
                                onRename()
                            }
                        )
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Remove from Recents"), color = if (isLiquid) colorful.rose else MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = if (isLiquid) colorful.rose else MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onRemove()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DraftItemCard(
    draft: DraftItem,
    thumbFile: File?,
    onResume: () -> Unit,
    onRename: () -> Unit,
    onPrint: (() -> Unit)? = null,
    onDelete: () -> Unit,
    onEditPreferences: () -> Unit,
    onApplyDefaults: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    var showMenu by remember { mutableStateOf(false) }

    val formattedDate = remember(draft.lastModified) {
        SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(draft.lastModified))
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val isPressed by cardInteraction.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 16.dp else 20.dp,
        animationSpec = ExpressiveMotion.fastSpatialDp,
        label = "draft_card_corner"
    )
    val scaleValue by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "draft_card_scale"
    )

    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isM3BlurActive = !isLiquid && com.example.ui.theme.LocalMaterialBlurEnabled.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isPressed)
    val draftCardBackdrop = when {
        isLiquid -> Color.Transparent
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val draftCardBorder = when {
        isLiquid || isM3BlurActive -> BorderStroke(1.dp, specularRim)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scaleValue)
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
            .combinedClickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onResume()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showMenu = true
                }
            )
            .testTag("draft_item_${draft.id}")
    ) {
        // LAYER 0: Frosted Glass / Backing plate (Middle UI translucent layer driven by live sliders)
        Box(
            modifier = Modifier
                .matchParentSize()
                .zIndex(0f)
                .then(
                    when {
                        isLiquid -> Modifier.liquidGlassBackdrop(
                            cornerRadius = cornerRadius,
                            isActive = isPressed,
                            isButton = false,
                            tiltOffset = androidx.compose.ui.geometry.Offset.Zero,
                            useBackgroundOnly = true
                        )
                        isM3BlurActive -> Modifier.android16BackdropBlur(
                            cornerRadius = cornerRadius,
                            useBackgroundOnly = true,
                            isButton = false
                        )
                        else -> Modifier
                    }
                )
                .background(draftCardBackdrop, dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
                .border(border = draftCardBorder, shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
        )

        // LAYER 1: Foreground Content
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Thumbnail preview or fallback icon
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isPureWhite) colorful.indigo.copy(alpha = 0.12f) else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                if (thumbFile != null && thumbFile.exists()) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = com.example.util.tr("Draft thumbnail"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = if (isPureWhite) colorful.indigo else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Info Column
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = draft.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = com.example.util.tr(draft.divisionMethod),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "• ${draft.pageCount} ${com.example.util.tr("pages")}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${com.example.util.tr("Modified")} $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Contextual Menu (Essentials only)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Options menu
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = com.example.util.tr("Draft Options"),
                            tint = colorful.violet
                        )
                    }

                    LiquidDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Resume Editing")) },
                            leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = colorful.emerald) },
                            onClick = {
                                showMenu = false
                                onResume()
                            }
                        )
                        if (onPrint != null) {
                            LiquidDropdownMenuItem(
                                text = { Text(com.example.util.tr("Direct Print")) },
                                leadingIcon = { Icon(Icons.Default.Print, contentDescription = null, tint = colorful.sky) },
                                onClick = {
                                    showMenu = false
                                    onPrint()
                                }
                            )
                        }
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Rename Draft")) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colorful.amber) },
                            onClick = {
                                showMenu = false
                                onRename()
                            }
                        )
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Edit Project Specifications")) },
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = colorful.cyan) },
                            onClick = {
                                showMenu = false
                                onEditPreferences()
                            }
                        )
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Apply Global Defaults")) },
                            leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null, tint = colorful.violet) },
                            onClick = {
                                showMenu = false
                                onApplyDefaults()
                            }
                        )
                        LiquidDropdownMenuItem(
                            text = { Text(com.example.util.tr("Delete Draft"), color = if (isLiquid) colorful.rose else MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = if (isLiquid) colorful.rose else MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveCreationOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "create_option_scale"
    )

    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current

    val cardBackdropColor = when {
        isLiquid -> Color.Transparent
        isPureWhite -> Color.White
        else -> themedCardContainerColor(containerColor)
    }

    val cardTitleColor = if (isLiquid) {
        if (isLightTone) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val cardSubtitleColor = if (isLiquid) {
        if (isLightTone) Color(0xFF334155) else Color(0xFFCBD5E1)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val cardBorder = when {
        isLiquid -> BorderStroke(
            1.2.dp,
            Brush.linearGradient(
                colors = listOf(
                    if (isLightTone) Color.White.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.34f),
                    if (isLightTone) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.12f)
                )
            )
        )
        isPureWhite -> BorderStroke(1.dp, iconTint.copy(alpha = 0.35f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp))
            .clickable(interactionSource = interactionSource, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .testTag("create_option_$title")
    ) {
        // LAYER 0: Frosted Glass / Backing plate (Layer-2 Button with higher blur and contrasting shade)
        Box(
            modifier = Modifier
                .matchParentSize()
                .zIndex(0f)
                .then(
                    if (isLiquid) {
                        Modifier.liquidGlassBackdrop(
                            cornerRadius = 22.dp,
                            isActive = isPressed,
                            isButton = true
                        )
                    } else Modifier
                )
                .background(cardBackdropColor, dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp))
                .border(
                    border = cardBorder,
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp)
                )
        )

        // LAYER 1: Foreground Content (Always 100% razor sharp, high contrast, completely untouched by shader/renderEffect)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = iconTint.copy(alpha = if (isLiquid) 0.20f else 0.15f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cardTitleColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cardSubtitleColor
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = iconTint.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun matchesCategoryFilter(divisionMethod: String, category: ProjectCategoryFilter): Boolean =
    when (category) {
        ProjectCategoryFilter.ALL -> true
        ProjectCategoryFilter.BOOKLETS -> divisionMethod.contains("Booklet", ignoreCase = true)
        ProjectCategoryFilter.GRID_N_UP ->
            divisionMethod.contains("2-in-1", ignoreCase = true) ||
                divisionMethod.contains("4-in-1", ignoreCase = true) ||
                divisionMethod.contains("6-in-1", ignoreCase = true) ||
                divisionMethod.contains("8-in-1", ignoreCase = true) ||
                divisionMethod.contains("9-in-1", ignoreCase = true) ||
                divisionMethod.contains("16-in-1", ignoreCase = true) ||
                divisionMethod.contains("Custom", ignoreCase = true) ||
                divisionMethod.contains("Grid", ignoreCase = true)
        ProjectCategoryFilter.CARDS ->
            divisionMethod.contains("Repeat", ignoreCase = true) ||
                divisionMethod.contains("Card", ignoreCase = true)
    }
