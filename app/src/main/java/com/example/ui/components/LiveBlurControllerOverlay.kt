package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.util.ThemePreferences
import com.example.ui.theme.ExpressiveModalSurface
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.util.tr
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Reusable scroll-safe Live Blur Controller overlay anchored over studios (Settings, Crop, etc.).
 * Lets users tune live Blur Intensity, Surface Frost, presets, and Material 3 Blur while watching
 * the exact underlying screen blur in real time.
 */
@Composable
fun FloatingLiveBlurControllerOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themePrefs = remember(context) { ThemePreferences.getInstance(context) }
    val materialBlurEnabled by themePrefs.materialBlurEnabled.collectAsStateWithLifecycle()
    val materialBlurRadius by themePrefs.materialBlurRadius.collectAsStateWithLifecycle()
    val materialBlurTintAlpha by themePrefs.materialBlurTintAlpha.collectAsStateWithLifecycle()
    val liquidBlurRadius by themePrefs.liquidBlurRadius.collectAsStateWithLifecycle()
    val liquidGlassOpacity by themePrefs.liquidGlassOpacity.collectAsStateWithLifecycle()

    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val primaryAccent = if (isLiquid) colorful.primary else MaterialTheme.colorScheme.primary
    val textColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val reducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()

    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.EnterTransition.None
            else fadeIn(ExpressiveMotion.scaledSpring(0.94f, 860f, speedScale, false)) +
                slideInVertically(ExpressiveMotion.scaledSpring(0.86f, 680f, speedScale, false)) { it / 4 },
        exit = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.ExitTransition.None
            else fadeOut(ExpressiveMotion.scaledTween(110, speedScale, false)) +
                slideOutVertically(ExpressiveMotion.scaledTween(120, speedScale, false)) { it / 4 },
        modifier = modifier
            .fillMaxSize()
            .zIndex(25f)
    ) {
        val dismissInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = dismissInteraction,
                    indication = null,
                    onClick = onDismiss
                )
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(
                    top = statusBarTop + 10.dp,
                    start = 14.dp,
                    end = 14.dp,
                    bottom = navBarBottom + 14.dp
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            val maxSheetHeight = (maxHeight - 8.dp).coerceAtLeast(220.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .clickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        onClick = {}
                    )
            ) {
                ExpressiveModalSurface(
                    cornerRadius = 26.dp,
                    strongRim = true,
                    useBackgroundOnly = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("floating_live_blur_controller")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxSheetHeight)
                            .verticalScroll(rememberScrollState())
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BlurOn,
                                    contentDescription = null,
                                    tint = primaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tr("Live Blur Controller"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StudioCircleActionButton(
                                icon = Icons.Default.Close,
                                contentDescription = tr("Close"),
                                tint = textColor,
                                size = 48.dp,
                                iconSize = 18.dp,
                                onClick = onDismiss,
                                modifier = Modifier.testTag("live_blur_controller_close_btn")
                            )
                        }

                        if (!isLiquid) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = tr("Material 3 App Blur"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Text(
                                        text = tr("Frosted translucent bars, menus & sheets"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = subTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = materialBlurEnabled,
                                    onCheckedChange = { themePrefs.setMaterialBlurEnabled(it) }
                                )
                            }
                        }

                        if (isLiquid) {
                            LiveBlurControllerSlidersContent(
                                blurRadius = liquidBlurRadius,
                                blurRange = 15f..150f,
                                defaultBlurRadius = 75f,
                                tintAlpha = liquidGlassOpacity,
                                tintRange = 0.08f..0.85f,
                                defaultTintAlpha = 0.32f,
                                isBlurActive = true,
                                accentColor = primaryAccent,
                                textColor = textColor,
                                subTextColor = subTextColor,
                                onBlurRadiusChange = { themePrefs.setLiquidBlurRadius(it) },
                                onTintAlphaChange = { themePrefs.setLiquidGlassOpacity(it) }
                            )
                        } else if (materialBlurEnabled) {
                            LiveBlurControllerSlidersContent(
                                blurRadius = materialBlurRadius,
                                blurRange = 8f..48f,
                                defaultBlurRadius = 28f,
                                tintAlpha = materialBlurTintAlpha,
                                tintRange = 0.20f..0.90f,
                                defaultTintAlpha = 0.58f,
                                isBlurActive = true,
                                accentColor = primaryAccent,
                                textColor = textColor,
                                subTextColor = subTextColor,
                                onBlurRadiusChange = { themePrefs.setMaterialBlurRadius(it) },
                                onTintAlphaChange = { themePrefs.setMaterialBlurTintAlpha(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LiveBlurControllerSlidersContent(
    blurRadius: Float,
    blurRange: ClosedFloatingPointRange<Float>,
    defaultBlurRadius: Float,
    tintAlpha: Float,
    tintRange: ClosedFloatingPointRange<Float>,
    defaultTintAlpha: Float,
    isBlurActive: Boolean,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color,
    onBlurRadiusChange: (Float) -> Unit,
    onTintAlphaChange: (Float) -> Unit
) {
    if (!isBlurActive) return
    val haptic = LocalHapticFeedback.current
    val inactiveTrack = textColor.copy(alpha = 0.22f)
    val maxBlur = blurRange.endInclusive

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val presets = remember(maxBlur) {
            if (maxBlur > 55f) {
                listOf(
                    Triple("Subtle", 35f, 0.55f),
                    Triple("Balanced", defaultBlurRadius, defaultTintAlpha),
                    Triple("Deep Frost", 110f, 0.45f),
                    Triple("Clear Glass", 50f, 0.16f)
                )
            } else {
                listOf(
                    Triple("Subtle", 14f, 0.72f),
                    Triple("Balanced", 28f, 0.58f),
                    Triple("Deep Frost", 40f, 0.68f),
                    Triple("Clear Glass", 22f, 0.34f)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { (label, presetRadius, presetFrost) ->
                val isSelected = abs(blurRadius - presetRadius) < 3f &&
                    abs(tintAlpha - presetFrost) < 0.04f
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBlurRadiusChange(presetRadius)
                        onTintAlphaChange(presetFrost)
                    },
                    colors = themedFilterChipColors(accentColor),
                    border = themedFilterChipBorder(isSelected, accentColor),
                    label = {
                        Text(
                            text = tr(label),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Blur Intensity"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = tr("Tap readout to reset"),
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBlurRadiusChange(defaultBlurRadius)
                        }
                ) {
                    Text(
                        text = "${blurRadius.roundToInt()} dp",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Slider(
                value = blurRadius.coerceIn(blurRange.start, blurRange.endInclusive),
                onValueChange = { onBlurRadiusChange(it.roundToInt().toFloat()) },
                valueRange = blurRange,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = inactiveTrack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_blur_radius_slider")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Surface Frost"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = tr("Tap readout to reset"),
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTintAlphaChange(defaultTintAlpha)
                        }
                ) {
                    Text(
                        text = "${(tintAlpha * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Slider(
                value = tintAlpha.coerceIn(tintRange.start, tintRange.endInclusive),
                onValueChange = {
                    onTintAlphaChange(((it * 50f).roundToInt() / 50f).coerceIn(tintRange.start, tintRange.endInclusive))
                },
                valueRange = tintRange,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = inactiveTrack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_blur_frost_slider")
            )
        }
    }
}
