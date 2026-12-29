package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.toArgbLong
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PaginationStyle
import com.example.model.PaperSize
import com.example.model.PrepressPresetProfile
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import com.example.model.WatermarkPosition
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.util.tr
import kotlin.math.roundToInt

private const val PT_PER_MM = 2.83465f

/**
 * Direct full-screen control domains launched directly from main workspace buttons.
 */
enum class WorkspaceRuleTab(
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val icon: ImageVector
) {
    MARGINS(
        title = "Margins & Gutter Control",
        shortLabel = "Margins",
        subtitle = "Outer sheet margins, inter-page gutter spacing & safe-zone guides",
        icon = Icons.Default.Tune
    ),
    BLEED_MARKS(
        title = "Bleed & Print Marks",
        shortLabel = "Bleed & Marks",
        subtitle = "Trim marks, bleed depth, creep compensation & duplex offset",
        icon = Icons.Default.Straighten
    ),
    PAPER_LAYOUT(
        title = "Paper & Sheet Rules",
        shortLabel = "Paper & Rules",
        subtitle = "Paper stock, orientation, odd-page handling & prepress profiles",
        icon = Icons.Default.GridView
    ),
    PAGINATION_STAMPS(
        title = "Pagination & Watermarks",
        shortLabel = "Stamps",
        subtitle = "Page numbering, watermarks, badges & Bates numbering",
        icon = Icons.Default.Description
    ),
    IMPOSITION_DEFAULTS(
        title = "Imposition Defaults",
        shortLabel = "Defaults",
        subtitle = "Global grid, folding, paper, margins, bleed, marks & watermark defaults",
        icon = Icons.Default.DisplaySettings
    )
}

/**
 * Pure helper functions for resetting specific rule domains on a live [SheetConfig]
 * or resetting global imposition defaults on [UserPreferences].
 * Kept top-level for clean JVM unit testability.
 */
object WorkspaceRuleOperations {
    fun resetMargins(config: SheetConfig): SheetConfig = config.copy(
        drawMargins = false,
        marginPt = 0f,
        spacingPt = 0f,
        safeMarginPt = 0f,
        showSafeZoneGuide = false
    )

    fun applyMarginPresetMm(config: SheetConfig, marginMm: Float): SheetConfig = config.copy(
        drawMargins = marginMm > 0.05f,
        marginPt = (marginMm * PT_PER_MM).coerceIn(0f, 120f)
    )

    fun applyGutterPresetMm(config: SheetConfig, gutterMm: Float): SheetConfig = config.copy(
        spacingPt = (gutterMm * PT_PER_MM).coerceIn(0f, 96f)
    )

    fun resetBleedAndMarks(config: SheetConfig): SheetConfig = config.copy(
        showCutLines = false,
        bleedPt = 0f,
        showBleedGuide = false,
        cropMarkOffsetPt = 4f,
        cropMarkLengthPt = 12f,
        cropMarkWeightPt = 0.75f,
        showPrinterSlug = false,
        creepPt = 0f,
        duplexBackOffsetXMm = 0f,
        duplexBackOffsetYMm = 0f,
        cmykSimulationMode = false
    )

    fun resetImpositionDefaults(prefs: UserPreferences): UserPreferences {
        val def = UserPreferences.DEFAULT
        return prefs.copy(
            defaultLayoutMode = def.defaultLayoutMode,
            defaultImpositionOrder = def.defaultImpositionOrder,
            defaultPaperSize = def.defaultPaperSize,
            defaultOrientation = def.defaultOrientation,
            defaultDrawMargins = def.defaultDrawMargins,
            defaultMarginPt = def.defaultMarginPt,
            defaultSpacingPt = def.defaultSpacingPt,
            defaultShowCutLines = def.defaultShowCutLines,
            defaultShowSheetPageNumbers = def.defaultShowSheetPageNumbers,
            defaultShowOriginalBadge = def.defaultShowOriginalBadge,
            defaultExpandOddFinalPage = def.defaultExpandOddFinalPage,
            defaultRotateExpandedOddPage = def.defaultRotateExpandedOddPage,
            defaultBleedPt = def.defaultBleedPt,
            defaultSafeMarginPt = def.defaultSafeMarginPt,
            defaultShowSafeZoneGuide = def.defaultShowSafeZoneGuide,
            defaultShowBleedGuide = def.defaultShowBleedGuide,
            defaultCropMarkOffsetPt = def.defaultCropMarkOffsetPt,
            defaultCropMarkLengthPt = def.defaultCropMarkLengthPt,
            defaultCropMarkWeightPt = def.defaultCropMarkWeightPt,
            defaultShowPrinterSlug = def.defaultShowPrinterSlug,
            defaultWatermarkText = def.defaultWatermarkText,
            defaultWatermarkPosition = def.defaultWatermarkPosition,
            defaultWatermarkOpacity = def.defaultWatermarkOpacity
        )
    }
}

/**
 * Full-Screen Direct Workspace Rule Control Studio.
 * Opens edge-to-edge directly to the control system matching whichever workspace button was tapped
 * (e.g., Margins -> MARGINS, Bleed -> BLEED_MARKS, Paper -> PAPER_LAYOUT).
 */
@Composable
fun WorkspaceRuleControlStudio(
    initialTab: WorkspaceRuleTab,
    config: SheetConfig,
    pageCount: Int,
    onUpdateConfig: (SheetConfig) -> Unit,
    userPreferences: UserPreferences = UserPreferences.DEFAULT,
    draftsCount: Int = 0,
    onSaveUserPreferences: ((UserPreferences, Boolean, Boolean) -> Unit)? = null,
    onOpenMetadataSettings: (() -> Unit)? = null,
    onOpenGlobalSettings: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var editedPrefs by remember(userPreferences) { mutableStateOf(userPreferences) }
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.76f) else MaterialTheme.colorScheme.onSurfaceVariant
    val accent = when (activeTab) {
        WorkspaceRuleTab.MARGINS -> colorful.violet
        WorkspaceRuleTab.BLEED_MARKS -> colorful.rose
        WorkspaceRuleTab.PAPER_LAYOUT -> colorful.cyan
        WorkspaceRuleTab.PAGINATION_STAMPS -> colorful.amber
        WorkspaceRuleTab.IMPOSITION_DEFAULTS -> colorful.emerald
    }
    val livePreviewConfig = remember(activeTab, config, editedPrefs) {
        if (activeTab == WorkspaceRuleTab.IMPOSITION_DEFAULTS) {
            editedPrefs.applyToSheetConfig(SheetConfig())
        } else {
            config
        }
    }

    FullScreenStudioDialog(onDismissRequest = onDismiss) { dismissAnimated ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .testTag("workspace_rule_control_studio")
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 480.dp

            Column(modifier = Modifier.fillMaxSize()) {
                FullScreenStudioTopBar(
                    title = tr(activeTab.title),
                    subtitle = tr(activeTab.subtitle),
                    navigationIcon = Icons.Default.Close,
                    navigationContentDescription = tr("Close"),
                    onNavigateBack = dismissAnimated,
                    leadingBadgeIcon = activeTab.icon,
                    leadingBadgeAccent = accent,
                    navigationTestTag = "rule_studio_close_btn",
                    actions = {
                        StudioCircleActionButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = tr("Reset Section"),
                            tint = titleColor,
                            onClick = {
                                when (activeTab) {
                                    WorkspaceRuleTab.MARGINS -> onUpdateConfig(WorkspaceRuleOperations.resetMargins(config))
                                    WorkspaceRuleTab.BLEED_MARKS -> onUpdateConfig(WorkspaceRuleOperations.resetBleedAndMarks(config))
                                    WorkspaceRuleTab.PAPER_LAYOUT -> onUpdateConfig(
                                        config.copy(
                                            paperSize = PaperSize.A4,
                                            orientation = SheetOrientation.AUTO,
                                            paperStockGsm = 80,
                                            expandOddFinalPage = true,
                                            rotateExpandedOddPage = true
                                        )
                                    )
                                    WorkspaceRuleTab.PAGINATION_STAMPS -> onUpdateConfig(
                                        config.copy(
                                            paginationStyle = PaginationStyle.NONE,
                                            showSheetPageNumbers = false,
                                            showOriginalBadge = false,
                                            watermarkText = "",
                                            showBatesNumbering = false
                                        )
                                    )
                                    WorkspaceRuleTab.IMPOSITION_DEFAULTS -> {
                                        editedPrefs = WorkspaceRuleOperations.resetImpositionDefaults(editedPrefs)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("rule_studio_reset_btn")
                        )
                    }
                )

                // Domain switcher pills (so user can effortlessly hop from Margins <-> Bleed <-> Paper <-> Stamps)
                ProvideClampedFontScale(maxScale = 1.15f) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WorkspaceRuleTab.values().forEach { tab ->
                            RuleDomainPill(
                                label = tr(tab.shortLabel),
                                icon = tab.icon,
                                selected = activeTab == tab,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeTab = tab
                                },
                                modifier = Modifier.testTag("rule_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                // Main Content: Portrait Stack or Landscape 2-Pane Live Preview + Controls
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Left Pane: Live Visual Sheet Rule Schematic
                        Column(
                            modifier = Modifier
                                .weight(0.88f)
                                .fillMaxHeight()
                                .padding(bottom = navBarBottom + 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiveSheetRulesPreviewCard(
                                config = livePreviewConfig,
                                pageCount = pageCount.coerceAtLeast(8),
                                activeTab = activeTab,
                                titleColor = titleColor,
                                subColor = subColor,
                                accent = accent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            RuleStudioDoneFooter(
                                onOpenGlobalSettings = {
                                    dismissAnimated()
                                    onOpenGlobalSettings()
                                },
                                onDone = dismissAnimated
                            )
                        }

                        // Right Pane: Scrollable Controls
                        Column(
                            modifier = Modifier
                                .weight(1.12f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = navBarBottom + 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RuleTabControlContent(
                                activeTab = activeTab,
                                config = config,
                                pageCount = pageCount,
                                editedPrefs = editedPrefs,
                                draftsCount = draftsCount,
                                titleColor = titleColor,
                                subColor = subColor,
                                accent = accent,
                                reducedMotion = reducedMotion,
                                onUpdateConfig = onUpdateConfig,
                                onUpdatePrefs = { editedPrefs = it },
                                onSavePrefs = { newPrefs, applyCurrent, applyDrafts ->
                                    editedPrefs = newPrefs
                                    if (onSaveUserPreferences != null) {
                                        onSaveUserPreferences(newPrefs, applyCurrent, applyDrafts)
                                    } else if (applyCurrent) {
                                        onUpdateConfig(newPrefs.applyToSheetConfig(config))
                                    }
                                },
                                onResetPrefs = {
                                    editedPrefs = WorkspaceRuleOperations.resetImpositionDefaults(editedPrefs)
                                },
                                onOpenMetadataSettings = onOpenMetadataSettings
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiveSheetRulesPreviewCard(
                            config = livePreviewConfig,
                            pageCount = pageCount.coerceAtLeast(8),
                            activeTab = activeTab,
                            titleColor = titleColor,
                            subColor = subColor,
                            accent = accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(222.dp)
                        )

                        RuleTabControlContent(
                            activeTab = activeTab,
                            config = config,
                            pageCount = pageCount,
                            editedPrefs = editedPrefs,
                            draftsCount = draftsCount,
                            titleColor = titleColor,
                            subColor = subColor,
                            accent = accent,
                            reducedMotion = reducedMotion,
                            onUpdateConfig = onUpdateConfig,
                            onUpdatePrefs = { editedPrefs = it },
                            onSavePrefs = { newPrefs, applyCurrent, applyDrafts ->
                                editedPrefs = newPrefs
                                if (onSaveUserPreferences != null) {
                                    onSaveUserPreferences(newPrefs, applyCurrent, applyDrafts)
                                } else if (applyCurrent) {
                                    onUpdateConfig(newPrefs.applyToSheetConfig(config))
                                }
                            },
                            onResetPrefs = {
                                editedPrefs = WorkspaceRuleOperations.resetImpositionDefaults(editedPrefs)
                            },
                            onOpenMetadataSettings = onOpenMetadataSettings
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 14.dp,
                                end = 14.dp,
                                top = 6.dp,
                                bottom = navBarBottom + 10.dp
                            )
                    ) {
                        RuleStudioDoneFooter(
                            onOpenGlobalSettings = {
                                dismissAnimated()
                                onOpenGlobalSettings()
                            },
                            onDone = dismissAnimated
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleTabControlContent(
    activeTab: WorkspaceRuleTab,
    config: SheetConfig,
    pageCount: Int,
    editedPrefs: UserPreferences,
    draftsCount: Int,
    titleColor: Color,
    subColor: Color,
    accent: Color,
    reducedMotion: Boolean,
    onUpdateConfig: (SheetConfig) -> Unit,
    onUpdatePrefs: (UserPreferences) -> Unit,
    onSavePrefs: (UserPreferences, Boolean, Boolean) -> Unit,
    onResetPrefs: () -> Unit,
    onOpenMetadataSettings: (() -> Unit)?
) {
    AnimatedContent(
        targetState = activeTab,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(90)) togetherWith fadeOut(tween(80))
            } else {
                val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                ((slideInHorizontally(androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 680f)) { dir * it / 5 } +
                    fadeIn(ExpressiveMotion.navigationFade)) togetherWith (
                    slideOutHorizontally(tween(120)) { -dir * it / 5 } +
                        fadeOut(tween(100))
                    )).apply {
                    targetContentZIndex = if (dir > 0) 1f else -1f
                } using androidx.compose.animation.SizeTransform(clip = true)
            }
        },
        label = "workspace_rule_tab_content"
    ) { tab ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                WorkspaceRuleTab.MARGINS -> MarginsRulePanel(config, titleColor, subColor, accent, onUpdateConfig)
                WorkspaceRuleTab.BLEED_MARKS -> BleedMarksRulePanel(config, titleColor, subColor, accent, onUpdateConfig)
                WorkspaceRuleTab.PAPER_LAYOUT -> PaperLayoutRulePanel(config, pageCount, titleColor, subColor, accent, onUpdateConfig)
                WorkspaceRuleTab.PAGINATION_STAMPS -> PaginationStampsRulePanel(config, titleColor, subColor, accent, onUpdateConfig)
                WorkspaceRuleTab.IMPOSITION_DEFAULTS -> LivePreviewImpositionDefaultsPanel(
                    prefs = editedPrefs,
                    draftsCount = draftsCount,
                    onUpdatePrefs = onUpdatePrefs,
                    onSaveDefaults = onSavePrefs,
                    onResetDefaults = onResetPrefs,
                    onOpenMetadataSettings = onOpenMetadataSettings
                )
            }
        }
    }
}

@Composable
private fun MarginsRulePanel(
    config: SheetConfig,
    titleColor: Color,
    subColor: Color,
    accent: Color,
    onUpdateConfig: (SheetConfig) -> Unit
) {
    val marginMm = (config.marginPt / PT_PER_MM).coerceIn(0f, 36f)
    val gutterMm = (config.spacingPt / PT_PER_MM).coerceIn(0f, 24f)
    val safeMm = config.safeMarginMm.coerceIn(0f, 20f)

    // 1. Outer Sheet Margins Card
    StudioGlassCard(cornerRadius = 24.dp, accentBorder = if (config.drawMargins) accent else null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Outer Sheet Margins"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                    Text(
                        text = if (config.drawMargins) "${marginMm.roundToInt()} mm (${config.marginPt.roundToInt()} pt) ${tr("active border")}" else tr("Borderless edge-to-edge sheet"),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor
                    )
                }
                Switch(
                    checked = config.drawMargins,
                    onCheckedChange = { enabled ->
                        onUpdateConfig(
                            config.copy(
                                drawMargins = enabled,
                                marginPt = if (enabled && config.marginPt < 1f) 10f * PT_PER_MM else config.marginPt
                            )
                        )
                    },
                    modifier = Modifier.testTag("rule_margins_toggle")
                )
            }

            // Quick Margin Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0f to "Borderless", 5f to "5 mm", 10f to "10 mm", 15f to "15 mm", 20f to "20 mm").forEach { (mm, label) ->
                    val isSelected = if (mm == 0f) !config.drawMargins || marginMm < 0.5f else (config.drawMargins && kotlin.math.abs(marginMm - mm) < 0.8f)
                    RuleValueChip(
                        label = tr(label),
                        selected = isSelected,
                        onClick = { onUpdateConfig(WorkspaceRuleOperations.applyMarginPresetMm(config, mm)) },
                        modifier = Modifier.testTag("margin_preset_${mm.toInt()}")
                    )
                }
            }

            Slider(
                value = if (config.drawMargins) marginMm else 0f,
                onValueChange = { mm ->
                    onUpdateConfig(WorkspaceRuleOperations.applyMarginPresetMm(config, mm))
                },
                valueRange = 0f..36f,
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = subColor.copy(alpha = 0.28f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rule_margin_slider")
            )
        }
    }

    // 2. Inter-Page Gutter Spacing Card
    StudioGlassCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Inter-Page Gutter Spacing"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                    Text(
                        text = tr("Gap between N-Up pages on each sheet"),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor
                    )
                }
                Text(
                    text = "${gutterMm.roundToInt()} mm",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0f to "Flush", 4f to "4 mm", 8f to "8 mm", 12f to "12 mm", 18f to "18 mm").forEach { (mm, label) ->
                    val isSelected = kotlin.math.abs(gutterMm - mm) < 0.8f
                    RuleValueChip(
                        label = tr(label),
                        selected = isSelected,
                        onClick = { onUpdateConfig(WorkspaceRuleOperations.applyGutterPresetMm(config, mm)) },
                        modifier = Modifier.testTag("gutter_preset_${mm.toInt()}")
                    )
                }
            }

            Slider(
                value = gutterMm,
                onValueChange = { mm -> onUpdateConfig(WorkspaceRuleOperations.applyGutterPresetMm(config, mm)) },
                valueRange = 0f..24f,
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = subColor.copy(alpha = 0.28f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rule_gutter_slider")
            )
        }
    }

    // 3. Safe-Zone Guide Card
    StudioGlassCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Safe-Zone Inner Guide"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                    Text(
                        text = tr("Visualize safe text area inside trim edges"),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor
                    )
                }
                Switch(
                    checked = config.showSafeZoneGuide,
                    onCheckedChange = { show ->
                        onUpdateConfig(
                            config.copy(
                                showSafeZoneGuide = show,
                                safeMarginPt = if (show && config.safeMarginPt < 1f) 5f * PT_PER_MM else config.safeMarginPt
                            )
                        )
                    },
                    modifier = Modifier.testTag("rule_safe_zone_toggle")
                )
            }
            if (config.showSafeZoneGuide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr("Safe Inset Depth"), style = MaterialTheme.typography.labelMedium, color = subColor)
                    Text("${safeMm.roundToInt()} mm", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                }
                Slider(
                    value = safeMm,
                    onValueChange = { mm -> onUpdateConfig(config.copy(safeMarginPt = mm * PT_PER_MM)) },
                    valueRange = 2f..20f,
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = subColor.copy(alpha = 0.28f)
                    )
                )
            }
        }
    }
}

@Composable
private fun BleedMarksRulePanel(
    config: SheetConfig,
    titleColor: Color,
    subColor: Color,
    accent: Color,
    onUpdateConfig: (SheetConfig) -> Unit
) {
    val bleedMm = config.bleedMm.coerceIn(0f, 10f)
    val creepMm = config.creepMm.coerceIn(0f, 3f)

    // Live Visual Micro-Previews for Duplex Shift, Booklet Creep & CMYK Soft-Proof
    BleedMarksMicroPreviewStrip(
        config = config,
        titleColor = titleColor,
        subColor = subColor,
        accent = accent
    )

    // 1. Trim & Cut Marks
    StudioGlassCard(cornerRadius = 24.dp, accentBorder = if (config.showCutLines) accent else null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RuleToggleRow(
                title = tr("Crop & Trim Cut Lines"),
                subtitle = tr("Print precision corner & guillotine crop marks"),
                checked = config.showCutLines,
                titleColor = titleColor,
                subColor = subColor,
                onCheckedChange = { onUpdateConfig(config.copy(showCutLines = it)) },
                testTag = "rule_cut_lines_toggle"
            )
            RuleToggleRow(
                title = tr("Show Bleed Guide Overlay"),
                subtitle = tr("Display magenta bleed allowance frame on preview"),
                checked = config.showBleedGuide,
                titleColor = titleColor,
                subColor = subColor,
                onCheckedChange = { onUpdateConfig(config.copy(showBleedGuide = it)) },
                testTag = "rule_bleed_guide_toggle"
            )
            RuleToggleRow(
                title = tr("Printer Slug & Job Bar"),
                subtitle = tr("Add sheet metadata, paper stock & date outside trim"),
                checked = config.showPrinterSlug,
                titleColor = titleColor,
                subColor = subColor,
                onCheckedChange = { onUpdateConfig(config.copy(showPrinterSlug = it)) },
                testTag = "rule_printer_slug_toggle"
            )
            RuleToggleRow(
                title = tr("CMYK Soft-Proof Simulation"),
                subtitle = tr("Preview muted print-ink gamut on screen"),
                checked = config.cmykSimulationMode,
                titleColor = titleColor,
                subColor = subColor,
                onCheckedChange = { onUpdateConfig(config.copy(cmykSimulationMode = it)) },
                testTag = "rule_cmyk_toggle"
            )
        }
    }

    // 2. Bleed & Mark Geometry
    StudioGlassCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(tr("Bleed Allowance"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = titleColor)
                Text("${String.format(java.util.Locale.US, "%.1f", bleedMm)} mm", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0f to "0 mm", 3f to "3 mm Std", 5f to "5 mm Heavy", 8f to "8 mm Poster").forEach { (mm, label) ->
                    RuleValueChip(
                        label = tr(label),
                        selected = kotlin.math.abs(bleedMm - mm) < 0.3f,
                        onClick = { onUpdateConfig(config.copy(bleedPt = mm * PT_PER_MM, showBleedGuide = mm > 0f)) }
                    )
                }
            }
            Slider(
                value = bleedMm,
                onValueChange = { mm -> onUpdateConfig(config.copy(bleedPt = mm * PT_PER_MM)) },
                valueRange = 0f..10f,
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = subColor.copy(alpha = 0.28f)
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(tr("Booklet Creep Compensation"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = titleColor)
                Text("${String.format(java.util.Locale.US, "%.2f", creepMm)} mm", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
            }
            Slider(
                value = creepMm,
                onValueChange = { mm -> onUpdateConfig(config.copy(creepPt = mm * PT_PER_MM)) },
                valueRange = 0f..3f,
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = subColor.copy(alpha = 0.28f)
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(tr("Duplex Back-Side X Shift"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = titleColor)
                Text("${String.format(java.util.Locale.US, "%+.1f", config.duplexBackOffsetXMm)} mm", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
            }
            Slider(
                value = config.duplexBackOffsetXMm.coerceIn(-5f, 5f),
                onValueChange = { onUpdateConfig(config.copy(duplexBackOffsetXMm = it)) },
                valueRange = -5f..5f,
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = subColor.copy(alpha = 0.28f)
                )
            )
        }
    }
}

@Composable
private fun PaperLayoutRulePanel(
    config: SheetConfig,
    pageCount: Int,
    titleColor: Color,
    subColor: Color,
    accent: Color,
    onUpdateConfig: (SheetConfig) -> Unit
) {
    // Live Visual Micro-Previews for GSM Spine Thickness & Odd Final Page Expansion
    PaperRulesMicroPreviewStrip(
        config = config,
        pageCount = pageCount,
        titleColor = titleColor,
        subColor = subColor,
        accent = accent
    )

    // 1. Paper Size & Orientation
    StudioGlassCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(tr("Target Paper Stock"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = titleColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaperSize.values().forEach { paper ->
                    RuleValueChip(
                        label = paper.name,
                        selected = config.paperSize == paper,
                        onClick = { onUpdateConfig(config.copy(paperSize = paper)) }
                    )
                }
            }

            Text(tr("Sheet Orientation"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = titleColor)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SheetOrientation.values().forEach { orient ->
                    RuleValueChip(
                        label = tr(orient.label),
                        selected = config.orientation == orient,
                        onClick = { onUpdateConfig(config.copy(orientation = orient)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val spineMm = config.calculateSpineThicknessMm(pageCount.coerceAtLeast(2))
            Text(
                text = "${tr("Paper Weight")}: ${config.paperStockGsm} GSM • ${tr("Est. Spine")}: ${String.format(java.util.Locale.US, "%.1f", spineMm)} mm",
                style = MaterialTheme.typography.labelMedium,
                color = subColor
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(60, 80, 100, 120, 160).forEach { gsm ->
                    RuleValueChip(
                        label = "$gsm gsm",
                        selected = config.paperStockGsm == gsm,
                        onClick = { onUpdateConfig(config.copy(paperStockGsm = gsm)) }
                    )
                }
            }
        }
    }

    // 2. Odd-Page & Prepress Profiles
    StudioGlassCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RuleToggleRow(
                title = tr("Expand Odd Final Page"),
                subtitle = tr("Fill entire sheet when last page is alone"),
                checked = config.expandOddFinalPage,
                titleColor = titleColor,
                subColor = subColor,
                onCheckedChange = { onUpdateConfig(config.copy(expandOddFinalPage = it)) }
            )
            RuleToggleRow(
                title = tr("Auto-Rotate Expanded Page"),
                subtitle = tr("Rotate lone final page to match sheet orientation"),
                checked = config.rotateExpandedOddPage,
                titleColor = titleColor,
                subColor = subColor,
                onCheckedChange = { onUpdateConfig(config.copy(rotateExpandedOddPage = it)) }
            )
            Text(tr("One-Tap Prepress Profiles"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = titleColor)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrepressPresetProfile.BUILTIN_PRESETS.forEach { preset ->
                    val active = config.layoutMode == preset.layoutMode && config.impositionOrder == preset.impositionOrder
                    val presetPreviewConfig = remember(preset) { preset.applyTo(SheetConfig()) }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) accent.copy(alpha = 0.16f) else Color.Transparent,
                        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.65f) else subColor.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onUpdateConfig(preset.applyTo(config)) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CompactLiveSchematicThumbnail(
                                config = presetPreviewConfig,
                                width = 44.dp,
                                height = 30.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr(preset.name), fontWeight = FontWeight.Bold, color = titleColor, fontSize = 13.5.sp)
                                Text(tr(preset.subtitle), color = subColor, fontSize = 11.5.sp)
                            }
                            if (active) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaginationStampsRulePanel(
    config: SheetConfig,
    titleColor: Color,
    subColor: Color,
    accent: Color,
    onUpdateConfig: (SheetConfig) -> Unit
) {
    StudioGlassCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(tr("Pagination Style"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = titleColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaginationStyle.values().forEach { style ->
                    RuleValueChip(
                        label = tr(style.label),
                        selected = config.paginationStyle == style,
                        onClick = { onUpdateConfig(config.copy(paginationStyle = style)) }
                    )
                }
            }
            RuleToggleRow(
                title = tr("Sheet Number Badges"),
                subtitle = tr("Stamp sheet index at bottom margin"),
                checked = config.showSheetPageNumbers,
                titleColor = titleColor,
                subColor = subColor,
                onCheckedChange = { onUpdateConfig(config.copy(showSheetPageNumbers = it)) }
            )
            RuleToggleRow(
                title = tr("Original Source Page Badges"),
                subtitle = tr("Overlay original page index on each cell"),
                checked = config.showOriginalBadge,
                titleColor = titleColor,
                subColor = subColor,
                onCheckedChange = { onUpdateConfig(config.copy(showOriginalBadge = it)) }
            )
            RuleToggleRow(
                title = tr("Bates Legal Numbering"),
                subtitle = "${config.batesPrefix}${config.batesStartNumber.toString().padStart(config.batesDigits, '0')}",
                checked = config.showBatesNumbering,
                titleColor = titleColor,
                subColor = subColor,
                onCheckedChange = { onUpdateConfig(config.copy(showBatesNumbering = it)) }
            )
        }
    }

    StudioGlassCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(tr("Watermark Stamp"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = titleColor)
            OutlinedTextField(
                value = config.watermarkText,
                onValueChange = { onUpdateConfig(config.copy(watermarkText = it)) },
                label = { Text(tr("Watermark Text (e.g. DRAFT, CONFIDENTIAL)")) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (config.watermarkText.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WatermarkPosition.values().forEach { pos ->
                        RuleValueChip(
                            label = tr(pos.label),
                            selected = config.watermarkPosition == pos,
                            onClick = { onUpdateConfig(config.copy(watermarkPosition = pos)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr("Opacity"), style = MaterialTheme.typography.labelMedium, color = subColor)
                    Text("${(config.watermarkOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                }
                Slider(
                    value = config.watermarkOpacity.coerceIn(0.05f, 0.7f),
                    onValueChange = { onUpdateConfig(config.copy(watermarkOpacity = it)) },
                    valueRange = 0.05f..0.7f,
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = subColor.copy(alpha = 0.28f)
                    )
                )
            }
        }
    }
}

@Composable
private fun LiveSheetRulesPreviewCard(
    config: SheetConfig,
    pageCount: Int,
    activeTab: WorkspaceRuleTab,
    titleColor: Color,
    subColor: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val activeBadges = buildList {
        add("M:${(config.effectiveMargin / PT_PER_MM).roundToInt()}mm")
        add("G:${(config.spacingPt / PT_PER_MM).roundToInt()}mm")
        if (config.bleedPt > 0.5f || config.showBleedGuide) add("B:${config.bleedMm.roundToInt()}mm")
        if (config.showCutLines) add(tr("Cut"))
        if (config.showPrinterSlug) add(tr("Slug"))
        if (config.cmykSimulationMode) add("CMYK")
        if (config.watermarkText.isNotBlank()) add(tr("WM"))
        if (config.showBatesNumbering) add(tr("Bates"))
    }.joinToString(" • ")

    val activeModeLabel = when (config.impositionOrder) {
        com.example.model.ImpositionOrder.POSTER_TILING -> "${tr("Split 1 to N")} ${config.posterGridCols}×${config.posterGridRows}"
        com.example.model.ImpositionOrder.POSTER_TILING_ALL -> "${tr("Split N")} ${config.posterGridCols}×${config.posterGridRows}"
        com.example.model.ImpositionOrder.BOOKLET -> tr("Booklet")
        com.example.model.ImpositionOrder.MINI_ZINE_8 -> tr("Mini-Zine")
        com.example.model.ImpositionOrder.CUT_AND_STACK -> tr("Cut & Stack")
        com.example.model.ImpositionOrder.STEP_AND_REPEAT -> tr("Step & Repeat")
        com.example.model.ImpositionOrder.SEQUENTIAL -> tr(config.layoutMode.label)
    }

    StudioGlassCard(cornerRadius = 24.dp, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${tr("Live Sheet Schematic")} • ${config.paperSize.name} (${tr(config.orientation.label)})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = activeModeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1
                )
            }

            LiveSheetSchematicCanvas(
                config = config,
                pageCount = pageCount,
                accent = accent,
                highlightTab = activeTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Text(
                text = activeBadges,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    titleColor: Color,
    subColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = titleColor)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subColor)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun RuleDomainPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val activeLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(activeLiquidPreset) { com.example.ui.theme.getMeshGlowPalette(activeLiquidPreset) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = selected)
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isLiquid && selected -> Brush.horizontalGradient(listOf(activeLiquidPalette.primary, activeLiquidPalette.secondary))
        isLiquid -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = if (isLightTone) 0.50f else 0.16f), Color.White.copy(alpha = if (isLightTone) 0.36f else 0.12f)))
        selected -> Brush.horizontalGradient(listOf(primary, secondary))
        else -> Brush.horizontalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
    }
    val domainActiveBg = if (isLiquid) activeLiquidPalette.primary else primary
    val fg by animateColorAsState(
        targetValue = when {
            selected -> Color(ContrastEngine.bestContrastingInkArgb(domainActiveBg.toArgbLong()))
            isLiquid -> if (isLightTone) MaterialTheme.colorScheme.onSurface else Color.White
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "rule_domain_pill_fg"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 42.dp)
            .tactileSpringPress(interaction, pressedScale = 0.94f)
            .clip(CircleShape)
            .background(bgBrush, CircleShape)
            .then(
                if (isLiquid) {
                    Modifier.border(width = 1.dp, brush = specularRim, shape = CircleShape)
                } else if (!selected) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
                } else Modifier
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
        }
    }
}

@Composable
private fun RuleValueChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val activeLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(activeLiquidPreset) { com.example.ui.theme.getMeshGlowPalette(activeLiquidPreset) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val interaction = remember { MutableInteractionSource() }

    val bg = when {
        isLiquid && selected -> Brush.horizontalGradient(listOf(activeLiquidPalette.primary, activeLiquidPalette.secondary))
        isLiquid -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = if (isLightTone) 0.45f else 0.14f), Color.White.copy(alpha = if (isLightTone) 0.32f else 0.10f)))
        selected -> Brush.horizontalGradient(listOf(primary, secondary))
        else -> Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.surfaceContainerHighest
            )
        )
    }
    val chipActiveBg = if (isLiquid) activeLiquidPalette.primary else primary
    val fg = when {
        selected -> Color(ContrastEngine.bestContrastingInkArgb(chipActiveBg.toArgbLong()))
        isLiquid -> if (isLightTone) MaterialTheme.colorScheme.onSurface else Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .tactileSpringPress(interaction, pressedScale = 0.94f)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RuleStudioDoneFooter(
    onOpenGlobalSettings: () -> Unit,
    onDone: () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val activeLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(activeLiquidPreset) { com.example.ui.theme.getMeshGlowPalette(activeLiquidPreset) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val doneInteraction = remember { MutableInteractionSource() }
    val defaultsInteraction = remember { MutableInteractionSource() }
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(0.95f)
                .height(52.dp)
                .tactileSpringPress(defaultsInteraction, pressedScale = 0.95f)
                .clip(CircleShape)
                .background(
                    if (isLiquid) Color.White.copy(alpha = if (isLightTone) 0.52f else 0.16f)
                    else themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                    CircleShape
                )
                .then(
                    if (isLiquid) {
                        Modifier.border(1.dp, specularRim, CircleShape)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f), CircleShape)
                    }
                )
                .clickable(interactionSource = defaultsInteraction, indication = null, onClick = onOpenGlobalSettings)
                .testTag("rule_studio_global_defaults_btn"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr("All Settings"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 1
            )
        }

        val doneAccentBase = if (isLiquid) activeLiquidPalette.primary else primary
        val doneFg = doneAccentBase.bestContrastingForeground()
        val footerBtnHeight = if (com.example.ui.theme.LocalStudioAdaptiveMetrics.current.isCompactHeight) 48.dp else 52.dp

        Box(
            modifier = Modifier
                .weight(1.15f)
                .height(footerBtnHeight)
                .tactileSpringPress(doneInteraction, pressedScale = 0.95f)
                .clip(CircleShape)
                .background(
                    if (isLiquid) Brush.horizontalGradient(listOf(activeLiquidPalette.primary, activeLiquidPalette.secondary))
                    else Brush.horizontalGradient(listOf(primary, secondary)),
                    CircleShape
                )
                .border(if (isLiquid) 1.2.dp else 0.dp, specularRim, CircleShape)
                .clickable(interactionSource = doneInteraction, indication = null, onClick = onDone)
                .testTag("rule_studio_done_btn"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = doneFg, modifier = Modifier.size(19.dp))
                Text(
                    text = tr("Done"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = doneFg
                )
            }
        }
    }
}
