package com.example.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.model.ExpressiveMorphConfig
import com.example.model.ExpressiveMorphUiSection
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Material 3 Expressive rounded-polygon shape vocabulary.
 * 16 distinct, smooth rounded-corner geometric & organic forms for persistent click-to-morph UI.
 */
enum class ExpressivePolygonShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded Square"),
    SOFT_TRIANGLE("Soft Triangle"),
    DIAMOND("Diamond"),
    PENTAGON("Pentagon"),
    HEXAGON("Hexagon"),
    HEPTAGON("Heptagon"),
    OCTAGON("Octagon"),
    STAR_4("4-Point Sparkle"),
    STAR_5("5-Point Star"),
    STAR_6("6-Point Star"),
    STAR_8("Starburst Cookie"),
    FLOWER_12("Soft Flower"),
    PEBBLE_ARCH("Soft Pebble"),
    ROUNDED_RECTANGLE("Rounded Pill");

    companion object {
        /** Full 16-shape rounded-corner pool for compact/icon buttons & badges. */
        val TOUCH_CYCLE: List<ExpressivePolygonShape> = entries.toList()

        /** Expressive wide-friendly rounded-corner pool for chips, tabs & expanded buttons. */
        val WIDE_CHIP_CYCLE: List<ExpressivePolygonShape> = listOf(
            CIRCLE,
            SQUIRCLE,
            ROUNDED_SQUARE,
            ROUNDED_RECTANGLE,
            HEXAGON,
            OCTAGON,
            PENTAGON,
            DIAMOND,
            STAR_4,
            STAR_5,
            STAR_6,
            STAR_8,
            FLOWER_12,
            PEBBLE_ARCH,
            SOFT_TRIANGLE,
            HEPTAGON
        )
    }
}

/**
 * App-wide CompositionLocal carrying the user's dynamic shape morphing policy:
 * global on/off stop switch, blocked UI sections, and blocked individual buttons.
 */
val LocalExpressiveMorphPolicy = compositionLocalOf { ExpressiveMorphConfig.DEFAULT }

/**
 * Persistent per-button randomized cyclic shape state.
 * Every UI element starts cleanly in its [restShape] (`hasInteracted == false`) and ONLY morphs
 * into an expressive rounded polygon once the user actually interacts with THAT specific element.
 * Once interacted with, it stays in its newly morphed shape until the next time the user clicks it
 * (or resets/blocks it).
 */
@Stable
class ExpressiveButtonMorphState(
    val cycle: List<ExpressivePolygonShape>,
    val restShape: ExpressivePolygonShape = ExpressivePolygonShape.CIRCLE
) {
    private val safeCycle: List<ExpressivePolygonShape> =
        if (cycle.isEmpty()) ExpressivePolygonShape.TOUCH_CYCLE else cycle

    var hasInteracted by mutableStateOf(false)
        private set

    var currentIndex by mutableIntStateOf(-1)
        private set

    var previousShape by mutableStateOf(restShape)
        private set

    var currentShape by mutableStateOf(restShape)
        private set

    var transitionTick by mutableIntStateOf(0)
        private set

    /**
     * Advances to the next shape in this button's shuffled cyclic order and persists it.
     * On the very first click, skips [restShape] if it happens to sit at index 0 so the first
     * interaction always delivers a clear, visible expressive morph.
     */
    fun advanceToNextShape() {
        val nextIdx = if (!hasInteracted || currentIndex < 0) {
            if (safeCycle.size > 1 && safeCycle[0] == restShape) 1 else 0
        } else {
            (currentIndex + 1) % safeCycle.size
        }
        hasInteracted = true
        previousShape = currentShape
        currentIndex = nextIdx
        currentShape = safeCycle[nextIdx]
        transitionTick++
    }

    /**
     * Returns this element cleanly back to its uninteracted [restShape].
     */
    fun resetToRest() {
        hasInteracted = false
        currentIndex = -1
        previousShape = restShape
        currentShape = restShape
        transitionTick = 0
    }
}

/**
 * App-session registry ensuring every UI control keeps its own independent randomized cyclic
 * shape sequence, starts untouched in its resting shape, and retains its current morphed shape
 * after interaction across recompositions and layout edits.
 */
object ExpressiveShapeCycleRegistry {
    private val sessionEntropy: Long = Random.nextLong()
    private val states = mutableStateMapOf<String, ExpressiveButtonMorphState>()

    /**
     * Generates a shuffled cyclic permutation unique to [elementKey] and [seedSalt].
     * Pure & testable for verifying distinctness and full-cycle coverage.
     */
    fun buildShuffledCycle(
        elementKey: String,
        pool: List<ExpressivePolygonShape> = ExpressivePolygonShape.TOUCH_CYCLE,
        seedSalt: Long = sessionEntropy
    ): List<ExpressivePolygonShape> {
        val source = if (pool.isEmpty()) ExpressivePolygonShape.TOUCH_CYCLE else pool.distinct()
        val mixedSeed = seedSalt xor (elementKey.hashCode().toLong() * 0x9E3779B97F4A7C15UL.toLong())
        val rng = Random(mixedSeed)
        val list = source.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
        return list
    }

    fun getOrCreate(
        elementKey: String,
        pool: List<ExpressivePolygonShape> = ExpressivePolygonShape.TOUCH_CYCLE,
        restShape: ExpressivePolygonShape = ExpressivePolygonShape.CIRCLE
    ): ExpressiveButtonMorphState {
        return states.getOrPut(elementKey) {
            val shuffled = buildShuffledCycle(elementKey = elementKey, pool = pool)
            ExpressiveButtonMorphState(cycle = shuffled, restShape = restShape)
        }
    }

    fun resetAllToRest() {
        states.values.forEach { it.resetToRest() }
    }

    fun getInteractedKeys(): Set<String> =
        states.entries.filter { it.value.hasInteracted }.map { it.key }.toSet()

    fun clearAll() {
        states.clear()
    }
}

/**
 * Pure polar-coordinate rounded-polygon math for seamless topological morphing between any two
 * [ExpressivePolygonShape] values with smooth rounded corners.
 */
object ExpressivePolygonMath {
    private const val TWO_PI = (2.0 * PI).toFloat()

    /**
     * Evaluates the normalized radial distance `r(angleRad)` in `[0.55f..1.0f]` for a given
     * [shape] at polar angle [angleRad]. Every vertex is smoothly softened so all corners are rounded.
     */
    fun normalizedRadius(shape: ExpressivePolygonShape, angleRad: Float): Float {
        return when (shape) {
            ExpressivePolygonShape.CIRCLE -> 0.95f

            ExpressivePolygonShape.SQUIRCLE -> {
                // Soft Apple/M3 squircle (gentle rounded cushion)
                superellipseRadius(angleRad, exponent = 3.2f, scale = 0.96f)
            }

            ExpressivePolygonShape.ROUNDED_SQUARE -> {
                // Crisp square with smooth rounded corners
                superellipseRadius(angleRad, exponent = 5.0f, scale = 0.96f)
            }

            ExpressivePolygonShape.SOFT_TRIANGLE -> {
                // Smoothly rounded equilateral triangle pointing upward (-PI/2)
                roundedRegularPolygonRadius(angleRad + (PI / 2.0).toFloat(), sides = 3, roundness = 0.42f)
            }

            ExpressivePolygonShape.DIAMOND -> {
                // Rotated 45° rounded diamond
                superellipseRadius(angleRad + (PI / 4.0).toFloat(), exponent = 2.5f, scale = 0.98f)
            }

            ExpressivePolygonShape.PENTAGON -> {
                // Smoothly rounded regular 5-gon pointing upright
                roundedRegularPolygonRadius(angleRad + (PI / 2.0).toFloat(), sides = 5, roundness = 0.30f)
            }

            ExpressivePolygonShape.HEXAGON -> {
                // Smoothly rounded regular 6-gon
                roundedRegularPolygonRadius(angleRad + (PI / 2.0).toFloat(), sides = 6, roundness = 0.26f)
            }

            ExpressivePolygonShape.HEPTAGON -> {
                // Smoothly rounded regular 7-gon
                roundedRegularPolygonRadius(angleRad + (PI / 2.0).toFloat(), sides = 7, roundness = 0.25f)
            }

            ExpressivePolygonShape.OCTAGON -> {
                // Smoothly rounded regular 8-gon
                roundedRegularPolygonRadius(angleRad + (PI / 8.0).toFloat(), sides = 8, roundness = 0.22f)
            }

            ExpressivePolygonShape.STAR_4 -> {
                // Expressive 4-point rounded sparkle star
                val wave = cos(4f * angleRad)
                0.83f + 0.15f * wave
            }

            ExpressivePolygonShape.STAR_5 -> {
                // Expressive 5-point rounded star (soft inner valleys + rounded tips)
                val shifted = angleRad + (PI / 2.0).toFloat()
                val wave = cos(5f * shifted)
                0.85f + 0.135f * wave
            }

            ExpressivePolygonShape.STAR_6 -> {
                // Expressive 6-point rounded star
                val wave = cos(6f * angleRad)
                0.87f + 0.115f * wave
            }

            ExpressivePolygonShape.STAR_8 -> {
                // M3 Expressive 8-petal scalloped cookie / starburst
                val wave = cos(8f * angleRad)
                0.89f + 0.095f * wave
            }

            ExpressivePolygonShape.FLOWER_12 -> {
                // Soft 12-petal scalloped bloom
                val wave = cos(12f * angleRad)
                0.91f + 0.072f * wave
            }

            ExpressivePolygonShape.PEBBLE_ARCH -> {
                // Organic smooth rounded dome/pebble (wider base, gently arched top)
                val arch = 0.90f + 0.065f * sin(angleRad) - 0.045f * cos(2f * angleRad) + 0.025f * cos(3f * angleRad)
                arch.coerceIn(0.68f, 0.99f)
            }

            ExpressivePolygonShape.ROUNDED_RECTANGLE -> {
                superellipseRadius(angleRad, exponent = 6.4f, scale = 0.98f)
            }
        }
    }

    /** Linearly interpolates normalized radius between [from] and [to] at [fraction] in `[0f..1f]`. */
    fun morphedRadius(
        from: ExpressivePolygonShape,
        to: ExpressivePolygonShape,
        fraction: Float,
        angleRad: Float
    ): Float {
        val t = fraction.coerceIn(0f, 1f)
        if (t <= 0.001f) return normalizedRadius(from, angleRad)
        if (t >= 0.999f) return normalizedRadius(to, angleRad)
        val r0 = normalizedRadius(from, angleRad)
        val r1 = normalizedRadius(to, angleRad)
        return r0 + (r1 - r0) * t
    }

    private fun superellipseRadius(angleRad: Float, exponent: Float, scale: Float): Float {
        val c = abs(cos(angleRad)).pow(exponent)
        val s = abs(sin(angleRad)).pow(exponent)
        val denom = (c + s).coerceAtLeast(0.0001f).pow(1f / exponent)
        return (scale / denom).coerceIn(0.62f, 1.0f)
    }

    private fun roundedRegularPolygonRadius(angleRad: Float, sides: Int, roundness: Float): Float {
        val sector = TWO_PI / sides
        val modAngle = ((angleRad % sector) + sector) % sector - (sector / 2f)
        val polyR = (cos(PI.toFloat() / sides) / cos(modAngle).coerceAtLeast(0.32f)).coerceIn(0.62f, 1.0f)
        val blended = polyR * (1f - roundness) + 0.90f * roundness
        return blended.coerceIn(0.62f, 0.99f)
    }
}

/**
 * Hardware-friendly Jetpack Compose [Shape] that smoothly morphs between any two
 * [ExpressivePolygonShape] values with soft rounded corners.
 * Supports both square/compact icon buttons (full polar spline) and wide chips/expanded buttons
 * (expressive chamfered, scalloped, arched, & pill outlines that keep labels cleanly readable).
 */
class ExpressiveMorphingPolygonShape(
    private val fromShape: ExpressivePolygonShape,
    private val toShape: ExpressivePolygonShape,
    private val morphFraction: Float,
    private val rotationDegrees: Float = 0f,
    private val sampleCount: Int = 72
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 1f || size.height <= 1f) {
            return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }

        val aspect = size.width / size.height
        val t = morphFraction.coerceIn(0f, 1f)

        // For wide pills/cards/expanded labeled buttons (aspect > 1.38), create genuinely distinct,
        // smooth rounded-corner expressive outlines that never clip inner text.
        if (aspect > 1.38f) {
            return createWideExpressiveOutline(size = size, t = t)
        }

        // Standard square/compact badge or icon button: full polar-sampled smooth rounded-polygon morph!
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rxMax = size.width / 2f
        val ryMax = size.height / 2f
        val rotRad = Math.toRadians(rotationDegrees.toDouble()).toFloat()
        val count = max(32, sampleCount)
        val step = (2.0 * PI / count).toFloat()

        val ptsX = FloatArray(count)
        val ptsY = FloatArray(count)
        for (i in 0 until count) {
            val theta = i * step
            val radius = ExpressivePolygonMath.morphedRadius(fromShape, toShape, t, theta)
            val drawTheta = theta + rotRad
            ptsX[i] = cx + cos(drawTheta) * rxMax * radius
            ptsY[i] = cy + sin(drawTheta) * ryMax * radius
        }

        // Closed quadratic midpoint spline guarantees silky-smooth rounded corners everywhere
        val path = Path().apply {
            val startX = (ptsX[count - 1] + ptsX[0]) * 0.5f
            val startY = (ptsY[count - 1] + ptsY[0]) * 0.5f
            moveTo(startX, startY)
            for (i in 0 until count) {
                val next = (i + 1) % count
                val midX = (ptsX[i] + ptsX[next]) * 0.5f
                val midY = (ptsY[i] + ptsY[next]) * 0.5f
                quadraticTo(ptsX[i], ptsY[i], midX, midY)
            }
            close()
        }
        return Outline.Generic(path)
    }

    private fun createWideExpressiveOutline(size: Size, t: Float): Outline {
        val w = size.width
        val h = size.height
        val minDim = min(w, h)

        val p0 = wideProfile(fromShape)
        val p1 = wideProfile(toShape)

        val cornerFrac = lerp(p0.cornerFrac, p1.cornerFrac, t)
        val bevelFrac = lerp(p0.bevelFrac, p1.bevelFrac, t)
        val topArchFrac = lerp(p0.topArchFrac, p1.topArchFrac, t)
        val waveAmpFrac = lerp(p0.waveAmpFrac, p1.waveAmpFrac, t)
        val waveCount = if (t < 0.5f) p0.waveCount else p1.waveCount

        // Pure rounded rectangle / pill / squircle variants when bevel & wave are negligible
        if (bevelFrac < 0.015f && abs(topArchFrac) < 0.015f && waveAmpFrac < 0.008f) {
            val r = (minDim * cornerFrac).coerceIn(6f, minDim * 0.5f)
            return Outline.Rounded(
                RoundRect(
                    rect = Rect(0f, 0f, w, h),
                    cornerRadius = CornerRadius(r, r)
                )
            )
        }

        // Sample a smooth closed stadium/pill perimeter perturbed by gentle bevel, arch, or scallop
        val count = 64
        val ptsX = FloatArray(count)
        val ptsY = FloatArray(count)
        val rx = w / 2f
        val ry = h / 2f
        val cx = rx
        val cy = ry

        val bevelInsetX = min(w * 0.11f, minDim * 0.34f) * bevelFrac
        val archDy = minDim * 0.10f * topArchFrac
        val waveAmp = minDim * 0.065f * waveAmpFrac

        for (i in 0 until count) {
            val theta = (i * 2.0 * PI / count).toFloat()
            val c = cos(theta)
            val s = sin(theta)

            // Superellipse-stadium base so wide pills stay generous horizontally
            val exp = lerp(2.2f, 5.8f, 1f - cornerFrac.coerceIn(0.15f, 0.50f) * 1.6f).coerceIn(2.2f, 6.2f)
            val denom = (abs(c).pow(exp) + abs(s).pow(exp)).coerceAtLeast(0.0001f).pow(1f / exp)
            var px = cx + (c / denom) * (rx - 1f)
            var py = cy + (s / denom) * (ry - 1f)

            // Horizontal hexagonal/octagonal/diamond soft bevel at left/right caps
            if (bevelInsetX > 0.5f) {
                val verticalWeight = abs(s).pow(1.4f)
                px -= kotlin.math.sign(c) * bevelInsetX * verticalWeight * 0.85f
            }

            // Soft arch / pebble top dome or soft-triangle taper
            if (abs(archDy) > 0.2f) {
                val topFactor = (-s).coerceAtLeast(0f)
                py += archDy * (1f - c * c) * (if (s < 0f) -0.45f else 0.25f)
                px -= kotlin.math.sign(c) * abs(archDy) * topFactor * 0.65f
            }

            // Gentle rounded scalloped starburst / flower contour along top & bottom edges
            if (waveAmp > 0.2f && waveCount > 0) {
                val ripple = cos(waveCount * theta) * waveAmp
                py += kotlin.math.sign(s) * ripple * abs(s)
                px += kotlin.math.sign(c) * ripple * 0.45f * abs(c)
            }

            ptsX[i] = px.coerceIn(0.5f, w - 0.5f)
            ptsY[i] = py.coerceIn(0.5f, h - 0.5f)
        }

        val path = Path().apply {
            val startX = (ptsX[count - 1] + ptsX[0]) * 0.5f
            val startY = (ptsY[count - 1] + ptsY[0]) * 0.5f
            moveTo(startX, startY)
            for (i in 0 until count) {
                val next = (i + 1) % count
                val midX = (ptsX[i] + ptsX[next]) * 0.5f
                val midY = (ptsY[i] + ptsY[next]) * 0.5f
                quadraticTo(ptsX[i], ptsY[i], midX, midY)
            }
            close()
        }
        return Outline.Generic(path)
    }

    private data class WideShapeProfile(
        val cornerFrac: Float,
        val bevelFrac: Float = 0f,
        val topArchFrac: Float = 0f,
        val waveAmpFrac: Float = 0f,
        val waveCount: Int = 0
    )

    private fun wideProfile(shape: ExpressivePolygonShape): WideShapeProfile = when (shape) {
        ExpressivePolygonShape.CIRCLE -> WideShapeProfile(cornerFrac = 0.50f)
        ExpressivePolygonShape.SQUIRCLE -> WideShapeProfile(cornerFrac = 0.36f)
        ExpressivePolygonShape.ROUNDED_SQUARE -> WideShapeProfile(cornerFrac = 0.20f)
        ExpressivePolygonShape.ROUNDED_RECTANGLE -> WideShapeProfile(cornerFrac = 0.28f)
        ExpressivePolygonShape.SOFT_TRIANGLE -> WideShapeProfile(cornerFrac = 0.34f, bevelFrac = 0.35f, topArchFrac = 0.90f)
        ExpressivePolygonShape.DIAMOND -> WideShapeProfile(cornerFrac = 0.44f, bevelFrac = 0.95f)
        ExpressivePolygonShape.PENTAGON -> WideShapeProfile(cornerFrac = 0.30f, bevelFrac = 0.55f, topArchFrac = 0.75f)
        ExpressivePolygonShape.HEXAGON -> WideShapeProfile(cornerFrac = 0.26f, bevelFrac = 0.85f)
        ExpressivePolygonShape.HEPTAGON -> WideShapeProfile(cornerFrac = 0.32f, bevelFrac = 0.65f, topArchFrac = 0.45f)
        ExpressivePolygonShape.OCTAGON -> WideShapeProfile(cornerFrac = 0.18f, bevelFrac = 0.62f)
        ExpressivePolygonShape.STAR_4 -> WideShapeProfile(cornerFrac = 0.38f, bevelFrac = 0.50f, waveAmpFrac = 0.72f, waveCount = 4)
        ExpressivePolygonShape.STAR_5 -> WideShapeProfile(cornerFrac = 0.36f, waveAmpFrac = 0.82f, waveCount = 6)
        ExpressivePolygonShape.STAR_6 -> WideShapeProfile(cornerFrac = 0.34f, bevelFrac = 0.45f, waveAmpFrac = 0.75f, waveCount = 6)
        ExpressivePolygonShape.STAR_8 -> WideShapeProfile(cornerFrac = 0.42f, waveAmpFrac = 0.85f, waveCount = 8)
        ExpressivePolygonShape.FLOWER_12 -> WideShapeProfile(cornerFrac = 0.46f, waveAmpFrac = 0.65f, waveCount = 12)
        ExpressivePolygonShape.PEBBLE_ARCH -> WideShapeProfile(cornerFrac = 0.42f, topArchFrac = 0.85f)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ExpressiveMorphingPolygonShape) return false
        return fromShape == other.fromShape &&
            toShape == other.toShape &&
            morphFraction == other.morphFraction &&
            rotationDegrees == other.rotationDegrees
    }

    override fun hashCode(): Int {
        var result = fromShape.hashCode()
        result = 31 * result + toShape.hashCode()
        result = 31 * result + morphFraction.hashCode()
        result = 31 * result + rotationDegrees.hashCode()
        return result
    }
}

/**
 * Remembers a persistent, visible Material 3 Expressive [Shape] that:
 * 1. Keeps the element in its clean resting [baseShape] until the user actually interacts with it.
 * 2. Smoothly morphs into the next shape from this button's own randomized 16-shape cycle on tap
 *    and **stays in the new shape** until tapped again.
 * 3. Automatically respects [LocalExpressiveMorphPolicy] (global stop switch, blocked UI sections,
 *    and blocked individual buttons), snapping back to [baseShape] immediately when blocked.
 */
@Composable
fun rememberExpressiveTouchMorphShape(
    interactionSource: InteractionSource,
    baseShape: ExpressivePolygonShape = ExpressivePolygonShape.CIRCLE,
    selectedShape: ExpressivePolygonShape = ExpressivePolygonShape.STAR_8,
    isSelected: Boolean = false,
    pressedCycle: List<ExpressivePolygonShape> = ExpressivePolygonShape.TOUCH_CYCLE,
    seedIndex: Int = 0,
    elementKey: String? = null,
    uiSection: ExpressiveMorphUiSection? = null
): Shape {
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()
    val morphPolicy = LocalExpressiveMorphPolicy.current
    val resolvedKey = remember(elementKey, seedIndex, baseShape, selectedShape) {
        elementKey ?: "morph_${seedIndex}_${baseShape.name}_${selectedShape.name}"
    }
    val isMorphAllowed = remember(morphPolicy, resolvedKey, uiSection) {
        !morphPolicy.isBlocked(elementKey = resolvedKey, explicitSection = uiSection)
    }

    val safeCycle = if (pressedCycle.isEmpty()) ExpressivePolygonShape.TOUCH_CYCLE else pressedCycle
    val morphState = remember(resolvedKey, baseShape) {
        ExpressiveShapeCycleRegistry.getOrCreate(
            elementKey = resolvedKey,
            pool = safeCycle,
            restShape = baseShape
        )
    }

    val morphAnim = remember(resolvedKey) { Animatable(1f) }
    val rotationAnim = remember(resolvedKey) { Animatable(0f) }

    // Advance shape persistently ONLY when this element is tapped AND morphing is allowed for it
    LaunchedEffect(interactionSource, morphState, isMorphAllowed) {
        if (!isMorphAllowed) return@LaunchedEffect
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                morphState.advanceToNextShape()
            }
        }
    }

    // Animate smoothly & visibly from previousShape -> currentShape, and REST in currentShape!
    LaunchedEffect(morphState.transitionTick, reducedMotion, speedScale, isMorphAllowed) {
        if (!isMorphAllowed || !morphState.hasInteracted) {
            morphAnim.snapTo(1f)
            rotationAnim.snapTo(0f)
        } else if (morphState.transitionTick > 0) {
            if (reducedMotion || speedScale <= 0f) {
                morphAnim.snapTo(1f)
                rotationAnim.snapTo(0f)
            } else {
                morphAnim.snapTo(0f)
                val kickDir = if (morphState.transitionTick % 2 == 0) 14f else -14f
                rotationAnim.snapTo(kickDir)
                launch {
                    morphAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = ExpressiveMotion.scaledSpring(
                            dampingRatio = 0.56f,
                            stiffness = 280f,
                            speedScale = speedScale,
                            reducedMotion = false
                        )
                    )
                }
                launch {
                    rotationAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = ExpressiveMotion.scaledSpring(
                            dampingRatio = 0.58f,
                            stiffness = 260f,
                            speedScale = speedScale,
                            reducedMotion = false
                        )
                    )
                }
            }
        }
    }

    val showMorphed = isMorphAllowed && morphState.hasInteracted
    val from = if (showMorphed) morphState.previousShape else baseShape
    val to = if (showMorphed) morphState.currentShape else baseShape
    val fraction = if (showMorphed) morphAnim.value else 1f
    val rot = if (showMorphed) rotationAnim.value else 0f

    return remember(from, to, fraction, rot) {
        ExpressiveMorphingPolygonShape(
            fromShape = from,
            toShape = to,
            morphFraction = fraction,
            rotationDegrees = rot
        )
    }
}
