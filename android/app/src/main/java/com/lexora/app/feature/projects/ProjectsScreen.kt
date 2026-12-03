package com.lexora.app.feature.projects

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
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
import androidx.compose.runtime.remember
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
import com.lexora.app.core.ui.EmptyState
import com.lexora.app.core.ui.ErrorState
import com.lexora.app.core.ui.IconAction
import com.lexora.app.core.ui.LexoraScreenScaffold
import com.lexora.app.core.ui.LexoraTextField
import com.lexora.app.core.ui.LoadingState
import com.lexora.app.core.ui.PrimaryButton

@Composable
fun ProjectsScreen(
    autoCreate: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenProject: (String) -> Unit,
    viewModel: ProjectsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalLexoraColors.current
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var editProject by remember { mutableStateOf<Project?>(null) }
    var consumedAutoCreate by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(autoCreate) {
        if (autoCreate && !consumedAutoCreate) {
            consumedAutoCreate = true
            showCreate = true
        }
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is ProjectsEvent.Saved) {
                showCreate = false
                editProject = null
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshSilently() }

    LexoraScreenScaffold(
        title = "Projects",
        onMenu = onOpenDrawer,
        actions = {
            IconAction(Icons.Filled.Search, "Search workspace", onOpenPalette)
            IconAction(Icons.Filled.Add, "New project", onClick = { showCreate = true })
        },
    ) { inner ->
        when {
            state.loading && state.projects.isEmpty() -> LoadingState("Loading projects…", Modifier.padding(inner))
            state.error != null && state.projects.isEmpty() -> ErrorState(
                message = state.error ?: "Could not load projects.",
                onRetry = { viewModel.load() },
                modifier = Modifier.padding(inner),
            )

            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(inner).padding(horizontal = Spacing.lg),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(top = Spacing.sm, bottom = Spacing.sm)) {
                        Text(
                            "${state.projects.size} project${if (state.projects.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                }
                if (state.projects.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            icon = Icons.Filled.Folder,
                            title = "No projects yet",
                            description = "Projects keep your prompts organized by context — one for each product, client, or topic you write for.",
                            actionLabel = "Create project",
                            onAction = { showCreate = true },
                        )
                    }
                } else {
                    items(state.projects, key = { it.id }) { project ->
                        ProjectCard(project, onClick = { onOpenProject(project.id) })
                    }
                }
            }
        }
    }

    if (showCreate || editProject != null) {
        val editing = editProject
        ProjectFormDialog(
            isEdit = editing != null,
            initialName = editing?.name ?: "",
            initialDescription = editing?.description ?: "",
            submitting = state.mutating,
            onDismiss = {
                showCreate = false
                editProject = null
            },
            onSubmit = { name, description ->
                if (editing != null) {
                    viewModel.update(editing.id, name, description)
                } else {
                    viewModel.create(name, description)
                }
            },
        )
    }
}

@Composable
private fun ProjectCard(project: Project, onClick: () -> Unit) {
    val colors = LocalLexoraColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(Spacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                project.name,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (project.pinned) {
                Icon(Icons.Filled.Star, contentDescription = "Pinned", tint = colors.warning, modifier = Modifier.size(13.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            project.description?.ifBlank { "No description" } ?: "No description",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedForeground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (project.archived) {
            Spacer(Modifier.height(8.dp))
            Text("ARCHIVED", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
        }
    }
}

@Composable
fun ProjectFormDialog(
    isEdit: Boolean,
    initialName: String,
    initialDescription: String,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    val colors = LocalLexoraColors.current
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        containerColor = colors.card,
        title = { Text(if (isEdit) "Edit project" else "New project") },
        text = {
            Column {
                Text(
                    if (isEdit) "Update the project name or description." else "Projects keep your prompts organized.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                Spacer(Modifier.height(Spacing.md))
                LexoraTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Name",
                    placeholder = "e.g. Personal projects",
                    enabled = !submitting,
                )
                Spacer(Modifier.height(Spacing.md))
                LexoraTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description (optional)",
                    placeholder = "What is this project about?",
                    singleLine = false,
                    minLines = 3,
                    enabled = !submitting,
                )
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (submitting) "Saving…" else if (isEdit) "Save changes" else "Create project",
                onClick = { onSubmit(name, description) },
                loading = submitting,
                enabled = name.isNotBlank(),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) { Text("Cancel") }
        },
    )
}
