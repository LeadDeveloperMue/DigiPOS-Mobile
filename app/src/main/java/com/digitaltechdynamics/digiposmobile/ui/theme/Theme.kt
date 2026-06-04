package com.digitaltechdynamics.digiposmobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    secondary = EmeraldSecondary,
    tertiary = EcoCashBlue,
    background = SlateBackground,
    surface = SlateSurface,
    surfaceVariant = SlateCard,
    error = CoralWarning,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    outline = OutlinedBorder
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    secondary = EmeraldSecondary,
    tertiary = EcoCashBlue,
    background = Color(0xFFF7F9FF),
    surface = Color.White,
    surfaceVariant = Color(0xFFE1E2EC),
    error = CoralWarning,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = Color(0xFF1B1B1F),
    onSurface = Color(0xFF1B1B1F),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFC3C6CF)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeAccent: String = "Default",
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeAccent) {
        "Dark Mode" -> DarkColorScheme
        "Emerald Green" -> lightColorScheme(
            primary = RealEmeraldGreen,
            secondary = RealEmeraldSecondary,
            tertiary = EcoCashBlue,
            background = Color(0xFFF0FDF4),
            surface = Color.White
        )
        "Warm Gold" -> lightColorScheme(
            primary = WarmGoldPrimary,
            secondary = WarmGoldSecondary,
            tertiary = EcoCashBlue,
            background = Color(0xFFFFFBEB),
            surface = Color.White
        )
        else -> if (darkTheme) DarkColorScheme else LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
