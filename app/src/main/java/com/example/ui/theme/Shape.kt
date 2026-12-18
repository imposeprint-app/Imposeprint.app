package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive Shape Scale
 */
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

val PillShape = RoundedCornerShape(percent = 50)
val SheetCornerShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
val FloatingBarShape = RoundedCornerShape(34.dp)
val DocumentCardShape = RoundedCornerShape(24.dp)
val ThumbnailCardShape = RoundedCornerShape(16.dp)
val BadgePillShape = RoundedCornerShape(10.dp)
