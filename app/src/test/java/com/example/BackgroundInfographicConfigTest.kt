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
}
