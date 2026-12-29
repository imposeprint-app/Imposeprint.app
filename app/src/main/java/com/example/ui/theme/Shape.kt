package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape

/**
 * Material 3 Expressive Shape Scale (continuous squircle curvature)
 */
val ExpressiveShapes = Shapes(
    extraSmall = ContinuousRoundedCornerShape(10.dp),
    small = ContinuousRoundedCornerShape(14.dp),
    medium = ContinuousRoundedCornerShape(22.dp),
    large = ContinuousRoundedCornerShape(28.dp),
    extraLarge = ContinuousRoundedCornerShape(36.dp)
)

val PillShape = RoundedCornerShape(percent = 50)
val SheetCornerShape = ContinuousRoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomEnd = 0.dp, bottomStart = 0.dp)
val FloatingBarShape = ContinuousRoundedCornerShape(34.dp)
val DocumentCardShape = ContinuousRoundedCornerShape(24.dp)
val ThumbnailCardShape = ContinuousRoundedCornerShape(16.dp)
val BadgePillShape = ContinuousRoundedCornerShape(10.dp)
