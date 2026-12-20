package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WorkspaceElementSize
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressivePolygonShape
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.rememberExpressiveTouchMorphShape
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedFloatingGlassTintColor
import com.example.ui.theme.themedSettingsSubCardColor

@Composable
internal fun ExpressiveDockModeCard(
    isSelected: Boolean,
    onClick: () -> Unit,
    elementKey: String = "dock_mode_schematic",
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val rim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = isSelected)

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val targetBg = when {
        isLiquid -> Color.White.copy(alpha = if (isSelected) (if (isLightTone) 0.75f else 0.28f) else (if (isLightTone) 0.42f else 0.14f))
        isPureWhite && !isM3BlurActive -> if (isSelected) colorful.primary.copy(alpha = 0.14f) else Color.White
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isM3BlurActive -> themedSettingsSubCardColor()
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "dock_mode_bg"
    )
    val animatedBorderWidth by animateDpAsState(
        targetValue = when {
            isLiquid && isSelected -> 1.3.dp
            else -> 1.dp
        },
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatialDp),
        label = "dock_mode_border_w"
    )
    val targetSolidBorderColor = when {
        isPureWhite -> if (isSelected) colorful.primary else MaterialTheme.colorScheme.outlineVariant
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val animatedSolidBorderColor by animateColorAsState(
        targetValue = targetSolidBorderColor,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "dock_mode_border_c"
    )
    val selectedScale by animateFloatAsState(
        targetValue = if (isSelected && !reducedMotion) 1.015f else 1f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.tactileOvershoot),
        label = "dock_mode_sel_scale"
    )

    val dockTileMorphShape = rememberExpressiveTouchMorphShape(
        interactionSource = interactionSource,
        isSelected = isSelected,
        pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
        elementKey = elementKey
    )

    Surface(
        shape = dockTileMorphShape,
        color = animatedBg,
        border = if (isLiquid || (isM3BlurActive && !isSelected)) {
            BorderStroke(animatedBorderWidth, rim)
        } else {
            BorderStroke(animatedBorderWidth, animatedSolidBorderColor)
        },
        modifier = modifier
            .graphicsLayer {
                scaleX = selectedScale
                scaleY = selectedScale
            }
            .tactileSpringPress(
                interactionSource = interactionSource,
                pressedScale = 0.94f,
                liquidHighlightAlpha = 0.15f
            )
            .defaultMinSize(minHeight = 52.dp)
            .clip(dockTileMorphShape)
            .then(
                if (!isSelected && (isLiquid || isM3BlurActive)) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 18.dp,
                        shape = dockTileMorphShape,
                        useBackgroundOnly = true
                    )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
internal fun ExpressiveDockLabeledCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    textColor: Color,
    subTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val reducedMotion = rememberIsReducedMotionEnabled()

    val targetTitleColor = when {
        isLiquid && !isLightTone -> Color.White
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> textColor
    }
    val targetIconTint = when {
        isLiquid && !isLightTone -> Color.White
        isSelected -> MaterialTheme.colorScheme.primary
        else -> textColor
    }
    val activeTitleColor by animateColorAsState(
        targetValue = targetTitleColor,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "dock_card_title_color"
    )
    val activeIconTint by animateColorAsState(
        targetValue = targetIconTint,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "dock_card_icon_tint"
    )

    ExpressiveDockModeCard(
        isSelected = isSelected,
        onClick = onClick,
        elementKey = "dock_tile_$title",
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = activeIconTint,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 17.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = activeTitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
                    color = if (isSelected && !isLiquid) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else subTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExpressiveActionChip(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    textColor: Color,
    softRim: Brush,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    elementKey: String? = null,
    customSize: WorkspaceElementSize? = null,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val showsText = customSize?.showsTextLabel ?: true
    val bg = when {
        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.54f else 0.18f)
        isM3BlurActive -> themedFloatingGlassTintColor(MaterialTheme.colorScheme.surfaceContainerHighest, isFloatingBar = true)
        isPureWhite -> Color.White
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val chipMorphShape = rememberExpressiveTouchMorphShape(
        interactionSource = interactionSource,
        isSelected = false,
        pressedCycle = if (showsText) ExpressivePolygonShape.WIDE_CHIP_CYCLE else ExpressivePolygonShape.TOUCH_CYCLE,
        elementKey = elementKey ?: "dock_chip_$label"
    )
    Surface(
        shape = chipMorphShape,
        color = bg,
        border = when {
            isLiquid || isM3BlurActive -> BorderStroke(1.dp, softRim)
            isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(
                if (customSize != null) {
                    Modifier
                        .width(customSize.widthDp.dp)
                        .height(customSize.heightDp.dp)
                } else {
                    Modifier.defaultMinSize(minHeight = 42.dp)
                }
            )
            .tactileSpringPress(
                interactionSource = interactionSource,
                pressedScale = 0.93f,
                liquidHighlightAlpha = 0.14f
            )
            .clip(chipMorphShape)
            .then(
                if (isLiquid || isM3BlurActive) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 18.dp,
                        shape = chipMorphShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (onLongClick != null || onDoubleClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        onClick = onClick,
                        onDoubleClick = onDoubleClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        onClick = onClick
                    )
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (showsText) 12.dp else 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(70)) togetherWith fadeOut(tween(50))
                    } else {
                        (scaleIn(initialScale = 0.84f, animationSpec = ExpressiveMotion.controlPress) +
                            fadeIn(ExpressiveMotion.fastSpatial)) togetherWith
                            (scaleOut(targetScale = 0.84f, animationSpec = ExpressiveMotion.fastSpatial) +
                                fadeOut(ExpressiveMotion.fastSpatial))
                    }
                },
                label = "action_chip_icon"
            ) { targetIcon ->
                Icon(
                    imageVector = targetIcon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(if ((customSize?.heightDp ?: 42f) >= 56f) 20.dp else 17.dp)
                )
            }
            AnimatedVisibility(visible = showsText) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
