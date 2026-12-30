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
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.material.icons.filled.Send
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
internal fun PrintStationQueueRoute(
    jobs: List<PrintStationJob>,
    selectedPrinter: PrintStationPrinter,
    userExplicitlyChoseSystemSpooler: Boolean,
    palette: PrintStationPalette,
    msgOpenedSpooler: String,
    msgSpoolFileMissing: String,
    onRequestPrintNotificationPermission: (() -> Unit) -> Unit,
    onFeedbackBanner: (Pair<Boolean, String>) -> Unit,
    onPendingCancelJob: (PrintStationJob) -> Unit,
    onRequireWifiPrompt: (onRetryWifi: () -> Unit, onFallbackSystem: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    if (jobs.isEmpty()) {

        Box(

            modifier = Modifier

                .fillMaxSize()

                .padding(28.dp),

            contentAlignment = Alignment.Center

        ) {

            Column(

                horizontalAlignment = Alignment.CenterHorizontally,

                verticalArrangement = Arrangement.spacedBy(10.dp)

            ) {

                Surface(

                    shape = CircleShape,

                    color = palette.accentContainer,

                    modifier = Modifier.size(68.dp)

                ) {

                    Box(contentAlignment = Alignment.Center) {

                        Icon(

                            imageVector = Icons.Default.Print,

                            contentDescription = null,

                            tint = palette.accent,

                            modifier = Modifier.size(32.dp)

                        )

                    }

                }

                Text(

                    text = tr("No Print Jobs"),

                    style = MaterialTheme.typography.titleMedium,

                    fontWeight = FontWeight.Bold,

                    color = palette.primaryText

                )

                Text(

                    text = tr("Jobs prepared in ImposePrint Print Station appear here."),

                    style = MaterialTheme.typography.bodySmall,

                    color = palette.secondaryText,

                    textAlign = TextAlign.Center

                )

            }

        }

    } else {

        LazyColumn(

            modifier = Modifier.fillMaxSize(),

            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),

            verticalArrangement = Arrangement.spacedBy(12.dp)

        ) {

            items(

                items = jobs,

                key = { it.id },

                contentType = { "print_queue_job" }

            ) { job ->

                Ios26PrintQueueJobCard(

                    job = job,

                    selectedPrinter = selectedPrinter,

                    palette = palette,

                    onDispatch = {

                        fun runDispatch() {

                            onRequestPrintNotificationPermission {

                                if (selectedPrinter.isSystemPluginBackend) {

                                    val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)

                                    onFeedbackBanner(if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing)

                                } else {

                                    PrintStationManager.launchDispatchAsync(

                                        context = context,

                                        job = job,

                                        targetPrinter = selectedPrinter

                                    ) { res ->

                                        onFeedbackBanner(res.success to res.message)

                                    }

                                }

                            }

                        }

                        val needsWifiForReprint = !selectedPrinter.isSystemPluginBackend ||

                            (job.printerId != PrintStationManager.IN_APP_STATION_ID && !userExplicitlyChoseSystemSpooler)

                        if (needsWifiForReprint && !WifiTurnOnHelper.isWifiEnabled(context)) {

                            onRequireWifiPrompt(


                                {

                                PrintStationManager.startDiscovery(context)

                                runDispatch()


                                },


                                {

                                onRequestPrintNotificationPermission {

                                    val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)

                                    onFeedbackBanner(if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing)

                                }


                                }


                            )

                        } else {

                            runDispatch()

                        }

                    },

                    onSystemSpooler = {

                        onRequestPrintNotificationPermission {

                            val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)

                            onFeedbackBanner(if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing)

                        }

                    },

                    onSharePdf = {

                        val file = File(job.filePath)

                        if (file.exists()) {

                            PdfPrintHelper.shareOrViewPdfFile(context, file, job.title)

                        }

                    },

                    onCancel = { onPendingCancelJob(job) },

                    onReprint = {

                        fun runReprint() {

                            onRequestPrintNotificationPermission {

                                PrintStationManager.reprintJob(

                                    context = context,

                                    job = job,

                                    fallbackPrinter = selectedPrinter

                                ) { res ->

                                    onFeedbackBanner(res.success to res.message)

                                }

                            }

                        }

                        val needsWifiForReprint = !selectedPrinter.isSystemPluginBackend ||

                            (job.printerId != PrintStationManager.IN_APP_STATION_ID && !userExplicitlyChoseSystemSpooler)

                        if (needsWifiForReprint && !WifiTurnOnHelper.isWifiEnabled(context)) {

                            onRequireWifiPrompt(


                                {

                                PrintStationManager.startDiscovery(context)

                                runReprint()


                                },


                                {

                                onRequestPrintNotificationPermission {

                                    val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)

                                    onFeedbackBanner(if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing)

                                }


                                }


                            )

                        } else {

                            runReprint()

                        }

                    },

                    onResetTlsPin = {

                        if (job.remoteHost.isNotBlank()) {

                            LocalLanTlsPinStore.clearPinnedFingerprint(context, job.remoteHost)

                            onFeedbackBanner(true to "Cleared saved TLS certificate pin for ${job.remoteHost}. Tap Send to reconnect.")

                        }

                    },

                    onDelete = { PrintStationManager.deleteJob(context, job.id) }

                )

            }

        }

    }
}

@Composable
internal fun PrintStationSaveRecipeOverlay(
    copies: Int,
    selectedQuality: PrintStationQuality,
    colorMode: PrintStationColorMode,
    effectiveDuplexMode: PrintStationDuplexMode,
    selectedPaperSize: PaperSize,
    selectedOrientation: SheetOrientation,
    printLayoutModeOverride: LayoutMode?,
    onSaved: (recipes: List<PrintRecipe>, newRecipe: PrintRecipe) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
        val previewSummary = PrintRecipe(
            name = "Custom",
            copies = copies,
            quality = selectedQuality,
            colorMode = colorMode,
            duplexMode = effectiveDuplexMode,
            paperSize = selectedPaperSize,
            orientation = selectedOrientation,
            layoutMode = printLayoutModeOverride
        ).summaryTag()
        SavePrintRecipeDialog(
            summaryPreview = previewSummary,
            onSave = { recipeName ->
                val newRecipe = PrintRecipe(
                    name = recipeName,
                    copies = copies,
                    quality = selectedQuality,
                    colorMode = colorMode,
                    duplexMode = effectiveDuplexMode,
                    paperSize = selectedPaperSize,
                    orientation = selectedOrientation,
                    layoutMode = printLayoutModeOverride,
                    isBuiltIn = false
                )
                onSaved(PrintRecipeStore.saveCustom(context, newRecipe), newRecipe)
            },
            onDismiss = onDismiss
        )

}

@Composable
internal fun PrintStationCancelJobDialog(
    jobToCancel: PrintStationJob,
    palette: PrintStationPalette,
    onDismiss: () -> Unit,
    onFeedbackBanner: (Pair<Boolean, String>) -> Unit
) {
    val context = LocalContext.current
        ExpressiveAlertDialog(
            onDismissRequest = { onDismiss() },
            cornerRadius = 26.dp,
            title = {
                Text(
                    text = tr("Cancel Print Job?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (jobToCancel.remoteJobId > 0) {
                        "${tr("Stop printing")} \"${jobToCancel.title}\" ${tr("on")} ${jobToCancel.printerName} (IPP Job #${jobToCancel.remoteJobId})?"
                    } else {
                        "${tr("Cancel")} \"${jobToCancel.title}\" ${tr("from the Print Queue")}?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDismiss()
                        PrintStationManager.cancelJob(context, jobToCancel.id) { ok, msg ->
                            onFeedbackBanner(ok to msg)
                        }
                    },
                    modifier = Modifier.testTag("print_queue_confirm_cancel_button")
                ) {
                    Text(
                        text = tr("Cancel Print"),
                        color = palette.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onDismiss() },
                    modifier = Modifier.testTag("print_queue_keep_printing_button")
                ) {
                    Text(tr("Keep Printing"))
                }
            }
        )

}

@Composable
internal fun PrintStationAddPrinterOverlay(
    palette: PrintStationPalette,
    msgAddedPrinterPrefix: String,
    onPrinterAdded: (PrintStationPrinter) -> Unit,
    onFeedbackBanner: (Pair<Boolean, String>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
        AddManualPrinterDialog(
            palette = palette,
            onAdd = { name, host, port, protocol, resourcePath ->
                val added = PrintStationManager.addManualPrinter(
                    context = context,
                    name = name,
                    host = host,
                    port = port,
                    protocol = protocol,
                    resourcePath = resourcePath
                )
                if (added != null) {
                    onPrinterAdded(added)
                    onFeedbackBanner(true to "$msgAddedPrinterPrefix: ${added.name}")
                }
                onDismiss()
            },
            onDismiss = onDismiss
        )

}

@Composable
internal fun PrintStationWifiPromptOverlay(
    pendingWifiPrintAction: (() -> Unit)?,
    pendingWifiSystemFallbackAction: (() -> Unit)?,
    onSetUserChoseSystemSpooler: (Boolean) -> Unit,
    onClearAndDismiss: () -> Unit
) {
    val context = LocalContext.current
        val fallbackAction = pendingWifiSystemFallbackAction
        WifiRequiredPromptDialog(
            purpose = WifiPromptPurpose.PRINT,
            secondaryActionLabel = if (fallbackAction != null) tr("Save as PDF / System Print") else null,
            onSecondaryAction = if (fallbackAction != null) {
                {
                    onSetUserChoseSystemSpooler(true)
                    onClearAndDismiss()
                    fallbackAction()
                }
            } else {
                null
            },
            onWifiEnabled = {
                val action = pendingWifiPrintAction
                onClearAndDismiss()
                onSetUserChoseSystemSpooler(false)
                PrintStationManager.startDiscovery(context)
                action?.invoke()
            },
            onDismiss = {
                onClearAndDismiss()
            }
        )

}

@Composable
internal fun PrintStationManualDuplexOverlay(
    documentName: String,
    selectedPrinter: PrintStationPrinter,
    printers: List<PrintStationPrinter>,
    userExplicitlyChoseSystemSpooler: Boolean,
    activeOneBasedSheets: List<Int>,
    totalEffectiveSheets: Int,
    previewConfig: SheetConfig,
    duplexEdge: PrintStationDuplexMode,
    copies: Int,
    colorMode: PrintStationColorMode,
    selectedQuality: PrintStationQuality,
    selectedPaperSize: PaperSize,
    selectedOrientation: SheetOrientation,
    msgRenderFailed: String,
    msgStageFailed: String,
    msgOpenedSpooler: String,
    msgSpoolFileMissing: String,
    onPrepareSpoolPdf: suspend (List<Int>) -> File?,
    onRequestPrintNotificationPermission: (() -> Unit) -> Unit,
    onRequireWifiPrompt: (onRetryWifi: () -> Unit, onFallbackSystem: () -> Unit) -> Unit,
    onFallbackSystemSpooler: (SheetExportFilter) -> Unit,
    onFeedbackBanner: (Pair<Boolean, String>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isManualDuplexPrinting by remember { mutableStateOf(false) }
    var manualDuplexStatus by remember { mutableStateOf<String?>(null) }
        fun dispatchManualDuplexPass(passFilter: SheetExportFilter, reverseOrder: Boolean, label: String) {
            if (isManualDuplexPrinting) return
            val effectivePrinter = if (selectedPrinter.isSystemPluginBackend && !userExplicitlyChoseSystemSpooler) {
                printers.firstOrNull { !it.isSystemPluginBackend } ?: selectedPrinter
            } else {
                selectedPrinter
            }
            val selectedSheetsForPass = activeOneBasedSheets.filter { sheetNum ->
                when (passFilter) {
                    SheetExportFilter.FRONT_ONLY -> sheetNum % 2 == 1
                    SheetExportFilter.BACK_ONLY, SheetExportFilter.REVERSE_BACK_ONLY -> sheetNum % 2 == 0
                    else -> true
                }
            }.let { list -> if (reverseOrder) list.reversed() else list }

            if (selectedSheetsForPass.isEmpty()) {
                manualDuplexStatus = com.example.util.LocaleHelper.translate("No sheets in this pass.")
                return
            }

            if (!effectivePrinter.isSystemPluginBackend && !WifiTurnOnHelper.isWifiEnabled(context)) {
                onRequireWifiPrompt(
                    {
                        PrintStationManager.startDiscovery(context)
                        dispatchManualDuplexPass(passFilter, reverseOrder, label)
                    },
                    { onFallbackSystemSpooler(passFilter) }
                )
                return
            }

            isManualDuplexPrinting = true
            manualDuplexStatus = "${com.example.util.LocaleHelper.translate("Preparing")} $label..."
            onRequestPrintNotificationPermission {
                coroutineScope.launch {
                    try {
                        val pdfFile = onPrepareSpoolPdf(selectedSheetsForPass)
                        if (pdfFile == null || !pdfFile.exists()) {
                            manualDuplexStatus = msgRenderFailed
                        } else {
                            val job = withContext(Dispatchers.IO) {
                                PrintStationManager.enqueueFromFile(
                                    context = context,
                                    sourcePdfFile = pdfFile,
                                    title = "${documentName.ifBlank { "Document" }} ($label)",
                                    printer = effectivePrinter,
                                    source = if (effectivePrinter.isSystemPluginBackend) PrintStationJobSource.SYSTEM_PLUGIN else PrintStationJobSource.IN_APP,
                                    copies = copies,
                                    colorMode = colorMode,
                                    duplexMode = PrintStationDuplexMode.SIMPLEX,
                                    quality = selectedQuality,
                                    sheetFilter = passFilter,
                                    paperSize = selectedPaperSize,
                                    orientation = selectedOrientation,
                                    pageCountHint = selectedSheetsForPass.size
                                )
                            }
                            if (job == null) {
                                manualDuplexStatus = msgStageFailed
                            } else if (effectivePrinter.isSystemPluginBackend) {
                                val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                manualDuplexStatus = if (ok) "$label: $msgOpenedSpooler" else msgSpoolFileMissing
                            } else {
                                PrintStationManager.launchDispatchAsync(
                                    context = context,
                                    job = job,
                                    targetPrinter = effectivePrinter
                                ) { res ->
                                    manualDuplexStatus = "$label: ${res.message}"
                                    onFeedbackBanner(res.success to res.message)
                                }
                                manualDuplexStatus = "$label ${com.example.util.LocaleHelper.translate("sent to")} ${effectivePrinter.name}"
                            }
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (t: Throwable) {
                        manualDuplexStatus = t.localizedMessage ?: msgRenderFailed
                    } finally {
                        isManualDuplexPrinting = false
                    }
                }
            }
        }

        GuidedManualDuplexDialog(
            printerName = selectedPrinter.name,
            totalSheets = activeOneBasedSheets.size.coerceAtLeast(totalEffectiveSheets),
            initialShortEdgeFlip = previewConfig.impositionOrder == ImpositionOrder.BOOKLET || duplexEdge == PrintStationDuplexMode.SHORT_EDGE,
            isPrintingStep = isManualDuplexPrinting,
            stepStatusMessage = manualDuplexStatus,
            onPrintFrontPass = { _ ->
                dispatchManualDuplexPass(SheetExportFilter.FRONT_ONLY, false, com.example.util.LocaleHelper.translate("Front Sides"))
            },
            onPrintBackPass = { _, reverseBack ->
                val filter = if (reverseBack) SheetExportFilter.REVERSE_BACK_ONLY else SheetExportFilter.BACK_ONLY
                dispatchManualDuplexPass(filter, reverseBack, com.example.util.LocaleHelper.translate("Back Sides"))
            },
            onDismiss = onDismiss
        )

}

internal fun LazyListScope.printStationInlineQueueItems(
    context: android.content.Context,
    jobs: List<PrintStationJob>,
    selectedPrinter: PrintStationPrinter,
    userExplicitlyChoseSystemSpooler: Boolean,
    palette: PrintStationPalette,
    msgOpenedSpooler: String,
    msgSpoolFileMissing: String,
    onRequestPrintNotificationPermission: (() -> Unit) -> Unit,
    onFeedbackBanner: (Pair<Boolean, String>) -> Unit,
    onPendingCancelJob: (PrintStationJob) -> Unit,
    onRequireWifiPrompt: (onRetryWifi: () -> Unit, onFallbackSystem: () -> Unit) -> Unit
) {
    val hasClearable = jobs.any {
        it.status == PrintStationJobStatus.COMPLETED ||
            it.status == PrintStationJobStatus.CANCELED ||
            it.status == PrintStationJobStatus.FAILED
    }
    if (hasClearable) {
        item(key = "inline_queue_clear_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (jobs.size == 1) {
                        "1 ${tr("job in history")}"
                    } else {
                        "${jobs.size} ${tr("jobs in history")}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.secondaryText
                )
                Surface(
                    onClick = { PrintStationManager.clearCompletedJobs(context) },
                    shape = CircleShape,
                    color = palette.accentContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("print_station_clear_completed_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = tr("Clear Finished"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent
                        )
                    }
                }
            }
        }
    }

    if (jobs.isEmpty()) {
        item(key = "inline_queue_empty") {
            Ios26GroupedSection(palette = palette) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.accentContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Text(
                        text = tr("No Print Jobs Yet"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                    Text(
                        text = tr("Tap Print above to send this document to your printer. Live progress, Cancel, and 1-tap Reprint appear here."),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        items(
            items = jobs,
            key = { "tab_job_${it.id}" },
            contentType = { "print_queue_job" }
        ) { job ->
            Ios26PrintQueueJobCard(
                job = job,
                selectedPrinter = selectedPrinter,
                palette = palette,
                onDispatch = {
                    fun runDispatch() {
                        onRequestPrintNotificationPermission {
                            if (selectedPrinter.isSystemPluginBackend) {
                                val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                onFeedbackBanner(if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing)
                            } else {
                                PrintStationManager.launchDispatchAsync(
                                    context = context,
                                    job = job,
                                    targetPrinter = selectedPrinter
                                ) { res ->
                                    onFeedbackBanner(res.success to res.message)
                                }
                            }
                        }
                    }
                    val needsWifiForReprint = !selectedPrinter.isSystemPluginBackend ||
                        (job.printerId != PrintStationManager.IN_APP_STATION_ID && !userExplicitlyChoseSystemSpooler)
                    if (needsWifiForReprint && !WifiTurnOnHelper.isWifiEnabled(context)) {
                        onRequireWifiPrompt(
                            {
                                PrintStationManager.startDiscovery(context)
                                runDispatch()
                            },
                            {
                                onRequestPrintNotificationPermission {
                                    val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                    onFeedbackBanner(if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing)
                                }
                            }
                        )
                    } else {
                        runDispatch()
                    }
                },
                onSystemSpooler = {
                    onRequestPrintNotificationPermission {
                        val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                        onFeedbackBanner(if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing)
                    }
                },
                onSharePdf = {
                    val file = File(job.filePath)
                    if (file.exists()) {
                        PdfPrintHelper.shareOrViewPdfFile(context, file, job.title)
                    }
                },
                onCancel = { onPendingCancelJob(job) },
                onReprint = {
                    fun runReprint() {
                        onRequestPrintNotificationPermission {
                            PrintStationManager.reprintJob(
                                context = context,
                                job = job,
                                fallbackPrinter = selectedPrinter
                            ) { res ->
                                onFeedbackBanner(res.success to res.message)
                            }
                        }
                    }
                    val needsWifiForReprint = !selectedPrinter.isSystemPluginBackend ||
                        (job.printerId != PrintStationManager.IN_APP_STATION_ID && !userExplicitlyChoseSystemSpooler)
                    if (needsWifiForReprint && !WifiTurnOnHelper.isWifiEnabled(context)) {
                        onRequireWifiPrompt(
                            {
                                PrintStationManager.startDiscovery(context)
                                runReprint()
                            },
                            {
                                onRequestPrintNotificationPermission {
                                    val ok = PrintStationManager.handoffJobToSystemSpooler(context, job)
                                    onFeedbackBanner(if (ok) true to msgOpenedSpooler else false to msgSpoolFileMissing)
                                }
                            }
                        )
                    } else {
                        runReprint()
                    }
                },
                onResetTlsPin = {
                    if (job.remoteHost.isNotBlank()) {
                        LocalLanTlsPinStore.clearPinnedFingerprint(context, job.remoteHost)
                        onFeedbackBanner(true to "Cleared saved TLS certificate pin for ${job.remoteHost}. Tap Send to reconnect.")
                    }
                },
                onDelete = { PrintStationManager.deleteJob(context, job.id) }
            )
        }
    }
}

