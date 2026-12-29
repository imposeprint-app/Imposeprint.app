package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.ui.theme.ExpressiveDialogMotionController
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalMaterialBlurRadius
import com.example.ui.theme.LocalStudioOverlayHost
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.PredictiveBackState
import com.example.ui.theme.SafePredictiveBackHandler
import com.example.ui.theme.StudioOverlayEntry
import com.example.ui.theme.applyAndroid16DialogWindowBlur
import com.example.ui.theme.expressiveDialogMotion
import com.example.ui.theme.liquidFrostedPanel
import androidx.compose.ui.draw.drawBehind
import com.example.ui.theme.predictiveBackTransform
import com.example.ui.theme.rememberExpressiveDialogController
import com.example.ui.theme.rememberPredictiveBackState
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedDialogContainerColor
import com.example.util.PrintSequenceParser
import com.example.util.tr

/**
 * Compact quick-print popup triggered by long-pressing any Print button in the Editor.
 * Lets the user print Only Odd sheets, Only Even sheets, or any Custom Sequence
 * (e.g., "1, 2, 5, 7, 10" or "1-3, 6") with live sheet-count validation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickPrintSequencePopup(
    totalSheets: Int,
    onPrintOdd: () -> Unit,
    onPrintEven: () -> Unit,
    onPrintCustomSequence: (List<Int>, String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)

    val oddList = remember(totalSheets) { PrintSequenceParser.oddSequence(totalSheets) }
    val evenList = remember(totalSheets) { PrintSequenceParser.evenSequence(totalSheets) }

    var customInput by remember(totalSheets) {
        mutableStateOf(
            when {
                totalSheets >= 10 -> "1, 2, 5, 7, 10"
                totalSheets >= 4 -> "1, 2, $totalSheets"
                totalSheets >= 1 -> "1"
                else -> ""
            }
        )
    }

    val parseResult = remember(customInput, totalSheets) {
        PrintSequenceParser.parseCustomSequence(customInput, totalSheets)
    }

    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val isM3BlurActive = !isLiquid && materialBlurEnabled
    val containerBg = when {
        isLiquid -> if (isLightTone) Color(0xFFF8FAFC).copy(alpha = 0.72f) else Color(0xFF0E1525).copy(alpha = 0.68f)
        isM3BlurActive -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
        isPureWhite -> Color.White
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val innerTileBg = when {
        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.11f)
        isPureWhite -> if (isM3BlurActive) Color.White.copy(alpha = 0.72f) else Color(0xFFF6F8FC)
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest)
    }
    val titleColor = when {
        isLiquid -> if (isLightTone) Color(0xFF0F172A) else Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subColor = when {
        isLiquid -> if (isLightTone) Color(0xFF475569) else Color.White.copy(alpha = 0.76f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (isLiquid && !isLightTone) {
        Color.White.copy(alpha = 0.18f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    }

    val popupCardContent: @Composable (
        dismissAnimated: () -> Unit,
        motion: ExpressiveDialogMotionController,
        backState: PredictiveBackState
    ) -> Unit = { dismissAnimated, motion, backState ->
        val cardInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .expressiveDialogMotion(motion)
                .predictiveBackTransform(backState, clipCorners = false)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {}
                )
        ) {
            if (isLiquid) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f)
                        .liquidFrostedPanel(cornerRadius = 26.dp, useBackgroundOnly = true)
                )
            } else if (isM3BlurActive) {
                Material3ExpressiveBlurBackdrop(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f),
                    cornerRadius = 26.dp,
                    baseColor = themedDialogContainerColor(),
                    accentColor = colorful.primary,
                    useBackgroundOnly = true,
                    blurRadius = 30.dp
                )
            }
            Surface(
                shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(26.dp),
                color = containerBg,
                border = if (isLiquid || isM3BlurActive) {
                    BorderStroke(1.1.dp, specularRim)
                } else {
                    BorderStroke(1.dp, borderColor)
                },
                tonalElevation = if (isLiquid || isM3BlurActive) 0.dp else 4.dp,
                shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(1f)
                    .testTag("quick_print_sequence_popup")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Unified Studio Popup Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colorful.emerald.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                                border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.55f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Print,
                                        contentDescription = null,
                                        tint = if (isLiquid && !isLightTone) Color.White else colorful.emerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tr("Quick Print Filter"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = titleColor
                                )
                                Text(
                                    text = if (totalSheets == 1) {
                                        tr("1 imposed sheet ready")
                                    } else {
                                        "$totalSheets ${tr("imposed sheets ready")}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subColor
                                )
                            }
                        }

                        StudioCircleActionButton(
                            icon = Icons.Default.Close,
                            contentDescription = tr("Close"),
                            tint = titleColor,
                            size = 42.dp,
                            iconSize = 18.dp,
                            onClick = dismissAnimated,
                            modifier = Modifier.testTag("quick_print_close_button")
                        )
                    }

                    // One-tap Odd / Even quick cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickPrintModeTile(
                            title = tr("Only Odd"),
                            subtitle = if (oddList.isNotEmpty()) {
                                "${oddList.size} • ${PrintSequenceParser.formatPreviewSummary(oddList, maxDisplay = 4)}"
                            } else {
                                tr("None")
                            },
                            icon = Icons.Default.Description,
                            accent = colorful.emerald,
                            enabled = oddList.isNotEmpty(),
                            tileBg = innerTileBg,
                            titleColor = titleColor,
                            subColor = subColor,
                            borderColor = borderColor,
                            isLiquid = isLiquid,
                            isLightTone = isLightTone,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDismiss()
                                onPrintOdd()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_print_odd_button")
                        )

                        QuickPrintModeTile(
                            title = tr("Only Even"),
                            subtitle = if (evenList.isNotEmpty()) {
                                "${evenList.size} • ${PrintSequenceParser.formatPreviewSummary(evenList, maxDisplay = 4)}"
                            } else {
                                tr("Needs 2+ sheets")
                            },
                            icon = Icons.Default.Layers,
                            accent = colorful.cyan,
                            enabled = evenList.isNotEmpty(),
                            tileBg = innerTileBg,
                            titleColor = titleColor,
                            subColor = subColor,
                            borderColor = borderColor,
                            isLiquid = isLiquid,
                            isLightTone = isLightTone,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDismiss()
                                onPrintEven()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_print_even_button")
                        )
                    }

                    HorizontalDivider(color = borderColor)

                    // Custom Sequence Section
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatListNumbered,
                                contentDescription = null,
                                tint = colorful.violet,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tr("Custom Sheet Sequence"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = titleColor
                            )
                        }

                        OutlinedTextField(
                            value = customInput,
                            onValueChange = { customInput = it },
                            singleLine = true,
                            isError = customInput.isNotBlank() && !parseResult.isValid,
                            label = { Text(tr("Pages / Sheets (e.g. 1, 2, 5, 7, 10)")) },
                            placeholder = { Text("1, 2, 5, 7, 10 or 1-3, 6", color = subColor) },
                            supportingText = {
                                val err = parseResult.errorMessage
                                if (err != null) {
                                    Text(err, color = MaterialTheme.colorScheme.error)
                                } else {
                                    Text(
                                        text = "${parseResult.sheetNumbers.size} ${tr("sheets")}: ${PrintSequenceParser.formatPreviewSummary(parseResult.sheetNumbers, maxDisplay = 8)}",
                                        color = colorful.emerald,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (parseResult.isValid) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDismiss()
                                        onPrintCustomSequence(parseResult.sheetNumbers, customInput.trim())
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = titleColor,
                                unfocusedTextColor = titleColor,
                                focusedContainerColor = innerTileBg,
                                unfocusedContainerColor = innerTileBg,
                                focusedBorderColor = colorful.violet,
                                unfocusedBorderColor = borderColor,
                                focusedLabelColor = colorful.violet,
                                unfocusedLabelColor = subColor,
                                cursorColor = colorful.violet
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_print_custom_sequence_input")
                        )

                        // Quick sequence helper chips
                        if (totalSheets >= 2) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val presets = buildList {
                                    add(tr("First & Last") to "1, $totalSheets")
                                    if (totalSheets >= 3) {
                                        add(tr("Reverse") to "$totalSheets-1")
                                    }
                                    if (totalSheets >= 5) {
                                        add("1, 2, 5" to "1, 2, 5")
                                    }
                                    if (totalSheets >= 2) {
                                        add(tr("First Half") to "1-${(totalSheets + 1) / 2}")
                                    }
                                }
                                presets.forEach { (label, value) ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = innerTileBg,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                customInput = value
                                            }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = titleColor,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Live badge preview of parsed sheet sequence
                        if (parseResult.isValid) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                parseResult.sheetNumbers.take(12).forEach { num ->
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isLiquid && !isLightTone) {
                                            colorful.violet.copy(alpha = 0.26f)
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        border = if (isLiquid && !isLightTone) {
                                            BorderStroke(1.dp, colorful.violet.copy(alpha = 0.65f))
                                        } else null
                                    ) {
                                        Text(
                                            text = "#$num",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLiquid && !isLightTone) {
                                                Color.White
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (parseResult.sheetNumbers.size > 12) {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = innerTileBg,
                                        border = BorderStroke(1.dp, borderColor)
                                    ) {
                                        Text(
                                            text = "+${parseResult.sheetNumbers.size - 12}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = subColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Button(
                            onClick = {
                                if (parseResult.isValid) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDismiss()
                                    onPrintCustomSequence(parseResult.sheetNumbers, customInput.trim())
                                }
                            },
                            enabled = parseResult.isValid,
                            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            colors = themedButtonColors(colorful.primary),
                            border = themedButtonBorder(colorful.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("quick_print_custom_submit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = if (parseResult.isValid) {
                                    "${tr("Print Custom Sequence")} (${parseResult.sheetNumbers.size})"
                                } else {
                                    tr("Print Custom Sequence")
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }

    val overlayHost = LocalStudioOverlayHost.current
    if (overlayHost != null) {
        val token = remember { Any() }
        val entry = remember(token) {
            StudioOverlayEntry(
                token = token,
                isFullScreen = false,
                onDismissRequest = onDismiss,
                content = { _, _, _ -> }
            )
        }
        androidx.compose.runtime.SideEffect {
            entry.isFullScreenState = false
            entry.onDismissRequestState = onDismiss
            entry.contentState = { dismissAnimated, slotMotion, slotBackState ->
                val backdropInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = backdropInteraction,
                            indication = null,
                            onClick = { dismissAnimated() }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    popupCardContent(dismissAnimated, slotMotion, slotBackState)
                }
            }
        }
        androidx.compose.runtime.DisposableEffect(overlayHost, entry) {
            overlayHost.register(entry)
            onDispose { overlayHost.unregister(token) }
        }
        return
    }

    val dialogMotion = rememberExpressiveDialogController()
    val predictiveBackState = rememberPredictiveBackState()
    val dismissAnimated: () -> Unit = { dialogMotion.dismiss(onDismiss) }
    val dismissFromBackGesture: () -> Unit = { dialogMotion.dismissFromPredictiveBack(onDismiss) }

    Dialog(
        onDismissRequest = dismissAnimated,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = androidx.compose.ui.platform.LocalView.current
        val blurPx = LocalMaterialBlurRadius.current.toInt().coerceIn(12, 48)
        androidx.compose.runtime.SideEffect {
            val dialogWindow = (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            runCatching { dialogWindow?.setDimAmount(0f) }
            applyAndroid16DialogWindowBlur(
                window = dialogWindow,
                enabled = isLiquid || materialBlurEnabled,
                blurRadiusPx = blurPx
            )
        }
        SafePredictiveBackHandler(
            enabled = true,
            state = predictiveBackState
        ) {
            dismissFromBackGesture()
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val scrimAlpha = (0.44f *
                        dialogMotion.alpha.value.coerceIn(0f, 1f) *
                        com.example.ui.theme.PredictiveBackMath.computeScrimAlphaMultiplier(predictiveBackState.visualProgress))
                        .coerceIn(0f, 0.5f)
                    if (scrimAlpha > 0.005f) {
                        drawRect(Color.Black.copy(alpha = scrimAlpha))
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissAnimated
                ),
            contentAlignment = Alignment.Center
        ) {
            popupCardContent(dismissAnimated, dialogMotion, predictiveBackState)
        }
    }
}

@Composable
private fun QuickPrintModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    tileBg: Color,
    titleColor: Color,
    subColor: Color,
    borderColor: Color,
    isLiquid: Boolean,
    isLightTone: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
        color = tileBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 76.dp)
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                    border = BorderStroke(0.9.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (enabled) (if (isLiquid && !isLightTone) Color.White else accent) else subColor.copy(alpha = 0.45f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (enabled) titleColor else subColor.copy(alpha = 0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) subColor else subColor.copy(alpha = 0.45f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp
            )
        }
    }
}
