package com.lexora.app.core.auth

import com.lexora.app.core.model.AuthUser
import com.lexora.app.core.network.NetworkJson
import com.lexora.app.core.storage.SecureStore
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class AuthStore @Inject constructor(
    @Named("auth") private val store: SecureStore,
) {
    var refreshToken: String?
        get() = store.getString(KEY_REFRESH)
        set(value) = putOrRemove(KEY_REFRESH, value)

    var idToken: String?
        get() = store.getString(KEY_ID)
        set(value) = putOrRemove(KEY_ID, value)

    var idTokenExpiresAt: Long
        get() = store.getString(KEY_ID_EXPIRES)?.toLongOrNull() ?: 0L
        set(value) = store.putString(KEY_ID_EXPIRES, value.toString())

    var user: AuthUser?
        get() = store.getString(KEY_USER)?.let {
            runCatching { NetworkJson.decodeFromString<AuthUser>(it) }.getOrNull()
        }
        set(value) {
            if (value == null) store.remove(KEY_USER)
            else store.putString(KEY_USER, NetworkJson.encodeToString(value))
        }

    var mfaChallenge: MfaChallenge?
        get() {
            val raw = store.getString(KEY_MFA) ?: return null
            return runCatching { NetworkJson.decodeFromString<MfaChallenge>(raw) }.getOrNull()
        }
        set(value) {
            if (value == null) store.remove(KEY_MFA)
            else store.putString(KEY_MFA, NetworkJson.encodeToString(value))
        }

    val isEncrypted: Boolean get() = store.isEncrypted

    fun saveTokens(tokens: AuthTokens) {
        refreshToken = tokens.refreshToken
        idToken = tokens.idToken
        idTokenExpiresAt = System.currentTimeMillis() + (tokens.expiresInSeconds * 1000L)
    }

    fun clear() {
        store.clear()
    }

    private fun putOrRemove(key: String, value: String?) {
        if (value == null) store.remove(key) else store.putString(key, value)
    }

    private companion object {
        const val KEY_REFRESH = "refresh_token"
        const val KEY_ID = "id_token"
        const val KEY_ID_EXPIRES = "id_token_expires_at"
        const val KEY_USER = "user"
        const val KEY_MFA = "mfa_challenge"
    }
}
