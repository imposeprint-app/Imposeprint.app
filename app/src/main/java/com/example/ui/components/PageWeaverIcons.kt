package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Cohesive 24×24 Material-proportioned custom vector icon kit for Page Weaver's
 * prepress and imposition workflows.
 *
 * All icons are lazily built once and reused across compositions with zero runtime allocations.
 * Uses Color.Black fill/stroke so Compose Material3 Icon(tint = ...) tints them accurately.
 */
object PageWeaverIcons {

    private val Ink = SolidColor(Color.Black)

    private fun buildIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = "PageWeaver.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    /** Helper to draw a rounded rectangle path inside a 24x24 viewport. */
    private fun PathBuilder.roundedRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        r: Float
    ) {
        val rr = r.coerceAtMost(minOf((right - left) / 2f, (bottom - top) / 2f))
        moveTo(left + rr, top)
        lineTo(right - rr, top)
        quadTo(right, top, right, top + rr)
        lineTo(right, bottom - rr)
        quadTo(right, bottom, right - rr, bottom)
        lineTo(left + rr, bottom)
        quadTo(left, bottom, left, bottom - rr)
        lineTo(left, top + rr)
        quadTo(left, top, left + rr, top)
        close()
    }

    /** 1-Up: Single full sheet with editorial header & body rule lines. */
    val OneUpSheet: ImageVector by lazy {
        buildIcon("OneUpSheet") {
            // Outer sheet frame
            path(
                stroke = Ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                roundedRect(4.5f, 2.5f, 19.5f, 21.5f, 2.4f)
            }
            // Title bar
            path(fill = Ink) {
                roundedRect(7.5f, 6.2f, 15.5f, 8.2f, 0.9f)
            }
            // Body lines
            path(fill = Ink, fillAlpha = 0.65f) {
                roundedRect(7.5f, 10.6f, 16.5f, 12.2f, 0.8f)
                roundedRect(7.5f, 14.0f, 16.5f, 15.6f, 0.8f)
                roundedRect(7.5f, 17.4f, 13.5f, 19.0f, 0.8f)
            }
        }
    }

    /** 2-Up Side-by-Side: Two horizontal spread panels separated by a center crease. */
    val TwoUpSpread: ImageVector by lazy {
        buildIcon("TwoUpSpread") {
            // Left panel
            path(fill = Ink) {
                roundedRect(2.2f, 4.2f, 10.4f, 19.8f, 1.8f)
            }
            // Right panel
            path(fill = Ink) {
                roundedRect(13.6f, 4.2f, 21.8f, 19.8f, 1.8f)
            }
            // Center fold ticks
            path(
                stroke = Ink,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 2.6f)
                lineTo(12f, 5.2f)
                moveTo(12f, 10.2f)
                lineTo(12f, 13.8f)
                moveTo(12f, 18.8f)
                lineTo(12f, 21.4f)
            }
        }
    }

    /** 2-Up Stack: Two vertically stacked pages separated by a horizontal fold line. */
    val TwoUpStack: ImageVector by lazy {
        buildIcon("TwoUpStack") {
            // Top panel
            path(fill = Ink) {
                roundedRect(4.0f, 2.4f, 20.0f, 10.4f, 1.8f)
            }
            // Bottom panel
            path(fill = Ink) {
                roundedRect(4.0f, 13.6f, 20.0f, 21.6f, 1.8f)
            }
            // Center horizontal divider ticks
            path(
                stroke = Ink,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(2.4f, 12f)
                lineTo(5.0f, 12f)
                moveTo(19.0f, 12f)
                lineTo(21.6f, 12f)
            }
        }
    }

    /** 4-Up Grid: Crisp 2×2 imposition sheet tiles. */
    val FourUpGrid: ImageVector by lazy {
        buildIcon("FourUpGrid") {
            path(fill = Ink) {
                roundedRect(2.6f, 2.6f, 10.8f, 10.8f, 2.0f)
                roundedRect(13.2f, 2.6f, 21.4f, 10.8f, 2.0f)
                roundedRect(2.6f, 13.2f, 10.8f, 21.4f, 2.0f)
                roundedRect(13.2f, 13.2f, 21.4f, 21.4f, 2.0f)
            }
        }
    }

    /** 4-Up Grid Outlined: Crisp outlined 2×2 grid for unselected navigation state. */
    val FourUpGridOutlined: ImageVector by lazy {
        buildIcon("FourUpGridOutlined") {
            path(
                stroke = Ink,
                strokeLineWidth = 1.9f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                roundedRect(3.2f, 3.2f, 10.4f, 10.4f, 1.8f)
                roundedRect(13.6f, 3.2f, 20.8f, 10.4f, 1.8f)
                roundedRect(3.2f, 13.6f, 10.4f, 20.8f, 1.8f)
                roundedRect(13.6f, 13.6f, 20.8f, 20.8f, 1.8f)
            }
        }
    }

    /** 6-Up Grid: Crisp 3×2 imposition grid. */
    val SixUpGrid: ImageVector by lazy {
        buildIcon("SixUpGrid") {
            val cols = listOf(2.2f to 7.6f, 9.3f to 14.7f, 16.4f to 21.8f)
            val rows = listOf(3.8f to 11.1f, 12.9f to 20.2f)
            path(fill = Ink) {
                rows.forEach { (t, b) ->
                    cols.forEach { (l, r) ->
                        roundedRect(l, t, r, b, 1.4f)
                    }
                }
            }
        }
    }

    /** 8-Up Grid: Crisp 4×2 8-piece imposition grid. */
    val EightUpGrid: ImageVector by lazy {
        buildIcon("EightUpGrid") {
            val cols = listOf(1.8f to 5.8f, 7.2f to 11.2f, 12.8f to 16.8f, 18.2f to 22.2f)
            val rows = listOf(4.2f to 11.1f, 12.9f to 19.8f)
            path(fill = Ink) {
                rows.forEach { (t, b) ->
                    cols.forEach { (l, r) ->
                        roundedRect(l, t, r, b, 1.1f)
                    }
                }
            }
        }
    }

    /** 12-Up Grid: Crisp 4×3 imposition grid. */
    val TwelveUpGrid: ImageVector by lazy {
        buildIcon("TwelveUpGrid") {
            val cols = listOf(2.0f to 5.7f, 7.3f to 11.0f, 13.0f to 16.7f, 18.3f to 22.0f)
            val rows = listOf(3.0f to 7.8f, 9.6f to 14.4f, 16.2f to 21.0f)
            path(fill = Ink) {
                rows.forEach { (t, b) ->
                    cols.forEach { (l, r) ->
                        roundedRect(l, t, r, b, 0.9f)
                    }
                }
            }
        }
    }

    /** 16-Up Grid: Crisp 4×4 imposition grid. */
    val SixteenUpGrid: ImageVector by lazy {
        buildIcon("SixteenUpGrid") {
            val coords = listOf(2.2f to 5.8f, 7.4f to 11.0f, 13.0f to 16.6f, 18.2f to 21.8f)
            path(fill = Ink) {
                coords.forEach { (t, b) ->
                    coords.forEach { (l, r) ->
                        roundedRect(l, t, r, b, 0.85f)
                    }
                }
            }
        }
    }

    /** Booklet Fold: Saddle-stitch folded spread with curved open leaves and spine stitch marks. */
    val BookletFold: ImageVector by lazy {
        buildIcon("BookletFold") {
            // Left & right open curved leaves
            path(
                stroke = Ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Left leaf
                moveTo(12f, 6.2f)
                quadTo(8.5f, 4.2f, 3.0f, 4.6f)
                lineTo(3.0f, 18.2f)
                quadTo(8.5f, 17.8f, 12f, 19.8f)
                // Right leaf
                quadTo(15.5f, 17.8f, 21.0f, 18.2f)
                lineTo(21.0f, 4.6f)
                quadTo(15.5f, 4.2f, 12f, 6.2f)
                close()
                // Center spine
                moveTo(12f, 6.2f)
                lineTo(12f, 19.8f)
            }
            // Saddle-stitch staple dots along the spine
            path(fill = Ink) {
                roundedRect(11.0f, 9.2f, 13.0f, 11.4f, 0.7f)
                roundedRect(11.0f, 14.2f, 13.0f, 16.4f, 0.7f)
            }
            // Editorial lines on left/right spread
            path(fill = Ink, fillAlpha = 0.65f) {
                roundedRect(5.2f, 8.2f, 9.4f, 9.6f, 0.6f)
                roundedRect(5.2f, 11.4f, 8.6f, 12.8f, 0.6f)
                roundedRect(14.6f, 8.2f, 18.8f, 9.6f, 0.6f)
                roundedRect(14.6f, 11.4f, 18.0f, 12.8f, 0.6f)
            }
        }
    }

    /** Mini-Zine Fold: 3-panel accordion zigzag signature representing an 8-fold single-sheet zine. */
    val MiniZineFold: ImageVector by lazy {
        buildIcon("MiniZineFold") {
            path(
                stroke = Ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Accordion tri-fold outer perimeter
                moveTo(2.8f, 6.0f)
                lineTo(8.8f, 4.0f)
                lineTo(15.2f, 6.2f)
                lineTo(21.2f, 4.2f)
                lineTo(21.2f, 18.0f)
                lineTo(15.2f, 20.0f)
                lineTo(8.8f, 17.8f)
                lineTo(2.8f, 19.8f)
                close()
                // Vertical fold creases
                moveTo(8.8f, 4.0f)
                lineTo(8.8f, 17.8f)
                moveTo(15.2f, 6.2f)
                lineTo(15.2f, 20.0f)
            }
            // Center slit indicator (classic 1-sheet zine center cut)
            path(fill = Ink) {
                roundedRect(11.0f, 10.6f, 13.0f, 13.4f, 0.6f)
            }
        }
    }

    /** Cut & Stack: Stacked sheets with a crisp horizontal guillotine trim line. */
    val CutAndStack: ImageVector by lazy {
        buildIcon("CutAndStack") {
            // Top cut block
            path(fill = Ink) {
                roundedRect(3.2f, 3.0f, 20.8f, 9.2f, 1.8f)
            }
            // Guillotine cut dashed guide
            path(
                stroke = Ink,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(2.0f, 12.0f)
                lineTo(5.6f, 12.0f)
                moveTo(8.4f, 12.0f)
                lineTo(12.0f, 12.0f)
                moveTo(14.8f, 12.0f)
                lineTo(18.4f, 12.0f)
                moveTo(20.6f, 12.0f)
                lineTo(22.2f, 12.0f)
            }
            // Bottom stacked half (front + layered offset)
            path(
                stroke = Ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                roundedRect(3.6f, 14.8f, 20.4f, 19.2f, 1.6f)
                moveTo(5.6f, 21.5f)
                lineTo(18.4f, 21.5f)
            }
        }
    }

    /** Step & Repeat: Master label cloned across a 2×2 card/label sheet with accent marker. */
    val StepAndRepeat: ImageVector by lazy {
        buildIcon("StepAndRepeat") {
            // Primary master tile (solid)
            path(fill = Ink) {
                roundedRect(2.6f, 2.6f, 10.8f, 10.8f, 2.0f)
            }
            // Three cloned repeat tiles (crisp outlined)
            path(
                stroke = Ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                roundedRect(13.6f, 3.2f, 20.8f, 10.2f, 1.7f)
                roundedRect(3.2f, 13.6f, 10.2f, 20.8f, 1.7f)
                roundedRect(13.6f, 13.6f, 20.8f, 20.8f, 1.7f)
            }
            // Mini repeat dots inside cloned cells
            path(fill = Ink, fillAlpha = 0.7f) {
                roundedRect(15.6f, 5.8f, 18.8f, 7.6f, 0.7f)
                roundedRect(5.2f, 16.2f, 8.4f, 18.0f, 0.7f)
                roundedRect(15.6f, 16.2f, 18.8f, 18.0f, 0.7f)
            }
        }
    }

    /** Split 1 to N: Single page tiled outward across 4 poster sheets with corner expansion marks. */
    val PosterSplitSingle: ImageVector by lazy {
        buildIcon("PosterSplitSingle") {
            // 4 corner split tiles with open center seam
            path(
                stroke = Ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Top-left bracket
                moveTo(3.0f, 9.2f)
                lineTo(3.0f, 4.4f)
                quadTo(3.0f, 3.0f, 4.4f, 3.0f)
                lineTo(9.2f, 3.0f)
                // Top-right bracket
                moveTo(14.8f, 3.0f)
                lineTo(19.6f, 3.0f)
                quadTo(21.0f, 3.0f, 21.0f, 4.4f)
                lineTo(21.0f, 9.2f)
                // Bottom-left bracket
                moveTo(3.0f, 14.8f)
                lineTo(3.0f, 19.6f)
                quadTo(3.0f, 21.0f, 4.4f, 21.0f)
                lineTo(9.2f, 21.0f)
                // Bottom-right bracket
                moveTo(14.8f, 21.0f)
                lineTo(19.6f, 21.0f)
                quadTo(21.0f, 21.0f, 21.0f, 19.6f)
                lineTo(21.0f, 14.8f)
            }
            // Center single source page being split
            path(fill = Ink) {
                roundedRect(7.4f, 7.4f, 16.6f, 16.6f, 1.8f)
            }
        }
    }

    /** Split N to N: Multiple stacked sheets each tiled into multi-sheet posters. */
    val PosterSplitAll: ImageVector by lazy {
        buildIcon("PosterSplitAll") {
            // Back sheet offset
            path(
                stroke = Ink,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 4.5f)
                lineTo(6.5f, 3.6f)
                quadTo(6.5f, 2.4f, 7.7f, 2.4f)
                lineTo(20.4f, 2.4f)
                quadTo(21.6f, 2.4f, 21.6f, 3.6f)
                lineTo(21.6f, 16.3f)
                quadTo(21.6f, 17.5f, 20.4f, 17.5f)
                lineTo(19.5f, 17.5f)
            }
            // Front split 2x2 poster grid
            path(fill = Ink) {
                roundedRect(2.4f, 6.4f, 9.2f, 13.2f, 1.4f)
                roundedRect(10.8f, 6.4f, 17.6f, 13.2f, 1.4f)
                roundedRect(2.4f, 14.8f, 9.2f, 21.6f, 1.4f)
                roundedRect(10.8f, 14.8f, 17.6f, 21.6f, 1.4f)
            }
        }
    }

    /** Custom Grid Matrix: Flexible N×M imposition grid with calibration corner ticks. */
    val CustomGridMatrix: ImageVector by lazy {
        buildIcon("CustomGridMatrix") {
            // 3 filled grid cells + 1 outlined variable cell
            path(fill = Ink) {
                roundedRect(3.2f, 3.2f, 10.6f, 10.6f, 1.8f)
                roundedRect(13.4f, 3.2f, 20.8f, 10.6f, 1.8f)
                roundedRect(3.2f, 13.4f, 10.6f, 20.8f, 1.8f)
            }
            // Bottom-right plus / custom cell
            path(
                stroke = Ink,
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(17.1f, 14.0f)
                lineTo(17.1f, 20.2f)
                moveTo(14.0f, 17.1f)
                lineTo(20.2f, 17.1f)
            }
        }
    }

    /** Bleed & Crop Marks: Authentic prepress registration marks framing a trimmed page box. */
    val BleedCropMarks: ImageVector by lazy {
        buildIcon("BleedCropMarks") {
            // Corner crop marks (8 crisp prepress ticks)
            path(
                stroke = Ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                // Top-left
                moveTo(6.2f, 2.2f); lineTo(6.2f, 4.8f)
                moveTo(2.2f, 6.2f); lineTo(4.8f, 6.2f)
                // Top-right
                moveTo(17.8f, 2.2f); lineTo(17.8f, 4.8f)
                moveTo(19.2f, 6.2f); lineTo(21.8f, 6.2f)
                // Bottom-left
                moveTo(6.2f, 19.2f); lineTo(6.2f, 21.8f)
                moveTo(2.2f, 17.8f); lineTo(4.8f, 17.8f)
                // Bottom-right
                moveTo(17.8f, 19.2f); lineTo(17.8f, 21.8f)
                moveTo(19.2f, 17.8f); lineTo(21.8f, 17.8f)
            }
            // Inner live trim box
            path(
                stroke = Ink,
                strokeLineWidth = 1.8f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                roundedRect(6.5f, 6.5f, 17.5f, 17.5f, 1.4f)
            }
            // Center registration crosshair dot
            path(fill = Ink) {
                roundedRect(10.6f, 10.6f, 13.4f, 13.4f, 1.4f)
            }
        }
    }

    /** Sample Publication: Crisp bound signature booklet with bookmark ribbon (replaces generic sparkles). */
    val SamplePublication: ImageVector by lazy {
        buildIcon("SamplePublication") {
            // Booklet cover outline
            path(
                stroke = Ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                roundedRect(4.2f, 2.8f, 19.8f, 21.2f, 2.4f)
                // Spine bind rule
                moveTo(7.8f, 3.0f)
                lineTo(7.8f, 21.0f)
            }
            // Bookmark ribbon notch at top-right
            path(fill = Ink, pathFillType = PathFillType.NonZero) {
                moveTo(13.2f, 3.0f)
                lineTo(17.4f, 3.0f)
                lineTo(17.4f, 10.4f)
                lineTo(15.3f, 8.6f)
                lineTo(13.2f, 10.4f)
                close()
            }
            // Miniature imposition preview bars on cover
            path(fill = Ink, fillAlpha = 0.72f) {
                roundedRect(10.2f, 13.0f, 17.2f, 14.8f, 0.8f)
                roundedRect(10.2f, 16.4f, 15.0f, 18.0f, 0.8f)
            }
        }
    }
}
