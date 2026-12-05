package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = MonoInkPrimary,
    onPrimary = MonoWhite,
    primaryContainer = MonoOffWhite,
    onPrimaryContainer = MonoInkPrimary,
    secondary = MonoInkSecondary,
    onSecondary = MonoWhite,
    secondaryContainer = MonoSurfaceElevatedLight,
    onSecondaryContainer = MonoInkPrimary,
    tertiary = StatusVerifiedGreen,
    onTertiary = MonoWhite,
    background = MonoWhite,
    onBackground = MonoInkPrimary,
    surface = MonoWhite,
    onSurface = MonoInkPrimary,
    surfaceVariant = MonoOffWhite,
    onSurfaceVariant = MonoInkSecondary,
    surfaceContainerLowest = MonoWhite,
    surfaceContainerLow = MonoSurfaceElevatedLight,
    surfaceContainer = MonoOffWhite,
    surfaceContainerHigh = MonoOffWhite,
    outline = MonoHairlineLight,
    outlineVariant = MonoHairlineLight,
    error = StatusErrorRed,
    onError = MonoWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = MonoInkLight,
    onPrimary = MonoBlack,
    primaryContainer = MonoSurfaceElevatedDark,
    onPrimaryContainer = MonoInkLight,
    secondary = MonoInkLightSecondary,
    onSecondary = MonoBlack,
    secondaryContainer = MonoSurfaceDark,
    onSecondaryContainer = MonoInkLight,
    tertiary = StatusVerifiedGreenDark,
    onTertiary = MonoBlack,
    background = MonoBlack,
    onBackground = MonoInkLight,
    surface = MonoBlack,
    onSurface = MonoInkLight,
    surfaceVariant = MonoSurfaceDark,
    onSurfaceVariant = MonoInkLightSecondary,
    surfaceContainerLowest = MonoBlack,
    surfaceContainerLow = MonoSurfaceDark,
    surfaceContainer = MonoSurfaceDark,
    surfaceContainerHigh = MonoSurfaceElevatedDark,
    outline = MonoHairlineDark,
    outlineVariant = MonoHairlineDark,
    error = StatusErrorRedDark,
    onError = MonoBlack
)

val SwiftPayShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SwiftPayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SwiftPayTypography,
        shapes = SwiftPayShapes,
        content = content
    )
}
