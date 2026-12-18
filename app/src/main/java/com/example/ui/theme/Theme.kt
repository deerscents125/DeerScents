package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DeerScentsColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = AlabasterSurface,
    onPrimaryContainer = RoyalBlue,
    secondary = LuxuryGold,
    onSecondary = RoyalBlueDeep,
    secondaryContainer = LuxuryGoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = ElectricBlue,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = AlabasterSurface,
    onSurfaceVariant = InkSecondary,
    outline = SoftBorder,
    error = CrimsonError,
    onError = PureWhite
)

private val DeerScentsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DeerScentsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DeerScentsColorScheme,
        typography = DeerScentsTypography,
        shapes = DeerScentsShapes,
        content = content
    )
}
