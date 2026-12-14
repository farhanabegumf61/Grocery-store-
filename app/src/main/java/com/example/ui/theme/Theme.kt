package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = StoreGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = StoreGreenContainer,
    onPrimaryContainer = StoreOnGreenContainer,
    secondary = StoreGold,
    onSecondary = StoreOnGold,
    secondaryContainer = StoreGoldContainer,
    onSecondaryContainer = StoreOnGold,
    tertiary = StoreGreenLight,
    background = StoreBackground,
    onBackground = StoreTextPrimary,
    surface = StoreSurface,
    onSurface = StoreTextPrimary,
    surfaceVariant = StoreSurfaceVariant,
    onSurfaceVariant = StoreTextSecondary,
    outline = StoreOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = StoreGreenLight,
    onPrimary = Color.White,
    primaryContainer = StoreGreenDark,
    onPrimaryContainer = StoreGreenContainer,
    secondary = StoreGoldLight,
    onSecondary = StoreOnGold,
    secondaryContainer = Color(0xFF332900),
    onSecondaryContainer = StoreGoldLight,
    background = Color(0xFF101812),
    onBackground = Color(0xFFE4EDE5),
    surface = Color(0xFF152218),
    onSurface = Color(0xFFE4EDE5),
    outline = Color(0xFF354838)
)

@Composable
fun DiscountStoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
