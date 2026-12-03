package com.lexora.app.feature.prompts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.ui.EmptyState
import com.lexora.app.core.ui.ErrorState
import com.lexora.app.core.ui.IconAction
import com.lexora.app.core.ui.LexoraDropdown
import com.lexora.app.core.ui.LexoraScreenScaffold
import com.lexora.app.core.ui.LexoraTextField
import com.lexora.app.core.ui.LoadingState
import com.lexora.app.core.ui.PrimaryButton
import com.lexora.app.core.ui.SearchField
import com.lexora.app.core.ui.SegmentedControl
import com.lexora.app.core.util.PromptTypes

@Composable
fun PromptsScreen(
    autoCreate: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenPrompt: (String) -> Unit,
    onNewProject: () -> Unit,
    viewModel: PromptsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalLexoraColors.current
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var consumedAutoCreate by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(autoCreate) {
        if (autoCreate && !consumedAutoCreate) {
            consumedAutoCreate = true
            showCreate = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PromptsEvent.Created -> {
                    showCreate = false
                    onOpenPrompt(event.id)
                }

                is PromptsEvent.Message -> Unit
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSilently()
    }

    LexoraScreenScaffold(
        title = "Prompts",
        onMenu = onOpenDrawer,
        actions = {
            IconAction(Icons.Filled.Search, "Search workspace", onOpenPalette)
            IconAction(Icons.Filled.Add, "New prompt", onClick = { showCreate = true })
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = Spacing.lg),
        ) {
            Spacer(Modifier.height(Spacing.sm))
            SegmentedControl(
                options = listOf(false to "Active", true to "Archived"),
                selected = state.archivedOnly,
                onSelected = viewModel::setArchivedOnly,
            )
            Spacer(Modifier.height(Spacing.sm))
            SearchField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                placeholder = "Search loaded prompts…",
            )
            Spacer(Modifier.height(Spacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = countLabel(state),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                    modifier = Modifier.weight(1f),
                )
                if (state.refreshing) {
                    Text("Refreshing…", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                }
            }
            Spacer(Modifier.height(Spacing.sm))

            when {
                state.loading && state.prompts.isEmpty() -> LoadingState("Loading prompts…")
                state.error != null && state.prompts.isEmpty() -> ErrorState(
                    message = state.error ?: "Could not load prompts.",
                    onRetry = { viewModel.load() },
                )

                else -> {
                    if (state.error != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.destructive.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                state.error ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.destructive,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { viewModel.load() }) { Text("Retry") }
                        }
                        Spacer(Modifier.height(Spacing.sm))
                    }

                    if (state.visible.isEmpty()) {
                        when {
                            state.query.isNotBlank() -> EmptyState(
                                icon = Icons.Filled.Search,
                                title = "No matches",
                                description = "No loaded prompt matches “${state.query.trim()}”. Try a different word.",
                            )

                            state.archivedOnly -> EmptyState(
                                icon = Icons.Filled.Description,
                                title = "No archived prompts",
                                description = "Prompts you archive will appear here, ready to restore.",
                            )

                            else -> EmptyState(
                                icon = Icons.Filled.Description,
                                title = "No prompts yet",
                                description = "Create your first prompt and Lexora will keep it organized, corrected and ready to reuse.",
                                actionLabel = if (state.projects.isEmpty()) "Create a project" else "Create prompt",
                                onAction = {
                                    if (state.projects.isEmpty()) onNewProject() else showCreate = true
                                },
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(state.visible, key = { it.id }) { prompt ->
                                PromptRow(prompt = prompt, onClick = { onOpenPrompt(prompt.id) })
                            }
                            if (!state.endReached) {
                                item(key = "load-more") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.sm),
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        TextButton(onClick = viewModel::loadMore, enabled = !state.loadingMore) {
                                            Text(if (state.loadingMore) "Loading…" else "Load more")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreatePromptDialog(
            projects = state.projects,
            creating = state.creating,
            error = state.createError,
            onDismiss = {
                showCreate = false
                viewModel.clearCreateError()
            },
            onCreate = viewModel::create,
            onNewProject = {
                showCreate = false
                onNewProject()
            },
        )
    }
}

private fun countLabel(state: PromptsViewModel.UiState): String {
    val count = state.visible.size
    val suffix = if (count == 1) "" else "s"
    val scope = if (state.archivedOnly) "archived " else ""
    val more = if (!state.endReached) "+" else ""
    return "$count$more ${scope}prompt$suffix"
}

@Composable
private fun PromptRow(prompt: Prompt, onClick: () -> Unit) {
    val colors = LocalLexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(Spacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Filled.Description,
            contentDescription = null,
            tint = colors.mutedForeground,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Spacer(Modifier.width(Spacing.sm))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    prompt.title.ifBlank { "Untitled prompt" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (prompt.favorite) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.Star, contentDescription = "Favorite", tint = colors.warning, modifier = Modifier.size(13.dp))
                }
                if (prompt.archived) {
                    Spacer(Modifier.width(6.dp))
                    Text("ARCH", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = prompt.content.ifBlank { "Empty" },
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    PromptTypes.label(prompt.type).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
                prompt.tags.take(3).forEach { tag ->
                    Spacer(Modifier.width(Spacing.sm))
                    Text("#$tag", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                }
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = colors.mutedForeground.copy(alpha = 0.4f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun CreatePromptDialog(
    projects: List<Project>,
    creating: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
    onNewProject: () -> Unit,
) {
    val colors = LocalLexoraColors.current
    var title by rememberSaveable { mutableStateOf("") }
    var projectId by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(projects) {
        if (projectId.isBlank()) projectId = projects.firstOrNull()?.id.orEmpty()
    }

    AlertDialog(
        onDismissRequest = { if (!creating) onDismiss() },
        containerColor = colors.card,
        title = { Text("New prompt") },
        text = {
            Column {
                Text(
                    "Create a prompt and start writing right away.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                Spacer(Modifier.height(Spacing.md))
                LexoraTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    placeholder = "e.g. Backend implementation agent",
                    enabled = !creating,
                )
                Spacer(Modifier.height(Spacing.md))
                if (projects.isEmpty()) {
                    Text(
                        "Create a project first to hold your prompts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning,
                    )
                } else {
                    LexoraDropdown(
                        label = "Project",
                        options = projects.map { it.id to it.name },
                        selected = projectId,
                        onSelected = { projectId = it },
                        enabled = !creating,
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(Spacing.sm))
                    Text(error, style = MaterialTheme.typography.bodySmall, color = colors.destructive)
                }
            }
        },
        confirmButton = {
            if (projects.isEmpty()) {
                PrimaryButton(
                    text = "Create project",
                    onClick = onNewProject,
                )
            } else {
                PrimaryButton(
                    text = if (creating) "Creating…" else "Create prompt",
                    onClick = { onCreate(projectId, title) },
                    loading = creating,
                    enabled = title.isNotBlank(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !creating) { Text("Cancel") }
        },
    )
}
