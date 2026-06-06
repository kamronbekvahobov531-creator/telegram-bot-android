package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = TgPrimary,
    onPrimary = TgOnSurfaceDark,
    secondary = TgPrimaryDark,
    onSecondary = TgOnSurfaceDark,
    background = TgBackgroundDark,
    onBackground = TgOnSurfaceDark,
    surface = TgSurfaceDark,
    onSurface = TgOnSurfaceDark,
    surfaceVariant = TgSubSurfaceDark,
    onSurfaceVariant = TgOnSurfaceVariantDark,
    error = TgError,
    onError = TgOnSurfaceDark
)

private val LightColorScheme = lightColorScheme(
    primary = TgPrimary,
    onPrimary = TgOnSurfaceLight,
    secondary = TgPrimaryDark,
    onSecondary = TgOnSurfaceLight,
    background = TgBackgroundLight,
    onBackground = TgOnSurfaceLight,
    surface = TgSurfaceLight,
    onSurface = TgOnSurfaceLight,
    surfaceVariant = TgSurfaceLight,
    onSurfaceVariant = TgOnSurfaceVariantLight,
    error = TgError,
    onError = TgSurfaceLight
)

@Composable
fun MyApplicationTheme(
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
