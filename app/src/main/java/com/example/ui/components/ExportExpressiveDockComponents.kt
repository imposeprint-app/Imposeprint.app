package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import com.example.model.ExportFormat
import com.example.model.ExportFormatCategory
import com.example.model.ExportImageColorMode
import com.example.model.ExportOptions
import com.example.model.HtmlExportTheme
import com.example.model.OfficeExportMode
import com.example.model.PdfOptimizationPreset
import com.example.model.PptxSlideAspect
import com.example.model.SheetSelectionMode
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.ComposedSheet
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLightCanvasTone
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalStudioAdaptiveMetrics
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.StudioMonoFontFamily
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.util.SheetExportFilter
import com.example.util.tr
import java.util.Locale

/**
 * Clean 2-tab segmented switcher for Portrait Export Studio so Preview always has generous space
 * while Format & Prepress tools sit in an organized, uncluttered scrollable tab.
 */
@Composable
internal fun ExportSectionTabSwitcher(
    selectedTab: Int,
    formatSummary: String,
    activePrepressCount: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLightTone = LocalIsLightCanvasTone.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    ExportGlassSurface(
        cornerRadius = 16.dp,
        strongRim = false,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple(0, tr("Sheet Preview"), Icons.Default.Visibility),
                Triple(
                    1,
                    if (activePrepressCount > 0) "${tr("Format & Prepress")} ($activePrepressCount)" else tr("Format & Prepress"),
                    Icons.Default.Tune
                )
            )
            tabs.forEach { (idx, label, icon) ->
                val isSelected = selectedTab == idx
                val interaction = remember { MutableInteractionSource() }
                val activeBg = when {
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
                val fg = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .tactileSpringPress(interaction, pressedScale = 0.96f)
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(activeBg, RoundedCornerShape(12.dp))
                                    .then(
                                        Modifier
                                    )
                            } else Modifier
                        )
                        .clickable(interactionSource = interaction, indication = null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(idx)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag(if (idx == 0) "export_tab_preview" else "export_tab_settings"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single-line clickable summary banner shown above the Preview so users always see
 * their active format, quality/DPI, and ink estimate without cluttering the preview canvas.
 */
@Composable
internal fun ExportCompactSummaryChipBar(
    formatLabel: String,
    qualitySummary: String,
    inkPercent: Float,
    watermarkPreset: String,
    onEditSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLightTone = LocalIsLightCanvasTone.current
    val titleColor = MaterialTheme.colorScheme.onSurface
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary

    ExportGlassSurface(
        cornerRadius = 16.dp,
        strongRim = false,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onEditSettings)
            .testTag("export_compact_summary_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val summaryParts = buildList {
                add(formatLabel)
                add(qualitySummary)
                add("${tr("Ink")} ~${"%.1f".format(Locale.US, inkPercent)}%")
                if (watermarkPreset.isNotBlank()) add(tr(watermarkPreset))
            }.joinToString(" • ")

            Text(
                text = summaryParts,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = tr("Change"),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Streamlined Prepress Quick Pills Row with zero duplicate feature slips:
 * - When [isDrawerInline] is true (Portrait Tab 1 where Watermark, Paper Stock & Security are already
 *   expanded directly below), shows only unique top-level items: Ink readout + Eco Toner toggle + Edit PDF Metadata.
 * - When [isDrawerInline] is false (Landscape collapsible drawer), shows Prepress Tools toggle (with Ink %),
 *   Eco Toner toggle, and Edit PDF Metadata — never repeating Watermark or Paper Stock chips.
 */
@Composable
internal fun ExportExpressivePrepressPillsRow(
    estimatedInkPercent: Float,
    isEcoTonerMode: Boolean,
    watermarkPreset: String,
    paperGsm: Int,
    calculatedSpineMm: Float,
    showPrepressBar: Boolean,
    hasMetadata: Boolean,
    sanitizeMetadata: Boolean,
    pdfAuthor: String,
    onTogglePrepressBar: () -> Unit,
    onToggleEcoToner: () -> Unit,
    onOpenMetadataSettings: () -> Unit,
    isDrawerInline: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLightTone = LocalIsLightCanvasTone.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val chevronRot by animateFloatAsState(
        targetValue = if (showPrepressBar) 180f else 0f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatial),
        label = "prepress_chevron"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Ink Coverage readout (collapsible drawer toggle in Landscape; clean info badge when inline in Portrait)
        if (isDrawerInline) {
            val badgeBg = when {
                else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            }
            val badgeFg = MaterialTheme.colorScheme.onSurfaceVariant
            Surface(
                shape = CircleShape,
                color = badgeBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("export_ink_prepress_pill")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "${tr("Ink")} ~${"%.1f".format(Locale.US, estimatedInkPercent)}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        } else {
            val activeToolsHint = buildString {
                append("${tr("Prepress")} • ${tr("Ink")} ~${"%.1f".format(Locale.US, estimatedInkPercent)}%")
            }
            ExportExpressiveOptionPill(
                text = activeToolsHint,
                isSelected = showPrepressBar,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(chevronRot)
                    )
                },
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePrepressBar()
                },
                modifier = Modifier.testTag("export_ink_prepress_pill")
            )
        }

        // 2. Standard Ink / Eco Toner toggle
        ExportExpressiveOptionPill(
            text = if (isEcoTonerMode) tr("Eco Toner ON") else tr("Standard Ink"),
            isSelected = isEcoTonerMode,
            accentTint = LocalThemeColorfulPalette.current.emerald,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleEcoToner()
            },
            modifier = Modifier.testTag("export_eco_toner_pill")
        )

        // 3. Edit PDF Document Info / Metadata (Author, Subject, Keywords)
        val metaLabel = when {
            sanitizeMetadata -> tr("Info: Stripped")
            pdfAuthor.isNotBlank() -> "${tr("Author")}: $pdfAuthor"
            hasMetadata -> tr("Document Info ON")
            else -> tr("Document Info")
        }
        ExportExpressiveOptionPill(
            text = metaLabel,
            isSelected = hasMetadata || sanitizeMetadata,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenMetadataSettings()
            },
            modifier = Modifier.testTag("export_metadata_settings_button")
        )
    }
}

/**
 * Preview Controls Row: [2D Sheet] [3D Book] [• Marks OFF/ON] [Fullscreen] [Guillotine Trim]
 */
@Composable
internal fun ExportExpressivePreviewControlsRow(
    is3DPreviewMode: Boolean,
    previewWithMarks: Boolean,
    isSimulatingTrimCut: Boolean,
    onSelect2D: () -> Unit,
    onSelect3D: () -> Unit,
    onToggleMarks: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onToggleTrimSimulation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLightTone = LocalIsLightCanvasTone.current
    val colorful = LocalThemeColorfulPalette.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExportExpressiveModePill(
            text = tr("2D Sheet"),
            isActive = !is3DPreviewMode,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect2D()
            },
            modifier = Modifier.testTag("export_mode_2d_pill")
        )

        ExportExpressiveModePill(
            text = tr("3D Book"),
            isActive = is3DPreviewMode,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect3D()
            },
            modifier = Modifier.testTag("export_mode_3d_pill")
        )

        if (!is3DPreviewMode) {
            val marksInteraction = remember { MutableInteractionSource() }
            val marksDotColor = if (previewWithMarks) colorful.emerald else {
                primaryColor.copy(alpha = 0.55f)
            }
            val marksBg = when {
                previewWithMarks -> colorful.emerald.copy(alpha = 0.16f)
                else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            }
            val marksTextColor = when {
                previewWithMarks -> colorful.emerald.ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
                else -> MaterialTheme.colorScheme.onSurface
            }

            Row(
                modifier = Modifier
                    .height(38.dp)
                    .tactileSpringPress(marksInteraction, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .background(marksBg, CircleShape)
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                if (previewWithMarks) colorful.emerald.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.8f),
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .clickable(interactionSource = marksInteraction, indication = null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleMarks()
                    }
                    .padding(horizontal = 12.dp)
                    .testTag("export_marks_toggle_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(marksDotColor)
                )
                Text(
                    text = if (previewWithMarks) tr("Marks ON") else tr("Marks OFF"),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.Bold,
                    color = marksTextColor,
                    maxLines = 1
                )
            }

            ExportExpressiveIconSquare(
                icon = Icons.Default.Fullscreen,
                contentDescription = tr("Fullscreen"),
                tint = colorful.violet.ensureWcagContrastOver(MaterialTheme.colorScheme.surfaceContainerHigh, ContrastEngine.WCAG_UI_COMPONENT_AA),
                accentColor = colorful.violet,
                isActive = false,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenFullscreen()
                },
                modifier = Modifier.testTag("preview_fullscreen_btn")
            )

            ExportExpressiveIconSquare(
                icon = Icons.Default.CropFree,
                contentDescription = tr("Simulate Guillotine Trim"),
                tint = colorful.cyan.ensureWcagContrastOver(MaterialTheme.colorScheme.surfaceContainerHigh, ContrastEngine.WCAG_UI_COMPONENT_AA),
                accentColor = colorful.cyan,
                isActive = isSimulatingTrimCut,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleTrimSimulation()
                },
                modifier = Modifier.testTag("preview_guillotine_trim_btn")
            )
        }
    }
}

/**
 * Framed Sheet Preview Showcase: Dark Charcoal Bezel in M3 Expressive; Luminous Frosted Glass Frame in Expressive.
 */
@Composable
internal fun ExportExpressivePreviewFrame(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isLightTone = LocalIsLightCanvasTone.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)

    val frameShape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp)
    Surface(
            shape = frameShape,
            color = Color(0xFF151926),
            border = BorderStroke(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.16f)
            ),
            shadowElevation = 8.dp,
            modifier = modifier
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
}

/**
 * Horizontal Sheet Selector Pills: Sheet 1 | Sheet 2 | Sheet 3 | Sheet 4
 */
@Composable
internal fun ExportExpressiveSheetSelectorRow(
    filteredSheets: List<ComposedSheet>,
    selectedIndex: Int,
    onSelectSheet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        itemsIndexed(filteredSheets) { index, _ ->
            ExportExpressiveModePill(
                text = "${tr("Sheet")} ${index + 1}",
                isActive = index == selectedIndex,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectSheet(index)
                },
                modifier = Modifier.testTag("export_sheet_pill_${index + 1}")
            )
        }
    }
}

/**
 * Floating Bottom Delivery Dock:
 * Status Line ("Ready to Export: N sheets" + clickable "Full Duplex Set" filter cycler)
 * Row 1: Save PDF (vibrant gradient) | Drive (frosted pill)
 * Row 2: Share | Print | Draft
 */
@Composable
internal fun ExportExpressiveDeliveryDock(
    activeSheetCount: Int,
    exportSheetCount: Int = activeSheetCount,
    selectedFilter: SheetExportFilter,
    selectedFormat: ExportFormat = ExportFormat.PDF,
    isExporting: Boolean,
    exportError: String?,
    onCycleDuplexFilter: () -> Unit,
    onSavePdf: () -> Unit,
    onSaveToDrive: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onSaveDraft: () -> Unit,
    onRetryExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLightTone = LocalIsLightCanvasTone.current
    val colorful = LocalThemeColorfulPalette.current
    val adaptiveMetrics = LocalStudioAdaptiveMetrics.current
    val isCompactLandscape = adaptiveMetrics.isCompactHeight
    val refSurface = MaterialTheme.colorScheme.surface
    val titleColor = MaterialTheme.colorScheme.onSurface
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant
    val duplexAccent = MaterialTheme.colorScheme.primary.ensureWcagContrastOver(refSurface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val canExport = exportSheetCount > 0
    val primaryDockHeight = if (isCompactLandscape) 44.dp else 52.dp
    val secondaryDockHeight = if (isCompactLandscape) 42.dp else 48.dp

    ExportGlassSurface(
        cornerRadius = if (isCompactLandscape) 22.dp else 28.dp,
        strongRim = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompactLandscape) 10.dp else 14.dp, vertical = if (isCompactLandscape) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 7.dp else 10.dp)
        ) {
            if (isExporting) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SignatureWeaveLoadingAnimation(size = 72.dp)
                    Text(
                        text = "${tr("Generating")} ${selectedFormat.shortLabel}…",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = duplexAccent
                    )
                    Text(
                        text = tr("Rendering pages & packaging output file"),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor
                    )
                }
            } else if (exportError != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = exportError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Button(
                            onClick = onRetryExport,
                            colors = themedButtonColors(accent = colorful.coral),
                            border = themedButtonBorder(accent = colorful.coral),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(tr("Retry"))
                        }
                    }
                }
            } else {
                // Status Line: Ready to Export + Clickable Duplex Pass Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val statusText = if (canExport) {
                        "${tr("Ready to Export")}: $exportSheetCount ${if (exportSheetCount == 1) tr("sheet") else tr("sheets")}"
                    } else {
                        tr("Adjust sheet range to export")
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.Medium,
                        fontStyle = FontStyle.Italic,
                        color = if (canExport) titleColor.copy(alpha = 0.88f) else MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val duplexLabel = when (selectedFilter) {
                        SheetExportFilter.ALL -> tr("Full Duplex Set")
                        SheetExportFilter.FRONT_ONLY -> tr("Pass 1 (Odd Fronts)")
                        SheetExportFilter.BACK_ONLY -> tr("Pass 2 (Even Backs)")
                        SheetExportFilter.REVERSE_BACK_ONLY -> tr("Pass 2 (Reverse Even)")
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleDuplexFilter()
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier.testTag("export_duplex_cycle_button")
                    ) {
                        Text(
                            text = duplexLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = duplexAccent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                val primaryCtaBg = MaterialTheme.colorScheme.primary
                val primaryCtaFg = primaryCtaBg.bestContrastingForeground()
                val pillSurfaceBg = MaterialTheme.colorScheme.surfaceContainerHigh

                // Row 1: Save <FORMAT> (1-tap Quick Save) + Save As / Drive (SAF Picker)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExportDockPillButton(
                        label = "${tr("Save")} ${selectedFormat.shortLabel}",
                        icon = Icons.Default.Save,
                        iconTint = primaryCtaFg,
                        isPrimaryCta = true,
                        enabled = canExport,
                        height = primaryDockHeight,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSavePdf()
                        },
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("export_save_button")
                    )
                    ExportDockPillButton(
                        label = tr("Save As"),
                        icon = Icons.Default.FolderOpen,
                        iconTint = LocalThemeColorfulPalette.current.sky.ensureWcagContrastOver(pillSurfaceBg, ContrastEngine.WCAG_UI_COMPONENT_AA),
                        isPrimaryCta = false,
                        enabled = canExport,
                        height = primaryDockHeight,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveToDrive()
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("export_drive_button")
                    )
                }

                // Row 2: Share + Print + Compact Draft Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExportDockPillButton(
                        label = tr("Share"),
                        icon = Icons.Default.Share,
                        iconTint = (colorful.violet).ensureWcagContrastOver(pillSurfaceBg, ContrastEngine.WCAG_UI_COMPONENT_AA),
                        isPrimaryCta = false,
                        enabled = canExport,
                        height = secondaryDockHeight,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShare()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_share_button")
                    )
                    ExportDockPillButton(
                        label = tr("Print"),
                        icon = Icons.Default.Print,
                        iconTint = colorful.amber.ensureWcagContrastOver(pillSurfaceBg, ContrastEngine.WCAG_UI_COMPONENT_AA),
                        isPrimaryCta = false,
                        enabled = canExport,
                        height = secondaryDockHeight,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrint()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_print_button")
                    )
                    ExportDockIconOnlyPill(
                        icon = Icons.Default.Drafts,
                        contentDescription = tr("Save to Saved Drafts"),
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSaveDraft()
                        },
                        modifier = Modifier
                            .width(56.dp)
                            .height(secondaryDockHeight)
                            .testTag("export_draft_button")
                    )
                }
            }
        }
    }
}

@Composable
internal fun ExportExpressiveOptionPill(
    text: String,
    isSelected: Boolean,
    accentTint: Color? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLightTone = LocalIsLightCanvasTone.current
    val primaryColor = accentTint ?: MaterialTheme.colorScheme.primary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isSelected)
    val interaction = remember { MutableInteractionSource() }

    val bg = when {
        isSelected -> primaryColor.copy(alpha = 0.16f)
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
    }
    val fg = when {
        isSelected -> primaryColor.ensureWcagContrastOver(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 40.dp)
            .tactileSpringPress(interaction, pressedScale = 0.95f)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .then(
                Modifier.border(
                        width = if (isSelected) 1.3.dp else 1.dp,
                        color = if (isSelected) primaryColor.copy(alpha = 0.60f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingIcon != null) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides fg
            ) {
                trailingIcon()
            }
        }
    }
}

@Composable
private fun ExportExpressiveModePill(
    text: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLightTone = LocalIsLightCanvasTone.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isActive)
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isActive -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
        else -> Brush.horizontalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
    }
    val activeBgRef = primaryColor
    val fgColor by animateColorAsState(
        targetValue = when {
            isActive -> activeBgRef.bestContrastingForeground()
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "export_mode_pill_fg"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .tactileSpringPress(interaction, pressedScale = 0.94f)
            .shadow(
                elevation = if (!isActive) 0.dp else 4.dp,
                shape = CircleShape,
                ambientColor = primaryColor,
                spotColor = primaryColor
            )
            .clip(CircleShape)
            .background(bgBrush, CircleShape)
            .border(
                width = 1.dp,
                brush = when {
                    isActive -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    else -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)))
                },
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
            fontWeight = FontWeight.Bold,
            color = fgColor,
            maxLines = 1
        )
    }
}

@Composable
private fun ExportExpressiveIconSquare(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    accentColor: Color,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLightTone = LocalIsLightCanvasTone.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isActive)
    val interaction = remember { MutableInteractionSource() }

    val bg = when {
        isActive -> accentColor.copy(alpha = 0.20f)
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .tactileSpringPress(interaction, pressedScale = 0.92f)
            .clip(RoundedCornerShape(13.dp))
            .background(bg, RoundedCornerShape(13.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(accentColor.copy(alpha = 0.55f), accentColor.copy(alpha = 0.30f))
                ),
                shape = RoundedCornerShape(13.dp)
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun ExportDockPillButton(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    isPrimaryCta: Boolean,
    enabled: Boolean = true,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLightTone = LocalIsLightCanvasTone.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isPrimaryCta)
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isPrimaryCta -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
        else -> Brush.horizontalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
    }
    val ctaBgRef = primaryColor
    val fgColor = when {
        isPrimaryCta -> ctaBgRef.bestContrastingForeground()
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .tactileSpringPress(interaction, pressedScale = 0.95f)
            .shadow(
                elevation = if (!enabled) 0.dp else if (isPrimaryCta) 6.dp else 1.dp,
                shape = CircleShape,
                ambientColor = primaryColor,
                spotColor = primaryColor
            )
            .clip(CircleShape)
            .background(bgBrush, CircleShape)
            .border(
                width = 1.dp,
                brush = when {
                    isPrimaryCta -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    else -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)))
                },
                shape = CircleShape
            )
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = if (isPrimaryCta) 14.5.sp else 13.5.sp),
                fontWeight = FontWeight.ExtraBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExportDockIconOnlyPill(
    icon: ImageVector,
    contentDescription: String,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLightTone = LocalIsLightCanvasTone.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)
    val interaction = remember { MutableInteractionSource() }

    val bg = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .tactileSpringPress(interaction, pressedScale = 0.93f)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.88f), MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
                ),
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}
