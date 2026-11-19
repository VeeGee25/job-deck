package com.jobdeck.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PilotBlue = Color(0xFF5A63F2)
val PilotViolet = Color(0xFF8D5CF6)
val Ink = Color(0xFF171925)
val Mist = Color(0xFFF5F6FA)

private val LightColors = lightColorScheme(
    primary = PilotBlue,
    onPrimary = Color.White,
    secondary = PilotViolet,
    background = Mist,
    surface = Color.White,
    surfaceVariant = Color(0xFFEDEEF5),
    onBackground = Ink,
    onSurface = Ink,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB9BEFF),
    secondary = Color(0xFFD3BBFF),
    background = Color(0xFF11121A),
    surface = Color(0xFF1A1C27),
    surfaceVariant = Color(0xFF252736),
    onBackground = Color(0xFFF1F1F7),
    onSurface = Color(0xFFF1F1F7),
)

@Composable
fun ApplyPilotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ApplyPilotTypography,
        shapes = ApplyPilotShapes,
        content = content,
    )
}
