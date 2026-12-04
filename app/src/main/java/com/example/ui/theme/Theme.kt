package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ClashDarkColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ArenaVoid,
    primaryContainer = ArenaSurfaceElevated,
    onPrimaryContainer = RoyalGoldBright,
    secondary = GirlsPrimary,
    onSecondary = TextPrimary,
    secondaryContainer = GirlsContainer,
    onSecondaryContainer = GirlsBright,
    tertiary = BoysPrimary,
    onTertiary = ArenaVoid,
    tertiaryContainer = BoysContainer,
    onTertiaryContainer = BoysBright,
    background = ArenaVoid,
    onBackground = TextPrimary,
    surface = ArenaSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArenaSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ArenaCardBorder,
    error = DangerCrimson,
    onError = ArenaVoid,
)

@Composable
fun ClashLiveTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ClashDarkColorScheme,
        typography = ClashTypography,
        content = content,
    )
}
