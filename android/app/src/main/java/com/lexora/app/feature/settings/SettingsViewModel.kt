package com.lexora.app.feature.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.repository.WorkspaceRepository
import com.lexora.app.core.ui.Notifier
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: WorkspaceRepository,
    private val notifier: Notifier,
) : ViewModel() {
    var exporting by mutableStateOf(false)
        private set

    fun export(onReady: (ByteArray) -> Unit) {
        if (exporting) return
        exporting = true
        viewModelScope.launch {
            when (val result = repository.exportWorkspace()) {
                is ApiResult.Success -> onReady(result.data)
                is ApiResult.Failure -> notifier.show(result.message)
            }
            exporting = false
        }
    }

    fun notify(message: String) = notifier.show(message)
}
