package com.phishless.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

@Composable
fun PhishlessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) PhishlessDarkColorScheme else PhishlessLightColorScheme
    val verdictColors = if (darkTheme) DarkVerdictColors else LightVerdictColors

    CompositionLocalProvider(
        LocalVerdictColors provides verdictColors,
        LocalPhishlessSpacing provides PhishlessSpacing(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PhishlessTypography,
            shapes = PhishlessShapes,
            content = content,
        )
    }
}

object PhishlessTheme {
    val verdictColors: VerdictColors
        @Composable
        @ReadOnlyComposable
        get() = LocalVerdictColors.current

    val spacing: PhishlessSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalPhishlessSpacing.current
}
