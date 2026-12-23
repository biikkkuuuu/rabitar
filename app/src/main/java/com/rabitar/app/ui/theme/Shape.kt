package com.rabitar.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val PillShape = RoundedCornerShape(50)
val CardShape = RoundedCornerShape(28.dp)

val RabitarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = CardShape,
    extraLarge = CardShape
)
