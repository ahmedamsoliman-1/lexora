package com.lexora.app

import com.lexora.app.core.model.Project
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.network.toApiResult
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ApiResultTest {
    private fun error(status: Int, body: String): Response<Project> =
        Response.error(status, body.toResponseBody("application/json".toMediaType()))

    @Test
    fun `maps a successful body`() {
        val project = Project(id = "prj_1", name = "QA")
        val result = Response.success(project).toApiResult()
        assertTrue(result is ApiResult.Success)
        assertEquals(project, (result as ApiResult.Success<Project>).data)
    }

    @Test
    fun `uses the BFF message and marks validation errors non-retryable`() {
        val result = error(422, """{"code":"VALIDATION_ERROR","message":"Invalid project data."}""").toApiResult()
        assertTrue(result is ApiResult.Failure)
        result as ApiResult.Failure
        assertEquals("Invalid project data.", result.message)
        assertEquals(422, result.status)
        assertFalse(result.retryable)
        assertFalse(result.unauthorized)
    }

    @Test
    fun `marks 401 as unauthorized and 500 as retryable`() {
        val unauthorized = error(401, """{"code":"UNAUTHORIZED","message":"Sign in."}""").toApiResult()
        assertTrue((unauthorized as ApiResult.Failure).unauthorized)

        val serverError = error(500, """{"code":"INTERNAL_ERROR","message":"Boom"}""").toApiResult()
        assertTrue((serverError as ApiResult.Failure).retryable)
    }
}
