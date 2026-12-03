package com.jobdeck.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Accent colors are tuned to keep text at WCAG AA (4.5:1) over the blue liquid-glass
// background after the scrims in ApplyPilotApp and glassSurface. Re-check contrast
// against liquid_glass_background.png before lightening these or the scrim alphas.
val PilotBlue = Color(0xFF0B47C2)
val PilotNavy = Color(0xFF0B2A5B)
private val PilotBlueSecondary = Color(0xFF2A5297)
private val PilotBlueTertiary = Color(0xFF00527F)
private val Ink = Color(0xFF101828)
private val Mist = Color(0xFFF5F8FD)

private val LightColors = lightColorScheme(
    primary = PilotBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E5FF),
    onPrimaryContainer = Color(0xFF001A41),
    secondary = PilotBlueSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9E6FF),
    onSecondaryContainer = Color(0xFF001A40),
    tertiary = PilotBlueTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCDE5FF),
    onTertiaryContainer = Color(0xFF001D32),
    background = Mist,
    surface = Color.White,
    surfaceVariant = Color(0xFFE3EAF5),
    onBackground = Ink,
    onSurface = Ink,
    onSurfaceVariant = Color(0xFF344054),
    outline = Color(0xFF4A566A),
    outlineVariant = Color(0xFFC7D2E3),
    inverseSurface = PilotNavy,
    inverseOnSurface = Color(0xFFF1F5FD),
    inversePrimary = Color(0xFFADC7FF),
    error = Color(0xFF9C1F18),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFADC7FF),
    onPrimary = Color(0xFF002E69),
    primaryContainer = Color(0xFF08458F),
    onPrimaryContainer = Color(0xFFD8E5FF),
    secondary = Color(0xFFADC6F5),
    onSecondary = Color(0xFF12315E),
    secondaryContainer = Color(0xFF294875),
    onSecondaryContainer = Color(0xFFD9E6FF),
    tertiary = Color(0xFF94CCFF),
    onTertiary = Color(0xFF003351),
    tertiaryContainer = Color(0xFF004A75),
    onTertiaryContainer = Color(0xFFCDE5FF),
    background = Color(0xFF091321),
    surface = Color(0xFF111C2D),
    surfaceVariant = Color(0xFF1D2A3D),
    onBackground = Color(0xFFE8EEF8),
    onSurface = Color(0xFFE8EEF8),
    onSurfaceVariant = Color(0xFFD0D9E8),
    outline = Color(0xFFA8B4C7),
    outlineVariant = Color(0xFF3D4A5E),
    inverseSurface = Color(0xFFE8EEF8),
    inverseOnSurface = Color(0xFF172235),
    inversePrimary = Color(0xFF0B47C2),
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
