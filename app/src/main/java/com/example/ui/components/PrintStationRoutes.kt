package com.example.ui.components

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.LocalStudioAdaptiveMetrics
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.ensureWcagContrastOver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ComposedSheet
import com.example.model.CropRect
import com.example.model.DraftPrintSettings
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaperSize
import com.example.model.PdfOptimizationPreset
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.print.InstalledPrintPlugin
import com.example.print.InstalledThirdPartyPrintApp
import com.example.print.IppPrinterCapabilities
import com.example.print.LocalLanTlsPinStore
import com.example.print.PreflightQuickAction
import com.example.print.PrintPreflightEngine
import com.example.print.PrintQueueNotificationHelper
import com.example.print.PrintRecipe
import com.example.print.PrintRecipeStore
import com.example.print.PrintStationColorMode
import com.example.print.PrintStationDuplexMode
import com.example.print.PrintStationJob
import com.example.print.PrintStationJobSource
import com.example.print.PrintStationJobStatus
import com.example.print.PrintStationManager
import com.example.print.PrintStationPrinter
import com.example.print.PrintStationProtocol
import com.example.print.PrintStationQuality
import com.example.print.PrinterErrorCatalog
import com.example.print.PrinterLiveStatus
import com.example.ui.theme.ExpressiveAlertDialog
import com.example.ui.theme.LocalIsLightCanvasTone
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.util.PdfExporter
import com.example.util.PdfPrintHelper
import com.example.util.SheetExportFilter
import com.example.util.WifiPromptPurpose
import com.example.util.WifiRequiredPromptDialog
import com.example.util.WifiTurnOnHelper
import com.example.util.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun PrintStationPrintersRoute(
    printers: List<PrintStationPrinter>,
    selectedPrinter: PrintStationPrinter,
    selectedPrinterId: String,
    installedPlugins: List<InstalledPrintPlugin>,
    installedPrintApps: List<InstalledThirdPartyPrintApp>,
    printerCapabilitiesMap: Map<String, IppPrinterCapabilities>,
    isScanning: Boolean,
    userExplicitlyChoseSystemSpooler: Boolean,
    palette: PrintStationPalette,
    msgOpenPrintSettingsFallback: String,
    onSelectLanPrinter: (String) -> Unit,
    onSelectSystemSpooler: (String) -> Unit,
    onManualPrinterRemoved: (String) -> Unit,
    onOpenAddPrinter: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
        val systemBackend = printers.firstOrNull { it.isSystemPluginBackend }
            ?: PrintStationManager.systemPluginBackendPrinter
        val lanPrinters = printers.filter { !it.isSystemPluginBackend }
        val enabledPluginCount = installedPlugins.count { it.isEnabled }
        val opensMenuLabel = tr("Opens Android Print Menu")
        val offLabel = tr("Off")
        val onLabel = tr("on")
        val appsLabel = tr("Apps")
        val pluginsEnabledLabel = tr("plugins enabled")
        val installedPluginsLabel = tr("installed plugins on this device")
        val configurePrintServicesLabel = tr("Configure Installed Print Services or Save as PDF")
        val printerAppsLabel = tr("printer apps")
        val detectedPluginsSummary = when {
            installedPlugins.isNotEmpty() -> {
                val pluginNames = installedPlugins.joinToString(", ") {
                    if (it.isEnabled) it.label else "${it.label} ($offLabel)"
                }
                val countPrefix = if (enabledPluginCount < installedPlugins.size) {
                    "$enabledPluginCount/${installedPlugins.size} $onLabel • "
                } else {
                    ""
                }
                "$opensMenuLabel • $countPrefix$pluginNames"
            }
            installedPrintApps.isNotEmpty() -> {
                "$opensMenuLabel • $appsLabel: ${
                    installedPrintApps.take(4).joinToString(", ") { it.label }
                }"
            }
            else -> systemBackend.endpointLabel
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "lan_printers_section_header") {
                Text(
                    text = tr("SILENT WI-FI / DIRECT PRINTERS"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = palette.secondaryText,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            item(key = "lan_printers_list") {
                Ios26GroupedSection(palette = palette) {
                    if (lanPrinters.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 58.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.accent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    tint = palette.secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = if (isScanning) {
                                    tr("Searching Wi-Fi for IPP / Network printers...")
                                } else {
                                    tr("No Wi-Fi printers found yet. Ensure your printer is on the same Wi-Fi or add its IP below.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryText
                            )
                        }
                    } else {
                        lanPrinters.forEachIndexed { idx, printer ->
                            val isSelected = printer.id == selectedPrinter.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 62.dp)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectLanPrinter(printer.id)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("print_station_printer_${printer.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) palette.accentContainer else palette.controlTrackBg,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = null,
                                            tint = if (isSelected) palette.accent else palette.secondaryText,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    val pCaps = printerCapabilitiesMap[printer.id]
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = printer.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = palette.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (printer.isEncrypted || pCaps?.isEncryptedConnection == true) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = tr("TLS Encrypted"),
                                                tint = palette.positive,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (pCaps != null && pCaps.isScanned) {
                                            PrinterLiveStatusBadge(
                                                status = pCaps.liveStatus,
                                                positiveColor = palette.positive,
                                                dangerColor = palette.danger,
                                                secondaryText = palette.secondaryText,
                                                compact = true
                                            )
                                        }
                                        Text(
                                            text = if (pCaps != null && pCaps.isScanned) {
                                                val colorTxt = if (pCaps.supportsColor) "Color" else "Mono"
                                                val dupTxt = if (pCaps.duplexKnownUnsupported) "1-Sided" else "Duplex"
                                                val trayNote = pCaps.paperTrays.firstOrNull()?.let { t ->
                                                    if (t.isEmpty) " • Paper Empty"
                                                    else if (t.mediaLabel.isNotBlank()) " • ${t.mediaLabel}"
                                                    else ""
                                                }.orEmpty()
                                                "$colorTxt • $dupTxt$trayNote"
                                            } else {
                                                printer.endpointLabel
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }
                                if (printer.isManual) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = tr("Remove printer"),
                                        tint = palette.danger.copy(alpha = 0.88f),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                PrintStationManager.removeManualPrinter(context, printer.id)
                                                onManualPrinterRemoved(printer.id)
                                            }
                                            .padding(7.dp)
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = tr("Selected"),
                                            tint = palette.onAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            if (idx < lanPrinters.lastIndex) {
                                Ios26InsetDivider(palette.hairline)
                            }
                        }
                    }
                    Ios26InsetDivider(palette.hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 54.dp)
                            .clickable(onClick = onOpenAddPrinter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("print_station_add_printer_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = tr("Add Network Printer (IP / Port)"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item(key = "system_plugins_section_header") {
                Text(
                    text = tr("ANDROID SYSTEM PRINT MENU (FALLBACK)"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = palette.secondaryText,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            item(key = "system_plugins_group") {
                val isBackendSelected = systemBackend.id == selectedPrinter.id && userExplicitlyChoseSystemSpooler
                Ios26GroupedSection(palette = palette) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 64.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSystemSpooler(systemBackend.id)
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("print_station_printer_${systemBackend.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isBackendSelected) palette.accentContainer else palette.controlTrackBg,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Print,
                                    contentDescription = null,
                                    tint = if (isBackendSelected) palette.accent else palette.secondaryText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = systemBackend.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isBackendSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = detectedPluginsSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isBackendSelected) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = tr("Selected"),
                                    tint = palette.onAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    Ios26InsetDivider(palette.hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 58.dp)
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_PRINT_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        msgOpenPrintSettingsFallback,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("print_station_system_settings_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Manage Android Print Plugins"),
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.primaryText
                            )
                            Text(
                                text = buildString {
                                    when {
                                        installedPlugins.isNotEmpty() && enabledPluginCount < installedPlugins.size ->
                                            append("$enabledPluginCount/${installedPlugins.size} $pluginsEnabledLabel")
                                        installedPlugins.isNotEmpty() ->
                                            append("${installedPlugins.size} $installedPluginsLabel")
                                        else ->
                                            append(configurePrintServicesLabel)
                                    }
                                    if (installedPrintApps.isNotEmpty()) {
                                        append(" • ${installedPrintApps.size} $printerAppsLabel")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.secondaryText.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

}
