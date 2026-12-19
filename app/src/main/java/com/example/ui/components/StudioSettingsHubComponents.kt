package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SheetConfig
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveStaggeredReveal
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalStudioAdaptiveMetrics
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.getMeshGlowPalette
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberAnimationSpeedScale
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedSettingsBorderColor
import com.example.ui.theme.themedSettingsCardColor
import com.example.ui.theme.themedSettingsSubCardColor
import com.example.util.InAppUpdaterManager
import com.example.util.tr

/**
 * Descriptor for a vibrant top-level Settings Group (e.g. Customisation, General, Imposition & Prepress).
 */
data class StudioSettingsGroupSummary(
    val groupId: String,
    val title: String,
    val shortPillLabel: String,
    val shortInfo: String,
    val sectionLabel: String,
    val icon: ImageVector,
    val accent: Color,
    val secondaryAccent: Color,
    val itemCount: Int
)

/**
 * Descriptor for an individual focused setting entry inside a Settings Group.
 */
data class StudioSettingsCategorySummary(
    val index: Int,
    val title: String,
    val currentSummary: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val secondaryAccent: Color = accent,
    val groupId: String = "appearance",
    val groupTitle: String = "Appearance",
    val searchKeywords: String = "",
    val showLiveSchematicBadge: Boolean = false
)

/**
 * Editorial Settings Header matching the clean large-title hierarchy:
 * Circular back button above a crisp display title, with safe status-bar insets.
 */
@Composable
fun VibrantSettingsEditorialHeader(
    title: String,
    subtitle: String? = null,
    onNavigateBack: () -> Unit,
    navigationContentDescription: String = tr("Back"),
    navigationTestTag: String = "settings_close_button",
    trailingAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val adaptiveMetrics = LocalStudioAdaptiveMetrics.current
    val isCompactHeight = adaptiveMetrics.isCompactHeight
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val backBtnBg = themedSettingsSubCardColor()
    val backBtnBorder = if (isLiquid) {
        BorderStroke(1.dp, specularRim)
    } else {
        BorderStroke(1.dp, themedSettingsBorderColor())
    }

    if (isCompactHeight) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onNavigateBack,
                shape = CircleShape,
                color = backBtnBg,
                border = backBtnBorder,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .testTag(navigationTestTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = navigationContentDescription,
                        tint = titleColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        lineHeight = 23.sp,
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Medium,
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingAction != null) {
                trailingAction()
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onNavigateBack,
                    shape = CircleShape,
                    color = backBtnBg,
                    border = backBtnBorder,
                    modifier = Modifier
                        .size(44.dp)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag(navigationTestTag)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = navigationContentDescription,
                            tint = titleColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                if (trailingAction != null) {
                    trailingAction()
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.Medium,
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Main Studio Settings Hub:
 * - Stacked STUDIO SETTINGS header card (Overview row + seamlessly integrated Search row)
 * - Vibrant horizontal pill strip ("All" + each group)
 * - When "All" is selected: crisp, vibrant grouped category cards (tap any group to open its sub-tabs!)
 * - When a specific group pill is tapped OR while searching: shows those vibrant sub-tabs directly in place!
 * - Strictly respects theme boundaries: frosted glass ONLY in Liquid Glass mode, 100% opaque tonal surfaces elsewhere.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioSettingsCategoryListView(
    groups: List<StudioSettingsGroupSummary>,
    categories: List<StudioSettingsCategorySummary>,
    selectedIndex: Int? = null,
    onSelectGroup: (String) -> Unit,
    onSelectCategory: (Int) -> Unit,
    previewSheetConfig: SheetConfig = SheetConfig(),
    activeThemeName: String = "Material Expressive",
    storageSummary: String = "",
    overviewTargetGroupId: String = "appearance",
    modifier: Modifier = Modifier
) {
    val adaptiveMetrics = LocalStudioAdaptiveMetrics.current
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isDarkSurface = (isLiquid && !isLightTone) || MaterialTheme.colorScheme.surface.luminance() < 0.45f
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupFilter by remember { mutableStateOf<String?>(null) }

    val liquidPreset = LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(liquidPreset) { getMeshGlowPalette(liquidPreset) }

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val sectionLabelColor = when {
        isLiquid && !isLightTone -> Color(0xFF93C5FD)
        isDarkSurface -> MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
        else -> MaterialTheme.colorScheme.primary.ensureWcagContrastOver(
            MaterialTheme.colorScheme.background,
            ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
    }

    val rowCardBg = themedSettingsCardColor()
    val rowBorderColor = themedSettingsBorderColor()
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()

    val activeFilterAccent = if (isLiquid) activeLiquidPalette.primary else MaterialTheme.colorScheme.primary
    val activeFilterSecondary = if (isLiquid) activeLiquidPalette.secondary else MaterialTheme.colorScheme.tertiary

    val groupedTopLevel = remember(groups) {
        val map = LinkedHashMap<String, MutableList<StudioSettingsGroupSummary>>()
        groups.forEach { g ->
            map.getOrPut(g.sectionLabel) { mutableListOf() }.add(g)
        }
        map.entries.toList()
    }

    val filteredSubItems = remember(categories, searchQuery, selectedGroupFilter) {
        val q = searchQuery.trim()
        when {
            q.isNotBlank() -> categories.filter { item ->
                item.title.contains(q, ignoreCase = true) ||
                    item.currentSummary.contains(q, ignoreCase = true) ||
                    item.subtitle.contains(q, ignoreCase = true) ||
                    item.groupTitle.contains(q, ignoreCase = true) ||
                    item.searchKeywords.contains(q, ignoreCase = true)
            }
            selectedGroupFilter != null -> categories.filter { it.groupId == selectedGroupFilter }
            else -> emptyList()
        }
    }

    val groupedFilteredSubItems = remember(filteredSubItems) {
        val map = LinkedHashMap<String, MutableList<StudioSettingsCategorySummary>>()
        filteredSubItems.forEach { item ->
            map.getOrPut(item.groupTitle) { mutableListOf() }.add(item)
        }
        map.entries.toList()
    }

    ProvideClampedFontScale(maxScale = 1.18f) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .testTag("studio_settings_category_list")
        ) {
            val useTwoColumnGridByPaneWidth = maxWidth >= 520.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (useTwoColumnGridByPaneWidth) 14.dp else 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (adaptiveMetrics.supportsSplitPane) 980.dp else 720.dp),
                    verticalArrangement = Arrangement.spacedBy(if (adaptiveMetrics.isCompactHeight) 8.dp else 12.dp)
                ) {
                // 1. Top Stacked "STUDIO SETTINGS" Card (Studio Overview + Attached Search Bar)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = tr("STUDIO SETTINGS"),
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                        color = sectionLabelColor,
                        modifier = Modifier.padding(start = 10.dp, bottom = 5.dp)
                    )

                    // Top segment: Studio Overview row
                    val overviewShape = RoundedCornerShape(
                        topStart = 22.dp,
                        topEnd = 22.dp,
                        bottomStart = 6.dp,
                        bottomEnd = 6.dp
                    )
                    val overviewInteraction = remember { MutableInteractionSource() }
                    val overviewSubtitle = buildString {
                        append(activeThemeName)
                        append(" • ")
                        append(InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY)
                        if (storageSummary.isNotBlank()) {
                            append(" • ")
                            append(storageSummary)
                        }
                    }

                    val isM3BlurHub = !isLiquid && LocalMaterialBlurEnabled.current
                    Surface(
                        shape = overviewShape,
                        color = rowCardBg,
                        border = if (isLiquid || isM3BlurHub) BorderStroke(1.dp, specularRim) else BorderStroke(1.dp, rowBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileSpringPress(overviewInteraction, pressedScale = 0.985f)
                            .clip(overviewShape)
                            .then(
                                when {
                                    isLiquid -> Modifier.liquidFrostedPanel(cornerRadius = 22.dp, isButton = false)
                                    isM3BlurHub -> Modifier.android16BackdropBlur(
                                        cornerRadius = 22.dp,
                                        shape = overviewShape,
                                        useBackgroundOnly = true
                                    )
                                    else -> Modifier
                                }
                            )
                            .clickable(
                                interactionSource = overviewInteraction,
                                indication = androidx.compose.material3.ripple(bounded = true)
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectGroup(overviewTargetGroupId)
                            }
                            .testTag("settings_studio_hero_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 64.dp)
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            VibrantSettingsIconBadge(
                                icon = Icons.Default.Settings,
                                accent = Color(0xFF38BDF8),
                                secondaryAccent = Color(0xFF6366F1),
                                isDarkSurface = isDarkSurface,
                                isLiquid = isLiquid,
                                isLightTone = isLightTone
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = tr("Studio Settings"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = overviewSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = subColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = tr("Open"),
                                tint = subColor.copy(alpha = 0.65f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Bottom segment: Seamlessly attached Search row
                    val searchShape = RoundedCornerShape(
                        topStart = 6.dp,
                        topEnd = 6.dp,
                        bottomStart = 22.dp,
                        bottomEnd = 22.dp
                    )
                    Surface(
                        shape = searchShape,
                        color = rowCardBg,
                        border = if (isLiquid || isM3BlurHub) BorderStroke(1.dp, specularRim) else BorderStroke(1.dp, rowBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 54.dp)
                            .clip(searchShape)
                            .then(
                                when {
                                    isLiquid -> Modifier.liquidFrostedPanel(cornerRadius = 22.dp, isButton = false)
                                    isM3BlurHub -> Modifier.android16BackdropBlur(
                                        cornerRadius = 22.dp,
                                        shape = searchShape,
                                        useBackgroundOnly = true
                                    )
                                    else -> Modifier
                                }
                            )
                            .testTag("settings_hub_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            VibrantSettingsIconBadge(
                                icon = Icons.Default.Search,
                                accent = Color(0xFF22D3EE),
                                secondaryAccent = Color(0xFF3B82F6),
                                isDarkSurface = isDarkSurface,
                                isLiquid = isLiquid,
                                isLightTone = isLightTone,
                                sizeDp = 36
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = tr("Search themes, margins, language, backup…"),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                        color = subColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        color = titleColor,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(activeFilterAccent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Clear search"),
                                        tint = subColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Vibrant Pill Filter Strip ("All" | "Appearance" | "General" | "Imposition" | "System" | "About")
                if (searchQuery.isBlank() && groups.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 2.dp)
                            .testTag("settings_hub_group_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VibrantPillChip(
                            label = tr("All"),
                            selected = selectedGroupFilter == null,
                            accent = activeFilterAccent,
                            secondaryAccent = activeFilterSecondary,
                            isDarkSurface = isDarkSurface,
                            isLiquid = isLiquid,
                            isLightTone = isLightTone,
                            borderColor = rowBorderColor,
                            textColor = titleColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedGroupFilter = null
                            },
                            modifier = Modifier.testTag("settings_group_filter_all")
                        )
                        groups.forEach { grp ->
                            val isSelected = selectedGroupFilter == grp.groupId
                            VibrantPillChip(
                                label = tr(grp.shortPillLabel),
                                selected = isSelected,
                                accent = grp.accent,
                                secondaryAccent = grp.secondaryAccent,
                                isDarkSurface = isDarkSurface,
                                isLiquid = isLiquid,
                                isLightTone = isLightTone,
                                borderColor = rowBorderColor,
                                textColor = titleColor,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedGroupFilter = if (isSelected) null else grp.groupId
                                },
                                modifier = Modifier.testTag("settings_group_filter_${grp.groupId}")
                            )
                        }
                    }
                }

                // 3. Body: Smooth AnimatedContent switching between Grouped Main Categories and Filtered Sub-Tabs
                val bodyViewKey = when {
                    searchQuery.isNotBlank() -> "search"
                    selectedGroupFilter != null -> "filter_$selectedGroupFilter"
                    else -> "all_groups"
                }
                AnimatedContent(
                    targetState = bodyViewKey,
                    transitionSpec = {
                        if (reducedMotion || speedScale <= 0f) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(ExpressiveMotion.scaledTween(180, speedScale, false)) +
                                slideInVertically(ExpressiveMotion.scaledSpring(0.68f, 480f, speedScale, false)) { it / 14 } +
                                scaleIn(initialScale = 0.98f, animationSpec = ExpressiveMotion.scaledSpring(0.68f, 480f, speedScale, false))) togetherWith
                                fadeOut(ExpressiveMotion.scaledTween(120, speedScale, false))
                        }
                    },
                    label = "settings_hub_filter_transition"
                ) { activeView ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (activeView != "all_groups") {
                            if (groupedFilteredSubItems.isEmpty()) {
                                val isM3BlurEmpty = !isLiquid && LocalMaterialBlurEnabled.current
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = rowCardBg,
                                    border = if (isLiquid || isM3BlurEmpty) BorderStroke(1.dp, specularRim) else BorderStroke(1.dp, rowBorderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .then(
                                            if (isLiquid || isM3BlurEmpty) {
                                                Modifier.android16BackdropBlur(
                                                    cornerRadius = 22.dp,
                                                    useBackgroundOnly = true
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = tr("No matching settings"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        Text(
                                            text = tr("Try searching for theme, animations, infographic, text scale, margins, language or backup."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subColor
                                        )
                                    }
                                }
                            } else {
                                groupedFilteredSubItems.forEach { (groupTitle, itemsInGroup) ->
                                    VibrantSettingsSectionStack(
                                        sectionHeader = groupTitle,
                                        sectionLabelColor = sectionLabelColor,
                                        items = itemsInGroup,
                                        selectedIndex = selectedIndex,
                                        previewSheetConfig = previewSheetConfig,
                                        rowCardBg = rowCardBg,
                                        rowBorderColor = rowBorderColor,
                                        titleColor = titleColor,
                                        subColor = subColor,
                                        isDarkSurface = isDarkSurface,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        specularRim = specularRim,
                                        onSelectItem = { item ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectCategory(item.index)
                                        }
                                    )
                                }
                            }
                        } else {
                            // Clean Grouped Top-Level Category Cards (2-column grid on landscape/tablet)
                            var staggerIndex = 0
                            val useTwoColumnGrid = useTwoColumnGridByPaneWidth
                            groupedTopLevel.forEach { (sectionLabel, groupsInSection) ->
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(if (useTwoColumnGrid) 8.dp else 2.dp)
                                ) {
                                    Text(
                                        text = tr(sectionLabel).uppercase(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.9.sp,
                                        color = sectionLabelColor,
                                        modifier = Modifier.padding(start = 10.dp, top = 2.dp, bottom = 5.dp)
                                    )

                                    if (useTwoColumnGrid) {
                                        groupsInSection.chunked(2).forEach { rowGroups ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                rowGroups.forEach { grp ->
                                                    val rowDelay = (staggerIndex++ * 24).coerceAtMost(140)
                                                    val itemShape = RoundedCornerShape(18.dp)
                                                    val interaction = remember { MutableInteractionSource() }
                                                    val isGroupSelected = selectedIndex != null && categories.any {
                                                        it.index == selectedIndex && it.groupId == grp.groupId
                                                    }
                                                    val isM3BlurGroup = !isLiquid && LocalMaterialBlurEnabled.current
                                                    val rowBorder = when {
                                                        isGroupSelected -> BorderStroke(1.5.dp, grp.accent)
                                                        isLiquid || isM3BlurGroup -> BorderStroke(1.dp, specularRim)
                                                        else -> BorderStroke(1.dp, rowBorderColor)
                                                    }
                                                    val pillFg = (if (isDarkSurface) grp.accent else grp.secondaryAccent)
                                                        .ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)

                                                    Box(modifier = Modifier.weight(1f)) {
                                                        ExpressiveStaggeredReveal(
                                                            delayMillis = rowDelay,
                                                            initialOffsetYDp = 10f
                                                        ) {
                                                            Surface(
                                                                shape = itemShape,
                                                                color = rowCardBg,
                                                                border = rowBorder,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .tactileSpringPress(interaction, pressedScale = 0.985f)
                                                                    .clip(itemShape)
                                                                    .then(
                                                                        if (isLiquid || isM3BlurGroup) {
                                                                            Modifier.android16BackdropBlur(
                                                                                cornerRadius = 18.dp,
                                                                                shape = itemShape,
                                                                                useBackgroundOnly = true
                                                                            )
                                                                        } else {
                                                                            Modifier
                                                                        }
                                                                    )
                                                                    .clickable(
                                                                        interactionSource = interaction,
                                                                        indication = androidx.compose.material3.ripple(bounded = true)
                                                                    ) {
                                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                        onSelectGroup(grp.groupId)
                                                                    }
                                                                    .testTag("settings_group_card_${grp.groupId}")
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .defaultMinSize(minHeight = 58.dp)
                                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                                ) {
                                                                    VibrantSettingsIconBadge(
                                                                        icon = grp.icon,
                                                                        accent = grp.accent,
                                                                        secondaryAccent = grp.secondaryAccent,
                                                                        isDarkSurface = isDarkSurface,
                                                                        isLiquid = isLiquid,
                                                                        isLightTone = isLightTone,
                                                                        sizeDp = 36
                                                                    )
                                                                    Column(
                                                                        modifier = Modifier.weight(1f),
                                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = tr(grp.title),
                                                                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = titleColor,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                        Text(
                                                                            text = grp.shortInfo,
                                                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                                                            fontWeight = FontWeight.Medium,
                                                                            color = subColor,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                    }
                                                                    Surface(
                                                                        shape = CircleShape,
                                                                        color = grp.accent.copy(alpha = if (isDarkSurface) 0.16f else 0.12f)
                                                                    ) {
                                                                        Text(
                                                                            text = "${grp.itemCount}",
                                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = pillFg,
                                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                if (rowGroups.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    } else {
                                        groupsInSection.forEachIndexed { idx, grp ->
                                            val rowDelay = (staggerIndex++ * 28).coerceAtMost(160)
                                            val itemShape = segmentedRowShape(idx, groupsInSection.size)
                                            val interaction = remember { MutableInteractionSource() }
                                            val isGroupSelected = selectedIndex != null && categories.any {
                                                it.index == selectedIndex && it.groupId == grp.groupId
                                            }
                                            val isM3BlurGroup = !isLiquid && LocalMaterialBlurEnabled.current
                                            val rowBorder = when {
                                                isGroupSelected -> BorderStroke(1.5.dp, grp.accent)
                                                isLiquid || isM3BlurGroup -> BorderStroke(1.dp, specularRim)
                                                else -> BorderStroke(1.dp, rowBorderColor)
                                            }
                                            val pillFg = (if (isDarkSurface) grp.accent else grp.secondaryAccent)
                                                .ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)

                                            ExpressiveStaggeredReveal(
                                                delayMillis = rowDelay,
                                                initialOffsetYDp = 12f
                                            ) {
                                                Surface(
                                                    shape = itemShape,
                                                    color = rowCardBg,
                                                    border = rowBorder,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .tactileSpringPress(interaction, pressedScale = 0.985f)
                                                        .clip(itemShape)
                                                        .then(
                                                            if (isLiquid || isM3BlurGroup) {
                                                                Modifier.android16BackdropBlur(
                                                                    cornerRadius = 20.dp,
                                                                    shape = itemShape,
                                                                    useBackgroundOnly = true
                                                                )
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                        .clickable(
                                                            interactionSource = interaction,
                                                            indication = androidx.compose.material3.ripple(bounded = true)
                                                        ) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSelectGroup(grp.groupId)
                                                        }
                                                        .testTag("settings_group_card_${grp.groupId}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = 64.dp)
                                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                                                    ) {
                                                        VibrantSettingsIconBadge(
                                                            icon = grp.icon,
                                                            accent = grp.accent,
                                                            secondaryAccent = grp.secondaryAccent,
                                                            isDarkSurface = isDarkSurface,
                                                            isLiquid = isLiquid,
                                                            isLightTone = isLightTone
                                                        )
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Text(
                                                                text = tr(grp.title),
                                                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                                                                fontWeight = FontWeight.Bold,
                                                                color = titleColor,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = grp.shortInfo,
                                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                                                fontWeight = FontWeight.Medium,
                                                                color = subColor,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = grp.accent.copy(alpha = if (isDarkSurface) 0.16f else 0.12f)
                                                        ) {
                                                            Text(
                                                                text = "${grp.itemCount}",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                                fontWeight = FontWeight.Bold,
                                                                color = pillFg,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                            contentDescription = tr("Open"),
                                                            tint = subColor.copy(alpha = 0.65f),
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(navBarBottom + 16.dp))
                }
            }
        }
    }
}

/**
 * Dedicated Sub-Hub list shown when the user enters a grouped category (e.g. Customisation & Appearance ->
 * Themes & Liquid Glow, Background Infographics, Toolbars & Text Scale, Palette Gallery, Custom Theme Builder).
 * Uses the exact same vibrant segmented list aesthetic with short, scannable summaries.
 */
@Composable
fun StudioSettingsGroupSubHubView(
    groupTitle: String,
    items: List<StudioSettingsCategorySummary>,
    selectedIndex: Int? = null,
    previewSheetConfig: SheetConfig = SheetConfig(),
    onSelectCategory: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptiveMetrics = LocalStudioAdaptiveMetrics.current
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isDarkSurface = (isLiquid && !isLightTone) || MaterialTheme.colorScheme.surface.luminance() < 0.45f
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val sectionLabelColor = when {
        isLiquid && !isLightTone -> Color(0xFF93C5FD)
        isDarkSurface -> MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
        else -> MaterialTheme.colorScheme.primary.ensureWcagContrastOver(
            MaterialTheme.colorScheme.background,
            ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
    }
    val rowCardBg = themedSettingsCardColor()
    val rowBorderColor = themedSettingsBorderColor()

    ProvideClampedFontScale(maxScale = 1.18f) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag("studio_settings_group_subhub"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (adaptiveMetrics.supportsSplitPane) 980.dp else 720.dp),
                verticalArrangement = Arrangement.spacedBy(if (adaptiveMetrics.isCompactHeight) 8.dp else 12.dp)
            ) {
                VibrantSettingsSectionStack(
                    sectionHeader = groupTitle,
                    sectionLabelColor = sectionLabelColor,
                    items = items,
                    selectedIndex = selectedIndex,
                    previewSheetConfig = previewSheetConfig,
                    rowCardBg = rowCardBg,
                    rowBorderColor = rowBorderColor,
                    titleColor = titleColor,
                    subColor = subColor,
                    isDarkSurface = isDarkSurface,
                    isLiquid = isLiquid,
                    isLightTone = isLightTone,
                    specularRim = specularRim,
                    onSelectItem = { item ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectCategory(item.index)
                    }
                )
                Spacer(modifier = Modifier.height(navBarBottom + 16.dp))
            }
        }
    }
}

@Composable
private fun VibrantSettingsSectionStack(
    sectionHeader: String,
    sectionLabelColor: Color,
    items: List<StudioSettingsCategorySummary>,
    selectedIndex: Int?,
    previewSheetConfig: SheetConfig,
    rowCardBg: Color,
    rowBorderColor: Color,
    titleColor: Color,
    subColor: Color,
    isDarkSurface: Boolean,
    isLiquid: Boolean,
    isLightTone: Boolean,
    specularRim: Brush,
    onSelectItem: (StudioSettingsCategorySummary) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = tr(sectionHeader).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.9.sp,
            color = sectionLabelColor,
            modifier = Modifier.padding(start = 10.dp, top = 2.dp, bottom = 5.dp)
        )

        val adaptiveMetrics = LocalStudioAdaptiveMetrics.current
        if (adaptiveMetrics.supportsSplitPane) {
            val itemShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.chunked(2).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEachIndexed { colIdx, item ->
                            val idx = rowIdx * 2 + colIdx
                            val isSelected = selectedIndex == item.index
                            val interaction = remember { MutableInteractionSource() }
                            val isM3BlurRow = !isLiquid && LocalMaterialBlurEnabled.current
                            val containerBg = when {
                                isSelected && !isLiquid -> MaterialTheme.colorScheme.secondaryContainer
                                else -> rowCardBg
                            }
                            val rowBorder = when {
                                isSelected -> BorderStroke(1.5.dp, item.accent)
                                isLiquid || isM3BlurRow -> BorderStroke(1.dp, specularRim)
                                else -> BorderStroke(1.dp, rowBorderColor)
                            }
                            val readableAccent = item.accent.ensureWcagContrastOver(containerBg, ContrastEngine.WCAG_UI_COMPONENT_AA)
                            val readableSecondary = item.secondaryAccent.ensureWcagContrastOver(containerBg, ContrastEngine.WCAG_UI_COMPONENT_AA)

                            Box(modifier = Modifier.weight(1f)) {
                                ExpressiveStaggeredReveal(
                                    delayMillis = (idx * 22).coerceAtMost(120),
                                    initialOffsetYDp = 10f
                                ) {
                                    Surface(
                                        shape = itemShape,
                                        color = containerBg,
                                        border = rowBorder,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tactileSpringPress(interaction, pressedScale = 0.985f)
                                            .clip(itemShape)
                                            .then(
                                                if (!isSelected && (isLiquid || isM3BlurRow)) {
                                                    Modifier.android16BackdropBlur(
                                                        cornerRadius = 18.dp,
                                                        shape = itemShape,
                                                        useBackgroundOnly = true
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable(
                                                interactionSource = interaction,
                                                indication = androidx.compose.material3.ripple(bounded = true)
                                            ) { onSelectItem(item) }
                                            .testTag("settings_list_item_${item.index}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = if (adaptiveMetrics.isCompactHeight) 56.dp else 62.dp)
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                                        ) {
                                            if (item.showLiveSchematicBadge) {
                                                Surface(
                                                    shape = RoundedCornerShape(13.dp),
                                                    color = readableAccent.copy(alpha = if (isDarkSurface) 0.18f else 0.15f),
                                                    border = BorderStroke(1.dp, readableAccent.copy(alpha = if (isDarkSurface) 0.45f else 0.35f)),
                                                    modifier = Modifier.size(38.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        CompactLiveSchematicThumbnail(
                                                            config = previewSheetConfig,
                                                            width = 28.dp,
                                                            height = 19.dp
                                                        )
                                                    }
                                                }
                                            } else {
                                                VibrantSettingsIconBadge(
                                                    icon = item.icon,
                                                    accent = readableAccent,
                                                    secondaryAccent = readableSecondary,
                                                    isDarkSurface = isDarkSurface,
                                                    isLiquid = isLiquid,
                                                    isLightTone = isLightTone,
                                                    sizeDp = 38
                                                )
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = tr(item.title),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = titleColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.currentSummary,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                                    fontWeight = FontWeight.Medium,
                                                    color = subColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = tr("Open"),
                                                tint = subColor.copy(alpha = 0.78f),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            items.forEachIndexed { idx, item ->
                val isSelected = selectedIndex == item.index
                val interaction = remember { MutableInteractionSource() }
                val itemShape = segmentedRowShape(idx, items.size)
                val isM3BlurRow = !isLiquid && LocalMaterialBlurEnabled.current
                val containerBg = when {
                    isSelected && !isLiquid -> MaterialTheme.colorScheme.secondaryContainer
                    else -> rowCardBg
                }
                val rowBorder = when {
                    isSelected -> BorderStroke(1.5.dp, item.accent)
                    isLiquid || isM3BlurRow -> BorderStroke(1.dp, specularRim)
                    else -> BorderStroke(1.dp, rowBorderColor)
                }
                val readableAccent = item.accent.ensureWcagContrastOver(containerBg, ContrastEngine.WCAG_UI_COMPONENT_AA)
                val readableSecondary = item.secondaryAccent.ensureWcagContrastOver(containerBg, ContrastEngine.WCAG_UI_COMPONENT_AA)

                ExpressiveStaggeredReveal(
                    delayMillis = (idx * 26).coerceAtMost(140),
                    initialOffsetYDp = 11f
                ) {
                    Surface(
                        shape = itemShape,
                        color = containerBg,
                        border = rowBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileSpringPress(interaction, pressedScale = 0.985f)
                            .clip(itemShape)
                            .then(
                                if (!isSelected && (isLiquid || isM3BlurRow)) {
                                    Modifier.android16BackdropBlur(
                                        cornerRadius = 20.dp,
                                        shape = itemShape,
                                        useBackgroundOnly = true
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = androidx.compose.material3.ripple(bounded = true)
                            ) { onSelectItem(item) }
                            .testTag("settings_list_item_${item.index}")
                    ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 62.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        if (item.showLiveSchematicBadge) {
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = readableAccent.copy(alpha = if (isDarkSurface) 0.18f else 0.15f),
                                border = BorderStroke(1.dp, readableAccent.copy(alpha = if (isDarkSurface) 0.45f else 0.35f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CompactLiveSchematicThumbnail(
                                        config = previewSheetConfig,
                                        width = 29.dp,
                                        height = 20.dp
                                    )
                                }
                            }
                        } else {
                            VibrantSettingsIconBadge(
                                icon = item.icon,
                                accent = readableAccent,
                                secondaryAccent = readableSecondary,
                                isDarkSurface = isDarkSurface,
                                isLiquid = isLiquid,
                                isLightTone = isLightTone
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = tr(item.title),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.currentSummary,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                fontWeight = FontWeight.Medium,
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = tr("Open"),
                            tint = subColor.copy(alpha = 0.78f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                }
            }
        }
    }
}

/**
 * Vibrant multi-tone icon emblem matching the expressive reference aesthetic:
 * Soft luminous gradient halo in Dark/Liquid modes and vivid saturated gradient tile in Light modes.
 */
@Composable
private fun VibrantSettingsIconBadge(
    icon: ImageVector,
    accent: Color,
    secondaryAccent: Color,
    isDarkSurface: Boolean,
    isLiquid: Boolean,
    isLightTone: Boolean,
    sizeDp: Int = 40
) {
    val badgeShape = RoundedCornerShape(13.dp)
    val bgBrush = if (isDarkSurface && !(isLiquid && isLightTone)) {
        Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = 0.24f),
                secondaryAccent.copy(alpha = 0.16f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = 0.20f),
                secondaryAccent.copy(alpha = 0.14f)
            )
        )
    }
    val iconTint = if (isDarkSurface && !(isLiquid && isLightTone)) {
        accent
    } else {
        secondaryAccent
    }
    val borderColor = accent.copy(alpha = if (isDarkSurface) 0.42f else 0.30f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(badgeShape)
            .background(bgBrush, badgeShape)
            .clip(badgeShape)
    ) {
        Surface(
            shape = badgeShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size((sizeDp * 0.54f).dp)
                )
            }
        }
    }
}

@Composable
private fun VibrantPillChip(
    label: String,
    selected: Boolean,
    accent: Color,
    secondaryAccent: Color,
    isDarkSurface: Boolean,
    isLiquid: Boolean,
    isLightTone: Boolean,
    borderColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val selectedTextColor = accent.bestContrastingForeground()

    val isM3BlurChip = !isLiquid && LocalMaterialBlurEnabled.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .tactileSpringPress(interaction, pressedScale = 0.96f)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.background(
                        Brush.horizontalGradient(listOf(accent, secondaryAccent)),
                        CircleShape
                    )
                } else {
                    Modifier
                        .then(
                            if (isLiquid || isM3BlurChip) {
                                Modifier.android16BackdropBlur(
                                    cornerRadius = 18.dp,
                                    shape = CircleShape,
                                    useBackgroundOnly = true,
                                    isButton = true
                                )
                            } else {
                                Modifier
                            }
                        )
                        .background(
                            themedSettingsSubCardColor(),
                            CircleShape
                        )
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = if (selected) null else BorderStroke(1.dp, borderColor),
            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (selected) selectedTextColor else textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun segmentedRowShape(index: Int, total: Int): RoundedCornerShape {
    return when {
        total <= 1 -> RoundedCornerShape(22.dp)
        index == 0 -> RoundedCornerShape(
            topStart = 22.dp,
            topEnd = 22.dp,
            bottomStart = 6.dp,
            bottomEnd = 6.dp
        )
        index == total - 1 -> RoundedCornerShape(
            topStart = 6.dp,
            topEnd = 6.dp,
            bottomStart = 22.dp,
            bottomEnd = 22.dp
        )
        else -> RoundedCornerShape(6.dp)
    }
}
