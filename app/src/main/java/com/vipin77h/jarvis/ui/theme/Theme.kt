package com.vipin77h.jarvis.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JarvisColorScheme = darkColorScheme(
    primary = JarvisElectricBlue,
    onPrimary = JarvisVoidBlack,
    primaryContainer = JarvisSurfaceElevated,
    onPrimaryContainer = JarvisCyanGlow,
    secondary = JarvisIndigoPulse,
    onSecondary = JarvisTextPrimary,
    secondaryContainer = JarvisPanelNavy,
    onSecondaryContainer = JarvisTextPrimary,
    tertiary = JarvisEmeraldOk,
    onTertiary = JarvisVoidBlack,
    background = JarvisVoidBlack,
    onBackground = JarvisTextPrimary,
    surface = JarvisDeepNavy,
    onSurface = JarvisTextPrimary,
    surfaceVariant = JarvisPanelNavy,
    onSurfaceVariant = JarvisTextSecondary,
    outline = JarvisBorderBlue,
    error = JarvisCrimsonAlert,
    onError = JarvisVoidBlack
)

val JarvisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content
    )
}
