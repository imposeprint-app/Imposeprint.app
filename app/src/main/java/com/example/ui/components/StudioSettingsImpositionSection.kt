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
internal fun ImpositionSettingsContent(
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
    val isLightTone = com.example.ui.theme.LocalIsLightCanvasTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val studioTextColor = MaterialTheme.colorScheme.onSurface
    val studioSubTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val studioPrimaryAccent = MaterialTheme.colorScheme.primary
    val impositionSliderInactiveTrack = (MaterialTheme.colorScheme.onSurface).copy(alpha = 0.22f)
    val studioSurfaceBg = com.example.ui.theme.themedSettingsCardColor()
    val studioBorderStroke = com.example.ui.theme.themedSettingsBorderColor()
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

            HorizontalDivider(color = studioBorderStroke.copy(alpha = 0.55f), thickness = 0.8.dp)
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
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, studioBorderStroke),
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
                                color = studioTextColor
                            )
                            Text(
                                text = "${prefs.defaultPaperSize.name} • ${com.example.util.tr(prefs.defaultOrientation.label)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = studioPrimaryAccent
                            )
                        }

                        LiveSheetSchematicCanvas(
                            config = liveDefaultConfig,
                            pageCount = 8,
                            accent = studioPrimaryAccent,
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
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = studioSurfaceBg,
                    border = BorderStroke(1.dp, studioBorderStroke),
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
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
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
                                            Text(com.example.util.tr(preset.subtitle), fontSize = 10.sp, color = studioSubTextColor)
                                        }
                                    }
                                )
                            }
                        }

                        HorizontalDivider(color = studioBorderStroke)

                        SettingsSectionHeader(
                            icon = Icons.Default.GridView,
                            title = com.example.util.tr("Default Sheet & Imposition Layout"),
                            subtitle = com.example.util.tr("Standard N-up grid, folding order, paper size & orientation for new projects"),
                            accentColor = colorful.cyan,
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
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

                        HorizontalDivider(color = studioBorderStroke)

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
                                    targetValue = if (isSelected) colorful.indigo else studioBorderStroke,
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
                                            tint = if (isSelected) colorful.indigo else studioSubTextColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(com.example.util.tr(order.label), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = studioTextColor)
                                            Text(com.example.util.tr(order.description), style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = studioSubTextColor)
                                        }
                                        AnimatedVisibility(
                                            visible = isSelected,
                                            enter = fadeIn(ExpressiveMotion.navigationFade) + scaleIn(animationSpec = ExpressiveMotion.bouncyScale),
                                            exit = fadeOut(androidx.compose.animation.core.tween(110)) + scaleOut()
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

                        HorizontalDivider(color = studioBorderStroke)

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
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = studioSurfaceBg,
                    border = BorderStroke(1.dp, studioBorderStroke),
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
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Draw Printable Margin Border"),
                            subtitle = com.example.util.tr("Renders a subtle frame around the printable sheet area"),
                            checked = prefs.defaultDrawMargins,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultDrawMargins = it)) },
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(com.example.util.tr("Outer Sheet Margin"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = studioTextColor)
                            SettingsValueBadge("${prefs.defaultMarginPt.roundToInt()} pt", studioPrimaryAccent)
                        }
                        Slider(
                            value = prefs.defaultMarginPt,
                            onValueChange = { onUpdatePrefs(prefs.copy(defaultMarginPt = it)) },
                            valueRange = 0f..72f,
                            colors = SliderDefaults.colors(
                                thumbColor = studioPrimaryAccent,
                                activeTrackColor = studioPrimaryAccent,
                                inactiveTrackColor = impositionSliderInactiveTrack
                            )
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(com.example.util.tr("Inter-Page Gutter Spacing"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = studioTextColor)
                            SettingsValueBadge("${prefs.defaultSpacingPt.roundToInt()} pt", studioPrimaryAccent)
                        }
                        Slider(
                            value = prefs.defaultSpacingPt,
                            onValueChange = { onUpdatePrefs(prefs.copy(defaultSpacingPt = it)) },
                            valueRange = 0f..48f,
                            colors = SliderDefaults.colors(
                                thumbColor = studioPrimaryAccent,
                                activeTrackColor = studioPrimaryAccent,
                                inactiveTrackColor = impositionSliderInactiveTrack
                            )
                        )
                    }
                }
            }

            // CARD 3: BLEED, SAFE ZONE & PRINT MARKS
            val bleedMarksCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = studioSurfaceBg,
                    border = BorderStroke(1.dp, studioBorderStroke),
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
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Show Guillotine Cut Lines & Crop Marks"),
                            subtitle = com.example.util.tr("Draws trim marks between adjacent cells"),
                            checked = prefs.defaultShowCutLines,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowCutLines = it)) },
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )

                        AnimatedVisibility(
                            visible = prefs.defaultShowCutLines,
                            enter = expressiveSpringExpand(),
                            exit = expressiveSpringShrink()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = studioPrimaryAccent.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, studioBorderStroke),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(com.example.util.tr("CAD Crop Mark Geometry"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = studioPrimaryAccent)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(com.example.util.tr("Mark Offset from Trim Corner"), style = MaterialTheme.typography.bodySmall, color = studioTextColor)
                                        SettingsValueBadge("${String.format(Locale.US, "%.1f", prefs.defaultCropMarkOffsetPt)} pt", studioPrimaryAccent)
                                    }
                                    Slider(
                                        value = prefs.defaultCropMarkOffsetPt.coerceIn(0f, 18f),
                                        onValueChange = { onUpdatePrefs(prefs.copy(defaultCropMarkOffsetPt = it)) },
                                        valueRange = 0f..18f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = studioPrimaryAccent,
                                            activeTrackColor = studioPrimaryAccent,
                                            inactiveTrackColor = impositionSliderInactiveTrack
                                        )
                                    )

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(com.example.util.tr("Crop Mark Line Length"), style = MaterialTheme.typography.bodySmall, color = studioTextColor)
                                        SettingsValueBadge("${String.format(Locale.US, "%.1f", prefs.defaultCropMarkLengthPt)} pt", studioPrimaryAccent)
                                    }
                                    Slider(
                                        value = prefs.defaultCropMarkLengthPt.coerceIn(4f, 36f),
                                        onValueChange = { onUpdatePrefs(prefs.copy(defaultCropMarkLengthPt = it)) },
                                        valueRange = 4f..36f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = studioPrimaryAccent,
                                            activeTrackColor = studioPrimaryAccent,
                                            inactiveTrackColor = impositionSliderInactiveTrack
                                        )
                                    )

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(com.example.util.tr("Hairline Stroke Weight"), style = MaterialTheme.typography.bodySmall, color = studioTextColor)
                                        SettingsValueBadge("${String.format(Locale.US, "%.2f", prefs.defaultCropMarkWeightPt)} pt", studioPrimaryAccent)
                                    }
                                    Slider(
                                        value = prefs.defaultCropMarkWeightPt.coerceIn(0.25f, 3.0f),
                                        onValueChange = { onUpdatePrefs(prefs.copy(defaultCropMarkWeightPt = it)) },
                                        valueRange = 0.25f..3.0f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = studioPrimaryAccent,
                                            activeTrackColor = studioPrimaryAccent,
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
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(com.example.util.tr("Bleed Extension Width"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = studioTextColor)
                            SettingsValueBadge("${String.format(Locale.US, "%.1f", prefs.defaultBleedPt)} pt", studioPrimaryAccent)
                        }
                        Slider(
                            value = prefs.defaultBleedPt.coerceIn(0f, 24f),
                            onValueChange = { onUpdatePrefs(prefs.copy(defaultBleedPt = it)) },
                            valueRange = 0f..24f,
                            colors = SliderDefaults.colors(
                                thumbColor = studioPrimaryAccent,
                                activeTrackColor = studioPrimaryAccent,
                                inactiveTrackColor = impositionSliderInactiveTrack
                            )
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Show Safe Zone Overlay"),
                            subtitle = com.example.util.tr("Highlights inner printable safe margin"),
                            checked = prefs.defaultShowSafeZoneGuide,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowSafeZoneGuide = it)) },
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(com.example.util.tr("Inner Safe Zone Margin"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = studioTextColor)
                            SettingsValueBadge("${String.format(Locale.US, "%.1f", prefs.defaultSafeMarginPt)} pt", studioPrimaryAccent)
                        }
                        Slider(
                            value = prefs.defaultSafeMarginPt.coerceIn(0f, 36f),
                            onValueChange = { onUpdatePrefs(prefs.copy(defaultSafeMarginPt = it)) },
                            valueRange = 0f..36f,
                            colors = SliderDefaults.colors(
                                thumbColor = studioPrimaryAccent,
                                activeTrackColor = studioPrimaryAccent,
                                inactiveTrackColor = impositionSliderInactiveTrack
                            )
                        )

                        HorizontalDivider(color = studioBorderStroke)

                        SettingsSwitchRow(
                            title = com.example.util.tr("Stamp Sheet Page Numbers"),
                            subtitle = com.example.util.tr("Print sheet folio numbers in the bottom margin"),
                            checked = prefs.defaultShowSheetPageNumbers,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowSheetPageNumbers = it)) },
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Show Source Page Number Badges"),
                            subtitle = com.example.util.tr("Display source page index on workspace preview cells"),
                            checked = prefs.defaultShowOriginalBadge,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowOriginalBadge = it)) },
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )
                    }
                }
            }

            // CARD 4: ODD FINAL PAGE FIT, PRINTER SLUG & WATERMARK STAMP
            val oddSlugWatermarkCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = studioSurfaceBg,
                    border = BorderStroke(1.dp, studioBorderStroke),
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
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )

                        SettingsSwitchRow(
                            title = com.example.util.tr("Expand Final Odd Page to Empty Space"),
                            subtitle = com.example.util.tr("Stretches a leftover final page across remaining cells"),
                            checked = prefs.defaultExpandOddFinalPage,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultExpandOddFinalPage = it)) },
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor,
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
                                textColor = studioTextColor,
                                subTextColor = studioSubTextColor,
                                switchTestTag = "switch_rotate_odd_page"
                            )
                        }

                        HorizontalDivider(color = studioBorderStroke)

                        SettingsSwitchRow(
                            title = com.example.util.tr("Print Job Control Slug"),
                            subtitle = com.example.util.tr("Stamp job metadata & timestamp in outer trim margin"),
                            checked = prefs.defaultShowPrinterSlug,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(defaultShowPrinterSlug = it)) },
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
                        )

                        HorizontalDivider(color = studioBorderStroke)

                        Text(
                            text = com.example.util.tr("Default Sheet Watermark Stamp"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = studioTextColor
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
                                    Text(com.example.util.tr("Watermark Opacity"), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = studioTextColor)
                                    SettingsValueBadge("${(prefs.defaultWatermarkOpacity * 100).roundToInt()}%", studioPrimaryAccent)
                                }
                                Slider(
                                    value = prefs.defaultWatermarkOpacity.coerceIn(0.05f, 0.80f),
                                    onValueChange = { onUpdatePrefs(prefs.copy(defaultWatermarkOpacity = it)) },
                                    valueRange = 0.05f..0.80f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = studioPrimaryAccent,
                                        activeTrackColor = studioPrimaryAccent,
                                        inactiveTrackColor = impositionSliderInactiveTrack
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = studioBorderStroke)

                        SettingsSectionHeader(
                            icon = Icons.Default.Description,
                            title = com.example.util.tr("PDF Document Metadata (Title, Author, Keywords)"),
                            subtitle = if (prefs.defaultPdfAuthor.isNotBlank() || prefs.defaultPdfKeywords.isNotBlank()) {
                                "${com.example.util.tr("Author")}: ${prefs.defaultPdfAuthor.ifBlank { "—" }} • ${com.example.util.tr("Keywords")}: ${prefs.defaultPdfKeywords.ifBlank { "—" }}"
                            } else {
                                com.example.util.tr("Define Title, Author, Subject & Keywords embedded into generated PDFs")
                            },
                            accentColor = colorful.indigo,
                            textColor = studioTextColor,
                            subTextColor = studioSubTextColor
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
                        (fadeIn(ExpressiveMotion.scaledTween(160, impSpeedScale, false)) +
                            scaleIn(initialScale = 0.98f, animationSpec = ExpressiveMotion.scaledSpring(0.88f, 620f, impSpeedScale, false))) togetherWith
                            fadeOut(ExpressiveMotion.scaledTween(110, impSpeedScale, false)) using
                            androidx.compose.animation.SizeTransform(clip = true)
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
                isPureWhite -> Color.White
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = BorderStroke(1.dp, studioBorderStroke),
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
                            color = studioSubTextColor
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
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(com.example.util.tr("Reset Imposition"), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }

                        Button(
                            onClick = onSave,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = com.example.ui.theme.themedButtonBorder(studioPrimaryAccent),
                            colors = com.example.ui.theme.themedButtonColors(studioPrimaryAccent)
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
                                    .defaultMinSize(minHeight = 48.dp),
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
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = com.example.ui.theme.themedButtonBorder(studioPrimaryAccent),
                                colors = com.example.ui.theme.themedButtonColors(studioPrimaryAccent)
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

// SettingsValueBadge, SettingsSectionHeader, SettingsSwitchRow, AboutAndShortcutsContent,
// and QuickSystemTile moved to StudioSettingsComponents.kt.
// DraftPreferencesDialog moved to DraftPreferencesFullScreenDialog.kt;
// Backup helpers and SettingsBackupRestoreCard moved to StudioSettingsBackupAndLabs.kt.
