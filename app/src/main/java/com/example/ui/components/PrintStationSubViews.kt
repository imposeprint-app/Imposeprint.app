package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComposedSheet
import com.example.model.SheetConfig
import com.example.print.PrintStationJob
import com.example.print.PrintStationJobSource
import com.example.print.PrintStationJobStatus
import com.example.print.PrintStationPrinter
import com.example.print.PrintStationProtocol
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.ExpressiveAlertDialog
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.util.PdfExporter
import com.example.util.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class PrintStationPalette(
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val positive: Color,
    val danger: Color,
    val pluginBadge: Color,
    val groupCardBg: Color,
    val groupBorder: Brush,
    val glassOrbBg: Color,
    val glassOrbBorder: Brush,
    val controlTrackBg: Color,
    val controlThumbBg: Color,
    val hairline: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val isDark: Boolean,
    val isLiquid: Boolean,
    val isLightTone: Boolean,
    val isPureWhite: Boolean
)

@Composable
internal fun rememberPrintStationPalette(): PrintStationPalette {
    val scheme = MaterialTheme.colorScheme
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val isDark = if (isLiquid) !isLightTone else scheme.background.luminance() < 0.45f
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    val accent = scheme.primary.ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val onAccent = accent.bestContrastingForeground(scheme.onPrimary)
    val accentContainer = if (isLiquid) accent.copy(alpha = if (isDark) 0.24f else 0.14f) else scheme.primaryContainer
    val positive = (if (isDark) colorful.emerald else Color(0xFF047857))
        .ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val danger = scheme.error.ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val pluginBadge = scheme.tertiary.ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)

    // 100% opaque tonal M3 Expressive / Full Dark / Full Light surfaces; glass ONLY in Liquid Glass mode
    val groupCardBg = com.example.ui.theme.themedSettingsCardColor()
    val solidBorderColor = com.example.ui.theme.themedSettingsBorderColor()
    val groupBorder = if (isLiquid) {
        specularRim
    } else {
        Brush.linearGradient(listOf(solidBorderColor, solidBorderColor))
    }
    val glassOrbBg = com.example.ui.theme.themedSettingsSubCardColor()
    val glassOrbBorder = if (isLiquid) {
        specularRim
    } else {
        Brush.linearGradient(listOf(solidBorderColor, solidBorderColor))
    }
    val controlTrackBg = com.example.ui.theme.themedSettingsSubCardColor()
    val controlThumbBg = when {
        isLiquid && isLightTone -> Color.White.copy(alpha = 0.88f)
        isLiquid -> accent.copy(alpha = 0.30f)
        isPureWhite -> Color.White
        else -> scheme.surfaceContainerLowest
    }
    val hairline = com.example.ui.theme.themedSettingsBorderColor()
    val primaryText = if (isLiquid && !isLightTone) Color.White else scheme.onSurface
    val secondaryText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else scheme.onSurfaceVariant

    return PrintStationPalette(
        accent = accent,
        onAccent = onAccent,
        accentContainer = accentContainer,
        positive = positive,
        danger = danger,
        pluginBadge = pluginBadge,
        groupCardBg = groupCardBg,
        groupBorder = groupBorder,
        glassOrbBg = glassOrbBg,
        glassOrbBorder = glassOrbBorder,
        controlTrackBg = controlTrackBg,
        controlThumbBg = controlThumbBg,
        hairline = hairline,
        primaryText = primaryText,
        secondaryText = secondaryText,
        isDark = isDark,
        isLiquid = isLiquid,
        isLightTone = isLightTone,
        isPureWhite = isPureWhite
    )
}

@Composable
internal fun Ios26GlassIconOrb(
    icon: ImageVector,
    contentDescription: String,
    palette: PrintStationPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    tint: Color = palette.primaryText
) {
    if (isLoading) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.size(48.dp)
        ) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = palette.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    } else {
        // Uses Page Weaver's canonical StudioCircleActionButton:
        // 100% opaque M3 Expressive morphing button by default, frosted glass orb ONLY in Liquid Glass mode.
        StudioCircleActionButton(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            tint = tint,
            size = 44.dp,
            iconSize = 20.dp,
            modifier = modifier
        )
    }
}

@Composable
internal fun Ios26PrimaryPrintPill(
    label: String,
    enabled: Boolean,
    isLoading: Boolean,
    palette: PrintStationPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = if (enabled) palette.accent else palette.controlTrackBg
    val fgColor = if (enabled) palette.onAccent else palette.secondaryText.copy(alpha = 0.62f)
    val borderStroke = if (palette.isLiquid) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (enabled) 0.45f else 0.14f),
                    bgColor.copy(alpha = 0.25f)
                )
            )
        )
    } else if (!enabled) {
        BorderStroke(1.dp, palette.hairline)
    } else {
        null
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = bgColor,
        border = borderStroke,
        shadowElevation = if (enabled && !palette.isLiquid) 3.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .tactileSpringPress(
                interactionSource = interactionSource,
                enabled = enabled,
                pressedScale = 0.92f
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = fgColor,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Print,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}

@Composable
internal fun Ios26SheetLiveCanvas(
    sheet: ComposedSheet,
    config: SheetConfig,
    isMonochrome: Boolean,
    modifier: Modifier = Modifier
) {
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    Box(modifier = modifier.background(Color.White)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w > 2f && h > 2f && sheet.sheetWidth > 0f && sheet.sheetHeight > 0f) {
                val scaleX = w / sheet.sheetWidth
                val scaleY = h / sheet.sheetHeight
                val scale = minOf(scaleX, scaleY)
                val offsetX = (w - sheet.sheetWidth * scale) / 2f
                val offsetY = (h - sheet.sheetHeight * scale) / 2f
                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.translate(offsetX, offsetY)
                PdfExporter.drawSheetToCanvas(
                    canvas = drawContext.canvas.nativeCanvas,
                    sheet = sheet,
                    config = config,
                    scale = scale,
                    isExport = false
                )
                drawContext.canvas.nativeCanvas.restore()
                if (isMonochrome) {
                    drawRect(
                        color = Color(0xFF1F2937).copy(alpha = 0.04f),
                        colorFilter = grayscaleFilter
                    )
                }
            }
        }
    }
}

@Composable
internal fun Ios26GroupedSection(
    palette: PrintStationPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    StudioGlassCard(
        cornerRadius = 24.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
internal fun Ios26InsetDivider(color: Color) {
    HorizontalDivider(
        thickness = 0.6.dp,
        color = color,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
internal fun Ios26DisclosureRow(
    label: String,
    value: String,
    palette: PrintStationPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    highlightValue: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (leadingIcon != null) {
            Surface(
                shape = CircleShape,
                color = palette.accentContainer,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlightValue) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlightValue) palette.accent else palette.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 200.dp)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.secondaryText.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun Ios26SwitchRow(
    label: String,
    checked: Boolean,
    palette: PrintStationPalette,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    subtitle: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .alpha(if (enabled) 1f else 0.56f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = palette.primaryText
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                checkedBorderColor = palette.accent,
                uncheckedThumbColor = palette.primaryText.copy(alpha = 0.85f),
                uncheckedTrackColor = palette.controlTrackBg,
                uncheckedBorderColor = palette.hairline
            )
        )
    }
}

@Composable
internal fun <T> Ios26SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    palette: PrintStationPalette,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val isGlassBlur = palette.isLiquid || LocalMaterialBlurEnabled.current
    Surface(
        shape = CircleShape,
        color = palette.controlTrackBg,
        border = BorderStroke(0.8.dp, palette.hairline),
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (isGlassBlur) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 22.dp,
                        shape = CircleShape,
                        useBackgroundOnly = true
                    )
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val segInteraction = remember { MutableInteractionSource() }
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) palette.controlThumbBg else Color.Transparent,
                    border = if (isSelected) BorderStroke(0.9.dp, palette.glassOrbBorder) else null,
                    shadowElevation = if (isSelected && !palette.isDark && !isGlassBlur) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minHeight = 36.dp)
                        .tactileSpringPress(
                            interactionSource = segInteraction,
                            pressedScale = 0.93f
                        )
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = segInteraction,
                            indication = null
                        ) { onSelect(value) }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) palette.accent else palette.primaryText.copy(alpha = 0.82f),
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
internal fun Ios26PillChip(
    label: String,
    selected: Boolean,
    palette: PrintStationPalette,
    onClick: () -> Unit
) {
    val chipInteraction = remember { MutableInteractionSource() }
    val isGlassBlur = palette.isLiquid || LocalMaterialBlurEnabled.current
    Surface(
        shape = CircleShape,
        color = if (selected) palette.accentContainer else palette.controlTrackBg,
        border = if (selected) BorderStroke(1.2.dp, palette.accent) else BorderStroke(0.7.dp, palette.hairline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 38.dp)
            .tactileSpringPress(
                interactionSource = chipInteraction,
                pressedScale = 0.92f
            )
            .clip(CircleShape)
            .then(
                if (!selected && isGlassBlur) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 19.dp,
                        shape = CircleShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else Modifier
            )
            .clickable(
                interactionSource = chipInteraction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.accent else palette.primaryText,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Ios26PrintQueueJobCard(
    job: PrintStationJob,
    selectedPrinter: PrintStationPrinter,
    palette: PrintStationPalette,
    onDispatch: () -> Unit,
    onSystemSpooler: () -> Unit,
    onSharePdf: () -> Unit,
    onCancel: () -> Unit,
    onReprint: () -> Unit,
    onResetTlsPin: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (job.status) {
        PrintStationJobStatus.QUEUED -> palette.accent
        PrintStationJobStatus.PRINTING -> palette.accent
        PrintStationJobStatus.COMPLETED -> palette.positive
        PrintStationJobStatus.FAILED -> palette.danger
        PrintStationJobStatus.CANCELED -> palette.secondaryText
    }
    val animatedProgress by animateFloatAsState(
        targetValue = job.progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 620f),
        label = "ios26_job_progress_${job.id}"
    )
    val timeText = remember(job.createdAtMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(job.createdAtMs))
    }
    val sizeKb = remember(job.fileSizeBytes) {
        if (job.fileSizeBytes >= 1024 * 1024) {
            String.format(Locale.US, "%.1f MB", job.fileSizeBytes / (1024f * 1024f))
        } else {
            "${(job.fileSizeBytes / 1024L).coerceAtLeast(1L)} KB"
        }
    }
    val canRemoteCancel = job.remoteJobId > 0 && job.remoteHost.isNotBlank() &&
        (job.status == PrintStationJobStatus.PRINTING || job.status == PrintStationJobStatus.COMPLETED)

    Ios26GroupedSection(palette = palette) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${job.printerName} • ${job.pageCount}p × ${job.copies} • ${job.quality.shortLabel} • $sizeKb • $timeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (job.errorCode.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = palette.danger.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = job.errorCode,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = palette.danger,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (job.source == PrintStationJobSource.SYSTEM_PLUGIN) {
                    Surface(
                        shape = CircleShape,
                        color = palette.pluginBadge.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = tr("Plugin"),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = palette.pluginBadge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = tr(job.status.label),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = job.statusDetail,
                style = MaterialTheme.typography.bodySmall,
                color = if (job.status == PrintStationJobStatus.FAILED) palette.danger else palette.secondaryText
            )

            if (job.status == PrintStationJobStatus.PRINTING) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = palette.accent,
                    trackColor = palette.controlTrackBg
                )
            }
        }

        Ios26InsetDivider(palette.hairline)

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (job.status == PrintStationJobStatus.PRINTING || job.status == PrintStationJobStatus.QUEUED) {
                Ios26QueueActionPill(
                    label = if (job.status == PrintStationJobStatus.PRINTING) tr("Cancel Printing") else tr("Cancel Job"),
                    textColor = palette.danger,
                    bgColor = palette.danger.copy(alpha = 0.12f),
                    onClick = onCancel
                )
            }
            if (job.status != PrintStationJobStatus.PRINTING) {
                if (canRemoteCancel) {
                    Ios26QueueActionPill(
                        label = tr("Cancel on Printer"),
                        textColor = palette.danger,
                        bgColor = palette.danger.copy(alpha = 0.12f),
                        onClick = onCancel
                    )
                }
                if ((job.errorCode == "TLS-PIN" || job.errorCode == "TLS Handshake Error") && job.remoteHost.isNotBlank()) {
                    Ios26QueueActionPill(
                        label = tr("Reset TLS Pin"),
                        textColor = palette.accent,
                        bgColor = palette.accentContainer,
                        icon = Icons.Default.Lock,
                        onClick = onResetTlsPin
                    )
                }
                if (job.status == PrintStationJobStatus.COMPLETED ||
                    job.status == PrintStationJobStatus.CANCELED ||
                    job.status == PrintStationJobStatus.FAILED
                ) {
                    Ios26QueueActionPill(
                        label = tr("Reprint"),
                        textColor = palette.onAccent,
                        bgColor = palette.accent,
                        icon = Icons.Default.Refresh,
                        onClick = onReprint
                    )
                } else if (!selectedPrinter.isSystemPluginBackend) {
                    Ios26QueueActionPill(
                        label = "${tr("Send to")} ${selectedPrinter.name}",
                        textColor = palette.onAccent,
                        bgColor = palette.accent,
                        onClick = onDispatch
                    )
                }
                Ios26QueueActionPill(
                    label = tr("Print via Plugin"),
                    textColor = palette.accent,
                    bgColor = palette.accentContainer,
                    onClick = onSystemSpooler
                )
                Ios26QueueActionPill(
                    label = tr("Share"),
                    textColor = palette.primaryText,
                    bgColor = palette.controlTrackBg,
                    icon = Icons.Default.Share,
                    onClick = onSharePdf
                )
                Ios26QueueActionPill(
                    label = tr("Delete"),
                    textColor = palette.danger,
                    bgColor = palette.danger.copy(alpha = 0.12f),
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
internal fun Ios26QueueActionPill(
    label: String,
    textColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val pillInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = pillInteraction,
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 36.dp)
            .widthIn(max = 220.dp)
            .tactileSpringPress(
                interactionSource = pillInteraction,
                pressedScale = 0.92f
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AddManualPrinterDialog(
    palette: PrintStationPalette,
    onAdd: (name: String, host: String, port: Int, protocol: PrintStationProtocol, resourcePath: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var protocol by remember { mutableStateOf(PrintStationProtocol.IPP) }
    var portText by remember { mutableStateOf("631") }
    var resourcePath by remember { mutableStateOf("/ipp/print") }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        cornerRadius = 26.dp,
        title = { Text(tr("Add Network Printer"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Ios26SegmentedControl(
                    options = listOf(
                        PrintStationProtocol.IPP to "IPP (:631)",
                        PrintStationProtocol.IPPS to "IPPS (:443)",
                        PrintStationProtocol.RAW_9100 to "Raw (:9100)"
                    ),
                    selected = protocol,
                    palette = palette,
                    onSelect = {
                        protocol = it
                        portText = it.defaultPort.toString()
                    }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Printer Name")) },
                    placeholder = { Text("Office LaserJet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text(tr("IP Address or Hostname")) },
                    placeholder = { Text("192.168.1.50") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text(tr("Port")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (protocol == PrintStationProtocol.IPP || protocol == PrintStationProtocol.IPPS) {
                    OutlinedTextField(
                        value = resourcePath,
                        onValueChange = { resourcePath = it },
                        label = { Text(tr("IPP Resource Path")) },
                        placeholder = { Text("/ipp/print") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: protocol.defaultPort
                    onAdd(name, host, port, protocol, resourcePath)
                },
                enabled = host.isNotBlank()
            ) {
                Text(tr("Add"), color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel"))
            }
        }
    )
}

internal fun formatCompactRangeSummary(sortedOneBased: List<Int>): String {
    if (sortedOneBased.isEmpty()) return "None"
    val ranges = mutableListOf<String>()
    var start = sortedOneBased.first()
    var prev = start
    for (i in 1 until sortedOneBased.size) {
        val curr = sortedOneBased[i]
        if (curr == prev + 1) {
            prev = curr
        } else {
            ranges.add(if (start == prev) "$start" else "$start–$prev")
            start = curr
            prev = curr
        }
    }
    ranges.add(if (start == prev) "$start" else "$start–$prev")
    val joined = ranges.take(4).joinToString(", ")
    return if (ranges.size > 4) "Sheets $joined…" else "Sheets $joined"
}
