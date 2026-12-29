package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.BarCustomizerScope
import com.example.model.HomeBarItem
import com.example.model.UserPreferences
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.ui.theme.themedSettingsSubCardColor
import com.example.util.LocaleHelper
import com.example.util.LocalAppLanguageTag
import com.example.util.tr

private enum class CustomizerTab(val label: String) {
    TOP_BAR("Top Bar"),
    BOTTOM_BAR("Bottom Bar"),
    ALL_OPTIONS("Catalog")
}

data class CustomizableBarItemInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val icon: ImageVector,
    val isTopAllowed: Boolean = true,
    val isBottomAllowed: Boolean = true
)

/**
 * Home Screen Top Bar & Bottom Navigation customizer, styled to match the
 * tactile capsule aesthetic of the Main Editor's on-canvas layout customizer.
 * Main Workspace customization is handled exclusively via the on-canvas editor mode.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeBarCustomizerDialog(
    userPreferences: UserPreferences,
    @Suppress("UNUSED_PARAMETER")
    initialScope: BarCustomizerScope = BarCustomizerScope.HOME,
    onSavePreferences: (UserPreferences) -> Unit,
    onDismissRequest: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var currentHomeTopBar by remember(userPreferences.homeTopBarActions) {
        mutableStateOf(userPreferences.homeTopBarActions)
    }
    var currentHomeBottomBar by remember(userPreferences.homeBottomBarActions) {
        mutableStateOf(userPreferences.homeBottomBarActions)
    }

    var selectedTab by remember { mutableStateOf(CustomizerTab.TOP_BAR) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }

    val homeItems = remember {
        HomeBarItem.entries.map {
            CustomizableBarItemInfo(
                id = it.id,
                title = it.title,
                subtitle = it.subtitle,
                category = it.category.label,
                icon = it.getIcon(),
                isTopAllowed = it.isTopBarAllowed,
                isBottomAllowed = it.isBottomBarAllowed
            )
        }
    }

    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isM3BlurCustomizer = !isLiquid && LocalMaterialBlurEnabled.current
    val colorful = LocalThemeColorfulPalette.current
    val accentColor = if (isLiquid) {
        if (isLightTone) Color(0xFF0284C7) else Color(0xFF38BDF8)
    } else {
        MaterialTheme.colorScheme.primary
    }
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    val applyDefaultHome = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        currentHomeTopBar = HomeBarItem.DEFAULT_TOP_BAR
        currentHomeBottomBar = HomeBarItem.DEFAULT_BOTTOM_BAR
    }
    val applyMinimalHome = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        currentHomeTopBar = listOf(HomeBarItem.SEARCH.id, HomeBarItem.SETTINGS.id)
        currentHomeBottomBar = listOf(
            HomeBarItem.TAB_RECENTS.id,
            HomeBarItem.NEW_PROJECT_FAB.id,
            HomeBarItem.TAB_DRAFTS.id
        )
    }
    val applyPowerHome = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        currentHomeTopBar = listOf(
            HomeBarItem.SEARCH.id,
            HomeBarItem.DIRECT_PRINT.id,
            HomeBarItem.SCAN_PAGES.id,
            HomeBarItem.HANDBOOK.id,
            HomeBarItem.STORAGE.id,
            HomeBarItem.SETTINGS.id
        )
        currentHomeBottomBar = listOf(
            HomeBarItem.TAB_RECENTS.id,
            HomeBarItem.NEW_PROJECT_FAB.id,
            HomeBarItem.TAB_DRAFTS.id,
            HomeBarItem.IMPORT_PDF.id
        )
    }

    val saveHomeBars: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val updated = userPreferences.copy(
            homeTopBarActions = currentHomeTopBar.ifEmpty { HomeBarItem.DEFAULT_TOP_BAR },
            homeBottomBarActions = currentHomeBottomBar.ifEmpty { HomeBarItem.DEFAULT_BOTTOM_BAR }
        )
        onSavePreferences(updated)
        onDismissRequest()
    }

    FullScreenStudioDialog(
        onDismissRequest = onDismissRequest
    ) { _ ->
        val textColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
        val subTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
        ) {
            val isLandscapeStudio = maxWidth > maxHeight && maxWidth >= 560.dp

            val presetChipsSection: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("Presets"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = subTextColor
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PresetPillChip(
                            label = tr("Default Home"),
                            accent = colorful.primary,
                            isActive = currentHomeTopBar == HomeBarItem.DEFAULT_TOP_BAR &&
                                currentHomeBottomBar == HomeBarItem.DEFAULT_BOTTOM_BAR,
                            onClick = applyDefaultHome,
                            testTag = "home_preset_default"
                        )
                        PresetPillChip(
                            label = tr("Minimalist"),
                            accent = colorful.emerald,
                            isActive = currentHomeTopBar == listOf(HomeBarItem.SEARCH.id, HomeBarItem.SETTINGS.id) &&
                                currentHomeBottomBar == listOf(
                                    HomeBarItem.TAB_RECENTS.id,
                                    HomeBarItem.NEW_PROJECT_FAB.id,
                                    HomeBarItem.TAB_DRAFTS.id
                                ),
                            onClick = applyMinimalHome,
                            testTag = "home_preset_minimal"
                        )
                        PresetPillChip(
                            label = tr("Power Prepress"),
                            accent = colorful.violet,
                            isActive = currentHomeTopBar.contains(HomeBarItem.DIRECT_PRINT.id) &&
                                currentHomeTopBar.contains(HomeBarItem.HANDBOOK.id) &&
                                currentHomeBottomBar.contains(HomeBarItem.IMPORT_PDF.id),
                            onClick = applyPowerHome,
                            testTag = "home_preset_power"
                        )
                    }
                }
            }

            val mainTabContent: @Composable () -> Unit = {
                when (selectedTab) {
                    CustomizerTab.TOP_BAR -> {
                        HomeBarItemsManagerSection(
                            title = tr("Pinned Home Top Bar Shortcuts"),
                            previewTitle = tr("Live Home Top Bar Preview"),
                            isTopBar = true,
                            itemsList = currentHomeTopBar,
                            allItems = homeItems,
                            onReorder = { currentHomeTopBar = it },
                            onRemove = { id -> currentHomeTopBar = currentHomeTopBar.filter { it != id } },
                            onSwitchToCatalog = { selectedTab = CustomizerTab.ALL_OPTIONS },
                            accentColor = accentColor
                        )
                    }
                    CustomizerTab.BOTTOM_BAR -> {
                        HomeBarItemsManagerSection(
                            title = tr("Pinned Home Bottom Navigation Items"),
                            previewTitle = tr("Live Home Bottom Bar Preview"),
                            isTopBar = false,
                            itemsList = currentHomeBottomBar,
                            allItems = homeItems,
                            onReorder = { currentHomeBottomBar = it },
                            onRemove = { id -> currentHomeBottomBar = currentHomeBottomBar.filter { it != id } },
                            onSwitchToCatalog = { selectedTab = CustomizerTab.ALL_OPTIONS },
                            accentColor = accentColor
                        )
                    }
                    CustomizerTab.ALL_OPTIONS -> {
                        HomeUniversalCatalogSection(
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            selectedCategory = selectedCategoryFilter,
                            onSelectCategory = { selectedCategoryFilter = it },
                            availableItems = homeItems,
                            currentTopBar = currentHomeTopBar,
                            currentBottomBar = currentHomeBottomBar,
                            onToggleTopBar = { id ->
                                currentHomeTopBar = if (currentHomeTopBar.contains(id)) {
                                    currentHomeTopBar.filter { it != id }
                                } else {
                                    currentHomeTopBar + id
                                }
                            },
                            onToggleBottomBar = { id ->
                                currentHomeBottomBar = if (currentHomeBottomBar.contains(id)) {
                                    currentHomeBottomBar.filter { it != id }
                                } else {
                                    currentHomeBottomBar + id
                                }
                            },
                            accentColor = accentColor
                        )
                    }
                }
            }

            if (isLandscapeStudio) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // LEFT CONTROLS RAIL (matches new on-canvas tactile capsule style)
                    Surface(
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(24.dp),
                        color = when {
                            isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.10f)
                            isM3BlurCustomizer -> themedSettingsSubCardColor()
                            isPureWhite -> Color(0xFFF8FAFC)
                            else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
                        },
                        border = BorderStroke(
                            1.25.dp,
                            if (isLiquid || isM3BlurCustomizer) specularRim
                            else SolidColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        ),
                        modifier = Modifier
                            .width(278.dp)
                            .fillMaxHeight()
                            .then(
                                if (isLiquid || isM3BlurCustomizer) {
                                    Modifier.android16BackdropBlur(
                                        cornerRadius = 24.dp,
                                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(24.dp),
                                        useBackgroundOnly = true
                                    )
                                } else Modifier
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f)),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Dashboard,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Customize Home Bars"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tr("Home Screen Top & Bottom Bars"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTextColor,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onDismissRequest,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = tr("Close"),
                                        tint = subTextColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Pill Tab Switcher
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CustomizerTab.entries.forEach { tab ->
                                        val isSelected = selectedTab == tab
                                        val tabCount = when (tab) {
                                            CustomizerTab.TOP_BAR -> currentHomeTopBar.size
                                            CustomizerTab.BOTTOM_BAR -> currentHomeBottomBar.size
                                            CustomizerTab.ALL_OPTIONS -> homeItems.size
                                        }
                                        ExpressiveMorphSurface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedTab = tab
                                            },
                                            isSelected = isSelected,
                                            shape = CircleShape,
                                            color = if (isSelected) {
                                                if (isLiquid) (if (isLightTone) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.18f))
                                                else MaterialTheme.colorScheme.primaryContainer
                                            } else Color.Transparent,
                                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else subTextColor,
                                            border = BorderStroke(
                                                if (isSelected) 1.25.dp else 1.dp,
                                                if (isSelected) accentColor.copy(alpha = 0.55f)
                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 46.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = tr(tab.label),
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSelected) accentColor.copy(alpha = 0.18f)
                                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                ) {
                                                    Text(
                                                        text = "$tabCount",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) accentColor else subTextColor,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                presetChipsSection()
                            }

                            // Floating capsule actions matching Main Editor edit toolbar
                            Surface(
                                shape = CircleShape,
                                color = if (isLiquid) Color.White.copy(alpha = if (isLightTone) 0.55f else 0.12f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onDismissRequest,
                                        colors = themedOutlinedButtonColors(MaterialTheme.colorScheme.onSurfaceVariant),
                                        border = themedOutlinedButtonBorder(MaterialTheme.colorScheme.outline),
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(0.85f)
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(tr("Cancel"), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Button(
                                        onClick = saveHomeBars,
                                        colors = themedButtonColors(accentColor),
                                        border = themedButtonBorder(accentColor),
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("home_bars_apply_button")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            tr("Apply"),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))

                    // RIGHT PREVIEW & CATALOG PANE
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        mainTabContent()
                    }
                }
            } else {
                // PORTRAIT LAYOUT
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                        .padding(horizontal = 16.dp)
                ) {
                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Dashboard,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Customize Home Bars"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr("Home Screen Top Bar & Bottom Navigation"),
                                style = MaterialTheme.typography.bodySmall,
                                color = subTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismissRequest,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = tr("Close"),
                                tint = subTextColor
                            )
                        }
                    }

                    // Capsule Segmented Sub-tabs: Top Bar | Bottom Bar | Catalog
                    ProvideClampedFontScale(maxScale = 1.20f) {
                        Surface(
                            shape = CircleShape,
                            color = when {
                                isLiquid -> if (isLightTone) Color.Black.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.08f)
                                isPureWhite -> Color(0xFFF8FAFC)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CustomizerTab.entries.forEach { tab ->
                                    val isSelected = selectedTab == tab
                                    val tabCount = when (tab) {
                                        CustomizerTab.TOP_BAR -> currentHomeTopBar.size
                                        CustomizerTab.BOTTOM_BAR -> currentHomeBottomBar.size
                                        CustomizerTab.ALL_OPTIONS -> homeItems.size
                                    }
                                    ExpressiveMorphSurface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedTab = tab
                                        },
                                        isSelected = isSelected,
                                        shape = CircleShape,
                                        color = if (isSelected) {
                                            if (isLiquid) (if (isLightTone) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.18f))
                                            else MaterialTheme.colorScheme.primaryContainer
                                        } else Color.Transparent,
                                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else subTextColor,
                                        border = if (isSelected) BorderStroke(1.25.dp, accentColor.copy(alpha = 0.50f)) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 46.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = tr(tab.label),
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isSelected) accentColor.copy(alpha = 0.18f)
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                            ) {
                                                Text(
                                                    text = "$tabCount",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) accentColor else subTextColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Wrapping Presets Row (no horizontal clipping!)
                    presetChipsSection()

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
                    )

                    // Main Content Area by Selected Tab
                    Box(modifier = Modifier.weight(1f)) {
                        mainTabContent()
                    }

                    // Floating Capsule Bottom Action Controls
                    val stackFooterActions = LocalDensity.current.fontScale >= 1.28f
                    Surface(
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(28.dp),
                        tonalElevation = if (isPureWhite) 0.dp else 4.dp,
                        shadowElevation = if (isPureWhite) 0.dp else 5.dp,
                        color = when {
                            isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f)
                            isPureWhite -> Color.White
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    ) {
                        if (stackFooterActions) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = saveHomeBars,
                                    colors = themedButtonColors(accentColor),
                                    border = themedButtonBorder(accentColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("home_bars_apply_button"),
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(tr("Apply Home Bars"), fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onDismissRequest,
                                    colors = themedOutlinedButtonColors(MaterialTheme.colorScheme.onSurfaceVariant),
                                    border = themedOutlinedButtonBorder(MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                    shape = CircleShape
                                ) {
                                    Text(tr("Cancel"))
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onDismissRequest,
                                    colors = themedOutlinedButtonColors(MaterialTheme.colorScheme.onSurfaceVariant),
                                    border = themedOutlinedButtonBorder(MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp),
                                    shape = CircleShape
                                ) {
                                    Text(tr("Cancel"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = saveHomeBars,
                                    colors = themedButtonColors(accentColor),
                                    border = themedButtonBorder(accentColor),
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("home_bars_apply_button"),
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        tr("Apply Home Bars"),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun PresetPillChip(
    label: String,
    accent: Color,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = CircleShape,
        color = if (isActive) accent.copy(alpha = 0.16f) else themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(
            if (isActive) 1.35.dp else 1.dp,
            if (isActive) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isActive) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActive) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun HomeBarItemsManagerSection(
    title: String,
    previewTitle: String,
    isTopBar: Boolean,
    itemsList: List<String>,
    allItems: List<CustomizableBarItemInfo>,
    onReorder: (List<String>) -> Unit,
    onRemove: (String) -> Unit,
    onSwitchToCatalog: () -> Unit,
    accentColor: Color
) {
    val haptic = LocalHapticFeedback.current
    val colorful = LocalThemeColorfulPalette.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Live Preview Capsule matching new on-canvas module slot border
        Surface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(24.dp),
            color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = previewTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isTopBar) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.14f),
                            modifier = Modifier.padding(end = 2.dp)
                        ) {
                            Text(
                                text = tr("ImposePrint"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (itemsList.isEmpty()) {
                        Text(
                            text = tr("(No items pinned)"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        itemsList.forEach { id ->
                            val item = allItems.find { it.id == id } ?: return@forEach
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = tr(item.title),
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr(item.title),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$title (${itemsList.size})",
                style = MaterialTheme.typography.titleSmall,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(CircleShape)
                    .clickable { onSwitchToCatalog() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = tr("Add"),
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (itemsList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = tr("No tools pinned"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr("Tap '+ Add' to pin shortcuts from the Catalog."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                items(itemsList, key = { it }) { id ->
                    val index = itemsList.indexOf(id)
                    val item = allItems.find { it.id == id } ?: return@items
                    Surface(
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
                        color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentColor.copy(alpha = 0.14f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(item.icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                                    }
                                }

                                Column(modifier = Modifier.padding(end = 4.dp)) {
                                    Text(
                                        text = tr(item.title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tr(item.subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (index > 0) {
                                            val list = itemsList.toMutableList()
                                            val elem = list.removeAt(index)
                                            list.add(index - 1, elem)
                                            onReorder(list)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ArrowUpward,
                                        contentDescription = tr("Move Earlier"),
                                        tint = if (index > 0) colorful.cyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (index < itemsList.size - 1) {
                                            val list = itemsList.toMutableList()
                                            val elem = list.removeAt(index)
                                            list.add(index + 1, elem)
                                            onReorder(list)
                                        }
                                    },
                                    enabled = index < itemsList.size - 1,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ArrowDownward,
                                        contentDescription = tr("Move Later"),
                                        tint = if (index < itemsList.size - 1) colorful.emerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onRemove(id)
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = tr("Remove"),
                                                modifier = Modifier.size(16.dp)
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
}

@Composable
private fun HomeUniversalCatalogSection(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit,
    availableItems: List<CustomizableBarItemInfo>,
    currentTopBar: List<String>,
    currentBottomBar: List<String>,
    onToggleTopBar: (String) -> Unit,
    onToggleBottomBar: (String) -> Unit,
    accentColor: Color
) {
    val haptic = LocalHapticFeedback.current
    val colorful = LocalThemeColorfulPalette.current
    val langTag = LocalAppLanguageTag.current

    val categories = remember(availableItems) {
        availableItems.map { it.category }.distinct()
    }

    val filteredItems = remember(searchQuery, selectedCategory, availableItems, langTag) {
        availableItems.filter { item ->
            val matchesCategory = selectedCategory == null || item.category == selectedCategory
            val translatedTitle = LocaleHelper.translate(item.title, langTag)
            val translatedSubtitle = LocaleHelper.translate(item.subtitle, langTag)
            val translatedCategory = LocaleHelper.translate(item.category, langTag)
            val matchesSearch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.subtitle.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true) ||
                translatedTitle.contains(searchQuery, ignoreCase = true) ||
                translatedSubtitle.contains(searchQuery, ignoreCase = true) ||
                translatedCategory.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Capsule Search Field
        Surface(
            shape = CircleShape,
            color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(accentColor),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = tr("Search Home shortcuts…"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    fontSize = 13.5.sp
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = tr("Clear search"),
                            tint = colorful.coral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectCategory(null)
                },
                label = { Text("${tr("All")} (${availableItems.size})", fontSize = 11.5.sp) },
                shape = CircleShape,
                colors = themedFilterChipColors(accentColor),
                border = themedFilterChipBorder(selectedCategory == null, accentColor)
            )
            categories.forEach { cat ->
                val count = availableItems.count { it.category == cat }
                val isSelected = selectedCategory == cat
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectCategory(if (isSelected) null else cat)
                    },
                    label = { Text("${tr(cat)} ($count)", fontSize = 11.5.sp) },
                    shape = CircleShape,
                    colors = themedFilterChipColors(accentColor),
                    border = themedFilterChipBorder(isSelected, accentColor)
                )
            }
        }

        // Catalog Cards
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(filteredItems, key = { it.id }) { item ->
                val isPinnedTop = currentTopBar.contains(item.id)
                val isPinnedBottom = currentBottomBar.contains(item.id)

                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
                    color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(
                        if (isPinnedTop || isPinnedBottom) 1.25.dp else 1.dp,
                        if (isPinnedTop || isPinnedBottom) accentColor.copy(alpha = 0.50f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = tr(item.title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                                    ) {
                                        Text(
                                            text = tr(item.category),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = tr(item.subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (item.isTopAllowed) {
                                val topAccent = if (isPinnedTop) colorful.coral else accentColor
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onToggleTopBar(item.id)
                                    },
                                    shape = CircleShape,
                                    colors = themedOutlinedButtonColors(topAccent),
                                    border = themedOutlinedButtonBorder(topAccent),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 44.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPinnedTop) Icons.Default.Close else Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr(if (isPinnedTop) "Remove Top" else "Add Top"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (item.isBottomAllowed) {
                                val bottomAccent = if (isPinnedBottom) colorful.amber else colorful.emerald
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onToggleBottomBar(item.id)
                                    },
                                    shape = CircleShape,
                                    colors = themedOutlinedButtonColors(bottomAccent),
                                    border = themedOutlinedButtonBorder(bottomAccent),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 44.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPinnedBottom) Icons.Default.Close else Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr(if (isPinnedBottom) "Remove Dock" else "Add Dock"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
