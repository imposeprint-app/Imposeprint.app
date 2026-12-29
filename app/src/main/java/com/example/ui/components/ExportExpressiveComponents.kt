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

@Composable
internal fun ExportGlassSurface(
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    strongRim: Boolean = false,
    content: @Composable () -> Unit
) {
    val isLightTone = LocalIsLightCanvasTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val colorful = LocalThemeColorfulPalette.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = strongRim)

    val bgColor = when {
        isPureWhite -> MaterialTheme.colorScheme.surfaceVariant
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val border = when {
        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    }

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius),
        color = bgColor,
        border = border,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        content()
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
    val isLightTone = LocalIsLightCanvasTone.current
    val titleColor = MaterialTheme.colorScheme.onSurface
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant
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
                        MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = formatIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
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
    val isLightTone = LocalIsLightCanvasTone.current
    val textColor = MaterialTheme.colorScheme.onSurface
    val suffixColor = MaterialTheme.colorScheme.primary
    val docIconTint = MaterialTheme.colorScheme.onSurfaceVariant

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
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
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
    val isLightTone = LocalIsLightCanvasTone.current
    val titleColor = MaterialTheme.colorScheme.onSurface
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant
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
                                color = primaryAccent.copy(alpha = 0.08f),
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
                                color = primaryAccent.copy(alpha = 0.08f),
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
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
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
