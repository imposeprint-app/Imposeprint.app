package com.example.ui.components

import android.content.Context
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
import com.example.print.PrinterErrorDiagnosis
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


@OptIn(ExperimentalLayoutApi::class)
internal fun androidx.compose.foundation.lazy.LazyListScope.printStationQuickItems(
    context: Context,
    palette: PrintStationPalette,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    includePreviewInQuickTab: Boolean,
    renderPreviewAndPreflightItems: @Composable (Boolean) -> Unit,
    selectedPrinter: PrintStationPrinter,
    selectedCaps: IppPrinterCapabilities?,
    isScanning: Boolean,
    isScanningSelectedCaps: Boolean,
    userExplicitlyChoseSystemSpooler: Boolean,
    printerHardwareAlert: PrinterErrorDiagnosis?,
    savedRecipes: List<PrintRecipe>,
    activeRecipeId: String?,
    copies: Int,
    selectedQuality: PrintStationQuality,
    resolvedDraftDpi: Int,
    resolvedNormalDpi: Int,
    resolvedBestDpi: Int,
    resolvedActiveDpi: Int,
    canColor: Boolean,
    isBlackAndWhite: Boolean,
    canDoubleSided: Boolean,
    isDoubleSided: Boolean,
    duplexEdge: PrintStationDuplexMode,
    totalEffectiveSheets: Int,
    reducedMotion: Boolean,
    onOpenPrinters: () -> Unit,
    onApplyRecipe: (PrintRecipe) -> Unit,
    onDeleteCustomRecipe: (String) -> Unit,
    onRequestSaveRecipe: () -> Unit,
    onChangeCopies: (Int) -> Unit,
    onSelectQuality: (PrintStationQuality) -> Unit,
    onSetBlackAndWhite: (Boolean) -> Unit,
    onSetDoubleSided: (Boolean) -> Unit,
    onSelectDuplexEdge: (PrintStationDuplexMode) -> Unit,
    onOpenManualDuplex: () -> Unit
) {
    if (includePreviewInQuickTab) {
        item(key = "ios26_preview_and_preflight") {
            renderPreviewAndPreflightItems(false)
        }
    }

    // Printer Card + Live Ink/Paper Telemetry & Hardware Alerts
    item(key = "ios26_group_printer") {
        Ios26GroupedSection(palette = palette) {
        Ios26DisclosureRow(
            label = tr("Printer"),
            value = when {
                !selectedPrinter.isSystemPluginBackend -> selectedPrinter.name
                userExplicitlyChoseSystemSpooler -> selectedPrinter.name
                isScanning -> tr("Searching Wi-Fi...")
                else -> tr("Select Printer")
            },
            palette = palette,
            leadingIcon = if (selectedPrinter.isSystemPluginBackend) Icons.Default.Print else Icons.AutoMirrored.Filled.Send,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenPrinters()
            },
            modifier = Modifier.testTag("ios_print_row_printer")
        )

        if (!selectedPrinter.isSystemPluginBackend) {
            val isTlsActive = selectedPrinter.isEncrypted || selectedCaps?.isEncryptedConnection == true
            val capSummary = when {
                isScanningSelectedCaps -> tr("Scanning printer capabilities...")
                selectedCaps != null && selectedCaps.isScanned -> {
                    val colorTag = if (selectedCaps.supportsColor) tr("Color") else tr("Mono only")
                    val duplexTag = if (selectedCaps.duplexKnownUnsupported) tr("Single-sided") else tr("Duplex")
                    val dpiTag = "${resolvedDraftDpi}/${resolvedNormalDpi}/${resolvedBestDpi} DPI"
                    "$colorTag • $duplexTag • $dpiTag"
                }
                else -> selectedPrinter.endpointLabel
            }
            Ios26InsetDivider(palette.hairline)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrinterLiveStatusBadge(
                        status = selectedCaps?.liveStatus ?: PrinterLiveStatus.UNKNOWN,
                        positiveColor = palette.positive,
                        dangerColor = palette.danger,
                        secondaryText = palette.secondaryText
                    )

                    Surface(
                        shape = CircleShape,
                        color = if (isTlsActive) palette.positive.copy(alpha = 0.16f) else palette.controlTrackBg
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isTlsActive) palette.positive else palette.secondaryText,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (isTlsActive) tr("TLS Pin") else tr("LAN"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (isTlsActive) palette.positive else palette.secondaryText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        onClick = {
                            PrintStationManager.scanPrinterCapabilitiesAsync(
                                context = context,
                                printer = selectedPrinter,
                                forceRefresh = true
                            )
                        },
                        enabled = !isScanningSelectedCaps,
                        shape = CircleShape,
                        color = palette.accentContainer,
                        modifier = Modifier.testTag("print_station_rescan_caps_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            if (isScanningSelectedCaps) {
                                CircularProgressIndicator(
                                    strokeWidth = 1.8.dp,
                                    color = palette.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = tr("Rescan Capabilities"),
                                        tint = palette.accent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = tr("Scan"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = capSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (selectedCaps != null) {
                    PrinterSuppliesAndTraysPanel(
                        capabilities = selectedCaps,
                        accent = palette.accent,
                        positiveColor = palette.positive,
                        dangerColor = palette.danger,
                        trackBg = palette.controlTrackBg,
                        hairline = palette.hairline,
                        primaryText = palette.primaryText,
                        secondaryText = palette.secondaryText,
                        isDark = palette.isDark
                    )
                }

                if (printerHardwareAlert != null) {
                    val alertTint = if (printerHardwareAlert.isWarningOnly) palette.accent else palette.danger
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = alertTint.copy(alpha = 0.13f),
                        border = BorderStroke(0.8.dp, alertTint.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = alertTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "[${printerHardwareAlert.code}] ${printerHardwareAlert.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = alertTint
                                )
                                Text(
                                    text = "${printerHardwareAlert.meaning} ${printerHardwareAlert.actionHint}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = palette.primaryText.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Reusable 1-Tap Print Recipes (replaces old duplicate Presets dropdown)
item(key = "print_station_recipes_strip") {
    PrintRecipesStrip(
        recipes = savedRecipes,
        activeRecipeId = activeRecipeId,
        onApplyRecipe = { recipe ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onApplyRecipe(recipe)
        },
        onDeleteCustomRecipe = { recipeId ->
            onDeleteCustomRecipe(recipeId)
        },
        onRequestSaveRecipe = { onRequestSaveRecipe() }
    )
}

// Everyday Core Controls: Copies · Quality · Color/B&W · Double-Sided / Manual Flip
item(key = "ios26_group_quick_controls") {
    Ios26GroupedSection(palette = palette) {
        // Copies Stepper
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = tr("Copies"),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = palette.primaryText
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = copies.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent
                )
                Surface(
                    shape = CircleShape,
                    color = palette.controlTrackBg,
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(palette.hairline, palette.hairline))
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(38.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(48.dp)
                                .fillMaxHeight()
                                .clickable(enabled = copies > 1) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onChangeCopies((copies - 1).coerceAtLeast(1))
                                }
                                .testTag("print_station_copies_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = tr("Decrease copies"),
                                tint = if (copies > 1) palette.primaryText else palette.secondaryText.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .height(18.dp)
                                .background(palette.hairline)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(48.dp)
                                .fillMaxHeight()
                                .clickable(enabled = copies < 99) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onChangeCopies((copies + 1).coerceAtMost(99))
                                }
                                .testTag("print_station_copies_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = tr("Increase copies"),
                                tint = if (copies < 99) palette.primaryText else palette.secondaryText.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Ios26InsetDivider(palette.hairline)

        // Print Quality (Draft / Normal / Best)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tr("Print Quality"),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = palette.primaryText
                    )
                }
                Text(
                    text = "$resolvedActiveDpi DPI",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent
                )
            }

            Ios26SegmentedControl(
                options = listOf(
                    PrintStationQuality.DRAFT to "${tr("Draft")} ($resolvedDraftDpi)",
                    PrintStationQuality.NORMAL to "${tr("Normal")} ($resolvedNormalDpi)",
                    PrintStationQuality.BEST to "${tr("Best")} ($resolvedBestDpi)"
                ),
                selected = selectedQuality,
                palette = palette,
                onSelect = { quality ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectQuality(quality)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ios_print_quality_segmented")
            )
        }

        Ios26InsetDivider(palette.hairline)

        Ios26SwitchRow(
            label = tr("Black & White"),
            subtitle = if (!canColor) tr("Monochrome printer (Color unavailable)") else null,
            checked = isBlackAndWhite || !canColor,
            enabled = canColor,
            palette = palette,
            onCheckedChange = {
                onSetBlackAndWhite(it)
            },
            modifier = Modifier.testTag("ios_print_switch_bw")
        )

        Ios26InsetDivider(palette.hairline)

        Ios26SwitchRow(
            label = tr("Double-Sided"),
            subtitle = if (!canDoubleSided) tr("Single-sided printer • Use Guided 2-Sided below") else null,
            checked = isDoubleSided && canDoubleSided,
            enabled = canDoubleSided,
            palette = palette,
            onCheckedChange = {
                onSetDoubleSided(it)
            },
            modifier = Modifier.testTag("ios_print_switch_duplex")
        )

        AnimatedVisibility(
            visible = isDoubleSided && canDoubleSided,
            enter = expressiveSpringExpand(reducedMotion),
            exit = expressiveSpringShrink(reducedMotion)
        ) {
            Column {
                Ios26InsetDivider(palette.hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr("Flip"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                        modifier = Modifier.weight(0.38f)
                    )
                    Ios26SegmentedControl(
                        options = listOf(
                            PrintStationDuplexMode.LONG_EDGE to tr("Long Edge"),
                            PrintStationDuplexMode.SHORT_EDGE to tr("Short Edge")
                        ),
                        selected = duplexEdge,
                        palette = palette,
                        onSelect = {
                            onSelectDuplexEdge(it)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = totalEffectiveSheets >= 2 && (!canDoubleSided || !isDoubleSided),
            enter = expressiveSpringExpand(reducedMotion),
            exit = expressiveSpringShrink(reducedMotion)
        ) {
            Column {
                Ios26InsetDivider(palette.hairline)
                Ios26DisclosureRow(
                    label = tr("Guided Manual 2-Sided"),
                    value = tr("2-Step Flip"),
                    palette = palette,
                    highlightValue = true,
                    onClick = {
                        onOpenManualDuplex()
                    },
                    modifier = Modifier.testTag("ios_print_manual_duplex_row")
                )
            }
        }
        }
    }
}
