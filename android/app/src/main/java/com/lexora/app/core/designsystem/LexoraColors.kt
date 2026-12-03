package com.lexora.app.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.hsl
import androidx.compose.ui.graphics.luminance
import com.lexora.app.core.prefs.Accent

/** Lexora design tokens, mirrored from `src/app/globals.css`. */
@Suppress("MemberVisibilityCanBePrivate")
data class LexoraColors(
    val background: Color,
    val foreground: Color,
    val surface: Color,
    val surfaceHover: Color,
    val card: Color,
    val cardForeground: Color,
    val primary: Color,
    val primaryForeground: Color,
    val secondary: Color,
    val secondaryForeground: Color,
    val muted: Color,
    val mutedForeground: Color,
    val accent: Color,
    val accentForeground: Color,
    val destructive: Color,
    val destructiveForeground: Color,
    val success: Color,
    val warning: Color,
    val border: Color,
    val input: Color,
    val ring: Color,
    val aurora1: Color,
    val aurora2: Color,
) {
    val isDark: Boolean get() = background.luminance() < 0.3f
}

private fun c(h: Int, s: Int, l: Int): Color = hsl(h.toFloat(), s / 100f, l / 100f)

private data class AccentTokens(
    val lightPrimary: Color,
    val lightAccent: Color,
    val lightPrimaryForeground: Color,
    val lightAccentForeground: Color,
    val lightAurora1: Color,
    val lightAurora2: Color,
    val darkPrimary: Color,
    val darkAccent: Color,
    val darkPrimaryForeground: Color,
    val darkAccentForeground: Color,
    val darkAurora1: Color,
    val darkAurora2: Color,
)

private fun accentTokens(accent: Accent): AccentTokens = when (accent) {
    Accent.VIOLET -> AccentTokens(
        lightPrimary = c(250, 84, 60),
        lightAccent = c(250, 80, 96),
        lightPrimaryForeground = c(0, 0, 100),
        lightAccentForeground = c(250, 60, 40),
        lightAurora1 = c(250, 80, 92),
        lightAurora2 = c(190, 80, 90),
        darkPrimary = c(255, 95, 75),
        darkAccent = c(250, 35, 18),
        darkPrimaryForeground = c(245, 40, 10),
        darkAccentForeground = c(255, 80, 85),
        darkAurora1 = c(255, 60, 20),
        darkAurora2 = c(200, 60, 15),
    )

    Accent.CYAN -> AccentTokens(
        lightPrimary = c(192, 88, 31),
        lightAccent = c(190, 75, 95),
        lightPrimaryForeground = c(0, 0, 100),
        lightAccentForeground = c(192, 85, 25),
        lightAurora1 = c(190, 80, 92),
        lightAurora2 = c(165, 70, 90),
        darkPrimary = c(188, 90, 60),
        darkAccent = c(192, 35, 18),
        darkPrimaryForeground = c(195, 60, 8),
        darkAccentForeground = c(188, 85, 84),
        darkAurora1 = c(192, 60, 18),
        darkAurora2 = c(165, 50, 14),
    )

    Accent.EMERALD -> AccentTokens(
        lightPrimary = c(158, 74, 30),
        lightAccent = c(155, 60, 95),
        lightPrimaryForeground = c(0, 0, 100),
        lightAccentForeground = c(158, 70, 22),
        lightAurora1 = c(155, 70, 91),
        lightAurora2 = c(175, 60, 91),
        darkPrimary = c(154, 65, 55),
        darkAccent = c(158, 30, 17),
        darkPrimaryForeground = c(160, 60, 8),
        darkAccentForeground = c(154, 70, 82),
        darkAurora1 = c(155, 45, 16),
        darkAurora2 = c(178, 40, 13),
    )

    Accent.AMBER -> AccentTokens(
        lightPrimary = c(32, 90, 40),
        lightAccent = c(38, 90, 95),
        lightPrimaryForeground = c(30, 40, 8),
        lightAccentForeground = c(32, 80, 25),
        lightAurora1 = c(42, 90, 91),
        lightAurora2 = c(22, 85, 92),
        darkPrimary = c(40, 92, 62),
        darkAccent = c(36, 30, 17),
        darkPrimaryForeground = c(32, 50, 8),
        darkAccentForeground = c(42, 90, 82),
        darkAurora1 = c(38, 50, 17),
        darkAurora2 = c(20, 40, 14),
    )

    Accent.ROSE -> AccentTokens(
        lightPrimary = c(344, 78, 44),
        lightAccent = c(344, 80, 96),
        lightPrimaryForeground = c(0, 0, 100),
        lightAccentForeground = c(344, 70, 28),
        lightAurora1 = c(344, 80, 93),
        lightAurora2 = c(320, 70, 93),
        darkPrimary = c(344, 90, 70),
        darkAccent = c(344, 30, 18),
        darkPrimaryForeground = c(344, 50, 8),
        darkAccentForeground = c(344, 85, 86),
        darkAurora1 = c(344, 45, 18),
        darkAurora2 = c(318, 40, 15),
    )
}

fun lexoraColors(dark: Boolean, accent: Accent): LexoraColors {
    val tokens = accentTokens(accent)
    return if (dark) {
        LexoraColors(
            background = c(245, 30, 6),
            foreground = c(240, 30, 96),
            surface = c(245, 28, 10),
            surfaceHover = c(245, 25, 14),
            card = c(245, 26, 9),
            cardForeground = c(240, 30, 96),
            primary = tokens.darkPrimary,
            primaryForeground = tokens.darkPrimaryForeground,
            secondary = c(245, 25, 16),
            secondaryForeground = c(240, 30, 90),
            muted = c(245, 22, 15),
            mutedForeground = c(240, 15, 62),
            accent = tokens.darkAccent,
            accentForeground = tokens.darkAccentForeground,
            destructive = c(0, 62, 52),
            destructiveForeground = c(0, 0, 100),
            success = c(152, 55, 45),
            warning = c(35, 90, 55),
            border = c(245, 20, 18),
            input = c(245, 20, 22),
            ring = tokens.darkPrimary,
            aurora1 = tokens.darkAurora1,
            aurora2 = tokens.darkAurora2,
        )
    } else {
        LexoraColors(
            background = c(250, 38, 97),
            foreground = c(240, 25, 12),
            surface = c(0, 0, 100),
            surfaceHover = c(250, 38, 97),
            card = c(0, 0, 100),
            cardForeground = c(240, 25, 12),
            primary = tokens.lightPrimary,
            primaryForeground = tokens.lightPrimaryForeground,
            secondary = c(250, 38, 95),
            secondaryForeground = c(250, 40, 30),
            muted = c(250, 30, 94),
            mutedForeground = c(245, 15, 43),
            accent = tokens.lightAccent,
            accentForeground = tokens.lightAccentForeground,
            destructive = c(0, 72, 51),
            destructiveForeground = c(0, 0, 100),
            success = c(152, 60, 40),
            warning = c(35, 92, 50),
            border = c(250, 25, 88),
            input = c(250, 25, 86),
            ring = tokens.lightPrimary,
            aurora1 = tokens.lightAurora1,
            aurora2 = tokens.lightAurora2,
        )
    }
}
