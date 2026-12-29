package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.ExpressiveAlertDialog
import com.example.ui.theme.StudioTheme
import com.example.ui.theme.StudioThemeCatalog
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.computeStudioAdaptiveMetrics
import com.example.ui.theme.toArgbLong
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.ui.theme.themedSettingsBorderColor
import com.example.ui.theme.themedSettingsCardColor
import com.example.ui.theme.themedSettingsSubCardColor
import com.example.util.BuiltInPaletteOverride
import com.example.util.CustomPalettePreset
import com.example.util.PaletteAppearanceColors
import com.example.util.tr
import java.util.Locale

enum class PaletteColorToken(
    val title: String,
    val description: String,
    val minContrastTarget: Float
) {
    PRIMARY("Primary Accent", "Main buttons, active tabs & highlights", ContrastEngine.WCAG_UI_COMPONENT_AA),
    SECONDARY("Secondary Accent", "Chips, badges & secondary controls", ContrastEngine.WCAG_UI_COMPONENT_AA),
    TERTIARY("Tertiary Accent", "Bleed guides, trim tags & indicators", ContrastEngine.WCAG_UI_COMPONENT_AA),
    ICON_ACCENT("Icon & Highlight", "Toolbar icons & colourful highlights", ContrastEngine.WCAG_UI_COMPONENT_AA),
    BACKGROUND("Background Canvas", "Main backdrop behind screens", ContrastEngine.WCAG_NORMAL_TEXT_AA),
    SURFACE("Surface & Dialogs", "Dialogs, top bars & bottom sheets", ContrastEngine.WCAG_NORMAL_TEXT_AA),
    SURFACE_VARIANT("Surface Variant", "Input wells & subtle panels", ContrastEngine.WCAG_UI_COMPONENT_AA),
    CARD_CONTAINER("Card Containers", "Document cards, groups & docks", ContrastEngine.WCAG_NORMAL_TEXT_AA),
    BUTTON_CONTAINER("Button Containers", "Action buttons & tonal pills", ContrastEngine.WCAG_NORMAL_TEXT_AA),
    TEXT_PRIMARY("Primary Text", "Headings & body copy contrast", ContrastEngine.WCAG_NORMAL_TEXT_AA),
    TEXT_SECONDARY("Secondary Text", "Subtitles, captions & metadata", ContrastEngine.WCAG_NORMAL_TEXT_AA),
    BORDER_OUTLINE("Border & Outline", "Card outlines, frames & dividers", ContrastEngine.WCAG_UI_COMPONENT_AA);

    fun getColor(a: PaletteAppearanceColors): Long = when (this) {
        PRIMARY -> a.primary
        SECONDARY -> a.secondary
        TERTIARY -> a.tertiary
        ICON_ACCENT -> a.iconAccent
        BACKGROUND -> a.background
        SURFACE -> a.surface
        SURFACE_VARIANT -> a.surfaceVariant
        CARD_CONTAINER -> a.cardContainer
        BUTTON_CONTAINER -> a.buttonContainer
        TEXT_PRIMARY -> a.textPrimary
        TEXT_SECONDARY -> a.textSecondary
        BORDER_OUTLINE -> a.borderOutline
    }

    fun withColor(a: PaletteAppearanceColors, color: Long): PaletteAppearanceColors = when (this) {
        PRIMARY -> a.copy(primary = color)
        SECONDARY -> a.copy(secondary = color)
        TERTIARY -> a.copy(tertiary = color)
        ICON_ACCENT -> a.copy(iconAccent = color)
        BACKGROUND -> a.copy(background = color)
        SURFACE -> a.copy(surface = color)
        SURFACE_VARIANT -> a.copy(surfaceVariant = color)
        CARD_CONTAINER -> a.copy(cardContainer = color)
        BUTTON_CONTAINER -> a.copy(buttonContainer = color)
        TEXT_PRIMARY -> a.copy(textPrimary = color)
        TEXT_SECONDARY -> a.copy(textSecondary = color)
        BORDER_OUTLINE -> a.copy(
            borderOutline = color,
            borderSubtle = ContrastEngine.blendArgb(a.surface, color, 0.35f)
        )
    }

    fun referenceBackdrop(a: PaletteAppearanceColors): Long = when (this) {
        PRIMARY, SECONDARY, TERTIARY, ICON_ACCENT, BORDER_OUTLINE -> a.surface
        BACKGROUND, TEXT_PRIMARY, TEXT_SECONDARY -> a.background
        SURFACE -> a.textPrimary
        SURFACE_VARIANT -> a.textPrimary
        CARD_CONTAINER -> a.textPrimary
        BUTTON_CONTAINER -> a.textPrimary
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnlimitedHsvHexColorPicker(
    selectedColorArgb: Long,
    referenceBackdropArgb: Long,
    minContrastRatio: Float,
    tokenTitle: String,
    onColorSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val cardBorder = themedSettingsBorderColor()
    val textColor = MaterialTheme.colorScheme.onSurface
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    val initialHsv = remember(selectedColorArgb) { ContrastEngine.argbToHsv(selectedColorArgb) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember(selectedColorArgb) {
        mutableStateOf(ContrastEngine.formatHexRgb(selectedColorArgb))
    }

    LaunchedEffect(selectedColorArgb) {
        val currentComputed = ContrastEngine.hsvToArgb(hue, sat, value)
        if ((currentComputed and 0x00FFFFFFL) != (selectedColorArgb and 0x00FFFFFFL)) {
            val hsv = ContrastEngine.argbToHsv(selectedColorArgb)
            hue = hsv[0]
            sat = hsv[1]
            value = hsv[2]
        }
        hexInput = ContrastEngine.formatHexRgb(selectedColorArgb)
    }

    fun emitHsv(h: Float, s: Float, v: Float) {
        hue = h.coerceIn(0f, 360f)
        sat = s.coerceIn(0f, 1f)
        value = v.coerceIn(0f, 1f)
        val argb = ContrastEngine.hsvToArgb(hue, sat, value)
        hexInput = ContrastEngine.formatHexRgb(argb)
        onColorSelected(argb)
    }

    val currentRatio = remember(selectedColorArgb, referenceBackdropArgb) {
        ContrastEngine.wcagContrastRatio(selectedColorArgb, referenceBackdropArgb)
    }
    val passesRatio = currentRatio >= minContrastRatio

    val quickSwatches = remember {
        listOf(
            0xFFFFFFFFL, 0xFFF1F5F9L, 0xFF0F172AL, 0xFF090D16L,
            0xFF2563EBL, 0xFF0284C7L, 0xFF0D9488L, 0xFF059669L,
            0xFF7C3AEDL, 0xFFDB2777L, 0xFFE11D48L, 0xFFD97706L
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active Color & Contrast Readout Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(selectedColorArgb),
                border = BorderStroke(2.dp, cardBorder),
                modifier = Modifier.size(36.dp)
            ) {}
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tokenTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ContrastEngine.formatHexRgb(selectedColorArgb),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = subTextColor
                )
            }
            val badgeBg = if (passesRatio) Color(0xFF10B981).copy(alpha = 0.16f) else Color(0xFFF59E0B).copy(alpha = 0.22f)
            val badgeBorder = if (passesRatio) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFFD97706)
            val badgeFg = Color(
                ContrastEngine.bestContrastingInkArgb(
                    ContrastEngine.alphaCompositeOver(badgeBg.toArgbLong(), MaterialTheme.colorScheme.surface.toArgbLong()),
                    if (passesRatio) 0xFF047857L else 0xFFB45309L,
                    ContrastEngine.WCAG_NORMAL_TEXT_AA
                )
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeBg,
                border = BorderStroke(1.dp, badgeBorder)
            ) {
                Text(
                    text = "${String.format(Locale.US, "%.1f", currentRatio)}:1",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // 2D Saturation x Value Canvas
        val pureHueColor = remember(hue) { Color(ContrastEngine.hsvToArgb(hue, 1f, 1f)) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                .pointerInput(hue) {
                    detectTapGestures { offset ->
                        val s = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val v = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        emitHsv(hue, s, v)
                    }
                }
                .pointerInput(hue) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val s = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val v = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        emitHsv(hue, s, v)
                    }
                }
                .testTag("hsv_saturation_value_pad")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.White, pureHueColor)
                    )
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black)
                    )
                )
                val cx = (sat * size.width).coerceIn(0f, size.width)
                val cy = ((1f - value) * size.height).coerceIn(0f, size.height)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.65f),
                    radius = 10.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 8.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        // 360° Hue Spectrum Slider Bar
        val hueSpectrum = remember {
            listOf(
                Color(0xFFFF0000), Color(0xFFFFFF00), Color(0xFF00FF00),
                Color(0xFF00FFFF), Color(0xFF0000FF), Color(0xFFFF00FF), Color(0xFFFF0000)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                .pointerInput(sat, value) {
                    detectTapGestures { offset ->
                        val h = ((offset.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                        emitHsv(h, sat, value)
                    }
                }
                .pointerInput(sat, value) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val h = ((change.position.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                        emitHsv(h, sat, value)
                    }
                }
                .testTag("hsv_hue_bar")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(hueSpectrum),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                val hx = ((hue / 360f) * size.width).coerceIn(8.dp.toPx(), size.width - 8.dp.toPx())
                drawCircle(
                    color = Color.Black.copy(alpha = 0.6f),
                    radius = 12.dp.toPx(),
                    center = Offset(hx, size.height / 2f),
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = Offset(hx, size.height / 2f),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        // Hex input + 1-tap Contrast Auto-Fix
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val trimmed = raw.take(9)
                    hexInput = trimmed
                    val parsed = ContrastEngine.parseHexColorOrNull(trimmed)
                    if (parsed != null) {
                        val nextHsv = ContrastEngine.argbToHsv(parsed)
                        hue = nextHsv[0]
                        sat = nextHsv[1]
                        value = nextHsv[2]
                        onColorSelected(parsed)
                    }
                },
                label = { Text(tr("Hex #RRGGBB"), fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("color_picker_hex_field")
            )
            if (!passesRatio) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val adapted = ContrastEngine.adaptColorForContrastArgb(
                            fgArgb = selectedColorArgb,
                            bgArgb = referenceBackdropArgb,
                            minRatio = minContrastRatio
                        )
                        onColorSelected(adapted)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = themedOutlinedButtonBorder(MaterialTheme.colorScheme.primary),
                    colors = themedOutlinedButtonColors(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("color_picker_autofix_btn")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr("Fix Contrast"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Quick Neutral & Vibrant Swatches
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            quickSwatches.forEach { swatchArgb ->
                val isMatch = (swatchArgb and 0x00FFFFFFL) == (selectedColorArgb and 0x00FFFFFFL)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(swatchArgb))
                        .border(
                            width = if (isMatch) 2.5.dp else 1.dp,
                            color = if (isMatch) MaterialTheme.colorScheme.primary else cardBorder,
                            shape = CircleShape
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onColorSelected(swatchArgb)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isMatch) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = tr("Selected"),
                            tint = Color(swatchArgb).bestContrastingForeground(),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PaletteLivePreviewCard(
    paletteTitle: String,
    appearance: PaletteAppearanceColors,
    isDarkMode: Boolean,
    onAutoFixAllContrast: () -> Unit,
    modifier: Modifier = Modifier
) {
    val audit = remember(appearance) {
        ContrastEngine.auditPaletteAppearance(
            bgArgb = appearance.background,
            surfaceArgb = appearance.surface,
            cardArgb = appearance.cardContainer,
            buttonArgb = appearance.buttonContainer,
            primaryArgb = appearance.primary,
            iconArgb = appearance.iconAccent,
            textPrimaryArgb = appearance.textPrimary,
            textSecondaryArgb = appearance.textSecondary
        )
    }

    val bgCol = Color(appearance.background)
    val surfCol = Color(appearance.surface)
    val cardCol = Color(appearance.cardContainer)
    val surfVarCol = Color(appearance.surfaceVariant)
    val btnCol = Color(appearance.buttonContainer)
    val primCol = Color(appearance.primary)
    val secCol = Color(appearance.secondary)
    val tertCol = Color(appearance.tertiary)
    val iconCol = Color(appearance.iconAccent)
    val textPrimCol = Color(appearance.textPrimary)
    val textSecCol = Color(appearance.textSecondary)
    val outlineCol = Color(appearance.borderOutline)
    val subtleCol = Color(appearance.borderSubtle)

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
        color = bgCol,
        border = BorderStroke(1.4.dp, outlineCol.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("palette_live_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mini Top Bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = surfCol,
                border = BorderStroke(1.dp, subtleCol),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = iconCol,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "$paletteTitle • ${if (isDarkMode) tr("Dark") else tr("Light")}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimCol,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tertCol.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, tertCol)
                    ) {
                        Text(
                            text = "AA",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = surfCol.bestContrastingForeground(tertCol, ContrastEngine.WCAG_NORMAL_TEXT_AA),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Mini Document Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cardCol,
                border = BorderStroke(1.dp, subtleCol),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Live Preview Document"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimCol,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr("2-Up Booklet • A4 Sheet"),
                                fontSize = 10.sp,
                                color = textSecCol,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = surfVarCol,
                            border = BorderStroke(1.dp, secCol.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "4.5:1",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = surfVarCol.bestContrastingForeground(secCol, ContrastEngine.WCAG_NORMAL_TEXT_AA),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = primCol,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tr("Primary Action"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primCol.bestContrastingForeground()
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = btnCol,
                            border = BorderStroke(1.dp, outlineCol),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tr("Secondary"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = btnCol.bestContrastingForeground(textPrimCol)
                                )
                            }
                        }
                    }
                }
            }

            // Contrast Status / Intelligent Auto-Suggestion Strip
            if (!audit.passesAllAA) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFFD97706)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = audit.issues.firstOrNull() ?: tr("Low WCAG contrast detected"),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimCol,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = onAutoFixAllContrast,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("palette_autofix_all_btn")
                        ) {
                            Text(
                                text = tr("Fix All"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tr("Text")} ${String.format(Locale.US, "%.1f", minOf(audit.textOnBackgroundRatio, audit.textOnCardRatio))}:1 • ${tr("Icons")} ${String.format(Locale.US, "%.1f", audit.iconOnSurfaceRatio)}:1",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textSecCol
                    )
                    Text(
                        text = "WCAG AA ✓",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = bgCol.bestContrastingForeground(Color(0xFF10B981), ContrastEngine.WCAG_NORMAL_TEXT_AA)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaletteAppearanceEditorContent(
    paletteTitle: String,
    lightAppearance: PaletteAppearanceColors,
    darkAppearance: PaletteAppearanceColors,
    initialEditingDark: Boolean,
    onUpdateAppearance: (isDark: Boolean, updated: PaletteAppearanceColors) -> Unit,
    onResetAppearance: (isDark: Boolean) -> Unit,
    onSwitchAppPolarity: ((isDark: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var editingDark by remember(initialEditingDark) { mutableStateOf(initialEditingDark) }
    var selectedToken by remember { mutableStateOf(PaletteColorToken.PRIMARY) }

    val activeAppearance = if (editingDark) darkAppearance else lightAppearance
    val selectedColorArgb = selectedToken.getColor(activeAppearance)
    val refBackdropArgb = selectedToken.referenceBackdrop(activeAppearance)

    val textColor = MaterialTheme.colorScheme.onSurface
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryAccent = MaterialTheme.colorScheme.primary

    fun commitColorChange(newColorArgb: Long) {
        val next = selectedToken.withColor(activeAppearance, newColorArgb)
        onUpdateAppearance(editingDark, next)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val metrics = computeStudioAdaptiveMetrics(maxWidth, maxHeight)

        val modeToggleHeader: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !editingDark,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            editingDark = false
                            onSwitchAppPolarity?.invoke(false)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.LightMode, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(tr("Light Mode"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        },
                        colors = themedFilterChipColors(primaryAccent),
                        border = themedFilterChipBorder(!editingDark, primaryAccent),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("palette_editor_light_tab")
                    )
                    FilterChip(
                        selected = editingDark,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            editingDark = true
                            onSwitchAppPolarity?.invoke(true)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(tr("Dark Mode"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        },
                        colors = themedFilterChipColors(primaryAccent),
                        border = themedFilterChipBorder(editingDark, primaryAccent),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("palette_editor_dark_tab")
                    )
                }

                // Semantic Color Token Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaletteColorToken.entries.forEach { token ->
                        val tokenColor = Color(token.getColor(activeAppearance))
                        val isSel = token == selectedToken
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedToken = token
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) primaryAccent.copy(alpha = 0.16f) else themedSettingsSubCardColor(),
                            border = BorderStroke(
                                width = if (isSel) 1.6.dp else 1.dp,
                                color = if (isSel) primaryAccent else themedSettingsBorderColor()
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("palette_token_chip_${token.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(tokenColor)
                                        .border(1.dp, themedSettingsBorderColor(), CircleShape)
                                )
                                Text(
                                    text = tr(token.title),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) primaryAccent else textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        val livePreviewAndReset: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PaletteLivePreviewCard(
                    paletteTitle = paletteTitle,
                    appearance = activeAppearance,
                    isDarkMode = editingDark,
                    onAutoFixAllContrast = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUpdateAppearance(editingDark, activeAppearance.withWcagAutoFixed(editingDark))
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onResetAppearance(editingDark)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = themedOutlinedButtonBorder(primaryAccent),
                        colors = themedOutlinedButtonColors(primaryAccent),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("palette_reset_polarity_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (editingDark) tr("Reset Dark") else tr("Reset Light"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdateAppearance(editingDark, activeAppearance.withWcagAutoFixed(editingDark))
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = themedButtonBorder(primaryAccent),
                        colors = themedButtonColors(primaryAccent),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("palette_wcag_polish_btn")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Auto-Contrast"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        val pickerPanel: @Composable () -> Unit = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = themedSettingsSubCardColor(),
                border = BorderStroke(1.dp, themedSettingsBorderColor()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = tr(selectedToken.description),
                        fontSize = 11.5.sp,
                        color = subTextColor
                    )
                    UnlimitedHsvHexColorPicker(
                        selectedColorArgb = selectedColorArgb,
                        referenceBackdropArgb = refBackdropArgb,
                        minContrastRatio = selectedToken.minContrastTarget,
                        tokenTitle = tr(selectedToken.title),
                        onColorSelected = { commitColorChange(it) }
                    )
                }
            }
        }

        if (metrics.supportsSplitPane) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(0.46f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    livePreviewAndReset()
                }
                Column(
                    modifier = Modifier.weight(0.54f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    modeToggleHeader()
                    pickerPanel()
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                livePreviewAndReset()
                modeToggleHeader()
                pickerPanel()
            }
        }
    }
}

@Composable
fun BuiltInPaletteCustomizerDialog(
    theme: StudioTheme,
    overrideData: BuiltInPaletteOverride?,
    initialDarkMode: Boolean,
    onUpdateAppearance: (isDark: Boolean, appearance: PaletteAppearanceColors) -> Unit,
    onResetAppearance: (isDark: Boolean?) -> Unit,
    onSelectThisPalette: () -> Unit,
    onSwitchAppPolarity: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultLight = remember(theme.id) { StudioThemeCatalog.defaultAppearanceFor(theme, isDark = false) }
    val defaultDark = remember(theme.id) { StudioThemeCatalog.defaultAppearanceFor(theme, isDark = true) }
    val effectiveLight = overrideData?.light ?: defaultLight
    val effectiveDark = overrideData?.dark ?: defaultDark
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    FullScreenStudioDialog(onDismissRequest = onDismiss) { dismissAnimated ->
        Column(modifier = Modifier.fillMaxSize()) {
            FullScreenStudioTopBar(
                title = "${tr("Customize")} • ${tr(theme.name)}",
                subtitle = tr("Light & Dark colors update immediately"),
                onNavigateBack = dismissAnimated,
                leadingBadgeIcon = Icons.Default.Palette,
                leadingBadgeAccent = theme.primary,
                navigationTestTag = "builtin_palette_customizer_back",
                actions = {
                    TextButton(
                        onClick = {
                            onResetAppearance(null)
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("builtin_palette_reset_all_btn")
                    ) {
                        Text(tr("Reset"), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onSelectThisPalette()
                            dismissAnimated()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("builtin_palette_apply_btn")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Use Theme"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navBottom + 20.dp)
            ) {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
                    color = themedSettingsCardColor(),
                    border = BorderStroke(1.dp, themedSettingsBorderColor()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PaletteAppearanceEditorContent(
                        paletteTitle = tr(theme.name),
                        lightAppearance = effectiveLight,
                        darkAppearance = effectiveDark,
                        initialEditingDark = initialDarkMode,
                        onUpdateAppearance = onUpdateAppearance,
                        onResetAppearance = { darkFlag -> onResetAppearance(darkFlag) },
                        onSwitchAppPolarity = onSwitchAppPolarity,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CustomPaletteCreatorAndManager(
    customPalettes: List<CustomPalettePreset>,
    activeCustomPaletteId: String?,
    isCustomThemeSelected: Boolean,
    isAppDarkNow: Boolean,
    onCreatePalette: (name: String, light: PaletteAppearanceColors, dark: PaletteAppearanceColors) -> Unit,
    onSelectPalette: (id: String) -> Unit,
    onRenamePalette: (id: String, newName: String) -> Unit,
    onDuplicatePalette: (id: String) -> Unit,
    onDeletePalette: (id: String) -> Unit,
    onUpdatePaletteAppearance: (id: String, isDark: Boolean, appearance: PaletteAppearanceColors) -> Unit,
    onSwitchAppPolarity: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val textColor = MaterialTheme.colorScheme.onSurface
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryAccent = MaterialTheme.colorScheme.primary

    var editingPaletteId by remember(customPalettes, activeCustomPaletteId) {
        mutableStateOf(
            activeCustomPaletteId?.takeIf { id -> customPalettes.any { it.id == id } }
                ?: customPalettes.firstOrNull()?.id
        )
    }
    var showNewPaletteDialog by remember { mutableStateOf(false) }
    var renamingPreset by remember { mutableStateOf<CustomPalettePreset?>(null) }

    val selectedPreset = customPalettes.find { it.id == editingPaletteId } ?: customPalettes.firstOrNull()

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
        color = themedSettingsCardColor(),
        border = BorderStroke(
            width = if (isCustomThemeSelected) 1.6.dp else 1.dp,
            color = if (isCustomThemeSelected) primaryAccent else themedSettingsBorderColor()
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("custom_palette_creator_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primaryAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, primaryAccent),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(19.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Custom Palette Creator"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = textColor
                        )
                        Text(
                            text = "${customPalettes.size} ${tr("saved palettes")} • ${tr("Light & Dark modes")}",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = subTextColor
                        )
                    }
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showNewPaletteDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = themedButtonBorder(primaryAccent),
                    colors = themedButtonColors(primaryAccent),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("create_custom_palette_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr("New Palette"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            if (customPalettes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    customPalettes.forEach { preset ->
                        val isEditing = preset.id == selectedPreset?.id
                        val isApplied = isCustomThemeSelected && activeCustomPaletteId == preset.id
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                editingPaletteId = preset.id
                                onSelectPalette(preset.id)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isEditing || isApplied) primaryAccent.copy(alpha = 0.14f) else themedSettingsSubCardColor(),
                            border = BorderStroke(
                                width = if (isApplied) 1.8.dp else 1.dp,
                                color = if (isApplied) primaryAccent else themedSettingsBorderColor()
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("custom_palette_pill_${preset.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.light.primary))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.dark.background))
                                        .border(0.8.dp, themedSettingsBorderColor(), CircleShape)
                                )
                                Text(
                                    text = preset.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (isApplied || isEditing) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isApplied) primaryAccent else textColor,
                                    maxLines = 1
                                )
                                if (isApplied) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = tr("Active"),
                                        tint = primaryAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedPreset != null) {
                HorizontalDivider(color = themedSettingsBorderColor().copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedPreset.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { renamingPreset = selectedPreset },
                            modifier = Modifier.testTag("rename_custom_palette_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = tr("Rename Palette"), tint = textColor, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { onDuplicatePalette(selectedPreset.id) },
                            modifier = Modifier.testTag("duplicate_custom_palette_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = tr("Duplicate Palette"), tint = textColor, modifier = Modifier.size(18.dp))
                        }
                        if (customPalettes.size > 1) {
                            IconButton(
                                onClick = { onDeletePalette(selectedPreset.id) },
                                modifier = Modifier.testTag("delete_custom_palette_btn")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = tr("Delete Palette"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                PaletteAppearanceEditorContent(
                    paletteTitle = selectedPreset.name,
                    lightAppearance = selectedPreset.light,
                    darkAppearance = selectedPreset.dark,
                    initialEditingDark = isAppDarkNow,
                    onUpdateAppearance = { isDarkFlag, updatedAppearance ->
                        onUpdatePaletteAppearance(selectedPreset.id, isDarkFlag, updatedAppearance)
                        if (!isCustomThemeSelected || activeCustomPaletteId != selectedPreset.id) {
                            onSelectPalette(selectedPreset.id)
                        }
                    },
                    onResetAppearance = { isDarkFlag ->
                        val fallback = if (isDarkFlag) PaletteAppearanceColors.DEFAULT_DARK else PaletteAppearanceColors.DEFAULT_LIGHT
                        onUpdatePaletteAppearance(selectedPreset.id, isDarkFlag, fallback)
                    },
                    onSwitchAppPolarity = onSwitchAppPolarity
                )
            }
        }
    }

    if (showNewPaletteDialog) {
        var newName by remember { mutableStateOf("") }
        var seedThemeId by remember { mutableStateOf("tonal_glow") }
        val starterThemes = remember {
            listOf("tonal_glow", "pure_white_light", "nordic_slate", "artisan_riso", "sunset_canyon", "emerald_forest")
                .mapNotNull { id -> StudioThemeCatalog.THEMES.find { it.id == id } }
        }
        ExpressiveAlertDialog(
            onDismissRequest = { showNewPaletteDialog = false },
            title = { Text(tr("Create Custom Palette"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(32) },
                        label = { Text(tr("Palette Name")) },
                        placeholder = { Text(tr("e.g. Ocean Mint Studio")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_palette_name_input")
                    )
                    Text(
                        text = tr("Start from template"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        starterThemes.forEach { tpl ->
                            val isSel = tpl.id == seedThemeId
                            FilterChip(
                                selected = isSel,
                                onClick = { seedThemeId = tpl.id },
                                label = { Text(tr(tpl.name), fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val baseTheme = StudioThemeCatalog.findThemeById(seedThemeId)
                        val light = StudioThemeCatalog.defaultAppearanceFor(baseTheme, isDark = false)
                        val dark = StudioThemeCatalog.defaultAppearanceFor(baseTheme, isDark = true)
                        val finalName = newName.trim().ifBlank { "Studio ${customPalettes.size + 1}" }
                        onCreatePalette(finalName, light, dark)
                        showNewPaletteDialog = false
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("confirm_create_palette_btn")
                ) {
                    Text(tr("Create"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showNewPaletteDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(tr("Cancel"))
                }
            }
        )
    }

    renamingPreset?.let { preset ->
        var renamed by remember(preset.id) { mutableStateOf(preset.name) }
        ExpressiveAlertDialog(
            onDismissRequest = { renamingPreset = null },
            title = { Text(tr("Rename Palette"), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renamed,
                    onValueChange = { renamed = it.take(32) },
                    label = { Text(tr("Palette Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renamed.isNotBlank()) {
                            onRenamePalette(preset.id, renamed.trim())
                        }
                        renamingPreset = null
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(tr("Save"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { renamingPreset = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(tr("Cancel"))
                }
            }
        )
    }
}
