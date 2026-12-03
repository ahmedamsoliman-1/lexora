package com.lexora.app.core.network

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import retrofit2.Response

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>

    data class Failure(
        val message: String,
        val code: String? = null,
        val status: Int? = null,
        val retryable: Boolean = true,
        val unauthorized: Boolean = false,
    ) : ApiResult<Nothing>
}

fun Response<*>.toFailure(): ApiResult.Failure {
    val payload = errorPayload()
    val status = code()
    val serverMessage = payload?.message?.takeIf { it.isNotBlank() }
    val fallback = when (status) {
        401 -> "Your session has expired. Please sign in again."
        403 -> "You don't have permission to do that."
        404 -> "That item could not be found."
        409 -> "That already exists."
        422 -> "Please check the form and try again."
        429 -> "Too many requests. Please wait a moment and try again."
        in 500..599 -> "The server had a problem. Please try again."
        else -> "Something went wrong. Please try again."
    }
    return ApiResult.Failure(
        message = serverMessage ?: fallback,
        code = payload?.code,
        status = status,
        retryable = status == 429 || status >= 500,
        unauthorized = status == 401,
    )
}

fun <T> Response<T>.toApiResult(): ApiResult<T> {
    if (isSuccessful) {
        val body = body()
        return if (body == null) {
            ApiResult.Failure("The server returned an empty response.", retryable = true)
        } else {
            ApiResult.Success(body)
        }
    }
    return toFailure()
}

fun networkFailure(error: Throwable): ApiResult.Failure = when (error) {
    is SocketTimeoutException -> ApiResult.Failure(
        "The request timed out. Check your connection and try again.",
        code = "TIMEOUT",
        retryable = true,
    )

    is UnknownHostException -> ApiResult.Failure(
        "You're offline or the server can't be reached. Check your connection and try again.",
        code = "OFFLINE",
        retryable = true,
    )

    is IOException -> ApiResult.Failure(
        "You're offline or the server can't be reached. Check your connection and try again.",
        code = "NETWORK",
        retryable = true,
    )

    else -> ApiResult.Failure(
        "Something went wrong. Please try again.",
        code = "UNEXPECTED",
        retryable = true,
    )
}

suspend fun <T> safeApiCall(call: suspend () -> Response<T>): ApiResult<T> = try {
    call().toApiResult()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Throwable) {
    networkFailure(error)
}
