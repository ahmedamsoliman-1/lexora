package com.lexora.app.core.auth

import com.lexora.app.BuildConfig
import com.lexora.app.core.model.AuthUser
import com.lexora.app.core.model.SessionRequest
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.network.LexoraApi
import com.lexora.app.core.network.PersistentCookieJar
import com.lexora.app.core.network.safeApiCall
import com.lexora.app.core.ui.Notifier
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class AuthRepository @Inject constructor(
    private val api: LexoraApi,
    private val firebase: FirebaseAuthClient,
    private val store: AuthStore,
    private val cookieJar: PersistentCookieJar,
    private val notifier: Notifier,
) {
    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    private val mutex = Mutex()

    val isConfigured: Boolean
        get() = firebase.isConfigured && BuildConfig.API_BASE_URL.isNotBlank()

    private val configurationMessage: String
        get() = when {
            BuildConfig.API_BASE_URL.isBlank() ->
                "This release build isn't connected to a Lexora server yet. Set lexora.releaseBaseUrl and rebuild."

            !firebase.isConfigured ->
                "This build doesn't have a Firebase API key. Authentication is unavailable."

            else -> "Authentication is not configured in this build."
        }

    suspend fun bootstrap() {
        if (!isConfigured) {
            _state.value = AuthState.NotConfigured(configurationMessage)
            return
        }
        mutex.withLock {
            _state.value = AuthState.Loading
            when (val session = safeApiCall { api.getSession() }) {
                is ApiResult.Success -> {
                    val body = session.data
                    if (body.authenticated && body.user != null) {
                        val user = mergeProfile(body.user)
                        store.user = user
                        _state.value = AuthState.SignedIn(user)
                    } else {
                        restoreWithRefresh()
                    }
                }

                is ApiResult.Failure -> {
                    if (session.unauthorized) {
                        restoreWithRefresh()
                    } else {
                        _state.value = AuthState.Failure(session.message, session.retryable)
                    }
                }
            }
        }
    }

    suspend fun retry() = bootstrap()

    suspend fun signIn(email: String, password: String): String? = mutex.withLock {
        if (!isConfigured) return@withLock configurationMessage
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) return@withLock "Enter your email address."
        if (password.isBlank()) return@withLock "Enter your password."

        when (val result = firebase.signIn(trimmedEmail, password)) {
            is FirebaseResult.Success -> {
                store.saveTokens(result.tokens)
                establishSession(result.tokens)
            }

            is FirebaseResult.MfaRequired -> {
                store.mfaChallenge = result.challenge
                _state.value = AuthState.MfaRequired(result.challenge)
                null
            }

            is FirebaseResult.Error -> result.message
        }
    }

    suspend fun register(email: String, password: String, displayName: String): String? = mutex.withLock {
        if (!isConfigured) return@withLock configurationMessage
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) return@withLock "Enter your email address."
        if (password.length < 8) return@withLock "Password should be at least 8 characters."

        when (val result = firebase.signUp(trimmedEmail, password)) {
            is FirebaseResult.Success -> {
                var tokens = result.tokens
                if (displayName.isNotBlank()) {
                    val refreshedId = firebase.updateDisplayName(tokens.idToken, displayName)
                    if (refreshedId != null) tokens = tokens.copy(idToken = refreshedId)
                }
                store.saveTokens(tokens)
                establishSession(tokens, fallbackName = displayName)
            }

            is FirebaseResult.MfaRequired -> {
                store.mfaChallenge = result.challenge
                _state.value = AuthState.MfaRequired(result.challenge)
                null
            }

            is FirebaseResult.Error -> result.message
        }
    }

    suspend fun verifyMfa(code: String): String? = mutex.withLock {
        val challenge = store.mfaChallenge
        if (challenge == null) {
            _state.value = AuthState.SignedOut
            return@withLock "Your verification session expired. Please sign in again."
        }
        if (!challenge.isTotp) {
            return@withLock "This account requires an SMS code. SMS two-factor isn't supported in this build; use the web app or contact support."
        }
        if (code.isBlank()) return@withLock "Enter the 6-digit code from your authenticator app."

        when (val result = firebase.finalizeMfa(challenge.pendingCredential, challenge.enrollmentId, code)) {
            is FirebaseResult.Success -> {
                store.mfaChallenge = null
                store.saveTokens(result.tokens)
                establishSession(result.tokens)
            }

            is FirebaseResult.MfaRequired -> {
                store.mfaChallenge = result.challenge
                _state.value = AuthState.MfaRequired(result.challenge)
                null
            }

            is FirebaseResult.Error -> {
                if (result.expiredChallenge) {
                    store.mfaChallenge = null
                    _state.value = AuthState.SignedOut
                    notifier.show(result.message)
                }
                result.message
            }
        }
    }

    fun cancelMfa() {
        store.mfaChallenge = null
        _state.value = AuthState.SignedOut
    }

    suspend fun signOut() {
        mutex.withLock {
            runCatching { api.deleteSession() }
            cookieJar.clear()
            store.clear()
            _state.value = AuthState.SignedOut
        }
    }

    private suspend fun establishSession(
        tokens: AuthTokens,
        fallbackName: String = "",
    ): String? {
        return when (val session = safeApiCall { api.createSession(SessionRequest(tokens.idToken)) }) {
            is ApiResult.Success -> {
                val user = session.data.user
                if (session.data.authenticated && user != null) {
                    val merged = mergeProfile(
                        user,
                        fallbackName = fallbackName.ifBlank { tokens.displayName.orEmpty() },
                    )
                    store.user = merged
                    _state.value = AuthState.SignedIn(merged)
                    null
                } else {
                    val fallback = AuthUser(
                        uid = "",
                        email = tokens.email,
                        displayName = tokens.displayName ?: fallbackName.ifBlank { null },
                    )
                    store.user = fallback
                    _state.value = AuthState.SignedIn(fallback)
                    null
                }
            }

            is ApiResult.Failure -> {
                if (session.unauthorized) {
                    store.clear()
                    cookieJar.clear()
                }
                session.message
            }
        }
    }

    private suspend fun restoreWithRefresh() {
        val refreshToken = store.refreshToken
        if (refreshToken == null) {
            clearLocalSession()
            _state.value = AuthState.SignedOut
            return
        }
        when (val refreshed = firebase.refresh(refreshToken)) {
            is FirebaseResult.Success -> {
                store.saveTokens(refreshed.tokens)
                when (val session = safeApiCall { api.createSession(SessionRequest(refreshed.tokens.idToken)) }) {
                    is ApiResult.Success -> {
                        val user = session.data.user
                        if (session.data.authenticated && user != null) {
                            val merged = mergeProfile(user)
                            store.user = merged
                            _state.value = AuthState.SignedIn(merged)
                        } else {
                            clearLocalSession()
                            _state.value = AuthState.SignedOut
                        }
                    }

                    is ApiResult.Failure -> {
                        if (session.unauthorized) {
                            clearLocalSession()
                            _state.value = AuthState.SignedOut
                        } else {
                            _state.value = AuthState.Failure(session.message, session.retryable)
                        }
                    }
                }
            }

            is FirebaseResult.Error -> {
                if (refreshed.invalidGrant) {
                    clearLocalSession()
                    _state.value = AuthState.SignedOut
                } else {
                    _state.value = AuthState.Failure(refreshed.message, refreshed.retryable)
                }
            }

            is FirebaseResult.MfaRequired -> {
                store.mfaChallenge = refreshed.challenge
                _state.value = AuthState.MfaRequired(refreshed.challenge)
            }
        }
    }

    private fun mergeProfile(user: AuthUser, fallbackName: String = ""): AuthUser {
        val existing = store.user?.displayName?.takeIf { it.isNotBlank() }
        val name = user.displayName?.takeIf { it.isNotBlank() }
            ?: fallbackName.takeIf { it.isNotBlank() }
            ?: existing
        return if (name != null && user.displayName != name) user.copy(displayName = name) else user
    }

    private fun clearLocalSession() {
        cookieJar.clear()
        store.clear()
    }
}
