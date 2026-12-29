package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.getMeshGlowPalette
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.util.InAppUpdaterManager
import com.example.util.UpdateChannel

@Composable
internal fun SettingsValueBadge(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accentColor.copy(alpha = 0.14f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = textColor)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = subTextColor)
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textColor: Color,
    subTextColor: Color,
    switchTestTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = textColor)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = subTextColor)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}

/**
 * TAB 4: ABOUT, UPDATES, DOCUMENTATION & SHORTCUTS
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AboutAndShortcutsContent(
    focusedSection: Int = 0,
    onReplayWorkspaceTutorial: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isLargeText = LocalDensity.current.fontScale >= 1.25f
    var showDocumentationSheet by remember { mutableStateOf(false) }
    var docInitialTab by remember { mutableIntStateOf(0) }
    var showUpdaterDialog by remember { mutableStateOf(false) }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var showInteractiveTutorial by remember { mutableStateOf(false) }

    val activeChannel = remember(showUpdaterDialog) {
        InAppUpdaterManager.getSelectedChannel(context)
    }

    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val currentGlowPresetId = LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(currentGlowPresetId) { getMeshGlowPalette(currentGlowPresetId) }
    val liquidTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val liquidSubTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant
    val liquidPrimaryAccent = if (isLiquid) activeLiquidPalette.primary else MaterialTheme.colorScheme.primary
    val cardBg = com.example.ui.theme.themedSettingsCardColor()
    val cardBorder = com.example.ui.theme.themedSettingsBorderColor()
    val aboutReducedMotion = rememberIsReducedMotionEnabled()
    val aboutSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()

    var showShortcuts by remember { mutableStateOf(false) }

    val shortcutChevronRotation by animateFloatAsState(
        targetValue = if (showShortcuts) 180f else 0f,
        animationSpec = ExpressiveMotion.scaledSpring(0.58f, 820f, aboutSpeedScale, aboutReducedMotion),
        label = "shortcuts_chevron_rotation"
    )

    val heroIdentityCard: @Composable () -> Unit = {
        Surface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
            color = if (isLiquid || isPureWhite) cardBg else MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, if (isLiquid || isPureWhite) liquidPrimaryAccent.copy(alpha = 0.45f) else Color.Transparent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PageWeaverBrandIcon(
                        size = 52.dp,
                        cornerRadius = 16.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = com.example.util.tr("ImposePrint Studio"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isLiquid || isPureWhite) liquidTextColor else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = com.example.util.tr("Multi-Format Imposition & Prepress Engine"),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLiquid || isPureWhite) liquidSubTextColor else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = liquidPrimaryAccent.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, colorful.cyan.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorful.cyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colorful.emerald.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = com.example.util.tr("AI-Generated • Google AI Studio"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorful.emerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colorful.violet.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, colorful.violet.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = com.example.util.tr("100% On-Device"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorful.violet,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = com.example.util.tr("Developed through AI via Google AI Studio from human-provided prompts. Not manually hand-coded; correctness and security are not guaranteed."),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLiquid || isPureWhite) liquidSubTextColor else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    lineHeight = 17.sp
                )
            }
        }
    }

    val updaterCenterCard: @Composable () -> Unit = {
        Surface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val updateTitleBlock: @Composable (Modifier) -> Unit = { titleModifier ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = titleModifier
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorful.emerald.copy(alpha = 0.14f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = colorful.emerald,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = com.example.util.tr("Software Update Center"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = liquidTextColor
                            )
                            Text(
                                text = if (activeChannel == UpdateChannel.BETA) {
                                    com.example.util.tr("Active Channel: Beta / Pre-release")
                                } else {
                                    com.example.util.tr("Active Channel: Stable Build (Default)")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (activeChannel == UpdateChannel.BETA) colorful.amber else colorful.emerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                val checkUpdatesButton: @Composable (Modifier) -> Unit = { btnModifier ->
                    Button(
                        onClick = { showUpdaterDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        border = com.example.ui.theme.themedButtonBorder(colorful.emerald),
                        colors = com.example.ui.theme.themedButtonColors(colorful.emerald),
                        modifier = btnModifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("about_check_updates_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = com.example.util.tr("Check Updates"),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isLargeText) {
                    updateTitleBlock(Modifier.fillMaxWidth())
                    checkUpdatesButton(Modifier.fillMaxWidth())
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        updateTitleBlock(Modifier.weight(1f))
                        checkUpdatesButton(Modifier)
                    }
                }
            }
        }
    }

    val quickLaunchRow: @Composable () -> Unit = {
        if (isLargeText) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickSystemTile(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = com.example.util.tr("User Guide"),
                    subtitle = com.example.util.tr("Manual & Tips"),
                    onClick = {
                        docInitialTab = 0
                        showDocumentationSheet = true
                    },
                    accentColor = colorful.cyan,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    isHorizontal = true,
                    modifier = Modifier.fillMaxWidth()
                )
                QuickSystemTile(
                    icon = Icons.Default.NewReleases,
                    title = com.example.util.tr("What's New"),
                    subtitle = "${InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY} & ${com.example.util.tr("Commits")}",
                    onClick = { showWhatsNewDialog = true },
                    accentColor = colorful.amber,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    isHorizontal = true,
                    modifier = Modifier.fillMaxWidth()
                )
                QuickSystemTile(
                    icon = Icons.Default.Gavel,
                    title = com.example.util.tr("Legal & Security"),
                    subtitle = com.example.util.tr("AI Disclosure & Notices"),
                    onClick = {
                        docInitialTab = 1
                        showDocumentationSheet = true
                    },
                    accentColor = colorful.violet,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    isHorizontal = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickSystemTile(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = com.example.util.tr("User Guide"),
                    subtitle = com.example.util.tr("Manual & Tips"),
                    onClick = {
                        docInitialTab = 0
                        showDocumentationSheet = true
                    },
                    accentColor = colorful.cyan,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    modifier = Modifier.weight(1f)
                )
                QuickSystemTile(
                    icon = Icons.Default.NewReleases,
                    title = com.example.util.tr("What's New"),
                    subtitle = "${InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY} & ${com.example.util.tr("Commits")}",
                    onClick = { showWhatsNewDialog = true },
                    accentColor = colorful.amber,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    modifier = Modifier.weight(1f)
                )
                QuickSystemTile(
                    icon = Icons.Default.Gavel,
                    title = com.example.util.tr("Legal & Security"),
                    subtitle = com.example.util.tr("AI Disclosure & Notices"),
                    onClick = {
                        docInitialTab = 1
                        showDocumentationSheet = true
                    },
                    accentColor = colorful.violet,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    bgColor = cardBg,
                    borderColor = cardBorder,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    val shortcutsCard: @Composable () -> Unit = {
        Surface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showShortcuts = !showShortcuts }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SettingsSectionHeader(
                            icon = Icons.Default.Keyboard,
                            title = com.example.util.tr("Hardware Keyboard Shortcuts"),
                            subtitle = com.example.util.tr("Tablet, Chromebook & desktop keyboard bindings"),
                            accentColor = colorful.magenta,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colorful.magenta.copy(alpha = 0.14f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = com.example.util.tr(if (showShortcuts) "Hide Shortcuts" else "Show All Shortcuts"),
                                tint = colorful.magenta,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(shortcutChevronRotation)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showShortcuts,
                    enter = expressiveSpringExpand(),
                    exit = expressiveSpringShrink()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        HorizontalDivider(color = cardBorder.copy(alpha = 0.6f))
                        val shortcuts = listOf(
                            "Ctrl + Z / Ctrl + Y" to com.example.util.tr("Undo / Redo Workspace Change"),
                            "Ctrl + P / Ctrl + E" to com.example.util.tr("Export & Print Imposed PDF"),
                            "Ctrl + F" to com.example.util.tr("Search & Jump to Page"),
                            "Ctrl + A" to com.example.util.tr("Select All Pages in Batch Mode"),
                            "R / L" to com.example.util.tr("Rotate Selected Pages +90° / -90°"),
                            "Delete / Backspace" to com.example.util.tr("Remove Selected Pages"),
                            "Ctrl + ," to com.example.util.tr("Open Studio Settings")
                        )
                        shortcuts.forEach { (keys, action) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(action, style = MaterialTheme.typography.bodySmall, color = liquidTextColor, modifier = Modifier.weight(1f).padding(end = 8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colorful.magenta.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = keys,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = colorful.magenta,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val interactiveTutorialCard: @Composable () -> Unit = {
        Surface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val tutorialTitleBlock: @Composable (Modifier) -> Unit = { titleModifier ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = titleModifier
                    ) {
                        WeaveyAvatar(
                            mood = WeaveyMood.HELLO,
                            size = 48.dp,
                            interactive = false
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = com.example.util.tr("Interactive Guide with Impo"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = liquidTextColor
                            )
                            Text(
                                text = com.example.util.tr("Replay the 8-step app guide with Impo or run the live Sample workspace tour"),
                                style = MaterialTheme.typography.bodySmall,
                                color = liquidSubTextColor
                            )
                        }
                    }
                }

                val replayTutorialButton: @Composable (Modifier) -> Unit = { btnModifier ->
                    Button(
                        onClick = { showInteractiveTutorial = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        border = com.example.ui.theme.themedButtonBorder(colorful.violet),
                        colors = com.example.ui.theme.themedButtonColors(colorful.violet),
                        modifier = btnModifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("about_replay_tutorial_button")
                    ) {
                        Text(
                            text = com.example.util.tr("Replay App Guide"),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val replayWorkspaceButton: @Composable (Modifier) -> Unit = { btnModifier ->
                    OutlinedButton(
                        onClick = { onReplayWorkspaceTutorial?.invoke() },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        border = BorderStroke(1.2.dp, colorful.emerald),
                        modifier = btnModifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("about_replay_workspace_tour_button")
                    ) {
                        Text(
                            text = com.example.util.tr("Workspace Tour (Sample)"),
                            fontWeight = FontWeight.Bold,
                            color = colorful.emerald,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                tutorialTitleBlock(Modifier.fillMaxWidth())
                if (isLargeText || onReplayWorkspaceTutorial == null) {
                    replayTutorialButton(Modifier.fillMaxWidth())
                    if (onReplayWorkspaceTutorial != null) {
                        replayWorkspaceButton(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        replayTutorialButton(Modifier.weight(1f))
                        replayWorkspaceButton(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideAbout = maxWidth >= 560.dp
        when (focusedSection) {
            1 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        heroIdentityCard()
                        updaterCenterCard()
                    }
                }
            }
            2 -> {
                if (isWideAbout) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            heroIdentityCard()
                            interactiveTutorialCard()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            quickLaunchRow()
                            shortcutsCard()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            heroIdentityCard()
                            interactiveTutorialCard()
                            quickLaunchRow()
                            shortcutsCard()
                        }
                    }
                }
            }
            else -> {
                if (isWideAbout) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            heroIdentityCard()
                            updaterCenterCard()
                            interactiveTutorialCard()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            quickLaunchRow()
                            shortcutsCard()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            heroIdentityCard()
                            updaterCenterCard()
                            interactiveTutorialCard()
                            quickLaunchRow()
                            shortcutsCard()
                        }
                    }
                }
            }
        }
    }

    if (showDocumentationSheet) {
        AppDocumentationDialog(
            initialTab = docInitialTab,
            onDismiss = { showDocumentationSheet = false }
        )
    }

    if (showUpdaterDialog) {
        InAppUpdateDialog(
            onDismiss = { showUpdaterDialog = false }
        )
    }

    if (showWhatsNewDialog) {
        WhatsNewDialog(
            onDismiss = { showWhatsNewDialog = false }
        )
    }

    if (showInteractiveTutorial) {
        OnboardingTutorialDialog(
            isFirstBoot = false,
            useInlineOverlay = false,
            onLoadSampleAndFinish = if (onReplayWorkspaceTutorial != null) {
                {
                    showInteractiveTutorial = false
                    onReplayWorkspaceTutorial.invoke()
                }
            } else null,
            onDismiss = { showInteractiveTutorial = false }
        )
    }
}

@Composable
internal fun QuickSystemTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color,
    bgColor: Color,
    borderColor: Color,
    isHorizontal: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tileInteraction = remember { MutableInteractionSource() }
    val isPressed by tileInteraction.collectIsPressedAsState()
    val tileScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "quick_system_tile_scale"
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .scale(tileScale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = tileInteraction,
                indication = ripple(),
                onClick = onClick
            )
    ) {
        if (isHorizontal) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(20.dp))
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(19.dp))
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subTextColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
