package com.superpowercalculator.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.superpowercalculator.designsystem.InstrumentTheme

@Composable
fun SuperpowerCalculatorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    InstrumentTheme(
        darkTheme = darkTheme,
        reducedMotion = reducedMotion,
        content = content,
    )
}
