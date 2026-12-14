package com.shreemadhav.maxxlion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = MaxxlionAmber,
    onPrimary = MaxxlionSlate950,
    primaryContainer = Color(0xFF452800),
    onPrimaryContainer = MaxxlionAmberSoft,
    secondary = MaxxlionCyan,
    onSecondary = MaxxlionSlate950,
    secondaryContainer = Color(0xFF082F49),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = MaxxlionEmerald,
    onTertiary = MaxxlionSlate950,
    background = MaxxlionSlate950,
    onBackground = Color(0xFFF8FAFC),
    surface = MaxxlionSlate900,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = MaxxlionSlate800,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = MaxxlionSlate700,
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = MaxxlionRedSoft
)

private val LightColorScheme = lightColorScheme(
    primary = MaxxlionAmberDark,
    onPrimary = Color.White,
    primaryContainer = MaxxlionAmberSoft,
    onPrimaryContainer = Color(0xFF451A03),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = MaxxlionSlate50,
    onBackground = MaxxlionSlate900,
    surface = Color.White,
    onSurface = MaxxlionSlate900,
    surfaceVariant = MaxxlionSlate100,
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = MaxxlionRed,
    errorContainer = MaxxlionRedSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun MAXXLIONSmartPowerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
