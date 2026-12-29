package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CropRect
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.getMeshGlowPalette
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.util.tr
import kotlin.math.hypot

/**
 * Shared crop-handle hit-testing used identically by Main Editor Crop & Print Station Crop.
 */
internal fun hitTestCropDragHandle(
    touchX: Float,
    touchY: Float,
    boxLeftPx: Float,
    boxTopPx: Float,
    boxRightPx: Float,
    boxBottomPx: Float,
    cornerTouchRadiusPx: Float,
    edgeTouchRadiusPx: Float
): DragHandleType {
    val dTL = hypot(touchX - boxLeftPx, touchY - boxTopPx)
    val dTR = hypot(touchX - boxRightPx, touchY - boxTopPx)
    val dBL = hypot(touchX - boxLeftPx, touchY - boxBottomPx)
    val dBR = hypot(touchX - boxRightPx, touchY - boxBottomPx)
    val minCornerDist = minOf(dTL, dTR, dBL, dBR)

    val midX = (boxLeftPx + boxRightPx) / 2f
    val midY = (boxTopPx + boxBottomPx) / 2f
    val dEdgeTop = hypot(touchX - midX, touchY - boxTopPx)
    val dEdgeBottom = hypot(touchX - midX, touchY - boxBottomPx)
    val dEdgeLeft = hypot(touchX - boxLeftPx, touchY - midY)
    val dEdgeRight = hypot(touchX - boxRightPx, touchY - midY)

    return when {
        minCornerDist <= cornerTouchRadiusPx -> when (minCornerDist) {
            dTL -> DragHandleType.TOP_LEFT
            dTR -> DragHandleType.TOP_RIGHT
            dBL -> DragHandleType.BOTTOM_LEFT
            else -> DragHandleType.BOTTOM_RIGHT
        }
        dEdgeTop <= edgeTouchRadiusPx -> DragHandleType.EDGE_TOP
        dEdgeBottom <= edgeTouchRadiusPx -> DragHandleType.EDGE_BOTTOM
        dEdgeLeft <= edgeTouchRadiusPx -> DragHandleType.EDGE_LEFT
        dEdgeRight <= edgeTouchRadiusPx -> DragHandleType.EDGE_RIGHT
        touchX in boxLeftPx..boxRightPx && touchY in boxTopPx..boxBottomPx -> DragHandleType.MOVE_BOX
        else -> DragHandleType.NONE
    }
}

/**
 * Unified canvas crop chrome (vignette scrim, dashed rule-of-thirds guides, luminous multi-ring border,
 * glowing circular corner & edge handles, and active drag halo) shared between Main Editor Crop
 * and Print Section Crop & Layout.
 */
internal fun DrawScope.drawUnifiedCropFrameOverlay(
    imgLeft: Float,
    imgTop: Float,
    imgW: Float,
    imgH: Float,
    boxL: Float,
    boxT: Float,
    boxR: Float,
    boxB: Float,
    overlayAlpha: Float,
    dragHandle: DragHandleType,
    gripScale: Float,
    activeHaloProgress: Float,
    accentPrimary: Color = Color(0xFF2EA8F6),
    accentGlow: Color = Color(0xFF38BDF8),
    scrimMaxAlpha: Float = 0.67f
) {
    val boxW = (boxR - boxL).coerceAtLeast(2f)
    val boxH = (boxB - boxT).coerceAtLeast(2f)

    // 1. Dimmed Vignette Scrim outside crop area
    if (overlayAlpha > 0.01f) {
        val scrimColor = Color.Black.copy(alpha = scrimMaxAlpha * overlayAlpha)
        drawRect(scrimColor, Offset(imgLeft, imgTop), Size(imgW, (boxT - imgTop).coerceAtLeast(0f)))
        drawRect(scrimColor, Offset(imgLeft, boxB), Size(imgW, ((imgTop + imgH) - boxB).coerceAtLeast(0f)))
        drawRect(scrimColor, Offset(imgLeft, boxT), Size((boxL - imgLeft).coerceAtLeast(0f), boxH))
        drawRect(scrimColor, Offset(boxR, boxT), Size(((imgLeft + imgW) - boxR).coerceAtLeast(0f), boxH))
    }

    // 2. Dashed Rule-of-Thirds Grid inside crop frame
    if (overlayAlpha > 0.01f) {
        val gridAlpha = if (dragHandle != DragHandleType.NONE) 0.42f else 0.26f
        val gridColor = Color.White.copy(alpha = gridAlpha * overlayAlpha)
        val thirdW = boxW / 3f
        val thirdH = boxH / 3f
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

        drawLine(gridColor, Offset(boxL + thirdW, boxT), Offset(boxL + thirdW, boxB), strokeWidth = 1f, pathEffect = dashEffect)
        drawLine(gridColor, Offset(boxL + thirdW * 2, boxT), Offset(boxL + thirdW * 2, boxB), strokeWidth = 1f, pathEffect = dashEffect)
        drawLine(gridColor, Offset(boxL, boxT + thirdH), Offset(boxR, boxT + thirdH), strokeWidth = 1f, pathEffect = dashEffect)
        drawLine(gridColor, Offset(boxL, boxT + thirdH * 2), Offset(boxR, boxT + thirdH * 2), strokeWidth = 1f, pathEffect = dashEffect)
    }

    // 3. Multi-layer luminous border
    drawRect(
        color = accentGlow.copy(alpha = 0.20f * overlayAlpha.coerceAtLeast(0.45f)),
        topLeft = Offset(boxL, boxT),
        size = Size(boxW, boxH),
        style = Stroke(width = 8.dp.toPx())
    )
    drawRect(
        color = accentGlow.copy(alpha = 0.36f * overlayAlpha.coerceAtLeast(0.60f)),
        topLeft = Offset(boxL, boxT),
        size = Size(boxW, boxH),
        style = Stroke(width = 4.dp.toPx())
    )
    drawRect(
        color = accentPrimary,
        topLeft = Offset(boxL, boxT),
        size = Size(boxW, boxH),
        style = Stroke(width = 2.2.dp.toPx())
    )

    // 4. Interactive Expressive Circular Handles
    if (overlayAlpha > 0.01f) {
        val handleRadius = 11.dp.toPx() * gripScale
        val handleColor = accentPrimary.copy(alpha = overlayAlpha)

        fun drawCornerHandle(pt: Offset, isActiveCorner: Boolean) {
            val cornerScale = if (isActiveCorner) 1.18f else 1f
            drawCircle(accentGlow.copy(alpha = 0.22f * overlayAlpha), handleRadius * 1.65f * cornerScale, pt)
            drawCircle(accentGlow.copy(alpha = 0.45f * overlayAlpha), handleRadius * 1.32f * cornerScale, pt)
            drawCircle(handleColor, handleRadius * cornerScale, pt)
            drawCircle(Color.White.copy(alpha = overlayAlpha), handleRadius * 0.46f * cornerScale, pt)
        }

        drawCornerHandle(Offset(boxL, boxT), dragHandle == DragHandleType.TOP_LEFT)
        drawCornerHandle(Offset(boxR, boxT), dragHandle == DragHandleType.TOP_RIGHT)
        drawCornerHandle(Offset(boxL, boxB), dragHandle == DragHandleType.BOTTOM_LEFT)
        drawCornerHandle(Offset(boxR, boxB), dragHandle == DragHandleType.BOTTOM_RIGHT)

        val midRadius = 8.dp.toPx() * gripScale
        fun drawEdgeCircle(pt: Offset, isActiveEdge: Boolean) {
            val s = if (isActiveEdge) 1.22f else 1f
            drawCircle(accentGlow.copy(alpha = 0.22f * overlayAlpha), midRadius * 1.6f * s, pt)
            drawCircle(accentGlow.copy(alpha = 0.42f * overlayAlpha), midRadius * 1.32f * s, pt)
            drawCircle(handleColor, midRadius * s, pt)
            drawCircle(Color.White.copy(alpha = overlayAlpha), midRadius * 0.48f * s, pt)
        }
        drawEdgeCircle(Offset(boxL, (boxT + boxB) / 2f), dragHandle == DragHandleType.EDGE_LEFT)
        drawEdgeCircle(Offset(boxR, (boxT + boxB) / 2f), dragHandle == DragHandleType.EDGE_RIGHT)
        drawEdgeCircle(Offset((boxL + boxR) / 2f, boxT), dragHandle == DragHandleType.EDGE_TOP)
        drawEdgeCircle(Offset((boxL + boxR) / 2f, boxB), dragHandle == DragHandleType.EDGE_BOTTOM)

        if (activeHaloProgress > 0.02f) {
            val activePt = when (dragHandle) {
                DragHandleType.TOP_LEFT -> Offset(boxL, boxT)
                DragHandleType.TOP_RIGHT -> Offset(boxR, boxT)
                DragHandleType.BOTTOM_LEFT -> Offset(boxL, boxB)
                DragHandleType.BOTTOM_RIGHT -> Offset(boxR, boxB)
                DragHandleType.EDGE_TOP -> Offset((boxL + boxR) / 2f, boxT)
                DragHandleType.EDGE_BOTTOM -> Offset((boxL + boxR) / 2f, boxB)
                DragHandleType.EDGE_LEFT -> Offset(boxL, (boxT + boxB) / 2f)
                DragHandleType.EDGE_RIGHT -> Offset(boxR, (boxT + boxB) / 2f)
                else -> null
            }
            if (activePt != null) {
                drawCircle(
                    color = accentGlow.copy(alpha = 0.42f * activeHaloProgress * overlayAlpha),
                    radius = handleRadius * (1.4f + 1.15f * activeHaloProgress),
                    center = activePt
                )
            }
        }
    }
}

@Composable
internal fun UnifiedCropPresetsRow(
    currentCropRect: CropRect,
    bitmapForAutoTrim: Bitmap? = null,
    includeHalfPageSplits: Boolean = false,
    onCropRectChange: (CropRect) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (bitmapForAutoTrim != null) {
            UnifiedCropPill(
                text = tr("Auto-Trim (Smart)"),
                isSelected = false,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCropRectChange(autoTrimMargins(bitmapForAutoTrim))
                },
                modifier = Modifier.testTag("preset_crop_autotrim")
            )
        }
        UnifiedCropPill(
            text = tr("Full Page"),
            isSelected = currentCropRect.isFull,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCropRectChange(CropRect.FULL)
            },
            modifier = Modifier.testTag("preset_crop_full")
        )
        UnifiedCropPill(
            text = tr("5% Margin"),
            leadingIcon = Icons.Default.CropFree,
            isSelected = currentCropRect.left == 0.05f && currentCropRect.top == 0.05f && currentCropRect.right == 0.95f && currentCropRect.bottom == 0.95f,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCropRectChange(CropRect(0.05f, 0.05f, 0.95f, 0.95f))
            },
            modifier = Modifier.testTag("preset_crop_5")
        )
        UnifiedCropPill(
            text = tr("10% Margin"),
            isSelected = currentCropRect.left == 0.10f && currentCropRect.top == 0.10f && currentCropRect.right == 0.90f && currentCropRect.bottom == 0.90f,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCropRectChange(CropRect(0.10f, 0.10f, 0.90f, 0.90f))
            },
            modifier = Modifier.testTag("preset_crop_10")
        )
        UnifiedCropPill(
            text = tr("15% Margin"),
            isSelected = currentCropRect.left == 0.15f && currentCropRect.top == 0.15f && currentCropRect.right == 0.85f && currentCropRect.bottom == 0.85f,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCropRectChange(CropRect(0.15f, 0.15f, 0.85f, 0.85f))
            },
            modifier = Modifier.testTag("preset_crop_15")
        )
        UnifiedCropPill(
            text = tr("Header & Footer"),
            isSelected = currentCropRect.left == 0.03f && currentCropRect.top == 0.12f && currentCropRect.right == 0.97f && currentCropRect.bottom == 0.88f,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCropRectChange(CropRect(0.03f, 0.12f, 0.97f, 0.88f))
            },
            modifier = Modifier.testTag("preset_crop_hf")
        )
        UnifiedCropPill(
            text = tr("Spine Gutter (10% L)"),
            isSelected = currentCropRect.left == 0.10f && currentCropRect.top == 0.03f && currentCropRect.right == 0.97f && currentCropRect.bottom == 0.97f,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCropRectChange(CropRect(0.10f, 0.03f, 0.97f, 0.97f))
            },
            modifier = Modifier.testTag("preset_crop_spine")
        )
        if (includeHalfPageSplits) {
            UnifiedCropPill(
                text = tr("Top Half"),
                isSelected = currentCropRect.left == 0f && currentCropRect.top == 0f && currentCropRect.right == 1f && currentCropRect.bottom == 0.50f,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCropRectChange(CropRect(0f, 0f, 1f, 0.50f))
                }
            )
            UnifiedCropPill(
                text = tr("Bottom Half"),
                isSelected = currentCropRect.left == 0f && currentCropRect.top == 0.50f && currentCropRect.right == 1f && currentCropRect.bottom == 1f,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCropRectChange(CropRect(0f, 0.50f, 1f, 1f))
                }
            )
            UnifiedCropPill(
                text = tr("Left Half"),
                isSelected = currentCropRect.left == 0f && currentCropRect.top == 0f && currentCropRect.right == 0.50f && currentCropRect.bottom == 1f,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCropRectChange(CropRect(0f, 0f, 0.50f, 1f))
                }
            )
            UnifiedCropPill(
                text = tr("Right Half"),
                isSelected = currentCropRect.left == 0.50f && currentCropRect.top == 0f && currentCropRect.right == 1f && currentCropRect.bottom == 1f,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCropRectChange(CropRect(0.50f, 0f, 1f, 1f))
                }
            )
        }
    }
}

@Composable
internal fun UnifiedCropNudgeRow(
    currentCropRect: CropRect,
    onCropRectChange: (CropRect) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UnifiedCropNudgePill(
            label = "L",
            percent = currentCropRect.leftPercent,
            onMinus = {
                onCropRectChange(currentCropRect.copy(left = (currentCropRect.left - 0.01f).coerceIn(0f, currentCropRect.right - 0.05f)))
            },
            onPlus = {
                onCropRectChange(currentCropRect.copy(left = (currentCropRect.left + 0.01f).coerceIn(0f, currentCropRect.right - 0.05f)))
            }
        )
        UnifiedCropNudgePill(
            label = "T",
            percent = currentCropRect.topPercent,
            onMinus = {
                onCropRectChange(currentCropRect.copy(top = (currentCropRect.top - 0.01f).coerceIn(0f, currentCropRect.bottom - 0.05f)))
            },
            onPlus = {
                onCropRectChange(currentCropRect.copy(top = (currentCropRect.top + 0.01f).coerceIn(0f, currentCropRect.bottom - 0.05f)))
            }
        )
        UnifiedCropNudgePill(
            label = "R",
            percent = currentCropRect.rightPercent,
            onMinus = {
                onCropRectChange(currentCropRect.copy(right = (currentCropRect.right - 0.01f).coerceIn(currentCropRect.left + 0.05f, 1f)))
            },
            onPlus = {
                onCropRectChange(currentCropRect.copy(right = (currentCropRect.right + 0.01f).coerceIn(currentCropRect.left + 0.05f, 1f)))
            }
        )
        UnifiedCropNudgePill(
            label = "B",
            percent = currentCropRect.bottomPercent,
            onMinus = {
                onCropRectChange(currentCropRect.copy(bottom = (currentCropRect.bottom - 0.01f).coerceIn(currentCropRect.top + 0.05f, 1f)))
            },
            onPlus = {
                onCropRectChange(currentCropRect.copy(bottom = (currentCropRect.bottom + 0.01f).coerceIn(currentCropRect.top + 0.05f, 1f)))
            }
        )
    }
}

@Composable
internal fun UnifiedCropGlassCard(
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    val bg = when {
        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.50f else 0.16f)
        else -> themedCardContainerColor(if (isPureWhite) Color.White else MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val border = when {
        isLiquid -> BorderStroke(1.dp, specularRim)
        isM3BlurActive -> BorderStroke(1.dp, specularRim)
        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    }

    Box(modifier = modifier) {
        if (isLiquid) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .liquidFrostedPanel(cornerRadius = cornerRadius, borderAlpha = 0.28f, isButton = false, useBackgroundOnly = true)
            )
        } else if (isM3BlurActive) {
            Material3ExpressiveBlurBackdrop(
                modifier = Modifier.matchParentSize(),
                cornerRadius = cornerRadius,
                baseColor = if (isPureWhite) Color.White else MaterialTheme.colorScheme.surfaceContainerLow,
                useBackgroundOnly = true,
                blurRadius = 22.dp
            )
        }
        Surface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius),
            color = bg,
            border = border,
            shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
internal fun UnifiedCropPill(
    text: String,
    isSelected: Boolean,
    leadingIcon: ImageVector? = null,
    accentTextWhenUnselected: Boolean = false,
    horizontalPadding: Dp = 14.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val liquidPresetId = LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(liquidPresetId) { getMeshGlowPalette(liquidPresetId) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isSelected)
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isLiquid && isSelected -> Brush.horizontalGradient(listOf(activeLiquidPalette.primary, activeLiquidPalette.secondary))
        isLiquid -> Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = if (isLightTone) 0.50f else 0.18f),
                Color.White.copy(alpha = if (isLightTone) 0.36f else 0.12f)
            )
        )
        isSelected -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
        else -> Brush.horizontalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
    }
    val fgColor by animateColorAsState(
        targetValue = when {
            isLiquid -> if (isLightTone && !isSelected) MaterialTheme.colorScheme.onSurface else Color.White
            isSelected -> Color.White
            accentTextWhenUnselected -> primaryColor
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "unified_crop_pill_fg"
    )

    Box(
        modifier = modifier
            .height(40.dp)
            .tactileSpringPress(interaction, pressedScale = 0.94f)
            .shadow(
                elevation = if (isLiquid || isM3BlurActive || !isSelected) 0.dp else 4.dp,
                shape = CircleShape,
                ambientColor = primaryColor,
                spotColor = primaryColor
            )
            .clip(CircleShape)
            .then(
                if (isM3BlurActive && !isSelected) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 20.dp,
                        shape = CircleShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else Modifier
            )
            .background(bgBrush, CircleShape)
            .border(
                width = 1.dp,
                brush = when {
                    isLiquid || (isM3BlurActive && !isSelected) -> specularRim
                    isSelected -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    accentTextWhenUnselected -> Brush.linearGradient(listOf(primaryColor.copy(alpha = 0.45f), secondaryColor.copy(alpha = 0.35f)))
                    else -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)))
                },
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (isSelected || (isLiquid && !isLightTone)) fgColor else primaryColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                fontWeight = if (isSelected || accentTextWhenUnselected) FontWeight.Bold else FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun UnifiedCropNudgePill(
    label: String,
    percent: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val fg = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val haptic = LocalHapticFeedback.current

    UnifiedCropGlassCard(cornerRadius = 20.dp) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMinus()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Remove, contentDescription = "${tr("Decrease margin")} $label", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
            }
            Text(
                text = "$label:$percent%",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlus()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "${tr("Increase margin")} $label", tint = Color(0xFF22C55E), modifier = Modifier.size(16.dp))
            }
        }
    }
}
