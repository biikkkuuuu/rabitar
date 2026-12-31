package com.rabitar.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val PillShape = RoundedCornerShape(999.dp)
val CardShape = RoundedCornerShape(18.dp)
val ButtonShape = RoundedCornerShape(12.dp)
val SegmentedTrackShape = RoundedCornerShape(12.dp)
val SegmentedPillShape = RoundedCornerShape(10.dp)

val RabitarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = CardShape,
    extraLarge = CardShape
)
