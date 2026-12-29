package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.provider.Settings
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveStaggeredReveal
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalStudioAdaptiveMetrics
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberAnimationSpeedScale
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedSettingsBorder
import com.example.ui.theme.themedSettingsCardColor
import com.example.ui.theme.themedSettingsSubCardColor
import com.example.util.tr
import kotlin.math.abs
import kotlin.math.roundToInt

private data class MotionSpeedPreset(
    val id: String,
    val title: String,
    val shortHint: String,
    val scale: Float,
    val accent: Color
)

fun formatAnimationSpeedShortLabel(animationsEnabled: Boolean, speedScale: Float): String {
    if (!animationsEnabled) return "Off"
    val s = speedScale.coerceIn(0.5f, 1.5f)
    val presetName = when {
        s <= 0.80f -> "Snappy"
        s >= 1.20f -> "Expressive"
        else -> "Balanced"
    }
    return "On • $presetName (${String.format(java.util.Locale.US, "%.2g", s)}×)"
}

/**
 * Focused Settings screen for turning app animations on/off and adjusting motion tempo/style.
 * Uses the unified Studio Settings surface palette so every box matches the active theme cleanly.
 */
@Composable
fun MotionAndAnimationsSettingsView(
    animationsEnabled: Boolean,
    animationSpeedScale: Float,
    onToggleAnimations: (Boolean) -> Unit,
    onChangeSpeedScale: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val effectiveSpeedScale = rememberAnimationSpeedScale()

    val systemReducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val cardBg = themedSettingsCardColor()
    val subCardBg = themedSettingsSubCardColor()
    val textColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
    val accentPrimary = MaterialTheme.colorScheme.primary
    val sliderInactiveTrack = (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.22f)

    val presets = remember(colorful) {
        listOf(
            MotionSpeedPreset(
                id = "snappy",
                title = "Snappy",
                shortHint = "0.65× • Fast & crisp",
                scale = 0.65f,
                accent = colorful.cyan
            ),
            MotionSpeedPreset(
                id = "balanced",
                title = "Balanced",
                shortHint = "1.0× • Smooth M3",
                scale = 1.0f,
                accent = colorful.emerald
            ),
            MotionSpeedPreset(
                id = "expressive",
                title = "Expressive",
                shortHint = "1.35× • Bouncy feel",
                scale = 1.35f,
                accent = colorful.violet
            )
        )
    }

    var previewPulseToggle by remember { mutableStateOf(false) }

    val adaptiveMetrics = LocalStudioAdaptiveMetrics.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = if (adaptiveMetrics.isCompactHeight) 12.dp else 16.dp,
                vertical = if (adaptiveMetrics.isCompactHeight) 6.dp else 10.dp
            )
            .testTag("motion_and_animations_settings_view"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (adaptiveMetrics.supportsSplitPane) 820.dp else 680.dp),
            verticalArrangement = Arrangement.spacedBy(if (adaptiveMetrics.isCompactHeight) 10.dp else 12.dp)
        ) {
            // 1. Master Switch Card
            ExpressiveStaggeredReveal(delayMillis = 0, initialOffsetYDp = 12f) {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                    color = cardBg,
                    border = themedSettingsBorder(highlighted = animationsEnabled, accent = accentPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isLiquid) Modifier.liquidFrostedPanel(cornerRadius = 22.dp, isButton = false) else Modifier)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = (if (animationsEnabled) colorful.cyan else colorful.coral).copy(alpha = 0.16f),
                                border = BorderStroke(
                                    1.dp,
                                    (if (animationsEnabled) colorful.cyan else colorful.coral).copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (animationsEnabled) Icons.Default.AutoAwesome else Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = if (animationsEnabled) colorful.cyan else colorful.coral,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("App Animations & Transitions"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                Text(
                                    text = if (animationsEnabled) {
                                        tr("Smooth page transitions, dialog springs & tactile press")
                                    } else {
                                        tr("Instant snap transitions — zero motion & fastest response")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTextColor
                                )
                            }
                            Switch(
                                checked = animationsEnabled,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleAnimations(enabled)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = accentPrimary
                                ),
                                modifier = Modifier.testTag("settings_animations_master_switch")
                            )
                        }

                        if (systemReducedMotion) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorful.amber.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, colorful.amber.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tr("Android system 'Remove animations' is active, so motion stays paused until re-enabled in device Accessibility settings."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Speed & Style Card
            ExpressiveStaggeredReveal(delayMillis = 35, initialOffsetYDp = 12f) {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                    color = cardBg,
                    border = themedSettingsBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (animationsEnabled) 1f else 0.52f)
                        .then(if (isLiquid) Modifier.liquidFrostedPanel(cornerRadius = 22.dp, isButton = false) else Modifier)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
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
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = colorful.emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tr("Motion Tempo & Feel"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = accentPrimary.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, accentPrimary.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = if (animationsEnabled) {
                                        "${String.format(java.util.Locale.US, "%.2f", animationSpeedScale)}×"
                                    } else {
                                        tr("Off")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accentPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // 3 Presets Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { preset ->
                                val isSelected = animationsEnabled && abs(animationSpeedScale - preset.scale) < 0.08f
                                val interaction = remember { MutableInteractionSource() }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) {
                                        preset.accent.copy(alpha = 0.16f)
                                    } else {
                                        subCardBg
                                    },
                                    border = themedSettingsBorder(highlighted = isSelected, accent = preset.accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactileSpringPress(interaction, enabled = animationsEnabled, pressedScale = 0.96f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(
                                            enabled = animationsEnabled,
                                            interactionSource = interaction,
                                            indication = androidx.compose.material3.ripple(bounded = true)
                                        ) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onChangeSpeedScale(preset.scale)
                                            previewPulseToggle = !previewPulseToggle
                                        }
                                        .testTag("motion_preset_${preset.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 68.dp)
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tr(preset.title),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) preset.accent else textColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = tr("Selected"),
                                                    tint = preset.accent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = tr(preset.shortHint),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = subTextColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Fine-tune Slider
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("Fine-tune speed"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subTextColor
                                )
                                if (animationsEnabled && abs(animationSpeedScale - 1.0f) >= 0.04f) {
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onChangeSpeedScale(1.0f)
                                        },
                                        shape = CircleShape,
                                        color = subCardBg,
                                        border = themedSettingsBorder(),
                                        modifier = Modifier.testTag("motion_reset_speed_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                tint = accentPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = tr("Reset 1.0×"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accentPrimary
                                            )
                                        }
                                    }
                                }
                            }
                            Slider(
                                value = animationSpeedScale.coerceIn(0.5f, 1.5f),
                                onValueChange = { raw ->
                                    val snapped = (raw * 20f).roundToInt() / 20f
                                    onChangeSpeedScale(snapped.coerceIn(0.5f, 1.5f))
                                },
                                valueRange = 0.5f..1.5f,
                                steps = 19,
                                enabled = animationsEnabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = accentPrimary,
                                    activeTrackColor = accentPrimary,
                                    inactiveTrackColor = sliderInactiveTrack
                                ),
                                modifier = Modifier.testTag("motion_speed_slider")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tr("0.5× Fastest"), style = MaterialTheme.typography.labelSmall, color = subTextColor)
                                Text(tr("1.0× Balanced"), style = MaterialTheme.typography.labelSmall, color = subTextColor)
                                Text(tr("1.5× Bounciest"), style = MaterialTheme.typography.labelSmall, color = subTextColor)
                            }
                        }
                    }
                }
            }

            // 3. Interactive Live Motion Preview Playground
            ExpressiveStaggeredReveal(delayMillis = 70, initialOffsetYDp = 12f) {
                val previewOffsetDp by animateDpAsState(
                    targetValue = if (previewPulseToggle) 56.dp else 0.dp,
                    animationSpec = ExpressiveMotion.scaledSpring(0.48f, 440f, effectiveSpeedScale, reducedMotion),
                    label = "motion_preview_offset"
                )
                val previewScale by animateFloatAsState(
                    targetValue = if (previewPulseToggle) 1.08f else 1.0f,
                    animationSpec = ExpressiveMotion.scaledSpring(0.46f, 520f, effectiveSpeedScale, reducedMotion),
                    label = "motion_preview_scale"
                )
                val previewTint by animateColorAsState(
                    targetValue = if (previewPulseToggle) colorful.violet else colorful.cyan,
                    animationSpec = ExpressiveMotion.scaledTween(240, effectiveSpeedScale, reducedMotion),
                    label = "motion_preview_color"
                )
                val previewInteraction = remember { MutableInteractionSource() }

                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                    color = cardBg,
                    border = themedSettingsBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileSpringPress(previewInteraction, pressedScale = 0.985f)
                        .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp))
                        .clickable(
                            interactionSource = previewInteraction,
                            indication = androidx.compose.material3.ripple(bounded = true)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            previewPulseToggle = !previewPulseToggle
                        }
                        .testTag("motion_live_preview_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = previewTint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tr("Live Motion Preview"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                            }
                            Text(
                                text = if (reducedMotion) {
                                    tr("Tap to preview instant snap response")
                                } else {
                                    tr("Tap anywhere here to feel your spring bounce")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = subTextColor
                            )
                        }

                        // Mini spring track
                        Surface(
                            shape = CircleShape,
                            color = subCardBg,
                            border = themedSettingsBorder(highlighted = previewPulseToggle, accent = previewTint),
                            modifier = Modifier
                                .size(width = 104.dp, height = 46.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .offset(x = previewOffsetDp)
                                        .size(38.dp)
                                        .graphicsLayer {
                                            scaleX = previewScale
                                            scaleY = previewScale
                                        }
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(previewTint, accentPrimary)
                                            )
                                        )
                                ) {
                                    Icon(
                                        imageVector = if (reducedMotion) Icons.Default.Bolt else Icons.Default.PlayArrow,
                                        contentDescription = tr("Test Motion"),
                                        tint = accentPrimary.bestContrastingForeground(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. What Adapts Automatically Summary
            ExpressiveStaggeredReveal(delayMillis = 105, initialOffsetYDp = 12f) {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                    color = cardBg,
                    border = themedSettingsBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = tr("Adapts Across the Entire App"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        }
                        val items = listOf(
                            tr("Home ↔ Editor screen navigation & predictive back"),
                            tr("Settings hub, category filter & sub-tab transitions"),
                            tr("Dialogs, bottom sheets, staggered reveals & button bounce"),
                            tr("Ambient background infographic drift & pulse motion")
                        )
                        items.forEach { label ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (animationsEnabled) colorful.emerald else subTextColor)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subTextColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
