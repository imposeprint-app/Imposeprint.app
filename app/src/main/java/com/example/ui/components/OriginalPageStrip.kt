package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.example.ui.theme.ExpressiveMotion
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.draw.rotate
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.liquidGlassBackdrop
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.StayCurrentLandscape
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PageItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OriginalPageStrip(
    pages: List<PageItem>,
    selectedPageId: String?,
    selectedPageIds: Set<String> = emptySet(),
    isVerticalSidebar: Boolean = false,
    onSelectPage: (String) -> Unit,
    onTogglePageSelection: (String) -> Unit = {},
    onSelectAllPages: () -> Unit = {},
    onClearPageSelection: () -> Unit = {},
    onImportMore: () -> Unit = {},
    onScanPages: () -> Unit = {},
    onImportPdfs: () -> Unit = onImportMore,
    onImportImages: () -> Unit = onImportMore,
    onMovePage: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    onMovePages: (movingIds: List<String>, toIndex: Int) -> Unit = { _, _ -> },
    onRotatePage: (pageId: String) -> Unit = {},
    onRotateSelectedPages: (degrees: Int) -> Unit = {},
    onDuplicateSelectedPages: () -> Unit = {},
    onDeleteSelectedPages: () -> Unit = {},
    onInsertBlankAt: (index: Int) -> Unit = {},
    onOpenOrganiser: () -> Unit = {},
    onSplitSpreads: () -> Unit = {},
    onNormalizeOrientations: () -> Unit = {},
    highlightedPageIds: Set<String> = emptySet(),
    highlightNonce: Int = 0,
    modifier: Modifier = Modifier
) {
    if (pages.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val reducedMotion = rememberIsReducedMotionEnabled()

    var isMultiSelectMode by remember { mutableStateOf(false) }
    var isStripCollapsed by remember { mutableStateOf(false) }
    var isSidebarCollapsed by remember { mutableStateOf(false) }

    // Drag-and-drop state
    var draggedIdx by remember { mutableStateOf<Int?>(null) }
    var targetIdx by remember { mutableStateOf<Int?>(null) }
    var isDraggingMulti by remember { mutableStateOf(false) }
    var autoScrollDirection by remember { mutableIntStateOf(0) } // -1 left, 0 none, +1 right

    var stripWidthPx by remember { mutableFloatStateOf(0f) }

    // LANDSCAPE MODE: Vertical Studio Sidebar
    if (isVerticalSidebar) {
        val adaptiveMetrics = com.example.ui.theme.LocalStudioAdaptiveMetrics.current
        val sidebarWidth by animateDpAsState(
            targetValue = if (isSidebarCollapsed) {
                if (adaptiveMetrics.isCompactHeight) 48.dp else 56.dp
            } else {
                if (adaptiveMetrics.isCompactHeight) 114.dp else 138.dp
            },
            animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatialDp),
            label = "sidebar_w"
        )

        val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
        val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
        val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
        val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
        val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
        val sidebarCorner = 22.dp
        val sidebarShape = RoundedCornerShape(sidebarCorner)
        val stripSurfaceColor = when {
            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.44f else 0.13f)
            isPureWhite -> Color(0xFFF8FAFC)
            else -> com.example.ui.theme.themedCardContainerColor(
                MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }
        val stripBorder = when {
            isLiquid -> BorderStroke(1.dp, specularRim)
            isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
        val selectedIndex = pages.indexOfFirst { it.id == selectedPageId }

        Surface(
            shape = sidebarShape,
            color = stripSurfaceColor,
            border = stripBorder,
            shadowElevation = if (isLiquid) 0.dp else 5.dp,
            modifier = modifier
                .width(sidebarWidth)
                .fillMaxHeight()
                .then(
                    if (isLiquid) {
                        Modifier.liquidFrostedPanel(cornerRadius = sidebarCorner, isButton = false)
                    } else Modifier
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top control: Toggle collapse/expand + Page counter badge
                ProvideClampedFontScale(maxScale = 1.18f) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sidebarChevronRot by animateFloatAsState(
                            targetValue = if (isSidebarCollapsed) 180f else 0f,
                            animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatial),
                            label = "sidebar_chevron_rot"
                        )
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isSidebarCollapsed = !isSidebarCollapsed
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("landscape_pages_sidebar_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = com.example.util.tr(if (isSidebarCollapsed) "Expand Sidebar" else "Collapse Sidebar"),
                                tint = if (isLiquid && !isLightTone) Color.White else colorful.cyan,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(sidebarChevronRot)
                            )
                        }

                        if (!isSidebarCollapsed) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.56f else 0.18f)
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                                border = if (isLiquid) BorderStroke(0.9.dp, specularRim) else null,
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Text(
                                    text = "${pages.size} ${com.example.util.tr("pgs")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = when {
                                        isLiquid && !isLightTone -> Color.White
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                if (!isSidebarCollapsed) {
                    // Studio Action Row: + Add Page | Multi-Select | Organise | Split Spreads
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        var showSidebarAddMenu by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = if (isPureWhite) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { showSidebarAddMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = com.example.util.tr("Add Page"),
                                        tint = colorful.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            AddPageDropdownMenu(
                                expanded = showSidebarAddMenu,
                                onDismissRequest = { showSidebarAddMenu = false },
                                onScanPages = onScanPages,
                                onImportPdfs = onImportPdfs,
                                onImportImages = onImportImages,
                                onInsertBlank = { onInsertBlankAt(pages.size) }
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (isMultiSelectMode) colorful.primary.copy(alpha = 0.22f) else if (isPureWhite) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(1.dp, if (isMultiSelectMode) colorful.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isMultiSelectMode) {
                                        isMultiSelectMode = false
                                        onClearPageSelection()
                                    } else {
                                        isMultiSelectMode = true
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isMultiSelectMode) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                    contentDescription = com.example.util.tr("Select"),
                                    tint = if (isMultiSelectMode) colorful.primary else colorful.violet,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (isPureWhite) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenOrganiser()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.GridView,
                                    contentDescription = com.example.util.tr("Organise"),
                                    tint = colorful.amber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (pages.any { it.isLandscape }) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { onSplitSpreads() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Crop,
                                        contentDescription = com.example.util.tr("Split Spreads"),
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Multi-select compact batch bar when active
                    val batchReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
                    val batchSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
                    AnimatedVisibility(
                        visible = isMultiSelectMode,
                        enter = expressiveSpringExpand(batchReducedMotion, batchSpeedScale),
                        exit = expressiveSpringShrink(batchReducedMotion, batchSpeedScale)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colorful.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colorful.primary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${selectedPageIds.size}/${pages.size}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colorful.primary,
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (selectedPageIds.size == pages.size) onClearPageSelection()
                                            else onSelectAllPages()
                                        },
                                        modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SelectAll,
                                            contentDescription = com.example.util.tr("All"),
                                            tint = colorful.cyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                if (selectedPageIds.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        IconButton(
                                            onClick = { onRotateSelectedPages(90) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 44.dp)
                                        ) {
                                            Icon(Icons.Default.RotateRight, contentDescription = com.example.util.tr("Rotate 90°"), tint = colorful.cyan, modifier = Modifier.size(15.dp))
                                        }
                                        IconButton(
                                            onClick = onDuplicateSelectedPages,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 44.dp)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = com.example.util.tr("Duplicate"), tint = colorful.emerald, modifier = Modifier.size(15.dp))
                                        }
                                        if (pages.size > selectedPageIds.size) {
                                            IconButton(
                                                onClick = onDeleteSelectedPages,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 44.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = com.example.util.tr("Delete"), tint = colorful.coral, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
                            val isSingleSelected = page.id == selectedPageId
                            val isMultiSelected = selectedPageIds.contains(page.id)
                            val isSelected = if (isMultiSelectMode) isMultiSelected else isSingleSelected

                            TrayPageThumbCard(
                                page = page,
                                index = index,
                                isSelected = isSelected,
                                isMultiSelectMode = isMultiSelectMode,
                                isDragged = false,
                                isTarget = false,
                                draggedCount = 1,
                                customWidth = 92.dp,
                                customHeight = 112.dp,
                                isRecentlyCropped = page.id in highlightedPageIds,
                                highlightNonce = highlightNonce,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isMultiSelectMode) {
                                        onTogglePageSelection(page.id)
                                    } else {
                                        onSelectPage(page.id)
                                    }
                                },
                                onRotateQuick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRotatePage(page.id)
                                },
                                onStartDrag = {},
                                onDragDelta = { _, _ -> },
                                onEndDrag = {}
                            )
                        }
                    }

                    // Quick Move Up / Move Down footer for selected page
                    if (!isMultiSelectMode && selectedIndex >= 0 && pages.size > 1) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(1.dp, if (selectedIndex > 0) colorful.cyan.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = selectedIndex > 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMovePage(selectedIndex, selectedIndex - 1)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = com.example.util.tr("Move Earlier"),
                                        tint = if (selectedIndex > 0) colorful.cyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "#${selectedIndex + 1}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorful.primary
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(1.dp, if (selectedIndex < pages.size - 1) colorful.cyan.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = selectedIndex < pages.size - 1) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMovePage(selectedIndex, selectedIndex + 1)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = com.example.util.tr("Move Later"),
                                        tint = if (selectedIndex < pages.size - 1) colorful.cyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Collapsed vertical mini-rail
                    Spacer(modifier = Modifier.height(12.dp))
                    var showCollapsedAddMenu by remember { mutableStateOf(false) }
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = if (isPureWhite) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { showCollapsedAddMenu = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = com.example.util.tr("Add Page"),
                                    tint = colorful.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        AddPageDropdownMenu(
                            expanded = showCollapsedAddMenu,
                            onDismissRequest = { showCollapsedAddMenu = false },
                            onScanPages = onScanPages,
                            onImportPdfs = onImportPdfs,
                            onImportImages = onImportImages,
                            onInsertBlank = { onInsertBlankAt(pages.size) }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    IconButton(
                        onClick = onOpenOrganiser
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = com.example.util.tr("Organise"),
                            tint = colorful.amber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${pages.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    // Auto-scroll loop while dragging near edges
    LaunchedEffect(autoScrollDirection, draggedIdx) {
        if (draggedIdx != null && autoScrollDirection != 0) {
            while (draggedIdx != null && autoScrollDirection != 0) {
                val scrollAmount = autoScrollDirection * 24
                lazyListState.scrollBy(scrollAmount.toFloat())
                delay(32)
            }
        }
    }

    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val portraitStripBg = com.example.ui.theme.themedCardContainerColor(
        MaterialTheme.colorScheme.surfaceContainerHigh
    )
    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
        color = if (isLiquid) Color.Transparent else portraitStripBg,
        border = when {
            isLiquid -> null
            isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        },
        shadowElevation = if (isLiquid) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .then(
                if (isLiquid) {
                    Modifier.liquidFrostedPanel(cornerRadius = 20.dp, isButton = false)
                } else Modifier
            )
            .onGloballyPositioned { coords ->
                stripWidthPx = coords.size.width.toFloat()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Clean Minimal Header Bar: Pages (N) Toggle + Add/Merge Pages
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isLiquid -> Color.Transparent
                        isPureWhite -> Color.White
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    border = when {
                        isLiquid -> null
                        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        else -> null
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (isLiquid) {
                                Modifier.liquidGlassBackdrop(
                                    cornerRadius = 10.dp,
                                    isActive = !isStripCollapsed,
                                    isButton = true
                                )
                            } else Modifier
                        )
                        .clickable { isStripCollapsed = !isStripCollapsed }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewCarousel,
                            contentDescription = null,
                            tint = colorful.cyan,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "${com.example.util.tr("Pages")} (${pages.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val stripChevronRot by animateFloatAsState(
                            targetValue = if (isStripCollapsed) 0f else 180f,
                            animationSpec = ExpressiveMotion.bouncyScale,
                            label = "strip_chevron_rot"
                        )
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = com.example.util.tr(if (isStripCollapsed) "Expand Pages" else "Collapse Pages"),
                            tint = colorful.cyan,
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(stripChevronRot)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Add Page Dropdown Trigger (Scan ML Kit, Open PDFs, Open Images, Blank Page)
                    var showHeaderAddMenu by remember { mutableStateOf(false) }
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isLiquid -> Color.Transparent
                                isPureWhite -> colorful.primary.copy(alpha = 0.12f)
                                else -> MaterialTheme.colorScheme.primaryContainer
                            },
                            border = if (isLiquid) null else BorderStroke(1.dp, colorful.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (isLiquid) {
                                        Modifier.liquidGlassBackdrop(
                                            cornerRadius = 10.dp,
                                            isActive = false,
                                            isButton = true
                                        )
                                    } else Modifier
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showHeaderAddMenu = true
                                }
                                .testTag("strip_add_pages_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = com.example.util.tr("Add Page Options"),
                                    tint = if (isPureWhite) colorful.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = com.example.util.tr("Add Page"),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPureWhite) colorful.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = if (isPureWhite) colorful.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        AddPageDropdownMenu(
                            expanded = showHeaderAddMenu,
                            onDismissRequest = { showHeaderAddMenu = false },
                            onScanPages = onScanPages,
                            onImportPdfs = onImportPdfs,
                            onImportImages = onImportImages,
                            onInsertBlank = { onInsertBlankAt(pages.size) }
                        )
                    }
                }
            }

            val stripReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
            val stripSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
            AnimatedVisibility(
                visible = !isStripCollapsed,
                enter = expressiveSpringExpand(stripReducedMotion, stripSpeedScale),
                exit = expressiveSpringShrink(stripReducedMotion, stripSpeedScale)
            ) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))

                    // Page Strip Horizontal Scroll with Drag-and-Drop (Virtualized with LazyRow)
                    LazyRow(
                        state = lazyListState,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
                            val isSingleSelected = page.id == selectedPageId
                            val isMultiSelected = selectedPageIds.contains(page.id)
                            val isSelected = if (isMultiSelectMode) isMultiSelected else isSingleSelected
                            val isDraggingThis = draggedIdx == index
                            val isTargetSlot = targetIdx == index && draggedIdx != null && draggedIdx != index

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Target insertion indicator bar before the card
                                if (isTargetSlot && (draggedIdx ?: 0) > index) {
                                    InsertionDropIndicator()
                                }

                                TrayPageThumbCard(
                                    page = page,
                                    index = index,
                                    isSelected = isSelected,
                                    isMultiSelectMode = isMultiSelectMode,
                                    isDragged = isDraggingThis,
                                    isTarget = isTargetSlot,
                                    draggedCount = if (isDraggingThis && isDraggingMulti) selectedPageIds.size else 1,
                                    isRecentlyCropped = page.id in highlightedPageIds,
                                    highlightNonce = highlightNonce,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isMultiSelectMode) {
                                            onTogglePageSelection(page.id)
                                        } else {
                                            onSelectPage(page.id)
                                        }
                                    },
                                    onRotateQuick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRotatePage(page.id)
                                    },
                                    onStartDrag = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        draggedIdx = index
                                        isDraggingMulti = isMultiSelectMode && selectedPageIds.contains(page.id) && selectedPageIds.size > 1
                                    },
                                    onDragDelta = { dx, currentXInWindow ->
                                        // Edge auto-scrolling
                                        if (stripWidthPx > 100f) {
                                            if (currentXInWindow < 140f) {
                                                autoScrollDirection = -1
                                            } else if (currentXInWindow > stripWidthPx - 100f) {
                                                autoScrollDirection = 1
                                            } else {
                                                autoScrollDirection = 0
                                            }
                                        }

                                        // Dynamic target slot calculation based on horizontal drag distance (~76dp per card)
                                        val offsetSlots = (dx / 76f).toInt()
                                        if (offsetSlots != 0) {
                                            val newTarget = (index + offsetSlots).coerceIn(0, pages.size - 1)
                                            targetIdx = newTarget
                                        }
                                    },
                                    onEndDrag = {
                                        autoScrollDirection = 0
                                        val from = draggedIdx
                                        val to = targetIdx
                                        if (from != null && to != null && from != to) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (isDraggingMulti) {
                                                onMovePages(selectedPageIds.toList(), to)
                                            } else {
                                                onMovePage(from, to)
                                            }
                                        }
                                        draggedIdx = null
                                        targetIdx = null
                                        isDraggingMulti = false
                                    }
                                )

                                // Target insertion indicator bar after the card
                                if (isTargetSlot && (draggedIdx ?: 0) < index) {
                                    InsertionDropIndicator()
                                }
                            }
                        }

                        // Add Page Button (Generous touch target with ML Kit / PDF / Image / Blank Menu)
                        item(key = "import_more_action") {
                            var showTileAddMenu by remember { mutableStateOf(false) }
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isPureWhite) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = BorderStroke(
                                        1.2.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier
                                        .height(116.dp)
                                        .width(86.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showTileAddMenu = true
                                        }
                                        .testTag("original_strip_import_more")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = com.example.util.tr("Add More Pages"),
                                                tint = colorful.primary,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = com.example.util.tr("Add Page"),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorful.primary
                                            )
                                        }
                                    }
                                }
                                AddPageDropdownMenu(
                                    expanded = showTileAddMenu,
                                    onDismissRequest = { showTileAddMenu = false },
                                    onScanPages = onScanPages,
                                    onImportPdfs = onImportPdfs,
                                    onImportImages = onImportImages,
                                    onInsertBlank = { onInsertBlankAt(pages.size) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsertionDropIndicator() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 2.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(6.dp)
        ) {}
        Surface(
            shape = RoundedCornerShape(2.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .width(3.5.dp)
                .height(56.dp)
        ) {}
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(6.dp)
        ) {}
    }
}

@Composable
private fun TrayPageThumbCard(
    page: PageItem,
    index: Int,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    isDragged: Boolean,
    isTarget: Boolean,
    draggedCount: Int,
    customWidth: Dp? = null,
    customHeight: Dp? = null,
    isRecentlyCropped: Boolean = false,
    highlightNonce: Int = 0,
    onClick: () -> Unit,
    onRotateQuick: () -> Unit,
    onStartDrag: () -> Unit,
    onDragDelta: (dx: Float, currentXInWindow: Float) -> Unit,
    onEndDrag: () -> Unit
) {
    var accumulatedDx by remember { mutableFloatStateOf(0f) }
    var cardWindowX by remember { mutableFloatStateOf(0f) }

    val cropPopScale = remember { Animatable(1f) }
    val cropGlowAlpha = remember { Animatable(0f) }
    LaunchedEffect(highlightNonce) {
        if (highlightNonce > 0 && isRecentlyCropped) {
            cropPopScale.snapTo(1.16f)
            cropGlowAlpha.snapTo(1f)
            launch {
                cropPopScale.animateTo(1f, animationSpec = ExpressiveMotion.bouncyScale)
            }
            launch {
                cropGlowAlpha.animateTo(0f, animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing))
            }
        }
    }

    val cardCornerRadius by animateDpAsState(
        targetValue = if (isSelected) 8.dp else 14.dp,
        animationSpec = ExpressiveMotion.fastSpatialDp,
        label = "thumb_card_corner"
    )

    val scaleState = animateFloatAsState(
        targetValue = if (isDragged) 1.18f else if (isTarget) 0.90f else if (isSelected) 1.06f else 1.0f,
        animationSpec = ExpressiveMotion.fastSpatial,
        label = "thumb_card_scale"
    )

    val borderWidth by animateDpAsState(
        targetValue = if (isRecentlyCropped && cropGlowAlpha.value > 0.05f) 2.5.dp
        else if (isSelected) 2.5.dp else if (isDragged || isTarget) 2.dp else 1.dp,
        animationSpec = ExpressiveMotion.fastSpatialDp,
        label = "thumb_border_width"
    )

    val elevation by animateFloatAsState(
        targetValue = if (isDragged) 16f else if (isSelected) 6f else 1f,
        animationSpec = ExpressiveMotion.fastSpatial,
        label = "thumb_card_elevation"
    )

    val borderColor by animateColorAsState(
        targetValue = if (isRecentlyCropped && cropGlowAlpha.value > 0.05f) Color(0xFF10B981)
        else if (isDragged) MaterialTheme.colorScheme.tertiary
        else if (isTarget) MaterialTheme.colorScheme.primary
        else if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        animationSpec = ExpressiveMotion.effects,
        label = "thumb_border"
    )

    val fontScale = LocalDensity.current.fontScale
    val defaultW = (64 * fontScale.coerceIn(1f, 1.25f)).dp
    val defaultH = (88 * fontScale.coerceIn(1f, 1.25f)).dp
    val cardW = customWidth ?: defaultW
    val cardH = customHeight ?: defaultH

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cardCornerRadius),
        color = Color.White,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = elevation.dp,
        modifier = Modifier
            .defaultMinSize(minWidth = cardW, minHeight = cardH)
            .width(cardW)
            .height(cardH)
            .graphicsLayer {
                val s = scaleState.value * cropPopScale.value
                scaleX = s
                scaleY = s
                if (isDragged) {
                    rotationZ = (accumulatedDx / 18f).coerceIn(-12f, 12f)
                    translationY = -12f
                }
            }
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cardCornerRadius))
            .clickable { onClick() }
            .onGloballyPositioned { coords ->
                cardWindowX = coords.positionInWindow().x
            }
            .pointerInput(page.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        accumulatedDx = 0f
                        onStartDrag()
                    },
                    onDragEnd = { onEndDrag() },
                    onDragCancel = { onEndDrag() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDx += dragAmount.x
                        onDragDelta(accumulatedDx, cardWindowX + accumulatedDx)
                    }
                )
            }
            .testTag("page_thumb_$index")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!page.isBlank && !page.bitmap.isRecycled) {
                CachedPageThumbnailImage(
                    page = page,
                    contentDescription = "Page ${index + 1}",
                    maxDimPx = 280,
                    contentScale = ContentScale.Fit,
                    placeholderColor = Color.White,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 22.dp, bottom = 18.dp, start = 4.dp, end = 4.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White)
                )
            }

            // Top Badges: Unified Row to prevent page number and rotation badge colliding on large fonts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(bottomEnd = 8.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "${index + 1}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (page.rotationDegrees != 0 || page.isLandscape) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Surface(
                        shape = RoundedCornerShape(bottomStart = 8.dp),
                        color = if (page.rotationDegrees != 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                    ) {
                        Text(
                            text = if (page.rotationDegrees != 0) "${page.rotationDegrees}°" else "L",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (page.rotationDegrees != 0) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Bottom-Right: Quick 90° Rotate Action Button (48dp touch target, crisp 34dp visual badge)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = onRotateQuick
                    )
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF0F172A).copy(alpha = 0.88f),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.80f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.RotateRight,
                            contentDescription = com.example.util.tr("Rotate 90°"),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Multi-item dragging badge indicator
            if (isDragged && draggedCount > 1) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = "+$draggedCount",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
