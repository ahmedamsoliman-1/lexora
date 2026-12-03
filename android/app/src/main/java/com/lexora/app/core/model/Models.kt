package com.lexora.app.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthUser(
    val uid: String,
    val email: String? = null,
    val displayName: String? = null,
    val photoURL: String? = null,
) {
    val initials: String
        get() = (displayName ?: email ?: "?")
            .split(Regex("[\\s@.]+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
}

@Serializable
data class Project(
    val id: String,
    val userId: String = "",
    val name: String,
    val description: String? = null,
    val icon: String? = null,
    val color: String? = null,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class Prompt(
    val id: String,
    val userId: String = "",
    val projectId: String = "",
    val title: String,
    val description: String? = null,
    val content: String = "",
    val type: String = "prompt",
    val tags: List<String> = emptyList(),
    val favorite: Boolean = false,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val createdAt: String = "",
    val updatedAt: String = "",
) {
    val wordCount: Int
        get() {
            val trimmed = content.trim()
            return if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
        }
}

@Serializable
data class Block(
    val id: String,
    val userId: String = "",
    val name: String,
    val description: String? = null,
    val content: String = "",
    val tags: List<String> = emptyList(),
    val favorite: Boolean = false,
    val createdAt: String = "",
    val updatedAt: String = "",
) {
    val reference: String get() = "{{block:$id}}"
    val wordCount: Int
        get() {
            val trimmed = content.trim()
            return if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
        }
}

@Serializable
data class SessionResponse(
    val authenticated: Boolean,
    val user: AuthUser? = null,
)

@Serializable
data class SessionRequest(val idToken: String)

@Serializable
data class ProjectsResponse(val projects: List<Project> = emptyList())

@Serializable
data class PromptsResponse(val prompts: List<Prompt> = emptyList())

@Serializable
data class BlocksResponse(val blocks: List<Block> = emptyList())

@Serializable
data class ProjectResponse(val project: Project)

@Serializable
data class PromptResponse(val prompt: Prompt)

@Serializable
data class BlockResponse(val block: Block)

@Serializable
data class DeletedResponse(val deleted: Boolean = false)

@Serializable
data class PreferencesResponse(val preferences: com.lexora.app.core.prefs.Preferences)

@Serializable
data class ApiErrorPayload(
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class DetectedVariable(
    val name: String,
    val defaultValue: String? = null,
)

@Serializable
data class ResolvedPrompt(
    val content: String,
    val detectedVariables: List<DetectedVariable> = emptyList(),
    val missingBlockIds: List<String> = emptyList(),
    val missingVariables: List<String> = emptyList(),
)

@Serializable
data class WritingIssue(
    val id: String,
    val message: String,
    val shortMessage: String? = null,
    val offset: Int,
    val length: Int,
    val category: String = "other",
    val replacements: List<String> = emptyList(),
    val ruleId: String? = null,
)

@Serializable
data class WritingCheckResult(
    val language: String = "auto",
    val issues: List<WritingIssue> = emptyList(),
)

@Serializable
data class WritingCheckRequest(
    val text: String,
    val language: String,
)

@Serializable
data class CreateProjectRequest(
    val name: String,
    val description: String? = null,
)

@Serializable
data class UpdateProjectRequest(
    val name: String? = null,
    val description: String? = null,
    val pinned: Boolean? = null,
    val archived: Boolean? = null,
)

@Serializable
data class CreatePromptRequest(
    val projectId: String,
    val title: String,
    val content: String = "",
    val type: String = "prompt",
    val tags: List<String> = emptyList(),
)

@Serializable
data class UpdatePromptRequest(
    val title: String? = null,
    val description: String? = null,
    val content: String? = null,
    val type: String? = null,
    val tags: List<String>? = null,
    val favorite: Boolean? = null,
    val pinned: Boolean? = null,
    val archived: Boolean? = null,
    val projectId: String? = null,
)

@Serializable
data class CreateBlockRequest(
    val name: String,
    val content: String = "",
    val tags: List<String> = emptyList(),
)

@Serializable
data class UpdateBlockRequest(
    val name: String? = null,
    val description: String? = null,
    val content: String? = null,
    val tags: List<String>? = null,
    val favorite: Boolean? = null,
)

@Serializable
data class ResolvePromptRequest(
    val variables: Map<String, String> = emptyMap(),
)

@Serializable
data class WritingIssueCategory(
    @SerialName("spelling") val spelling: String = "spelling",
)
