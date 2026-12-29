package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.ensureWcagContrastOver
import androidx.compose.ui.zIndex
import com.example.model.CropRect
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalBackgroundHazeState
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.getMeshGlowPalette
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.util.tr

/**
 * Material 3 Expressive & Liquid Glass Page Crop Studio (Portrait & Landscape).
 * Features luminous backdrop, floating glass card, circular close/reset header,
 * Preview pill, glowing cyan circular crop handles, Presets/Ratio/Margins pills,
 * custom gradient batch-apply toggle capsule, and Cancel/Apply gradient CTAs.
 */
@Composable
internal fun PageCropExpressiveStudio(
    bitmap: Bitmap,
    currentCropRect: CropRect,
    isPreviewMode: Boolean,
    selectedAspectRatio: PdfCropAspectRatio,
    selectedSection: CropControlSection,
    applyToAllPages: Boolean,
    isGuillotineCutting: Boolean,
    isLandscapeSplit: Boolean,
    showControls: Boolean,
    showPreviewToggle: Boolean,
    showBatchApply: Boolean,
    allPagesCount: Int,
    currentPageIndex: Int,
    onPageSelected: ((Int) -> Unit)?,
    onCropRectChange: (CropRect) -> Unit,
    onTogglePreview: () -> Unit,
    onResetCrop: () -> Unit,
    onSelectSection: (CropControlSection) -> Unit,
    onSelectAspectRatio: (PdfCropAspectRatio) -> Unit,
    onToggleApplyAll: (Boolean) -> Unit,
    hasApplyAction: Boolean = true,
    onCancel: (() -> Unit)?,
    onTriggerApply: () -> Unit,
    onGuillotineComplete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val softSpecularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    var resetSpinCount by remember { mutableIntStateOf(0) }
    var showCropBlurController by remember { mutableStateOf(false) }
    val resetIconRotation by animateFloatAsState(
        targetValue = resetSpinCount * -360f,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.defaultSpatial),
        label = "expressive_crop_reset_spin"
    )

    val previewCanvasContent: @Composable (Modifier) -> Unit = { canvasMod ->
        Box(
            modifier = canvasMod,
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = currentPageIndex,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(100)) togetherWith fadeOut(tween(90))
                    } else {
                        val dir = if (targetState >= initialState) 1 else -1
                        ((slideInHorizontally(animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 680f)) { dir * it / 4 } +
                            fadeIn(animationSpec = ExpressiveMotion.navigationFade) +
                            scaleIn(initialScale = 0.96f, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.88f, stiffness = 680f))) togetherWith (
                            slideOutHorizontally(animationSpec = tween(125)) { -dir * it / 4 } +
                                fadeOut(animationSpec = tween(105))
                            )).apply {
                            targetContentZIndex = if (dir > 0) 1f else -1f
                        } using androidx.compose.animation.SizeTransform(clip = true)
                    }
                },
                modifier = Modifier.fillMaxSize(),
                label = "expressive_crop_page_turn"
            ) { _ ->
                PdfDocumentInteractiveCanvas(
                    bitmap = bitmap,
                    cropRect = currentCropRect,
                    isPreviewOnly = isPreviewMode || isGuillotineCutting,
                    aspectRatio = selectedAspectRatio,
                    onCropRectChange = onCropRectChange
                )
            }

            if (isGuillotineCutting) {
                GuillotineTrimOverlay(
                    trimFraction = currentCropRect.bottom,
                    cropRect = currentCropRect,
                    documentAspectRatio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1),
                    onAnimationComplete = onGuillotineComplete
                )
            }
        }
    }

    val controlsCluster: @Composable (Boolean) -> Unit = { compactLandscape ->
        val marginReadout = "L:${currentCropRect.leftPercent}% T:${currentCropRect.topPercent}% R:${currentCropRect.rightPercent}% B:${currentCropRect.bottomPercent}%"

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 7.dp else 10.dp)
        ) {
            // Row 1: Presets | Ratio | L:0% T:0% R:0% B:0%
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UnifiedCropPill(
                    text = tr("Presets"),
                    leadingIcon = Icons.Default.Star,
                    isSelected = selectedSection == CropControlSection.PRESETS,
                    horizontalPadding = 11.dp,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectSection(CropControlSection.PRESETS)
                    },
                    modifier = Modifier.testTag("crop_tab_presets")
                )
                UnifiedCropPill(
                    text = tr("Ratio"),
                    isSelected = selectedSection == CropControlSection.ASPECT,
                    horizontalPadding = 11.dp,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectSection(CropControlSection.ASPECT)
                    },
                    modifier = Modifier.testTag("crop_tab_ratio")
                )
                UnifiedCropPill(
                    text = marginReadout,
                    isSelected = selectedSection == CropControlSection.NUDGE,
                    accentTextWhenUnselected = true,
                    horizontalPadding = 11.dp,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectSection(
                            if (selectedSection == CropControlSection.NUDGE) CropControlSection.PRESETS
                            else CropControlSection.NUDGE
                        )
                    },
                    modifier = Modifier.testTag("pdf_crop_dimensions_hud")
                )
            }

            // Row 2: Unified Dynamic Section Strip (Presets / Ratio / Nudge)
            AnimatedContent(
                targetState = selectedSection,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(90)) togetherWith fadeOut(tween(80))
                    } else {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val dir = if (forward) 1 else -1
                        ((slideInHorizontally(animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 680f)) { dir * it / 4 } +
                            fadeIn(animationSpec = ExpressiveMotion.navigationFade)) togetherWith (
                            slideOutHorizontally(animationSpec = tween(120)) { -dir * it / 4 } +
                                fadeOut(animationSpec = tween(100))
                            )).apply {
                            targetContentZIndex = if (forward) 1f else -1f
                        } using androidx.compose.animation.SizeTransform(clip = true)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = "expressive_crop_section_strip"
            ) { activeSection ->
                when (activeSection) {
                    CropControlSection.PRESETS -> {
                        UnifiedCropPresetsRow(
                            currentCropRect = currentCropRect,
                            bitmapForAutoTrim = bitmap,
                            onCropRectChange = onCropRectChange
                        )
                    }

                    CropControlSection.ASPECT -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PdfCropAspectRatio.values().forEach { aspect ->
                                UnifiedCropPill(
                                    text = tr(aspect.label),
                                    isSelected = selectedAspectRatio == aspect,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectAspectRatio(aspect)
                                    },
                                    modifier = Modifier.testTag("crop_aspect_${aspect.name.lowercase()}")
                                )
                            }
                        }
                    }

                    CropControlSection.NUDGE -> {
                        UnifiedCropNudgeRow(
                            currentCropRect = currentCropRect,
                            onCropRectChange = onCropRectChange
                        )
                    }
                }
            }

            // Row 3: Apply crop to all N pages floating capsule with gradient toggle switch
            if (showBatchApply && allPagesCount > 1) {
                UnifiedCropGlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(role = Role.Switch) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleApplyAll(!applyToAllPages)
                            }
                            .padding(horizontal = 14.dp, vertical = if (compactLandscape) 6.dp else 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Crop,
                                contentDescription = null,
                                tint = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "${tr("Apply crop to all")} $allPagesCount ${tr("pages")}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CropExpressiveGradientSwitch(
                            checked = applyToAllPages,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleApplyAll(it)
                            },
                            modifier = Modifier.testTag("pdf_crop_apply_all_switch")
                        )
                    }
                }
            }

            // Row 4: Cancel & Apply/Reset Crop Bottom Pill Actions
            if (hasApplyAction || onCancel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onCancel != null) {
                        val cancelInteraction = remember { MutableInteractionSource() }
                        val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
                        val cancelBg = when {
                            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.52f else 0.16f)
                            else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                        }
                        Box(
                            modifier = Modifier
                                .weight(0.95f)
                                .height(52.dp)
                                .tactileSpringPress(cancelInteraction, pressedScale = 0.95f)
                                .clip(CircleShape)
                                .then(
                                    if (isM3BlurActive) {
                                        Modifier.android16BackdropBlur(
                                            cornerRadius = 26.dp,
                                            shape = CircleShape,
                                            useBackgroundOnly = true,
                                            isButton = true
                                        )
                                    } else Modifier
                                )
                                .background(cancelBg, CircleShape)
                                .then(
                                    if (isLiquid || isM3BlurActive) {
                                        Modifier.border(width = 1.dp, brush = softSpecularRim, shape = CircleShape)
                                    } else {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                                            shape = CircleShape
                                        )
                                    }
                                )
                                .clickable(
                                    interactionSource = cancelInteraction,
                                    indication = androidx.compose.material3.ripple(bounded = true)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCancel()
                                }
                                .testTag("pdf_crop_cancel_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    tint = colorful.coral.ensureWcagContrastOver(
                                        background = MaterialTheme.colorScheme.surface,
                                        minRatio = ContrastEngine.WCAG_UI_COMPONENT_AA
                                    ),
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = tr("Cancel"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (hasApplyAction) {
                    val buttonText = if (currentCropRect.isFull) {
                        if (applyToAllPages) "${tr("Reset All")} ($allPagesCount)" else tr("Reset Crop")
                    } else {
                        if (applyToAllPages) "${tr("Apply All")} ($allPagesCount)" else tr("Apply Crop")
                    }
                    val liquidPresetId = LocalLiquidGlowPreset.current
                    val activeLiquidPalette = remember(liquidPresetId) { getMeshGlowPalette(liquidPresetId) }
                    val applyInteraction = remember { MutableInteractionSource() }
                    val applyBrush = when {
                        isLiquid -> Brush.horizontalGradient(listOf(activeLiquidPalette.primary, activeLiquidPalette.secondary))
                        else -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
                    }
                    val applyFg = com.example.ui.theme.ContrastEngine.bestContrastingInkArgb(
                        bgArgb = com.example.ui.theme.ContrastEngine.packArgb(
                            255,
                            ((if (isLiquid) activeLiquidPalette.primary else primaryColor).red * 255).toInt(),
                            ((if (isLiquid) activeLiquidPalette.primary else primaryColor).green * 255).toInt(),
                            ((if (isLiquid) activeLiquidPalette.primary else primaryColor).blue * 255).toInt()
                        )
                    ).let { Color(it) }

                    Box(
                        modifier = Modifier
                            .weight(1.15f)
                            .height(52.dp)
                            .tactileSpringPress(applyInteraction, pressedScale = 0.95f)
                            .shadow(
                                elevation = 7.dp,
                                shape = CircleShape,
                                ambientColor = if (isLiquid) activeLiquidPalette.primary else primaryColor,
                                spotColor = if (isLiquid) activeLiquidPalette.primary else primaryColor
                            )
                            .clip(CircleShape)
                            .background(applyBrush, CircleShape)
                            .border(
                                width = if (isLiquid) 1.2.dp else 0.dp,
                                brush = specularRim,
                                shape = CircleShape
                            )
                            .clickable(interactionSource = applyInteraction, indication = null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTriggerApply()
                            }
                            .testTag("pdf_crop_apply_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = applyFg,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = buttonText,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = applyFg,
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isSmallLandscapeHeight = isLandscapeSplit && maxHeight < 440.dp
        val hasBlurredBackdropBelow = LocalBackgroundHazeState.current != null &&
            (isLiquid || LocalMaterialBlurEnabled.current)
        // LAYER 0: Render opaque Layer-0 base only when App Blur is OFF or detached from FullScreenStudioDialog
        if (!isLiquid && !hasBlurredBackdropBelow) {
            val opaqueBase = when {
                isPureWhite -> Color.White
                else -> MaterialTheme.colorScheme.background
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(0f)
                    .background(opaqueBase)
            )
            if (!isPureWhite) {
                ExpressiveHeaderBackdrop(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                )
            }
        }

        // LAYER 1: Edge-to-Edge Full-Screen Studio Workspace (respects system bars & cutouts)
        ProvideClampedFontScale(maxScale = 1.18f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .then(
                        if (isLandscapeSplit) {
                            Modifier
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                .padding(
                                    top = statusBarTop + if (isSmallLandscapeHeight) 2.dp else 4.dp,
                                    bottom = navBarBottom + if (isSmallLandscapeHeight) 2.dp else 4.dp,
                                    start = 4.dp,
                                    end = 4.dp
                                )
                        } else {
                            Modifier.padding(
                                top = statusBarTop + 4.dp,
                                bottom = navBarBottom + 4.dp
                            )
                        }
                    )
            ) {
                Surface(
                    shape = androidx.compose.ui.graphics.RectangleShape,
                    color = Color.Transparent,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                ) {
                    if (isLandscapeSplit) {
                        // =====================================================
                        // LANDSCAPE 2-PANE EXPRESSIVE & LIQUID GLASS CROP STUDIO
                        // =====================================================
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = if (isSmallLandscapeHeight) 10.dp else 14.dp,
                                    vertical = if (isSmallLandscapeHeight) 6.dp else 12.dp
                                ),
                            horizontalArrangement = Arrangement.spacedBy(if (isSmallLandscapeHeight) 10.dp else 14.dp)
                        ) {
                            // Left Pane: Top Bar + Interactive Crop Canvas
                            Column(
                                modifier = Modifier
                                    .weight(1.12f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (onCancel != null) {
                                            CropCircleIconButton(
                                                icon = Icons.Default.Close,
                                                contentDescription = tr("Close Crop"),
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onCancel()
                                                },
                                                size = 48.dp,
                                                tint = titleColor,
                                                modifier = Modifier.testTag("pdf_crop_close_btn")
                                            )
                                        }
                                        CropPageTitleWithSteppers(
                                            currentPageIndex = currentPageIndex,
                                            allPagesCount = allPagesCount,
                                            titleColor = titleColor,
                                            onPageSelected = onPageSelected
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (showPreviewToggle) {
                                            CropExpressivePreviewPill(
                                                isPreviewMode = isPreviewMode,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onTogglePreview()
                                                },
                                                modifier = Modifier.testTag("pdf_crop_preview_toggle")
                                            )
                                        }
                                        StudioCircleActionButton(
                                            icon = Icons.Default.BlurOn,
                                            contentDescription = tr("Live Blur Controller"),
                                            isSelected = showCropBlurController,
                                            tint = if (showCropBlurController || (!isLiquid && LocalMaterialBlurEnabled.current)) colorful.cyan else titleColor,
                                            size = 48.dp,
                                            iconSize = 20.dp,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showCropBlurController = !showCropBlurController
                                            },
                                            modifier = Modifier.testTag("crop_live_blur_controller_btn")
                                        )
                                        CropCircleIconButton(
                                            icon = Icons.Default.Refresh,
                                            contentDescription = tr("Reset Crop to Full Page"),
                                            onClick = {
                                                resetSpinCount++
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onResetCrop()
                                            },
                                            size = 48.dp,
                                            tint = titleColor,
                                            iconRotation = resetIconRotation,
                                            modifier = Modifier.testTag("pdf_crop_reset_btn")
                                        )
                                    }
                                }

                                previewCanvasContent(
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }

                            // Right Pane: Floating Controls & Actions
                            if (showControls) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.88f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(if (isSmallLandscapeHeight) 8.dp else 10.dp)
                                ) {
                                    controlsCluster(true)
                                }
                            }
                        }
                    } else {
                        // =====================================================
                        // PORTRAIT EXPRESSIVE & LIQUID GLASS CROP STUDIO
                        // =====================================================
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Top Row: [X]   Page 1 of 8   [↻]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (onCancel != null) {
                                    CropCircleIconButton(
                                        icon = Icons.Default.Close,
                                        contentDescription = tr("Close Crop"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCancel()
                                        },
                                        size = 48.dp,
                                        tint = titleColor,
                                        modifier = Modifier.testTag("pdf_crop_close_btn")
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(48.dp))
                                }

                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CropPageTitleWithSteppers(
                                        currentPageIndex = currentPageIndex,
                                        allPagesCount = allPagesCount,
                                        titleColor = titleColor,
                                        onPageSelected = onPageSelected
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StudioCircleActionButton(
                                        icon = Icons.Default.BlurOn,
                                        contentDescription = tr("Live Blur Controller"),
                                        isSelected = showCropBlurController,
                                        tint = if (showCropBlurController || (!isLiquid && LocalMaterialBlurEnabled.current)) colorful.cyan else titleColor,
                                        size = 48.dp,
                                        iconSize = 20.dp,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showCropBlurController = !showCropBlurController
                                        },
                                        modifier = Modifier.testTag("crop_live_blur_controller_btn")
                                    )
                                    CropCircleIconButton(
                                        icon = Icons.Default.Refresh,
                                        contentDescription = tr("Reset Crop to Full Page"),
                                        onClick = {
                                            resetSpinCount++
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onResetCrop()
                                        },
                                        size = 48.dp,
                                        tint = titleColor,
                                        iconRotation = resetIconRotation,
                                        modifier = Modifier.testTag("pdf_crop_reset_btn")
                                    )
                                }
                            }

                            // Sub-row: Right-aligned [👁 Preview] Pill (with subtle kept% info on left if cropped)
                            if (showPreviewToggle) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val keptPct = ((currentCropRect.widthFrac * currentCropRect.heightFrac) * 100).toInt().coerceIn(1, 100)
                                    if (!currentCropRect.isFull) {
                                        Text(
                                            text = "$keptPct% ${tr("kept")}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = subColor,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.width(1.dp))
                                    }

                                    CropExpressivePreviewPill(
                                        isPreviewMode = isPreviewMode,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTogglePreview()
                                        },
                                        modifier = Modifier.testTag("pdf_crop_preview_toggle")
                                    )
                                }
                            }

                            // Center Interactive Crop Canvas
                            previewCanvasContent(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )

                            // Bottom Controls Stack
                            if (showControls) {
                                controlsCluster(false)
                            }
                        }
                    }
                }
            }
        }

        FloatingLiveBlurControllerOverlay(
            visible = showCropBlurController,
            onDismiss = { showCropBlurController = false }
        )
    }
}

@Composable
private fun CropPageTitleWithSteppers(
    currentPageIndex: Int,
    allPagesCount: Int,
    titleColor: Color,
    onPageSelected: ((Int) -> Unit)?
) {
    val haptic = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (allPagesCount > 1 && onPageSelected != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(enabled = currentPageIndex > 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPageSelected(currentPageIndex - 1)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = tr("Previous Page"),
                    tint = if (currentPageIndex > 0) titleColor.copy(alpha = 0.80f) else titleColor.copy(alpha = 0.25f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            text = if (allPagesCount > 1) "${tr("Page")} ${currentPageIndex + 1} ${tr("of")} $allPagesCount" else tr("Crop Page"),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            fontWeight = FontWeight.Bold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (allPagesCount > 1 && onPageSelected != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(enabled = currentPageIndex < allPagesCount - 1) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPageSelected(currentPageIndex + 1)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = tr("Next Page"),
                    tint = if (currentPageIndex < allPagesCount - 1) titleColor.copy(alpha = 0.80f) else titleColor.copy(alpha = 0.25f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CropCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = 44.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    iconRotation: Float = 0f,
    modifier: Modifier = Modifier
) {
    StudioCircleActionButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        size = size,
        tint = tint,
        iconRotation = iconRotation,
        modifier = modifier
    )
}

@Composable
private fun CropExpressivePreviewPill(
    isPreviewMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val liquidPresetId = LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(liquidPresetId) { getMeshGlowPalette(liquidPresetId) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isLiquid && isPreviewMode -> Brush.horizontalGradient(listOf(activeLiquidPalette.primary, activeLiquidPalette.secondary))
        isLiquid -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = if (isLightTone) 0.56f else 0.24f), Color.White.copy(alpha = if (isLightTone) 0.44f else 0.16f)))
        isPreviewMode -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
        isM3BlurActive -> Brush.horizontalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
        else -> Brush.horizontalGradient(
            listOf(
                primaryColor.copy(alpha = 0.10f),
                secondaryColor.copy(alpha = 0.12f)
            )
        )
    }
    val fgColor = when {
        isLiquid -> if (isLightTone && !isPreviewMode) MaterialTheme.colorScheme.onSurface else Color.White
        isPreviewMode -> Color.White
        else -> primaryColor
    }

    Box(
        modifier = modifier
            .height(40.dp)
            .tactileSpringPress(interaction, pressedScale = 0.94f)
            .shadow(
                elevation = if (isLiquid || isM3BlurActive) 0.dp else 2.dp,
                shape = CircleShape,
                ambientColor = if (isLiquid) activeLiquidPalette.primary else primaryColor,
                spotColor = if (isLiquid) activeLiquidPalette.primary else primaryColor
            )
            .clip(CircleShape)
            .then(
                if (isM3BlurActive && !isPreviewMode) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = 20.dp,
                        shape = CircleShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else Modifier
            )
            .background(bgBrush, CircleShape)
            .border(
                width = 1.2.dp,
                brush = if (isLiquid || (isM3BlurActive && !isPreviewMode)) specularRim else Brush.horizontalGradient(
                    listOf(primaryColor.copy(alpha = 0.65f), secondaryColor.copy(alpha = 0.65f))
                ),
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isPreviewMode) Icons.Default.Edit else Icons.Default.Visibility,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isPreviewMode) tr("Adjust") else tr("Preview"),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CropExpressiveGradientSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val liquidPresetId = LocalLiquidGlowPreset.current
    val activeLiquidPalette = remember(liquidPresetId) { getMeshGlowPalette(liquidPresetId) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val reducedMotion = rememberIsReducedMotionEnabled()
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatialDp),
        label = "crop_switch_thumb"
    )
    val trackBrush = when {
        checked && isLiquid -> Brush.horizontalGradient(listOf(activeLiquidPalette.primary, activeLiquidPalette.secondary))
        checked -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
        isLiquid -> Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = if (isLightTone) 0.36f else 0.22f),
                Color.White.copy(alpha = if (isLightTone) 0.28f else 0.16f)
            )
        )
        else -> Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
        )
    }

    Box(
        modifier = modifier
            .semantics { role = Role.Switch }
            .width(52.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackBrush, CircleShape)
            .border(
                width = 1.dp,
                color = if (isLiquid) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.35f),
                shape = CircleShape
            )
            .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White, CircleShape)
        )
    }
}
