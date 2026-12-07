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
    primary = VibrantBluePrimary,
    onPrimary = VibrantBlueOnPrimary,
    primaryContainer = VibrantBluePrimaryContainer,
    onPrimaryContainer = VibrantBlueOnPrimaryContainer,
    secondary = CoralSecondary,
    onSecondary = CoralOnSecondary,
    secondaryContainer = CoralSecondaryContainer,
    onSecondaryContainer = CoralOnSecondaryContainer,
    tertiary = VioletTertiary,
    onTertiary = VioletOnTertiary,
    tertiaryContainer = VioletTertiaryContainer,
    onTertiaryContainer = VioletOnTertiaryContainer,
    background = PearlBackground,
    onBackground = PearlOnBackground,
    surface = PearlSurface,
    onSurface = PearlOnSurface,
    surfaceVariant = PearlSurfaceVariant,
    onSurfaceVariant = PearlOnSurfaceVariant,
    surfaceContainerLowest = PearlSurfaceContainerLowest,
    surfaceContainerLow = PearlSurfaceContainerLow,
    surfaceContainer = PearlSurfaceContainer,
    surfaceContainerHigh = PearlSurfaceContainerHigh,
    outline = PearlOutline,
    outlineVariant = PearlOutlineVariant,
    error = ErrorRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkBluePrimary,
    onPrimary = DarkBlueOnPrimary,
    primaryContainer = DarkBluePrimaryContainer,
    onPrimaryContainer = DarkBlueOnPrimaryContainer,
    secondary = DarkCoralSecondary,
    onSecondary = DarkCoralOnSecondary,
    secondaryContainer = DarkCoralSecondaryContainer,
    onSecondaryContainer = DarkCoralOnSecondaryContainer,
    tertiary = DarkVioletTertiary,
    onTertiary = DarkVioletOnTertiary,
    tertiaryContainer = DarkVioletTertiaryContainer,
    onTertiaryContainer = DarkVioletOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkErrorRed
)

val UslugiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UslugiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = UslugiTypography,
        shapes = UslugiShapes,
        content = content
    )
}
