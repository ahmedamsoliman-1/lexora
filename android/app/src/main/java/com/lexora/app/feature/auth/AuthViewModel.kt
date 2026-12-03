package com.lexora.app.feature.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    var submitting by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    fun clearError() {
        error = null
    }

    fun signIn(email: String, password: String) {
        if (submitting) return
        error = null
        submitting = true
        viewModelScope.launch {
            val message = authRepository.signIn(email, password)
            if (message != null) error = message
            submitting = false
        }
    }

    fun register(email: String, password: String, displayName: String) {
        if (submitting) return
        error = null
        submitting = true
        viewModelScope.launch {
            val message = authRepository.register(email, password, displayName)
            if (message != null) error = message
            submitting = false
        }
    }

    fun verifyMfa(code: String) {
        if (submitting) return
        error = null
        submitting = true
        viewModelScope.launch {
            val message = authRepository.verifyMfa(code)
            if (message != null) error = message
            submitting = false
        }
    }

    fun cancelMfa() {
        authRepository.cancelMfa()
    }

    fun retryBootstrap() {
        viewModelScope.launch { authRepository.retry() }
    }
}
