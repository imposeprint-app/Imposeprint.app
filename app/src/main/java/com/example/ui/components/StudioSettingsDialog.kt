package com.example.ui.components

import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress

import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.getMeshGlowPalette
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveStaggeredReveal
import com.example.ui.theme.expressiveDialogMotion
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberExpressiveDialogController
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.model.BarCustomizerScope
import com.example.model.DraftItem
import com.example.model.HomeBarItem
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.PrepressPresetProfile
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import com.example.model.WatermarkPosition
import com.example.model.WorkspaceBarItem
import com.example.ui.theme.StudioTheme
import com.example.ui.theme.StudioThemeCatalog
import com.example.util.AppThemeMode
import com.example.util.CustomThemeConfig
import com.example.util.InAppUpdaterManager
import com.example.util.StorageMetrics
import com.example.util.ThemePreferences
import com.example.util.UpdateChannel
import java.util.Locale
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class SettingsSubpart(
    val id: Int,
    val title: String,
    val subtitle: String,
    val groupTitle: String,
    val icon: ImageVector,
    val accentGroupIndex: Int,
    val showLiveSchematicBadge: Boolean = false
) {
    THEMES_AND_GLOW(
        id = 0,
        title = "Themes & Blur",
        subtitle = "Dark, Light & M3 Blur",
        groupTitle = "Appearance",
        icon = Icons.Default.Palette,
        accentGroupIndex = 0
    ),
    BACKGROUND_INFOGRAPHICS(
        id = 1,
        title = "Background Infographics",
        subtitle = "Ambient backdrops, patterns & live tonal glow",
        groupTitle = "Appearance",
        icon = Icons.Default.AutoAwesome,
        accentGroupIndex = 0
    ),
    TOOLBARS_AND_SCALE(
        id = 2,
        title = "Toolbars & Text Scale",
        subtitle = "Pinned bar shortcuts, font scale & shapes",
        groupTitle = "Appearance",
        icon = Icons.Default.DashboardCustomize,
        accentGroupIndex = 0
    ),
    PALETTE_GALLERY(
        id = 3,
        title = "Palette Gallery",
        subtitle = "Curated studio themes & presets",
        groupTitle = "Appearance",
        icon = Icons.Default.ColorLens,
        accentGroupIndex = 0
    ),
    CUSTOM_THEME_BUILDER(
        id = 4,
        title = "Custom Palette Creator",
        subtitle = "Create & customize multiple Light/Dark palettes",
        groupTitle = "Appearance",
        icon = Icons.Default.Edit,
        accentGroupIndex = 0
    ),
    MOTION_AND_ANIMATIONS(
        id = 17,
        title = "Motion & Animations",
        subtitle = "Toggle motion & transition speed",
        groupTitle = "Appearance",
        icon = Icons.Default.Tune,
        accentGroupIndex = 0
    ),
    LANGUAGE(
        id = 5,
        title = "Language",
        subtitle = "Choose your in-app display language",
        groupTitle = "General",
        icon = Icons.Default.Language,
        accentGroupIndex = 1
    ),
    UNITS_AND_WORKFLOW(
        id = 6,
        title = "Units, Auto-Draft & Cost",
        subtitle = "Ruler units, auto-save drafts & paper cost estimator",
        groupTitle = "General",
        icon = Icons.Default.SettingsApplications,
        accentGroupIndex = 1
    ),
    PDF_METADATA(
        id = 7,
        title = "Default PDF Metadata",
        subtitle = "Pre-fill Author, Subject, Keywords & privacy sanitization",
        groupTitle = "General",
        icon = Icons.Default.Description,
        accentGroupIndex = 1
    ),
    SHEET_AND_LAYOUT(
        id = 8,
        title = "Sheet & Layout Presets",
        subtitle = "1-tap prepress presets, N-up grid, paper stock & folding order",
        groupTitle = "Imposition & Prepress",
        icon = PageWeaverIcons.FourUpGrid,
        accentGroupIndex = 2,
        showLiveSchematicBadge = true
    ),
    MARGINS_AND_GUTTER(
        id = 9,
        title = "Margins & Gutter",
        subtitle = "Outer sheet margin border & inner spacing between cells",
        groupTitle = "Imposition & Prepress",
        icon = Icons.Default.SpaceDashboard,
        accentGroupIndex = 2
    ),
    BLEED_AND_MARKS(
        id = 10,
        title = "Bleed & Trim Marks",
        subtitle = "Guillotine cut lines, bleed guides, safe zone & page badges",
        groupTitle = "Imposition & Prepress",
        icon = Icons.Default.ContentCut,
        accentGroupIndex = 2
    ),
    ODD_PAGE_SLUG_WATERMARK(
        id = 11,
        title = "Odd Page, Slug & Watermark",
        subtitle = "Expand final odd page, job control slug & global watermark",
        groupTitle = "Imposition & Prepress",
        icon = Icons.Default.Layers,
        accentGroupIndex = 2
    ),
    PERFORMANCE_ENGINE(
        id = 12,
        title = "Performance Engine",
        subtitle = "Rendering speed tier, RAM cache & smooth responsiveness",
        groupTitle = "System & Data",
        icon = Icons.Default.Speed,
        accentGroupIndex = 3
    ),
    BACKUP_AND_RESTORE(
        id = 13,
        title = "Backup & Restore",
        subtitle = "Export or restore all preferences & themes as JSON",
        groupTitle = "System & Data",
        icon = Icons.Default.SettingsBackupRestore,
        accentGroupIndex = 3
    ),
    STORAGE_AND_CLEANUP(
        id = 14,
        title = "Storage & Cleanup",
        subtitle = "Workspace cache, saved drafts, recents & APK storage",
        groupTitle = "System & Data",
        icon = Icons.Default.Storage,
        accentGroupIndex = 3
    ),
    SOFTWARE_UPDATES(
        id = 15,
        title = "Software Updates",
        subtitle = "Check Stable Build or Beta / Pre-release updates",
        groupTitle = "Updates & About",
        icon = Icons.Default.SystemUpdate,
        accentGroupIndex = 4
    ),
    GUIDES_AND_ABOUT(
        id = 16,
        title = "Guides, Shortcuts & About",
        subtitle = "User guide, interactive tour, legal & security",
        groupTitle = "Updates & About",
        icon = Icons.Default.Info,
        accentGroupIndex = 4
    );

    companion object {
        fun fromId(id: Int): SettingsSubpart = entries.find { it.id == id } ?: THEMES_AND_GLOW

        fun fromLegacyTab(initialTab: Int, initialCustomisationSection: Int): SettingsSubpart {
            return when (initialTab.coerceIn(0, 4)) {
                0 -> when (initialCustomisationSection) {
                    5 -> BACKGROUND_INFOGRAPHICS
                    2 -> TOOLBARS_AND_SCALE
                    3 -> PALETTE_GALLERY
                    4 -> CUSTOM_THEME_BUILDER
                    else -> THEMES_AND_GLOW
                }
                1 -> UNITS_AND_WORKFLOW
                2 -> SHEET_AND_LAYOUT
                3 -> STORAGE_AND_CLEANUP
                4 -> GUIDES_AND_ABOUT
                else -> THEMES_AND_GLOW
            }
        }
    }
}

/**
 * Reimagined & Reorganised Studio Settings Center.
 * Breaks down every setting into 17 directly accessible, 1-tap subparts right in the main section,
 * cleanly grouped into Appearance, General, Imposition & Prepress, System & Data, and Updates & About.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudioSettingsDialog(
    currentThemeMode: AppThemeMode = AppThemeMode.TONAL_GLOW,
    selectedThemeId: String = currentThemeMode.themeId,
    isDynamicTheme: Boolean = false,
    userPreferences: UserPreferences = UserPreferences.DEFAULT,
    hasCurrentProject: Boolean = false,
    draftsCount: Int = 0,
    initialTab: Int = 0,
    openDirectToTab: Boolean = false,
    initialCustomisationSection: Int = 0,
    infographicTelemetry: com.example.model.BackgroundInfographicTelemetry = com.example.model.BackgroundInfographicTelemetry.SAMPLE,
    storageMetrics: StorageMetrics = StorageMetrics(),
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSelectThemeId: (String) -> Unit = {},
    onToggleDynamicTheme: (Boolean) -> Unit = {},
    onSavePreferences: (newPrefs: UserPreferences, applyToCurrent: Boolean, applyToAllDrafts: Boolean) -> Unit = { _, _, _ -> },
    onClearTemporaryCache: () -> Unit = {},
    onOptimizeStorage: () -> Unit = {},
    onClearAllRecents: () -> Unit = {},
    onClearAllDrafts: () -> Unit = {},
    onClearDownloadedApks: () -> Unit = {},
    onClearAllStorage: () -> Unit = {},
    onOpenBarCustomizer: (BarCustomizerScope) -> Unit = {},
    onOpenMetadataSettings: (() -> Unit)? = null,
    onReplayWorkspaceTutorial: (() -> Unit)? = null,
    onDismiss: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val themePrefs = remember { ThemePreferences.getInstance(context) }
    val latestOnSavePreferences by androidx.compose.runtime.rememberUpdatedState(onSavePreferences)

    val customThemeConfig by themePrefs.customThemeConfig.collectAsStateWithLifecycle()
    val builtInPaletteOverrides by themePrefs.builtInPaletteOverrides.collectAsStateWithLifecycle()
    val customPalettes by themePrefs.customPalettes.collectAsStateWithLifecycle()
    val activeCustomPaletteId by themePrefs.activeCustomPaletteId.collectAsStateWithLifecycle()
    val brightnessOverride by themePrefs.brightnessOverride.collectAsStateWithLifecycle()
    val materialBlurEnabled by themePrefs.materialBlurEnabled.collectAsStateWithLifecycle()
    val materialBlurRadius by themePrefs.materialBlurRadius.collectAsStateWithLifecycle()
    val materialBlurTintAlpha by themePrefs.materialBlurTintAlpha.collectAsStateWithLifecycle()
    val liquidGlowPreset by themePrefs.liquidGlowPreset.collectAsStateWithLifecycle()
    val isDarkThemeActive = com.example.ui.theme.LocalIsDarkTheme.current
    var customizingBuiltInTheme by remember { mutableStateOf<StudioTheme?>(null) }
    var showQuickBlurController by remember { mutableStateOf(false) }

    val resolvedInitialSubpart = remember(initialTab, initialCustomisationSection) {
        SettingsSubpart.fromLegacyTab(initialTab, initialCustomisationSection)
    }
    var selectedSubpart by remember(resolvedInitialSubpart) { mutableStateOf(resolvedInitialSubpart) }
    var activeGroupId by remember(resolvedInitialSubpart, openDirectToTab) {
        mutableStateOf<String?>(null)
    }
    var activeDetailSubpart by remember(resolvedInitialSubpart, openDirectToTab) {
        mutableStateOf<SettingsSubpart?>(if (openDirectToTab) resolvedInitialSubpart else null)
    }
    var detailReturnGroupId by remember(resolvedInitialSubpart, openDirectToTab) {
        mutableStateOf<String?>(null)
    }
    var prefs by remember(userPreferences) { mutableStateOf(userPreferences) }
    var applyToAllDrafts by remember { mutableStateOf(false) }
    var applyToCurrentProject by remember { mutableStateOf(hasCurrentProject) }
    val hasUnsavedPrefs = prefs != userPreferences

    var themeSearchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val backgroundInfographicConfig by themePrefs.backgroundInfographicConfig.collectAsStateWithLifecycle()
    var isBackgroundInfographicCardExpanded by remember(initialCustomisationSection) {
        mutableStateOf(backgroundInfographicConfig.isEnabled || initialCustomisationSection == 5)
    }
    var showGlobalMetadataDialog by remember { mutableStateOf(false) }
    var showShapeMorphControlsDialog by remember { mutableStateOf(false) }

    val currentLocaleTag by com.example.util.LocaleHelper.selectedLocaleTag.collectAsStateWithLifecycle()
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var backupStatusIsError by remember { mutableStateOf(false) }
    var folderBackupCandidates by remember { mutableStateOf<List<BackupFileCandidate>>(emptyList()) }
    var showFolderBackupPickerDialog by remember { mutableStateOf(false) }

    fun performRestoreFromUri(uri: Uri, sourceLabel: String) {
        backupStatusIsError = false
        backupStatusMessage = "Restoring settings from \"$sourceLabel\"..."
        coroutineScope.launch {
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val rawJson = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read selected backup file")

                    com.example.util.UserPreferencesManager.getInstance(context)
                        .importFullBackupJson(rawJson, themePrefs, context)
                        .getOrThrow()
                }
            }
            result.onSuccess { restored ->
                prefs = restored
                latestOnSavePreferences(restored, false, false)
                backupStatusIsError = false
                backupStatusMessage = "Restored settings & theme from \"$sourceLabel\""
            }.onFailure { err ->
                backupStatusIsError = true
                backupStatusMessage = "Restore failed: ${err.message ?: "Selected file is not a valid ImposePrint backup"}"
            }
        }
    }

    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            backupStatusIsError = false
            backupStatusMessage = "Backing up settings..."
            val localeSnapshot = currentLocaleTag
            coroutineScope.launch {
                val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        runCatching { context.contentResolver.takePersistableUriPermission(treeUri, flags) }

                        val docId = DocumentsContract.getTreeDocumentId(treeUri)
                        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val existingMatches = findBackupJsonFilesInFolder(context, treeUri)
                        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(java.util.Date())
                        val baseBackupName = "ImposePrint_Settings_Backup_${InAppUpdaterManager.CURRENT_APP_VERSION_FILE_SAFE}.json"
                        val fileName = if (existingMatches.any { it.displayName.equals(baseBackupName, ignoreCase = true) }) {
                            "ImposePrint_Settings_Backup_${InAppUpdaterManager.CURRENT_APP_VERSION_FILE_SAFE}_${stamp}.json"
                        } else {
                            baseBackupName
                        }
                        val fileUri = DocumentsContract.createDocument(
                            context.contentResolver,
                            parentDocUri,
                            "application/json",
                            fileName
                        ) ?: error("Could not create backup file in selected folder")

                        val payload = com.example.util.UserPreferencesManager.getInstance(context)
                            .exportFullBackupJson(themePrefs, localeSnapshot)
                        context.contentResolver.openOutputStream(fileUri)?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                            out.flush()
                        } ?: error("Failed to open output stream")

                        val folderLabel = docId.substringAfterLast(':', docId).ifBlank { "Selected folder" }
                        folderLabel to fileName
                    }
                }
                result.onSuccess { (folderLabel, fileName) ->
                    val updated = prefs.copy(lastExternalBackupFolderLabel = folderLabel)
                    prefs = updated
                    latestOnSavePreferences(updated, false, false)
                    backupStatusIsError = false
                    backupStatusMessage = "Backed up settings to \"$folderLabel/$fileName\""
                }.onFailure { err ->
                    backupStatusIsError = true
                    backupStatusMessage = "Backup failed: ${err.message ?: "Unable to write file"}"
                }
            }
        }
    }

    val restoreFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { fileUri: Uri? ->
        if (fileUri != null) {
            coroutineScope.launch {
                val fileName = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    queryDocumentDisplayName(context, fileUri) ?: "Backup File"
                }
                performRestoreFromUri(fileUri, fileName)
            }
        }
    }

    val restoreFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            backupStatusIsError = false
            backupStatusMessage = "Scanning folder for backups..."
            coroutineScope.launch {
                val scanResult = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        runCatching { context.contentResolver.takePersistableUriPermission(treeUri, flags) }

                        val candidates = findBackupJsonFilesInFolder(context, treeUri)
                        val folderLabel = DocumentsContract.getTreeDocumentId(treeUri)
                            .substringAfterLast(':')
                            .ifBlank { "Selected folder" }
                        folderLabel to candidates
                    }
                }
                scanResult.onSuccess { (folderLabel, candidates) ->
                    when {
                        candidates.isEmpty() -> {
                            backupStatusIsError = true
                            backupStatusMessage = "No .json backup file found in \"$folderLabel\". Try 'Pick File' or open the folder where you saved ImposePrint_Settings_Backup*.json."
                        }
                        candidates.size == 1 -> {
                            val match = candidates.first()
                            performRestoreFromUri(match.uri, match.displayName)
                        }
                        else -> {
                            folderBackupCandidates = candidates
                            showFolderBackupPickerDialog = true
                            backupStatusMessage = null
                        }
                    }
                }.onFailure { err ->
                    backupStatusIsError = true
                    backupStatusMessage = "Folder scan failed: ${err.message ?: "Unable to read folder"}"
                }
            }
        }
    }

    val launchBackupFolderPicker: () -> Unit = {
        com.example.util.AndroidCompatUtils.safeLaunchActivityResult(
            context = context,
            fallbackMessage = "Folder picker is unavailable on this device.",
            onError = { msg ->
                backupStatusIsError = true
                backupStatusMessage = msg
            }
        ) {
            backupFolderLauncher.launch(null)
        }
    }
    val launchRestoreFolderPicker: () -> Unit = {
        com.example.util.AndroidCompatUtils.safeLaunchActivityResult(
            context = context,
            fallbackMessage = "Folder picker is unavailable on this device. Try 'Pick File'.",
            onError = { msg ->
                backupStatusIsError = true
                backupStatusMessage = msg
            }
        ) {
            restoreFolderLauncher.launch(null)
        }
    }
    val launchRestoreFilePicker: () -> Unit = {
        com.example.util.AndroidCompatUtils.safeLaunchActivityResult(
            context = context,
            fallbackMessage = "File picker is unavailable on this device.",
            onError = { msg ->
                backupStatusIsError = true
                backupStatusMessage = msg
            }
        ) {
            restoreFileLauncher.launch(arrayOf("*/*"))
        }
    }

    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val isM3BlurActive = !isLiquid && com.example.ui.theme.LocalMaterialBlurEnabled.current
    val dialogSurfaceColor = when {
        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.90f) else Color(0xFF0B1326).copy(alpha = 0.88f)
        isM3BlurActive -> com.example.ui.theme.themedFloatingGlassTintColor(MaterialTheme.colorScheme.surface, isFloatingBar = false)
        isPureWhite -> Color.White
        else -> MaterialTheme.colorScheme.surface
    }
    val dialogBorderColor = when {
        isLiquid -> if (isLightTone) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.18f)
        isPureWhite -> MaterialTheme.colorScheme.outlineVariant
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val activeLiquidPalette = remember(liquidGlowPreset) { getMeshGlowPalette(liquidGlowPreset) }
    val primaryAccent = if (isLiquid) {
        activeLiquidPalette.primary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val textColor = MaterialTheme.colorScheme.onSurface
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    val activeThemeDisplayName = remember(selectedThemeId, currentThemeMode, isDynamicTheme, customPalettes, activeCustomPaletteId) {
        when {
            isDynamicTheme -> "Material You"
            selectedThemeId.startsWith("custom:", ignoreCase = true) || selectedThemeId.equals("custom", ignoreCase = true) -> {
                val targetId = if (selectedThemeId.contains(":")) selectedThemeId.substringAfter(":") else activeCustomPaletteId
                customPalettes.find { it.id == targetId }?.name ?: currentThemeMode.title
            }
            else -> StudioThemeCatalog.THEMES.find { it.id.equals(selectedThemeId, ignoreCase = true) }?.name
                ?: currentThemeMode.title
        }
    }

    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    var isLandscapeMode by remember { mutableStateOf(false) }

    FullScreenStudioDialog(
        onDismissRequest = onDismiss,
        onBackOverride = when {
            showQuickBlurController -> { { showQuickBlurController = false } }
            !isLandscapeMode && (activeDetailSubpart != null || activeGroupId != null) -> {
                {
                    if (activeDetailSubpart != null) {
                        activeDetailSubpart = null
                        activeGroupId = detailReturnGroupId
                    } else {
                        activeGroupId = null
                    }
                }
            }
            else -> null
        }
    ) { dismissFullScreen ->
        Box(modifier = Modifier.fillMaxSize()) {
            val renderSubpartContent: @Composable (SettingsSubpart, Modifier) -> Unit = { subpartToRender, contentModifier ->
                AnimatedContent(
                    targetState = subpartToRender,
                    transitionSpec = {
                        if (reducedMotion || speedScale <= 0f) {
                            androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        } else {
                            val dir = if (targetState.id >= initialState.id) 1 else -1
                            (slideInHorizontally(
                                animationSpec = ExpressiveMotion.scaledSpring(0.66f, 440f, speedScale, false)
                            ) { dir * it / 10 } +
                                fadeIn(animationSpec = ExpressiveMotion.scaledSpring(0.90f, 540f, speedScale, false))) togetherWith (
                                slideOutHorizontally(
                                    animationSpec = ExpressiveMotion.scaledSpring(0.66f, 440f, speedScale, false)
                                ) { -dir * it / 10 } +
                                    fadeOut(animationSpec = ExpressiveMotion.scaledTween(140, speedScale, false))
                                )
                        }
                    },
                    modifier = contentModifier,
                    label = "settings_subpart_transition"
                ) { activeSubpart ->
                    val systemCardBg = com.example.ui.theme.themedSettingsCardColor()
                    when (activeSubpart) {
                        SettingsSubpart.MOTION_AND_ANIMATIONS -> {
                            MotionAndAnimationsSettingsView(
                                animationsEnabled = prefs.animationsEnabled,
                                animationSpeedScale = prefs.animationSpeedScale,
                                onToggleAnimations = { enabled ->
                                    val updated = prefs.copy(animationsEnabled = enabled)
                                    prefs = updated
                                    onSavePreferences(updated, false, false)
                                },
                                onChangeSpeedScale = { nextScale ->
                                    val updated = prefs.copy(animationSpeedScale = nextScale.coerceIn(0.5f, 1.5f))
                                    prefs = updated
                                    onSavePreferences(updated, false, false)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        SettingsSubpart.THEMES_AND_GLOW,
                        SettingsSubpart.BACKGROUND_INFOGRAPHICS,
                        SettingsSubpart.TOOLBARS_AND_SCALE,
                        SettingsSubpart.PALETTE_GALLERY,
                        SettingsSubpart.CUSTOM_THEME_BUILDER -> {
                            val targetCustomSection = when (activeSubpart) {
                                SettingsSubpart.THEMES_AND_GLOW -> 1
                                SettingsSubpart.TOOLBARS_AND_SCALE -> 2
                                SettingsSubpart.PALETTE_GALLERY -> 3
                                SettingsSubpart.CUSTOM_THEME_BUILDER -> 4
                                SettingsSubpart.BACKGROUND_INFOGRAPHICS -> 5
                                else -> 1
                            }
                            CustomisationHubContent(
                                currentThemeMode = currentThemeMode,
                                selectedThemeId = selectedThemeId,
                                useDynamicColors = isDynamicTheme,
                                brightnessOverride = brightnessOverride,
                                isDarkThemeActive = isDarkThemeActive,
                                customThemeConfig = customThemeConfig,
                                builtInOverrides = builtInPaletteOverrides,
                                customPalettes = customPalettes,
                                activeCustomPaletteId = activeCustomPaletteId,
                                liquidPresetId = liquidGlowPreset,
                                backgroundInfographicConfig = backgroundInfographicConfig,
                                isBackgroundInfographicCardExpanded = isBackgroundInfographicCardExpanded,
                                onToggleBackgroundInfographicCard = {
                                    isBackgroundInfographicCardExpanded = !isBackgroundInfographicCardExpanded
                                },
                                onUpdateBackgroundInfographicConfig = { nextCfg ->
                                    themePrefs.setBackgroundInfographicConfig(nextCfg)
                                },
                                initialSection = targetCustomSection,
                                focusedSectionOnly = true,
                                infographicTelemetry = infographicTelemetry,
                                searchQuery = themeSearchQuery,
                                onSearchChange = { themeSearchQuery = it },
                                selectedCategory = selectedCategory,
                                onCategoryChange = { selectedCategory = it },
                                prefs = prefs,
                                onUpdateFontScale = { newScale ->
                                    val updated = prefs.copy(uiFontScale = newScale)
                                    prefs = updated
                                    onSavePreferences(updated, false, false)
                                },
                                onResetCustomBars = {
                                    val updated = prefs.copy(
                                        homeTopBarActions = HomeBarItem.DEFAULT_TOP_BAR,
                                        homeBottomBarActions = HomeBarItem.DEFAULT_BOTTOM_BAR,
                                        workspaceTopBarActions = WorkspaceBarItem.DEFAULT_TOP_BAR,
                                        workspaceBottomBarActions = WorkspaceBarItem.DEFAULT_BOTTOM_BAR
                                    )
                                    prefs = updated
                                    onSavePreferences(updated, false, false)
                                },
                                hasCurrentProject = hasCurrentProject,
                                onOpenBarCustomizer = onOpenBarCustomizer,
                                onUpdateExpressiveMorphConfig = { nextMorph ->
                                    val updated = prefs.copy(expressiveMorphConfig = nextMorph)
                                    prefs = updated
                                    onSavePreferences(updated, false, false)
                                },
                                onOpenShapeMorphControls = { showShapeMorphControlsDialog = true },
                                onSelectBrightnessOverride = { themePrefs.setBrightnessOverride(it) },
                                materialBlurEnabled = materialBlurEnabled,
                                materialBlurRadius = materialBlurRadius,
                                materialBlurTintAlpha = materialBlurTintAlpha,
                                onToggleMaterialBlur = { themePrefs.setMaterialBlurEnabled(it) },
                                onChangeMaterialBlurRadius = { themePrefs.setMaterialBlurRadius(it) },
                                onChangeMaterialBlurTintAlpha = { themePrefs.setMaterialBlurTintAlpha(it) },
                                onSelectThemeMode = { mode ->
                                    if (mode == AppThemeMode.TONAL_GLOW && isDynamicTheme) {
                                        onToggleDynamicTheme(false)
                                    }
                                    onSelectThemeMode(mode)
                                    onSelectThemeId(mode.themeId)
                                },
                                onSelectThemeId = { id ->
                                    if ((id.equals("tonal_glow", ignoreCase = true) || id.equals("liquid_os", ignoreCase = true)) && isDynamicTheme) {
                                        onToggleDynamicTheme(false)
                                    }
                                    onSelectThemeId(id)
                                },
                                onToggleDynamicColors = onToggleDynamicTheme,
                                onCustomizeBuiltInTheme = { targetTheme ->
                                    customizingBuiltInTheme = targetTheme
                                },
                                onCreateCustomPalette = { name, light, dark ->
                                    themePrefs.createCustomPalette(name, light, dark, selectImmediately = true)
                                },
                                onSelectCustomPalette = { id ->
                                    themePrefs.selectCustomPalette(id)
                                },
                                onRenameCustomPalette = { id, newName ->
                                    themePrefs.renameCustomPalette(id, newName)
                                },
                                onDuplicateCustomPalette = { id ->
                                    themePrefs.duplicateCustomPalette(id)
                                },
                                onDeleteCustomPalette = { id ->
                                    themePrefs.deleteCustomPalette(id)
                                },
                                onUpdateCustomPaletteAppearance = { id, isDarkFlag, appearance ->
                                    themePrefs.updateCustomPaletteAppearance(id, isDarkFlag, appearance)
                                },
                                onOpenCustomPaletteCreator = {
                                    selectedSubpart = SettingsSubpart.CUSTOM_THEME_BUILDER
                                    if (!isLandscapeMode) {
                                        activeDetailSubpart = SettingsSubpart.CUSTOM_THEME_BUILDER
                                    }
                                }
                            )
                        }

                        SettingsSubpart.LANGUAGE,
                        SettingsSubpart.UNITS_AND_WORKFLOW,
                        SettingsSubpart.PDF_METADATA -> {
                            val appSection = when (activeSubpart) {
                                SettingsSubpart.LANGUAGE -> 1
                                SettingsSubpart.UNITS_AND_WORKFLOW -> 2
                                SettingsSubpart.PDF_METADATA -> 3
                                else -> 2
                            }
                            AppSettingsContent(
                                prefs = prefs,
                                focusedSection = appSection,
                                backupStatusMessage = backupStatusMessage,
                                backupStatusIsError = backupStatusIsError,
                                onBackupToFolder = launchBackupFolderPicker,
                                onRestoreFromFolder = launchRestoreFolderPicker,
                                onRestoreFromFile = launchRestoreFilePicker,
                                onOpenMetadataSettings = {
                                    if (onOpenMetadataSettings != null) {
                                        onOpenMetadataSettings()
                                    } else {
                                        showGlobalMetadataDialog = true
                                    }
                                },
                                onUpdatePrefs = { newPrefs ->
                                    prefs = newPrefs
                                    if (newPrefs.uiFontScale != userPreferences.uiFontScale ||
                                        newPrefs.lastExternalBackupFolderLabel != userPreferences.lastExternalBackupFolderLabel
                                    ) {
                                        onSavePreferences(newPrefs, false, false)
                                    }
                                },
                                hasCurrentProject = hasCurrentProject,
                                onOpenBarCustomizer = onOpenBarCustomizer,
                                onResetCustomBars = {
                                    val updated = prefs.copy(
                                        homeTopBarActions = HomeBarItem.DEFAULT_TOP_BAR,
                                        homeBottomBarActions = HomeBarItem.DEFAULT_BOTTOM_BAR,
                                        workspaceTopBarActions = WorkspaceBarItem.DEFAULT_TOP_BAR,
                                        workspaceBottomBarActions = WorkspaceBarItem.DEFAULT_BOTTOM_BAR
                                    )
                                    prefs = updated
                                    onSavePreferences(updated, false, false)
                                },
                                onSave = {
                                    onSavePreferences(prefs, false, false)
                                    dismissFullScreen()
                                },
                                onResetAppSettings = {
                                    val def = UserPreferences.DEFAULT
                                    val updated = prefs.copy(
                                        defaultMeasurementUnit = def.defaultMeasurementUnit,
                                        autoDraftEnabled = def.autoDraftEnabled,
                                        defaultCurrencySymbol = def.defaultCurrencySymbol,
                                        defaultCostPerSheet = def.defaultCostPerSheet,
                                        uiFontScale = def.uiFontScale,
                                        homeTopBarActions = HomeBarItem.DEFAULT_TOP_BAR,
                                        homeBottomBarActions = HomeBarItem.DEFAULT_BOTTOM_BAR,
                                        workspaceTopBarActions = WorkspaceBarItem.DEFAULT_TOP_BAR,
                                        workspaceBottomBarActions = WorkspaceBarItem.DEFAULT_BOTTOM_BAR
                                    )
                                    prefs = updated
                                    onSavePreferences(updated, false, false)
                                }
                            )
                        }

                        SettingsSubpart.SHEET_AND_LAYOUT,
                        SettingsSubpart.MARGINS_AND_GUTTER,
                        SettingsSubpart.BLEED_AND_MARKS,
                        SettingsSubpart.ODD_PAGE_SLUG_WATERMARK -> {
                            val impSection = when (activeSubpart) {
                                SettingsSubpart.SHEET_AND_LAYOUT -> 1
                                SettingsSubpart.MARGINS_AND_GUTTER -> 2
                                SettingsSubpart.BLEED_AND_MARKS -> 3
                                SettingsSubpart.ODD_PAGE_SLUG_WATERMARK -> 4
                                else -> 1
                            }
                            ImpositionSettingsContent(
                                prefs = prefs,
                                initialSection = impSection,
                                focusedSectionOnly = true,
                                hasCurrentProject = hasCurrentProject,
                                draftsCount = draftsCount,
                                applyToAllDrafts = applyToAllDrafts,
                                applyToCurrentProject = applyToCurrentProject,
                                onUpdatePrefs = { prefs = it },
                                onToggleApplyToAllDrafts = { applyToAllDrafts = it },
                                onToggleApplyToCurrent = { applyToCurrentProject = it },
                                onOpenMetadataSettings = {
                                    if (onOpenMetadataSettings != null) {
                                        onOpenMetadataSettings()
                                    } else {
                                        showGlobalMetadataDialog = true
                                    }
                                },
                                onSave = {
                                    onSavePreferences(prefs, applyToCurrentProject, applyToAllDrafts)
                                    dismissFullScreen()
                                },
                                onResetImposition = {
                                    prefs = WorkspaceRuleOperations.resetImpositionDefaults(prefs)
                                }
                            )
                        }

                        SettingsSubpart.PERFORMANCE_ENGINE -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 680.dp)
                                ) {
                                    PerformanceEngineCard(
                                        selectedTier = prefs.performanceTier,
                                        onSelectTier = { tier ->
                                            val updated = prefs.copy(performanceTier = tier)
                                            prefs = updated
                                            onSavePreferences(updated, false, false)
                                        },
                                        onCacheCleaned = onClearTemporaryCache,
                                        accentColor = primaryAccent,
                                        textColor = textColor,
                                        subTextColor = subTextColor,
                                        surfaceBg = systemCardBg,
                                        borderStroke = dialogBorderColor
                                    )
                                }
                            }
                        }

                        SettingsSubpart.BACKUP_AND_RESTORE -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 680.dp)
                                ) {
                                    SettingsBackupRestoreCard(
                                        lastFolderLabel = prefs.lastExternalBackupFolderLabel,
                                        backupStatusMessage = backupStatusMessage,
                                        backupStatusIsError = backupStatusIsError,
                                        onBackupToFolder = launchBackupFolderPicker,
                                        onRestoreFromFolder = launchRestoreFolderPicker,
                                        onRestoreFromFile = launchRestoreFilePicker,
                                        accentColor = primaryAccent,
                                        textColor = textColor,
                                        subTextColor = subTextColor,
                                        surfaceBg = systemCardBg,
                                        borderStroke = dialogBorderColor
                                    )
                                }
                            }
                        }

                        SettingsSubpart.STORAGE_AND_CLEANUP -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 680.dp)
                                ) {
                                    StorageBreakdownView(
                                        metrics = storageMetrics,
                                        onClearAll = onClearAllStorage,
                                        onClearCache = onClearTemporaryCache,
                                        onOptimizeDrafts = onOptimizeStorage,
                                        onClearRecents = onClearAllRecents,
                                        onClearApks = onClearDownloadedApks
                                    )
                                }
                            }
                        }

                        SettingsSubpart.SOFTWARE_UPDATES -> AboutAndShortcutsContent(
                            focusedSection = 1,
                            onReplayWorkspaceTutorial = onReplayWorkspaceTutorial
                        )

                        SettingsSubpart.GUIDES_AND_ABOUT -> AboutAndShortcutsContent(
                            focusedSection = 2,
                            onReplayWorkspaceTutorial = onReplayWorkspaceTutorial
                        )
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val adaptiveMetrics = com.example.ui.theme.computeStudioAdaptiveMetrics(maxWidth, maxHeight)
                val isLandscapeRail = adaptiveMetrics.supportsSplitPane
                val isCompactLandscapeHeight = adaptiveMetrics.isCompactHeight
                androidx.compose.runtime.LaunchedEffect(isLandscapeRail) {
                    isLandscapeMode = isLandscapeRail
                }
                val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val groupAccents = listOf(
                    Color(0xFF38BDF8), // Appearance: Electric Sky
                    Color(0xFF34D399), // General: Vibrant Mint
                    Color(0xFFFBBF24), // Prepress: Warm Amber
                    Color(0xFFFB7185), // System: Vibrant Coral
                    Color(0xFF818CF8)  // About: Vivid Indigo
                )
                val activeLanguageName = remember(currentLocaleTag) {
                    com.example.util.LocaleHelper.SUPPORTED_LOCALES.find { it.tag == currentLocaleTag }?.nativeName ?: "English"
                }
                val previewDefaultSheetConfig = remember(prefs) {
                    prefs.applyToSheetConfig(SheetConfig())
                }

                val settingsGroups = remember(
                    activeThemeDisplayName,
                    prefs,
                    activeLanguageName,
                    storageMetrics,
                    draftsCount,
                    backgroundInfographicConfig
                ) {
                    listOf(
                        StudioSettingsGroupSummary(
                            groupId = "appearance",
                            title = "Customisation & Appearance",
                            shortPillLabel = "Appearance",
                            shortInfo = "$activeThemeDisplayName • ${(prefs.uiFontScale * 100).toInt()}% • ${if (prefs.animationsEnabled) "Motion ON" else "Motion OFF"}",
                            sectionLabel = "Personalisation & General",
                            icon = Icons.Default.Palette,
                            accent = Color(0xFF38BDF8),
                            secondaryAccent = Color(0xFF8B5CF6),
                            itemCount = 6
                        ),
                        StudioSettingsGroupSummary(
                            groupId = "general",
                            title = "General & Workflow",
                            shortPillLabel = "General",
                            shortInfo = "$activeLanguageName • ${prefs.defaultMeasurementUnit} • ${if (prefs.autoDraftEnabled) "Auto-Draft" else "Manual"}",
                            sectionLabel = "Personalisation & General",
                            icon = Icons.Default.SettingsApplications,
                            accent = Color(0xFF34D399),
                            secondaryAccent = Color(0xFF0D9488),
                            itemCount = 3
                        ),
                        StudioSettingsGroupSummary(
                            groupId = "prepress",
                            title = "Imposition & Prepress",
                            shortPillLabel = "Imposition",
                            shortInfo = "${prefs.defaultLayoutMode.label} • ${prefs.defaultPaperSize.name} • M ${prefs.defaultMarginPt.roundToInt()}pt",
                            sectionLabel = "Prepress & Studio",
                            icon = PageWeaverIcons.FourUpGrid,
                            accent = Color(0xFFFBBF24),
                            secondaryAccent = Color(0xFFEA580C),
                            itemCount = 4
                        ),
                        StudioSettingsGroupSummary(
                            groupId = "system",
                            title = "System, Storage & Backup",
                            shortPillLabel = "System",
                            shortInfo = "${prefs.performanceTier.label} • ${storageMetrics.totalFormatted}",
                            sectionLabel = "Prepress & Studio",
                            icon = Icons.Default.Storage,
                            accent = Color(0xFFFB7185),
                            secondaryAccent = Color(0xFF7C3AED),
                            itemCount = 3
                        ),
                        StudioSettingsGroupSummary(
                            groupId = "about",
                            title = "About & Updates",
                            shortPillLabel = "About",
                            shortInfo = "${InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY} • Guide & Updates",
                            sectionLabel = "Updates & Info",
                            icon = Icons.Default.Info,
                            accent = Color(0xFF818CF8),
                            secondaryAccent = Color(0xFF0284C7),
                            itemCount = 2
                        )
                    )
                }

                val categorySummaries = remember(
                    activeThemeDisplayName,
                    materialBlurEnabled,
                    materialBlurRadius,
                    prefs,
                    activeLanguageName,
                    storageMetrics,
                    draftsCount,
                    backgroundInfographicConfig
                ) {
                    listOf(
                        // Group 1: Customisation & Appearance
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.THEMES_AND_GLOW.id,
                            title = SettingsSubpart.THEMES_AND_GLOW.title,
                            currentSummary = "$activeThemeDisplayName • ${if (materialBlurEnabled) "${materialBlurRadius.roundToInt()}dp Blur" else "Solid"}",
                            subtitle = SettingsSubpart.THEMES_AND_GLOW.subtitle,
                            icon = SettingsSubpart.THEMES_AND_GLOW.icon,
                            accent = Color(0xFF38BDF8),
                            secondaryAccent = Color(0xFF0284C7),
                            groupId = "appearance",
                            groupTitle = "Appearance",
                            searchKeywords = "theme dark light blur liquid glass material you brightness appearance customisation"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.BACKGROUND_INFOGRAPHICS.id,
                            title = SettingsSubpart.BACKGROUND_INFOGRAPHICS.title,
                            currentSummary = when {
                                backgroundInfographicConfig.hasRenderablePattern && backgroundInfographicConfig.tonalGlowEnabled ->
                                    "${backgroundInfographicConfig.style.shortLabel} + Glow"
                                backgroundInfographicConfig.tonalGlowEnabled -> "Live Tonal Glow • Active"
                                backgroundInfographicConfig.hasRenderablePattern -> "${backgroundInfographicConfig.style.shortLabel} • Active"
                                else -> "Off"
                            },
                            subtitle = SettingsSubpart.BACKGROUND_INFOGRAPHICS.subtitle,
                            icon = SettingsSubpart.BACKGROUND_INFOGRAPHICS.icon,
                            accent = Color(0xFF2DD4BF),
                            secondaryAccent = Color(0xFF0D9488),
                            groupId = "appearance",
                            groupTitle = "Appearance",
                            searchKeywords = "background infographic wallpaper circles rings mesh grid particles snow space lava lamp ambient motion tonal glow color intensity"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.TOOLBARS_AND_SCALE.id,
                            title = SettingsSubpart.TOOLBARS_AND_SCALE.title,
                            currentSummary = "${(prefs.uiFontScale * 100).toInt()}% text • Custom bars",
                            subtitle = SettingsSubpart.TOOLBARS_AND_SCALE.subtitle,
                            icon = SettingsSubpart.TOOLBARS_AND_SCALE.icon,
                            accent = Color(0xFF60A5FA),
                            secondaryAccent = Color(0xFF2563EB),
                            groupId = "appearance",
                            groupTitle = "Appearance",
                            searchKeywords = "toolbar top bottom bar customizer shortcuts font size text scale shape morph"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.PALETTE_GALLERY.id,
                            title = SettingsSubpart.PALETTE_GALLERY.title,
                            currentSummary = "${StudioThemeCatalog.THEMES.size} curated palettes",
                            subtitle = SettingsSubpart.PALETTE_GALLERY.subtitle,
                            icon = SettingsSubpart.PALETTE_GALLERY.icon,
                            accent = Color(0xFFC084FC),
                            secondaryAccent = Color(0xFF9333EA),
                            groupId = "appearance",
                            groupTitle = "Appearance",
                            searchKeywords = "palette gallery curated presets color schemes themes"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.CUSTOM_THEME_BUILDER.id,
                            title = SettingsSubpart.CUSTOM_THEME_BUILDER.title,
                            currentSummary = "Accents, canvas & surfaces",
                            subtitle = SettingsSubpart.CUSTOM_THEME_BUILDER.subtitle,
                            icon = SettingsSubpart.CUSTOM_THEME_BUILDER.icon,
                            accent = Color(0xFFF472B6),
                            secondaryAccent = Color(0xFFDB2777),
                            groupId = "appearance",
                            groupTitle = "Appearance",
                            searchKeywords = "custom theme builder hex colors accents background surface container"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.MOTION_AND_ANIMATIONS.id,
                            title = SettingsSubpart.MOTION_AND_ANIMATIONS.title,
                            currentSummary = formatAnimationSpeedShortLabel(prefs.animationsEnabled, prefs.animationSpeedScale),
                            subtitle = SettingsSubpart.MOTION_AND_ANIMATIONS.subtitle,
                            icon = SettingsSubpart.MOTION_AND_ANIMATIONS.icon,
                            accent = Color(0xFF22D3EE),
                            secondaryAccent = Color(0xFF6366F1),
                            groupId = "appearance",
                            groupTitle = "Appearance",
                            searchKeywords = "motion animations transitions speed reduce off disable bounce spring snappy fast smooth"
                        ),
                        // Group 2: General & Workflow
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.LANGUAGE.id,
                            title = SettingsSubpart.LANGUAGE.title,
                            currentSummary = "$activeLanguageName • In-app",
                            subtitle = SettingsSubpart.LANGUAGE.subtitle,
                            icon = SettingsSubpart.LANGUAGE.icon,
                            accent = Color(0xFFA78BFA),
                            secondaryAccent = Color(0xFF7C3AED),
                            groupId = "general",
                            groupTitle = "General",
                            searchKeywords = "language locale translation english hindi spanish french german japanese chinese"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.UNITS_AND_WORKFLOW.id,
                            title = SettingsSubpart.UNITS_AND_WORKFLOW.title,
                            currentSummary = "${prefs.defaultMeasurementUnit} • ${if (prefs.autoDraftEnabled) "Auto-Draft" else "Manual"} • ${prefs.defaultCurrencySymbol}${String.format(Locale.US, "%.2f", prefs.defaultCostPerSheet)}",
                            subtitle = SettingsSubpart.UNITS_AND_WORKFLOW.subtitle,
                            icon = SettingsSubpart.UNITS_AND_WORKFLOW.icon,
                            accent = Color(0xFF34D399),
                            secondaryAccent = Color(0xFF059669),
                            groupId = "general",
                            groupTitle = "General",
                            searchKeywords = "units mm in pt ruler auto draft save session currency paper cost savings calculator"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.PDF_METADATA.id,
                            title = SettingsSubpart.PDF_METADATA.title,
                            currentSummary = when {
                                prefs.defaultPdfAuthor.isNotBlank() -> "Author: ${prefs.defaultPdfAuthor}"
                                prefs.defaultSanitizeMetadata -> "Auto-Sanitize ON"
                                else -> "Author & Subject"
                            },
                            subtitle = SettingsSubpart.PDF_METADATA.subtitle,
                            icon = SettingsSubpart.PDF_METADATA.icon,
                            accent = Color(0xFF38BDF8),
                            secondaryAccent = Color(0xFF0369A1),
                            groupId = "general",
                            groupTitle = "General",
                            searchKeywords = "pdf metadata author title subject keywords sanitize privacy"
                        ),
                        // Group 3: Imposition & Prepress
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.SHEET_AND_LAYOUT.id,
                            title = SettingsSubpart.SHEET_AND_LAYOUT.title,
                            currentSummary = "${prefs.defaultLayoutMode.label} • ${prefs.defaultPaperSize.name}",
                            subtitle = SettingsSubpart.SHEET_AND_LAYOUT.subtitle,
                            icon = SettingsSubpart.SHEET_AND_LAYOUT.icon,
                            accent = Color(0xFFFBBF24),
                            secondaryAccent = Color(0xFFD97706),
                            groupId = "prepress",
                            groupTitle = "Imposition & Prepress",
                            searchKeywords = "sheet layout 2-up 4-up booklet grid preset paper size a4 letter orientation folding order",
                            showLiveSchematicBadge = true
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.MARGINS_AND_GUTTER.id,
                            title = SettingsSubpart.MARGINS_AND_GUTTER.title,
                            currentSummary = "Margin ${prefs.defaultMarginPt.roundToInt()}pt • Gutter ${prefs.defaultSpacingPt.roundToInt()}pt",
                            subtitle = SettingsSubpart.MARGINS_AND_GUTTER.subtitle,
                            icon = SettingsSubpart.MARGINS_AND_GUTTER.icon,
                            accent = Color(0xFFFB923C),
                            secondaryAccent = Color(0xFFEA580C),
                            groupId = "prepress",
                            groupTitle = "Imposition & Prepress",
                            searchKeywords = "margin gutter spacing border padding printable area"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.BLEED_AND_MARKS.id,
                            title = SettingsSubpart.BLEED_AND_MARKS.title,
                            currentSummary = "Bleed ${String.format(Locale.US, "%.1f", prefs.defaultBleedPt)}pt • ${if (prefs.defaultShowCutLines) "Marks ON" else "Off"}",
                            subtitle = SettingsSubpart.BLEED_AND_MARKS.subtitle,
                            icon = SettingsSubpart.BLEED_AND_MARKS.icon,
                            accent = Color(0xFFF472B6),
                            secondaryAccent = Color(0xFFE11D48),
                            groupId = "prepress",
                            groupTitle = "Imposition & Prepress",
                            searchKeywords = "bleed trim crop marks guillotine cut lines safe zone page numbers folio badges"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.ODD_PAGE_SLUG_WATERMARK.id,
                            title = SettingsSubpart.ODD_PAGE_SLUG_WATERMARK.title,
                            currentSummary = "${if (prefs.defaultExpandOddFinalPage) "Expand Odd" else "Standard"} • ${if (prefs.defaultWatermarkText.isNotBlank()) "Watermark" else "Clean"}",
                            subtitle = SettingsSubpart.ODD_PAGE_SLUG_WATERMARK.subtitle,
                            icon = SettingsSubpart.ODD_PAGE_SLUG_WATERMARK.icon,
                            accent = Color(0xFF22D3EE),
                            secondaryAccent = Color(0xFF0891B2),
                            groupId = "prepress",
                            groupTitle = "Imposition & Prepress",
                            searchKeywords = "odd final page expand rotate job slug timestamp watermark stamp"
                        ),
                        // Group 4: System, Storage & Backup
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.PERFORMANCE_ENGINE.id,
                            title = SettingsSubpart.PERFORMANCE_ENGINE.title,
                            currentSummary = "${prefs.performanceTier.label} • RAM & speed",
                            subtitle = SettingsSubpart.PERFORMANCE_ENGINE.subtitle,
                            icon = SettingsSubpart.PERFORMANCE_ENGINE.icon,
                            accent = Color(0xFFFACC15),
                            secondaryAccent = Color(0xFFCA8A04),
                            groupId = "system",
                            groupTitle = "System & Data",
                            searchKeywords = "performance speed ram cache memory rendering tier battery fast smooth"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.BACKUP_AND_RESTORE.id,
                            title = SettingsSubpart.BACKUP_AND_RESTORE.title,
                            currentSummary = prefs.lastExternalBackupFolderLabel.takeIf { it.isNotBlank() }?.let { "Folder: $it" } ?: "JSON backup & restore",
                            subtitle = SettingsSubpart.BACKUP_AND_RESTORE.subtitle,
                            icon = SettingsSubpart.BACKUP_AND_RESTORE.icon,
                            accent = Color(0xFF38BDF8),
                            secondaryAccent = Color(0xFF2563EB),
                            groupId = "system",
                            groupTitle = "System & Data",
                            searchKeywords = "backup restore export import json folder settings sync transfer"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.STORAGE_AND_CLEANUP.id,
                            title = SettingsSubpart.STORAGE_AND_CLEANUP.title,
                            currentSummary = "${storageMetrics.totalFormatted} • $draftsCount drafts",
                            subtitle = SettingsSubpart.STORAGE_AND_CLEANUP.subtitle,
                            icon = SettingsSubpart.STORAGE_AND_CLEANUP.icon,
                            accent = Color(0xFFFB7185),
                            secondaryAccent = Color(0xFFE11D48),
                            groupId = "system",
                            groupTitle = "System & Data",
                            searchKeywords = "storage cleanup cache drafts recents apk disk space delete optimize"
                        ),
                        // Group 5: About & Updates
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.SOFTWARE_UPDATES.id,
                            title = SettingsSubpart.SOFTWARE_UPDATES.title,
                            currentSummary = "${InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY} • Stable & Beta",
                            subtitle = SettingsSubpart.SOFTWARE_UPDATES.subtitle,
                            icon = SettingsSubpart.SOFTWARE_UPDATES.icon,
                            accent = Color(0xFF34D399),
                            secondaryAccent = Color(0xFF059669),
                            groupId = "about",
                            groupTitle = "About & Updates",
                            searchKeywords = "update software version beta pre-release stable release github apk download"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.GUIDES_AND_ABOUT.id,
                            title = SettingsSubpart.GUIDES_AND_ABOUT.title,
                            currentSummary = "Guide, Legal & Security",
                            subtitle = SettingsSubpart.GUIDES_AND_ABOUT.subtitle,
                            icon = SettingsSubpart.GUIDES_AND_ABOUT.icon,
                            accent = Color(0xFF818CF8),
                            secondaryAccent = Color(0xFF4F46E5),
                            groupId = "about",
                            groupTitle = "About & Updates",
                            searchKeywords = "about guide manual tutorial walkthrough onboarding shortcuts keyboard legal security disclaimer ai disclosure third-party whats new changelog"
                        )
                    )
                }

                val openSubpart: (Int, Boolean, String?) -> Unit = { idx, openInDetail, returnGroup ->
                    val target = SettingsSubpart.fromId(idx)
                    if (target == SettingsSubpart.PDF_METADATA) {
                        if (onOpenMetadataSettings != null) {
                            onOpenMetadataSettings()
                        } else {
                            showGlobalMetadataDialog = true
                        }
                    } else {
                        selectedSubpart = target
                        if (openInDetail) {
                            detailReturnGroupId = returnGroup
                            activeDetailSubpart = target
                        }
                    }
                }

                val detailCardBg = when {
                    isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.56f else 0.12f)
                    isM3BlurActive -> com.example.ui.theme.themedFloatingGlassTintColor(MaterialTheme.colorScheme.surfaceContainerLow, isFloatingBar = false)
                    else -> dialogSurfaceColor
                }

                if (isLandscapeRail) {
                    // FULL-SCREEN LANDSCAPE MASTER-DETAIL SETTINGS STUDIO
                    Column(modifier = Modifier.fillMaxSize()) {
                        FullScreenStudioTopBar(
                            title = com.example.util.tr("ImposePrint Settings"),
                            subtitle = "${com.example.util.tr(selectedSubpart.title)} • $activeThemeDisplayName",
                            navigationIcon = Icons.Default.Close,
                            navigationContentDescription = com.example.util.tr("Close Settings"),
                            onNavigateBack = dismissFullScreen,
                            leadingBadgeIcon = selectedSubpart.icon,
                            leadingBadgeAccent = groupAccents[selectedSubpart.accentGroupIndex],
                            navigationTestTag = "settings_close_button",
                            actions = {
                                StudioCircleActionButton(
                                    icon = Icons.Default.BlurOn,
                                    contentDescription = com.example.util.tr("Live Blur Controller"),
                                    isSelected = showQuickBlurController,
                                    tint = if (showQuickBlurController || materialBlurEnabled) colorful.cyan else textColor,
                                    onClick = { showQuickBlurController = !showQuickBlurController },
                                    modifier = Modifier.testTag("settings_live_blur_controller_btn")
                                )
                            }
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                .padding(horizontal = if (isCompactLandscapeHeight) 8.dp else 12.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscapeHeight) 8.dp else 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(if (isCompactLandscapeHeight) 0.40f else 0.42f)
                                    .fillMaxHeight()
                            ) {
                                val landscapeGroup = settingsGroups.find { it.groupId == activeGroupId }
                                if (landscapeGroup == null) {
                                    StudioSettingsCategoryListView(
                                        groups = settingsGroups,
                                        categories = categorySummaries,
                                        selectedIndex = selectedSubpart.id,
                                        onSelectGroup = { grpId ->
                                            activeGroupId = grpId
                                            categorySummaries.firstOrNull { it.groupId == grpId }?.let { first ->
                                                openSubpart(first.index, false, grpId)
                                            }
                                        },
                                        onSelectCategory = { idx -> openSubpart(idx, false, null) },
                                        previewSheetConfig = previewDefaultSheetConfig,
                                        activeThemeName = activeThemeDisplayName,
                                        storageSummary = storageMetrics.totalFormatted,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                onClick = { activeGroupId = null },
                                                shape = CircleShape,
                                                color = detailCardBg,
                                                border = BorderStroke(1.dp, dialogBorderColor),
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = com.example.util.tr("All Categories"),
                                                        tint = textColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = com.example.util.tr(landscapeGroup.title),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = textColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        StudioSettingsGroupSubHubView(
                                            groupTitle = landscapeGroup.title,
                                            items = categorySummaries.filter { it.groupId == landscapeGroup.groupId },
                                            selectedIndex = selectedSubpart.id,
                                            previewSheetConfig = previewDefaultSheetConfig,
                                            onSelectCategory = { idx -> openSubpart(idx, false, landscapeGroup.groupId) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            val detailCornerRadius = if (isCompactLandscapeHeight) 20.dp else 26.dp
                            Box(
                                modifier = Modifier
                                    .weight(if (isCompactLandscapeHeight) 0.60f else 0.58f)
                                    .fillMaxHeight()
                                    .padding(bottom = navBarBottom + if (isCompactLandscapeHeight) 4.dp else 8.dp)
                            ) {
                                if (isM3BlurActive) {
                                    com.example.ui.theme.Material3ExpressiveBlurBackdrop(
                                        modifier = Modifier.matchParentSize(),
                                        cornerRadius = detailCornerRadius,
                                        baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        useBackgroundOnly = true
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(detailCornerRadius),
                                    color = detailCardBg,
                                    border = if (isLiquid || isM3BlurActive) BorderStroke(1.1.dp, specularRim) else BorderStroke(1.dp, dialogBorderColor.copy(alpha = 0.5f)),
                                    shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 2.dp,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(if (isLiquid) Modifier.liquidFrostedPanel(cornerRadius = detailCornerRadius, isButton = false) else Modifier)
                                ) {
                                    renderSubpartContent(selectedSubpart, Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                } else {
                    // FULL-SCREEN PORTRAIT 3-LEVEL FLOW:
                    // Level 0: Main Settings Hub (Editorial header + Studio card + Search + Vibrant Pills + Grouped Category Tabs)
                    // Level 1: Group Sub-Hub (e.g. Customisation & Appearance -> Themes, Infographics, Text Scale, Palettes, Builder)
                    // Level 2: Focused Subpart Detail View
                    val portraitNavKey: Any = when {
                        activeDetailSubpart != null -> activeDetailSubpart!!
                        activeGroupId != null -> "group_${activeGroupId}"
                        else -> "main_hub"
                    }
                    AnimatedContent(
                        targetState = portraitNavKey,
                        transitionSpec = {
                            if (reducedMotion || speedScale <= 0f) {
                                androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                            } else {
                                val targetDepth = when (targetState) {
                                    "main_hub" -> 0
                                    is String -> 1
                                    else -> 2
                                }
                                val initialDepth = when (initialState) {
                                    "main_hub" -> 0
                                    is String -> 1
                                    else -> 2
                                }
                                val forward = targetDepth >= initialDepth
                                val dir = if (forward) 1 else -1
                                (slideInHorizontally(
                                    ExpressiveMotion.scaledSpring(0.66f, 440f, speedScale, false)
                                ) { dir * it / 4 } +
                                    fadeIn(ExpressiveMotion.scaledSpring(0.90f, 540f, speedScale, false))) togetherWith (
                                    slideOutHorizontally(
                                        ExpressiveMotion.scaledSpring(0.66f, 440f, speedScale, false)
                                    ) { -dir * it / 6 } +
                                        fadeOut(ExpressiveMotion.scaledTween(150, speedScale, false))
                                    )
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "settings_portrait_nav"
                    ) { navState ->
                        when {
                            navState == "main_hub" -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    VibrantSettingsEditorialHeader(
                                        title = com.example.util.tr("ImposePrint"),
                                        onNavigateBack = dismissFullScreen,
                                        navigationContentDescription = com.example.util.tr("Close Settings"),
                                        navigationTestTag = "settings_close_button",
                                        trailingAction = {
                                            StudioCircleActionButton(
                                                icon = Icons.Default.BlurOn,
                                                contentDescription = com.example.util.tr("Live Blur Controller"),
                                                isSelected = showQuickBlurController,
                                                tint = if (showQuickBlurController || materialBlurEnabled) colorful.cyan else textColor,
                                                onClick = { showQuickBlurController = !showQuickBlurController },
                                                modifier = Modifier.testTag("settings_live_blur_controller_btn")
                                            )
                                        }
                                    )
                                    StudioSettingsCategoryListView(
                                        groups = settingsGroups,
                                        categories = categorySummaries,
                                        selectedIndex = null,
                                        onSelectGroup = { grpId -> activeGroupId = grpId },
                                        onSelectCategory = { idx -> openSubpart(idx, true, null) },
                                        previewSheetConfig = previewDefaultSheetConfig,
                                        activeThemeName = activeThemeDisplayName,
                                        storageSummary = storageMetrics.totalFormatted,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    )
                                }
                            }
                            navState is String && navState.startsWith("group_") -> {
                                val grpId = navState.removePrefix("group_")
                                val activeGroup = settingsGroups.find { it.groupId == grpId } ?: settingsGroups.first()
                                Column(modifier = Modifier.fillMaxSize()) {
                                    VibrantSettingsEditorialHeader(
                                        title = com.example.util.tr(activeGroup.title),
                                        subtitle = activeGroup.shortInfo,
                                        onNavigateBack = { activeGroupId = null },
                                        navigationContentDescription = com.example.util.tr("Back to Settings"),
                                        navigationTestTag = "settings_back_to_hub_btn",
                                        trailingAction = {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                StudioCircleActionButton(
                                                    icon = Icons.Default.BlurOn,
                                                    contentDescription = com.example.util.tr("Live Blur Controller"),
                                                    isSelected = showQuickBlurController,
                                                    tint = if (showQuickBlurController || materialBlurEnabled) colorful.cyan else textColor,
                                                    onClick = { showQuickBlurController = !showQuickBlurController },
                                                    modifier = Modifier.testTag("settings_live_blur_controller_btn")
                                                )
                                                StudioCircleActionButton(
                                                    icon = Icons.Default.Close,
                                                    contentDescription = com.example.util.tr("Close Settings"),
                                                    tint = textColor,
                                                    onClick = dismissFullScreen,
                                                    modifier = Modifier.testTag("settings_close_button")
                                                )
                                            }
                                        }
                                    )
                                    StudioSettingsGroupSubHubView(
                                        groupTitle = activeGroup.shortPillLabel,
                                        items = categorySummaries.filter { it.groupId == activeGroup.groupId },
                                        selectedIndex = null,
                                        previewSheetConfig = previewDefaultSheetConfig,
                                        onSelectCategory = { idx -> openSubpart(idx, true, activeGroup.groupId) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    )
                                }
                            }
                            else -> {
                                val openSubpartState = (navState as? SettingsSubpart) ?: selectedSubpart
                                Column(modifier = Modifier.fillMaxSize()) {
                                    FullScreenStudioTopBar(
                                        title = com.example.util.tr(openSubpartState.title),
                                        subtitle = com.example.util.tr(openSubpartState.subtitle),
                                        navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
                                        navigationContentDescription = com.example.util.tr("Back"),
                                        onNavigateBack = {
                                            activeDetailSubpart = null
                                            activeGroupId = detailReturnGroupId
                                        },
                                        leadingBadgeIcon = openSubpartState.icon,
                                        leadingBadgeAccent = groupAccents[openSubpartState.accentGroupIndex],
                                        navigationTestTag = "settings_back_to_list_btn",
                                        actions = {
                                            StudioCircleActionButton(
                                                icon = Icons.Default.BlurOn,
                                                contentDescription = com.example.util.tr("Live Blur Controller"),
                                                isSelected = showQuickBlurController,
                                                tint = if (showQuickBlurController || materialBlurEnabled) colorful.cyan else textColor,
                                                onClick = { showQuickBlurController = !showQuickBlurController },
                                                modifier = Modifier.testTag("settings_live_blur_controller_btn")
                                            )
                                            StudioCircleActionButton(
                                                icon = Icons.Default.Close,
                                                contentDescription = com.example.util.tr("Close Settings"),
                                                tint = textColor,
                                                onClick = dismissFullScreen,
                                                modifier = Modifier.testTag("settings_close_button")
                                            )
                                        }
                                    )
                                    if (isLiquid) {
                                        Surface(
                                            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
                                            color = detailCardBg,
                                            border = BorderStroke(1.1.dp, specularRim),
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .padding(
                                                    start = 10.dp,
                                                    end = 10.dp,
                                                    top = 4.dp,
                                                    bottom = navBarBottom + 8.dp
                                                )
                                                .liquidFrostedPanel(cornerRadius = 26.dp, isButton = false)
                                        ) {
                                            renderSubpartContent(openSubpartState, Modifier.fillMaxSize())
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .padding(bottom = navBarBottom)
                                        ) {
                                            renderSubpartContent(openSubpartState, Modifier.fillMaxSize())
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Live Blur Controller overlay (scroll-safe in compact landscape, adjusts live Blur & Frost)
                FloatingLiveBlurControllerOverlay(
                    visible = showQuickBlurController,
                    onDismiss = { showQuickBlurController = false }
                )
            }
        }
    }

    if (showFolderBackupPickerDialog && folderBackupCandidates.isNotEmpty()) {
        com.example.ui.theme.ExpressiveAlertDialog(
            onDismissRequest = { showFolderBackupPickerDialog = false },
            title = { Text(com.example.util.tr("Select Backup File"), fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${com.example.util.tr("Found")} ${folderBackupCandidates.size} ${com.example.util.tr("backup files in selected folder:")}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    folderBackupCandidates.forEach { candidate ->
                        val dateText = remember(candidate.lastModifiedMs) {
                            if (candidate.lastModifiedMs > 0L) {
                                java.text.SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
                                    .format(java.util.Date(candidate.lastModifiedMs))
                            } else com.example.util.LocaleHelper.translate("Saved JSON backup")
                        }
                        Surface(
                            onClick = {
                                showFolderBackupPickerDialog = false
                                performRestoreFromUri(candidate.uri, candidate.displayName)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = com.example.ui.theme.themedSettingsCardColor(),
                            border = com.example.ui.theme.themedSettingsBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = dateText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showFolderBackupPickerDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(com.example.util.tr("Cancel"), fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showGlobalMetadataDialog) {
        MetadataSettingsScreen(
            initialTitle = "",
            activeDocumentName = "",
            initialAuthor = prefs.defaultPdfAuthor,
            initialKeywords = prefs.defaultPdfKeywords,
            initialSubject = prefs.defaultPdfSubject,
            initialSanitizeMetadata = prefs.defaultSanitizeMetadata,
            isGlobalDefaultsMode = true,
            defaultAuthor = prefs.defaultPdfAuthor,
            defaultKeywords = prefs.defaultPdfKeywords,
            defaultSubject = prefs.defaultPdfSubject,
            onSaveMetadata = { _, author, keywords, subject, sanitize, _ ->
                val updated = prefs.copy(
                    defaultPdfAuthor = author,
                    defaultPdfKeywords = keywords,
                    defaultPdfSubject = subject,
                    defaultSanitizeMetadata = sanitize
                )
                prefs = updated
                onSavePreferences(updated, applyToCurrentProject, applyToAllDrafts)
            },
            onDismiss = { showGlobalMetadataDialog = false }
        )
    }

    if (showShapeMorphControlsDialog) {
        ExpressiveShapeMorphControlsDialog(
            morphConfig = prefs.expressiveMorphConfig,
            onUpdateConfig = { nextMorph ->
                val updated = prefs.copy(expressiveMorphConfig = nextMorph)
                prefs = updated
                onSavePreferences(updated, false, false)
            },
            onDismiss = { showShapeMorphControlsDialog = false }
        )
    }

    customizingBuiltInTheme?.let { targetTheme ->
        BuiltInPaletteCustomizerDialog(
            theme = targetTheme,
            overrideData = builtInPaletteOverrides[targetTheme.id.lowercase()],
            initialDarkMode = isDarkThemeActive,
            onUpdateAppearance = { isDarkFlag, updatedAppearance ->
                themePrefs.updateBuiltInPaletteAppearance(targetTheme.id, isDarkFlag, updatedAppearance)
            },
            onResetAppearance = { isDarkFlag ->
                themePrefs.resetBuiltInPaletteAppearance(targetTheme.id, isDarkFlag)
            },
            onSelectThisPalette = {
                if (isDynamicTheme) onToggleDynamicTheme(false)
                onSelectThemeId(targetTheme.id)
            },
            onSwitchAppPolarity = { wantDark ->
                themePrefs.setBrightnessOverride(if (wantDark) "dark" else "light")
            },
            onDismiss = { customizingBuiltInTheme = null }
        )
    }
}

/**
 * TAB 0: CUSTOMISATION HUB
 * Consolidates all visual, theme, glass physics, toolbar & UI scaling customisations in one place.
 */
@Composable
private fun CustomisationHubContent(
    currentThemeMode: AppThemeMode,
    selectedThemeId: String,
    useDynamicColors: Boolean,
    brightnessOverride: String,
    isDarkThemeActive: Boolean,
    customThemeConfig: CustomThemeConfig,
    builtInOverrides: Map<String, com.example.util.BuiltInPaletteOverride>,
    customPalettes: List<com.example.util.CustomPalettePreset>,
    activeCustomPaletteId: String?,
    liquidPresetId: String,
    backgroundInfographicConfig: com.example.model.BackgroundInfographicConfig,
    isBackgroundInfographicCardExpanded: Boolean,
    onToggleBackgroundInfographicCard: () -> Unit,
    onUpdateBackgroundInfographicConfig: (com.example.model.BackgroundInfographicConfig) -> Unit,
    initialSection: Int = 0,
    focusedSectionOnly: Boolean = false,
    infographicTelemetry: com.example.model.BackgroundInfographicTelemetry = com.example.model.BackgroundInfographicTelemetry.SAMPLE,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit,
    prefs: UserPreferences,
    onUpdateFontScale: (Float) -> Unit,
    onResetCustomBars: () -> Unit,
    hasCurrentProject: Boolean = false,
    onOpenBarCustomizer: (BarCustomizerScope) -> Unit,
    onUpdateExpressiveMorphConfig: (com.example.model.ExpressiveMorphConfig) -> Unit = {},
    onOpenShapeMorphControls: () -> Unit = {},
    onSelectBrightnessOverride: (String) -> Unit,
    materialBlurEnabled: Boolean,
    materialBlurRadius: Float,
    materialBlurTintAlpha: Float,
    onToggleMaterialBlur: (Boolean) -> Unit,
    onChangeMaterialBlurRadius: (Float) -> Unit,
    onChangeMaterialBlurTintAlpha: (Float) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectThemeId: (String) -> Unit,
    onToggleDynamicColors: (Boolean) -> Unit,
    onCustomizeBuiltInTheme: (StudioTheme) -> Unit,
    onCreateCustomPalette: (String, com.example.util.PaletteAppearanceColors, com.example.util.PaletteAppearanceColors) -> Unit,
    onSelectCustomPalette: (String) -> Unit,
    onRenameCustomPalette: (String, String) -> Unit,
    onDuplicateCustomPalette: (String) -> Unit,
    onDeleteCustomPalette: (String) -> Unit,
    onUpdateCustomPaletteAppearance: (String, Boolean, com.example.util.PaletteAppearanceColors) -> Unit,
    onOpenCustomPaletteCreator: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val activeLiquidPalette = remember(liquidPresetId) { getMeshGlowPalette(liquidPresetId) }
    val liquidTextColor = MaterialTheme.colorScheme.onSurface
    val liquidSubTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val liquidPrimaryAccent = if (isLiquid) colorful.primary else MaterialTheme.colorScheme.primary
    val cardBg = com.example.ui.theme.themedSettingsCardColor()
    val cardBorder = com.example.ui.theme.themedSettingsBorderColor()

    var customisationSection by remember(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 5)) }
    val customisationFilters = listOf(
        0 to com.example.util.tr("All Customisation"),
        5 to com.example.util.tr("Infographics"),
        1 to com.example.util.tr("Themes & Blur"),
        2 to com.example.util.tr("Bars & UI Scale"),
        3 to com.example.util.tr("Palette Gallery"),
        4 to com.example.util.tr("Custom Builder")
    )

    val filteredThemes = remember(searchQuery, selectedCategory) {
        StudioThemeCatalog.THEMES.filter { palette ->
            val matchesCategory = selectedCategory == "All" || palette.category.equals(selectedCategory, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                palette.name.contains(searchQuery, ignoreCase = true) ||
                palette.description.contains(searchQuery, ignoreCase = true) ||
                palette.category.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    val isTonalGlowActive = !useDynamicColors && (
        selectedThemeId.equals("tonal_glow", ignoreCase = true) ||
            selectedThemeId.equals("liquid_os", ignoreCase = true) ||
            currentThemeMode == AppThemeMode.TONAL_GLOW
        )

    Column(modifier = Modifier.fillMaxSize()) {
        if (!focusedSectionOnly) {
            // Sub-category Quick Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                customisationFilters.forEach { (id, title) ->
                    val isSelected = customisationSection == id
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            customisationSection = id
                        },
                        colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                        border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                        label = {
                            Text(
                                text = title,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            HorizontalDivider(color = cardBorder.copy(alpha = 0.55f), thickness = 0.8.dp)
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWideCustomisation = maxWidth >= 500.dp

            val appearanceCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.AutoAwesome,
                            title = com.example.util.tr("Appearance & Theme Mode"),
                            subtitle = com.example.util.tr("Dark, Light & M3 Blur"),
                            accentColor = colorful.primary,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        val isFullLightSelected = !useDynamicColors && selectedThemeId.equals("pure_white_light", ignoreCase = true)
                        val isDarkQuickSelected = brightnessOverride.equals("dark", ignoreCase = true) && !isFullLightSelected

                        // Quick Featured 2-Column Mode Toggle: Dark Studio vs Full Light (White)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val studioDarkBg = Color(0xFF121824)
                            val studioDarkAccent = Color(0xFF38BDF8)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = studioDarkBg,
                                border = BorderStroke(
                                    width = if (isDarkQuickSelected) 2.dp else 1.dp,
                                    color = if (isDarkQuickSelected) studioDarkAccent else Color(0xFF334155)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 60.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectBrightnessOverride("dark")
                                        if (isFullLightSelected) {
                                            onSelectThemeId("studio_pro_dark")
                                        }
                                    }
                                    .testTag("quick_dark_studio_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF1C2433),
                                        border = BorderStroke(1.2.dp, studioDarkAccent),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.DarkMode, contentDescription = null, tint = studioDarkAccent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = com.example.util.tr("Dark"),
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = com.example.util.tr("Obsidian Studio Pro"),
                                            color = Color(0xFF93C5FD),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = isDarkQuickSelected,
                                        enter = fadeIn(ExpressiveMotion.fastSpatial) + scaleIn(animationSpec = ExpressiveMotion.bouncyScale),
                                        exit = fadeOut(ExpressiveMotion.fastSpatial) + scaleOut()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = com.example.util.tr("Selected"),
                                            tint = studioDarkAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(
                                    width = if (isFullLightSelected) 2.dp else 1.dp,
                                    color = if (isFullLightSelected) Color(0xFF2563EB) else Color(0xFF94A3B8)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 60.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (useDynamicColors) onToggleDynamicColors(false)
                                        onSelectBrightnessOverride("light")
                                        onSelectThemeMode(AppThemeMode.PURE_WHITE_LIGHT)
                                    }
                                    .testTag("quick_full_light_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFE0ECFF),
                                        border = BorderStroke(1.2.dp, Color(0xFF2563EB)),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.LightMode, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = com.example.util.tr("Full Light (White)"),
                                            color = Color(0xFF090D16),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = com.example.util.tr("White UI + Vivid"),
                                            color = Color(0xFFBE185D),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = isFullLightSelected,
                                        enter = fadeIn(ExpressiveMotion.fastSpatial) + scaleIn(animationSpec = ExpressiveMotion.bouncyScale),
                                        exit = fadeOut(ExpressiveMotion.fastSpatial) + scaleOut()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = com.example.util.tr("Selected"),
                                            tint = Color(0xFF2563EB),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Brightness Polarity Override for adaptive themes (Material You & Studio catalog)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = com.example.util.tr("Brightness Mode"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = liquidTextColor
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "system" to com.example.util.tr("Auto"),
                                    "light" to com.example.util.tr("Light"),
                                    "dark" to com.example.util.tr("Dark")
                                ).forEach { (key, label) ->
                                    val isBrightSel = brightnessOverride.equals(key, ignoreCase = true)
                                    FilterChip(
                                        selected = isBrightSel,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectBrightnessOverride(key)
                                        },
                                        colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                        border = com.example.ui.theme.themedFilterChipBorder(isBrightSel, colorful.primary),
                                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                        }

                        // Material 3 Expressive App-Level Blur (Android 16/17 Style) Toggle & Embedded Live Controller
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = com.example.ui.theme.themedSettingsSubCardColor(),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleMaterialBlur(!materialBlurEnabled)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BlurOn,
                                            contentDescription = null,
                                            tint = if (materialBlurEnabled) colorful.cyan else liquidSubTextColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = com.example.util.tr("Material 3 App Blur"),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = liquidTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = com.example.util.tr("Frosted translucent bars, menus & sheets"),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 11.sp,
                                                color = liquidSubTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = materialBlurEnabled,
                                        onCheckedChange = { enabled ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleMaterialBlur(enabled)
                                        },
                                        modifier = Modifier.testTag("material_blur_switch")
                                    )
                                }

                                AnimatedVisibility(
                                    visible = materialBlurEnabled && !isLiquid,
                                    enter = expressiveSpringExpand(),
                                    exit = expressiveSpringShrink()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        HorizontalDivider(color = cardBorder)
                                        LiveBlurControllerSlidersContent(
                                            blurRadius = materialBlurRadius,
                                            blurRange = 8f..48f,
                                            defaultBlurRadius = 28f,
                                            tintAlpha = materialBlurTintAlpha,
                                            tintRange = 0.20f..0.90f,
                                            defaultTintAlpha = 0.58f,
                                            isBlurActive = true,
                                            accentColor = colorful.cyan,
                                            textColor = liquidTextColor,
                                            subTextColor = liquidSubTextColor,
                                            onBlurRadiusChange = onChangeMaterialBlurRadius,
                                            onTintAlphaChange = onChangeMaterialBlurTintAlpha
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val isSelected = !useDynamicColors && (
                                    selectedThemeId.equals(mode.themeId, ignoreCase = true) ||
                                        (mode == AppThemeMode.TONAL_GLOW && isTonalGlowActive)
                                    )
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (useDynamicColors) onToggleDynamicColors(false)
                                        onSelectThemeMode(mode)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                                    label = {
                                        Text(
                                            text = com.example.util.tr(mode.title),
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            HorizontalDivider(color = cardBorder)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleDynamicColors(!useDynamicColors)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = com.example.util.tr("Material You Wallpaper Colors"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidTextColor
                                    )
                                    Text(
                                        text = if (useDynamicColors) {
                                            com.example.util.tr("Synced with system wallpaper")
                                        } else {
                                            com.example.util.tr("Match device wallpaper colors")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 12.sp,
                                        color = if (useDynamicColors) liquidPrimaryAccent else liquidSubTextColor
                                    )
                                }
                                Switch(
                                    checked = useDynamicColors,
                                    onCheckedChange = { enabled ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleDynamicColors(enabled)
                                    },
                                    modifier = Modifier.testTag("dynamic_theme_switch")
                                )
                            }
                        }
                    }
                }
            }

            val backgroundInfographicsCard: @Composable () -> Unit = {
                BackgroundInfographicsCustomizerCard(
                    config = backgroundInfographicConfig,
                    isExpanded = isBackgroundInfographicCardExpanded,
                    onToggleExpand = onToggleBackgroundInfographicCard,
                    onUpdateConfig = onUpdateBackgroundInfographicConfig,
                    telemetry = infographicTelemetry
                )
            }

            // 3. MENU BARS & UI TEXT SCALING CARD
            val barsAndScaleCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.DashboardCustomize,
                            title = com.example.util.tr("Menu Bars & UI Text Scaling"),
                            subtitle = com.example.util.tr("Bar shortcuts & global text scale"),
                            accentColor = colorful.cyan,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = com.example.util.tr("Main Menu (Home) Bars"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = liquidTextColor
                                )
                                Text(
                                    text = "${prefs.homeTopBarActions.size} ${com.example.util.tr("top bar actions")} • ${prefs.homeBottomBarActions.size} ${com.example.util.tr("bottom bar shortcuts")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = liquidSubTextColor
                                )
                            }
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenBarCustomizer(BarCustomizerScope.HOME)
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                border = com.example.ui.theme.themedButtonBorder(colorful.cyan),
                                colors = com.example.ui.theme.themedButtonColors(colorful.cyan)
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(com.example.util.tr("Home Bars"), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }

                        if (hasCurrentProject) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = com.example.util.tr("Workspace (Editor) Layout"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidTextColor
                                    )
                                    Text(
                                        text = com.example.util.tr("Customize bars & panels directly on the editor canvas"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = liquidSubTextColor
                                    )
                                }
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenBarCustomizer(BarCustomizerScope.WORKSPACE)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    border = com.example.ui.theme.themedButtonBorder(colorful.violet),
                                    colors = com.example.ui.theme.themedButtonColors(colorful.violet)
                                ) {
                                    Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(com.example.util.tr("Edit Canvas"), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                }
                            }
                        } else {
                            Text(
                                text = com.example.util.tr("Open a project to customize Main Editor bars & panels directly on the canvas."),
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = liquidSubTextColor
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onResetCustomBars()
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.amber),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.amber),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(com.example.util.tr("Reset All Custom Bars to Default"), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }

                        HorizontalDivider(color = cardBorder)

                        // Dynamic Material 3 Expressive Shapes Control (Global Stop + Block Specific UI & Buttons)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = com.example.util.tr("Expressive Dynamic Shapes"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidTextColor
                                    )
                                    val morphCfg = prefs.expressiveMorphConfig
                                    Text(
                                        text = when {
                                            !morphCfg.enabled -> com.example.util.tr("Stopped globally across all UI")
                                            morphCfg.blockedRuleCount > 0 -> "${com.example.util.tr("Morphs tapped items")} • ${morphCfg.blockedRuleCount} ${com.example.util.tr("blocked")}"
                                            else -> com.example.util.tr("Morphs only the UI elements you interact with")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = liquidSubTextColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = prefs.expressiveMorphConfig.enabled,
                                    onCheckedChange = { enabled ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onUpdateExpressiveMorphConfig(prefs.expressiveMorphConfig.setGlobalEnabled(enabled))
                                    },
                                    modifier = Modifier.testTag("settings_expressive_shapes_switch")
                                )
                            }

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenShapeMorphControls()
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                border = com.example.ui.theme.themedButtonBorder(colorful.primary),
                                colors = com.example.ui.theme.themedButtonColors(colorful.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_manage_blocked_shapes_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = com.example.util.tr("Block Specific UI & Buttons"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        HorizontalDivider(color = cardBorder)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = com.example.util.tr("UI Text & Control Scale"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidTextColor
                                    )
                                    Text(
                                        text = com.example.util.tr("0.50× – 2.50× scaling (tap badge to reset)"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = liquidSubTextColor
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = liquidPrimaryAccent.copy(alpha = 0.14f),
                                    modifier = Modifier.clickable { onUpdateFontScale(1.0f) }
                                ) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", prefs.uiFontScale)}× (${(prefs.uiFontScale * 100).roundToInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidPrimaryAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val fontScaleInactiveTrack = (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.22f)
                            Slider(
                                value = prefs.uiFontScale.coerceIn(0.5f, 2.5f),
                                onValueChange = { newVal ->
                                    val rounded = ((newVal * 20).roundToInt() / 20f).coerceIn(0.5f, 2.5f)
                                    onUpdateFontScale(rounded)
                                },
                                valueRange = 0.5f..2.5f,
                                steps = 39,
                                colors = SliderDefaults.colors(
                                    thumbColor = liquidPrimaryAccent,
                                    activeTrackColor = liquidPrimaryAccent,
                                    inactiveTrackColor = fontScaleInactiveTrack
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ui_font_scale_slider")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0.75f to "0.75×", 1.00f to "1.0× Default", 1.25f to "1.25×", 1.50f to "1.5×", 2.00f to "2.0×").forEach { (scale, label) ->
                                    val isSelected = kotlin.math.abs(prefs.uiFontScale - scale) < 0.02f
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onUpdateFontScale(scale) },
                                        colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                        border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                                        label = { Text(label, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. CURATED STUDIO PALETTES HEADER & LAZY ROWS
            val gridColumns = if (maxWidth >= 560.dp) 3 else 2
            val chunkedThemes = remember(filteredThemes, gridColumns) { filteredThemes.chunked(gridColumns) }
            val contentWidthModifier = Modifier
                .fillMaxWidth()
                .then(if (!isWideCustomisation) Modifier.widthIn(max = 680.dp) else Modifier)

            val palettesGalleryHeaderCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.ColorLens,
                            title = com.example.util.tr("Curated Studio Palettes"),
                            subtitle = "${filteredThemes.size} ${com.example.util.tr("Light & Dark themes • Tap Edit to customize any palette")}",
                            accentColor = colorful.magenta,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        // Quick Light / Dark & Blur controls directly inside Palette Gallery
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                "system" to com.example.util.tr("Auto"),
                                "light" to com.example.util.tr("Light"),
                                "dark" to com.example.util.tr("Dark")
                            ).forEach { (key, label) ->
                                val sel = brightnessOverride.equals(key, ignoreCase = true)
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectBrightnessOverride(key)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                    border = com.example.ui.theme.themedFilterChipBorder(sel, colorful.primary),
                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                            FilterChip(
                                selected = materialBlurEnabled,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleMaterialBlur(!materialBlurEnabled)
                                },
                                colors = com.example.ui.theme.themedFilterChipColors(colorful.cyan),
                                border = com.example.ui.theme.themedFilterChipBorder(materialBlurEnabled, colorful.cyan),
                                leadingIcon = {
                                    Icon(Icons.Default.BlurOn, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                label = {
                                    Text(
                                        text = if (materialBlurEnabled) com.example.util.tr("Blur On") else com.example.util.tr("Blur Off"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("palette_gallery_blur_chip")
                            )
                        }

                        // Quick Custom Palettes Shelf inside Gallery
                        if (customPalettes.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = com.example.util.tr("Your Custom Palettes"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colorful.primary
                                    )
                                    TextButton(
                                        onClick = onOpenCustomPaletteCreator,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(com.example.util.tr("Create / Edit"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isAnyCustomActive = !useDynamicColors && (selectedThemeId.equals("custom", ignoreCase = true) || selectedThemeId.startsWith("custom:", ignoreCase = true))
                                    customPalettes.forEach { preset ->
                                        val isCustomSel = isAnyCustomActive && activeCustomPaletteId == preset.id
                                        FilterChip(
                                            selected = isCustomSel,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (useDynamicColors) onToggleDynamicColors(false)
                                                onSelectCustomPalette(preset.id)
                                            },
                                            colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                            border = com.example.ui.theme.themedFilterChipBorder(isCustomSel, colorful.primary),
                                            leadingIcon = {
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(preset.light.primary)))
                                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(preset.dark.primary)))
                                                }
                                            },
                                            label = { Text(preset.name, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    com.example.util.tr("Search palettes (e.g. OLED, Paper, Nord)..."),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = com.example.util.tr("Clear"), modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_search_field")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudioThemeCatalog.CATEGORIES.forEach { category ->
                                val isSelected = selectedCategory == category
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCategoryChange(category)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                                    label = {
                                        Text(
                                            text = com.example.util.tr(category),
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 5. CUSTOM PALETTE CREATOR & MANAGER
            val customBuilderCard: @Composable () -> Unit = {
                CustomPaletteCreatorAndManager(
                    customPalettes = customPalettes,
                    activeCustomPaletteId = activeCustomPaletteId,
                    isCustomThemeSelected = !useDynamicColors && (selectedThemeId.equals("custom", ignoreCase = true) || selectedThemeId.startsWith("custom:", ignoreCase = true)),
                    isAppDarkNow = isDarkThemeActive,
                    onCreatePalette = onCreateCustomPalette,
                    onSelectPalette = onSelectCustomPalette,
                    onRenamePalette = onRenameCustomPalette,
                    onDuplicatePalette = onDuplicateCustomPalette,
                    onDeletePalette = onDeleteCustomPalette,
                    onUpdatePaletteAppearance = onUpdateCustomPaletteAppearance,
                    onSwitchAppPolarity = { wantDark ->
                        onSelectBrightnessOverride(if (wantDark) "dark" else "light")
                    }
                )
            }

            val customReducedMotion = rememberIsReducedMotionEnabled()
            val customSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
            AnimatedContent(
                targetState = customisationSection,
                transitionSpec = {
                    if (customReducedMotion || customSpeedScale <= 0f) {
                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    } else {
                        (fadeIn(ExpressiveMotion.scaledTween(170, customSpeedScale, false)) +
                            scaleIn(initialScale = 0.98f, animationSpec = ExpressiveMotion.scaledSpring(0.62f, 520f, customSpeedScale, false))) togetherWith
                            fadeOut(ExpressiveMotion.scaledTween(120, customSpeedScale, false))
                    }
                },
                modifier = Modifier.fillMaxSize(),
                label = "customisation_section_transition"
            ) { activeSection ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item(key = "live_theme_preview_header") {
                        val previewThemeName = remember(selectedThemeId, currentThemeMode, useDynamicColors, customPalettes, activeCustomPaletteId) {
                            when {
                                useDynamicColors -> "Material You"
                                selectedThemeId.startsWith("custom:", ignoreCase = true) || selectedThemeId.equals("custom", ignoreCase = true) -> {
                                    val targetId = if (selectedThemeId.contains(":")) selectedThemeId.substringAfter(":") else activeCustomPaletteId
                                    customPalettes.find { it.id == targetId }?.name ?: currentThemeMode.title
                                }
                                else -> StudioThemeCatalog.THEMES.find { it.id.equals(selectedThemeId, ignoreCase = true) }?.name
                                    ?: currentThemeMode.title
                            }
                        }
                        Box(modifier = contentWidthModifier) {
                            LiveSettingsThemePreviewCard(
                                themeDisplayName = previewThemeName,
                                uiFontScale = prefs.uiFontScale,
                                isLiquidTheme = isLiquid
                            )
                        }
                    }
                    when (activeSection) {
                        0 -> {
                            item(key = "section0_top_cards") {
                                Box(modifier = contentWidthModifier) {
                                    if (isWideCustomisation) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(14.dp)
                                            ) {
                                                appearanceCard()
                                                backgroundInfographicsCard()
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(14.dp)
                                            ) {
                                                barsAndScaleCard()
                                                customBuilderCard()
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            appearanceCard()
                                            backgroundInfographicsCard()
                                            barsAndScaleCard()
                                        }
                                    }
                                }
                            }
                            item(key = "section0_palettes_header") {
                                Box(modifier = contentWidthModifier) { palettesGalleryHeaderCard() }
                            }
                            items(
                                items = chunkedThemes,
                                key = { row -> "s0_row_${row.first().id}" }
                            ) { rowThemes ->
                                Row(
                                    modifier = contentWidthModifier,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowThemes.forEach { palette ->
                                        val isSelected = !useDynamicColors && (
                                            selectedThemeId.equals(palette.id, ignoreCase = true) ||
                                                (palette.id == "tonal_glow" && isTonalGlowActive)
                                            )
                                        Box(modifier = Modifier.weight(1f)) {
                                            ThemeCard(
                                                theme = palette,
                                                isSelected = isSelected,
                                                isCustomized = builtInOverrides.containsKey(palette.id.lowercase()),
                                                overrideData = builtInOverrides[palette.id.lowercase()],
                                                onClick = {
                                                    if (useDynamicColors) onToggleDynamicColors(false)
                                                    if (palette.id.equals("custom", ignoreCase = true)) {
                                                        onOpenCustomPaletteCreator()
                                                    } else {
                                                        onSelectThemeId(palette.id)
                                                    }
                                                },
                                                onCustomizeClick = {
                                                    if (palette.id.equals("custom", ignoreCase = true)) {
                                                        onOpenCustomPaletteCreator()
                                                    } else {
                                                        onCustomizeBuiltInTheme(palette)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    repeat(gridColumns - rowThemes.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            if (!isWideCustomisation) {
                                item(key = "section0_custom_builder") {
                                    Box(modifier = contentWidthModifier) { customBuilderCard() }
                                }
                            }
                        }
                        1 -> {
                            item(key = "section1_cards") {
                                Box(modifier = contentWidthModifier) {
                                    appearanceCard()
                                }
                            }
                        }
                        2 -> {
                            item(key = "section2_bars") {
                                Box(modifier = contentWidthModifier) { barsAndScaleCard() }
                            }
                        }
                        3 -> {
                            item(key = "section3_palettes_header") {
                                Box(modifier = contentWidthModifier) { palettesGalleryHeaderCard() }
                            }
                            items(
                                items = chunkedThemes,
                                key = { row -> "s3_row_${row.first().id}" }
                            ) { rowThemes ->
                                Row(
                                    modifier = contentWidthModifier,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowThemes.forEach { palette ->
                                        val isSelected = !useDynamicColors && (
                                            selectedThemeId.equals(palette.id, ignoreCase = true) ||
                                                (palette.id == "tonal_glow" && isTonalGlowActive)
                                            )
                                        Box(modifier = Modifier.weight(1f)) {
                                            ThemeCard(
                                                theme = palette,
                                                isSelected = isSelected,
                                                isCustomized = builtInOverrides.containsKey(palette.id.lowercase()),
                                                overrideData = builtInOverrides[palette.id.lowercase()],
                                                onClick = {
                                                    if (useDynamicColors) onToggleDynamicColors(false)
                                                    if (palette.id.equals("custom", ignoreCase = true)) {
                                                        onOpenCustomPaletteCreator()
                                                    } else {
                                                        onSelectThemeId(palette.id)
                                                    }
                                                },
                                                onCustomizeClick = {
                                                    if (palette.id.equals("custom", ignoreCase = true)) {
                                                        onOpenCustomPaletteCreator()
                                                    } else {
                                                        onCustomizeBuiltInTheme(palette)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    repeat(gridColumns - rowThemes.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        4 -> {
                            item(key = "section4_custom_builder") {
                                Box(modifier = contentWidthModifier) { customBuilderCard() }
                            }
                        }
                        5 -> {
                            item(key = "section5_infographics") {
                                Box(modifier = contentWidthModifier) {
                                    BackgroundInfographicsCustomizerCard(
                                        config = backgroundInfographicConfig,
                                        isExpanded = true,
                                        onToggleExpand = onToggleBackgroundInfographicCard,
                                        onUpdateConfig = onUpdateBackgroundInfographicConfig,
                                        telemetry = infographicTelemetry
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

@Composable
private fun ThemeCard(
    theme: StudioTheme,
    isSelected: Boolean,
    isCustomized: Boolean = false,
    overrideData: com.example.util.BuiltInPaletteOverride? = null,
    onClick: () -> Unit,
    onCustomizeClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isDarkActive = com.example.ui.theme.LocalIsDarkTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val cardTextColor = MaterialTheme.colorScheme.onSurface
    val cardSubTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardPrimaryAccent = if (isLiquid) colorful.primary else MaterialTheme.colorScheme.primary
    val themePreviewBg = com.example.ui.theme.themedSettingsCardColor()
    val cardReducedMotion = rememberIsReducedMotionEnabled()
    val cardSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()

    val lightColors = remember(theme.id, overrideData) {
        overrideData?.light ?: StudioThemeCatalog.defaultAppearanceFor(theme, isDark = false)
    }
    val darkColors = remember(theme.id, overrideData) {
        overrideData?.dark ?: StudioThemeCatalog.defaultAppearanceFor(theme, isDark = true)
    }
    val displayedPrimary = Color(if (isDarkActive) darkColors.primary else lightColors.primary)
    val displayedSecondary = Color(if (isDarkActive) darkColors.secondary else lightColors.secondary)
    val displayedBgDot = Color(if (isDarkActive) darkColors.background else lightColors.background)

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) cardPrimaryAccent else com.example.ui.theme.themedSettingsBorderColor(),
        animationSpec = ExpressiveMotion.scaledTween(180, cardSpeedScale, cardReducedMotion),
        label = "theme_card_border"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else 1.dp,
        animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, cardSpeedScale, cardReducedMotion),
        label = "theme_card_border_w"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = themePreviewBg,
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 104.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("theme_card_${theme.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(displayedPrimary))
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(displayedSecondary))
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(displayedBgDot)
                            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCustomizeClick()
                            }
                            .testTag("customize_theme_btn_${theme.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = com.example.util.tr("Customize Palette"),
                            tint = cardPrimaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn(ExpressiveMotion.fastSpatial) + scaleIn(animationSpec = ExpressiveMotion.bouncyScale),
                        exit = fadeOut(ExpressiveMotion.fastSpatial) + scaleOut()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = cardPrimaryAccent,
                            modifier = Modifier.size(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = com.example.util.tr("Selected"),
                                    tint = cardPrimaryAccent.bestContrastingForeground(),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = com.example.util.tr(theme.name),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isSelected) cardPrimaryAccent else cardTextColor
                )
                Text(
                    text = if (isCustomized) com.example.util.tr("Customized") else com.example.util.tr(theme.category),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isCustomized) cardPrimaryAccent else cardSubTextColor
                )
            }
        }
    }
}

/**
 * TAB 1: APP SETTINGS (Separate Category)
 * Dedicated exclusively to general application behavior:
 * - In-App Language & Localization
 * - Default Measurement Units (mm, in, pt) & Auto-Save Drafts
 * - Paper Cost & Eco Estimator (Currency & Cost per physical sheet)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppSettingsContent(
    prefs: UserPreferences,
    focusedSection: Int = 0,
    backupStatusMessage: String?,
    backupStatusIsError: Boolean,
    onBackupToFolder: () -> Unit,
    onRestoreFromFolder: () -> Unit,
    onRestoreFromFile: () -> Unit,
    onOpenMetadataSettings: () -> Unit,
    onUpdatePrefs: (UserPreferences) -> Unit,
    hasCurrentProject: Boolean = false,
    onOpenBarCustomizer: (BarCustomizerScope) -> Unit,
    onResetCustomBars: () -> Unit,
    onSave: () -> Unit,
    onResetAppSettings: () -> Unit
) {
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val currentGlowPresetId = LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(currentGlowPresetId) { getMeshGlowPalette(currentGlowPresetId) }
    val liquidTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val liquidSubTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
    val liquidPrimaryAccent = if (isLiquid) activeLiquidPalette.primary else MaterialTheme.colorScheme.primary
    val appSliderInactiveTrack = (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.22f)
    val liquidSurfaceBg = com.example.ui.theme.themedSettingsCardColor()
    val liquidBorderStroke = com.example.ui.theme.themedSettingsBorderColor()
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWideApp = maxWidth >= 560.dp

            val backupRestoreCard: @Composable () -> Unit = {
                SettingsBackupRestoreCard(
                    lastFolderLabel = prefs.lastExternalBackupFolderLabel,
                    backupStatusMessage = backupStatusMessage,
                    backupStatusIsError = backupStatusIsError,
                    onBackupToFolder = onBackupToFolder,
                    onRestoreFromFolder = onRestoreFromFolder,
                    onRestoreFromFile = onRestoreFromFile,
                    accentColor = liquidPrimaryAccent,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    surfaceBg = liquidSurfaceBg,
                    borderStroke = liquidBorderStroke
                )
            }

            val languageCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_localization_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val localContext = LocalContext.current
                        val currentLocaleTag by com.example.util.LocaleHelper.selectedLocaleTag.collectAsStateWithLifecycle()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                SettingsSectionHeader(
                                    icon = Icons.Default.Language,
                                    title = com.example.util.tr("In-App Language"),
                                    subtitle = com.example.util.tr("Changes language inside the app only"),
                                    accentColor = liquidPrimaryAccent,
                                    textColor = liquidTextColor,
                                    subTextColor = liquidSubTextColor
                                )
                            }
                            SettingsValueBadge(
                                text = currentLocaleTag.uppercase(Locale.US),
                                accentColor = liquidPrimaryAccent
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.example.util.LocaleHelper.SUPPORTED_LOCALES.forEach { loc ->
                                val isSelected = currentLocaleTag.equals(loc.tag, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        com.example.util.LocaleHelper.setAppLocale(localContext, loc.tag)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                                    label = {
                                        Text(
                                            text = "${loc.nativeName} (${loc.regionBadge})",
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            val workspaceUnitsCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.SettingsApplications,
                            title = com.example.util.tr("Workspace Behavior & Units"),
                            subtitle = com.example.util.tr("Ruler measurement system & background session persistence"),
                            accentColor = colorful.emerald,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = com.example.util.tr("Default Measurement Unit"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = liquidTextColor
                                )
                                Text(
                                    text = com.example.util.tr("Used across rulers, margins & bleed readouts"),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = liquidSubTextColor
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("mm" to "mm", "in" to "in", "pt" to "pt").forEach { (unit, label) ->
                                    val isSelected = prefs.defaultMeasurementUnit == unit
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onUpdatePrefs(prefs.copy(defaultMeasurementUnit = unit)) },
                                        colors = com.example.ui.theme.themedFilterChipColors(colorful.emerald),
                                        border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.emerald),
                                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = liquidBorderStroke)

                        SettingsSwitchRow(
                            title = com.example.util.tr("Auto-Save Workspace Drafts"),
                            subtitle = com.example.util.tr("Automatically preserve imposition progress when switching apps"),
                            checked = prefs.autoDraftEnabled,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(autoDraftEnabled = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )
                    }
                }
            }

            val customBarsQuickCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.DashboardCustomize,
                            title = com.example.util.tr("Custom Toolbars & UI Scale"),
                            subtitle = com.example.util.tr("Configure pinned Home & Editor bar actions and text size"),
                            accentColor = colorful.cyan,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenBarCustomizer(BarCustomizerScope.HOME) },
                                shape = RoundedCornerShape(10.dp),
                                border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.cyan),
                                colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.cyan),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${com.example.util.tr("Home Bars")} (${prefs.homeTopBarActions.size + prefs.homeBottomBarActions.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            if (hasCurrentProject) {
                                OutlinedButton(
                                    onClick = { onOpenBarCustomizer(BarCustomizerScope.WORKSPACE) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.violet),
                                    colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.violet),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(com.example.util.tr("Edit Canvas"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onResetCustomBars,
                            shape = RoundedCornerShape(10.dp),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.amber),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.amber),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(com.example.util.tr("Reset All Custom Bars to Default"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = liquidBorderStroke)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = com.example.util.tr("UI Text & Control Scale"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = liquidTextColor
                            )
                            SettingsValueBadge(
                                text = "${String.format(Locale.US, "%.2f", prefs.uiFontScale)}×",
                                accentColor = liquidPrimaryAccent
                            )
                        }

                        Slider(
                            value = prefs.uiFontScale.coerceIn(0.5f, 2.5f),
                            onValueChange = { newVal ->
                                val rounded = ((newVal * 20).roundToInt() / 20f).coerceIn(0.5f, 2.5f)
                                onUpdatePrefs(prefs.copy(uiFontScale = rounded))
                            },
                            valueRange = 0.5f..2.5f,
                            steps = 39,
                            colors = SliderDefaults.colors(
                                thumbColor = liquidPrimaryAccent,
                                activeTrackColor = liquidPrimaryAccent,
                                inactiveTrackColor = appSliderInactiveTrack
                            )
                        )
                    }
                }
            }

            val paperCostCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.Eco,
                            title = com.example.util.tr("Paper Cost & Country Currency"),
                            subtitle = com.example.util.tr("Select your country currency & sheet cost for the Print Savings calculator"),
                            accentColor = colorful.emerald,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Text(
                            text = com.example.util.tr("Quick Country Currency Presets"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorful.emerald
                        )

                        var costText by remember(prefs.defaultCurrencySymbol, prefs.defaultCostPerSheet) {
                            mutableStateOf(String.format(Locale.US, "%.2f", prefs.defaultCostPerSheet))
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            UserPreferences.COUNTRY_CURRENCIES.forEach { option ->
                                val isSelected = prefs.defaultCurrencySymbol == option.currencySymbol
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val updated = prefs.copy(
                                            defaultCurrencySymbol = option.currencySymbol,
                                            defaultCostPerSheet = option.defaultSheetCost
                                        )
                                        costText = String.format(Locale.US, "%.2f", option.defaultSheetCost)
                                        onUpdatePrefs(updated)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.emerald),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.emerald),
                                    label = {
                                        Text(
                                            text = "${option.countryCode} (${option.currencySymbol})",
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = prefs.defaultCurrencySymbol,
                                onValueChange = { if (it.length <= 4) onUpdatePrefs(prefs.copy(defaultCurrencySymbol = it)) },
                                label = { Text(com.example.util.tr("Currency")) },
                                singleLine = true,
                                modifier = Modifier.width(108.dp)
                            )

                            OutlinedTextField(
                                value = costText,
                                onValueChange = {
                                    costText = it
                                    it.toFloatOrNull()?.let { valid ->
                                        onUpdatePrefs(prefs.copy(defaultCostPerSheet = valid.coerceAtLeast(0f)))
                                    }
                                },
                                label = { Text(com.example.util.tr("Cost per Physical Sheet")) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            val defaultMetadataLinkCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.Description,
                            title = com.example.util.tr("Default PDF Metadata"),
                            subtitle = com.example.util.tr("Pre-fill Author, Subject & Keywords on newly exported PDFs"),
                            accentColor = colorful.indigo,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )
                        OutlinedButton(
                            onClick = onOpenMetadataSettings,
                            shape = RoundedCornerShape(12.dp),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.indigo),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.indigo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("app_settings_metadata_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(com.example.util.tr("Open PDF Metadata Settings"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }

            when (focusedSection) {
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            languageCard()
                        }
                    }
                }
                2 -> {
                    if (isWideApp) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiveAppUnitsCostPreviewCard(
                                    unit = prefs.defaultMeasurementUnit,
                                    currencySymbol = prefs.defaultCurrencySymbol,
                                    costPerSheet = prefs.defaultCostPerSheet,
                                    autoDraftEnabled = prefs.autoDraftEnabled
                                )
                                workspaceUnitsCard()
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                paperCostCard()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiveAppUnitsCostPreviewCard(
                                    unit = prefs.defaultMeasurementUnit,
                                    currencySymbol = prefs.defaultCurrencySymbol,
                                    costPerSheet = prefs.defaultCostPerSheet,
                                    autoDraftEnabled = prefs.autoDraftEnabled
                                )
                                workspaceUnitsCard()
                                paperCostCard()
                            }
                        }
                    }
                }
                3 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            defaultMetadataLinkCard()
                        }
                    }
                }
                else -> {
                    if (isWideApp) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiveAppUnitsCostPreviewCard(
                                    unit = prefs.defaultMeasurementUnit,
                                    currencySymbol = prefs.defaultCurrencySymbol,
                                    costPerSheet = prefs.defaultCostPerSheet,
                                    autoDraftEnabled = prefs.autoDraftEnabled
                                )
                                backupRestoreCard()
                                languageCard()
                                defaultMetadataLinkCard()
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                workspaceUnitsCard()
                                paperCostCard()
                                customBarsQuickCard()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiveAppUnitsCostPreviewCard(
                                    unit = prefs.defaultMeasurementUnit,
                                    currencySymbol = prefs.defaultCurrencySymbol,
                                    costPerSheet = prefs.defaultCostPerSheet,
                                    autoDraftEnabled = prefs.autoDraftEnabled
                                )
                                backupRestoreCard()
                                languageCard()
                                workspaceUnitsCard()
                                customBarsQuickCard()
                                paperCostCard()
                                defaultMetadataLinkCard()
                            }
                        }
                    }
                }
            }
        }

        // PINNED STICKY BOTTOM BAR FOR APP SETTINGS (only when editing units/drafts/cost)
        if (focusedSection == 0 || focusedSection == 2) {
            Surface(
                color = when {
                    isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.94f) else Color(0xFF0E172A).copy(alpha = 0.94f)
                    isPureWhite -> Color.White
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(1.dp, liquidBorderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetAppSettings,
                        border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.amber),
                        colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.amber),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(com.example.util.tr("Reset"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = onSave,
                        modifier = Modifier
                            .weight(1.4f)
                            .defaultMinSize(minHeight = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = com.example.ui.theme.themedButtonBorder(liquidPrimaryAccent),
                        colors = com.example.ui.theme.themedButtonColors(liquidPrimaryAccent)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(com.example.util.tr("Save Settings"), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

/**
 * TAB 2: IMPOSITION SETTINGS (Separate Category)
 * Dedicated exclusively to PDF imposition & prepress defaults:
 * - Prepress Preset Profiles (1-tap templates)
 * - Default Sheet & Imposition Layout (Grid Mode, Ordering Scheme, Paper Size, Orientation)
 * - Margins, Margin Border & Inter-Page Gutter Spacing
 * - Bleed Width, Safe Zone Margin, CAD Crop Marks & Page Badges
 * - Odd Final Page Fit, Printer Control Slug & Global Watermark Stamp
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImpositionSettingsContent(
    prefs: UserPreferences,
    initialSection: Int = 0,
    focusedSectionOnly: Boolean = false,
    hasCurrentProject: Boolean,
    draftsCount: Int,
    applyToAllDrafts: Boolean,
    applyToCurrentProject: Boolean,
    onUpdatePrefs: (UserPreferences) -> Unit,
    onToggleApplyToAllDrafts: (Boolean) -> Unit,
    onToggleApplyToCurrent: (Boolean) -> Unit,
    onOpenMetadataSettings: () -> Unit,
    onSave: () -> Unit,
    onResetImposition: () -> Unit
) {
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val currentGlowPresetId = LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(currentGlowPresetId) { getMeshGlowPalette(currentGlowPresetId) }
    val liquidTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val liquidSubTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
    val liquidPrimaryAccent = if (isLiquid) activeLiquidPalette.primary else MaterialTheme.colorScheme.primary
    val impositionSliderInactiveTrack = (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.22f)
    val liquidSurfaceBg = com.example.ui.theme.themedSettingsCardColor()
    val liquidBorderStroke = com.example.ui.theme.themedSettingsBorderColor()
    val haptic = LocalHapticFeedback.current

    var activeSectionFilter by remember(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 4)) }
    val sectionFilters = listOf(
        0 to com.example.util.tr("All Imposition"),
        1 to com.example.util.tr("Sheet & Layout"),
        2 to com.example.util.tr("Margins & Gutter"),
        3 to com.example.util.tr("Bleed & Print Marks"),
        4 to com.example.util.tr("Odd Page, Slug & Watermark")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        if (!focusedSectionOnly) {
            // Quick Section Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sectionFilters.forEach { (id, title) ->
                    val isSelected = activeSectionFilter == id
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeSectionFilter = id
                        },
                        colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                        border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                        label = {
                            Text(
                                text = title,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            HorizontalDivider(color = liquidBorderStroke.copy(alpha = 0.55f), thickness = 0.8.dp)
        }

        // Scrollable Imposition Settings Cards
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWideImposition = maxWidth >= 560.dp

            val liveSummaryBanner: @Composable () -> Unit = {
                val liveDefaultConfig = remember(prefs) {
                    prefs.applyToSheetConfig(SheetConfig())
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isLiquid) {
                        Color.White.copy(alpha = if (isLightTone) 0.56f else 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_imposition_live_schematic_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = com.example.util.tr("Live Default Sheet Schematic"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = liquidTextColor
                            )
                            Text(
                                text = "${prefs.defaultPaperSize.name} • ${com.example.util.tr(prefs.defaultOrientation.label)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = liquidPrimaryAccent
                            )
                        }

                        LiveSheetSchematicCanvas(
                            config = liveDefaultConfig,
                            pageCount = 8,
                            accent = liquidPrimaryAccent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SettingsValueBadge(
                                text = com.example.util.tr(prefs.defaultLayoutMode.label),
                                accentColor = colorful.cyan
                            )
                            SettingsValueBadge(
                                text = com.example.util.tr(prefs.defaultImpositionOrder.label),
                                accentColor = colorful.indigo
                            )
                            SettingsValueBadge(
                                text = "M ${prefs.defaultMarginPt.roundToInt()}pt • G ${prefs.defaultSpacingPt.roundToInt()}pt",
                                accentColor = colorful.amber
                            )
                            SettingsValueBadge(
                                text = "Bleed ${String.format(Locale.US, "%.1f", prefs.defaultBleedPt)}pt",
                                accentColor = colorful.magenta
                            )
                        }
                    }
                }
            }

            // CARD 1: PREPRESS PRESET PROFILES & DEFAULT SHEET LAYOUT
            val sheetLayoutCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.AutoAwesome,
                            title = com.example.util.tr("1-Tap Prepress Preset Profiles"),
                            subtitle = com.example.util.tr("Quickly load industry-standard booklet, card, zine & handout defaults"),
                            accentColor = colorful.magenta,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PrepressPresetProfile.BUILTIN_PRESETS.forEach { preset ->
                                val isPresetActive = prefs.defaultLayoutMode == preset.layoutMode &&
                                    prefs.defaultImpositionOrder == preset.impositionOrder &&
                                    prefs.defaultPaperSize == preset.paperSize
                                FilterChip(
                                    selected = isPresetActive,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onUpdatePrefs(
                                            prefs.copy(
                                                defaultLayoutMode = preset.layoutMode,
                                                defaultImpositionOrder = preset.impositionOrder,
                                                defaultPaperSize = preset.paperSize,
                                                defaultMarginPt = preset.marginPt,
                                                defaultSpacingPt = preset.spacingPt,
                                                defaultShowCutLines = preset.showCutLines
                                            )
                                        )
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.magenta),
                                    border = com.example.ui.theme.themedFilterChipBorder(isPresetActive, colorful.magenta),
                                    label = {
                                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                            Text(com.example.util.tr(preset.name), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                            Text(com.example.util.tr(preset.subtitle), fontSize = 10.sp, color = liquidSubTextColor)
                                        }
                                    }
                                )
                            }
                        }

                        HorizontalDivider(color = liquidBorderStroke)

                        SettingsSectionHeader(
                            icon = Icons.Default.GridView,
                            title = com.example.util.tr("Default Sheet & Imposition Layout"),
                            subtitle = com.example.util.tr("Standard N-up grid, folding order, paper size & orientation for new projects"),
                            accentColor = colorful.cyan,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Text(com.example.util.tr("Grid Layout Mode"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorful.cyan)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LayoutMode.entries.forEach { mode ->
                                val isSelected = prefs.defaultLayoutMode == mode
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdatePrefs(prefs.copy(defaultLayoutMode = mode))
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.cyan),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.cyan),
                                    label = { Text(com.example.util.tr(mode.label), fontSize = 11.5.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                                )
                            }
                        }

                        HorizontalDivider(color = liquidBorderStroke)

                        Text(com.example.util.tr("Ordering & Folding Scheme"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorful.indigo)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ImpositionOrder.entries.forEach { order ->
                                val isSelected = prefs.defaultImpositionOrder == order
                                val orderBg by animateColorAsState(
                                    targetValue = if (isSelected) colorful.indigo.copy(alpha = 0.14f) else Color.Transparent,
                                    animationSpec = ExpressiveMotion.effects,
                                    label = "order_scheme_bg_${order.name}"
                                )
                                val orderBorder by animateColorAsState(
                                    targetValue = if (isSelected) colorful.indigo else liquidBorderStroke,
                                    animationSpec = ExpressiveMotion.effects,
                                    label = "order_scheme_border_${order.name}"
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = orderBg,
                                    border = BorderStroke(
                                        if (isSelected) 1.5.dp else 1.dp,
                                        orderBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdatePrefs(prefs.copy(defaultImpositionOrder = order))
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (order) {
                                                ImpositionOrder.BOOKLET -> Icons.AutoMirrored.Filled.MenuBook
                                                ImpositionOrder.CUT_AND_STACK -> Icons.Default.ContentCut
                                                ImpositionOrder.STEP_AND_REPEAT -> Icons.Default.GridView
                                                else -> Icons.Default.Layers
                                            },
                                            contentDescription = null,
                                            tint = if (isSelected) colorful.indigo else liquidSubTextColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(com.example.util.tr(order.label), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = liquidTextColor)
                                            Text(com.example.util.tr(order.description), style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = liquidSubTextColor)
                                        }
                                        AnimatedVisibility(
                                            visible = isSelected,
                                            enter = fadeIn(ExpressiveMotion.fastSpatial) + scaleIn(animationSpec = ExpressiveMotion.bouncyScale),
                                            exit = fadeOut(ExpressiveMotion.fastSpatial) + scaleOut()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = com.example.util.tr("Selected"),
                                                tint = colorful.indigo,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = liquidBorderStroke)

                        Text(com.example.util.tr("Paper Stock & Orientation"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorful.emerald)
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(PaperSize.entries) { size ->
                                val isSelected = prefs.defaultPaperSize == size
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onUpdatePrefs(prefs.copy(defaultPaperSize = size)) },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.emerald),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.emerald),
                                    label = { Text(size.name, fontSize = 11.5.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SheetOrientation.entries.forEach { orient ->
                                val isSelected = prefs.defaultOrientation == orient
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onUpdatePrefs(prefs.copy(defaultOrientation = orient)) },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.emerald),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.emerald),
                                    label = { Text(com.example.util.tr(orient.label), fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // CARD 2: MARGINS & INTER-PAGE GUTTER SPACING
            val marginsGutterCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.SpaceDashboard,
                            title = com.example.util.tr("Sheet Margins & Gutter Spacing"),
                            subtitle = com.example.util.tr("Outer non-printable border & inner spacing between imposed cells"),
                            accentColor = colorful.cyan,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Draw Printable Margin Border"),
                            subtitle = com.example.util.tr("Renders a subtle frame around the printable sheet area"),
                            checked = prefs.defaultDrawMargins,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultDrawMargins = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(com.example.util.tr("Outer Sheet Margin"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = liquidTextColor)
                            SettingsValueBadge("${prefs.defaultMarginPt.roundToInt()} pt", liquidPrimaryAccent)
                        }
                        Slider(
                            value = prefs.defaultMarginPt,
                            onValueChange = { onUpdatePrefs(prefs.copy(defaultMarginPt = it)) },
                            valueRange = 0f..72f,
                            colors = SliderDefaults.colors(
                                thumbColor = liquidPrimaryAccent,
                                activeTrackColor = liquidPrimaryAccent,
                                inactiveTrackColor = impositionSliderInactiveTrack
                            )
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(com.example.util.tr("Inter-Page Gutter Spacing"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = liquidTextColor)
                            SettingsValueBadge("${prefs.defaultSpacingPt.roundToInt()} pt", liquidPrimaryAccent)
                        }
                        Slider(
                            value = prefs.defaultSpacingPt,
                            onValueChange = { onUpdatePrefs(prefs.copy(defaultSpacingPt = it)) },
                            valueRange = 0f..48f,
                            colors = SliderDefaults.colors(
                                thumbColor = liquidPrimaryAccent,
                                activeTrackColor = liquidPrimaryAccent,
                                inactiveTrackColor = impositionSliderInactiveTrack
                            )
                        )
                    }
                }
            }

            // CARD 3: BLEED, SAFE ZONE & PRINT MARKS
            val bleedMarksCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.CropFree,
                            title = com.example.util.tr("Bleed, Safe Zone & Trim Marks"),
                            subtitle = com.example.util.tr("Prepress guillotine cut lines, bleed extension, CAD marks & page badges"),
                            accentColor = colorful.magenta,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Show Guillotine Cut Lines & Crop Marks"),
                            subtitle = com.example.util.tr("Draws trim marks between adjacent cells"),
                            checked = prefs.defaultShowCutLines,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowCutLines = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        AnimatedVisibility(
                            visible = prefs.defaultShowCutLines,
                            enter = expressiveSpringExpand(),
                            exit = expressiveSpringShrink()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = liquidPrimaryAccent.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, liquidBorderStroke),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(com.example.util.tr("CAD Crop Mark Geometry"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = liquidPrimaryAccent)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(com.example.util.tr("Mark Offset from Trim Corner"), style = MaterialTheme.typography.bodySmall, color = liquidTextColor)
                                        SettingsValueBadge("${String.format(Locale.US, "%.1f", prefs.defaultCropMarkOffsetPt)} pt", liquidPrimaryAccent)
                                    }
                                    Slider(
                                        value = prefs.defaultCropMarkOffsetPt.coerceIn(0f, 18f),
                                        onValueChange = { onUpdatePrefs(prefs.copy(defaultCropMarkOffsetPt = it)) },
                                        valueRange = 0f..18f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = liquidPrimaryAccent,
                                            activeTrackColor = liquidPrimaryAccent,
                                            inactiveTrackColor = impositionSliderInactiveTrack
                                        )
                                    )

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(com.example.util.tr("Crop Mark Line Length"), style = MaterialTheme.typography.bodySmall, color = liquidTextColor)
                                        SettingsValueBadge("${String.format(Locale.US, "%.1f", prefs.defaultCropMarkLengthPt)} pt", liquidPrimaryAccent)
                                    }
                                    Slider(
                                        value = prefs.defaultCropMarkLengthPt.coerceIn(4f, 36f),
                                        onValueChange = { onUpdatePrefs(prefs.copy(defaultCropMarkLengthPt = it)) },
                                        valueRange = 4f..36f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = liquidPrimaryAccent,
                                            activeTrackColor = liquidPrimaryAccent,
                                            inactiveTrackColor = impositionSliderInactiveTrack
                                        )
                                    )

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(com.example.util.tr("Hairline Stroke Weight"), style = MaterialTheme.typography.bodySmall, color = liquidTextColor)
                                        SettingsValueBadge("${String.format(Locale.US, "%.2f", prefs.defaultCropMarkWeightPt)} pt", liquidPrimaryAccent)
                                    }
                                    Slider(
                                        value = prefs.defaultCropMarkWeightPt.coerceIn(0.25f, 3.0f),
                                        onValueChange = { onUpdatePrefs(prefs.copy(defaultCropMarkWeightPt = it)) },
                                        valueRange = 0.25f..3.0f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = liquidPrimaryAccent,
                                            activeTrackColor = liquidPrimaryAccent,
                                            inactiveTrackColor = impositionSliderInactiveTrack
                                        )
                                    )
                                }
                            }
                        }

                        SettingsSwitchRow(
                            title = com.example.util.tr("Show Bleed Guides"),
                            subtitle = com.example.util.tr("Displays magenta outer bleed boundary"),
                            checked = prefs.defaultShowBleedGuide,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowBleedGuide = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(com.example.util.tr("Bleed Extension Width"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = liquidTextColor)
                            SettingsValueBadge("${String.format(Locale.US, "%.1f", prefs.defaultBleedPt)} pt", liquidPrimaryAccent)
                        }
                        Slider(
                            value = prefs.defaultBleedPt.coerceIn(0f, 24f),
                            onValueChange = { onUpdatePrefs(prefs.copy(defaultBleedPt = it)) },
                            valueRange = 0f..24f,
                            colors = SliderDefaults.colors(
                                thumbColor = liquidPrimaryAccent,
                                activeTrackColor = liquidPrimaryAccent,
                                inactiveTrackColor = impositionSliderInactiveTrack
                            )
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Show Safe Zone Overlay"),
                            subtitle = com.example.util.tr("Highlights inner printable safe margin"),
                            checked = prefs.defaultShowSafeZoneGuide,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowSafeZoneGuide = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(com.example.util.tr("Inner Safe Zone Margin"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = liquidTextColor)
                            SettingsValueBadge("${String.format(Locale.US, "%.1f", prefs.defaultSafeMarginPt)} pt", liquidPrimaryAccent)
                        }
                        Slider(
                            value = prefs.defaultSafeMarginPt.coerceIn(0f, 36f),
                            onValueChange = { onUpdatePrefs(prefs.copy(defaultSafeMarginPt = it)) },
                            valueRange = 0f..36f,
                            colors = SliderDefaults.colors(
                                thumbColor = liquidPrimaryAccent,
                                activeTrackColor = liquidPrimaryAccent,
                                inactiveTrackColor = impositionSliderInactiveTrack
                            )
                        )

                        HorizontalDivider(color = liquidBorderStroke)

                        SettingsSwitchRow(
                            title = com.example.util.tr("Stamp Sheet Page Numbers"),
                            subtitle = com.example.util.tr("Print sheet folio numbers in the bottom margin"),
                            checked = prefs.defaultShowSheetPageNumbers,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowSheetPageNumbers = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Show Source Page Number Badges"),
                            subtitle = com.example.util.tr("Display source page index on workspace preview cells"),
                            checked = prefs.defaultShowOriginalBadge,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowOriginalBadge = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )
                    }
                }
            }

            // CARD 4: ODD FINAL PAGE FIT, PRINTER SLUG & WATERMARK STAMP
            val oddSlugWatermarkCard: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.AspectRatio,
                            title = com.example.util.tr("Odd Final Page, Slug & Watermark"),
                            subtitle = com.example.util.tr("Leftover final page cell expansion, job metadata slug & global watermark"),
                            accentColor = colorful.amber,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Expand Final Odd Page to Empty Space"),
                            subtitle = com.example.util.tr("Stretches a leftover final page across remaining cells"),
                            checked = prefs.defaultExpandOddFinalPage,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultExpandOddFinalPage = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor,
                            switchTestTag = "switch_expand_odd_page"
                        )

                        AnimatedVisibility(
                            visible = prefs.defaultExpandOddFinalPage,
                            enter = expressiveSpringExpand(),
                            exit = expressiveSpringShrink()
                        ) {
                            SettingsSwitchRow(
                                title = com.example.util.tr("Auto-Rotate Expanded Final Page (90°)"),
                                subtitle = com.example.util.tr("Rotates the leftover page to maximize aspect fit"),
                                checked = prefs.defaultRotateExpandedOddPage,
                                onCheckedChange = { onUpdatePrefs(prefs.copy(defaultRotateExpandedOddPage = it)) },
                                textColor = liquidTextColor,
                                subTextColor = liquidSubTextColor,
                                switchTestTag = "switch_rotate_odd_page"
                            )
                        }

                        HorizontalDivider(color = liquidBorderStroke)

                        SettingsSwitchRow(
                            title = com.example.util.tr("Print Job Control Slug"),
                            subtitle = com.example.util.tr("Stamp job metadata & timestamp in outer trim margin"),
                            checked = prefs.defaultShowPrinterSlug,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowPrinterSlug = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        HorizontalDivider(color = liquidBorderStroke)

                        Text(
                            text = com.example.util.tr("Default Sheet Watermark Stamp"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = liquidTextColor
                        )
                        OutlinedTextField(
                            value = prefs.defaultWatermarkText,
                            onValueChange = { onUpdatePrefs(prefs.copy(defaultWatermarkText = it.take(48))) },
                            label = { Text(com.example.util.tr("Watermark Text (leave empty for none)")) },
                            placeholder = { Text(com.example.util.tr("e.g. DRAFT, CONFIDENTIAL, PROOF")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        AnimatedVisibility(
                            visible = prefs.defaultWatermarkText.isNotBlank(),
                            enter = expressiveSpringExpand(),
                            exit = expressiveSpringShrink()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    WatermarkPosition.entries.forEach { pos ->
                                        val isPosSelected = prefs.defaultWatermarkPosition == pos
                                        FilterChip(
                                            selected = isPosSelected,
                                            onClick = { onUpdatePrefs(prefs.copy(defaultWatermarkPosition = pos)) },
                                            colors = com.example.ui.theme.themedFilterChipColors(colorful.amber),
                                            border = com.example.ui.theme.themedFilterChipBorder(isPosSelected, colorful.amber),
                                            label = { Text(com.example.util.tr(pos.label), fontSize = 11.sp) }
                                        )
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(com.example.util.tr("Watermark Opacity"), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = liquidTextColor)
                                    SettingsValueBadge("${(prefs.defaultWatermarkOpacity * 100).roundToInt()}%", liquidPrimaryAccent)
                                }
                                Slider(
                                    value = prefs.defaultWatermarkOpacity.coerceIn(0.05f, 0.80f),
                                    onValueChange = { onUpdatePrefs(prefs.copy(defaultWatermarkOpacity = it)) },
                                    valueRange = 0.05f..0.80f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = liquidPrimaryAccent,
                                        activeTrackColor = liquidPrimaryAccent,
                                        inactiveTrackColor = impositionSliderInactiveTrack
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = liquidBorderStroke)

                        SettingsSectionHeader(
                            icon = Icons.Default.Description,
                            title = com.example.util.tr("PDF Document Metadata (Title, Author, Keywords)"),
                            subtitle = if (prefs.defaultPdfAuthor.isNotBlank() || prefs.defaultPdfKeywords.isNotBlank()) {
                                "${com.example.util.tr("Author")}: ${prefs.defaultPdfAuthor.ifBlank { "—" }} • ${com.example.util.tr("Keywords")}: ${prefs.defaultPdfKeywords.ifBlank { "—" }}"
                            } else {
                                com.example.util.tr("Define Title, Author, Subject & Keywords embedded into generated PDFs")
                            },
                            accentColor = colorful.indigo,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Button(
                            onClick = onOpenMetadataSettings,
                            shape = RoundedCornerShape(12.dp),
                            border = com.example.ui.theme.themedButtonBorder(colorful.indigo),
                            colors = com.example.ui.theme.themedButtonColors(colorful.indigo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_open_metadata_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(com.example.util.tr("Configure PDF Metadata Settings"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            val impReducedMotion = rememberIsReducedMotionEnabled()
            val impSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
            AnimatedContent(
                targetState = activeSectionFilter,
                transitionSpec = {
                    if (impReducedMotion || impSpeedScale <= 0f) {
                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    } else {
                        (fadeIn(ExpressiveMotion.scaledTween(170, impSpeedScale, false)) +
                            scaleIn(initialScale = 0.98f, animationSpec = ExpressiveMotion.scaledSpring(0.62f, 520f, impSpeedScale, false))) togetherWith
                            fadeOut(ExpressiveMotion.scaledTween(120, impSpeedScale, false))
                    }
                },
                modifier = Modifier.fillMaxSize(),
                label = "imposition_section_transition"
            ) { section ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (!isWideImposition) Modifier.widthIn(max = 680.dp) else Modifier),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        liveSummaryBanner()
                        when (section) {
                            0 -> {
                                if (isWideImposition) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            sheetLayoutCard()
                                            marginsGutterCard()
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            bleedMarksCard()
                                            oddSlugWatermarkCard()
                                        }
                                    }
                                } else {
                                    sheetLayoutCard()
                                    marginsGutterCard()
                                    bleedMarksCard()
                                    oddSlugWatermarkCard()
                                }
                            }
                            1 -> sheetLayoutCard()
                            2 -> marginsGutterCard()
                            3 -> bleedMarksCard()
                            4 -> oddSlugWatermarkCard()
                        }
                    }
                }
            }
        }

        // PINNED STICKY BOTTOM BAR FOR IMPOSITION SETTINGS
        Surface(
            color = when {
                isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.94f) else Color(0xFF0E172A).copy(alpha = 0.94f)
                isPureWhite -> Color.White
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = BorderStroke(1.dp, liquidBorderStroke),
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWideFooter = maxWidth >= 500.dp

                val applyScopeRow: @Composable (Modifier) -> Unit = { scopeModifier ->
                    Row(
                        modifier = scopeModifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = com.example.util.tr("Also apply to:"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = liquidSubTextColor
                        )
                        if (hasCurrentProject) {
                            FilterChip(
                                selected = applyToCurrentProject,
                                onClick = { onToggleApplyToCurrent(!applyToCurrentProject) },
                                colors = com.example.ui.theme.themedFilterChipColors(colorful.cyan),
                                border = com.example.ui.theme.themedFilterChipBorder(applyToCurrentProject, colorful.cyan),
                                label = { Text(com.example.util.tr("Active Workspace"), fontSize = 11.sp) },
                                leadingIcon = if (applyToCurrentProject) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                        if (draftsCount > 0) {
                            FilterChip(
                                selected = applyToAllDrafts,
                                onClick = { onToggleApplyToAllDrafts(!applyToAllDrafts) },
                                colors = com.example.ui.theme.themedFilterChipColors(colorful.emerald),
                                border = com.example.ui.theme.themedFilterChipBorder(applyToAllDrafts, colorful.emerald),
                                label = { Text("${com.example.util.tr("All")} $draftsCount ${com.example.util.tr("Saved Drafts")}", fontSize = 11.sp) },
                                leadingIcon = if (applyToAllDrafts) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                    }
                }

                if (isWideFooter) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasCurrentProject || draftsCount > 0) {
                            applyScopeRow(Modifier.weight(1f))
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        OutlinedButton(
                            onClick = onResetImposition,
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.amber),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.amber),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(com.example.util.tr("Reset Imposition"), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }

                        Button(
                            onClick = onSave,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = com.example.ui.theme.themedButtonBorder(liquidPrimaryAccent),
                            colors = com.example.ui.theme.themedButtonColors(liquidPrimaryAccent)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(com.example.util.tr("Save Imposition"), fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasCurrentProject || draftsCount > 0) {
                            applyScopeRow(Modifier.fillMaxWidth())
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onResetImposition,
                                border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.amber),
                                colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.amber),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(com.example.util.tr("Reset Imposition"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            Button(
                                onClick = onSave,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .defaultMinSize(minHeight = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = com.example.ui.theme.themedButtonBorder(liquidPrimaryAccent),
                                colors = com.example.ui.theme.themedButtonColors(liquidPrimaryAccent)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(com.example.util.tr("Save Imposition"), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsValueBadge(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accentColor.copy(alpha = 0.14f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = textColor)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = subTextColor)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textColor: Color,
    subTextColor: Color,
    switchTestTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = textColor)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = subTextColor)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}

/**
 * TAB 4: ABOUT, UPDATES, DOCUMENTATION & SHORTCUTS
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutAndShortcutsContent(
    focusedSection: Int = 0,
    onReplayWorkspaceTutorial: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isLargeText = LocalDensity.current.fontScale >= 1.25f
    var showDocumentationSheet by remember { mutableStateOf(false) }
    var docInitialTab by remember { mutableIntStateOf(0) }
    var showUpdaterDialog by remember { mutableStateOf(false) }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var showInteractiveTutorial by remember { mutableStateOf(false) }

    val activeChannel = remember(showUpdaterDialog) {
        InAppUpdaterManager.getSelectedChannel(context)
    }

    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val currentGlowPresetId = LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(currentGlowPresetId) { getMeshGlowPalette(currentGlowPresetId) }
    val liquidTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val liquidSubTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
    val liquidPrimaryAccent = if (isLiquid) activeLiquidPalette.primary else MaterialTheme.colorScheme.primary
    val cardBg = com.example.ui.theme.themedSettingsCardColor()
    val cardBorder = com.example.ui.theme.themedSettingsBorderColor()
    val aboutReducedMotion = rememberIsReducedMotionEnabled()
    val aboutSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()

    var showShortcuts by remember { mutableStateOf(false) }

    val shortcutChevronRotation by animateFloatAsState(
        targetValue = if (showShortcuts) 180f else 0f,
        animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, aboutSpeedScale, aboutReducedMotion),
        label = "shortcuts_chevron_rotation"
    )

    val heroIdentityCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isLiquid || isPureWhite) cardBg else MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, if (isLiquid || isPureWhite) liquidPrimaryAccent.copy(alpha = 0.45f) else Color.Transparent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PageWeaverBrandIcon(
                        size = 52.dp,
                        cornerRadius = 16.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = com.example.util.tr("ImposePrint Studio"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isLiquid || isPureWhite) liquidTextColor else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = com.example.util.tr("Multi-Format Imposition & Prepress Engine"),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLiquid || isPureWhite) liquidSubTextColor else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = liquidPrimaryAccent.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, colorful.cyan.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorful.cyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colorful.emerald.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = com.example.util.tr("AI-Generated • Google AI Studio"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorful.emerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colorful.violet.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, colorful.violet.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = com.example.util.tr("100% On-Device"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorful.violet,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = com.example.util.tr("Developed through AI via Google AI Studio from human-provided prompts. Not manually hand-coded; correctness and security are not guaranteed."),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLiquid || isPureWhite) liquidSubTextColor else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    lineHeight = 17.sp
                )
            }
        }
    }

    val updaterCenterCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val updateTitleBlock: @Composable (Modifier) -> Unit = { titleModifier ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = titleModifier
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorful.emerald.copy(alpha = 0.14f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = colorful.emerald,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = com.example.util.tr("Software Update Center"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = liquidTextColor
                            )
                            Text(
                                text = if (activeChannel == UpdateChannel.BETA) {
                                    com.example.util.tr("Active Channel: Beta / Pre-release")
                                } else {
                                    com.example.util.tr("Active Channel: Stable Build (Default)")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (activeChannel == UpdateChannel.BETA) colorful.amber else colorful.emerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                val checkUpdatesButton: @Composable (Modifier) -> Unit = { btnModifier ->
                    Button(
                        onClick = { showUpdaterDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        border = com.example.ui.theme.themedButtonBorder(colorful.emerald),
                        colors = com.example.ui.theme.themedButtonColors(colorful.emerald),
                        modifier = btnModifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("about_check_updates_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = com.example.util.tr("Check Updates"),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isLargeText) {
                    updateTitleBlock(Modifier.fillMaxWidth())
                    checkUpdatesButton(Modifier.fillMaxWidth())
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        updateTitleBlock(Modifier.weight(1f))
                        checkUpdatesButton(Modifier)
                    }
                }
            }
        }
    }

    val quickLaunchRow: @Composable () -> Unit = {
        if (isLargeText) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickSystemTile(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = com.example.util.tr("User Guide"),
                    subtitle = com.example.util.tr("Manual & Tips"),
                    onClick = {
                        docInitialTab = 0
                        showDocumentationSheet = true
                    },
                    accentColor = colorful.cyan,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    isHorizontal = true,
                    modifier = Modifier.fillMaxWidth()
                )
                QuickSystemTile(
                    icon = Icons.Default.NewReleases,
                    title = com.example.util.tr("What's New"),
                    subtitle = "${InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY} & ${com.example.util.tr("Commits")}",
                    onClick = { showWhatsNewDialog = true },
                    accentColor = colorful.amber,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    isHorizontal = true,
                    modifier = Modifier.fillMaxWidth()
                )
                QuickSystemTile(
                    icon = Icons.Default.Gavel,
                    title = com.example.util.tr("Legal & Security"),
                    subtitle = com.example.util.tr("AI Disclosure & Notices"),
                    onClick = {
                        docInitialTab = 1
                        showDocumentationSheet = true
                    },
                    accentColor = colorful.violet,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    isHorizontal = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickSystemTile(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = com.example.util.tr("User Guide"),
                    subtitle = com.example.util.tr("Manual & Tips"),
                    onClick = {
                        docInitialTab = 0
                        showDocumentationSheet = true
                    },
                    accentColor = colorful.cyan,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    modifier = Modifier.weight(1f)
                )
                QuickSystemTile(
                    icon = Icons.Default.NewReleases,
                    title = com.example.util.tr("What's New"),
                    subtitle = "${InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY} & ${com.example.util.tr("Commits")}",
                    onClick = { showWhatsNewDialog = true },
                    accentColor = colorful.amber,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    modifier = Modifier.weight(1f)
                )
                QuickSystemTile(
                    icon = Icons.Default.Gavel,
                    title = com.example.util.tr("Legal & Security"),
                    subtitle = com.example.util.tr("AI Disclosure & Notices"),
                    onClick = {
                        docInitialTab = 1
                        showDocumentationSheet = true
                    },
                    accentColor = colorful.violet,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    val shortcutsCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showShortcuts = !showShortcuts }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SettingsSectionHeader(
                            icon = Icons.Default.Keyboard,
                            title = com.example.util.tr("Hardware Keyboard Shortcuts"),
                            subtitle = com.example.util.tr("Tablet, Chromebook & desktop keyboard bindings"),
                            accentColor = colorful.magenta,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colorful.magenta.copy(alpha = 0.14f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = com.example.util.tr(if (showShortcuts) "Hide Shortcuts" else "Show All Shortcuts"),
                                tint = colorful.magenta,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(shortcutChevronRotation)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showShortcuts,
                    enter = expressiveSpringExpand(),
                    exit = expressiveSpringShrink()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        HorizontalDivider(color = cardBorder.copy(alpha = 0.6f))
                        val shortcuts = listOf(
                            "Ctrl + Z / Ctrl + Y" to com.example.util.tr("Undo / Redo Workspace Change"),
                            "Ctrl + P / Ctrl + E" to com.example.util.tr("Export & Print Imposed PDF"),
                            "Ctrl + F" to com.example.util.tr("Search & Jump to Page"),
                            "Ctrl + A" to com.example.util.tr("Select All Pages in Batch Mode"),
                            "R / L" to com.example.util.tr("Rotate Selected Pages +90° / -90°"),
                            "Delete / Backspace" to com.example.util.tr("Remove Selected Pages"),
                            "Ctrl + ," to com.example.util.tr("Open Studio Settings")
                        )
                        shortcuts.forEach { (keys, action) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(action, style = MaterialTheme.typography.bodySmall, color = liquidTextColor, modifier = Modifier.weight(1f).padding(end = 8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colorful.magenta.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = keys,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = colorful.magenta,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val interactiveTutorialCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val tutorialTitleBlock: @Composable (Modifier) -> Unit = { titleModifier ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = titleModifier
                    ) {
                        WeaveyAvatar(
                            mood = WeaveyMood.HELLO,
                            size = 48.dp,
                            interactive = false
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = com.example.util.tr("Interactive Guide with Impo"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = liquidTextColor
                            )
                            Text(
                                text = com.example.util.tr("Replay the 8-step app guide with Impo or run the live Sample workspace tour"),
                                style = MaterialTheme.typography.bodySmall,
                                color = liquidSubTextColor
                            )
                        }
                    }
                }

                val replayTutorialButton: @Composable (Modifier) -> Unit = { btnModifier ->
                    Button(
                        onClick = { showInteractiveTutorial = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        border = com.example.ui.theme.themedButtonBorder(colorful.violet),
                        colors = com.example.ui.theme.themedButtonColors(colorful.violet),
                        modifier = btnModifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("about_replay_tutorial_button")
                    ) {
                        Text(
                            text = com.example.util.tr("Replay App Guide"),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val replayWorkspaceButton: @Composable (Modifier) -> Unit = { btnModifier ->
                    OutlinedButton(
                        onClick = { onReplayWorkspaceTutorial?.invoke() },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        border = BorderStroke(1.2.dp, colorful.emerald),
                        modifier = btnModifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("about_replay_workspace_tour_button")
                    ) {
                        Text(
                            text = com.example.util.tr("Workspace Tour (Sample)"),
                            fontWeight = FontWeight.Bold,
                            color = colorful.emerald,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                tutorialTitleBlock(Modifier.fillMaxWidth())
                if (isLargeText || onReplayWorkspaceTutorial == null) {
                    replayTutorialButton(Modifier.fillMaxWidth())
                    if (onReplayWorkspaceTutorial != null) {
                        replayWorkspaceButton(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        replayTutorialButton(Modifier.weight(1f))
                        replayWorkspaceButton(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideAbout = maxWidth >= 560.dp
        when (focusedSection) {
            1 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        heroIdentityCard()
                        updaterCenterCard()
                    }
                }
            }
            2 -> {
                if (isWideAbout) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            heroIdentityCard()
                            interactiveTutorialCard()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            quickLaunchRow()
                            shortcutsCard()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            heroIdentityCard()
                            interactiveTutorialCard()
                            quickLaunchRow()
                            shortcutsCard()
                        }
                    }
                }
            }
            else -> {
                if (isWideAbout) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            heroIdentityCard()
                            updaterCenterCard()
                            interactiveTutorialCard()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            quickLaunchRow()
                            shortcutsCard()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            heroIdentityCard()
                            updaterCenterCard()
                            interactiveTutorialCard()
                            quickLaunchRow()
                            shortcutsCard()
                        }
                    }
                }
            }
        }
    }

    if (showDocumentationSheet) {
        AppDocumentationDialog(
            initialTab = docInitialTab,
            onDismiss = { showDocumentationSheet = false }
        )
    }

    if (showUpdaterDialog) {
        InAppUpdateDialog(
            onDismiss = { showUpdaterDialog = false }
        )
    }

    if (showWhatsNewDialog) {
        WhatsNewDialog(
            onDismiss = { showWhatsNewDialog = false }
        )
    }

    if (showInteractiveTutorial) {
        OnboardingTutorialDialog(
            isFirstBoot = false,
            useInlineOverlay = false,
            onLoadSampleAndFinish = if (onReplayWorkspaceTutorial != null) {
                {
                    showInteractiveTutorial = false
                    onReplayWorkspaceTutorial.invoke()
                }
            } else null,
            onDismiss = { showInteractiveTutorial = false }
        )
    }
}

@Composable
private fun QuickSystemTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color,
    bgColor: Color,
    borderColor: Color,
    isHorizontal: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tileInteraction = remember { MutableInteractionSource() }
    val isPressed by tileInteraction.collectIsPressedAsState()
    val tileScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "quick_system_tile_scale"
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .scale(tileScale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = tileInteraction,
                indication = ripple(),
                onClick = onClick
            )
    ) {
        if (isHorizontal) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(20.dp))
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(19.dp))
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subTextColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}



// DraftPreferencesDialog moved to DraftPreferencesFullScreenDialog.kt;
// Backup helpers and SettingsBackupRestoreCard moved to StudioSettingsBackupAndLabs.kt.
