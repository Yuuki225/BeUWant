package com.beuwant.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = PrimaryTeal,
    onPrimary = Color.White,
    primaryContainer = SoftTeal,
    onPrimaryContainer = PrimaryTeal,
    secondary = SecondaryTangerine,
    onSecondary = Color.White,
    secondaryContainer = SoftOrange,
    onSecondaryContainer = SecondaryTangerine,
    tertiary = SunshineYellow,
    onTertiary = TextPrimary,
    tertiaryContainer = SoftYellow,
    onTertiaryContainer = TextPrimary,
    background = BackgroundMain,
    onBackground = TextPrimary,
    surface = CardBackground,
    onSurface = TextPrimary,
    surfaceVariant = SoftBlue,
    onSurfaceVariant = TextSecondary,
    outline = BorderColor,
    outlineVariant = BorderColor,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

/** Light mode only for v1 (spec section 4.4). */
@Composable
fun BeUWantTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
