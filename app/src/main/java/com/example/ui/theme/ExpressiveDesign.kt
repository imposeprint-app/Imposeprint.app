package com.example.ui.theme

import android.content.Context
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RenderEffect
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.provider.Settings
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Returns true when either the user has turned off in-app animations in Studio Settings
 * OR enabled "Remove animations" / zero animator duration scale in Android Accessibility Settings.
 */
@Composable
fun rememberIsReducedMotionEnabled(): Boolean {
    return !LocalAppAnimationsEnabled.current || LocalSystemReducedMotion.current
}

/**
 * Returns the effective animation duration/tempo scale (0f when animations are disabled,
 * otherwise 0.5f..1.5f where <1.0 is faster/snappier and >1.0 is more expressive/bouncy).
 */
@Composable
fun rememberAnimationSpeedScale(): Float {
    if (rememberIsReducedMotionEnabled()) return 0f
    return LocalAppAnimationScale.current.coerceIn(0.5f, 1.5f)
}

/**
 * Material 3 Expressive & Liquid Glass Calibrated Spring Motion Physics Tokens.
 *
 * Weight hierarchy:
 * - Small controls (buttons, chips, icons): high stiffness, controlled damping (crisp & light)
 * - Selected emphasis / sliding pills: restrained subtle overshoot, stable settle
 * - Navigation / mode transitions: smooth, moderately paced, spatial continuity
 * - Large panels (bottom docks, collapsible strips, sheets): lower stiffness, higher damping (grounded weight)
 */
object ExpressiveMotion {
    // Small control tactile compression & release (snappy bounce with clean settle)
    val controlPress = spring<Float>(dampingRatio = 0.54f, stiffness = 1050f)
    val controlPressDp = spring<Dp>(dampingRatio = 0.58f, stiffness = 1020f)

    // Fast spatial response for small controls, pills, and icons
    val fastSpatial = spring<Float>(dampingRatio = 0.60f, stiffness = 980f)
    val fastSpatialDp = spring<Dp>(dampingRatio = 0.60f, stiffness = 980f)

    // Playful tactile overshoot for selection indicators, cards & pill activation
    val tactileOvershoot = spring<Float>(dampingRatio = 0.52f, stiffness = 820f)
    val bouncyScale = spring<Float>(dampingRatio = 0.48f, stiffness = 780f)

    // Medium spatial physics for cards, thumbnails, dialogs, and navigation transitions
    val defaultSpatial = spring<Float>(dampingRatio = 0.86f, stiffness = 720f)
    val defaultSpatialDp = spring<Dp>(dampingRatio = 0.86f, stiffness = 720f)
    val defaultSpatialIntOffset = spring<IntOffset>(dampingRatio = 0.86f, stiffness = 720f)
    val defaultSpatialIntSize = spring<IntSize>(dampingRatio = 0.86f, stiffness = 680f)

    // Heavy panels (bottom tool dock, collapsible strip, drawers): responsive weight with smooth settle
    val heavyPanel = spring<Float>(dampingRatio = 0.86f, stiffness = 580f)
    val heavyPanelIntSize = spring<IntSize>(dampingRatio = 0.86f, stiffness = 580f)
    val heavyPanelIntOffset = spring<IntOffset>(dampingRatio = 0.86f, stiffness = 580f)

    // Navigation & mode transitions (crisp, smooth slide with spatial continuity)
    val navigationOffset = spring<IntOffset>(dampingRatio = 0.86f, stiffness = 700f)
    val navigationFade = spring<Float>(dampingRatio = 0.94f, stiffness = 860f)

    // Liquid Glass subtle specular/elevation touch response
    val glassTouch = spring<Float>(dampingRatio = 0.84f, stiffness = 940f)

    // Slow critically damped settle (overscroll & large surfaces without bounce)
    val slowSpatial = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)

    // Color / tonal state transitions (critically smooth, zero flash)
    val effects = spring<Color>(dampingRatio = 0.90f, stiffness = 760f)

    fun <T> respectReducedMotion(
        reducedMotion: Boolean,
        spec: FiniteAnimationSpec<T>
    ): FiniteAnimationSpec<T> = if (reducedMotion) snap() else spec

    fun scaledDuration(baseMs: Int, speedScale: Float, reducedMotion: Boolean): Int {
        if (reducedMotion || speedScale <= 0f) return 0
        return (baseMs * speedScale.coerceIn(0.5f, 1.5f)).toInt().coerceAtLeast(45)
    }

    fun <T> scaledTween(
        baseMs: Int,
        speedScale: Float,
        reducedMotion: Boolean,
        easing: androidx.compose.animation.core.Easing = androidx.compose.animation.core.FastOutSlowInEasing
    ): FiniteAnimationSpec<T> {
        if (reducedMotion || speedScale <= 0f) return snap()
        return tween(durationMillis = scaledDuration(baseMs, speedScale, false), easing = easing)
    }

    fun <T> scaledSpring(
        dampingRatio: Float,
        stiffness: Float,
        speedScale: Float,
        reducedMotion: Boolean
    ): FiniteAnimationSpec<T> {
        if (reducedMotion || speedScale <= 0f) return snap()
        val s = speedScale.coerceIn(0.5f, 1.5f)
        // Faster scale (<1.0) -> higher stiffness & firmer damping; Expressive (>1.0) -> bouncier & softer
        val adjustedStiffness = (stiffness / (s * s)).coerceIn(140f, 2200f)
        val dampingDelta = (1.0f - s) * 0.20f
        val adjustedDamping = (dampingRatio + dampingDelta).coerceIn(0.42f, 0.96f)
        return spring(dampingRatio = adjustedDamping, stiffness = adjustedStiffness)
    }
}

fun expressiveSpringExpand(
    reducedMotion: Boolean = false,
    speedScale: Float = 1.0f
): EnterTransition =
    if (reducedMotion || speedScale <= 0f) {
        EnterTransition.None
    } else {
        expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = ExpressiveMotion.scaledSpring(0.70f, 620f, speedScale, false)
        ) + fadeIn(animationSpec = ExpressiveMotion.scaledSpring(0.92f, 840f, speedScale, false))
    }

fun expressiveSpringShrink(
    reducedMotion: Boolean = false,
    speedScale: Float = 1.0f
): ExitTransition =
    if (reducedMotion || speedScale <= 0f) {
        ExitTransition.None
    } else {
        shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = ExpressiveMotion.scaledSpring(0.84f, 640f, speedScale, false)
        ) + fadeOut(animationSpec = ExpressiveMotion.scaledSpring(0.94f, 920f, speedScale, false))
    }

/**
 * Shared reduced-motion-aware fade/slide transition for AnimatedContent across tabs, steps, and dialogs.
 */
fun expressiveContentTransform(
    reducedMotion: Boolean,
    speedScale: Float,
    slideDirection: Int = 0
): ContentTransform {
    if (reducedMotion || speedScale <= 0f) {
        return EnterTransition.None togetherWith ExitTransition.None
    }
    val enterFade = fadeIn(
        animationSpec = ExpressiveMotion.scaledTween(130, speedScale, false)
    )
    val exitFade = fadeOut(
        animationSpec = ExpressiveMotion.scaledTween(95, speedScale, false)
    )
    return if (slideDirection == 0) {
        val enterScale = scaleIn(
            initialScale = 0.96f,
            animationSpec = ExpressiveMotion.scaledSpring(0.88f, 760f, speedScale, false)
        )
        val exitScale = scaleOut(
            targetScale = 0.98f,
            animationSpec = ExpressiveMotion.scaledTween(95, speedScale, false)
        )
        ContentTransform(
            targetContentEnter = enterFade + enterScale,
            initialContentExit = exitFade + exitScale,
            sizeTransform = SizeTransform(clip = true)
        )
    } else {
        val dir = if (slideDirection > 0) 1 else -1
        val enterSlide = slideInHorizontally(
            initialOffsetX = { fullWidth -> (fullWidth * 0.08f).toInt() * dir },
            animationSpec = ExpressiveMotion.scaledSpring(0.86f, 720f, speedScale, false)
        )
        val exitSlide = slideOutHorizontally(
            targetOffsetX = { fullWidth -> -(fullWidth * 0.06f).toInt() * dir },
            animationSpec = ExpressiveMotion.scaledTween(110, speedScale, false)
        )
        val enterScale = scaleIn(
            initialScale = 0.97f,
            animationSpec = ExpressiveMotion.scaledSpring(0.88f, 740f, speedScale, false)
        )
        ContentTransform(
            targetContentEnter = enterFade + enterSlide + enterScale,
            initialContentExit = exitFade + exitSlide,
            targetContentZIndex = if (dir > 0) 1f else -1f,
            sizeTransform = SizeTransform(clip = true)
        )
    }
}

/**
 * Draw-phase tactile spring press modifier (zero recomposition during animation frames).
 * - Material 3 Expressive: crisp subtle compression on press with controlled spring settle.
 * - Liquid Glass: subtle compression + gentle specular luminance response without animating blur.
 * - Respects system reduced-motion preferences cleanly.
 */
@Composable
fun Modifier.tactileSpringPress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    liquidHighlightAlpha: Float = 0.10f,
    isHeavyPanel: Boolean = false
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()

    val effectivePressedScale = if (isHeavyPanel) pressedScale.coerceAtLeast(0.98f) else pressedScale
    val scaleSpec = if (isHeavyPanel) {
        ExpressiveMotion.scaledSpring<Float>(0.68f, 360f, speedScale, reducedMotion)
    } else {
        ExpressiveMotion.scaledSpring<Float>(0.52f, 760f, speedScale, reducedMotion)
    }
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) effectivePressedScale else 1f,
        animationSpec = scaleSpec,
        label = "tactile_press_scale"
    )
    val highlightState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = ExpressiveMotion.scaledSpring(0.68f, 660f, speedScale, reducedMotion),
        label = "tactile_press_highlight"
    )

    return this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .drawBehind {
            val h = highlightState.value
            if (h > 0.01f && enabled) {
                if (isLiquid) {
                    val alpha = liquidHighlightAlpha * h * (if (isLightTone) 1.3f else 1.0f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = alpha),
                                Color.White.copy(alpha = alpha * 0.25f)
                            )
                        )
                    )
                } else {
                    drawRect(color = Color.Black.copy(alpha = 0.035f * h))
                }
            }
        }
}

class ExpressiveDialogMotionController(
    val alpha: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    val scale: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    val slideY: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val reducedMotionProvider: () -> Boolean = { false },
    private val speedScaleProvider: () -> Float = { 1.0f }
) {
    private var isClosing = false

    fun dismiss(onAfterClose: () -> Unit) {
        if (isClosing) return
        isClosing = true
        val reducedMotion = reducedMotionProvider()
        val speedScale = speedScaleProvider()
        if (reducedMotion || speedScale <= 0f) {
            runCatching { onAfterClose() }
            return
        }
        scope.launch {
            try {
                val exitMs = ExpressiveMotion.scaledDuration(90, speedScale, false)
                launch {
                    alpha.animateTo(
                        0f,
                        animationSpec = tween(exitMs, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    )
                }
                launch {
                    scale.animateTo(
                        0.92f,
                        animationSpec = ExpressiveMotion.scaledSpring(0.80f, 880f, speedScale, false)
                    )
                }
                slideY.animateTo(
                    24f,
                    animationSpec = tween(exitMs, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                )
            } finally {
                runCatching { onAfterClose() }
            }
        }
    }

    /**
     * Crisp continuation exit after a Predictive Back swipe commit: fades cleanly out from the
     * already-shrunk predictive back pose without resetting or double-shrinking.
     */
    fun dismissFromPredictiveBack(onAfterClose: () -> Unit) {
        if (isClosing) return
        isClosing = true
        val reducedMotion = reducedMotionProvider()
        val speedScale = speedScaleProvider()
        if (reducedMotion || speedScale <= 0f) {
            runCatching { onAfterClose() }
            return
        }
        scope.launch {
            try {
                val exitMs = ExpressiveMotion.scaledDuration(68, speedScale, false)
                launch {
                    scale.animateTo(
                        0.94f,
                        animationSpec = tween(exitMs, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    )
                }
                alpha.animateTo(
                    0f,
                    animationSpec = tween(exitMs, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                )
            } finally {
                runCatching { onAfterClose() }
            }
        }
    }
}

@Composable
fun rememberExpressiveDialogController(): ExpressiveDialogMotionController {
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()
    val latestReducedMotion by androidx.compose.runtime.rememberUpdatedState(reducedMotion)
    val latestSpeedScale by androidx.compose.runtime.rememberUpdatedState(speedScale)
    val alpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val scale = remember { Animatable(if (reducedMotion) 1f else 0.90f) }
    val slideY = remember { Animatable(if (reducedMotion) 0f else 36f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            alpha.snapTo(1f)
            scale.snapTo(1f)
            slideY.snapTo(0f)
        } else {
            launch { alpha.animateTo(1f, animationSpec = ExpressiveMotion.scaledSpring(0.96f, 840f, latestSpeedScale, false)) }
            launch { scale.animateTo(1f, animationSpec = ExpressiveMotion.scaledSpring(0.88f, 760f, latestSpeedScale, false)) }
            launch { slideY.animateTo(0f, animationSpec = ExpressiveMotion.scaledSpring(0.86f, 700f, latestSpeedScale, false)) }
        }
    }
    return remember(scope, alpha, scale, slideY) {
        ExpressiveDialogMotionController(
            alpha = alpha,
            scale = scale,
            slideY = slideY,
            scope = scope,
            reducedMotionProvider = { latestReducedMotion },
            speedScaleProvider = { latestSpeedScale }
        )
    }
}

fun Modifier.expressiveDialogMotion(
    controller: ExpressiveDialogMotionController,
    clipRoundedCorners: Boolean = false
): Modifier =
    this.graphicsLayer {
        val currentScale = controller.scale.value
        alpha = controller.alpha.value.coerceIn(0f, 1f)
        scaleX = currentScale
        scaleY = currentScale
        translationY = controller.slideY.value
        if (clipRoundedCorners) {
            val radiusDp = PredictiveBackMath.computeScaleCornerRadiusDp(currentScale)
            if (radiusDp > 0.25f) {
                val quantizedDp = ((radiusDp * 2f).toInt() / 2f).dp
                shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(quantizedDp)
                shadowElevation = (14.dp * (radiusDp / 32f)).toPx()
                clip = true
            }
        }
    }

@Composable
fun ExpressiveStaggeredReveal(
    delayMillis: Int = 0,
    initialOffsetYDp: Float = 18f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()
    var visible by remember { androidx.compose.runtime.mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            visible = true
        } else {
            val scaledDelay = ExpressiveMotion.scaledDuration((delayMillis * 0.45f).toInt(), speedScale, false)
            if (scaledDelay > 0) delay(scaledDelay.toLong())
            visible = true
        }
    }
    val alphaState = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = ExpressiveMotion.scaledSpring(0.92f, 840f, speedScale, reducedMotion),
        label = "stagger_alpha"
    )
    val offsetYState = animateFloatAsState(
        targetValue = if (visible) 0f else initialOffsetYDp * 0.8f,
        animationSpec = ExpressiveMotion.scaledSpring(0.64f, 700f, speedScale, reducedMotion),
        label = "stagger_offset_y"
    )
    val scaleState = animateFloatAsState(
        targetValue = if (visible) 1f else 0.96f,
        animationSpec = ExpressiveMotion.scaledSpring(0.62f, 720f, speedScale, reducedMotion),
        label = "stagger_scale"
    )
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alphaState.value.coerceIn(0f, 1f)
            this.translationY = offsetYState.value * density.density
            val s = scaleState.value
            this.scaleX = s
            this.scaleY = s
        }
    ) {
        content()
    }
}

/**
 * Observes physical device tilt (roll and pitch angles) using hardware motion sensors.
 * Prioritizes Sensor.TYPE_ROTATION_VECTOR for fused gyroscope + accelerometer accuracy,
 * with graceful fallback to Sensor.TYPE_GRAVITY or Sensor.TYPE_ACCELEROMETER.
 *
 * Employs Compose spring-damped physics to smooth micro-jitters while producing
 * fluid liquid momentum as the device tilts in the user's hands.
 */
@Composable
fun rememberDeviceTilt(
    enabled: Boolean = true,
    dampingRatio: Float = 0.65f,
    stiffness: Float = 280f
): State<Offset> {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var rawTiltX by remember { mutableFloatStateOf(0f) }
    var rawTiltY by remember { mutableFloatStateOf(0f) }

    val animatedTiltXState = animateFloatAsState(
        targetValue = rawTiltX,
        animationSpec = spring(dampingRatio = dampingRatio, stiffness = stiffness),
        label = "liquid_tilt_x"
    )
    val animatedTiltYState = animateFloatAsState(
        targetValue = rawTiltY,
        animationSpec = spring(dampingRatio = dampingRatio, stiffness = stiffness),
        label = "liquid_tilt_y"
    )

    DisposableEffect(enabled, context, lifecycleOwner) {
        if (!enabled) {
            rawTiltX = 0f
            rawTiltY = 0f
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val targetSensor = sensorManager?.let { sm ->
                sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                    ?: sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
                    ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            }

            if (sensorManager == null || targetSensor == null) {
                onDispose { }
            } else {
                var isRegistered = false
                val listener = object : SensorEventListener {
                    val rotationMatrix = FloatArray(9)
                    val orientationValues = FloatArray(3)
                    private val jitterDeadzone = 0.012f

                    override fun onSensorChanged(event: SensorEvent?) {
                        if (event == null) return
                        var roll = rawTiltX
                        var pitch = rawTiltY
                        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                            try {
                                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                                SensorManager.getOrientation(rotationMatrix, orientationValues)
                                roll = (orientationValues[2] / 0.55f).coerceIn(-1f, 1f)
                                pitch = (orientationValues[1] / 0.55f).coerceIn(-1f, 1f)
                            } catch (_: Throwable) {
                                return
                            }
                        } else {
                            val ax = event.values.getOrNull(0) ?: 0f
                            val ay = event.values.getOrNull(1) ?: 0f
                            roll = (-ax / 6.0f).coerceIn(-1f, 1f)
                            pitch = ((ay - 6.0f) / 6.0f).coerceIn(-1f, 1f)
                        }
                        if (kotlin.math.abs(roll - rawTiltX) > jitterDeadzone) {
                            rawTiltX = roll
                        }
                        if (kotlin.math.abs(pitch - rawTiltY) > jitterDeadzone) {
                            rawTiltY = pitch
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                }

                fun registerSensor() {
                    if (!isRegistered) {
                        runCatching {
                            sensorManager.registerListener(listener, targetSensor, SensorManager.SENSOR_DELAY_UI)
                            isRegistered = true
                        }
                    }
                }

                fun unregisterSensor() {
                    if (isRegistered) {
                        runCatching { sensorManager.unregisterListener(listener) }
                        isRegistered = false
                    }
                }

                val lifecycleObserver = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    when (event) {
                        androidx.lifecycle.Lifecycle.Event.ON_RESUME -> registerSensor()
                        androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> unregisterSensor()
                        else -> Unit
                    }
                }

                if (lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                    registerSensor()
                }
                lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                    unregisterSensor()
                }
            }
        }
    }

    return remember {
        derivedStateOf { Offset(animatedTiltXState.value, animatedTiltYState.value) }
    }
}

/**
 * Modifier for 3D parallax depth shift reacting to physical device tilt.
 * Internal text and icons appear suspended behind the glass pane with optical depth.
 */
@Composable
fun Modifier.liquidParallax(
    depth: Dp = 6.dp,
    invert: Boolean = false
): Modifier {
    // Gyroscope tilt does NOT move UI buttons physically.
    // The Refraction Lens & 7-band Chromatic Aberration dispersion inside the glass shader reacts to tilt.
    return this
}

/**
 * Ensures optimal WCAG contrast against Liquid Glass translucent backdrops.
 * Dynamically supports both deep OLED dark glass and luminous light-toned frosted glass.
 */
fun ensureGlassLegibility(contentColor: Color, isLightTone: Boolean = false, fallback: Color? = null): Color {
    val defaultFallback = fallback ?: (if (isLightTone) Color(0xFF090D16) else Color(0xFFF8FAFC))
    if (contentColor == Color.Unspecified) return defaultFallback
    val lum = 0.299f * contentColor.red + 0.587f * contentColor.green + 0.114f * contentColor.blue
    return if (isLightTone) {
        // On luminous light-toned surfaces, bright/white or low-alpha colors become washed out: enforce deep ink/slate
        if (lum > 0.42f || contentColor.alpha < 0.75f) defaultFallback else contentColor.copy(alpha = 1f)
    } else {
        // On dark glow glass surfaces, dark/mid-tone or low-alpha colors become dim: enforce crisp bright white/accent
        if (lum < 0.58f || contentColor.alpha < 0.75f) defaultFallback else contentColor.copy(alpha = 1f)
    }
}

/**
 * Unified Liquid Glassmorphism Modifier for Authentic Apple-Style Frosted Glass.
 *
 * Handles the dual-tier rendering engine automatically:
 * 1. API 33+ (Android 13+): Uses AGSL RuntimeShader for SDF rounded-rect refraction,
 *    7-band chromatic dispersion, and normal-mapped surface depth.
 * 2. API 31-32 (Android 12): Uses native RenderEffect.createBlurEffect on the graphics layer
 *    coupled with dynamic specular linear-gradient shaders.
 * 3. API <31 Fallback: Renders a high-contrast smoked translucent scrim with dynamic
 *    incident-angle specular highlights and high-legibility content enforcement.
 */
@Composable
fun Modifier.liquidGlass(
    cornerRadius: Dp,
    isActive: Boolean = false,
    blurRadius: Float = LocalLiquidBlurRadius.current,
    glassOpacity: Float = LocalLiquidGlassOpacity.current,
    tiltOffset: Offset = LocalLiquidTiltOffset.current,
    isButton: Boolean = false,
    useBackgroundOnly: Boolean = false,
    hazeState: HazeState? = if (useBackgroundOnly) LocalBackgroundHazeState.current else (LocalBackdropHazeState.current ?: LocalBackgroundHazeState.current)
): Modifier = this.liquidGlassBackdrop(
    cornerRadius = cornerRadius,
    isActive = isActive,
    blurRadius = blurRadius,
    glassOpacity = glassOpacity,
    tiltOffset = tiltOffset,
    isButton = isButton,
    useBackgroundOnly = useBackgroundOnly,
    hazeState = hazeState
)

/**
 * Three-Tier Tonal Glow Backdrop Modifier with Real-Time Haze Backdrop Blur & Harmonic Refraction:
 * - Tier 0 (Background): Live dynamic tonal glow mesh running behind the screen.
 * - Tier 1 (Middle UI - isButton = false): Real-time Gaussian blur + translucent shade allowing the live
 *   background & scrolled content beneath to glow through cleanly.
 * - Tier 2 (Buttons/Controls - isButton = true): Higher blur dispersion and distinctly higher contrast.
 */
@Composable
fun Modifier.liquidGlassBackdrop(
    cornerRadius: Dp,
    isActive: Boolean,
    blurRadius: Float = LocalLiquidBlurRadius.current,
    glassOpacity: Float = LocalLiquidGlassOpacity.current,
    tiltOffset: Offset = LocalLiquidTiltOffset.current,
    isButton: Boolean = false,
    useBackgroundOnly: Boolean = false,
    hazeState: HazeState? = if (useBackgroundOnly) LocalBackgroundHazeState.current else (LocalBackdropHazeState.current ?: LocalBackgroundHazeState.current)
): Modifier {
    val lightAngleX = -tiltOffset.x * 0.45f
    val lightAngleY = -tiltOffset.y * 0.45f

    // Always couple to live LocalLiquidBlurRadius and LocalLiquidGlassOpacity so sliders work everywhere
    val liveBlur = LocalLiquidBlurRadius.current
    val liveOpacity = LocalLiquidGlassOpacity.current
    val effectiveBlur = ((blurRadius * 0.35f) + (liveBlur * 0.65f)).coerceIn(15f, 150f)
    val baseOpacity = liveOpacity.coerceIn(0.10f, 0.85f)
    val preset = LocalLiquidGlowPreset.current
    val palette = remember(preset) { getMeshGlowPalette(preset) }
    val isLight = LocalIsLiquidLightTone.current
    val meshPhases = LocalLiquidMeshPhases.current

    // Buttons have noticeably MORE frosted diffusion than the middle UI
    val targetBlurPx = if (isButton) {
        (effectiveBlur * 0.95f).coerceIn(16f, 145f)
    } else {
        (effectiveBlur * 0.62f).coerceIn(8f, 95f)
    }
    // Normalized optical blur spread factor (0.2f .. 2.2f) driven by the Blur Radius slider
    val blurSpread = (targetBlurPx / 42f).coerceIn(0.20f, 2.25f)

    val orbPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val orbMatrix = remember { Matrix() }
    val intensity = meshPhases.intensity
    val unitShaders = remember(palette, isLight, isButton, baseOpacity, intensity) {
        val bleedThrough = (1.08f - baseOpacity * 0.60f).coerceIn(0.24f, 1.0f) *
            (if (isButton) 1.18f else 0.88f)
        val n1Alpha = ((if (isLight) 0.28f else 0.38f) * intensity * bleedThrough).coerceIn(0.04f, 0.62f)
        val n2Alpha = ((if (isLight) 0.24f else 0.34f) * intensity * bleedThrough).coerceIn(0.03f, 0.56f)
        val s1MidFactor = 0.52f + 0.12f * (blurSpread / 2.25f)
        val s2MidFactor = 0.48f + 0.12f * (blurSpread / 2.25f)
        Pair(
            RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    palette.primary.copy(alpha = n1Alpha).toArgb(),
                    palette.primary.copy(alpha = n1Alpha * s1MidFactor).toArgb(),
                    palette.primary.copy(alpha = n1Alpha * 0.20f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            ),
            RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    palette.secondary.copy(alpha = n2Alpha).toArgb(),
                    palette.secondary.copy(alpha = n2Alpha * s2MidFactor).toArgb(),
                    palette.secondary.copy(alpha = n2Alpha * 0.18f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        )
    }

    val shadeOverlay = remember(isButton, isActive, isLight, baseOpacity, palette) {
        if (!isButton) {
            if (isLight) {
                Color(0xFFCBD5E1).copy(alpha = (baseOpacity * 0.52f).coerceIn(0.14f, 0.48f))
            } else {
                Color(0xFF050914).copy(alpha = (baseOpacity * 0.74f).coerceIn(0.22f, 0.70f))
            }
        } else {
            if (isActive) {
                if (isLight) {
                    palette.primary.copy(alpha = (baseOpacity * 0.34f).coerceIn(0.16f, 0.38f))
                } else {
                    palette.primary.copy(alpha = (baseOpacity * 0.48f).coerceIn(0.22f, 0.48f))
                }
            } else {
                if (isLight) {
                    Color.White.copy(alpha = (baseOpacity * 0.88f).coerceIn(0.42f, 0.88f))
                } else {
                    Color(0xFF1E293B).copy(alpha = (baseOpacity * 0.78f).coerceIn(0.28f, 0.72f))
                }
            }
        }
    }

    val frostHazeColor = remember(blurSpread, isButton, isLight, palette) {
        val frostHazeAlpha = ((blurSpread / 2.25f) * (if (isButton) 0.18f else 0.10f)).coerceIn(0.02f, 0.20f)
        if (isLight) Color.White.copy(alpha = frostHazeAlpha * 1.25f) else palette.primary.copy(alpha = frostHazeAlpha * 0.55f)
    }

    val glazeBrush = remember(isButton, isLight) {
        val glazeAlpha = if (isButton) {
            if (isLight) 0.40f else 0.22f
        } else {
            if (isLight) 0.20f else 0.11f
        }
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = glazeAlpha),
                Color.White.copy(alpha = glazeAlpha * 0.25f),
                Color.Transparent,
                if (isLight) Color.Black.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.20f)
            )
        )
    }

    val borderBrush = remember(isLight, isActive, isButton, palette, tiltOffset, lightAngleX, lightAngleY) {
        Brush.linearGradient(
            colors = if (isLight) {
                listOf(
                    Color.White.copy(alpha = if (isActive || isButton) 0.95f else 0.75f),
                    palette.primary.copy(alpha = if (isActive) 0.75f else if (isButton) 0.45f else 0.28f),
                    Color.Black.copy(alpha = if (isButton) 0.14f else 0.10f)
                )
            } else {
                listOf(
                    if (isActive) palette.primary.copy(alpha = 0.92f) else Color.White.copy(alpha = if (isButton) 0.68f else 0.42f),
                    Color.White.copy(alpha = if (isButton) 0.22f else 0.12f),
                    if (isActive) palette.secondary.copy(alpha = 0.65f) else Color.White.copy(alpha = if (isButton) 0.38f else 0.20f)
                )
            },
            start = if (tiltOffset == Offset.Zero) Offset.Zero else Offset((0.5f + lightAngleX) * 120f, (0.5f + lightAngleY) * 120f),
            end = Offset.Infinite
        )
    }

    val windowBlurReady = LocalWindowBlurReady.current
    val disableHeavyShaders = LocalDisableHeavyShaders.current
    val realBlurDp = remember(effectiveBlur, isButton) {
        val baseDp = ((effectiveBlur / 75f) * 26f).coerceIn(10f, 28f)
        (if (isButton) baseDp * 1.12f else baseDp).coerceAtMost(28f).dp
    }
    val realBlurStyle = remember(realBlurDp, shadeOverlay) {
        HazeBlurStyle {
            blurEnabled(true)
            backgroundColor(Color.Transparent)
            blurRadius(realBlurDp)
            noiseFactor(0f)
            fallbackColorEffect(HazeColorEffect.tint(shadeOverlay))
        }
    }
    val shape = remember(cornerRadius) { ContinuousRoundedCornerShape(cornerRadius) }

    return this.then(
        Modifier
            .clip(shape)
            .then(
                if (hazeState != null && windowBlurReady && !disableHeavyShaders) {
                    Modifier.hazeBlur(
                        input = HazeInput.Sources(hazeState),
                        style = realBlurStyle,
                        performanceMode = HazePerformanceMode.Default
                    )
                } else {
                    Modifier
                }
            )
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind

                // 1. Synchronized translucent harmonic glow bleed-through (zero allocations)
                val p1 = meshPhases.phase1
                val p2 = meshPhases.phase2
                val breath = meshPhases.breathScale
                val activeScale = if (isActive) 1.22f else 1.0f

                val n1x = w * (0.35f + 0.22f * cos(p1))
                val n1y = h * (0.32f + 0.20f * sin(p1 * 1.2f))
                val n1Radius = (maxOf(w, h) * (0.52f + 0.42f * blurSpread) * breath * activeScale).coerceAtLeast(16f)

                val n2x = w * (0.68f + 0.20f * sin(p2))
                val n2y = h * (0.65f + 0.22f * cos(p2 * 0.85f))
                val n2Radius = (maxOf(w, h) * (0.48f + 0.40f * blurSpread) * activeScale).coerceAtLeast(16f)

                drawIntoCanvas { canvas ->
                    val nativeCanvas = canvas.nativeCanvas
                    orbMatrix.setScale(n1Radius, n1Radius)
                    orbMatrix.postTranslate(n1x, n1y)
                    unitShaders.first.setLocalMatrix(orbMatrix)
                    orbPaint.shader = unitShaders.first
                    nativeCanvas.drawCircle(n1x, n1y, n1Radius, orbPaint)

                    orbMatrix.setScale(n2Radius, n2Radius)
                    orbMatrix.postTranslate(n2x, n2y)
                    unitShaders.second.setLocalMatrix(orbMatrix)
                    orbPaint.shader = unitShaders.second
                    nativeCanvas.drawCircle(n2x, n2y, n2Radius, orbPaint)
                }

                // 2. Three-Tier Optical Shade
                drawRect(shadeOverlay)

                // 3. Optical Frosted Blur Diffusion Haze
                drawRect(color = frostHazeColor)

                // 4. Directional top-down specular glaze
                drawRect(brush = glazeBrush)
            }
            // Universal Specular Edge Highlight Border (100% crisp, unblurred)
            .border(
                width = if (isActive) 1.5.dp else if (isButton) 1.2.dp else 1.dp,
                brush = borderBrush,
                shape = shape
            )
    )
}

@Composable
fun Modifier.liquidMagneticMotion(
    enabled: Boolean = true,
    maxDisplacement: Dp = 8.dp,
    elevationScale: Float = 1.022f
): Modifier {
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()
    if (!enabled || reducedMotion || speedScale <= 0f) return this
    val isLiquid = LocalIsLiquidTheme.current

    var isPressed by remember { androidx.compose.runtime.mutableStateOf(false) }

    val targetScale = when {
        !isPressed -> 1.0f
        isLiquid -> elevationScale
        else -> 0.965f
    }
    val animatedScaleState = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = ExpressiveMotion.scaledSpring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 620f,
            speedScale = speedScale,
            reducedMotion = false
        ),
        label = "liquidElevatedScale"
    )

    // Keep scale-only tactile feedback without translating the pointer-receiving node,
    // preventing pointer-coordinate oscillation loops when pressed inside scrollable containers.
    return this
        .graphicsLayer {
            val s = animatedScaleState.value
            scaleX = s
            scaleY = s
        }
        .pointerInput(enabled) {
            val touchSlopPx = viewConfiguration.touchSlop
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downId = down.id
                    val startPos = down.position
                    isPressed = true

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == downId }
                        if (change == null || !change.pressed || change.isConsumed) {
                            break
                        }
                        if ((change.position - startPos).getDistance() > touchSlopPx) {
                            // Release magnetic press as soon as a parent scroll/drag takes over.
                            break
                        }
                    }

                    isPressed = false
                }
            }
        }
}

/**
 * Universal 3-tier Tonal Glow modifier for panels, sheets, dialogs, toolbars, and buttons.
 * Applies crystal-clear translucent optical diffusion, 3-tier shade depth, and specular edge highlight border,
 * allowing the live moving Tonal Glow background beneath to be clearly seen while keeping child text 100% sharp.
 */
@Composable
fun Modifier.tonalFrostedPanel(
    cornerRadius: Dp = 24.dp,
    blurRadius: Float = LocalLiquidBlurRadius.current,
    glassOpacity: Float = LocalLiquidGlassOpacity.current,
    borderAlpha: Float = 0.35f,
    isGlassActive: Boolean = false,
    isButton: Boolean = false,
    useBackgroundOnly: Boolean = false,
    hazeState: HazeState? = if (useBackgroundOnly) LocalBackgroundHazeState.current else (LocalBackdropHazeState.current ?: LocalBackgroundHazeState.current)
): Modifier = this.liquidFrostedPanel(
    cornerRadius = cornerRadius,
    blurRadius = blurRadius,
    glassOpacity = glassOpacity,
    borderAlpha = borderAlpha,
    isGlassActive = isGlassActive,
    isButton = isButton,
    useBackgroundOnly = useBackgroundOnly,
    hazeState = hazeState
)

@Composable
fun Modifier.tonalGlowBackdrop(
    cornerRadius: Dp,
    isActive: Boolean = false,
    isButton: Boolean = false,
    blurRadius: Float = LocalLiquidBlurRadius.current,
    glassOpacity: Float = LocalLiquidGlassOpacity.current,
    tiltOffset: Offset = LocalLiquidTiltOffset.current,
    useBackgroundOnly: Boolean = false,
    hazeState: HazeState? = if (useBackgroundOnly) LocalBackgroundHazeState.current else (LocalBackdropHazeState.current ?: LocalBackgroundHazeState.current)
): Modifier = this.liquidGlassBackdrop(
    cornerRadius = cornerRadius,
    isActive = isActive,
    isButton = isButton,
    blurRadius = blurRadius,
    glassOpacity = glassOpacity,
    tiltOffset = tiltOffset,
    useBackgroundOnly = useBackgroundOnly,
    hazeState = hazeState
)

@Composable
fun Modifier.tonalMagneticMotion(
    enabled: Boolean = true,
    maxDisplacement: Dp = 14.dp,
    elevationScale: Float = 1.06f
): Modifier = this.liquidMagneticMotion(
    enabled = enabled,
    maxDisplacement = maxDisplacement,
    elevationScale = elevationScale
)

@Composable
fun Modifier.liquidFrostedPanel(
    cornerRadius: Dp = 24.dp,
    blurRadius: Float = LocalLiquidBlurRadius.current,
    glassOpacity: Float = LocalLiquidGlassOpacity.current,
    borderAlpha: Float = 0.35f,
    isGlassActive: Boolean = false,
    isButton: Boolean = false,
    useBackgroundOnly: Boolean = false,
    hazeState: HazeState? = if (useBackgroundOnly) LocalBackgroundHazeState.current else (LocalBackdropHazeState.current ?: LocalBackgroundHazeState.current)
): Modifier {
    val isLiquid = LocalIsLiquidTheme.current
    if (!isLiquid) return this
    val tilt = LocalLiquidTiltOffset.current

    return this.liquidGlassBackdrop(
        cornerRadius = cornerRadius,
        isActive = isGlassActive,
        isButton = isButton,
        blurRadius = blurRadius,
        glassOpacity = glassOpacity,
        tiltOffset = tilt,
        useBackgroundOnly = useBackgroundOnly,
        hazeState = hazeState
    )
}

/**
 * Material 3 Expressive Morphing Surface
 * Interactive surface with super bouncy spring physics, adaptive shape-morphing, and ripple.
 * Coexists seamlessly with Tonal Glow 3-tier optical depth when LocalIsLiquidTheme is active.
 *
 * Employs a strict 2-layer z-index architecture:
 * - Layer 0 (zIndex = 0f): The Button Backdrop Box with higher blur and contrasting translucent shade.
 * - Layer 1 (zIndex = 1f): The Foreground Box with high-contrast text.
 */
@Composable
fun ExpressiveMorphSurface(
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primaryContainer,
    idleColor: Color = MaterialTheme.colorScheme.surface,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape? = null,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: androidx.compose.foundation.BorderStroke? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit
) {
    val isPressed by interactionSource.collectIsPressedAsState()
    val isLiquid = LocalIsLiquidTheme.current
    val tilt = LocalLiquidTiltOffset.current
    val morphPolicy = LocalExpressiveMorphPolicy.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()

    // Crisp tactile shape morph (respects global Expressive Morph stop toggle & motion settings)
    val cornerRadius by animateDpAsState(
        targetValue = when {
            !morphPolicy.enabled -> 20.dp
            isPressed -> 10.dp
            isSelected -> 14.dp
            else -> 22.dp
        },
        animationSpec = ExpressiveMotion.scaledSpring(0.78f, 680f, speedScale, reducedMotion),
        label = "corner_morph_fast"
    )
    val effectiveShape = shape ?: ContinuousRoundedCornerShape(cornerRadius)

    // Responsive bouncy press scale
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && onClick != null && !reducedMotion) 0.93f else 1.0f,
        animationSpec = ExpressiveMotion.scaledSpring(0.46f, 520f, speedScale, reducedMotion),
        label = "scale_bounce_expressive"
    )

    // Standard Solid Colors
    val solidBgColor by animateColorAsState(
        targetValue = if (isSelected) activeColor else color,
        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
        label = "color_morph_fast"
    )

    Box(
        modifier = modifier
            .then(
                if (isLiquid && enabled && onClick != null) {
                    Modifier.liquidMagneticMotion(enabled = true)
                } else {
                    Modifier.scale(scale)
                }
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minWidth = 36.dp, minHeight = 36.dp)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            enabled = enabled,
                            onClick = onClick
                        )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLiquid) {
            // LAYER 0: Elevated Button Backdrop with higher blur & contrasting translucent shade (zIndex = 0f)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .liquidGlassBackdrop(
                        cornerRadius = cornerRadius,
                        isActive = isSelected,
                        isButton = true,
                        tiltOffset = tilt
                    )
            )

            // LAYER 1: Foreground Content (zIndex = 1f)
            val preset = LocalLiquidGlowPreset.current
            val palette = remember(preset) { getMeshGlowPalette(preset) }
            val isLight = LocalIsLiquidLightTone.current
            val defaultFallback = if (isLight) Color(0xFF090D16) else Color(0xFFF8FAFC)
            val selectedFallback = if (isLight) Color(0xFF090D16) else Color.White
            val rawContentColor = if (contentColor != Color.Unspecified && contentColor != MaterialTheme.colorScheme.onSurface) contentColor else (if (isSelected) selectedFallback else defaultFallback)
            val effectiveContentColor = ensureGlassLegibility(rawContentColor, isLightTone = isLight, fallback = if (isSelected) selectedFallback else defaultFallback)
            val currentStyle = LocalTextStyle.current

            CompositionLocalProvider(
                LocalContentColor provides effectiveContentColor,
                LocalTextStyle provides currentStyle
            ) {
                Box(
                    modifier = Modifier.zIndex(1f),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            // LAYER 2: Specular Rim Layer (zIndex = 2f) — parent Box handles magnetic motion
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(2f)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        brush = Brush.linearGradient(
                            colors = if (isSelected) listOf(
                                palette.primary.copy(alpha = 0.90f),
                                palette.secondary.copy(alpha = 0.55f)
                            ) else if (isLight) listOf(
                                palette.primary.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.70f),
                                palette.secondary.copy(alpha = 0.25f)
                            ) else listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.25f)
                            )
                        ),
                        shape = effectiveShape
                    )
            )
        } else {
            val isPureWhite = LocalIsPureWhiteTheme.current
            val resolvedBg = solidBgColor
            val resolvedBorder = border ?: when {
                isPureWhite && isSelected -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                isPureWhite && (resolvedBg == Color.White || resolvedBg == Color.Transparent || isColorLuminanceBright(resolvedBg)) ->
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                else -> null
            }
            // Standard Solid Background
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .clip(effectiveShape)
                    .background(resolvedBg)
                    .then(
                        if (resolvedBorder != null) Modifier.border(resolvedBorder, effectiveShape) else Modifier
                    )
            )

            val rawContentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else contentColor
            CompositionLocalProvider(
                LocalContentColor provides rawContentColor
            ) {
                Box(
                    modifier = Modifier.zIndex(1f),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun themedButtonColors(
    accent: Color = MaterialTheme.colorScheme.primary
): androidx.compose.material3.ButtonColors {
    val contentCol = accent.bestContrastingForeground(minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA)
    return androidx.compose.material3.ButtonDefaults.buttonColors(
        containerColor = accent,
        contentColor = contentCol
    )
}

@Composable
fun themedButtonBorder(
    accent: Color = MaterialTheme.colorScheme.primary
): BorderStroke? = null

@Composable
fun themedOutlinedButtonColors(
    accent: Color = MaterialTheme.colorScheme.primary
): androidx.compose.material3.ButtonColors {
    val isPureWhite = LocalIsPureWhiteTheme.current
    val customBtn = LocalThemeButtonContainer.current
    val surfaceBg = when {
        isPureWhite -> Color.White
        customBtn != Color.Unspecified -> customBtn
        else -> MaterialTheme.colorScheme.surface
    }
    val safeAccent = accent.ensureWcagContrastOver(surfaceBg, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    return when {
        isPureWhite -> androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = safeAccent
        )
        customBtn != Color.Unspecified -> androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = safeAccent
        )
        else -> androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = safeAccent)
    }
}

@Composable
fun themedOutlinedButtonBorder(
    accent: Color = MaterialTheme.colorScheme.primary
): BorderStroke {
    val isPureWhite = LocalIsPureWhiteTheme.current
    val safeAccent = accent.ensureWcagContrastOver(
        MaterialTheme.colorScheme.surface,
        ContrastEngine.WCAG_UI_COMPONENT_AA
    )
    return if (isPureWhite) {
        BorderStroke(1.1.dp, safeAccent.copy(alpha = 0.72f))
    } else {
        BorderStroke(1.dp, safeAccent.copy(alpha = 0.52f))
    }
}

/**
 * Translucent Material 3 Expressive / Android 16 Quick-Settings style surface tint:
 * - Dark mode when blur ON: smoked slate/charcoal frost (~0.56f–0.64f alpha) so blurred colors glow cleanly.
 * - Light mode when blur ON: luminous cool-white/tonal frost (~0.64f–0.68f alpha) with crisp text legibility.
 * - App Blur OFF: solid 100% opaque tonal surface.
 */
@Composable
fun themedFloatingGlassTintColor(
    defaultColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    isFloatingBar: Boolean = true
): Color {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isCustom = LocalIsCustomTheme.current
    val customCard = LocalThemeCardContainer.current
    val materialBlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val materialTintAlpha = LocalMaterialBlurTintAlpha.current.coerceIn(0.20f, 0.90f)
    val barAlpha = (materialTintAlpha - 0.16f).coerceIn(0.14f, 0.84f)
    val cardAlpha = (materialTintAlpha - 0.10f).coerceIn(0.18f, 0.88f)
    val isDarkSurface = !isLightTone

    return when {
        isLiquid -> if (isLightTone) {
            Color.White.copy(alpha = if (isFloatingBar) 0.62f else 0.56f)
        } else {
            Color(0xFF101828).copy(alpha = if (isFloatingBar) 0.52f else 0.44f)
        }
        isPureWhite -> if (materialBlurActive) {
            Color(0xFFF8FAFC).copy(alpha = if (isFloatingBar) (barAlpha + 0.08f).coerceIn(0.24f, 0.88f) else (cardAlpha + 0.10f).coerceIn(0.28f, 0.92f))
        } else {
            Color.White
        }
        isCustom && customCard != Color.Unspecified -> {
            if (materialBlurActive) {
                customCard.copy(alpha = if (isFloatingBar) barAlpha else cardAlpha)
            } else {
                customCard
            }
        }
        materialBlurActive -> {
            if (isDarkSurface) {
                val frostedSlate = if (defaultColor.luminance() < 0.03f) {
                    lerp(defaultColor, Color(0xFF232B36), 0.78f)
                } else {
                    lerp(defaultColor, Color(0xFF222A35), 0.36f)
                }
                frostedSlate.copy(alpha = if (isFloatingBar) barAlpha else cardAlpha)
            } else {
                lerp(defaultColor, Color.White, 0.34f).copy(
                    alpha = if (isFloatingBar) (barAlpha + 0.08f).coerceIn(0.24f, 0.90f) else (cardAlpha + 0.10f).coerceIn(0.28f, 0.92f)
                )
            }
        }
        else -> defaultColor
    }
}

@Composable
fun themedCardContainerColor(
    defaultColor: Color = MaterialTheme.colorScheme.surfaceContainerLow
): Color = themedFloatingGlassTintColor(
    defaultColor = defaultColor,
    isFloatingBar = false
)

@Composable
fun themedSettingsCardColor(): Color =
    themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)

@Composable
fun themedSettingsSubCardColor(): Color {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isCustom = LocalIsCustomTheme.current
    val customCard = LocalThemeCardContainer.current
    val materialBlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val tintAlpha = LocalMaterialBlurTintAlpha.current.coerceIn(0.20f, 0.90f)
    val subAlpha = (tintAlpha - 0.18f).coerceIn(0.16f, 0.84f)
    val isDarkSurface = !isLightTone
    return when {
        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.68f) else Color(0xFF141D2E).copy(alpha = 0.56f)
        isPureWhite -> if (materialBlurActive) Color.White.copy(alpha = (subAlpha + 0.12f).coerceIn(0.24f, 0.90f)) else Color.White
        isCustom && customCard != Color.Unspecified -> {
            val base = lerp(customCard, if (isDarkSurface) Color(0xFF1E293B) else Color.White, 0.25f)
            if (materialBlurActive) base.copy(alpha = subAlpha) else base
        }
        materialBlurActive -> {
            if (isDarkSurface) Color(0xFF28313E).copy(alpha = subAlpha)
            else Color.White.copy(alpha = (subAlpha + 0.10f).coerceIn(0.22f, 0.88f))
        }
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
}

@Composable
fun themedSettingsBorderColor(
    highlighted: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary
): Color {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val customOutline = LocalThemeBorderOutline.current
    val customSubtle = LocalThemeBorderSubtle.current
    val safeAccent = accent.ensureWcagContrastOver(
        MaterialTheme.colorScheme.surface,
        ContrastEngine.WCAG_UI_COMPONENT_AA
    )
    return when {
        highlighted -> safeAccent.copy(alpha = 0.72f)
        customSubtle != Color.Unspecified -> customSubtle.copy(alpha = 0.85f)
        isLiquid -> if (isLightTone) Color(0xFF0F172A).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.26f)
        isPureWhite -> MaterialTheme.colorScheme.outlineVariant
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }
}

@Composable
fun themedSettingsBorder(
    highlighted: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary
): BorderStroke = BorderStroke(
    width = if (highlighted) 1.4.dp else 1.dp,
    color = themedSettingsBorderColor(highlighted = highlighted, accent = accent)
)

@Composable
fun themedDialogContainerColor(): Color {
    val isPureWhite = LocalIsPureWhiteTheme.current
    return if (isPureWhite) Color.White else MaterialTheme.colorScheme.surface
}

@Composable
fun themedFilterChipColors(
    accent: Color = MaterialTheme.colorScheme.primary
): androidx.compose.material3.SelectableChipColors {
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isCustom = LocalIsCustomTheme.current
    val customBtn = LocalThemeButtonContainer.current
    val surfBg = when {
        isPureWhite -> Color.White
        customBtn != Color.Unspecified -> customBtn
        else -> MaterialTheme.colorScheme.surface
    }
    val safeAccent = accent.ensureWcagContrastOver(surfBg, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val selectedBg = safeAccent.copy(alpha = 0.18f)
    val effectiveSelectedBg = Color(ContrastEngine.alphaCompositeOver(selectedBg.toArgbLong(), surfBg.toArgbLong()))
    val selectedLabel = effectiveSelectedBg.bestContrastingForeground(safeAccent, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val unselectedLabel = surfBg.bestContrastingForeground(MaterialTheme.colorScheme.onSurface, ContrastEngine.WCAG_NORMAL_TEXT_AA)

    return androidx.compose.material3.FilterChipDefaults.filterChipColors(
        containerColor = if (isPureWhite) Color.White else if (isCustom && customBtn != Color.Unspecified) customBtn else MaterialTheme.colorScheme.surfaceContainerLow,
        labelColor = unselectedLabel,
        iconColor = safeAccent,
        selectedContainerColor = selectedBg,
        selectedLabelColor = selectedLabel,
        selectedLeadingIconColor = selectedLabel
    )
}

@Composable
fun themedFilterChipBorder(
    selected: Boolean,
    accent: Color = MaterialTheme.colorScheme.primary
): BorderStroke {
    val isPureWhite = LocalIsPureWhiteTheme.current
    val safeAccent = accent.ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_UI_COMPONENT_AA)
    val unselectedBorder = if (isPureWhite) {
        Color(0xFF64748B)
    } else if (LocalThemeBorderSubtle.current != Color.Unspecified) {
        LocalThemeBorderSubtle.current
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }
    return BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color = if (selected) safeAccent else unselectedBorder
    )
}

/**
 * Super Bouncy & Shape-Morphing Interactive Button
 */
@Composable
fun ExpressiveMorphButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    unselectedContainerColor: Color = themedSettingsSubCardColor(),
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    content: @Composable RowScope.() -> Unit
) {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()

    val targetCornerRadius = when {
        isPressed -> 8.dp
        isSelected -> 14.dp
        else -> 28.dp
    }
    val cornerRadius by animateDpAsState(
        targetValue = targetCornerRadius,
        animationSpec = ExpressiveMotion.scaledSpring(0.78f, 680f, speedScale, reducedMotion),
        label = "expressive_corner_radius"
    )

    val scaleValue by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.88f else 1.0f,
        animationSpec = ExpressiveMotion.scaledSpring(0.46f, 520f, speedScale, reducedMotion),
        label = "expressive_scale"
    )

    val horizontalPadding by animateDpAsState(
        targetValue = if (isSelected || isPressed) 18.dp else 13.dp,
        animationSpec = ExpressiveMotion.scaledSpring(0.86f, 680f, speedScale, reducedMotion),
        label = "expressive_padding"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) selectedContainerColor else unselectedContainerColor,
        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
        label = "expressive_container_color"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
        label = "expressive_content_color"
    )

    val isLiquid = LocalIsLiquidTheme.current
    val tilt = LocalLiquidTiltOffset.current

    val preset = LocalLiquidGlowPreset.current
    val palette = remember(preset) { getMeshGlowPalette(preset) }
    val isLight = LocalIsLiquidLightTone.current
    val defaultBtnFallback = if (isLight) Color(0xFF090D16) else Color(0xFFF8FAFC)
    val selectedBtnFallback = if (isLight) Color(0xFF090D16) else Color.White

    val rawBtnColor = if (isSelected) selectedContentColor else unselectedContentColor
    val effectiveBtnContentColor = if (isLiquid) {
        ensureGlassLegibility(rawBtnColor, isLightTone = isLight, fallback = if (isSelected) selectedBtnFallback else defaultBtnFallback)
    } else contentColor

    val currentBtnStyle = LocalTextStyle.current

    if (isLiquid) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            // LAYER 0: Elevated Button Backdrop with higher blur & contrasting translucent shade (zIndex = 0f)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .liquidGlassBackdrop(
                        cornerRadius = cornerRadius,
                        isActive = isSelected,
                        isButton = true,
                        tiltOffset = tilt
                    )
            )

            // LAYER 1: Foreground Content (zIndex = 1f)
            CompositionLocalProvider(
                LocalContentColor provides effectiveBtnContentColor,
                LocalTextStyle provides currentBtnStyle
            ) {
                Row(
                    modifier = Modifier
                        .zIndex(1f)
                        .padding(horizontal = horizontalPadding, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    content()
                }
            }

            // LAYER 2: Specular Rim & Motion Layer (zIndex = 2f)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(2f)
                    .liquidMagneticMotion(enabled = enabled, elevationScale = 1.08f)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        brush = Brush.linearGradient(
                            colors = if (isSelected) listOf(
                                palette.primary.copy(alpha = 0.88f),
                                palette.secondary.copy(alpha = 0.50f)
                            ) else if (isLight) listOf(
                                palette.primary.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.70f),
                                palette.secondary.copy(alpha = 0.25f)
                            ) else listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.25f)
                            )
                        ),
                        shape = ContinuousRoundedCornerShape(cornerRadius)
                    )
            )
        }
    } else {
        val isPureWhite = LocalIsPureWhiteTheme.current
        val effectiveBorder = if (isPureWhite) {
            BorderStroke(
                width = if (isSelected) 1.2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
            )
        } else null
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = ContinuousRoundedCornerShape(cornerRadius),
            color = containerColor,
            contentColor = contentColor,
            border = effectiveBorder,
            interactionSource = interactionSource,
            modifier = modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .scale(scaleValue)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    content()
                }
            }
        }
    }
}

/**
 * Shape-Morphing Interactive Chip (compact variant of ExpressiveMorphButton)
 */
@Composable
fun ExpressiveChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    unselectedContainerColor: Color = themedSettingsSubCardColor(),
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    content: @Composable RowScope.() -> Unit
) {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()

    val targetCornerRadius = when {
        isPressed -> 10.dp
        isSelected -> 14.dp
        else -> 24.dp
    }
    val cornerRadius by animateDpAsState(
        targetValue = targetCornerRadius,
        animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, speedScale, reducedMotion),
        label = "chip_corner_radius"
    )

    val scaleValue by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.88f else 1.0f,
        animationSpec = ExpressiveMotion.scaledSpring(0.46f, 520f, speedScale, reducedMotion),
        label = "chip_scale"
    )

    val horizontalPadding by animateDpAsState(
        targetValue = if (isSelected || isPressed) 16.dp else 12.dp,
        animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, speedScale, reducedMotion),
        label = "chip_horizontal_padding"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) selectedContainerColor else unselectedContainerColor,
        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
        label = "chip_container_color"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
        animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
        label = "chip_content_color"
    )

    val isLiquid = LocalIsLiquidTheme.current
    val tilt = LocalLiquidTiltOffset.current

    val preset = LocalLiquidGlowPreset.current
    val palette = remember(preset) { getMeshGlowPalette(preset) }
    val isLight = LocalIsLiquidLightTone.current
    val defaultChipFallback = if (isLight) Color(0xFF090D16) else Color(0xFFF8FAFC)
    val selectedChipFallback = if (isLight) Color(0xFF090D16) else Color.White

    val rawChipColor = if (isSelected) selectedContentColor else unselectedContentColor
    val effectiveChipContentColor = if (isLiquid) {
        ensureGlassLegibility(rawChipColor, isLightTone = isLight, fallback = if (isSelected) selectedChipFallback else defaultChipFallback)
    } else contentColor

    val currentChipStyle = LocalTextStyle.current

    if (isLiquid) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .defaultMinSize(minWidth = 38.dp, minHeight = 38.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            // LAYER 0: Elevated Button Backdrop with higher blur & contrasting translucent shade (zIndex = 0f)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .liquidGlassBackdrop(
                        cornerRadius = cornerRadius,
                        isActive = isSelected,
                        isButton = true,
                        tiltOffset = tilt
                    )
            )

            // LAYER 1: Foreground Content (zIndex = 1f)
            CompositionLocalProvider(
                LocalContentColor provides effectiveChipContentColor,
                LocalTextStyle provides currentChipStyle
            ) {
                Row(
                    modifier = Modifier
                        .zIndex(1f)
                        .padding(horizontal = horizontalPadding, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    content()
                }
            }

            // LAYER 2: Specular Rim & Motion Layer (zIndex = 2f)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(2f)
                    .liquidMagneticMotion(enabled = enabled, elevationScale = 1.08f)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        brush = Brush.linearGradient(
                            colors = if (isSelected) listOf(
                                palette.primary.copy(alpha = 0.88f),
                                palette.secondary.copy(alpha = 0.50f)
                            ) else if (isLight) listOf(
                                palette.primary.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.70f),
                                palette.secondary.copy(alpha = 0.25f)
                            ) else listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.25f)
                            )
                        ),
                        shape = ContinuousRoundedCornerShape(cornerRadius)
                    )
            )
        }
    } else {
        val isPureWhite = LocalIsPureWhiteTheme.current
        val effectiveBorder = if (isPureWhite) {
            BorderStroke(
                width = if (isSelected) 1.2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
            )
        } else null
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = ContinuousRoundedCornerShape(cornerRadius),
            color = containerColor,
            contentColor = contentColor,
            border = effectiveBorder,
            interactionSource = interactionSource,
            modifier = modifier
                .defaultMinSize(minWidth = 38.dp, minHeight = 38.dp)
                .scale(scaleValue)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    content()
                }
            }
        }
    }
}

/**
 * Connected M3 Expressive Segmented Row Container
 */
@Composable
fun ExpressiveButtonGroup(
    modifier: Modifier = Modifier,
    content: @Composable ExpressiveButtonGroupScope.() -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val scope = remember(this) { ExpressiveButtonGroupScopeImpl(this) }
        scope.content()
    }
}

interface ExpressiveButtonGroupScope : RowScope {
    @Composable
    fun Item(
        index: Int,
        totalItems: Int,
        isSelected: Boolean,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
        unselectedContainerColor: Color = themedSettingsSubCardColor(),
        selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
        unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        content: @Composable RowScope.() -> Unit
    )
}

private class ExpressiveButtonGroupScopeImpl(
    private val rowScope: RowScope
) : ExpressiveButtonGroupScope, RowScope by rowScope {
    @Composable
    override fun Item(
        index: Int,
        totalItems: Int,
        isSelected: Boolean,
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        selectedContainerColor: Color,
        unselectedContainerColor: Color,
        selectedContentColor: Color,
        unselectedContentColor: Color,
        content: @Composable RowScope.() -> Unit
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val reducedMotion = rememberIsReducedMotionEnabled()
        val speedScale = rememberAnimationSpeedScale()

        val innerCornerTarget = if (isSelected || isPressed) 16.dp else 6.dp
        val innerCorner by animateDpAsState(
            targetValue = innerCornerTarget,
            animationSpec = ExpressiveMotion.scaledSpring(0.78f, 680f, speedScale, reducedMotion),
            label = "segmented_inner_corner"
        )

        val outerStart = if (index == 0) 24.dp else innerCorner
        val outerEnd = if (index == totalItems - 1 && totalItems > 1) 24.dp else innerCorner

        val shape = ContinuousRoundedCornerShape(
            topStart = outerStart,
            topEnd = outerEnd,
            bottomEnd = outerEnd,
            bottomStart = outerStart
        )

        val paddingTarget = if (isSelected || isPressed) 18.dp else 12.dp
        val horizontalPadding by animateDpAsState(
            targetValue = paddingTarget,
            animationSpec = ExpressiveMotion.scaledSpring(0.86f, 680f, speedScale, reducedMotion),
            label = "segmented_padding"
        )

        val scaleValue by animateFloatAsState(
            targetValue = if (isPressed && !reducedMotion) 0.90f else 1.0f,
            animationSpec = ExpressiveMotion.scaledSpring(0.46f, 520f, speedScale, reducedMotion),
            label = "segmented_scale"
        )

        val containerColor by animateColorAsState(
            targetValue = if (isSelected) selectedContainerColor else unselectedContainerColor,
            animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
            label = "segmented_container_color"
        )

        val contentColor by animateColorAsState(
            targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
            animationSpec = ExpressiveMotion.scaledSpring(0.88f, 500f, speedScale, reducedMotion),
            label = "segmented_content_color"
        )

        val isLiquid = LocalIsLiquidTheme.current
        val tilt = LocalLiquidTiltOffset.current

        val preset = LocalLiquidGlowPreset.current
        val palette = remember(preset) { getMeshGlowPalette(preset) }
        val isLight = LocalIsLiquidLightTone.current
        val defaultNavFallback = if (isLight) Color(0xFF090D16) else Color(0xFFF8FAFC)
        val selectedNavFallback = if (isLight) Color(0xFF090D16) else Color.White

        val rawItemColor = if (isSelected) selectedContentColor else unselectedContentColor
        val effectiveItemContentColor = if (isLiquid) {
            ensureGlassLegibility(rawItemColor, isLightTone = isLight, fallback = if (isSelected) selectedNavFallback else defaultNavFallback)
        } else contentColor

        val currentItemStyle = LocalTextStyle.current

        if (isLiquid) {
            Box(
                modifier = modifier
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minWidth = 44.dp, minHeight = 42.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                // LAYER 0: Elevated Button Backdrop with higher blur & contrasting translucent shade (zIndex = 0f)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f)
                        .liquidGlassBackdrop(
                            cornerRadius = outerStart,
                            isActive = isSelected,
                            isButton = true,
                            tiltOffset = tilt
                        )
                )

                // LAYER 1: Foreground Content (zIndex = 1f)
                CompositionLocalProvider(
                    LocalContentColor provides effectiveItemContentColor,
                    LocalTextStyle provides currentItemStyle
                ) {
                    Row(
                        modifier = Modifier
                            .zIndex(1f)
                            .padding(horizontal = horizontalPadding, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        content()
                    }
                }

                // LAYER 2: Specular Rim & Motion Layer (zIndex = 2f)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(2f)
                        .liquidMagneticMotion(enabled = enabled, elevationScale = 1.08f)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (isSelected) listOf(
                                    palette.primary.copy(alpha = 0.88f),
                                    palette.secondary.copy(alpha = 0.50f)
                                ) else if (isLight) listOf(
                                    palette.primary.copy(alpha = 0.35f),
                                    Color.White.copy(alpha = 0.70f),
                                    palette.secondary.copy(alpha = 0.25f)
                                ) else listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.14f),
                                    Color.White.copy(alpha = 0.25f)
                                )
                            ),
                            shape = shape
                        )
                )
            }
        } else {
            val isPureWhite = LocalIsPureWhiteTheme.current
            val effectiveBorder = if (isPureWhite) {
                BorderStroke(
                    width = if (isSelected) 1.2.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                )
            } else null
            Surface(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                color = containerColor,
                contentColor = contentColor,
                border = effectiveBorder,
                interactionSource = interactionSource,
                modifier = modifier
                    .defaultMinSize(minWidth = 44.dp, minHeight = 42.dp)
                    .scale(scaleValue)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * Expressive Morphing Canvas Loading Badge
 */
@Composable
fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.tertiaryContainer
) {
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()
    val rotationState: State<Float>
    val scalePulseState: State<Float>
    if (reducedMotion || speedScale <= 0f) {
        rotationState = remember { mutableFloatStateOf(0f) }
        scalePulseState = remember { mutableFloatStateOf(1f) }
    } else {
        val transition = rememberInfiniteTransition(label = "expressive_loading")
        rotationState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    ExpressiveMotion.scaledDuration(2400, speedScale, false),
                    easing = androidx.compose.animation.core.LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "expressive_rotation"
        )
        scalePulseState = transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    ExpressiveMotion.scaledDuration(900, speedScale, false),
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "expressive_pulse"
        )
    }

    val badgePath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val radius = Math.min(this.size.width, this.size.height) / 2f
        val center = this.center

        rotate(rotationState.value, pivot = center) {
            scale(scalePulseState.value, pivot = center) {
                badgePath.rewind()
                val points = 12
                val innerR = radius * 0.72f
                val outerR = radius * 0.95f

                for (i in 0 until points * 2) {
                    val angle = i * Math.PI / points
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = center.x + r * cos(angle).toFloat()
                    val y = center.y + r * sin(angle).toFloat()

                    if (i == 0) badgePath.moveTo(x, y) else badgePath.lineTo(x, y)
                }
                badgePath.close()

                drawPath(badgePath, color = primaryColor)

                drawCircle(
                    color = accentColor,
                    radius = radius * 0.42f,
                    center = center
                )
            }
        }
    }
}

/**
 * Pure, deterministic overscroll math with guaranteed sign consistency and strict clamping.
 * Eliminates the sign-inversion oscillation bug where returning opposite-sign consumed deltas
 * in NestedScrollConnection.onPreScroll doubled scroll momentum and bounced lists up and down.
 */
object RubberBandOverscrollMath {
    data class ConsumeResult(
        val newOffset: Float,
        val consumedDelta: Float
    )

    fun accumulateOverscroll(
        currentOffset: Float,
        delta: Float,
        maxOverscrollPx: Float
    ): Float {
        if (delta == 0f || maxOverscrollPx <= 0f) return currentOffset.coerceIn(-maxOverscrollPx.coerceAtLeast(0f), maxOverscrollPx.coerceAtLeast(0f))
        val safeMax = maxOverscrollPx.coerceAtLeast(1f)
        val clampedCurrent = currentOffset.coerceIn(-safeMax, safeMax)
        val resistance = (1f - (abs(clampedCurrent) / safeMax).coerceIn(0f, 0.92f)) * 0.35f
        return (clampedCurrent + delta * resistance).coerceIn(-safeMax, safeMax)
    }

    /**
     * Relaxes active overscroll when the user drags back in the opposite direction.
     * Always returns [ConsumeResult.consumedDelta] with the SAME sign as [delta] and
     * |consumedDelta| <= |delta|, preventing feedback amplification.
     */
    fun consumeOverscroll(
        currentOffset: Float,
        delta: Float
    ): ConsumeResult {
        if (currentOffset == 0f || delta == 0f || sign(delta) == sign(currentOffset)) {
            return ConsumeResult(newOffset = currentOffset, consumedDelta = 0f)
        }
        val newOffset = if (abs(delta) >= abs(currentOffset)) 0f else currentOffset + delta
        val consumedDelta = newOffset - currentOffset
        return ConsumeResult(newOffset = newOffset, consumedDelta = consumedDelta)
    }
}

/**
 * Custom NestedScrollConnection tracking damped overscroll offset with sign-safe pre-scroll
 * relaxation, fling settlement, and critically damped return-to-zero (zero bounce overshoot).
 */
@Composable
fun rememberRubberBandOverscrollState(
    orientation: Orientation = Orientation.Vertical,
    maxOverscrollPx: Float = 280f
): Pair<NestedScrollConnection, State<Float>> {
    val coroutineScope = rememberCoroutineScope()
    var overscrollOffset by remember { mutableFloatStateOf(0f) }
    val animatableOffset = remember { Animatable(0f) }
    var activeJob by remember { androidx.compose.runtime.mutableStateOf<Job?>(null) }

    val connection = remember(orientation, maxOverscrollPx) {
        object : NestedScrollConnection {
            private fun snapOverscroll(target: Float) {
                activeJob?.cancel()
                overscrollOffset = target
                activeJob = coroutineScope.launch {
                    animatableOffset.snapTo(target)
                }
            }

            private suspend fun settleToRest() {
                activeJob?.cancel()
                activeJob = null
                overscrollOffset = 0f
                if (abs(animatableOffset.value) > 0.5f) {
                    animatableOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                } else if (animatableOffset.value != 0f) {
                    animatableOffset.snapTo(0f)
                }
            }

            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (overscrollOffset != 0f && source == NestedScrollSource.UserInput) {
                    val delta = if (orientation == Orientation.Vertical) available.y else available.x
                    val result = RubberBandOverscrollMath.consumeOverscroll(overscrollOffset, delta)
                    if (result.consumedDelta != 0f) {
                        snapOverscroll(result.newOffset)
                        return if (orientation == Orientation.Vertical) {
                            Offset(0f, result.consumedDelta)
                        } else {
                            Offset(result.consumedDelta, 0f)
                        }
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    val delta = if (orientation == Orientation.Vertical) available.y else available.x
                    if (delta != 0f) {
                        val newOffset = RubberBandOverscrollMath.accumulateOverscroll(
                            currentOffset = overscrollOffset,
                            delta = delta,
                            maxOverscrollPx = maxOverscrollPx
                        )
                        if (newOffset != overscrollOffset) {
                            snapOverscroll(newOffset)
                        }
                        return if (orientation == Orientation.Vertical) Offset(0f, available.y) else Offset(available.x, 0f)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (overscrollOffset != 0f || abs(animatableOffset.value) > 0.5f) {
                    settleToRest()
                    return if (orientation == Orientation.Vertical) {
                        Velocity(0f, available.y)
                    } else {
                        Velocity(available.x, 0f)
                    }
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {
                settleToRest()
                return Velocity.Zero
            }
        }
    }

    return Pair(connection, animatableOffset.asState())
}

@Composable
fun rememberRubberBandNestedScrollConnection(
    orientation: Orientation = Orientation.Vertical,
    maxOverscrollPx: Float = 280f
): Pair<NestedScrollConnection, Float> {
    val (conn, state) = rememberRubberBandOverscrollState(orientation, maxOverscrollPx)
    return Pair(conn, state.value)
}

/**
 * Attaches the nested scroll connection without applying self-translating graphicsLayer
 * offsets onto the pointer-receiving scroll container (which caused coordinate-space bounce loops).
 */
fun Modifier.expressiveRubberBandOverscroll(
    connection: NestedScrollConnection,
    overscrollState: State<Float>,
    orientation: Orientation = Orientation.Vertical
): Modifier = this.nestedScroll(connection)

fun Modifier.expressiveRubberBandOverscroll(
    connection: NestedScrollConnection,
    overscrollAmount: Float,
    orientation: Orientation = Orientation.Vertical
): Modifier = this.nestedScroll(connection)

/**
 * Sleek Tonal Glow Floating Glass Dropdown Menu.
 * Uses the translucent middle-UI shade and blur radius so the dynamic tonal glow background
 * shines through while menu items stand out as elevated buttons.
 */
@Composable
fun LiquidDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    properties: PopupProperties = PopupProperties(focusable = true),
    shape: androidx.compose.ui.graphics.Shape = ContinuousRoundedCornerShape(22.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLight = LocalIsLiquidLightTone.current
    val glassOpacity = LocalLiquidGlassOpacity.current
    val preset = LocalLiquidGlowPreset.current
    val palette = remember(preset) { getMeshGlowPalette(preset) }

    if (isLiquid) {
        val accentColor = palette.primary
        // DropdownMenu lives in a separate Android Popup window that cannot sample live Haze blur,
        // so keep a high-legibility frosted tint that prevents sharp underlying text bleed-through.
        val panelAlpha = (glassOpacity + 0.62f).coerceIn(0.92f, 0.97f)
        val menuBgBrush = if (isLight) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF1F5F9).copy(alpha = panelAlpha),
                    Color(0xFFE2E8F0).copy(alpha = panelAlpha)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF0E1626).copy(alpha = panelAlpha),
                    Color(0xFF162135).copy(alpha = panelAlpha)
                )
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier
                .shadow(
                    elevation = 16.dp,
                    shape = shape,
                    spotColor = accentColor.copy(alpha = 0.28f),
                    ambientColor = Color.Black.copy(alpha = 0.65f)
                )
                .clip(shape)
                .background(menuBgBrush)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.52f),
                            Color.White.copy(alpha = if (isLight) 0.72f else 0.26f),
                            accentColor.copy(alpha = 0.24f)
                        )
                    ),
                    shape = shape
                ),
            offset = offset,
            properties = properties,
            shape = shape,
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = null
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (isLight) Color(0xFF0F172A) else Color.White
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                    content = content
                )
            }
        }
    } else {
        val materialBlur = LocalMaterialBlurEnabled.current
        val materialTintAlpha = LocalMaterialBlurTintAlpha.current.coerceIn(0.20f, 0.90f)
        val specularRim = rememberUnifiedSpecularRim(isLightTone = isLight, strong = false)
        // Popup windows do not inherit Activity Haze blur; keep surface frosted and readable.
        val menuColor = if (materialBlur) {
            themedSettingsCardColor().copy(alpha = (materialTintAlpha + 0.42f).coerceIn(0.92f, 0.97f))
        } else {
            themedSettingsCardColor()
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier.then(
                if (materialBlur) {
                    Modifier.border(width = 1.dp, brush = specularRim, shape = shape)
                } else {
                    Modifier.border(width = 1.dp, color = themedSettingsBorderColor(), shape = shape)
                }
            ),
            offset = offset,
            properties = properties,
            shape = shape,
            containerColor = menuColor,
            tonalElevation = 0.dp,
            shadowElevation = if (materialBlur) 12.dp else 8.dp
        ) {
            Column(
                modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                content = content
            )
        }
    }
}

/**
 * High-legibility, tactile liquid dropdown menu item with contrasting button shade.
 */
@Composable
fun LiquidDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLight = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val itemShape = ContinuousRoundedCornerShape(14.dp)
    val preset = LocalLiquidGlowPreset.current
    val palette = remember(preset) { getMeshGlowPalette(preset) }
    val accentColor = palette.primary

    val itemBgColor = when {
        !isLiquid -> when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isM3BlurActive) 0.88f else 1f)
            isPressed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            else -> Color.Transparent
        }
        isPressed -> accentColor.copy(alpha = 0.24f)
        isSelected -> accentColor.copy(alpha = 0.20f)
        else -> Color.Transparent
    }

    val itemBorder = when {
        isLiquid && isSelected -> BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
        isM3BlurActive && isSelected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f))
        isPureWhite && isSelected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.36f))
        else -> null
    }

    val textColor = when {
        !isLiquid -> if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        isSelected -> accentColor.ensureWcagContrastOver(
            if (isLight) Color(0xFFF1F5F9) else Color(0xFF0E1626),
            ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
        isLight -> Color(0xFF090D16)
        else -> Color(0xFFF8FAFC)
    }

    val menuRefBg = when {
        isLiquid && isLight -> Color(0xFFF1F5F9)
        isLiquid -> Color(0xFF0E1626)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val accessibleAccent = accentColor.ensureWcagContrastOver(menuRefBg, ContrastEngine.WCAG_UI_COMPONENT_AA)

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = itemShape,
        color = itemBgColor,
        border = itemBorder,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (leadingIcon != null) {
                CompositionLocalProvider(
                    LocalContentColor provides if (isLiquid) accessibleAccent else (if (isSelected) MaterialTheme.colorScheme.primary.ensureWcagContrastOver(menuRefBg, ContrastEngine.WCAG_UI_COMPONENT_AA) else MaterialTheme.colorScheme.onSurfaceVariant)
                ) {
                    Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                        leadingIcon()
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(
                    LocalContentColor provides textColor
                ) {
                    text()
                }
            }

            if (trailingIcon != null) {
                CompositionLocalProvider(
                    LocalContentColor provides if (isLiquid) (if (isLight) Color(0xFF334155) else Color(0xFFCBD5E1)) else MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                        trailingIcon()
                    }
                }
            }
        }
    }
}

/**
 * Standard MenuItemColors helper for standard DropdownMenuItem in Tonal Glow.
 */
@Composable
fun liquidMenuItemColors(): MenuItemColors {
    val isLiquid = LocalIsLiquidTheme.current
    val isLight = LocalIsLiquidLightTone.current
    return if (isLiquid) {
        val preset = LocalLiquidGlowPreset.current
        val palette = remember(preset) { getMeshGlowPalette(preset) }
        val refBg = if (isLight) Color(0xFFDBEAFE) else Color(0xFF0F172A)
        MenuDefaults.itemColors(
            textColor = if (isLight) Color(0xFF090D16) else Color(0xFFF8FAFC),
            leadingIconColor = palette.primary.ensureWcagContrastOver(refBg, ContrastEngine.WCAG_UI_COMPONENT_AA),
            trailingIconColor = if (isLight) Color(0xFF334155) else Color(0xFFCBD5E1),
            disabledTextColor = if (isLight) Color(0xFF64748B) else Color(0xFF94A3B8),
            disabledLeadingIconColor = if (isLight) Color(0xFF64748B) else Color(0xFF64748B),
            disabledTrailingIconColor = if (isLight) Color(0xFF64748B) else Color(0xFF64748B)
        )
    } else {
        MenuDefaults.itemColors()
    }
}

/**
 * Gently caps `LocalDensity.fontScale` for compact persistent chrome (floating bottom docks,
 * top toolbars, mode switcher capsules) so large accessibility or user UI text scales never
 * bloat fixed chrome and crush or hide adjacent content / document canvas.
 * Readable body content, lists, cards, and settings stay fully un-clamped.
 */
@Composable
fun ProvideClampedFontScale(
    maxScale: Float = 1.25f,
    content: @Composable () -> Unit
) {
    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
    val clampedScale = currentDensity.fontScale.coerceAtMost(maxScale)
    if (clampedScale == currentDensity.fontScale) {
        content()
    } else {
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                density = currentDensity.density,
                fontScale = clampedScale
            ),
            content = content
        )
    }
}

/**
 * Shared specular rim brush for dialogs, bottom sheets, and elevated panels so
 * Material 3 Expressive and Liquid Glass carry identical edge finish in every corner of the app.
 */
@Composable
fun rememberUnifiedSpecularRim(
    isLightTone: Boolean = LocalIsLiquidLightTone.current,
    strong: Boolean = false
): Brush {
    val primaryColor = MaterialTheme.colorScheme.primary
    return remember(isLightTone, strong, primaryColor) {
        if (isLightTone) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (strong) 0.94f else 0.78f),
                    Color.White.copy(alpha = 0.28f),
                    primaryColor.copy(alpha = if (strong) 0.34f else 0.18f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (strong) 0.72f else 0.50f),
                    Color.White.copy(alpha = if (strong) 0.18f else 0.12f),
                    Color.White.copy(alpha = if (strong) 0.44f else 0.28f)
                )
            )
        }
    }
}

/**
 * Applies Android 12+ / Android 16 & 17 cross-window behind-dialog blur safely when enabled.
 */
fun applyAndroid16DialogWindowBlur(
    window: Window?,
    enabled: Boolean,
    blurRadiusPx: Int = 36
) {
    if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    runCatching {
        val wm = window.windowManager
        val systemAllowsBlur = wm?.isCrossWindowBlurEnabled == true
        if (enabled && systemAllowsBlur) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = blurRadiusPx
            }
            window.setBackgroundBlurRadius(blurRadiusPx)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = 0
            }
            window.setBackgroundBlurRadius(0)
        }
    }
}

/**
 * Android 16 / 17 Real-Time Backdrop Blur Modifier powered by Haze 2.2.0.
 * Automatically captures live background + scrollable content via [hazeState], applies
 * smooth Gaussian blur + subtle anti-banding noise frost, and cleanly bypasses when App Blur is OFF.
 */
@Composable
fun Modifier.android16BackdropBlur(
    cornerRadius: Dp = 24.dp,
    shape: Shape = ContinuousRoundedCornerShape(cornerRadius),
    useBackgroundOnly: Boolean = false,
    hazeState: HazeState? = if (useBackgroundOnly) LocalBackgroundHazeState.current else (LocalBackdropHazeState.current ?: LocalBackgroundHazeState.current),
    blurRadius: Dp? = null,
    tintColor: Color = Color.Transparent,
    fallbackColor: Color = themedCardContainerColor(),
    noiseFactor: Float = 0f,
    isButton: Boolean = false
): Modifier {
    val isLiquid = LocalIsLiquidTheme.current
    val isBlurActive = isLiquid || LocalMaterialBlurEnabled.current
    if (!isBlurActive || hazeState == null) return this

    val windowBlurReady = LocalWindowBlurReady.current
    val disableHeavyShaders = LocalDisableHeavyShaders.current
    if (!windowBlurReady || disableHeavyShaders) {
        val fastSurfaceColor = if (tintColor != Color.Transparent) {
            tintColor.copy(alpha = (tintColor.alpha + 0.14f).coerceAtMost(0.90f))
        } else {
            fallbackColor
        }
        return this
            .clip(shape)
            .background(fastSurfaceColor)
    }

    val liveLiquidBlur = LocalLiquidBlurRadius.current
    val liveMaterialBlur = LocalMaterialBlurRadius.current.coerceIn(8f, 48f)
    val resolvedBlurDp = if (isLiquid) {
        blurRadius?.coerceAtMost(28.dp) ?: run {
            val baseDp = ((liveLiquidBlur / 75f) * 26f).coerceIn(10f, 28f)
            (if (isButton) baseDp * 1.12f else baseDp).coerceAtMost(28f).dp
        }
    } else {
        if (blurRadius != null) {
            val scale = (liveMaterialBlur / 28f).coerceIn(0.28f, 1.50f)
            (blurRadius.value * scale).coerceIn(6f, 28f).dp
        } else {
            (if (isButton) (liveMaterialBlur * 0.85f).coerceIn(6f, 26f) else liveMaterialBlur.coerceAtMost(28f)).dp
        }
    }

    val blurStyle = remember(resolvedBlurDp, tintColor, fallbackColor, noiseFactor) {
        HazeBlurStyle {
            blurEnabled(true)
            backgroundColor(Color.Transparent)
            blurRadius(resolvedBlurDp)
            noiseFactor(noiseFactor)
            if (tintColor != Color.Transparent) {
                colorEffects(listOf(HazeColorEffect.tint(tintColor)))
            } else {
                colorEffects(emptyList())
            }
            fallbackColorEffect(HazeColorEffect.tint(fallbackColor))
        }
    }

    return this
        .clip(shape)
        .hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = blurStyle,
            performanceMode = HazePerformanceMode.Default
        )
}

/**
 * Android 16 / 17 Material 3 Expressive real-time translucent tonal blur layer for bars, dialogs, and cards.
 * Uses Haze 2.2.0 live backdrop sampling when a [hazeState] is present in the window,
 * plus a subtle specular frost sheen; disabled cleanly when Material Blur is turned off.
 */
@Composable
fun Material3ExpressiveBlurBackdrop(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    baseColor: Color = themedDialogContainerColor(),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    useBackgroundOnly: Boolean = false,
    hazeState: HazeState? = if (useBackgroundOnly) LocalBackgroundHazeState.current else (LocalBackdropHazeState.current ?: LocalBackgroundHazeState.current),
    blurRadius: Dp = 26.dp
) {
    val isLiquid = LocalIsLiquidTheme.current
    val blurEnabled = LocalMaterialBlurEnabled.current
    if (isLiquid || !blurEnabled) return

    val shape = ContinuousRoundedCornerShape(cornerRadius)
    val isDark = MaterialTheme.colorScheme.background.luminance() <= 0.5f
    val materialTintAlpha = LocalMaterialBlurTintAlpha.current.coerceIn(0.20f, 0.90f)

    Box(
        modifier = modifier
            .android16BackdropBlur(
                cornerRadius = cornerRadius,
                shape = shape,
                useBackgroundOnly = useBackgroundOnly,
                hazeState = hazeState,
                blurRadius = blurRadius.coerceAtMost(26.dp),
                tintColor = if (isDark) Color(0xFF1F2631).copy(alpha = 0.08f) else accentColor.copy(alpha = 0.04f),
                fallbackColor = baseColor.copy(alpha = (materialTintAlpha + 0.04f).coerceIn(0.24f, 0.90f)),
                noiseFactor = 0f
            )
            .drawBehind {
                // Subtle top-down Android 16 specular frost sheen over the blurred backdrop
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.09f else 0.24f),
                            accentColor.copy(alpha = if (isDark) 0.03f else 0.04f),
                            Color.Transparent
                        )
                    )
                )
            }
    )
}

/**
 * Unified modal / dialog / sheet backdrop container that applies:
 * - Liquid Glass: real-time Haze backdrop blur + frosted translucent backdrop (`liquidFrostedPanel`) + diagonal specular rim
 * - Pure White / Material 3 Expressive: Android 16/17 real-time Haze blur when inline (or window behind-blur in Dialog) + tonal frost
 */
@Composable
fun ExpressiveModalSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    tonalElevation: Dp = 6.dp,
    shadowElevation: Dp = 10.dp,
    strongRim: Boolean = true,
    useBackgroundOnly: Boolean = false,
    content: @Composable () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val materialTintAlpha = LocalMaterialBlurTintAlpha.current.coerceIn(0.20f, 0.90f)
    val isM3BlurActive = !isLiquid && materialBlurEnabled
    val isDark = MaterialTheme.colorScheme.background.luminance() <= 0.5f
    val colorful = LocalThemeColorfulPalette.current
    val shape = ContinuousRoundedCornerShape(cornerRadius)
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = strongRim)
    val modalHazeState = if (useBackgroundOnly) {
        LocalBackgroundHazeState.current
    } else {
        LocalBackdropHazeState.current ?: LocalBackgroundHazeState.current
    }
    val hasInlineHaze = modalHazeState != null

    val containerBg = when {
        isLiquid -> if (hasInlineHaze) {
            if (isLightTone) Color(0xFFF8FAFC).copy(alpha = 0.50f) else Color(0xFF0E1525).copy(alpha = 0.44f)
        } else {
            if (isLightTone) Color(0xFFF1F5F9).copy(alpha = 0.72f) else Color(0xFF0A1120).copy(alpha = 0.68f)
        }
        isPureWhite -> Color.White.copy(
            alpha = if (isM3BlurActive) (if (hasInlineHaze) (materialTintAlpha - 0.04f).coerceIn(0.20f, 0.90f) else (materialTintAlpha + 0.16f).coerceIn(0.42f, 0.94f)) else 1f
        )
        isM3BlurActive -> {
            val tintBase = themedDialogContainerColor()
            val resolvedAlpha = if (hasInlineHaze) {
                (materialTintAlpha - 0.10f).coerceIn(0.18f, 0.88f)
            } else {
                (materialTintAlpha + 0.14f).coerceIn(0.38f, 0.92f)
            }
            if (isDark) {
                lerp(tintBase, Color(0xFF212834), 0.58f).copy(alpha = resolvedAlpha)
            } else {
                lerp(tintBase, Color.White, 0.28f).copy(alpha = (resolvedAlpha + 0.04f).coerceIn(0.22f, 0.92f))
            }
        }
        else -> themedDialogContainerColor()
    }
    val contentCol = when {
        isLiquid -> if (isLightTone) Color(0xFF0F172A) else Color(0xFFF8FAFC)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderStroke = when {
        isLiquid -> BorderStroke(1.2.dp, specularRim)
        isM3BlurActive -> BorderStroke(1.dp, specularRim)
        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    }

    Box(modifier = modifier) {
        if (isLiquid) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .liquidFrostedPanel(
                        cornerRadius = cornerRadius,
                        borderAlpha = 0.42f,
                        isButton = false,
                        useBackgroundOnly = useBackgroundOnly,
                        hazeState = modalHazeState
                    )
            )
        } else if (isM3BlurActive) {
            Material3ExpressiveBlurBackdrop(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f),
                cornerRadius = cornerRadius,
                baseColor = themedDialogContainerColor(),
                accentColor = colorful.primary,
                useBackgroundOnly = useBackgroundOnly,
                hazeState = modalHazeState,
                blurRadius = 30.dp
            )
        }
        Surface(
            shape = shape,
            color = containerBg,
            contentColor = contentCol,
            tonalElevation = if (isLiquid || isPureWhite || isM3BlurActive) 0.dp else tonalElevation,
            shadowElevation = if (isLiquid || hasInlineHaze) 0.dp else shadowElevation,
            border = borderStroke,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
        ) {
            content()
        }
    }
}

/**
 * Unified Material 3 Expressive & Liquid Glass AlertDialog replacement.
 * Automatically renders inside [LocalStudioOverlayHost] when available so the previous
 * screen/studio blurs live behind the alert card, falling back cleanly to Dialog if detached.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpressiveAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    cornerRadius: Dp = 28.dp
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isLightBars = LocalIsLightSystemBars.current
    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val overlayHost = LocalStudioOverlayHost.current
    val titleColor = if (isLiquid) (if (isLightTone) Color(0xFF090D16) else Color(0xFFF8FAFC)) else MaterialTheme.colorScheme.onSurface
    val bodyColor = if (isLiquid) (if (isLightTone) Color(0xFF1E293B) else Color(0xFFE2E8F0)) else MaterialTheme.colorScheme.onSurfaceVariant

    val alertBody: @Composable (
        motion: ExpressiveDialogMotionController,
        backState: PredictiveBackState
    ) -> Unit = { motion, backState ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            val metrics = computeStudioAdaptiveMetrics(maxWidth, maxHeight)
            val maxDialogH = (maxHeight * metrics.dialogMaxHeightFraction).coerceAtLeast(220.dp)
            val maxDialogW = if (metrics.isLandscape) metrics.dialogMaxWidth.coerceAtMost(560.dp) else 460.dp
            val hPad = if (metrics.isCompactHeight) 18.dp else 22.dp
            val vPad = if (metrics.isCompactHeight) 14.dp else 18.dp

            ExpressiveModalSurface(
                cornerRadius = if (metrics.isCompactHeight) 22.dp else cornerRadius,
                strongRim = true,
                modifier = modifier
                    .fillMaxWidth(if (metrics.isLandscape) 0.86f else 0.92f)
                    .widthIn(min = 280.dp, max = maxDialogW)
                    .heightIn(max = maxDialogH)
                    .expressiveDialogMotion(motion)
                    .predictiveBackTransform(backState, clipCorners = false)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 8.dp else 12.dp)
                ) {
                    if (icon != null || title != null) {
                        if (metrics.isCompactHeight && icon != null && title != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                                    icon()
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    CompositionLocalProvider(
                                        LocalContentColor provides titleColor,
                                        LocalTextStyle provides MaterialTheme.typography.titleLarge
                                    ) {
                                        title()
                                    }
                                }
                            }
                        } else {
                            if (icon != null) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                                        icon()
                                    }
                                }
                            }
                            if (title != null) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = if (icon != null) Alignment.Center else Alignment.CenterStart
                                ) {
                                    CompositionLocalProvider(
                                        LocalContentColor provides titleColor,
                                        LocalTextStyle provides MaterialTheme.typography.headlineSmall
                                    ) {
                                        title()
                                    }
                                }
                            }
                        }
                    }
                    if (text != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                        ) {
                            CompositionLocalProvider(
                                LocalContentColor provides bodyColor,
                                LocalTextStyle provides MaterialTheme.typography.bodyMedium
                            ) {
                                text()
                            }
                        }
                    }
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (dismissButton != null) {
                            dismissButton()
                        }
                        confirmButton()
                    }
                }
            }
        }
    }

    if (overlayHost != null) {
        val token = remember { Any() }
        val entry = remember(token) {
            StudioOverlayEntry(
                token = token,
                isFullScreen = false,
                onDismissRequest = onDismissRequest,
                content = { _, _, _ -> }
            )
        }
        androidx.compose.runtime.SideEffect {
            entry.isFullScreenState = false
            entry.onDismissRequestState = onDismissRequest
            entry.contentState = { dismissAnimated, slotMotion, slotBackState ->
                val backdropInteraction = remember { MutableInteractionSource() }
                val cardInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                        .clickable(
                            interactionSource = backdropInteraction,
                            indication = null,
                            onClick = { dismissAnimated() }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier.clickable(
                            interactionSource = cardInteraction,
                            indication = null,
                            onClick = {}
                        )
                    ) {
                        alertBody(slotMotion, slotBackState)
                    }
                }
            }
        }
        DisposableEffect(overlayHost, entry) {
            overlayHost.register(entry)
            onDispose { overlayHost.unregister(token) }
        }
        return
    }

    val dialogController = rememberExpressiveDialogController()
    val predictiveBackState = rememberPredictiveBackState()
    Dialog(
        onDismissRequest = { dialogController.dismiss(onDismissRequest) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val dialogView = LocalView.current
        val blurPx = LocalMaterialBlurRadius.current.toInt().coerceIn(12, 48)
        androidx.compose.runtime.SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            applyAndroid16DialogWindowBlur(
                window = dialogWindow,
                enabled = isLiquid || materialBlurEnabled,
                blurRadiusPx = blurPx
            )
            if (dialogWindow != null) {
                runCatching {
                    val controller = WindowCompat.getInsetsController(dialogWindow, dialogView)
                    controller.isAppearanceLightStatusBars = isLightBars
                    controller.isAppearanceLightNavigationBars = isLightBars
                }
            }
        }
        SafePredictiveBackHandler(
            enabled = true,
            state = predictiveBackState
        ) {
            dialogController.dismiss(onDismissRequest)
        }
        alertBody(dialogController, predictiveBackState)
    }
}



