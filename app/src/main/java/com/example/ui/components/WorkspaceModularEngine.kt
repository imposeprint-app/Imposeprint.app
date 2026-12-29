package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.ExpressiveMorphConfig
import com.example.model.WorkspaceBarItem
import com.example.model.WorkspaceButtonGroup
import com.example.model.WorkspaceLayoutConfig
import com.example.model.WorkspaceModuleId
import com.example.model.WorkspaceModuleSize
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressivePolygonShape
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.rememberExpressiveTouchMorphShape
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.util.tr

/**
 * Target drop zones inside the live Main Workspace for direct drag-and-drop.
 */
enum class WorkspaceDropZoneId {
    TOP_BAR_ACTIONS,
    BOTTOM_DOCK_ACTIONS,
    MODULE_SLOT_0,
    MODULE_SLOT_1,
    MODULE_SLOT_2,
    MODULE_SLOT_3,
    MODULE_SLOT_4;

    fun slotIndexOrNull(): Int? = when (this) {
        MODULE_SLOT_0 -> 0
        MODULE_SLOT_1 -> 1
        MODULE_SLOT_2 -> 2
        MODULE_SLOT_3 -> 3
        MODULE_SLOT_4 -> 4
        else -> null
    }

    companion object {
        fun forModuleSlot(index: Int): WorkspaceDropZoneId = when (index.coerceIn(0, 4)) {
            0 -> MODULE_SLOT_0
            1 -> MODULE_SLOT_1
            2 -> MODULE_SLOT_2
            3 -> MODULE_SLOT_3
            else -> MODULE_SLOT_4
        }
    }
}

/**
 * Payload carried during a live Edit Mode drag-and-drop gesture.
 */
sealed interface WorkspaceDragPayload {
    val label: String
    val icon: ImageVector

    data class ActionButton(
        val actionId: String,
        override val label: String,
        override val icon: ImageVector,
        val sourceZone: WorkspaceDropZoneId? = null
    ) : WorkspaceDragPayload

    data class ActionGroup(
        val group: WorkspaceButtonGroup,
        override val label: String = group.title,
        override val icon: ImageVector = Icons.Default.Apps
    ) : WorkspaceDragPayload

    data class ModulePanel(
        val moduleId: WorkspaceModuleId,
        override val label: String = moduleId.label,
        override val icon: ImageVector = moduleIconFor(moduleId)
    ) : WorkspaceDragPayload
}

/**
 * Coordinates live drag-and-drop tracking across the entire Main Workspace and the Add Palette drawer.
 */
@Stable
class WorkspaceDragDropState {
    var activePayload by mutableStateOf<WorkspaceDragPayload?>(null)
        private set

    var pointerInRoot by mutableStateOf(Offset.Zero)
        private set

    var rootTopLeft by mutableStateOf(Offset.Zero)

    val zoneBounds = mutableStateMapOf<WorkspaceDropZoneId, Rect>()

    val hoveredZone: WorkspaceDropZoneId?
        get() {
            val payload = activePayload ?: return null
            val pt = pointerInRoot
            // Prioritize action bar drop zones for ActionButton & ActionGroup
            return zoneBounds.entries.firstOrNull { (zoneId, rect) ->
                isCompatible(payload, zoneId) && rect.inflate(18f).contains(pt)
            }?.key
        }

    fun isCompatible(payload: WorkspaceDragPayload, zoneId: WorkspaceDropZoneId): Boolean {
        return when (payload) {
            is WorkspaceDragPayload.ActionButton ->
                zoneId == WorkspaceDropZoneId.TOP_BAR_ACTIONS || zoneId == WorkspaceDropZoneId.BOTTOM_DOCK_ACTIONS
            is WorkspaceDragPayload.ActionGroup ->
                zoneId == WorkspaceDropZoneId.TOP_BAR_ACTIONS || zoneId == WorkspaceDropZoneId.BOTTOM_DOCK_ACTIONS
            is WorkspaceDragPayload.ModulePanel ->
                zoneId.slotIndexOrNull() != null
        }
    }

    fun startDrag(payload: WorkspaceDragPayload, startInRoot: Offset) {
        activePayload = payload
        pointerInRoot = startInRoot
    }

    fun updateDrag(delta: Offset) {
        pointerInRoot += delta
    }

    fun finishDrag(onDrop: (WorkspaceDragPayload, WorkspaceDropZoneId) -> Unit) {
        val payload = activePayload
        val target = hoveredZone
        activePayload = null
        if (payload != null && target != null) {
            onDrop(payload, target)
        }
    }

    fun cancelDrag() {
        activePayload = null
    }
}

@Composable
fun rememberWorkspaceDragDropState(): WorkspaceDragDropState = remember { WorkspaceDragDropState() }

/**
 * Registers a Composable's bounds in root coordinates as a live drag-and-drop target zone.
 */
@Composable
fun Modifier.workspaceDropTarget(
    dragState: WorkspaceDragDropState?,
    zoneId: WorkspaceDropZoneId
): Modifier {
    if (dragState == null) return this
    DisposableEffect(dragState, zoneId) {
        onDispose { dragState.zoneBounds.remove(zoneId) }
    }
    return this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            dragState.zoneBounds[zoneId] = coords.boundsInRoot()
        }
    }
}

/**
 * Root container wrapping the Main Workspace that renders the floating elevated drag ghost
 * smoothly following the user's finger across panels, bars, and the Add Drawer.
 */
@Composable
fun WorkspaceDragDropHost(
    dragState: WorkspaceDragDropState,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    dragState.rootTopLeft = coords.positionInRoot()
                }
            }
    ) {
        content()

        val payload = dragState.activePayload
        if (payload != null) {
            val localPos = dragState.pointerInRoot - dragState.rootTopLeft
            val hasValidTarget = dragState.hoveredZone != null

            Surface(
                shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
                color = when {
                    isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.90f else 0.34f)
                    hasValidTarget -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                },
                border = BorderStroke(
                    width = if (hasValidTarget) 2.dp else 1.2.dp,
                    color = when {
                        hasValidTarget -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outline
                    }
                ),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .zIndex(50f)
                    .graphicsLayer {
                        translationX = (localPos.x - 72f).coerceAtLeast(8f)
                        translationY = (localPos.y - 38f).coerceAtLeast(8f)
                        scaleX = if (hasValidTarget) 1.06f else 1.0f
                        scaleY = if (hasValidTarget) 1.06f else 1.0f
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = payload.icon,
                        contentDescription = null,
                        tint = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tr(payload.label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Subtle theme-aware scrim over the Main Workspace backdrop when Edit Mode is active:
 * gently darkens on dark themes and softly lightens/tints on light themes so editable controls pop.
 */
@Composable
fun WorkspaceEditModeBackdrop(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val isLightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val useLightScrim = if (isLiquid) isLightTone else isLightSurface

    val scrimColor by animateColorAsState(
        targetValue = when {
            !visible -> Color.Transparent
            useLightScrim -> MaterialTheme.colorScheme.surface.copy(alpha = 0.34f)
            else -> Color.Black.copy(alpha = 0.30f)
        },
        animationSpec = tween(220),
        label = "workspace_edit_backdrop_scrim"
    )

    if (visible || scrimColor.alpha > 0.005f) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(scrimColor)
        )
    }
}

/**
 * Sleek minimal floating pill bar shown during Edit Mode:
 * [ + Add ]  [ Reset ]  [ ✓ Done ]
 */
@Composable
fun WorkspaceEditFloatingBar(
    visible: Boolean,
    isAddDrawerOpen: Boolean,
    canReset: Boolean,
    onToggleAddDrawer: () -> Unit,
    onResetWorkspace: () -> Unit,
    onDone: () -> Unit,
    morphConfig: ExpressiveMorphConfig = ExpressiveMorphConfig.DEFAULT,
    onOpenShapeControls: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()

    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.EnterTransition.None else slideInVertically(
            animationSpec = ExpressiveMotion.scaledSpring(0.86f, 560f, speedScale, false)
        ) { -it } + fadeIn(ExpressiveMotion.scaledTween(130, speedScale, false)),
        exit = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.ExitTransition.None else slideOutVertically(
            animationSpec = ExpressiveMotion.scaledTween(130, speedScale, false)
        ) { -it } + fadeOut(ExpressiveMotion.scaledTween(105, speedScale, false)),
        modifier = modifier
    ) {
        val barBg = when {
            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.72f else 0.22f)
            isPureWhite -> Color(0xFFF8FAFC)
            else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
        }

        Surface(
            shape = CircleShape,
            color = barBg,
            border = when {
                isLiquid -> BorderStroke(1.2.dp, specularRim)
                else -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            },
            shadowElevation = if (isLiquid) 0.dp else 8.dp,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .testTag("workspace_edit_floating_bar")
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ExpressiveMorphPillButton(
                    label = if (isAddDrawerOpen) tr("Hide") else tr("Add"),
                    icon = if (isAddDrawerOpen) Icons.Default.Close else Icons.Default.Add,
                    isSelected = isAddDrawerOpen,
                    accentContainer = !isAddDrawerOpen,
                    elementKey = "edit_bar_add",
                    minHeight = 38.dp,
                    onClick = onToggleAddDrawer,
                    modifier = Modifier.testTag("workspace_edit_add_button")
                )

                if (onOpenShapeControls != null) {
                    val shapesLabel = when {
                        !morphConfig.enabled -> tr("Shapes Off")
                        morphConfig.blockedRuleCount > 0 -> "${tr("Shapes")} (${morphConfig.blockedRuleCount})"
                        else -> tr("Shapes")
                    }
                    ExpressiveMorphPillButton(
                        label = shapesLabel,
                        icon = if (!morphConfig.enabled || morphConfig.blockedRuleCount > 0) Icons.Default.Lock else Icons.Default.AutoAwesome,
                        isSelected = !morphConfig.enabled,
                        elementKey = "edit_bar_shapes",
                        minHeight = 38.dp,
                        onClick = onOpenShapeControls,
                        modifier = Modifier.testTag("workspace_edit_shapes_button")
                    )
                }

                if (canReset) {
                    ExpressiveMorphPillButton(
                        label = tr("Reset"),
                        icon = Icons.Default.Refresh,
                        isSelected = false,
                        elementKey = "edit_bar_reset",
                        minHeight = 38.dp,
                        onClick = onResetWorkspace,
                        modifier = Modifier.testTag("workspace_edit_reset_button")
                    )
                }

                ExpressiveMorphPillButton(
                    label = tr("Done"),
                    icon = Icons.Default.Check,
                    isSelected = true,
                    elementKey = "edit_bar_done",
                    minHeight = 38.dp,
                    onClick = onDone,
                    modifier = Modifier.testTag("workspace_edit_done_button")
                )
            }
        }
    }
}

/**
 * Clean widget-style in-place Edit Mode chrome for any individual button or chip:
 * - Top-Start corner: small crisp circular `−` (minus) delete badge to remove the button immediately.
 * - Bottom-End corner: small crisp corner drag handle to expand/shrink width & height live in any direction.
 * - Body drag (in Edit Mode): drag the button directly to another dock/bar area.
 * - In normal mode: renders `content()` completely clean with zero extra overhead or visual noise.
 */
@Composable
fun WorkspaceEditableElementChrome(
    isEditMode: Boolean,
    elementKey: String,
    label: String,
    icon: ImageVector,
    sourceZone: WorkspaceDropZoneId?,
    dragState: WorkspaceDragDropState?,
    canDelete: Boolean = true,
    onDelete: (() -> Unit)? = null,
    onResizeDeltaDp: ((dxDp: Float, dyDp: Float) -> Unit)? = null,
    onDropPayload: ((WorkspaceDragPayload, WorkspaceDropZoneId) -> Unit)? = null,
    isMorphBlocked: Boolean = false,
    onToggleMorphBlock: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!isEditMode) {
        Box(modifier = modifier) {
            content()
        }
        return
    }

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestOnResize by rememberUpdatedState(onResizeDeltaDp)
    val latestOnDrop by rememberUpdatedState(onDropPayload)

    Box(
        modifier = modifier
            .padding(top = 6.dp, start = 6.dp, end = 6.dp, bottom = 6.dp)
            .onGloballyPositioned { itemCoords = it }
            .then(
                if (dragState != null && latestOnDrop != null) {
                    Modifier.pointerInput(elementKey, sourceZone) {
                        detectDragGestures(
                            onDragStart = { localOffset ->
                                val rootOrigin = itemCoords?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                dragState.startDrag(
                                    payload = WorkspaceDragPayload.ActionButton(
                                        actionId = elementKey,
                                        label = label,
                                        icon = icon,
                                        sourceZone = sourceZone
                                    ),
                                    startInRoot = rootOrigin + localOffset
                                )
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragState.updateDrag(dragAmount)
                            },
                            onDragEnd = {
                                dragState.finishDrag { payload, target ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    latestOnDrop?.invoke(payload, target)
                                }
                            },
                            onDragCancel = {
                                dragState.cancelDrag()
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        // Subtle glowing outline showing this live element is editable
        Box(
            modifier = Modifier
                .border(
                    width = 1.2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp)
                )
                .padding(2.dp)
        ) {
            content()
        }

        // Top-Start Corner: Small crisp `−` minus delete badge with 48dp touch target
        if (canDelete && onDelete != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(8f)
                    .offset(x = (-15).dp, y = (-15).dp)
                    .size(48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDelete()
                    }
                    .testTag("workspace_delete_btn_$elementKey")
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "${tr("Remove")} $label",
                            tint = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Top-End Corner: Small crisp Shape Morph Block / Allow toggle badge with 48dp touch target
        if (onToggleMorphBlock != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(8f)
                    .offset(x = 15.dp, y = (-15).dp)
                    .size(48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleMorphBlock()
                    }
                    .testTag("workspace_block_shape_btn_$elementKey")
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isMorphBlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(
                        1.5.dp,
                        if (isMorphBlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMorphBlocked) Icons.Default.Lock else Icons.Default.AutoAwesome,
                            contentDescription = if (isMorphBlocked) {
                                "${tr("Unblock shape morph for")} $label"
                            } else {
                                "${tr("Block shape morph for")} $label"
                            },
                            tint = if (isMorphBlocked) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        // Bottom-End Corner: Live directional drag-to-resize handle with 48dp touch target
        if (onResizeDeltaDp != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(8f)
                    .offset(x = 15.dp, y = 15.dp)
                    .size(48.dp)
                    .pointerInput(elementKey) {
                        detectDragGestures(
                            onDragStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxDp = with(density) { dragAmount.x.toDp().value }
                                val dyDp = with(density) { dragAmount.y.toDp().value }
                                latestOnResize?.invoke(dxDp, dyDp)
                            }
                        )
                    }
                    .testTag("workspace_resize_handle_$elementKey")
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ZoomOutMap,
                            contentDescription = "${tr("Resize")} $label",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean, clutter-free in-place container for every Main Workspace Panel/Dock
 * (`TOP_HEADER`, `MODE_SWITCHER`, `PAGES_STRIP`, `SHEET_CANVAS`, `BOTTOM_DOCK`).
 * - Normal mode: zero chrome, zero headers, 100% pure UI.
 * - Edit mode: crisp thin outline, Top-Start `−` delete badge, Top-End drag-to-move grip
 *   (lets you drag Top Bar / Bottom Dock / any panel anywhere), Bottom-End corner resize handle,
 *   and glowing drop-zone indicator when another panel is dragged over it!
 */
@Composable
fun WorkspaceEditableModuleSlot(
    moduleId: WorkspaceModuleId,
    slotIndex: Int,
    layoutConfig: WorkspaceLayoutConfig,
    isEditMode: Boolean,
    dragState: WorkspaceDragDropState?,
    onDeleteModule: () -> Unit,
    onResizePanelDeltaDp: (dyDp: Float) -> Unit,
    onDropPayload: (WorkspaceDragPayload, WorkspaceDropZoneId) -> Unit,
    isSectionMorphBlocked: Boolean = false,
    onToggleSectionMorphBlock: (() -> Unit)? = null,
    fillContentWidth: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reducedMotion = rememberIsReducedMotionEnabled()

    val slotZoneId = WorkspaceDropZoneId.forModuleSlot(slotIndex)
    val activeDrag = dragState?.activePayload
    val isModuleDragActive = activeDrag is WorkspaceDragPayload.ModulePanel && activeDrag.moduleId != moduleId
    val isHoveredDropTarget = isModuleDragActive && dragState.hoveredZone == slotZoneId

    var panelCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var resizeAccumDp by remember(moduleId, isEditMode) { mutableFloatStateOf(0f) }
    val latestOnResize by rememberUpdatedState(onResizePanelDeltaDp)
    val latestOnDrop by rememberUpdatedState(onDropPayload)

    val outlineColor by animateColorAsState(
        targetValue = when {
            isHoveredDropTarget -> MaterialTheme.colorScheme.tertiary
            isModuleDragActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
            isEditMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
            else -> Color.Transparent
        },
        animationSpec = ExpressiveMotion.effects,
        label = "module_slot_border_${moduleId.id}"
    )

    val outlineWidth by animateDpAsState(
        targetValue = when {
            isHoveredDropTarget -> 2.5.dp
            isEditMode -> 1.25.dp
            else -> 0.dp
        },
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatialDp),
        label = "module_slot_bw_${moduleId.id}"
    )

    val canDeleteThisModule = layoutConfig.minimizedModules.size < WorkspaceModuleId.entries.size - 1

    Box(
        modifier = modifier
            .workspaceDropTarget(dragState = dragState, zoneId = slotZoneId)
            .onGloballyPositioned { panelCoords = it }
            .animateContentSize(
                animationSpec = if (reducedMotion) tween(100)
                else spring(dampingRatio = 0.74f, stiffness = 420f)
            )
            .then(
                if (isEditMode || isModuleDragActive) {
                    Modifier
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                        .border(
                            width = outlineWidth,
                            color = outlineColor,
                            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(26.dp)
                        )
                } else {
                    Modifier
                }
            )
            .testTag("workspace_module_${moduleId.id}")
    ) {
        Box(
            modifier = when {
                moduleId == WorkspaceModuleId.SHEET_CANVAS -> Modifier.fillMaxSize()
                fillContentWidth -> Modifier.fillMaxWidth()
                else -> Modifier
            }
        ) {
            content()
        }

        // Drop target pill indicator while dragging another dock/panel over this slot
        if (isHoveredDropTarget) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(12f)
            ) {
                Text(
                    text = "${tr("Drop")} ${tr(activeDrag.label)} ${tr("Here")}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        if (isEditMode) {
            // Top-Start Corner: Small crisp `−` minus delete badge for this entire panel/dock
            if (canDeleteThisModule) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-5).dp, y = (-9).dp)
                        .size(48.dp)
                        .zIndex(10f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDeleteModule()
                        }
                        .testTag("workspace_delete_module_${moduleId.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                        shadowElevation = 5.dp,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "${tr("Delete")} ${tr(moduleId.label)}",
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Top-End Corner: Compact Section Shape-Lock badge + draggable Move grip pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 6.dp, top = 2.dp)
                    .zIndex(10f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (onToggleSectionMorphBlock != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleSectionMorphBlock()
                            }
                            .testTag("workspace_block_section_shape_${moduleId.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSectionMorphBlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(
                                1.dp,
                                if (isSectionMorphBlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSectionMorphBlocked) Icons.Default.Lock else Icons.Default.AutoAwesome,
                                    contentDescription = if (isSectionMorphBlocked) {
                                        "${tr("Allow shape morph for")} ${tr(moduleId.label)}"
                                    } else {
                                        "${tr("Block shape morph for")} ${tr(moduleId.label)}"
                                    },
                                    tint = if (isSectionMorphBlocked) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                if (dragState != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        ),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .pointerInput(moduleId) {
                                detectDragGestures(
                                    onDragStart = { localOffset ->
                                        val attachedPanel = panelCoords?.takeIf { it.isAttached }
                                        val rootOrigin = attachedPanel?.positionInRoot() ?: Offset.Zero
                                        val widthPx = attachedPanel?.size?.width?.toFloat() ?: 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        dragState.startDrag(
                                            payload = WorkspaceDragPayload.ModulePanel(moduleId = moduleId),
                                            startInRoot = Offset(
                                                x = rootOrigin.x + (widthPx - 48f).coerceAtLeast(0f) + localOffset.x,
                                                y = rootOrigin.y + localOffset.y
                                            )
                                        )
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragState.updateDrag(dragAmount)
                                    },
                                    onDragEnd = {
                                        dragState.finishDrag { payload, target ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            latestOnDrop(payload, target)
                                        }
                                    },
                                    onDragCancel = {
                                        dragState.cancelDrag()
                                    }
                                )
                            }
                            .testTag("workspace_drag_module_${moduleId.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "${tr("Drag to move")} ${tr(moduleId.label)}",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tr(moduleId.shortLabel),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Bottom-End Corner: Live directional corner resize handle for this panel/dock
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 5.dp, y = 9.dp)
                    .size(48.dp)
                    .zIndex(10f)
                    .pointerInput(moduleId) {
                        detectDragGestures(
                            onDragStart = {
                                resizeAccumDp = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dyDp = with(density) { dragAmount.y.toDp().value }
                                if (moduleId == WorkspaceModuleId.SHEET_CANVAS) {
                                    latestOnResize(dyDp)
                                } else {
                                    resizeAccumDp += dyDp
                                    if (resizeAccumDp >= 26f) {
                                        resizeAccumDp = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnResize(26f)
                                    } else if (resizeAccumDp <= -26f) {
                                        resizeAccumDp = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnResize(-26f)
                                    }
                                }
                            }
                        )
                    }
                    .testTag("workspace_resize_module_${moduleId.id}")
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                    shadowElevation = 5.dp,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ZoomOutMap,
                            contentDescription = "${tr("Resize")} ${tr(moduleId.label)}",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek bottom drawer shown during Edit Mode when the user taps "+ Add".
 * Leaves the live Main Workspace visible above so users can drag Buttons, Button Groups,
 * or Panels/Docks directly from this menu into any specific drop zone on the workspace!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceAddPaletteDrawer(
    visible: Boolean,
    topBarActions: List<String>,
    bottomBarActions: List<String>,
    layoutConfig: WorkspaceLayoutConfig,
    dragState: WorkspaceDragDropState,
    onDropPayload: (WorkspaceDragPayload, WorkspaceDropZoneId) -> Unit,
    onQuickAddButton: (WorkspaceBarItem) -> Unit,
    onQuickAddGroup: (WorkspaceButtonGroup) -> Unit,
    onQuickRestoreModule: (WorkspaceModuleId) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Buttons, 1 = Groups, 2 = Panels & Docks

    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.EnterTransition.None else slideInVertically(
            animationSpec = ExpressiveMotion.scaledSpring(0.86f, 540f, speedScale, false)
        ) { it } + fadeIn(ExpressiveMotion.scaledTween(140, speedScale, false)),
        exit = if (reducedMotion || speedScale <= 0f) androidx.compose.animation.ExitTransition.None else slideOutVertically(
            animationSpec = ExpressiveMotion.scaledTween(135, speedScale, false)
        ) { it } + fadeOut(ExpressiveMotion.scaledTween(110, speedScale, false)),
        modifier = modifier
    ) {
        val drawerBg = when {
            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.84f else 0.26f)
            isPureWhite -> Color(0xFFF8FAFC)
            else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
        }
        val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
        val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.76f) else MaterialTheme.colorScheme.onSurfaceVariant

        Surface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomEnd = 0.dp,
                bottomStart = 0.dp
            ),
            color = drawerBg,
            border = when {
                isLiquid -> BorderStroke(1.2.dp, specularRim)
                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            },
            shadowElevation = if (isLiquid) 0.dp else 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 310.dp)
                .testTag("workspace_add_palette_drawer")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Add to Workspace"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor
                        )
                        Text(
                            text = tr("Drag any item onto the Top Bar, Bottom Dock, or workspace area — or tap to place"),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = subColor,
                            maxLines = 2
                        )
                    }
                    ExpressiveMorphIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = tr("Close Add Menu"),
                        elementKey = "palette_close_btn",
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = onClose,
                        modifier = Modifier.testTag("workspace_palette_close_button")
                    )
                }

                // Category Tabs: Buttons | Groups | Panels & Docks
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(0, tr("Buttons"), Icons.Default.Tune),
                        Triple(1, tr("Button Groups"), Icons.Default.Apps),
                        Triple(2, tr("Docks & Panels"), Icons.Default.Dashboard)
                    ).forEach { (tabIdx, tabLabel, tabIcon) ->
                        ExpressiveMorphPillButton(
                            label = tabLabel,
                            icon = tabIcon,
                            isSelected = selectedTab == tabIdx,
                            elementKey = "palette_tab_$tabIdx",
                            minHeight = 36.dp,
                            onClick = { selectedTab = tabIdx },
                            modifier = Modifier.testTag("workspace_palette_tab_$tabIdx")
                        )
                    }
                }

                // Scrollable Draggable Content Area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            // Sort hidden/deleted buttons first so users immediately find what they removed!
                            val sortedItems = remember(topBarActions, bottomBarActions) {
                                WorkspaceBarItem.entries.sortedBy { item ->
                                    val inAny = item.id in topBarActions || item.id in bottomBarActions
                                    if (inAny) 1 else 0
                                }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sortedItems.forEach { item ->
                                    val inTop = item.id in topBarActions
                                    val inBottom = item.id in bottomBarActions
                                    val statusBadge = when {
                                        inTop && inBottom -> tr("Both")
                                        inTop -> tr("Top")
                                        inBottom -> tr("Dock")
                                        else -> tr("Add")
                                    }
                                    DraggablePaletteChip(
                                        title = tr(item.title),
                                        badge = statusBadge,
                                        isAdded = inTop || inBottom,
                                        icon = item.getIcon(),
                                        payload = WorkspaceDragPayload.ActionButton(
                                            actionId = item.id,
                                            label = item.title,
                                            icon = item.getIcon(),
                                            sourceZone = null
                                        ),
                                        dragState = dragState,
                                        onDropPayload = onDropPayload,
                                        onTap = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onQuickAddButton(item)
                                        },
                                        modifier = Modifier.testTag("palette_btn_${item.id}")
                                    )
                                }
                            }
                        }

                        1 -> {
                            WorkspaceButtonGroup.entries.forEach { group ->
                                DraggablePaletteGroupCard(
                                    group = group,
                                    dragState = dragState,
                                    onDropPayload = onDropPayload,
                                    onTap = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onQuickAddGroup(group)
                                    },
                                    modifier = Modifier.testTag("palette_${group.id}")
                                )
                            }
                        }

                        2 -> {
                            // Panels & Docks — deleted ones highlighted first
                            val sortedModules = remember(layoutConfig.minimizedModules) {
                                WorkspaceModuleId.entries.sortedBy { mod ->
                                    if (layoutConfig.isExplicitlyMinimized(mod)) 0 else 1
                                }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sortedModules.forEach { mod ->
                                    val isHidden = layoutConfig.isMinimized(mod)
                                    DraggablePaletteChip(
                                        title = tr(mod.label),
                                        badge = if (isHidden) tr("Deleted") else tr("Active"),
                                        isAdded = !isHidden,
                                        icon = moduleIconFor(mod),
                                        payload = WorkspaceDragPayload.ModulePanel(moduleId = mod),
                                        dragState = dragState,
                                        onDropPayload = onDropPayload,
                                        onTap = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onQuickRestoreModule(mod)
                                        },
                                        modifier = Modifier.testTag("palette_module_${mod.id}")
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
private fun DraggablePaletteChip(
    title: String,
    badge: String,
    isAdded: Boolean,
    icon: ImageVector,
    payload: WorkspaceDragPayload,
    dragState: WorkspaceDragDropState,
    onDropPayload: (WorkspaceDragPayload, WorkspaceDropZoneId) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val interactionSource = remember { MutableInteractionSource() }
    var chipCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestOnDrop by rememberUpdatedState(onDropPayload)

    val chipShape = rememberExpressiveTouchMorphShape(
        interactionSource = interactionSource,
        pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
        elementKey = "palette_chip_${payload.label}"
    )

    Surface(
        shape = chipShape,
        color = when {
            isLiquid -> Color.White.copy(alpha = if (!isAdded) (if (isLightTone) 0.80f else 0.28f) else (if (isLightTone) 0.50f else 0.14f))
            !isAdded -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        border = BorderStroke(
            width = if (!isAdded) 1.3.dp else 1.dp,
            color = when {
                !isAdded -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
            }
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 42.dp)
            .onGloballyPositioned { chipCoords = it }
            .pointerInput(payload) {
                detectDragGestures(
                    onDragStart = { localOffset ->
                        val origin = chipCoords?.positionInRoot() ?: Offset.Zero
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragState.startDrag(payload, origin + localOffset)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragState.updateDrag(dragAmount)
                    },
                    onDragEnd = {
                        dragState.finishDrag { p, target ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnDrop(p, target)
                        }
                    },
                    onDragCancel = {
                        dragState.cancelDrag()
                    }
                )
            }
            .clip(chipShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onTap
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    isLiquid && !isLightTone -> Color.White
                    !isAdded -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = CircleShape,
                color = if (!isAdded) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun DraggablePaletteGroupCard(
    group: WorkspaceButtonGroup,
    dragState: WorkspaceDragDropState,
    onDropPayload: (WorkspaceDragPayload, WorkspaceDropZoneId) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val interactionSource = remember { MutableInteractionSource() }
    var cardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestOnDrop by rememberUpdatedState(onDropPayload)

    val payload = remember(group) { WorkspaceDragPayload.ActionGroup(group = group) }
    val cardShape = rememberExpressiveTouchMorphShape(
        interactionSource = interactionSource,
        pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
        elementKey = "palette_group_${group.id}"
    )

    Surface(
        shape = cardShape,
        color = when {
            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.65f else 0.18f)
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { cardCoords = it }
            .pointerInput(group) {
                detectDragGestures(
                    onDragStart = { localOffset ->
                        val origin = cardCoords?.positionInRoot() ?: Offset.Zero
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragState.startDrag(payload, origin + localOffset)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragState.updateDrag(dragAmount)
                    },
                    onDragEnd = {
                        dragState.finishDrag { p, target ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnDrop(p, target)
                        }
                    },
                    onDragCancel = {
                        dragState.cancelDrag()
                    }
                )
            }
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onTap
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SwapVert,
                contentDescription = null,
                tint = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tr(group.title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(group.subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.76f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = tr("Add Group"),
                tint = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Material 3 Expressive icon button with persistent randomized cyclic rounded-polygon morphing.
 * Stays in its newly morphed shape after every click until tapped again.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveMorphIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    baseShape: ExpressivePolygonShape = ExpressivePolygonShape.CIRCLE,
    selectedShape: ExpressivePolygonShape = ExpressivePolygonShape.STAR_8,
    seedIndex: Int = 0,
    elementKey: String? = null,
    size: Dp = 42.dp,
    iconSize: Dp = 19.dp,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isSelected)
    val interactionSource = remember { MutableInteractionSource() }

    val morphShape = rememberExpressiveTouchMorphShape(
        interactionSource = interactionSource,
        baseShape = baseShape,
        selectedShape = selectedShape,
        isSelected = isSelected,
        pressedCycle = ExpressivePolygonShape.TOUCH_CYCLE,
        seedIndex = seedIndex,
        elementKey = elementKey ?: "morph_icon_${contentDescription}_$seedIndex"
    )

    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val containerColor by animateColorAsState(
        targetValue = when {
            isLiquid -> Color.White.copy(
                alpha = if (isSelected) (if (isLightTone) 0.78f else 0.30f) else (if (isLightTone) 0.52f else 0.16f)
            )
            isPureWhite -> if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.White
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
        label = "morph_icon_bg"
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.34f)
            isLiquid && !isLightTone -> Color.White
            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
        label = "morph_icon_tint"
    )

    Surface(
        shape = morphShape,
        color = containerColor,
        border = when {
            isLiquid -> BorderStroke(1.dp, specularRim)
            isPureWhite -> BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            isSelected -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .tactileSpringPress(
                interactionSource = interactionSource,
                enabled = enabled,
                pressedScale = 0.90f,
                liquidHighlightAlpha = 0.18f
            )
            .clip(morphShape)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        enabled = enabled,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        enabled = enabled
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                }
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Material 3 Expressive wide pill / chip button with persistent randomized cyclic shape morphing.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveMorphPillButton(
    label: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    accentContainer: Boolean = false,
    seedIndex: Int = 0,
    elementKey: String? = null,
    minHeight: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isSelected || accentContainer)
    val interactionSource = remember { MutableInteractionSource() }

    val morphShape = rememberExpressiveTouchMorphShape(
        interactionSource = interactionSource,
        baseShape = ExpressivePolygonShape.ROUNDED_RECTANGLE,
        selectedShape = ExpressivePolygonShape.HEXAGON,
        isSelected = isSelected,
        pressedCycle = ExpressivePolygonShape.WIDE_CHIP_CYCLE,
        seedIndex = seedIndex,
        elementKey = elementKey ?: "morph_pill_${label}_$seedIndex"
    )

    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val containerColor by animateColorAsState(
        targetValue = when {
            isLiquid -> Color.White.copy(
                alpha = if (isSelected || accentContainer) (if (isLightTone) 0.78f else 0.30f)
                else (if (isLightTone) 0.54f else 0.16f)
            )
            isPureWhite -> when {
                accentContainer -> MaterialTheme.colorScheme.tertiaryContainer
                isSelected -> MaterialTheme.colorScheme.primaryContainer
                else -> Color.White
            }
            accentContainer -> MaterialTheme.colorScheme.tertiaryContainer
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
        label = "morph_pill_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = when {
            isLiquid && !isLightTone -> Color.White
            accentContainer -> MaterialTheme.colorScheme.onTertiaryContainer
            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
        label = "morph_pill_fg"
    )

    Surface(
        shape = morphShape,
        color = containerColor,
        border = when {
            isLiquid -> BorderStroke(1.dp, specularRim)
            isSelected -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            accentContainer -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f))
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        },
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .tactileSpringPress(
                interactionSource = interactionSource,
                pressedScale = 0.94f,
                liquidHighlightAlpha = 0.15f
            )
            .clip(morphShape)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true)
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected || accentContainer) FontWeight.ExtraBold else FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun moduleIconFor(id: WorkspaceModuleId): ImageVector = when (id) {
    WorkspaceModuleId.TOP_HEADER -> Icons.Default.ViewAgenda
    WorkspaceModuleId.MODE_SWITCHER -> Icons.Default.Layers
    WorkspaceModuleId.PAGES_STRIP -> Icons.Default.GridView
    WorkspaceModuleId.SHEET_CANVAS -> Icons.Default.ViewColumn
    WorkspaceModuleId.BOTTOM_DOCK -> Icons.Default.Tune
}
