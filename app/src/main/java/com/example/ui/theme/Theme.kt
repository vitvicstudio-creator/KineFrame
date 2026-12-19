package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KineFrameColorScheme = darkColorScheme(
    primary = CinemaAmber,
    onPrimary = CinemaAmberDark,
    primaryContainer = CinemaAmberContainer,
    onPrimaryContainer = CinemaAmberLight,
    secondary = FilmTeal,
    onSecondary = FilmTealDark,
    secondaryContainer = FilmTealContainer,
    onSecondaryContainer = FilmTealLight,
    tertiary = GoldAccent,
    onTertiary = GoldAccentDark,
    background = ObsidianBackground,
    onBackground = ChalkWhite,
    surface = StudioSurface,
    onSurface = ChalkWhite,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = MistGray,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = StudioSurfaceLow,
    surfaceContainer = StudioSurfaceCard,
    surfaceContainerHigh = StudioSurfaceHigh,
    surfaceContainerHighest = StudioSurfaceHighest,
    outline = HairlineOutline,
    outlineVariant = SubtleDivider,
    error = StudioError,
    onError = CinemaAmberDark,
    errorContainer = StudioErrorContainer,
    onErrorContainer = StudioErrorLight,
    scrim = ScrimDark
)

val KineFrameShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KineFrameTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KineFrameColorScheme,
        typography = KineFrameTypography,
        shapes = KineFrameShapes,
        content = content
    )
}
