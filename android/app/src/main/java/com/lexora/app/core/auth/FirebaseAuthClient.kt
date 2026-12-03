package com.lexora.app.core.auth

import com.lexora.app.BuildConfig
import com.lexora.app.core.network.NetworkJson
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import okhttp3.CookieJar
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class SignInBody(
    val email: String,
    val password: String,
    val returnSecureToken: Boolean = true,
)

@Serializable
private data class UpdateProfileBody(
    val idToken: String,
    val displayName: String,
    val returnSecureToken: Boolean = true,
)

@Serializable
private data class MfaFinalizeBody(
    val mfaPendingCredential: String,
    val mfaEnrollmentId: String,
    val totpVerificationCode: String,
)

@Serializable
private data class SignInResponse(
    val idToken: String? = null,
    val refreshToken: String? = null,
    val expiresIn: String? = null,
    val localId: String? = null,
    val email: String? = null,
    val displayName: String? = null,
)

@Serializable
private data class RefreshResponse(
    @SerialName("id_token") val idToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: String? = null,
    @SerialName("user_id") val userId: String? = null,
)

@Serializable
private data class MfaInfo(
    val mfaEnrollmentId: String = "",
    val displayName: String? = null,
    val totpInfo: JsonObject? = null,
    val phoneInfo: String? = null,
)

@Serializable
private data class FirebaseErrorBody(
    val code: Int = 0,
    val message: String = "",
)

@Serializable
private data class FirebaseErrorEnvelope(
    val error: FirebaseErrorBody? = null,
    val mfaPendingCredential: String? = null,
    val mfaInfo: List<MfaInfo>? = null,
)

/**
 * Firebase Identity Toolkit REST client.
 *
 * We use the public web API key (already shipped in the web bundle) instead of
 * `google-services.json`, which keeps the native build free of committed
 * secrets and gives full control over the TOTP challenge.
 */
@Singleton
class FirebaseAuthClient @Inject constructor() {
    private val client = OkHttpClient.Builder()
        .cookieJar(CookieJar.NO_COOKIES)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    val isConfigured: Boolean get() = BuildConfig.FIREBASE_API_KEY.isNotBlank()

    suspend fun signIn(email: String, password: String): FirebaseResult {
        val body = NetworkJson.encodeToString(SignInBody(email = email, password = password))
        return post("accounts:signInWithPassword", body) { envelope, raw ->
            val parsed = NetworkJson.decodeFromString<SignInResponse>(raw)
            if (envelope != null) {
                mfaOrError(envelope)
            } else if (parsed.idToken == null || parsed.refreshToken == null) {
                FirebaseResult.Error("The sign-in response was incomplete. Please try again.", retryable = true)
            } else {
                FirebaseResult.Success(
                    tokens = AuthTokens(
                        idToken = parsed.idToken,
                        refreshToken = parsed.refreshToken,
                        expiresInSeconds = parsed.expiresIn?.toLongOrNull() ?: 3600L,
                        email = parsed.email,
                        displayName = parsed.displayName,
                    ),
                    localId = parsed.localId.orEmpty(),
                )
            }
        }
    }

    suspend fun signUp(email: String, password: String): FirebaseResult {
        val body = NetworkJson.encodeToString(SignInBody(email = email, password = password))
        return post("accounts:signUp", body) { envelope, raw ->
            val parsed = NetworkJson.decodeFromString<SignInResponse>(raw)
            if (envelope != null) {
                mfaOrError(envelope)
            } else if (parsed.idToken == null || parsed.refreshToken == null) {
                FirebaseResult.Error("The account response was incomplete. Please try again.", retryable = true)
            } else {
                FirebaseResult.Success(
                    tokens = AuthTokens(
                        idToken = parsed.idToken,
                        refreshToken = parsed.refreshToken,
                        expiresInSeconds = parsed.expiresIn?.toLongOrNull() ?: 3600L,
                        email = parsed.email,
                        displayName = parsed.displayName,
                    ),
                    localId = parsed.localId.orEmpty(),
                )
            }
        }
    }

    suspend fun updateDisplayName(idToken: String, displayName: String): String? {
        if (displayName.isBlank()) return idToken
        val body = NetworkJson.encodeToString(
            UpdateProfileBody(idToken = idToken, displayName = displayName.trim()),
        )
        return try {
            val request = Request.Builder()
                .url(url("accounts:update"))
                .post(body.toRequestBody(jsonMedia))
                .build()
            withContext(Dispatchers.IO) {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val raw = response.body?.string().orEmpty()
                    runCatching { NetworkJson.decodeFromString<SignInResponse>(raw).idToken }.getOrNull()
                }
            }
        } catch (_: IOException) {
            null
        }
    }

    suspend fun finalizeMfa(
        pendingCredential: String,
        enrollmentId: String,
        code: String,
    ): FirebaseResult {
        val body = NetworkJson.encodeToString(
            MfaFinalizeBody(
                mfaPendingCredential = pendingCredential,
                mfaEnrollmentId = enrollmentId,
                totpVerificationCode = code.trim(),
            ),
        )
        return post("accounts:mfa:finalizeSignIn", body) { envelope, raw ->
            val parsed = NetworkJson.decodeFromString<SignInResponse>(raw)
            if (envelope != null) {
                mfaOrError(envelope)
            } else if (parsed.idToken == null || parsed.refreshToken == null) {
                FirebaseResult.Error("Verification succeeded but no session was returned. Please sign in again.", retryable = false)
            } else {
                FirebaseResult.Success(
                    tokens = AuthTokens(
                        idToken = parsed.idToken,
                        refreshToken = parsed.refreshToken,
                        expiresInSeconds = parsed.expiresIn?.toLongOrNull() ?: 3600L,
                        email = parsed.email,
                        displayName = parsed.displayName,
                    ),
                    localId = parsed.localId.orEmpty(),
                )
            }
        }
    }

    suspend fun refresh(refreshToken: String): FirebaseResult {
        val form = "grant_type=refresh_token&refresh_token=${java.net.URLEncoder.encode(refreshToken, "UTF-8")}"
        val request = Request.Builder()
            .url("https://securetoken.googleapis.com/v1/token?key=${BuildConfig.FIREBASE_API_KEY}")
            .post(form.toRequestBody("application/x-www-form-urlencoded".toMediaType()))
            .build()
        return try {
            val (status, raw) = withContext(Dispatchers.IO) {
                client.newCall(request).execute().use { it.code to it.body?.string().orEmpty() }
            }
            if (status in 200..299) {
                val parsed = NetworkJson.decodeFromString<RefreshResponse>(raw)
                if (parsed.idToken == null || parsed.refreshToken == null) {
                    FirebaseResult.Error("The session response was incomplete.", invalidGrant = true)
                } else {
                    FirebaseResult.Success(
                        tokens = AuthTokens(
                            idToken = parsed.idToken,
                            refreshToken = parsed.refreshToken,
                            expiresInSeconds = parsed.expiresIn?.toLongOrNull() ?: 3600L,
                        ),
                        localId = parsed.userId.orEmpty(),
                    )
                }
            } else {
                val envelope = runCatching {
                    NetworkJson.decodeFromString<FirebaseErrorEnvelope>(raw)
                }.getOrNull()
                val message = envelope?.error?.message ?: "SESSION_REFRESH_FAILED"
                if (message in setOf("INVALID_REFRESH_TOKEN", "TOKEN_EXPIRED", "USER_NOT_FOUND", "USER_DISABLED")) {
                    FirebaseResult.Error("Your session has expired. Please sign in again.", code = message, invalidGrant = true)
                } else {
                    FirebaseResult.Error("Could not refresh your session. Please try again.", code = message, retryable = true)
                }
            }
        } catch (_: IOException) {
            FirebaseResult.Error(
                "Network error reaching Firebase. Check your connection and try again.",
                code = "NETWORK",
                retryable = true,
            )
        }
    }

    private suspend fun post(
        path: String,
        body: String,
        onResponse: (FirebaseErrorEnvelope?, String) -> FirebaseResult,
    ): FirebaseResult {
        if (!isConfigured) {
            return FirebaseResult.Error(
                "Authentication is not configured in this build.",
                code = "NOT_CONFIGURED",
            )
        }
        val request = Request.Builder()
            .url(url(path))
            .post(body.toRequestBody(jsonMedia))
            .build()
        return try {
            val (status, raw) = withContext(Dispatchers.IO) {
                client.newCall(request).execute().use { it.code to it.body?.string().orEmpty() }
            }
            val envelope = if (status in 200..299) {
                null
            } else {
                runCatching { NetworkJson.decodeFromString<FirebaseErrorEnvelope>(raw) }.getOrNull()
            }
            if (status in 200..299) {
                onResponse(null, raw)
            } else if (envelope != null) {
                onResponse(envelope, raw)
            } else {
                FirebaseResult.Error("Firebase returned an unexpected response.", retryable = true)
            }
        } catch (_: IOException) {
            FirebaseResult.Error(
                "Network error reaching Firebase. Check your connection and try again.",
                code = "NETWORK",
                retryable = true,
            )
        }
    }

    private fun mfaOrError(envelope: FirebaseErrorEnvelope): FirebaseResult {
        val code = envelope.error?.message.orEmpty()
        val pending = envelope.mfaPendingCredential
        val info = envelope.mfaInfo?.firstOrNull()
        if (code == "MFA_REQUIRED" && pending != null && info != null) {
            return FirebaseResult.MfaRequired(
                MfaChallenge(
                    pendingCredential = pending,
                    enrollmentId = info.mfaEnrollmentId,
                    displayName = info.displayName?.takeIf { it.isNotBlank() } ?: "Authenticator app",
                    isTotp = info.totpInfo != null,
                ),
            )
        }
        return mapError(code)
    }

    private fun mapError(code: String): FirebaseResult.Error = when (code) {
        "EMAIL_NOT_FOUND",
        "INVALID_PASSWORD",
        "INVALID_LOGIN_CREDENTIALS",
        "INVALID_IDP_RESPONSE",
        -> FirebaseResult.Error("Invalid email or password.", code = code)

        "INVALID_EMAIL" -> FirebaseResult.Error("That doesn't look like a valid email address.", code = code)

        "MISSING_EMAIL" -> FirebaseResult.Error("Enter your email address.", code = code)

        "MISSING_PASSWORD" -> FirebaseResult.Error("Enter your password.", code = code)

        "EMAIL_EXISTS" -> FirebaseResult.Error("An account with this email already exists.", code = code)

        "WEAK_PASSWORD" -> FirebaseResult.Error("Password should be at least 8 characters.", code = code)

        "TOO_MANY_ATTEMPTS_TRY_LATER" -> FirebaseResult.Error(
            "Too many attempts. Please try again later.",
            code = code,
            retryable = true,
        )

        "OPERATION_NOT_ALLOWED" -> FirebaseResult.Error(
            "Email sign-in is not enabled for this project.",
            code = code,
        )

        "API_KEY_INVALID", "API_KEY_EXPIRED" -> FirebaseResult.Error(
            "The Firebase API key is invalid. Check the build configuration.",
            code = code,
        )

        "USER_DISABLED" -> FirebaseResult.Error("This account has been disabled.", code = code)

        "INVALID_CODE", "INVALID_TOTP", "INVALID_MFA_SESSION" -> FirebaseResult.Error(
            "That verification code isn't right. Check the code and try again.",
            code = code,
            invalidCode = true,
        )

        "MISSING_MFA_PENDING_CREDENTIAL",
        "EXPIRED_MFA_PENDING_CREDENTIAL",
        "INVALID_MFA_PENDING_CREDENTIAL",
        -> FirebaseResult.Error(
            "Your verification session expired. Please sign in again.",
            code = code,
            expiredChallenge = true,
        )

        "MFA_REQUIRED" -> FirebaseResult.Error(
            "This account requires a second factor, but the challenge could not be read.",
            code = code,
        )

        "NETWORK_REQUEST_FAILED" -> FirebaseResult.Error(
            "Network error reaching Firebase. Check your connection and try again.",
            code = code,
            retryable = true,
        )

        else -> FirebaseResult.Error("Something went wrong. Please try again.", code = code.ifBlank { null }, retryable = true)
    }

    private fun url(path: String): String =
        "https://identitytoolkit.googleapis.com/v1/$path?key=${BuildConfig.FIREBASE_API_KEY}"
}
