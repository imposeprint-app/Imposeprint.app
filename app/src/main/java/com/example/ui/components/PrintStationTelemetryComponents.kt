package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.print.IppPrinterCapabilities
import com.example.print.PrinterInkSupply
import com.example.print.PrinterLiveStatus
import com.example.print.PrinterPaperTray
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.util.tr

/**
 * Compact live printer status pill (Ready / Busy • Printing / Sleeping / Attention / Offline).
 */
@Composable
internal fun PrinterLiveStatusBadge(
    status: PrinterLiveStatus,
    positiveColor: Color,
    dangerColor: Color,
    secondaryText: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val busyAmber = colorful.amber
    val sleepIndigo = colorful.indigo

    val tint = when (status) {
        PrinterLiveStatus.READY -> positiveColor
        PrinterLiveStatus.BUSY -> busyAmber
        PrinterLiveStatus.SLEEP -> sleepIndigo
        PrinterLiveStatus.ATTENTION, PrinterLiveStatus.OFFLINE -> dangerColor
        PrinterLiveStatus.UNKNOWN -> secondaryText
    }

    val reducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val pulseAlpha = if (status == PrinterLiveStatus.BUSY && !reducedMotion && speedScale > 0f) {
        val transition = rememberInfiniteTransition(label = "printer_busy_pulse")
        val a by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = com.example.ui.theme.ExpressiveMotion.scaledDuration(750, speedScale, false)
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "busy_dot_alpha"
        )
        a
    } else 1f

    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.6.dp, tint.copy(alpha = 0.32f)),
        modifier = modifier.testTag("printer_live_status_badge_${status.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 8.dp, vertical = if (compact) 2.5.dp else 4.dp)
        ) {
            if (status == PrinterLiveStatus.SLEEP) {
                Icon(
                    imageVector = Icons.Default.DarkMode,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(if (compact) 10.dp else 11.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(if (compact) 6.dp else 6.5.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(tint)
                )
            }
            Text(
                text = tr(if (compact) status.shortLabel else status.label),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 9.8.sp else 10.2.sp),
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1
            )
        }
    }
}

/**
 * Displays real IPP ink/toner marker level meters and paper tray status chips reported by the printer.
 * Renders nothing if the printer does not advertise marker or tray telemetry.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PrinterSuppliesAndTraysPanel(
    capabilities: IppPrinterCapabilities,
    accent: Color,
    positiveColor: Color,
    dangerColor: Color,
    trackBg: Color,
    hairline: Color,
    primaryText: Color,
    secondaryText: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val hasInk = capabilities.inkSupplies.isNotEmpty()
    val hasTrays = capabilities.paperTrays.isNotEmpty()
    if (!hasInk && !hasTrays) return

    val isPureWhite = LocalIsPureWhiteTheme.current
    val inkContainerColor = com.example.ui.theme.themedSettingsSubCardColor()
    val inkBarTrackColor = when {
        isPureWhite -> MaterialTheme.colorScheme.outlineVariant
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("printer_supplies_and_trays_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Live Ink / Toner Supply Bars
        if (hasInk) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = inkContainerColor,
                border = BorderStroke(0.8.dp, hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("Ink & Toner Levels"),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = secondaryText
                        )
                        val lowCount = capabilities.inkSupplies.count { it.isLow || it.isEmpty }
                        if (lowCount > 0) {
                            Text(
                                text = "$lowCount ${tr("low")}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = dangerColor
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        capabilities.inkSupplies.take(6).forEach { supply ->
                            InkSupplyBarItem(
                                supply = supply,
                                dangerColor = dangerColor,
                                positiveColor = positiveColor,
                                trackBg = inkBarTrackColor,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                isDark = isDark,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Live Paper Tray Levels & Loaded Media
        if (hasTrays) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                capabilities.paperTrays.take(4).forEach { tray ->
                    PaperTrayStatusChip(
                        tray = tray,
                        accent = accent,
                        positiveColor = positiveColor,
                        dangerColor = dangerColor,
                        trackBg = trackBg,
                        hairline = hairline,
                        primaryText = primaryText,
                        secondaryText = secondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun InkSupplyBarItem(
    supply: PrinterInkSupply,
    dangerColor: Color,
    positiveColor: Color,
    trackBg: Color,
    primaryText: Color,
    secondaryText: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberIsReducedMotionEnabled()
    val targetFillFraction = when {
        supply.isEmpty -> 0f
        supply.hasNumericLevel -> (supply.levelPercent / 100f).coerceIn(0.04f, 1f)
        supply.isOkStatusOnly -> 0.72f
        else -> 0.18f
    }
    var entered by remember(supply.name) { mutableStateOf(reducedMotion) }
    LaunchedEffect(supply.name, reducedMotion) {
        entered = true
    }
    val fillFraction by animateFloatAsState(
        targetValue = if (entered) targetFillFraction else 0.04f,
        animationSpec = ExpressiveMotion.respectReducedMotion(
            reducedMotion,
            spring(dampingRatio = 0.56f, stiffness = 420f)
        ),
        label = "ink_bar_fill"
    )

    val fillBrush = if (supply.isTriColor) {
        Brush.horizontalGradient(
            listOf(Color(0xFF06B6D4), Color(0xFFEC4899), Color(0xFFEAB308))
        )
    } else {
        val baseColor = parseMarkerColorSafe(supply.colorHex, isDark)
        Brush.horizontalGradient(listOf(baseColor, baseColor.copy(alpha = 0.85f)))
    }

    val levelTextColor = when {
        supply.isEmpty || supply.isLow -> dangerColor
        supply.isOkStatusOnly -> positiveColor
        else -> primaryText
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = supply.compactLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = supply.displayLevel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = levelTextColor,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(trackBg)
        ) {
            if (!supply.isEmpty) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(fillBrush)
                )
            }
        }
    }
}

@Composable
private fun PaperTrayStatusChip(
    tray: PrinterPaperTray,
    accent: Color,
    positiveColor: Color,
    dangerColor: Color,
    trackBg: Color,
    hairline: Color,
    primaryText: Color,
    secondaryText: Color
) {
    val amber = com.example.ui.theme.LocalThemeColorfulPalette.current.amber
    val tint = when {
        tray.isEmpty -> dangerColor
        tray.isLow -> amber
        else -> positiveColor
    }
    val bgColor = when {
        tray.isEmpty -> dangerColor.copy(alpha = 0.13f)
        tray.isLow -> amber.copy(alpha = 0.13f)
        else -> com.example.ui.theme.themedSettingsSubCardColor()
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(0.7.dp, if (tray.isEmpty || tray.isLow) tint.copy(alpha = 0.35f) else hairline)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = if (tray.isEmpty || tray.isLow) Icons.Default.Warning else Icons.Default.Description,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = buildString {
                    append(tray.name)
                    if (tray.mediaLabel.isNotBlank()) append(" • ${tray.mediaLabel}")
                },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tr(tray.statusLabel),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = if (tray.isEmpty || tray.isLow) tint else accent,
                maxLines = 1
            )
        }
    }
}

private fun parseMarkerColorSafe(rawHex: String, isDark: Boolean): Color {
    val firstHex = rawHex.split('#').firstOrNull { it.length == 6 || it.length == 8 }
    val parsed = firstHex?.let { hex ->
        runCatching {
            val rgb = hex.toLong(16).toInt()
            if (hex.length == 6) Color(0xFF000000.toInt() or rgb) else Color(rgb)
        }.onFailure { com.example.util.AppLogger.d("PrintStationTelemetryComponents", "Operation failed", it) }.getOrNull()
    } ?: Color(0xFF334155)

    // Ensure pure black ink bar stays clearly visible in dark mode
    val isVeryDark = (parsed.red < 0.16f && parsed.green < 0.16f && parsed.blue < 0.16f)
    return if (isDark && isVeryDark) Color(0xFF94A3B8) else parsed
}
