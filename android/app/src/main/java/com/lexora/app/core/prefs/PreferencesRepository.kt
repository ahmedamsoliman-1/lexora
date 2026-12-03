package com.lexora.app.core.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.network.LexoraApi
import com.lexora.app.core.network.NetworkJson
import com.lexora.app.core.network.safeApiCall
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

private val Context.preferencesDataStore by preferencesDataStore(name = "lexora_preferences")

@Singleton
class PreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: LexoraApi,
) {
    private val store = context.preferencesDataStore
    private val key = stringPreferencesKey("preferences_json")

    val preferences: Flow<Preferences> = store.data.map { prefs ->
        val raw = prefs[key] ?: return@map Preferences.DEFAULT
        runCatching { NetworkJson.decodeFromString<Preferences>(raw).normalized() }
            .getOrElse { Preferences.DEFAULT }
    }

    /** Seed from the account only when this device has never stored preferences. */
    suspend fun seedFromServerIfNeeded() {
        val raw = store.data.first()[key]
        if (raw != null) return
        when (val result = safeApiCall { api.getPreferences() }) {
            is ApiResult.Success -> write(result.data.preferences.normalized())
            is ApiResult.Failure -> Unit
        }
    }

    suspend fun set(preferences: Preferences) {
        write(preferences.normalized())
    }

    suspend fun reset() {
        write(Preferences.DEFAULT)
        runCatching { api.updatePreferences(Preferences.DEFAULT) }
    }

    suspend fun mirror(preferences: Preferences): Boolean {
        return when (safeApiCall { api.updatePreferences(preferences.normalized()) }) {
            is ApiResult.Success -> true
            is ApiResult.Failure -> false
        }
    }

    private suspend fun write(preferences: Preferences) {
        store.edit { it[key] = NetworkJson.encodeToString(preferences) }
    }
}
