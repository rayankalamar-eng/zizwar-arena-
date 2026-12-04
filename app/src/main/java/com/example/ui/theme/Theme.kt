package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZizwarColorScheme = darkColorScheme(
    primary = ArenaGold,
    onPrimary = ArenaObsidian,
    primaryContainer = ArenaGoldDim,
    onPrimaryContainer = ArenaWhite,
    secondary = ArenaCyan,
    onSecondary = ArenaObsidian,
    secondaryContainer = ArenaSurfaceElevated,
    onSecondaryContainer = ArenaWhite,
    tertiary = ArenaCrimson,
    onTertiary = ArenaWhite,
    background = ArenaObsidian,
    onBackground = ArenaWhite,
    surface = ArenaSurface,
    onSurface = ArenaWhite,
    surfaceVariant = ArenaSurfaceElevated,
    onSurfaceVariant = ArenaMuted,
    outline = ArenaCardBorder,
    error = ArenaCrimson,
    onError = ArenaWhite
)

private val ZizwarShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun ZizwarArenaTheme(
    uiScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val typo = androidx.compose.runtime.remember(uiScale) { scaledTypography(uiScale) }
    MaterialTheme(
        colorScheme = ZizwarColorScheme,
        typography = typo,
        shapes = ZizwarShapes,
        content = content
    )
}
