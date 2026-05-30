package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = PrimaryColor,
    onPrimary = Color.White,
    primaryContainer = PrimaryLight,
    onPrimaryContainer = OnPrimaryLight,
    secondary = PrimaryColor,
    onSecondary = Color.White,
    secondaryContainer = PrimaryLight,
    onSecondaryContainer = OnPrimaryLight,
    background = AppBackground,
    onBackground = TextDark,
    surface = AppSurface,
    onSurface = TextDark,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextDark,
    outline = BorderLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkContainerHighlight,
    onPrimary = DarkContainerOnHighlight,
    primaryContainer = DarkContainer,
    onPrimaryContainer = Color.White,
    secondary = DarkContainerHighlight,
    onSecondary = DarkContainerOnHighlight,
    background = DarkContainer,
    onBackground = Color.White,
    surface = Color(0xFF252528),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF323236),
    onSurfaceVariant = Color.White,
    outline = Color(0xFF424246)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set to false so the user's custom theme is always honored
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
