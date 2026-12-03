package com.lexora.app.core.util

/** Mirrors `src/lib/template-parser.ts`. */
object TemplateParser {
    private val variableRegex = Regex("\\{\\{\\s*([a-zA-Z_][a-zA-Z0-9_-]*)\\s*}}")
    private val blockRefRegex = Regex("\\{\\{\\s*block:([a-zA-Z0-9_]+)\\s*}}")

    data class VariableMatch(val raw: String, val name: String, val offset: Int, val length: Int)
    data class BlockMatch(val raw: String, val blockId: String, val offset: Int, val length: Int)

    fun parseVariables(text: String): List<VariableMatch> =
        variableRegex.findAll(text).map { match ->
            VariableMatch(
                raw = match.value,
                name = match.groupValues[1],
                offset = match.range.first,
                length = match.value.length,
            )
        }.filterNot { blockRefRegex.matches(it.raw) }.toList()

    fun parseBlockReferences(text: String): List<BlockMatch> =
        blockRefRegex.findAll(text).map { match ->
            BlockMatch(
                raw = match.value,
                blockId = match.groupValues[1],
                offset = match.range.first,
                length = match.value.length,
            )
        }.toList()

    fun detectVariables(text: String): List<String> =
        parseVariables(text).map { it.name }.distinct().sorted()

    fun extractBlockIds(text: String): List<String> =
        parseBlockReferences(text).map { it.blockId }.distinct()
}
