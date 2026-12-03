package com.lexora.app.core.repository

import com.lexora.app.core.model.Block
import com.lexora.app.core.model.CreateBlockRequest
import com.lexora.app.core.model.CreateProjectRequest
import com.lexora.app.core.model.CreatePromptRequest
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.model.ResolvePromptRequest
import com.lexora.app.core.model.ResolvedPrompt
import com.lexora.app.core.model.UpdateBlockRequest
import com.lexora.app.core.model.UpdateProjectRequest
import com.lexora.app.core.model.UpdatePromptRequest
import com.lexora.app.core.model.WritingCheckRequest
import com.lexora.app.core.model.WritingCheckResult
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.network.LexoraApi
import com.lexora.app.core.network.safeApiCall
import com.lexora.app.core.network.toFailure
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class WorkspaceRepository @Inject constructor(
    private val api: LexoraApi,
) {
    suspend fun listProjects(
        includeArchived: Boolean = false,
        limit: Int = 50,
        cursor: Long? = null,
    ): ApiResult<List<Project>> = when (
        val result = safeApiCall {
            api.listProjects(
                archived = if (includeArchived) "true" else null,
                limit = limit,
                cursor = cursor,
            )
        }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.projects)
        is ApiResult.Failure -> result
    }

    suspend fun getProject(id: String): ApiResult<Project> = when (
        val result = safeApiCall { api.getProject(id) }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.project)
        is ApiResult.Failure -> result
    }

    suspend fun createProject(name: String, description: String?): ApiResult<Project> = when (
        val result = safeApiCall {
            api.createProject(CreateProjectRequest(name = name.trim(), description = description?.trim()?.ifBlank { null }))
        }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.project)
        is ApiResult.Failure -> result
    }

    suspend fun updateProject(id: String, body: UpdateProjectRequest): ApiResult<Project> = when (
        val result = safeApiCall { api.updateProject(id, body) }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.project)
        is ApiResult.Failure -> result
    }

    suspend fun deleteProject(id: String): ApiResult<Unit> = when (
        val result = safeApiCall { api.deleteProject(id) }
    ) {
        is ApiResult.Success -> ApiResult.Success(Unit)
        is ApiResult.Failure -> result
    }

    suspend fun listPrompts(
        projectId: String? = null,
        favorite: Boolean? = null,
        includeArchived: Boolean = false,
        limit: Int = 50,
        cursor: Long? = null,
    ): ApiResult<List<Prompt>> = when (
        val result = safeApiCall {
            api.listPrompts(
                projectId = projectId,
                favorite = favorite?.let { if (it) "true" else "false" },
                archived = if (includeArchived) "true" else null,
                limit = limit,
                cursor = cursor,
            )
        }
    ) {
        is ApiResult.Success -> {
            val prompts = if (includeArchived) {
                result.data.prompts
            } else {
                result.data.prompts.filter { !it.archived }
            }
            ApiResult.Success(prompts)
        }

        is ApiResult.Failure -> result
    }

    suspend fun getPrompt(id: String): ApiResult<Prompt> = when (
        val result = safeApiCall { api.getPrompt(id) }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.prompt)
        is ApiResult.Failure -> result
    }

    suspend fun createPrompt(projectId: String, title: String): ApiResult<Prompt> = when (
        val result = safeApiCall {
            api.createPrompt(CreatePromptRequest(projectId = projectId, title = title.trim()))
        }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.prompt)
        is ApiResult.Failure -> result
    }

    suspend fun updatePrompt(id: String, body: UpdatePromptRequest): ApiResult<Prompt> = when (
        val result = safeApiCall { api.updatePrompt(id, body) }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.prompt)
        is ApiResult.Failure -> result
    }

    suspend fun deletePrompt(id: String): ApiResult<Unit> = when (
        val result = safeApiCall { api.deletePrompt(id) }
    ) {
        is ApiResult.Success -> ApiResult.Success(Unit)
        is ApiResult.Failure -> result
    }

    suspend fun resolvePrompt(id: String, variables: Map<String, String>): ApiResult<ResolvedPrompt> =
        safeApiCall { api.resolvePrompt(id, ResolvePromptRequest(variables)) }

    suspend fun listBlocks(
        favorite: Boolean? = null,
        limit: Int = 50,
        cursor: Long? = null,
    ): ApiResult<List<Block>> = when (
        val result = safeApiCall {
            api.listBlocks(
                favorite = favorite?.let { if (it) "true" else "false" },
                limit = limit,
                cursor = cursor,
            )
        }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.blocks)
        is ApiResult.Failure -> result
    }

    suspend fun getBlock(id: String): ApiResult<Block> = when (
        val result = safeApiCall { api.getBlock(id) }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.block)
        is ApiResult.Failure -> result
    }

    suspend fun createBlock(name: String, content: String, tags: List<String>): ApiResult<Block> = when (
        val result = safeApiCall {
            api.createBlock(CreateBlockRequest(name = name.trim(), content = content.trim(), tags = tags))
        }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.block)
        is ApiResult.Failure -> result
    }

    suspend fun updateBlock(id: String, body: UpdateBlockRequest): ApiResult<Block> = when (
        val result = safeApiCall { api.updateBlock(id, body) }
    ) {
        is ApiResult.Success -> ApiResult.Success(result.data.block)
        is ApiResult.Failure -> result
    }

    suspend fun deleteBlock(id: String): ApiResult<Unit> = when (
        val result = safeApiCall { api.deleteBlock(id) }
    ) {
        is ApiResult.Success -> ApiResult.Success(Unit)
        is ApiResult.Failure -> result
    }

    suspend fun checkWriting(text: String, language: String): ApiResult<WritingCheckResult> =
        safeApiCall { api.checkWriting(WritingCheckRequest(text = text, language = language)) }

    suspend fun exportWorkspace(): ApiResult<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val response = api.exportWorkspace()
            if (!response.isSuccessful) {
                return@withContext response.toFailure()
            }
            val body = response.body() ?: return@withContext ApiResult.Failure(
                "The export was empty. Please try again.",
                retryable = true,
            )
            val length = body.contentLength()
            if (length > MAX_EXPORT_BYTES) {
                body.close()
                return@withContext ApiResult.Failure(
                    "This workspace is too large to export on the device. Use the web app instead.",
                    retryable = false,
                )
            }
            val bytes = body.bytes()
            if (bytes.size > MAX_EXPORT_BYTES) {
                return@withContext ApiResult.Failure(
                    "This workspace is too large to export on the device. Use the web app instead.",
                    retryable = false,
                )
            }
            ApiResult.Success(bytes)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            ApiResult.Failure(
                "You're offline or the server can't be reached. Check your connection and try again.",
                retryable = true,
            )
        }
    }

    private companion object {
        const val MAX_EXPORT_BYTES = 25 * 1024 * 1024
    }
}
