package com.lexora.app.feature.prompts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.repository.WorkspaceRepository
import com.lexora.app.core.util.Time
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PromptsEvent {
    data class Created(val id: String) : PromptsEvent
    data class Message(val text: String) : PromptsEvent
}

@HiltViewModel
class PromptsViewModel @Inject constructor(
    private val repository: WorkspaceRepository,
) : ViewModel() {
    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val prompts: List<Prompt> = emptyList(),
        val projects: List<Project> = emptyList(),
        val query: String = "",
        val archivedOnly: Boolean = false,
        val loadingMore: Boolean = false,
        val endReached: Boolean = false,
        val creating: Boolean = false,
        val createError: String? = null,
    ) {
        val visible: List<Prompt>
            get() {
                val term = query.trim().lowercase()
                if (term.isEmpty()) return prompts
                return prompts.filter { prompt ->
                    prompt.title.lowercase().contains(term) ||
                        prompt.content.lowercase().contains(term) ||
                        prompt.tags.any { it.contains(term) }
                }
            }
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<PromptsEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<PromptsEvent> = _events.asSharedFlow()

    private var cursor: Long? = null
    private var projectsLoaded = false

    init {
        load(reset = true)
        loadProjects()
    }

    fun load(reset: Boolean = true, silent: Boolean = false) {
        if (_state.value.loadingMore) return
        viewModelScope.launch {
            if (reset) {
                if (silent) {
                    _state.value = _state.value.copy(refreshing = true)
                } else {
                    _state.value = _state.value.copy(loading = true, error = null)
                }
            } else {
                if (_state.value.endReached || _state.value.loadingMore) return@launch
                _state.value = _state.value.copy(loadingMore = true)
            }

            val includeArchived = _state.value.archivedOnly
            val requestCursor = if (reset) null else cursor
            when (
                val result = repository.listPrompts(
                    includeArchived = includeArchived,
                    limit = PAGE_SIZE,
                    cursor = requestCursor,
                )
            ) {
                is ApiResult.Success -> {
                    val page = if (includeArchived) result.data.filter { it.archived } else result.data
                    val merged = if (reset) page else (_state.value.prompts + page).distinctBy { it.id }
                    cursor = page.lastOrNull()?.let { Time.cursorFor(it.createdAt) } ?: cursor
                    val end = result.data.size < PAGE_SIZE
                    _state.value = _state.value.copy(
                        loading = false,
                        refreshing = false,
                        loadingMore = false,
                        error = null,
                        prompts = merged,
                        endReached = end,
                    )
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(
                        loading = false,
                        refreshing = false,
                        loadingMore = false,
                        error = result.message,
                    )
                    if (result.unauthorized) _events.tryEmit(PromptsEvent.Message(result.message))
                }
            }
        }
    }

    fun refreshSilently() {
        if (_state.value.loading) return
        load(reset = true, silent = true)
    }

    fun loadMore() {
        if (_state.value.loading || _state.value.refreshing) return
        load(reset = false)
    }

    fun setQuery(query: String) {
        _state.value = _state.value.copy(query = query)
    }

    fun setArchivedOnly(archivedOnly: Boolean) {
        if (_state.value.archivedOnly == archivedOnly) return
        cursor = null
        _state.value = _state.value.copy(archivedOnly = archivedOnly, prompts = emptyList(), endReached = false)
        load(reset = true)
    }

    fun clearCreateError() {
        _state.value = _state.value.copy(createError = null)
    }

    fun create(projectId: String, title: String) {
        if (_state.value.creating) return
        if (title.isBlank()) {
            _state.value = _state.value.copy(createError = "Enter a title for the prompt.")
            return
        }
        if (projectId.isBlank()) {
            _state.value = _state.value.copy(createError = "Create a project first to hold your prompts.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(creating = true, createError = null)
            when (val result = repository.createPrompt(projectId, title)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(creating = false)
                    _events.tryEmit(PromptsEvent.Created(result.data.id))
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(creating = false, createError = result.message)
                }
            }
        }
    }

    private fun loadProjects() {
        if (projectsLoaded) return
        viewModelScope.launch {
            coroutineScope {
                val result = async { repository.listProjects(includeArchived = true, limit = 100) }
                when (val projects = result.await()) {
                    is ApiResult.Success -> {
                        projectsLoaded = true
                        _state.value = _state.value.copy(projects = projects.data)
                    }

                    is ApiResult.Failure -> _state.value = _state.value.copy(projects = emptyList())
                }
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 50
    }
}
