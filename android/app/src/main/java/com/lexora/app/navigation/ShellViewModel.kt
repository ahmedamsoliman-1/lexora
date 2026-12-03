package com.lexora.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.repository.WorkspaceRepository
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.Prompt
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ShellViewModel @Inject constructor(
    private val repository: WorkspaceRepository,
) : ViewModel() {
    data class UiState(
        val projects: List<Project> = emptyList(),
        val prompts: List<Prompt> = emptyList(),
        val loading: Boolean = false,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var job: Job? = null

    fun refresh() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            coroutineScope {
                val projects = async { repository.listProjects(includeArchived = true, limit = 100) }
                val prompts = async { repository.listPrompts(limit = 30) }
                val projectsResult = projects.await()
                val promptsResult = prompts.await()
                _state.value = UiState(
                    projects = (projectsResult as? ApiResult.Success)?.data ?: _state.value.projects,
                    prompts = (promptsResult as? ApiResult.Success)?.data ?: _state.value.prompts,
                    loading = false,
                )
            }
        }
    }
}
