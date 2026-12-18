package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.rememberIsReducedMotionEnabled

/**
 * Unified Page Weaver editorial prepress illustrations matching the app icon's
 * Indigo (#172554) -> Cobalt (#2563EB) -> Cyan (#0891B2) + Warm Amber (#F59E0B) aesthetic.
 */
private val BrandIndigo = Color(0xFF172554)
private val BrandCobalt = Color(0xFF2563EB)
private val BrandRoyal = Color(0xFF1D4ED8)
private val BrandCyan = Color(0xFF0891B2)
private val BrandSky = Color(0xFF38BDF8)
private val BrandAmber = Color(0xFFF59E0B)
private val BrandAmberLight = Color(0xFFFDE68A)
private val BrandFrostTop = Color(0xFFEFF6FF)
private val BrandFrostBottom = Color(0xFFBFDBFE)

/**
 * Bespoke Home Hero artwork portraying precision layered imposition sheets, a 2×2 spread
 * with dashed fold crease, corner crop registration marks, and warm amber signature ribbon.
 * Replaces generic orb/sparkle graphics with unmistakable Page Weaver print-studio craft.
 */
@Composable
fun PrepressStudioHeroArtwork(
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isDark = (isLiquid && !isLightTone) || MaterialTheme.colorScheme.background.luminance() < 0.45f
    val foldDash = remember { PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f) }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val u = size.minDimension
        val cx = w * 0.50f
        val cy = h * 0.52f

        // 1. Soft Indigo-Cyan ambient studio halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    BrandCobalt.copy(alpha = if (isDark) 0.34f else 0.22f),
                    BrandCyan.copy(alpha = if (isDark) 0.16f else 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = u * 0.52f
            ),
            radius = u * 0.52f,
            center = Offset(cx, cy)
        )

        // 2. Subtle outer prepress registration frame marks
        drawCornerCropMarks(
            left = w * 0.08f,
            top = h * 0.08f,
            right = w * 0.92f,
            bottom = h * 0.92f,
            markLen = u * 0.09f,
            gap = u * 0.03f,
            color = if (isDark) BrandSky.copy(alpha = 0.55f) else BrandCobalt.copy(alpha = 0.42f),
            strokeWidth = (u * 0.018f).coerceAtLeast(1.2.dp.toPx())
        )

        // 3. Back tilted editorial sheet (frosted periwinkle)
        val backW = u * 0.52f
        val backH = u * 0.62f
        val backLeft = cx - backW * 0.66f
        val backTop = cy - backH * 0.58f
        val sheetCorner = CornerRadius(u * 0.085f, u * 0.085f)

        rotate(degrees = -9f, pivot = Offset(backLeft + backW * 0.5f, backTop + backH * 0.5f)) {
            drawRoundRect(
                color = BrandIndigo.copy(alpha = 0.22f),
                topLeft = Offset(backLeft + u * 0.015f, backTop + u * 0.035f),
                size = Size(backW, backH),
                cornerRadius = sheetCorner
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(BrandFrostTop, BrandFrostBottom),
                    start = Offset(backLeft, backTop),
                    end = Offset(backLeft + backW, backTop + backH)
                ),
                topLeft = Offset(backLeft, backTop),
                size = Size(backW, backH),
                cornerRadius = sheetCorner
            )
            drawRoundRect(
                color = BrandCobalt.copy(alpha = 0.26f),
                topLeft = Offset(backLeft, backTop),
                size = Size(backW, backH),
                cornerRadius = sheetCorner,
                style = Stroke(width = (u * 0.013f).coerceAtLeast(1.dp.toPx()))
            )
            // Back sheet editorial lines
            val lineC = BrandCobalt.copy(alpha = 0.48f)
            val lineH = u * 0.032f
            val lineR = CornerRadius(lineH * 0.5f, lineH * 0.5f)
            drawRoundRect(lineC, Offset(backLeft + backW * 0.14f, backTop + backH * 0.16f), Size(backW * 0.55f, lineH), lineR)
            drawRoundRect(lineC.copy(alpha = 0.35f), Offset(backLeft + backW * 0.14f, backTop + backH * 0.30f), Size(backW * 0.36f, lineH), lineR)
            drawRoundRect(lineC.copy(alpha = 0.30f), Offset(backLeft + backW * 0.14f, backTop + backH * 0.42f), Size(backW * 0.42f, lineH), lineR)
        }

        // 4. Front primary crisp paper-white imposition sheet
        val frontW = u * 0.56f
        val frontH = u * 0.64f
        val frontLeft = cx - frontW * 0.32f
        val frontTop = cy - frontH * 0.42f

        rotate(degrees = 3.5f, pivot = Offset(frontLeft + frontW * 0.5f, frontTop + frontH * 0.5f)) {
            // Soft drop shadow
            drawRoundRect(
                color = BrandIndigo.copy(alpha = if (isDark) 0.42f else 0.18f),
                topLeft = Offset(frontLeft + u * 0.02f, frontTop + u * 0.045f),
                size = Size(frontW, frontH),
                cornerRadius = sheetCorner
            )
            // Paper body
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(frontLeft, frontTop),
                size = Size(frontW, frontH),
                cornerRadius = sheetCorner
            )
            drawRoundRect(
                color = BrandCobalt.copy(alpha = 0.20f),
                topLeft = Offset(frontLeft, frontTop),
                size = Size(frontW, frontH),
                cornerRadius = sheetCorner,
                style = Stroke(width = (u * 0.012f).coerceAtLeast(1.dp.toPx()))
            )

            // Vertical dashed fold seam
            val midX = frontLeft + frontW * 0.5f
            drawLine(
                color = BrandCobalt.copy(alpha = 0.32f),
                start = Offset(midX, frontTop + frontH * 0.14f),
                end = Offset(midX, frontTop + frontH * 0.88f),
                strokeWidth = (u * 0.014f).coerceAtLeast(1.dp.toPx()),
                pathEffect = foldDash
            )

            // 2×2 Imposition Grid Cells (Indigo/Cobalt & Cyan alternating like brand mark)
            val padX = frontW * 0.13f
            val padTop = frontH * 0.20f
            val gapX = frontW * 0.10f
            val gapY = frontH * 0.085f
            val cellW = (frontW - padX * 2f - gapX) / 2f
            val cellH = (frontH - padTop - frontH * 0.14f - gapY) / 2f
            val cellR = CornerRadius(u * 0.032f, u * 0.032f)

            drawRoundRect(BrandRoyal, Offset(frontLeft + padX, frontTop + padTop), Size(cellW, cellH), cellR)
            drawRoundRect(BrandCyan, Offset(frontLeft + padX + cellW + gapX, frontTop + padTop), Size(cellW, cellH), cellR)
            drawRoundRect(BrandCyan, Offset(frontLeft + padX, frontTop + padTop + cellH + gapY), Size(cellW, cellH), cellR)
            drawRoundRect(BrandRoyal, Offset(frontLeft + padX + cellW + gapX, frontTop + padTop + cellH + gapY), Size(cellW, cellH), cellR)

            // Miniature editorial page lines inside cells
            val miniLineH = (cellH * 0.14f).coerceAtLeast(1.2.dp.toPx())
            val miniLineR = CornerRadius(miniLineH * 0.5f, miniLineH * 0.5f)
            drawRoundRect(
                Color.White.copy(alpha = 0.72f),
                Offset(frontLeft + padX + cellW * 0.18f, frontTop + padTop + cellH * 0.28f),
                Size(cellW * 0.64f, miniLineH),
                miniLineR
            )
            drawRoundRect(
                Color.White.copy(alpha = 0.45f),
                Offset(frontLeft + padX + cellW * 0.18f, frontTop + padTop + cellH * 0.56f),
                Size(cellW * 0.46f, miniLineH),
                miniLineR
            )
            drawRoundRect(
                Color.White.copy(alpha = 0.72f),
                Offset(frontLeft + padX + cellW + gapX + cellW * 0.18f, frontTop + padTop + cellH + gapY + cellH * 0.28f),
                Size(cellW * 0.64f, miniLineH),
                miniLineR
            )

            // Warm Amber signature bookmark ribbon at top-right
            val ribL = frontLeft + frontW * 0.69f
            val ribR = frontLeft + frontW * 0.85f
            val ribT = frontTop
            val ribB = frontTop + frontH * 0.21f
            val ribbon = Path().apply {
                moveTo(ribL, ribT)
                lineTo(ribR, ribT)
                lineTo(ribR, ribB)
                lineTo((ribL + ribR) * 0.5f, ribB - frontH * 0.055f)
                lineTo(ribL, ribB)
                close()
            }
            drawPath(path = ribbon, color = BrandAmber)
        }

        // 5. Crisp calibration registration target in bottom-left
        val targetCenter = Offset(w * 0.18f, h * 0.80f)
        val targetR = u * 0.055f
        val regColor = BrandAmber.copy(alpha = 0.90f)
        drawCircle(
            color = regColor,
            radius = targetR,
            center = targetCenter,
            style = Stroke(width = (u * 0.016f).coerceAtLeast(1.2.dp.toPx()))
        )
        drawLine(
            color = regColor,
            start = Offset(targetCenter.x - targetR * 1.55f, targetCenter.y),
            end = Offset(targetCenter.x + targetR * 1.55f, targetCenter.y),
            strokeWidth = (u * 0.015f).coerceAtLeast(1.dp.toPx()),
            cap = StrokeCap.Round
        )
        drawLine(
            color = regColor,
            start = Offset(targetCenter.x, targetCenter.y - targetR * 1.55f),
            end = Offset(targetCenter.x, targetCenter.y + targetR * 1.55f),
            strokeWidth = (u * 0.015f).coerceAtLeast(1.dp.toPx()),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Editorial Empty State prepress desk illustration for EmptyStateView.kt.
 * Features layered folded signatures, crisp 2-Up / 2×2 spread preview, corner crop marks,
 * warm amber ribbon accent, and floating Booklet + Crop-Mark domain badges.
 */
@Composable
fun EmptyStudioImpositionArtwork(
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isDark = (isLiquid && !isLightTone) || MaterialTheme.colorScheme.background.luminance() < 0.45f

    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val badgeFloatTopState: androidx.compose.runtime.State<Float>
    val badgeFloatBottomState: androidx.compose.runtime.State<Float>
    if (reducedMotion || speedScale <= 0f) {
        badgeFloatTopState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        badgeFloatBottomState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        val floatTransition = rememberInfiniteTransition(label = "empty_studio_float")
        badgeFloatTopState = floatTransition.animateFloat(
            initialValue = -3.5f,
            targetValue = 3.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    com.example.ui.theme.ExpressiveMotion.scaledDuration(2400, speedScale, false),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "empty_badge_top"
        )
        badgeFloatBottomState = floatTransition.animateFloat(
            initialValue = 3.5f,
            targetValue = -3.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    com.example.ui.theme.ExpressiveMotion.scaledDuration(2800, speedScale, false),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "empty_badge_bottom"
        )
    }
    val foldDash = remember { PathEffect.dashPathEffect(floatArrayOf(11f, 7f), 0f) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Soft Indigo-Cyan studio radial aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BrandCobalt.copy(alpha = if (isDark) 0.28f else 0.18f),
                        BrandCyan.copy(alpha = if (isDark) 0.12f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.50f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.50f, h * 0.50f)
            )

            // 2. Corner prepress crop marks framing the desk stage
            drawCornerCropMarks(
                left = w * 0.11f,
                top = h * 0.09f,
                right = w * 0.89f,
                bottom = h * 0.91f,
                markLen = 11.dp.toPx(),
                gap = 4.dp.toPx(),
                color = if (isDark) BrandSky.copy(alpha = 0.50f) else BrandCobalt.copy(alpha = 0.36f),
                strokeWidth = 1.5.dp.toPx()
            )

            // 3. Back tilted sheet (frosted periwinkle signature)
            val backW = w * 0.58f
            val backH = h * 0.66f
            val backLeft = w * 0.16f
            val backTop = h * 0.14f
            val backCorner = CornerRadius(14.dp.toPx(), 14.dp.toPx())

            rotate(degrees = -5.5f, pivot = Offset(backLeft + backW * 0.5f, backTop + backH * 0.5f)) {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(BrandFrostTop, BrandFrostBottom),
                        start = Offset(backLeft, backTop),
                        end = Offset(backLeft + backW, backTop + backH)
                    ),
                    topLeft = Offset(backLeft, backTop),
                    size = Size(backW, backH),
                    cornerRadius = backCorner
                )
                drawRoundRect(
                    color = BrandCobalt.copy(alpha = 0.26f),
                    topLeft = Offset(backLeft, backTop),
                    size = Size(backW, backH),
                    cornerRadius = backCorner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // 4. Front primary spread sheet (crisp white paper with 2-Up booklet fold + editorial blocks)
            val frontW = w * 0.66f
            val frontH = h * 0.72f
            val frontLeft = w * 0.19f
            val frontTop = h * 0.16f
            val frontCorner = CornerRadius(15.dp.toPx(), 15.dp.toPx())

            // Shadow
            drawRoundRect(
                color = BrandIndigo.copy(alpha = if (isDark) 0.40f else 0.14f),
                topLeft = Offset(frontLeft + 3.dp.toPx(), frontTop + 6.dp.toPx()),
                size = Size(frontW, frontH),
                cornerRadius = frontCorner
            )
            // Sheet surface
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(frontLeft, frontTop),
                size = Size(frontW, frontH),
                cornerRadius = frontCorner
            )
            drawRoundRect(
                color = BrandCobalt.copy(alpha = 0.22f),
                topLeft = Offset(frontLeft, frontTop),
                size = Size(frontW, frontH),
                cornerRadius = frontCorner,
                style = Stroke(width = 1.3.dp.toPx())
            )

            // Center dashed saddle-stitch crease
            val centerX = frontLeft + frontW * 0.5f
            drawLine(
                color = BrandCobalt.copy(alpha = 0.42f),
                start = Offset(centerX, frontTop + 10.dp.toPx()),
                end = Offset(centerX, frontTop + frontH - 10.dp.toPx()),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = foldDash
            )

            // Left & right imposed miniature pages
            val padX = 11.dp.toPx()
            val padY = 12.dp.toPx()
            val tileW = (frontW / 2f) - padX * 1.35f
            val tileH = frontH - padY * 2f
            val tileR = CornerRadius(8.dp.toPx(), 8.dp.toPx())

            // Left page card (Cobalt-tinted)
            val leftTileX = frontLeft + padX
            drawRoundRect(
                color = BrandFrostTop,
                topLeft = Offset(leftTileX, frontTop + padY),
                size = Size(tileW, tileH),
                cornerRadius = tileR
            )
            drawRoundRect(
                color = BrandRoyal,
                topLeft = Offset(leftTileX + 6.dp.toPx(), frontTop + padY + 8.dp.toPx()),
                size = Size(tileW * 0.62f, 5.dp.toPx()),
                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
            )
            drawRoundRect(
                color = BrandCobalt.copy(alpha = 0.30f),
                topLeft = Offset(leftTileX + 6.dp.toPx(), frontTop + padY + 18.dp.toPx()),
                size = Size(tileW * 0.78f, 3.5.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = BrandCobalt.copy(alpha = 0.22f),
                topLeft = Offset(leftTileX + 6.dp.toPx(), frontTop + padY + 25.dp.toPx()),
                size = Size(tileW * 0.68f, 3.5.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Left illustration block
            drawRoundRect(
                brush = Brush.linearGradient(listOf(BrandRoyal, BrandCyan)),
                topLeft = Offset(leftTileX + 6.dp.toPx(), frontTop + padY + 36.dp.toPx()),
                size = Size(tileW - 12.dp.toPx(), (tileH - 46.dp.toPx()).coerceAtLeast(10.dp.toPx())),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )

            // Right page card (Cyan-tinted)
            val rightTileX = centerX + (padX * 0.35f)
            drawRoundRect(
                color = Color(0xFFECFEFF),
                topLeft = Offset(rightTileX, frontTop + padY),
                size = Size(tileW, tileH),
                cornerRadius = tileR
            )
            drawRoundRect(
                color = BrandCyan,
                topLeft = Offset(rightTileX + 6.dp.toPx(), frontTop + padY + 8.dp.toPx()),
                size = Size(tileW * 0.56f, 5.dp.toPx()),
                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
            )
            drawRoundRect(
                color = BrandCyan.copy(alpha = 0.30f),
                topLeft = Offset(rightTileX + 6.dp.toPx(), frontTop + padY + 18.dp.toPx()),
                size = Size(tileW * 0.76f, 3.5.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = BrandCyan.copy(alpha = 0.22f),
                topLeft = Offset(rightTileX + 6.dp.toPx(), frontTop + padY + 25.dp.toPx()),
                size = Size(tileW * 0.64f, 3.5.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = BrandCyan.copy(alpha = 0.18f),
                topLeft = Offset(rightTileX + 6.dp.toPx(), frontTop + padY + 36.dp.toPx()),
                size = Size(tileW - 12.dp.toPx(), (tileH - 46.dp.toPx()).coerceAtLeast(10.dp.toPx())),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )

            // Warm Amber bookmark ribbon on top-right edge of front sheet
            val ribL = frontLeft + frontW - 22.dp.toPx()
            val ribR = frontLeft + frontW - 10.dp.toPx()
            val ribT = frontTop
            val ribB = frontTop + 17.dp.toPx()
            val ribbon = Path().apply {
                moveTo(ribL, ribT)
                lineTo(ribR, ribT)
                lineTo(ribR, ribB)
                lineTo((ribL + ribR) * 0.5f, ribB - 4.5.dp.toPx())
                lineTo(ribL, ribB)
                close()
            }
            drawPath(path = ribbon, color = BrandAmber)
        }

        // Top-right floating Booklet Fold badge (Cobalt -> Cyan gradient)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 10.dp, top = 4.dp)
                .graphicsLayer { translationY = badgeFloatTopState.value * density }
                .size(42.dp)
                .shadow(6.dp, CircleShape)
                .background(
                    brush = Brush.linearGradient(listOf(BrandRoyal, BrandCyan)),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = PageWeaverIcons.BookletFold,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        }

        // Bottom-left floating Crop & Registration badge (Warm Amber)
        Surface(
            shape = CircleShape,
            color = if (isDark) Color(0xFF1A1405) else Color(0xFFFFFBEB),
            border = BorderStroke(1.3.dp, BrandAmber.copy(alpha = 0.85f)),
            shadowElevation = 5.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 6.dp)
                .graphicsLayer { translationY = badgeFloatBottomState.value * density }
                .size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = PageWeaverIcons.BleedCropMarks,
                    contentDescription = null,
                    tint = if (isDark) BrandAmberLight else Color(0xFFD97706),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Compact 44dp editorial sheet-stack graphic for empty Recents/Drafts banners.
 */
@Composable
fun EmptyCollectionBadgeGraphic(
    isSearchEmpty: Boolean = false,
    accent: Color = BrandCobalt,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val u = this.size.minDimension

        // Soft circular studio backing
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = 0.16f),
                    BrandCyan.copy(alpha = 0.08f)
                )
            ),
            radius = u * 0.48f,
            center = Offset(w * 0.5f, h * 0.5f)
        )

        if (isSearchEmpty) {
            // Precision magnifier over sheet
            val lensCenter = Offset(w * 0.46f, h * 0.45f)
            val lensR = u * 0.19f
            drawCircle(
                color = accent,
                radius = lensR,
                center = lensCenter,
                style = Stroke(width = u * 0.065f)
            )
            drawLine(
                color = accent,
                start = Offset(lensCenter.x + lensR * 0.72f, lensCenter.y + lensR * 0.72f),
                end = Offset(w * 0.75f, h * 0.75f),
                strokeWidth = u * 0.075f,
                cap = StrokeCap.Round
            )
        } else {
            // Back stacked sheet
            val sheetR = CornerRadius(u * 0.08f, u * 0.08f)
            drawRoundRect(
                color = accent.copy(alpha = 0.28f),
                topLeft = Offset(w * 0.20f, h * 0.22f),
                size = Size(w * 0.44f, h * 0.52f),
                cornerRadius = sheetR
            )
            // Front crisp sheet
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.34f, h * 0.28f),
                size = Size(w * 0.46f, h * 0.52f),
                cornerRadius = sheetR
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.75f),
                topLeft = Offset(w * 0.34f, h * 0.28f),
                size = Size(w * 0.46f, h * 0.52f),
                cornerRadius = sheetR,
                style = Stroke(width = u * 0.036f)
            )
            // Mini 2-up bars + amber corner tab
            drawRoundRect(
                color = accent.copy(alpha = 0.75f),
                topLeft = Offset(w * 0.42f, h * 0.41f),
                size = Size(w * 0.12f, h * 0.26f),
                cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
            )
            drawRoundRect(
                color = BrandCyan.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.59f, h * 0.41f),
                size = Size(w * 0.12f, h * 0.26f),
                cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
            )
            drawRoundRect(
                color = BrandAmber,
                topLeft = Offset(w * 0.65f, h * 0.28f),
                size = Size(w * 0.09f, h * 0.10f),
                cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
            )
        }
    }
}

private fun DrawScope.drawCornerCropMarks(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    markLen: Float,
    gap: Float,
    color: Color,
    strokeWidth: Float
) {
    // Top-left
    drawLine(color, Offset(left + gap, top), Offset(left + gap + markLen, top), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(left, top + gap), Offset(left, top + gap + markLen), strokeWidth, StrokeCap.Round)
    // Top-right
    drawLine(color, Offset(right - gap, top), Offset(right - gap - markLen, top), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(right, top + gap), Offset(right, top + gap + markLen), strokeWidth, StrokeCap.Round)
    // Bottom-left
    drawLine(color, Offset(left + gap, bottom), Offset(left + gap + markLen, bottom), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(left, bottom - gap), Offset(left, bottom - gap - markLen), strokeWidth, StrokeCap.Round)
    // Bottom-right
    drawLine(color, Offset(right - gap, bottom), Offset(right - gap - markLen, bottom), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(right, bottom - gap), Offset(right, bottom - gap - markLen), strokeWidth, StrokeCap.Round)
}
