package com.lexora.app.core.network

import com.lexora.app.core.model.ApiErrorPayload
import com.lexora.app.core.model.Block
import com.lexora.app.core.model.BlockResponse
import com.lexora.app.core.model.BlocksResponse
import com.lexora.app.core.model.CreateBlockRequest
import com.lexora.app.core.model.CreateProjectRequest
import com.lexora.app.core.model.CreatePromptRequest
import com.lexora.app.core.model.DeletedResponse
import com.lexora.app.core.model.PreferencesResponse
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.ProjectResponse
import com.lexora.app.core.model.ProjectsResponse
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.model.PromptResponse
import com.lexora.app.core.model.PromptsResponse
import com.lexora.app.core.model.ResolvePromptRequest
import com.lexora.app.core.model.ResolvedPrompt
import com.lexora.app.core.model.SessionRequest
import com.lexora.app.core.model.SessionResponse
import com.lexora.app.core.model.UpdateBlockRequest
import com.lexora.app.core.model.UpdateProjectRequest
import com.lexora.app.core.model.UpdatePromptRequest
import com.lexora.app.core.model.WritingCheckRequest
import com.lexora.app.core.model.WritingCheckResult
import com.lexora.app.core.prefs.Preferences
import kotlinx.serialization.decodeFromString
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface LexoraApi {
    @GET("api/auth/session")
    suspend fun getSession(): Response<SessionResponse>

    @POST("api/auth/session")
    suspend fun createSession(@Body body: SessionRequest): Response<SessionResponse>

    @DELETE("api/auth/session")
    suspend fun deleteSession(): Response<SessionResponse>

    @GET("api/projects")
    suspend fun listProjects(
        @Query("archived") archived: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("cursor") cursor: Long? = null,
    ): Response<ProjectsResponse>

    @POST("api/projects")
    suspend fun createProject(@Body body: CreateProjectRequest): Response<ProjectResponse>

    @GET("api/projects/{id}")
    suspend fun getProject(@Path("id") id: String): Response<ProjectResponse>

    @PATCH("api/projects/{id}")
    suspend fun updateProject(
        @Path("id") id: String,
        @Body body: UpdateProjectRequest,
    ): Response<ProjectResponse>

    @DELETE("api/projects/{id}")
    suspend fun deleteProject(@Path("id") id: String): Response<DeletedResponse>

    @GET("api/prompts")
    suspend fun listPrompts(
        @Query("projectId") projectId: String? = null,
        @Query("favorite") favorite: String? = null,
        @Query("archived") archived: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("cursor") cursor: Long? = null,
    ): Response<PromptsResponse>

    @POST("api/prompts")
    suspend fun createPrompt(@Body body: CreatePromptRequest): Response<PromptResponse>

    @GET("api/prompts/{id}")
    suspend fun getPrompt(@Path("id") id: String): Response<PromptResponse>

    @PATCH("api/prompts/{id}")
    suspend fun updatePrompt(
        @Path("id") id: String,
        @Body body: UpdatePromptRequest,
    ): Response<PromptResponse>

    @DELETE("api/prompts/{id}")
    suspend fun deletePrompt(@Path("id") id: String): Response<DeletedResponse>

    @POST("api/prompts/{id}/resolve")
    suspend fun resolvePrompt(
        @Path("id") id: String,
        @Body body: ResolvePromptRequest,
    ): Response<ResolvedPrompt>

    @GET("api/blocks")
    suspend fun listBlocks(
        @Query("favorite") favorite: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("cursor") cursor: Long? = null,
    ): Response<BlocksResponse>

    @POST("api/blocks")
    suspend fun createBlock(@Body body: CreateBlockRequest): Response<BlockResponse>

    @GET("api/blocks/{id}")
    suspend fun getBlock(@Path("id") id: String): Response<BlockResponse>

    @PATCH("api/blocks/{id}")
    suspend fun updateBlock(
        @Path("id") id: String,
        @Body body: UpdateBlockRequest,
    ): Response<BlockResponse>

    @DELETE("api/blocks/{id}")
    suspend fun deleteBlock(@Path("id") id: String): Response<DeletedResponse>

    @GET("api/preferences")
    suspend fun getPreferences(): Response<PreferencesResponse>

    @PATCH("api/preferences")
    suspend fun updatePreferences(@Body body: Preferences): Response<PreferencesResponse>

    @POST("api/writing/check")
    suspend fun checkWriting(@Body body: WritingCheckRequest): Response<WritingCheckResult>

    @Streaming
    @GET("api/export")
    suspend fun exportWorkspace(): Response<ResponseBody>
}

/** Non-retrofit helper used by tests and error mapping. */
fun Response<*>.errorPayload(): ApiErrorPayload? = try {
    errorBody()?.string()?.let { body ->
        NetworkJson.decodeFromString<ApiErrorPayload>(body)
    }
} catch (_: Exception) {
    null
}
