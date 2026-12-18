package com.example

import com.example.model.ExpressiveMorphConfig
import com.example.model.ExpressiveMorphUiSection
import com.example.ui.theme.ExpressiveButtonMorphState
import com.example.ui.theme.ExpressivePolygonMath
import com.example.ui.theme.ExpressivePolygonShape
import com.example.ui.theme.ExpressiveShapeCycleRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

class ExpressiveShapeMorphTest {

    @Test
    fun allSixteenPolygonsStayWithinValidRoundedBounds() {
        assertEquals(16, ExpressivePolygonShape.entries.size)
        val step = (2.0 * PI / 64.0).toFloat()
        ExpressivePolygonShape.entries.forEach { shape ->
            for (i in 0 until 64) {
                val r = ExpressivePolygonMath.normalizedRadius(shape, i * step)
                assertTrue(
                    "Radius for $shape at step $i should be in [0.55..1.0], was $r",
                    r in 0.55f..1.0f
                )
            }
        }
    }

    @Test
    fun excludedShapesAreNotPresentInVocabulary() {
        val names = ExpressivePolygonShape.entries.map { it.name.uppercase() }
        val labels = ExpressivePolygonShape.entries.map { it.label.uppercase() }
        assertTrue(names.none { "SHIELD" in it || "BADGE" in it || "CLOVER" in it })
        assertTrue(labels.none { "SHIELD" in it || "BADGE" in it || "CLOVER" in it || "4-LEAF" in it })
    }

    @Test
    fun circleHasConstantRadiusAndStarOscillatesFiveTimes() {
        val r0 = ExpressivePolygonMath.normalizedRadius(ExpressivePolygonShape.CIRCLE, 0f)
        val rQuarter = ExpressivePolygonMath.normalizedRadius(ExpressivePolygonShape.CIRCLE, (PI / 2.0).toFloat())
        assertEquals(r0, rQuarter, 0.0001f)

        val peak = ExpressivePolygonMath.normalizedRadius(ExpressivePolygonShape.STAR_5, (-PI / 2.0).toFloat())
        val valley = ExpressivePolygonMath.normalizedRadius(ExpressivePolygonShape.STAR_5, (-PI / 2.0 + PI / 5.0).toFloat())
        assertTrue("Star peak ($peak) should exceed valley ($valley)", peak > valley + 0.15f)
    }

    @Test
    fun morphedRadiusInterpolatesSmoothlyBetweenShapes() {
        val angle = 0.42f
        val from = ExpressivePolygonShape.CIRCLE
        val to = ExpressivePolygonShape.HEXAGON
        val rFrom = ExpressivePolygonMath.normalizedRadius(from, angle)
        val rTo = ExpressivePolygonMath.normalizedRadius(to, angle)

        assertEquals(rFrom, ExpressivePolygonMath.morphedRadius(from, to, 0f, angle), 0.0001f)
        assertEquals(rTo, ExpressivePolygonMath.morphedRadius(from, to, 1f, angle), 0.0001f)
        assertEquals((rFrom + rTo) / 2f, ExpressivePolygonMath.morphedRadius(from, to, 0.5f, angle), 0.0001f)
    }

    @Test
    fun touchCycleIncludesDiverseRoundedPolygons() {
        val cycle = ExpressivePolygonShape.TOUCH_CYCLE
        assertEquals(16, cycle.size)
        assertTrue(ExpressivePolygonShape.STAR_4 in cycle)
        assertTrue(ExpressivePolygonShape.STAR_5 in cycle)
        assertTrue(ExpressivePolygonShape.STAR_6 in cycle)
        assertTrue(ExpressivePolygonShape.STAR_8 in cycle)
        assertTrue(ExpressivePolygonShape.CIRCLE in cycle)
        assertTrue(ExpressivePolygonShape.SQUIRCLE in cycle)
        assertTrue(ExpressivePolygonShape.ROUNDED_SQUARE in cycle)
        assertTrue(ExpressivePolygonShape.SOFT_TRIANGLE in cycle)
        assertTrue(ExpressivePolygonShape.PENTAGON in cycle)
        assertTrue(ExpressivePolygonShape.HEXAGON in cycle)
        assertTrue(ExpressivePolygonShape.HEPTAGON in cycle)
        assertTrue(ExpressivePolygonShape.OCTAGON in cycle)
        assertTrue(ExpressivePolygonShape.DIAMOND in cycle)
        assertTrue(ExpressivePolygonShape.FLOWER_12 in cycle)
        assertTrue(ExpressivePolygonShape.PEBBLE_ARCH in cycle)
        assertTrue(ExpressivePolygonShape.ROUNDED_RECTANGLE in ExpressivePolygonShape.WIDE_CHIP_CYCLE)

        val diff = (0 until 32).sumOf { idx ->
            val a = (idx * 2.0 * PI / 32.0).toFloat()
            abs(
                ExpressivePolygonMath.normalizedRadius(ExpressivePolygonShape.PENTAGON, a) -
                    ExpressivePolygonMath.normalizedRadius(ExpressivePolygonShape.HEXAGON, a)
            ).toDouble()
        }
        assertTrue("Pentagon and Hexagon should have distinct geometry", diff > 0.1)
    }

    @Test
    fun expressiveShapesApplyOnlyToInteractedElementsAndPersistUntilNextTap() {
        val cycleA = ExpressiveShapeCycleRegistry.buildShuffledCycle("top_settings", seedSalt = 42L)
        val cycleB = ExpressiveShapeCycleRegistry.buildShuffledCycle("top_export", seedSalt = 42L)
        val cycleC = ExpressiveShapeCycleRegistry.buildShuffledCycle("bottom_rotate", seedSalt = 42L)

        assertEquals(ExpressivePolygonShape.entries.toSet(), cycleA.toSet())
        assertNotEquals(cycleA, cycleB)
        assertNotEquals(cycleB, cycleC)

        // Both buttons start untouched in their calm resting shape (NO expressive morph yet!)
        val buttonA = ExpressiveButtonMorphState(cycle = cycleA, restShape = ExpressivePolygonShape.CIRCLE)
        val buttonB = ExpressiveButtonMorphState(cycle = cycleB, restShape = ExpressivePolygonShape.CIRCLE)
        assertFalse(buttonA.hasInteracted)
        assertFalse(buttonB.hasInteracted)
        assertEquals(ExpressivePolygonShape.CIRCLE, buttonA.currentShape)
        assertEquals(ExpressivePolygonShape.CIRCLE, buttonB.currentShape)

        // Interacting with button A ONLY morphs button A — button B remains untouched!
        buttonA.advanceToNextShape()
        assertTrue(buttonA.hasInteracted)
        assertNotEquals("First click must visibly morph away from rest shape", ExpressivePolygonShape.CIRCLE, buttonA.currentShape)
        assertFalse("Untouched button B must remain uninteracted", buttonB.hasInteracted)
        assertEquals("Untouched button B must stay in resting shape", ExpressivePolygonShape.CIRCLE, buttonB.currentShape)

        // Button A stays in its morphed shape until tapped again
        val morphedOnce = buttonA.currentShape
        assertEquals(morphedOnce, buttonA.currentShape)

        // Tapping button A again advances to the next shape in its cycle
        buttonA.advanceToNextShape()
        assertNotEquals(morphedOnce, buttonA.currentShape)

        // Resetting returns button A cleanly to its resting shape
        buttonA.resetToRest()
        assertFalse(buttonA.hasInteracted)
        assertEquals(ExpressivePolygonShape.CIRCLE, buttonA.currentShape)
    }

    @Test
    fun morphPolicySupportsGlobalStopSectionBlockingAndPerButtonBlocking() {
        val defaultCfg = ExpressiveMorphConfig.DEFAULT
        assertFalse(defaultCfg.isBlocked("top_settings"))
        assertFalse(defaultCfg.isBlocked("bottom_rotate"))

        // 1. Stopping it completely blocks every UI section & button
        val stopped = defaultCfg.setGlobalEnabled(false)
        assertTrue(stopped.isBlocked("top_settings"))
        assertTrue(stopped.isBlocked("bottom_rotate"))
        assertTrue(stopped.isBlocked("mode_impose"))
        assertTrue(stopped.isBlocked("dock_margins_btn"))

        // 2. Blocking a specific UI section blocks all buttons in that section only
        val blockTopBar = defaultCfg.toggleSectionBlocked(ExpressiveMorphUiSection.TOP_BAR)
        assertTrue(blockTopBar.isBlocked("top_settings"))
        assertTrue(blockTopBar.isBlocked("top_export"))
        assertTrue(blockTopBar.isBlocked("landscape_top_settings"))
        assertFalse("Other sections remain allowed", blockTopBar.isBlocked("bottom_rotate"))
        assertFalse("Other sections remain allowed", blockTopBar.isBlocked("mode_impose"))

        // 3. Blocking a specific button blocks only that button (across aliases) without blocking siblings
        val blockSettings = defaultCfg.toggleElementBlocked("top_settings")
        assertTrue(blockSettings.isBlocked("top_settings"))
        assertTrue(blockSettings.isBlocked("bottom_settings"))
        assertTrue(blockSettings.isBlocked("settings"))
        assertFalse("Sibling top bar button stays allowed", blockSettings.isBlocked("top_export"))
        assertFalse("Other bottom dock button stays allowed", blockSettings.isBlocked("bottom_rotate"))

        // Blocking Margins button specifically
        val blockMargins = defaultCfg.toggleElementBlocked("margins")
        assertTrue(blockMargins.isBlocked("dock_margins_btn"))
        assertFalse(blockMargins.isBlocked("bottom_crop"))

        // Clearing all blocks restores default freedom
        val cleared = blockTopBar.toggleElementBlocked("bottom_rotate").clearAllBlocks()
        assertEquals(0, cleared.blockedRuleCount)
        assertFalse(cleared.isBlocked("top_settings"))
        assertFalse(cleared.isBlocked("bottom_rotate"))

        // Null JSON fallback returns DEFAULT safely
        assertEquals(ExpressiveMorphConfig.DEFAULT, ExpressiveMorphConfig.fromJsonObject(null))
    }
}
