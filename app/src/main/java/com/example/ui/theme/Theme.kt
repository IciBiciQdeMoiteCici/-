package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = Navy700,
    onPrimary = CardWhite,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy900,
    inversePrimary = Navy200,
    secondary = Teal700,
    onSecondary = CardWhite,
    secondaryContainer = Teal100,
    onSecondaryContainer = Teal900,
    tertiary = Orange700,
    onTertiary = CardWhite,
    tertiaryContainer = Orange100,
    onTertiaryContainer = Orange900,
    background = Paper,
    onBackground = Charcoal,
    surface = Paper,
    onSurface = Charcoal,
    surfaceVariant = Stone,
    onSurfaceVariant = Slate,
    surfaceTint = Navy700,
    inverseSurface = Color(0xFF283040),
    inverseOnSurface = Color(0xFFF3F1ED),
    error = Danger700,
    onError = CardWhite,
    errorContainer = Danger100,
    onErrorContainer = Danger900,
    outline = Mist,
    outlineVariant = Hairline,
    scrim = Color.Black,
    surfaceBright = CardWhite,
    surfaceDim = Sand300,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = Sand50,
    surfaceContainer = Sand100,
    surfaceContainerHigh = Sand200,
    surfaceContainerHighest = Sand300
)

val UslugiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UslugiTheme(
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberSystemReducedMotion()
    CompositionLocalProvider(
        LocalExtendedColors provides LightExtendedColors,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = LightColorScheme,
            typography = UslugiTypography,
            shapes = UslugiShapes,
            content = content
        )
    }
}
