package com.lexora.app.core.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.lexora.app.core.designsystem.LocalLexoraColors
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** True while the workspace bottom bar is visible (it owns bottom insets). */
val LocalHasBottomBar = staticCompositionLocalOf { false }

@Composable
fun LexoraScreenScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val showBottom = LocalHasBottomBar.current
    val sides = if (showBottom) {
        WindowInsetsSides.Horizontal
    } else {
        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            LexoraTopBar(
                title = title,
                onBack = onBack,
                onMenu = onMenu,
                actions = actions,
            )
        },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing.only(sides),
        content = content,
    )
}

@Composable
fun LexoraIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = LocalLexoraColors.current.mutedForeground,
) = IconAction(icon, contentDescription, onClick, tint)
