package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.print.EsclScannerManager
import com.example.print.PrintQueueNotificationHelper
import com.example.print.PrintStationColorMode
import com.example.print.PrintStationDuplexMode
import com.example.print.PrintStationJobSource
import com.example.print.PrintStationManager
import com.example.print.PrintStationQuality
import com.example.print.ScanImageEnhancer
import com.example.print.ScannerColorMode
import com.example.print.ScannerInputSource
import com.example.print.ScannerQuality
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.LocalIsLightCanvasTone
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.tactileSpringPress
import com.example.util.LocaleHelper
import com.example.util.PdfExporter
import com.example.util.SheetExportFilter
import com.example.util.WifiPromptPurpose
import com.example.util.WifiRequiredPromptDialog
import com.example.util.WifiTurnOnHelper
import com.example.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Reimagined Smart Copy Console:
 * 1. Top Visual Scan Stage (inviting dual-source copier bed when empty, or live page tray when populated)
 * 2. Compact 2-Column Tactile Copier Option Grid (Copies, Color/B&W, 1-Up/2-Up, Auto-Clean, Quality, Target Printer)
 * 3. Sticky Bottom Action Dock ("Copy N Pages" + "Edit") anchored safely at thumb reach.
 *
 * Strictly follows Page Weaver's canonical Material 3 Expressive / Full Dark / Full Light themes,
 * reserving frosted glass strictly for Expressive mode.
 */
@Composable
fun SmartCopyStudioDialog(
    incomingCameraUris: List<Uri> = emptyList(),
    onConsumeIncomingCameraUris: () -> Unit = {},
    onLaunchPhoneCamera: () -> Unit,
    onOpenInEditor: (List<Uri>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val isLightTone = LocalIsLightCanvasTone.current
    val reducedMotion = rememberIsReducedMotionEnabled()

    val accent = scheme.primary
    val onAccent = scheme.onPrimary
    val primaryText = scheme.onSurface
    val secondaryText = scheme.onSurfaceVariant
    val positive = com.example.ui.theme.LocalThemeColorfulPalette.current.emerald
        .ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val trackBg = com.example.ui.theme.themedSettingsSubCardColor()
    val hairline = com.example.ui.theme.themedSettingsBorderColor()

    val scanners by EsclScannerManager.scanners.collectAsStateWithLifecycle()
    val scanProgress by EsclScannerManager.scanProgress.collectAsStateWithLifecycle()
    val printers by PrintStationManager.printers.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        EsclScannerManager.startDiscovery(context)
        PrintStationManager.startDiscovery(context)
    }
    DisposableEffect(Unit) {
        onDispose {
            EsclScannerManager.stopDiscovery()
            PrintStationManager.stopDiscovery()
        }
    }

    var scannedFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var selectedScannerId by remember { mutableStateOf<String?>(null) }
    var selectedPrinterId by remember { mutableStateOf<String?>(null) }
    var copies by remember { mutableIntStateOf(1) }
    var isBlackAndWhite by remember { mutableStateOf(true) }
    var twoUpPaperSaver by remember { mutableStateOf(false) }
    var autoCleanMargins by remember { mutableStateOf(true) }
    var quality by remember { mutableStateOf(PrintStationQuality.NORMAL) }
    var isPrinting by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var pendingWifiAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingWifiPurpose by remember { mutableStateOf(WifiPromptPurpose.SCAN) }
    var pendingWifiSecondaryLabel by remember { mutableStateOf<String?>(null) }
    var pendingWifiSecondaryAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showSmartCopyWifiPrompt by remember { mutableStateOf(false) }

    val requestPrintNotificationPermission = rememberPrintNotificationPermissionRequester()

    LaunchedEffect(scanners) {
        if (selectedScannerId == null && scanners.isNotEmpty()) {
            selectedScannerId = scanners.first().id
        }
    }
    LaunchedEffect(printers) {
        val lanPrinters = printers.filterNot { it.isSystemPluginBackend }
        if (selectedPrinterId == null && lanPrinters.isNotEmpty()) {
            selectedPrinterId = lanPrinters.first().id
        }
    }

    LaunchedEffect(incomingCameraUris) {
        if (incomingCameraUris.isNotEmpty()) {
            val urisSnapshot = incomingCameraUris.toList()
            onConsumeIncomingCameraUris()
            statusBanner = true to LocaleHelper.translate("Enhancing scanned pages...")
            val copied = withContext(Dispatchers.IO) {
                val outDir = File(context.cacheDir, "smart_copy_pages").apply { mkdirs() }
                urisSnapshot.mapNotNull { uri ->
                    runCatching {
                        val dest = File(outDir, "copy_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(dest).use { out -> input.copyTo(out) }
                        }
                        if (dest.exists() && dest.length() > 0L) {
                            if (autoCleanMargins) {
                                runCatching { ScanImageEnhancer.enhanceScannedFile(dest) }.onFailure { com.example.util.AppLogger.d("SmartCopyStudioDialog", "Operation failed", it) }
                            }
                            dest
                        } else null
                    }.onFailure { com.example.util.AppLogger.d("SmartCopyStudioDialog", "Operation failed", it) }.getOrNull()
                }
            }
            if (copied.isNotEmpty()) {
                scannedFiles = scannedFiles + copied
                statusBanner = true to "${LocaleHelper.translate("Added")} ${copied.size} ${LocaleHelper.translate("page(s) from Camera")}"
            } else {
                statusBanner = false to LocaleHelper.translate("Could not read scanned image from camera.")
            }
        }
    }

    val activeScanner = scanners.find { it.id == selectedScannerId } ?: scanners.firstOrNull()
    val activePrinter = printers.find { it.id == selectedPrinterId }
        ?: printers.firstOrNull { !it.isSystemPluginBackend }
        ?: PrintStationManager.systemPluginBackendPrinter

    fun startPrinterScan() {
        if (!WifiTurnOnHelper.isWifiEnabled(context)) {
            pendingWifiPurpose = WifiPromptPurpose.SCAN
            pendingWifiSecondaryLabel = LocaleHelper.translate("Use Phone Camera")
            pendingWifiSecondaryAction = { onLaunchPhoneCamera() }
            pendingWifiAction = {
                EsclScannerManager.startDiscovery(context)
                PrintStationManager.startDiscovery(context)
                if (activeScanner != null) startPrinterScan()
            }
            showSmartCopyWifiPrompt = true
            return
        }
        val dev = activeScanner
        if (dev == null) {
            statusBanner = false to LocaleHelper.translate("No Wi-Fi scanner found yet. Wake your printer on Wi-Fi or use Phone Camera.")
        } else {
            statusBanner = null
            EsclScannerManager.startScan(
                context = context,
                device = dev,
                source = if (dev.capabilities.supportsAdf) ScannerInputSource.FEEDER else ScannerInputSource.PLATEN,
                colorMode = if (isBlackAndWhite) ScannerColorMode.GRAYSCALE else ScannerColorMode.COLOR,
                quality = ScannerQuality.NORMAL,
                autoDeskewAndClean = autoCleanMargins
            ) { files, err ->
                if (files.isNotEmpty()) {
                    scannedFiles = scannedFiles + files
                    statusBanner = true to "${LocaleHelper.translate("Scanned")} ${files.size} ${LocaleHelper.translate("page(s) from")} ${dev.name}"
                } else if (!err.isNullOrBlank()) {
                    statusBanner = false to err
                }
            }
        }
    }

    fun triggerSmartCopyPrint(forceSystemSpooler: Boolean = false) {
        if (isPrinting || scannedFiles.isEmpty()) return
        val targetPrinter = if (forceSystemSpooler) {
            PrintStationManager.systemPluginBackendPrinter
        } else {
            activePrinter
        }
        if (!targetPrinter.isSystemPluginBackend && !WifiTurnOnHelper.isWifiEnabled(context)) {
            pendingWifiPurpose = WifiPromptPurpose.PRINT
            pendingWifiSecondaryLabel = LocaleHelper.translate("Save as PDF / System Print")
            pendingWifiSecondaryAction = {
                selectedPrinterId = PrintStationManager.systemPluginBackendPrinter.id
                triggerSmartCopyPrint(forceSystemSpooler = true)
            }
            pendingWifiAction = {
                PrintStationManager.startDiscovery(context)
                triggerSmartCopyPrint(forceSystemSpooler = false)
            }
            showSmartCopyWifiPrompt = true
            return
        }
        requestPrintNotificationPermission {
            isPrinting = true
            statusBanner = true to LocaleHelper.translate("Preparing clean copy PDF...")
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                try {
                    val pdfFile = withContext(Dispatchers.IO) {
                        val pageItems = scannedFiles.mapIndexedNotNull { idx, file ->
                            val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@mapIndexedNotNull null
                            PageItem(
                                id = "copy_${idx}_${file.name}",
                                sourceName = "Smart Copy",
                                originalPageIndex = idx,
                                bitmap = bmp,
                                highResBitmap = bmp,
                                sourceImagePath = file.absolutePath
                            )
                        }
                        if (pageItems.isEmpty()) return@withContext null
                        val copyConfig = SheetConfig(
                            paperSize = PaperSize.A4,
                            layoutMode = if (twoUpPaperSaver) LayoutMode.TWO_IN_ONE else LayoutMode.ONE_IN_ONE,
                            orientation = if (twoUpPaperSaver) SheetOrientation.LANDSCAPE else SheetOrientation.PORTRAIT,
                            isEcoMode = isBlackAndWhite,
                            drawMargins = twoUpPaperSaver,
                            marginPt = if (twoUpPaperSaver) 16f else 0f,
                            spacingPt = if (twoUpPaperSaver) 12f else 0f
                        )
                        val sheets = PdfExporter.composeSheets(pageItems, copyConfig)
                        val outPdf = PdfExporter.exportToCachePdf(
                            context = context,
                            sheets = sheets,
                            config = copyConfig,
                            suggestedFileName = "Smart_Copy_${System.currentTimeMillis() % 10000}.pdf",
                            filter = SheetExportFilter.ALL,
                            highResolutionMode = quality != PrintStationQuality.DRAFT,
                            workspacePages = pageItems,
                            pdfOptimizationPreset = quality.optimizationPreset
                        )
                        pageItems.forEach { runCatching { if (!it.bitmap.isRecycled) it.bitmap.recycle() }.onFailure { com.example.util.AppLogger.d("SmartCopyStudioDialog", "Operation failed", it) } }
                        outPdf
                    }

                    if (pdfFile == null || !pdfFile.exists()) {
                        statusBanner = false to LocaleHelper.translate("Failed to build copy PDF. Please try again.")
                    } else {
                        val colorMode = if (isBlackAndWhite) PrintStationColorMode.MONOCHROME else PrintStationColorMode.COLOR
                        val job = withContext(Dispatchers.IO) {
                            PrintStationManager.enqueueFromFile(
                                context = context,
                                sourcePdfFile = pdfFile,
                                title = "Smart Copy (${scannedFiles.size}p)",
                                printer = targetPrinter,
                                source = if (targetPrinter.isSystemPluginBackend) PrintStationJobSource.SYSTEM_PLUGIN else PrintStationJobSource.IN_APP,
                                copies = copies,
                                colorMode = colorMode,
                                duplexMode = PrintStationDuplexMode.SIMPLEX,
                                quality = quality,
                                sheetFilter = SheetExportFilter.ALL,
                                paperSize = PaperSize.A4,
                                orientation = if (twoUpPaperSaver) SheetOrientation.LANDSCAPE else SheetOrientation.PORTRAIT,
                                pageCountHint = if (twoUpPaperSaver) (scannedFiles.size + 1) / 2 else scannedFiles.size
                            )
                        }
                        if (job == null) {
                            statusBanner = false to LocaleHelper.translate("Could not stage copy job.")
                        } else if (targetPrinter.isSystemPluginBackend) {
                            val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                            statusBanner = if (ok) {
                                true to LocaleHelper.translate("Sent Smart Copy to Android Print Spooler")
                            } else {
                                false to LocaleHelper.translate("Could not open Android Print Spooler")
                            }
                        } else {
                            PrintStationManager.launchDispatchAsync(
                                context = context,
                                job = job,
                                targetPrinter = targetPrinter
                            ) { res ->
                                statusBanner = res.success to res.message
                            }
                            statusBanner = true to "${LocaleHelper.translate("Copying")} ${copies}× ${LocaleHelper.translate("to")} ${targetPrinter.name}..."
                        }
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    statusBanner = false to (t.localizedMessage ?: LocaleHelper.translate("Copy failed"))
                } finally {
                    isPrinting = false
                }
            }
        }
    }

    FullScreenStudioDialog(
        onDismissRequest = {
            if (!scanProgress.isScanning && !isPrinting) onDismiss()
        },
        modifier = Modifier.testTag("smart_copy_studio_dialog")
    ) { dismissAnimated ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FullScreenStudioTopBar(
                title = tr("Smart Copy"),
                subtitle = activePrinter.name,
                onNavigateBack = {
                    if (scanProgress.isScanning) {
                        EsclScannerManager.cancelActiveScan(context)
                    }
                    dismissAnimated()
                },
                leadingBadgeIcon = Icons.Default.ContentCopy,
                leadingBadgeAccent = accent,
                actions = {
                    StudioCircleActionButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = tr("Refresh Printers & Scanners"),
                        tint = accent,
                        size = 48.dp,
                        iconSize = 19.dp,
                        onClick = {
                            if (!WifiTurnOnHelper.isWifiEnabled(context)) {
                                pendingWifiPurpose = WifiPromptPurpose.SCAN
                                pendingWifiSecondaryLabel = LocaleHelper.translate("Use Phone Camera")
                                pendingWifiSecondaryAction = { onLaunchPhoneCamera() }
                                pendingWifiAction = {
                                    EsclScannerManager.startDiscovery(context)
                                    PrintStationManager.startDiscovery(context)
                                }
                                showSmartCopyWifiPrompt = true
                            } else {
                                EsclScannerManager.startDiscovery(context)
                                PrintStationManager.startDiscovery(context)
                            }
                        },
                        modifier = Modifier.testTag("smart_copy_refresh_button")
                    )
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status feedback banner
                statusBanner?.let { (ok, msg) ->
                    item(key = "smart_copy_status") {
                        val tint = if (ok) positive else scheme.error
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = tint.copy(alpha = 0.13f),
                            border = BorderStroke(0.9.dp, tint.copy(alpha = 0.38f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = primaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { statusBanner = null }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Dismiss"),
                                        tint = secondaryText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. TOP VISUAL STAGE: Copier Bed / Live Scanned Page Tray
                item(key = "smart_copy_visual_stage") {
                    StudioGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (scannedFiles.isEmpty()) tr("Scan Original Pages") else "${scannedFiles.size} ${tr("Page(s) Ready")}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText
                                    )
                                    Text(
                                        text = activeScanner?.let { "${tr("Scanner")}: ${it.name}" }
                                            ?: tr("Capture from Wi-Fi printer or phone camera"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (scannedFiles.isNotEmpty()) {
                                    Surface(
                                        onClick = { scannedFiles = emptyList() },
                                        shape = CircleShape,
                                        color = trackBg
                                    ) {
                                        Text(
                                            text = tr("Clear"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = secondaryText,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            // Scanned Page Preview Tray when pages are captured
                            if (scannedFiles.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(scannedFiles, key = { _, f -> f.absolutePath }) { index, file ->
                                        SmartCopyPageThumb(
                                            file = file,
                                            pageNumber = index + 1,
                                            hairline = hairline,
                                            onRemove = {
                                                scannedFiles = scannedFiles.filterNot { it.absolutePath == file.absolutePath }
                                            }
                                        )
                                    }
                                }
                            }

                            // Dual Capture Source Tiles (Big visual cards when empty, compact add pills when populated)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val printerScanInt = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = { startPrinterScan() },
                                    enabled = !scanProgress.isScanning,
                                    interactionSource = printerScanInt,
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (activeScanner != null) accent else trackBg,
                                    border = if (activeScanner == null) BorderStroke(1.dp, hairline) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = if (scannedFiles.isEmpty()) 68.dp else 46.dp)
                                        .tactileSpringPress(interactionSource = printerScanInt, pressedScale = 0.95f)
                                        .testTag("smart_copy_scan_printer_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        if (scanProgress.isScanning) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = if (activeScanner != null) onAccent else accent,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.DocumentScanner,
                                                contentDescription = null,
                                                tint = if (activeScanner != null) onAccent else accent,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(7.dp))
                                        Column {
                                            Text(
                                                text = if (scanProgress.isScanning) tr("Scanning…") else if (scannedFiles.isEmpty()) tr("Printer Scan") else "+ ${tr("Printer")}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (activeScanner != null) onAccent else primaryText,
                                                maxLines = 1
                                            )
                                            if (scannedFiles.isEmpty()) {
                                                Text(
                                                    text = if (activeScanner?.capabilities?.supportsAdf == true) tr("Flatbed & ADF") else tr("Wi-Fi eSCL"),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = if (activeScanner != null) onAccent.copy(alpha = 0.82f) else secondaryText,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                val cameraScanInt = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = onLaunchPhoneCamera,
                                    enabled = !scanProgress.isScanning,
                                    interactionSource = cameraScanInt,
                                    shape = RoundedCornerShape(16.dp),
                                    color = trackBg,
                                    border = BorderStroke(1.dp, hairline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = if (scannedFiles.isEmpty()) 68.dp else 46.dp)
                                        .tactileSpringPress(interactionSource = cameraScanInt, pressedScale = 0.95f)
                                        .testTag("smart_copy_scan_camera_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Column {
                                            Text(
                                                text = if (scannedFiles.isEmpty()) tr("Phone Camera") else "+ ${tr("Camera")}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryText,
                                                maxLines = 1
                                            )
                                            if (scannedFiles.isEmpty()) {
                                                Text(
                                                    text = tr("AI Edge Crop"),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = secondaryText,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = scanProgress.isScanning,
                                enter = expressiveSpringExpand(reducedMotion),
                                exit = expressiveSpringShrink(reducedMotion)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = scanProgress.statusText.ifBlank { tr("Scanning page...") },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = { EsclScannerManager.cancelActiveScan(context) },
                                        shape = CircleShape,
                                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                    ) {
                                        Text(tr("Cancel"), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. COMPACT 2-COLUMN TACTILE COPIER OPTION CONSOLE
                item(key = "smart_copy_console_grid") {
                    StudioGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Row 1: Copies Stepper Tile + Color/B&W Tile
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Copies Stepper Tile
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = trackBg,
                                    border = BorderStroke(0.8.dp, hairline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 68.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = tr("Copies"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = secondaryText
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            IconButton(
                                                onClick = { copies = (copies - 1).coerceAtLeast(1) },
                                                enabled = copies > 1
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(accent.copy(alpha = if (copies > 1) 0.14f else 0.05f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = tr("Decrease copies"), tint = accent, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                            Text(
                                                text = copies.toString(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = primaryText
                                            )
                                            IconButton(
                                                onClick = { copies = (copies + 1).coerceAtMost(99) }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(accent.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = tr("Increase copies"), tint = accent, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                // Color Mode Toggle Tile
                                SmartCopyOptionTile(
                                    label = tr("Color"),
                                    value = if (isBlackAndWhite) tr("B&W Saver") else tr("Full Color"),
                                    icon = Icons.Default.Palette,
                                    highlighted = !isBlackAndWhite,
                                    accent = accent,
                                    trackBg = trackBg,
                                    hairline = hairline,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isBlackAndWhite = !isBlackAndWhite
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Row 2: Layout (1-Up / 2-Up) Tile + Auto-Clean Tile
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SmartCopyOptionTile(
                                    label = tr("Layout"),
                                    value = if (twoUpPaperSaver) tr("2-Up Saver") else tr("1-Up Full"),
                                    icon = Icons.Default.GridView,
                                    highlighted = twoUpPaperSaver,
                                    accent = accent,
                                    trackBg = trackBg,
                                    hairline = hairline,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        twoUpPaperSaver = !twoUpPaperSaver
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                SmartCopyOptionTile(
                                    label = tr("Auto-Clean"),
                                    value = if (autoCleanMargins) tr("Deskew ON") else tr("Original"),
                                    icon = Icons.Default.AutoFixHigh,
                                    highlighted = autoCleanMargins,
                                    accent = accent,
                                    trackBg = trackBg,
                                    hairline = hairline,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        autoCleanMargins = !autoCleanMargins
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Quality Segmented Pill (Draft / Normal / Best)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(trackBg)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    PrintStationQuality.DRAFT,
                                    PrintStationQuality.NORMAL,
                                    PrintStationQuality.BEST
                                ).forEach { q ->
                                    val selected = quality == q
                                    Surface(
                                        onClick = { quality = q },
                                        shape = CircleShape,
                                        color = if (selected) accent else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                            Text(
                                                text = tr(q.label),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) onAccent else primaryText
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 0.7.dp, color = hairline)

                            // Compact Target Printer Selector Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activePrinter.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = activePrinter.endpointLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val lanPrinters = printers.filterNot { it.isSystemPluginBackend }
                                if (lanPrinters.size > 1) {
                                    Surface(
                                        onClick = {
                                            val idx = lanPrinters.indexOfFirst { it.id == activePrinter.id }
                                            selectedPrinterId = lanPrinters[(idx + 1) % lanPrinters.size].id
                                        },
                                        shape = CircleShape,
                                        color = accent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = tr("Switch"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. STICKY BOTTOM ACTION DOCK (Thumb-Reach Primary Copy CTA + Edit Button)
            val canCopy = scannedFiles.isNotEmpty() && !isPrinting && !scanProgress.isScanning
            val copyInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (scannedFiles.isNotEmpty()) {
                    val editInt = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            val uris = scannedFiles.map { file ->
                                com.example.util.AndroidCompatUtils.safeFileProviderUri(context, file)
                                    ?: Uri.fromFile(file)
                            }
                            onOpenInEditor(uris)
                        },
                        interactionSource = editInt,
                        shape = CircleShape,
                        color = trackBg,
                        border = BorderStroke(1.dp, hairline),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 52.dp)
                            .tactileSpringPress(editInt, pressedScale = 0.94f)
                            .testTag("smart_copy_edit_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = tr("Edit"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                        }
                    }
                }

                Surface(
                    onClick = { triggerSmartCopyPrint() },
                    enabled = canCopy,
                    interactionSource = copyInteraction,
                    shape = CircleShape,
                    color = if (canCopy) accent else trackBg,
                    border = if (!canCopy) BorderStroke(1.dp, hairline) else null,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .tactileSpringPress(interactionSource = copyInteraction, enabled = canCopy, pressedScale = 0.95f)
                        .testTag("smart_copy_print_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp)
                    ) {
                        if (isPrinting) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = onAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = null,
                                tint = if (canCopy) onAccent else secondaryText.copy(alpha = 0.55f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (scannedFiles.isEmpty()) {
                                tr("Scan a Page to Copy")
                            } else {
                                "${tr("Copy")} ${scannedFiles.size} ${if (scannedFiles.size == 1) tr("Page") else tr("Pages")} (${copies}×)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (canCopy) onAccent else secondaryText.copy(alpha = 0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showSmartCopyWifiPrompt) {
        val secondaryAction = pendingWifiSecondaryAction
        WifiRequiredPromptDialog(
            purpose = pendingWifiPurpose,
            secondaryActionLabel = pendingWifiSecondaryLabel,
            onSecondaryAction = if (secondaryAction != null) {
                {
                    showSmartCopyWifiPrompt = false
                    pendingWifiAction = null
                    pendingWifiSecondaryAction = null
                    secondaryAction()
                }
            } else {
                null
            },
            onWifiEnabled = {
                val action = pendingWifiAction
                showSmartCopyWifiPrompt = false
                pendingWifiAction = null
                pendingWifiSecondaryAction = null
                EsclScannerManager.startDiscovery(context)
                PrintStationManager.startDiscovery(context)
                action?.invoke()
            },
            onDismiss = {
                showSmartCopyWifiPrompt = false
                pendingWifiAction = null
                pendingWifiSecondaryAction = null
            }
        )
    }
}

@Composable
private fun SmartCopyOptionTile(
    label: String,
    value: String,
    icon: ImageVector,
    highlighted: Boolean,
    accent: Color,
    trackBg: Color,
    hairline: Color,
    primaryText: Color,
    secondaryText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) accent.copy(alpha = 0.14f) else trackBg,
        border = BorderStroke(
            width = if (highlighted) 1.2.dp else 0.8.dp,
            color = if (highlighted) accent.copy(alpha = 0.65f) else hairline
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .tactileSpringPress(interaction, pressedScale = 0.95f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) accent else secondaryText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryText,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) accent else primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmartCopyPageThumb(
    file: File,
    pageNumber: Int,
    hairline: Color,
    onRemove: () -> Unit
) {
    val thumb: Bitmap? = remember(file.absolutePath, file.lastModified()) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > 260) sample *= 2
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }.onFailure { com.example.util.AppLogger.d("SmartCopyStudioDialog", "Operation failed", it) }.getOrNull()
    }
    Box(
        modifier = Modifier
            .width(86.dp)
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(0.8.dp, hairline, RoundedCornerShape(12.dp))
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb.asImageBitmap(),
                contentDescription = "${tr("Page")} $pageNumber",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = hairline)
            }
        }
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(5.dp)
        ) {
            Text(
                text = "$pageNumber",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onRemove
                )
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = tr("Remove Page"),
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
