package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.rememberAnimationSpeedScale
import com.example.ui.theme.rememberIsReducedMotionEnabled
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.util.tr
import kotlinx.coroutines.launch

/**
 * Mood variants for Weavey, Page Weaver's friendly cartoon mascot & brand ambassador.
 */
enum class WeaveyMood {
    HELLO,
    GUIDE_REPLAY,
    CELEBRATE
}

/**
 * Animated cartoon portrait badge for Weavey on a crisp blank white canvas, zoomed in for sharp focus.
 * Features a gentle floating bob (honoring Reduced Motion), spring entrance pop,
 * and playful tap-to-boop wiggle with tactile haptic feedback.
 */
@Composable
fun WeaveyAvatar(
    mood: WeaveyMood,
    size: Dp = 84.dp,
    interactive: Boolean = true,
    boopTrigger: Int = 0,
    onBoop: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberIsReducedMotionEnabled()
    val colorful = LocalThemeColorfulPalette.current

    val drawableRes = when (mood) {
        WeaveyMood.CELEBRATE -> R.drawable.img_weavey_celebrate_clean_1797174204132
        WeaveyMood.HELLO, WeaveyMood.GUIDE_REPLAY -> R.drawable.img_weavey_hello_clean_1797174180176
    }

    val description = when (mood) {
        WeaveyMood.CELEBRATE -> tr("Impo, ImposePrint mascot celebrating your completed export")
        WeaveyMood.GUIDE_REPLAY -> tr("Impo, ImposePrint mascot waving hello for your guide replay")
        WeaveyMood.HELLO -> tr("Impo, ImposePrint mascot waving hello")
    }

    val entranceScale = remember { Animatable(if (reducedMotion) 1f else 0.72f) }
    val boopScale = remember { Animatable(1f) }
    val boopWiggle = remember { Animatable(0f) }

    LaunchedEffect(mood, reducedMotion) {
        if (reducedMotion) {
            entranceScale.snapTo(1f)
        } else {
            entranceScale.snapTo(0.76f)
            entranceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    LaunchedEffect(boopTrigger) {
        if (boopTrigger > 0 && !reducedMotion) {
            launch {
                boopScale.snapTo(0.88f)
                boopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioHighBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                boopWiggle.snapTo(-9f)
                boopWiggle.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.35f,
                        stiffness = 420f
                    )
                )
            }
        }
    }

    val weaveySpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val floatOffsetDp: Float
    val idleTiltDeg: Float
    if (reducedMotion || weaveySpeedScale <= 0f) {
        floatOffsetDp = 0f
        idleTiltDeg = 0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "weavey_idle_motion")
        val floatState by infiniteTransition.animateFloat(
            initialValue = -2.2f,
            targetValue = 2.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = com.example.ui.theme.ExpressiveMotion.scaledDuration(1900, weaveySpeedScale, false),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "weavey_float_y"
        )
        val tiltState by infiniteTransition.animateFloat(
            initialValue = -2.0f,
            targetValue = 2.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = com.example.ui.theme.ExpressiveMotion.scaledDuration(2400, weaveySpeedScale, false),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "weavey_idle_tilt"
        )
        floatOffsetDp = floatState
        idleTiltDeg = tiltState
    }

    val cornerRadius = (size.value * 0.28f).dp.coerceIn(12.dp, 26.dp)
    val avatarShape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius)
    val ringBrush = remember(mood, colorful) {
        if (mood == WeaveyMood.CELEBRATE) {
            Brush.linearGradient(
                listOf(colorful.amber, colorful.cyan, colorful.primary, colorful.emerald)
            )
        } else {
            Brush.linearGradient(
                listOf(colorful.cyan, colorful.primary, colorful.amber)
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .then(if (interactive) Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp) else Modifier)
            .size(size)
            .graphicsLayer {
                val combinedScale = entranceScale.value * boopScale.value
                scaleX = combinedScale
                scaleY = combinedScale
                translationY = if (reducedMotion) 0f else floatOffsetDp.dp.toPx()
                rotationZ = (if (reducedMotion) 0f else idleTiltDeg) + boopWiggle.value
            }
            .shadow(
                elevation = 8.dp,
                shape = avatarShape,
                ambientColor = colorful.primary.copy(alpha = 0.38f),
                spotColor = colorful.cyan.copy(alpha = 0.38f)
            )
            .clip(avatarShape)
            .background(Color.White, avatarShape)
            .border(width = 2.2.dp, brush = ringBrush, shape = avatarShape)
            .then(
                if (interactive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true)
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBoop?.invoke()
                        if (!reducedMotion) {
                            scope.launch {
                                launch {
                                    boopScale.snapTo(0.88f)
                                    boopScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioHighBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                                launch {
                                    boopWiggle.snapTo(-9f)
                                    boopWiggle.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.35f,
                                            stiffness = 420f
                                        )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
            .testTag("weavey_avatar"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Tighter focal zoom so Weavey fills the clean white badge boldly
                    scaleX = 1.14f
                    scaleY = 1.14f
                }
        )
    }
}

/**
 * Rich, conversational quotes spoken by Weavey for each app mood.
 */
private fun weaveyQuotesForMood(mood: WeaveyMood): List<String> = when (mood) {
    WeaveyMood.HELLO -> listOf(
        "Hehe! Nice to meet you! Pick any PDF, photo, or scan and I'll help fold it into perfection.",
        "Fun fact: switching to 2-Up or Booklet layout immediately cuts your paper usage in half!",
        "Everything happens right on your device — 100% offline, private, and lightning fast.",
        "Want to print a giant wall poster? Try Poster Tiling to split one page across 2×2 or 3×3 sheets!",
        "You can even turn 8 pages into a pocket Mini-Zine printed on a single sheet of paper.",
        "Don't worry about messing up — ImposePrint saves Auto-Drafts and gives you full Undo & Redo.",
        "Try tapping any interactive layout chip below to watch the live print schematic update in real time!",
        "Need crisp trim guides? Enable Cut Lines & Registration Marks so every fold lines up cleanly.",
        "Have photos of whiteboard notes or handouts? Use the Photo Picker or built-in Document Scanner to combine them!",
        "When you're ready to print double-sided on a home printer, just long-press the Print icon for Odd & Even passes.",
        "You can customize ImposePrint's look anytime with Liquid Glass, Material 3 Expressive, or Curated Studio themes!",
        "Ready to dive in? Tap Next and I'll walk you through every studio tool step by step!"
    )
    WeaveyMood.GUIDE_REPLAY -> listOf(
        "Hehe, welcome back! Always happy to do a quick studio walkthrough whenever you need a refresher.",
        "Pro tip: tap the small live preview thumbnail in the bottom-left dock anytime to open full Live Schematics!",
        "Long-press the Print button in the top bar for Only Odd, Only Even, or Custom sheet sequences like 1, 2, 5, 7.",
        "Did you know you can export not just PDFs, but also crisp PNG, JPEG, WebP, DOCX, HTML, and TXT files?",
        "Use the Pages drawer to drag-reorder, rotate, crop margins, or drop in blank spacer sheets.",
        "Turn on Crop Studio to trim dark scanner borders before imposing — your booklets will look store-bought!",
        "Making a thick zine or manual? Add a center gutter margin so your binding never swallows inner text.",
        "Check Print Savings in Settings to see how many real sheets of paper you've saved so far!",
        "Want to test a layout risk-free? Launch the 8-page Sample Publication anytime from Settings or the end of this guide.",
        "Switch between Impose Layout and Read & Edit Text (OCR) at the top to copy or inspect text on your pages.",
        "You can tailor your export DPI, JPEG quality, compression, and filename templates right in the Export Studio.",
        "Tap any step dot at the bottom to jump straight to the exact trick you want to review!"
    )
    WeaveyMood.CELEBRATE -> listOf(
        "Woohoo! High-five — that export turned out razor-sharp and ready for the press!",
        "Fresh pages smell the best, don't they? You can open, share, print, or save to Drive right below!",
        "Look at those clean edges and crisp margins — your printer is going to love this file.",
        "Another masterpiece off the press! Every sheet has been verified and packaged with care.",
        "Fun tip: if you're printing a folded booklet on a home printer, print Odd pages first, flip the stack, then print Even!",
        "Need another format of the exact same layout? Jump right back to Export for PNG, WebP, DOCX, or HTML anytime.",
        "Your project is safely auto-saved as a draft too, so you can come back and tweak margins whenever you like.",
        "Every sheet saved is a win for your wallet and the planet — nice work!",
        "Ready to share with classmates, teammates, or a local print shop? Hit Share or Save to Drive below!",
        "Ta-da! That golden wax seal means your imposition order and page geometry passed every check.",
        "If you're folding a booklet, crease gently along the center spine with a ruler for a super crisp finish!",
        "I'm so proud of this one! Whenever you have more pages to weave, I'll be right here cheering you on!"
    )
}

/**
 * Expressive mascot greeting banner featuring Weavey and an interactive multi-sentence speech bubble.
 * Tapping Weavey or the card cycles through Weavey's many playful sentences with a spring bounce.
 * Adapts automatically across Material 3 Expressive, Liquid Glass Dark/Light, Pure Black, and Pure White.
 */
@Composable
fun WeaveyGreetingBanner(
    mood: WeaveyMood,
    headline: String,
    message: String,
    badgeText: String = tr("IMPO"),
    accent: Color = LocalThemeColorfulPalette.current.primary,
    extraQuotes: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current

    val titleColor = when {
        isLiquid && !isLightTone -> Color.White
        isLiquid && isLightTone -> Color(0xFF0F172A)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val bodyColor = when {
        isLiquid && !isLightTone -> Color.White.copy(alpha = 0.88f)
        isLiquid && isLightTone -> Color(0xFF334155)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val allQuotes = remember(mood, extraQuotes) {
        extraQuotes + weaveyQuotesForMood(mood)
    }
    var boopCount by remember(mood, message) { mutableIntStateOf(0) }
    val activeSpeech = if (boopCount == 0) {
        message
    } else {
        tr(allQuotes[(boopCount - 1) % allQuotes.size])
    }

    val badgeIcon = when (mood) {
        WeaveyMood.CELEBRATE -> Icons.Default.Verified
        WeaveyMood.GUIDE_REPLAY -> Icons.Default.AutoAwesome
        WeaveyMood.HELLO -> Icons.Default.Star
    }

    val cardInteraction = remember { MutableInteractionSource() }

    StudioGlassCard(
        cornerRadius = 24.dp,
        accentBorder = accent,
        modifier = modifier
            .fillMaxWidth()
            .testTag("weavey_greeting_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = cardInteraction,
                    indication = androidx.compose.material3.ripple(bounded = true)
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    boopCount += 1
                }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            WeaveyAvatar(
                mood = mood,
                size = 86.dp,
                interactive = true,
                boopTrigger = boopCount,
                onBoop = { boopCount += 1 }
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isLiquid && !isLightTone) accent.copy(alpha = 0.28f) else accent.copy(alpha = 0.14f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = accent.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = if (isLiquid && !isLightTone) Color.White else accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isLiquid && !isLightTone) Color.White else accent,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor,
                    lineHeight = 20.sp
                )

                val speechReducedMotion = rememberIsReducedMotionEnabled()
                val speechSpeedScale = rememberAnimationSpeedScale()
                AnimatedContent(
                    targetState = activeSpeech,
                    transitionSpec = {
                        ContentTransform(
                            targetContentEnter = fadeIn(ExpressiveMotion.scaledTween(180, speechSpeedScale, speechReducedMotion)),
                            initialContentExit = fadeOut(ExpressiveMotion.scaledTween(130, speechSpeedScale, speechReducedMotion)),
                            sizeTransform = SizeTransform(clip = true)
                        )
                    },
                    label = "weavey_speech_bubble"
                ) { speechText ->
                    Text(
                        text = speechText,
                        style = MaterialTheme.typography.bodySmall,
                        color = bodyColor,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(1.dp))
                val promptHint = if (boopCount == 0) {
                    tr("Tap Impo to hear more tips & hellos")
                } else {
                    val idx = ((boopCount - 1) % allQuotes.size) + 1
                    "${tr("Tap Impo for more")} • $idx/${allQuotes.size}"
                }
                Text(
                    text = promptHint,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLiquid && !isLightTone) colorful.cyan else accent.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/**
 * Compact mascot strip for guide steps and floating workspace tour cards.
 * Tapping the strip cycles through Weavey's playful extra lines with a bounce!
 */
@Composable
fun WeaveyCompactStrip(
    mood: WeaveyMood,
    message: String,
    accent: Color = LocalThemeColorfulPalette.current.primary,
    extraQuotes: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current

    val textColor = when {
        isLiquid && !isLightTone -> Color.White
        isLiquid && isLightTone -> Color(0xFF0F172A)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val chipBg = when {
        isLiquid && !isLightTone -> Color.White.copy(alpha = 0.14f)
        isLiquid && isLightTone -> Color.White.copy(alpha = 0.55f)
        else -> accent.copy(alpha = 0.10f)
    }

    val cycleQuotes = remember(mood, extraQuotes) {
        if (extraQuotes.isNotEmpty()) extraQuotes else weaveyQuotesForMood(mood)
    }
    var tapCount by remember(mood, message) { mutableIntStateOf(0) }
    val activeLine = if (tapCount == 0) {
        message
    } else {
        tr(cycleQuotes[(tapCount - 1) % cycleQuotes.size])
    }

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
        color = chipBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                tapCount += 1
            }
            .testTag("weavey_compact_strip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WeaveyAvatar(
                mood = mood,
                size = 52.dp,
                interactive = true,
                boopTrigger = tapCount,
                onBoop = { tapCount += 1 }
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Impo"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isLiquid && !isLightTone) Color.White else accent,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = tr("Tap for more"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLiquid && !isLightTone) colorful.cyan.copy(alpha = 0.9f) else accent.copy(alpha = 0.78f),
                        fontSize = 10.sp
                    )
                }
                val compactReducedMotion = rememberIsReducedMotionEnabled()
                val compactSpeedScale = rememberAnimationSpeedScale()
                AnimatedContent(
                    targetState = activeLine,
                    transitionSpec = {
                        ContentTransform(
                            targetContentEnter = fadeIn(ExpressiveMotion.scaledTween(160, compactSpeedScale, compactReducedMotion)),
                            initialContentExit = fadeOut(ExpressiveMotion.scaledTween(120, compactSpeedScale, compactReducedMotion)),
                            sizeTransform = SizeTransform(clip = true)
                        )
                    },
                    label = "weavey_compact_speech"
                ) { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}
