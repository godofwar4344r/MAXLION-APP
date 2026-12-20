package com.shreemadhav.maxxlion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = MaxxlionFlame,
    onPrimary = Color(0xFFFDFCFC),
    primaryContainer = Color(0xFF3A0A0A),
    onPrimaryContainer = Color(0xFFFFD6D1),
    secondary = MaxxlionObsidianCard2,
    onSecondary = Color(0xFFFCFDFF),
    secondaryContainer = Color(0xFF1A2229),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = MaxxlionEmerald,
    onTertiary = MaxxlionObsidian,
    background = MaxxlionObsidian,
    onBackground = Color(0xFFFCFDFF),
    surface = MaxxlionObsidianCard,
    onSurface = Color(0xFFFCFDFF),
    surfaceVariant = MaxxlionObsidianCard2,
    onSurfaceVariant = Color(0xFFA8B3BF),
    outline = Color(0xFF2B353F),
    error = Color(0xFFFF5A5A),
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = MaxxlionRedSoft
)

private val LightColorScheme = lightColorScheme(
    primary = MaxxlionFlame,
    onPrimary = Color(0xFFFDFCFC),
    primaryContainer = Color(0xFFFFE5E2),
    onPrimaryContainer = Color(0xFF5A0000),
    secondary = MaxxlionObsidian,
    onSecondary = Color.White,
    secondaryContainer = MaxxlionLightCard,
    onSecondaryContainer = MaxxlionObsidian,
    tertiary = MaxxlionEmerald,
    onTertiary = Color.White,
    background = MaxxlionCurtainWhite,
    onBackground = MaxxlionObsidian,
    surface = MaxxlionLightCard,
    onSurface = MaxxlionObsidian,
    surfaceVariant = MaxxlionLightCardAlt,
    onSurfaceVariant = MaxxlionLightMuted,
    outline = MaxxlionLightBorder,
    error = MaxxlionFlame,
    errorContainer = MaxxlionRedSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun MAXXLIONSmartPowerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
