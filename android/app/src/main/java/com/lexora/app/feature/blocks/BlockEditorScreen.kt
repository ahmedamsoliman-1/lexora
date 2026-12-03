package com.lexora.app.feature.blocks

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lexora.app.core.designsystem.LocalLexoraColors
import com.lexora.app.core.designsystem.Spacing
import com.lexora.app.core.ui.ConfirmDialog
import com.lexora.app.core.ui.ErrorState
import com.lexora.app.core.ui.IconAction
import com.lexora.app.core.ui.LexoraDivider
import com.lexora.app.core.ui.LexoraScreenScaffold
import com.lexora.app.core.ui.LoadingState
import com.lexora.app.core.ui.TagChip
import com.lexora.app.feature.prompts.SaveStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockEditorScreen(
    blockId: String,
    onBack: () -> Unit,
    viewModel: BlockEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalLexoraColors.current
    val clipboard = LocalClipboardManager.current
    var menuOpen by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var tagInput by rememberSaveable { mutableStateOf("") }

    val leave = { viewModel.flush(onBack) }
    BackHandler { leave() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is BlockEditorEvent.Deleted) onBack()
        }
    }

    val reference = state.block?.reference ?: "{{block:$blockId}}"

    LexoraScreenScaffold(
        title = "Block",
        onBack = leave,
        actions = {
            IconAction(
                icon = if (state.block?.favorite == true) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = if (state.block?.favorite == true) "Remove favorite" else "Add favorite",
                onClick = viewModel::toggleFavorite,
                tint = if (state.block?.favorite == true) colors.warning else colors.mutedForeground,
            )
            Box {
                IconAction(Icons.Filled.MoreVert, "Block actions", onClick = { menuOpen = true })
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = colors.card,
                ) {
                    DropdownMenuItem(
                        text = { Text("Copy reference") },
                        leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            clipboard.setText(AnnotatedString(reference))
                            viewModel.notify("Block reference copied")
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
            state.loading -> LoadingState("Loading block…", Modifier.padding(inner))
            state.error != null -> ErrorState(
                message = state.error ?: "Could not load this block.",
                onRetry = viewModel::load,
                modifier = Modifier.padding(inner),
            )

            else -> Box(Modifier.fillMaxSize().padding(inner).imePadding()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                ) {
                    BasicTextField(
                        value = state.name,
                        onValueChange = viewModel::onNameChange,
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            color = colors.foreground,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { innerTextField ->
                            if (state.name.isEmpty()) {
                                Text(
                                    "Untitled block",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.mutedForeground.copy(alpha = 0.4f),
                                )
                            }
                            innerTextField()
                        },
                    )

                    Spacer(Modifier.height(Spacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.tags.forEach { tag ->
                            TagChip(text = tag, onRemove = { viewModel.removeTag(tag) })
                        }
                        BasicTextField(
                            value = tagInput,
                            onValueChange = { input ->
                                if (input.contains(',') || input.contains('\n')) {
                                    input.split(',', '\n').forEach { part ->
                                        if (part.isNotBlank()) viewModel.addTag(part)
                                    }
                                    tagInput = ""
                                } else {
                                    tagInput = input
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.foreground),
                            cursorBrush = SolidColor(colors.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (tagInput.isNotBlank()) viewModel.addTag(tagInput)
                                tagInput = ""
                            }),
                            modifier = Modifier.widthIn(min = 90.dp),
                            decorationBox = { inner ->
                                if (tagInput.isEmpty()) {
                                    Text(
                                        if (state.tags.isEmpty()) "Add tags…" else "+",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedForeground.copy(alpha = 0.5f),
                                    )
                                }
                                inner()
                            },
                        )
                    }

                    Spacer(Modifier.height(Spacing.md))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Reference this block from any prompt",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedForeground,
                            )
                            Text(
                                reference,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.foreground,
                            )
                        }
                        Text(
                            "Copy",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                            modifier = Modifier
                                .clickable {
                                    clipboard.setText(AnnotatedString(reference))
                                    viewModel.notify("Block reference copied")
                                }
                                .padding(horizontal = Spacing.sm, vertical = 4.dp),
                        )
                    }

                    Spacer(Modifier.height(Spacing.lg))
                    LexoraDivider()
                    Spacer(Modifier.height(Spacing.md))

                    BasicTextField(
                        value = state.content,
                        onValueChange = viewModel::onContentChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = colors.foreground,
                            fontSize = 16.sp,
                            lineHeight = 27.sp,
                        ),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp),
                        decorationBox = { inner ->
                            if (state.content.isEmpty()) {
                                Text(
                                    "Write the reusable text here…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.mutedForeground.copy(alpha = 0.45f),
                                )
                            }
                            inner()
                        },
                    )

                    Spacer(Modifier.height(Spacing.xl))
                    LexoraDivider()
                    Spacer(Modifier.height(Spacing.sm))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val status = state.saveStatus
                        val (label, color) = when (status) {
                            SaveStatus.SAVING -> "Saving…" to colors.mutedForeground
                            SaveStatus.SAVED, SaveStatus.IDLE -> "✓ Saved" to colors.success
                            SaveStatus.ERROR -> "Save failed — tap to retry" to colors.destructive
                        }
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = color,
                            modifier = Modifier.clickable(
                                enabled = status == SaveStatus.ERROR,
                                onClick = viewModel::retrySave,
                            ),
                        )
                        Spacer(Modifier.width(Spacing.md))
                        Text(
                            "${state.content.trim().let { if (it.isEmpty()) 0 else it.split(Regex("\\s+")).size }} words",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                    Spacer(Modifier.height(Spacing.xl))
                }
            }
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "Delete block?",
            message = "This permanently deletes “${state.block?.name ?: "this block"}”. Prompts that reference it will keep the reference text.",
            confirmLabel = "Delete block",
            destructive = true,
            loading = state.deleting,
            onConfirm = viewModel::delete,
            onDismiss = { showDelete = false },
        )
    }
}
