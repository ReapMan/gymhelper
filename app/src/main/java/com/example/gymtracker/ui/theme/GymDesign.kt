package com.example.gymtracker.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Space {
    val fine = 2.dp
    val tight = 4.dp
    val small = 8.dp
    val inset = 12.dp
    val page = 16.dp
    val section = 24.dp
    val large = 32.dp
}
object GymSize {
    val touch = 48.dp
    val primary = 56.dp
    val readable = 560.dp
    val actionRow = 392.dp
    val quickRow = 344.dp
}
object Corners {
    val chip = RoundedCornerShape(8.dp)
    val control = RoundedCornerShape(12.dp)
    val card = RoundedCornerShape(16.dp)
    val panel = RoundedCornerShape(24.dp)
}
val GymShapes = Shapes(small = Corners.chip, medium = Corners.control, large = Corners.card, extraLarge = Corners.panel)
object GymText {
    val caption = 12.sp
    val label = 14.sp
    val body = 16.sp
    val heading = 18.sp
    val title = 20.sp
    val display = 24.sp
    val timer = 36.sp
}
