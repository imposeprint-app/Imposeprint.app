package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import com.example.ui.theme.toArgbLong
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StayCurrentLandscape
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.WorkspaceBarItem
import com.example.model.WorkspaceElementSize
import com.example.model.WorkspaceLayoutConfig
import com.example.model.WorkspaceModuleSize
import com.example.ui.EditorMode
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressivePolygonShape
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
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberExpressiveTouchMorphShape
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedFloatingGlassTintColor
import com.example.ui.theme.themedSettingsSubCardColor
import com.example.util.tr
import kotlinx.coroutines.launch

@Composable
private fun rememberEditorSpecularRim(isLightTone: Boolean, strong: Boolean = false): Brush =
    rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = strong)

/**
 * Material 3 Expressive & Liquid Glass Editor Header Card:
 * Row 1: Circular back button + bold document title (tap to rename) + live layout/auto-save subtitle
 * Row 2: Fully customizable Workspace Top Bar actions driven by `topBarActions` + pinned Export pill when enabled
 */
@Composable
fun EditorExpressiveTopCard(
    documentName: String,
    subtitle: String,
    canUndo: Boolean,
    canRedo: Boolean,
    topBarActions: List<String> = WorkspaceBarItem.DEFAULT_TOP_BAR,
    isFocusMode: Boolean = false,
    editorMode: EditorMode = EditorMode.IMPOSE,
    onBack: () -> Unit,
    onRenameDocument: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onDirectPrint: () -> Unit,
    onDirectPrintDoublePress: (() -> Unit)? = null,
    onDirectPrintLongPress: () -> Unit = {},
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onExportClick: () -> Unit,
    onToggleEditorMode: () -> Unit = {},
    onOpenOrganiser: () -> Unit = {},
    onScanPages: () -> Unit = {},
    onImportPdfs: () -> Unit = {},
    onImportImages: () -> Unit = {},
    onOpenBleedMarks: () -> Unit = {},
    onOpenSavings: () -> Unit = {},
    onOpenCustomGrid: () -> Unit = {},
    onSaveDraft: () -> Unit = {},
    onNewDocument: () -> Unit = {},
    onRotatePage: () -> Unit = {},
    onCropPage: () -> Unit = {},
    onInsertBlankPage: () -> Unit = {},
    onOpenBarCustomizer: () -> Unit = {},
    onOpenMetadataSettings: () -> Unit = {},
    isArrangeMode: Boolean = false,
    onToggleArrangeMode: (() -> Unit)? = null,
    onOpenArrangeSheet: (() -> Unit)? = null,
    layoutConfig: WorkspaceLayoutConfig = WorkspaceLayoutConfig.DEFAULT,
    dragState: WorkspaceDragDropState? = null,
    onDeleteTopAction: ((String) -> Unit)? = null,
    onResizeElement: ((elementKey: String, dxDp: Float, dyDp: Float, baseSize: WorkspaceElementSize) -> Unit)? = null,
    onDropPayload: ((WorkspaceDragPayload, WorkspaceDropZoneId) -> Unit)? = null,
    morphConfig: com.example.model.ExpressiveMorphConfig = com.example.model.ExpressiveMorphConfig.DEFAULT,
    onToggleElementMorphBlock: ((String) -> Unit)? = null,
    moduleSize: WorkspaceModuleSize = WorkspaceModuleSize.NORMAL,
    applyStatusBarInset: Boolean = true,
    compactSingleRow: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val colorful = LocalThemeColorfulPalette.current
    val statusBarTop = if (applyStatusBarInset) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() else 0.dp
    val specularRim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = true)
    val verticalPad = when (moduleSize) {
        WorkspaceModuleSize.COMPACT -> 5.dp
        WorkspaceModuleSize.NORMAL -> 8.dp
        WorkspaceModuleSize.EXPANDED -> 12.dp
    }
    val rowGap = when (moduleSize) {
        WorkspaceModuleSize.COMPACT -> 5.dp
        WorkspaceModuleSize.NORMAL -> 8.dp
        WorkspaceModuleSize.EXPANDED -> 11.dp
    }

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(documentName) { mutableStateOf(documentName) }

    val effectiveActions = remember(topBarActions, isArrangeMode) {
        if (isArrangeMode) topBarActions else topBarActions
    }
    val hasExportInTopBar = WorkspaceBarItem.EXPORT.id in effectiveActions
    val scrollActions = remember(effectiveActions) {
        effectiveActions.filter { it != WorkspaceBarItem.EXPORT.id }
    }

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val cardBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
        isFloatingBar = true
    )
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    ProvideClampedFontScale(maxScale = 1.24f) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = statusBarTop + 4.dp, start = 14.dp, end = 14.dp, bottom = 2.dp)
    ) {
        if (isLiquid) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .liquidFrostedPanel(cornerRadius = 20.dp, borderAlpha = 0.34f, isButton = false)
            )
        } else if (isM3BlurActive) {
            Material3ExpressiveBlurBackdrop(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f),
                cornerRadius = 20.dp,
                baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
                accentColor = MaterialTheme.colorScheme.primary,
                blurRadius = 28.dp
            )
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cardBg,
            border = when {
                isLiquid || isM3BlurActive -> BorderStroke(1.dp, specularRim)
                isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
            },
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = verticalPad),
                verticalArrangement = Arrangement.spacedBy(rowGap)
            ) {
                // Row 1: Back circle + Title & Subtitle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveEditorCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back to Home"),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBack()
                        },
                        size = 44.dp,
                        modifier = Modifier.testTag("expressive_editor_back_button")
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                renameText = documentName
                                showRenameDialog = true
                            }
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = documentName.ifBlank { tr("Untitled Project") },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 22.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                            color = subColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!compactSingleRow && onToggleArrangeMode != null) {
                        ExpressiveEditorCircleButton(
                            icon = if (isArrangeMode) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = tr(if (isArrangeMode) "Done Editing Workspace" else "Edit Workspace"),
                            label = tr("Edit"),
                            elementKey = "top_edit_workspace_btn",
                            isSelected = isArrangeMode,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleArrangeMode()
                            },
                            size = 42.dp,
                            modifier = Modifier.testTag("expressive_editor_arrange_button")
                        )
                    }

                    if (compactSingleRow) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            ExpressiveEditorCircleButton(
                                icon = Icons.Default.Settings,
                                contentDescription = tr("Studio Settings"),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenSettings()
                                },
                                size = 40.dp,
                                modifier = Modifier.testTag("expressive_editor_settings_button")
                            )
                            ExpressiveEditorCircleButton(
                                icon = if (isFocusMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = tr("Focus Preview"),
                                isSelected = isFocusMode,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleFocusMode()
                                },
                                size = 40.dp,
                                modifier = Modifier.testTag("expressive_editor_focus_button")
                            )
                            ExpressiveEditorCircleButton(
                                icon = Icons.Default.Print,
                                contentDescription = tr("Print Station (double-tap for Android Spooler, hold for filter)"),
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
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDirectPrintLongPress()
                                },
                                size = 40.dp,
                                modifier = Modifier.testTag("expressive_editor_print_button")
                            )
                        }
                    }
                }

                // Row 2: Customizable Action icons (with in-place Edit Mode delete, corner resize & drag-and-drop) + Export pill
                if (!compactSingleRow) {
                val isTopDropActive = dragState?.activePayload is WorkspaceDragPayload.ActionButton ||
                    dragState?.activePayload is WorkspaceDragPayload.ActionGroup
                val isTopDropHovered = isTopDropActive && dragState.hoveredZone == WorkspaceDropZoneId.TOP_BAR_ACTIONS

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .workspaceDropTarget(dragState = dragState, zoneId = WorkspaceDropZoneId.TOP_BAR_ACTIONS)
                        .then(
                            if (isTopDropActive) {
                                Modifier
                                    .border(
                                        width = if (isTopDropHovered) 2.dp else 1.2.dp,
                                        color = if (isTopDropHovered) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .padding(horizontal = 4.dp, vertical = 3.dp)
                            } else {
                                Modifier
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isArrangeMode) 4.dp else 7.dp)
                    ) {
                        if (scrollActions.isEmpty() && !hasExportInTopBar && isArrangeMode) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = tr("Drag buttons here from + Add"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }

                        scrollActions.forEach { actionId ->
                            val itemMeta = WorkspaceBarItem.fromId(actionId)
                            val elemKey = "top_$actionId"
                            val customSz = layoutConfig.elementSizeOf(elemKey)
                            val itemTitle = itemMeta?.let { tr(it.title) } ?: actionId
                            val itemIcon = itemMeta?.getIcon() ?: Icons.Default.Tune

                            @Composable
                            fun WrapTopEditable(
                                key: String = elemKey,
                                labelText: String = itemTitle,
                                iconVec: ImageVector = itemIcon,
                                baseSz: WorkspaceElementSize = WorkspaceElementSize.DEFAULT_ICON_BUTTON,
                                content: @Composable () -> Unit
                            ) {
                                WorkspaceEditableElementChrome(
                                    isEditMode = isArrangeMode,
                                    elementKey = actionId,
                                    label = labelText,
                                    icon = iconVec,
                                    sourceZone = WorkspaceDropZoneId.TOP_BAR_ACTIONS,
                                    dragState = dragState,
                                    canDelete = onDeleteTopAction != null,
                                    onDelete = onDeleteTopAction?.let { del -> { del(actionId) } },
                                    onResizeDeltaDp = onResizeElement?.let { res ->
                                        { dx, dy -> res(key, dx, dy, baseSz) }
                                    },
                                    onDropPayload = onDropPayload,
                                    isMorphBlocked = morphConfig.isBlocked(key),
                                    onToggleMorphBlock = onToggleElementMorphBlock?.let { tog -> { tog(actionId) } },
                                    content = content
                                )
                            }

                            when (actionId) {
                                WorkspaceBarItem.SETTINGS.id -> {
                                    WrapTopEditable(labelText = tr("Settings"), iconVec = Icons.Default.Settings) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.Settings,
                                            contentDescription = tr("Studio Settings"),
                                            label = tr("Settings"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenSettings()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_settings_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.FOCUS_MODE.id -> {
                                    WrapTopEditable(labelText = tr("Hide UI"), iconVec = Icons.Default.Visibility) {
                                        ExpressiveEditorCircleButton(
                                            icon = if (isFocusMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = tr("Focus Preview"),
                                            label = tr("Hide UI"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            isSelected = isFocusMode,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleFocusMode()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_focus_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.DIRECT_PRINT.id -> {
                                    WrapTopEditable(labelText = tr("Print"), iconVec = Icons.Default.Print) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.Print,
                                            contentDescription = tr("Print Station (double-tap for Android Spooler, hold for filter)"),
                                            label = tr("Print"),
                                            elementKey = elemKey,
                                            customSize = customSz,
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
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onDirectPrintLongPress()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_print_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.UNDO_REDO.id -> {
                                    WrapTopEditable(labelText = tr("Undo / Redo"), iconVec = Icons.AutoMirrored.Filled.Undo) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ExpressiveEditorCircleButton(
                                                icon = Icons.AutoMirrored.Filled.Undo,
                                                contentDescription = tr("Undo"),
                                                label = tr("Undo"),
                                                elementKey = "top_undo",
                                                customSize = customSz,
                                                enabled = canUndo,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onUndo()
                                                },
                                                size = 44.dp,
                                                modifier = Modifier.testTag("expressive_editor_undo_button")
                                            )
                                            ExpressiveEditorCircleButton(
                                                icon = Icons.AutoMirrored.Filled.Redo,
                                                contentDescription = tr("Redo"),
                                                label = tr("Redo"),
                                                elementKey = "top_redo",
                                                customSize = customSz,
                                                enabled = canRedo,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onRedo()
                                                },
                                                size = 44.dp,
                                                modifier = Modifier.testTag("expressive_editor_redo_button")
                                            )
                                        }
                                    }
                                }
                                WorkspaceBarItem.MODE_SWITCH.id -> {
                                    WrapTopEditable(labelText = tr("Mode"), iconVec = Icons.Default.TextFields) {
                                        ExpressiveEditorCircleButton(
                                            icon = if (editorMode == EditorMode.READ_AND_EDIT_OCR) Icons.Default.Layers else Icons.Default.TextFields,
                                            contentDescription = tr("Toggle Impose / OCR Mode"),
                                            label = tr("Mode"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            isSelected = editorMode == EditorMode.READ_AND_EDIT_OCR,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleEditorMode()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_mode_switch_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.REORDER.id -> {
                                    WrapTopEditable(labelText = tr("Organise"), iconVec = Icons.Default.GridView) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.GridView,
                                            contentDescription = tr("Organise Pages"),
                                            label = tr("Organise"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenOrganiser()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_organiser_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.SCAN_PAGES.id -> {
                                    WrapTopEditable(labelText = tr("Scan"), iconVec = Icons.Default.CameraAlt) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.CameraAlt,
                                            contentDescription = tr("Scan More Pages"),
                                            label = tr("Scan"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onScanPages()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_scan_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.BLEED_MARKS.id -> {
                                    WrapTopEditable(labelText = tr("Bleed"), iconVec = Icons.Default.Straighten) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.Straighten,
                                            contentDescription = tr("Bleed & Cut Marks"),
                                            label = tr("Bleed"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenBleedMarks()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_bleed_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.SAVINGS.id -> {
                                    WrapTopEditable(labelText = tr("Savings"), iconVec = Icons.Default.Savings) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.Savings,
                                            contentDescription = tr("Paper & Eco Savings"),
                                            label = tr("Savings"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenSavings()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_savings_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.CUSTOM_GRID.id -> {
                                    WrapTopEditable(labelText = tr("Grid"), iconVec = Icons.Default.GridOn) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.GridOn,
                                            contentDescription = tr("Custom Poster Grid"),
                                            label = tr("Grid"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenCustomGrid()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_custom_grid_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.SAVE_DRAFT.id -> {
                                    WrapTopEditable(labelText = tr("Save"), iconVec = Icons.Default.Save) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.Save,
                                            contentDescription = tr("Save to Drafts"),
                                            label = tr("Save"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSaveDraft()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_save_draft_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.NEW_DOCUMENT.id -> {
                                    WrapTopEditable(labelText = tr("New"), iconVec = Icons.Default.Add) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.Add,
                                            contentDescription = tr("New Document"),
                                            label = tr("New"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onNewDocument()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_new_doc_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.ROTATE.id -> {
                                    WrapTopEditable(labelText = tr("Rotate"), iconVec = Icons.AutoMirrored.Filled.RotateRight) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.AutoMirrored.Filled.RotateRight,
                                            contentDescription = tr("Rotate Page"),
                                            label = tr("Rotate"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRotatePage()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_top_rotate_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.CROP.id -> {
                                    WrapTopEditable(labelText = tr("Crop"), iconVec = Icons.Default.Crop) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.Crop,
                                            contentDescription = tr("Crop Margins"),
                                            label = tr("Crop"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCropPage()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_top_crop_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.INSERT_BLANK.id -> {
                                    var showTopAddMenu by remember { mutableStateOf(false) }
                                    WrapTopEditable(labelText = tr("Add Page"), iconVec = Icons.AutoMirrored.Filled.NoteAdd) {
                                        Box {
                                            ExpressiveEditorCircleButton(
                                                icon = Icons.AutoMirrored.Filled.NoteAdd,
                                                contentDescription = tr("Add Page Options"),
                                                label = tr("Add Page"),
                                                elementKey = elemKey,
                                                customSize = customSz,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    showTopAddMenu = true
                                                },
                                                size = 44.dp,
                                                modifier = Modifier.testTag("expressive_editor_top_add_page_button")
                                            )
                                            AddPageDropdownMenu(
                                                expanded = showTopAddMenu,
                                                onDismissRequest = { showTopAddMenu = false },
                                                onScanPages = onScanPages,
                                                onImportPdfs = onImportPdfs,
                                                onImportImages = onImportImages,
                                                onInsertBlank = onInsertBlankPage
                                            )
                                        }
                                    }
                                }
                                WorkspaceBarItem.LANGUAGE.id -> {
                                    WrapTopEditable(
                                        labelText = tr("Language"),
                                        baseSz = WorkspaceElementSize.DEFAULT_LABELED_CHIP
                                    ) {
                                        EditorLanguageSelectorPill()
                                    }
                                }
                                WorkspaceBarItem.CUSTOMIZE_BARS.id -> {
                                    WrapTopEditable(labelText = tr("Bars"), iconVec = Icons.Default.Dashboard) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.Dashboard,
                                            contentDescription = tr("Customize Workspace Bars"),
                                            label = tr("Bars"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onOpenBarCustomizer()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_customize_bars_button")
                                        )
                                    }
                                }
                                WorkspaceBarItem.PDF_METADATA.id -> {
                                    WrapTopEditable(labelText = tr("Metadata"), iconVec = Icons.Default.Description) {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.Default.Description,
                                            contentDescription = tr("PDF Metadata Settings"),
                                            label = tr("Metadata"),
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenMetadataSettings()
                                            },
                                            size = 44.dp,
                                            modifier = Modifier.testTag("expressive_editor_metadata_button")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Prominent Export Pill Button (editable, corner-resizable & deletable in Edit Mode!)
                    if (hasExportInTopBar) {
                        val exportElemKey = "top_${WorkspaceBarItem.EXPORT.id}"
                        val exportCustomSz = layoutConfig.elementSizeOf(exportElemKey)
                        val exportShowsText = exportCustomSz?.showsTextLabel ?: true
                        val exportInteraction = remember { MutableInteractionSource() }
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val secondaryColor = MaterialTheme.colorScheme.secondary
                        val exportFg = com.example.ui.theme.ContrastEngine.bestContrastingInkArgb(primaryColor.toArgbLong()).let {
                            if (isLiquid) Color(it) else MaterialTheme.colorScheme.onPrimary
                        }
                        val exportBrush = when {
                            isLiquid -> Brush.horizontalGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.80f),
                                    primaryColor.copy(alpha = 0.92f)
                                )
                            )
                            else -> Brush.horizontalGradient(
                                colors = listOf(primaryColor, primaryColor)
                            )
                        }
                        val exportShape = rememberExpressiveTouchMorphShape(
                            interactionSource = exportInteraction,
                            pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
                            elementKey = exportElemKey
                        )
                        WorkspaceEditableElementChrome(
                            isEditMode = isArrangeMode,
                            elementKey = WorkspaceBarItem.EXPORT.id,
                            label = tr("Export"),
                            icon = Icons.Default.FileUpload,
                            sourceZone = WorkspaceDropZoneId.TOP_BAR_ACTIONS,
                            dragState = dragState,
                            canDelete = onDeleteTopAction != null,
                            onDelete = onDeleteTopAction?.let { del -> { del(WorkspaceBarItem.EXPORT.id) } },
                            onResizeDeltaDp = onResizeElement?.let { res ->
                                { dx, dy -> res(exportElemKey, dx, dy, WorkspaceElementSize.DEFAULT_LABELED_CHIP) }
                            },
                            onDropPayload = onDropPayload,
                            isMorphBlocked = morphConfig.isBlocked(exportElemKey),
                            onToggleMorphBlock = onToggleElementMorphBlock?.let { tog -> { tog(WorkspaceBarItem.EXPORT.id) } }
                        ) {
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (exportCustomSz != null) {
                                            Modifier
                                                .width(exportCustomSz.widthDp.dp)
                                                .height(exportCustomSz.heightDp.dp)
                                        } else {
                                            Modifier.defaultMinSize(minHeight = 44.dp)
                                        }
                                    )
                                    .tactileSpringPress(
                                        interactionSource = exportInteraction,
                                        pressedScale = 0.95f,
                                        liquidHighlightAlpha = 0.14f
                                    )
                                    .clip(exportShape)
                                    .background(exportBrush)
                                    .border(
                                        width = if (isLiquid) 1.dp else 0.dp,
                                        brush = specularRim,
                                        shape = exportShape
                                    )
                                    .clickable(
                                        interactionSource = exportInteraction,
                                        indication = androidx.compose.material3.ripple(bounded = true)
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onExportClick()
                                    }
                                    .padding(horizontal = if (exportShowsText) 15.dp else 10.dp, vertical = 10.dp)
                                    .testTag("expressive_editor_export_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FileUpload,
                                        contentDescription = tr("Export"),
                                        tint = exportFg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    if (exportShowsText) {
                                        Text(
                                            text = tr("Export"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = exportFg,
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
    }
    }

    if (showRenameDialog) {
        com.example.ui.theme.ExpressiveAlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(tr("Rename Project"), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text(tr("Document Name")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameText.isNotBlank()) onRenameDocument(renameText.trim())
                        showRenameDialog = false
                    },
                    colors = com.example.ui.theme.themedButtonColors(),
                    border = com.example.ui.theme.themedButtonBorder(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(tr("Save"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRenameDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(tr("Cancel"))
                }
            }
        )
    }
}

/**
 * Single-row Material 3 Expressive & Liquid Glass Studio Header Bar for Landscape & Wide Screens:
 * Left: Circular Back button + Document Title & Subtitle (tap to rename)
 * Center: Integrated sliding-pill Impose Layout / Read & Edit Text mode switcher
 * Right: Scrollable customizable Workspace Top Bar actions + glowing Export CTA pill
 */
@Composable
fun EditorExpressiveLandscapeTopBar(
    documentName: String,
    subtitle: String,
    canUndo: Boolean,
    canRedo: Boolean,
    topBarActions: List<String> = WorkspaceBarItem.DEFAULT_TOP_BAR,
    isFocusMode: Boolean = false,
    editorMode: EditorMode = EditorMode.IMPOSE,
    onSelectMode: (EditorMode) -> Unit,
    onBack: () -> Unit,
    onRenameDocument: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onDirectPrint: () -> Unit,
    onDirectPrintDoublePress: (() -> Unit)? = null,
    onDirectPrintLongPress: () -> Unit = {},
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onExportClick: () -> Unit,
    onToggleEditorMode: () -> Unit = {},
    onOpenOrganiser: () -> Unit = {},
    onScanPages: () -> Unit = {},
    onImportPdfs: () -> Unit = {},
    onImportImages: () -> Unit = {},
    onOpenBleedMarks: () -> Unit = {},
    onOpenSavings: () -> Unit = {},
    onOpenCustomGrid: () -> Unit = {},
    onSaveDraft: () -> Unit = {},
    onNewDocument: () -> Unit = {},
    onRotatePage: () -> Unit = {},
    onCropPage: () -> Unit = {},
    onInsertBlankPage: () -> Unit = {},
    onOpenBarCustomizer: () -> Unit = {},
    onOpenMetadataSettings: () -> Unit = {},
    isArrangeMode: Boolean = false,
    onToggleArrangeMode: (() -> Unit)? = null,
    onOpenArrangeSheet: (() -> Unit)? = null,
    moduleSize: WorkspaceModuleSize = WorkspaceModuleSize.NORMAL,
    includeStatusBarInset: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val colorful = LocalThemeColorfulPalette.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val specularRim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = true)
    val softRim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = false)
    val reducedMotion = rememberIsReducedMotionEnabled()

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(documentName) { mutableStateOf(documentName) }

    val effectiveActions = remember(topBarActions) {
        topBarActions.ifEmpty { WorkspaceBarItem.DEFAULT_TOP_BAR }
    }
    val hasExportInTopBar = WorkspaceBarItem.EXPORT.id in effectiveActions
    val scrollActions = remember(effectiveActions) {
        effectiveActions.filter { it != WorkspaceBarItem.EXPORT.id }
    }

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val cardBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        isFloatingBar = true
    )
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    ProvideClampedFontScale(maxScale = 1.16f) {
        val adaptiveMetrics = com.example.ui.theme.LocalStudioAdaptiveMetrics.current
        Box(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(
                    top = when {
                        !includeStatusBarInset -> 2.dp
                        adaptiveMetrics.isCompactHeight -> statusBarTop + 2.dp
                        else -> statusBarTop + 4.dp
                    },
                    start = 10.dp,
                    end = 10.dp,
                    bottom = if (adaptiveMetrics.isCompactHeight) 2.dp else 4.dp
                )
        ) {
            if (isLiquid) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f)
                        .liquidFrostedPanel(cornerRadius = 22.dp, borderAlpha = 0.36f, isButton = false)
                )
            } else if (isM3BlurActive) {
                Material3ExpressiveBlurBackdrop(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f),
                    cornerRadius = 20.dp,
                    baseColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    accentColor = MaterialTheme.colorScheme.primary,
                    blurRadius = 28.dp
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = when {
                    isLiquid || isM3BlurActive -> BorderStroke(1.dp, specularRim)
                    isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
                },
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Left: Back + Title/Subtitle
                    ExpressiveEditorCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Back to Home"),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBack()
                        },
                        size = 42.dp,
                        modifier = Modifier.testTag("expressive_editor_back_button")
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .widthIn(min = 110.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                renameText = documentName
                                showRenameDialog = true
                            }
                            .padding(vertical = 2.dp, horizontal = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = documentName.ifBlank { tr("Untitled Project") },
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 19.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                            color = subColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Center: Compact Segmented Mode Switcher Capsule (Impose | Read & Edit)
                    val isM3BlurLandscape = !isLiquid && LocalMaterialBlurEnabled.current
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.36f else 0.12f)
                            isM3BlurLandscape -> themedSettingsSubCardColor()
                            isPureWhite -> Color(0xFFF1F5F9)
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        border = when {
                            isLiquid || isM3BlurLandscape -> BorderStroke(0.9.dp, softRim)
                            isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            else -> null
                        },
                        modifier = Modifier
                            .weight(1.18f)
                            .widthIn(min = 218.dp, max = 340.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                Triple(EditorMode.IMPOSE, tr("Impose"), Icons.Default.Layers),
                                Triple(EditorMode.READ_AND_EDIT_OCR, tr("Read & Edit"), Icons.Default.TextFields)
                            ).forEach { (mode, label, icon) ->
                                val isSelected = editorMode == mode
                                val modeInteraction = remember { MutableInteractionSource() }
                                val pillBg by animateColorAsState(
                                    targetValue = when {
                                        isLiquid && isSelected -> Color.White.copy(alpha = if (isLightTone) 0.76f else 0.28f)
                                        isLiquid -> Color.Transparent
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> Color.Transparent
                                    },
                                    animationSpec = ExpressiveMotion.effects,
                                    label = "landscape_mode_pill_bg_${mode.name}"
                                )
                                val pillFg = when {
                                    isLiquid && !isLightTone -> Color.White.copy(alpha = if (isSelected) 1f else 0.78f)
                                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val landscapePillShape = rememberExpressiveTouchMorphShape(
                                    interactionSource = modeInteraction,
                                    baseShape = ExpressivePolygonShape.ROUNDED_RECTANGLE,
                                    selectedShape = ExpressivePolygonShape.HEXAGON,
                                    isSelected = isSelected,
                                    pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
                                    seedIndex = mode.ordinal
                                )
                                Surface(
                                    shape = landscapePillShape,
                                    color = pillBg,
                                    border = when {
                                        isLiquid && isSelected -> BorderStroke(0.9.dp, specularRim)
                                        else -> null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .tactileSpringPress(
                                            interactionSource = modeInteraction,
                                            pressedScale = 0.95f,
                                            liquidHighlightAlpha = 0.16f
                                        )
                                        .clip(landscapePillShape)
                                        .clickable(
                                            interactionSource = modeInteraction,
                                            indication = androidx.compose.material3.ripple(bounded = true)
                                        ) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectMode(mode)
                                        }
                                        .testTag(
                                            if (mode == EditorMode.IMPOSE) "expressive_mode_impose_button"
                                            else "expressive_mode_ocr_button"
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected && !isLiquid) colorful.primary else pillFg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = pillFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right: Scrollable customizable actions + Export CTA
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End)
                    ) {
                        if (onToggleArrangeMode != null) {
                            ExpressiveEditorCircleButton(
                                icon = if (isArrangeMode) Icons.Default.Check else Icons.Default.Edit,
                                contentDescription = tr(if (isArrangeMode) "Done Editing Workspace" else "Edit Workspace"),
                                label = tr("Edit"),
                                elementKey = "landscape_edit_workspace_btn",
                                isSelected = isArrangeMode,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleArrangeMode()
                                },
                                size = 42.dp,
                                modifier = Modifier.testTag("expressive_editor_arrange_button")
                            )
                        }
                        scrollActions.forEach { actionId ->
                            when (actionId) {
                                WorkspaceBarItem.SETTINGS.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.Settings,
                                        contentDescription = tr("Studio Settings"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenSettings()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_settings_button")
                                    )
                                }
                                WorkspaceBarItem.FOCUS_MODE.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = if (isFocusMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = tr("Focus Preview"),
                                        isSelected = isFocusMode,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleFocusMode()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_focus_button")
                                    )
                                }
                                WorkspaceBarItem.DIRECT_PRINT.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.Print,
                                        contentDescription = tr("Print Station (double-tap for Android Spooler, hold for filter)"),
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
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onDirectPrintLongPress()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_print_button")
                                    )
                                }
                                WorkspaceBarItem.UNDO_REDO.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = tr("Undo"),
                                        enabled = canUndo,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUndo()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_undo_button")
                                    )
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.AutoMirrored.Filled.Redo,
                                        contentDescription = tr("Redo"),
                                        enabled = canRedo,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRedo()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_redo_button")
                                    )
                                }
                                WorkspaceBarItem.MODE_SWITCH.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = if (editorMode == EditorMode.READ_AND_EDIT_OCR) Icons.Default.Layers else Icons.Default.TextFields,
                                        contentDescription = tr("Toggle Impose / OCR Mode"),
                                        isSelected = editorMode == EditorMode.READ_AND_EDIT_OCR,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleEditorMode()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_mode_switch_button")
                                    )
                                }
                                WorkspaceBarItem.REORDER.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.GridView,
                                        contentDescription = tr("Organise Pages"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenOrganiser()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_organiser_button")
                                    )
                                }
                                WorkspaceBarItem.SCAN_PAGES.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.CameraAlt,
                                        contentDescription = tr("Scan More Pages"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onScanPages()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_scan_button")
                                    )
                                }
                                WorkspaceBarItem.BLEED_MARKS.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.Straighten,
                                        contentDescription = tr("Bleed & Cut Marks"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenBleedMarks()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_bleed_button")
                                    )
                                }
                                WorkspaceBarItem.SAVINGS.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.Savings,
                                        contentDescription = tr("Paper & Eco Savings"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenSavings()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_savings_button")
                                    )
                                }
                                WorkspaceBarItem.CUSTOM_GRID.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.GridOn,
                                        contentDescription = tr("Custom Poster Grid"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenCustomGrid()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_custom_grid_button")
                                    )
                                }
                                WorkspaceBarItem.SAVE_DRAFT.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.Save,
                                        contentDescription = tr("Save to Drafts"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSaveDraft()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_save_draft_button")
                                    )
                                }
                                WorkspaceBarItem.NEW_DOCUMENT.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.Add,
                                        contentDescription = tr("New Document"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onNewDocument()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_new_doc_button")
                                    )
                                }
                                WorkspaceBarItem.ROTATE.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.AutoMirrored.Filled.RotateRight,
                                        contentDescription = tr("Rotate Page"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRotatePage()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_top_rotate_button")
                                    )
                                }
                                WorkspaceBarItem.CROP.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.Crop,
                                        contentDescription = tr("Crop Margins"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCropPage()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_top_crop_button")
                                    )
                                }
                                WorkspaceBarItem.INSERT_BLANK.id -> {
                                    var showTopAddMenu by remember { mutableStateOf(false) }
                                    Box {
                                        ExpressiveEditorCircleButton(
                                            icon = Icons.AutoMirrored.Filled.NoteAdd,
                                            contentDescription = tr("Add Page Options"),
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showTopAddMenu = true
                                            },
                                            size = 40.dp,
                                            modifier = Modifier.testTag("expressive_editor_top_add_page_button")
                                        )
                                        AddPageDropdownMenu(
                                            expanded = showTopAddMenu,
                                            onDismissRequest = { showTopAddMenu = false },
                                            onScanPages = onScanPages,
                                            onImportPdfs = onImportPdfs,
                                            onImportImages = onImportImages,
                                            onInsertBlank = onInsertBlankPage
                                        )
                                    }
                                }
                                WorkspaceBarItem.LANGUAGE.id -> {
                                    EditorLanguageSelectorPill()
                                }
                                WorkspaceBarItem.CUSTOMIZE_BARS.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.Dashboard,
                                        contentDescription = tr("Customize Workspace Bars"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenBarCustomizer()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_customize_bars_button")
                                    )
                                }
                                WorkspaceBarItem.PDF_METADATA.id -> {
                                    ExpressiveEditorCircleButton(
                                        icon = Icons.Default.Description,
                                        contentDescription = tr("PDF Metadata Settings"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenMetadataSettings()
                                        },
                                        size = 40.dp,
                                        modifier = Modifier.testTag("expressive_editor_metadata_button")
                                    )
                                }
                            }
                        }
                    }

                    // Pinned Export Pill CTA
                    if (hasExportInTopBar) {
                        val exportInteraction = remember { MutableInteractionSource() }
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val secondaryColor = MaterialTheme.colorScheme.secondary
                        val exportFg = Color(com.example.ui.theme.ContrastEngine.bestContrastingInkArgb(primaryColor.toArgbLong())).let {
                            if (isLiquid) it else MaterialTheme.colorScheme.onPrimary
                        }
                        val exportBrush = when {
                            isLiquid -> Brush.horizontalGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.72f),
                                    secondaryColor.copy(alpha = 0.85f)
                                )
                            )
                            else -> Brush.horizontalGradient(
                                colors = listOf(primaryColor, secondaryColor)
                            )
                        }
                        val landscapeExportShape = rememberExpressiveTouchMorphShape(
                            interactionSource = exportInteraction,
                            baseShape = ExpressivePolygonShape.CIRCLE,
                            selectedShape = ExpressivePolygonShape.HEXAGON,
                            isSelected = false,
                            pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
                            seedIndex = 3
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 42.dp)
                                .tactileSpringPress(
                                    interactionSource = exportInteraction,
                                    pressedScale = 0.94f,
                                    liquidHighlightAlpha = 0.18f
                                )
                                .shadow(
                                    elevation = 5.dp,
                                    shape = landscapeExportShape,
                                    ambientColor = primaryColor,
                                    spotColor = primaryColor
                                )
                                .clip(landscapeExportShape)
                                .background(exportBrush)
                                .border(
                                    width = if (isLiquid) 1.2.dp else 0.dp,
                                    brush = specularRim,
                                    shape = landscapeExportShape
                                )
                                .clickable(
                                    interactionSource = exportInteraction,
                                    indication = androidx.compose.material3.ripple(bounded = true)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onExportClick()
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("expressive_editor_export_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileUpload,
                                    contentDescription = null,
                                    tint = exportFg,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = tr("Export"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = exportFg,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        com.example.ui.theme.ExpressiveAlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(tr("Rename Project"), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text(tr("Document Name")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameText.isNotBlank()) onRenameDocument(renameText.trim())
                        showRenameDialog = false
                    },
                    colors = com.example.ui.theme.themedButtonColors(),
                    border = com.example.ui.theme.themedButtonBorder(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(tr("Save"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRenameDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(tr("Cancel"))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveEditorCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    size: Dp = 44.dp,
    label: String? = null,
    elementKey: String? = null,
    customSize: WorkspaceElementSize? = null,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val specularRim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = isSelected)
    val interactionSource = remember { MutableInteractionSource() }
    val reducedMotion = rememberIsReducedMotionEnabled()

    val showsExpandedText = (customSize?.showsTextLabel == true) && !label.isNullOrBlank()
    val targetWidth = customSize?.widthDp?.dp ?: size
    val targetHeight = customSize?.heightDp?.dp ?: size
    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatialDp),
        label = "editor_btn_w"
    )
    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatialDp),
        label = "editor_btn_h"
    )

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val bg by animateColorAsState(
        targetValue = when {
            isLiquid -> Color.White.copy(alpha = if (isSelected) (if (isLightTone) 0.74f else 0.30f) else (if (isLightTone) 0.55f else 0.16f))
            isPureWhite && !isM3BlurActive -> if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.White
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            isM3BlurActive -> themedFloatingGlassTintColor(MaterialTheme.colorScheme.surfaceContainerHighest, isFloatingBar = true)
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = ExpressiveMotion.effects,
        label = "editor_circle_bg"
    )
    val tint by animateColorAsState(
        targetValue = when {
            !enabled -> (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.34f)
            isLiquid && !isLightTone -> Color.White
            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ExpressiveMotion.effects,
        label = "editor_circle_tint"
    )

    val morphShape = rememberExpressiveTouchMorphShape(
        interactionSource = interactionSource,
        isSelected = isSelected,
        pressedCycle = if (showsExpandedText) ExpressivePolygonShape.WIDE_CHIP_CYCLE else ExpressivePolygonShape.TOUCH_CYCLE,
        elementKey = elementKey ?: "editor_btn_$contentDescription"
    )

    Surface(
        shape = morphShape,
        color = bg,
        border = when {
            isLiquid -> BorderStroke(1.dp, specularRim)
            isPureWhite && !isM3BlurActive -> BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            isSelected -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            isM3BlurActive -> BorderStroke(1.dp, specularRim)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f))
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(animatedWidth)
            .height(animatedHeight)
            .tactileSpringPress(
                interactionSource = interactionSource,
                enabled = enabled,
                pressedScale = 0.90f,
                liquidHighlightAlpha = 0.16f
            )
            .clip(morphShape)
            .then(
                if (!isSelected && (isLiquid || isM3BlurActive)) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = targetHeight / 2,
                        shape = morphShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (onLongClick != null || onDoubleClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        enabled = enabled,
                        onClick = onClick,
                        onDoubleClick = onDoubleClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        enabled = enabled,
                        onClick = onClick
                    )
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (showsExpandedText) 10.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(80)) togetherWith fadeOut(tween(80))
                    } else {
                        (scaleIn(initialScale = 0.84f, animationSpec = ExpressiveMotion.fastSpatial) +
                            fadeIn(ExpressiveMotion.fastSpatial)) togetherWith
                            (scaleOut(targetScale = 0.84f, animationSpec = ExpressiveMotion.fastSpatial) +
                                fadeOut(ExpressiveMotion.fastSpatial))
                    }
                },
                label = "editor_circle_icon_swap"
            ) { currentIcon ->
                Icon(
                    imageVector = currentIcon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(if (animatedHeight >= 56.dp) 22.dp else 19.dp)
                )
            }
            AnimatedVisibility(visible = showsExpandedText && !label.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Dual large pill mode switcher matching mockup with continuous spatial sliding active indicator:
 * [Layers] Impose Layout  |  [TT] Read & Edit Text
 */
@Composable
fun EditorExpressiveModeSwitcher(
    editorMode: EditorMode,
    onSelectMode: (EditorMode) -> Unit,
    moduleSize: WorkspaceModuleSize = WorkspaceModuleSize.NORMAL,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val specularRim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = true)
    val softRim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = false)
    val reducedMotion = rememberIsReducedMotionEnabled()

    val modes = remember {
        listOf(
            Triple(EditorMode.IMPOSE, "Impose Layout", Icons.Default.Layers),
            Triple(EditorMode.READ_AND_EDIT_OCR, "Read & Edit Text", Icons.Default.TextFields)
        )
    }
    val selectedIdx = if (editorMode == EditorMode.IMPOSE) 0 else 1
    val slideFractionState = animateFloatAsState(
        targetValue = selectedIdx.toFloat(),
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.tactileOvershoot),
        label = "editor_mode_slide_fraction"
    )
    val pillGap = 6.dp
    val pillMinHeight = when (moduleSize) {
        WorkspaceModuleSize.COMPACT -> 38.dp
        WorkspaceModuleSize.NORMAL -> 42.dp
        WorkspaceModuleSize.EXPANDED -> 48.dp
    }

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    ProvideClampedFontScale(maxScale = 1.24f) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = themedFloatingGlassTintColor(
            defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
            isFloatingBar = true
        ),
        border = when {
            isLiquid || isM3BlurActive -> BorderStroke(0.95.dp, softRim)
            isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp)
            .then(
                when {
                    isLiquid -> Modifier.liquidFrostedPanel(cornerRadius = 16.dp, useBackgroundOnly = true)
                    isM3BlurActive -> Modifier.android16BackdropBlur(cornerRadius = 16.dp, useBackgroundOnly = true)
                    else -> Modifier
                }
            )
    ) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp)
    ) {
        val pillWidthDp = ((maxWidth - pillGap) / 2f).coerceAtLeast(80.dp)
        val stepPx = with(LocalDensity.current) { (pillWidthDp + pillGap).toPx() }
        val pillShape = RoundedCornerShape(12.dp)

        // Continuous sliding active highlight surface with physical overshoot & settle
        Box(
            modifier = Modifier
                .matchParentSize()
                .zIndex(1f)
        ) {
            Surface(
                shape = pillShape,
                color = when {
                    isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.72f else 0.26f)
                    isPureWhite -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                border = when {
                    isLiquid -> BorderStroke(1.dp, specularRim)
                    else -> null
                },
                shadowElevation = 0.dp,
                modifier = Modifier
                    .width(pillWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = slideFractionState.value * stepPx
                    }
            ) {}
        }

        // Interactive foreground labels & icons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f),
            horizontalArrangement = Arrangement.spacedBy(pillGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            modes.forEachIndexed { idx, (mode, rawLabel, icon) ->
                val isSelected = editorMode == mode
                val interactionSource = remember { MutableInteractionSource() }
                val modeTouchShape = rememberExpressiveTouchMorphShape(
                    interactionSource = interactionSource,
                    isSelected = isSelected,
                    pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
                    elementKey = "mode_switcher_${mode.name}"
                )
                val contentTint by animateColorAsState(
                    targetValue = when {
                        isLiquid && !isLightTone -> Color.White.copy(alpha = if (isSelected) 1f else 0.74f)
                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = ExpressiveMotion.effects,
                    label = "editor_mode_tint_${mode.name}"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = pillMinHeight)
                        .tactileSpringPress(
                            interactionSource = interactionSource,
                            pressedScale = 0.96f,
                            liquidHighlightAlpha = 0.12f
                        )
                        .clip(modeTouchShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(bounded = true)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMode(mode)
                        }
                        .testTag("expressive_mode_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr(rawLabel),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentTint,
                            textAlign = TextAlign.Center,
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

/**
 * Collapsible Pages Strip with pill controls:
 * [Pages (N) ⌃]     [+ Add Page ⌄]
 * + Horizontal scrollable page thumbnail cards with top-left page number badge, bottom-right rotate FAB,
 *   post-crop highlight glow, and Split Spreads / Normalize Orientations quick tools.
 */
@Composable
fun EditorExpressivePagesStrip(
    pages: List<PageItem>,
    selectedPageId: String?,
    onSelectPage: (String) -> Unit,
    onRotatePage: (String) -> Unit,
    onMovePage: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    onImportPdfs: () -> Unit,
    onImportImages: () -> Unit,
    onScanPages: () -> Unit,
    onInsertBlank: () -> Unit,
    onOpenOrganiser: () -> Unit,
    onSplitSpreads: () -> Unit = {},
    onNormalizeOrientations: () -> Unit = {},
    highlightedPageIds: Set<String> = emptySet(),
    highlightNonce: Int = 0,
    defaultExpanded: Boolean = true,
    moduleSize: WorkspaceModuleSize = WorkspaceModuleSize.NORMAL,
    modifier: Modifier = Modifier
) {
    if (pages.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val colorful = LocalThemeColorfulPalette.current
    val specularRim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = false)
    val reducedMotion = rememberIsReducedMotionEnabled()
    val density = LocalDensity.current
    val listState = rememberLazyListState()

    var isExpanded by remember(defaultExpanded, moduleSize) {
        mutableStateOf(if (moduleSize == WorkspaceModuleSize.COMPACT) false else defaultExpanded)
    }
    var showAddMenu by remember { mutableStateOf(false) }

    // Continuous drag-to-reorder state for page thumbnails
    var draggedPageId by remember { mutableStateOf<String?>(null) }
    var draggedOffsetX by remember { mutableFloatStateOf(0f) }
    val latestPages by rememberUpdatedState(pages)
    val stepPx = remember(density) { with(density) { (78.dp + 10.dp).toPx() } }

    val highlightAlpha = remember { Animatable(0f) }
    LaunchedEffect(highlightNonce, highlightedPageIds) {
        if (highlightNonce > 0 && highlightedPageIds.isNotEmpty()) {
            highlightAlpha.snapTo(1f)
            highlightAlpha.animateTo(0f, animationSpec = tween(durationMillis = 1200))
        }
    }

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val pillBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        isFloatingBar = true
    )
    val addPillBg = when {
        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.62f else 0.22f)
        isM3BlurActive -> themedFloatingGlassTintColor(MaterialTheme.colorScheme.primaryContainer, isFloatingBar = true)
        isPureWhite -> colorful.primary.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val textColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val addTextColor = when {
        isLiquid && !isLightTone -> Color.White
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    val expandChevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatial),
        label = "pages_expand_chevron"
    )
    val addChevronRotation by animateFloatAsState(
        targetValue = if (showAddMenu) 180f else 0f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatial),
        label = "add_page_chevron"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = 14.dp,
                vertical = when (moduleSize) {
                    WorkspaceModuleSize.COMPACT -> 2.dp
                    WorkspaceModuleSize.NORMAL -> 4.dp
                    WorkspaceModuleSize.EXPANDED -> 8.dp
                }
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header pill row: Pages (N) ⌃  &  + Add Page ⌄
        ProvideClampedFontScale(maxScale = 1.24f) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val toggleInteraction = remember { MutableInteractionSource() }
            val toggleShape = rememberExpressiveTouchMorphShape(
                interactionSource = toggleInteraction,
                isSelected = isExpanded,
                pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
                elementKey = "pages_strip_toggle"
            )
            Surface(
                shape = toggleShape,
                color = pillBg,
                border = when {
                    isLiquid || isM3BlurActive -> BorderStroke(1.dp, specularRim)
                    isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                },
                modifier = Modifier
                    .tactileSpringPress(
                        interactionSource = toggleInteraction,
                        pressedScale = 0.94f,
                        liquidHighlightAlpha = 0.14f
                    )
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(toggleShape)
                    .then(
                        when {
                            isLiquid -> Modifier.liquidFrostedPanel(cornerRadius = 20.dp, isButton = true, useBackgroundOnly = true)
                            isM3BlurActive -> Modifier.android16BackdropBlur(
                                cornerRadius = 20.dp,
                                shape = toggleShape,
                                useBackgroundOnly = true,
                                isButton = true
                            )
                            else -> Modifier
                        }
                    )
                    .clickable(
                        interactionSource = toggleInteraction,
                        indication = androidx.compose.material3.ripple(bounded = true)
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isExpanded = !isExpanded
                    }
                    .testTag("expressive_pages_toggle_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewCarousel,
                        contentDescription = null,
                        tint = if (isLiquid && !isLightTone) Color(0xFF93C5FD) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "${tr("Pages")} (${pages.size})",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = tr(if (isExpanded) "Collapse Pages" else "Expand Pages"),
                        tint = textColor,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = expandChevronRotation }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Box {
                val addInteraction = remember { MutableInteractionSource() }
                val addPillShape = rememberExpressiveTouchMorphShape(
                    interactionSource = addInteraction,
                    isSelected = showAddMenu,
                    pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
                    elementKey = "pages_strip_add_page"
                )
                Surface(
                    shape = addPillShape,
                    color = addPillBg,
                    border = when {
                        isLiquid || isM3BlurActive -> BorderStroke(1.dp, specularRim)
                        isPureWhite -> BorderStroke(1.dp, colorful.primary.copy(alpha = 0.45f))
                        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    },
                    modifier = Modifier
                        .tactileSpringPress(
                            interactionSource = addInteraction,
                            pressedScale = 0.94f,
                            liquidHighlightAlpha = 0.15f
                        )
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(addPillShape)
                        .then(
                            when {
                                isLiquid -> Modifier.liquidFrostedPanel(cornerRadius = 20.dp, isButton = true, useBackgroundOnly = true)
                                isM3BlurActive -> Modifier.android16BackdropBlur(
                                    cornerRadius = 20.dp,
                                    shape = addPillShape,
                                    useBackgroundOnly = true,
                                    isButton = true
                                )
                                else -> Modifier
                            }
                        )
                        .clickable(
                            interactionSource = addInteraction,
                            indication = androidx.compose.material3.ripple(bounded = true)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showAddMenu = true
                        }
                        .testTag("expressive_add_page_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = addTextColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = tr("Add Page"),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = addTextColor,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = addTextColor,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer { rotationZ = addChevronRotation }
                        )
                    }
                }

                LiquidDropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false }
                ) {
                    val menuPrimary = MaterialTheme.colorScheme.primary
                    val menuNeutral = MaterialTheme.colorScheme.onSurfaceVariant
                    LiquidDropdownMenuItem(
                        text = { Text(tr("Import Files (PDF, Docs, PPT)")) },
                        leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = menuPrimary) },
                        onClick = {
                            showAddMenu = false
                            onImportPdfs()
                        }
                    )
                    LiquidDropdownMenuItem(
                        text = { Text(tr("Import Photos")) },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, tint = menuPrimary) },
                        onClick = {
                            showAddMenu = false
                            onImportImages()
                        }
                    )
                    LiquidDropdownMenuItem(
                        text = { Text(tr("Scan Pages")) },
                        leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null, tint = menuPrimary) },
                        onClick = {
                            showAddMenu = false
                            onScanPages()
                        }
                    )
                    LiquidDropdownMenuItem(
                        text = { Text(tr("Insert Blank Page")) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, tint = menuNeutral) },
                        onClick = {
                            showAddMenu = false
                            onInsertBlank()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    LiquidDropdownMenuItem(
                        text = { Text(tr("Organise Pages")) },
                        leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, tint = menuNeutral) },
                        onClick = {
                            showAddMenu = false
                            onOpenOrganiser()
                        }
                    )
                    LiquidDropdownMenuItem(
                        text = { Text(tr("Split Landscape Spreads")) },
                        leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null, tint = menuNeutral) },
                        onClick = {
                            showAddMenu = false
                            onSplitSpreads()
                        }
                    )
                    LiquidDropdownMenuItem(
                        text = { Text(tr("Normalize Orientations")) },
                        leadingIcon = { Icon(Icons.Default.StayCurrentPortrait, contentDescription = null, tint = menuNeutral) },
                        onClick = {
                            showAddMenu = false
                            onNormalizeOrientations()
                        }
                    )
                }
            }
        }
        }

        // Collapsible Thumbnail Strip with continuous long-press drag-to-reorder & tactile selection physics
        val stripSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
        AnimatedVisibility(
            visible = isExpanded,
            enter = expressiveSpringExpand(reducedMotion, stripSpeedScale),
            exit = expressiveSpringShrink(reducedMotion, stripSpeedScale)
        ) {
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
                    val isSelected = page.id == selectedPageId
                    val isHighlighted = page.id in highlightedPageIds && highlightAlpha.value > 0.05f
                    val isDragged = draggedPageId == page.id
                    val placementModifier = if (isDragged) {
                        Modifier.zIndex(6f)
                    } else {
                        Modifier
                            .zIndex(if (isSelected) 1f else 0f)
                            .animateItem(
                                placementSpec = ExpressiveMotion.respectReducedMotion(
                                    reducedMotion,
                                    ExpressiveMotion.defaultSpatialIntOffset
                                )
                            )
                    }

                    ExpressivePageThumbCard(
                        page = page,
                        index = index,
                        isSelected = isSelected,
                        isHighlighted = isHighlighted,
                        isDragged = isDragged,
                        dragOffsetX = if (isDragged) draggedOffsetX else 0f,
                        reducedMotion = reducedMotion,
                        onSelect = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectPage(page.id)
                        },
                        onRotate = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRotatePage(page.id)
                        },
                        onDragStart = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            draggedPageId = page.id
                            draggedOffsetX = 0f
                        },
                        onDragDelta = { deltaX ->
                            if (draggedPageId == page.id) {
                                draggedOffsetX += deltaX
                                val currentIdx = latestPages.indexOfFirst { it.id == page.id }
                                if (currentIdx != -1) {
                                    if (draggedOffsetX > stepPx * 0.62f && currentIdx < latestPages.lastIndex) {
                                        onMovePage(currentIdx, currentIdx + 1)
                                        draggedOffsetX -= stepPx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (draggedOffsetX < -stepPx * 0.62f && currentIdx > 0) {
                                        onMovePage(currentIdx, currentIdx - 1)
                                        draggedOffsetX += stepPx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        },
                        onDragFinish = {
                            val remaining = if (draggedPageId == page.id) draggedOffsetX else 0f
                            draggedPageId = null
                            draggedOffsetX = 0f
                            remaining
                        },
                        modifier = placementModifier
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressivePageThumbCard(
    page: PageItem,
    index: Int,
    isSelected: Boolean,
    isHighlighted: Boolean,
    isDragged: Boolean,
    dragOffsetX: Float,
    reducedMotion: Boolean,
    onSelect: () -> Unit,
    onRotate: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragFinish: () -> Float,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val scope = rememberCoroutineScope()
    val cardInteraction = remember { MutableInteractionSource() }
    val rotateInteraction = remember { MutableInteractionSource() }
    val releaseSettleOffsetX = remember { Animatable(0f) }
    val rotateIconKick = remember { Animatable(0f) }

    val selectionTransition = updateTransition(
        targetState = isSelected,
        label = "expressive_thumb_selection_${page.id}"
    )
    val animatedBorderWidth by selectionTransition.animateDp(
        transitionSpec = { ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatialDp) },
        label = "thumb_border_w"
    ) { selected ->
        if (selected || isHighlighted) 2.4.dp else 1.dp
    }
    val animatedCorner by selectionTransition.animateDp(
        transitionSpec = { ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.defaultSpatialDp) },
        label = "thumb_corner"
    ) { selected ->
        if (selected) 12.dp else 14.dp
    }
    val selectedScale by selectionTransition.animateFloat(
        transitionSpec = { ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.tactileOvershoot) },
        label = "thumb_sel_scale"
    ) { selected ->
        if (selected && !reducedMotion) 1.025f else 1f
    }
    val baseElevation by selectionTransition.animateDp(
        transitionSpec = { ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.defaultSpatialDp) },
        label = "thumb_elevation"
    ) { selected ->
        when {
            selected -> 6.dp
            else -> 2.dp
        }
    }

    val targetBorderColor = when {
        isHighlighted -> colorful.emerald
        isDragged -> if (isLiquid) Color(0xFFBFDBFE) else MaterialTheme.colorScheme.primary
        isSelected && isLiquid -> Color(0xFF93C5FD)
        isSelected -> MaterialTheme.colorScheme.primary
        isLiquid -> Color.White.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    val animatedBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "thumb_border_color"
    )
    val targetBadgeBg = when {
        isHighlighted -> colorful.emerald
        isSelected || isDragged -> MaterialTheme.colorScheme.primary
        else -> Color(0xFF1F2937)
    }
    val animatedBadgeBg by animateColorAsState(
        targetValue = targetBadgeBg,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "thumb_badge_bg"
    )
    val badgeFg = if ((isSelected || isDragged) && !isHighlighted) MaterialTheme.colorScheme.onPrimary else Color.White

    // Drag lift physics: subtle elevation, scale, upward lift, and gentle momentum tilt
    val dragLiftScale by animateFloatAsState(
        targetValue = if (isDragged && !reducedMotion) 1.07f else 1f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.defaultSpatial),
        label = "thumb_drag_scale"
    )
    val dragLiftElevation by animateDpAsState(
        targetValue = if (isDragged) 12.dp else baseElevation,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.defaultSpatialDp),
        label = "thumb_drag_elevation"
    )
    val dragLiftTranslationY by animateDpAsState(
        targetValue = if (isDragged && !reducedMotion) (-6).dp else 0.dp,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.defaultSpatialDp),
        label = "thumb_drag_lift_y"
    )
    val thumbShape = RoundedCornerShape(animatedCorner)

    Box(
        modifier = modifier
            .size(width = 78.dp, height = 100.dp)
            .graphicsLayer {
                val combinedScale = selectedScale * dragLiftScale
                scaleX = combinedScale
                scaleY = combinedScale
                translationX = if (isDragged) dragOffsetX else releaseSettleOffsetX.value
                translationY = dragLiftTranslationY.toPx()
                rotationZ = if (isDragged && !reducedMotion) {
                    (dragOffsetX / 28f).coerceIn(-4.2f, 4.2f)
                } else {
                    0f
                }
            }
            .tactileSpringPress(
                interactionSource = cardInteraction,
                enabled = !isDragged,
                pressedScale = 0.95f,
                liquidHighlightAlpha = 0.14f
            )
            .shadow(
                elevation = dragLiftElevation,
                shape = thumbShape
            )
            .clip(thumbShape)
            .background(Color.White)
            .border(
                width = animatedBorderWidth,
                color = animatedBorderColor,
                shape = thumbShape
            )
            .pointerInput(page.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.x)
                    },
                    onDragEnd = {
                        val remaining = onDragFinish()
                        if (!reducedMotion && kotlin.math.abs(remaining) > 1f) {
                            scope.launch {
                                releaseSettleOffsetX.snapTo(remaining)
                                releaseSettleOffsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = ExpressiveMotion.defaultSpatial
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        val remaining = onDragFinish()
                        if (!reducedMotion && kotlin.math.abs(remaining) > 1f) {
                            scope.launch {
                                releaseSettleOffsetX.snapTo(remaining)
                                releaseSettleOffsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = ExpressiveMotion.defaultSpatial
                                )
                            }
                        }
                    }
                )
            }
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = onSelect
            )
            .testTag("expressive_page_thumb_${index + 1}")
    ) {
        if (!page.isBlank && !page.bitmap.isRecycled) {
            CachedPageThumbnailImage(
                page = page,
                contentDescription = "${tr("Page")} ${index + 1}",
                maxDimPx = 280,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 3.dp, end = 3.dp, top = 18.dp, bottom = 16.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("Blank"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B)
                )
            }
        }

        // Top-left dark/accent pill page index badge
        Surface(
            shape = RoundedCornerShape(bottomEnd = 10.dp, topStart = 12.dp),
            color = animatedBadgeBg,
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.ExtraBold,
                color = badgeFg,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }

        // Bottom-right circular dark rotate button with crisp press + icon rotation response
        Surface(
            shape = CircleShape,
            color = if (isLiquid) Color(0xFF1E293B).copy(alpha = 0.92f) else MaterialTheme.colorScheme.inverseSurface,
            border = if (isLiquid) BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .size(30.dp)
                .tactileSpringPress(
                    interactionSource = rotateInteraction,
                    pressedScale = 0.88f,
                    liquidHighlightAlpha = 0.16f
                )
                .clip(CircleShape)
                .clickable(
                    interactionSource = rotateInteraction,
                    indication = null
                ) {
                    if (!reducedMotion) {
                        scope.launch {
                            rotateIconKick.animateTo(
                                targetValue = rotateIconKick.value + 90f,
                                animationSpec = ExpressiveMotion.fastSpatial
                            )
                        }
                    }
                    onRotate()
                }
                .testTag("expressive_rotate_page_${index + 1}")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.RotateRight,
                    contentDescription = "${tr("Rotate Page")} ${index + 1}",
                    tint = if (isLiquid) Color.White else MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = rotateIconKick.value }
                )
            }
        }
    }
}

/**
 * Floating 2-Row Bottom Tool Dock matching the Material 3 Expressive & Liquid Glass mockup,
 * fully driven by `bottomBarActions` (userPrefs.workspaceBottomBarActions) with complete imposition
 * modes, live Poster Grid size configurator, paper/orientation pickers, and every workspace tool.
 */
@Composable
fun EditorExpressiveBottomDock(
    config: SheetConfig,
    canDelete: Boolean,
    bottomBarActions: List<String> = WorkspaceBarItem.DEFAULT_BOTTOM_BAR,
    onSelectLayoutMode: (LayoutMode) -> Unit,
    onSelectImpositionOrder: (ImpositionOrder) -> Unit,
    onSelectPaperSize: (PaperSize) -> Unit,
    onToggleOrientation: () -> Unit = {},
    onSetPosterGrid: (rows: Int, cols: Int) -> Unit = { _, _ -> },
    onRotate: () -> Unit,
    onCrop: () -> Unit,
    onOrganise: () -> Unit,
    onDuplicate: () -> Unit,
    onInsertBlank: () -> Unit,
    onDelete: () -> Unit,
    onOpenCustomGrid: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onOpenMarginsControl: () -> Unit = onOpenFullSettings,
    onOpenLiveSchematics: () -> Unit = onOpenMarginsControl,
    onExportClick: () -> Unit = {},
    onDirectPrint: () -> Unit = {},
    onDirectPrintDoublePress: (() -> Unit)? = null,
    onDirectPrintLongPress: () -> Unit = {},
    onToggleFocusMode: () -> Unit = {},
    onToggleEditorMode: () -> Unit = {},
    onScanPages: () -> Unit = {},
    onImportPdfs: () -> Unit = {},
    onImportImages: () -> Unit = {},
    onOpenBleedMarks: () -> Unit = {},
    onOpenSavings: () -> Unit = {},
    onSaveDraft: () -> Unit = {},
    onNewDocument: () -> Unit = {},
    onOpenBarCustomizer: () -> Unit = {},
    onOpenMetadataSettings: () -> Unit = {},
    isArrangeMode: Boolean = false,
    layoutConfig: WorkspaceLayoutConfig = WorkspaceLayoutConfig.DEFAULT,
    dragState: WorkspaceDragDropState? = null,
    onDeleteBottomAction: ((String) -> Unit)? = null,
    onResizeElement: ((elementKey: String, dxDp: Float, dyDp: Float, baseSize: WorkspaceElementSize) -> Unit)? = null,
    onDropPayload: ((WorkspaceDragPayload, WorkspaceDropZoneId) -> Unit)? = null,
    morphConfig: com.example.model.ExpressiveMorphConfig = com.example.model.ExpressiveMorphConfig.DEFAULT,
    onToggleElementMorphBlock: ((String) -> Unit)? = null,
    moduleSize: WorkspaceModuleSize = WorkspaceModuleSize.NORMAL,
    applyNavBarInset: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val colorful = LocalThemeColorfulPalette.current
    val navBarInset = if (applyNavBarInset) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp
    val specularRim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = true)
    val softRim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = false)
    val reducedMotion = rememberIsReducedMotionEnabled()

    val dockPadV = when (moduleSize) {
        WorkspaceModuleSize.COMPACT -> 6.dp
        WorkspaceModuleSize.NORMAL -> 10.dp
        WorkspaceModuleSize.EXPANDED -> 14.dp
    }
    val dockRowGap = when (moduleSize) {
        WorkspaceModuleSize.COMPACT -> 5.dp
        WorkspaceModuleSize.NORMAL -> 8.dp
        WorkspaceModuleSize.EXPANDED -> 12.dp
    }

    val effectiveBottomActions = remember(bottomBarActions, isArrangeMode) {
        if (isArrangeMode) bottomBarActions else bottomBarActions
    }
    val showLayoutShortcuts = WorkspaceBarItem.LAYOUT_SHORTCUTS.id in effectiveBottomActions
    val row2ActionIds = remember(effectiveBottomActions) {
        effectiveBottomActions.filter { it != WorkspaceBarItem.LAYOUT_SHORTCUTS.id }
    }

    val isPoster1ToN = config.impositionOrder == ImpositionOrder.POSTER_TILING
    val isPosterNToN = config.impositionOrder == ImpositionOrder.POSTER_TILING_ALL
    val isPosterActive = isPoster1ToN || isPosterNToN

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val dockBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        isFloatingBar = true
    )
    val textColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    ProvideClampedFontScale(maxScale = 1.22f) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = navBarInset + 6.dp)
    ) {
        if (isLiquid) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .liquidFrostedPanel(cornerRadius = 28.dp, borderAlpha = 0.40f, isButton = false)
            )
        } else if (isM3BlurActive) {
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
            shape = RoundedCornerShape(28.dp),
            color = dockBg,
            border = when {
                isLiquid || isM3BlurActive -> BorderStroke(1.1.dp, specularRim)
                isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f))
            },
            shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .testTag("expressive_editor_bottom_dock")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = ExpressiveMotion.respectReducedMotion(
                            reducedMotion,
                            ExpressiveMotion.heavyPanelIntSize
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = dockPadV),
                verticalArrangement = Arrangement.spacedBy(dockRowGap)
            ) {
                // ROW 1: Visual Layout & Imposition Mode Cards (respects WorkspaceBarItem.LAYOUT_SHORTCUTS)
                if (showLayoutShortcuts) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isSequential = config.impositionOrder == ImpositionOrder.SEQUENTIAL
                        val isTwoInOne = config.layoutMode == LayoutMode.TWO_IN_ONE && isSequential

                        // Small Live Miniature Schematic Preview button -> opens Live Schematics Sheet menu
                        ExpressiveDockModeCard(
                            isSelected = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenLiveSchematics()
                            },
                            modifier = Modifier.testTag("expressive_live_schematic_btn")
                        ) {
                            CompactLiveSchematicThumbnail(
                                config = config,
                                width = 46.dp,
                                height = 30.dp
                            )
                        }

                        // 2-Up Side-by-Side Quick Tile (Dedicated labeled tile)
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.TwoUpSpread,
                            title = tr("2-Up"),
                            subtitle = tr("Side-by-Side"),
                            isSelected = isTwoInOne,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                onSelectLayoutMode(LayoutMode.TWO_IN_ONE)
                            },
                            modifier = Modifier.testTag("expressive_mode_2up")
                        )

                        // Split 1 to N
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.PosterSplitSingle,
                            title = tr("Split 1 to N"),
                            subtitle = if (isPoster1ToN) "${config.posterGridCols}×${config.posterGridRows}" else tr("1 Page → N Sheets"),
                            isSelected = isPoster1ToN,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (isPoster1ToN) onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                else onSelectImpositionOrder(ImpositionOrder.POSTER_TILING)
                            },
                            modifier = Modifier.testTag("expressive_mode_split_1_to_n")
                        )

                        // Split N
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.PosterSplitAll,
                            title = tr("Split N"),
                            subtitle = if (isPosterNToN) "${config.posterGridCols}×${config.posterGridRows}" else tr("N Pages"),
                            isSelected = isPosterNToN,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (isPosterNToN) onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                else onSelectImpositionOrder(ImpositionOrder.POSTER_TILING_ALL)
                            },
                            modifier = Modifier.testTag("expressive_mode_split_n")
                        )

                        // 1-in-1 Full
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.OneUpSheet,
                            title = tr("1-in-1"),
                            subtitle = tr("Full Page"),
                            isSelected = config.layoutMode == LayoutMode.ONE_IN_ONE && isSequential,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                onSelectLayoutMode(LayoutMode.ONE_IN_ONE)
                            },
                            modifier = Modifier.testTag("expressive_mode_1up")
                        )

                        // 2-Up Stack (Vertical)
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.TwoUpStack,
                            title = tr("2-Up Stack"),
                            subtitle = tr("Top / Bottom"),
                            isSelected = config.layoutMode == LayoutMode.TWO_IN_ONE_VERTICAL && isSequential,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                onSelectLayoutMode(LayoutMode.TWO_IN_ONE_VERTICAL)
                            },
                            modifier = Modifier.testTag("expressive_mode_2up_stack")
                        )

                        // Booklet (Saddle-Stitch)
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.BookletFold,
                            title = tr("Booklet"),
                            subtitle = tr("Saddle-Stitch"),
                            isSelected = config.impositionOrder == ImpositionOrder.BOOKLET,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSelectImpositionOrder(ImpositionOrder.BOOKLET)
                                onSelectLayoutMode(LayoutMode.TWO_IN_ONE)
                            },
                            modifier = Modifier.testTag("expressive_mode_booklet")
                        )

                        // 4-in-1 Grid
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.FourUpGrid,
                            title = tr("4-in-1"),
                            subtitle = tr("2×2 Grid"),
                            isSelected = config.layoutMode == LayoutMode.FOUR_IN_ONE && isSequential,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                onSelectLayoutMode(LayoutMode.FOUR_IN_ONE)
                            },
                            modifier = Modifier.testTag("expressive_mode_4up")
                        )

                        // 6-in-1 Grid
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.SixUpGrid,
                            title = tr("6-in-1"),
                            subtitle = tr("3×2 Grid"),
                            isSelected = config.layoutMode == LayoutMode.SIX_IN_ONE && isSequential,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                onSelectLayoutMode(LayoutMode.SIX_IN_ONE)
                            },
                            modifier = Modifier.testTag("expressive_mode_6up")
                        )

                        // 8-in-1 Grid
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.EightUpGrid,
                            title = tr("8-in-1"),
                            subtitle = tr("4×2 Grid"),
                            isSelected = config.layoutMode == LayoutMode.EIGHT_IN_ONE && isSequential,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                onSelectLayoutMode(LayoutMode.EIGHT_IN_ONE)
                            },
                            modifier = Modifier.testTag("expressive_mode_8up")
                        )

                        // Mini-Zine (8-Fold)
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.MiniZineFold,
                            title = tr("Mini-Zine"),
                            subtitle = tr("8-Fold 1-Sheet"),
                            isSelected = config.impositionOrder == ImpositionOrder.MINI_ZINE_8,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectLayoutMode(LayoutMode.EIGHT_IN_ONE)
                                onSelectImpositionOrder(ImpositionOrder.MINI_ZINE_8)
                            },
                            modifier = Modifier.testTag("expressive_mode_minizine")
                        )

                        // Cut & Stack
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.CutAndStack,
                            title = tr("Cut & Stack"),
                            subtitle = tr("Stacked Halves"),
                            isSelected = config.impositionOrder == ImpositionOrder.CUT_AND_STACK,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectImpositionOrder(ImpositionOrder.CUT_AND_STACK)
                            },
                            modifier = Modifier.testTag("expressive_mode_cut_stack")
                        )

                        // Step & Repeat
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.StepAndRepeat,
                            title = tr("Step & Repeat"),
                            subtitle = tr("Cards / Labels"),
                            isSelected = config.impositionOrder == ImpositionOrder.STEP_AND_REPEAT,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectLayoutMode(LayoutMode.EIGHT_IN_ONE)
                                onSelectImpositionOrder(ImpositionOrder.STEP_AND_REPEAT)
                            },
                            modifier = Modifier.testTag("expressive_mode_step_repeat")
                        )

                        // Custom Grid
                        ExpressiveDockLabeledCard(
                            icon = PageWeaverIcons.CustomGridMatrix,
                            title = tr("Custom"),
                            subtitle = tr("N×M Grid"),
                            isSelected = config.layoutMode == LayoutMode.CUSTOM_GRID,
                            textColor = textColor,
                            subTextColor = subTextColor,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenCustomGrid()
                            },
                            modifier = Modifier.testTag("expressive_mode_custom")
                        )
                    }
                }

                // Sub-Row: Live Poster Grid Size Configurator when Split 1 to N or Split N is active
                val posterSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
                AnimatedVisibility(
                    visible = isPosterActive,
                    enter = expressiveSpringExpand(reducedMotion, posterSpeedScale),
                    exit = expressiveSpringShrink(reducedMotion, posterSpeedScale)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("Poster Grid:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.primary
                        )
                        listOf(
                            Pair(2, 2) to "2×2",
                            Pair(3, 3) to "3×3",
                            Pair(2, 1) to "2×1",
                            Pair(1, 2) to "1×2",
                            Pair(4, 4) to "4×4"
                        ).forEach { (dim, label) ->
                            val (r, c) = dim
                            val isSel = config.posterGridRows == r && config.posterGridCols == c
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetPosterGrid(r, c)
                                },
                                colors = themedFilterChipColors(colorful.cyan),
                                border = themedFilterChipBorder(isSel, colorful.cyan),
                                label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenCustomGrid()
                            },
                            colors = themedFilterChipColors(colorful.violet),
                            border = themedFilterChipBorder(false, colorful.violet),
                            label = { Text(tr("Custom R×C…"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                // ROW 2: Fully Customizable Bottom Dock Actions (with in-place Edit Mode delete, corner resize & drag-and-drop)
                val isBottomDropActive = dragState?.activePayload is WorkspaceDragPayload.ActionButton ||
                    dragState?.activePayload is WorkspaceDragPayload.ActionGroup
                val isBottomDropHovered = isBottomDropActive && dragState.hoveredZone == WorkspaceDropZoneId.BOTTOM_DOCK_ACTIONS

                if (row2ActionIds.isNotEmpty() || isArrangeMode || isBottomDropActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .workspaceDropTarget(dragState = dragState, zoneId = WorkspaceDropZoneId.BOTTOM_DOCK_ACTIONS)
                            .then(
                                if (isBottomDropActive) {
                                    Modifier
                                        .border(
                                            width = if (isBottomDropHovered) 2.dp else 1.2.dp,
                                            color = if (isBottomDropHovered) MaterialTheme.colorScheme.tertiary
                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .padding(horizontal = 4.dp, vertical = 3.dp)
                                } else {
                                    Modifier
                                }
                            )
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(if (isArrangeMode) 4.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (row2ActionIds.isEmpty() && isArrangeMode) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = tr("Drag buttons or groups here from + Add"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }

                        row2ActionIds.forEach { actionId ->
                            val itemMeta = WorkspaceBarItem.fromId(actionId)
                            val elemKey = "dock_$actionId"
                            val customSz = layoutConfig.elementSizeOf(elemKey)
                            val itemLabel = itemMeta?.let { tr(it.title) } ?: actionId
                            val itemIcon = itemMeta?.getIcon() ?: Icons.Default.Tune

                            @Composable
                            fun WrapDockEditable(
                                labelText: String = itemLabel,
                                iconVec: ImageVector = itemIcon,
                                content: @Composable () -> Unit
                            ) {
                                WorkspaceEditableElementChrome(
                                    isEditMode = isArrangeMode,
                                    elementKey = actionId,
                                    label = labelText,
                                    icon = iconVec,
                                    sourceZone = WorkspaceDropZoneId.BOTTOM_DOCK_ACTIONS,
                                    dragState = dragState,
                                    canDelete = onDeleteBottomAction != null,
                                    onDelete = onDeleteBottomAction?.let { del -> { del(actionId) } },
                                    onResizeDeltaDp = onResizeElement?.let { res ->
                                        { dx, dy -> res(elemKey, dx, dy, WorkspaceElementSize.DEFAULT_LABELED_CHIP) }
                                    },
                                    onDropPayload = onDropPayload,
                                    isMorphBlocked = morphConfig.isBlocked(elemKey),
                                    onToggleMorphBlock = onToggleElementMorphBlock?.let { tog -> { tog(actionId) } },
                                    content = content
                                )
                            }

                            when (actionId) {
                                WorkspaceBarItem.ROTATE.id -> {
                                    WrapDockEditable(labelText = tr("Rotate"), iconVec = Icons.Default.RotateRight) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.RotateRight,
                                            label = tr("Rotate"),
                                            iconTint = colorful.amber,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRotate()
                                            },
                                            modifier = Modifier.testTag("expressive_action_rotate")
                                        )
                                    }
                                }
                                WorkspaceBarItem.CROP.id -> {
                                    WrapDockEditable(labelText = tr("Crop"), iconVec = Icons.Default.Crop) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Crop,
                                            label = tr("Crop"),
                                            iconTint = colorful.rose,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCrop()
                                            },
                                            modifier = Modifier.testTag("expressive_action_crop")
                                        )
                                    }
                                }
                                WorkspaceBarItem.REORDER.id -> {
                                    WrapDockEditable(labelText = tr("Organise"), iconVec = Icons.Default.GridView) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.GridView,
                                            label = tr("Organise"),
                                            iconTint = colorful.indigo,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOrganise()
                                            },
                                            modifier = Modifier.testTag("expressive_action_organise")
                                        )
                                    }
                                }
                                WorkspaceBarItem.DUPLICATE.id -> {
                                    WrapDockEditable(labelText = tr("Duplicate"), iconVec = Icons.Default.ContentCopy) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.ContentCopy,
                                            label = tr("Duplicate"),
                                            iconTint = colorful.cyan,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onDuplicate()
                                            },
                                            modifier = Modifier.testTag("expressive_action_duplicate")
                                        )
                                    }
                                }
                                WorkspaceBarItem.INSERT_BLANK.id -> {
                                    var showDockAddMenu by remember { mutableStateOf(false) }
                                    WrapDockEditable(labelText = tr("Add Page"), iconVec = Icons.AutoMirrored.Filled.NoteAdd) {
                                        Box {
                                            ExpressiveActionChip(
                                                icon = Icons.AutoMirrored.Filled.NoteAdd,
                                                label = tr("Add Page"),
                                                iconTint = colorful.emerald,
                                                textColor = textColor,
                                                softRim = softRim,
                                                elementKey = elemKey,
                                                customSize = customSz,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    showDockAddMenu = true
                                                },
                                                modifier = Modifier.testTag("expressive_action_blank")
                                            )
                                            AddPageDropdownMenu(
                                                expanded = showDockAddMenu,
                                                onDismissRequest = { showDockAddMenu = false },
                                                onScanPages = onScanPages,
                                                onImportPdfs = onImportPdfs,
                                                onImportImages = onImportImages,
                                                onInsertBlank = onInsertBlank
                                            )
                                        }
                                    }
                                }
                                WorkspaceBarItem.DELETE.id -> {
                                    if (canDelete || isArrangeMode) {
                                        WrapDockEditable(labelText = tr("Delete"), iconVec = Icons.Default.Delete) {
                                            ExpressiveActionChip(
                                                icon = Icons.Default.Delete,
                                                label = tr("Delete"),
                                                iconTint = colorful.coral,
                                                textColor = textColor,
                                                softRim = softRim,
                                                elementKey = elemKey,
                                                customSize = customSz,
                                                onClick = {
                                                    if (canDelete) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onDelete()
                                                    }
                                                },
                                                modifier = Modifier.testTag("expressive_action_delete")
                                            )
                                        }
                                    }
                                }
                                WorkspaceBarItem.PAPER_PICKER.id -> {
                                    var showPaperMenu by remember { mutableStateOf(false) }
                                    WrapDockEditable(labelText = config.paperSize.name, iconVec = Icons.Default.Description) {
                                        Box {
                                            ExpressiveActionChip(
                                                icon = Icons.Default.Description,
                                                label = config.paperSize.name,
                                                iconTint = colorful.sky,
                                                textColor = textColor,
                                                softRim = softRim,
                                                elementKey = elemKey,
                                                customSize = customSz,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    showPaperMenu = true
                                                },
                                                modifier = Modifier.testTag("expressive_action_paper")
                                            )
                                            LiquidDropdownMenu(
                                                expanded = showPaperMenu,
                                                onDismissRequest = { showPaperMenu = false }
                                            ) {
                                                PaperSize.entries.forEach { size ->
                                                    val isSel = size == config.paperSize
                                                    LiquidDropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = size.label,
                                                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Normal
                                                            )
                                                        },
                                                        isSelected = isSel,
                                                        trailingIcon = if (isSel) {
                                                            {
                                                                Icon(
                                                                    Icons.Default.Check,
                                                                    contentDescription = null,
                                                                    tint = colorful.emerald,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        } else null,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSelectPaperSize(size)
                                                            showPaperMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                WorkspaceBarItem.ORIENTATION.id -> {
                                    val isLandscapeSheet = config.orientation == SheetOrientation.LANDSCAPE ||
                                        (config.orientation == SheetOrientation.AUTO && config.paperSize.widthPt > config.paperSize.heightPt)
                                    val orientIcon = if (isLandscapeSheet) Icons.Default.StayCurrentLandscape else Icons.Default.StayCurrentPortrait
                                    val orientLabel = when (config.orientation) {
                                        SheetOrientation.AUTO -> tr("Auto")
                                        SheetOrientation.PORTRAIT -> tr("Portrait")
                                        SheetOrientation.LANDSCAPE -> tr("Landscape")
                                    }
                                    WrapDockEditable(labelText = orientLabel, iconVec = orientIcon) {
                                        ExpressiveActionChip(
                                            icon = orientIcon,
                                            label = orientLabel,
                                            iconTint = colorful.teal,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleOrientation()
                                            },
                                            modifier = Modifier.testTag("expressive_action_orientation")
                                        )
                                    }
                                }
                                WorkspaceBarItem.CUSTOM_GRID.id -> {
                                    WrapDockEditable(labelText = tr("Grid"), iconVec = Icons.Default.Apps) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Apps,
                                            label = tr("Grid"),
                                            iconTint = colorful.violet,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenCustomGrid()
                                            },
                                            modifier = Modifier.testTag("expressive_action_custom_grid")
                                        )
                                    }
                                }
                                WorkspaceBarItem.EXPORT.id -> {
                                    WrapDockEditable(labelText = tr("Export"), iconVec = Icons.Default.FileUpload) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.FileUpload,
                                            label = tr("Export"),
                                            iconTint = colorful.primary,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onExportClick()
                                            },
                                            modifier = Modifier.testTag("expressive_action_export")
                                        )
                                    }
                                }
                                WorkspaceBarItem.DIRECT_PRINT.id -> {
                                    WrapDockEditable(labelText = tr("Print"), iconVec = Icons.Default.Print) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Print,
                                            label = tr("Print"),
                                            iconTint = colorful.emerald,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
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
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onDirectPrintLongPress()
                                            },
                                            modifier = Modifier.testTag("expressive_action_print")
                                        )
                                    }
                                }
                                WorkspaceBarItem.FOCUS_MODE.id -> {
                                    WrapDockEditable(labelText = tr("Focus"), iconVec = Icons.Default.Visibility) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Visibility,
                                            label = tr("Focus"),
                                            iconTint = colorful.violet,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleFocusMode()
                                            },
                                            modifier = Modifier.testTag("expressive_action_focus")
                                        )
                                    }
                                }
                                WorkspaceBarItem.MODE_SWITCH.id -> {
                                    WrapDockEditable(labelText = tr("Mode"), iconVec = Icons.Default.AutoAwesome) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.AutoAwesome,
                                            label = tr("Mode"),
                                            iconTint = colorful.amber,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleEditorMode()
                                            },
                                            modifier = Modifier.testTag("expressive_action_mode")
                                        )
                                    }
                                }
                                WorkspaceBarItem.SCAN_PAGES.id -> {
                                    WrapDockEditable(labelText = tr("Scan"), iconVec = Icons.Default.CameraAlt) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.CameraAlt,
                                            label = tr("Scan"),
                                            iconTint = colorful.cyan,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onScanPages()
                                            },
                                            modifier = Modifier.testTag("expressive_action_scan")
                                        )
                                    }
                                }
                                WorkspaceBarItem.BLEED_MARKS.id -> {
                                    WrapDockEditable(labelText = tr("Bleed"), iconVec = Icons.Default.Straighten) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Straighten,
                                            label = tr("Bleed"),
                                            iconTint = colorful.rose,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenBleedMarks()
                                            },
                                            modifier = Modifier.testTag("expressive_action_bleed")
                                        )
                                    }
                                }
                                WorkspaceBarItem.SAVINGS.id -> {
                                    WrapDockEditable(labelText = tr("Eco"), iconVec = Icons.Default.Savings) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Savings,
                                            label = tr("Eco"),
                                            iconTint = colorful.emerald,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenSavings()
                                            },
                                            modifier = Modifier.testTag("expressive_action_savings")
                                        )
                                    }
                                }
                                WorkspaceBarItem.SAVE_DRAFT.id -> {
                                    WrapDockEditable(labelText = tr("Save"), iconVec = Icons.Default.Save) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Save,
                                            label = tr("Save"),
                                            iconTint = colorful.teal,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSaveDraft()
                                            },
                                            modifier = Modifier.testTag("expressive_action_save_draft")
                                        )
                                    }
                                }
                                WorkspaceBarItem.NEW_DOCUMENT.id -> {
                                    WrapDockEditable(labelText = tr("New"), iconVec = Icons.Default.Add) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Add,
                                            label = tr("New"),
                                            iconTint = colorful.primary,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onNewDocument()
                                            },
                                            modifier = Modifier.testTag("expressive_action_new_doc")
                                        )
                                    }
                                }
                                WorkspaceBarItem.CUSTOMIZE_BARS.id -> {
                                    WrapDockEditable(labelText = tr("Bars"), iconVec = Icons.Default.Dashboard) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Dashboard,
                                            label = tr("Bars"),
                                            iconTint = colorful.indigo,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onOpenBarCustomizer()
                                            },
                                            modifier = Modifier.testTag("expressive_action_customize_bars")
                                        )
                                    }
                                }
                                WorkspaceBarItem.PDF_METADATA.id -> {
                                    WrapDockEditable(labelText = tr("Metadata"), iconVec = Icons.Default.Description) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Description,
                                            label = tr("Metadata"),
                                            iconTint = colorful.violet,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenMetadataSettings()
                                            },
                                            modifier = Modifier.testTag("expressive_action_metadata")
                                        )
                                    }
                                }
                                WorkspaceBarItem.LANGUAGE.id -> {
                                    WrapDockEditable(labelText = tr("Language")) {
                                        EditorLanguageSelectorPill()
                                    }
                                }
                                WorkspaceBarItem.SETTINGS.id -> {
                                    WrapDockEditable(labelText = tr("Settings"), iconVec = Icons.Default.Tune) {
                                        ExpressiveActionChip(
                                            icon = Icons.Default.Tune,
                                            label = tr("Settings"),
                                            iconTint = colorful.violet,
                                            textColor = textColor,
                                            softRim = softRim,
                                            elementKey = elemKey,
                                            customSize = customSz,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenFullSettings()
                                            },
                                            modifier = Modifier.testTag("expressive_action_settings")
                                        )
                                    }
                                }
                            }
                        }

                        // Direct Margins & Gutter control studio trigger (resizable in Edit Mode)
                        val marginsKey = "dock_margins_btn"
                        WorkspaceEditableElementChrome(
                            isEditMode = isArrangeMode,
                            elementKey = marginsKey,
                            label = tr("Margins"),
                            icon = Icons.Default.Tune,
                            sourceZone = WorkspaceDropZoneId.BOTTOM_DOCK_ACTIONS,
                            dragState = null,
                            canDelete = false,
                            onResizeDeltaDp = onResizeElement?.let { res ->
                                { dx, dy -> res(marginsKey, dx, dy, WorkspaceElementSize.DEFAULT_LABELED_CHIP) }
                            },
                            isMorphBlocked = morphConfig.isBlocked(marginsKey),
                            onToggleMorphBlock = onToggleElementMorphBlock?.let { tog -> { tog("margins") } }
                        ) {
                            ExpressiveActionChip(
                                icon = Icons.Default.Tune,
                                label = tr("Margins"),
                                iconTint = colorful.violet,
                                textColor = textColor,
                                softRim = softRim,
                                elementKey = marginsKey,
                                customSize = layoutConfig.elementSizeOf(marginsKey),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenMarginsControl()
                                },
                                modifier = Modifier.testTag("expressive_action_margins")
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
private fun ExpressiveDockModeCard(
    isSelected: Boolean,
    onClick: () -> Unit,
    elementKey: String = "dock_mode_schematic",
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val rim = rememberEditorSpecularRim(isLightTone = isLightTone, strong = isSelected)

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val targetBg = when {
        isLiquid -> Color.White.copy(alpha = if (isSelected) (if (isLightTone) 0.75f else 0.28f) else (if (isLightTone) 0.42f else 0.14f))
        isPureWhite && !isM3BlurActive -> if (isSelected) colorful.primary.copy(alpha = 0.14f) else Color.White
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isM3BlurActive -> themedSettingsSubCardColor()
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "dock_mode_bg"
    )
    val animatedBorderWidth by animateDpAsState(
        targetValue = when {
            isLiquid && isSelected -> 1.3.dp
            else -> 1.dp
        },
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatialDp),
        label = "dock_mode_border_w"
    )
    val targetSolidBorderColor = when {
        isPureWhite -> if (isSelected) colorful.primary else MaterialTheme.colorScheme.outlineVariant
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val animatedSolidBorderColor by animateColorAsState(
        targetValue = targetSolidBorderColor,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "dock_mode_border_c"
    )
    val selectedScale by animateFloatAsState(
        targetValue = if (isSelected && !reducedMotion) 1.015f else 1f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.tactileOvershoot),
        label = "dock_mode_sel_scale"
    )

    val dockTileMorphShape = rememberExpressiveTouchMorphShape(
        interactionSource = interactionSource,
        isSelected = isSelected,
        pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
        elementKey = elementKey
    )

    Surface(
        shape = dockTileMorphShape,
        color = animatedBg,
        border = if (isLiquid || (isM3BlurActive && !isSelected)) {
            BorderStroke(animatedBorderWidth, rim)
        } else {
            BorderStroke(animatedBorderWidth, animatedSolidBorderColor)
        },
        modifier = modifier
            .graphicsLayer {
                scaleX = selectedScale
                scaleY = selectedScale
            }
            .tactileSpringPress(
                interactionSource = interactionSource,
                pressedScale = 0.94f,
                liquidHighlightAlpha = 0.15f
            )
            .defaultMinSize(minHeight = 52.dp)
            .clip(dockTileMorphShape)
            .then(
                if (!isSelected && (isLiquid || isM3BlurActive)) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 18.dp,
                        shape = dockTileMorphShape,
                        useBackgroundOnly = true
                    )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun ExpressiveDockLabeledCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    textColor: Color,
    subTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val reducedMotion = rememberIsReducedMotionEnabled()

    val targetTitleColor = when {
        isLiquid && !isLightTone -> Color.White
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> textColor
    }
    val targetIconTint = when {
        isLiquid && !isLightTone -> Color.White
        isSelected -> MaterialTheme.colorScheme.primary
        else -> textColor
    }
    val activeTitleColor by animateColorAsState(
        targetValue = targetTitleColor,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "dock_card_title_color"
    )
    val activeIconTint by animateColorAsState(
        targetValue = targetIconTint,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.effects),
        label = "dock_card_icon_tint"
    )

    ExpressiveDockModeCard(
        isSelected = isSelected,
        onClick = onClick,
        elementKey = "dock_tile_$title",
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = activeIconTint,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 17.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = activeTitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
                    color = if (isSelected && !isLiquid) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else subTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveActionChip(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    textColor: Color,
    softRim: Brush,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    elementKey: String? = null,
    customSize: WorkspaceElementSize? = null,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val showsText = customSize?.showsTextLabel ?: true
    val bg = when {
        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.54f else 0.18f)
        isM3BlurActive -> themedFloatingGlassTintColor(MaterialTheme.colorScheme.surfaceContainerHighest, isFloatingBar = true)
        isPureWhite -> Color.White
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val chipMorphShape = rememberExpressiveTouchMorphShape(
        interactionSource = interactionSource,
        isSelected = false,
        pressedCycle = if (showsText) ExpressivePolygonShape.WIDE_CHIP_CYCLE else ExpressivePolygonShape.TOUCH_CYCLE,
        elementKey = elementKey ?: "dock_chip_$label"
    )
    Surface(
        shape = chipMorphShape,
        color = bg,
        border = when {
            isLiquid || isM3BlurActive -> BorderStroke(1.dp, softRim)
            isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(
                if (customSize != null) {
                    Modifier
                        .width(customSize.widthDp.dp)
                        .height(customSize.heightDp.dp)
                } else {
                    Modifier.defaultMinSize(minHeight = 42.dp)
                }
            )
            .tactileSpringPress(
                interactionSource = interactionSource,
                pressedScale = 0.93f,
                liquidHighlightAlpha = 0.14f
            )
            .clip(chipMorphShape)
            .then(
                if (isLiquid || isM3BlurActive) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 18.dp,
                        shape = chipMorphShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (onLongClick != null || onDoubleClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        onClick = onClick,
                        onDoubleClick = onDoubleClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        onClick = onClick
                    )
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (showsText) 12.dp else 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(70)) togetherWith fadeOut(tween(50))
                    } else {
                        (scaleIn(initialScale = 0.84f, animationSpec = ExpressiveMotion.controlPress) +
                            fadeIn(ExpressiveMotion.fastSpatial)) togetherWith
                            (scaleOut(targetScale = 0.84f, animationSpec = ExpressiveMotion.fastSpatial) +
                                fadeOut(ExpressiveMotion.fastSpatial))
                    }
                },
                label = "action_chip_icon"
            ) { targetIcon ->
                Icon(
                    imageVector = targetIcon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(if ((customSize?.heightDp ?: 42f) >= 56f) 20.dp else 17.dp)
                )
            }
            AnimatedVisibility(visible = showsText) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
