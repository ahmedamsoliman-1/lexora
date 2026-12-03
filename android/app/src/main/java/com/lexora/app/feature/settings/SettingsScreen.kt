package com.lexora.app.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lexora.app.BuildConfig
import com.lexora.app.core.designsystem.LocalLexoraColors
import com.lexora.app.core.designsystem.Spacing
import com.lexora.app.core.model.AuthUser
import com.lexora.app.core.prefs.Accent
import com.lexora.app.core.prefs.EDITOR_FONT_SIZE_MAX
import com.lexora.app.core.prefs.EDITOR_FONT_SIZE_MIN
import com.lexora.app.core.prefs.EditorWidth
import com.lexora.app.core.prefs.LineHeight
import com.lexora.app.core.prefs.Preferences
import com.lexora.app.core.prefs.ThemeMode
import com.lexora.app.core.prefs.WRITING_LANGUAGES
import com.lexora.app.core.ui.ConfirmDialog
import com.lexora.app.core.ui.IconAction
import com.lexora.app.core.ui.KeyValueRow
import com.lexora.app.core.ui.LexoraDivider
import com.lexora.app.core.ui.LexoraDropdown
import com.lexora.app.core.ui.LexoraScreenScaffold
import com.lexora.app.core.ui.PrimaryButton
import com.lexora.app.core.ui.SecondaryButton
import com.lexora.app.core.ui.SectionCard
import com.lexora.app.core.ui.SegmentedControl
import com.lexora.app.core.ui.SurfacePill
import com.lexora.app.navigation.SyncStatus
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    user: AuthUser,
    preferences: Preferences,
    syncStatus: SyncStatus,
    onUpdatePreferences: ((Preferences) -> Preferences) -> Unit,
    onResetPreferences: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = LocalLexoraColors.current
    val context = LocalContext.current
    var pendingExport by remember { mutableStateOf<ByteArray?>(null) }
    var showReset by remember { mutableStateOf(false) }
    var showSignOut by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val bytes = pendingExport
        pendingExport = null
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("No output stream")
            }.onSuccess {
                viewModel.notify("Workspace exported")
            }.onFailure {
                viewModel.notify("Could not write the export file.")
            }
        }
    }

    fun startExport() {
        viewModel.export { bytes ->
            pendingExport = bytes
            exportLauncher.launch("lexora-export-${LocalDate.now()}.json")
        }
    }

    fun openDownload() {
        val base = BuildConfig.API_BASE_URL
        if (base.isBlank()) {
            viewModel.notify("This build has no download server configured.")
            return
        }
        val url = base.trimEnd('/') + "/api/android/latest.apk"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            viewModel.notify("No browser is available to open the download.")
        }
    }

    LexoraScreenScaffold(
        title = "Settings",
        onBack = onBack,
        actions = {
            IconAction(Icons.Filled.Refresh, "Reset preferences", onClick = { showReset = true })
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Tune how Lexora looks and writes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                    modifier = Modifier.weight(1f),
                )
                SyncPill(syncStatus)
            }

            SectionCard(
                title = "Account",
                description = "Your identity and session.",
                icon = Icons.Filled.Person,
            ) {
                KeyValueRow("Display name", user.displayName ?: "Not set")
                KeyValueRow("Email", user.email ?: "—")
                KeyValueRow("User ID", user.uid.ifBlank { "—" })
                Spacer(Modifier.height(Spacing.sm))
                SecondaryButton("Sign out", onClick = { showSignOut = true })
            }

            SectionCard(
                title = "Appearance",
                description = "Theme, accent color, and motion.",
                icon = Icons.Filled.Palette,
            ) {
                Text("Theme", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Text(
                    "Choose a light, dark, or system-matched interface.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                Spacer(Modifier.height(Spacing.sm))
                SegmentedControl(
                    options = ThemeMode.entries.map { it to it.label },
                    selected = preferences.theme,
                    onSelected = { mode -> onUpdatePreferences { it.copy(theme = mode) } },
                )
                Spacer(Modifier.height(Spacing.lg))

                Text("Accent", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Text(
                    "Tints buttons, highlights, focus rings, and the ambient background.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Accent.entries.forEach { accent ->
                        val selected = preferences.accent == accent
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(accent.swatch), CircleShape)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) colors.foreground else colors.border,
                                    shape = CircleShape,
                                )
                                .clickable { onUpdatePreferences { it.copy(accent = accent) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = accent.label, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(Spacing.lg))
                SettingSwitch(
                    title = "Reduce motion",
                    description = "Minimize animations and transitions.",
                    checked = preferences.reducedMotion,
                    onCheckedChange = { checked -> onUpdatePreferences { prefs -> prefs.copy(reducedMotion = checked) } },
                )
            }

            SectionCard(
                title = "Editor",
                description = "Typography and layout for the writing surface.",
                icon = Icons.Filled.TextFields,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Font size", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                        Text(
                            "Applies to prompt and block editors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                    IconButton(
                        onClick = {
                            onUpdatePreferences { it.copy(editorFontSize = (it.editorFontSize - 1).coerceAtLeast(EDITOR_FONT_SIZE_MIN)) }
                        },
                        enabled = preferences.editorFontSize > EDITOR_FONT_SIZE_MIN,
                    ) {
                        Text("−", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "${preferences.editorFontSize}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.foreground,
                    )
                    IconButton(
                        onClick = {
                            onUpdatePreferences { it.copy(editorFontSize = (it.editorFontSize + 1).coerceAtMost(EDITOR_FONT_SIZE_MAX)) }
                        },
                        enabled = preferences.editorFontSize < EDITOR_FONT_SIZE_MAX,
                    ) {
                        Text("+", style = MaterialTheme.typography.titleLarge)
                    }
                }
                Slider(
                    value = preferences.editorFontSize.toFloat(),
                    onValueChange = { value ->
                        onUpdatePreferences { it.copy(editorFontSize = value.roundToInt()) }
                    },
                    valueRange = EDITOR_FONT_SIZE_MIN.toFloat()..EDITOR_FONT_SIZE_MAX.toFloat(),
                    steps = EDITOR_FONT_SIZE_MAX - EDITOR_FONT_SIZE_MIN - 1,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary,
                        inactiveTrackColor = colors.muted,
                    ),
                )
                Spacer(Modifier.height(Spacing.sm))

                Text("Editor width", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Spacer(Modifier.height(6.dp))
                SegmentedControl(
                    options = EditorWidth.entries.map { it to it.label },
                    selected = preferences.editorWidth,
                    onSelected = { width -> onUpdatePreferences { it.copy(editorWidth = width) } },
                )
                Spacer(Modifier.height(Spacing.lg))

                Text("Line height", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Spacer(Modifier.height(6.dp))
                SegmentedControl(
                    options = LineHeight.entries.map { it to it.label },
                    selected = preferences.lineHeight,
                    onSelected = { height -> onUpdatePreferences { it.copy(lineHeight = height) } },
                )
                Spacer(Modifier.height(Spacing.lg))

                SettingSwitch(
                    title = "Spellcheck",
                    description = "Use the keyboard's native spellchecker alongside writing assistance.",
                    checked = preferences.spellcheck,
                    onCheckedChange = { checked -> onUpdatePreferences { prefs -> prefs.copy(spellcheck = checked) } },
                )
                Spacer(Modifier.height(Spacing.lg))
                Text("Live preview", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Write once. Improve it. Reuse everywhere. Lexora keeps every prompt, paragraph, and instruction close at hand.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = preferences.editorFontSize.sp,
                        lineHeight = (preferences.editorFontSize * preferences.lineHeight.multiplier).sp,
                    ),
                    color = colors.foreground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface.copy(alpha = 0.55f), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .padding(Spacing.md),
                )
            }

            SectionCard(
                title = "Writing",
                description = "Language and automatic checking.",
                icon = Icons.Filled.TextFields,
            ) {
                SettingSwitch(
                    title = "Check while typing",
                    description = "Run spelling and grammar checks in the background.",
                    checked = preferences.autoCheckWriting,
                    onCheckedChange = { checked -> onUpdatePreferences { prefs -> prefs.copy(autoCheckWriting = checked) } },
                )
                Spacer(Modifier.height(Spacing.md))
                LexoraDropdown(
                    label = "Writing language",
                    options = WRITING_LANGUAGES.map { it.value to it.label },
                    selected = preferences.writingLanguage,
                    onSelected = { language -> onUpdatePreferences { it.copy(writingLanguage = language) } },
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    "Writing assistance needs a configured provider. Without one, editing and saving still work and the editor reports assistance as unavailable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }

            SectionCard(
                title = "Data",
                description = "Own your words. Export or reset at any time.",
                icon = Icons.Filled.Storage,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Export workspace", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                        Text(
                            "Download every project, prompt, and block as JSON.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                    SecondaryButton(
                        text = if (viewModel.exporting) "Exporting…" else "Export",
                        onClick = ::startExport,
                        enabled = !viewModel.exporting,
                    )
                }
                Spacer(Modifier.height(Spacing.md))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Reset preferences", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                        Text(
                            "Restore the default theme, accent, and editor settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedForeground,
                        )
                    }
                    SecondaryButton("Reset", onClick = { showReset = true })
                }
            }

            SectionCard(
                title = "About",
                description = "Lexora ${BuildConfig.APP_VERSION}",
                icon = Icons.Filled.Info,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SurfacePill("Kotlin")
                    SurfacePill("Compose")
                    SurfacePill("Material 3")
                }
                Spacer(Modifier.height(Spacing.md))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Keyboard, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Spacing.sm))
                    Text("Quick switch", style = MaterialTheme.typography.bodyMedium, color = colors.foreground)
                    Spacer(Modifier.weight(1f))
                    Text("Search icon / drawer", style = MaterialTheme.typography.labelSmall, color = colors.mutedForeground)
                }
                Spacer(Modifier.height(Spacing.md))
                LexoraDivider()
                Spacer(Modifier.height(Spacing.md))
                Text("Android app", style = MaterialTheme.typography.titleSmall, color = colors.foreground)
                Text(
                    "Current build ${BuildConfig.APP_VERSION}. Download the latest signed APK from the website.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
                Spacer(Modifier.height(Spacing.sm))
                PrimaryButton(
                    text = "Download for Android",
                    onClick = ::openDownload,
                    icon = Icons.Filled.Download,
                    enabled = BuildConfig.API_BASE_URL.isNotBlank(),
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    "The APK is served by Lexora with a published SHA-256. Keep your data backed up with JSON export.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedForeground,
                )
            }

            Spacer(Modifier.height(Spacing.xl))
        }
    }

    if (showReset) {
        ConfirmDialog(
            title = "Reset preferences?",
            message = "Theme, accent, editor typography, and writing settings return to their defaults. Your prompts and blocks are not affected.",
            confirmLabel = "Reset preferences",
            onConfirm = {
                onResetPreferences()
                showReset = false
            },
            onDismiss = { showReset = false },
        )
    }

    if (showSignOut) {
        ConfirmDialog(
            title = "Sign out?",
            message = "Your work is saved. You'll need to sign in again to reopen this workspace.",
            confirmLabel = "Sign out",
            destructive = true,
            onConfirm = {
                showSignOut = false
                onSignOut()
            },
            onDismiss = { showSignOut = false },
        )
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalLexoraColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.foreground)
            Text(description, style = MaterialTheme.typography.bodySmall, color = colors.mutedForeground)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.primaryForeground,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.mutedForeground,
                uncheckedTrackColor = colors.muted,
            ),
        )
    }
}

@Composable
private fun SyncPill(status: SyncStatus) {
    val colors = LocalLexoraColors.current
    val (label, dot) = when (status) {
        SyncStatus.IDLE -> "Saved on this device" to colors.mutedForeground
        SyncStatus.SYNCING -> "Syncing…" to colors.primary
        SyncStatus.SYNCED -> "Synced to account" to colors.success
        SyncStatus.OFFLINE -> "Saved on this device" to colors.warning
    }
    Row(
        modifier = Modifier
            .background(colors.surface.copy(alpha = 0.7f), androidx.compose.foundation.shape.RoundedCornerShape(50))
            .border(1.dp, colors.border, androidx.compose.foundation.shape.RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(dot, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = dot, fontWeight = FontWeight.Medium)
    }
}
