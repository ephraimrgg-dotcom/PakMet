package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorContainerBlue = androidx.compose.ui.graphics.Color(0xFF0C2A47)

private val PakMetDarkScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = MidnightBg,
    primaryContainer = ColorContainerBlue,
    onPrimaryContainer = CyanBright,
    secondary = ElectricBlue,
    onSecondary = MidnightBg,
    secondaryContainer = NavySurfaceElevated,
    onSecondaryContainer = ArcticWhite,
    tertiary = EmeraldLive,
    onTertiary = MidnightBg,
    background = MidnightBg,
    onBackground = ArcticWhite,
    surface = NavySurface,
    onSurface = ArcticWhite,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = SlateMuted,
    outline = NavyHairline,
    outlineVariant = NavyHairlineSubtle,
    error = CoralOutlier,
    onError = MidnightBg
)

val PakMetShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PakMetTheme(
    content: @Composable () -> Unit
) {
    // Intentionally dark-first futuristic meteorological console theme
    MaterialTheme(
        colorScheme = PakMetDarkScheme,
        typography = PakMetTypography,
        shapes = PakMetShapes,
        content = content
    )
}
