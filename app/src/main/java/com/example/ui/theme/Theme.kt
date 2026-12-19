package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val KadrDarkColorScheme = darkColorScheme(
    primary = CinemaCyan,
    onPrimary = StudioTextOnAccent,
    primaryContainer = CinemaCyanContainer,
    onPrimaryContainer = CinemaCyan,
    secondary = CinemaAmber,
    onSecondary = StudioTextOnAccent,
    secondaryContainer = CinemaAmberContainer,
    onSecondaryContainer = CinemaAmber,
    tertiary = CinemaViolet,
    onTertiary = StudioTextPrimary,
    tertiaryContainer = CinemaVioletContainer,
    onTertiaryContainer = CinemaViolet,
    background = StudioBackground,
    onBackground = StudioTextPrimary,
    surface = StudioSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = StudioTextSecondary,
    surfaceContainerLowest = StudioBlack,
    surfaceContainerLow = StudioBackground,
    surfaceContainer = StudioSurface,
    surfaceContainerHigh = StudioSurfaceElevated,
    surfaceContainerHighest = StudioSurfaceHigh,
    outline = StudioBorder,
    outlineVariant = StudioBorderSubtle,
    error = CinemaCoral,
    onError = StudioTextPrimary,
    errorContainer = CinemaCoralContainer,
    onErrorContainer = CinemaCoral
)

val KadrShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun KadrTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = KadrDarkColorScheme,
            typography = KadrTypography,
            shapes = KadrShapes,
            content = content
        )
    }
}
