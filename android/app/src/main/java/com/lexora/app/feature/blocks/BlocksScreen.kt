package com.lexora.app.feature.blocks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Layers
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
import com.lexora.app.core.model.Block
import com.lexora.app.core.ui.EmptyState
import com.lexora.app.core.ui.ErrorState
import com.lexora.app.core.ui.IconAction
import com.lexora.app.core.ui.LexoraScreenScaffold
import com.lexora.app.core.ui.LexoraTextField
import com.lexora.app.core.ui.LoadingState
import com.lexora.app.core.ui.PrimaryButton
import com.lexora.app.core.ui.SearchField
import com.lexora.app.core.ui.TagChip
import com.lexora.app.core.util.Tags

@Composable
fun BlocksScreen(
    autoCreate: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenBlock: (String) -> Unit,
    viewModel: BlocksViewModel = hiltViewModel(),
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
            if (event is BlocksEvent.Created) {
                showCreate = false
                onOpenBlock(event.id)
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshSilently() }

    LexoraScreenScaffold(
        title = "Blocks",
        onMenu = onOpenDrawer,
        actions = {
            IconAction(Icons.Filled.Search, "Search workspace", onOpenPalette)
            IconAction(Icons.Filled.Add, "New block", onClick = { showCreate = true })
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = Spacing.lg),
        ) {
            Spacer(Modifier.height(Spacing.sm))
            SearchField(state.query, viewModel::setQuery, placeholder = "Search loaded blocks…")
            Spacer(Modifier.height(Spacing.sm))
            Row {
                Text(
                    "${state.visible.size}${if (state.blocks.size >= 200) "+" else ""} block${if (state.visible.size == 1) "" else "s"}",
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
                state.loading && state.blocks.isEmpty() -> LoadingState("Loading blocks…")
                state.error != null && state.blocks.isEmpty() -> ErrorState(
                    message = state.error ?: "Could not load blocks.",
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
                        EmptyState(
                            icon = Icons.Filled.Layers,
                            title = if (state.query.isBlank()) "No blocks yet" else "No matches",
                            description = if (state.query.isBlank()) {
                                "Reusable blocks prevent repeating the same instructions across prompts. Create one for coding rules, output formats, or any recurring text."
                            } else {
                                "No loaded block matches “${state.query.trim()}”. Try a different word."
                            },
                            actionLabel = if (state.query.isBlank()) "Create block" else null,
                            onAction = if (state.query.isBlank()) ({ showCreate = true }) else null,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
                        ) {
                            items(state.visible, key = { it.id }) { block ->
                                BlockRow(block = block, onClick = { onOpenBlock(block.id) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateBlockDialog(
            creating = state.creating,
            error = state.createError,
            onDismiss = {
                showCreate = false
                viewModel.clearCreateError()
            },
            onCreate = viewModel::create,
        )
    }
}

@Composable
private fun BlockRow(block: Block, onClick: () -> Unit) {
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
        Icon(Icons.Filled.Layers, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.padding(top = 2.dp).size(16.dp))
        Spacer(Modifier.width(Spacing.sm))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    block.name.ifBlank { "Untitled block" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (block.favorite) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.Star, contentDescription = "Favorite", tint = colors.warning, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                block.content.ifBlank { "Empty" },
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (block.tags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    block.tags.take(3).forEach { tag ->
                        Text("#$tag", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                    }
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
private fun CreateBlockDialog(
    creating: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<String>) -> Unit,
) {
    val colors = LocalLexoraColors.current
    var name by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var tagInput by rememberSaveable { mutableStateOf("") }
    var tags by remember { mutableStateOf(emptyList<String>()) }

    AlertDialog(
        onDismissRequest = { if (!creating) onDismiss() },
        containerColor = colors.card,
        title = { Text("New block") },
        text = {
            Column {
                Text(
                    "Save reusable text you can reference from prompts with {{block:id}}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                Spacer(Modifier.height(Spacing.md))
                LexoraTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Name",
                    placeholder = "e.g. Coding agent rules",
                    enabled = !creating,
                )
                Spacer(Modifier.height(Spacing.md))
                LexoraTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = "Content",
                    placeholder = "Read the project documentation completely before implementation…",
                    singleLine = false,
                    minLines = 5,
                    enabled = !creating,
                )
                Spacer(Modifier.height(Spacing.md))
                if (tags.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tags.forEach { tag ->
                            TagChip(text = tag, onRemove = { tags = tags.filterNot { it == tag } })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                LexoraTextField(
                    value = tagInput,
                    onValueChange = { input ->
                        if (input.contains(',') || input.contains('\n')) {
                            tags = Tags.normalizeTags(tags + input)
                            tagInput = ""
                        } else {
                            tagInput = input
                        }
                    },
                    label = "Tags (optional)",
                    placeholder = "Add tags…",
                    enabled = !creating,
                )
                if (error != null) {
                    Spacer(Modifier.height(Spacing.sm))
                    Text(error, style = MaterialTheme.typography.bodySmall, color = colors.destructive)
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (creating) "Creating…" else "Create block",
                onClick = { onCreate(name, content, Tags.normalizeTags(tags + tagInput)) },
                loading = creating,
                enabled = name.isNotBlank() && content.isNotBlank(),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !creating) { Text("Cancel") }
        },
    )
}
