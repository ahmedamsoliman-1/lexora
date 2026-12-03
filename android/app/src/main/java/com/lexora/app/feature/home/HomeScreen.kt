package com.lexora.app.feature.home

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lexora.app.core.auth.AuthRepository
import com.lexora.app.core.designsystem.LocalLexoraColors
import com.lexora.app.core.designsystem.Spacing
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.ui.GlassCard
import com.lexora.app.core.ui.IconAction
import com.lexora.app.core.ui.LexoraScreenScaffold
import com.lexora.app.core.ui.LoadingState
import com.lexora.app.core.ui.PrimaryButton
import com.lexora.app.core.ui.SecondaryButton
import com.lexora.app.core.ui.StatCard
import com.lexora.app.core.ui.ErrorState
import com.lexora.app.core.ui.EmptyState
import com.lexora.app.core.util.PromptTypes
import com.lexora.app.core.util.Time

@Composable
fun HomeScreen(
    onOpenDrawer: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenPrompt: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onNavigate: (String) -> Unit,
    userName: String,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalLexoraColors.current

    LexoraScreenScaffold(
        title = "Home",
        onMenu = onOpenDrawer,
        actions = {
            IconAction(Icons.Filled.Search, "Search workspace", onOpenPalette)
            IconAction(Icons.Filled.Refresh, "Refresh", viewModel::load)
        },
    ) { inner ->
        when {
            state.loading && state.prompts.isEmpty() -> LoadingState("Loading your workspace…", Modifier.padding(inner))
            state.error != null && state.prompts.isEmpty() -> ErrorState(
                message = state.error ?: "Could not load your workspace.",
                onRetry = viewModel::load,
                modifier = Modifier.padding(inner),
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.lg, vertical = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                Column {
                    Text(
                        "YOUR WORKSPACE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${Time.greeting()},",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.foreground,
                    )
                    Text(
                        userName.ifBlank { "there" },
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Pick up where you left off, or open quick switch to jump anywhere.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedForeground,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    PrimaryButton(
                        text = "New prompt",
                        onClick = { onNavigate("prompts?new=true") },
                        icon = Icons.Filled.Add,
                    )
                    SecondaryButton(
                        text = "Quick switch",
                        onClick = onOpenPalette,
                        icon = Icons.Filled.Search,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatCard(
                        label = "Prompts",
                        value = state.prompts.size,
                        icon = Icons.Filled.Description,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("prompts") },
                    )
                    StatCard(
                        label = "Projects",
                        value = state.activeProjects.size,
                        icon = Icons.Filled.Folder,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("projects") },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatCard(
                        label = "Blocks",
                        value = state.blocks.size,
                        icon = Icons.Filled.Layers,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("blocks") },
                    )
                    StatCard(
                        label = "Favorites",
                        value = state.favoriteCount,
                        icon = Icons.Filled.Star,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate("favorites") },
                    )
                }

                if (state.truncated) {
                    Text(
                        "Counts reflect the first 200 items. Use list screens to page through everything.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                }

                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Recent prompts", style = MaterialTheme.typography.titleMedium, color = colors.foreground)
                            Text("Your latest writing, one tap away.", style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
                        }
                        Text(
                            "View all",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                            modifier = Modifier.clickable { onNavigate("prompts") },
                        )
                    }
                    Spacer(Modifier.height(Spacing.md))
                    if (state.recentPrompts.isEmpty()) {
                        EmptyState(
                            icon = Icons.Filled.Description,
                            title = "No prompts yet",
                            description = "Create your first prompt and Lexora will keep it organized and ready to reuse.",
                            actionLabel = "Create prompt",
                            onAction = { onNavigate("prompts?new=true") },
                        )
                    } else {
                        state.recentPrompts.forEach { prompt ->
                            PromptRow(prompt, onClick = { onOpenPrompt(prompt.id) })
                        }
                    }
                }

                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Pinned projects", style = MaterialTheme.typography.titleMedium, color = colors.foreground)
                            Text("Keep your current context close.", style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
                        }
                        Text(
                            "Manage",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                            modifier = Modifier.clickable { onNavigate("projects") },
                        )
                    }
                    Spacer(Modifier.height(Spacing.md))
                    if (state.pinnedProjects.isEmpty()) {
                        Text(
                            "Pin a project to keep it in view.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(Spacing.lg),
                        )
                    } else {
                        state.pinnedProjects.forEach { project ->
                            ProjectRow(project, onClick = { onOpenProject(project.id) })
                        }
                    }
                    if (state.activeProjects.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            "${state.activeProjects.size} active project${if (state.activeProjects.size == 1) "" else "s"} · ${state.archivedProjectCount} archived",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                }

                Spacer(Modifier.height(Spacing.sm))
            }
        }
    }
}

@Composable
private fun PromptRow(prompt: Prompt, onClick: () -> Unit) {
    val colors = LocalLexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(colors.surface.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = Spacing.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(colors.accent, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Description, contentDescription = null, tint = colors.accentForeground, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(Spacing.sm))
        Column(Modifier.weight(1f)) {
            Text(
                prompt.title.ifBlank { "Untitled prompt" },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                prompt.content.ifBlank { "Empty prompt" },
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (prompt.favorite) {
            Icon(Icons.Filled.Star, contentDescription = "Favorite", tint = colors.warning, modifier = Modifier.size(14.dp))
        } else {
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = colors.mutedForeground.copy(alpha = 0.5f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun ProjectRow(project: Project, onClick: () -> Unit) {
    val colors = LocalLexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(colors.surface.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = Spacing.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("★", color = colors.warning, fontSize = 12.sp)
        Spacer(Modifier.width(Spacing.sm))
        Column(Modifier.weight(1f)) {
            Text(project.name, style = MaterialTheme.typography.bodyMedium, color = colors.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!project.description.isNullOrBlank()) {
                Text(
                    project.description ?: "",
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
