package com.example

import androidx.compose.ui.unit.dp
import com.example.ui.theme.AdaptiveLayoutMath
import com.example.ui.theme.computeStudioAdaptiveMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutMetricsTest {

    @Test
    fun smallSmartphoneLandscape_enablesCompactSplitPaneTwoColumnsAndMinTouchTarget() {
        // Classic small smartphone in landscape (~533x320dp or 640x360dp)
        val tinyLandscape = computeStudioAdaptiveMetrics(widthDp = 533.dp, heightDp = 320.dp)
        assertTrue(tinyLandscape.isLandscape)
        assertTrue(tinyLandscape.isCompactHeight)
        assertTrue(tinyLandscape.isUltraCompactHeight)
        assertTrue(tinyLandscape.isSmallPhoneLandscape)
        assertTrue("533dp landscape should enable 2-pane split layout", tinyLandscape.supportsSplitPane)
        assertEquals(2, tinyLandscape.suggestedGridColumns)
        assertEquals(48.dp, tinyLandscape.compactButtonHeight)
        assertTrue(tinyLandscape.dialogMaxHeightFraction >= 0.94f)
        assertTrue(tinyLandscape.dialogMaxWidth <= 493.dp)

        val compactPhoneLandscape = AdaptiveLayoutMath.computeProfile(widthDp = 640f, heightDp = 360f)
        assertTrue(compactPhoneLandscape.isLandscape)
        assertTrue(compactPhoneLandscape.isSmallPhoneLandscape)
        assertTrue(compactPhoneLandscape.supportsSplitPane)
        assertEquals(2, compactPhoneLandscape.suggestedGridColumns)
    }

    @Test
    fun largeSmartphoneLandscape_enablesSplitPaneAndCompactHeightOptimization() {
        val largePhoneLandscape = computeStudioAdaptiveMetrics(widthDp = 844.dp, heightDp = 390.dp)
        assertTrue(largePhoneLandscape.isLandscape)
        assertTrue(largePhoneLandscape.isCompactHeight)
        assertFalse(largePhoneLandscape.isExpandedTablet) // short vertical phone height
        assertTrue(largePhoneLandscape.supportsSplitPane)
        assertEquals(2, largePhoneLandscape.suggestedGridColumns)
        assertEquals(720.dp, largePhoneLandscape.dialogMaxWidth)
    }

    @Test
    fun portraitSmartphone_usesSingleColumnAndStandardHeights() {
        val portrait = computeStudioAdaptiveMetrics(widthDp = 390.dp, heightDp = 844.dp)
        assertFalse(portrait.isLandscape)
        assertFalse(portrait.isCompactHeight)
        assertFalse(portrait.isSmallPhoneLandscape)
        assertTrue(portrait.isCompactWidth)
        assertFalse(portrait.supportsSplitPane)
        assertEquals(1, portrait.suggestedGridColumns)
        assertEquals(480.dp, portrait.dialogMaxWidth)
    }

    @Test
    fun tabletLandscape_activatesExpandedThreeColumnLayout() {
        val tablet = computeStudioAdaptiveMetrics(widthDp = 1024.dp, heightDp = 768.dp)
        assertTrue(tablet.isLandscape)
        assertFalse(tablet.isCompactHeight)
        assertFalse(tablet.isSmallPhoneLandscape)
        assertTrue(tablet.isExpandedTablet)
        assertTrue(tablet.supportsSplitPane)
        assertEquals(3, tablet.suggestedGridColumns)
        assertEquals(720.dp, tablet.dialogMaxWidth)
    }
}
