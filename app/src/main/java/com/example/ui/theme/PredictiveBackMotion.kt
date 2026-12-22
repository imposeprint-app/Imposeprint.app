package com.example.ui.theme

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * Holds real-time progress, swipe edge, vertical touch delta, and spring-animated cancel state
 * for Android Predictive Back gestures (Android 13+/14+/15+/16+).
 */
@Stable
class PredictiveBackState {
    var progress: Float by mutableFloatStateOf(0f)
        private set

    var swipeEdge: Int by mutableIntStateOf(BackEventCompat.EDGE_LEFT)
        private set

    var touchYDeltaPx: Float by mutableFloatStateOf(0f)
        private set

    var isCommitted: Boolean by mutableStateOf(false)
        private set

    private var hasInitialTouchY: Boolean = false
    private var initialTouchY: Float = 0f

    private val animatedVisualProgress = Animatable(0f)

    /**
     * Visual progress used by rendering modifiers: tracks live finger progress 1:1 during swipe
     * and smoothly springs back to 0f when the user cancels a back gesture.
     */
    val visualProgress: Float
        get() = if (progress > 0.001f || isCommitted) progress else animatedVisualProgress.value

    val isActive: Boolean
        get() = visualProgress > 0.001f

    fun update(rawProgress: Float, edge: Int) {
        isCommitted = false
        val clamped = rawProgress.coerceIn(0f, 1f)
        progress = clamped
        swipeEdge = edge
    }

    suspend fun updateLive(rawProgress: Float, edge: Int, touchY: Float) {
        isCommitted = false
        if (!hasInitialTouchY) {
            initialTouchY = touchY
            hasInitialTouchY = true
        }
        val clamped = rawProgress.coerceIn(0f, 1f)
        progress = clamped
        swipeEdge = edge
        touchYDeltaPx = touchY - initialTouchY
        animatedVisualProgress.snapTo(clamped)
    }

    /**
     * Freezes the current peeled/shrunk pose when the user commits the back gesture so the
     * exiting surface never snaps back to 100% scale for 1-2 frames before dismissing.
     */
    fun markCommitted() {
        isCommitted = true
        if (progress < 0.12f) {
            progress = 0.12f
        }
    }

    /**
     * Smoothly springs the surface back to its edge-to-edge resting pose after a cancelled swipe.
     */
    suspend fun animateCancelToZero() {
        val start = progress.coerceAtLeast(animatedVisualProgress.value)
        isCommitted = false
        progress = 0f
        hasInitialTouchY = false
        touchYDeltaPx = 0f
        if (start > 0.001f) {
            animatedVisualProgress.snapTo(start)
            animatedVisualProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = 680f
                )
            )
        } else {
            animatedVisualProgress.snapTo(0f)
        }
    }

    fun reset() {
        isCommitted = false
        progress = 0f
        hasInitialTouchY = false
        initialTouchY = 0f
        touchYDeltaPx = 0f
    }
}

@Composable
fun rememberPredictiveBackState(): PredictiveBackState = remember { PredictiveBackState() }

/**
 * Pure, testable motion math following Android Material 3 Predictive Back specifications.
 */
object PredictiveBackMath {
    /**
     * Material 3 STANDARD_DECELERATE cubic ease-out curve so initial edge swipe responds immediately
     * and decelerates smoothly toward the 90% preview limit.
     */
    fun easeProgress(rawProgress: Float): Float {
        val p = rawProgress.coerceIn(0f, 1f)
        val inv = 1f - p
        return 1f - (inv * inv * inv)
    }

    /** Smoothly scales surface from 1.0f down to 0.90f (or 0.96f in reduced motion). */
    fun computeScale(progress: Float, reducedMotion: Boolean = false): Float {
        val p = progress.coerceIn(0f, 1f)
        val delta = if (reducedMotion) 0.04f else 0.10f
        return 1f - (delta * p)
    }

    /** Shifts surface subtly away from the swiped edge (left edge -> right shift, right edge -> left shift). */
    fun computeTranslationXDp(progress: Float, swipeEdge: Int, reducedMotion: Boolean = false): Float {
        if (reducedMotion) return 0f
        val p = progress.coerceIn(0f, 1f)
        val direction = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
        return direction * 26f * p
    }

    /**
     * Subtle vertical tracking per Android Predictive Back spec (Figure 3):
     * gently follows the user's thumb vertically with deceleration while preserving safe margins.
     */
    fun computeTranslationYDp(
        touchYDeltaFraction: Float,
        progress: Float,
        reducedMotion: Boolean = false
    ): Float {
        if (reducedMotion) return 0f
        val p = progress.coerceIn(0f, 1f)
        val clampedFraction = touchYDeltaFraction.coerceIn(-1f, 1f)
        val easedY = easeProgress(abs(clampedFraction)) * sign(clampedFraction)
        return easedY * 18f * p
    }

    /**
     * Opposite-edge horizontal transform pivot so the surface peels away naturally from the edge
     * the user is swiping from.
     */
    fun computeTransformOriginX(swipeEdge: Int): Float {
        return if (swipeEdge == BackEventCompat.EDGE_RIGHT) 0.22f else 0.78f
    }

    /** Smooth corner rounding while shrinking a full-screen surface during predictive back. */
    fun computeCornerRadiusDp(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        if (p <= 0.001f) return 0f
        // Ramp smoothly early so even small back pulls or returns never show sharp 90° edges
        return (32f * easeProgress((p * 1.35f).coerceIn(0f, 1f))).coerceIn(0f, 32f)
    }

    /** Computes matching rounded corner radius when a full-screen surface scales during open/dismiss. */
    fun computeScaleCornerRadiusDp(scale: Float): Float {
        val shrinkFraction = ((1f - scale.coerceIn(0.85f, 1f)) / 0.10f).coerceIn(0f, 1f)
        return computeCornerRadiusDp(shrinkFraction)
    }

    /** Gentle opacity feedback during predictive back without making content unreadable. */
    fun computeAlpha(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return (1f - 0.06f * p).coerceIn(0.88f, 1f)
    }

    /**
     * Scrim alpha multiplier for full-screen dialogs so the underlying workspace gradually peeks
     * through as the user pulls back.
     */
    fun computeScrimAlphaMultiplier(progress: Float): Float {
        val eased = easeProgress(progress)
        return (1f - 0.55f * eased).coerceIn(0.45f, 1f)
    }
}

/**
 * Crash-safe wrapper around Jetpack's [PredictiveBackHandler].
 * - Drives live seekable progress with vertical touch tracking on Android 13+/14+/15+/16+.
 * - Smoothly springs visual progress back to 0f on cancel (never snaps abruptly) and always rethrows
 *   [CancellationException] so AndroidX completes cancellation cleanly.
 * - Preserves the final peeled/shrunk pose on commit so dismissing surfaces never flash back to 100%,
 *   while auto-recovering smoothly if [onBackCommitted] keeps the composable mounted (e.g. stepping
 *   back an internal tab).
 */
@Composable
fun SafePredictiveBackHandler(
    enabled: Boolean = true,
    state: PredictiveBackState = rememberPredictiveBackState(),
    onBackCommitted: () -> Unit
) {
    val latestOnBackCommitted by rememberUpdatedState(onBackCommitted)
    val cancelScope = rememberCoroutineScope()

    LaunchedEffect(enabled, state) {
        if (!enabled && state.isActive) {
            state.animateCancelToZero()
        }
    }

    PredictiveBackHandler(enabled = enabled) { progressFlow: Flow<BackEventCompat> ->
        try {
            progressFlow.collect { backEvent ->
                state.updateLive(
                    rawProgress = backEvent.progress,
                    edge = backEvent.swipeEdge,
                    touchY = backEvent.touchY
                )
            }
            // Gesture committed: keep shrunk pose while dismissing so there is zero snap-back flash.
            state.markCommitted()
            runCatching { latestOnBackCommitted() }
            // If this composable stays mounted (e.g. internal step-back), smoothly spring back to 0f.
            cancelScope.launch {
                delay(110L)
                if (state.isCommitted) {
                    state.animateCancelToZero()
                }
            }
        } catch (e: CancellationException) {
            // User cancelled the swipe: smoothly spring back to full size in sibling scope, then rethrow.
            cancelScope.launch {
                state.animateCancelToZero()
            }
            throw e
        } catch (_: Throwable) {
            cancelScope.launch {
                state.animateCancelToZero()
            }
        }
    }
}

/**
 * Applies hardware-accelerated decelerated scale, edge-aware pivot, directional X/Y translation,
 * elevation shadow, and optional rounded corner clipping driven by a live [PredictiveBackState].
 */
@Composable
fun Modifier.predictiveBackTransform(
    state: PredictiveBackState,
    clipCorners: Boolean = true
): Modifier {
    val reducedMotion = rememberIsReducedMotionEnabled()
    return this.graphicsLayer {
        val rawP = state.visualProgress
        if (rawP > 0.001f) {
            val p = PredictiveBackMath.easeProgress(rawP)
            val scale = PredictiveBackMath.computeScale(p, reducedMotion = reducedMotion)
            val translateXDp = PredictiveBackMath.computeTranslationXDp(
                progress = p,
                swipeEdge = state.swipeEdge,
                reducedMotion = reducedMotion
            )
            val heightPx = size.height.coerceAtLeast(1f)
            val touchYFraction = (state.touchYDeltaPx / (heightPx * 0.45f)).coerceIn(-1f, 1f)
            val translateYDp = PredictiveBackMath.computeTranslationYDp(
                touchYDeltaFraction = touchYFraction,
                progress = p,
                reducedMotion = reducedMotion
            )
            transformOrigin = TransformOrigin(
                pivotFractionX = PredictiveBackMath.computeTransformOriginX(state.swipeEdge),
                pivotFractionY = 0.5f
            )
            scaleX = scale
            scaleY = scale
            translationX = translateXDp.dp.toPx()
            translationY = translateYDp.dp.toPx()
            alpha = PredictiveBackMath.computeAlpha(p)
            if (clipCorners) {
                val radiusDp = PredictiveBackMath.computeCornerRadiusDp(p)
                if (radiusDp > 0.25f) {
                    shape = RoundedCornerShape(radiusDp.dp)
                    shadowElevation = (16.dp * p).toPx()
                    clip = true
                }
            }
        }
    }
}

/**
 * Permanently mounted, draw-phase continuous rounded corner clipper designed to stay smooth across
 * both blur-off mode and hardware-accelerated Haze 2.2.0 blur layers.
 *
 * Uses [ContinuousRoundedCornerShape] so outline clipping, shadows, and the anti-aliased offscreen
 * [clipPath] mask all follow the exact same continuous squircle curve without tearing down child
 * Haze layers mid-gesture.
 */
@Composable
fun Modifier.liveRoundedCornerClip(
    cornerDpProvider: () -> Float
): Modifier {
    val cachedPath = remember { Path() }
    val shapeCache = remember {
        object {
            var lastQuantizedDp: Float = -1f
            var lastShape: Shape = ContinuousRoundedCornerShape(0.dp)
            fun get(dpValue: Float): Shape {
                val quantized = (dpValue * 2f).toInt() / 2f
                if (quantized != lastQuantizedDp) {
                    lastQuantizedDp = quantized
                    lastShape = ContinuousRoundedCornerShape(quantized.dp)
                }
                return lastShape
            }
        }
    }
    return this
        .graphicsLayer {
            val rDp = cornerDpProvider().coerceAtLeast(0f)
            if (rDp > 0.25f) {
                shape = shapeCache.get(rDp)
                clip = true
                compositingStrategy = CompositingStrategy.Offscreen
            } else {
                clip = false
                compositingStrategy = CompositingStrategy.Auto
            }
        }
        .drawWithContent {
            val rDp = cornerDpProvider().coerceAtLeast(0f)
            if (rDp > 0.25f) {
                val clampedDp = (rDp.dp.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)).toDp().value
                val activeShape = shapeCache.get(clampedDp)
                when (val outline = activeShape.createOutline(size, layoutDirection, this)) {
                    is Outline.Generic -> {
                        clipPath(outline.path) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    is Outline.Rounded -> {
                        cachedPath.reset()
                        cachedPath.addRoundRect(outline.roundRect)
                        clipPath(cachedPath) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    is Outline.Rectangle -> {
                        this@drawWithContent.drawContent()
                    }
                }
            } else {
                this@drawWithContent.drawContent()
            }
        }
}
