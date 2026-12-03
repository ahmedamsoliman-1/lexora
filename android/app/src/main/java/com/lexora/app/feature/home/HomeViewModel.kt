package com.lexora.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.model.Block
import com.lexora.app.core.model.Project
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
class HomeViewModel @Inject constructor(
    private val repository: WorkspaceRepository,
) : ViewModel() {
    data class UiState(
        val loading: Boolean = true,
        val error: String? = null,
        val prompts: List<Prompt> = emptyList(),
        val projects: List<Project> = emptyList(),
        val blocks: List<Block> = emptyList(),
        val truncated: Boolean = false,
    ) {
        val activeProjects: List<Project> get() = projects.filter { !it.archived }
        val pinnedProjects: List<Project> get() = activeProjects.filter { it.pinned }.take(5)
        val recentPrompts: List<Prompt> get() = prompts.take(5)
        val favoriteCount: Int get() = prompts.count { it.favorite } + blocks.count { it.favorite }
        val archivedProjectCount: Int get() = projects.size - activeProjects.size
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            coroutineScope {
                val projects = async { repository.listProjects(includeArchived = true, limit = 200) }
                val prompts = async { repository.listPrompts(limit = 200) }
                val blocks = async { repository.listBlocks(limit = 200) }
                val projectResult = projects.await()
                val promptResult = prompts.await()
                val blockResult = blocks.await()

                val failure = listOf(projectResult, promptResult, blockResult)
                    .filterIsInstance<ApiResult.Failure>()
                    .firstOrNull()
                if (failure != null) {
                    _state.value = _state.value.copy(loading = false, error = failure.message)
                    return@coroutineScope
                }

                val promptList = (promptResult as ApiResult.Success).data
                val projectList = (projectResult as ApiResult.Success).data
                val blockList = (blockResult as ApiResult.Success).data
                _state.value = UiState(
                    loading = false,
                    error = null,
                    prompts = promptList,
                    projects = projectList,
                    blocks = blockList,
                    truncated = promptList.size >= 200 || projectList.size >= 200 || blockList.size >= 200,
                )
            }
        }
    }
}
