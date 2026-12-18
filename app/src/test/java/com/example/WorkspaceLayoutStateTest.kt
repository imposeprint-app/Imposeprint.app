package com.example

import com.example.model.WorkspaceButtonGroup
import com.example.model.WorkspaceElementSize
import com.example.model.WorkspaceLayoutConfig
import com.example.model.WorkspaceLayoutPreset
import com.example.model.WorkspaceModuleId
import com.example.model.WorkspaceModuleSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceLayoutStateTest {

    @Test
    fun moveModuleUpAndDownReordersSafely() {
        val start = WorkspaceLayoutConfig.DEFAULT
        val movedUp = start.moveModuleUp(WorkspaceModuleId.BOTTOM_DOCK)
        assertEquals(
            listOf(
                WorkspaceModuleId.TOP_HEADER,
                WorkspaceModuleId.MODE_SWITCHER,
                WorkspaceModuleId.PAGES_STRIP,
                WorkspaceModuleId.BOTTOM_DOCK,
                WorkspaceModuleId.SHEET_CANVAS
            ),
            movedUp.normalizedOrder()
        )
        // Moving top item up is a no-op
        assertEquals(start.normalizedOrder(), start.moveModuleUp(WorkspaceModuleId.TOP_HEADER).normalizedOrder())
        // Moving back down restores default order
        assertEquals(start.normalizedOrder(), movedUp.moveModuleDown(WorkspaceModuleId.BOTTOM_DOCK).normalizedOrder())
    }

    @Test
    fun dragDropMoveModuleToIndexAndDeleteRestoreWorkCleanly() {
        val start = WorkspaceLayoutConfig.DEFAULT
        // Drag Bottom Dock directly to the top slot (index 0)
        val dockAtTop = start.moveModuleToIndex(WorkspaceModuleId.BOTTOM_DOCK, 0)
        assertEquals(WorkspaceModuleId.BOTTOM_DOCK, dockAtTop.normalizedOrder().first())
        assertFalse(dockAtTop.isMinimized(WorkspaceModuleId.BOTTOM_DOCK))

        // Drag Top Header directly to the bottom slot
        val headerAtBottom = dockAtTop.moveModuleToIndex(WorkspaceModuleId.TOP_HEADER, 4)
        assertEquals(WorkspaceModuleId.TOP_HEADER, headerAtBottom.normalizedOrder().last())

        // Delete a module via the minus badge, then drop it back into a slot to restore & place it
        val deleted = start.deleteModule(WorkspaceModuleId.PAGES_STRIP)
        assertTrue(deleted.isMinimized(WorkspaceModuleId.PAGES_STRIP))
        val reDropped = deleted.moveModuleToIndex(WorkspaceModuleId.PAGES_STRIP, 1)
        assertFalse(reDropped.isMinimized(WorkspaceModuleId.PAGES_STRIP))
        assertEquals(WorkspaceModuleId.PAGES_STRIP, reDropped.normalizedOrder()[1])
    }

    @Test
    fun cornerDragElementResizeRevealsTextLabelAndClampsBounds() {
        val iconDefault = WorkspaceElementSize.DEFAULT_ICON_BUTTON
        assertFalse("Default icon button starts icon-only", iconDefault.showsTextLabel)

        var cfg = WorkspaceLayoutConfig.DEFAULT
        // Drag corner wider by +48dp -> exceeds 82dp threshold and reveals descriptive label!
        cfg = cfg.resizeElement("top_settings", deltaWidthDp = 48f, deltaHeightDp = 6f, baseSize = iconDefault)
        val expanded = cfg.elementSizeOf("top_settings")!!
        assertTrue("Expanded icon button should reveal text label", expanded.showsTextLabel)
        assertEquals(92f, expanded.widthDp, 0.01f)
        assertEquals(50f, expanded.heightDp, 0.01f)

        // Drag corner narrower by -40dp -> shrinks back below threshold to icon-only
        cfg = cfg.resizeElement("top_settings", deltaWidthDp = -40f, deltaHeightDp = -4f, baseSize = iconDefault)
        val shrunk = cfg.elementSizeOf("top_settings")!!
        assertFalse("Shrunk button should hide text label again", shrunk.showsTextLabel)
        assertEquals(52f, shrunk.widthDp, 0.01f)

        // Extreme drags clamp safely to min/max bounds
        val maxClamped = cfg.resizeElement("top_settings", deltaWidthDp = 500f, deltaHeightDp = 300f, baseSize = iconDefault)
            .elementSizeOf("top_settings")!!
        assertEquals(WorkspaceElementSize.MAX_WIDTH_DP, maxClamped.widthDp, 0.01f)
        assertEquals(WorkspaceElementSize.MAX_HEIGHT_DP, maxClamped.heightDp, 0.01f)

        val minClamped = cfg.resizeElement("top_settings", deltaWidthDp = -500f, deltaHeightDp = -300f, baseSize = iconDefault)
            .elementSizeOf("top_settings")!!
        assertEquals(WorkspaceElementSize.MIN_WIDTH_DP, minClamped.widthDp, 0.01f)
        assertEquals(WorkspaceElementSize.MIN_HEIGHT_DP, minClamped.heightDp, 0.01f)

        // Clearing custom element size resets cleanly
        assertNull(cfg.clearElementSize("top_settings").elementSizeOf("top_settings"))
    }

    @Test
    fun draggableButtonGroupsContainNonEmptyUniqueItems() {
        assertTrue(WorkspaceButtonGroup.entries.isNotEmpty())
        WorkspaceButtonGroup.entries.forEach { group ->
            assertTrue("${group.id} should contain multiple items", group.itemIds.size >= 3)
            assertEquals(group.itemIds.size, group.itemIds.distinct().size)
        }
    }

    @Test
    fun minimiseAndRestoreAndEngageSpotlightWorkCorrectly() {
        val base = WorkspaceLayoutConfig.DEFAULT
        val minimized = base.toggleMinimized(WorkspaceModuleId.PAGES_STRIP)
        assertTrue(minimized.isMinimized(WorkspaceModuleId.PAGES_STRIP))
        assertFalse(minimized.isMinimized(WorkspaceModuleId.BOTTOM_DOCK))

        // Engaging Bottom Dock spotlights Bottom Dock + Canvas while hiding non-engaged chrome
        val engaged = minimized.toggleEngaged(WorkspaceModuleId.BOTTOM_DOCK)
        assertTrue(engaged.isEngaged(WorkspaceModuleId.BOTTOM_DOCK))
        assertFalse(engaged.isMinimized(WorkspaceModuleId.BOTTOM_DOCK))
        assertFalse(engaged.isMinimized(WorkspaceModuleId.SHEET_CANVAS))
        assertTrue(engaged.isMinimized(WorkspaceModuleId.TOP_HEADER))
        assertTrue(engaged.isMinimized(WorkspaceModuleId.MODE_SWITCHER))

        // Restoring Top Header clears incompatible engage state and restores it
        val restored = engaged.restoreModule(WorkspaceModuleId.TOP_HEADER)
        assertNull(restored.engagedModule)
        assertFalse(restored.isMinimized(WorkspaceModuleId.TOP_HEADER))
    }

    @Test
    fun resizeAndCanvasAndInspectorBoundsClampCleanly() {
        var cfg = WorkspaceLayoutConfig.DEFAULT
        assertEquals(WorkspaceModuleSize.NORMAL, cfg.sizeOf(WorkspaceModuleId.TOP_HEADER))
        cfg = cfg.cycleSize(WorkspaceModuleId.TOP_HEADER)
        assertEquals(WorkspaceModuleSize.EXPANDED, cfg.sizeOf(WorkspaceModuleId.TOP_HEADER))
        cfg = cfg.cycleSize(WorkspaceModuleId.TOP_HEADER)
        assertEquals(WorkspaceModuleSize.COMPACT, cfg.sizeOf(WorkspaceModuleId.TOP_HEADER))

        assertEquals(2.20f, cfg.adjustCanvasWeight(9.0f).canvasWeight, 0.0001f)
        assertEquals(0.65f, cfg.adjustCanvasWeight(0.1f).canvasWeight, 0.0001f)
        assertEquals(440f, cfg.adjustInspectorWidth(900f).inspectorWidthDp, 0.0001f)
        assertEquals(240f, cfg.adjustInspectorWidth(80f).inspectorWidthDp, 0.0001f)
        assertTrue(cfg.toggleInspectorSide().inspectorOnLeft)
    }

    @Test
    fun presetsAndNullJsonFallbackProduceValidConfigurations() {
        val oneHand = WorkspaceLayoutConfig.fromPreset(WorkspaceLayoutPreset.ONE_HAND_BOTTOM)
        assertEquals(WorkspaceModuleId.SHEET_CANVAS, oneHand.normalizedOrder().first())
        assertEquals(WorkspaceModuleId.TOP_HEADER, oneHand.normalizedOrder().last())
        assertEquals(WorkspaceModuleSize.COMPACT, oneHand.sizeOf(WorkspaceModuleId.TOP_HEADER))
        assertEquals(WorkspaceModuleSize.EXPANDED, oneHand.sizeOf(WorkspaceModuleId.SHEET_CANVAS))

        val canvasMax = WorkspaceLayoutConfig.fromPreset(WorkspaceLayoutPreset.CANVAS_MAX)
        assertEquals(WorkspaceModuleId.SHEET_CANVAS, canvasMax.engagedModule)
        assertTrue(canvasMax.isExplicitlyMinimized(WorkspaceModuleId.MODE_SWITCHER))
        assertTrue(canvasMax.isExplicitlyMinimized(WorkspaceModuleId.PAGES_STRIP))
        assertTrue(canvasMax.canvasWeight > 1.5f)

        val compactPro = WorkspaceLayoutConfig.fromPreset(WorkspaceLayoutPreset.COMPACT_PRO)
        assertEquals(WorkspaceModuleSize.COMPACT, compactPro.sizeOf(WorkspaceModuleId.TOP_HEADER))
        assertEquals(WorkspaceModuleSize.COMPACT, compactPro.sizeOf(WorkspaceModuleId.BOTTOM_DOCK))
        assertEquals(WorkspaceModuleSize.EXPANDED, compactPro.sizeOf(WorkspaceModuleId.SHEET_CANVAS))

        // Null JSON falls back safely to DEFAULT
        assertEquals(WorkspaceLayoutConfig.DEFAULT, WorkspaceLayoutConfig.fromJsonObject(null))
    }
}
