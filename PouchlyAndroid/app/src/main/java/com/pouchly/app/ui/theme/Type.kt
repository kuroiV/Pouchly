package com.pouchly.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val PouchlyDisplayFont = FontFamily.SansSerif
val PouchlyBodyFont = FontFamily.SansSerif
val PouchlyMonoFont = FontFamily.Monospace

val PouchlyTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = PouchlyDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        color = PouchlyText
    ),
    headlineSmall = TextStyle(
        fontFamily = PouchlyDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
        color = PouchlyText
    ),
    titleMedium = TextStyle(
        fontFamily = PouchlyDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.15).sp,
        color = PouchlyText
    ),
    titleSmall = TextStyle(
        fontFamily = PouchlyDisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = PouchlyText
    ),
    bodyLarge = TextStyle(
        fontFamily = PouchlyBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 22.sp,
        color = PouchlyText
    ),
    bodyMedium = TextStyle(
        fontFamily = PouchlyBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = PouchlyText
    ),
    bodySmall = TextStyle(
        fontFamily = PouchlyBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        color = PouchlyMuted
    ),
    labelLarge = TextStyle(
        fontFamily = PouchlyBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = PouchlyText
    ),
    labelMedium = TextStyle(
        fontFamily = PouchlyBodyFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = PouchlyMuted
    ),
    labelSmall = TextStyle(
        fontFamily = PouchlyMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = PouchlyFaint
    )
)
