package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NexaDarkColorScheme = darkColorScheme(
    primary = NexaPurple,
    onPrimary = Color.White,
    primaryContainer = NexaPurpleContainer,
    onPrimaryContainer = OnNexaPurpleContainer,
    secondary = CyberBlue,
    onSecondary = Color.White,
    secondaryContainer = CyberBlueContainer,
    onSecondaryContainer = OnCyberBlueContainer,
    tertiary = CyanSpark,
    onTertiary = Color.White,
    tertiaryContainer = CyanSparkContainer,
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighest,
    surfaceContainerHighest = Color(0xFF2B2844),
    outline = BorderSubtle,
    outlineVariant = BorderHairline,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFEE2E2)
)

val NexaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val NexaBrandGradient = Brush.linearGradient(
    colors = listOf(NexaPurple, CyberBlue)
)

val NexaSurfaceGlowGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A1433),
        ObsidianVoid
    )
)

@Composable
fun NexaVideoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NexaDarkColorScheme,
        typography = NexaTypography,
        shapes = NexaShapes,
        content = content
    )
}
