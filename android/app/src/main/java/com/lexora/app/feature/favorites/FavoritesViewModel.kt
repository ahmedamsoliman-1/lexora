package com.lexora.app.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.model.Block
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.repository.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repository: WorkspaceRepository,
) : ViewModel() {
    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val prompts: List<Prompt> = emptyList(),
        val blocks: List<Block> = emptyList(),
    ) {
        val total: Int get() = prompts.size + blocks.size
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (silent) {
                _state.value = _state.value.copy(refreshing = true)
            } else {
                _state.value = _state.value.copy(loading = true, error = null)
            }
            coroutineScope {
                val prompts = async { repository.listPrompts(favorite = true, includeArchived = true, limit = 200) }
                val blocks = async { repository.listBlocks(favorite = true, limit = 200) }
                val promptResult = prompts.await()
                val blockResult = blocks.await()
                val failure = listOf(promptResult, blockResult)
                    .filterIsInstance<ApiResult.Failure>()
                    .firstOrNull()
                if (failure != null) {
                    _state.value = _state.value.copy(loading = false, refreshing = false, error = failure.message)
                    return@coroutineScope
                }
                _state.value = _state.value.copy(
                    loading = false,
                    refreshing = false,
                    error = null,
                    prompts = (promptResult as ApiResult.Success).data,
                    blocks = (blockResult as ApiResult.Success).data,
                )
            }
        }
    }

    fun refreshSilently() {
        if (_state.value.loading) return
        load(silent = true)
    }
}
