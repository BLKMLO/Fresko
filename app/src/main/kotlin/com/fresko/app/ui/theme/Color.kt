package com.fresko.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Couleurs de l'icône : fond bleu, cloche jaune. Deux rôles à connaître :
// - primaryContainer : le bloc bleu (nouveautés, haut de la fiche et des réglages) ;
// - tertiaryContainer : le jaune (cartouche de chapitre à lire, action principale).
private val Blue = Color(0xFF2C49C9)
private val BlueNight = Color(0xFF263CA6)
private val Yellow = Color(0xFFFFC52E)
private val Ink = Color(0xFF12162B)

internal val LightScheme = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = Blue,
    onPrimaryContainer = Color.White,
    secondary = Blue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E8FB),
    onSecondaryContainer = Color(0xFF1F3392),
    tertiary = Yellow,
    onTertiary = Ink,
    tertiaryContainer = Yellow,
    onTertiaryContainer = Ink,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEDF0FA),
    onSurfaceVariant = Color(0xFF5C627E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF1F3FB),
    surfaceContainerHigh = Color(0xFFF1F3FB),
    surfaceContainerHighest = Color(0xFFE6E9F5),
    outline = Color(0xFFA9AFC8),
    outlineVariant = Color(0xFFE1E5F3),
    error = Color(0xFFC4261D),
    onError = Color.White,
)

internal val DarkScheme = darkColorScheme(
    primary = Yellow,
    onPrimary = Ink,
    primaryContainer = BlueNight,
    onPrimaryContainer = Color.White,
    secondary = Yellow,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF252B4A),
    onSecondaryContainer = Color(0xFFDDE2FA),
    tertiary = Yellow,
    onTertiary = Ink,
    tertiaryContainer = Yellow,
    onTertiaryContainer = Ink,
    background = Color(0xFF0D1020),
    onBackground = Color(0xFFEFF1FA),
    surface = Color(0xFF0D1020),
    onSurface = Color(0xFFEFF1FA),
    surfaceVariant = Color(0xFF1E2340),
    onSurfaceVariant = Color(0xFF9FA5C2),
    surfaceContainerLowest = Color(0xFF090B17),
    surfaceContainerLow = Color(0xFF12162A),
    surfaceContainer = Color(0xFF191E36),
    surfaceContainerHigh = Color(0xFF1E2340),
    surfaceContainerHighest = Color(0xFF2A3052),
    outline = Color(0xFF5A6188),
    outlineVariant = Color(0xFF232945),
    error = Color(0xFFFF8078),
    onError = Color(0xFF3B0500),
)
