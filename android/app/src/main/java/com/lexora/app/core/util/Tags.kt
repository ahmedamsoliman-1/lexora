package com.lexora.app.core.util

/** Mirrors `src/lib/tags.ts`. */
object Tags {
    fun normalizeTag(tag: String): String? {
        val normalized = tag.trim().lowercase().trimStart('#').trim()
        return normalized.ifEmpty { null }
    }

    fun normalizeTags(tags: List<String>): List<String> =
        tags.mapNotNull { normalizeTag(it) }.distinct().sorted()

    fun addTag(existing: List<String>, raw: String): List<String> =
        normalizeTags(existing + raw)
}
