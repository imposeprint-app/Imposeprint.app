package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.rememberUnifiedSpecularRim

/**
 * Unified in-app Page Weaver brand icon that matches the Android adaptive launcher icon 1:1.
 * Maps the 72dp visible viewport [18..90] of the 108dp adaptive icon cleanly onto the target size.
 */
@Composable
fun PageWeaverBrandIcon(
    size: Dp = 50.dp,
    cornerRadius: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val glassBorder = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (isLiquid) {
                    Modifier
                        .clip(shape)
                        .border(1.2.dp, glassBorder, shape)
                } else {
                    Modifier
                        .shadow(
                            elevation = 5.dp,
                            shape = shape,
                            ambientColor = Color(0xFF1D4ED8),
                            spotColor = Color(0xFF0891B2)
                        )
                        .clip(shape)
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Map adaptive viewport [18..90] -> [0..w]
            val s = w / 72f
            fun vx(x: Float) = (x - 18f) * s
            fun vy(y: Float) = (y - 18f) * s
            fun vs(v: Float) = v * s

            // 1. Indigo-Cobalt-Cyan diagonal gradient background
            drawRect(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF172554),
                        0.52f to Color(0xFF2563EB),
                        1.0f to Color(0xFF0891B2)
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            // Soft upper-left studio sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x33FFFFFF), Color.Transparent),
                    center = Offset(vx(32f), vy(28f)),
                    radius = vs(68f)
                ),
                radius = vs(68f),
                center = Offset(vx(32f), vy(28f))
            )

            // 2. Back sheet shadow + frosted periwinkle sheet (29..65, 29..71, r=5.5)
            val sheetCorner = CornerRadius(vs(5.5f), vs(5.5f))
            drawRoundRect(
                color = Color(0x380B132B),
                topLeft = Offset(vx(29f), vy(31.5f)),
                size = Size(vs(36f), vs(42f)),
                cornerRadius = sheetCorner
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFEFF6FF), Color(0xFFBFDBFE)),
                    start = Offset(vx(29f), vy(29f)),
                    end = Offset(vx(65f), vy(71f))
                ),
                topLeft = Offset(vx(29f), vy(29f)),
                size = Size(vs(36f), vs(42f)),
                cornerRadius = sheetCorner
            )

            // 3. Editorial lines on back sheet
            val lineColor = Color(0xFF3B82F6).copy(alpha = 0.55f)
            val lineCorner = CornerRadius(vs(1f), vs(1f))
            drawRoundRect(lineColor, Offset(vx(33f), vy(34.5f)), Size(vs(18f), vs(2.4f)), lineCorner)
            drawRoundRect(lineColor, Offset(vx(33f), vy(42f)), Size(vs(7.5f), vs(2.4f)), lineCorner)
            drawRoundRect(lineColor, Offset(vx(33f), vy(48f)), Size(vs(7.5f), vs(2.4f)), lineCorner)
            drawRoundRect(lineColor, Offset(vx(33f), vy(54f)), Size(vs(6.2f), vs(2.4f)), lineCorner)

            // 4. Front imposition sheet shadow + crisp paper white (43..79, 37..79, r=5.5)
            drawRoundRect(
                color = Color(0x4D0B132B),
                topLeft = Offset(vx(43f), vy(39.5f)),
                size = Size(vs(36f), vs(42f)),
                cornerRadius = sheetCorner
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(vx(43f), vy(37f)),
                size = Size(vs(36f), vs(42f)),
                cornerRadius = sheetCorner
            )

            // 5. 2x2 Imposition grid cells
            val cellCorner = CornerRadius(vs(2f), vs(2f))
            val cellSize = Size(vs(11f), vs(12f))
            drawRoundRect(Color(0xFF1D4ED8), Offset(vx(48f), vy(45f)), cellSize, cellCorner)
            drawRoundRect(Color(0xFF0891B2), Offset(vx(63f), vy(45f)), cellSize, cellCorner)
            drawRoundRect(Color(0xFF0891B2), Offset(vx(48f), vy(60.5f)), cellSize, cellCorner)
            drawRoundRect(Color(0xFF1D4ED8), Offset(vx(63f), vy(60.5f)), cellSize, cellCorner)

            // 6. Amber signature bookmark ribbon
            val ribbon = Path().apply {
                moveTo(vx(68f), vy(37f))
                lineTo(vx(73.5f), vy(37f))
                lineTo(vx(73.5f), vy(44.8f))
                lineTo(vx(70.75f), vy(42.7f))
                lineTo(vx(68f), vy(44.8f))
                close()
            }
            drawPath(path = ribbon, color = Color(0xFFF59E0B))
        }
    }
}
