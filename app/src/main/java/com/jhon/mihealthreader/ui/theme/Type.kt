package com.jhon.mihealthreader.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun style(size: Int, weight: FontWeight, line: Int, tracking: Double = 0.0) =
    TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = tracking.sp,
    )

val GhTypography = Typography(
    displayLarge = style(32, FontWeight.Bold, 38),
    displayMedium = style(30, FontWeight.Bold, 36),
    displaySmall = style(28, FontWeight.Bold, 32),
    headlineLarge = style(28, FontWeight.Bold, 32),
    headlineMedium = style(18, FontWeight.SemiBold, 22),
    headlineSmall = style(16, FontWeight.SemiBold, 20),
    titleLarge = style(22, FontWeight.SemiBold, 28),
    titleMedium = style(16, FontWeight.SemiBold, 22),
    titleSmall = style(14, FontWeight.Medium, 20),
    bodyLarge = style(16, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 20),
    bodySmall = style(12, FontWeight.Normal, 16),
    labelLarge = style(13, FontWeight.Medium, 18),
    labelMedium = style(12, FontWeight.Medium, 16),
    labelSmall = style(11, FontWeight.Medium, 14),
)
