package com.lexora.app.core.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Time {
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy").withZone(ZoneId.systemDefault())

    /**
     * The BFF pagination cursor is an exclusive millisecond timestamp scored at
     * creation time, so "load more" passes the last item's createdAt.
     */
    fun cursorFor(iso: String, fallback: Long = System.currentTimeMillis()): Long =
        runCatching { Instant.parse(iso).toEpochMilli() }.getOrDefault(fallback)

    fun formatDate(iso: String): String =
        runCatching { dateFormatter.format(Instant.parse(iso)) }.getOrDefault("")

    fun greeting(hour: Int = java.time.LocalTime.now().hour): String = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
}

object PromptTypes {
    private val labels = mapOf(
        "prompt" to "Prompt",
        "system-prompt" to "System prompt",
        "agent-prompt" to "Agent prompt",
        "template" to "Template",
        "paragraph" to "Paragraph",
        "snippet" to "Snippet",
        "instruction" to "Instruction",
        "note" to "Note",
    )

    fun label(type: String): String = labels[type] ?: type.replace('-', ' ').replaceFirstChar { it.uppercase() }

    val all: List<Pair<String, String>> = labels.entries.map { it.key to it.value }
}
