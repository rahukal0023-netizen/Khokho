package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KhoKhoColorScheme = darkColorScheme(
    primary = SaffronGold,
    onPrimary = StadiumIndigo,
    primaryContainer = ClayTerracotta,
    onPrimaryContainer = ChalkWhite,
    secondary = ElectricCyan,
    onSecondary = StadiumIndigo,
    secondaryContainer = ArenaSurfaceVariant,
    onSecondaryContainer = ChalkWhite,
    tertiary = TurfEmerald,
    onTertiary = ChalkWhite,
    background = StadiumIndigo,
    onBackground = ChalkWhite,
    surface = ArenaSurface,
    onSurface = ChalkWhite,
    surfaceVariant = ArenaSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = ArenaOutline,
    error = FoulCrimson,
    onError = ChalkWhite
)

private val KhoKhoShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KhoKhoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KhoKhoColorScheme,
        typography = KhoKhoTypography,
        shapes = KhoKhoShapes,
        content = content
    )
}
