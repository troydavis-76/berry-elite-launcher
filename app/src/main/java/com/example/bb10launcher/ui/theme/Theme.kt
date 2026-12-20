package com.example.bb10launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Bb10DarkColorScheme = darkColorScheme(
    primary = BbBlue,
    onPrimary = BbBlack,
    secondary = BbBlueDim,
    onSecondary = BbTextPrimary,
    tertiary = BbHubRed,
    background = BbBlack,
    onBackground = BbTextPrimary,
    surface = BbSurface,
    onSurface = BbTextPrimary,
    surfaceVariant = BbSurfaceElevated,
    onSurfaceVariant = BbTextSecondary,
    outline = BbBorder,
    error = BbHubRed
)

@Composable
fun Bb10launcherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = Bb10DarkColorScheme,
        typography = Typography,
        content = content
    )
}
