package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = CyberCyan,
    secondary = CyberBlue,
    tertiary = CyberGreen,
    background = CyberBlack,
    surface = CyberDark,
    surfaceVariant = CyberGray,
    error = CyberRed,
    onPrimary = CyberBlack,
    onSecondary = TextPrimary,
    onTertiary = CyberBlack,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

private val LightColorScheme = lightColorScheme(
    primary = CyberBlue,
    secondary = CyberCyan,
    tertiary = CyberGreen,
    background = TextPrimary,
    surface = ColorSchemeShim.White,
    surfaceVariant = ColorSchemeShim.OffWhite,
    error = CyberRed,
    onPrimary = ColorSchemeShim.White,
    onSecondary = CyberBlack,
    onTertiary = ColorSchemeShim.White,
    onBackground = CyberBlack,
    onSurface = CyberBlack,
    onSurfaceVariant = ColorSchemeShim.DarkGray
)

// Helper shim for colors used in Light Scheme
object ColorSchemeShim {
    val White = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
    val OffWhite = androidx.compose.ui.graphics.Color(0xFFF0F2F5)
    val DarkGray = androidx.compose.ui.graphics.Color(0xFF455A64)
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Disabled to enforce consistent polished brand style
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else DarkColorScheme // Force dark theme for cybersecurity feel

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
