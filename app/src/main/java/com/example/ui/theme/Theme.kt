package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AdventureColorScheme = darkColorScheme(
    primary = AdventureBlue,
    onPrimary = SoftWhite,
    primaryContainer = AdventureBlueDark,
    onPrimaryContainer = SoftWhite,
    secondary = ScarfOrange,
    onSecondary = SoftWhite,
    secondaryContainer = ScarfOrangeDark,
    onSecondaryContainer = SoftWhite,
    tertiary = TreasureGold,
    onTertiary = KingdomNight,
    tertiaryContainer = TreasureGoldDark,
    onTertiaryContainer = SoftWhite,
    background = KingdomNight,
    onBackground = SoftWhite,
    surface = KingdomNavySurface,
    onSurface = SoftWhite,
    surfaceVariant = KingdomCardDark,
    onSurfaceVariant = MutedSlate,
    outline = ParchmentBorder,
    error = DangerRed,
    onError = SoftWhite,
)

private val AdventureShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun SuperAdventureRunTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AdventureColorScheme,
        typography = AppTypography,
        shapes = AdventureShapes,
        content = content,
    )
}
