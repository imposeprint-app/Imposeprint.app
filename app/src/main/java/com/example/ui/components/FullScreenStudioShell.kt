package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.ui.theme.LiveLiquidMeshBackground
import com.example.ui.theme.LocalBackdropHazeState
import com.example.ui.theme.LocalBackgroundHazeState
import com.example.ui.theme.LocalIsLightSystemBars
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalLiquidGlowIntensity
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.LocalLiquidTiltOffset
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalMaterialBlurRadius
import com.example.ui.theme.LocalMaterialBlurTintAlpha
import com.example.ui.theme.LocalLiquidBlurRadius
import com.example.ui.theme.LocalStudioAdaptiveMetrics
import com.example.ui.theme.LocalStudioOverlayHost
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.PredictiveBackMath
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.SafePredictiveBackHandler
import com.example.ui.theme.StudioOverlayEntry
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.applyAndroid16DialogWindowBlur
import com.example.ui.theme.expressiveDialogMotion
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.liveRoundedCornerClip
import com.example.ui.theme.predictiveBackTransform
import com.example.ui.theme.rememberExpressiveDialogController
import com.example.ui.theme.rememberPredictiveBackState
import com.example.ui.theme.ExpressivePolygonShape
import com.example.ui.theme.rememberExpressiveTouchMorphShape
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFloatingGlassTintColor
import com.example.ui.theme.themedSettingsBorderColor
import com.example.util.tr
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Renders one registered overlay slot (full-screen studio or modal popup) in the same Activity
 * window so it blurs [belowHazeState] (the exact previous screen or underlying studio) live in hardware.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudioOverlaySlot(
    entry: StudioOverlayEntry,
    belowHazeState: HazeState,
    isTopmost: Boolean
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val materialBlurRadius = LocalMaterialBlurRadius.current.coerceIn(8f, 48f)
    val materialTintAlpha = LocalMaterialBlurTintAlpha.current.coerceIn(0.20f, 0.90f)
    val liquidBlurRadius = LocalLiquidBlurRadius.current
    val isBlurActive = isLiquid || materialBlurEnabled
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() <= 0.5f

    val dialogMotion = rememberExpressiveDialogController()
    val predictiveBackState = rememberPredictiveBackState()
    val internalBackState = rememberPredictiveBackState()
    val hasBackOverride = entry.onBackOverrideState != null
    val dismissAnimated: () -> Unit = { dialogMotion.dismiss { entry.onDismissRequestState() } }
    val dismissFromBackGesture: () -> Unit = { dialogMotion.dismissFromPredictiveBack { entry.onDismissRequestState() } }

    androidx.compose.runtime.LaunchedEffect(hasBackOverride) {
        if (hasBackOverride) {
            predictiveBackState.reset()
        } else {
            internalBackState.reset()
        }
    }

    SafePredictiveBackHandler(
        enabled = isTopmost,
        state = if (hasBackOverride) internalBackState else predictiveBackState
    ) {
        val backOverride = entry.onBackOverrideState
        if (backOverride != null) backOverride() else dismissFromBackGesture()
    }

    if (entry.isFullScreenState) {
        val windowBlurReady = com.example.ui.theme.LocalWindowBlurReady.current
        val disableHeavyShaders = com.example.ui.theme.LocalDisableHeavyShaders.current
        val shouldCaptureLayerHaze = isBlurActive && windowBlurReady && !disableHeavyShaders && !isTopmost

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (shouldCaptureLayerHaze) Modifier.hazeSource(entry.layerHazeState, zIndex = 0f)
                    else Modifier
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val scrimAlpha = (0.34f *
                            dialogMotion.alpha.value.coerceIn(0f, 1f) *
                            PredictiveBackMath.computeScrimAlphaMultiplier(predictiveBackState.visualProgress))
                            .coerceIn(0f, 0.45f)
                        if (scrimAlpha > 0.005f) {
                            drawRect(Color.Black.copy(alpha = scrimAlpha))
                        }
                    }
            )

            val cornerDpProvider = remember(predictiveBackState, dialogMotion) {
                {
                    val backDp = PredictiveBackMath.computeCornerRadiusDp(predictiveBackState.visualProgress)
                    val motionDp = PredictiveBackMath.computeScaleCornerRadiusDp(dialogMotion.scale.value)
                    maxOf(backDp, motionDp)
                }
            }
            val shadowShapeCache = remember {
                object {
                    var lastQuantizedDp: Float = -1f
                    var lastShape: androidx.compose.ui.graphics.Shape = ContinuousRoundedCornerShape(0.dp)
                    fun get(dpValue: Float): androidx.compose.ui.graphics.Shape {
                        val quantized = (dpValue * 2f).toInt() / 2f
                        if (quantized != lastQuantizedDp) {
                            lastQuantizedDp = quantized
                            lastShape = ContinuousRoundedCornerShape(quantized.dp)
                        }
                        return lastShape
                    }
                }
            }

            val cornerRimColor = if (isDarkSurface || (isLiquid && !isLightTone)) {
                Color.White.copy(alpha = 0.26f)
            } else {
                Color.Black.copy(alpha = 0.14f)
            }
            Box(
                modifier = entry.modifierState
                    .fillMaxSize()
                    .expressiveDialogMotion(dialogMotion, clipRoundedCorners = false)
                    .predictiveBackTransform(predictiveBackState, clipCorners = false)
                    .graphicsLayer {
                        val rDp = cornerDpProvider()
                        if (!isBlurActive && rDp > 0.25f) {
                            shape = shadowShapeCache.get(rDp)
                            shadowElevation = (16.dp * (rDp / 32f).coerceIn(0f, 1f)).toPx()
                            clip = false
                        } else {
                            shadowElevation = 0f
                            clip = false
                        }
                    }
                    .liveRoundedCornerClip(
                        cornerDpProvider = cornerDpProvider,
                        rimColor = cornerRimColor
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                val studioBgHazeState = rememberHazeState()
                val studioBlurDp = if (isLiquid) {
                    ((liquidBlurRadius / 75f) * 26f).coerceIn(14f, 28f).dp
                } else {
                    materialBlurRadius.coerceIn(12f, 28f).dp
                }
                val veilColor = when {
                    isLiquid -> if (isLightTone) Color(0xFFF1F5F9).copy(alpha = 0.44f) else Color(0xFF060B16).copy(alpha = 0.46f)
                    isPureWhite -> Color(0xFFF8FAFC).copy(alpha = materialTintAlpha.coerceIn(0.46f, 0.80f))
                    isDarkSurface -> Color(0xFF141B26).copy(alpha = materialTintAlpha.coerceIn(0.44f, 0.78f))
                    else -> MaterialTheme.colorScheme.background.copy(alpha = materialTintAlpha.coerceIn(0.44f, 0.78f))
                }
                val fullStudioBlurStyle = remember(studioBlurDp, veilColor) {
                    HazeBlurStyle {
                        blurEnabled(true)
                        backgroundColor(Color.Transparent)
                        blurRadius(studioBlurDp)
                        noiseFactor(0f)
                        colorEffects(listOf(HazeColorEffect.tint(veilColor)))
                        fallbackColorEffect(
                            HazeColorEffect.tint(
                                veilColor.copy(alpha = (veilColor.alpha + 0.30f).coerceAtMost(0.92f))
                            )
                        )
                    }
                }

                // LAYER 0: Blurred exact previous screen + subtle theme tint/aurora (or opaque fallback if blur OFF)
                // Clipped cleanly by the single outer offscreen clipPath mask to avoid triple FBO overhead.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .then(
                            if (isBlurActive && windowBlurReady && !disableHeavyShaders) {
                                Modifier.hazeSource(studioBgHazeState, zIndex = 0f)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    if (isBlurActive && windowBlurReady && !disableHeavyShaders) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeBlur(
                                    input = HazeInput.Sources(belowHazeState),
                                    style = fullStudioBlurStyle,
                                    performanceMode = HazePerformanceMode.Default
                                )
                        )
                        if (isLiquid) {
                            LiveLiquidMeshBackground(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = if (isLightTone) 0.36f else 0.34f },
                                preset = LocalLiquidGlowPreset.current,
                                intensity = LocalLiquidGlowIntensity.current,
                                tiltOffset = LocalLiquidTiltOffset.current,
                                overlayAmbientOnly = true
                            )
                        } else if (!isPureWhite) {
                            ExpressiveHeaderBackdrop(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = 0.28f }
                            )
                        }
                    } else {
                        val opaqueBackdrop = if (isPureWhite) Color.White else MaterialTheme.colorScheme.background
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(opaqueBackdrop)
                        ) {
                            if (!isPureWhite) {
                                ExpressiveHeaderBackdrop(modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }

                // LAYER 1: Full-screen content respecting IME & safe system insets
                CompositionLocalProvider(
                    LocalOverscrollFactory provides null,
                    LocalBackgroundHazeState provides studioBgHazeState,
                    LocalBackdropHazeState provides studioBgHazeState
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .zIndex(1f)
                    ) {
                        entry.contentState(this, dismissAnimated, dialogMotion, predictiveBackState)
                    }
                }
            }
        }
    } else {
        val windowBlurReady = com.example.ui.theme.LocalWindowBlurReady.current
        val disableHeavyShaders = com.example.ui.theme.LocalDisableHeavyShaders.current
        val canRenderModalBlur = isBlurActive && windowBlurReady && !disableHeavyShaders
        val baseModalBlurDp = (if (isLiquid) ((liquidBlurRadius / 75f) * 26f).coerceIn(10f, 28f) else materialBlurRadius.coerceAtMost(28f)) * 0.85f
        val modalBlurDp = baseModalBlurDp.coerceAtLeast(1f).dp
        val baseScrimAlpha = if (isBlurActive) 0.24f else 0.44f
        val modalScrimColor = Color.Black.copy(alpha = baseScrimAlpha)
        val modalBlurStyle = remember(modalBlurDp, modalScrimColor) {
            HazeBlurStyle {
                blurEnabled(true)
                backgroundColor(Color.Transparent)
                blurRadius(modalBlurDp)
                noiseFactor(0f)
                colorEffects(listOf(HazeColorEffect.tint(modalScrimColor)))
                fallbackColorEffect(HazeColorEffect.tint(modalScrimColor))
            }
        }
        val scrimProgressProvider = remember(dialogMotion, predictiveBackState) {
            {
                (dialogMotion.alpha.value.coerceIn(0f, 1f) *
                    PredictiveBackMath.computeScrimAlphaMultiplier(predictiveBackState.visualProgress))
                    .coerceIn(0f, 1f)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (canRenderModalBlur && !isTopmost) {
                        Modifier.hazeSource(entry.layerHazeState, zIndex = 0f)
                    } else {
                        Modifier
                    }
                )
        ) {
            if (canRenderModalBlur) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .graphicsLayer { alpha = scrimProgressProvider() }
                        .hazeBlur(
                            input = HazeInput.Sources(belowHazeState),
                            style = modalBlurStyle,
                            performanceMode = HazePerformanceMode.Default
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .drawBehind {
                            val p = scrimProgressProvider()
                            if (p > 0.005f) {
                                drawRect(Color.Black.copy(alpha = baseScrimAlpha * p))
                            }
                        }
                )
            }

            CompositionLocalProvider(
                LocalOverscrollFactory provides null,
                LocalBackgroundHazeState provides belowHazeState,
                LocalBackdropHazeState provides belowHazeState
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .zIndex(1f)
                ) {
                    entry.contentState(this, dismissAnimated, dialogMotion, predictiveBackState)
                }
            }
        }
    }
}

/**
 * Unified Full-Screen Edge-to-Edge Studio Dialog container.
 * Routes through [LocalStudioOverlayHost] inside MainActivity so the exact previous screen
 * or studio behind it renders blurred live in hardware; falls back cleanly to Dialog if detached.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenStudioDialog(
    onDismissRequest: () -> Unit,
    onBackOverride: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(dismissAnimated: () -> Unit) -> Unit
) {
    val overlayHost = LocalStudioOverlayHost.current
    if (overlayHost != null) {
        val token = remember { Any() }
        val entry = remember(token) {
            StudioOverlayEntry(
                token = token,
                isFullScreen = true,
                onDismissRequest = onDismissRequest,
                onBackOverride = onBackOverride,
                modifier = modifier,
                content = { _, _, _ -> }
            )
        }
        androidx.compose.runtime.SideEffect {
            entry.isFullScreenState = true
            entry.onDismissRequestState = onDismissRequest
            entry.onBackOverrideState = onBackOverride
            entry.modifierState = modifier
            entry.contentState = { dismissAnimated, _, _ ->
                content(dismissAnimated)
            }
        }
        androidx.compose.runtime.DisposableEffect(overlayHost, entry) {
            overlayHost.register(entry)
            onDispose { overlayHost.unregister(token) }
        }
        return
    }

    val isLiquid = LocalIsLiquidTheme.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val dialogMotion = rememberExpressiveDialogController()
    val predictiveBackState = rememberPredictiveBackState()

    val dismissAnimated: () -> Unit = { dialogMotion.dismiss(onDismissRequest) }
    val dismissFromBackGesture: () -> Unit = { dialogMotion.dismissFromPredictiveBack(onDismissRequest) }

    Dialog(
        onDismissRequest = {
            if (onBackOverride != null) onBackOverride() else dismissAnimated()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        // Clear static platform dim and apply optional behind-window blur during Predictive Back
        val dialogView = androidx.compose.ui.platform.LocalView.current
        val materialBlurEnabled = LocalMaterialBlurEnabled.current
        val isLightBars = LocalIsLightSystemBars.current
        val blurPx = LocalMaterialBlurRadius.current.toInt().coerceIn(12, 48)
        androidx.compose.runtime.SideEffect {
            val dialogWindow = (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            runCatching { dialogWindow?.setDimAmount(0f) }
            if (dialogWindow != null) {
                runCatching {
                    val controller = androidx.core.view.WindowCompat.getInsetsController(dialogWindow, dialogView)
                    controller.isAppearanceLightStatusBars = isLightBars
                    controller.isAppearanceLightNavigationBars = isLightBars
                }
            }
            applyAndroid16DialogWindowBlur(
                window = dialogWindow,
                enabled = isLiquid || materialBlurEnabled,
                blurRadiusPx = blurPx
            )
        }

        val internalBackState = rememberPredictiveBackState()
        val hasBackOverride = onBackOverride != null
        androidx.compose.runtime.LaunchedEffect(hasBackOverride) {
            if (hasBackOverride) {
                predictiveBackState.reset()
            } else {
                internalBackState.reset()
            }
        }
        SafePredictiveBackHandler(
            enabled = true,
            state = if (hasBackOverride) internalBackState else predictiveBackState
        ) {
            if (onBackOverride != null) onBackOverride() else dismissFromBackGesture()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Reactive scrim driven in draw phase so predictive-back gestures trigger zero recomposition
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val scrimAlpha = (0.38f *
                            dialogMotion.alpha.value.coerceIn(0f, 1f) *
                            PredictiveBackMath.computeScrimAlphaMultiplier(predictiveBackState.visualProgress))
                            .coerceIn(0f, 0.5f)
                        if (scrimAlpha > 0.005f) {
                            drawRect(Color.Black.copy(alpha = scrimAlpha))
                        }
                    }
            )

            val fallbackCornerDpProvider = remember(predictiveBackState, dialogMotion) {
                {
                    val backDp = PredictiveBackMath.computeCornerRadiusDp(predictiveBackState.visualProgress)
                    val motionDp = PredictiveBackMath.computeScaleCornerRadiusDp(dialogMotion.scale.value)
                    maxOf(backDp, motionDp)
                }
            }
            val fallbackShadowShapeCache = remember {
                object {
                    var lastQuantizedDp: Float = -1f
                    var lastShape: androidx.compose.ui.graphics.Shape = ContinuousRoundedCornerShape(0.dp)
                    fun get(dpValue: Float): androidx.compose.ui.graphics.Shape {
                        val quantized = (dpValue * 2f).toInt() / 2f
                        if (quantized != lastQuantizedDp) {
                            lastQuantizedDp = quantized
                            lastShape = ContinuousRoundedCornerShape(quantized.dp)
                        }
                        return lastShape
                    }
                }
            }

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .expressiveDialogMotion(dialogMotion, clipRoundedCorners = false)
                    .predictiveBackTransform(predictiveBackState, clipCorners = false)
                    .graphicsLayer {
                        val rDp = fallbackCornerDpProvider()
                        if (rDp > 0.25f) {
                            shape = fallbackShadowShapeCache.get(rDp)
                            shadowElevation = (16.dp * (rDp / 32f).coerceIn(0f, 1f)).toPx()
                            clip = false
                        } else {
                            shadowElevation = 0f
                            clip = false
                        }
                    }
                    .liveRoundedCornerClip(
                        cornerDpProvider = fallbackCornerDpProvider,
                        rimColor = if (MaterialTheme.colorScheme.background.luminance() <= 0.5f) {
                            Color.White.copy(alpha = 0.22f)
                        } else {
                            Color.Black.copy(alpha = 0.12f)
                        }
                    )
            ) {
                val studioBgHazeState = rememberHazeState()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .hazeSource(studioBgHazeState, zIndex = 0f)
                ) {
                    if (isLiquid) {
                        LiveLiquidMeshBackground(
                            modifier = Modifier.fillMaxSize(),
                            preset = LocalLiquidGlowPreset.current,
                            intensity = LocalLiquidGlowIntensity.current,
                            tiltOffset = LocalLiquidTiltOffset.current
                        )
                    } else {
                        val opaqueBackdrop = if (isPureWhite) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.background
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(opaqueBackdrop)
                        ) {
                            ExpressiveHeaderBackdrop(modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                CompositionLocalProvider(
                    LocalOverscrollFactory provides null,
                    LocalBackgroundHazeState provides studioBgHazeState,
                    LocalBackdropHazeState provides studioBgHazeState
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .zIndex(1f)
                    ) {
                        content(dismissAnimated)
                    }
                }
            }
        }
    }
}

/**
 * Shared edge-to-edge Studio Header bar matching the Material 3 Expressive & Liquid Glass design.
 * Automatically respects status bar and horizontal cutout safe insets, with 48dp circular touch targets.
 */
@Composable
fun FullScreenStudioTopBar(
    title: String,
    subtitle: String? = null,
    navigationIcon: ImageVector = Icons.AutoMirrored.Filled.ArrowBack,
    navigationContentDescription: String = tr("Back"),
    onNavigateBack: () -> Unit,
    leadingBadgeIcon: ImageVector? = null,
    leadingBadgeAccent: Color = MaterialTheme.colorScheme.primary,
    navigationTestTag: String = "studio_back_btn",
    actions: @Composable RowScope.() -> Unit = {}
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val isM3BlurActive = !isLiquid && materialBlurEnabled
    val adaptive = LocalStudioAdaptiveMetrics.current
    val isCompactHeight = adaptive.isCompactHeight
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val titleColor = MaterialTheme.colorScheme.onSurface
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant

    val barBg = themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
        isFloatingBar = true
    )
    val barBorder = when {
        isLiquid -> BorderStroke(1.1.dp, specularRim)
        isM3BlurActive -> BorderStroke(1.dp, specularRim)
        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        else -> BorderStroke(1.dp, themedSettingsBorderColor())
    }

    ProvideClampedFontScale(maxScale = 1.18f) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(
                    top = if (isCompactHeight) (statusBarTop * 0.5f) + 2.dp else statusBarTop + 6.dp,
                    start = if (adaptive.isSmallPhoneLandscape) 10.dp else 12.dp,
                    end = if (adaptive.isSmallPhoneLandscape) 10.dp else 12.dp,
                    bottom = if (isCompactHeight) 2.dp else 4.dp
                )
        ) {
            if (isLiquid) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .liquidFrostedPanel(cornerRadius = 26.dp, borderAlpha = 0.34f, isButton = false, useBackgroundOnly = true)
                )
            } else if (isM3BlurActive) {
                Material3ExpressiveBlurBackdrop(
                    modifier = Modifier.matchParentSize(),
                    cornerRadius = 26.dp,
                    baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    accentColor = leadingBadgeAccent,
                    useBackgroundOnly = true,
                    blurRadius = 28.dp
                )
            }
            Surface(
                shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(if (isCompactHeight) 22.dp else 26.dp),
                color = barBg,
                border = barBorder,
                shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isCompactHeight) 8.dp else 10.dp,
                            vertical = if (isCompactHeight) 4.dp else 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp)
                ) {
                    StudioCircleActionButton(
                        icon = navigationIcon,
                        contentDescription = navigationContentDescription,
                        tint = titleColor,
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag(navigationTestTag)
                    )

                    if (leadingBadgeIcon != null) {
                        Surface(
                            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(if (isCompactHeight) 11.dp else 14.dp),
                            color = leadingBadgeAccent.copy(alpha = if (isLightTone) 0.16f else 0.20f),
                            border = BorderStroke(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(leadingBadgeAccent.copy(alpha = 0.45f), leadingBadgeAccent.copy(alpha = 0.22f))
                                )
                            ),
                            modifier = Modifier.size(if (isCompactHeight) 34.dp else 40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = leadingBadgeIcon,
                                    contentDescription = null,
                                    tint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f && leadingBadgeAccent.luminance() > 0.55f) {
                                        titleColor
                                    } else if (MaterialTheme.colorScheme.surface.luminance() <= 0.5f && leadingBadgeAccent.luminance() < 0.25f) {
                                        titleColor
                                    } else {
                                        leadingBadgeAccent
                                    },
                                    modifier = Modifier.size(if (isCompactHeight) 17.dp else 20.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        content = actions
                    )
                }
            }
        }
    }
}

/**
 * Accessible circular button matching Material 3 Expressive (opaque) & Liquid Glass (frosted) chrome.
 * Always enforces a >= 48dp touch target via minimumInteractiveComponentSize() and provides Material ripple feedback.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudioCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerTint: Color? = null,
    size: Dp = 48.dp,
    iconSize: Dp = 20.dp,
    iconRotation: Float = 0f,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isSelected)
    val interaction = remember { MutableInteractionSource() }
    val morphShape = rememberExpressiveTouchMorphShape(
        interactionSource = interaction,
        baseShape = ExpressivePolygonShape.CIRCLE,
        selectedShape = ExpressivePolygonShape.STAR_8,
        isSelected = isSelected,
        pressedCycle = ExpressivePolygonShape.TOUCH_CYCLE,
        seedIndex = contentDescription.hashCode().let { if (it < 0) -it else it }
    )

    val bg = containerTint ?: when {
        isLiquid -> Color.White.copy(
            alpha = if (isSelected) (if (isLightTone) 0.74f else 0.30f)
            else (if (isLightTone) 0.52f else 0.16f)
        )
        isPureWhite && !isM3BlurActive -> if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.White
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isM3BlurActive -> themedFloatingGlassTintColor(MaterialTheme.colorScheme.surfaceContainerHigh, isFloatingBar = true)
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
    }

    val resolvedTint = when {
        !enabled -> tint.copy(alpha = 0.34f)
        isSelected && !isLiquid -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> tint
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .tactileSpringPress(interaction, pressedScale = 0.90f)
            .shadow(elevation = if (isLiquid || isM3BlurActive || !enabled) 0.dp else 2.dp, shape = morphShape)
            .clip(morphShape)
            .then(
                if ((isLiquid || isM3BlurActive) && (!isSelected || containerTint == null)) {
                    Modifier.android16BackdropBlur(
                        cornerRadius = size / 2,
                        shape = morphShape,
                        useBackgroundOnly = true,
                        isButton = true
                    )
                } else {
                    Modifier
                }
            )
            .background(if (enabled) bg else bg.copy(alpha = if (isLiquid) 0.45f else 0.72f), morphShape)
            .then(
                when {
                    isLiquid -> Modifier.border(width = 1.dp, brush = specularRim, shape = morphShape)
                    isSelected -> Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                        shape = morphShape
                    )
                    isM3BlurActive -> Modifier.border(width = 1.dp, brush = specularRim, shape = morphShape)
                    else -> Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = morphShape
                    )
                }
            )
            .then(
                if (onLongClick != null || onDoubleClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        enabled = enabled,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        },
                        onDoubleClick = onDoubleClick?.let { dbl ->
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                dbl()
                            }
                        },
                        onLongClick = onLongClick?.let { lng ->
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                lng()
                            }
                        }
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        enabled = enabled
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier
                .size(iconSize)
                .then(
                    if (iconRotation != 0f) {
                        Modifier.graphicsLayer { rotationZ = iconRotation }
                    } else {
                        Modifier
                    }
                )
        )
    }
}

/**
 * Shared floating translucent / expressive glass card used inside Full-Screen Studios.
 */
@Composable
fun StudioGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentBorder: Color? = null,
    content: @Composable () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val isM3BlurActive = !isLiquid && materialBlurEnabled
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = accentBorder != null)

    val bg = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    val border = when {
        isLiquid -> BorderStroke(1.1.dp, specularRim)
        accentBorder != null -> BorderStroke(1.2.dp, accentBorder.copy(alpha = 0.52f))
        isM3BlurActive -> BorderStroke(1.dp, specularRim)
        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        else -> BorderStroke(1.dp, themedSettingsBorderColor())
    }

    Box(modifier = modifier) {
        if (isLiquid) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .liquidFrostedPanel(cornerRadius = cornerRadius, borderAlpha = 0.30f, isButton = false, useBackgroundOnly = true)
            )
        } else if (isM3BlurActive) {
            Material3ExpressiveBlurBackdrop(
                modifier = Modifier.matchParentSize(),
                cornerRadius = cornerRadius,
                baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
                accentColor = accentBorder ?: MaterialTheme.colorScheme.primary,
                useBackgroundOnly = true,
                blurRadius = 26.dp
            )
        }
        Surface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius),
            color = bg,
            border = border,
            shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}
