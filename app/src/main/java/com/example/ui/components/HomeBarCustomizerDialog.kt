package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.BarCustomizerScope
import com.example.model.HomeBarItem
import com.example.model.UserPreferences
import com.example.model.WorkspaceBarItem
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedSettingsSubCardColor

private enum class CustomizerTab(val label: String) {
    TOP_BAR("Top Bar"),
    BOTTOM_BAR("Bottom Bar"),
    ALL_OPTIONS("All Available Options")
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
 * Interactive Dialog to customize what stays in the top bar and bottom bar
 * separately for both the Home Screen and the Main Workspace.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeBarCustomizerDialog(
    userPreferences: UserPreferences,
    initialScope: BarCustomizerScope = BarCustomizerScope.HOME,
    onSavePreferences: (UserPreferences) -> Unit,
    onDismissRequest: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var currentScope by remember(initialScope) { mutableStateOf(initialScope) }

    var currentHomeTopBar by remember(userPreferences.homeTopBarActions) {
        mutableStateOf(userPreferences.homeTopBarActions)
    }
    var currentHomeBottomBar by remember(userPreferences.homeBottomBarActions) {
        mutableStateOf(userPreferences.homeBottomBarActions)
    }
    var currentWorkspaceTopBar by remember(userPreferences.workspaceTopBarActions) {
        mutableStateOf(userPreferences.workspaceTopBarActions)
    }
    var currentWorkspaceBottomBar by remember(userPreferences.workspaceBottomBarActions) {
        mutableStateOf(userPreferences.workspaceBottomBarActions)
    }

    var selectedTab by remember { mutableStateOf(CustomizerTab.TOP_BAR) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }

    val homeItems = remember {
        HomeBarItem.values().map {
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

    val workspaceItems = remember {
        WorkspaceBarItem.values().map {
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

    val availableItems = if (currentScope == BarCustomizerScope.HOME) homeItems else workspaceItems
    val currentTopBar = if (currentScope == BarCustomizerScope.HOME) currentHomeTopBar else currentWorkspaceTopBar
    val currentBottomBar = if (currentScope == BarCustomizerScope.HOME) currentHomeBottomBar else currentWorkspaceBottomBar

    val onUpdateTopBar: (List<String>) -> Unit = { updated ->
        if (currentScope == BarCustomizerScope.HOME) {
            currentHomeTopBar = updated
        } else {
            currentWorkspaceTopBar = updated
        }
    }

    val onUpdateBottomBar: (List<String>) -> Unit = { updated ->
        if (currentScope == BarCustomizerScope.HOME) {
            currentHomeBottomBar = updated
        } else {
            currentWorkspaceBottomBar = updated
        }
    }

    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val accentColor = if (isLiquid) {
        if (isLightTone) Color(0xFF0284C7) else Color(0xFF38BDF8)
    } else {
        colorful.primary
    }

    FullScreenStudioDialog(
        onDismissRequest = onDismissRequest
    ) { _ ->
        val liquidTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
        val liquidSubTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.70f) else MaterialTheme.colorScheme.onSurfaceVariant

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            val isLandscapeStudio = maxWidth > maxHeight && maxWidth >= 560.dp

            val isM3BlurCustomizer = !isLiquid && LocalMaterialBlurEnabled.current
            val scopeSelectorSection: @Composable () -> Unit = {
                val scopeShape = RoundedCornerShape(18.dp)
                val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)
                // PRIMARY SCOPE SELECTOR: HOME SCREEN vs MAIN WORKSPACE
                Surface(
                    shape = scopeShape,
                    color = when {
                        isLiquid -> if (isLightTone) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
                        isM3BlurCustomizer -> themedSettingsSubCardColor()
                        isPureWhite -> Color(0xFFF8FAFC)
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isLiquid || isM3BlurCustomizer) {
                            specularRim
                        } else {
                            androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(scopeShape)
                        .then(
                            if (isLiquid || isM3BlurCustomizer) {
                                Modifier.android16BackdropBlur(
                                    cornerRadius = 18.dp,
                                    shape = scopeShape,
                                    useBackgroundOnly = true
                                )
                            } else Modifier
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BarCustomizerScope.values().forEach { scope ->
                            val isSelected = currentScope == scope
                            ExpressiveMorphSurface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentScope = scope
                                    selectedTab = CustomizerTab.TOP_BAR
                                    selectedCategoryFilter = null
                                },
                                isSelected = isSelected,
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    if (isLiquid) (if (isLightTone) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.18f)) else MaterialTheme.colorScheme.surface
                                } else Color.Transparent,
                                contentColor = if (isSelected) accentColor else liquidSubTextColor,
                                border = if (isSelected) BorderStroke(1.5.dp, accentColor.copy(alpha = 0.5f)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (scope == BarCustomizerScope.HOME) Icons.Default.Dashboard else Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = com.example.util.tr(scope.title),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val presetButtonsSection: @Composable (Boolean) -> Unit = { isVerticalCompact ->
                val applyDefaultHome = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentHomeTopBar = HomeBarItem.DEFAULT_TOP_BAR
                    currentHomeBottomBar = HomeBarItem.DEFAULT_BOTTOM_BAR
                }
                val applyMinimalHome = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentHomeTopBar = listOf(HomeBarItem.SEARCH.id, HomeBarItem.SETTINGS.id)
                    currentHomeBottomBar = listOf(HomeBarItem.TAB_RECENTS.id, HomeBarItem.NEW_PROJECT_FAB.id, HomeBarItem.TAB_DRAFTS.id)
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
                val applyDefaultStudio = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentWorkspaceTopBar = WorkspaceBarItem.DEFAULT_TOP_BAR
                    currentWorkspaceBottomBar = WorkspaceBarItem.DEFAULT_BOTTOM_BAR
                }
                val applyMinimalStudio = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentWorkspaceTopBar = listOf(
                        WorkspaceBarItem.SETTINGS.id,
                        WorkspaceBarItem.FOCUS_MODE.id,
                        WorkspaceBarItem.UNDO_REDO.id,
                        WorkspaceBarItem.EXPORT.id
                    )
                    currentWorkspaceBottomBar = listOf(
                        WorkspaceBarItem.LAYOUT_SHORTCUTS.id,
                        WorkspaceBarItem.ROTATE.id,
                        WorkspaceBarItem.DELETE.id
                    )
                }
                val applyCompleteStudio = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentWorkspaceTopBar = listOf(
                        WorkspaceBarItem.SETTINGS.id,
                        WorkspaceBarItem.FOCUS_MODE.id,
                        WorkspaceBarItem.DIRECT_PRINT.id,
                        WorkspaceBarItem.UNDO_REDO.id,
                        WorkspaceBarItem.EXPORT.id,
                        WorkspaceBarItem.LANGUAGE.id,
                        WorkspaceBarItem.REORDER.id,
                        WorkspaceBarItem.SCAN_PAGES.id,
                        WorkspaceBarItem.SAVINGS.id,
                        WorkspaceBarItem.BLEED_MARKS.id
                    )
                    currentWorkspaceBottomBar = listOf(
                        WorkspaceBarItem.LAYOUT_SHORTCUTS.id,
                        WorkspaceBarItem.PAPER_PICKER.id,
                        WorkspaceBarItem.ORIENTATION.id,
                        WorkspaceBarItem.ROTATE.id,
                        WorkspaceBarItem.CROP.id,
                        WorkspaceBarItem.REORDER.id,
                        WorkspaceBarItem.DUPLICATE.id,
                        WorkspaceBarItem.INSERT_BLANK.id,
                        WorkspaceBarItem.DELETE.id,
                        WorkspaceBarItem.CUSTOM_GRID.id
                    )
                }

                if (isVerticalCompact) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = com.example.util.tr("Presets:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = liquidSubTextColor
                        )
                        if (currentScope == BarCustomizerScope.HOME) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = applyDefaultHome,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.primary),
                                    border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.primary),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 38.dp)
                                ) {
                                    Text(com.example.util.tr("Default Home"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = applyMinimalHome,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.emerald),
                                    border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.emerald),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 38.dp)
                                ) {
                                    Text(com.example.util.tr("Minimalist"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            OutlinedButton(
                                onClick = applyPowerHome,
                                shape = RoundedCornerShape(10.dp),
                                colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.violet),
                                border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.violet),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 38.dp)
                            ) {
                                Text(com.example.util.tr("Power Prepress"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = applyDefaultStudio,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.primary),
                                    border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.primary),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 38.dp)
                                ) {
                                    Text(com.example.util.tr("Default Studio"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = applyMinimalStudio,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.emerald),
                                    border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.emerald),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 38.dp)
                                ) {
                                    Text(com.example.util.tr("Minimalist Focus"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            OutlinedButton(
                                onClick = applyCompleteStudio,
                                shape = RoundedCornerShape(10.dp),
                                colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.violet),
                                border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.violet),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 38.dp)
                            ) {
                                Text(com.example.util.tr("Complete Studio"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = com.example.util.tr("Presets:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = liquidSubTextColor
                        )
                        if (currentScope == BarCustomizerScope.HOME) {
                            OutlinedButton(onClick = applyDefaultHome, shape = RoundedCornerShape(12.dp), colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.primary), border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.primary), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 38.dp)) {
                                Text(com.example.util.tr("Default Home"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(onClick = applyMinimalHome, shape = RoundedCornerShape(12.dp), colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.emerald), border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.emerald), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 38.dp)) {
                                Text(com.example.util.tr("Minimalist"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(onClick = applyPowerHome, shape = RoundedCornerShape(12.dp), colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.violet), border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.violet), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 38.dp)) {
                                Text(com.example.util.tr("Power Prepress"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            OutlinedButton(onClick = applyDefaultStudio, shape = RoundedCornerShape(12.dp), colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.primary), border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.primary), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 38.dp)) {
                                Text(com.example.util.tr("Default Studio"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(onClick = applyMinimalStudio, shape = RoundedCornerShape(12.dp), colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.emerald), border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.emerald), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 38.dp)) {
                                Text(com.example.util.tr("Minimalist Focus"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(onClick = applyCompleteStudio, shape = RoundedCornerShape(12.dp), colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.violet), border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.violet), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), modifier = Modifier.defaultMinSize(minHeight = 38.dp)) {
                                Text(com.example.util.tr("Complete Studio"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            val mainTabContent: @Composable () -> Unit = {
                when (selectedTab) {
                    CustomizerTab.TOP_BAR -> {
                        BarItemsManagerSection(
                            title = com.example.util.tr(if (currentScope == BarCustomizerScope.HOME) "Pinned Home Top Bar Shortcuts" else "Pinned Editor Top Bar Tools"),
                            previewTitle = com.example.util.tr(if (currentScope == BarCustomizerScope.HOME) "Live Home Top Bar Preview" else "Live Editor Top Bar Preview"),
                            isTopBar = true,
                            scope = currentScope,
                            itemsList = currentTopBar,
                            allItems = availableItems,
                            onReorder = onUpdateTopBar,
                            onRemove = { id -> onUpdateTopBar(currentTopBar.filter { it != id }) },
                            onSwitchToCatalog = { selectedTab = CustomizerTab.ALL_OPTIONS },
                            accentColor = accentColor
                        )
                    }
                    CustomizerTab.BOTTOM_BAR -> {
                        BarItemsManagerSection(
                            title = com.example.util.tr(if (currentScope == BarCustomizerScope.HOME) "Pinned Home Bottom Navigation Items" else "Pinned Bottom Imposition Dock Tools"),
                            previewTitle = com.example.util.tr(if (currentScope == BarCustomizerScope.HOME) "Live Home Bottom Bar Preview" else "Live Imposition Dock Preview"),
                            isTopBar = false,
                            scope = currentScope,
                            itemsList = currentBottomBar,
                            allItems = availableItems,
                            onReorder = onUpdateBottomBar,
                            onRemove = { id -> onUpdateBottomBar(currentBottomBar.filter { it != id }) },
                            onSwitchToCatalog = { selectedTab = CustomizerTab.ALL_OPTIONS },
                            accentColor = accentColor
                        )
                    }
                    CustomizerTab.ALL_OPTIONS -> {
                        UniversalCatalogSection(
                            scope = currentScope,
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            selectedCategory = selectedCategoryFilter,
                            onSelectCategory = { selectedCategoryFilter = it },
                            availableItems = availableItems,
                            currentTopBar = currentTopBar,
                            currentBottomBar = currentBottomBar,
                            onToggleTopBar = { id ->
                                onUpdateTopBar(
                                    if (currentTopBar.contains(id)) currentTopBar.filter { it != id }
                                    else currentTopBar + id
                                )
                            },
                            onToggleBottomBar = { id ->
                                onUpdateBottomBar(
                                    if (currentBottomBar.contains(id)) currentBottomBar.filter { it != id }
                                    else currentBottomBar + id
                                )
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // LEFT CONTROLS RAIL
                    Column(
                        modifier = Modifier
                            .width(284.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accentColor.copy(alpha = 0.14f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (currentScope == BarCustomizerScope.HOME) Icons.Default.Dashboard else Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = com.example.util.tr(if (currentScope == BarCustomizerScope.HOME) "Customize Home Bars" else "Customize Workspace Bars"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = liquidTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = com.example.util.tr(currentScope.subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = liquidSubTextColor,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onDismissRequest, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Close, contentDescription = com.example.util.tr("Close"), tint = liquidSubTextColor, modifier = Modifier.size(20.dp))
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            scopeSelectorSection()

                            // Vertical Sub-tabs
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CustomizerTab.values().forEach { tab ->
                                    val isSelected = selectedTab == tab
                                    val tabCount = when (tab) {
                                        CustomizerTab.TOP_BAR -> currentTopBar.size
                                        CustomizerTab.BOTTOM_BAR -> currentBottomBar.size
                                        CustomizerTab.ALL_OPTIONS -> availableItems.size
                                    }
                                    val tabLabel = com.example.util.tr(
                                        when (tab) {
                                            CustomizerTab.TOP_BAR -> "Top Bar"
                                            CustomizerTab.BOTTOM_BAR -> "Bottom Bar"
                                            CustomizerTab.ALL_OPTIONS -> "Catalog"
                                        }
                                    )
                                    ExpressiveMorphSurface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedTab = tab
                                        },
                                        isSelected = isSelected,
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) {
                                            when {
                                                isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.15f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                            }
                                        } else Color.Transparent,
                                        contentColor = if (isSelected) accentColor else liquidSubTextColor,
                                        border = BorderStroke(1.dp, if (isSelected) accentColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(text = tabLabel, fontSize = 12.5.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold)
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isSelected) accentColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                            ) {
                                                Text(
                                                    text = "$tabCount",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) accentColor else liquidSubTextColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            presetButtonsSection(true)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismissRequest,
                                colors = com.example.ui.theme.themedOutlinedButtonColors(MaterialTheme.colorScheme.onSurfaceVariant),
                                border = com.example.ui.theme.themedOutlinedButtonBorder(MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(0.9f).defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(com.example.util.tr("Cancel"), fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val updated = userPreferences.copy(
                                        homeTopBarActions = if (currentHomeTopBar.isEmpty()) HomeBarItem.DEFAULT_TOP_BAR else currentHomeTopBar,
                                        homeBottomBarActions = if (currentHomeBottomBar.isEmpty()) HomeBarItem.DEFAULT_BOTTOM_BAR else currentHomeBottomBar,
                                        workspaceTopBarActions = if (currentWorkspaceTopBar.isEmpty()) WorkspaceBarItem.DEFAULT_TOP_BAR else currentWorkspaceTopBar,
                                        workspaceBottomBarActions = if (currentWorkspaceBottomBar.isEmpty()) WorkspaceBarItem.DEFAULT_BOTTOM_BAR else currentWorkspaceBottomBar
                                    )
                                    onSavePreferences(updated)
                                    onDismissRequest()
                                },
                                colors = com.example.ui.theme.themedButtonColors(accentColor),
                                border = com.example.ui.theme.themedButtonBorder(accentColor),
                                modifier = Modifier.weight(1.3f).defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(com.example.util.tr("Apply & Save Bars"), fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    // RIGHT PREVIEW & CATALOG PANE
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        mainTabContent()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                        .padding(horizontal = 20.dp)
                ) {
                // Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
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
                            color = accentColor.copy(alpha = 0.14f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (currentScope == BarCustomizerScope.HOME) Icons.Default.Dashboard else Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = com.example.util.tr(if (currentScope == BarCustomizerScope.HOME) "Customize Home Bars" else "Customize Workspace Bars"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = liquidTextColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = com.example.util.tr(currentScope.subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = liquidSubTextColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = com.example.util.tr("Close"),
                            tint = liquidSubTextColor
                        )
                    }
                }

                // PRIMARY SCOPE SELECTOR: HOME SCREEN vs MAIN WORKSPACE
                ProvideClampedFontScale(maxScale = 1.20f) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        isLiquid -> if (isLightTone) Color.Black.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.08f)
                        isPureWhite -> Color(0xFFF8FAFC)
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    border = BorderStroke(1.dp, if (isLiquid) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BarCustomizerScope.values().forEach { scope ->
                            val isSelected = currentScope == scope
                            ExpressiveMorphSurface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentScope = scope
                                    selectedTab = CustomizerTab.TOP_BAR
                                    selectedCategoryFilter = null
                                },
                                isSelected = isSelected,
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    if (isLiquid) (if (isLightTone) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.18f)) else MaterialTheme.colorScheme.surface
                                } else Color.Transparent,
                                contentColor = if (isSelected) accentColor else liquidSubTextColor,
                                border = if (isSelected) BorderStroke(1.5.dp, accentColor.copy(alpha = 0.5f)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (scope == BarCustomizerScope.HOME) Icons.Default.Dashboard else Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = com.example.util.tr(scope.title),
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Sub-tabs: Top Bar, Bottom Bar, Catalog
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isLiquid -> if (isLightTone) Color.Black.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.06f)
                        isPureWhite -> Color(0xFFF8FAFC)
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (isPureWhite) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CustomizerTab.values().forEach { tab ->
                            val isSelected = selectedTab == tab
                            val tabCount = when (tab) {
                                CustomizerTab.TOP_BAR -> currentTopBar.size
                                CustomizerTab.BOTTOM_BAR -> currentBottomBar.size
                                CustomizerTab.ALL_OPTIONS -> availableItems.size
                            }
                            val tabLabel = com.example.util.tr(
                                when (tab) {
                                    CustomizerTab.TOP_BAR -> "Top Bar"
                                    CustomizerTab.BOTTOM_BAR -> "Bottom Bar"
                                    CustomizerTab.ALL_OPTIONS -> "Catalog"
                                }
                            )
                            ExpressiveMorphSurface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedTab = tab
                                },
                                isSelected = isSelected,
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    when {
                                        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.15f)
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                } else Color.Transparent,
                                contentColor = if (isSelected) accentColor else liquidSubTextColor,
                                border = if (isSelected) BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 46.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = tabLabel,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) accentColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    ) {
                                        Text(
                                            text = "$tabCount",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) accentColor else liquidSubTextColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }

                // Quick Preset Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = com.example.util.tr("Presets:"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = liquidSubTextColor
                    )

                    if (currentScope == BarCustomizerScope.HOME) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentHomeTopBar = HomeBarItem.DEFAULT_TOP_BAR
                                currentHomeBottomBar = HomeBarItem.DEFAULT_BOTTOM_BAR
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.primary),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.primary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                        ) {
                            Text(com.example.util.tr("Default Home"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentHomeTopBar = listOf(HomeBarItem.SEARCH.id, HomeBarItem.SETTINGS.id)
                                currentHomeBottomBar = listOf(HomeBarItem.TAB_RECENTS.id, HomeBarItem.NEW_PROJECT_FAB.id, HomeBarItem.TAB_DRAFTS.id)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.emerald),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.emerald),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                        ) {
                            Text(com.example.util.tr("Minimalist"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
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
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.violet),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.violet),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                        ) {
                            Text(com.example.util.tr("Power Prepress"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentWorkspaceTopBar = WorkspaceBarItem.DEFAULT_TOP_BAR
                                currentWorkspaceBottomBar = WorkspaceBarItem.DEFAULT_BOTTOM_BAR
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.primary),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.primary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                        ) {
                            Text(com.example.util.tr("Default Studio"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentWorkspaceTopBar = listOf(
                                    WorkspaceBarItem.SETTINGS.id,
                                    WorkspaceBarItem.FOCUS_MODE.id,
                                    WorkspaceBarItem.UNDO_REDO.id,
                                    WorkspaceBarItem.EXPORT.id
                                )
                                currentWorkspaceBottomBar = listOf(
                                    WorkspaceBarItem.LAYOUT_SHORTCUTS.id,
                                    WorkspaceBarItem.ROTATE.id,
                                    WorkspaceBarItem.DELETE.id
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.emerald),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.emerald),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                        ) {
                            Text(com.example.util.tr("Minimalist Focus"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentWorkspaceTopBar = listOf(
                                    WorkspaceBarItem.SETTINGS.id,
                                    WorkspaceBarItem.FOCUS_MODE.id,
                                    WorkspaceBarItem.DIRECT_PRINT.id,
                                    WorkspaceBarItem.UNDO_REDO.id,
                                    WorkspaceBarItem.EXPORT.id,
                                    WorkspaceBarItem.LANGUAGE.id,
                                    WorkspaceBarItem.REORDER.id,
                                    WorkspaceBarItem.SCAN_PAGES.id,
                                    WorkspaceBarItem.SAVINGS.id,
                                    WorkspaceBarItem.BLEED_MARKS.id
                                )
                                currentWorkspaceBottomBar = listOf(
                                    WorkspaceBarItem.LAYOUT_SHORTCUTS.id,
                                    WorkspaceBarItem.PAPER_PICKER.id,
                                    WorkspaceBarItem.ORIENTATION.id,
                                    WorkspaceBarItem.ROTATE.id,
                                    WorkspaceBarItem.CROP.id,
                                    WorkspaceBarItem.REORDER.id,
                                    WorkspaceBarItem.DUPLICATE.id,
                                    WorkspaceBarItem.INSERT_BLANK.id,
                                    WorkspaceBarItem.DELETE.id,
                                    WorkspaceBarItem.CUSTOM_GRID.id
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.violet),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.violet),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 38.dp)
                        ) {
                            Text(com.example.util.tr("Complete Studio"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                // Main Content Area by Selected Tab
                Box(modifier = Modifier.weight(1f)) {
                    mainTabContent()
                }

                // Bottom Action Controls: Save & Apply
                val stackFooterActions = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.28f
                val saveAction: () -> Unit = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val updated = userPreferences.copy(
                        homeTopBarActions = if (currentHomeTopBar.isEmpty()) HomeBarItem.DEFAULT_TOP_BAR else currentHomeTopBar,
                        homeBottomBarActions = if (currentHomeBottomBar.isEmpty()) HomeBarItem.DEFAULT_BOTTOM_BAR else currentHomeBottomBar,
                        workspaceTopBarActions = if (currentWorkspaceTopBar.isEmpty()) WorkspaceBarItem.DEFAULT_TOP_BAR else currentWorkspaceTopBar,
                        workspaceBottomBarActions = if (currentWorkspaceBottomBar.isEmpty()) WorkspaceBarItem.DEFAULT_BOTTOM_BAR else currentWorkspaceBottomBar
                    )
                    onSavePreferences(updated)
                    onDismissRequest()
                }
                Surface(
                    tonalElevation = if (isPureWhite) 0.dp else 8.dp,
                    color = when {
                        isLiquid -> Color.Transparent
                        isPureWhite -> Color.White
                        else -> MaterialTheme.colorScheme.surface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    if (stackFooterActions) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = saveAction,
                                colors = com.example.ui.theme.themedButtonColors(accentColor),
                                border = com.example.ui.theme.themedButtonBorder(accentColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(com.example.util.tr("Apply & Save Bars"), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onDismissRequest,
                                colors = com.example.ui.theme.themedOutlinedButtonColors(MaterialTheme.colorScheme.onSurfaceVariant),
                                border = com.example.ui.theme.themedOutlinedButtonBorder(MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(com.example.util.tr("Cancel"))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onDismissRequest,
                                colors = com.example.ui.theme.themedOutlinedButtonColors(MaterialTheme.colorScheme.onSurfaceVariant),
                                border = com.example.ui.theme.themedOutlinedButtonBorder(MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(com.example.util.tr("Cancel"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            Button(
                                onClick = saveAction,
                                colors = com.example.ui.theme.themedButtonColors(accentColor),
                                border = com.example.ui.theme.themedButtonBorder(accentColor),
                                modifier = Modifier
                                    .weight(1.5f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(com.example.util.tr("Apply & Save Bars"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
private fun BarItemsManagerSection(
    title: String,
    previewTitle: String,
    isTopBar: Boolean,
    scope: BarCustomizerScope,
    itemsList: List<String>,
    allItems: List<CustomizableBarItemInfo>,
    onReorder: (List<String>) -> Unit,
    onRemove: (String) -> Unit,
    onSwitchToCatalog: () -> Unit,
    accentColor: Color
) {
    val haptic = LocalHapticFeedback.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Live Preview Banner
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = com.example.ui.theme.themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = previewTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            shape = RoundedCornerShape(10.dp),
                            color = accentColor.copy(alpha = 0.12f),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = com.example.util.tr(if (scope == BarCustomizerScope.HOME) "ImposePrint" else "Document.pdf"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (itemsList.isEmpty()) {
                        Text(
                            text = com.example.util.tr("(No items pinned)"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        itemsList.forEach { id ->
                            val item = allItems.find { it.id == id } ?: return@forEach
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = com.example.util.tr(item.title),
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = com.example.util.tr(item.title),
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
                .padding(top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$title (${itemsList.size})",
                style = MaterialTheme.typography.titleSmall,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .defaultMinSize(minHeight = 38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSwitchToCatalog() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = com.example.util.tr("Add More"),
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
                    .padding(vertical = 36.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = com.example.util.tr("No tools pinned"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = com.example.util.tr("Tap '+ Add More' to pin tools from the Catalog."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(itemsList, key = { it }) { id ->
                    val index = itemsList.indexOf(id)
                    val item = allItems.find { it.id == id } ?: return@items
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = com.example.ui.theme.themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = accentColor.copy(alpha = 0.14f),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(item.icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
                                    }
                                }

                                Column(modifier = Modifier.padding(end = 6.dp)) {
                                    Text(
                                        text = com.example.util.tr(item.title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = com.example.util.tr(item.subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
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
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ArrowUpward,
                                        contentDescription = com.example.util.tr("Move Earlier"),
                                        tint = if (index > 0) colorful.cyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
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
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ArrowDownward,
                                        contentDescription = com.example.util.tr("Move Later"),
                                        tint = if (index < itemsList.size - 1) colorful.emerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onRemove(id)
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = com.example.util.tr("Remove"),
                                                modifier = Modifier.size(18.dp)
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
private fun UniversalCatalogSection(
    scope: BarCustomizerScope,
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
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val langTag = com.example.util.LocalAppLanguageTag.current

    val categories = remember(availableItems) {
        availableItems.map { it.category }.distinct()
    }

    val filteredItems = remember(searchQuery, selectedCategory, availableItems, langTag) {
        availableItems.filter { item ->
            val matchesCategory = selectedCategory == null || item.category == selectedCategory
            val translatedTitle = com.example.util.LocaleHelper.translate(item.title, langTag)
            val translatedSubtitle = com.example.util.LocaleHelper.translate(item.subtitle, langTag)
            val translatedCategory = com.example.util.LocaleHelper.translate(item.category, langTag)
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
        // Search & Filter Box
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = com.example.ui.theme.themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = colorful.cyan,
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
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = com.example.util.tr("Search available shortcuts & tools…"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                fontSize = 13.5.sp
                            )
                        }
                        innerTextField()
                    },
                    modifier = Modifier.weight(1f)
                )
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = com.example.util.tr("Clear search"),
                            tint = colorful.coral,
                            modifier = Modifier.size(16.dp)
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
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectCategory(null)
                },
                label = { Text("${com.example.util.tr("All")} (${availableItems.size})", fontSize = 11.5.sp) },
                shape = RoundedCornerShape(12.dp),
                colors = com.example.ui.theme.themedFilterChipColors(accentColor),
                border = com.example.ui.theme.themedFilterChipBorder(selectedCategory == null, accentColor)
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
                    label = { Text("${com.example.util.tr(cat)} ($count)", fontSize = 11.5.sp) },
                    shape = RoundedCornerShape(12.dp),
                    colors = com.example.ui.theme.themedFilterChipColors(accentColor),
                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, accentColor)
                )
            }
        }

        // Catalog List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(filteredItems, key = { it.id }) { item ->
                val isPinnedTop = currentTopBar.contains(item.id)
                val isPinnedBottom = currentBottomBar.contains(item.id)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = com.example.ui.theme.themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(
                        1.dp,
                        if (isPinnedTop || isPinnedBottom) accentColor.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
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
                                        shape = RoundedCornerShape(12.dp),
                                        color = accentColor.copy(alpha = 0.14f),
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = com.example.util.tr(item.title),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                                            ) {
                                                Text(
                                                    text = com.example.util.tr(item.category),
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = com.example.util.tr(item.subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Toggle Buttons for Top Bar and Bottom Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (item.isTopAllowed) {
                                    val topAccent = if (isPinnedTop) colorful.coral else colorful.primary
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onToggleTopBar(item.id)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = com.example.ui.theme.themedOutlinedButtonColors(topAccent),
                                        border = com.example.ui.theme.themedOutlinedButtonBorder(topAccent),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 42.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPinnedTop) Icons.Default.Close else Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = com.example.util.tr(if (isPinnedTop) "Remove Top" else "+ Add Top"),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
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
                                        shape = RoundedCornerShape(12.dp),
                                        colors = com.example.ui.theme.themedOutlinedButtonColors(bottomAccent),
                                        border = com.example.ui.theme.themedOutlinedButtonBorder(bottomAccent),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 42.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPinnedBottom) Icons.Default.Close else Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = com.example.util.tr(if (isPinnedBottom) "Remove Dock" else "+ Add Dock"),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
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
