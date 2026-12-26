package com.fresko.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fresko.app.R

/** Titres et boutons ; le texte courant reste dans la police du système. */
private val Bricolage = FontFamily(
    Font(R.font.bricolage_semibold, FontWeight.SemiBold),
    Font(R.font.bricolage_extrabold, FontWeight.ExtraBold),
)

private fun title(size: Int, line: Int, weight: FontWeight = FontWeight.ExtraBold) =
    TextStyle(fontFamily = Bricolage, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val BaseType = Typography()

private val FreskoType = Typography(
    displaySmall = title(38, 42),
    headlineMedium = title(26, 30),
    headlineSmall = title(22, 26),
    titleLarge = title(20, 24),
    titleMedium = title(16, 20, FontWeight.SemiBold),
    titleSmall = title(14, 18, FontWeight.SemiBold),
    labelLarge = title(15, 20, FontWeight.SemiBold),
    bodyLarge = BaseType.bodyLarge.copy(letterSpacing = 0.sp),
    bodyMedium = BaseType.bodyMedium.copy(letterSpacing = 0.sp),
    bodySmall = BaseType.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp),
)

private val FreskoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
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
