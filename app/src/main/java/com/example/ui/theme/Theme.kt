package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = StudioVoid,
    primaryContainer = NeonCyanContainer,
    onPrimaryContainer = NeonCyan,
    secondary = NeonPurple,
    onSecondary = TextPrimary,
    secondaryContainer = NeonPurpleContainer,
    onSecondaryContainer = NeonPurple,
    tertiary = ElectricBlue,
    onTertiary = TextPrimary,
    tertiaryContainer = ElectricBlueContainer,
    onTertiaryContainer = TextPrimary,
    background = StudioVoid,
    onBackground = TextPrimary,
    surface = StudioObsidian,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = StudioVoid,
    surfaceContainerLow = StudioObsidian,
    surfaceContainer = StudioSurface,
    surfaceContainerHigh = StudioSurfaceElevated,
    outline = StudioGlassBorder,
    outlineVariant = ColorTokens.SubtleDivider,
    error = CrimsonError,
    onError = TextPrimary
)

private object ColorTokens {
    val SubtleDivider = androidx.compose.ui.graphics.Color(0x1E94A3B8)
}

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AiVideoStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
