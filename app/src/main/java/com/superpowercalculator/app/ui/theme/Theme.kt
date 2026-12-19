package com.superpowercalculator.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(FoundationPalette.LIGHT_PRIMARY),
    onPrimary = Color(FoundationPalette.LIGHT_ON_PRIMARY),
    background = Color(FoundationPalette.LIGHT_BACKGROUND),
    onBackground = Color(FoundationPalette.LIGHT_ON_BACKGROUND),
    surface = Color(FoundationPalette.LIGHT_SURFACE),
    onSurface = Color(FoundationPalette.LIGHT_ON_SURFACE),
    onSurfaceVariant = Color(FoundationPalette.LIGHT_ON_SURFACE_VARIANT),
)

private val DarkColors = darkColorScheme(
    primary = Color(FoundationPalette.DARK_PRIMARY),
    onPrimary = Color(FoundationPalette.DARK_ON_PRIMARY),
    background = Color(FoundationPalette.DARK_BACKGROUND),
    onBackground = Color(FoundationPalette.DARK_ON_BACKGROUND),
    surface = Color(FoundationPalette.DARK_SURFACE),
    onSurface = Color(FoundationPalette.DARK_ON_SURFACE),
    onSurfaceVariant = Color(FoundationPalette.DARK_ON_SURFACE_VARIANT),
)

@Composable
fun SuperpowerCalculatorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
