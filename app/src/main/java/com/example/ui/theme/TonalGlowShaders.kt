package com.example.ui.theme

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================================
// 1. TONAL GLOW AGSL / SKSL SHADERS & HARDWARE RENDER EFFECTS
// ============================================================================

/**
 * Hardware-accelerated AGSL / SkSL Shaders & Gaussian Blur RenderEffects for Tonal Glow.
 * Implements Signed Distance Field (SDF) rounded squircle refraction, 7-band chromatic dispersion,
 * and directional specular highlight rims.
 */
typealias LiquidGlassShaders = TonalGlowShaders

object TonalGlowShaders {

    private const val ROUNDED_RECT_SDF = """
float radiusAt(float2 coord, float4 radii) {
    if (coord.x >= 0.0) {
        if (coord.y <= 0.0) return radii.y;
        else return radii.z;
    } else {
        if (coord.y <= 0.0) return radii.x;
        else return radii.w;
    }
}

float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, float2(0.0))) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        return sign(coord) * normalize(max(cornerCoord, float2(0.0)));
    } else {
        float gradX = step(cornerCoord.y, cornerCoord.x);
        return sign(coord) * float2(gradX, 1.0 - gradX);
    }
}
"""

    const val ROUNDED_RECT_REFRACTION = """
uniform shader content;
uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;
uniform float chromaticAberration;

$ROUNDED_RECT_SDF

float circleMap(float x) {
    return 1.0 - sqrt(max(0.0, 1.0 - x * x));
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = radiusAt(coord, cornerRadii);
    
    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);
    
    float d = circleMap(1.0 - -sd / refractionHeight) * refractionAmount;
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = normalize(gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + depthEffect * normalize(centeredCoord + float2(0.0001)));
    
    float2 refractedCoord = coord + d * grad;
    float dispersionIntensity = chromaticAberration * ((centeredCoord.x * centeredCoord.y) / max(1.0, halfSize.x * halfSize.y));
    float2 dispersedCoord = d * grad * dispersionIntensity;
    
    half4 color = half4(0.0);
    
    half4 red = content.eval(refractedCoord + dispersedCoord);
    color.r += red.r / 3.5;
    color.a += red.a / 7.0;
    
    half4 orange = content.eval(refractedCoord + dispersedCoord * (2.0 / 3.0));
    color.r += orange.r / 3.5;
    color.g += orange.g / 7.0;
    color.a += orange.a / 7.0;
    
    half4 yellow = content.eval(refractedCoord + dispersedCoord * (1.0 / 3.0));
    color.r += yellow.r / 3.5;
    color.g += yellow.g / 3.5;
    color.a += yellow.a / 7.0;
    
    half4 green = content.eval(refractedCoord);
    color.g += green.g / 3.5;
    color.a += green.a / 7.0;
    
    half4 cyan = content.eval(refractedCoord - dispersedCoord * (1.0 / 3.0));
    color.g += cyan.g / 3.5;
    color.b += cyan.b / 3.0;
    color.a += cyan.a / 7.0;
    
    half4 blue = content.eval(refractedCoord - dispersedCoord * (2.0 / 3.0));
    color.b += blue.b / 3.0;
    color.a += blue.a / 7.0;
    
    half4 purple = content.eval(refractedCoord - dispersedCoord);
    color.r += purple.r / 7.0;
    color.b += purple.b / 3.0;
    color.a += purple.a / 7.0;
    
    return color;
}
"""

    const val DEFAULT_HIGHLIGHT = """
uniform float2 size;
uniform float4 cornerRadii;
uniform float angle;
uniform float falloff;

$ROUNDED_RECT_SDF

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = coord - halfSize;
    float radius = radiusAt(coord, cornerRadii);
    
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float2 normal = float2(cos(angle), sin(angle));
    float d = dot(grad, normal);
    float intensity = pow(abs(d), falloff);
    return half4(1.0) * intensity;
}
"""

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createRefractionShader(): RuntimeShader = RuntimeShader(ROUNDED_RECT_REFRACTION)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createHighlightShader(): RuntimeShader = RuntimeShader(DEFAULT_HIGHLIGHT)

    /**
     * Builds a hardware-accelerated Compose RenderEffect.
     * Uses AGSL RuntimeShader on Android 13+ (API 33+) with Skia SDF refraction & chromatic dispersion.
     * Falls back to native hardware Gaussian Blur RenderEffect on Android 12 (API 31-32).
     */
    fun createLiquidGlassEffect(
        width: Float,
        height: Float,
        cornerRadiusPx: Float,
        blurRadiusPx: Float = 60f,
        refractionAmount: Float = 18f,
        chromaticAberration: Float = 0.08f,
        offsetX: Float = 0f,
        offsetY: Float = 0f
    ): androidx.compose.ui.graphics.RenderEffect? {
        if (com.example.util.PerformanceGovernor.currentProfile().disableHeavyShaders) {
            return null
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val safeRadius = blurRadiusPx.coerceIn(4f, 150f)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && width > 1f && height > 1f) {
                try {
                    val shader = createRefractionShader()
                    shader.setFloatUniform("size", width, height)
                    shader.setFloatUniform("offset", offsetX, offsetY)
                    shader.setFloatUniform("cornerRadii", cornerRadiusPx, cornerRadiusPx, cornerRadiusPx, cornerRadiusPx)
                    shader.setFloatUniform("refractionHeight", cornerRadiusPx.coerceAtLeast(12f))
                    shader.setFloatUniform("refractionAmount", refractionAmount)
                    shader.setFloatUniform("depthEffect", 0.45f)
                    shader.setFloatUniform("chromaticAberration", chromaticAberration)

                    val blurEffect = RenderEffect.createBlurEffect(
                        safeRadius,
                        safeRadius,
                        Shader.TileMode.MIRROR
                    )
                    val runtimeEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
                    return RenderEffect.createChainEffect(runtimeEffect, blurEffect).asComposeRenderEffect()
                } catch (_: Throwable) {
                    // Fallback to pure heavy hardware Gaussian blur
                }
            }

            return RenderEffect.createBlurEffect(
                safeRadius,
                safeRadius,
                Shader.TileMode.MIRROR
            ).asComposeRenderEffect()
        }

        return null
    }

    /**
     * Creates a directional specular highlight effect based on a light angle.
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createHighlightEffect(
        width: Float,
        height: Float,
        cornerRadiusPx: Float,
        angle: Float,
        falloff: Float = 12f
    ): androidx.compose.ui.graphics.RenderEffect? {
        if (width <= 1f || height <= 1f) return null
        return try {
            val shader = createHighlightShader()
            shader.setFloatUniform("size", width, height)
            shader.setFloatUniform("cornerRadii", cornerRadiusPx, cornerRadiusPx, cornerRadiusPx, cornerRadiusPx)
            shader.setFloatUniform("angle", angle)
            shader.setFloatUniform("falloff", falloff)
            RenderEffect.createRuntimeShaderEffect(shader, "unused").asComposeRenderEffect()
        } catch (_: Throwable) {
            null
        }
    }
}

// ============================================================================
// 2. TONAL GLOW MESH PALETTES (LIGHT TONAL & DARK GLOW FOUNDATIONS)
// ============================================================================

/**
 * Tonal color palette defining the 5 harmonic node colors for the live blurred mesh gradient,
 * supporting both deep OLED dark foundations and luminous light-coloured tonal foundations.
 */
data class MeshGlowPalette(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val deep: Color,
    val coreGlow: Color,
    val isLightTone: Boolean = false,
    val baseBackground: Color = Color(0xFF04060A),
    val onSurfaceText: Color = Color(0xFFF8FAFC),
    val onSurfaceVariantText: Color = Color(0xFFCBD5E1)
)

fun getMeshGlowPalette(preset: String): MeshGlowPalette {
    return when (preset.lowercase()) {
        // --- LIGHT-COLOURED TONAL BACKGROUNDS ---
        "opal", "pearl", "frosted_pearl" -> MeshGlowPalette(
            primary = Color(0xFF0284C7),   // sky 600
            secondary = Color(0xFF0D9488), // teal 600
            accent = Color(0xFF8B5CF6),    // violet 500
            deep = Color(0xFFBAE6FD),      // sky 200 base node
            coreGlow = Color(0xFFCCFBF1),  // mint 100 core glow
            isLightTone = true,
            baseBackground = Color(0xFFF8FAFC), // Luminous pearl slate 50
            onSurfaceText = Color(0xFF0F172A),   // Slate 900
            onSurfaceVariantText = Color(0xFF334155) // Slate 700
        )
        "celestial_dawn", "dawn", "amber_dawn" -> MeshGlowPalette(
            primary = Color(0xFFD97706),   // amber 600
            secondary = Color(0xFFE11D48), // rose 600
            accent = Color(0xFF0284C7),    // sky 600
            deep = Color(0xFFFEF3C7),      // warm dawn gold 100
            coreGlow = Color(0xFFFFE4E6),  // rose 100 core
            isLightTone = true,
            baseBackground = Color(0xFFFFFBEB), // Warm morning linen
            onSurfaceText = Color(0xFF1E293B),   // Slate 800
            onSurfaceVariantText = Color(0xFF475569) // Slate 600
        )
        "rose_quartz", "blush", "quartz" -> MeshGlowPalette(
            primary = Color(0xFFE11D48),   // rose 600
            secondary = Color(0xFFDB2777), // pink 600
            accent = Color(0xFF9333EA),    // purple 600
            deep = Color(0xFFFFE4E6),      // rose 100
            coreGlow = Color(0xFFFCE7F3),  // pink 100 core
            isLightTone = true,
            baseBackground = Color(0xFFFFF1F2), // Soft blush 50
            onSurfaceText = Color(0xFF1E1B2E),   // Deep plum obsidian
            onSurfaceVariantText = Color(0xFF4C0519) // Deep crimson slate
        )
        "mint_frost", "sage", "arctic_mint" -> MeshGlowPalette(
            primary = Color(0xFF059669),   // emerald 600
            secondary = Color(0xFF0D9488), // teal 600
            accent = Color(0xFF0284C7),    // sky 600
            deep = Color(0xFFD1FAE5),      // mint 100
            coreGlow = Color(0xFFCCFBF1),  // teal 100 core
            isLightTone = true,
            baseBackground = Color(0xFFECFDF5), // Arctic mint 50
            onSurfaceText = Color(0xFF022C22),   // Deep pine 950
            onSurfaceVariantText = Color(0xFF064E3B) // Deep emerald 900
        )
        "lavender_mist", "lilac", "lavender" -> MeshGlowPalette(
            primary = Color(0xFF7C3AED),   // violet 600
            secondary = Color(0xFF4F46E5), // indigo 600
            accent = Color(0xFF0284C7),    // sky 600
            deep = Color(0xFFEDE9FE),      // violet 100
            coreGlow = Color(0xFFE0E7FF),  // indigo 100 core
            isLightTone = true,
            baseBackground = Color(0xFFFAF5FF), // Lilac mist 50
            onSurfaceText = Color(0xFF1E1B4B),   // Deep indigo 950
            onSurfaceVariantText = Color(0xFF312E81) // Deep indigo 900
        )

        // --- DARK TONAL BACKGROUNDS ---
        "liquid_glass", "glass" -> MeshGlowPalette(
            primary = Color(0xFF4F6DF5),   // luminous cobalt-indigo
            secondary = Color(0xFF14B8A6), // atmospheric teal bokeh
            accent = Color(0xFF8B7BFF),    // glowing periwinkle-violet
            deep = Color(0xFF1D4ED8),      // deep sapphire anchor
            coreGlow = Color(0xFF60A5FA),  // crisp sky-blue highlight
            isLightTone = false,
            baseBackground = Color(0xFF0A1633),
            onSurfaceText = Color(0xFFFFFFFF),
            onSurfaceVariantText = Color(0xFFDCE6F7)
        )
        "emerald", "forest" -> MeshGlowPalette(
            primary = Color(0xFF059669),   // emerald 600
            secondary = Color(0xFF047857), // emerald 700
            accent = Color(0xFF10B981),    // emerald 500
            deep = Color(0xFF022C22),      // emerald 950
            coreGlow = Color(0xFF34D399),  // emerald 400
            isLightTone = false,
            baseBackground = Color(0xFF020E08),
            onSurfaceText = Color(0xFFF8FAFC),
            onSurfaceVariantText = Color(0xFFCBD5E1)
        )
        "sapphire", "oceanic" -> MeshGlowPalette(
            primary = Color(0xFF0284C7),   // sky 600
            secondary = Color(0xFF0369A1), // sky 700
            accent = Color(0xFF38BDF8),    // sky 400
            deep = Color(0xFF082F49),      // sky 950
            coreGlow = Color(0xFF7DD3FC),  // sky 300
            isLightTone = false,
            baseBackground = Color(0xFF030A14),
            onSurfaceText = Color(0xFFF8FAFC),
            onSurfaceVariantText = Color(0xFFCBD5E1)
        )
        "ruby", "crimson" -> MeshGlowPalette(
            primary = Color(0xFFE11D48),   // rose 600
            secondary = Color(0xFFBE123C), // rose 700
            accent = Color(0xFFFB7185),    // rose 400
            deep = Color(0xFF4C0519),      // rose 950
            coreGlow = Color(0xFFFDA4AF),  // rose 300
            isLightTone = false,
            baseBackground = Color(0xFF100307),
            onSurfaceText = Color(0xFFF8FAFC),
            onSurfaceVariantText = Color(0xFFCBD5E1)
        )
        "amethyst", "violet" -> MeshGlowPalette(
            primary = Color(0xFF9333EA),   // purple 600
            secondary = Color(0xFF7E22CE), // purple 700
            accent = Color(0xFFC084FC),    // purple 400
            deep = Color(0xFF3B0764),      // purple 950
            coreGlow = Color(0xFFD8B4FE),  // purple 300
            isLightTone = false,
            baseBackground = Color(0xFF0D0314),
            onSurfaceText = Color(0xFFF8FAFC),
            onSurfaceVariantText = Color(0xFFCBD5E1)
        )
        "obsidian", "midnight" -> MeshGlowPalette(
            primary = Color(0xFF475569),   // slate 600
            secondary = Color(0xFF334155), // slate 700
            accent = Color(0xFF64788B),    // slate 500
            deep = Color(0xFF0F172A),      // slate 900
            coreGlow = Color(0xFF94A3B8),  // slate 400
            isLightTone = false,
            baseBackground = Color(0xFF04060A),
            onSurfaceText = Color(0xFFF8FAFC),
            onSurfaceVariantText = Color(0xFFCBD5E1)
        )
        "aurora_custom", "custom", "prism" -> MeshGlowPalette(
            primary = Color(0xFF06B6D4),   // cyan 500
            secondary = Color(0xFFEC4899), // pink 500
            accent = Color(0xFFF59E0B),    // amber 500
            deep = Color(0xFF1E1B4B),      // deep indigo 950
            coreGlow = Color(0xFFA7F3D0),  // emerald 200
            isLightTone = false,
            baseBackground = Color(0xFF050712),
            onSurfaceText = Color(0xFFF8FAFC),
            onSurfaceVariantText = Color(0xFFCBD5E1)
        )
        else -> MeshGlowPalette( // "indigo", "nebula" default
            primary = Color(0xFF4F46E5),   // indigo 600
            secondary = Color(0xFF4338CA), // indigo 700
            accent = Color(0xFF818CF8),    // indigo 400
            deep = Color(0xFF1E1B4B),      // indigo 950
            coreGlow = Color(0xFFA5B4FC),  // indigo 300
            isLightTone = false,
            baseBackground = Color(0xFF060614),
            onSurfaceText = Color(0xFFF8FAFC),
            onSurfaceVariantText = Color(0xFFCBD5E1)
        )
    }
}

// ============================================================================
// 3. LIVE TONAL GLOW ANIMATED MESH BACKGROUND (LAYER 0)
// ============================================================================

/**
 * High-performance, live animated blurred mesh background for Tonal Glow (Layer 0).
 * Features an organic 5-node harmonic Lissajous mesh with deep dark or luminous pastel foundation,
 * continuous fluid breathing, and a perimeter vignette driven by the user's Glow Intensity & Blur sliders.
 */
@Composable
fun LiveTonalGlowBackground(
    modifier: Modifier = Modifier,
    preset: String = LocalLiquidGlowPreset.current,
    intensity: Float = LocalLiquidGlowIntensity.current,
    isDynamic: Boolean = LocalLiquidGlowIsDynamic.current,
    tiltOffset: Offset = LocalLiquidTiltOffset.current
) {
    LiveLiquidMeshBackground(
        modifier = modifier,
        preset = preset,
        intensity = intensity,
        isDynamic = isDynamic,
        tiltOffset = tiltOffset
    )
}

@Composable
fun LiveLiquidMeshBackground(
    modifier: Modifier = Modifier,
    preset: String = LocalLiquidGlowPreset.current,
    intensity: Float = LocalLiquidGlowIntensity.current,
    isDynamic: Boolean = LocalLiquidGlowIsDynamic.current,
    tiltOffset: Offset = LocalLiquidTiltOffset.current,
    overlayAmbientOnly: Boolean = false
) {
    val palette = remember(preset) { getMeshGlowPalette(preset) }
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()

    // Smooth real-time animation when the user drags the intensity slider, read inside draw scope only
    val animatedIntensityState = animateFloatAsState(
        targetValue = intensity.coerceIn(0.05f, 1.0f),
        animationSpec = ExpressiveMotion.scaledTween(
            baseMs = 140,
            speedScale = speedScale,
            reducedMotion = reducedMotion,
            easing = FastOutSlowInEasing
        ),
        label = "liquidMeshIntensity"
    )

    // Hold animation State references without delegating (`by`) so this composable NEVER recomposes on each frame
    val phase1State: State<Float>
    val phase2State: State<Float>
    val breathScaleState: State<Float>

    val disableHeavyShaders = remember {
        com.example.util.PerformanceGovernor.currentProfile().disableHeavyShaders
    }
    val effectiveDynamic = isDynamic && !disableHeavyShaders && !reducedMotion && speedScale > 0f

    if (effectiveDynamic) {
        val infiniteTransition = rememberInfiniteTransition(label = "LiquidMeshHarmonics")

        phase1State = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ExpressiveMotion.scaledDuration(14000, speedScale, false),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase1"
        )

        phase2State = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ExpressiveMotion.scaledDuration(19000, speedScale, false),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase2"
        )

        breathScaleState = infiniteTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ExpressiveMotion.scaledDuration(7500, speedScale, false),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathScale"
        )
    } else {
        phase1State = remember { mutableFloatStateOf(0.85f) }
        phase2State = remember { mutableFloatStateOf(1.65f) }
        breathScaleState = remember { mutableFloatStateOf(1.0f) }
    }

    val userBlurRadius = LocalLiquidBlurRadius.current

    // Cache reusable native Paint, Matrix, and unit RadialGradients (updated only when palette/intensity settle)
    val orbPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val orbMatrix = remember { Matrix() }
    val targetIntensityClamped = intensity.coerceIn(0.05f, 1.0f)
    val quantizedIntensity = ((targetIntensityClamped * 50f).roundToInt() / 50f)

    val unitOrbShaders = remember(palette, quantizedIntensity) {
        val isLight = palette.isLightTone
        val n1Alpha = ((if (isLight) 0.40f else 0.55f) * quantizedIntensity).coerceIn(0.04f, 0.78f)
        val n2Alpha = ((if (isLight) 0.36f else 0.48f) * quantizedIntensity).coerceIn(0.03f, 0.70f)
        val n3Alpha = ((if (isLight) 0.42f else 0.68f) * quantizedIntensity).coerceIn(0.05f, 0.88f)
        val n4Alpha = ((if (isLight) 0.34f else 0.45f) * quantizedIntensity).coerceIn(0.03f, 0.65f)
        val n5Alpha = ((if (isLight) 0.32f else 0.42f) * quantizedIntensity).coerceIn(0.02f, 0.62f)

        arrayOf(
            RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    palette.primary.copy(alpha = n1Alpha).toArgb(),
                    palette.primary.copy(alpha = n1Alpha * 0.55f).toArgb(),
                    palette.primary.copy(alpha = n1Alpha * 0.18f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            ),
            RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    palette.secondary.copy(alpha = n2Alpha).toArgb(),
                    palette.secondary.copy(alpha = n2Alpha * 0.50f).toArgb(),
                    palette.secondary.copy(alpha = n2Alpha * 0.15f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            ),
            RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    palette.deep.copy(alpha = n3Alpha).toArgb(),
                    palette.deep.copy(alpha = n3Alpha * 0.50f).toArgb(),
                    palette.deep.copy(alpha = n3Alpha * 0.15f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            ),
            RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    palette.accent.copy(alpha = n4Alpha).toArgb(),
                    palette.accent.copy(alpha = n4Alpha * 0.45f).toArgb(),
                    palette.accent.copy(alpha = n4Alpha * 0.12f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            ),
            RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    palette.coreGlow.copy(alpha = n5Alpha).toArgb(),
                    palette.coreGlow.copy(alpha = n5Alpha * 0.45f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        )
    }

    // Cache the native blur RenderEffect across frames (rebuilds only when slider blur/intensity changes)
    val cachedComposeBlurEffect = remember(userBlurRadius, quantizedIntensity, disableHeavyShaders) {
        if (!disableHeavyShaders && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurPx = (userBlurRadius * 0.42f + 10f * quantizedIntensity).coerceIn(8f, 80f)
            RenderEffect.createBlurEffect(
                blurPx,
                blurPx,
                Shader.TileMode.MIRROR
            ).asComposeRenderEffect()
        } else null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (overlayAmbientOnly) Modifier else Modifier.background(palette.baseBackground))
    ) {
        val meshModifier = if (cachedComposeBlurEffect != null) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    renderEffect = cachedComposeBlurEffect
                }
        } else {
            Modifier.fillMaxSize()
        }

        Canvas(modifier = meshModifier) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val phase1 = phase1State.value
            val phase2 = phase2State.value
            val breathScale = breathScaleState.value
            val intensityFactor = animatedIntensityState.value
            val spreadFactor = 0.40f + 0.65f * intensityFactor

            // 1. Foundation base backdrop (skipped in ambient overlay mode so underlying blurred screen shines cleanly)
            if (!overlayAmbientOnly) {
                drawRect(palette.baseBackground)
            }

            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas

                fun drawCachedOrb(shaderIndex: Int, cx: Float, cy: Float, radius: Float) {
                    val shader = unitOrbShaders[shaderIndex]
                    orbMatrix.setScale(radius, radius)
                    orbMatrix.postTranslate(cx, cy)
                    shader.setLocalMatrix(orbMatrix)
                    orbPaint.shader = shader
                    nativeCanvas.drawCircle(cx, cy, radius, orbPaint)
                }

                // 2. Node 1: Primary tonal orb
                drawCachedOrb(
                    shaderIndex = 0,
                    cx = w * (0.35f + 0.18f * cos(phase1)) + tiltOffset.x * 45f,
                    cy = h * (0.32f + 0.16f * sin(phase1 * 1.25f)) + tiltOffset.y * 45f,
                    radius = (w * 0.58f * breathScale * spreadFactor).coerceAtLeast(15f)
                )

                // 3. Node 2: Secondary accent orb
                drawCachedOrb(
                    shaderIndex = 1,
                    cx = w * (0.68f + 0.16f * sin(phase2)) + tiltOffset.x * 40f,
                    cy = h * (0.66f + 0.18f * cos(phase2 * 0.85f)) + tiltOffset.y * 40f,
                    radius = (w * 0.62f * spreadFactor).coerceAtLeast(15f)
                )

                // 4. Node 3: Deep anchor base
                drawCachedOrb(
                    shaderIndex = 2,
                    cx = w * (0.22f + 0.15f * sin(phase1 * 1.15f)) + tiltOffset.x * 30f,
                    cy = h * (0.78f + 0.14f * cos(phase2 * 1.1f)) + tiltOffset.y * 30f,
                    radius = (w * 0.70f * spreadFactor).coerceAtLeast(20f)
                )

                // 5. Node 4: Accent spark
                drawCachedOrb(
                    shaderIndex = 3,
                    cx = w * (0.78f + 0.14f * cos(phase2 * 1.35f)) + tiltOffset.x * 50f,
                    cy = h * (0.22f + 0.15f * sin(phase1 * 0.75f)) + tiltOffset.y * 50f,
                    radius = (w * 0.48f * breathScale * spreadFactor).coerceAtLeast(15f)
                )

                // 6. Node 5: Core luminous breathing highlight
                drawCachedOrb(
                    shaderIndex = 4,
                    cx = w * (0.50f + 0.12f * cos(phase1 * 0.9f + phase2 * 0.4f)) + tiltOffset.x * 60f,
                    cy = h * (0.48f + 0.13f * sin(phase2 * 1.05f)) + tiltOffset.y * 60f,
                    radius = (w * 0.44f * (2.02f - breathScale) * spreadFactor).coerceAtLeast(15f)
                )
            }
        }

        // Peripheral vignette: skipped when overlayAmbientOnly=true so live blurred screen behind overlays isn't darkened at edges
        if (!overlayAmbientOnly) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val vignetteRadius = (maxOf(w, h) * (0.65f + 0.20f * quantizedIntensity)).coerceAtLeast(100f)
                        val centerOffset = Offset(w * 0.5f, h * 0.5f)
                        val vignetteBrush = if (palette.isLightTone) {
                            val edgeAlpha = (0.45f + 0.25f * (1f - quantizedIntensity)).coerceIn(0.30f, 0.70f)
                            Brush.radialGradient(
                                colors = listOf(
                                    palette.baseBackground.copy(alpha = 0f),
                                    palette.baseBackground.copy(alpha = edgeAlpha * 0.3f),
                                    palette.baseBackground.copy(alpha = edgeAlpha * 0.7f),
                                    palette.baseBackground
                                ),
                                center = centerOffset,
                                radius = vignetteRadius
                            )
                        } else {
                            val midDarkAlpha = (0.35f + 0.35f * (1f - quantizedIntensity)).coerceIn(0.25f, 0.70f)
                            val centerDarkAlpha = (0.15f * (1f - quantizedIntensity)).coerceIn(0f, 0.20f)
                            Brush.radialGradient(
                                colors = listOf(
                                    palette.baseBackground.copy(alpha = centerDarkAlpha),
                                    palette.baseBackground.copy(alpha = midDarkAlpha * 0.5f),
                                    palette.baseBackground.copy(alpha = midDarkAlpha),
                                    palette.baseBackground
                                ),
                                center = centerOffset,
                                radius = vignetteRadius
                            )
                        }
                        onDrawBehind {
                            drawRect(brush = vignetteBrush)
                        }
                    }
            )
        }
    }
}

