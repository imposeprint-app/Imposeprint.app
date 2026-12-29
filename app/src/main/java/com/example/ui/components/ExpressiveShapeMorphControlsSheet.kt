package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExpressiveMorphConfig
import com.example.model.ExpressiveMorphUiSection
import com.example.ui.theme.ExpressiveShapeCycleRegistry
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.tr

/**
 * Full-Screen Material 3 Expressive & Liquid Glass Studio giving users complete control over
 * dynamic shape morphing:
 * 1. Global Master Toggle — stop dynamic shape morphing completely across the entire app.
 * 2. Reset Morphed Shapes — return interacted buttons back to their calm resting shape.
 * 3. Block Specific UI Areas / Sections — stop morphing for entire bars/panels/tiles.
 * 4. Block Specific Buttons — stop morphing for individual buttons while keeping others active.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpressiveShapeMorphControlsDialog(
    morphConfig: ExpressiveMorphConfig,
    onUpdateConfig: (ExpressiveMorphConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.76f) else MaterialTheme.colorScheme.onSurfaceVariant
    val innerTileBg = com.example.ui.theme.themedSettingsSubCardColor()
    val subtleBorder = com.example.ui.theme.themedSettingsBorderColor()

    FullScreenStudioDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("expressive_shape_controls_dialog")
    ) { dismissAnimated ->
        Column(modifier = Modifier.fillMaxSize()) {
            // Unified Floating Studio Header
            FullScreenStudioTopBar(
                title = tr("Dynamic Shape Controls"),
                subtitle = tr("Morph only tapped controls — pause globally or block UI"),
                navigationIcon = Icons.Default.Close,
                navigationContentDescription = tr("Close"),
                onNavigateBack = dismissAnimated,
                leadingBadgeIcon = if (morphConfig.enabled) Icons.Default.AutoAwesome else Icons.Default.Lock,
                leadingBadgeAccent = if (morphConfig.enabled) colorful.primary else MaterialTheme.colorScheme.error,
                navigationTestTag = "shape_controls_close_button"
            )

            // Scrollable Studio Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Master Stop / Enable Card + Quick Utility Row
                    StudioGlassCard(
                        cornerRadius = 24.dp,
                        accentBorder = if (morphConfig.enabled) colorful.primary else MaterialTheme.colorScheme.error
                    ) {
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
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = tr("Expressive Shape Morphing"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = titleColor
                                    )
                                    Text(
                                        text = if (morphConfig.enabled) {
                                            tr("Active — morphs only the UI element you interact with")
                                        } else {
                                            tr("Stopped globally — no button or UI element will morph")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 12.sp,
                                        color = if (morphConfig.enabled) subColor else MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Switch(
                                    checked = morphConfig.enabled,
                                    onCheckedChange = { checked ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onUpdateConfig(morphConfig.setGlobalEnabled(checked))
                                    },
                                    modifier = Modifier.testTag("shape_controls_master_switch")
                                )
                            }

                            // Quick Utility Actions: Reset Morphed Shapes + Unblock All
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        ExpressiveShapeCycleRegistry.resetAllToRest()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = themedOutlinedButtonColors(titleColor),
                                    border = themedOutlinedButtonBorder(
                                        if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.30f) else colorful.cyan.copy(alpha = 0.55f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("shape_controls_reset_morphed_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = colorful.cyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Reset Shapes"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (morphConfig.blockedRuleCount > 0) {
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onUpdateConfig(morphConfig.clearAllBlocks())
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = themedOutlinedButtonColors(colorful.emerald),
                                        border = themedOutlinedButtonBorder(colorful.emerald.copy(alpha = 0.65f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("shape_controls_unblock_all_button")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = colorful.emerald, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${tr("Unblock All")} (${morphConfig.blockedRuleCount})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = if (isLiquid && !isLightTone) Color.White else colorful.emerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Block Specific UI Areas / Sections
                    StudioGlassCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorful.violet.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                                    border = BorderStroke(1.dp, colorful.violet.copy(alpha = 0.45f)),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = null,
                                            tint = if (isLiquid && !isLightTone) Color.White else colorful.violet,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Block Specific UI Sections"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = titleColor
                                    )
                                    Text(
                                        text = tr("Turn off any UI area below to stop dynamic shapes across that entire section"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.5.sp,
                                        color = subColor
                                    )
                                }
                            }

                            ExpressiveMorphUiSection.entries.forEach { section ->
                                val isBlocked = morphConfig.isSectionBlocked(section)
                                Surface(
                                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                                    color = if (isBlocked) {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isLiquid && !isLightTone) 0.34f else 0.55f)
                                    } else {
                                        innerTileBg
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                                        else subtleBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateConfig(morphConfig.toggleSectionBlocked(section))
                                        }
                                        .testTag("shape_section_row_${section.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 56.dp)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = tr(section.label),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = titleColor
                                                )
                                                if (isBlocked) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.error
                                                    ) {
                                                        Text(
                                                            text = tr("Blocked"),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = MaterialTheme.colorScheme.onError,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = tr(section.description),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 11.5.sp,
                                                color = subColor,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = !isBlocked,
                                            enabled = morphConfig.enabled,
                                            onCheckedChange = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onUpdateConfig(morphConfig.toggleSectionBlocked(section))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Block Specific Buttons
                    StudioGlassCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colorful.amber.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                                    border = BorderStroke(1.dp, colorful.amber.copy(alpha = 0.45f)),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (isLiquid && !isLightTone) Color.White else colorful.amber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Block Specific Buttons"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = titleColor
                                    )
                                    Text(
                                        text = tr("Tap any button below to block or allow dynamic shape morphing on that button"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.5.sp,
                                        color = subColor
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ExpressiveMorphConfig.CONTROLLABLE_BUTTONS.forEach { entry ->
                                    val isExplicitlyBlocked = morphConfig.isElementExplicitlyBlocked(entry.key)
                                    val isSectionBlocked = morphConfig.isSectionBlocked(entry.section)
                                    val isEffectiveBlocked = !morphConfig.enabled || isExplicitlyBlocked || isSectionBlocked

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = when {
                                            isExplicitlyBlocked && isLiquid && !isLightTone -> MaterialTheme.colorScheme.error.copy(alpha = 0.34f)
                                            isExplicitlyBlocked -> MaterialTheme.colorScheme.errorContainer
                                            isSectionBlocked || !morphConfig.enabled -> innerTileBg.copy(alpha = 0.55f)
                                            else -> innerTileBg
                                        },
                                        border = BorderStroke(
                                            width = if (isExplicitlyBlocked) 1.5.dp else 1.dp,
                                            color = when {
                                                isExplicitlyBlocked -> MaterialTheme.colorScheme.error
                                                isSectionBlocked || !morphConfig.enabled -> subtleBorder
                                                else -> colorful.primary.copy(alpha = 0.42f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 44.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onUpdateConfig(morphConfig.toggleElementBlocked(entry.key))
                                            }
                                            .testTag("shape_block_button_${entry.key}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isEffectiveBlocked) Icons.Default.Lock else Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = when {
                                                    isExplicitlyBlocked -> if (isLiquid && !isLightTone) Color(0xFFFFB4AB) else MaterialTheme.colorScheme.error
                                                    isEffectiveBlocked -> subColor
                                                    else -> if (isLiquid && !isLightTone) Color.White else colorful.primary
                                                },
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = tr(entry.label),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isExplicitlyBlocked) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = when {
                                                    isExplicitlyBlocked && isLiquid && !isLightTone -> Color.White
                                                    isExplicitlyBlocked -> MaterialTheme.colorScheme.onErrorContainer
                                                    else -> titleColor
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.size(6.dp))
                }
            }

            // Floating Rounded Studio Bottom Action Dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = navBarBottom + 12.dp),
                contentAlignment = Alignment.Center
            ) {
                StudioGlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.widthIn(max = 680.dp)
                ) {
                    Box(modifier = Modifier.padding(10.dp)) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismissAnimated()
                            },
                            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                            colors = themedButtonColors(colorful.primary),
                            border = themedButtonBorder(colorful.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("shape_controls_done_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Done"), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
