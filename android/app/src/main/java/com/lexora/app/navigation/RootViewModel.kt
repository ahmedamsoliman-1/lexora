package com.lexora.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.auth.AuthRepository
import com.lexora.app.core.auth.AuthState
import com.lexora.app.core.prefs.Preferences
import com.lexora.app.core.prefs.PreferencesRepository
import com.lexora.app.core.ui.Notifier
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SyncStatus { IDLE, SYNCING, SYNCED, OFFLINE }

@HiltViewModel
class RootViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val preferencesRepository: PreferencesRepository,
    notifier: Notifier,
) : ViewModel() {
    val authState: StateFlow<AuthState> = authRepository.state
    val notices = notifier.messages

    val preferences: StateFlow<Preferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, Preferences.DEFAULT)

    private val _syncStatus = MutableStateFlow(SyncStatus.IDLE)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private var syncEnabled = false
    private var currentPreferences = Preferences.DEFAULT
    private var lastMirrored: Preferences? = null

    init {
        viewModelScope.launch { authRepository.bootstrap() }

        viewModelScope.launch {
            authRepository.state.collectLatest { state ->
                if (state is AuthState.SignedIn) {
                    syncEnabled = false
                    preferencesRepository.seedFromServerIfNeeded()
                    syncEnabled = true
                } else {
                    syncEnabled = false
                    lastMirrored = null
                    _syncStatus.value = SyncStatus.IDLE
                }
            }
        }

        viewModelScope.launch {
            var mirrorJob: Job? = null
            preferences.collect { prefs ->
                currentPreferences = prefs
                if (!syncEnabled || prefs == lastMirrored) return@collect
                mirrorJob?.cancel()
                mirrorJob = launch {
                    delay(500)
                    _syncStatus.value = SyncStatus.SYNCING
                    val ok = preferencesRepository.mirror(prefs)
                    if (ok) lastMirrored = prefs
                    _syncStatus.value = if (ok) SyncStatus.SYNCED else SyncStatus.OFFLINE
                }
            }
        }
    }

    fun updatePreferences(transform: (Preferences) -> Preferences) {
        val next = transform(currentPreferences).normalized()
        currentPreferences = next
        viewModelScope.launch { preferencesRepository.set(next) }
    }

    fun resetPreferences() {
        currentPreferences = Preferences.DEFAULT
        viewModelScope.launch { preferencesRepository.reset() }
        _syncStatus.value = SyncStatus.SYNCING
    }

    fun signOut() {
        viewModelScope.launch { authRepository.signOut() }
    }

    fun retryBootstrap() {
        viewModelScope.launch { authRepository.retry() }
    }
}
