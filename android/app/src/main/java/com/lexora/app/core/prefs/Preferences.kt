package com.lexora.app.core.prefs

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode(val label: String, val description: String) {
    @SerialName("system")
    SYSTEM("System", "Follow your device"),

    @SerialName("light")
    LIGHT("Light", "Bright and airy"),

    @SerialName("dark")
    DARK("Dark", "Easy on the eyes"),
}

@Serializable
enum class Accent(val label: String, val swatch: Long) {
    @SerialName("violet")
    VIOLET("Violet", 0xFF7C5CFF),

    @SerialName("cyan")
    CYAN("Cyan", 0xFF0E8FA8),

    @SerialName("emerald")
    EMERALD("Emerald", 0xFF12A06B),

    @SerialName("amber")
    AMBER("Amber", 0xFFE08A08),

    @SerialName("rose")
    ROSE("Rose", 0xFFE0446F),
}

@Serializable
enum class EditorWidth(val label: String, val description: String) {
    @SerialName("comfortable")
    COMFORTABLE("Comfortable", "Focused column"),

    @SerialName("wide")
    WIDE("Wide", "More room"),

    @SerialName("full")
    FULL("Full", "Use all space"),
}

@Serializable
enum class LineHeight(val label: String, val multiplier: Float) {
    @SerialName("compact")
    COMPACT("Compact", 1.5f),

    @SerialName("normal")
    NORMAL("Normal", 1.7f),

    @SerialName("relaxed")
    RELAXED("Relaxed", 1.9f),
}

data class WritingLanguage(val value: String, val label: String)

val WRITING_LANGUAGES = listOf(
    WritingLanguage("en-US", "English (US)"),
    WritingLanguage("en-GB", "English (UK)"),
    WritingLanguage("de-DE", "German"),
    WritingLanguage("es-ES", "Spanish"),
    WritingLanguage("fr-FR", "French"),
    WritingLanguage("it-IT", "Italian"),
    WritingLanguage("nl-NL", "Dutch"),
    WritingLanguage("pl-PL", "Polish"),
    WritingLanguage("pt-BR", "Portuguese (Brazil)"),
)

const val EDITOR_FONT_SIZE_MIN = 14
const val EDITOR_FONT_SIZE_MAX = 24

@Serializable
data class Preferences(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val accent: Accent = Accent.VIOLET,
    val editorFontSize: Int = 16,
    val editorWidth: EditorWidth = EditorWidth.COMFORTABLE,
    val lineHeight: LineHeight = LineHeight.NORMAL,
    val reducedMotion: Boolean = false,
    val autoCheckWriting: Boolean = true,
    val writingLanguage: String = "en-US",
    val spellcheck: Boolean = true,
) {
    fun normalized(): Preferences {
        val clamped = editorFontSize.coerceIn(EDITOR_FONT_SIZE_MIN, EDITOR_FONT_SIZE_MAX)
        val language = writingLanguage.trim().ifEmpty { "en-US" }
        return copy(editorFontSize = clamped, writingLanguage = language)
    }

    companion object {
        val DEFAULT = Preferences()
    }
}
