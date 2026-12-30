package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLightCanvasTone
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.tactileSpringPress
import com.example.util.PdfExporter
import com.example.util.tr
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Lightweight SharedPreferences backup for Print Station settings per draft key so that even if
 * the user accidentally closes the Print Station modal before a draft auto-saves, their print-only
 * crop, layout, and print options are safely preserved on reopen.
 */
internal object PrintStationSessionBackup {
    private const val PREFS_NAME = "pageweaver_print_station_session_backup"

    private fun keyFor(draftKey: String): String {
        val clean = draftKey.trim().ifBlank { "default" }
        return "session_${clean.hashCode()}"
    }

    fun save(context: Context, draftKey: String, settings: DraftPrintSettings) {
        try {
            val obj = JSONObject().apply {
                put("printerId", settings.printerId)
                put("presetId", settings.presetId)
                put("copies", settings.copies)
                put("isDoubleSided", settings.isDoubleSided)
                put("duplexEdgeName", settings.duplexEdgeName)
                put("isBlackAndWhite", settings.isBlackAndWhite)
                settings.paperSizeOverride?.let { put("paperSizeOverride", it.name) }
                settings.orientationOverride?.let { put("orientationOverride", it.name) }
                put("printQuality", settings.printQuality.name)
                put("sheetFilterName", settings.sheetFilterName)
                val exArr = JSONArray()
                settings.excludedSheetNumbers.sorted().forEach { exArr.put(it) }
                put("excludedSheetNumbers", exArr)
                settings.printCropRect?.takeIf { !it.isFull }?.let { cr ->
                    put("printCropRect", JSONObject().apply {
                        put("left", cr.left.toDouble())
                        put("top", cr.top.toDouble())
                        put("right", cr.right.toDouble())
                        put("bottom", cr.bottom.toDouble())
                    })
                }
                settings.printLayoutModeOverride?.let { put("printLayoutModeOverride", it.name) }
                settings.printImpositionOrderOverride?.let { put("printImpositionOrderOverride", it.name) }
                settings.printMarginPtOverride?.let { put("printMarginPtOverride", it.toDouble()) }
                settings.printSpacingPtOverride?.let { put("printSpacingPtOverride", it.toDouble()) }
                settings.printShowCutLinesOverride?.let { put("printShowCutLinesOverride", it) }
                put("hasCustomSaved", settings.hasCustomSaved)
            }
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(keyFor(draftKey), obj.toString())
                .apply()
        } catch (ignoredEx: Throwable) {
            // Non-fatal backup failure
            com.example.util.AppLogger.d("PrintStationCropLayoutView", "Ignored Throwable", ignoredEx)
        }
    }

    fun load(context: Context, draftKey: String): DraftPrintSettings? {
        return try {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(keyFor(draftKey), null) ?: return null
            val obj = JSONObject(raw)
            val excludedSet = mutableSetOf<Int>()
            val exArr = obj.optJSONArray("excludedSheetNumbers")
            if (exArr != null) {
                for (i in 0 until exArr.length()) {
                    val v = exArr.optInt(i, -1)
                    if (v > 0) excludedSet.add(v)
                }
            }
            val crop = obj.optJSONObject("printCropRect")?.let { crObj ->
                val l = crObj.optDouble("left", 0.0).toFloat().coerceIn(0f, 0.90f)
                val t = crObj.optDouble("top", 0.0).toFloat().coerceIn(0f, 0.90f)
                val r = crObj.optDouble("right", 1.0).toFloat().coerceIn(l + 0.05f, 1f)
                val b = crObj.optDouble("bottom", 1.0).toFloat().coerceIn(t + 0.05f, 1f)
                CropRect(l, t, r, b).takeIf { !it.isFull }
            }
            DraftPrintSettings(
                printerId = obj.optString("printerId", "pageweaver_inapp_station").ifBlank { "pageweaver_inapp_station" },
                presetId = obj.optString("presetId", "PRINT_MASTER").ifBlank { "PRINT_MASTER" },
                copies = obj.optInt("copies", 1).coerceIn(1, 99),
                isDoubleSided = obj.optBoolean("isDoubleSided", true),
                duplexEdgeName = obj.optString("duplexEdgeName", "LONG_EDGE").ifBlank { "LONG_EDGE" },
                isBlackAndWhite = obj.optBoolean("isBlackAndWhite", false),
                paperSizeOverride = obj.optString("paperSizeOverride", "").takeIf { it.isNotBlank() }?.let {
                    runCatching { PaperSize.valueOf(it) }.onFailure { com.example.util.AppLogger.d("PrintStationCropLayoutView", "Operation failed", it) }.getOrNull()
                },
                orientationOverride = obj.optString("orientationOverride", "").takeIf { it.isNotBlank() }?.let {
                    runCatching { SheetOrientation.valueOf(it) }.onFailure { com.example.util.AppLogger.d("PrintStationCropLayoutView", "Operation failed", it) }.getOrNull()
                },
                printQuality = runCatching {
                    PdfOptimizationPreset.valueOf(obj.optString("printQuality", PdfOptimizationPreset.PRINT_MASTER.name))
                }.onFailure { com.example.util.AppLogger.d("PrintStationCropLayoutView", "Operation failed", it) }.getOrDefault(PdfOptimizationPreset.PRINT_MASTER),
                sheetFilterName = obj.optString("sheetFilterName", "ALL").ifBlank { "ALL" },
                excludedSheetNumbers = excludedSet,
                printCropRect = crop,
                printLayoutModeOverride = obj.optString("printLayoutModeOverride", "").takeIf { it.isNotBlank() }?.let {
                    runCatching { LayoutMode.valueOf(it) }.onFailure { com.example.util.AppLogger.d("PrintStationCropLayoutView", "Operation failed", it) }.getOrNull()
                },
                printImpositionOrderOverride = obj.optString("printImpositionOrderOverride", "").takeIf { it.isNotBlank() }?.let {
                    runCatching { ImpositionOrder.valueOf(it) }.onFailure { com.example.util.AppLogger.d("PrintStationCropLayoutView", "Operation failed", it) }.getOrNull()
                },
                printMarginPtOverride = if (obj.has("printMarginPtOverride")) {
                    obj.optDouble("printMarginPtOverride", 0.0).toFloat().coerceIn(0f, 144f)
                } else null,
                printSpacingPtOverride = if (obj.has("printSpacingPtOverride")) {
                    obj.optDouble("printSpacingPtOverride", 0.0).toFloat().coerceIn(0f, 72f)
                } else null,
                printShowCutLinesOverride = if (obj.has("printShowCutLinesOverride")) {
                    obj.optBoolean("printShowCutLinesOverride", false)
                } else null,
                hasCustomSaved = obj.optBoolean("hasCustomSaved", false)
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun clear(context: Context, draftKey: String) {
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(keyFor(draftKey))
                .apply()
        } catch (t: Throwable) {
            com.example.util.AppLogger.d("PrintCropStore", "Failed to clear print crop draft state", t)
        }
    }
}

private val PRINT_LAYOUT_MODES = listOf(
    LayoutMode.ONE_IN_ONE,
    LayoutMode.TWO_IN_ONE,
    LayoutMode.TWO_IN_ONE_VERTICAL,
    LayoutMode.FOUR_IN_ONE,
    LayoutMode.SIX_IN_ONE,
    LayoutMode.EIGHT_IN_ONE,
    LayoutMode.NINE_IN_ONE
)

private val PRINT_IMPOSITION_ORDERS = listOf(
    ImpositionOrder.SEQUENTIAL,
    ImpositionOrder.BOOKLET,
    ImpositionOrder.CUT_AND_STACK,
    ImpositionOrder.STEP_AND_REPEAT
)

/**
 * In-station Print-Only Crop & Layout editor screen.
 * Mirrors the main editor's crop & layout ergonomics, but applies STRICTLY to the Print Station
 * live preview, generated print PDF, and printed output — leaving the main editor untouched and
 * auto-saving if the print menu is accidentally closed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PrintOnlyCropLayoutView(
    previewSheet: ComposedSheet?,
    sourcePageForDragCrop: PageItem? = null,
    previewConfig: SheetConfig,
    baseConfig: SheetConfig,
    isMonochrome: Boolean,
    printCropRect: CropRect,
    layoutModeOverride: LayoutMode?,
    impositionOrderOverride: ImpositionOrder?,
    marginPtOverride: Float?,
    spacingPtOverride: Float?,
    showCutLinesOverride: Boolean?,
    accent: Color,
    onAccent: Color,
    accentContainer: Color,
    cardBg: Color,
    cardBorder: Brush,
    trackBg: Color,
    hairline: Color,
    primaryText: Color,
    secondaryText: Color,
    isDark: Boolean,
    onCropChange: (CropRect) -> Unit,
    onLayoutModeChange: (LayoutMode?) -> Unit,
    onImpositionOrderChange: (ImpositionOrder?) -> Unit,
    onMarginChange: (Float?) -> Unit,
    onSpacingChange: (Float?) -> Unit,
    onShowCutLinesChange: (Boolean?) -> Unit,
    onResetAll: () -> Unit
) {
    val activeLayout = layoutModeOverride ?: baseConfig.layoutMode
    val activeOrder = impositionOrderOverride ?: baseConfig.impositionOrder
    val activeMargin = marginPtOverride ?: baseConfig.effectiveMargin
    val activeSpacing = spacingPtOverride ?: baseConfig.spacingPt
    val activeCutLines = showCutLinesOverride ?: baseConfig.showCutLines
    val hasAnyOverride = !printCropRect.isFull ||
        layoutModeOverride != null ||
        impositionOrderOverride != null ||
        marginPtOverride != null ||
        spacingPtOverride != null ||
        showCutLinesOverride != null

    val isLightTone = LocalIsLightCanvasTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current

    var showDragCropFrame by remember { mutableStateOf(sourcePageForDragCrop != null) }
    val uncroppedSingleConfig = remember(baseConfig, isMonochrome) {
        baseConfig.copy(
            layoutMode = LayoutMode.ONE_IN_ONE,
            impositionOrder = ImpositionOrder.SEQUENTIAL,
            drawMargins = false,
            marginPt = 0f,
            spacingPt = 0f,
            showCutLines = false,
            isEcoMode = isMonochrome
        )
    }
    val uncroppedSingleSheet = remember(sourcePageForDragCrop, uncroppedSingleConfig) {
        sourcePageForDragCrop?.let { page ->
            PdfExporter.composeSheets(listOf(page), uncroppedSingleConfig).firstOrNull()
        }
    }

    val previewBlock: @Composable (Boolean) -> Unit = { isLandscapePane ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isLandscapePane) 6.dp else 10.dp),
            modifier = if (isLandscapePane) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        ) {
            if (uncroppedSingleSheet != null && previewSheet != null) {
                Surface(
                    shape = CircleShape,
                    color = trackBg,
                    border = BorderStroke(0.8.dp, hairline),
                    modifier = Modifier.fillMaxWidth(if (isLandscapePane) 0.96f else 0.82f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf(
                            true to tr("Drag Crop Frame"),
                            false to tr("Sheet Preview")
                        ).forEach { (isDragMode, lbl) ->
                            val selected = showDragCropFrame == isDragMode
                            val thumbBg = when {
                                !selected -> Color.Transparent
                                isPureWhite -> Color.White
                                else -> MaterialTheme.colorScheme.surfaceContainerLowest
                            }
                            val segInteraction = remember { MutableInteractionSource() }
                            Surface(
                                shape = CircleShape,
                                color = thumbBg,
                                border = if (selected) BorderStroke(0.8.dp, hairline) else null,
                                shadowElevation = if (selected && !isDark) 1.5.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = if (isLandscapePane) 32.dp else 34.dp)
                                    .tactileSpringPress(segInteraction, pressedScale = 0.93f)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = segInteraction,
                                        indication = null
                                    ) { showDragCropFrame = isDragMode }
                                    .testTag(if (isDragMode) "print_crop_mode_drag" else "print_crop_mode_sheet")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) accent else primaryText.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showDragCropFrame && uncroppedSingleSheet != null) {
                PrintTouchDragCropFrame(
                    uncroppedSheet = uncroppedSingleSheet,
                    sheetConfig = uncroppedSingleConfig,
                    isMonochrome = isMonochrome,
                    cropRect = printCropRect,
                    accent = accent,
                    isDark = isDark,
                    onCropChange = onCropChange,
                    modifier = if (isLandscapePane) {
                        Modifier.fillMaxWidth().weight(1f)
                    } else {
                        Modifier.fillMaxWidth().height(256.dp)
                    }
                )
            } else if (previewSheet != null) {
                val aspect = if (previewSheet.sheetWidth > 0f && previewSheet.sheetHeight > 0f) {
                    (previewSheet.sheetWidth / previewSheet.sheetHeight).coerceIn(0.40f, 2.40f)
                } else 0.72f
                val grayscaleFilter = remember {
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                }
                BoxWithConstraints(
                    modifier = if (isLandscapePane) {
                        Modifier.fillMaxWidth().weight(1f)
                    } else {
                        Modifier.fillMaxWidth().height(240.dp)
                    },
                    contentAlignment = Alignment.Center
                ) {
                    val availH = maxHeight.coerceAtLeast(80.dp)
                    val availW = maxWidth.coerceAtLeast(80.dp)
                    val previewH = if (availW / availH > aspect) availH else availW / aspect
                    val previewW = previewH * aspect
                    Box(
                        modifier = Modifier
                            .size(width = previewW, height = previewH)
                            .shadow(10.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .border(1.4.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            if (w > 2f && h > 2f && previewSheet.sheetWidth > 0f && previewSheet.sheetHeight > 0f) {
                                val scale = minOf(w / previewSheet.sheetWidth, h / previewSheet.sheetHeight)
                                val dx = (w - previewSheet.sheetWidth * scale) / 2f
                                val dy = (h - previewSheet.sheetHeight * scale) / 2f
                                drawContext.canvas.nativeCanvas.save()
                                drawContext.canvas.nativeCanvas.translate(dx, dy)
                                PdfExporter.drawSheetToCanvas(
                                    canvas = drawContext.canvas.nativeCanvas,
                                    sheet = previewSheet,
                                    config = previewConfig,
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
            }

            Text(
                text = if (showDragCropFrame && uncroppedSingleSheet != null) {
                    "${tr("Drag corners, edges, or frame")} • ${
                        if (printCropRect.isFull) tr("Full Page (100%)")
                        else "Keep ${((printCropRect.right - printCropRect.left) * 100f).roundToInt()}% × ${((printCropRect.bottom - printCropRect.top) * 100f).roundToInt()}%"
                    }"
                } else {
                    "${tr("Print Preview")} • ${activeLayout.label} • ${
                        if (printCropRect.isFull) tr("No extra crop")
                        else "L ${printCropRect.leftPercent}%  T ${printCropRect.topPercent}%  R ${printCropRect.rightPercent}%  B ${printCropRect.bottomPercent}%"
                    }"
                },
                style = MaterialTheme.typography.labelSmall,
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isLandscapeSplit = maxWidth > maxHeight && maxWidth >= 520.dp && (previewSheet != null || sourcePageForDragCrop != null)
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(if (isLandscapeSplit) 10.dp else 0.dp)
    ) {
        if (isLandscapeSplit) {
            Box(
                modifier = Modifier
                    .weight(0.46f)
                    .padding(start = 12.dp, top = 4.dp, bottom = 8.dp)
            ) {
                previewBlock(true)
            }
        }

    LazyColumn(
        modifier = Modifier
            .weight(if (isLandscapeSplit) 0.54f else 1f)
            .testTag("print_station_crop_layout_view"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = if (isLandscapeSplit) 4.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Print-only isolation notice banner (concise)
        item(key = "print_crop_scope_banner") {
            StudioGlassCard(
                cornerRadius = 18.dp,
                accentBorder = accent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Crop,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tr("Print-only crop & layout — editor pages stay untouched."),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = primaryText
                    )
                }
            }
        }

        // Interactive Touch-Drag Print Crop Frame + Imposed Sheet Preview Toggle (portrait only; landscape uses left pane)
        if (!isLandscapeSplit && (previewSheet != null || sourcePageForDragCrop != null)) {
            item(key = "print_crop_live_preview") {
                previewBlock(false)
            }
        }

        // Section 1: Print-Only Crop Controls
        item(key = "print_crop_section") {
            StudioGlassCard(cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                imageVector = Icons.Default.Crop,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = tr("Print Crop (Edges)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                        }
                        if (!printCropRect.isFull) {
                            Surface(
                                onClick = { onCropChange(CropRect.FULL) },
                                shape = CircleShape,
                                color = accentContainer,
                                modifier = Modifier.testTag("print_crop_reset_crop_button")
                            ) {
                                Text(
                                    text = tr("Clear Crop"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Unified Crop Controls matching Main Editor (Presets | L/T/R/B Margin Readout + Nudge)
                    var printCropTab by remember { mutableStateOf(CropControlSection.PRESETS) }
                    val marginReadout = "L:${printCropRect.leftPercent}% T:${printCropRect.topPercent}% R:${printCropRect.rightPercent}% B:${printCropRect.bottomPercent}%"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UnifiedCropPill(
                            text = tr("Presets"),
                            leadingIcon = Icons.Default.Star,
                            isSelected = printCropTab == CropControlSection.PRESETS,
                            horizontalPadding = 11.dp,
                            onClick = { printCropTab = CropControlSection.PRESETS }
                        )
                        UnifiedCropPill(
                            text = marginReadout,
                            isSelected = printCropTab == CropControlSection.NUDGE,
                            accentTextWhenUnselected = true,
                            horizontalPadding = 11.dp,
                            onClick = {
                                printCropTab = if (printCropTab == CropControlSection.NUDGE) {
                                    CropControlSection.PRESETS
                                } else {
                                    CropControlSection.NUDGE
                                }
                            }
                        )
                    }

                    if (printCropTab == CropControlSection.NUDGE) {
                        UnifiedCropNudgeRow(
                            currentCropRect = printCropRect,
                            onCropRectChange = onCropChange
                        )
                    } else {
                        UnifiedCropPresetsRow(
                            currentCropRect = printCropRect,
                            bitmapForAutoTrim = sourcePageForDragCrop?.effectiveBitmap,
                            includeHalfPageSplits = true,
                            onCropRectChange = onCropChange
                        )
                    }

                    HorizontalDivider(thickness = 0.6.dp, color = hairline)

                    // Precision edge trim sliders
                    PrintTrimSliderRow(
                        label = tr("Top Trim"),
                        value = printCropRect.top,
                        valueRange = 0f..0.45f,
                        valueText = "${printCropRect.topPercent}%",
                        accent = accent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onValueChange = { newTop ->
                            val clamped = newTop.coerceIn(0f, (printCropRect.bottom - 0.10f).coerceAtLeast(0f))
                            onCropChange(printCropRect.copy(top = clamped))
                        }
                    )
                    PrintTrimSliderRow(
                        label = tr("Bottom Trim"),
                        value = 1f - printCropRect.bottom,
                        valueRange = 0f..0.45f,
                        valueText = "${printCropRect.bottomPercent}%",
                        accent = accent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onValueChange = { trimBottom ->
                            val newBottom = (1f - trimBottom).coerceIn((printCropRect.top + 0.10f).coerceAtMost(1f), 1f)
                            onCropChange(printCropRect.copy(bottom = newBottom))
                        }
                    )
                    PrintTrimSliderRow(
                        label = tr("Left Trim"),
                        value = printCropRect.left,
                        valueRange = 0f..0.45f,
                        valueText = "${printCropRect.leftPercent}%",
                        accent = accent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onValueChange = { newLeft ->
                            val clamped = newLeft.coerceIn(0f, (printCropRect.right - 0.10f).coerceAtLeast(0f))
                            onCropChange(printCropRect.copy(left = clamped))
                        }
                    )
                    PrintTrimSliderRow(
                        label = tr("Right Trim"),
                        value = 1f - printCropRect.right,
                        valueRange = 0f..0.45f,
                        valueText = "${printCropRect.rightPercent}%",
                        accent = accent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onValueChange = { trimRight ->
                            val newRight = (1f - trimRight).coerceIn((printCropRect.left + 0.10f).coerceAtMost(1f), 1f)
                            onCropChange(printCropRect.copy(right = newRight))
                        }
                    )
                }
            }
        }

        // Section 2: Print-Only Sheet Layout & Imposition
        item(key = "print_layout_section") {
            StudioGlassCard(cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = tr("Print Sheet Layout"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = primaryText
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PrintCropChip(
                            label = tr("Match Editor"),
                            selected = layoutModeOverride == null,
                            accent = accent,
                            accentContainer = accentContainer,
                            trackBg = trackBg,
                            hairline = hairline,
                            primaryText = primaryText,
                            onClick = { onLayoutModeChange(null) }
                        )
                        PRINT_LAYOUT_MODES.forEach { mode ->
                            PrintCropChip(
                                label = mode.label,
                                selected = layoutModeOverride == mode,
                                accent = accent,
                                accentContainer = accentContainer,
                                trackBg = trackBg,
                                hairline = hairline,
                                primaryText = primaryText,
                                onClick = { onLayoutModeChange(mode) }
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.6.dp, color = hairline)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr("Imposition Order"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryText
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PrintCropChip(
                            label = tr("Match Editor"),
                            selected = impositionOrderOverride == null,
                            accent = accent,
                            accentContainer = accentContainer,
                            trackBg = trackBg,
                            hairline = hairline,
                            primaryText = primaryText,
                            onClick = { onImpositionOrderChange(null) }
                        )
                        PRINT_IMPOSITION_ORDERS.forEach { order ->
                            PrintCropChip(
                                label = tr(order.label),
                                selected = impositionOrderOverride == order,
                                accent = accent,
                                accentContainer = accentContainer,
                                trackBg = trackBg,
                                hairline = hairline,
                                primaryText = primaryText,
                                onClick = { onImpositionOrderChange(order) }
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.6.dp, color = hairline)

                    PrintTrimSliderRow(
                        label = tr("Outer Margin"),
                        value = activeMargin.coerceIn(0f, 48f),
                        valueRange = 0f..48f,
                        valueText = "${activeMargin.roundToInt()} pt",
                        accent = accent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onValueChange = { onMarginChange(it) }
                    )

                    PrintTrimSliderRow(
                        label = tr("Cell Spacing"),
                        value = activeSpacing.coerceIn(0f, 32f),
                        valueRange = 0f..32f,
                        valueText = "${activeSpacing.roundToInt()} pt",
                        accent = accent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onValueChange = { onSpacingChange(it) }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onShowCutLinesChange(!activeCutLines) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = tr("Print Cut Marks / Guides"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = primaryText
                        )
                        Switch(
                            checked = activeCutLines,
                            onCheckedChange = { onShowCutLinesChange(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = onAccent,
                                checkedTrackColor = accent,
                                checkedBorderColor = accent,
                                uncheckedThumbColor = primaryText.copy(alpha = 0.85f),
                                uncheckedTrackColor = trackBg,
                                uncheckedBorderColor = hairline
                            )
                        )
                    }
                }
            }
        }

        // Reset button
        if (hasAnyOverride) {
            item(key = "print_crop_reset_all") {
                val resetInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onResetAll,
                    interactionSource = resetInteraction,
                    shape = CircleShape,
                    color = trackBg,
                    border = BorderStroke(0.9.dp, hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .tactileSpringPress(
                            interactionSource = resetInteraction,
                            pressedScale = 0.95f
                        )
                        .testTag("print_crop_layout_reset_all_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Reset Print Crop & Layout to Match Editor"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }
            }
        }
    }
    }
    }
}

@Composable
private fun PrintCropChip(
    label: String,
    selected: Boolean,
    accent: Color,
    accentContainer: Color,
    trackBg: Color,
    hairline: Color,
    primaryText: Color,
    onClick: () -> Unit
) {
    val chipInteraction = remember { MutableInteractionSource() }
    Surface(
        shape = CircleShape,
        color = if (selected) accentContainer else trackBg,
        border = if (selected) BorderStroke(1.2.dp, accent) else BorderStroke(0.7.dp, hairline),
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .tactileSpringPress(
                interactionSource = chipInteraction,
                pressedScale = 0.91f
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = chipInteraction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else primaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PrintTrimSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = primaryText
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = secondaryText.copy(alpha = 0.22f)
            ),
            modifier = Modifier.height(34.dp)
        )
    }
}

internal enum class PrintCropDragHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    EDGE_TOP,
    EDGE_BOTTOM,
    EDGE_LEFT,
    EDGE_RIGHT,
    MOVE_BOX
}

internal fun applyPrintCropDrag(
    current: CropRect,
    handle: PrintCropDragHandle,
    dx: Float,
    dy: Float,
    minSpan: Float = 0.12f
): CropRect {
    return when (handle) {
        PrintCropDragHandle.NONE -> current
        PrintCropDragHandle.TOP_LEFT -> {
            val l = (current.left + dx).coerceIn(0f, (current.right - minSpan).coerceAtLeast(0f))
            val t = (current.top + dy).coerceIn(0f, (current.bottom - minSpan).coerceAtLeast(0f))
            current.copy(left = l, top = t)
        }
        PrintCropDragHandle.TOP_RIGHT -> {
            val r = (current.right + dx).coerceIn((current.left + minSpan).coerceAtMost(1f), 1f)
            val t = (current.top + dy).coerceIn(0f, (current.bottom - minSpan).coerceAtLeast(0f))
            current.copy(right = r, top = t)
        }
        PrintCropDragHandle.BOTTOM_LEFT -> {
            val l = (current.left + dx).coerceIn(0f, (current.right - minSpan).coerceAtLeast(0f))
            val b = (current.bottom + dy).coerceIn((current.top + minSpan).coerceAtMost(1f), 1f)
            current.copy(left = l, bottom = b)
        }
        PrintCropDragHandle.BOTTOM_RIGHT -> {
            val r = (current.right + dx).coerceIn((current.left + minSpan).coerceAtMost(1f), 1f)
            val b = (current.bottom + dy).coerceIn((current.top + minSpan).coerceAtMost(1f), 1f)
            current.copy(right = r, bottom = b)
        }
        PrintCropDragHandle.EDGE_TOP -> {
            val t = (current.top + dy).coerceIn(0f, (current.bottom - minSpan).coerceAtLeast(0f))
            current.copy(top = t)
        }
        PrintCropDragHandle.EDGE_BOTTOM -> {
            val b = (current.bottom + dy).coerceIn((current.top + minSpan).coerceAtMost(1f), 1f)
            current.copy(bottom = b)
        }
        PrintCropDragHandle.EDGE_LEFT -> {
            val l = (current.left + dx).coerceIn(0f, (current.right - minSpan).coerceAtLeast(0f))
            current.copy(left = l)
        }
        PrintCropDragHandle.EDGE_RIGHT -> {
            val r = (current.right + dx).coerceIn((current.left + minSpan).coerceAtMost(1f), 1f)
            current.copy(right = r)
        }
        PrintCropDragHandle.MOVE_BOX -> {
            val w = (current.right - current.left).coerceIn(minSpan, 1f)
            val h = (current.bottom - current.top).coerceIn(minSpan, 1f)
            val newL = (current.left + dx).coerceIn(0f, 1f - w)
            val newT = (current.top + dy).coerceIn(0f, 1f - h)
            CropRect(left = newL, top = newT, right = newL + w, bottom = newT + h)
        }
    }
}

/**
 * Interactive Touch-Drag Print Crop Frame rendered with the unified Crop Studio canvas chrome.
 * Supports dragging all 4 corners, 4 edges, and panning the crop window smoothly while leaving
 * the main editor's crop untouched.
 */
@Composable
private fun PrintTouchDragCropFrame(
    uncroppedSheet: ComposedSheet,
    sheetConfig: SheetConfig,
    isMonochrome: Boolean,
    cropRect: CropRect,
    accent: Color,
    isDark: Boolean,
    onCropChange: (CropRect) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val currentCrop by rememberUpdatedState(cropRect)
    val latestOnCropChange by rememberUpdatedState(onCropChange)
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    var activeHandle by remember { mutableStateOf(DragHandleType.NONE) }
    val activeHaloProgress by animateFloatAsState(
        targetValue = if (activeHandle != DragHandleType.NONE && activeHandle != DragHandleType.MOVE_BOX) 1f else 0f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "print_crop_halo"
    )
    val gripScale by animateFloatAsState(
        targetValue = if (activeHandle != DragHandleType.NONE) 1.16f else 1.0f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "print_crop_grip"
    )

    val pageAspect = if (uncroppedSheet.sheetWidth > 0f && uncroppedSheet.sheetHeight > 0f) {
        (uncroppedSheet.sheetWidth / uncroppedSheet.sheetHeight).coerceIn(0.58f, 1.55f)
    } else 0.72f

    val frameBg = MaterialTheme.colorScheme.surfaceContainerHighest

    BoxWithConstraints(
        modifier = modifier
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp))
            .background(frameBg)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        val availW = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val availH = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)

        val fitW = minOf(availW, availH * pageAspect)
        val fitH = fitW / pageAspect
        val pageLeft = (availW - fitW) / 2f
        val pageTop = (availH - fitH) / 2f

        val cornerRadiusPx = with(density) { 36.dp.toPx() }
        val edgeRadiusPx = with(density) { 28.dp.toPx() }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("print_touch_drag_crop_canvas")
                .pointerInput(fitW, fitH, pageLeft, pageTop) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            val cur = currentCrop
                            activeHandle = hitTestCropDragHandle(
                                touchX = pos.x,
                                touchY = pos.y,
                                boxLeftPx = pageLeft + cur.left * fitW,
                                boxTopPx = pageTop + cur.top * fitH,
                                boxRightPx = pageLeft + cur.right * fitW,
                                boxBottomPx = pageTop + cur.bottom * fitH,
                                cornerTouchRadiusPx = cornerRadiusPx,
                                edgeTouchRadiusPx = edgeRadiusPx
                            )
                            if (activeHandle != DragHandleType.NONE) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = { activeHandle = DragHandleType.NONE },
                        onDragCancel = { activeHandle = DragHandleType.NONE },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (activeHandle == DragHandleType.NONE || fitW <= 1f || fitH <= 1f) {
                                return@detectDragGestures
                            }
                            val mappedPrintHandle = when (activeHandle) {
                                DragHandleType.TOP_LEFT -> PrintCropDragHandle.TOP_LEFT
                                DragHandleType.TOP_RIGHT -> PrintCropDragHandle.TOP_RIGHT
                                DragHandleType.BOTTOM_LEFT -> PrintCropDragHandle.BOTTOM_LEFT
                                DragHandleType.BOTTOM_RIGHT -> PrintCropDragHandle.BOTTOM_RIGHT
                                DragHandleType.EDGE_TOP -> PrintCropDragHandle.EDGE_TOP
                                DragHandleType.EDGE_BOTTOM -> PrintCropDragHandle.EDGE_BOTTOM
                                DragHandleType.EDGE_LEFT -> PrintCropDragHandle.EDGE_LEFT
                                DragHandleType.EDGE_RIGHT -> PrintCropDragHandle.EDGE_RIGHT
                                DragHandleType.MOVE_BOX -> PrintCropDragHandle.MOVE_BOX
                                DragHandleType.NONE -> PrintCropDragHandle.NONE
                            }
                            val updated = applyPrintCropDrag(
                                current = currentCrop,
                                handle = mappedPrintHandle,
                                dx = dragAmount.x / fitW,
                                dy = dragAmount.y / fitH
                            )
                            latestOnCropChange(updated)
                        }
                    )
                }
        ) {
            // 1. White paper sheet + rendered uncropped page content
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pageLeft, pageTop),
                size = Size(fitW, fitH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            if (uncroppedSheet.sheetWidth > 0f && uncroppedSheet.sheetHeight > 0f) {
                val scale = minOf(fitW / uncroppedSheet.sheetWidth, fitH / uncroppedSheet.sheetHeight)
                val innerDx = pageLeft + (fitW - uncroppedSheet.sheetWidth * scale) / 2f
                val innerDy = pageTop + (fitH - uncroppedSheet.sheetHeight * scale) / 2f
                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.clipRect(pageLeft, pageTop, pageLeft + fitW, pageTop + fitH)
                drawContext.canvas.nativeCanvas.translate(innerDx, innerDy)
                PdfExporter.drawSheetToCanvas(
                    canvas = drawContext.canvas.nativeCanvas,
                    sheet = uncroppedSheet,
                    config = sheetConfig,
                    scale = scale,
                    isExport = false
                )
                drawContext.canvas.nativeCanvas.restore()
                if (isMonochrome) {
                    drawRect(
                        color = Color(0xFF1F2937).copy(alpha = 0.04f),
                        topLeft = Offset(pageLeft, pageTop),
                        size = Size(fitW, fitH),
                        colorFilter = grayscaleFilter
                    )
                }
            }

            // 2. Unified Scrim, Rule-of-Thirds Grid, Glowing Border, & Circular Corner/Edge Handles
            val bxL = pageLeft + cropRect.left * fitW
            val bxT = pageTop + cropRect.top * fitH
            val bxR = pageLeft + cropRect.right * fitW
            val bxB = pageTop + cropRect.bottom * fitH
            drawUnifiedCropFrameOverlay(
                imgLeft = pageLeft,
                imgTop = pageTop,
                imgW = fitW,
                imgH = fitH,
                boxL = bxL,
                boxT = bxT,
                boxR = bxR,
                boxB = bxB,
                overlayAlpha = 1f,
                dragHandle = activeHandle,
                gripScale = gripScale,
                activeHaloProgress = activeHaloProgress,
                scrimMaxAlpha = 0.58f
            )
        }
    }
}

