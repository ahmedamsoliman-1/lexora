package com.lexora.app.feature.blocks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.model.Block
import com.lexora.app.core.model.UpdateBlockRequest
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.repository.WorkspaceRepository
import com.lexora.app.core.ui.Notifier
import com.lexora.app.core.util.Tags
import com.lexora.app.feature.prompts.SaveStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BlockEditorEvent {
    data object Deleted : BlockEditorEvent
}

@HiltViewModel
class BlockEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WorkspaceRepository,
    private val notifier: Notifier,
) : ViewModel() {
    private val blockId: String = savedStateHandle.get<String>("id").orEmpty()

    data class UiState(
        val loading: Boolean = true,
        val error: String? = null,
        val block: Block? = null,
        val name: String = "",
        val content: String = "",
        val tags: List<String> = emptyList(),
        val saveStatus: SaveStatus = SaveStatus.IDLE,
        val deleting: Boolean = false,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<BlockEditorEvent>(extraBufferCapacity = 2)
    val events: SharedFlow<BlockEditorEvent> = _events.asSharedFlow()

    private data class Draft(val name: String, val content: String, val tags: List<String>)

    private var lastSaved: Draft? = null
    private var saveJob: Job? = null
    private var retryJob: Job? = null
    private var saving = false
    private var pendingSave = false

    init {
        require(blockId.isNotBlank()) { "Block id is required" }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            when (val result = repository.getBlock(blockId)) {
                is ApiResult.Success -> {
                    val block = result.data
                    lastSaved = Draft(block.name, block.content, block.tags)
                    _state.value = _state.value.copy(
                        loading = false,
                        block = block,
                        name = block.name,
                        content = block.content,
                        tags = block.tags,
                        saveStatus = SaveStatus.IDLE,
                    )
                }

                is ApiResult.Failure -> _state.value = _state.value.copy(loading = false, error = result.message)
            }
        }
    }

    fun onNameChange(name: String) {
        _state.value = _state.value.copy(name = name)
        scheduleSave()
    }

    fun onContentChange(content: String) {
        _state.value = _state.value.copy(content = content)
        scheduleSave()
    }

    fun addTag(raw: String) {
        val next = Tags.addTag(_state.value.tags, raw)
        if (next == _state.value.tags) return
        _state.value = _state.value.copy(tags = next)
        scheduleSave()
    }

    fun removeTag(tag: String) {
        _state.value = _state.value.copy(tags = _state.value.tags.filterNot { it == tag })
        scheduleSave()
    }

    fun toggleFavorite() {
        val block = _state.value.block ?: return
        val next = !block.favorite
        _state.value = _state.value.copy(block = block.copy(favorite = next))
        viewModelScope.launch {
            when (val result = repository.updateBlock(block.id, UpdateBlockRequest(favorite = next))) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(block = result.data)
                    notifier.show(if (next) "Added to favorites" else "Removed from favorites")
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(block = block)
                    notifier.show(result.message)
                }
            }
        }
    }

    fun delete() {
        val block = _state.value.block ?: return
        if (_state.value.deleting) return
        viewModelScope.launch {
            _state.value = _state.value.copy(deleting = true)
            when (val result = repository.deleteBlock(block.id)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(deleting = false)
                    notifier.show("Block deleted")
                    _events.tryEmit(BlockEditorEvent.Deleted)
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(deleting = false)
                    notifier.show(result.message)
                }
            }
        }
    }

    fun notify(message: String) = notifier.show(message)

    fun retrySave() {
        viewModelScope.launch { saveInternal() }
    }

    fun flush(onDone: () -> Unit) {
        if (!saving) saveJob?.cancel()
        if (draft() == lastSaved) {
            onDone()
            return
        }
        viewModelScope.launch {
            while (saving) delay(25)
            if (saveInternal()) onDone() else notifier.show("Couldn't save this block. Check your connection and try again.")
        }
    }

    private fun draft(): Draft = Draft(_state.value.name, _state.value.content, _state.value.tags)

    private fun scheduleSave() {
        if (_state.value.loading) return
        retryJob?.cancel()
        if (saving) {
            pendingSave = true
            return
        }
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(800)
            saveInternal()
        }
    }

    private suspend fun saveInternal(): Boolean {
        if (saving) return false
        val block = _state.value.block ?: return true
        val snapshot = draft()
        if (snapshot == lastSaved) {
            _state.value = _state.value.copy(saveStatus = SaveStatus.SAVED)
            return true
        }
        saving = true
        _state.value = _state.value.copy(saveStatus = SaveStatus.SAVING)
        val result = repository.updateBlock(
            block.id,
            UpdateBlockRequest(
                name = snapshot.name.ifBlank { "Untitled block" },
                content = snapshot.content,
                tags = snapshot.tags,
            ),
        )
        val ok = when (result) {
            is ApiResult.Success -> {
                lastSaved = snapshot
                _state.value = _state.value.copy(
                    saveStatus = SaveStatus.SAVED,
                    block = result.data.copy(favorite = _state.value.block?.favorite ?: result.data.favorite),
                )
                true
            }

            is ApiResult.Failure -> {
                _state.value = _state.value.copy(saveStatus = SaveStatus.ERROR)
                if (result.retryable) {
                    retryJob?.cancel()
                    retryJob = viewModelScope.launch {
                        delay(2500)
                        if (draft() != lastSaved) saveInternal()
                    }
                }
                false
            }
        }
        saving = false
        if (pendingSave) {
            pendingSave = false
            scheduleSave()
        }
        return ok
    }
}
