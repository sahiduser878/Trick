package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TaskKingDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldContainer,
    onPrimaryContainer = BrightGold,
    secondary = BrightGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = ObsidianCardElevated,
    onSecondaryContainer = IvoryText,
    tertiary = EmeraldSuccess,
    onTertiary = ObsidianBlack,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldSuccess,
    background = ObsidianBlack,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = SilverText,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    surfaceContainerHighest = ColorTokens.HighestSurface,
    outline = ObsidianBorder,
    outlineVariant = GoldGlassRim,
    error = CrimsonError,
    onError = IvoryText,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError
)

private object ColorTokens {
    val HighestSurface = androidx.compose.ui.graphics.Color(0xFF282C3D)
}

val TaskKingShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TaskKingTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TaskKingDarkColorScheme,
        typography = TaskKingTypography,
        shapes = TaskKingShapes,
        content = content
    )
}
