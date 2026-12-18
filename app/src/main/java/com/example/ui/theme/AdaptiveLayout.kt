package com.example.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Window-dimension-aware adaptive layout metrics covering every portrait, compact smartphone landscape,
 * large phone landscape, foldable split-screen, and expanded tablet configuration.
 */
@Immutable
data class StudioAdaptiveMetrics(
    val widthDp: Dp = 411.dp,
    val heightDp: Dp = 891.dp,
    val isLandscape: Boolean = false,
    val isCompactHeight: Boolean = false,
    val isUltraCompactHeight: Boolean = false,
    val isSmallPhoneLandscape: Boolean = false,
    val isCompactWidth: Boolean = true,
    val isExpandedTablet: Boolean = false,
    val supportsSplitPane: Boolean = false,
    val suggestedGridColumns: Int = 1,
    val topBarCompact: Boolean = false,
    val paneHorizontalPadding: Dp = 16.dp,
    val paneVerticalSpacing: Dp = 12.dp,
    val dialogMaxWidth: Dp = 480.dp,
    val dialogMaxHeightFraction: Float = 0.88f,
    val compactButtonHeight: Dp = 48.dp
)

object AdaptiveLayoutMath {
    data class RawProfile(
        val isLandscape: Boolean,
        val isCompactHeight: Boolean,
        val isUltraCompactHeight: Boolean,
        val isSmallPhoneLandscape: Boolean,
        val isCompactWidth: Boolean,
        val isExpandedTablet: Boolean,
        val supportsSplitPane: Boolean,
        val suggestedGridColumns: Int
    )

    fun computeProfile(widthDp: Float, heightDp: Float): RawProfile {
        val landscape = widthDp > heightDp + 20f
        val compactHeight = heightDp < 480f
        val ultraCompactHeight = heightDp < 380f
        val compactWidth = widthDp < 600f
        val smallPhoneLandscape = landscape && (widthDp < 740f || compactHeight)
        val expandedTablet = widthDp >= 840f && heightDp >= 520f
        val splitPane = (landscape && widthDp >= 480f) || widthDp >= 680f
        val gridCols = when {
            widthDp >= 900f -> 3
            (landscape && widthDp >= 500f) || widthDp >= 600f -> 2
            else -> 1
        }
        return RawProfile(
            isLandscape = landscape,
            isCompactHeight = compactHeight,
            isUltraCompactHeight = ultraCompactHeight,
            isSmallPhoneLandscape = smallPhoneLandscape,
            isCompactWidth = compactWidth,
            isExpandedTablet = expandedTablet,
            supportsSplitPane = splitPane,
            suggestedGridColumns = gridCols
        )
    }
}

val LocalStudioAdaptiveMetrics = staticCompositionLocalOf { StudioAdaptiveMetrics() }

fun computeStudioAdaptiveMetrics(
    widthDp: Dp,
    heightDp: Dp,
    windowSizeClass: WindowSizeClass? = null
): StudioAdaptiveMetrics {
    val raw = AdaptiveLayoutMath.computeProfile(widthDp.value, heightDp.value)
    val isWideFromWsc = windowSizeClass?.widthSizeClass == WindowWidthSizeClass.Expanded
    val effectiveExpanded = raw.isExpandedTablet || (isWideFromWsc && !raw.isCompactHeight)
    val horizontalPad = when {
        raw.isCompactHeight && widthDp < 640.dp -> 10.dp
        raw.isCompactHeight -> 12.dp
        raw.isLandscape -> 16.dp
        else -> 16.dp
    }
    val verticalGap = when {
        raw.isUltraCompactHeight -> 6.dp
        raw.isCompactHeight -> 8.dp
        else -> 12.dp
    }
    val dialogMaxW = when {
        raw.isLandscape && widthDp >= 780.dp -> 720.dp
        raw.isLandscape && widthDp >= 520.dp -> (widthDp - 40.dp).coerceAtMost(660.dp)
        else -> 480.dp
    }
    val dialogHeightFrac = when {
        raw.isUltraCompactHeight -> 0.96f
        raw.isCompactHeight -> 0.94f
        else -> 0.88f
    }
    return StudioAdaptiveMetrics(
        widthDp = widthDp,
        heightDp = heightDp,
        isLandscape = raw.isLandscape,
        isCompactHeight = raw.isCompactHeight,
        isUltraCompactHeight = raw.isUltraCompactHeight,
        isSmallPhoneLandscape = raw.isSmallPhoneLandscape,
        isCompactWidth = raw.isCompactWidth,
        isExpandedTablet = effectiveExpanded,
        supportsSplitPane = raw.supportsSplitPane,
        suggestedGridColumns = raw.suggestedGridColumns,
        topBarCompact = raw.isCompactHeight,
        paneHorizontalPadding = horizontalPad,
        paneVerticalSpacing = verticalGap,
        dialogMaxWidth = dialogMaxW,
        dialogMaxHeightFraction = dialogHeightFrac,
        compactButtonHeight = 48.dp
    )
}

@Composable
fun ProvideAdaptiveLayoutMetrics(
    windowSizeClass: WindowSizeClass? = null,
    modifier: Modifier = Modifier.fillMaxSize(),
    content: @Composable (StudioAdaptiveMetrics) -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        val metrics = remember(maxWidth, maxHeight, windowSizeClass) {
            computeStudioAdaptiveMetrics(maxWidth, maxHeight, windowSizeClass)
        }
        CompositionLocalProvider(LocalStudioAdaptiveMetrics provides metrics) {
            content(metrics)
        }
    }
}
