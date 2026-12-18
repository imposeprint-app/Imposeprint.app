package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.PrepressPresetProfile
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import com.example.model.WatermarkPosition
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.tr
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Reusable, complete Imposition Defaults editor embedded directly inside the Live Preview section
 * (both in WorkspaceRuleControlStudio's dedicated "Defaults" tab and in ImpositionInspectorPanel's
 * wide-screen "Defaults" tab). Exposes every imposition default from [UserPreferences].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LivePreviewImpositionDefaultsPanel(
    prefs: UserPreferences,
    draftsCount: Int,
    onUpdatePrefs: (UserPreferences) -> Unit,
    onSaveDefaults: (prefs: UserPreferences, applyToCurrent: Boolean, applyToAllDrafts: Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onOpenMetadataSettings: (() -> Unit)? = null,
    compactMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current

    val activeLiquidPresetId = com.example.ui.theme.LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(activeLiquidPresetId) { com.example.ui.theme.getMeshGlowPalette(activeLiquidPresetId) }
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.76f) else MaterialTheme.colorScheme.onSurfaceVariant
    val accent = if (isLiquid) activeLiquidPalette.primary else MaterialTheme.colorScheme.primary
    val dividerColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)

    var sectionFilter by remember { mutableIntStateOf(0) }
    var applyToCurrent by remember { mutableStateOf(true) }
    var applyToAllDrafts by remember { mutableStateOf(false) }
    var savedToastVisible by remember { mutableStateOf(false) }

    val sectionFilters = listOf(
        0 to tr("All"),
        1 to tr("Layout & Paper"),
        2 to tr("Margins"),
        3 to tr("Bleed & Marks"),
        4 to tr("Odd, Slug & WM")
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_preview_imposition_defaults_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Category Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            sectionFilters.forEach { (id, label) ->
                val isSelected = sectionFilter == id
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        sectionFilter = id
                    },
                    colors = themedFilterChipColors(colorful.primary),
                    border = themedFilterChipBorder(isSelected, colorful.primary),
                    label = {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier.testTag("defaults_filter_$id")
                )
            }
        }

        // 1. 1-TAP PRESETS & LAYOUT / PAPER STOCK
        if (sectionFilter == 0 || sectionFilter == 1) {
            StudioGlassCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier.padding(if (compactMode) 12.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DefaultsSectionHeader(
                        icon = Icons.Default.AutoAwesome,
                        title = tr("1-Tap Prepress Preset Profiles"),
                        subtitle = tr("Load standard booklet, card, zine & handout defaults"),
                        accent = colorful.magenta,
                        titleColor = titleColor,
                        subColor = subColor
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrepressPresetProfile.BUILTIN_PRESETS.forEach { preset ->
                            val isActive = prefs.defaultLayoutMode == preset.layoutMode &&
                                prefs.defaultImpositionOrder == preset.impositionOrder &&
                                prefs.defaultPaperSize == preset.paperSize
                            FilterChip(
                                selected = isActive,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    savedToastVisible = false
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
                                colors = themedFilterChipColors(colorful.magenta),
                                border = themedFilterChipBorder(isActive, colorful.magenta),
                                label = {
                                    Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                        Text(tr(preset.name), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text(tr(preset.subtitle), fontSize = 10.sp, color = subColor, maxLines = 1)
                                    }
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    DefaultsSectionHeader(
                        icon = Icons.Default.GridView,
                        title = tr("Default Grid & Folding Scheme"),
                        subtitle = tr("Default N-up grid, folding order, paper stock & orientation"),
                        accent = colorful.cyan,
                        titleColor = titleColor,
                        subColor = subColor
                    )

                    Text(tr("Grid Layout Mode"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorful.cyan)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LayoutMode.entries.forEach { mode ->
                            val isSel = prefs.defaultLayoutMode == mode
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    savedToastVisible = false
                                    onUpdatePrefs(prefs.copy(defaultLayoutMode = mode))
                                },
                                colors = themedFilterChipColors(colorful.cyan),
                                border = themedFilterChipBorder(isSel, colorful.cyan),
                                label = { Text(tr(mode.label), fontSize = 11.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, maxLines = 1) }
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    Text(tr("Ordering & Folding Scheme"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorful.indigo)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ImpositionOrder.entries.forEach { order ->
                            val isSel = prefs.defaultImpositionOrder == order
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isSel -> colorful.indigo.copy(alpha = 0.16f)
                                    isLiquid && !isLightTone -> Color.White.copy(alpha = 0.06f)
                                    else -> Color.Transparent
                                },
                                border = BorderStroke(
                                    width = if (isSel) 1.5.dp else 1.dp,
                                    color = if (isSel) colorful.indigo else dividerColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        savedToastVisible = false
                                        onUpdatePrefs(prefs.copy(defaultImpositionOrder = order))
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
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
                                        tint = if (isSel) colorful.indigo else subColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr(order.label), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(tr(order.description), style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = subColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (isSel) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = tr("Selected"), tint = colorful.indigo, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    Text(tr("Paper Stock & Orientation"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorful.emerald)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaperSize.entries.forEach { size ->
                            val isSel = prefs.defaultPaperSize == size
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    savedToastVisible = false
                                    onUpdatePrefs(prefs.copy(defaultPaperSize = size))
                                },
                                colors = themedFilterChipColors(colorful.emerald),
                                border = themedFilterChipBorder(isSel, colorful.emerald),
                                label = { Text(size.name, fontSize = 11.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, maxLines = 1) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SheetOrientation.entries.forEach { orient ->
                            val isSel = prefs.defaultOrientation == orient
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    savedToastVisible = false
                                    onUpdatePrefs(prefs.copy(defaultOrientation = orient))
                                },
                                colors = themedFilterChipColors(colorful.emerald),
                                border = themedFilterChipBorder(isSel, colorful.emerald),
                                label = { Text(tr(orient.label), fontSize = 11.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. MARGINS & INTER-PAGE GUTTER SPACING
        if (sectionFilter == 0 || sectionFilter == 2) {
            StudioGlassCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier.padding(if (compactMode) 12.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DefaultsSectionHeader(
                        icon = Icons.Default.SpaceDashboard,
                        title = tr("Default Margins & Gutter Spacing"),
                        subtitle = tr("Outer border & inter-page spacing applied to new documents"),
                        accent = colorful.cyan,
                        titleColor = titleColor,
                        subColor = subColor
                    )

                    DefaultsSwitchRow(
                        title = tr("Draw Printable Margin Border"),
                        subtitle = tr("Renders a subtle frame around the printable sheet area"),
                        checked = prefs.defaultDrawMargins,
                        titleColor = titleColor,
                        subColor = subColor,
                        onCheckedChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultDrawMargins = it))
                        }
                    )

                    DefaultsSliderRow(
                        label = tr("Outer Sheet Margin"),
                        valueText = "${prefs.defaultMarginPt.roundToInt()} pt",
                        value = prefs.defaultMarginPt.coerceIn(0f, 72f),
                        valueRange = 0f..72f,
                        accent = accent,
                        titleColor = titleColor,
                        subColor = subColor,
                        onValueChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultMarginPt = it))
                        }
                    )

                    DefaultsSliderRow(
                        label = tr("Inter-Page Gutter Spacing"),
                        valueText = "${prefs.defaultSpacingPt.roundToInt()} pt",
                        value = prefs.defaultSpacingPt.coerceIn(0f, 48f),
                        valueRange = 0f..48f,
                        accent = accent,
                        titleColor = titleColor,
                        subColor = subColor,
                        onValueChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultSpacingPt = it))
                        }
                    )
                }
            }
        }

        // 3. BLEED, SAFE ZONE & PRINT MARKS
        if (sectionFilter == 0 || sectionFilter == 3) {
            StudioGlassCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier.padding(if (compactMode) 12.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DefaultsSectionHeader(
                        icon = Icons.Default.CropFree,
                        title = tr("Default Bleed, Safe Zone & Print Marks"),
                        subtitle = tr("Cut lines, CAD crop mark geometry, bleed depth & page badges"),
                        accent = colorful.magenta,
                        titleColor = titleColor,
                        subColor = subColor
                    )

                    DefaultsSwitchRow(
                        title = tr("Show Guillotine Cut Lines & Crop Marks"),
                        subtitle = tr("Draws trim marks between adjacent cells"),
                        checked = prefs.defaultShowCutLines,
                        titleColor = titleColor,
                        subColor = subColor,
                        onCheckedChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultShowCutLines = it))
                        }
                    )

                    AnimatedVisibility(
                        visible = prefs.defaultShowCutLines,
                        enter = expressiveSpringExpand(),
                        exit = expressiveSpringShrink()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.08f))
                                .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(tr("CAD Crop Mark Geometry"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                            DefaultsSliderRow(
                                label = tr("Mark Offset from Trim"),
                                valueText = "${String.format(Locale.US, "%.1f", prefs.defaultCropMarkOffsetPt)} pt",
                                value = prefs.defaultCropMarkOffsetPt.coerceIn(0f, 18f),
                                valueRange = 0f..18f,
                                accent = accent,
                                titleColor = titleColor,
                                subColor = subColor,
                                onValueChange = {
                                    savedToastVisible = false
                                    onUpdatePrefs(prefs.copy(defaultCropMarkOffsetPt = it))
                                }
                            )
                            DefaultsSliderRow(
                                label = tr("Crop Mark Length"),
                                valueText = "${String.format(Locale.US, "%.1f", prefs.defaultCropMarkLengthPt)} pt",
                                value = prefs.defaultCropMarkLengthPt.coerceIn(4f, 36f),
                                valueRange = 4f..36f,
                                accent = accent,
                                titleColor = titleColor,
                                subColor = subColor,
                                onValueChange = {
                                    savedToastVisible = false
                                    onUpdatePrefs(prefs.copy(defaultCropMarkLengthPt = it))
                                }
                            )
                            DefaultsSliderRow(
                                label = tr("Hairline Stroke Weight"),
                                valueText = "${String.format(Locale.US, "%.2f", prefs.defaultCropMarkWeightPt)} pt",
                                value = prefs.defaultCropMarkWeightPt.coerceIn(0.25f, 3.0f),
                                valueRange = 0.25f..3.0f,
                                accent = accent,
                                titleColor = titleColor,
                                subColor = subColor,
                                onValueChange = {
                                    savedToastVisible = false
                                    onUpdatePrefs(prefs.copy(defaultCropMarkWeightPt = it))
                                }
                            )
                        }
                    }

                    DefaultsSwitchRow(
                        title = tr("Show Bleed Guides"),
                        subtitle = tr("Displays magenta outer bleed boundary"),
                        checked = prefs.defaultShowBleedGuide,
                        titleColor = titleColor,
                        subColor = subColor,
                        onCheckedChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultShowBleedGuide = it))
                        }
                    )

                    DefaultsSliderRow(
                        label = tr("Bleed Extension Width"),
                        valueText = "${String.format(Locale.US, "%.1f", prefs.defaultBleedPt)} pt",
                        value = prefs.defaultBleedPt.coerceIn(0f, 24f),
                        valueRange = 0f..24f,
                        accent = colorful.magenta,
                        titleColor = titleColor,
                        subColor = subColor,
                        onValueChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultBleedPt = it))
                        }
                    )

                    DefaultsSwitchRow(
                        title = tr("Show Safe Zone Overlay"),
                        subtitle = tr("Highlights inner printable safe margin"),
                        checked = prefs.defaultShowSafeZoneGuide,
                        titleColor = titleColor,
                        subColor = subColor,
                        onCheckedChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultShowSafeZoneGuide = it))
                        }
                    )

                    DefaultsSliderRow(
                        label = tr("Inner Safe Zone Margin"),
                        valueText = "${String.format(Locale.US, "%.1f", prefs.defaultSafeMarginPt)} pt",
                        value = prefs.defaultSafeMarginPt.coerceIn(0f, 36f),
                        valueRange = 0f..36f,
                        accent = colorful.emerald,
                        titleColor = titleColor,
                        subColor = subColor,
                        onValueChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultSafeMarginPt = it))
                        }
                    )

                    HorizontalDivider(color = dividerColor)

                    DefaultsSwitchRow(
                        title = tr("Stamp Sheet Page Numbers"),
                        subtitle = tr("Print sheet folio numbers in the bottom margin"),
                        checked = prefs.defaultShowSheetPageNumbers,
                        titleColor = titleColor,
                        subColor = subColor,
                        onCheckedChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultShowSheetPageNumbers = it))
                        }
                    )

                    DefaultsSwitchRow(
                        title = tr("Show Source Page Number Badges"),
                        subtitle = tr("Display source page index on workspace preview cells"),
                        checked = prefs.defaultShowOriginalBadge,
                        titleColor = titleColor,
                        subColor = subColor,
                        onCheckedChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultShowOriginalBadge = it))
                        }
                    )
                }
            }
        }

        // 4. ODD FINAL PAGE, PRINTER SLUG, WATERMARK & METADATA
        if (sectionFilter == 0 || sectionFilter == 4) {
            StudioGlassCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier.padding(if (compactMode) 12.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DefaultsSectionHeader(
                        icon = Icons.Default.AspectRatio,
                        title = tr("Odd Final Page, Slug & Watermark"),
                        subtitle = tr("Leftover final page expansion, job slug & global watermark"),
                        accent = colorful.amber,
                        titleColor = titleColor,
                        subColor = subColor
                    )

                    DefaultsSwitchRow(
                        title = tr("Expand Final Odd Page to Empty Space"),
                        subtitle = tr("Stretches a leftover final page across remaining cells"),
                        checked = prefs.defaultExpandOddFinalPage,
                        titleColor = titleColor,
                        subColor = subColor,
                        onCheckedChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultExpandOddFinalPage = it))
                        }
                    )

                    AnimatedVisibility(
                        visible = prefs.defaultExpandOddFinalPage,
                        enter = expressiveSpringExpand(),
                        exit = expressiveSpringShrink()
                    ) {
                        DefaultsSwitchRow(
                            title = tr("Auto-Rotate Expanded Final Page (90°)"),
                            subtitle = tr("Rotates the leftover page to maximize aspect fit"),
                            checked = prefs.defaultRotateExpandedOddPage,
                            titleColor = titleColor,
                            subColor = subColor,
                            onCheckedChange = {
                                savedToastVisible = false
                                onUpdatePrefs(prefs.copy(defaultRotateExpandedOddPage = it))
                            }
                        )
                    }

                    HorizontalDivider(color = dividerColor)

                    DefaultsSwitchRow(
                        title = tr("Print Job Control Slug"),
                        subtitle = tr("Stamp job metadata & timestamp in outer trim margin"),
                        checked = prefs.defaultShowPrinterSlug,
                        titleColor = titleColor,
                        subColor = subColor,
                        onCheckedChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultShowPrinterSlug = it))
                        }
                    )

                    HorizontalDivider(color = dividerColor)

                    Text(
                        text = tr("Default Sheet Watermark Stamp"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    OutlinedTextField(
                        value = prefs.defaultWatermarkText,
                        onValueChange = {
                            savedToastVisible = false
                            onUpdatePrefs(prefs.copy(defaultWatermarkText = it.take(48)))
                        },
                        label = { Text(tr("Watermark Text (empty for none)")) },
                        placeholder = { Text(tr("e.g. DRAFT, CONFIDENTIAL, PROOF")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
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
                                    val isPosSel = prefs.defaultWatermarkPosition == pos
                                    FilterChip(
                                        selected = isPosSel,
                                        onClick = {
                                            savedToastVisible = false
                                            onUpdatePrefs(prefs.copy(defaultWatermarkPosition = pos))
                                        },
                                        colors = themedFilterChipColors(colorful.amber),
                                        border = themedFilterChipBorder(isPosSel, colorful.amber),
                                        label = { Text(tr(pos.label), fontSize = 11.sp, maxLines = 1) }
                                    )
                                }
                            }
                            DefaultsSliderRow(
                                label = tr("Watermark Opacity"),
                                valueText = "${(prefs.defaultWatermarkOpacity * 100).roundToInt()}%",
                                value = prefs.defaultWatermarkOpacity.coerceIn(0.05f, 0.80f),
                                valueRange = 0.05f..0.80f,
                                accent = colorful.amber,
                                titleColor = titleColor,
                                subColor = subColor,
                                onValueChange = {
                                    savedToastVisible = false
                                    onUpdatePrefs(prefs.copy(defaultWatermarkOpacity = it))
                                }
                            )
                        }
                    }

                    if (onOpenMetadataSettings != null) {
                        HorizontalDivider(color = dividerColor)
                        DefaultsSectionHeader(
                            icon = Icons.Default.Description,
                            title = tr("PDF Document Metadata"),
                            subtitle = if (prefs.defaultPdfAuthor.isNotBlank() || prefs.defaultPdfKeywords.isNotBlank()) {
                                "${tr("Author")}: ${prefs.defaultPdfAuthor.ifBlank { "—" }} • ${tr("Keywords")}: ${prefs.defaultPdfKeywords.ifBlank { "—" }}"
                            } else {
                                tr("Title, Author, Subject & Keywords embedded in exported PDFs")
                            },
                            accent = colorful.indigo,
                            titleColor = titleColor,
                            subColor = subColor
                        )
                        Button(
                            onClick = onOpenMetadataSettings,
                            shape = RoundedCornerShape(14.dp),
                            border = themedButtonBorder(colorful.indigo),
                            colors = themedButtonColors(colorful.indigo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("live_defaults_open_metadata_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Configure PDF Metadata"), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 5. SAVE & APPLY DEFAULTS ACTION CARD
        StudioGlassCard(cornerRadius = 22.dp, accentBorder = accent) {
            Column(
                modifier = Modifier.padding(if (compactMode) 12.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DefaultsSectionHeader(
                    icon = Icons.Default.DisplaySettings,
                    title = tr("Save & Apply Imposition Defaults"),
                    subtitle = tr("Persist these defaults for future documents and apply immediately"),
                    accent = accent,
                    titleColor = titleColor,
                    subColor = subColor
                )

                DefaultsSwitchRow(
                    title = tr("Apply to Current Document Now"),
                    subtitle = tr("Updates the live workspace sheet immediately when saving"),
                    checked = applyToCurrent,
                    titleColor = titleColor,
                    subColor = subColor,
                    onCheckedChange = { applyToCurrent = it }
                )

                if (draftsCount > 0) {
                    DefaultsSwitchRow(
                        title = "${tr("Apply to All Saved Drafts")} ($draftsCount)",
                        subtitle = tr("Updates imposition defaults across all saved drafts"),
                        checked = applyToAllDrafts,
                        titleColor = titleColor,
                        subColor = subColor,
                        onCheckedChange = { applyToAllDrafts = it }
                    )
                }

                AnimatedVisibility(visible = savedToastVisible) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorful.emerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = colorful.emerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (applyToCurrent) tr("Imposition defaults saved & applied to live sheet") else tr("Imposition defaults saved for new documents"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                maxLines = 2
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            savedToastVisible = false
                            onResetDefaults()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = themedOutlinedButtonBorder(colorful.coral),
                        colors = themedOutlinedButtonColors(colorful.coral),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("live_defaults_reset_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("Reset"), fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveDefaults(prefs, applyToCurrent, applyToAllDrafts)
                            savedToastVisible = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = themedButtonBorder(accent),
                        colors = themedButtonColors(accent),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("live_defaults_save_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (applyToCurrent) tr("Save & Apply") else tr("Save Defaults"),
                            fontWeight = FontWeight.ExtraBold,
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
private fun DefaultsSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    titleColor: Color,
    subColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DefaultsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    titleColor: Color,
    subColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DefaultsSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    titleColor: Color,
    subColor: Color,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                softWrap = false
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = subColor.copy(alpha = 0.28f)
            )
        )
    }
}
