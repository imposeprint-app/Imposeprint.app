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
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalStudioAdaptiveMetrics
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.liquidFrostedPanel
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

@Composable
internal fun ExportGlassSurface(
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    strongRim: Boolean = false,
    content: @Composable () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val colorful = LocalThemeColorfulPalette.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = strongRim)

    val bgColor = when {
        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.54f else 0.16f)
        isPureWhite -> Color(0xFFF8FAFC)
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val border = when {
        isLiquid -> BorderStroke(1.dp, specularRim)
        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    }

    Box(modifier = modifier) {
        if (isLiquid) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .liquidFrostedPanel(cornerRadius = cornerRadius, borderAlpha = 0.34f, isButton = false)
            )
        }
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = bgColor,
            border = border,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
        ) {
            content()
        }
    }
}

/**
 * Floating Header Capsule: Dynamic tonal format badge + Export & Delivery Title/Subtitle + Close X.
 */
@Composable
internal fun ExportExpressiveHeaderCapsule(
    subtitle: String,
    onDismiss: () -> Unit,
    selectedFormat: ExportFormat = ExportFormat.PDF,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val formatIcon = when {
        selectedFormat == ExportFormat.PDF -> Icons.Default.PictureAsPdf
        selectedFormat.isImageFormat -> Icons.Default.Image
        selectedFormat == ExportFormat.PPTX -> Icons.Default.Layers
        selectedFormat.isOfficeFormat -> Icons.Default.Description
        selectedFormat == ExportFormat.HTML || selectedFormat == ExportFormat.JSON -> Icons.Default.Code
        else -> Icons.Default.TextFields
    }

    ExportGlassSurface(
        cornerRadius = 20.dp,
        strongRim = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = formatIcon,
                    contentDescription = null,
                    tint = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tr("Export & Delivery"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("export_dialog_close")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = tr("Close Export Dialog"),
                    tint = titleColor.copy(alpha = 0.82f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Floating Filename Capsule Pill: Tonal doc icon + inline BasicTextField + optional Date Stamp chip + monospace extension.
 */
@Composable
internal fun ExportExpressiveFilenamePill(
    value: String,
    onValueChange: (String) -> Unit,
    extensionLabel: String = ".pdf",
    appendDateStamp: Boolean = false,
    onToggleAppendDateStamp: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val textColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val suffixColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.primary
    val docIconTint = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant

    ExportGlassSurface(
        cornerRadius = 18.dp,
        strongRim = false,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = docIconTint,
                modifier = Modifier.size(20.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = tr("Document name"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor.copy(alpha = 0.45f),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { onValueChange(it) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = textColor,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(suffixColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_filename_input")
                )
            }
            if (onToggleAppendDateStamp != null) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleAppendDateStamp()
                    },
                    shape = CircleShape,
                    color = if (appendDateStamp) {
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isLiquid && !isLightTone) 0.34f else 0.16f)
                    } else {
                        com.example.ui.theme.themedSettingsSubCardColor()
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (appendDateStamp) MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
                        else com.example.ui.theme.themedSettingsBorderColor()
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 32.dp)
                        .testTag("export_filename_date_toggle")
                ) {
                    Text(
                        text = if (appendDateStamp) tr("+Date ON") else tr("+Date"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (appendDateStamp) suffixColor else docIconTint,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
            Text(
                text = extensionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = StudioMonoFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = suffixColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Organized multi-format export selector grouped into 4 clear categories:
 * PDF | Images (JPG, PNG, WebP, BMP, TIFF) | Office (DOCX, PPTX, RTF) | Web & Text (HTML, MD, TXT, JSON)
 * with tailored format suboptions plus universal Sheet Scope & Duplex Pass controls.
 */
@Composable
internal fun ExportFormatSelectorPanel(
    selectedFormat: ExportFormat,
    onSelectFormat: (ExportFormat) -> Unit,
    imageQuality: Int,
    onSelectQuality: (Int) -> Unit,
    sheetSelectionMode: SheetSelectionMode = SheetSelectionMode.ALL_SHEETS,
    onSelectSheetSelectionMode: (SheetSelectionMode) -> Unit = {},
    sheetRangeSpec: String = "",
    onSheetRangeSpecChange: (String) -> Unit = {},
    selectedFilter: SheetExportFilter = SheetExportFilter.ALL,
    onSelectFilter: (SheetExportFilter) -> Unit = {},
    activeSheetCount: Int,
    exportSheetCount: Int = activeSheetCount,
    currentSheetNumber: Int,
    highResolutionPdf: Boolean = true,
    onToggleHighResolutionPdf: (Boolean) -> Unit = {},
    pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR,
    onSelectPdfOptimizationPreset: (PdfOptimizationPreset) -> Unit = {},
    pdfIntegritySummary: com.example.model.ExportIntegritySummary? = null,
    imageColorMode: ExportImageColorMode = ExportImageColorMode.ORIGINAL,
    onSelectImageColorMode: (ExportImageColorMode) -> Unit = {},
    officeExportMode: OfficeExportMode = OfficeExportMode.SMART_HYBRID,
    onSelectOfficeExportMode: (OfficeExportMode) -> Unit = {},
    pptxSlideAspect: PptxSlideAspect = PptxSlideAspect.WIDESCREEN_16_9,
    onSelectPptxSlideAspect: (PptxSlideAspect) -> Unit = {},
    includeComments: Boolean = true,
    onToggleIncludeComments: (Boolean) -> Unit = {},
    includeSpeakerNotes: Boolean = true,
    onToggleIncludeSpeakerNotes: (Boolean) -> Unit = {},
    insertPageBreaks: Boolean = true,
    onToggleInsertPageBreaks: (Boolean) -> Unit = {},
    htmlTheme: HtmlExportTheme = HtmlExportTheme.AUTO,
    onSelectHtmlTheme: (HtmlExportTheme) -> Unit = {},
    embedHtmlVisuals: Boolean = true,
    onToggleEmbedHtmlVisuals: (Boolean) -> Unit = {},
    includePageHeaders: Boolean = true,
    onToggleIncludePageHeaders: (Boolean) -> Unit = {},
    includeOcrDiagnostics: Boolean = false,
    onToggleIncludeOcrDiagnostics: (Boolean) -> Unit = {},
    officeIntegritySummary: com.example.model.OfficeExportIntegritySummary? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryAccent = MaterialTheme.colorScheme.primary
    val subCardBg = com.example.ui.theme.themedSettingsSubCardColor()
    val subCardBorder = com.example.ui.theme.themedSettingsBorder()

    var lastSelectedImageFormat by remember { mutableStateOf(if (selectedFormat.isImageFormat) selectedFormat else ExportFormat.JPG) }
    var lastSelectedOfficeFormat by remember { mutableStateOf(if (selectedFormat.isOfficeFormat) selectedFormat else ExportFormat.DOCX) }
    var lastSelectedWebTextFormat by remember { mutableStateOf(if (selectedFormat.isWebOrTextFormat) selectedFormat else ExportFormat.HTML) }
    if (selectedFormat.isImageFormat && lastSelectedImageFormat != selectedFormat) {
        lastSelectedImageFormat = selectedFormat
    }
    if (selectedFormat.isOfficeFormat && lastSelectedOfficeFormat != selectedFormat) {
        lastSelectedOfficeFormat = selectedFormat
    }
    if (selectedFormat.isWebOrTextFormat && lastSelectedWebTextFormat != selectedFormat) {
        lastSelectedWebTextFormat = selectedFormat
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. Top-level Category Pills: PDF | Images | Office | Web & Text
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExportFormatCategory.entries.forEach { category ->
                val isSel = selectedFormat.category == category
                val icon = when (category) {
                    ExportFormatCategory.PDF -> Icons.Default.PictureAsPdf
                    ExportFormatCategory.IMAGE -> Icons.Default.Image
                    ExportFormatCategory.OFFICE -> if (isSel && selectedFormat == ExportFormat.PPTX) Icons.Default.Layers else Icons.Default.Description
                    ExportFormatCategory.WEB_TEXT -> if (isSel && (selectedFormat == ExportFormat.HTML || selectedFormat == ExportFormat.JSON)) Icons.Default.Code else Icons.Default.TextFields
                }
                val pillLabel = if (isSel && category != ExportFormatCategory.PDF) {
                    "${tr(category.shortLabel)} (${selectedFormat.shortLabel})"
                } else {
                    tr(category.shortLabel)
                }
                val tag = when (category) {
                    ExportFormatCategory.PDF -> "export_format_pdf"
                    ExportFormatCategory.IMAGE -> "export_format_image_group"
                    ExportFormatCategory.OFFICE -> "export_format_office_group"
                    ExportFormatCategory.WEB_TEXT -> "export_format_web_text_group"
                }
                ExportExpressiveOptionPill(
                    text = pillLabel,
                    isSelected = isSel,
                    accentTint = primaryAccent,
                    trailingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = category.shortLabel,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val targetFormat = when (category) {
                            ExportFormatCategory.PDF -> ExportFormat.PDF
                            ExportFormatCategory.IMAGE -> lastSelectedImageFormat
                            ExportFormatCategory.OFFICE -> lastSelectedOfficeFormat
                            ExportFormatCategory.WEB_TEXT -> lastSelectedWebTextFormat
                        }
                        onSelectFormat(targetFormat)
                    },
                    modifier = Modifier.testTag(tag)
                )
            }
        }

        // 2. Category-Specific Suboptions Card
        when (selectedFormat.category) {
            ExportFormatCategory.PDF -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = subCardBg,
                    border = subCardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_pdf_options_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("PDF Quality Profile"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                            Text(
                                text = ".PDF",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = primaryAccent
                            )
                        }

                        if (pdfIntegritySummary != null && (pdfIntegritySummary.vectorPageCount > 0 || pdfIntegritySummary.rasterPageCount > 0)) {
                            val badgeTitle = when {
                                pdfIntegritySummary.usesDirectPageCloneFastPath -> tr("Direct PDF Clone (Zero Rasterization)")
                                pdfIntegritySummary.isPureVectorPdf -> tr("100% Native Vector Text & Graphics")
                                pdfIntegritySummary.vectorPageCount > 0 -> "${tr("Vector")} (${pdfIntegritySummary.vectorPageCount}) + ${tr("Photos")} (${pdfIntegritySummary.rasterPageCount})"
                                else -> "${tr("Compressed Scans")} (${pdfIntegritySummary.rasterPageCount})"
                            }
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = primaryAccent.copy(alpha = if (isLiquid && !isLightTone) 0.16f else 0.08f),
                                border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_pdf_vector_integrity_badge")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = tr("Vector Integrity Status"),
                                            tint = primaryAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = badgeTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = titleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "~${pdfIntegritySummary.formatEstimatedSize()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryAccent,
                                        maxLines = 1,
                                        softWrap = false
                                    )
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
                            PdfOptimizationPreset.entries.forEach { preset ->
                                val isSel = pdfOptimizationPreset == preset
                                ExportExpressiveOptionPill(
                                    text = tr(preset.shortLabel),
                                    isSelected = isSel,
                                    accentTint = primaryAccent,
                                    trailingIcon = if (preset == PdfOptimizationPreset.FEATHERLIGHT_CLEAR) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Verified,
                                                contentDescription = tr(preset.displayName),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectPdfOptimizationPreset(preset)
                                        onToggleHighResolutionPdf(preset != PdfOptimizationPreset.FEATHERLIGHT_CLEAR)
                                    },
                                    modifier = Modifier.testTag("export_pdf_preset_${preset.name.lowercase()}")
                                )
                            }
                        }
                        Text(
                            text = "${tr(pdfOptimizationPreset.displayName)} — ${tr(pdfOptimizationPreset.subtitle)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = subColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            ExportFormatCategory.IMAGE -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = subCardBg,
                    border = subCardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_image_formats_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Image File Type"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                            Text(
                                text = ".${selectedFormat.extension.uppercase(Locale.US)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = primaryAccent
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExportFormat.IMAGE_FORMATS.forEach { imgFmt ->
                                val isImgSel = selectedFormat == imgFmt
                                ExportExpressiveOptionPill(
                                    text = imgFmt.shortLabel,
                                    isSelected = isImgSel,
                                    accentTint = primaryAccent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        lastSelectedImageFormat = imgFmt
                                        onSelectFormat(imgFmt)
                                    },
                                    modifier = Modifier.testTag("export_format_${imgFmt.extension}")
                                )
                            }
                        }

                        Text(
                            text = "${tr(selectedFormat.displayName)} — ${tr(selectedFormat.description)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = subColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Image Color Pipeline
                        Text(
                            text = tr("Image Color Profile"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExportImageColorMode.entries.forEach { mode ->
                                ExportExpressiveOptionPill(
                                    text = tr(mode.shortLabel),
                                    isSelected = imageColorMode == mode,
                                    accentTint = primaryAccent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectImageColorMode(mode)
                                    },
                                    modifier = Modifier.testTag("export_image_color_${mode.name.lowercase()}")
                                )
                            }
                        }

                        ExportQualitySliderSection(
                            label = if (selectedFormat.isLosslessImage) tr("Output Resolution") else tr("Image Quality & Resolution"),
                            imageQuality = imageQuality,
                            isLosslessFormat = selectedFormat.isLosslessImage,
                            isWebp = selectedFormat == ExportFormat.WEBP,
                            isHybridMedia = false,
                            onSelectQuality = onSelectQuality,
                            titleColor = titleColor,
                            subColor = subColor,
                            primaryAccent = primaryAccent
                        )

                        if (exportSheetCount > 1) {
                            Text(
                                text = tr("Quick Save saves separate images to Pictures; Save As & Share package all sheets in one .zip archive."),
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            ExportFormatCategory.OFFICE -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = subCardBg,
                    border = subCardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_office_formats_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Office Document Type"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                            Text(
                                text = ".${selectedFormat.extension.uppercase(Locale.US)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = primaryAccent
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExportFormat.OFFICE_FORMATS.forEach { offFmt ->
                                ExportExpressiveOptionPill(
                                    text = offFmt.shortLabel,
                                    isSelected = selectedFormat == offFmt,
                                    accentTint = primaryAccent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        lastSelectedOfficeFormat = offFmt
                                        onSelectFormat(offFmt)
                                    },
                                    modifier = Modifier.testTag("export_format_${offFmt.extension}")
                                )
                            }
                        }

                        if (officeIntegritySummary != null) {
                            val extrasText = buildString {
                                if (includeComments && officeIntegritySummary.commentCount > 0) {
                                    append(" • ${officeIntegritySummary.commentCount} ${tr("comments")}")
                                }
                                if (includeSpeakerNotes && officeIntegritySummary.speakerNoteCount > 0) {
                                    append(" • ${officeIntegritySummary.speakerNoteCount} ${tr("notes")}")
                                }
                            }
                            val badgeTitle = when {
                                selectedFormat == ExportFormat.RTF -> "${tr("Universal Rich Text")} (${officeIntegritySummary.editableTextPageCount} ${tr("editable")})$extrasText"
                                officeExportMode == OfficeExportMode.SMART_HYBRID -> "${tr("Editable")} (${officeIntegritySummary.editableTextPageCount}) + ${tr("Media")}$extrasText"
                                officeExportMode == OfficeExportMode.PURE_EDITABLE_TEXT -> "${tr("Pure Editable Text Code")}$extrasText"
                                else -> tr("Exact Visual Layout Snapshot")
                            }
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = primaryAccent.copy(alpha = if (isLiquid && !isLightTone) 0.16f else 0.08f),
                                border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_office_code_integrity_badge")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = tr("Office Export Status"),
                                            tint = primaryAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = badgeTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = titleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "~${officeIntegritySummary.formatEstimatedSize()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryAccent,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (selectedFormat == ExportFormat.DOCX || selectedFormat == ExportFormat.PPTX) {
                            Text(
                                text = tr("Document Build Mode"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OfficeExportMode.entries.forEach { mode ->
                                    ExportExpressiveOptionPill(
                                        text = tr(mode.shortLabel),
                                        isSelected = officeExportMode == mode,
                                        accentTint = primaryAccent,
                                        trailingIcon = if (mode == OfficeExportMode.SMART_HYBRID) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Verified,
                                                    contentDescription = tr(mode.displayName),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectOfficeExportMode(mode)
                                        },
                                        modifier = Modifier.testTag("export_office_mode_${mode.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = "${tr(officeExportMode.displayName)} — ${tr(officeExportMode.subtitle)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "${tr(selectedFormat.displayName)} — ${tr(selectedFormat.description)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (selectedFormat == ExportFormat.PPTX) {
                            Text(
                                text = tr("Slide Aspect Ratio"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PptxSlideAspect.entries.forEach { aspect ->
                                    ExportExpressiveOptionPill(
                                        text = tr(aspect.shortLabel),
                                        isSelected = pptxSlideAspect == aspect,
                                        accentTint = primaryAccent,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectPptxSlideAspect(aspect)
                                        },
                                        modifier = Modifier.testTag("export_pptx_aspect_${aspect.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        val supportsOfficeTextExtras = selectedFormat == ExportFormat.RTF ||
                            officeExportMode != OfficeExportMode.VISUAL_SNAPSHOT
                        val supportsOfficePageBreaks = selectedFormat == ExportFormat.DOCX ||
                            selectedFormat == ExportFormat.RTF
                        if (supportsOfficeTextExtras || supportsOfficePageBreaks) {
                            // Office Content Toggles
                            Text(
                                text = tr("Included Content"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (supportsOfficeTextExtras) {
                                    ExportExpressiveOptionPill(
                                        text = if (includeComments) tr("Comments ON") else tr("Comments OFF"),
                                        isSelected = includeComments,
                                        accentTint = primaryAccent,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleIncludeComments(!includeComments)
                                        },
                                        modifier = Modifier.testTag("export_toggle_comments")
                                    )
                                    ExportExpressiveOptionPill(
                                        text = if (includeSpeakerNotes) tr("Speaker Notes ON") else tr("Speaker Notes OFF"),
                                        isSelected = includeSpeakerNotes,
                                        accentTint = primaryAccent,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleIncludeSpeakerNotes(!includeSpeakerNotes)
                                        },
                                        modifier = Modifier.testTag("export_toggle_speaker_notes")
                                    )
                                }
                                if (supportsOfficePageBreaks) {
                                    ExportExpressiveOptionPill(
                                        text = if (insertPageBreaks) tr("Page Breaks ON") else tr("Continuous Flow"),
                                        isSelected = insertPageBreaks,
                                        accentTint = primaryAccent,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleInsertPageBreaks(!insertPageBreaks)
                                        },
                                        modifier = Modifier.testTag("export_toggle_page_breaks")
                                    )
                                }
                            }
                        }

                        if ((selectedFormat == ExportFormat.DOCX || selectedFormat == ExportFormat.PPTX) &&
                            officeExportMode != OfficeExportMode.PURE_EDITABLE_TEXT
                        ) {
                            ExportQualitySliderSection(
                                label = tr("Embedded Media Quality"),
                                imageQuality = imageQuality,
                                isLosslessFormat = false,
                                isWebp = false,
                                isHybridMedia = officeExportMode == OfficeExportMode.SMART_HYBRID,
                                onSelectQuality = onSelectQuality,
                                titleColor = titleColor,
                                subColor = subColor,
                                primaryAccent = primaryAccent
                            )
                        }
                    }
                }
            }

            ExportFormatCategory.WEB_TEXT -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = subCardBg,
                    border = subCardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_web_text_formats_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Web & Text Format"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                            Text(
                                text = ".${selectedFormat.extension.uppercase(Locale.US)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = primaryAccent
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExportFormat.WEB_TEXT_FORMATS.forEach { webFmt ->
                                ExportExpressiveOptionPill(
                                    text = webFmt.shortLabel,
                                    isSelected = selectedFormat == webFmt,
                                    accentTint = primaryAccent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        lastSelectedWebTextFormat = webFmt
                                        onSelectFormat(webFmt)
                                    },
                                    modifier = Modifier.testTag("export_format_${webFmt.extension}")
                                )
                            }
                        }

                        Text(
                            text = "${tr(selectedFormat.displayName)} — ${tr(selectedFormat.description)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = subColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (selectedFormat == ExportFormat.HTML) {
                            Text(
                                text = tr("Web Page Theme"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HtmlExportTheme.entries.forEach { theme ->
                                    ExportExpressiveOptionPill(
                                        text = tr(theme.shortLabel),
                                        isSelected = htmlTheme == theme,
                                        accentTint = primaryAccent,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectHtmlTheme(theme)
                                        },
                                        modifier = Modifier.testTag("export_html_theme_${theme.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Text(
                            text = tr("Included Sections"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedFormat == ExportFormat.HTML) {
                                ExportExpressiveOptionPill(
                                    text = if (embedHtmlVisuals) tr("Sheet Images ON") else tr("Text Only"),
                                    isSelected = embedHtmlVisuals,
                                    accentTint = primaryAccent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleEmbedHtmlVisuals(!embedHtmlVisuals)
                                    },
                                    modifier = Modifier.testTag("export_html_embed_visuals")
                                )
                            }
                            if (selectedFormat == ExportFormat.HTML ||
                                selectedFormat == ExportFormat.MARKDOWN ||
                                selectedFormat == ExportFormat.TXT
                            ) {
                                ExportExpressiveOptionPill(
                                    text = if (includePageHeaders) tr("Page Headers ON") else tr("Headers OFF"),
                                    isSelected = includePageHeaders,
                                    accentTint = primaryAccent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleIncludePageHeaders(!includePageHeaders)
                                    },
                                    modifier = Modifier.testTag("export_toggle_page_headers")
                                )
                            }
                            ExportExpressiveOptionPill(
                                text = if (includeComments) tr("Comments ON") else tr("Comments OFF"),
                                isSelected = includeComments,
                                accentTint = primaryAccent,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleIncludeComments(!includeComments)
                                },
                                modifier = Modifier.testTag("export_toggle_comments")
                            )
                            ExportExpressiveOptionPill(
                                text = if (includeSpeakerNotes) tr("Speaker Notes ON") else tr("Speaker Notes OFF"),
                                isSelected = includeSpeakerNotes,
                                accentTint = primaryAccent,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleIncludeSpeakerNotes(!includeSpeakerNotes)
                                },
                                modifier = Modifier.testTag("export_toggle_speaker_notes")
                            )
                            if (selectedFormat == ExportFormat.TXT) {
                                ExportExpressiveOptionPill(
                                    text = if (includeOcrDiagnostics) tr("OCR Details ON") else tr("OCR Details OFF"),
                                    isSelected = includeOcrDiagnostics,
                                    accentTint = primaryAccent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleIncludeOcrDiagnostics(!includeOcrDiagnostics)
                                    },
                                    modifier = Modifier.testTag("export_toggle_ocr_diagnostics")
                                )
                            }
                        }

                        if (selectedFormat == ExportFormat.HTML && embedHtmlVisuals) {
                            ExportQualitySliderSection(
                                label = tr("Embedded Preview Quality"),
                                imageQuality = imageQuality,
                                isLosslessFormat = false,
                                isWebp = false,
                                isHybridMedia = true,
                                onSelectQuality = onSelectQuality,
                                titleColor = titleColor,
                                subColor = subColor,
                                primaryAccent = primaryAccent
                            )
                        }
                    }
                }
            }
        }

        // 3. Universal Sheet Scope & Duplex Print Pass Panel (applies to every format!)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = subCardBg,
            border = subCardBorder,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("export_sheet_scope_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Sheets & Duplex Pass"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor
                    )
                    Text(
                        text = if (exportSheetCount > 0) {
                            "$exportSheetCount / $activeSheetCount ${if (exportSheetCount == 1) tr("sheet") else tr("sheets")}"
                        } else {
                            tr("0 matched")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = if (exportSheetCount > 0) primaryAccent else MaterialTheme.colorScheme.error
                    )
                }

                // Sheet selection scope pills
                if (activeSheetCount > 1 || sheetSelectionMode != SheetSelectionMode.ALL_SHEETS) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExportExpressiveOptionPill(
                            text = "${tr("All Sheets")} ($activeSheetCount)",
                            isSelected = sheetSelectionMode == SheetSelectionMode.ALL_SHEETS,
                            accentTint = primaryAccent,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSheetSelectionMode(SheetSelectionMode.ALL_SHEETS)
                            },
                            modifier = Modifier.testTag("export_scope_all_sheets")
                        )
                        ExportExpressiveOptionPill(
                            text = "${tr("Current")} (#$currentSheetNumber)",
                            isSelected = sheetSelectionMode == SheetSelectionMode.CURRENT_SHEET,
                            accentTint = primaryAccent,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSheetSelectionMode(SheetSelectionMode.CURRENT_SHEET)
                            },
                            modifier = Modifier.testTag("export_scope_current_sheet")
                        )
                        ExportExpressiveOptionPill(
                            text = tr("Custom Range"),
                            isSelected = sheetSelectionMode == SheetSelectionMode.CUSTOM_RANGE,
                            accentTint = primaryAccent,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSheetSelectionMode(SheetSelectionMode.CUSTOM_RANGE)
                            },
                            modifier = Modifier.testTag("export_scope_custom_range")
                        )
                    }

                    if (sheetSelectionMode == SheetSelectionMode.CUSTOM_RANGE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isLiquid && !isLightTone) Color.Black.copy(alpha = 0.25f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (exportSheetCount == 0 && sheetRangeSpec.isNotBlank()) {
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
                                    } else {
                                        primaryAccent.copy(alpha = 0.40f)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = tr("Range"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = subColor
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (sheetRangeSpec.isEmpty()) {
                                    Text(
                                        text = "${tr("e.g.")} 1-${activeSheetCount.coerceAtMost(3)}, $activeSheetCount",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subColor.copy(alpha = 0.65f),
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = sheetRangeSpec,
                                    onValueChange = onSheetRangeSpecChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = StudioMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = titleColor
                                    ),
                                    cursorBrush = SolidColor(primaryAccent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("export_custom_range_input")
                                )
                            }
                            Text(
                                text = "1–$activeSheetCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                                color = subColor
                            )
                        }
                    }
                }

                // Duplex Print Pass selector (always clear and directly selectable)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val passItems = listOf(
                        SheetExportFilter.ALL to tr("Full Set"),
                        SheetExportFilter.FRONT_ONLY to tr("Odd Fronts"),
                        SheetExportFilter.BACK_ONLY to tr("Even Backs"),
                        SheetExportFilter.REVERSE_BACK_ONLY to tr("Reverse Backs")
                    )
                    passItems.forEach { (filterItem, label) ->
                        ExportExpressiveOptionPill(
                            text = label,
                            isSelected = selectedFilter == filterItem,
                            accentTint = primaryAccent,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectFilter(filterItem)
                            },
                            modifier = Modifier.testTag("export_pass_${filterItem.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportQualitySliderSection(
    label: String,
    imageQuality: Int,
    isLosslessFormat: Boolean,
    isWebp: Boolean,
    isHybridMedia: Boolean,
    onSelectQuality: (Int) -> Unit,
    titleColor: Color,
    subColor: Color,
    primaryAccent: Color
) {
    val haptic = LocalHapticFeedback.current
    val clampedQ = imageQuality.coerceIn(ExportOptions.MIN_QUALITY, ExportOptions.MAX_QUALITY)
    val targetDpi = ExportOptions.computeTargetDpi(clampedQ)
    val qualityBadge = when {
        isLosslessFormat -> "${tr("Lossless")} • $targetDpi DPI"
        isWebp -> if (clampedQ >= 100) "${tr("Lossless")} • $targetDpi DPI" else "$clampedQ% • $targetDpi DPI"
        isHybridMedia -> "${tr("Media")} $clampedQ%"
        else -> "$clampedQ% • $targetDpi DPI"
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = qualityBadge,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = primaryAccent,
                maxLines = 1,
                softWrap = false
            )
        }
        Slider(
            value = clampedQ.toFloat(),
            onValueChange = { raw ->
                val snapped = (raw / 5f).roundToInt() * 5
                val nextQ = snapped.coerceIn(ExportOptions.MIN_QUALITY, ExportOptions.MAX_QUALITY)
                if (nextQ != imageQuality) {
                    onSelectQuality(nextQ)
                }
            },
            valueRange = ExportOptions.MIN_QUALITY.toFloat()..ExportOptions.MAX_QUALITY.toFloat(),
            steps = 13,
            colors = SliderDefaults.colors(
                thumbColor = primaryAccent,
                activeTrackColor = primaryAccent,
                inactiveTrackColor = subColor.copy(alpha = 0.24f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .testTag("export_quality_slider")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val presetItems = if (isLosslessFormat) {
                listOf(
                    60 to "${ExportOptions.computeTargetDpi(60)} DPI",
                    85 to "${ExportOptions.computeTargetDpi(85)} DPI",
                    100 to "${ExportOptions.computeTargetDpi(100)} DPI"
                )
            } else {
                listOf(60 to "60%", 85 to "85%", 100 to "100%")
            }
            presetItems.forEach { (q, lbl) ->
                ExportExpressiveOptionPill(
                    text = lbl,
                    isSelected = clampedQ == q,
                    accentTint = primaryAccent,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectQuality(q)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_quality_preset_$q")
                )
            }
        }
    }
}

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
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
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
                    isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.72f else 0.24f)
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
                val fg = when {
                    isLiquid && !isLightTone -> Color.White.copy(alpha = if (isSelected) 1f else 0.78f)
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
                                        if (isLiquid) Modifier.border(1.dp, specularRim, RoundedCornerShape(12.dp))
                                        else Modifier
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
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val accent = if (isLiquid && !isLightTone) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary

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
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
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
                isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.56f else 0.14f)
                else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            }
            val badgeFg = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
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
            accentTint = Color(0xFF10B981),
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
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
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
            val marksDotColor = if (previewWithMarks) Color(0xFF22C55E) else {
                if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.55f) else primaryColor.copy(alpha = 0.55f)
            }
            val marksBg = when {
                isLiquid -> Color.White.copy(alpha = if (previewWithMarks) 0.28f else if (isLightTone) 0.48f else 0.16f)
                previewWithMarks -> Color(0xFF22C55E).copy(alpha = 0.16f)
                else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            }
            val marksTextColor = when {
                isLiquid && !isLightTone -> Color.White
                previewWithMarks -> Color(0xFF15803D)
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
                        brush = if (isLiquid) specularRim else Brush.linearGradient(
                            listOf(
                                if (previewWithMarks) Color(0xFF22C55E).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.8f),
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
                tint = if (isLiquid) {
                    if (isLightTone) colorful.violet.ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_UI_COMPONENT_AA) else Color.White
                } else {
                    colorful.violet.ensureWcagContrastOver(MaterialTheme.colorScheme.surfaceContainerHigh, ContrastEngine.WCAG_UI_COMPONENT_AA)
                },
                accentColor = if (isLiquid && !isLightTone) Color(0xFF38BDF8) else colorful.violet,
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
                tint = if (isLiquid) {
                    if (isLightTone) colorful.cyan.ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_UI_COMPONENT_AA) else Color(0xFF7DD3FC)
                } else {
                    colorful.cyan.ensureWcagContrastOver(MaterialTheme.colorScheme.surfaceContainerHigh, ContrastEngine.WCAG_UI_COMPONENT_AA)
                },
                accentColor = if (isLiquid && !isLightTone) Color(0xFF00E5FF) else colorful.cyan,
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
 * Framed Sheet Preview Showcase: Dark Charcoal Bezel in M3 Expressive; Luminous Frosted Glass Frame in Liquid Glass.
 */
@Composable
internal fun ExportExpressivePreviewFrame(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)

    val frameShape = RoundedCornerShape(22.dp)
    if (isLiquid) {
        Box(
            modifier = modifier
                .clip(frameShape)
                .liquidFrostedPanel(cornerRadius = 22.dp, borderAlpha = 0.36f, isButton = false)
                .background(Color.White.copy(alpha = if (isLightTone) 0.42f else 0.14f), frameShape)
                .border(1.3.dp, specularRim, frameShape)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    } else {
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
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val adaptiveMetrics = LocalStudioAdaptiveMetrics.current
    val isCompactLandscape = adaptiveMetrics.isCompactHeight
    val refSurface = if (isLiquid && !isLightTone) Color(0xFF0F172A) else MaterialTheme.colorScheme.surface
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.84f) else MaterialTheme.colorScheme.onSurfaceVariant
    val duplexAccent = if (isLiquid && !isLightTone) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary.ensureWcagContrastOver(refSurface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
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

                val primaryCtaBg = if (isLiquid) Color(0xFF0369A1) else MaterialTheme.colorScheme.primary
                val primaryCtaFg = primaryCtaBg.bestContrastingForeground()
                val pillSurfaceBg = if (isLiquid && !isLightTone) Color(0xFF1E293B) else MaterialTheme.colorScheme.surfaceContainerHigh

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
                        iconTint = Color(0xFF0284C7).ensureWcagContrastOver(pillSurfaceBg, ContrastEngine.WCAG_UI_COMPONENT_AA),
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
                        iconTint = (if (isLiquid && !isLightTone) Color(0xFF38BDF8) else colorful.violet).ensureWcagContrastOver(pillSurfaceBg, ContrastEngine.WCAG_UI_COMPONENT_AA),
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
                        iconTint = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun ExportExpressiveOptionPill(
    text: String,
    isSelected: Boolean,
    accentTint: Color? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val primaryColor = accentTint ?: MaterialTheme.colorScheme.primary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isSelected)
    val interaction = remember { MutableInteractionSource() }

    val bg = when {
        isLiquid && isLightTone -> if (isSelected) Color.White.copy(alpha = 0.84f) else Color.White.copy(alpha = 0.54f)
        isLiquid -> if (isSelected) primaryColor.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.14f)
        isSelected -> primaryColor.copy(alpha = 0.16f)
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
    }
    val fg = when {
        isLiquid && !isLightTone -> Color.White
        isSelected -> primaryColor.ensureWcagContrastOver(
            if (isLiquid) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.surfaceContainerHigh,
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
                if (isLiquid) {
                    Modifier.border(
                        width = if (isSelected) 1.3.dp else 1.dp,
                        brush = if (isSelected) Brush.horizontalGradient(listOf(primaryColor.copy(alpha = 0.85f), primaryColor.copy(alpha = 0.50f))) else specularRim,
                        shape = CircleShape
                    )
                } else {
                    Modifier.border(
                        width = if (isSelected) 1.3.dp else 1.dp,
                        color = if (isSelected) primaryColor.copy(alpha = 0.60f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
                }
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
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isActive)
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isLiquid && isActive -> Brush.horizontalGradient(
            listOf(Color(0xFF38BDF8).copy(alpha = 0.88f), Color(0xFF0284C7).copy(alpha = 0.95f))
        )
        isLiquid -> Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = if (isLightTone) 0.50f else 0.16f),
                Color.White.copy(alpha = if (isLightTone) 0.36f else 0.12f)
            )
        )
        isActive -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
        else -> Brush.horizontalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
    }
    val activeBgRef = if (isLiquid) Color(0xFF0284C7) else primaryColor
    val fgColor by animateColorAsState(
        targetValue = when {
            isActive -> activeBgRef.bestContrastingForeground()
            isLiquid -> if (isLightTone) MaterialTheme.colorScheme.onSurface else Color.White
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
                elevation = if (isLiquid || !isActive) 0.dp else 4.dp,
                shape = CircleShape,
                ambientColor = primaryColor,
                spotColor = primaryColor
            )
            .clip(CircleShape)
            .background(bgBrush, CircleShape)
            .border(
                width = 1.dp,
                brush = when {
                    isLiquid -> specularRim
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
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isActive)
    val interaction = remember { MutableInteractionSource() }

    val bg = when {
        isLiquid -> if (isActive) accentColor.copy(alpha = 0.35f) else Color.White.copy(alpha = if (isLightTone) 0.48f else 0.18f)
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
                brush = if (isLiquid) specularRim else Brush.linearGradient(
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
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isPrimaryCta)
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isLiquid && isPrimaryCta -> Brush.horizontalGradient(
            listOf(Color(0xFF0EA5E9).copy(alpha = 0.78f), Color(0xFF0369A1).copy(alpha = 0.88f))
        )
        isLiquid -> Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = if (isLightTone) 0.52f else 0.18f),
                Color.White.copy(alpha = if (isLightTone) 0.38f else 0.12f)
            )
        )
        isPrimaryCta -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
        else -> Brush.horizontalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
    }
    val ctaBgRef = if (isLiquid) Color(0xFF0369A1) else primaryColor
    val fgColor = when {
        isPrimaryCta -> ctaBgRef.bestContrastingForeground()
        isLiquid -> if (isLightTone) MaterialTheme.colorScheme.onSurface else Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .tactileSpringPress(interaction, pressedScale = 0.95f)
            .shadow(
                elevation = if (isLiquid || !enabled) 0.dp else if (isPrimaryCta) 6.dp else 1.dp,
                shape = CircleShape,
                ambientColor = primaryColor,
                spotColor = primaryColor
            )
            .clip(CircleShape)
            .background(bgBrush, CircleShape)
            .border(
                width = 1.dp,
                brush = when {
                    isLiquid -> specularRim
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
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)
    val interaction = remember { MutableInteractionSource() }

    val bg = if (isLiquid) {
        Color.White.copy(alpha = if (isLightTone) 0.50f else 0.18f)
    } else {
        themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .tactileSpringPress(interaction, pressedScale = 0.93f)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .border(
                width = 1.dp,
                brush = if (isLiquid) specularRim else Brush.linearGradient(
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
