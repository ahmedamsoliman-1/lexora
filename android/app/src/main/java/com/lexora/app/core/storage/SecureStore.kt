package com.lexora.app.core.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Small key/value store for bearer material.
 *
 * Prefers Android Keystore-backed EncryptedSharedPreferences. If the device
 * cannot create a Keystore key (corrupt keystore, unsupported provider), the
 * store falls back to process memory only — credentials still work for the
 * current session but are never written to disk in clear text.
 */
class SecureStore(context: Context, fileName: String) {
    private val prefs: SharedPreferences? = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            fileName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }.getOrNull()

    private val memory = mutableMapOf<String, String>()

    val isEncrypted: Boolean get() = prefs != null

    fun getString(key: String): String? = prefs?.getString(key, null) ?: memory[key]

    fun putString(key: String, value: String) {
        if (prefs != null) prefs.edit().putString(key, value).apply() else memory[key] = value
    }

    fun remove(key: String) {
        if (prefs != null) prefs.edit().remove(key).apply() else memory.remove(key)
    }

    fun clear() {
        if (prefs != null) prefs.edit().clear().apply() else memory.clear()
    }
}
