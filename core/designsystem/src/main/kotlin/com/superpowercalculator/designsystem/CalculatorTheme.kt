package com.superpowercalculator.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalInstrumentColors = staticCompositionLocalOf { lightInstrumentColors() }
val LocalInstrumentTypography = staticCompositionLocalOf { defaultInstrumentTypography() }
val LocalReducedMotion = staticCompositionLocalOf { false }

object InstrumentTheme {
    val colors: InstrumentColors
        @Composable
        @ReadOnlyComposable
        get() = LocalInstrumentColors.current

    val typography: InstrumentTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalInstrumentTypography.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

@Composable
fun InstrumentTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) darkInstrumentColors() else lightInstrumentColors()
    val typography = defaultInstrumentTypography()
    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.action,
            onPrimary = colors.onAction,
            background = colors.canvas,
            onBackground = colors.ink,
            surface = colors.panel,
            onSurface = colors.ink,
            surfaceVariant = colors.op,
            onSurfaceVariant = colors.secondary,
            outline = colors.line,
            error = colors.errorInk,
            onError = colors.errorBg,
            errorContainer = colors.errorBg,
            onErrorContainer = colors.errorInk,
        )
    } else {
        lightColorScheme(
            primary = colors.action,
            onPrimary = colors.onAction,
            background = colors.canvas,
            onBackground = colors.ink,
            surface = colors.panel,
            onSurface = colors.ink,
            surfaceVariant = colors.op,
            onSurfaceVariant = colors.secondary,
            outline = colors.line,
            error = colors.errorInk,
            onError = colors.errorBg,
            errorContainer = colors.errorBg,
            onErrorContainer = colors.errorInk,
        )
    }

    val selectionColors = TextSelectionColors(
        handleColor = colors.focus,
        backgroundColor = colors.select,
    )

    CompositionLocalProvider(
        LocalInstrumentColors provides colors,
        LocalInstrumentTypography provides typography,
        LocalReducedMotion provides reducedMotion,
        LocalTextSelectionColors provides selectionColors,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content,
        )
    }
}
