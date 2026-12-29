package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.print.EsclScannerDevice
import com.example.print.EsclScannerManager
import com.example.print.PrintStationManager
import com.example.print.PrinterLiveStatus
import com.example.print.ScannerColorMode
import com.example.print.ScannerInputSource
import com.example.print.ScannerQuality
import com.example.ui.theme.ExpressiveAlertDialog
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.util.WifiPromptPurpose
import com.example.util.WifiRequiredPromptDialog
import com.example.util.WifiTurnOnHelper
import com.example.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Clean chooser modal shown when tapping Scan in the main editor, letting the user pick between
 * the Phone Camera (ML Kit AI Document Scanner) and a Wi-Fi Printer Scanner (AirScan / eSCL).
 */
@Composable
fun ScanSourceChooserDialog(
    onChoosePhoneCamera: () -> Unit,
    onChoosePrinterScanner: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val accent = scheme.primary

    val optionBg = com.example.ui.theme.themedSettingsSubCardColor()
    val optionBorder = com.example.ui.theme.themedSettingsBorderColor()
    val titleColor = if (isLiquid && !isLightTone) Color.White else scheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else scheme.onSurfaceVariant

    LaunchedEffect(Unit) {
        PrintStationManager.startDiscovery(context)
        EsclScannerManager.startDiscovery(context)
    }

    val scanners by EsclScannerManager.scanners.collectAsStateWithLifecycle()
    val lanPrinters by PrintStationManager.printers.collectAsStateWithLifecycle()
    val detectedNetworkCount = remember(scanners, lanPrinters) {
        maxOf(scanners.size, lanPrinters.count { !it.isSystemPluginBackend })
    }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        cornerRadius = 28.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DocumentScanner,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = tr("Choose Scan Source"),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = tr("Scan pages with your phone camera or directly from a Wi-Fi multifunction printer scanner."),
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor
                )

                // Option 1: Phone Camera (ML Kit AI)
                val phoneInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        onDismiss()
                        onChoosePhoneCamera()
                    },
                    interactionSource = phoneInteraction,
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
                    color = optionBg,
                    border = BorderStroke(1.dp, optionBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 68.dp)
                        .tactileSpringPress(phoneInteraction, pressedScale = 0.96f)
                        .testTag("scan_source_phone_camera_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.14f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Phone Camera"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                            Text(
                                text = tr("Auto edge detection, perspective fix & shadow cleanup"),
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor
                            )
                        }
                    }
                }

                // Option 2: Wi-Fi Printer Scanner (AirScan / eSCL)
                val printerInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        onDismiss()
                        onChoosePrinterScanner()
                    },
                    interactionSource = printerInteraction,
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
                    color = optionBg,
                    border = BorderStroke(1.1.dp, accent.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 68.dp)
                        .tactileSpringPress(printerInteraction, pressedScale = 0.96f)
                        .testTag("scan_source_printer_scanner_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.16f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Print,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tr("Printer Scanner"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor
                                )
                                if (detectedNetworkCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "$detectedNetworkCount ${tr("found")}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = tr("Secure Wi-Fi eSCL • Flatbed & ADF • Draft / Normal / Best"),
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel"))
            }
        }
    )
}

/**
 * Full-screen Wi-Fi Printer Scanner dialog backed by [EsclScannerManager] (eSCL / AirScan / Mopria Scan).
 * Shares the same mDNS discovery & [com.example.print.LocalLanTlsPinStore] TLS pinning layer as Print Station.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrinterScannerDialog(
    onImportScannedFiles: (List<File>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val isDark = if (isLiquid) !isLightTone else scheme.background.luminance() < 0.45f

    val accent = scheme.primary
    val onAccent = scheme.onPrimary
    val accentContainer = if (isLiquid) accent.copy(alpha = if (isDark) 0.24f else 0.14f) else scheme.primaryContainer
    val positive = if (isDark) colorful.emerald else Color(0xFF059669)
    val danger = scheme.error
    val trackBg = com.example.ui.theme.themedSettingsSubCardColor()
    val hairline = com.example.ui.theme.themedSettingsBorderColor()
    val primaryText = if (isLiquid && !isLightTone) Color.White else scheme.onSurface
    val secondaryText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else scheme.onSurfaceVariant

    val reducedMotion = rememberIsReducedMotionEnabled()
    val scannerSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()

    var pendingWifiScanAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showWifiScanPrompt by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        PrintStationManager.startDiscovery(context)
        EsclScannerManager.resetProgress()
        EsclScannerManager.startDiscovery(context)
        if (!WifiTurnOnHelper.isWifiEnabled(context)) {
            pendingWifiScanAction = {
                PrintStationManager.startDiscovery(context)
                EsclScannerManager.startDiscovery(context)
            }
            showWifiScanPrompt = true
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            EsclScannerManager.stopDiscovery()
        }
    }

    val scanners by EsclScannerManager.scanners.collectAsStateWithLifecycle()
    val isDiscovering by EsclScannerManager.isDiscovering.collectAsStateWithLifecycle()
    val scanProgress by EsclScannerManager.scanProgress.collectAsStateWithLifecycle()

    var selectedScannerId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(scanners) {
        if (selectedScannerId == null || scanners.none { it.id == selectedScannerId }) {
            selectedScannerId = scanners.firstOrNull()?.id
        }
    }
    val selectedScanner: EsclScannerDevice? = remember(scanners, selectedScannerId) {
        scanners.find { it.id == selectedScannerId } ?: scanners.firstOrNull()
    }

    var selectedQuality by remember { mutableStateOf(ScannerQuality.NORMAL) }
    var selectedColorMode by remember { mutableStateOf(ScannerColorMode.COLOR) }
    var selectedSource by remember { mutableStateOf(ScannerInputSource.PLATEN) }
    var autoDeskewAndClean by remember { mutableStateOf(true) }
    var showFineTuneControls by remember { mutableStateOf(false) }
    var showAddScannerDialog by remember { mutableStateOf(false) }
    var showCancelConfirmDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val collectedPages = remember { mutableStateListOf<File>() }

    // Enforce scanner capabilities automatically when switching devices
    LaunchedEffect(selectedScanner?.id, selectedScanner?.capabilities) {
        val caps = selectedScanner?.capabilities ?: return@LaunchedEffect
        if (selectedSource == ScannerInputSource.FEEDER && !caps.supportsAdf) {
            selectedSource = ScannerInputSource.PLATEN
        }
        if (caps.colorModes.isNotEmpty() && selectedColorMode !in caps.colorModes) {
            selectedColorMode = caps.colorModes.first()
        }
    }

    val draftDpi = selectedScanner?.capabilities?.resolveDpiForQuality(ScannerQuality.DRAFT) ?: ScannerQuality.DRAFT.defaultDpi
    val normalDpi = selectedScanner?.capabilities?.resolveDpiForQuality(ScannerQuality.NORMAL) ?: ScannerQuality.NORMAL.defaultDpi
    val bestDpi = selectedScanner?.capabilities?.resolveDpiForQuality(ScannerQuality.BEST) ?: ScannerQuality.BEST.defaultDpi
    val activeDpi = when (selectedQuality) {
        ScannerQuality.DRAFT -> draftDpi
        ScannerQuality.NORMAL -> normalDpi
        ScannerQuality.BEST -> bestDpi
    }

    fun requestClose(dismissAnimated: () -> Unit) {
        if (scanProgress.isScanning) {
            showCancelConfirmDialog = true
        } else {
            dismissAnimated()
        }
    }

    FullScreenStudioDialog(
        onDismissRequest = {
            if (scanProgress.isScanning) {
                showCancelConfirmDialog = true
            } else {
                onDismiss()
            }
        },
        modifier = Modifier.testTag("printer_scanner_dialog")
    ) { dismissAnimated ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Canonical Page Weaver Studio Top Bar (100% opaque M3 Expressive by default, glass ONLY in Liquid Glass mode)
                FullScreenStudioTopBar(
                    title = tr("Printer Scanner"),
                    subtitle = "${selectedScanner?.name ?: tr("Wi-Fi eSCL")} • $activeDpi DPI",
                    navigationIcon = Icons.Default.Close,
                    navigationContentDescription = tr("Close"),
                    onNavigateBack = { requestClose(dismissAnimated) },
                    leadingBadgeIcon = Icons.Default.DocumentScanner,
                    leadingBadgeAccent = accent,
                    navigationTestTag = "printer_scanner_close_button",
                    actions = {
                        Surface(
                            onClick = {
                                if (!WifiTurnOnHelper.isWifiEnabled(context)) {
                                    pendingWifiScanAction = {
                                        PrintStationManager.startDiscovery(context)
                                        EsclScannerManager.startDiscovery(context)
                                    }
                                    showWifiScanPrompt = true
                                } else {
                                    PrintStationManager.startDiscovery(context)
                                    EsclScannerManager.startDiscovery(context)
                                }
                            },
                            shape = CircleShape,
                            color = accentContainer,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 38.dp)
                                .testTag("printer_scanner_refresh_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                if (isDiscovering) {
                                    CircularProgressIndicator(
                                        strokeWidth = 1.8.dp,
                                        color = accent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = tr("Refresh"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                    }
                )

                // Feedback banner
                AnimatedVisibility(
                    visible = statusBanner != null || scanProgress.errorMessage != null,
                    enter = expressiveSpringExpand(reducedMotion),
                    exit = expressiveSpringShrink(reducedMotion)
                ) {
                    val isOk = statusBanner?.first ?: false
                    val text = statusBanner?.second ?: scanProgress.errorMessage.orEmpty()
                    val tint = if (isOk) positive else danger
                    Surface(
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                        color = tint.copy(alpha = 0.14f),
                        border = BorderStroke(0.9.dp, tint.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodySmall,
                                color = primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = tr("Dismiss"),
                                tint = secondaryText,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        statusBanner = null
                                        EsclScannerManager.resetProgress()
                                    }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Active scan progress card
                    if (scanProgress.isScanning) {
                        item(key = "active_scan_progress") {
                            Surface(
                                shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                                color = accentContainer,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.4.dp,
                                            color = accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = scanProgress.statusText.ifBlank { tr("Scanning from printer...") },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryText,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(CircleShape),
                                        color = accent,
                                        trackColor = trackBg
                                    )
                                }
                            }
                        }
                    }

                    // 1. Available Wi-Fi Printer Scanners
                    item(key = "available_scanners_section") {
                        StudioGlassCard(cornerRadius = 24.dp) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = tr("Available Wi-Fi Scanners"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText
                                    )
                                    if (isDiscovering) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                strokeWidth = 1.8.dp,
                                                color = accent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = tr("Searching…"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent
                                            )
                                        }
                                    } else if (scanners.isNotEmpty()) {
                                        Text(
                                            text = "${scanners.size} ${tr("found")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = secondaryText
                                        )
                                    }
                                }

                                HorizontalDivider(thickness = 0.6.dp, color = hairline, modifier = Modifier.padding(horizontal = 16.dp))

                                if (scanners.isEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (isDiscovering) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Print,
                                                contentDescription = null,
                                                tint = secondaryText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Text(
                                            text = tr("Searching your Wi-Fi for eSCL network scanners. Or add your printer IP below."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = secondaryText
                                        )
                                    }
                                } else {
                                    scanners.forEachIndexed { idx, scanner ->
                                        val isSelected = scanner.id == selectedScanner?.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 60.dp)
                                                .clickable(enabled = !scanProgress.isScanning) {
                                                    selectedScannerId = scanner.id
                                                    EsclScannerManager.refreshScannerCapabilities(context, scanner)
                                                }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("printer_scanner_item_${scanner.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isSelected) accentContainer else trackBg,
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Print,
                                                        contentDescription = null,
                                                        tint = if (isSelected) accent else secondaryText,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = scanner.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = primaryText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (scanner.useTls) {
                                                        Icon(
                                                            imageVector = Icons.Default.Lock,
                                                            contentDescription = tr("TLS Secure"),
                                                            tint = positive,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                                val adfLabel = if (scanner.capabilities.supportsAdf) "Flatbed + ADF" else "Flatbed"
                                                val liveSt = scanner.capabilities.liveStatus
                                                val statusColor = when (liveSt) {
                                                    PrinterLiveStatus.READY -> positive
                                                    PrinterLiveStatus.BUSY -> Color(0xFFD97706)
                                                    PrinterLiveStatus.SLEEP -> Color(0xFF6366F1)
                                                    PrinterLiveStatus.ATTENTION, PrinterLiveStatus.OFFLINE -> danger
                                                    PrinterLiveStatus.UNKNOWN -> secondaryText
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = statusColor.copy(alpha = 0.14f)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(6.dp)
                                                                    .clip(CircleShape)
                                                                    .background(statusColor)
                                                            )
                                                            Text(
                                                                text = tr(liveSt.shortLabel),
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                                fontWeight = FontWeight.Bold,
                                                                color = statusColor
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "${scanner.endpointLabel} • $adfLabel",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = secondaryText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                }
                                            }
                                            if (isSelected) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(accent)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = tr("Selected"),
                                                        tint = onAccent,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (idx < scanners.lastIndex) {
                                            HorizontalDivider(thickness = 0.6.dp, color = hairline, modifier = Modifier.padding(horizontal = 16.dp))
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 0.6.dp, color = hairline, modifier = Modifier.padding(horizontal = 16.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clickable(enabled = !scanProgress.isScanning) { showAddScannerDialog = true }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .testTag("printer_scanner_add_ip_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = tr("Add Printer Scanner by IP Address"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }

                    // 2. Quick 1-Tap Scan Profiles + Paper Source + Auto-Clean + Collapsible Fine-Tune
                    item(key = "scanner_settings_section") {
                        val caps = selectedScanner?.capabilities
                        val supportedModes = caps?.colorModes?.takeIf { it.isNotEmpty() }
                            ?: setOf(ScannerColorMode.COLOR, ScannerColorMode.GRAYSCALE, ScannerColorMode.BLACK_AND_WHITE)
                        val isCrispDoc = selectedQuality == ScannerQuality.NORMAL && selectedColorMode != ScannerColorMode.COLOR && autoDeskewAndClean
                        val isColorDoc = selectedQuality == ScannerQuality.NORMAL && selectedColorMode == ScannerColorMode.COLOR && autoDeskewAndClean
                        val isPhotoHd = selectedQuality == ScannerQuality.BEST && selectedColorMode == ScannerColorMode.COLOR && !autoDeskewAndClean

                        StudioGlassCard(cornerRadius = 22.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // 1-Tap Scan Profiles
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr("Quick Scan Profiles"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        Triple(tr("Crisp B&W"), "$normalDpi DPI", isCrispDoc) to {
                                            selectedQuality = ScannerQuality.NORMAL
                                            selectedColorMode = if (ScannerColorMode.GRAYSCALE in supportedModes) ScannerColorMode.GRAYSCALE else supportedModes.first()
                                            autoDeskewAndClean = true
                                        },
                                        Triple(tr("Color Doc"), "$normalDpi DPI", isColorDoc) to {
                                            selectedQuality = ScannerQuality.NORMAL
                                            selectedColorMode = if (ScannerColorMode.COLOR in supportedModes) ScannerColorMode.COLOR else supportedModes.first()
                                            autoDeskewAndClean = true
                                        },
                                        Triple(tr("Photo HD"), "$bestDpi DPI", isPhotoHd) to {
                                            selectedQuality = ScannerQuality.BEST
                                            selectedColorMode = if (ScannerColorMode.COLOR in supportedModes) ScannerColorMode.COLOR else supportedModes.first()
                                            autoDeskewAndClean = false
                                        }
                                    ).forEach { (meta, onApply) ->
                                        val (title, sub, active) = meta
                                        val profInt = remember { MutableInteractionSource() }
                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onApply()
                                            },
                                            enabled = !scanProgress.isScanning,
                                            interactionSource = profInt,
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (active) accent else trackBg,
                                            border = if (active) null else BorderStroke(0.8.dp, hairline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 52.dp)
                                                .tactileSpringPress(profInt, enabled = !scanProgress.isScanning, pressedScale = 0.94f)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) onAccent else primaryText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = if (active) onAccent.copy(alpha = 0.82f) else secondaryText,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 0.6.dp, color = hairline)

                                // Paper Source + Auto-Clean compact row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = tr("Paper Source"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryText
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ScannerInputSource.entries.forEach { src ->
                                            val supported = src == ScannerInputSource.PLATEN || caps?.supportsAdf == true
                                            val isSel = selectedSource == src
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isSel) accentContainer else trackBg,
                                                border = if (isSel) BorderStroke(1.2.dp, accent) else BorderStroke(0.7.dp, hairline),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 34.dp)
                                                    .clip(CircleShape)
                                                    .clickable(enabled = supported && !scanProgress.isScanning) { selectedSource = src }
                                            ) {
                                                Text(
                                                    text = if (supported) tr(src.label) else "${tr(src.label)} (N/A)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = when {
                                                        !supported -> secondaryText.copy(alpha = 0.45f)
                                                        isSel -> accent
                                                        else -> primaryText
                                                    },
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Auto-Deskew & Margin Cleanup Toggle
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable(enabled = !scanProgress.isScanning) {
                                            autoDeskewAndClean = !autoDeskewAndClean
                                        }
                                        .testTag("printer_scanner_auto_clean_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr("Auto-Deskew & Margin Cleanup"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryText
                                        )
                                        Text(
                                            text = tr("Straightens pages, trims lid shadows & brightens paper"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = secondaryText
                                        )
                                    }
                                    Switch(
                                        checked = autoDeskewAndClean,
                                        enabled = !scanProgress.isScanning,
                                        onCheckedChange = { autoDeskewAndClean = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = onAccent,
                                            checkedTrackColor = accent,
                                            checkedBorderColor = accent,
                                            uncheckedThumbColor = primaryText.copy(alpha = 0.85f),
                                            uncheckedTrackColor = trackBg,
                                            uncheckedBorderColor = hairline
                                        ),
                                        modifier = Modifier.testTag("printer_scanner_auto_clean_switch")
                                    )
                                }

                                HorizontalDivider(thickness = 0.6.dp, color = hairline)

                                // Collapsible Fine-Tune (Manual Quality DPI + Color Mode)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showFineTuneControls = !showFineTuneControls }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${tr("Fine-Tune")} · ${tr(selectedQuality.label)} ($activeDpi DPI) · ${tr(selectedColorMode.label)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (showFineTuneControls) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = tr("Toggle Fine-Tune Controls"),
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                AnimatedVisibility(
                                    visible = showFineTuneControls,
                                    enter = expressiveSpringExpand(reducedMotion, scannerSpeedScale),
                                    exit = expressiveSpringShrink(reducedMotion, scannerSpeedScale)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Surface(
                                            shape = CircleShape,
                                            color = trackBg,
                                            border = BorderStroke(0.8.dp, hairline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(3.dp),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                listOf(
                                                    ScannerQuality.DRAFT to "${tr("Draft")} ($draftDpi)",
                                                    ScannerQuality.NORMAL to "${tr("Normal")} ($normalDpi)",
                                                    ScannerQuality.BEST to "${tr("Best")} ($bestDpi)"
                                                ).forEach { (q, lbl) ->
                                                    val isSel = selectedQuality == q
                                                    val thumbBg = when {
                                                        !isSel -> Color.Transparent
                                                        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.88f) else accent.copy(alpha = 0.30f)
                                                        isPureWhite -> Color.White
                                                        else -> scheme.surfaceContainerLowest
                                                    }
                                                    val segInteraction = remember { MutableInteractionSource() }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = thumbBg,
                                                        border = if (isSel && !isLiquid) BorderStroke(0.8.dp, hairline) else null,
                                                        shadowElevation = if (isSel && !isLiquid && !isDark) 1.5.dp else 0.dp,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .defaultMinSize(minHeight = 36.dp)
                                                            .tactileSpringPress(segInteraction, enabled = !scanProgress.isScanning, pressedScale = 0.93f)
                                                            .clip(CircleShape)
                                                            .clickable(
                                                                interactionSource = segInteraction,
                                                                indication = null,
                                                                enabled = !scanProgress.isScanning
                                                            ) { selectedQuality = q }
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                                                        ) {
                                                            Text(
                                                                text = lbl,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isSel) accent else primaryText.copy(alpha = 0.82f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ScannerColorMode.entries.filter { it in supportedModes }.forEach { mode ->
                                                val isSel = selectedColorMode == mode
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSel) accentContainer else trackBg,
                                                    border = if (isSel) BorderStroke(1.2.dp, accent) else BorderStroke(0.7.dp, hairline),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 36.dp)
                                                        .clip(CircleShape)
                                                        .clickable(enabled = !scanProgress.isScanning) { selectedColorMode = mode }
                                                ) {
                                                    Text(
                                                        text = tr(mode.label),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSel) accent else primaryText,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Scanned Pages Preview Strip
                    if (collectedPages.isNotEmpty()) {
                        item(key = "scanned_pages_preview") {
                            StudioGlassCard(cornerRadius = 24.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "${tr("Scanned Pages")} (${collectedPages.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        itemsIndexed(collectedPages, key = { _, f -> f.absolutePath }) { idx, file ->
                                            val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = file.absolutePath) {
                                                value = withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                                        BitmapFactory.decodeFile(file.absolutePath, bounds)
                                                        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                                                        var sample = 1
                                                        while (maxDim / (sample * 2) >= 260) sample *= 2
                                                        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                                                        BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                                                    }.getOrNull()
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 92.dp, height = 128.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.White)
                                                    .border(1.dp, hairline, RoundedCornerShape(12.dp))
                                            ) {
                                                val currentThumb = thumb
                                                if (currentThumb != null) {
                                                    Image(
                                                        bitmap = currentThumb,
                                                        contentDescription = "${tr("Scanned page")} ${idx + 1}",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        CircularProgressIndicator(
                                                            strokeWidth = 1.8.dp,
                                                            color = accent,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.Black.copy(alpha = 0.55f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(6.dp)
                                                ) {
                                                    Text(
                                                        text = "${idx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Surface(
                                                    onClick = { collectedPages.removeAt(idx) },
                                                    shape = CircleShape,
                                                    color = danger.copy(alpha = 0.85f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(5.dp)
                                                        .minimumInteractiveComponentSize()
                                                        .size(22.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = tr("Remove page"),
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                }
                            }
                        }
                    }
                }

                // Sticky Bottom Action Dock: Scan / Cancel + Import N Pages (always at thumb reach!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (scanProgress.isScanning) {
                        val cancelInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { showCancelConfirmDialog = true },
                            interactionSource = cancelInteraction,
                            shape = CircleShape,
                            color = danger,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 52.dp)
                                .tactileSpringPress(interactionSource = cancelInteraction, pressedScale = 0.94f)
                                .testTag("printer_scanner_cancel_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = tr("Cancel Scan"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        val canStartScan = selectedScanner != null
                        val scanInteraction = remember { MutableInteractionSource() }
                        fun executeScan(dev: EsclScannerDevice) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            statusBanner = null
                            EsclScannerManager.startScan(
                                context = context,
                                device = dev,
                                source = selectedSource,
                                colorMode = selectedColorMode,
                                quality = selectedQuality,
                                autoDeskewAndClean = autoDeskewAndClean
                            ) { newFiles, error ->
                                if (newFiles.isNotEmpty()) {
                                    collectedPages.addAll(newFiles)
                                    val enhNote = EsclScannerManager.scanProgress.value.lastEnhancementSummary
                                    val msg = buildString {
                                        append("Scanned ${newFiles.size} ${if (newFiles.size == 1) "page" else "pages"} from ${dev.name}")
                                        if (enhNote.isNotBlank()) append(" • $enhNote")
                                    }
                                    statusBanner = true to msg
                                } else if (!error.isNullOrBlank()) {
                                    statusBanner = false to error
                                }
                            }
                        }
                        Surface(
                            onClick = {
                                val dev = selectedScanner ?: return@Surface
                                if (!WifiTurnOnHelper.isWifiEnabled(context)) {
                                    pendingWifiScanAction = { executeScan(dev) }
                                    showWifiScanPrompt = true
                                } else {
                                    executeScan(dev)
                                }
                            },
                            enabled = canStartScan,
                            interactionSource = scanInteraction,
                            shape = CircleShape,
                            color = if (collectedPages.isEmpty() && canStartScan) accent else trackBg,
                            border = if (collectedPages.isNotEmpty() || !canStartScan) BorderStroke(1.dp, hairline) else null,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 52.dp)
                                .tactileSpringPress(
                                    interactionSource = scanInteraction,
                                    enabled = canStartScan,
                                    pressedScale = 0.94f
                                )
                                .testTag("printer_scanner_start_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DocumentScanner,
                                    contentDescription = null,
                                    tint = if (collectedPages.isEmpty() && canStartScan) onAccent else if (canStartScan) accent else secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = if (collectedPages.isEmpty()) tr("Scan Page") else "+ ${tr("Scan More")}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (collectedPages.isEmpty() && canStartScan) onAccent else if (canStartScan) primaryText else secondaryText,
                                    maxLines = 1
                                )
                            }
                        }

                        if (collectedPages.isNotEmpty()) {
                            val importInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    val files = collectedPages.toList()
                                    onImportScannedFiles(files)
                                    dismissAnimated()
                                },
                                interactionSource = importInteraction,
                                shape = CircleShape,
                                color = accent,
                                modifier = Modifier
                                    .weight(1.15f)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .tactileSpringPress(interactionSource = importInteraction, pressedScale = 0.94f)
                                    .testTag("printer_scanner_import_pages_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = "${tr("Import")} ${collectedPages.size} ${if (collectedPages.size == 1) tr("Page") else tr("Pages")}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = onAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Cancel Scan Confirmation Dialog
    if (showCancelConfirmDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { showCancelConfirmDialog = false },
            cornerRadius = 26.dp,
            title = { Text(tr("Cancel Active Scan?"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    tr("Stop scanning on ${selectedScanner?.name ?: "the printer scanner"} and cancel the active eSCL scan job?")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirmDialog = false
                        EsclScannerManager.cancelActiveScan(context)
                        statusBanner = true to "Scan canceled"
                    },
                    modifier = Modifier.testTag("printer_scanner_confirm_cancel_button")
                ) {
                    Text(tr("Cancel Scan"), color = danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmDialog = false }) {
                    Text(tr("Continue Scanning"))
                }
            }
        )
    }

    // Add Manual Scanner IP Dialog
    if (showAddScannerDialog) {
        var hostInput by remember { mutableStateOf("") }
        var nameInput by remember { mutableStateOf("") }
        ExpressiveAlertDialog(
            onDismissRequest = { showAddScannerDialog = false },
            cornerRadius = 26.dp,
            title = { Text(tr("Add Wi-Fi Scanner"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text(tr("Printer IP Address or Hostname")) },
                        placeholder = { Text("192.168.1.50") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(tr("Scanner Name (Optional)")) },
                        placeholder = { Text("Network Printer Scanner") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        EsclScannerManager.addManualScanner(context, hostInput, nameInput)
                        showAddScannerDialog = false
                        statusBanner = true to "Probing ${hostInput.trim()} for eSCL..."
                    },
                    enabled = hostInput.isNotBlank()
                ) {
                    Text(tr("Connect"), color = accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddScannerDialog = false }) {
                    Text(tr("Cancel"))
                }
            }
        )
    }

    if (showWifiScanPrompt) {
        WifiRequiredPromptDialog(
            purpose = WifiPromptPurpose.SCAN,
            onWifiEnabled = {
                val action = pendingWifiScanAction
                showWifiScanPrompt = false
                pendingWifiScanAction = null
                PrintStationManager.startDiscovery(context)
                EsclScannerManager.startDiscovery(context)
                action?.invoke()
            },
            onDismiss = {
                showWifiScanPrompt = false
                pendingWifiScanAction = null
            }
        )
    }
}
