package com.lexora.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lexora.app.core.designsystem.LocalLexoraColors
import com.lexora.app.core.designsystem.Spacing
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.prefs.Preferences
import com.lexora.app.core.prefs.ThemeMode

private data class PaletteItem(
    val id: String,
    val group: String,
    val label: String,
    val description: String,
    val icon: ImageVector,
    val action: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteSheet(
    open: Boolean,
    onDismiss: () -> Unit,
    projects: List<Project>,
    prompts: List<Prompt>,
    preferences: Preferences,
    onCycleTheme: () -> Unit,
    onNavigate: (String) -> Unit,
    onNewPrompt: () -> Unit,
    onNewProject: () -> Unit,
    onNewBlock: () -> Unit,
) {
    if (!open) return
    val colors = LocalLexoraColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val items = remember(query, projects, prompts, preferences) {
        val actions = listOf(
            PaletteItem("new-prompt", "Actions", "New prompt", "Start writing something reusable", Icons.Filled.Add) {
                onNewPrompt()
            },
            PaletteItem("new-project", "Actions", "New project", "Group prompts by context", Icons.Filled.Folder) {
                onNewProject()
            },
            PaletteItem("new-block", "Actions", "New block", "Save reusable text for any prompt", Icons.Filled.Layers) {
                onNewBlock()
            },
            PaletteItem("theme", "Actions", "Cycle theme", "Light, dark, and system", Icons.Filled.DarkMode) {
                onCycleTheme()
            },
        )
        val navigation = listOf(
            PaletteItem("nav-home", "Navigate", "Home", "Dashboard", Icons.Filled.Home) { onNavigate("home") },
            PaletteItem("nav-projects", "Navigate", "Projects", "All projects", Icons.Filled.Folder) { onNavigate("projects") },
            PaletteItem("nav-prompts", "Navigate", "All prompts", "Every prompt", Icons.Filled.Layers) { onNavigate("prompts") },
            PaletteItem("nav-blocks", "Navigate", "Blocks", "Reusable blocks", Icons.Filled.GridView) { onNavigate("blocks") },
            PaletteItem("nav-favorites", "Navigate", "Favorites", "Starred prompts and blocks", Icons.Filled.Star) { onNavigate("favorites") },
            PaletteItem("nav-settings", "Navigate", "Settings", "Appearance, editor, data", Icons.Filled.Settings) { onNavigate("settings") },
        )
        val projectItems = projects.map { project ->
            PaletteItem(project.id, "Projects", project.name, if (project.archived) "Archived project" else "Open project", Icons.Filled.Folder) {
                onNavigate("project/${project.id}")
            }
        }
        val promptItems = prompts.map { prompt ->
            PaletteItem(prompt.id, "Prompts", prompt.title, "${prompt.type} · open prompt", Icons.Filled.Layers) {
                onNavigate("prompt/${prompt.id}")
            }
        }
        val all = actions + navigation + projectItems + promptItems
        val term = query.trim().lowercase()
        if (term.isEmpty()) all else all.filter {
            "${it.label} ${it.description}".lowercase().contains(term)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.foreground,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.sm))
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.foreground),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.primary),
                    modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                "Search pages, projects, prompts…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.mutedForeground.copy(alpha = 0.7f),
                            )
                        }
                        inner()
                    },
                )
            }
            HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
            Spacer(Modifier.height(Spacing.sm))
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                val grouped = items.groupBy { it.group }
                grouped.forEach { (group, groupItems) ->
                    item(key = "header-$group") {
                        Text(
                            text = group.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 6.dp),
                        )
                    }
                    items(groupItems, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    item.action()
                                    onDismiss()
                                }
                                .background(
                                    if (query.isNotEmpty()) colors.surface.copy(alpha = 0.4f) else androidx.compose.ui.graphics.Color.Transparent,
                                    RoundedCornerShape(10.dp),
                                )
                                .padding(horizontal = Spacing.sm, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(item.icon, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(Spacing.md))
                            Column(Modifier.weight(1f)) {
                                Text(item.label, style = MaterialTheme.typography.bodyMedium, color = colors.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    item(key = "space-$group") { Spacer(Modifier.height(4.dp)) }
                }
                if (items.isEmpty()) {
                    item {
                        Text(
                            "No results. Try a different word.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(Spacing.xl),
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.sm))
        }
    }
}
