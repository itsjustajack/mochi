package com.itsjustajack.charactermaker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// A calm teal brand palette, laid out the way Now in Android builds its schemes.
private val Light = lightColorScheme(
    primary = Color(0xFF1F5C55), onPrimary = Color.White,
    primaryContainer = Color(0xFFB9ECE3), onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF4A6360), onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCE8E3), onSecondaryContainer = Color(0xFF05201D),
    tertiary = Color(0xFF8A4F2A), tertiaryContainer = Color(0xFFFFDBC9),
    error = Color(0xFFBA1A1A), errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF7FAF8), onBackground = Color(0xFF181C1B),
    surface = Color(0xFFF7FAF8), onSurface = Color(0xFF181C1B),
    surfaceVariant = Color(0xFFDAE5E2), onSurfaceVariant = Color(0xFF3F4947),
    surfaceContainerLow = Color(0xFFF1F4F2), surfaceContainer = Color(0xFFEBEFED), surfaceContainerHigh = Color(0xFFE5E9E7),
    outline = Color(0xFF6F7977), outlineVariant = Color(0xFFBEC9C6),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF9DD0C7), onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005048), onPrimaryContainer = Color(0xFFB9ECE3),
    secondary = Color(0xFFB0CCC7), onSecondary = Color(0xFF1C3532),
    secondaryContainer = Color(0xFF324B48), onSecondaryContainer = Color(0xFFCCE8E3),
    tertiary = Color(0xFFFFB68D), tertiaryContainer = Color(0xFF6D3815),
    error = Color(0xFFFFB4AB), errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101413), onBackground = Color(0xFFE0E3E1),
    surface = Color(0xFF101413), onSurface = Color(0xFFE0E3E1),
    surfaceVariant = Color(0xFF3F4947), onSurfaceVariant = Color(0xFFBEC9C6),
    surfaceContainerLow = Color(0xFF181C1B), surfaceContainer = Color(0xFF1C201F), surfaceContainerHigh = Color(0xFF262B29),
    outline = Color(0xFF899390), outlineVariant = Color(0xFF3F4947),
)

@Composable
fun CharacterMakerTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
