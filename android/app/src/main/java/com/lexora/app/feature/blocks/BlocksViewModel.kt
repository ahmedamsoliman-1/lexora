package com.lexora.app.feature.blocks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.model.Block
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.repository.WorkspaceRepository
import com.lexora.app.core.ui.Notifier
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BlocksEvent {
    data class Created(val id: String) : BlocksEvent
}

@HiltViewModel
class BlocksViewModel @Inject constructor(
    private val repository: WorkspaceRepository,
    private val notifier: Notifier,
) : ViewModel() {
    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val blocks: List<Block> = emptyList(),
        val query: String = "",
        val creating: Boolean = false,
        val createError: String? = null,
    ) {
        val visible: List<Block>
            get() {
                val term = query.trim().lowercase()
                if (term.isEmpty()) return blocks
                return blocks.filter {
                    it.name.lowercase().contains(term) ||
                        it.content.lowercase().contains(term) ||
                        it.tags.any { tag -> tag.contains(term) }
                }
            }
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<BlocksEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<BlocksEvent> = _events.asSharedFlow()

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
            when (val result = repository.listBlocks(limit = 200)) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    loading = false,
                    refreshing = false,
                    error = null,
                    blocks = result.data,
                )

                is ApiResult.Failure -> _state.value = _state.value.copy(
                    loading = false,
                    refreshing = false,
                    error = result.message,
                )
            }
        }
    }

    fun refreshSilently() {
        if (_state.value.loading) return
        load(silent = true)
    }

    fun setQuery(query: String) {
        _state.value = _state.value.copy(query = query)
    }

    fun clearCreateError() {
        _state.value = _state.value.copy(createError = null)
    }

    fun create(name: String, content: String, tags: List<String>) {
        if (_state.value.creating) return
        if (name.isBlank()) {
            _state.value = _state.value.copy(createError = "Enter a block name.")
            return
        }
        if (content.isBlank()) {
            _state.value = _state.value.copy(createError = "Enter the reusable text for this block.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(creating = true, createError = null)
            when (val result = repository.createBlock(name, content, tags)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        creating = false,
                        blocks = listOf(result.data) + _state.value.blocks,
                    )
                    notifier.show("Block created")
                    _events.tryEmit(BlocksEvent.Created(result.data.id))
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(creating = false, createError = result.message)
                }
            }
        }
    }
}
