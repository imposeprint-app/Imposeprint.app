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
 * Floating 2-Row Bottom Tool Dock matching the Material 3 Expressive mockup,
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
    val isLightTone = LocalIsLightCanvasTone.current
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

    val isM3BlurActive = LocalMaterialBlurEnabled.current
    val dockBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        isFloatingBar = true
    )
    val textColor = MaterialTheme.colorScheme.onSurface
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    ProvideClampedFontScale(maxScale = 1.22f) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = navBarInset + 6.dp)
    ) {
        if (isM3BlurActive) {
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
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(28.dp),
            color = dockBg,
            border = when {
                isM3BlurActive -> BorderStroke(1.1.dp, specularRim)
                isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f))
            },
            shadowElevation = if (isM3BlurActive) 0.dp else 8.dp,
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
                            color = MaterialTheme.colorScheme.primary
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
                                            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp)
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
                                            StudioDropdownMenu(
                                                expanded = showPaperMenu,
                                                onDismissRequest = { showPaperMenu = false }
                                            ) {
                                                PaperSize.entries.forEach { size ->
                                                    val isSel = size == config.paperSize
                                                    StudioDropdownMenuItem(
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
