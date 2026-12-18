package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.model.CropRect
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * GuillotineTrimOverlay:
 * High-precision prepress hydraulic guillotine trim animation.
 * Features:
 *  - Symmetrical cyan laser alignment lock across the exact crop perimeter
 *  - Accelerating gravity blade descent with spring impact recoil onto the trim edge
 *  - Concurrent impact flash + rotating paper shaving / spark particle burst
 *  - Outer trimmed waste peel-away separation + emerald keep-zone lock halo after the cut
 */
@Composable
fun GuillotineTrimOverlay(
    trimFraction: Float = 0.5f,
    cropRect: CropRect? = null,
    documentAspectRatio: Float? = null,
    onAnimationComplete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    // Phase 1: Laser alignment beam sweep (0f -> 1f)
    val laserProgress = remember { Animatable(0f) }
    // Phase 2: Blade descent with spring impact settle (0f -> 1.04f -> 1f)
    val bladeYProgress = remember { Animatable(0f) }
    // Phase 3a: Cut spark / particle burst (0f -> 1f)
    val sparkProgress = remember { Animatable(0f) }
    // Phase 3b: Off-cut trimmed paper waste peel-away (0f -> 1f)
    val offcutProgress = remember { Animatable(0f) }
    // Phase 3c: Emerald lock-in confirmation around cropped keep zone (0f -> 1f -> 0f)
    val lockHaloProgress = remember { Animatable(0f) }
    // Paper separation flash
    val flashAlpha = remember { Animatable(0f) }
    // Clean fade-out at completion
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // 1. Crisp laser beam alignment scan across the trim perimeter
        laserProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
        )

        // 2. Heavy guillotine blade accelerates down past cut line slightly, then spring-settles
        bladeYProgress.animateTo(
            targetValue = 1.042f,
            animationSpec = tween(
                durationMillis = 165,
                easing = CubicBezierEasing(0.60f, 0.0f, 1.0f, 0.65f)
            )
        )

        // Blade impact haptic thump
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        // 3. Concurrent blade recoil, cut flash, off-cut waste peel, sparks, and emerald keep lock-in
        coroutineScope {
            launch {
                bladeYProgress.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(dampingRatio = 0.38f, stiffness = 920f)
                )
            }
            launch {
                flashAlpha.snapTo(0.76f)
                flashAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                )
            }
            launch {
                sparkProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
                )
            }
            launch {
                offcutProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 330,
                        easing = CubicBezierEasing(0.20f, 0.90f, 0.30f, 1.0f)
                    )
                )
            }
            launch {
                lockHaloProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = 560f)
                )
            }
            launch {
                delay(240)
                overlayAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                )
            }
        }

        onAnimationComplete()
    }

    val masterAlpha = overlayAlpha.value.coerceIn(0f, 1f)
    val backdropAlpha = 0.30f * masterAlpha

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = backdropAlpha))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasW = size.width
            val canvasH = size.height

            // Compute exact document viewport and trim box when cropRect is supplied
            val docLeft: Float
            val docTop: Float
            val docW: Float
            val docH: Float
            if (documentAspectRatio != null && documentAspectRatio > 0f && canvasW > 0f && canvasH > 0f) {
                val canvasAspect = canvasW / canvasH
                if (canvasAspect > documentAspectRatio) {
                    docH = canvasH
                    docW = docH * documentAspectRatio
                    docLeft = (canvasW - docW) / 2f
                    docTop = 0f
                } else {
                    docW = canvasW
                    docH = docW / documentAspectRatio
                    docLeft = 0f
                    docTop = (canvasH - docH) / 2f
                }
            } else {
                docLeft = 0f
                docTop = 0f
                docW = canvasW
                docH = canvasH
            }
            val docRight = docLeft + docW
            val docBottom = docTop + docH

            val cutLeft = if (cropRect != null) docLeft + cropRect.left * docW else 0f
            val cutTop = if (cropRect != null) docTop + cropRect.top * docH else (canvasH * trimFraction.coerceIn(0.1f, 0.9f))
            val cutRight = if (cropRect != null) docLeft + cropRect.right * docW else canvasW
            val cutBottom = if (cropRect != null) docTop + cropRect.bottom * docH else (canvasH * trimFraction.coerceIn(0.1f, 0.9f))

            val targetY = if (cropRect != null) cutBottom.coerceIn(canvasH * 0.14f, canvasH * 0.95f)
            else (canvasH * trimFraction.coerceIn(0.1f, 0.9f))
            val currentBladeBottom = targetY * bladeYProgress.value

            // 0. Trimmed Outer Paper Off-Cuts Peeling Away on Impact
            if (cropRect != null && !cropRect.isFull && offcutProgress.value > 0f) {
                val peel = offcutProgress.value
                val wasteAlpha = ((1f - peel * 1.15f).coerceIn(0f, 1f) * masterAlpha * 0.65f)
                val peelColor = Color(0xFFF8FAFC).copy(alpha = wasteAlpha)
                val peelEdge = Color(0xFF00E5FF).copy(alpha = wasteAlpha * 0.8f)

                if (wasteAlpha > 0.01f) {
                    val slideDown = peel * 26.dp.toPx()
                    val slideOut = peel * 18.dp.toPx()

                    // Top off-cut
                    if (cutTop > docTop + 2f) {
                        withTransform({
                            translate(top = -slideOut * 0.6f)
                            rotate(degrees = -2.2f * peel, pivot = Offset((docLeft + docRight) / 2f, cutTop))
                        }) {
                            drawRect(peelColor, Offset(docLeft, docTop), Size(docW, cutTop - docTop))
                            drawLine(peelEdge, Offset(docLeft, cutTop), Offset(docRight, cutTop), strokeWidth = 1.5.dp.toPx())
                        }
                    }
                    // Bottom off-cut (drops cleanly downward after blade strike)
                    if (docBottom - cutBottom > 2f) {
                        withTransform({
                            translate(top = slideDown)
                            rotate(degrees = 2.8f * peel, pivot = Offset((docLeft + docRight) / 2f, cutBottom))
                        }) {
                            drawRect(peelColor, Offset(docLeft, cutBottom), Size(docW, docBottom - cutBottom))
                            drawLine(peelEdge, Offset(docLeft, cutBottom), Offset(docRight, cutBottom), strokeWidth = 1.5.dp.toPx())
                        }
                    }
                    // Left & Right off-cuts (peel sideways + downward)
                    val middleH = (cutBottom - cutTop).coerceAtLeast(1f)
                    if (cutLeft > docLeft + 2f) {
                        withTransform({
                            translate(left = -slideOut, top = slideDown * 0.45f)
                            rotate(degrees = -3.2f * peel, pivot = Offset(cutLeft, (cutTop + cutBottom) / 2f))
                        }) {
                            drawRect(peelColor, Offset(docLeft, cutTop), Size(cutLeft - docLeft, middleH))
                        }
                    }
                    if (docRight - cutRight > 2f) {
                        withTransform({
                            translate(left = slideOut, top = slideDown * 0.45f)
                            rotate(degrees = 3.2f * peel, pivot = Offset(cutRight, (cutTop + cutBottom) / 2f))
                        }) {
                            drawRect(peelColor, Offset(cutRight, cutTop), Size(docRight - cutRight, middleH))
                        }
                    }
                }
            }

            // 1. Laser Alignment Guide Lines (Perimeter Sweep when cropRect is present)
            if (laserProgress.value > 0f && masterAlpha > 0f) {
                val laserAlpha = ((1f - (bladeYProgress.value - 0.65f).coerceAtLeast(0f) * 2.5f) * masterAlpha).coerceIn(0f, 1f)
                val lp = laserProgress.value
                val beamWidth = canvasW * lp
                val startX = (canvasW - beamWidth) / 2f

                // Primary cut laser across targetY
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF00E5FF).copy(alpha = 0.85f * laserAlpha),
                            Color(0xFF38BDF8).copy(alpha = 0.95f * laserAlpha),
                            Color(0xFF00E5FF).copy(alpha = 0.85f * laserAlpha),
                            Color.Transparent
                        ),
                        startX = startX,
                        endX = startX + beamWidth
                    ),
                    start = Offset(startX, targetY),
                    end = Offset(startX + beamWidth, targetY),
                    strokeWidth = 6.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.95f * laserAlpha),
                    start = Offset(startX, targetY),
                    end = Offset(startX + beamWidth, targetY),
                    strokeWidth = 1.8.dp.toPx()
                )

                // Additional laser guides for the remaining 3 crop edges
                if (cropRect != null && laserAlpha > 0.02f) {
                    val guideColor = Color(0xFF38BDF8).copy(alpha = 0.72f * laserAlpha)
                    val topBeamW = (cutRight - cutLeft) * lp
                    val topX = (cutLeft + cutRight - topBeamW) / 2f
                    drawLine(guideColor, Offset(topX, cutTop), Offset(topX + topBeamW, cutTop), strokeWidth = 2.dp.toPx())

                    val sideBeamH = (cutBottom - cutTop) * lp
                    val sideY = (cutTop + cutBottom - sideBeamH) / 2f
                    drawLine(guideColor, Offset(cutLeft, sideY), Offset(cutLeft, sideY + sideBeamH), strokeWidth = 2.dp.toPx())
                    drawLine(guideColor, Offset(cutRight, sideY), Offset(cutRight, sideY + sideBeamH), strokeWidth = 2.dp.toPx())
                }
            }

            // 2. Guillotine Blade Surface (Descending Steel Wedge)
            if (bladeYProgress.value > 0.03f && masterAlpha > 0f) {
                val bladeHeight = 56.dp.toPx()
                val bladeTop = (currentBladeBottom - bladeHeight).coerceAtLeast(0f)

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1E293B).copy(alpha = masterAlpha),
                            Color(0xFF475569).copy(alpha = masterAlpha),
                            Color(0xFF94A3B8).copy(alpha = masterAlpha),
                            Color(0xFFE2E8F0).copy(alpha = masterAlpha),
                            Color(0xFFF8FAFC).copy(alpha = masterAlpha)
                        ),
                        startY = bladeTop,
                        endY = currentBladeBottom
                    ),
                    topLeft = Offset(0f, bladeTop),
                    size = Size(canvasW, (currentBladeBottom - bladeTop).coerceAtLeast(1f))
                )

                // Razor-sharp cutting edge highlight
                drawLine(
                    color = Color.White.copy(alpha = masterAlpha),
                    start = Offset(0f, currentBladeBottom),
                    end = Offset(canvasW, currentBladeBottom),
                    strokeWidth = 2.8.dp.toPx()
                )

                // Beveled light reflection line across blade
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.85f * masterAlpha),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, (currentBladeBottom - 8.dp.toPx()).coerceAtLeast(0f)),
                    end = Offset(canvasW, (currentBladeBottom - 8.dp.toPx()).coerceAtLeast(0f)),
                    strokeWidth = 1.4.dp.toPx()
                )
            }

            // 3. Cut Flash on Impact
            if (flashAlpha.value > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = flashAlpha.value),
                            Color(0xFF38BDF8).copy(alpha = flashAlpha.value * 0.7f),
                            Color.Transparent
                        ),
                        startY = targetY - 12.dp.toPx(),
                        endY = targetY + 12.dp.toPx()
                    ),
                    topLeft = Offset(0f, targetY - 12.dp.toPx()),
                    size = Size(canvasW, 24.dp.toPx())
                )
            }

            // 4. Emerald Keep-Zone Lock Halo (Confirms cropped boundary right after strike)
            if (cropRect != null && lockHaloProgress.value > 0f && masterAlpha > 0f) {
                val lockAlpha = masterAlpha * (0.9f * lockHaloProgress.value)
                val insetExpand = (1f - lockHaloProgress.value.coerceIn(0f, 1.15f)) * 18.dp.toPx()
                val frameL = (cutLeft - insetExpand).coerceAtLeast(0f)
                val frameT = (cutTop - insetExpand).coerceAtLeast(0f)
                val frameR = (cutRight + insetExpand).coerceAtMost(canvasW)
                val frameB = (cutBottom + insetExpand).coerceAtMost(canvasH)
                val tickLen = 22.dp.toPx()
                val emerald = Color(0xFF10B981).copy(alpha = lockAlpha)

                drawRect(
                    color = emerald.copy(alpha = lockAlpha * 0.45f),
                    topLeft = Offset(frameL, frameT),
                    size = Size((frameR - frameL).coerceAtLeast(1f), (frameB - frameT).coerceAtLeast(1f)),
                    style = Stroke(width = 2.dp.toPx())
                )

                val cornerPath = Path().apply {
                    moveTo(frameL, frameT + tickLen); lineTo(frameL, frameT); lineTo(frameL + tickLen, frameT)
                    moveTo(frameR - tickLen, frameT); lineTo(frameR, frameT); lineTo(frameR, frameT + tickLen)
                    moveTo(frameL, frameB - tickLen); lineTo(frameL, frameB); lineTo(frameL + tickLen, frameB)
                    moveTo(frameR - tickLen, frameB); lineTo(frameR, frameB); lineTo(frameR, frameB - tickLen)
                }
                drawPath(
                    path = cornerPath,
                    color = emerald,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 5. Sparks & Rotating Paper Shavings Particle Burst
            if (sparkProgress.value > 0f && sparkProgress.value < 1f) {
                drawSparks(
                    canvasW = canvasW,
                    cutY = targetY,
                    progress = sparkProgress.value
                )
            }
        }
    }
}

/**
 * Draws dynamic sparks and rotating paper shavings expanding along the guillotine cut line.
 */
private fun DrawScope.drawSparks(
    canvasW: Float,
    cutY: Float,
    progress: Float
) {
    val seed = 42
    val random = Random(seed)
    val particleCount = 34

    for (i in 0 until particleCount) {
        val originX = random.nextFloat() * canvasW
        val speedX = (random.nextFloat() - 0.5f) * 140.dp.toPx()
        val speedY = (random.nextFloat() - 0.65f) * 62.dp.toPx()
        val particleRadius = (random.nextFloat() * 2.6f + 1.3f).dp.toPx()
        val rotRate = (random.nextFloat() - 0.5f) * 420f

        val curX = originX + speedX * progress
        val curY = cutY + speedY * progress + (progress * progress * 34.dp.toPx())
        val alpha = (1f - progress * 0.9f).coerceIn(0f, 1f)

        val color = when (i % 3) {
            0 -> Color(0xFF00E5FF) // Electric cyan
            1 -> Color(0xFFFBBF24) // Golden friction spark
            else -> Color.White    // Paper shaving highlight
        }

        if (i % 2 == 0) {
            val w = particleRadius * 2.4f * (1f - progress * 0.3f)
            val h = particleRadius * 1.1f * (1f - progress * 0.3f)
            rotate(degrees = rotRate * progress, pivot = Offset(curX, curY)) {
                drawRoundRect(
                    color = color.copy(alpha = alpha),
                    topLeft = Offset(curX - w / 2f, curY - h / 2f),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        } else {
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = particleRadius * (1f - progress * 0.35f),
                center = Offset(curX, curY)
            )
        }
    }
}
