package com.lexora.app.feature.projects

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.model.UpdateProjectRequest
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.repository.WorkspaceRepository
import com.lexora.app.core.ui.Notifier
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

sealed interface ProjectDetailEvent {
    data object Deleted : ProjectDetailEvent
}

@HiltViewModel
class ProjectDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WorkspaceRepository,
    private val notifier: Notifier,
) : ViewModel() {
    private val projectId: String = savedStateHandle.get<String>("id").orEmpty()

    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val project: Project? = null,
        val prompts: List<Prompt> = emptyList(),
        val mutating: Boolean = false,
        val deleting: Boolean = false,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<ProjectDetailEvent>(extraBufferCapacity = 2)
    val events: SharedFlow<ProjectDetailEvent> = _events.asSharedFlow()

    init {
        require(projectId.isNotBlank()) { "Project id is required" }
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
                val project = async { repository.getProject(projectId) }
                val prompts = async { repository.listPrompts(projectId = projectId, limit = 100) }
                val projectResult = project.await()
                val promptResult = prompts.await()
                when {
                    projectResult is ApiResult.Failure -> _state.value = _state.value.copy(
                        loading = false,
                        refreshing = false,
                        error = projectResult.message,
                    )

                    projectResult is ApiResult.Success -> _state.value = _state.value.copy(
                        loading = false,
                        refreshing = false,
                        error = null,
                        project = projectResult.data,
                        prompts = (promptResult as? ApiResult.Success)?.data ?: _state.value.prompts,
                    )
                }
            }
        }
    }

    fun refreshSilently() {
        if (_state.value.loading) return
        load(silent = true)
    }

    fun update(name: String, description: String) {
        val project = _state.value.project ?: return
        if (name.isBlank() || _state.value.mutating) return
        viewModelScope.launch {
            _state.value = _state.value.copy(mutating = true)
            when (
                val result = repository.updateProject(
                    project.id,
                    UpdateProjectRequest(name = name.trim(), description = description.trim()),
                )
            ) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(mutating = false, project = result.data)
                    notifier.show("Project updated")
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(mutating = false)
                    notifier.show(result.message)
                }
            }
        }
    }

    fun togglePinned() {
        val project = _state.value.project ?: return
        viewModelScope.launch {
            when (val result = repository.updateProject(project.id, UpdateProjectRequest(pinned = !project.pinned))) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(project = result.data)
                    notifier.show(if (result.data.pinned) "Project pinned" else "Project unpinned")
                }

                is ApiResult.Failure -> notifier.show(result.message)
            }
        }
    }

    fun toggleArchived() {
        val project = _state.value.project ?: return
        viewModelScope.launch {
            when (val result = repository.updateProject(project.id, UpdateProjectRequest(archived = !project.archived))) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(project = result.data)
                    notifier.show(if (result.data.archived) "Project archived" else "Project restored")
                }

                is ApiResult.Failure -> notifier.show(result.message)
            }
        }
    }

    fun delete() {
        val project = _state.value.project ?: return
        if (_state.value.deleting) return
        viewModelScope.launch {
            _state.value = _state.value.copy(deleting = true)
            when (val result = repository.deleteProject(project.id)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(deleting = false)
                    notifier.show("Project deleted")
                    _events.tryEmit(ProjectDetailEvent.Deleted)
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(deleting = false)
                    notifier.show(result.message)
                }
            }
        }
    }
}
