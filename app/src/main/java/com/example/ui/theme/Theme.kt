package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RondoColorScheme = darkColorScheme(
    primary = StreetOrange,
    onPrimary = ChalkCream,
    primaryContainer = StreetOrangeDark,
    onPrimaryContainer = ChalkCream,
    secondary = SunGold,
    onSecondary = AsphaltEspresso,
    secondaryContainer = CardWarmElevated,
    onSecondaryContainer = SunAmber,
    tertiary = PitchBlue,
    onTertiary = ChalkCream,
    background = AsphaltEspresso,
    onBackground = ChalkCream,
    surface = CardWarmDark,
    onSurface = ChalkCream,
    surfaceVariant = CardWarmElevated,
    onSurfaceVariant = ChalkMuted,
    outline = CardWarmStroke,
    error = MarkerRed,
    onError = ChalkCream,
)

@Composable
fun RondoYardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RondoColorScheme,
        typography = RondoTypography,
        content = content,
    )
}
