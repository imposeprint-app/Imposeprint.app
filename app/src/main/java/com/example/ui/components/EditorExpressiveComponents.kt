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
import com.example.ui.theme.StudioDropdownMenu
import com.example.ui.theme.StudioDropdownMenuItem
import com.example.ui.theme.LocalIsCustomTheme
import com.example.ui.theme.LocalIsLightCanvasTone
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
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
internal fun rememberEditorSpecularRim(isLightTone: Boolean, strong: Boolean = false): Brush =
    rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = strong)

/**
 * Material 3 Expressive Editor Header Card:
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
    val isLightTone = LocalIsLightCanvasTone.current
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

    val isM3BlurActive = LocalMaterialBlurEnabled.current
    val cardBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
        isFloatingBar = true
    )
    val titleColor = MaterialTheme.colorScheme.onSurface
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant

    ProvideClampedFontScale(maxScale = 1.24f) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = statusBarTop + 4.dp, start = 14.dp, end = 14.dp, bottom = 2.dp)
    ) {
        if (isM3BlurActive) {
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
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
            color = cardBg,
            border = when {
                isM3BlurActive -> BorderStroke(1.dp, specularRim)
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
                                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp)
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
                            MaterialTheme.colorScheme.onPrimary
                        }
                        val exportBrush = when {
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
                                        specularHighlightAlpha = 0.14f
                                    )
                                    .clip(exportShape)
                                    .background(exportBrush)
                                    .border(
                                        width = 0.dp,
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
