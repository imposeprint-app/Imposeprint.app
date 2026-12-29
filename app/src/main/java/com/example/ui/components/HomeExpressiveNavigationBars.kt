package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.HomeBarItem
import com.example.ui.HomeTab
import com.example.ui.ProjectCategoryFilter
import com.example.ui.ProjectSortOrder
import com.example.ui.navigation.HomeActionCallbacks
import com.example.ui.navigation.HomeActionRouter
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFloatingGlassTintColor
import com.example.ui.theme.themedSettingsBorderColor
import com.example.util.tr

/**
 * Floating pill navigation bar for Portrait Home Studio:
 * - Material 3 Expressive: solid opaque elevated tonal capsule with primaryContainer active pill
 * - Liquid Glass: frosted glass capsule with luminous specular rim and radial glowing spotlight
 * - Uses HomeActionRouter as single source of truth for action specs & dispatch.
 */
@Composable
fun ExpressiveFloatingBottomBar(
    selectedTab: HomeTab,
    recentsCount: Int,
    draftsCount: Int,
    bottomBarActions: List<String> = HomeBarItem.DEFAULT_BOTTOM_BAR,
    onSelectRecents: () -> Unit,
    onSelectDrafts: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartSearch: () -> Unit = {},
    onOpenFilterMenu: () -> Unit = {},
    selectedCategory: ProjectCategoryFilter = ProjectCategoryFilter.ALL,
    sortOrder: ProjectSortOrder = ProjectSortOrder.DATE_DESC,
    onSelectCategory: (ProjectCategoryFilter) -> Unit = {},
    onSelectSort: (ProjectSortOrder) -> Unit = {},
    onDirectPrint: () -> Unit = {},
    onOpenHandbook: () -> Unit = {},
    onOpenStorage: () -> Unit = {},
    onScanDocument: () -> Unit = {},
    onImportDocument: () -> Unit = {},
    onImportImages: () -> Unit = {},
    onLoadSample: () -> Unit = {},
    onStartBlankDocument: () -> Unit = {},
    onOpenBarCustomizer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val glassBorder = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val capsuleShape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(34.dp)

    val callbacks = remember(
        onSelectRecents, onSelectDrafts, onOpenCreate, onOpenSettings, onStartSearch,
        onOpenFilterMenu, onDirectPrint, onOpenHandbook, onOpenStorage, onScanDocument,
        onImportDocument, onImportImages, onLoadSample, onStartBlankDocument, onOpenBarCustomizer
    ) {
        HomeActionCallbacks(
            onSelectRecents = onSelectRecents,
            onSelectDrafts = onSelectDrafts,
            onOpenCreate = onOpenCreate,
            onOpenSettings = onOpenSettings,
            onStartSearch = onStartSearch,
            onOpenFilter = onOpenFilterMenu,
            onDirectPrint = onDirectPrint,
            onOpenHandbook = onOpenHandbook,
            onOpenStorage = onOpenStorage,
            onScanDocument = onScanDocument,
            onImportDocument = onImportDocument,
            onImportImages = onImportImages,
            onLoadSample = onLoadSample,
            onStartBlankDocument = onStartBlankDocument,
            onOpenBarCustomizer = onOpenBarCustomizer
        )
    }

    val effectiveBottomActions = remember(bottomBarActions) {
        if (bottomBarActions.isEmpty() || bottomBarActions == HomeBarItem.DEFAULT_BOTTOM_BAR) {
            listOf(
                HomeBarItem.TAB_RECENTS.id,
                HomeBarItem.TAB_DRAFTS.id,
                HomeBarItem.NEW_PROJECT_FAB.id,
                HomeBarItem.SETTINGS.id
            )
        } else {
            bottomBarActions
        }
    }
    val useScroll = effectiveBottomActions.size > 4
    val reducedMotion = rememberIsReducedMotionEnabled()
    val activeSlotIndex = remember(effectiveBottomActions, selectedTab) {
        effectiveBottomActions.indexOfFirst { actionId ->
            (actionId == HomeBarItem.TAB_RECENTS.id && selectedTab == HomeTab.RECENTS) ||
                (actionId == HomeBarItem.TAB_DRAFTS.id && selectedTab == HomeTab.DRAFTS)
        }
    }
    val useSlidingIndicator = !useScroll && activeSlotIndex >= 0 && effectiveBottomActions.isNotEmpty()
    val indicatorSlotState = animateFloatAsState(
        targetValue = activeSlotIndex.coerceAtLeast(0).toFloat(),
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.tactileOvershoot),
        label = "bottom_capsule_sliding_slot"
    )

    ProvideClampedFontScale(maxScale = 1.22f) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .wrapContentHeight()
        ) {
            if (isLiquid) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f)
                        .liquidFrostedPanel(cornerRadius = 34.dp, borderAlpha = 0.45f, isButton = false)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isLightTone) 0.58f else 0.18f),
                                    Color.White.copy(alpha = if (isLightTone) 0.36f else 0.10f)
                                )
                            ),
                            capsuleShape
                        )
                        .border(1.2.dp, glassBorder, capsuleShape)
                )
            } else {
                val materialBlur = LocalMaterialBlurEnabled.current
                if (materialBlur) {
                    Material3ExpressiveBlurBackdrop(
                        modifier = Modifier
                            .matchParentSize()
                            .zIndex(0f),
                        cornerRadius = 34.dp,
                        baseColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        accentColor = MaterialTheme.colorScheme.primary,
                        blurRadius = 28.dp
                    )
                }
                Surface(
                    shape = capsuleShape,
                    color = themedFloatingGlassTintColor(
                        defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        isFloatingBar = true
                    ),
                    border = when {
                        materialBlur -> BorderStroke(1.dp, glassBorder)
                        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        else -> BorderStroke(1.dp, themedSettingsBorderColor())
                    },
                    shadowElevation = if (materialBlur) 0.dp else 4.dp,
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f)
                ) {}
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(1f)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                if (useSlidingIndicator) {
                    val slotWidthDp = maxWidth / effectiveBottomActions.size
                    val slotWidthPx = with(LocalDensity.current) { slotWidthDp.toPx() }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .zIndex(0f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(slotWidthDp)
                                .graphicsLayer {
                                    translationX = indicatorSlotState.value * slotWidthPx
                                }
                                .padding(horizontal = 2.dp)
                                .then(
                                    when {
                                        isLiquid && !isLightTone -> Modifier.background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.44f),
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                                    Color.Transparent
                                                )
                                            ),
                                            dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(26.dp)
                                        )
                                        else -> Modifier.background(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(26.dp)
                                        )
                                    }
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                        .then(if (useScroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (useScroll) Arrangement.spacedBy(4.dp) else Arrangement.SpaceEvenly
                ) {
                    effectiveBottomActions.forEach { actionId ->
                        val itemModifier = if (useScroll) {
                            Modifier.widthIn(min = 74.dp)
                        } else {
                            Modifier.weight(1f)
                        }
                        if (actionId == HomeBarItem.FILTER_SORT.id) {
                            var showBottomFilterMenu by remember { mutableStateOf(false) }
                            val isFilterActive = selectedCategory != ProjectCategoryFilter.ALL || sortOrder != ProjectSortOrder.DATE_DESC
                            Box(modifier = itemModifier) {
                                BottomCapsuleNavItem(
                                    label = tr("Filter"),
                                    icon = Icons.Default.FilterList,
                                    isSelected = isFilterActive,
                                    badgeCount = 0,
                                    isLiquid = isLiquid,
                                    isLightTone = isLightTone,
                                    isLightSurface = isLightSurface,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showBottomFilterMenu = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_bottom_filter_button")
                                )
                                HomeFilterSortDropdown(
                                    expanded = showBottomFilterMenu,
                                    onDismiss = { showBottomFilterMenu = false },
                                    selectedCategory = selectedCategory,
                                    sortOrder = sortOrder,
                                    onSelectCategory = {
                                        onSelectCategory(it)
                                        showBottomFilterMenu = false
                                    },
                                    onSelectSort = {
                                        onSelectSort(it)
                                        showBottomFilterMenu = false
                                    }
                                )
                            }
                        } else {
                            val spec = HomeActionRouter.specFor(actionId) ?: return@forEach
                            val isSelected = (actionId == HomeBarItem.TAB_RECENTS.id && selectedTab == HomeTab.RECENTS) ||
                                (actionId == HomeBarItem.TAB_DRAFTS.id && selectedTab == HomeTab.DRAFTS)
                            val badge = if (actionId == HomeBarItem.TAB_DRAFTS.id) draftsCount else 0
                            val showLocal = if (actionId == HomeBarItem.TAB_RECENTS.id || actionId == HomeBarItem.TAB_DRAFTS.id) {
                                !useSlidingIndicator
                            } else {
                                true
                            }
                            BottomCapsuleNavItem(
                                label = tr(spec.label),
                                icon = if (isSelected) spec.icon else spec.unselectedIcon,
                                isSelected = isSelected,
                                badgeCount = badge,
                                isLiquid = isLiquid,
                                isLightTone = isLightTone,
                                isLightSurface = isLightSurface,
                                showLocalPill = showLocal,
                                onClick = {
                                    haptic.performHapticFeedback(
                                        if (spec.isStrongHaptic) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                    )
                                    HomeActionRouter.dispatch(actionId, callbacks)
                                },
                                modifier = itemModifier.testTag(spec.testTag)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomCapsuleNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    badgeCount: Int,
    isLiquid: Boolean,
    isLightTone: Boolean,
    isLightSurface: Boolean,
    showLocalPill: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val reducedMotion = rememberIsReducedMotionEnabled()

    val iconLiftState = animateFloatAsState(
        targetValue = if (isSelected && !reducedMotion) -1.5f else 0f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatial),
        label = "capsule_icon_lift"
    )
    val localPillAlphaState = animateFloatAsState(
        targetValue = if (isSelected && showLocalPill) 1f else 0f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.navigationFade),
        label = "capsule_local_pill_alpha"
    )

    val activeTint = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.primary
    val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) activeTint else inactiveTint,
        animationSpec = ExpressiveMotion.effects,
        label = "capsule_item_color"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .tactileSpringPress(
                interactionSource = interactionSource,
                pressedScale = 0.94f,
                liquidHighlightAlpha = 0.14f
            )
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(26.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (showLocalPill && localPillAlphaState.value > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = localPillAlphaState.value }
                    .then(
                        when {
                            isLiquid && !isLightTone -> Modifier.background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.44f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        Color.Transparent
                                    )
                                ),
                                dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(26.dp)
                            )
                            else -> Modifier
                                .padding(horizontal = 2.dp)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(26.dp)
                                )
                        }
                    )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .graphicsLayer {
                        translationY = iconLiftState.value * density
                    }
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isSelected && isLiquid && !isLightTone) Color(0xFF93C5FD) else contentColor,
                    modifier = Modifier.size(22.dp)
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = badgeCount > 0,
                    enter = if (reducedMotion) fadeIn(tween(80)) else scaleIn(animationSpec = ExpressiveMotion.tactileOvershoot) + fadeIn(ExpressiveMotion.navigationFade),
                    exit = if (reducedMotion) fadeOut(tween(80)) else scaleOut(animationSpec = androidx.compose.animation.core.tween(110)) + fadeOut(tween(110)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-2).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDC2626))
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Floating vertical navigation rail for Landscape & Wide-Screen Home Studio
 * in Material 3 Expressive (solid opaque) & Liquid Glass (frosted translucent) styles.
 */
@Composable
fun ExpressiveLandscapeNavigationRail(
    selectedTab: HomeTab,
    recentsCount: Int,
    draftsCount: Int,
    bottomBarActions: List<String> = HomeBarItem.DEFAULT_BOTTOM_BAR,
    onSelectRecents: () -> Unit,
    onSelectDrafts: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleVisualStyle: () -> Unit = {},
    onStartSearch: () -> Unit = {},
    selectedCategory: ProjectCategoryFilter = ProjectCategoryFilter.ALL,
    sortOrder: ProjectSortOrder = ProjectSortOrder.DATE_DESC,
    onSelectCategory: (ProjectCategoryFilter) -> Unit = {},
    onSelectSort: (ProjectSortOrder) -> Unit = {},
    onDirectPrint: () -> Unit = {},
    onOpenHandbook: () -> Unit = {},
    onOpenStorage: () -> Unit = {},
    onScanDocument: () -> Unit = {},
    onImportDocument: () -> Unit = {},
    onImportImages: () -> Unit = {},
    onLoadSample: () -> Unit = {},
    onStartBlankDocument: () -> Unit = {},
    onOpenBarCustomizer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val glassBorder = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val railShape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(28.dp)

    val callbacks = remember(
        onSelectRecents, onSelectDrafts, onOpenCreate, onOpenSettings, onStartSearch,
        onDirectPrint, onOpenHandbook, onOpenStorage, onScanDocument, onImportDocument,
        onImportImages, onLoadSample, onStartBlankDocument, onOpenBarCustomizer
    ) {
        HomeActionCallbacks(
            onSelectRecents = onSelectRecents,
            onSelectDrafts = onSelectDrafts,
            onOpenCreate = onOpenCreate,
            onOpenSettings = onOpenSettings,
            onStartSearch = onStartSearch,
            onDirectPrint = onDirectPrint,
            onOpenHandbook = onOpenHandbook,
            onOpenStorage = onOpenStorage,
            onScanDocument = onScanDocument,
            onImportDocument = onImportDocument,
            onImportImages = onImportImages,
            onLoadSample = onLoadSample,
            onStartBlankDocument = onStartBlankDocument,
            onOpenBarCustomizer = onOpenBarCustomizer
        )
    }

    val effectiveRailActions = remember(bottomBarActions) {
        if (bottomBarActions.isEmpty() || bottomBarActions == HomeBarItem.DEFAULT_BOTTOM_BAR) {
            listOf(
                HomeBarItem.TAB_RECENTS.id,
                HomeBarItem.TAB_DRAFTS.id,
                HomeBarItem.NEW_PROJECT_FAB.id,
                HomeBarItem.SETTINGS.id
            )
        } else {
            bottomBarActions
        }
    }

    ProvideClampedFontScale(maxScale = 1.16f) {
        BoxWithConstraints(
            modifier = modifier.fillMaxHeight()
        ) {
            val isCompactRailHeight = maxHeight < 440.dp
            val railWidth = if (isCompactRailHeight) 74.dp else 88.dp
        Box(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight()
        ) {
            if (isLiquid) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f)
                        .liquidFrostedPanel(cornerRadius = 28.dp, borderAlpha = 0.45f, isButton = false)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isLightTone) 0.56f else 0.17f),
                                    Color.White.copy(alpha = if (isLightTone) 0.34f else 0.09f)
                                )
                            ),
                            railShape
                        )
                        .border(1.2.dp, glassBorder, railShape)
                )
            } else {
                val materialBlur = LocalMaterialBlurEnabled.current
                if (materialBlur) {
                    Material3ExpressiveBlurBackdrop(
                        modifier = Modifier
                            .matchParentSize()
                            .zIndex(0f),
                        cornerRadius = 28.dp,
                        baseColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        accentColor = MaterialTheme.colorScheme.primary,
                        blurRadius = 28.dp
                    )
                }
                Surface(
                    shape = railShape,
                    color = themedFloatingGlassTintColor(
                        defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        isFloatingBar = true
                    ),
                    border = when {
                        materialBlur -> BorderStroke(1.dp, glassBorder)
                        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        else -> BorderStroke(1.dp, themedSettingsBorderColor())
                    },
                    shadowElevation = if (materialBlur) 0.dp else 8.dp,
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f)
                ) {}
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = if (isCompactRailHeight) 6.dp else 8.dp,
                        vertical = if (isCompactRailHeight) 8.dp else 12.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactRailHeight) 4.dp else 8.dp)
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary

                effectiveRailActions.forEach { actionId ->
                    val itemMod = Modifier.fillMaxWidth()
                    when (actionId) {
                        HomeBarItem.NEW_PROJECT_FAB.id -> {
                            val createInteraction = remember { MutableInteractionSource() }
                            val createBg = if (isLiquid) {
                                Brush.linearGradient(
                                    listOf(
                                        primaryColor.copy(alpha = 0.85f),
                                        secondaryColor.copy(alpha = 0.92f)
                                    )
                                )
                            } else {
                                Brush.linearGradient(listOf(primaryColor, secondaryColor))
                            }
                            val createFg = primaryColor.bestContrastingForeground()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .tactileSpringPress(
                                        interactionSource = createInteraction,
                                        pressedScale = 0.93f,
                                        liquidHighlightAlpha = 0.22f
                                    )
                                    .shadow(
                                        elevation = 5.dp,
                                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
                                        ambientColor = primaryColor,
                                        spotColor = primaryColor
                                    )
                                    .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp))
                                    .background(createBg)
                                    .border(
                                        width = if (isLiquid) 1.1.dp else 0.dp,
                                        brush = glassBorder,
                                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp)
                                    )
                                    .clickable(interactionSource = createInteraction, indication = null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenCreate()
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag("floating_new_file_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = tr("Start New Document"),
                                        tint = createFg,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = tr("Create"),
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = createFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        HomeBarItem.FILTER_SORT.id -> {
                            var showRailFilterMenu by remember { mutableStateOf(false) }
                            val isFilterActive = selectedCategory != ProjectCategoryFilter.ALL || sortOrder != ProjectSortOrder.DATE_DESC
                            Box(modifier = itemMod) {
                                BottomCapsuleNavItem(
                                    label = tr("Filter"),
                                    icon = Icons.Default.FilterList,
                                    isSelected = isFilterActive,
                                    badgeCount = 0,
                                    isLiquid = isLiquid,
                                    isLightTone = isLightTone,
                                    isLightSurface = isLightSurface,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showRailFilterMenu = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_rail_filter_button")
                                )
                                HomeFilterSortDropdown(
                                    expanded = showRailFilterMenu,
                                    onDismiss = { showRailFilterMenu = false },
                                    selectedCategory = selectedCategory,
                                    sortOrder = sortOrder,
                                    onSelectCategory = {
                                        onSelectCategory(it)
                                        showRailFilterMenu = false
                                    },
                                    onSelectSort = {
                                        onSelectSort(it)
                                        showRailFilterMenu = false
                                    }
                                )
                            }
                        }
                        else -> {
                            val spec = HomeActionRouter.specFor(actionId) ?: return@forEach
                            val isSelected = (actionId == HomeBarItem.TAB_RECENTS.id && selectedTab == HomeTab.RECENTS) ||
                                (actionId == HomeBarItem.TAB_DRAFTS.id && selectedTab == HomeTab.DRAFTS)
                            val badge = if (actionId == HomeBarItem.TAB_DRAFTS.id) draftsCount else 0
                            val railLabel = if (actionId == HomeBarItem.HANDBOOK.id) tr("Guide") else tr(spec.label)
                            val railTestTag = if (spec.testTag.startsWith("home_bottom_")) {
                                spec.testTag.replace("home_bottom_", "home_rail_")
                            } else {
                                spec.testTag
                            }
                            BottomCapsuleNavItem(
                                label = railLabel,
                                icon = if (isSelected) spec.icon else spec.unselectedIcon,
                                isSelected = isSelected,
                                badgeCount = badge,
                                isLiquid = isLiquid,
                                isLightTone = isLightTone,
                                isLightSurface = isLightSurface,
                                showLocalPill = true,
                                onClick = {
                                    haptic.performHapticFeedback(
                                        if (spec.isStrongHaptic) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                    )
                                    HomeActionRouter.dispatch(actionId, callbacks)
                                },
                                modifier = itemMod.testTag(railTestTag)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
