package com.example.ui.components

import com.example.ui.theme.bestContrastingForeground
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
        subtitle = "Ambient backdrops & geometric patterns",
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
    currentThemeMode: AppThemeMode = AppThemeMode.NORDIC_SLATE,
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
                }.onFailure { com.example.util.AppLogger.d("StudioSettingsDialog", "Operation failed", it) }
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
                        runCatching { context.contentResolver.takePersistableUriPermission(treeUri, flags) }.onFailure { com.example.util.AppLogger.d("StudioSettingsDialog", "Operation failed", it) }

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
                    }.onFailure { com.example.util.AppLogger.d("StudioSettingsDialog", "Operation failed", it) }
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
                        runCatching { context.contentResolver.takePersistableUriPermission(treeUri, flags) }.onFailure { com.example.util.AppLogger.d("StudioSettingsDialog", "Operation failed", it) }

                        val candidates = findBackupJsonFilesInFolder(context, treeUri)
                        val folderLabel = DocumentsContract.getTreeDocumentId(treeUri)
                            .substringAfterLast(':')
                            .ifBlank { "Selected folder" }
                        folderLabel to candidates
                    }.onFailure { com.example.util.AppLogger.d("StudioSettingsDialog", "Operation failed", it) }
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

    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val isM3BlurActive = com.example.ui.theme.LocalMaterialBlurEnabled.current
    val dialogSurfaceColor = when {
        isM3BlurActive -> com.example.ui.theme.themedFloatingGlassTintColor(MaterialTheme.colorScheme.surface, isFloatingBar = false)
        isPureWhite -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surface
    }
    val dialogBorderColor = when {
        isPureWhite -> MaterialTheme.colorScheme.outlineVariant
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val primaryAccent = MaterialTheme.colorScheme.primary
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
    val isLightTone = com.example.ui.theme.LocalIsLightCanvasTone.current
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
                            ((slideInHorizontally(
                                animationSpec = ExpressiveMotion.scaledSpring(0.88f, 680f, speedScale, false)
                            ) { dir * it / 10 } +
                                fadeIn(animationSpec = ExpressiveMotion.scaledTween(130, speedScale, false))) togetherWith (
                                slideOutHorizontally(
                                    animationSpec = ExpressiveMotion.scaledTween(120, speedScale, false)
                                ) { -dir * it / 10 } +
                                    fadeOut(animationSpec = ExpressiveMotion.scaledTween(105, speedScale, false))
                                )).apply {
                                targetContentZIndex = if (dir > 0) 1f else -1f
                            } using androidx.compose.animation.SizeTransform(clip = true)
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
                                    onSelectThemeMode(mode)
                                    onSelectThemeId(mode.themeId)
                                },
                                onSelectThemeId = { id ->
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
                    colorful.sky,     // Appearance
                    colorful.emerald, // General
                    colorful.amber,   // Prepress
                    colorful.rose,    // System
                    colorful.indigo   // About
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
                            searchKeywords = "theme dark light blur material you brightness appearance customisation"
                        ),
                        StudioSettingsCategorySummary(
                            index = SettingsSubpart.BACKGROUND_INFOGRAPHICS.id,
                            title = SettingsSubpart.BACKGROUND_INFOGRAPHICS.title,
                            currentSummary = if (backgroundInfographicConfig.hasRenderablePattern) {
                                "${backgroundInfographicConfig.style.shortLabel} • Active"
                            } else {
                                "Off"
                            },
                            subtitle = SettingsSubpart.BACKGROUND_INFOGRAPHICS.subtitle,
                            icon = SettingsSubpart.BACKGROUND_INFOGRAPHICS.icon,
                            accent = Color(0xFF2DD4BF),
                            secondaryAccent = Color(0xFF0D9488),
                            groupId = "appearance",
                            groupTitle = "Appearance",
                            searchKeywords = "background infographic wallpaper circles rings mesh grid particles snow space lava lamp ambient motion"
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
                                                    .minimumInteractiveComponentSize()
                                                    .size(38.dp)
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
                                    border = if (isM3BlurActive) BorderStroke(1.1.dp, specularRim) else BorderStroke(1.dp, dialogBorderColor.copy(alpha = 0.5f)),
                                    shadowElevation = if (isM3BlurActive) 0.dp else 2.dp,
                                    modifier = Modifier.fillMaxSize()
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
                    val portraitNavKey: Any = activeDetailSubpart
                        ?: activeGroupId?.let { "group_$it" }
                        ?: "main_hub"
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
                                ((slideInHorizontally(
                                    ExpressiveMotion.scaledSpring(0.88f, 700f, speedScale, false)
                                ) { dir * it / 5 } +
                                    scaleIn(
                                        initialScale = 0.97f,
                                        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 720f, speedScale, false)
                                    ) +
                                    fadeIn(ExpressiveMotion.scaledTween(130, speedScale, false))) togetherWith (
                                    slideOutHorizontally(
                                        ExpressiveMotion.scaledTween(125, speedScale, false)
                                    ) { -dir * it / 7 } +
                                        scaleOut(
                                            targetScale = 0.98f,
                                            animationSpec = ExpressiveMotion.scaledTween(105, speedScale, false)
                                        ) +
                                        fadeOut(ExpressiveMotion.scaledTween(95, speedScale, false))
                                    )).apply {
                                    targetContentZIndex = if (forward) 1f else -1f
                                } using androidx.compose.animation.SizeTransform(clip = true)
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
