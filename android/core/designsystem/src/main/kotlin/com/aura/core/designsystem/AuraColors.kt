package com.aura.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * AURA's own visual identity (Section 26 of the spec) — deliberately not a
 * Spotify reskin (no black + green). The accent is a deep violet-indigo,
 * chosen to feel premium and calm rather than loud, with warm (not clinical
 * blue-grey) neutrals for surfaces. Dark theme is the primary design target
 * since Section 26 calls for "dark-mode friendly"; light theme is a
 * straightforward inversion of the same palette.
 */
object AuraColors {
    // Core brand accent — a deep violet-indigo, used for primary actions,
    // active nav states, and the "now playing" accent.
    val Accent = Color(0xFF7C6AF0)
    val AccentDark = Color(0xFF9C8CFF) // brighter variant for contrast on dark surfaces
    val AccentContainer = Color(0xFF2A2350)

    // A warm secondary used sparingly for likes/highlights — distinct from
    // the primary accent so "liked" state reads clearly against active-nav state.
    val Secondary = Color(0xFFE8A64C)

    // Dark theme surfaces — warm near-black, not pure #000000 (which crushes
    // album artwork contrast) and not cold blue-grey.
    val DarkBackground = Color(0xFF121016)
    val DarkSurface = Color(0xFF1B1820)
    val DarkSurfaceVariant = Color(0xFF25212C)
    val DarkOnBackground = Color(0xFFEDEAF5)
    val DarkOnSurfaceVariant = Color(0xFFB4AFC2)

    // Light theme surfaces — warm off-white, not clinical pure white.
    val LightBackground = Color(0xFFFBF9FF)
    val LightSurface = Color(0xFFF3F0FA)
    val LightSurfaceVariant = Color(0xFFE7E2F2)
    val LightOnBackground = Color(0xFF1B1820)
    val LightOnSurfaceVariant = Color(0xFF4B4658)

    val Error = Color(0xFFE0637A)
}
