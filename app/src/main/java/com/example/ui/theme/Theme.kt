package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VibeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFA9C8FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF243657),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF8FB8F5),
    onSecondary = Color(0xFF001F24),
    secondaryContainer = Color(0xFF0E3947),
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = Color(0xFFFF8FB8),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF5A163B),
    onTertiaryContainer = Color(0xFFFCE7F3),
    background = Color(0xFF080F25),
    onBackground = Color(0xFFF1F4FF),
    surface = Color(0xFF131F3D),
    onSurface = Color(0xFFF1F4FF),
    surfaceVariant = Color(0xFF1A2948),
    onSurfaceVariant = Color(0xFFB7C5E3),
    surfaceContainerHigh = Color(0xFF1C2B4B),
    outline = Color(0xFF293B60),
    error = VibeCoral,
    onError = Color.White
)

private val VibeLightColorScheme = lightColorScheme(
    primary = VibeViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAE1FA),
    onPrimaryContainer = Color(0xFF382451),
    secondary = Color(0xFF8D79B7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECE5F7),
    onSecondaryContainer = Color(0xFF403353),
    tertiary = VibeGold,
    onTertiary = Color(0xFF30220A),
    tertiaryContainer = Color(0xFFF5E9CE),
    onTertiaryContainer = Color(0xFF58421D),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerHigh = Color(0xFFEFE8F8),
    outline = LightOutline,
    error = Color(0xFFB85D79),
    onError = Color.White
)

val VibePlayShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun VibePlayTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VibeDarkColorScheme else VibeLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = VibePlayTypography,
        shapes = VibePlayShapes,
        content = content
    )
}
