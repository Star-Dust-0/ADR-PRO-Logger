package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = OneUIAccentDark,
    onPrimary = OneUISurfaceDark,
    primaryContainer = OneUIPillDark,
    onPrimaryContainer = OneUIAccentDark,
    background = OneUIBackgroundDark,
    onBackground = OneUITextPrimaryDark,
    surface = OneUISurfaceDark,
    onSurface = OneUITextPrimaryDark,
    surfaceVariant = OneUISurfaceVariantDark,
    onSurfaceVariant = OneUITextSecondaryDark,
    outlineVariant = OneUITextSecondaryDark,
    error = OneUIErrorDark,
    onError = OneUISurfaceDark,
)

private val LightColorScheme = lightColorScheme(
    primary = OneUIAccentLight,
    onPrimary = OneUISurfaceLight,
    primaryContainer = OneUIPillLight,
    onPrimaryContainer = OneUIAccentLight,
    background = OneUIBackgroundLight,
    onBackground = OneUITextPrimaryLight,
    surface = OneUISurfaceLight,
    onSurface = OneUITextPrimaryLight,
    surfaceVariant = OneUISurfaceVariantLight,
    onSurfaceVariant = OneUITextSecondaryLight,
    outlineVariant = OneUITextSecondaryLight,
    error = OneUIErrorLight,
    onError = OneUISurfaceLight,
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
