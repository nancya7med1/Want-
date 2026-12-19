package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMix = androidx.compose.ui.graphics.Color(0xFF21384F)

private val CyberDarkColorScheme = darkColorScheme(
    primary = CyberEmerald,
    onPrimary = CyberOnPrimary,
    primaryContainer = CyberEmeraldSoft,
    onPrimaryContainer = CyberEmerald,
    secondary = CyberCyan,
    onSecondary = CyberVoid,
    secondaryContainer = CyberCyanSoft,
    onSecondaryContainer = CyberCyan,
    tertiary = CyberAmber,
    onTertiary = CyberVoid,
    tertiaryContainer = CyberAmberSoft,
    onTertiaryContainer = CyberAmber,
    error = CyberCrimson,
    onError = CyberTextPrimary,
    errorContainer = CyberCrimsonSoft,
    onErrorContainer = CyberCrimson,
    background = CyberVoid,
    onBackground = CyberTextPrimary,
    surface = CyberSurface,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberSurfaceHigh,
    onSurfaceVariant = CyberTextSecondary,
    outline = CyberBorder,
    outlineVariant = CyberSurfaceHighest,
    surfaceContainerLowest = CyberVoid,
    surfaceContainerLow = CyberSurface,
    surfaceContainer = CyberSurfaceHigh,
    surfaceContainerHigh = CyberSurfaceHighest,
    surfaceContainerHighest = ColorMix
)

val CyberShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun StatusPrivacyTheme(content: @Composable () -> Unit) {
    // Dedicated dark cybersecurity aesthetic requested explicitly by the user.
    MaterialTheme(
        colorScheme = CyberDarkColorScheme,
        typography = AppTypography,
        shapes = CyberShapes,
        content = content
    )
}
