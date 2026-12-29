package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.themedCardContainerColor

/**
 * AnimatedImpositionMatrix:
 * A visual widget depicting a miniature press sheet with 4 or 8 page cells.
 * As the user switches between 1-Up, 2-Up, 4-Up, and Booklet modes, the page blocks
 * morph and glide seamlessly into their new spatial bounds with spring physics.
 */
@Composable
fun AnimatedImpositionMatrix(
    layoutMode: LayoutMode,
    impositionOrder: ImpositionOrder,
    sheetWidth: Dp = 100.dp,
    sheetHeight: Dp = 70.dp,
    modifier: Modifier = Modifier
) {
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isPureWhite) Color.White else themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(
            1.2.dp,
            MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = 4.dp,
        modifier = modifier.size(sheetWidth, sheetHeight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
        ) {
            // Center spine / fold guide line for booklet / 2-up
            val isSpineVisible = layoutMode == LayoutMode.TWO_IN_ONE || impositionOrder == ImpositionOrder.BOOKLET

            AnimatedVisibility(
                visible = isSpineVisible,
                enter = fadeIn(animationSpec = ExpressiveMotion.navigationFade) + scaleIn(initialScale = 0.6f, animationSpec = ExpressiveMotion.bouncyScale),
                exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(110)) + scaleOut(targetScale = 0.6f, animationSpec = androidx.compose.animation.core.tween(110)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .size(1.5.dp, sheetHeight)
                        .background(colorful.cyan.copy(alpha = 0.55f))
                )
            }

            // We simulate 4 core page cells (Pages 1, 2, 3, 4)
            // Depending on mode, calculate their normalized X, Y, Width, Height (0f..1f)
            val (cols, rows) = when (layoutMode) {
                LayoutMode.ONE_IN_ONE -> Pair(1, 1)
                LayoutMode.TWO_IN_ONE -> Pair(2, 1)
                LayoutMode.TWO_IN_ONE_VERTICAL -> Pair(1, 2)
                LayoutMode.FOUR_IN_ONE -> Pair(2, 2)
                LayoutMode.SIX_IN_ONE -> Pair(3, 2)
                LayoutMode.EIGHT_IN_ONE -> Pair(4, 2)
                else -> Pair(layoutMode.cols.coerceAtLeast(1), layoutMode.rows.coerceAtLeast(1))
            }

            val maxCells = (cols * rows).coerceAtMost(4)

            for (i in 0 until 4) {
                val isActiveCell = i < maxCells

                val colIndex = if (isActiveCell) i % cols else 0
                val rowIndex = if (isActiveCell) i / cols else 0

                val targetNormX = if (isActiveCell) (colIndex.toFloat() / cols.toFloat()) else 0f
                val targetNormY = if (isActiveCell) (rowIndex.toFloat() / rows.toFloat()) else 0f
                val targetNormW = if (isActiveCell) (1f / cols.toFloat()) else 0f
                val targetNormH = if (isActiveCell) (1f / rows.toFloat()) else 0f

                val animX by animateFloatAsState(
                    targetValue = targetNormX,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                    label = "matrix_x_$i"
                )
                val animY by animateFloatAsState(
                    targetValue = targetNormY,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                    label = "matrix_y_$i"
                )
                val animW by animateFloatAsState(
                    targetValue = targetNormW,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                    label = "matrix_w_$i"
                )
                val animH by animateFloatAsState(
                    targetValue = targetNormH,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                    label = "matrix_h_$i"
                )
                val cellPopScale by animateFloatAsState(
                    targetValue = if (isActiveCell) 1f else 0.7f,
                    animationSpec = ExpressiveMotion.bouncyScale,
                    label = "matrix_cell_scale_$i"
                )

                val cellColor by animateColorAsState(
                    targetValue = when {
                        !isActiveCell -> Color.Transparent
                        impositionOrder == ImpositionOrder.BOOKLET && (i == 0 || i == 3) -> Color(0xFF2563EB) // Outer booklet cover (Cobalt)
                        impositionOrder == ImpositionOrder.BOOKLET -> Color(0xFFF59E0B) // Inner booklet fold (Amber)
                        i % 2 == 0 -> Color(0xFF2563EB)
                        else -> Color(0xFF0891B2)
                    },
                    animationSpec = ExpressiveMotion.effects,
                    label = "matrix_color_$i"
                )

                if (animW > 0.05f && animH > 0.05f) {
                    val cellWidthDp = sheetWidth * animW - 4.dp
                    val cellHeightDp = sheetHeight * animH - 4.dp
                    val cellOffsetX = sheetWidth * animX + 2.dp
                    val cellOffsetY = sheetHeight * animY + 2.dp

                    Box(
                        modifier = Modifier
                            .offset(x = cellOffsetX, y = cellOffsetY)
                            .size(cellWidthDp.coerceAtLeast(4.dp), cellHeightDp.coerceAtLeast(4.dp))
                            .scale(cellPopScale)
                            .clip(RoundedCornerShape(4.dp))
                            .background(cellColor.copy(alpha = 0.28f))
                            .border(1.dp, cellColor, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cellWidthDp > 16.dp && cellHeightDp > 16.dp) {
                            val labelText = if (impositionOrder == ImpositionOrder.BOOKLET && layoutMode == LayoutMode.TWO_IN_ONE) {
                                if (i == 0) "4" else "1"
                            } else {
                                "${i + 1}"
                            }
                            Text(
                                text = labelText,
                                color = cellColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (cols >= 4) 8.sp else 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
