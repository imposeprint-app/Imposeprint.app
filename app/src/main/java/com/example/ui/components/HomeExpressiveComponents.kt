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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.DraftItem
import com.example.model.HomeBarItem
import com.example.model.RecentItem
import com.example.ui.HomeTab
import com.example.ui.ProjectCategoryFilter
import com.example.ui.ProjectSortOrder
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LiquidDropdownMenu
import com.example.ui.theme.LiquidDropdownMenuItem
import com.example.ui.theme.LocalIsCustomTheme
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFloatingGlassTintColor
import com.example.util.tr
import kotlin.math.roundToInt

/**
 * Sweeping pastel/tonal organic accent shapes behind the header and backdrop in Material 3 Expressive.
 * Also adds subtle ambient radial glows in dark mode when Material Blur is enabled so frosted tiles refract gentle color.
 */
@Composable
fun ExpressiveHeaderBackdrop(
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f

    if (isLiquid || isPureWhite) return
    if (!isLightSurface && !materialBlurEnabled) return

    val primaryBlob = MaterialTheme.colorScheme.primary
    val secondaryBlob = MaterialTheme.colorScheme.tertiary
    val primaryPeakAlpha = if (isLightSurface) 0.11f else 0.08f
    val primaryMidAlpha = if (isLightSurface) 0.04f else 0.03f
    val secondaryPeakAlpha = if (isLightSurface) 0.08f else 0.06f
    val secondaryMidAlpha = if (isLightSurface) 0.03f else 0.02f

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val primaryCenter = Offset(w * 0.58f, -w * 0.14f)
                val primaryRadius = (w * 0.58f).coerceAtLeast(1f)
                val primaryBrush = Brush.radialGradient(
                    colors = listOf(
                        primaryBlob.copy(alpha = primaryPeakAlpha),
                        primaryBlob.copy(alpha = primaryMidAlpha),
                        primaryBlob.copy(alpha = 0f)
                    ),
                    center = primaryCenter,
                    radius = primaryRadius
                )
                val secondaryCenter = Offset(w * 0.96f, w * 0.04f)
                val secondaryRadius = (w * 0.44f).coerceAtLeast(1f)
                val secondaryBrush = Brush.radialGradient(
                    colors = listOf(
                        secondaryBlob.copy(alpha = secondaryPeakAlpha),
                        secondaryBlob.copy(alpha = secondaryMidAlpha),
                        secondaryBlob.copy(alpha = 0f)
                    ),
                    center = secondaryCenter,
                    radius = secondaryRadius
                )
                onDrawBehind {
                    drawCircle(brush = primaryBrush, radius = primaryRadius, center = primaryCenter)
                    drawCircle(brush = secondaryBrush, radius = secondaryRadius, center = secondaryCenter)
                }
            }
    )
}

/**
 * Brand header inspired by the Material 3 Expressive / Liquid Glass hero header:
 * Rounded squircle brand icon, bold title + tagline, quick style switcher (M3 Expressive <-> Liquid Glass),
 * and circular Search button (expands smoothly into search & filter bar).
 */
@Composable
fun ExpressiveGlassHeader(
    isSearchActive: Boolean,
    searchQuery: String,
    selectedTab: HomeTab,
    selectedCategory: ProjectCategoryFilter,
    sortOrder: ProjectSortOrder,
    showFilterSortMenu: Boolean,
    topBarActions: List<String> = HomeBarItem.DEFAULT_TOP_BAR,
    bottomBarActions: List<String> = HomeBarItem.DEFAULT_BOTTOM_BAR,
    onCloseSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onStartSearch: () -> Unit,
    onOpenFilterMenu: () -> Unit,
    onDismissFilterMenu: () -> Unit,
    onSelectCategory: (ProjectCategoryFilter) -> Unit,
    onSelectSort: (ProjectSortOrder) -> Unit,
    onToggleVisualStyle: () -> Unit,
    onOpenBackgroundInfographics: () -> Unit = {},
    onOpenBarCustomizer: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenStorage: () -> Unit = {},
    onDirectPrint: () -> Unit = {},
    onDirectPrintDoublePress: (() -> Unit)? = null,
    onOpenHandbook: () -> Unit = {},
    onScanDocument: () -> Unit = {},
    onImportDocument: () -> Unit = {},
    onImportImages: () -> Unit = {},
    onLoadSample: () -> Unit = {},
    onStartBlankDocument: () -> Unit = {},
    onSelectRecents: () -> Unit = {},
    onSelectDrafts: () -> Unit = {},
    onOpenCreate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val glassBorder = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    val titleColor = when {
        isLiquid && !isLightTone -> Color.White
        else -> MaterialTheme.colorScheme.onBackground
    }
    val subtitleColor = when {
        isLiquid && !isLightTone -> Color.White.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val reducedMotion = rememberIsReducedMotionEnabled()

    AnimatedContent(
        targetState = isSearchActive,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(90)) togetherWith fadeOut(tween(90))
            } else {
                val toSearch = targetState
                (slideInHorizontally(animationSpec = ExpressiveMotion.navigationOffset) { if (toSearch) it / 7 else -it / 7 } +
                    fadeIn(ExpressiveMotion.navigationFade)) togetherWith
                    (slideOutHorizontally(animationSpec = ExpressiveMotion.navigationOffset) { if (toSearch) -it / 7 else it / 7 } +
                        fadeOut(ExpressiveMotion.fastSpatial))
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        label = "expressive_header_transition"
    ) { searching ->
        if (searching) {
            val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
            Box(modifier = Modifier.fillMaxWidth()) {
                if (isLiquid) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .zIndex(0f)
                            .liquidFrostedPanel(cornerRadius = 26.dp, borderAlpha = 0.42f, isButton = false, useBackgroundOnly = true)
                            .border(1.dp, glassBorder, RoundedCornerShape(26.dp))
                    )
                } else if (isM3BlurActive) {
                    Material3ExpressiveBlurBackdrop(
                        modifier = Modifier
                            .matchParentSize()
                            .zIndex(0f),
                        cornerRadius = 20.dp,
                        baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        accentColor = MaterialTheme.colorScheme.primary,
                        useBackgroundOnly = true,
                        blurRadius = 24.dp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = themedFloatingGlassTintColor(
                        defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        isFloatingBar = true
                    ),
                    border = when {
                        isLiquid -> null
                        isM3BlurActive -> BorderStroke(1.dp, glassBorder)
                        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f))
                    },
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onCloseSearch,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Close search"),
                                tint = titleColor
                            )
                        }

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            textStyle = TextStyle(
                                color = titleColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.primary),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                                .testTag("home_search_bar"),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = if (selectedTab == HomeTab.RECENTS) tr("Search exported PDFs…") else tr("Search saved drafts…"),
                                        color = subtitleColor.copy(alpha = 0.72f),
                                        fontSize = 14.5.sp
                                    )
                                }
                                innerTextField()
                            }
                        )

                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = onClearSearch, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = tr("Clear"),
                                    tint = colorful.rose,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Box {
                            val isFiltered = selectedCategory != ProjectCategoryFilter.ALL || sortOrder != ProjectSortOrder.DATE_DESC
                            IconButton(
                                onClick = onOpenFilterMenu,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_filter_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = tr("Filter & Sort"),
                                    tint = if (isFiltered) colorful.primary else titleColor.copy(alpha = 0.85f)
                                )
                            }

                            HomeFilterSortDropdown(
                                expanded = showFilterSortMenu,
                                selectedCategory = selectedCategory,
                                sortOrder = sortOrder,
                                onDismiss = onDismissFilterMenu,
                                onSelectCategory = onSelectCategory,
                                onSelectSort = onSelectSort
                            )
                        }
                    }
                }
            }
        } else {
            val effectiveTopActions = remember(topBarActions) {
                topBarActions.ifEmpty { HomeBarItem.DEFAULT_TOP_BAR }
            }
            val effectiveBottomActionsSet = remember(bottomBarActions) {
                if (bottomBarActions.isEmpty() || bottomBarActions == HomeBarItem.DEFAULT_BOTTOM_BAR) {
                    setOf(
                        HomeBarItem.TAB_RECENTS.id,
                        HomeBarItem.TAB_DRAFTS.id,
                        HomeBarItem.NEW_PROJECT_FAB.id,
                        HomeBarItem.SETTINGS.id
                    )
                } else {
                    bottomBarActions.toSet()
                }
            }
            val showSearchInHeader = HomeBarItem.SEARCH.id in effectiveTopActions
            // Avoid rendering duplicate top-bar chips for actions already pinned in the bottom bar / rail
            val secondaryTopActions = remember(effectiveTopActions, effectiveBottomActionsSet) {
                effectiveTopActions.filter { actionId ->
                    actionId != HomeBarItem.SEARCH.id && actionId !in effectiveBottomActionsSet
                }
            }
            val isFiltered = selectedCategory != ProjectCategoryFilter.ALL || sortOrder != ProjectSortOrder.DATE_DESC

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Compact Brand Emblem + Title & Subtle Tagline
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenBarCustomizer()
                            }
                    ) {
                        ExpressiveAppMarkBadge(isLiquid = isLiquid, isLightTone = isLightTone)

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = tr("ImposePrint"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr("Impose. Scan. Print."),
                                style = MaterialTheme.typography.bodySmall,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right: Clean circular style switch & Search button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeaderVisualStyleModePill(
                            isLiquid = isLiquid,
                            isLightTone = isLightTone,
                            isPureWhite = isPureWhite,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleVisualStyle()
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenBackgroundInfographics()
                            },
                            modifier = Modifier.testTag("home_style_toggle_button")
                        )

                        if (showSearchInHeader) {
                            StudioCircleActionButton(
                                icon = Icons.Default.Search,
                                contentDescription = tr("Search"),
                                tint = titleColor,
                                size = 48.dp,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onStartSearch()
                                },
                                modifier = Modifier.testTag("home_search_button")
                            )
                        }
                    }
                }

                // Customizable Top Bar Actions Strip (respects HomeBarCustomizerDialog)
                if (secondaryTopActions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        secondaryTopActions.forEach { actionId ->
                            when (actionId) {
                                HomeBarItem.FILTER_SORT.id -> {
                                    Box {
                                        HeaderCustomActionPill(
                                            label = tr("Filter"),
                                            icon = Icons.Default.FilterList,
                                            iconTint = if (isFiltered) colorful.primary else titleColor,
                                            isActive = isFiltered,
                                            isLiquid = isLiquid,
                                            isLightTone = isLightTone,
                                            isPureWhite = isPureWhite,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenFilterMenu()
                                            },
                                            modifier = Modifier.testTag("home_filter_button")
                                        )
                                        HomeFilterSortDropdown(
                                            expanded = showFilterSortMenu,
                                            selectedCategory = selectedCategory,
                                            sortOrder = sortOrder,
                                            onDismiss = onDismissFilterMenu,
                                            onSelectCategory = onSelectCategory,
                                            onSelectSort = onSelectSort
                                        )
                                    }
                                }
                                HomeBarItem.DIRECT_PRINT.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Print"),
                                        icon = Icons.Default.Print,
                                        iconTint = colorful.emerald,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onDirectPrint()
                                        },
                                        onDoubleClick = onDirectPrintDoublePress?.let { dbl ->
                                            {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                dbl()
                                            }
                                        },
                                        modifier = Modifier.testTag("home_direct_print_button")
                                    )
                                }
                                HomeBarItem.HANDBOOK.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Handbook"),
                                        icon = Icons.AutoMirrored.Filled.MenuBook,
                                        iconTint = colorful.violet,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenHandbook()
                                        },
                                        modifier = Modifier.testTag("home_handbook_button")
                                    )
                                }
                                HomeBarItem.STORAGE.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Storage"),
                                        icon = Icons.Default.Storage,
                                        iconTint = colorful.amber,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenStorage()
                                        },
                                        modifier = Modifier.testTag("home_storage_button")
                                    )
                                }
                                HomeBarItem.SCAN_PAGES.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Scan"),
                                        icon = Icons.Default.CameraAlt,
                                        iconTint = colorful.cyan,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onScanDocument()
                                        },
                                        modifier = Modifier.testTag("home_top_scan_button")
                                    )
                                }
                                HomeBarItem.IMPORT_PDF.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Import Files"),
                                        icon = Icons.Default.PictureAsPdf,
                                        iconTint = colorful.coral,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onImportDocument()
                                        },
                                        modifier = Modifier.testTag("home_top_import_pdf_button")
                                    )
                                }
                                HomeBarItem.IMPORT_PHOTOS.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Photos"),
                                        icon = Icons.Default.Image,
                                        iconTint = colorful.emerald,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onImportImages()
                                        },
                                        modifier = Modifier.testTag("home_top_import_photos_button")
                                    )
                                }
                                HomeBarItem.TRY_SAMPLE.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Sample"),
                                        icon = PageWeaverIcons.SamplePublication,
                                        iconTint = colorful.amber,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onLoadSample()
                                        },
                                        modifier = Modifier.testTag("home_top_sample_button")
                                    )
                                }
                                HomeBarItem.BLANK_DOC.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Blank"),
                                        icon = Icons.AutoMirrored.Filled.NoteAdd,
                                        iconTint = colorful.cyan,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStartBlankDocument()
                                        },
                                        modifier = Modifier.testTag("home_top_blank_button")
                                    )
                                }
                                HomeBarItem.CUSTOMIZE_BARS.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Customize"),
                                        icon = Icons.Default.Dashboard,
                                        iconTint = colorful.indigo,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenBarCustomizer()
                                        },
                                        modifier = Modifier.testTag("home_top_customize_bars_button")
                                    )
                                }
                                HomeBarItem.SETTINGS.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Settings"),
                                        icon = Icons.Default.Settings,
                                        iconTint = colorful.primary,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenSettings()
                                        },
                                        modifier = Modifier.testTag("home_top_settings_button")
                                    )
                                }
                                HomeBarItem.TAB_RECENTS.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Recents"),
                                        icon = Icons.Default.History,
                                        iconTint = colorful.cyan,
                                        isActive = selectedTab == HomeTab.RECENTS,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectRecents()
                                        }
                                    )
                                }
                                HomeBarItem.TAB_DRAFTS.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Drafts"),
                                        icon = Icons.Default.Drafts,
                                        iconTint = colorful.emerald,
                                        isActive = selectedTab == HomeTab.DRAFTS,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectDrafts()
                                        }
                                    )
                                }
                                HomeBarItem.NEW_PROJECT_FAB.id -> {
                                    HeaderCustomActionPill(
                                        label = tr("Create"),
                                        icon = Icons.Default.Add,
                                        iconTint = colorful.primary,
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        isPureWhite = isPureWhite,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenCreate()
                                        }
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

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HeaderCustomActionPill(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    isLiquid: Boolean,
    isLightTone: Boolean,
    isPureWhite: Boolean,
    isActive: Boolean = false,
    onClick: () -> Unit,
    onDoubleClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val glassBorder = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isActive)
    val interactionSource = remember { MutableInteractionSource() }
    val targetPillBg = when {
        isActive && isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.72f else 0.28f)
        isActive -> MaterialTheme.colorScheme.primaryContainer
        else -> themedFloatingGlassTintColor(MaterialTheme.colorScheme.surfaceContainerHigh, isFloatingBar = true)
    }
    val pillBg by animateColorAsState(
        targetValue = targetPillBg,
        animationSpec = ExpressiveMotion.effects,
        label = "header_pill_bg"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isLiquid && !isLightTone -> Color.White
            isActive -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ExpressiveMotion.effects,
        label = "header_pill_text"
    )
    Surface(
        shape = CircleShape,
        color = pillBg,
        border = when {
            isLiquid || (isM3BlurActive && !isActive) -> BorderStroke(1.dp, glassBorder)
            isPureWhite -> BorderStroke(1.dp, if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            else -> BorderStroke(1.dp, if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        },
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .tactileSpringPress(
                interactionSource = interactionSource,
                pressedScale = 0.95f,
                liquidHighlightAlpha = 0.14f
            )
            .clip(CircleShape)
            .then(
                if (!isActive && (isLiquid || isM3BlurActive)) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 24.dp,
                        shape = CircleShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else Modifier
            )
            .then(
                if (onDoubleClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onDoubleClick = onDoubleClick
                    )
                } else {
                    Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isLiquid && !isLightTone && !isActive) Color.White.copy(alpha = 0.92f) else iconTint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExpressiveAppMarkBadge(
    isLiquid: Boolean,
    isLightTone: Boolean
) {
    PageWeaverBrandIcon(
        size = 42.dp,
        cornerRadius = 13.dp
    )
}

/**
 * Clean 48dp circular visual style button (Material 3 Expressive <-> Liquid Glass)
 * so the Home top bar stays serene and uncluttered without a noisy text pill.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HeaderVisualStyleModePill(
    isLiquid: Boolean,
    isLightTone: Boolean,
    isPureWhite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)
    val interactionSource = remember { MutableInteractionSource() }
    val pillBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
        isFloatingBar = true
    )
    val fgColor = when {
        isLiquid && !isLightTone -> Color.White
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .tactileSpringPress(
                interactionSource = interactionSource,
                pressedScale = 0.94f,
                liquidHighlightAlpha = 0.14f
            )
            .clip(CircleShape)
            .android16BackdropBlur(
                cornerRadius = 24.dp,
                shape = CircleShape,
                useBackgroundOnly = true,
                isButton = true
            )
            .background(pillBg, CircleShape)
            .then(
                when {
                    isLiquid || isM3BlurActive -> Modifier.border(1.dp, specularRim, CircleShape)
                    else -> Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f), CircleShape)
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isLiquid) Icons.Default.AutoAwesome else Icons.Default.Layers,
            contentDescription = if (isLiquid) tr("Switch theme style or hold for Background Infographics") else tr("Switch theme style or hold for Background Infographics"),
            tint = fgColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun HomeFilterSortDropdown(
    expanded: Boolean,
    selectedCategory: ProjectCategoryFilter,
    sortOrder: ProjectSortOrder,
    onDismiss: () -> Unit,
    onSelectCategory: (ProjectCategoryFilter) -> Unit,
    onSelectSort: (ProjectSortOrder) -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val primaryTint = MaterialTheme.colorScheme.primary
    val neutralTint = MaterialTheme.colorScheme.onSurfaceVariant

    LiquidDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(18.dp)
    ) {
        Text(
            text = tr("Category"),
            style = MaterialTheme.typography.labelSmall,
            color = primaryTint,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
        ProjectCategoryFilter.entries.forEach { category ->
            val isSelected = selectedCategory == category
            LiquidDropdownMenuItem(
                text = {
                    Text(
                        text = tr(category.label),
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                isSelected = isSelected,
                leadingIcon = {
                    Icon(
                        imageVector = when (category) {
                            ProjectCategoryFilter.ALL -> Icons.Default.DoneAll
                            ProjectCategoryFilter.BOOKLETS -> PageWeaverIcons.BookletFold
                            ProjectCategoryFilter.GRID_N_UP -> PageWeaverIcons.FourUpGrid
                            ProjectCategoryFilter.CARDS -> PageWeaverIcons.StepAndRepeat
                        },
                        contentDescription = null,
                        tint = if (isSelected) primaryTint else neutralTint,
                        modifier = Modifier.size(16.dp)
                    )
                },
                trailingIcon = if (isSelected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = primaryTint) }
                } else null,
                onClick = {
                    onSelectCategory(category)
                    onDismiss()
                }
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = if (isLiquid) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
        Text(
            text = tr("Sort Order"),
            style = MaterialTheme.typography.labelSmall,
            color = primaryTint,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
        ProjectSortOrder.entries.forEach { order ->
            val isSelected = sortOrder == order
            LiquidDropdownMenuItem(
                text = {
                    Text(
                        text = tr(order.label),
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                isSelected = isSelected,
                leadingIcon = {
                    Icon(
                        Icons.AutoMirrored.Filled.Sort,
                        contentDescription = null,
                        tint = if (isSelected) primaryTint else neutralTint,
                        modifier = Modifier.size(16.dp)
                    )
                },
                trailingIcon = if (isSelected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = primaryTint) }
                } else null,
                onClick = {
                    onSelectSort(order)
                    onDismiss()
                }
            )
        }
    }
}

/**
 * Unified, thinkable Studio Intent Hub for HomeScreen.
 * Organizes the 4 primary everyday workflows into a clean 2x2 visual intent grid:
 *   1. Import (PDF, Word & Slides) — primary hero anchor
 *   2. Scan (Camera or Wi-Fi Printer)
 *   3. Smart Copy (1-Tap Scan -> Clean -> Print)
 *   4. Photos (Gallery images to PDF)
 * Followed by a single slim utility footer for Blank Page, All Tools, and live library/paper metrics.
 *
 * Strictly obeys Page Weaver's active theme (opaque M3 / Full Dark / Full Light; glass ONLY in Liquid Glass).
 */
@Composable
fun StudioLaunchCard(
    onImportFiles: () -> Unit,
    onImportPhotos: () -> Unit,
    onScanDocument: () -> Unit,
    onStartBlank: () -> Unit,
    onOpenCreateSheet: () -> Unit,
    onOpenSmartCopy: () -> Unit = {},
    recents: List<RecentItem> = emptyList(),
    drafts: List<DraftItem> = emptyList(),
    onOpenStorage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val glassBorder = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)
    val cardShape = RoundedCornerShape(22.dp)

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.76f) else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val hairlineColor = com.example.ui.theme.themedSettingsBorderColor()

    val totalDocs = recents.size + drafts.size
    val totalPages = remember(recents, drafts) {
        recents.sumOf { it.pageCount } + drafts.sumOf { it.pageCount }
    }
    val totalSheets = remember(recents, drafts) {
        recents.sumOf { it.sheetCount } + drafts.sumOf { it.sheetCount }
    }
    val paperSavedPct = remember(totalPages, totalSheets) {
        if (totalPages > 0 && totalSheets > 0 && totalPages > totalSheets) {
            (((totalPages - totalSheets).toFloat() / totalPages.toFloat()) * 100f).roundToInt().coerceIn(1, 95)
        } else {
            0
        }
    }

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .then(
                when {
                    isLiquid -> Modifier
                        .liquidFrostedPanel(cornerRadius = 22.dp, borderAlpha = 0.36f, isButton = false, useBackgroundOnly = true)
                        .background(
                            Color.White.copy(alpha = if (isLightTone) 0.48f else 0.14f),
                            cardShape
                        )
                        .border(1.dp, glassBorder, cardShape)
                    isM3BlurActive -> Modifier
                        .android16BackdropBlur(cornerRadius = 22.dp, shape = cardShape, useBackgroundOnly = true)
                        .background(themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow), cardShape)
                        .border(1.dp, glassBorder, cardShape)
                    isPureWhite -> Modifier
                        .background(Color(0xFFF8FAFC), cardShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), cardShape)
                    else -> Modifier
                        .background(themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow), cardShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f), cardShape)
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Primary Hero Intents — Import & Scan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioIntentTile(
                    title = tr("Import"),
                    subtitle = tr("PDF, DOCX & Docs"),
                    icon = Icons.Default.Add,
                    isHero = true,
                    isLiquid = isLiquid,
                    isLightTone = isLightTone,
                    isPureWhite = isPureWhite,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onImportFiles()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hero_get_started_button")
                )

                StudioIntentTile(
                    title = tr("Scan"),
                    subtitle = tr("Camera or Printer"),
                    icon = Icons.Default.DocumentScanner,
                    isHero = false,
                    isLiquid = isLiquid,
                    isLightTone = isLightTone,
                    isPureWhite = isPureWhite,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onScanDocument()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_scan")
                )
            }

            // Row 2: Secondary Core Intents — Smart Copy & Photos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioIntentTile(
                    title = tr("Smart Copy"),
                    subtitle = tr("Scan → Clean → Print"),
                    icon = Icons.Default.ContentCopy,
                    isHero = false,
                    isLiquid = isLiquid,
                    isLightTone = isLightTone,
                    isPureWhite = isPureWhite,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSmartCopy()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_cmd_smart_copy")
                )

                StudioIntentTile(
                    title = tr("Photos"),
                    subtitle = tr("Images to PDF"),
                    icon = Icons.Default.Image,
                    isHero = false,
                    isLiquid = isLiquid,
                    isLightTone = isLightTone,
                    isPureWhite = isPureWhite,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onImportPhotos()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_gallery")
                )
            }

            HorizontalDivider(thickness = 0.8.dp, color = hairlineColor)

            // Slim Utility Footer: Blank Page · All Tools · Compact Library Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioFooterChip(
                    label = tr("Blank"),
                    icon = Icons.AutoMirrored.Filled.NoteAdd,
                    iconTint = if (isLiquid && !isLightTone) Color.White else primaryColor,
                    textColor = titleColor,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStartBlank()
                    },
                    modifier = Modifier.testTag("quick_action_files")
                )

                StudioFooterChip(
                    label = tr("All Tools"),
                    icon = Icons.Default.GridView,
                    iconTint = if (isLiquid && !isLightTone) Color.White else primaryColor,
                    textColor = titleColor,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenCreateSheet()
                    },
                    modifier = Modifier.testTag("quick_actions_see_all")
                )

                Spacer(modifier = Modifier.weight(1f))

                if (totalDocs > 0) {
                    val metricsLabel = remember(totalDocs, paperSavedPct) {
                        if (paperSavedPct > 0) "$totalDocs · -$paperSavedPct%" else "$totalDocs"
                    }
                    val statsInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 34.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = statsInteraction,
                                indication = androidx.compose.material3.ripple(bounded = true)
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenStorage()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("home_stats_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = tr("Open Storage & Overview"),
                            tint = subColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = metricsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = subColor,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = subColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioIntentTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isHero: Boolean,
    isLiquid: Boolean,
    isLightTone: Boolean,
    isPureWhite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tileShape = RoundedCornerShape(16.dp)
    val glassBorder = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isHero)
    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary

    val bgColor = when {
        isHero && isLiquid -> primaryColor.copy(alpha = 0.86f)
        isHero -> primaryColor
        else -> com.example.ui.theme.themedSettingsSubCardColor()
    }
    val fgColor = when {
        isHero -> onPrimaryColor
        isLiquid && !isLightTone -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subColor = when {
        isHero -> onPrimaryColor.copy(alpha = 0.82f)
        isLiquid && !isLightTone -> Color.White.copy(alpha = 0.74f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val iconBadgeBg = when {
        isHero -> onPrimaryColor.copy(alpha = 0.20f)
        isLiquid && !isLightTone -> Color.White.copy(alpha = 0.16f)
        else -> primaryColor.copy(alpha = 0.12f)
    }
    val iconTint = when {
        isHero -> onPrimaryColor
        isLiquid && !isLightTone -> Color.White
        else -> primaryColor
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .tactileSpringPress(
                interactionSource = interactionSource,
                pressedScale = 0.96f,
                liquidHighlightAlpha = 0.14f
            )
            .clip(tileShape)
            .then(
                if (!isHero && (isLiquid || isM3BlurActive)) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 16.dp,
                        shape = tileShape,
                        useBackgroundOnly = true
                    )
                } else {
                    Modifier
                }
            )
            .background(bgColor, tileShape)
            .then(
                when {
                    isLiquid || (isM3BlurActive && !isHero) -> Modifier.border(0.9.dp, glassBorder, tileShape)
                    isPureWhite && !isHero -> Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), tileShape)
                    else -> Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBadgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioFooterChip(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .tactileSpringPress(interactionSource = interaction, pressedScale = 0.94f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
        )
    }
}

/**
 * Slim, unobtrusive studio library summary strip (replaces the oversized stats card & placeholder chart).
 * Displays real metrics only when the user has saved documents and opens Storage & Overview on tap.
 */
@Composable
fun StudioOverviewStrip(
    recents: List<RecentItem>,
    drafts: List<DraftItem>,
    onOpenStorage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalDocs = recents.size + drafts.size
    if (totalDocs == 0) return

    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val glassBorder = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)
    val interactionSource = remember { MutableInteractionSource() }

    val totalPages = remember(recents, drafts) {
        recents.sumOf { it.pageCount } + drafts.sumOf { it.pageCount }
    }
    val totalSheets = remember(recents, drafts) {
        recents.sumOf { it.sheetCount } + drafts.sumOf { it.sheetCount }
    }
    val paperSavedPct = remember(totalPages, totalSheets) {
        if (totalPages > 0 && totalSheets > 0 && totalPages > totalSheets) {
            (((totalPages - totalSheets).toFloat() / totalPages.toFloat()) * 100f).roundToInt().coerceIn(1, 95)
        } else {
            0
        }
    }

    val docsLabel = tr("docs")
    val pagesLabel = tr("pages")
    val paperSavedLabel = tr("paper saved")
    val summaryText = remember(totalDocs, totalPages, paperSavedPct, docsLabel, pagesLabel, paperSavedLabel) {
        buildString {
            append("$totalDocs $docsLabel · $totalPages $pagesLabel")
            if (paperSavedPct > 0) {
                append(" · $paperSavedPct% $paperSavedLabel")
            }
        }
    }

    val shape = RoundedCornerShape(16.dp)
    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = shape,
        color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
        border = when {
            isLiquid -> BorderStroke(0.9.dp, glassBorder)
            isM3BlurActive -> BorderStroke(1.dp, glassBorder)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.26f))
        },
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .tactileSpringPress(interactionSource = interactionSource, pressedScale = 0.985f)
            .clip(shape)
            .then(
                when {
                    isLiquid -> Modifier.liquidFrostedPanel(cornerRadius = 16.dp, useBackgroundOnly = true)
                    isM3BlurActive -> Modifier.android16BackdropBlur(cornerRadius = 16.dp, useBackgroundOnly = true)
                    else -> Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true)
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenStorage()
            }
            .testTag("home_stats_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Storage,
                contentDescription = null,
                tint = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = tr("Open Storage & Overview"),
                tint = subColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ExpressiveFloatingBottomBar, BottomCapsuleNavItem, and ExpressiveLandscapeNavigationRail
// moved to HomeExpressiveNavigationBars.kt using HomeActionRouter.



