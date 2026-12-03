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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.ui.ConfirmDialog
import com.lexora.app.core.ui.EmptyState
import com.lexora.app.core.ui.ErrorState
import com.lexora.app.core.ui.IconAction
import com.lexora.app.core.ui.LexoraScreenScaffold
import com.lexora.app.core.ui.LoadingState

@Composable
fun ProjectDetailScreen(
    projectId: String,
    onBack: () -> Unit,
    onOpenPrompt: (String) -> Unit,
    viewModel: ProjectDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalLexoraColors.current
    var menuOpen by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is ProjectDetailEvent.Deleted) onBack()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshSilently() }

    LexoraScreenScaffold(
        title = state.project?.name ?: "Project",
        onBack = onBack,
        actions = {
            Box {
                IconAction(Icons.Filled.MoreVert, "Project actions", onClick = { menuOpen = true })
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = colors.card,
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            showEdit = true
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (state.project?.pinned == true) "Unpin" else "Pin") },
                        leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            viewModel.togglePinned()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (state.project?.archived == true) "Restore" else "Archive") },
                        leadingIcon = {
                            Icon(
                                if (state.project?.archived == true) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            menuOpen = false
                            viewModel.toggleArchived()
                        },
                    )
                    HorizontalDivider(color = colors.border)
                    DropdownMenuItem(
                        text = { Text("Delete", color = colors.destructive) },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.destructive) },
                        onClick = {
                            menuOpen = false
                            showDelete = true
                        },
                    )
                }
            }
        },
    ) { inner ->
        when {
            state.loading -> LoadingState("Loading project…", Modifier.padding(inner))
            state.error != null -> ErrorState(
                message = state.error ?: "Could not load this project.",
                onRetry = { viewModel.load() },
                modifier = Modifier.padding(inner),
            )

            else -> Column(Modifier.fillMaxSize().padding(inner).padding(horizontal = Spacing.lg)) {
                Spacer(Modifier.height(Spacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        state.project?.name ?: "Project",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.foreground,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.project?.pinned == true) {
                        Icon(Icons.Filled.Star, contentDescription = "Pinned", tint = colors.warning, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    state.project?.description?.ifBlank { "No description" } ?: "No description",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                )
                if (state.project?.archived == true) {
                    Spacer(Modifier.height(6.dp))
                    Text("ARCHIVED", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                }
                Spacer(Modifier.height(Spacing.lg))

                if (state.prompts.isEmpty()) {
                    EmptyState(
                        icon = Icons.Filled.Description,
                        title = "No prompts in this project",
                        description = "Create a prompt from the Prompts page and assign it to this project.",
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
                    ) {
                        items(state.prompts, key = { it.id }) { prompt ->
                            ProjectPromptRow(prompt, onClick = { onOpenPrompt(prompt.id) })
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        ProjectFormDialog(
            isEdit = true,
            initialName = state.project?.name.orEmpty(),
            initialDescription = state.project?.description.orEmpty(),
            submitting = state.mutating,
            onDismiss = { showEdit = false },
            onSubmit = { name, description ->
                viewModel.update(name, description)
                showEdit = false
            },
        )
    }

    if (showDelete) {
        ConfirmDialog(
            title = "Delete project?",
            message = "This permanently deletes “${state.project?.name ?: "this project"}” from your sidebar. Its prompts are not deleted; they will appear unassigned.",
            confirmLabel = "Delete project",
            destructive = true,
            loading = state.deleting,
            onConfirm = viewModel::delete,
            onDismiss = { showDelete = false },
        )
    }
}

@Composable
private fun ProjectPromptRow(prompt: Prompt, onClick: () -> Unit) {
    val colors = LocalLexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Description, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(Spacing.sm))
        Column(Modifier.weight(1f)) {
            Text(
                prompt.title.ifBlank { "Untitled prompt" },
                style = MaterialTheme.typography.bodyLarge,
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (prompt.content.isNotBlank()) {
                Text(
                    prompt.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
