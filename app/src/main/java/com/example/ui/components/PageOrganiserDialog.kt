package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.StayCurrentLandscape
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComposedSheet
import com.example.model.PageItem
import com.example.model.SheetConfig
import com.example.ui.theme.ExpressiveAlertDialog
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalStudioAdaptiveMetrics
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.tr

/**
 * Full-Screen Page Organiser Studio in Material 3 Expressive & Liquid Glass.
 * Opens edge-to-edge across the entire app window with live backdrop, safe system bar
 * and landscape cutout insets, drag-and-drop reordering, multi-select batch toolbar,
 * undo/redo history, and quick page insertion actions.
 */
@Composable
fun PageOrganiserDialog(
    pages: List<PageItem>,
    composedSheets: List<ComposedSheet>,
    config: SheetConfig,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onMovePage: (fromIndex: Int, toIndex: Int) -> Unit,
    onMovePages: (movingIds: List<String>, toIndex: Int) -> Unit,
    onRotatePages: (pageIds: Collection<String>, degrees: Int) -> Unit,
    onRotateAll: (degrees: Int) -> Unit,
    onResetOrientation: (pageIds: Collection<String>) -> Unit,
    onSetOrientation: (pageIds: Collection<String>, targetLandscape: Boolean) -> Unit,
    onDuplicatePages: (pageIds: Collection<String>) -> Unit,
    onDeletePages: (pageIds: Collection<String>) -> Unit,
    onInsertBlankAt: (index: Int) -> Unit,
    onScanPages: () -> Unit = {},
    onImportPdfs: () -> Unit = {},
    onImportImages: () -> Unit = {},
    onSelectPage: (String) -> Unit,
    onToggleSheetOrientation: (sheetIndex: Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var multiSelectMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dropTargetIndex by remember { mutableStateOf<Int?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()

    androidx.compose.runtime.LaunchedEffect(pages) {
        val validIds = pages.map { it.id }.toSet()
        selectedIds.removeAll { it !in validIds }
        if (selectedIds.isEmpty() && showDeleteConfirmDialog) {
            showDeleteConfirmDialog = false
        }
        draggedIndex = null
        dropTargetIndex = null
    }

    fun toggleSelection(id: String) {
        if (selectedIds.contains(id)) selectedIds.remove(id) else selectedIds.add(id)
    }

    fun selectAll() {
        selectedIds.clear()
        selectedIds.addAll(pages.map { it.id })
    }

    fun clearSelection() {
        selectedIds.clear()
    }

    fun moveSelectedPagesEarlier() {
        if (selectedIds.isEmpty()) return
        val currentIds = pages.map { it.id }
        val firstIndex = currentIds.indexOfFirst { selectedIds.contains(it) }
        if (firstIndex > 0) onMovePages(selectedIds.toList(), firstIndex - 1)
    }

    fun moveSelectedPagesLater() {
        if (selectedIds.isEmpty()) return
        val currentIds = pages.map { it.id }
        val lastIndex = currentIds.indexOfLast { selectedIds.contains(it) }
        if (lastIndex >= 0 && lastIndex < pages.size - 1) {
            val target = (lastIndex - selectedIds.size + 2).coerceIn(0, pages.size - selectedIds.size)
            onMovePages(selectedIds.toList(), target)
        }
    }

    fun moveSelectedPagesToStart() {
        if (selectedIds.isNotEmpty()) onMovePages(selectedIds.toList(), 0)
    }

    fun moveSelectedPagesToEnd() {
        if (selectedIds.isNotEmpty()) onMovePages(selectedIds.toList(), pages.size)
    }

    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val softSpecularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    FullScreenStudioDialog(
        onDismissRequest = onDismiss,
        onBackOverride = if (multiSelectMode) {
            {
                multiSelectMode = false
                selectedIds.clear()
            }
        } else null
    ) { dismissAnimated ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .testTag("page_organiser_fullscreen")
        ) {
            val isLandscapeSheet = maxWidth > maxHeight && maxWidth >= 520.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Full-Screen Floating Studio Top Bar
                FullScreenStudioTopBar(
                    title = tr("Page Organiser"),
                    subtitle = "${pages.size} ${tr("pages")} → ${composedSheets.size} ${tr("sheets")} • ${tr(config.layoutMode.label)}",
                    navigationIcon = Icons.Default.Close,
                    navigationContentDescription = tr("Close"),
                    onNavigateBack = dismissAnimated,
                    leadingBadgeIcon = Icons.Default.GridView,
                    leadingBadgeAccent = colorful.cyan,
                    navigationTestTag = "organiser_close_button",
                    actions = {
                        StudioCircleActionButton(
                            icon = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = tr("Undo"),
                            enabled = canUndo,
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.cyan,
                            onClick = onUndo,
                            modifier = Modifier.testTag("organiser_undo_button")
                        )
                        StudioCircleActionButton(
                            icon = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = tr("Redo"),
                            enabled = canRedo,
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.emerald,
                            onClick = onRedo,
                            modifier = Modifier.testTag("organiser_redo_button")
                        )
                    }
                )

                // 2. Selection & Quick Action Pill Strip
                ProvideClampedFontScale(maxScale = 1.15f) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrganiserToolbarPill(
                            label = if (multiSelectMode) "${tr("Multi-Select")} (${selectedIds.size})" else tr("Select Multiple"),
                            icon = if (multiSelectMode) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            selected = multiSelectMode,
                            accent = colorful.primary,
                            onClick = {
                                multiSelectMode = !multiSelectMode
                                if (!multiSelectMode) selectedIds.clear()
                            },
                            modifier = Modifier.testTag("organiser_multiselect_toggle")
                        )

                        if (multiSelectMode) {
                            OrganiserToolbarPill(
                                label = tr(if (selectedIds.size == pages.size) "Deselect All" else "Select All"),
                                icon = Icons.Default.Check,
                                selected = selectedIds.size == pages.size && pages.isNotEmpty(),
                                accent = colorful.emerald,
                                onClick = {
                                    if (selectedIds.size == pages.size) clearSelection() else selectAll()
                                },
                                modifier = Modifier.testTag("organiser_select_all_btn")
                            )
                        }

                        OrganiserToolbarPill(
                            label = tr("Rotate All 90°"),
                            icon = Icons.Default.RotateRight,
                            selected = false,
                            accent = colorful.cyan,
                            onClick = { onRotateAll(90) },
                            modifier = Modifier.testTag("organiser_rotate_all_btn")
                        )

                        OrganiserToolbarPill(
                            label = tr("Add Blank"),
                            icon = Icons.Default.Add,
                            selected = false,
                            accent = colorful.violet,
                            onClick = { onInsertBlankAt(pages.size) },
                            modifier = Modifier.testTag("organiser_quick_blank_btn")
                        )
                    }
                }

                // 3. Contextual Batch Action Dock (visible when multi-selecting)
                AnimatedVisibility(
                    visible = multiSelectMode && selectedIds.isNotEmpty(),
                    enter = expressiveSpringExpand(),
                    exit = expressiveSpringShrink()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        StudioGlassCard(cornerRadius = 20.dp, accentBorder = colorful.primary) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OrganiserActionPill(tr("To Start"), Icons.AutoMirrored.Filled.ArrowBack, accent = colorful.cyan) { moveSelectedPagesToStart() }
                                OrganiserActionPill(tr("Earlier"), Icons.AutoMirrored.Filled.ArrowBack, accent = colorful.cyan) { moveSelectedPagesEarlier() }
                                OrganiserActionPill(tr("Later"), Icons.AutoMirrored.Filled.ArrowForward, accent = colorful.cyan) { moveSelectedPagesLater() }
                                OrganiserActionPill(tr("To End"), Icons.AutoMirrored.Filled.ArrowForward, accent = colorful.cyan) { moveSelectedPagesToEnd() }
                                OrganiserActionPill(tr("Rotate +90°"), Icons.Default.Rotate90DegreesCw, accent = colorful.amber) { onRotatePages(selectedIds.toList(), 90) }
                                OrganiserActionPill(tr("Flip 180°"), Icons.Default.ScreenRotation, accent = colorful.amber) { onRotatePages(selectedIds.toList(), 180) }
                                OrganiserActionPill(tr("Portrait"), Icons.Default.StayCurrentPortrait, accent = colorful.emerald) { onSetOrientation(selectedIds.toList(), false) }
                                OrganiserActionPill(tr("Landscape"), Icons.Default.StayCurrentLandscape, accent = colorful.emerald) { onSetOrientation(selectedIds.toList(), true) }
                                OrganiserActionPill(tr("Duplicate"), Icons.Default.ContentCopy, accent = colorful.violet) { onDuplicatePages(selectedIds.toList()) }
                                OrganiserActionPill(tr("Reset 0°"), Icons.Default.RestartAlt, accent = colorful.primary) { onResetOrientation(selectedIds.toList()) }
                                OrganiserActionPill(
                                    label = "${tr("Delete")} (${selectedIds.size})",
                                    icon = Icons.Default.Delete,
                                    isDestructive = true,
                                    accent = colorful.coral
                                ) { showDeleteConfirmDialog = true }
                            }
                        }
                    }
                }

                // Multi-page batch delete confirmation dialog
                if (showDeleteConfirmDialog) {
                    val canDelete = pages.size > selectedIds.size
                    ExpressiveAlertDialog(
                        onDismissRequest = { showDeleteConfirmDialog = false },
                        title = {
                            Text(
                                text = if (canDelete) "${tr("Delete Selected Pages?")} (${selectedIds.size})" else tr("Cannot Delete All Pages"),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = tr(
                                    if (canDelete) {
                                        "Are you sure you want to remove the selected page(s) from this document? You can restore them anytime using the Undo button."
                                    } else {
                                        "Documents must retain at least one page. Deselect at least one page to proceed."
                                    }
                                ),
                                lineHeight = 20.sp
                            )
                        },
                        confirmButton = {
                            if (canDelete) {
                                Button(
                                    onClick = {
                                        val idsToDelete = selectedIds.toList()
                                        clearSelection()
                                        onDeletePages(idsToDelete)
                                        showDeleteConfirmDialog = false
                                    },
                                    colors = themedButtonColors(colorful.coral),
                                    border = themedButtonBorder(colorful.coral),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("${tr("Delete")} (${selectedIds.size})", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { showDeleteConfirmDialog = false },
                                    colors = themedButtonColors(colorful.primary),
                                    border = themedButtonBorder(colorful.primary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(tr("OK"), fontWeight = FontWeight.Bold)
                                }
                            }
                        },
                        dismissButton = {
                            if (canDelete) {
                                OutlinedButton(
                                    onClick = { showDeleteConfirmDialog = false },
                                    colors = themedOutlinedButtonColors(MaterialTheme.colorScheme.onSurfaceVariant),
                                    border = themedOutlinedButtonBorder(MaterialTheme.colorScheme.outline),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(tr("Cancel"))
                                }
                            }
                        }
                    )
                }

                // 4. Main Drag-and-Drop Full-Screen Page Grid
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) {
                    val adaptiveMetrics = com.example.ui.theme.LocalStudioAdaptiveMetrics.current
                    val fontScale = LocalDensity.current.fontScale
                    val baseColDp = when {
                        adaptiveMetrics.isCompactHeight -> 120
                        isLandscapeSheet -> 136
                        else -> 156
                    }
                    val minColWidth = (baseColDp * fontScale.coerceIn(1f, 1.35f)).dp

                    val gridColumnCount = androidx.compose.runtime.remember(gridState.layoutInfo.visibleItemsInfo) {
                        val visible = gridState.layoutInfo.visibleItemsInfo
                        if (visible.isEmpty()) 2
                        else {
                            val firstRowY = visible.first().offset.y
                            visible.count { it.offset.y == firstRowY }.coerceAtLeast(1)
                        }
                    }

                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = minColWidth),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(pages, key = { _, item -> item.id }) { index, item ->
                            val isSelected = if (multiSelectMode) selectedIds.contains(item.id) else false
                            val isDragged = draggedIndex == index
                            val isDropTarget = dropTargetIndex == index && draggedIndex != null && draggedIndex != index
                            val isMultiDrag = isDragged && multiSelectMode && selectedIds.contains(item.id) && selectedIds.size > 1

                            OrganiserExpressivePageCard(
                                page = item,
                                index = index,
                                totalCount = pages.size,
                                gridColumnCount = gridColumnCount,
                                isSelected = isSelected,
                                isDragged = isDragged,
                                isDropTarget = isDropTarget,
                                multiSelectMode = multiSelectMode,
                                draggedMultiCount = if (isMultiDrag) selectedIds.size else 1,
                                onCardClick = {
                                    if (multiSelectMode) toggleSelection(item.id) else onSelectPage(item.id)
                                },
                                onStartDrag = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    draggedIndex = index
                                },
                                onDragTargetChange = { targetIdx ->
                                    dropTargetIndex = targetIdx.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
                                },
                                onDrop = {
                                    val from = draggedIndex
                                    val to = dropTargetIndex
                                    if (from != null && to != null && from != to) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (multiSelectMode && selectedIds.contains(item.id)) {
                                            onMovePages(selectedIds.distinct(), to)
                                        } else {
                                            onMovePage(from, to)
                                        }
                                    }
                                    draggedIndex = null
                                    dropTargetIndex = null
                                },
                                onCancelDrag = {
                                    draggedIndex = null
                                    dropTargetIndex = null
                                },
                                onMoveEarlier = { if (index > 0) onMovePage(index, index - 1) },
                                onRotateSingle = { onRotatePages(listOf(item.id), 90) },
                                onDuplicateSingle = { onDuplicatePages(listOf(item.id)) },
                                onDeleteSingle = { onDeletePages(listOf(item.id)) }
                            )
                        }
                    }
                }

                // 5. Floating Full-Screen Bottom Action Dock (Add Page + Done)
                val dockAdaptive = LocalStudioAdaptiveMetrics.current
                val dockPaddingBottom = if (dockAdaptive.isCompactHeight) navBarInset + 4.dp else navBarInset + 10.dp
                val dockBtnHeight = if (dockAdaptive.isCompactHeight) 48.dp else 52.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(
                            start = 14.dp,
                            end = 14.dp,
                            top = if (dockAdaptive.isCompactHeight) 4.dp else 6.dp,
                            bottom = dockPaddingBottom
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    var showAddMenu by remember { mutableStateOf(false) }
                    val addInteraction = remember { MutableInteractionSource() }
                    val doneInteraction = remember { MutableInteractionSource() }

                    Box(modifier = Modifier.weight(1f)) {
                        val isM3BlurOrganiser = !isLiquid && LocalMaterialBlurEnabled.current
                        val addBg = when {
                            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.54f else 0.16f)
                            else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(dockBtnHeight)
                                .tactileSpringPress(addInteraction, pressedScale = 0.95f)
                                .clip(CircleShape)
                                .then(
                                    if (isLiquid || isM3BlurOrganiser) {
                                        Modifier.android16BackdropBlur(
                                            cornerRadius = 26.dp,
                                            shape = CircleShape,
                                            useBackgroundOnly = true,
                                            isButton = true
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .background(addBg, CircleShape)
                                .then(
                                    if (isLiquid || isM3BlurOrganiser) {
                                        Modifier.border(width = 1.dp, brush = softSpecularRim, shape = CircleShape)
                                    } else {
                                        Modifier.border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f), shape = CircleShape)
                                    }
                                )
                                .clickable(interactionSource = addInteraction, indication = null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showAddMenu = true
                                }
                                .testTag("organiser_add_page_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            val dockLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
                            val dockLiquidPalette = remember(dockLiquidPreset) { com.example.ui.theme.getMeshGlowPalette(dockLiquidPreset) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = if (isLiquid && !isLightTone) dockLiquidPalette.primary else colorful.emerald, modifier = Modifier.size(19.dp))
                                Text(tr("Add Page"), fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = titleColor, maxLines = 1)
                            }
                        }

                        AddPageDropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false },
                            onScanPages = onScanPages,
                            onImportPdfs = onImportPdfs,
                            onImportImages = onImportImages,
                            onInsertBlank = { onInsertBlankAt(pages.size) }
                        )
                    }

                    val doneLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
                    val doneLiquidPalette = remember(doneLiquidPreset) { com.example.ui.theme.getMeshGlowPalette(doneLiquidPreset) }
                    val doneBrush = when {
                        isLiquid -> Brush.horizontalGradient(listOf(doneLiquidPalette.primary, doneLiquidPalette.secondary))
                        else -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
                    }
                    val doneFg = (if (isLiquid) doneLiquidPalette.primary else primaryColor).bestContrastingForeground()

                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .height(dockBtnHeight)
                            .tactileSpringPress(doneInteraction, pressedScale = 0.95f)
                            .shadow(
                                elevation = 6.dp,
                                shape = CircleShape,
                                ambientColor = if (isLiquid) doneLiquidPalette.primary else primaryColor,
                                spotColor = if (isLiquid) doneLiquidPalette.primary else primaryColor
                            )
                            .clip(CircleShape)
                            .background(doneBrush, CircleShape)
                            .border(
                                width = if (isLiquid) 1.2.dp else 0.dp,
                                brush = specularRim,
                                shape = CircleShape
                            )
                            .clickable(interactionSource = doneInteraction, indication = null) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismissAnimated()
                            }
                            .testTag("organiser_done_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = doneFg, modifier = Modifier.size(19.dp))
                            Text(tr("Done"), fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = doneFg, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganiserToolbarPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val pillLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
    val pillLiquidPalette = remember(pillLiquidPreset) { com.example.ui.theme.getMeshGlowPalette(pillLiquidPreset) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = selected)
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isLiquid && selected -> Brush.horizontalGradient(listOf(pillLiquidPalette.primary, pillLiquidPalette.secondary))
        isLiquid -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = if (isLightTone) 0.50f else 0.16f), Color.White.copy(alpha = if (isLightTone) 0.36f else 0.12f)))
        selected -> Brush.horizontalGradient(listOf(primary, secondary))
        else -> Brush.horizontalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
    }
    val fg = when {
        selected -> (if (isLiquid) pillLiquidPalette.primary else primary).bestContrastingForeground()
        isLiquid -> if (isLightTone) MaterialTheme.colorScheme.onSurface else Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    val isM3BlurPill = !isLiquid && LocalMaterialBlurEnabled.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 42.dp)
            .tactileSpringPress(interaction, pressedScale = 0.94f)
            .clip(CircleShape)
            .then(
                if (!selected && (isLiquid || isM3BlurPill)) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 21.dp,
                        shape = CircleShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else {
                    Modifier
                }
            )
            .background(bgBrush, CircleShape)
            .then(
                if (isLiquid || (!selected && isM3BlurPill)) {
                    Modifier.border(width = 1.dp, brush = specularRim, shape = CircleShape)
                } else if (!selected) {
                    Modifier.border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), shape = CircleShape)
                } else Modifier
            )
            .clickable(interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected || (isLiquid && !isLightTone)) fg else accent, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun OrganiserExpressivePageCard(
    page: PageItem,
    index: Int,
    totalCount: Int,
    gridColumnCount: Int,
    isSelected: Boolean,
    isDragged: Boolean,
    isDropTarget: Boolean,
    multiSelectMode: Boolean,
    draggedMultiCount: Int = 1,
    onCardClick: () -> Unit,
    onStartDrag: () -> Unit,
    onDragTargetChange: (Int) -> Unit,
    onDrop: () -> Unit,
    onCancelDrag: () -> Unit,
    onMoveEarlier: () -> Unit,
    onRotateSingle: () -> Unit,
    onDuplicateSingle: () -> Unit,
    onDeleteSingle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val cardLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
    val cardLiquidPalette = remember(cardLiquidPreset) { com.example.ui.theme.getMeshGlowPalette(cardLiquidPreset) }
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isSelected || isDragged)

    val scale by animateFloatAsState(
        targetValue = if (reducedMotion) 1f else if (isDragged) 1.05f else if (isDropTarget) 0.95f else 1.0f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.bouncyScale),
        label = "organiser_drag_scale"
    )
    val elevation by animateFloatAsState(
        targetValue = if (isDragged) 12f else if (isSelected) 5f else 2f,
        animationSpec = ExpressiveMotion.fastSpatial,
        label = "organiser_drag_elev"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isDragged -> if (isLiquid) cardLiquidPalette.primary else MaterialTheme.colorScheme.primary
            isDropTarget -> MaterialTheme.colorScheme.tertiary
            isSelected -> if (isLiquid) cardLiquidPalette.primary else MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = ExpressiveMotion.effects,
        label = "organiser_border_color"
    )

    val isM3BlurCard = !isLiquid && LocalMaterialBlurEnabled.current
    val cardBg = when {
        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.56f else 0.16f)
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val headerBg = when {
        isLiquid -> Color.White.copy(alpha = if (isSelected) (if (isLightTone) 0.70f else 0.28f) else (if (isLightTone) 0.34f else 0.10f))
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isM3BlurCard -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val footerBg = when {
        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.32f else 0.10f)
        isM3BlurCard -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }

    val latestOnStartDrag = androidx.compose.runtime.rememberUpdatedState(onStartDrag)
    val latestOnDragTargetChange = androidx.compose.runtime.rememberUpdatedState(onDragTargetChange)
    val latestOnDrop = androidx.compose.runtime.rememberUpdatedState(onDrop)
    val latestOnCancelDrag = androidx.compose.runtime.rememberUpdatedState(onCancelDrag)
    val latestColCount = androidx.compose.runtime.rememberUpdatedState(gridColumnCount.coerceAtLeast(1))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .pointerInput(page.id, index) {
                var totalDragX = 0f
                var totalDragY = 0f
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        totalDragX = 0f
                        totalDragY = 0f
                        latestOnStartDrag.value()
                    },
                    onDragEnd = {
                        totalDragX = 0f
                        totalDragY = 0f
                        latestOnDrop.value()
                    },
                    onDragCancel = {
                        totalDragX = 0f
                        totalDragY = 0f
                        latestOnCancelDrag.value()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDragX += dragAmount.x
                        totalDragY += dragAmount.y
                        val cellW = size.width.toFloat().coerceAtLeast(120f)
                        val cellH = size.height.toFloat().coerceAtLeast(160f)
                        val colShift = kotlin.math.round(totalDragX / cellW).toInt()
                        val rowShift = kotlin.math.round(totalDragY / cellH).toInt()
                        val targetIndex = index + colShift + (rowShift * latestColCount.value)
                        latestOnDragTargetChange.value(targetIndex)
                    }
                )
            }
    ) {
        if (isDropTarget) {
            Surface(
                shape = CircleShape,
                color = if (isLiquid) cardLiquidPalette.primary else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(4.dp)
                    .height(110.dp)
            ) {}
        }

        val fontScale = LocalDensity.current.fontScale
        val cardHeight = (228 * fontScale.coerceIn(1f, 1.25f)).dp

        ExpressiveMorphSurface(
            onClick = onCardClick,
            isSelected = isSelected,
            shape = RoundedCornerShape(22.dp),
            color = cardBg,
            border = if ((isLiquid || isM3BlurCard) && !isSelected && !isDragged && !isDropTarget) {
                BorderStroke(1.dp, specularRim)
            } else {
                BorderStroke(if (isDragged || isSelected || isDropTarget) 2.2.dp else 1.dp, borderColor)
            },
            shadowElevation = if (isLiquid || isM3BlurCard) 0.dp else elevation.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .then(
                    if (isLiquid || isM3BlurCard) {
                        Modifier.android16BackdropBlur(
                            cornerRadius = 22.dp,
                            useBackgroundOnly = true
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("organiser_card_$index")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBg)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                isSelected -> if (isLiquid) cardLiquidPalette.secondary else MaterialTheme.colorScheme.primary
                                isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.65f else 0.22f)
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Text(
                                text = "#${index + 1}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = when {
                                    isSelected -> Color.White
                                    isLiquid && !isLightTone -> Color.White
                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (page.isBlank) {
                            Text(
                                text = tr("Blank"),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = when {
                                isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.55f else 0.18f)
                                page.rotationDegrees != 0 -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (page.isLandscape) Icons.Default.StayCurrentLandscape else Icons.Default.StayCurrentPortrait,
                                    contentDescription = null,
                                    tint = if (page.rotationDegrees != 0) colorful.amber else colorful.emerald,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (page.rotationDegrees != 0) "${page.rotationDegrees}°" else if (page.isLandscape) "L" else "P",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (page.rotationDegrees != 0) colorful.amber else if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (multiSelectMode) {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = tr(if (isSelected) "Selected" else "Not selected"),
                                tint = if (isSelected) (if (isLiquid) cardLiquidPalette.primary else colorful.primary) else if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Crisp Document Thumbnail Preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!page.isBlank && !page.bitmap.isRecycled) {
                        CachedPageThumbnailImage(
                            page = page,
                            contentDescription = page.displayTitle,
                            maxDimPx = 360,
                            contentScale = ContentScale.Fit,
                            placeholderColor = Color(0xFFF1F5F9),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    } else {
                        Text(
                            text = tr("Blank Page"),
                            fontSize = 11.5.sp,
                            color = Color(0xFF64748B),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (isDragged && draggedMultiCount > 1) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiary,
                            shadowElevation = 8.dp
                        ) {
                            Text(
                                text = "+$draggedMultiCount ${tr("pages")}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Quick Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(footerBg)
                        .padding(horizontal = 2.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoveEarlier()
                        },
                        enabled = index > 0,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Move Earlier"),
                            tint = if (index > 0) (if (isLiquid && !isLightTone) Color(0xFF7DD3FC) else colorful.cyan) else Color.Gray.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRotateSingle()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RotateRight,
                            contentDescription = tr("Rotate 90°"),
                            tint = colorful.amber,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDuplicateSingle()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = tr("Duplicate Page"),
                            tint = colorful.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDeleteSingle()
                        },
                        enabled = totalCount > 1,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = tr("Delete Page"),
                            tint = if (totalCount > 1) colorful.coral else Color.Gray.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganiserActionPill(
    label: String,
    icon: ImageVector,
    isDestructive: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val pillAccent = if (isDestructive) LocalThemeColorfulPalette.current.coral else accent
    Surface(
        shape = CircleShape,
        color = when {
            isDestructive -> MaterialTheme.colorScheme.errorContainer
            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.55f else 0.18f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(1.dp, pillAccent.copy(alpha = 0.40f)),
        modifier = Modifier
            .defaultMinSize(minHeight = 38.dp)
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isLiquid && !isLightTone && !isDestructive) Color.White else pillAccent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDestructive) pillAccent else if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
