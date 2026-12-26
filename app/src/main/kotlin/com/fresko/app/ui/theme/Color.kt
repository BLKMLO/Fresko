package com.fresko.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Gris neutres + un seul accent, pris dans l'icône : le jaune de la cloche en sombre,
// le bleu du fond en clair (le jaune n'est pas lisible sur blanc).
private val BellYellow = Color(0xFFFFC233)
private val IconBlue = Color(0xFF2C49C9)

internal val DarkScheme = darkColorScheme(
    primary = BellYellow,
    onPrimary = Color(0xFF1C1500),
    primaryContainer = Color(0xFF3A3A3D),
    onPrimaryContainer = Color(0xFFEDEDEE),
    secondary = Color(0xFFC6C7CA),
    onSecondary = Color(0xFF1B1C1E),
    secondaryContainer = Color(0xFF2C2D30),
    onSecondaryContainer = Color(0xFFEDEDEE),
    tertiary = Color(0xFFC6C7CA),
    onTertiary = Color(0xFF1B1C1E),
    tertiaryContainer = Color(0xFF2C2D30),
    onTertiaryContainer = Color(0xFFEDEDEE),
    background = Color(0xFF121315),
    onBackground = Color(0xFFEDEDEE),
    surface = Color(0xFF121315),
    onSurface = Color(0xFFEDEDEE),
    surfaceVariant = Color(0xFF2C2D30),
    onSurfaceVariant = Color(0xFF9FA1A6),
    surfaceContainerLowest = Color(0xFF0D0E0F),
    surfaceContainerLow = Color(0xFF191A1C),
    surfaceContainer = Color(0xFF1E1F22),
    surfaceContainerHigh = Color(0xFF242528),
    surfaceContainerHighest = Color(0xFF2E2F33),
    outline = Color(0xFF5B5D62),
    outlineVariant = Color(0xFF2A2B2E),
    error = Color(0xFFFF7B72),
    onError = Color(0xFF3B0500),
)

internal val LightScheme = lightColorScheme(
    primary = IconBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E5E8),
    onPrimaryContainer = Color(0xFF18191B),
    secondary = Color(0xFF4A4C51),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECEDEF),
    onSecondaryContainer = Color(0xFF18191B),
    tertiary = Color(0xFF4A4C51),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFECEDEF),
    onTertiaryContainer = Color(0xFF18191B),
    background = Color.White,
    onBackground = Color(0xFF18191B),
    surface = Color.White,
    onSurface = Color(0xFF18191B),
    surfaceVariant = Color(0xFFECEDEF),
    onSurfaceVariant = Color(0xFF676A70),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF4F4F6),
    surfaceContainerHigh = Color(0xFFF1F2F4),
    surfaceContainerHighest = Color(0xFFE6E7EA),
    outline = Color(0xFFB4B6BB),
    outlineVariant = Color(0xFFE6E7EA),
    error = Color(0xFFC0271B),
    onError = Color.White,
)
