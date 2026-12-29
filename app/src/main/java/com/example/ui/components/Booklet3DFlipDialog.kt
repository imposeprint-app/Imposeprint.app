package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PageItem
import com.example.ui.theme.ExpressiveMotion
import com.example.util.tr

/**
 * Embedded 3D Reader Spread Flipper inside the Prepress Proofing Previewer.
 */
@Composable
fun Booklet3DFlipEmbeddedView(
    pages: List<PageItem>,
    modifier: Modifier = Modifier
) {
    val paddedCount = if (pages.isEmpty()) 4 else ((pages.size + 3) / 4) * 4
    val spreads = remember(pages, paddedCount) {
        val result = mutableListOf<Pair<Int?, Int?>>()
        result.add(Pair(null, 0)) // Front Cover
        var left = 1
        var right = 2
        while (left < paddedCount - 1) {
            result.add(Pair(left, right))
            left += 2
            right += 2
        }
        result.add(Pair(paddedCount - 1, null)) // Back Cover
        result
    }

    var currentSpreadIndex by remember { mutableIntStateOf(0) }
    var previousSpreadIndex by remember { mutableIntStateOf(0) }
    val flipTurnTilt = remember { Animatable(0f) }

    LaunchedEffect(spreads.size) {
        val maxIdx = spreads.lastIndex.coerceAtLeast(0)
        if (currentSpreadIndex > maxIdx) {
            currentSpreadIndex = maxIdx
        }
    }

    val clampedSpreadIndex = currentSpreadIndex.coerceIn(0, spreads.lastIndex.coerceAtLeast(0))

    LaunchedEffect(clampedSpreadIndex) {
        val dir = if (clampedSpreadIndex >= previousSpreadIndex) -1f else 1f
        previousSpreadIndex = clampedSpreadIndex
        flipTurnTilt.snapTo(dir * 22f)
        flipTurnTilt.animateTo(
            targetValue = 0f,
            animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        val currentSpreadLabel = when (clampedSpreadIndex) {
            0 -> tr("Front Cover")
            spreads.lastIndex -> tr("Back Cover")
            else -> {
                val activeSpread = spreads.getOrElse(clampedSpreadIndex) { Pair(null, 0) }
                "${tr("Spread")} $clampedSpreadIndex • ${tr("Pages")} ${(activeSpread.first ?: 0) + 1}–${(activeSpread.second ?: 0) + 1}"
            }
        }
        AnimatedContent(
            targetState = currentSpreadLabel,
            transitionSpec = {
                fadeIn(animationSpec = ExpressiveMotion.navigationFade) togetherWith
                    fadeOut(animationSpec = androidx.compose.animation.core.tween(100))
            },
            label = "booklet_spread_title"
        ) { titleText ->
            Text(
                text = titleText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = clampedSpreadIndex,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val dir = if (forward) 1 else -1
                    ((slideInHorizontally(animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 680f)) { dir * it / 2 } +
                        scaleIn(initialScale = 0.92f, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.88f, stiffness = 680f)) +
                        fadeIn(animationSpec = ExpressiveMotion.navigationFade)) togetherWith
                        (slideOutHorizontally(animationSpec = androidx.compose.animation.core.tween(130)) { -dir * it / 2 } +
                            scaleOut(targetScale = 0.92f, animationSpec = androidx.compose.animation.core.tween(120)) +
                            fadeOut(animationSpec = androidx.compose.animation.core.tween(110)))).apply {
                        targetContentZIndex = if (forward) 1f else -1f
                    } using androidx.compose.animation.SizeTransform(clip = true)
                },
                contentAlignment = Alignment.Center,
                label = "embedded_3d_spread_turn"
            ) { spreadIdx ->
                val displaySpread = spreads.getOrElse(spreadIdx) { Pair(null, 0) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .aspectRatio(1.42f)
                        .graphicsLayer {
                            rotationX = 6f
                            rotationY = flipTurnTilt.value
                            cameraDistance = 16f * density
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        val leftPageIdx = displaySpread.first
                        if (leftPageIdx != null) {
                            val pageItem = pages.getOrNull(leftPageIdx)
                            BookletLeafPage(
                                pageNumber = leftPageIdx + 1,
                                pageItem = pageItem,
                                isLeftPage = true
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.45f),
                                        Color(0xFF64748B),
                                        Color.Black.copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        val rightPageIdx = displaySpread.second
                        if (rightPageIdx != null) {
                            val pageItem = pages.getOrNull(rightPageIdx)
                            BookletLeafPage(
                                pageNumber = rightPageIdx + 1,
                                pageItem = pageItem,
                                isLeftPage = false
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = { if (clampedSpreadIndex > 0) currentSpreadIndex = clampedSpreadIndex - 1 },
                enabled = clampedSpreadIndex > 0,
                modifier = Modifier.testTag("embedded_3d_prev_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = tr("Previous Spread"))
            }

            if (spreads.size <= 9) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    spreads.forEachIndexed { idx, _ ->
                        val active = idx == clampedSpreadIndex
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 16.dp else 6.dp,
                            animationSpec = ExpressiveMotion.fastSpatialDp,
                            label = "booklet_dot_w_$idx"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            animationSpec = ExpressiveMotion.effects,
                            label = "booklet_dot_c_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 22.dp, minHeight = 48.dp)
                                .clickable { currentSpreadIndex = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = dotWidth, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${clampedSpreadIndex + 1} / ${spreads.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            FilledTonalIconButton(
                onClick = { if (clampedSpreadIndex < spreads.lastIndex) currentSpreadIndex = clampedSpreadIndex + 1 },
                enabled = clampedSpreadIndex < spreads.lastIndex,
                modifier = Modifier.testTag("embedded_3d_next_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = tr("Next Spread"))
            }
        }
    }
}

@Composable
private fun BookletLeafPage(
    pageNumber: Int,
    pageItem: PageItem?,
    isLeftPage: Boolean
) {
    val shape = if (isLeftPage) {
        RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
    } else {
        RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .shadow(10.dp, shape)
            .clip(shape)
            .background(Color(0xFFFAF9F5))
            .border(1.dp, Color(0xFFE2E8F0), shape)
    ) {
        val effectiveBmp = pageItem?.takeIf { !it.isBlank }?.effectiveBitmap
        if (effectiveBmp != null && !effectiveBmp.isRecycled) {
            val pageImageBmp = remember(effectiveBmp) { effectiveBmp.asImageBitmap() }
            Image(
                bitmap = pageImageBmp,
                contentDescription = "${tr("Page")} $pageNumber",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${tr("Blank Leaf")}\n(${tr("Page")} $pageNumber)",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Inner spine shadow gradient for realistic 3D book depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = if (isLeftPage) {
                            listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.14f)
                            )
                        } else {
                            listOf(
                                Color.Black.copy(alpha = 0.14f),
                                Color.Transparent,
                                Color.Transparent
                            )
                        }
                    )
                )
        )

        // Page Number Corner Badge
        Surface(
            shape = CircleShape,
            color = Color(0xFF0F172A).copy(alpha = 0.78f),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.3f)),
            modifier = Modifier
                .align(if (isLeftPage) Alignment.BottomStart else Alignment.BottomEnd)
                .padding(8.dp)
        ) {
            Text(
                text = "$pageNumber",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}
