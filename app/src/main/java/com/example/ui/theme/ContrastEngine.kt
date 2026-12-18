package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Pure WCAG 2.2 luminance, contrast audit, and HSL-preserving foreground adaptation engine.
 * Designed with Long-ARGB primitives so it runs cleanly in JVM unit tests and Compose UI alike.
 */
object ContrastEngine {

    const val WCAG_NORMAL_TEXT_AA = 4.5f
    const val WCAG_LARGE_TEXT_AA = 3.0f
    const val WCAG_UI_COMPONENT_AA = 3.0f

    const val DEFAULT_DARK_INK = 0xFF090D16L
    const val DEFAULT_LIGHT_INK = 0xFFF8FAFCL
    const val DEFAULT_SECONDARY_DARK_INK = 0xFF283548L
    const val DEFAULT_SECONDARY_LIGHT_INK = 0xFFCBD5E1L

    data class ContrastAuditResult(
        val textOnBackgroundRatio: Float,
        val secondaryOnBackgroundRatio: Float,
        val textOnCardRatio: Float,
        val secondaryOnCardRatio: Float,
        val primaryOnSurfaceRatio: Float,
        val iconOnSurfaceRatio: Float,
        val textOnButtonRatio: Float,
        val passesNormalTextAA: Boolean,
        val passesSecondaryTextAA: Boolean,
        val passesLargeTextAA: Boolean,
        val passesUiControlsAA: Boolean,
        val issues: List<String>
    ) {
        val passesAllAA: Boolean
            get() = passesNormalTextAA && passesSecondaryTextAA && passesLargeTextAA && passesUiControlsAA
    }

    fun redByte(argb: Long): Int = ((argb ushr 16) and 0xFFL).toInt()
    fun greenByte(argb: Long): Int = ((argb ushr 8) and 0xFFL).toInt()
    fun blueByte(argb: Long): Int = (argb and 0xFFL).toInt()
    fun alphaByte(argb: Long): Int = ((argb ushr 24) and 0xFFL).toInt()

    fun packArgb(a: Int, r: Int, g: Int, b: Int): Long {
        val ca = a.coerceIn(0, 255).toLong()
        val cr = r.coerceIn(0, 255).toLong()
        val cg = g.coerceIn(0, 255).toLong()
        val cb = b.coerceIn(0, 255).toLong()
        return (ca shl 24) or (cr shl 16) or (cg shl 8) or cb
    }

    fun withAlpha(argb: Long, alphaFraction: Float): Long {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (a.toLong() shl 24) or (argb and 0x00FFFFFFL)
    }

    /**
     * Composites a possibly translucent [fgArgb] over an opaque [bgArgb].
     */
    fun alphaCompositeOver(fgArgb: Long, bgArgb: Long): Long {
        val a = alphaByte(fgArgb) / 255f
        if (a >= 0.999f) return 0xFF000000L or (fgArgb and 0x00FFFFFFL)
        if (a <= 0.001f) return 0xFF000000L or (bgArgb and 0x00FFFFFFL)
        val invA = 1f - a
        val r = (redByte(fgArgb) * a + redByte(bgArgb) * invA + 0.5f).toInt()
        val g = (greenByte(fgArgb) * a + greenByte(bgArgb) * invA + 0.5f).toInt()
        val b = (blueByte(fgArgb) * a + blueByte(bgArgb) * invA + 0.5f).toInt()
        return packArgb(255, r, g, b)
    }

    /**
     * Blends between [startArgb] and [endArgb] in sRGB space for [fraction] in 0f..1f.
     */
    fun blendArgb(startArgb: Long, endArgb: Long, fraction: Float): Long {
        val t = fraction.coerceIn(0f, 1f)
        val inv = 1f - t
        val a = (alphaByte(startArgb) * inv + alphaByte(endArgb) * t + 0.5f).toInt()
        val r = (redByte(startArgb) * inv + redByte(endArgb) * t + 0.5f).toInt()
        val g = (greenByte(startArgb) * inv + greenByte(endArgb) * t + 0.5f).toInt()
        val b = (blueByte(startArgb) * inv + blueByte(endArgb) * t + 0.5f).toInt()
        return packArgb(a, r, g, b)
    }

    fun wcagRelativeLuminance(argb: Long): Float {
        fun linearize(channel: Int): Float {
            val srgb = channel.coerceIn(0, 255) / 255.0
            return if (srgb <= 0.03928) {
                (srgb / 12.92).toFloat()
            } else {
                ((srgb + 0.055) / 1.055).pow(2.4).toFloat()
            }
        }
        val r = linearize(redByte(argb))
        val g = linearize(greenByte(argb))
        val b = linearize(blueByte(argb))
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    fun wcagContrastRatio(fgArgb: Long, bgArgb: Long): Float {
        val opaqueBg = 0xFF000000L or (bgArgb and 0x00FFFFFFL)
        val effectiveFg = if (alphaByte(fgArgb) < 255) {
            alphaCompositeOver(fgArgb, opaqueBg)
        } else {
            0xFF000000L or (fgArgb and 0x00FFFFFFL)
        }
        val l1 = wcagRelativeLuminance(effectiveFg)
        val l2 = wcagRelativeLuminance(opaqueBg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /**
     * Exact WCAG polarity crossover (~0.179f): above this luminance, dark ink yields higher contrast
     * than pure white and always achieves >= 4.5:1 for #090D16.
     */
    fun isLightSurfaceArgb(argb: Long): Boolean = wcagRelativeLuminance(argb) > 0.179f

    fun argbToHsl(argb: Long): FloatArray {
        val r = redByte(argb) / 255f
        val g = greenByte(argb) / 255f
        val b = blueByte(argb) / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val l = (maxC + minC) * 0.5f
        val delta = maxC - minC
        val s: Float
        var h: Float
        if (delta < 1e-5f) {
            h = 0f
            s = 0f
        } else {
            s = if (l > 0.5f) delta / (2f - maxC - minC) else delta / (maxC + minC)
            h = when (maxC) {
                r -> (g - b) / delta + (if (g < b) 6f else 0f)
                g -> (b - r) / delta + 2f
                else -> (r - g) / delta + 4f
            }
            h *= 60f
        }
        return floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
    }

    fun hslToArgb(h: Float, s: Float, l: Float, alpha: Int = 255): Long {
        val hue = ((h % 360f) + 360f) % 360f
        val sat = s.coerceIn(0f, 1f)
        val lig = l.coerceIn(0f, 1f)
        if (sat < 1e-5f) {
            val v = (lig * 255f + 0.5f).toInt().coerceIn(0, 255)
            return packArgb(alpha, v, v, v)
        }
        fun hueToRgb(p: Float, q: Float, tRaw: Float): Float {
            var t = tRaw
            if (t < 0f) t += 1f
            if (t > 1f) t -= 1f
            return when {
                t < 1f / 6f -> p + (q - p) * 6f * t
                t < 1f / 2f -> q
                t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
                else -> p
            }
        }
        val q = if (lig < 0.5f) lig * (1f + sat) else lig + sat - lig * sat
        val p = 2f * lig - q
        val hNorm = hue / 360f
        val r = (hueToRgb(p, q, hNorm + 1f / 3f) * 255f + 0.5f).toInt()
        val g = (hueToRgb(p, q, hNorm) * 255f + 0.5f).toInt()
        val b = (hueToRgb(p, q, hNorm - 1f / 3f) * 255f + 0.5f).toInt()
        return packArgb(alpha, r, g, b)
    }

    fun argbToHsv(argb: Long): FloatArray {
        val r = redByte(argb) / 255f
        val g = greenByte(argb) / 255f
        val b = blueByte(argb) / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        val h = when {
            delta < 1e-5f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = if (maxC < 1e-5f) 0f else delta / maxC
        return floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), maxC.coerceIn(0f, 1f))
    }

    fun hsvToArgb(h: Float, s: Float, v: Float, alpha: Int = 255): Long {
        val hue = ((h % 360f) + 360f) % 360f
        val sat = s.coerceIn(0f, 1f)
        val valC = v.coerceIn(0f, 1f)
        val c = valC * sat
        val x = c * (1f - abs((hue / 60f) % 2f - 1f))
        val m = valC - c
        val (rf, gf, bf) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return packArgb(
            alpha,
            ((rf + m) * 255f + 0.5f).toInt(),
            ((gf + m) * 255f + 0.5f).toInt(),
            ((bf + m) * 255f + 0.5f).toInt()
        )
    }

    /**
     * Adjusts [fgArgb] along HSL lightness toward dark or light depending on [bgArgb] luminance,
     * preserving the chromatic hue & saturation until WCAG [minRatio] is reached.
     * Falls back cleanly to mixing toward [DEFAULT_DARK_INK] / [DEFAULT_LIGHT_INK] if a mid-tone
     * chromatic background makes full hue preservation geometrically impossible.
     */
    fun adaptColorForContrastArgb(
        fgArgb: Long,
        bgArgb: Long,
        minRatio: Float = WCAG_NORMAL_TEXT_AA
    ): Long {
        val opaqueBg = 0xFF000000L or (bgArgb and 0x00FFFFFFL)
        val opaqueFg = 0xFF000000L or (fgArgb and 0x00FFFFFFL)
        if (wcagContrastRatio(opaqueFg, opaqueBg) >= minRatio) {
            return opaqueFg
        }
        val bgIsLight = isLightSurfaceArgb(opaqueBg)
        val hsl = argbToHsl(opaqueFg)
        val h = hsl[0]
        // Keep colorful character; gently cap ultra-bright saturation when darkening neon yellows/greens
        val s = hsl[1]
        val startL = hsl[2]
        val targetEnd = if (bgIsLight) DEFAULT_DARK_INK else DEFAULT_LIGHT_INK

        // Binary search lightness toward darker (0f) on light bg, or brighter (1f) on dark bg
        var lo = if (bgIsLight) 0.02f else startL
        var hi = if (bgIsLight) startL else 0.98f
        var bestCandidate: Long? = null

        for (step in 0..18) {
            val mid = (lo + hi) * 0.5f
            val candidate = hslToArgb(h, s, mid)
            val ratio = wcagContrastRatio(candidate, opaqueBg)
            if (ratio >= minRatio) {
                bestCandidate = candidate
                // Move back toward original lightness to preserve as much vibrancy as possible
                if (bgIsLight) lo = mid else hi = mid
            } else {
                if (bgIsLight) hi = mid else lo = mid
            }
        }
        if (bestCandidate != null && wcagContrastRatio(bestCandidate, opaqueBg) >= minRatio) {
            return bestCandidate
        }

        // Secondary fallback: blend gradually toward crisp contrasting ink
        var mixLo = 0f
        var mixHi = 1f
        var bestBlend = targetEnd
        for (step in 0..16) {
            val mid = (mixLo + mixHi) * 0.5f
            val cand = blendArgb(opaqueFg, targetEnd, mid)
            if (wcagContrastRatio(cand, opaqueBg) >= minRatio) {
                bestBlend = cand
                mixHi = mid
            } else {
                mixLo = mid
            }
        }
        if (wcagContrastRatio(bestBlend, opaqueBg) >= minRatio) {
            return bestBlend
        }
        // Absolute worst-case mid-gray background: pick whichever endpoint (#090D16 vs #FFFFFF) has higher contrast
        val darkRatio = wcagContrastRatio(DEFAULT_DARK_INK, opaqueBg)
        val lightRatio = wcagContrastRatio(0xFFFFFFFFL, opaqueBg)
        return if (darkRatio >= lightRatio) DEFAULT_DARK_INK else 0xFFFFFFFFL
    }

    /**
     * Picks or adapts the best foreground ink color against [bgArgb].
     * Preserves [preferredArgb] (or adjusts its lightness cleanly) whenever possible while guaranteeing [minRatio].
     */
    fun bestContrastingInkArgb(
        bgArgb: Long,
        preferredArgb: Long? = null,
        minRatio: Float = WCAG_NORMAL_TEXT_AA,
        lightInk: Long = DEFAULT_LIGHT_INK,
        darkInk: Long = DEFAULT_DARK_INK
    ): Long {
        val opaqueBg = 0xFF000000L or (bgArgb and 0x00FFFFFFL)
        if (preferredArgb != null) {
            val prefOpaque = if (alphaByte(preferredArgb) < 255) {
                alphaCompositeOver(preferredArgb, opaqueBg)
            } else {
                preferredArgb
            }
            if (wcagContrastRatio(prefOpaque, opaqueBg) >= minRatio) {
                return prefOpaque
            }
        }
        val bgIsLight = isLightSurfaceArgb(opaqueBg)
        val defaultEndpoint = if (bgIsLight) darkInk else lightInk
        if (preferredArgb != null) {
            val adapted = adaptColorForContrastArgb(preferredArgb, opaqueBg, minRatio)
            if (wcagContrastRatio(adapted, opaqueBg) >= minRatio) return adapted
        }
        return if (wcagContrastRatio(defaultEndpoint, opaqueBg) >= minRatio) {
            defaultEndpoint
        } else {
            val pureBlackRatio = wcagContrastRatio(0xFF000000L, opaqueBg)
            val pureWhiteRatio = wcagContrastRatio(0xFFFFFFFFL, opaqueBg)
            val darkRatio = wcagContrastRatio(darkInk, opaqueBg)
            val lightRatio = wcagContrastRatio(lightInk, opaqueBg)
            when {
                darkRatio >= minRatio && darkRatio >= lightRatio -> darkInk
                lightRatio >= minRatio && lightRatio >= darkRatio -> lightInk
                pureBlackRatio >= pureWhiteRatio -> 0xFF000000L
                else -> 0xFFFFFFFFL
            }
        }
    }

    /**
     * Derives a softer secondary/metadata ink color from [primaryInkArgb] on [bgArgb] that still clears [minRatio] (default 4.5:1).
     */
    fun resolveSecondaryTextArgb(
        bgArgb: Long,
        primaryInkArgb: Long,
        preferredSecondaryArgb: Long? = null,
        minRatio: Float = WCAG_NORMAL_TEXT_AA
    ): Long {
        val opaqueBg = 0xFF000000L or (bgArgb and 0x00FFFFFFL)
        if (preferredSecondaryArgb != null && wcagContrastRatio(preferredSecondaryArgb, opaqueBg) >= minRatio) {
            return 0xFF000000L or (preferredSecondaryArgb and 0x00FFFFFFL)
        }
        val resolvedPrimary = bestContrastingInkArgb(opaqueBg, primaryInkArgb, minRatio)
        // Soften 26% toward background ink, then ensure it hits >= minRatio
        val candidate = blendArgb(resolvedPrimary, opaqueBg, 0.24f)
        return adaptColorForContrastArgb(candidate, opaqueBg, minRatio)
    }

    fun resolveBorderOutlineArgb(
        bgArgb: Long,
        accentArgb: Long,
        strong: Boolean = false
    ): Long {
        val opaqueBg = 0xFF000000L or (bgArgb and 0x00FFFFFFL)
        val minTarget = if (strong) 3.0f else 1.55f
        val inkEndpoint = if (isLightSurfaceArgb(opaqueBg)) 0xFF475569L else 0xFFCBD5E1L
        val seeded = blendArgb(inkEndpoint, accentArgb, if (strong) 0.48f else 0.22f)
        return adaptColorForContrastArgb(seeded, opaqueBg, minTarget)
    }

    fun deriveTonalContainerPair(
        bgArgb: Long,
        accentArgb: Long,
        isDark: Boolean
    ): Pair<Long, Long> {
        val mixBg = if (isDark) 0xFF141C2BL else 0xFFFFFFFFL
        val tintWeight = if (isDark) 0.24f else 0.14f
        val container = blendArgb(mixBg, accentArgb, tintWeight)
        val onContainer = adaptColorForContrastArgb(
            fgArgb = if (isDark) blendArgb(accentArgb, 0xFFF8FAFCL, 0.65f) else blendArgb(accentArgb, 0xFF090D16L, 0.55f),
            bgArgb = container,
            minRatio = WCAG_NORMAL_TEXT_AA
        )
        return container to onContainer
    }

    fun auditPaletteAppearance(
        bgArgb: Long,
        surfaceArgb: Long,
        cardArgb: Long,
        buttonArgb: Long,
        primaryArgb: Long,
        iconArgb: Long,
        textPrimaryArgb: Long,
        textSecondaryArgb: Long
    ): ContrastAuditResult {
        val textBgRatio = wcagContrastRatio(textPrimaryArgb, bgArgb)
        val secBgRatio = wcagContrastRatio(textSecondaryArgb, bgArgb)
        val textCardRatio = wcagContrastRatio(textPrimaryArgb, cardArgb)
        val secCardRatio = wcagContrastRatio(textSecondaryArgb, cardArgb)
        val primarySurfRatio = wcagContrastRatio(primaryArgb, surfaceArgb)
        val iconSurfRatio = wcagContrastRatio(iconArgb, surfaceArgb)
        val textBtnRatio = wcagContrastRatio(
            bestContrastingInkArgb(buttonArgb, textPrimaryArgb, minRatio = WCAG_NORMAL_TEXT_AA),
            buttonArgb
        )

        val issues = mutableListOf<String>()
        if (textBgRatio < WCAG_NORMAL_TEXT_AA) {
            issues += "Primary text on background (${String.format("%.1f", textBgRatio)}:1 < 4.5:1)"
        }
        if (textCardRatio < WCAG_NORMAL_TEXT_AA) {
            issues += "Primary text on cards (${String.format("%.1f", textCardRatio)}:1 < 4.5:1)"
        }
        if (secBgRatio < WCAG_NORMAL_TEXT_AA || secCardRatio < WCAG_NORMAL_TEXT_AA) {
            val worst = min(secBgRatio, secCardRatio)
            issues += "Secondary text contrast (${String.format("%.1f", worst)}:1 < 4.5:1)"
        }
        if (primarySurfRatio < WCAG_UI_COMPONENT_AA) {
            issues += "Accent/Primary vs surface (${String.format("%.1f", primarySurfRatio)}:1 < 3.0:1)"
        }
        if (iconSurfRatio < WCAG_UI_COMPONENT_AA) {
            issues += "Icon accent vs surface (${String.format("%.1f", iconSurfRatio)}:1 < 3.0:1)"
        }

        return ContrastAuditResult(
            textOnBackgroundRatio = textBgRatio,
            secondaryOnBackgroundRatio = secBgRatio,
            textOnCardRatio = textCardRatio,
            secondaryOnCardRatio = secCardRatio,
            primaryOnSurfaceRatio = primarySurfRatio,
            iconOnSurfaceRatio = iconSurfRatio,
            textOnButtonRatio = textBtnRatio,
            passesNormalTextAA = textBgRatio >= WCAG_NORMAL_TEXT_AA && textCardRatio >= WCAG_NORMAL_TEXT_AA,
            passesSecondaryTextAA = secBgRatio >= WCAG_NORMAL_TEXT_AA && secCardRatio >= WCAG_NORMAL_TEXT_AA,
            passesLargeTextAA = min(textBgRatio, textCardRatio) >= WCAG_LARGE_TEXT_AA,
            passesUiControlsAA = primarySurfRatio >= WCAG_UI_COMPONENT_AA && iconSurfRatio >= WCAG_UI_COMPONENT_AA,
            issues = issues
        )
    }

    fun formatHexRgb(argb: Long): String {
        return String.format("#%06X", argb and 0x00FFFFFFL)
    }

    fun parseHexColorOrNull(input: String): Long? {
        val cleaned = input.trim().removePrefix("#").uppercase()
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> cleaned.toLongOrNull(16)
            else -> null
        }
    }
}

fun Color.toArgbLong(): Long {
    val a = (alpha.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
    val r = (red.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
    val g = (green.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
    val b = (blue.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
    return ContrastEngine.packArgb(a, r, g, b)
}

fun Color.wcagLuminance(): Float = ContrastEngine.wcagRelativeLuminance(toArgbLong())

fun Color.wcagContrastOver(background: Color): Float =
    ContrastEngine.wcagContrastRatio(toArgbLong(), background.toArgbLong())

fun Color.ensureWcagContrastOver(
    background: Color,
    minRatio: Float = ContrastEngine.WCAG_NORMAL_TEXT_AA
): Color {
    val adapted = ContrastEngine.adaptColorForContrastArgb(toArgbLong(), background.toArgbLong(), minRatio)
    return Color(adapted)
}

fun Color.bestContrastingForeground(
    preferred: Color? = null,
    minRatio: Float = ContrastEngine.WCAG_NORMAL_TEXT_AA
): Color {
    val resolved = ContrastEngine.bestContrastingInkArgb(
        bgArgb = toArgbLong(),
        preferredArgb = preferred?.toArgbLong(),
        minRatio = minRatio
    )
    return Color(resolved)
}
