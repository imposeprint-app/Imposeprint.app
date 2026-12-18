package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.print.PrintStationJobStatus
import com.example.print.PrintStationManager
import com.example.print.PrinterLiveStatus
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.tactileSpringPress
import com.example.util.tr

/**
 * Slim single-row Live Printer Status Strip for HomeScreen.
 * Displays the active Wi-Fi printer's real IPP status, lowest ink level, active print queue pill,
 * and quick refresh in one compact 48dp strip so documents remain prominently above the fold.
 *
 * Strictly obeys Page Weaver's active theme (opaque M3 / Full Dark / Full Light; glass ONLY in Liquid Glass).
 */
@Composable
fun HomePrinterCommandBar(
    onOpenPrintQueue: () -> Unit,
    onOpenSmartCopy: () -> Unit = {},
    onOpenPrinterScanner: () -> Unit = {},
    onOpenPrinters: () -> Unit = onOpenPrintQueue,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current

    val accent = scheme.primary
    val primaryText = if (isLiquid && !isLightTone) Color.White else scheme.onSurface
    val secondaryText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else scheme.onSurfaceVariant
    val positive = if (isLightTone) Color(0xFF15803D) else Color(0xFF34D399)
    val warn = if (isLightTone) Color(0xFFB45309) else Color(0xFFFBBF24)
    val pillBg = com.example.ui.theme.themedSettingsSubCardColor()
    val hairline = com.example.ui.theme.themedSettingsBorderColor()

    val printers by PrintStationManager.printers.collectAsStateWithLifecycle()
    val capsMap by PrintStationManager.printerCapabilities.collectAsStateWithLifecycle()
    val jobs by PrintStationManager.jobs.collectAsStateWithLifecycle()
    val isScanning by PrintStationManager.isScanning.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        androidx.compose.runtime.withFrameNanos { }
        androidx.compose.runtime.withFrameNanos { }
        PrintStationManager.startDiscovery(context)
    }
    DisposableEffect(Unit) {
        onDispose {
            PrintStationManager.stopDiscovery()
        }
    }

    val primaryLanPrinter = remember(printers) {
        printers.firstOrNull { !it.isSystemPluginBackend }
    }
    val primaryCaps = primaryLanPrinter?.let { capsMap[it.id] }
    val activeJobCount = remember(jobs) {
        jobs.count { it.status == PrintStationJobStatus.PRINTING || it.status == PrintStationJobStatus.QUEUED }
    }
    val liveStatus = primaryCaps?.liveStatus ?: if (primaryLanPrinter != null) PrinterLiveStatus.READY else PrinterLiveStatus.UNKNOWN
    val lowestInk = remember(primaryCaps) {
        primaryCaps?.inkSupplies?.filter { it.hasNumericLevel }?.minByOrNull { it.levelPercent }
    }

    LaunchedEffect(primaryLanPrinter?.id) {
        val printer = primaryLanPrinter ?: return@LaunchedEffect
        if (capsMap[printer.id] == null) {
            PrintStationManager.scanPrinterCapabilitiesAsync(context, printer, forceRefresh = false)
        }
    }

    val statusColor = when (liveStatus) {
        PrinterLiveStatus.READY -> positive
        PrinterLiveStatus.BUSY -> accent
        PrinterLiveStatus.SLEEP -> if (isLightTone) Color(0xFF4F46E5) else Color(0xFF818CF8)
        PrinterLiveStatus.ATTENTION -> scheme.error
        PrinterLiveStatus.OFFLINE -> secondaryText
        PrinterLiveStatus.UNKNOWN -> secondaryText
    }

    val stripInteraction = remember { MutableInteractionSource() }
    val queueInteraction = remember { MutableInteractionSource() }

    StudioGlassCard(
        cornerRadius = 18.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_printer_command_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clickable(
                    interactionSource = stripInteraction,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    onClick = onOpenPrinters
                )
                .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Status icon badge with live dot
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.13f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                if (primaryLanPrinter != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                }
            }

            // Printer Name + Compact Live Telemetry Subtitle
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = primaryLanPrinter?.name ?: tr("Wi-Fi Printers"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when {
                            activeJobCount > 0 -> "$activeJobCount ${tr("printing")}"
                            primaryLanPrinter != null -> tr(liveStatus.shortLabel)
                            isScanning -> tr("Searching Wi-Fi…")
                            else -> tr("Tap to connect printer")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = if (primaryLanPrinter != null || activeJobCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (primaryLanPrinter != null) statusColor else secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (lowestInk != null) {
                        val inkTint = when {
                            lowestInk.isEmpty -> scheme.error
                            lowestInk.isLow -> warn
                            else -> secondaryText
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryText
                            )
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = inkTint,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${lowestInk.compactLabel} ${lowestInk.displayLevel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = inkTint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Compact Queue Pill
            Surface(
                onClick = onOpenPrintQueue,
                interactionSource = queueInteraction,
                shape = CircleShape,
                color = if (activeJobCount > 0) accent else pillBg,
                border = if (activeJobCount > 0) null else BorderStroke(0.8.dp, hairline),
                modifier = Modifier
                    .defaultMinSize(minHeight = 34.dp)
                    .tactileSpringPress(interactionSource = queueInteraction, pressedScale = 0.93f)
                    .testTag("home_cmd_print_queue")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = null,
                        tint = if (activeJobCount > 0) scheme.onPrimary else accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (activeJobCount > 0) "${tr("Queue")} ($activeJobCount)" else tr("Queue"),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = if (activeJobCount > 0) scheme.onPrimary else primaryText,
                        maxLines = 1
                    )
                }
            }

            // Refresh icon button
            IconButton(
                onClick = {
                    PrintStationManager.startDiscovery(context)
                    primaryLanPrinter?.let {
                        PrintStationManager.scanPrinterCapabilitiesAsync(context, it, forceRefresh = true)
                    }
                },
                modifier = Modifier
                    .size(36.dp)
                    .testTag("home_printer_bar_refresh")
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        strokeWidth = 1.8.dp,
                        color = accent,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = tr("Refresh Printer Status"),
                        tint = secondaryText,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
