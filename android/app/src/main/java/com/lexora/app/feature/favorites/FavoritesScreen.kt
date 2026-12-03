package com.lexora.app.feature.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lexora.app.core.designsystem.LocalLexoraColors
import com.lexora.app.core.designsystem.Spacing
import com.lexora.app.core.model.Block
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.ui.EmptyState
import com.lexora.app.core.ui.ErrorState
import com.lexora.app.core.ui.GlassCard
import com.lexora.app.core.ui.IconAction
import com.lexora.app.core.ui.LexoraScreenScaffold
import com.lexora.app.core.ui.LoadingState

@Composable
fun FavoritesScreen(
    onOpenDrawer: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenPrompt: (String) -> Unit,
    onOpenBlock: (String) -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalLexoraColors.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshSilently() }

    LexoraScreenScaffold(
        title = "Favorites",
        onMenu = onOpenDrawer,
        actions = {
            IconAction(Icons.Filled.Search, "Search workspace", onOpenPalette)
            IconAction(Icons.Filled.Refresh, "Refresh", onClick = { viewModel.load() })
        },
    ) { inner ->
        when {
            state.loading && state.total == 0 -> LoadingState("Loading favorites…", Modifier.padding(inner))
            state.error != null && state.total == 0 -> ErrorState(
                message = state.error ?: "Could not load favorites.",
                onRetry = { viewModel.load() },
                modifier = Modifier.padding(inner),
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(
                    if (state.total == 0) "Star prompts and blocks to pin them here for fast access."
                    else "${state.total} favorite${if (state.total == 1) "" else "s"} across prompts and blocks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                )

                if (state.total == 0) {
                    EmptyState(
                        icon = Icons.Filled.Star,
                        title = "No favorites yet",
                        description = "Open a prompt or block and tap the star to keep it close.",
                    )
                } else {
                    GlassCard {
                        SectionHeader(
                            icon = Icons.Filled.Description,
                            title = "Prompts",
                            count = state.prompts.size,
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        if (state.prompts.isEmpty()) {
                            Text(
                                "No favorite prompts yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                                modifier = Modifier.padding(vertical = Spacing.md),
                            )
                        } else {
                            state.prompts.forEach { prompt ->
                                FavoritePromptRow(prompt, onClick = { onOpenPrompt(prompt.id) })
                            }
                        }
                    }

                    GlassCard {
                        SectionHeader(
                            icon = Icons.Filled.Layers,
                            title = "Blocks",
                            count = state.blocks.size,
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        if (state.blocks.isEmpty()) {
                            Text(
                                "No favorite blocks yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                                modifier = Modifier.padding(vertical = Spacing.md),
                            )
                        } else {
                            state.blocks.forEach { block ->
                                FavoriteBlockRow(block, onClick = { onOpenBlock(block.id) })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(Spacing.lg))
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    count: Int,
) {
    val colors = LocalLexoraColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(30.dp).background(colors.accent, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.accentForeground, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.width(Spacing.sm))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.foreground)
            Text("$count starred", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
        }
    }
}

@Composable
private fun FavoritePromptRow(prompt: Prompt, onClick: () -> Unit) {
    val colors = LocalLexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(colors.surface.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = Spacing.md, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Description, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(Spacing.sm))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    prompt.title.ifBlank { "Untitled prompt" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.Star, contentDescription = "Favorite", tint = colors.warning, modifier = Modifier.size(11.dp))
            }
            if (prompt.content.isNotBlank()) {
                Text(
                    prompt.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun FavoriteBlockRow(block: Block, onClick: () -> Unit) {
    val colors = LocalLexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(colors.surface.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = Spacing.md, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Layers, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(Spacing.sm))
        Column(Modifier.weight(1f)) {
            Text(
                block.name.ifBlank { "Untitled block" },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (block.content.isNotBlank()) {
                Text(
                    block.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    Spacer(Modifier.height(4.dp))
}
