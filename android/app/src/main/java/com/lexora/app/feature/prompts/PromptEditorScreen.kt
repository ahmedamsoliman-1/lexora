package com.lexora.app.feature.prompts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lexora.app.core.designsystem.LocalLexoraColors
import com.lexora.app.core.designsystem.Spacing
import com.lexora.app.core.model.WritingIssue
import com.lexora.app.core.prefs.EditorWidth
import com.lexora.app.core.ui.ConfirmDialog
import com.lexora.app.core.ui.ErrorState
import com.lexora.app.core.ui.IconAction
import com.lexora.app.core.ui.LexoraDivider
import com.lexora.app.core.ui.LexoraScreenScaffold
import com.lexora.app.core.ui.LexoraTextField
import com.lexora.app.core.ui.LoadingState
import com.lexora.app.core.ui.PrimaryButton
import com.lexora.app.core.ui.SecondaryButton
import com.lexora.app.core.ui.TagChip
import com.lexora.app.core.util.PromptTypes
import com.lexora.app.feature.writing.WritingHighlight

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PromptEditorScreen(
    promptId: String,
    onBack: () -> Unit,
    viewModel: PromptEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalLexoraColors.current
    val clipboard = LocalClipboardManager.current
    var menuOpen by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showIssues by remember { mutableStateOf(false) }
    var tagInput by rememberSaveable { mutableStateOf("") }

    val leave = { viewModel.flush(onBack) }

    BackHandler { leave() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is PromptEditorEvent.Deleted) onBack()
        }
    }

    LexoraScreenScaffold(
        title = PromptTypes.label(state.prompt?.type ?: "prompt"),
        onBack = leave,
        actions = {
            IconAction(
                icon = Icons.Filled.ContentCopy,
                contentDescription = "Copy prompt",
                onClick = {
                    clipboard.setText(AnnotatedString(state.content))
                    viewModel.notify("Prompt copied")
                },
            )
            IconAction(
                icon = if (state.prompt?.favorite == true) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = if (state.prompt?.favorite == true) "Remove favorite" else "Add favorite",
                onClick = viewModel::toggleFavorite,
                tint = if (state.prompt?.favorite == true) colors.warning else colors.mutedForeground,
            )
            Box {
                IconAction(Icons.Filled.MoreVert, "More actions", onClick = { menuOpen = true })
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = colors.card,
                ) {
                    DropdownMenuItem(
                        text = { Text("Use prompt") },
                        leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            viewModel.openResolve()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (state.prompt?.archived == true) "Restore" else "Archive") },
                        leadingIcon = {
                            Icon(
                                if (state.prompt?.archived == true) Icons.Filled.Unarchive else Icons.Filled.Archive,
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
            state.loading -> LoadingState("Loading prompt…", Modifier.padding(inner))
            state.error != null -> ErrorState(
                message = state.error ?: "Could not load this prompt.",
                onRetry = viewModel::load,
                modifier = Modifier.padding(inner),
            )

            else -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .imePadding(),
            ) {
                val widthModifier = when (state.editorWidth) {
                    EditorWidth.COMFORTABLE -> Modifier.widthIn(max = 760.dp)
                    EditorWidth.WIDE -> Modifier.widthIn(max = 1000.dp)
                    EditorWidth.FULL -> Modifier
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .then(widthModifier)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                ) {
                    if (state.prompt?.archived == true) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.warning.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "This prompt is archived. Restore it from the menu to bring it back into your lists.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.warning,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::toggleArchived) { Text("Restore") }
                        }
                        Spacer(Modifier.height(Spacing.md))
                    }

                    BasicTextField(
                        value = state.title,
                        onValueChange = viewModel::onTitleChange,
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            color = colors.foreground,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { innerTextField ->
                            if (state.title.isEmpty()) {
                                Text(
                                    "Untitled prompt",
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
                        itemVerticalAlignment = Alignment.CenterVertically,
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

                    Spacer(Modifier.height(Spacing.lg))
                    LexoraDivider()
                    Spacer(Modifier.height(Spacing.md))

                    BasicTextField(
                        value = state.content,
                        onValueChange = viewModel::onContentChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = colors.foreground,
                            fontSize = state.editorFontSize.sp,
                            lineHeight = (state.editorFontSize * state.lineHeight.multiplier).sp,
                        ),
                        cursorBrush = SolidColor(colors.primary),
                        visualTransformation = remember(state.issues, colors.warning) {
                            WritingHighlight(state.issues, colors.warning)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 320.dp),
                        decorationBox = { inner ->
                            if (state.content.isEmpty()) {
                                Text(
                                    "Start writing. Use {{variables}} for placeholders and {{block:id}} to reuse a block.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.mutedForeground.copy(alpha = 0.45f),
                                    fontSize = state.editorFontSize.sp,
                                    lineHeight = (state.editorFontSize * state.lineHeight.multiplier).sp,
                                )
                            }
                            inner()
                        },
                    )

                    Spacer(Modifier.height(Spacing.xl))
                    LexoraDivider()
                    Spacer(Modifier.height(Spacing.sm))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        SaveStatus(
                            status = state.saveStatus,
                            onRetry = viewModel::retrySave,
                        )
                        WritingStatus(
                            status = state.writingStatus,
                            issueCount = state.issues.size,
                            onClick = {
                                if (state.writingStatus == WritingStatus.UNAVAILABLE) {
                                    viewModel.recheckWriting()
                                } else {
                                    showIssues = true
                                }
                            },
                        )
                        Text(
                            "${state.dirtyWordCount} words",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            PromptTypes.label(state.prompt?.type ?: "prompt"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                        )
                    }
                    Spacer(Modifier.height(Spacing.xl))
                }
            }
        }
    }

    if (showIssues) {
        ModalBottomSheet(
            onDismissRequest = { showIssues = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.card,
        ) {
            WritingIssuesSheet(
                status = state.writingStatus,
                issues = state.issues,
                onApply = viewModel::applyIssue,
                onIgnore = viewModel::ignoreIssue,
                onIgnoreAll = viewModel::ignoreAllIssues,
                onRecheck = viewModel::recheckWriting,
            )
        }
    }

    if (state.resolveOpen) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closeResolve,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.card,
        ) {
            ResolveSheet(
                state = state,
                onVariableChange = viewModel::setVariable,
                onRetry = viewModel::openResolve,
                onCopyOriginal = {
                    clipboard.setText(AnnotatedString(state.content))
                    viewModel.notify("Original prompt copied")
                },
                onCopyResolved = {
                    clipboard.setText(AnnotatedString(state.resolvedPreview.ifBlank { state.content }))
                    viewModel.notify("Resolved prompt copied")
                },
            )
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "Delete prompt?",
            message = "This permanently deletes “${state.prompt?.title ?: "this prompt"}”. This action cannot be undone.",
            confirmLabel = "Delete prompt",
            destructive = true,
            loading = state.deleting,
            onConfirm = viewModel::delete,
            onDismiss = { showDelete = false },
        )
    }
}

@Composable
private fun SaveStatus(status: SaveStatus, onRetry: () -> Unit) {
    val colors = LocalLexoraColors.current
    val (label, color) = when (status) {
        SaveStatus.SAVING -> "Saving…" to colors.mutedForeground
        SaveStatus.SAVED, SaveStatus.IDLE -> "✓ Saved" to colors.success
        SaveStatus.ERROR -> "Save failed — tap to retry" to colors.destructive
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier.clickable(enabled = status == SaveStatus.ERROR, onClick = onRetry),
    )
}

@Composable
private fun WritingStatus(
    status: WritingStatus,
    issueCount: Int,
    onClick: () -> Unit,
) {
    val colors = LocalLexoraColors.current
    val (label, color) = when (status) {
        WritingStatus.CHECKING -> "Checking…" to colors.mutedForeground
        WritingStatus.ISSUES -> "$issueCount writing issue${if (issueCount == 1) "" else "s"} — review" to colors.warning
        WritingStatus.CLEAN -> "No writing issues" to colors.success
        WritingStatus.UNAVAILABLE -> "Assistance unavailable — retry" to colors.mutedForeground
        WritingStatus.DISABLED -> "Assistance off" to colors.mutedForeground
        WritingStatus.IDLE -> "" to colors.mutedForeground
    }
    if (label.isNotEmpty()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.clickable(
                enabled = status == WritingStatus.ISSUES || status == WritingStatus.UNAVAILABLE,
                onClick = onClick,
            ),
        )
    }
}

@Composable
private fun WritingIssuesSheet(
    status: WritingStatus,
    issues: List<WritingIssue>,
    onApply: (WritingIssue, String) -> Unit,
    onIgnore: (String) -> Unit,
    onIgnoreAll: () -> Unit,
    onRecheck: () -> Unit,
) {
    val colors = LocalLexoraColors.current
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Writing issues", style = MaterialTheme.typography.titleLarge, color = colors.foreground)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onRecheck) { Text("Recheck") }
        }
        when (status) {
            WritingStatus.UNAVAILABLE -> Column(Modifier.padding(vertical = Spacing.lg)) {
                Text(
                    "Writing assistance is temporarily unavailable. Editing and saving still work.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                )
                Spacer(Modifier.height(Spacing.md))
                SecondaryButton("Retry", onRecheck)
            }

            else -> if (issues.isEmpty()) {
                Text(
                    "No issues right now. Keep writing — checks run as you type.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                    modifier = Modifier.padding(vertical = Spacing.xl),
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    items(issues, key = { it.id }) { issue ->
                        IssueCard(
                            issue = issue,
                            onApply = onApply,
                            onIgnore = onIgnore,
                        )
                    }
                    item {
                        Row(Modifier.fillMaxWidth().padding(vertical = Spacing.sm), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onIgnoreAll) { Text("Ignore all") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(Spacing.md))
    }
}

@Composable
private fun IssueCard(
    issue: WritingIssue,
    onApply: (WritingIssue, String) -> Unit,
    onIgnore: (String) -> Unit,
) {
    val colors = LocalLexoraColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(colors.surface.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(Spacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                issue.category.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.warning,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { onIgnore(issue.id) }) { Text("Ignore") }
        }
        Text(issue.message, style = MaterialTheme.typography.bodyMedium, color = colors.foreground)
        if (issue.replacements.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                issue.replacements.take(3).forEach { replacement ->
                    Text(
                        replacement,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .background(colors.accent, RoundedCornerShape(8.dp))
                            .clickable { onApply(issue, replacement) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ResolveSheet(
    state: PromptEditorViewModel.UiState,
    onVariableChange: (String, String) -> Unit,
    onRetry: () -> Unit,
    onCopyOriginal: () -> Unit,
    onCopyResolved: () -> Unit,
) {
    val colors = LocalLexoraColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
    ) {
        Text("Use prompt", style = MaterialTheme.typography.titleLarge, color = colors.foreground)
        Text(
            "Resolve block references and template variables, then copy the final prompt.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedForeground,
        )
        Spacer(Modifier.height(Spacing.md))

        when {
            state.resolving && state.resolved == null -> LoadingState("Resolving prompt…")
            state.resolveError != null && state.resolved == null -> ErrorState(
                message = state.resolveError ?: "Could not resolve this prompt.",
                onRetry = onRetry,
            )

            else -> state.resolved?.let { resolved ->
                if (resolved.missingBlockIds.isNotEmpty()) {
                    Text(
                        "Missing blocks: ${resolved.missingBlockIds.joinToString { "{{block:$it}}" }}" +
                            ". These references stay in the output.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning,
                    )
                    Spacer(Modifier.height(Spacing.sm))
                }
                resolved.detectedVariables.forEach { variable ->
                    LexoraTextField(
                        value = state.variables[variable.name] ?: "",
                        onValueChange = { onVariableChange(variable.name, it) },
                        label = variable.name,
                        placeholder = "Value for ${variable.name}",
                    )
                    Spacer(Modifier.height(Spacing.sm))
                }
                if (resolved.missingVariables.isNotEmpty()) {
                    Text(
                        "Still empty: ${resolved.missingVariables.joinToString()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedForeground,
                    )
                    Spacer(Modifier.height(Spacing.sm))
                }
                Text("Resolved preview", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = colors.surface.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 260.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = state.resolvedPreview.ifBlank { resolved.content },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.foreground,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(Spacing.md),
                        )
                    }
                }
                if (state.resolving) {
                    Spacer(Modifier.height(4.dp))
                    Text("Updating…", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                }
                Spacer(Modifier.height(Spacing.md))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SecondaryButton("Copy original", onCopyOriginal, modifier = Modifier.weight(1f))
                    PrimaryButton("Copy resolved", onCopyResolved, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(Spacing.md))
    }
}
