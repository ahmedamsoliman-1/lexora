package com.lexora.app.core.designsystem

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.lexora.app.core.prefs.Accent
import com.lexora.app.core.prefs.ThemeMode

val LocalLexoraColors = staticCompositionLocalOf { lexoraColors(dark = false, accent = Accent.VIOLET) }
val LocalReducedMotion = staticCompositionLocalOf { false }

val LexoraShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
)

fun resolveDark(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun LexoraTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    accent: Accent = Accent.VIOLET,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = resolveDark(mode, isSystemInDarkTheme())
    val colors = lexoraColors(dark, accent)

    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.primaryForeground,
            primaryContainer = colors.accent,
            onPrimaryContainer = colors.accentForeground,
            secondary = colors.secondary,
            onSecondary = colors.secondaryForeground,
            background = colors.background,
            onBackground = colors.foreground,
            surface = colors.surface,
            onSurface = colors.foreground,
            surfaceVariant = colors.muted,
            onSurfaceVariant = colors.mutedForeground,
            surfaceContainer = colors.card,
            surfaceContainerHigh = colors.surfaceHover,
            surfaceContainerHighest = colors.surfaceHover,
            error = colors.destructive,
            onError = colors.destructiveForeground,
            outline = colors.border,
            outlineVariant = colors.input,
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.primaryForeground,
            primaryContainer = colors.accent,
            onPrimaryContainer = colors.accentForeground,
            secondary = colors.secondary,
            onSecondary = colors.secondaryForeground,
            background = colors.background,
            onBackground = colors.foreground,
            surface = colors.surface,
            onSurface = colors.foreground,
            surfaceVariant = colors.muted,
            onSurfaceVariant = colors.mutedForeground,
            surfaceContainer = colors.card,
            surfaceContainerHigh = colors.surfaceHover,
            surfaceContainerHighest = colors.surfaceHover,
            error = colors.destructive,
            onError = colors.destructiveForeground,
            outline = colors.border,
            outlineVariant = colors.input,
            scrim = Color.Black,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val activity = view.context.findActivity()
        SideEffect {
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalLexoraColors provides colors,
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = LexoraTypography,
            shapes = LexoraShapes,
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
