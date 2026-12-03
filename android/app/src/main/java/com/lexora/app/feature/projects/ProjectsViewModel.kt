package com.lexora.app.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.UpdateProjectRequest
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

sealed interface ProjectsEvent {
    data object Saved : ProjectsEvent
}

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val repository: WorkspaceRepository,
    private val notifier: Notifier,
) : ViewModel() {
    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val projects: List<Project> = emptyList(),
        val mutating: Boolean = false,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<ProjectsEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ProjectsEvent> = _events.asSharedFlow()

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
            when (val result = repository.listProjects(includeArchived = true, limit = 200)) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    loading = false,
                    refreshing = false,
                    error = null,
                    projects = result.data,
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

    fun create(name: String, description: String) {
        if (_state.value.mutating) return
        if (name.isBlank()) {
            notifier.show("Enter a project name.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(mutating = true)
            when (val result = repository.createProject(name, description)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        mutating = false,
                        projects = listOf(result.data) + _state.value.projects,
                    )
                    notifier.show("Project created")
                    _events.tryEmit(ProjectsEvent.Saved)
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(mutating = false)
                    notifier.show(result.message)
                }
            }
        }
    }

    fun update(id: String, name: String, description: String) {
        if (_state.value.mutating) return
        viewModelScope.launch {
            _state.value = _state.value.copy(mutating = true)
            when (
                val result = repository.updateProject(
                    id,
                    UpdateProjectRequest(name = name.trim(), description = description.trim()),
                )
            ) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        mutating = false,
                        projects = _state.value.projects.map { if (it.id == id) result.data else it },
                    )
                    notifier.show("Project updated")
                    _events.tryEmit(ProjectsEvent.Saved)
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(mutating = false)
                    notifier.show(result.message)
                }
            }
        }
    }

    private companion object {
        const val TAG = "ProjectsViewModel"
    }
}
