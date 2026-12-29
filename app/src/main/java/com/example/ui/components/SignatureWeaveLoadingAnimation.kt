package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.predictiveBackTransform
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.zIndex
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalBackgroundHazeState
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalLiquidBlurRadius
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalMaterialBlurRadius
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.ExpressiveModalSurface
import com.example.ui.theme.applyAndroid16DialogWindowBlur
import com.example.ui.theme.expressiveDialogMotion
import com.example.ui.theme.rememberExpressiveDialogController
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.util.tr
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ExpressiveModalSurface
import com.example.ui.theme.expressiveDialogMotion
import com.example.ui.theme.rememberExpressiveDialogController
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.themedDialogContainerColor
import com.example.util.tr
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * CompactSignatureWeave:
 * An animated miniature signature weave knot with orbiting gradient bands.
 * Used for inline loading spinners in buttons, cards, and top bars.
 */
@Composable
fun CompactSignatureWeave(
    size: Dp = 26.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val reducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val rotationState: androidx.compose.runtime.State<Float>
    val pulseState: androidx.compose.runtime.State<Float>
    if (reducedMotion || speedScale <= 0f) {
        rotationState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        pulseState = remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "compact_weave")
        rotationState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    com.example.ui.theme.ExpressiveMotion.scaledDuration(6000, speedScale, false),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotation"
        )
        pulseState = infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    com.example.ui.theme.ExpressiveMotion.scaledDuration(2400, speedScale, false),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
    }

    val secondaryTone = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val outerBrush = remember(color) {
        Brush.sweepGradient(
            listOf(
                color.copy(alpha = 0.75f),
                color.copy(alpha = 0.35f),
                Color.Transparent
            )
        )
    }
    val innerBrush = remember(color, secondaryTone) {
        Brush.sweepGradient(
            listOf(
                secondaryTone,
                color.copy(alpha = 0.25f),
                Color.Transparent
            )
        )
    }

    Canvas(
        modifier = modifier
            .size(size)
            .testTag("compact_signature_weave")
    ) {
        val rotation = rotationState.value
        val pulse = pulseState.value
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = (this.size.minDimension / 2f) * 0.72f * pulse
        val strokeW = (this.size.minDimension * 0.09f).coerceAtLeast(1.5.dp.toPx())

        // Subtle Outer Tonal Arc
        rotate(rotation, pivot = center) {
            drawArc(
                brush = outerBrush,
                startAngle = 0f,
                sweepAngle = 230f,
                useCenter = false,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2)
            )
        }

        // Subtle Inner Counter-Arc
        rotate(-rotation * 0.7f, pivot = center) {
            val innerRadius = radius * 0.62f
            drawArc(
                brush = innerBrush,
                startAngle = 180f,
                sweepAngle = 210f,
                useCenter = false,
                style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round),
                topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                size = Size(innerRadius * 2, innerRadius * 2)
            )
        }

        // Minimal Center Dot
        drawCircle(
            color = color.copy(alpha = 0.70f),
            radius = strokeW * 0.48f,
            center = center
        )
    }
}

/**
 * SignatureWeaveLoadingAnimation:
 * Full signature weave visualizer depicting 4 interlocking booklet signature sheets
 * revolving and folding in 3D harmonic prepress imposition.
 */
@Composable
fun SignatureWeaveLoadingAnimation(
    modifier: Modifier = Modifier,
    size: Dp = 100.dp
) {
    val reducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val rotationState: androidx.compose.runtime.State<Float>
    val foldPhaseState: androidx.compose.runtime.State<Float>
    val ringPulseState: androidx.compose.runtime.State<Float>
    if (reducedMotion || speedScale <= 0f) {
        rotationState = remember { androidx.compose.runtime.mutableFloatStateOf(25f) }
        foldPhaseState = remember { androidx.compose.runtime.mutableFloatStateOf(0.5f) }
        ringPulseState = remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "full_signature_weave")

        // Continuous 360 degree rotation
        rotationState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    com.example.ui.theme.ExpressiveMotion.scaledDuration(3600, speedScale, false),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotation"
        )

        // Breathing / folding cycle
        foldPhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    com.example.ui.theme.ExpressiveMotion.scaledDuration(1800, speedScale, false),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "foldPhase"
        )

        // Pulsing aura ring
        ringPulseState = infiniteTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    com.example.ui.theme.ExpressiveMotion.scaledDuration(900, speedScale, false),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ringPulse"
        )
    }

    val auraColors = remember {
        listOf(
            Color(0x362563EB),
            Color(0x1C0891B2),
            Color.Transparent
        )
    }
    val compassAngles = remember { floatArrayOf(0f, 90f, 180f, 270f) }
    val sheetGradients = remember {
        listOf(
            listOf(Color(0xFF172554), Color(0xFF2563EB)), // Editorial Indigo to Cobalt
            listOf(Color(0xFF0891B2), Color(0xFF38BDF8)), // Studio Cyan to Sky
            listOf(Color(0xFF1D4ED8), Color(0xFF06B6D4)), // Royal Cobalt to Luminous Cyan
            listOf(Color(0xFFF59E0B), Color(0xFFFBBF24))  // Warm Signature Amber
        )
    }
    val coreLoopBrush = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFFF59E0B),
                Color(0xFFFEF3C7),
                Color(0xFF38BDF8),
                Color(0xFFF59E0B)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .testTag("signature_weave_animation"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rotation = rotationState.value
            val foldPhase = foldPhaseState.value
            val ringPulse = ringPulseState.value
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension * 0.38f

            // 1. Ambient Glow Aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = auraColors,
                    center = center,
                    radius = baseRadius * 1.5f * ringPulse
                ),
                radius = baseRadius * 1.5f * ringPulse,
                center = center
            )

            // 2. Prepress Calibration Crosshairs / Target Ring
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                radius = baseRadius * 1.15f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Tick marks on 4 compass corners
            for (angle in compassAngles) {
                val rad = Math.toRadians((angle + rotation * 0.25f).toDouble())
                val innerR = baseRadius * 1.05f
                val outerR = baseRadius * 1.25f
                val start = Offset(
                    (center.x + innerR * cos(rad)).toFloat(),
                    (center.y + innerR * sin(rad)).toFloat()
                )
                val end = Offset(
                    (center.x + outerR * cos(rad)).toFloat(),
                    (center.y + outerR * sin(rad)).toFloat()
                )
                drawLine(
                    color = Color(0xFF00E5FF).copy(alpha = 0.6f),
                    start = start,
                    end = end,
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            // 3. Four Intertwined Signature Sheets (Cyan, Purple, Gold, Rose)
            val sheetWidth = baseRadius * 0.85f
            val sheetHeight = baseRadius * 1.15f
            val sheetCorner = 6.dp.toPx()

            for (i in 0 until 4) {
                val angleOffset = i * 90f + rotation
                val rad = Math.toRadians(angleOffset.toDouble())

                // Dynamic folding displacement
                val orbitDist = baseRadius * (0.35f + 0.15f * foldPhase)
                val sheetCenterX = center.x + (orbitDist * cos(rad)).toFloat()
                val sheetCenterY = center.y + (orbitDist * sin(rad)).toFloat()

                rotate(degrees = angleOffset + 45f + (foldPhase * 15f), pivot = Offset(sheetCenterX, sheetCenterY)) {
                    val halfW = sheetWidth / 2f
                    val halfH = sheetHeight / 2f

                    // Sheet Drop Shadow
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.2f),
                        topLeft = Offset(sheetCenterX - halfW + 2.dp.toPx(), sheetCenterY - halfH + 3.dp.toPx()),
                        size = Size(sheetWidth, sheetHeight),
                        cornerRadius = CornerRadius(sheetCorner, sheetCorner)
                    )

                    // Sheet Body with Rich Gradient
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = sheetGradients[i],
                            start = Offset(sheetCenterX - halfW, sheetCenterY - halfH),
                            end = Offset(sheetCenterX + halfW, sheetCenterY + halfH)
                        ),
                        topLeft = Offset(sheetCenterX - halfW, sheetCenterY - halfH),
                        size = Size(sheetWidth, sheetHeight),
                        cornerRadius = CornerRadius(sheetCorner, sheetCorner)
                    )

                    // Page Lines (Mini imposition content)
                    val linePaintAlpha = 0.8f
                    drawLine(
                        color = Color.White.copy(alpha = linePaintAlpha),
                        start = Offset(sheetCenterX - halfW * 0.6f, sheetCenterY - halfH * 0.4f),
                        end = Offset(sheetCenterX + halfW * 0.6f, sheetCenterY - halfH * 0.4f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = linePaintAlpha),
                        start = Offset(sheetCenterX - halfW * 0.6f, sheetCenterY),
                        end = Offset(sheetCenterX + halfW * 0.3f, sheetCenterY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = linePaintAlpha),
                        start = Offset(sheetCenterX - halfW * 0.6f, sheetCenterY + halfH * 0.4f),
                        end = Offset(sheetCenterX + halfW * 0.5f, sheetCenterY + halfH * 0.4f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 4. Central Infinite Weaver Knot (Golden Core Loop)
            rotate(rotation * 1.5f, pivot = center) {
                val loopR = baseRadius * 0.28f
                drawCircle(
                    brush = coreLoopBrush,
                    radius = loopR,
                    center = center,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Registration Center Crosshair
                drawLine(
                    color = Color.White,
                    start = Offset(center.x - 6.dp.toPx(), center.y),
                    end = Offset(center.x + 6.dp.toPx(), center.y),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    color = Color.White,
                    start = Offset(center.x, center.y - 6.dp.toPx()),
                    end = Offset(center.x, center.y + 6.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }
    }
}

/**
 * SignatureWeaveDialog:
 * Complete modal overlay showing the animated signature weave,
 * dynamically cycling through authentic prepress processing stages.
 */
@Composable
fun SignatureWeaveDialog(
    message: String = "Weaving Pages…",
    subtitle: String? = null,
    useInlineOverlay: Boolean = false,
    onDismissRequest: (() -> Unit)? = null
) {
    val prepressStages = remember {
        listOf(
            "Synthesizing Signature Signatures…",
            "Calculating Creep & Bleed Offsets…",
            "Harmonizing Duplex Alignment…",
            "Compiling Vector Imposition PDF…"
        )
    }

    var currentStageIndex by remember { mutableIntStateOf(0) }
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val dialogController = rememberExpressiveDialogController()

    val titleColor = when {
        isLiquid && !isLightTone -> Color.White
        isLiquid -> Color(0xFF0F172A)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val stageAccent = if (isLiquid && !isLightTone) {
        Color(0xFF38BDF8)
    } else {
        MaterialTheme.colorScheme.primary
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1200)
            currentStageIndex = (currentStageIndex + 1) % prepressStages.size
        }
    }

    val dialogBody: @Composable () -> Unit = {
        ExpressiveModalSurface(
            cornerRadius = 28.dp,
            strongRim = true,
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .widthIn(min = 264.dp, max = 352.dp)
                .expressiveDialogMotion(dialogController)
                .testTag("signature_weave_dialog")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isCompactHeight = maxHeight < 260.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isCompactHeight) 18.dp else 22.dp,
                            vertical = if (isCompactHeight) 16.dp else 22.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    SignatureWeaveLoadingAnimation(
                        size = if (isCompactHeight) 80.dp else 102.dp
                    )

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 16.dp))

                    Text(
                        text = tr(message),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    AnimatedContent(
                        targetState = tr(subtitle ?: prepressStages[currentStageIndex]),
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(90)) togetherWith fadeOut(tween(80))
                            } else {
                                (slideInVertically(animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 680f)) { it / 3 } +
                                    fadeIn(animationSpec = ExpressiveMotion.navigationFade)) togetherWith
                                    (slideOutVertically(animationSpec = tween(115)) { -it / 3 } +
                                        fadeOut(animationSpec = tween(100))) using
                                    androidx.compose.animation.SizeTransform(clip = true)
                            }
                        },
                        label = "prepress_stage_subtitle"
                    ) { stageText ->
                        Text(
                            text = stageText,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 16.sp,
                            color = stageAccent,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in prepressStages.indices) {
                            val isActive = i == currentStageIndex
                            val dotWidth by animateDpAsState(
                                targetValue = if (isActive) 20.dp else 6.dp,
                                animationSpec = ExpressiveMotion.respectReducedMotion(reducedMotion, ExpressiveMotion.fastSpatialDp),
                                label = "stage_dot_w_$i"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (isActive) stageAccent else titleColor.copy(alpha = 0.24f),
                                animationSpec = ExpressiveMotion.effects,
                                label = "stage_dot_c_$i"
                            )
                            Box(
                                modifier = Modifier
                                    .size(dotWidth, 6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(dotColor)
                            )
                        }
                    }
                }
            }
        }
    }

    if (useInlineOverlay) {
        val predictiveBackState = com.example.ui.theme.rememberPredictiveBackState()
        com.example.ui.theme.SafePredictiveBackHandler(
            enabled = onDismissRequest != null,
            state = predictiveBackState
        ) {
            onDismissRequest?.let { dialogController.dismissFromPredictiveBack(it) }
        }
        val belowHaze = LocalBackgroundHazeState.current
        val isBlurActive = isLiquid || materialBlurEnabled
        val windowBlurReady = com.example.ui.theme.LocalWindowBlurReady.current
        val disableHeavyShaders = com.example.ui.theme.LocalDisableHeavyShaders.current
        val canRenderOverlayBlur = isBlurActive && windowBlurReady && !disableHeavyShaders && belowHaze != null
        val baseScrimAlpha = if (isBlurActive) 0.24f else 0.38f
        val fixedBlurDp = if (isLiquid) {
            ((LocalLiquidBlurRadius.current / 75f) * 26f).coerceIn(10f, 28f).dp
        } else {
            (LocalMaterialBlurRadius.current.coerceIn(8f, 28f) * 0.85f).coerceAtLeast(1f).dp
        }
        val scrimTint = Color.Black.copy(alpha = baseScrimAlpha)
        val scrimBlurStyle = remember(fixedBlurDp, scrimTint) {
            HazeBlurStyle {
                blurEnabled(true)
                backgroundColor(Color.Transparent)
                blurRadius(fixedBlurDp)
                noiseFactor(0f)
                colorEffects(listOf(HazeColorEffect.tint(scrimTint)))
                fallbackColorEffect(HazeColorEffect.tint(scrimTint))
            }
        }
        val scrimAlphaMultiplier = remember(dialogController, predictiveBackState) {
            {
                (dialogController.alpha.value.coerceIn(0f, 1f) *
                    com.example.ui.theme.PredictiveBackMath.computeScrimAlphaMultiplier(predictiveBackState.visualProgress))
                    .coerceIn(0f, 1f)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(140f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onDismissRequest?.let { dialogController.dismiss(it) } }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (canRenderOverlayBlur && belowHaze != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .graphicsLayer { alpha = scrimAlphaMultiplier() }
                        .hazeBlur(
                            input = HazeInput.Sources(belowHaze),
                            style = scrimBlurStyle,
                            performanceMode = HazePerformanceMode.Default
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .drawBehind {
                            val p = scrimAlphaMultiplier()
                            if (p > 0.005f) {
                                drawRect(Color.Black.copy(alpha = baseScrimAlpha * p))
                            }
                        }
                )
            }
            Box(
                modifier = Modifier
                    .zIndex(1f)
                    .predictiveBackTransform(predictiveBackState, clipCorners = false)
            ) {
                dialogBody()
            }
        }
    } else {
        val dialogBlurPx = LocalMaterialBlurRadius.current.toInt().coerceIn(12, 48)
        val fallbackBackState = com.example.ui.theme.rememberPredictiveBackState()
        Dialog(
            onDismissRequest = { onDismissRequest?.let { dialogController.dismiss(it) } },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            val dialogView = androidx.compose.ui.platform.LocalView.current
            androidx.compose.runtime.SideEffect {
                val dialogWindow = (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
                runCatching { dialogWindow?.setDimAmount(0f) }
                applyAndroid16DialogWindowBlur(
                    window = dialogWindow,
                    enabled = isLiquid || materialBlurEnabled,
                    blurRadiusPx = dialogBlurPx
                )
            }
            com.example.ui.theme.SafePredictiveBackHandler(
                enabled = onDismissRequest != null,
                state = fallbackBackState
            ) {
                onDismissRequest?.let { dialogController.dismissFromPredictiveBack(it) }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val p = (dialogController.alpha.value.coerceIn(0f, 1f) *
                            com.example.ui.theme.PredictiveBackMath.computeScrimAlphaMultiplier(fallbackBackState.visualProgress))
                            .coerceIn(0f, 1f)
                        if (p > 0.005f) {
                            drawRect(Color.Black.copy(alpha = 0.38f * p))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.predictiveBackTransform(fallbackBackState, clipCorners = false)) {
                    dialogBody()
                }
            }
        }
    }
}
