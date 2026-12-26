package com.example.gymtracker.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = Typography(
    bodyLarge = TextStyle(fontSize = GymText.body, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = GymText.label, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = GymText.caption, lineHeight = 16.sp),
    titleMedium = TextStyle(fontSize = GymText.heading, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = GymText.title, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
)
