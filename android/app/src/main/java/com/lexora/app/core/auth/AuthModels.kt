package com.lexora.app.core.auth

import com.lexora.app.core.model.AuthUser
import kotlinx.serialization.Serializable

@Serializable
data class MfaChallenge(
    val pendingCredential: String,
    val enrollmentId: String,
    val displayName: String,
    val isTotp: Boolean,
)

sealed interface AuthState {
    data object Loading : AuthState

    data object SignedOut : AuthState

    data class SignedIn(val user: AuthUser) : AuthState

    data class MfaRequired(val challenge: MfaChallenge) : AuthState

    data class Failure(val message: String, val retryable: Boolean) : AuthState

    data class NotConfigured(val message: String) : AuthState
}

data class AuthTokens(
    val idToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val email: String? = null,
    val displayName: String? = null,
)

sealed interface FirebaseResult {
    data class Success(val tokens: AuthTokens, val localId: String) : FirebaseResult

    data class MfaRequired(val challenge: MfaChallenge) : FirebaseResult

    data class Error(
        val message: String,
        val code: String? = null,
        val invalidGrant: Boolean = false,
        val invalidCode: Boolean = false,
        val expiredChallenge: Boolean = false,
        val retryable: Boolean = false,
    ) : FirebaseResult
}
