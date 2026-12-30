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

/**
 * Single-row Material 3 Expressive Studio Header Bar for Landscape & Wide Screens:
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
    val isLightTone = LocalIsLightCanvasTone.current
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

    val isM3BlurActive = LocalMaterialBlurEnabled.current
    val cardBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        isFloatingBar = true
    )
    val titleColor = MaterialTheme.colorScheme.onSurface
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant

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
            if (isM3BlurActive) {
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
                    val isM3BlurLandscape = LocalMaterialBlurEnabled.current
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            isM3BlurLandscape -> themedSettingsSubCardColor()
                            isPureWhite -> MaterialTheme.colorScheme.surfaceContainerLow
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        border = when {
                            isM3BlurLandscape -> BorderStroke(0.9.dp, softRim)
                            isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            else -> null
                        },
                        modifier = Modifier
                            .weight(1.22f)
                            .widthIn(min = 228.dp, max = 350.dp)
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
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> Color.Transparent
                                    },
                                    animationSpec = ExpressiveMotion.effects,
                                    label = "landscape_mode_pill_bg_${mode.name}"
                                )
                                val pillFg = when {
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
                                        else -> null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .defaultMinSize(minHeight = 40.dp)
                                        .tactileSpringPress(
                                            interactionSource = modeInteraction,
                                            pressedScale = 0.95f,
                                            specularHighlightAlpha = 0.16f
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
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) colorful.primary else pillFg,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = pillFg,
                                            maxLines = 1,
                                            softWrap = false,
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
                            MaterialTheme.colorScheme.onPrimary
                        }
                        val exportBrush = when {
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
                                    specularHighlightAlpha = 0.18f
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
                                    width = 0.dp,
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
