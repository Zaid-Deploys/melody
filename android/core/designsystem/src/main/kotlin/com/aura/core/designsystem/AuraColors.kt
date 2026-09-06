package com.aura.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * AURA's color palette:
 * All accents, active states, buttons, FABs, sliders, search icons, tab indicators,
 * and badges use bright orange #FF8C1A.
 * Screen and card backgrounds remain dark/near-black (#121016 / #1B1820).
 */
object AuraColors {
    // Brand Accent — #FF8C1A (bright orange)
    val Accent = Color(0xFFFF8C1A)
    val AccentDark = Color(0xFFFF8C1A)
    val AccentContainer = Color(0xFF3B1E05)

    // Warm secondary accent for highlights / likes
    val Secondary = Color(0xFFFF8C1A)

    // Screen & surface neutrals — UNTOUCHED (dark / warm near-black)
    val DarkBackground = Color(0xFF121016)
    val DarkSurface = Color(0xFF1B1820)
    val DarkSurfaceVariant = Color(0xFF25212C)
    val DarkOnBackground = Color(0xFFEDEAF5)
    val DarkOnSurfaceVariant = Color(0xFFB4AFC2)

    val LightBackground = Color(0xFFFBF9FF)
    val LightSurface = Color(0xFFF3F0FA)
    val LightSurfaceVariant = Color(0xFFE7E2F2)
    val LightOnBackground = Color(0xFF1B1820)
    val LightOnSurfaceVariant = Color(0xFF4B4658)

    val Error = Color(0xFFE0637A)

    // Aliases mapped to theme & screen elements
    val Background = DarkBackground
    val Surface = DarkSurface
    val InputBg = DarkSurfaceVariant
    val PrimaryText = DarkOnBackground
    val SecondaryText = DarkOnSurfaceVariant
    val SurfaceText = DarkOnBackground
    val DividerBorder = DarkSurfaceVariant
    val InactiveIcon = DarkOnSurfaceVariant

    // Interactive button & accent tokens — #FF8C1A (bright orange)
    val ButtonBg = Color(0xFFFF8C1A)
    val ButtonContent = Color(0xFF2B1400) // High contrast dark text on bright orange button
    val ChipBorder = DarkSurfaceVariant
    val ChipText = DarkOnBackground
}



