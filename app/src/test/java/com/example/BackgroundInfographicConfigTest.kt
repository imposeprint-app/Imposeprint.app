package com.example

import com.example.model.BackgroundInfographicConfig
import com.example.model.BackgroundInfographicImageFit
import com.example.model.BackgroundInfographicScope
import com.example.model.BackgroundInfographicStyle
import com.example.model.BackgroundInfographicTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundInfographicConfigTest {

    @Test
    fun defaultConfig_isDisabledAndDoesNotRender() {
        val cfg = BackgroundInfographicConfig.DEFAULT
        assertFalse(cfg.isEnabled)
        assertFalse(cfg.shouldRenderOn(BackgroundInfographicTarget.HOME))
        assertFalse(cfg.shouldRenderOn(BackgroundInfographicTarget.EDITOR))
        assertFalse(cfg.shouldRenderOn(BackgroundInfographicTarget.PREVIEW))
    }

    @Test
    fun shouldRenderOn_respectsScreenScope() {
        val homeOnly = BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.RINGS,
            scope = BackgroundInfographicScope.HOME_ONLY
        )
        assertTrue(homeOnly.shouldRenderOn(BackgroundInfographicTarget.HOME))
        assertFalse(homeOnly.shouldRenderOn(BackgroundInfographicTarget.EDITOR))
        assertTrue(homeOnly.shouldRenderOn(BackgroundInfographicTarget.PREVIEW))

        val editorOnly = homeOnly.copy(scope = BackgroundInfographicScope.EDITOR_ONLY)
        assertFalse(editorOnly.shouldRenderOn(BackgroundInfographicTarget.HOME))
        assertTrue(editorOnly.shouldRenderOn(BackgroundInfographicTarget.EDITOR))

        val both = homeOnly.copy(scope = BackgroundInfographicScope.BOTH)
        assertTrue(both.shouldRenderOn(BackgroundInfographicTarget.HOME))
        assertTrue(both.shouldRenderOn(BackgroundInfographicTarget.EDITOR))
    }

    @Test
    fun customImageStyle_requiresValidPathToRender() {
        val withoutPath = BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.CUSTOM_IMAGE,
            customImagePath = "   "
        ).sanitized()
        assertNull(withoutPath.customImagePath)
        assertFalse(withoutPath.shouldRenderOn(BackgroundInfographicTarget.HOME))
        assertFalse(withoutPath.shouldRenderOn(BackgroundInfographicTarget.PREVIEW))

        val withPath = withoutPath.copy(customImagePath = "/data/user/0/app/files/infographic_backgrounds/bg.webp")
        assertTrue(withPath.shouldRenderOn(BackgroundInfographicTarget.HOME))
        assertTrue(withPath.shouldRenderOn(BackgroundInfographicTarget.EDITOR))
    }

    @Test
    fun sanitized_clampsOutOfBoundsAndNonFiniteFloats() {
        val dirty = BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.GRID,
            opacity = Float.NaN,
            scale = 99f,
            customImagePath = ""
        ).sanitized()

        assertEquals(BackgroundInfographicConfig.DEFAULT_OPACITY, dirty.opacity, 0.0001f)
        assertEquals(BackgroundInfographicConfig.MAX_SCALE, dirty.scale, 0.0001f)
        assertNull(dirty.customImagePath)

        val low = BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.LAVA_LAMP,
            opacity = -2f,
            scale = Float.NEGATIVE_INFINITY
        ).sanitized()
        assertEquals(BackgroundInfographicConfig.MIN_OPACITY, low.opacity, 0.0001f)
        assertEquals(BackgroundInfographicConfig.DEFAULT_SCALE, low.scale, 0.0001f)
    }

    @Test
    fun enumResolvers_supportAllEightOptionsAndLegacyMigration() {
        assertEquals(BackgroundInfographicStyle.CIRCLES, BackgroundInfographicStyle.fromId("circles"))
        assertEquals(BackgroundInfographicStyle.RINGS, BackgroundInfographicStyle.fromId("rings"))
        assertEquals(BackgroundInfographicStyle.MESH, BackgroundInfographicStyle.fromId("mesh"))
        assertEquals(BackgroundInfographicStyle.GRID, BackgroundInfographicStyle.fromId("grid"))
        assertEquals(BackgroundInfographicStyle.PARTICLES, BackgroundInfographicStyle.fromId("particles"))
        assertEquals(BackgroundInfographicStyle.SNOW, BackgroundInfographicStyle.fromId("snow"))
        assertEquals(BackgroundInfographicStyle.SPACE, BackgroundInfographicStyle.fromId("space"))
        assertEquals(BackgroundInfographicStyle.LAVA_LAMP, BackgroundInfographicStyle.fromId("lava_lamp"))
        assertEquals(BackgroundInfographicStyle.CUSTOM_IMAGE, BackgroundInfographicStyle.fromId("CUSTOM_IMAGE"))
        assertEquals(BackgroundInfographicStyle.NONE, BackgroundInfographicStyle.fromId("unknown_style"))
        assertEquals(BackgroundInfographicStyle.NONE, BackgroundInfographicStyle.fromId(null))

        // Legacy saved IDs migrate cleanly to matching new options
        assertEquals(BackgroundInfographicStyle.RINGS, BackgroundInfographicStyle.fromId("print_telemetry"))
        assertEquals(BackgroundInfographicStyle.GRID, BackgroundInfographicStyle.fromId("imposition_blueprint"))
        assertEquals(BackgroundInfographicStyle.PARTICLES, BackgroundInfographicStyle.fromId("workflow_pipeline"))
        assertEquals(BackgroundInfographicStyle.MESH, BackgroundInfographicStyle.fromId("editorial_grid"))
        assertEquals(BackgroundInfographicStyle.CIRCLES, BackgroundInfographicStyle.fromId("fold_geometry"))

        assertEquals(BackgroundInfographicScope.EDITOR_ONLY, BackgroundInfographicScope.fromId("editor_only"))
        assertEquals(BackgroundInfographicScope.BOTH, BackgroundInfographicScope.fromId("invalid_scope"))

        assertEquals(BackgroundInfographicImageFit.TILE, BackgroundInfographicImageFit.fromId("tile"))
        assertEquals(BackgroundInfographicImageFit.COVER, BackgroundInfographicImageFit.fromId("invalid_fit"))

        val customFallback = BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.SPACE,
            scope = BackgroundInfographicScope.HOME_ONLY,
            opacity = 0.34f,
            scale = 1.25f,
            tintWithTheme = false,
            imageFit = BackgroundInfographicImageFit.CONTAIN,
            animateMotion = false
        )
        assertEquals(customFallback, BackgroundInfographicConfig.fromJson(null, customFallback))
    }

    @Test
    fun liveTonalGlow_rendersStandaloneOrBehindPatternsRespectingScope() {
        val glowOnly = BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.NONE,
            scope = BackgroundInfographicScope.HOME_ONLY,
            tonalGlowEnabled = true,
            tonalGlowBackgroundColor = 0xFF0F172AL,
            tonalGlowColor = 0xFF14B8A6L,
            tonalGlowIntensity = 0.62f
        )

        assertTrue(glowOnly.isEnabled)
        assertFalse(glowOnly.hasRenderablePattern)
        assertTrue(glowOnly.shouldRenderOn(BackgroundInfographicTarget.HOME))
        assertFalse(glowOnly.shouldRenderOn(BackgroundInfographicTarget.EDITOR))
        assertTrue(glowOnly.shouldRenderOn(BackgroundInfographicTarget.PREVIEW))
    }

    @Test
    fun liveTonalGlow_backgroundAndGlowColorsCustomizeIndependentlyAndResetCleanly() {
        val customized = BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.GRID,
            tonalGlowEnabled = true,
            tonalGlowBackgroundColor = 0xFF140E26L,
            tonalGlowColor = 0xFFF43F5EL,
            tonalGlowIntensity = 0.80f
        )

        assertTrue(customized.hasCustomTonalGlowAppearance)
        assertEquals(0xFF140E26L, customized.tonalGlowBackgroundColor)
        assertEquals(0xFFF43F5EL, customized.tonalGlowColor)

        val reset = customized.resetTonalGlowAppearance()
        assertTrue(reset.tonalGlowEnabled)
        assertEquals(BackgroundInfographicStyle.GRID, reset.style)
        assertNull(reset.tonalGlowBackgroundColor)
        assertEquals(BackgroundInfographicConfig.DEFAULT_TONAL_GLOW_COLOR, reset.tonalGlowColor)
        assertEquals(BackgroundInfographicConfig.DEFAULT_TONAL_GLOW_INTENSITY, reset.tonalGlowIntensity, 0.0001f)
        assertFalse(reset.hasCustomTonalGlowAppearance)
    }

    @Test
    fun liveTonalGlow_sanitizesIntensityAndParsesJsonIncludingAutoBackground() {
        val dirty = BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.CIRCLES,
            tonalGlowEnabled = true,
            tonalGlowBackgroundColor = 0x00112233L,
            tonalGlowColor = 0x00ABCDEFL,
            tonalGlowIntensity = 3.5f
        ).sanitized()

        assertEquals(0xFF112233L, dirty.tonalGlowBackgroundColor)
        assertEquals(0xFFABCDEFL, dirty.tonalGlowColor)
        assertEquals(BackgroundInfographicConfig.MAX_TONAL_GLOW_INTENSITY, dirty.tonalGlowIntensity, 0.0001f)

        val lowIntensity = dirty.copy(tonalGlowIntensity = -2f).sanitized()
        assertEquals(BackgroundInfographicConfig.MIN_TONAL_GLOW_INTENSITY, lowIntensity.tonalGlowIntensity, 0.0001f)

        val nanIntensity = dirty.copy(tonalGlowIntensity = Float.NaN).sanitized()
        assertEquals(
            BackgroundInfographicConfig.DEFAULT_TONAL_GLOW_INTENSITY,
            nanIntensity.tonalGlowIntensity,
            0.0001f
        )

        val backedJson = mapJsonObject(
            mapOf(
                "style" to "circles",
                "scope" to "both",
                "opacity" to 0.30,
                "scale" to 1.0,
                "tintWithTheme" to true,
                "customImagePath" to "",
                "imageFit" to "cover",
                "animateMotion" to true,
                "tonalGlowEnabled" to true,
                "tonalGlowBackgroundColor" to 0x00112233L,
                "tonalGlowColor" to 0x00ABCDEFL,
                "tonalGlowIntensity" to 3.5
            )
        )
        val parsed = BackgroundInfographicConfig.fromJson(backedJson)
        assertEquals(dirty, parsed)

        val autoBgJson = mapJsonObject(
            mapOf(
                "style" to "none",
                "tonalGlowEnabled" to true,
                "tonalGlowBackgroundColor" to org.json.JSONObject.NULL,
                "tonalGlowColor" to 0xFF14B8A6L,
                "tonalGlowIntensity" to 0.55
            )
        )
        val parsedAutoBg = BackgroundInfographicConfig.fromJson(autoBgJson)
        assertTrue(parsedAutoBg.tonalGlowEnabled)
        assertNull(parsedAutoBg.tonalGlowBackgroundColor)
        assertEquals(0xFF14B8A6L, parsedAutoBg.tonalGlowColor)
        assertEquals(0.55f, parsedAutoBg.tonalGlowIntensity, 0.0001f)
    }

    private fun mapJsonObject(values: Map<String, Any?>): org.json.JSONObject {
        return object : org.json.JSONObject() {
            override fun has(name: String?): Boolean = name != null && values.containsKey(name)
            override fun isNull(name: String?): Boolean = name == null || !values.containsKey(name) ||
                values[name] == null || values[name] == NULL
            override fun optBoolean(name: String?, fallback: Boolean): Boolean =
                (values[name] as? Boolean) ?: fallback
            override fun optLong(name: String?, fallback: Long): Long =
                (values[name] as? Number)?.toLong() ?: fallback
            override fun optLong(name: String?): Long = optLong(name, 0L)
            override fun optDouble(name: String?, fallback: Double): Double =
                (values[name] as? Number)?.toDouble() ?: fallback
            override fun optString(name: String?, fallback: String): String =
                (values[name] as? String) ?: fallback
        }
    }
}
