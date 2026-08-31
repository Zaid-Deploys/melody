package com.aura.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * AURA's visual identity (Section 26) — original, not a Spotify reskin.
 * Every screen wraps itself in this single `AuraTheme` entry point.
 * Palette lives in AuraColors.kt, type scale in AuraTypography.kt — both
 * are real design decisions now, not Material3 defaults left untouched.
 */
private val AuraDarkColors = darkColorScheme(
    primary = AuraColors.AccentDark,
    onPrimary = AuraColors.DarkBackground,
    primaryContainer = AuraColors.AccentContainer,
    onPrimaryContainer = AuraColors.DarkOnBackground,
    secondary = AuraColors.Secondary,
    onSecondary = AuraColors.DarkBackground,
    background = AuraColors.DarkBackground,
    onBackground = AuraColors.DarkOnBackground,
    surface = AuraColors.DarkSurface,
    onSurface = AuraColors.DarkOnBackground,
    surfaceVariant = AuraColors.DarkSurfaceVariant,
    onSurfaceVariant = AuraColors.DarkOnSurfaceVariant,
    error = AuraColors.Error,
)

private val AuraLightColors = lightColorScheme(
    primary = AuraColors.Accent,
    onPrimary = AuraColors.LightBackground,
    primaryContainer = AuraColors.AccentContainer,
    onPrimaryContainer = AuraColors.DarkOnBackground,
    secondary = AuraColors.Secondary,
    onSecondary = AuraColors.LightBackground,
    background = AuraColors.LightBackground,
    onBackground = AuraColors.LightOnBackground,
    surface = AuraColors.LightSurface,
    onSurface = AuraColors.LightOnBackground,
    surfaceVariant = AuraColors.LightSurfaceVariant,
    onSurfaceVariant = AuraColors.LightOnSurfaceVariant,
    error = AuraColors.Error,
)

@Composable
fun AuraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) AuraDarkColors else AuraLightColors
    MaterialTheme(colorScheme = colors, typography = AuraTypography, content = content)
}
