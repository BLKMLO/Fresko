package com.fresko.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BaseType = Typography()

private val FreskoType = Typography(
    headlineMedium = BaseType.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = BaseType.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = BaseType.titleMedium.copy(letterSpacing = 0.sp),
    titleSmall = BaseType.titleSmall.copy(letterSpacing = 0.sp),
    bodyLarge = BaseType.bodyLarge.copy(letterSpacing = 0.sp),
    bodyMedium = BaseType.bodyMedium.copy(letterSpacing = 0.sp),
    bodySmall = BaseType.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp),
)

private val FreskoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun FreskoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkScheme else LightScheme,
        typography = FreskoType,
        shapes = FreskoShapes,
        content = content,
    )
}
