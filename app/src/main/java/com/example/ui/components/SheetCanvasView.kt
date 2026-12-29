package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import kotlin.math.abs
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.StayCurrentLandscape
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Flip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComposedSheet
import com.example.model.SheetConfig
import com.example.util.PdfExporter
import kotlinx.coroutines.launch
import java.util.Locale

import com.example.ui.theme.ExpressiveButtonGroup
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFloatingGlassTintColor

@Composable
fun SheetCanvasView(
    sheets: List<ComposedSheet>,
    config: SheetConfig,
    onImportClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onToggleSheetOrientation: (sheetIndex: Int) -> Unit = {},
    onOpenBleedMarksConfig: () -> Unit = {},
    onOpenLiveSchematics: () -> Unit = onOpenBleedMarksConfig,
    onOpenImpositionDefaults: (() -> Unit)? = null,
    onToggleSafeZoneGuide: () -> Unit = {},
    onToggleBleedGuide: () -> Unit = {},
    onToggleCutLines: () -> Unit = {},
    onUpdateCellTransform: (pageId: String, scaleDelta: Float, panX: Float, panY: Float) -> Unit = { _, _, _, _ -> },
    onResetCellTransform: (pageId: String) -> Unit = {},
    onSwapPages: (sourceId: String, targetId: String) -> Unit = { _, _ -> },
    onSelectPage: (pageId: String) -> Unit = {},
    selectedPageId: String? = null,
    highlightedPageIds: Set<String> = emptySet(),
    highlightNonce: Int = 0,
    modifier: Modifier = Modifier
) {
    if (sheets.isEmpty()) {
        EmptyStateView(
            onImportDocument = onImportClick,
            onLoadSample = onLoadSampleClick,
            modifier = modifier
        )
        return
    }

    val haptic = LocalHapticFeedback.current
    val pagerState = rememberPagerState(pageCount = { sheets.size })
    val coroutineScope = rememberCoroutineScope()

    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Main Sheet Pager (fills all vertical space)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            HorizontalPager(
                state = pagerState,
                key = { pageIdx ->
                    if (pageIdx in sheets.indices) sheets[pageIdx].sheetIndex else pageIdx
                },
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { pageIdx ->
                val sheet = sheets.getOrNull(pageIdx) ?: return@HorizontalPager

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction)
                            val offsetAbs = abs(pageOffset).coerceIn(0f, 1f)
                            val depthScale = if (reducedMotion) 1f else 1f - offsetAbs * 0.06f
                            scaleX = depthScale
                            scaleY = depthScale
                            alpha = 1f - offsetAbs * 0.24f
                            rotationY = if (reducedMotion) 0f else pageOffset * -4.2f
                            cameraDistance = 18f * density
                        }
                ) {
                    SingleSheetRenderCard(
                        sheet = sheet,
                        config = config,
                        onToggleOrientation = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSheetOrientation(sheet.sheetIndex)
                        },
                        onOpenBleedMarks = onOpenBleedMarksConfig,
                        onUpdateCellTransform = onUpdateCellTransform,
                        onResetCellTransform = onResetCellTransform,
                        onSwapPages = onSwapPages,
                        onSelectPage = onSelectPage,
                        selectedPageId = selectedPageId,
                        highlightedPageIds = highlightedPageIds,
                        highlightNonce = highlightNonce
                    )
                }
            }
        }

        // Docked Sheet Switcher Bar (Positioned below the canvas so it never covers document text)
        val currentSheet = sheets.getOrNull(pagerState.currentPage)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
                val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
                val pillBg = themedFloatingGlassTintColor(
                    defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    isFloatingBar = true
                )
                val centerPillBg = when {
                    isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.72f else 0.24f)
                    isPureWhite -> colorful.primary.copy(alpha = 0.12f)
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
                val pillSpecularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)
                val pillBorder = when {
                    isLiquid || isM3BlurActive -> BorderStroke(1.1.dp, pillSpecularRim)
                    isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f))
                }
                val pagerTextColor = when {
                    isLiquid && !isLightTone -> Color.White
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                }
                val chevronActiveTint = when {
                    isLiquid && !isLightTone -> Color.White
                    else -> MaterialTheme.colorScheme.primary
                }

                val distinctPagesOnCurrentSheet = remember(currentSheet?.cells) {
                    currentSheet?.cells?.mapNotNull { it.pageItem }?.distinctBy { it.id }.orEmpty()
                }
                val swapIconRotation = remember { Animatable(0f) }

                ProvideClampedFontScale(maxScale = 1.20f) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                Surface(
                    shape = CircleShape,
                    color = pillBg,
                    border = pillBorder,
                    shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 4.dp,
                    modifier = when {
                        isLiquid -> Modifier.liquidFrostedPanel(cornerRadius = 24.dp, isButton = false, useBackgroundOnly = true)
                        isM3BlurActive -> Modifier.android16BackdropBlur(
                            cornerRadius = 24.dp,
                            shape = CircleShape,
                            useBackgroundOnly = true,
                            isButton = false
                        )
                        else -> Modifier
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val prevInteraction = remember { MutableInteractionSource() }
                        val canGoPrev = pagerState.currentPage > 0
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .tactileSpringPress(
                                    interactionSource = prevInteraction,
                                    enabled = canGoPrev,
                                    pressedScale = 0.90f,
                                    liquidHighlightAlpha = 0.14f
                                )
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = prevInteraction,
                                    indication = null,
                                    enabled = canGoPrev
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = com.example.util.tr("Previous Sheet"),
                                tint = if (canGoPrev) {
                                    chevronActiveTint
                                } else {
                                    (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.32f)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        val pillInteraction = remember { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = centerPillBg,
                            modifier = Modifier
                                .tactileSpringPress(
                                    interactionSource = pillInteraction,
                                    pressedScale = 0.94f,
                                    liquidHighlightAlpha = 0.14f
                                )
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = pillInteraction,
                                    indication = androidx.compose.material3.ripple(bounded = true)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenLiveSchematics()
                                }
                                .testTag("expressive_sheet_schematic_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = com.example.util.tr("Open Live Schematics"),
                                    tint = pagerTextColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                AnimatedContent(
                                    targetState = pagerState.currentPage,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            fadeIn(tween(80)) togetherWith fadeOut(tween(60))
                                        } else {
                                            val dir = if (targetState > initialState) 1 else -1
                                            (slideInVertically(androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 680f)) { dir * 14 } +
                                                fadeIn(ExpressiveMotion.navigationFade)) togetherWith
                                                (slideOutVertically(tween(110)) { -dir * 14 } +
                                                    fadeOut(tween(95))) using
                                                androidx.compose.animation.SizeTransform(clip = true)
                                        }
                                    },
                                    label = "expressive_sheet_counter"
                                ) { pageIndex ->
                                    Text(
                                        text = "${com.example.util.tr("Sheet")} ${pageIndex + 1}/${sheets.size} • ${config.paperSize.name}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = pagerTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (currentSheet?.isOddExpanded == true) {
                                    Text(
                                        text = "• ${com.example.util.tr("Full")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = pagerTextColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        val nextInteraction = remember { MutableInteractionSource() }
                        val canGoNext = pagerState.currentPage < sheets.size - 1
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .tactileSpringPress(
                                    interactionSource = nextInteraction,
                                    enabled = canGoNext,
                                    pressedScale = 0.90f,
                                    liquidHighlightAlpha = 0.14f
                                )
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = nextInteraction,
                                    indication = null,
                                    enabled = canGoNext
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = com.example.util.tr("Next Sheet"),
                                tint = if (canGoNext) {
                                    chevronActiveTint
                                } else {
                                    (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.32f)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Docked Swap Pill (outside paper sheet so it never obscures sheet content)
                if (distinctPagesOnCurrentSheet.size >= 2) {
                    val firstId = selectedPageId?.takeIf { id -> distinctPagesOnCurrentSheet.any { it.id == id } }
                        ?: distinctPagesOnCurrentSheet[0].id
                    val secondId = distinctPagesOnCurrentSheet.firstOrNull { it.id != firstId }?.id
                        ?: distinctPagesOnCurrentSheet[1].id
                    val swapInteraction = remember { MutableInteractionSource() }
                    val swapContentColor = when {
                        isLiquid -> if (isLightTone) MaterialTheme.colorScheme.onSurface else Color.White
                        else -> MaterialTheme.colorScheme.onPrimary
                    }
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.68f) else Color(0xFF475569).copy(alpha = 0.54f)
                            isM3BlurActive -> themedFloatingGlassTintColor(MaterialTheme.colorScheme.primary, isFloatingBar = true)
                            else -> MaterialTheme.colorScheme.primary
                        },
                        border = when {
                            isLiquid || isM3BlurActive -> BorderStroke(1.1.dp, pillSpecularRim)
                            else -> null
                        },
                        shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 4.dp,
                        modifier = Modifier
                            .tactileSpringPress(
                                interactionSource = swapInteraction,
                                pressedScale = 0.94f,
                                liquidHighlightAlpha = 0.14f
                            )
                            .defaultMinSize(minHeight = 44.dp)
                            .then(
                                when {
                                    isLiquid -> Modifier.liquidFrostedPanel(cornerRadius = 22.dp, isButton = true, useBackgroundOnly = true)
                                    isM3BlurActive -> Modifier.android16BackdropBlur(
                                        cornerRadius = 22.dp,
                                        shape = CircleShape,
                                        useBackgroundOnly = true,
                                        isButton = true
                                    )
                                    else -> Modifier
                                }
                            )
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = swapInteraction,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!reducedMotion) {
                                    coroutineScope.launch {
                                        swapIconRotation.animateTo(
                                            targetValue = swapIconRotation.value + 180f,
                                            animationSpec = ExpressiveMotion.defaultSpatial
                                        )
                                    }
                                }
                                onSwapPages(firstId, secondId)
                            }
                            .testTag("expressive_sheet_swap_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flip,
                                contentDescription = com.example.util.tr("Swap Pages"),
                                tint = swapContentColor,
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer { rotationY = swapIconRotation.value }
                            )
                            Text(
                                text = com.example.util.tr("Swap"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = swapContentColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Quick Defaults Pill (opens Imposition Defaults tab inside Live Preview Studio)
                if (onOpenImpositionDefaults != null) {
                    val defaultsInteraction = remember { MutableInteractionSource() }
                    val defaultsFg = when {
                        isLiquid && !isLightTone -> Color.White
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    }
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.62f else 0.20f)
                            isM3BlurActive -> themedFloatingGlassTintColor(MaterialTheme.colorScheme.secondaryContainer, isFloatingBar = true)
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        },
                        border = when {
                            isLiquid || isM3BlurActive -> BorderStroke(1.1.dp, pillSpecularRim)
                            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        },
                        shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 3.dp,
                        modifier = Modifier
                            .tactileSpringPress(
                                interactionSource = defaultsInteraction,
                                pressedScale = 0.94f,
                                liquidHighlightAlpha = 0.14f
                            )
                            .defaultMinSize(minHeight = 44.dp)
                            .then(
                                when {
                                    isLiquid -> Modifier.liquidFrostedPanel(cornerRadius = 22.dp, isButton = true, useBackgroundOnly = true)
                                    isM3BlurActive -> Modifier.android16BackdropBlur(
                                        cornerRadius = 22.dp,
                                        shape = CircleShape,
                                        useBackgroundOnly = true,
                                        isButton = true
                                    )
                                    else -> Modifier
                                }
                            )
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = defaultsInteraction,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenImpositionDefaults()
                            }
                            .testTag("expressive_sheet_defaults_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DisplaySettings,
                                contentDescription = com.example.util.tr("Imposition Defaults"),
                                tint = defaultsFg,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = com.example.util.tr("Defaults"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = defaultsFg,
                                maxLines = 1,
                                softWrap = false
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
private fun SingleSheetRenderCard(
    sheet: ComposedSheet,
    config: SheetConfig,
    onToggleOrientation: () -> Unit,
    onOpenBleedMarks: () -> Unit = {},
    onUpdateCellTransform: (pageId: String, scaleDelta: Float, panX: Float, panY: Float) -> Unit = { _, _, _, _ -> },
    onResetCellTransform: (pageId: String) -> Unit = {},
    onSwapPages: (sourceId: String, targetId: String) -> Unit = { _, _ -> },
    onSelectPage: (pageId: String) -> Unit = {},
    selectedPageId: String? = null,
    highlightedPageIds: Set<String> = emptySet(),
    highlightNonce: Int = 0
) {
    val zoomScope = rememberCoroutineScope()
    val reducedMotion = rememberIsReducedMotionEnabled()
    val zoomAnim = remember { Animatable(1f) }
    val panXAnim = remember { Animatable(0f) }
    val panYAnim = remember { Animatable(0f) }
    val postCropSettleScale = remember { Animatable(1f) }
    val cropHighlightAlpha = remember { Animatable(0f) }
    val showZoomResetPill by remember { derivedStateOf { zoomAnim.value > 1.05f } }
    val isAnyCropHighlightActive by remember { derivedStateOf { cropHighlightAlpha.value > 0.01f } }

    val containsHighlightedPage = remember(sheet.cells, highlightedPageIds) {
        sheet.cells.any { it.pageItem?.id in highlightedPageIds }
    }
    LaunchedEffect(highlightNonce) {
        if (highlightNonce > 0 && containsHighlightedPage) {
            postCropSettleScale.snapTo(0.96f)
            cropHighlightAlpha.snapTo(1f)
            launch {
                postCropSettleScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f)
                )
            }
            launch {
                cropHighlightAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        val safeAspect = if (sheet.sheetWidth <= 0f || sheet.sheetHeight <= 0f) 1f else (sheet.sheetWidth / sheet.sheetHeight)

        val availableW = maxWidth.value.coerceAtLeast(10f)
        val availableH = maxHeight.value.coerceAtLeast(10f)
        val defaultFillRatio = 0.98f

        val (targetW, targetH) = if (availableW / availableH > safeAspect) {
            val h = (availableH * defaultFillRatio).coerceAtLeast(40f)
            val w = (h * safeAspect).coerceAtLeast(40f)
            Pair(w, h)
        } else {
            val w = (availableW * defaultFillRatio).coerceAtLeast(40f)
            val h = (w / safeAspect).coerceAtLeast(40f)
            Pair(w, h)
        }

        val talkbackText = remember(sheet.sheetIndex, sheet.totalSheets, sheet.cells) {
            val pagesInSheet = sheet.cells.mapNotNull { it.pageItem?.originalPageIndex?.let { idx -> "Page ${idx + 1}" } }.joinToString(", ")
            "Sheet ${sheet.sheetIndex + 1} of ${sheet.totalSheets} containing ${if (pagesInSheet.isBlank()) "blank layout" else pagesInSheet}. Double tap to zoom."
        }

        // High Resolution Canvas Render Card with Spring-Backed Zoom, Pan & Post-Crop Settle
        Card(
            modifier = Modifier
                .size(targetW.dp, targetH.dp)
                .semantics { contentDescription = talkbackText }
                .graphicsLayer {
                    val effectiveScale = zoomAnim.value * postCropSettleScale.value
                    scaleX = effectiveScale
                    scaleY = effectiveScale
                    translationX = panXAnim.value
                    translationY = panYAnim.value
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newZoom = (zoomAnim.value * zoom).coerceIn(1.0f, 4.0f)
                        val maxPanX = (size.width * (newZoom - 1f) * 0.55f).coerceAtLeast(0f)
                        val maxPanY = (size.height * (newZoom - 1f) * 0.55f).coerceAtLeast(0f)
                        val nextX = if (newZoom > 1.0f) (panXAnim.value + pan.x).coerceIn(-maxPanX, maxPanX) else 0f
                        val nextY = if (newZoom > 1.0f) (panYAnim.value + pan.y).coerceIn(-maxPanY, maxPanY) else 0f
                        zoomScope.launch {
                            zoomAnim.snapTo(newZoom)
                            panXAnim.snapTo(nextX)
                            panYAnim.snapTo(nextY)
                        }
                    }
                }
                .pointerInput(reducedMotion) {
                    detectTapGestures(
                        onDoubleTap = {
                            val targetZoom = if (zoomAnim.value > 1.1f) 1.0f else 1.85f
                            val zoomSpring = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.defaultSpatial)
                            zoomScope.launch {
                                launch { zoomAnim.animateTo(targetZoom, animationSpec = zoomSpring) }
                                if (targetZoom <= 1.05f) {
                                    launch { panXAnim.animateTo(0f, animationSpec = zoomSpring) }
                                    launch { panYAnim.animateTo(0f, animationSpec = zoomSpring) }
                                }
                            }
                        }
                    )
                }
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(16.dp),
                    spotColor = Color.Black.copy(alpha = 0.28f)
                )
                .border(
                    BorderStroke(
                        width = if (com.example.ui.theme.LocalIsLiquidTheme.current) 1.5.dp else 1.dp,
                        color = if (com.example.ui.theme.LocalIsLiquidTheme.current) {
                            Color.White.copy(alpha = 0.55f)
                        } else {
                            Color(0xFFCCCCCC).copy(alpha = 0.5f)
                        }
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .testTag("sheet_card_${sheet.sheetIndex}"),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width > 0f && size.height > 0f && sheet.sheetWidth > 0f) {
                        val scale = size.width / sheet.sheetWidth
                        drawContext.canvas.nativeCanvas.let { nativeCanvas ->
                            PdfExporter.drawSheetToCanvas(
                                canvas = nativeCanvas,
                                sheet = sheet,
                                config = config,
                                scale = scale,
                                isExport = false
                            )
                        }
                    }
                }

                // Interactive Cell Slots Overlay (Pinch-to-scale, pan, swap, select)
                if (sheet.sheetWidth > 0f) {
                    val scale = targetW / sheet.sheetWidth
                    val pxPerPt = with(LocalDensity.current) { targetW.dp.toPx() / sheet.sheetWidth }.coerceAtLeast(0.01f)
                    val currentPxPerPt by rememberUpdatedState(pxPerPt)
                    val currentOnUpdateCellTransform by rememberUpdatedState(onUpdateCellTransform)
                    val currentOnSelectPage by rememberUpdatedState(onSelectPage)
                    val currentOnResetCellTransform by rememberUpdatedState(onResetCellTransform)
                    for (cell in sheet.cells) {
                        val page = cell.pageItem
                        if (page != null) {
                            val cLeft = (cell.boundsLeft * scale).dp
                            val cTop = (cell.boundsTop * scale).dp
                            val cW = ((cell.boundsRight - cell.boundsLeft) * scale).dp
                            val cH = ((cell.boundsBottom - cell.boundsTop) * scale).dp
                            val isSelected = selectedPageId == page.id
                            val hasTransform = config.cellTransforms[page.id]?.let {
                                abs(it.scale - 1f) > 0.05f || abs(it.offsetXPt) > 1f || abs(it.offsetYPt) > 1f
                            } == true

                            val isCropHighlighted = isAnyCropHighlightActive && page.id in highlightedPageIds
                            val cellBorderWidth by animateDpAsState(
                                targetValue = when {
                                    isCropHighlighted -> 3.0.dp
                                    isSelected -> 2.5.dp
                                    hasTransform -> 1.5.dp
                                    else -> 0.dp
                                },
                                animationSpec = ExpressiveMotion.fastSpatialDp,
                                label = "cell_border_w_${page.id}"
                            )
                            val cellBorderColor by animateColorAsState(
                                targetValue = when {
                                    isCropHighlighted -> Color(0xFF10B981)
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    hasTransform -> MaterialTheme.colorScheme.tertiary
                                    else -> Color.Transparent
                                },
                                animationSpec = ExpressiveMotion.effects,
                                label = "cell_border_c_${page.id}"
                            )

                            Box(
                                modifier = Modifier
                                    .offset(x = cLeft, y = cTop)
                                    .size(width = cW, height = cH)
                                    .then(
                                        if (page.id in highlightedPageIds && isAnyCropHighlightActive) {
                                            Modifier.background(
                                                Color(0xFF10B981).copy(alpha = 0.16f),
                                                RoundedCornerShape(4.dp)
                                            )
                                        } else Modifier
                                    )
                                    .border(
                                        width = cellBorderWidth,
                                        color = cellBorderColor,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                            ) {
                                // Background gesture surface for tap selection and pinch-to-transform
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(page.id) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                currentOnUpdateCellTransform(
                                                    page.id,
                                                    zoom,
                                                    pan.x / currentPxPerPt,
                                                    pan.y / currentPxPerPt
                                                )
                                            }
                                        }
                                        .pointerInput(page.id) {
                                            detectTapGestures(
                                                onTap = { currentOnSelectPage(page.id) },
                                                onDoubleTap = { currentOnResetCellTransform(page.id) }
                                            )
                                        }
                                )

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = hasTransform,
                                    enter = scaleIn(animationSpec = ExpressiveMotion.bouncyScale) + fadeIn(animationSpec = ExpressiveMotion.navigationFade),
                                    exit = scaleOut(animationSpec = androidx.compose.animation.core.tween(110)) + fadeOut(animationSpec = androidx.compose.animation.core.tween(110)),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) { onResetCellTransform(page.id) }
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF0F172A).copy(alpha = 0.90f),
                                            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.80f)),
                                            shadowElevation = 3.dp,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                Icon(
                                                    imageVector = Icons.Default.RestartAlt,
                                                    contentDescription = com.example.util.tr("Reset Fit"),
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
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

        // Swap button now lives cleanly in the docked bottom switcher bar below the sheet preview so it never obscures paper corners.

        // Floating Zoom indicator / reset pill when magnified
        val isLiquidZoom = com.example.ui.theme.LocalIsLiquidTheme.current
        val isLightToneZoom = com.example.ui.theme.LocalIsLiquidLightTone.current
        val zoomSpecularRim = rememberUnifiedSpecularRim(isLightTone = isLightToneZoom, strong = false)
        AnimatedVisibility(
            visible = showZoomResetPill,
            enter = if (reducedMotion) fadeIn(tween(90)) else scaleIn(animationSpec = ExpressiveMotion.tactileOvershoot) + fadeIn(animationSpec = ExpressiveMotion.navigationFade),
            exit = if (reducedMotion) fadeOut(tween(80)) else scaleOut(animationSpec = androidx.compose.animation.core.tween(110)) + fadeOut(tween(110)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        ) {
            val resetZoomInteraction = remember { MutableInteractionSource() }
            val resetTextColor = if (isLiquidZoom && !isLightToneZoom) Color.White else MaterialTheme.colorScheme.onSurface
            val resetIconColor = if (isLiquidZoom && !isLightToneZoom) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary
            ProvideClampedFontScale(maxScale = 1.20f) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isLiquidZoom -> if (isLightToneZoom) Color.White.copy(alpha = 0.72f) else Color(0xFF0F172A).copy(alpha = 0.68f)
                        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                    },
                    shadowElevation = if (isLiquidZoom) 0.dp else 6.dp,
                    border = if (isLiquidZoom) BorderStroke(1.dp, zoomSpecularRim) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .tactileSpringPress(interactionSource = resetZoomInteraction, pressedScale = 0.94f)
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(interactionSource = resetZoomInteraction, indication = null) {
                            val zoomSpring = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.defaultSpatial)
                            zoomScope.launch {
                                launch { zoomAnim.animateTo(1f, animationSpec = zoomSpring) }
                                launch { panXAnim.animateTo(0f, animationSpec = zoomSpring) }
                                launch { panYAnim.animateTo(0f, animationSpec = zoomSpring) }
                            }
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = com.example.util.tr("Reset Zoom"),
                            tint = resetIconColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = com.example.util.tr("Reset Zoom"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = resetTextColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
