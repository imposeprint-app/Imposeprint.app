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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExpressiveEditorCircleButton(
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
    val isLightTone = LocalIsLightCanvasTone.current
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

    val isM3BlurActive = LocalMaterialBlurEnabled.current
    val bg by animateColorAsState(
        targetValue = when {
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
            !enabled -> (MaterialTheme.colorScheme.onSurface).copy(alpha = 0.34f)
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
                specularHighlightAlpha = 0.16f
            )
            .clip(morphShape)
            .then(
                if (!isSelected && (isM3BlurActive)) {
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
                        (scaleIn(initialScale = 0.84f, animationSpec = ExpressiveMotion.navigationFade) +
                            fadeIn(ExpressiveMotion.navigationFade)) togetherWith
                            (scaleOut(targetScale = 0.84f, animationSpec = tween(90)) +
                                fadeOut(tween(90)))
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
    val isLightTone = LocalIsLightCanvasTone.current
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

    val isM3BlurActive = LocalMaterialBlurEnabled.current
    ProvideClampedFontScale(maxScale = 1.24f) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = themedFloatingGlassTintColor(
            defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
            isFloatingBar = true
        ),
        border = when {
            isM3BlurActive -> BorderStroke(0.95.dp, softRim)
            isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp)
            .then(
                when {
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
                    isPureWhite -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                border = when {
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
                            specularHighlightAlpha = 0.12f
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
    val isLightTone = LocalIsLightCanvasTone.current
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

    val isM3BlurActive = LocalMaterialBlurEnabled.current
    val pillBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        isFloatingBar = true
    )
    val addPillBg = when {
        isM3BlurActive -> themedFloatingGlassTintColor(MaterialTheme.colorScheme.primaryContainer, isFloatingBar = true)
        isPureWhite -> colorful.primary.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val textColor = MaterialTheme.colorScheme.onSurface
    val addTextColor = when {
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
                    isM3BlurActive -> BorderStroke(1.dp, specularRim)
                    isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                },
                modifier = Modifier
                    .tactileSpringPress(
                        interactionSource = toggleInteraction,
                        pressedScale = 0.94f,
                        specularHighlightAlpha = 0.14f
                    )
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(toggleShape)
                    .then(
                        when {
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
                        tint = MaterialTheme.colorScheme.primary,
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
                        isM3BlurActive -> BorderStroke(1.dp, specularRim)
                        isPureWhite -> BorderStroke(1.dp, colorful.primary.copy(alpha = 0.45f))
                        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    },
                    modifier = Modifier
                        .tactileSpringPress(
                            interactionSource = addInteraction,
                            pressedScale = 0.94f,
                            specularHighlightAlpha = 0.15f
                        )
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(addPillShape)
                        .then(
                            when {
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

                StudioDropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false }
                ) {
                    val menuPrimary = MaterialTheme.colorScheme.primary
                    val menuNeutral = MaterialTheme.colorScheme.onSurfaceVariant
                    StudioDropdownMenuItem(
                        text = { Text(tr("Import Files (PDF, Docs, PPT)")) },
                        leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = menuPrimary) },
                        onClick = {
                            showAddMenu = false
                            onImportPdfs()
                        }
                    )
                    StudioDropdownMenuItem(
                        text = { Text(tr("Import Photos")) },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, tint = menuPrimary) },
                        onClick = {
                            showAddMenu = false
                            onImportImages()
                        }
                    )
                    StudioDropdownMenuItem(
                        text = { Text(tr("Scan Pages")) },
                        leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null, tint = menuPrimary) },
                        onClick = {
                            showAddMenu = false
                            onScanPages()
                        }
                    )
                    StudioDropdownMenuItem(
                        text = { Text(tr("Insert Blank Page")) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, tint = menuNeutral) },
                        onClick = {
                            showAddMenu = false
                            onInsertBlank()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    StudioDropdownMenuItem(
                        text = { Text(tr("Organise Pages")) },
                        leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, tint = menuNeutral) },
                        onClick = {
                            showAddMenu = false
                            onOpenOrganiser()
                        }
                    )
                    StudioDropdownMenuItem(
                        text = { Text(tr("Split Landscape Spreads")) },
                        leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null, tint = menuNeutral) },
                        onClick = {
                            showAddMenu = false
                            onSplitSpreads()
                        }
                    )
                    StudioDropdownMenuItem(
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
        isDragged -> MaterialTheme.colorScheme.primary
        isSelected -> MaterialTheme.colorScheme.primary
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
        else -> MaterialTheme.colorScheme.scrim.copy(alpha = 0.86f)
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
                specularHighlightAlpha = 0.14f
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
            color = MaterialTheme.colorScheme.inverseSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .size(30.dp)
                .tactileSpringPress(
                    interactionSource = rotateInteraction,
                    pressedScale = 0.88f,
                    specularHighlightAlpha = 0.16f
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
                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = rotateIconKick.value }
                )
            }
        }
    }
}

