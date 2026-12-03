package com.lexora.app.feature.prompts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.model.ResolvedPrompt
import com.lexora.app.core.model.UpdatePromptRequest
import com.lexora.app.core.model.WritingIssue
import com.lexora.app.core.network.ApiResult
import com.lexora.app.core.prefs.EditorWidth
import com.lexora.app.core.prefs.LineHeight
import com.lexora.app.core.prefs.Preferences
import com.lexora.app.core.prefs.PreferencesRepository
import com.lexora.app.core.repository.WorkspaceRepository
import com.lexora.app.core.ui.Notifier
import com.lexora.app.core.util.Tags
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

enum class SaveStatus { IDLE, SAVING, SAVED, ERROR }
enum class WritingStatus { IDLE, CHECKING, ISSUES, CLEAN, UNAVAILABLE, DISABLED }

sealed interface PromptEditorEvent {
    data object Deleted : PromptEditorEvent
}

@HiltViewModel
class PromptEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WorkspaceRepository,
    preferencesRepository: PreferencesRepository,
    private val notifier: Notifier,
) : ViewModel() {
    private val promptId: String = savedStateHandle.get<String>("id").orEmpty()

    data class UiState(
        val loading: Boolean = true,
        val error: String? = null,
        val prompt: Prompt? = null,
        val title: String = "",
        val content: String = "",
        val tags: List<String> = emptyList(),
        val saveStatus: SaveStatus = SaveStatus.IDLE,
        val writingStatus: WritingStatus = WritingStatus.IDLE,
        val issues: List<WritingIssue> = emptyList(),
        val deleting: Boolean = false,
        val resolveOpen: Boolean = false,
        val resolving: Boolean = false,
        val resolveError: String? = null,
        val resolved: ResolvedPrompt? = null,
        val resolvedPreview: String = "",
        val variables: Map<String, String> = emptyMap(),
        val editorFontSize: Int = 16,
        val lineHeight: LineHeight = LineHeight.NORMAL,
        val editorWidth: EditorWidth = EditorWidth.COMFORTABLE,
        val autoCheckWriting: Boolean = true,
        val writingLanguage: String = "en-US",
    ) {
        val dirtyWordCount: Int
            get() {
                val text = content.trim()
                return if (text.isEmpty()) 0 else text.split(Regex("\\s+")).size
            }
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<PromptEditorEvent>(extraBufferCapacity = 2)
    val events: SharedFlow<PromptEditorEvent> = _events.asSharedFlow()

    private data class Draft(val title: String, val content: String, val tags: List<String>)

    private var lastSaved: Draft? = null
    private var saveJob: Job? = null
    private var saving = false
    private var pendingSave = false
    private var retryJob: Job? = null
    private var writingJob: Job? = null
    private var resolveJob: Job? = null

    init {
        require(promptId.isNotBlank()) { "Prompt id is required" }
        load()
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _state.value = _state.value.copy(
                    editorFontSize = prefs.editorFontSize,
                    lineHeight = prefs.lineHeight,
                    editorWidth = prefs.editorWidth,
                    autoCheckWriting = prefs.autoCheckWriting,
                    writingLanguage = prefs.writingLanguage,
                )
                if (!prefs.autoCheckWriting) {
                    writingJob?.cancel()
                    _state.value = _state.value.copy(
                        writingStatus = WritingStatus.DISABLED,
                        issues = emptyList(),
                    )
                } else if (_state.value.writingStatus == WritingStatus.DISABLED) {
                    _state.value = _state.value.copy(writingStatus = WritingStatus.IDLE)
                    scheduleWritingCheck()
                }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            when (val result = repository.getPrompt(promptId)) {
                is ApiResult.Success -> {
                    val prompt = result.data
                    lastSaved = Draft(prompt.title, prompt.content, prompt.tags)
                    _state.value = _state.value.copy(
                        loading = false,
                        prompt = prompt,
                        title = prompt.title,
                        content = prompt.content,
                        tags = prompt.tags,
                        saveStatus = SaveStatus.IDLE,
                    )
                    scheduleWritingCheck()
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(loading = false, error = result.message)
                }
            }
        }
    }

    fun onTitleChange(title: String) {
        _state.value = _state.value.copy(title = title)
        scheduleSave()
    }

    fun onContentChange(content: String) {
        _state.value = _state.value.copy(
            content = content,
            issues = emptyList(),
            writingStatus = if (_state.value.autoCheckWriting) WritingStatus.IDLE else WritingStatus.DISABLED,
        )
        scheduleSave()
        scheduleWritingCheck()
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

    fun retrySave() {
        viewModelScope.launch { saveInternal() }
    }

    fun flush(onDone: () -> Unit) {
        if (!saving) saveJob?.cancel()
        val snapshot = draft()
        if (snapshot == lastSaved) {
            onDone()
            return
        }
        viewModelScope.launch {
            while (saving) delay(25)
            val ok = saveInternal()
            if (ok) {
                onDone()
            } else {
                notifier.show("Couldn't save your changes. Check your connection and tap Save to retry.")
            }
        }
    }

    fun toggleFavorite() {
        val prompt = _state.value.prompt ?: return
        val next = !prompt.favorite
        _state.value = _state.value.copy(prompt = prompt.copy(favorite = next))
        viewModelScope.launch {
            when (val result = repository.updatePrompt(prompt.id, UpdatePromptRequest(favorite = next))) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(prompt = result.data)
                    notifier.show(if (next) "Added to favorites" else "Removed from favorites")
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(prompt = prompt)
                    notifier.show(result.message)
                }
            }
        }
    }

    fun toggleArchived() {
        val prompt = _state.value.prompt ?: return
        val next = !prompt.archived
        viewModelScope.launch {
            when (val result = repository.updatePrompt(prompt.id, UpdatePromptRequest(archived = next))) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(prompt = result.data)
                    notifier.show(if (next) "Prompt archived" else "Prompt restored")
                }

                is ApiResult.Failure -> notifier.show(result.message)
            }
        }
    }

    fun delete() {
        val prompt = _state.value.prompt ?: return
        if (_state.value.deleting) return
        viewModelScope.launch {
            _state.value = _state.value.copy(deleting = true)
            when (val result = repository.deletePrompt(prompt.id)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(deleting = false)
                    notifier.show("Prompt deleted")
                    _events.tryEmit(PromptEditorEvent.Deleted)
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(deleting = false)
                    notifier.show(result.message)
                }
            }
        }
    }

    fun notify(message: String) {
        notifier.show(message)
    }

    fun openResolve() {
        _state.value = _state.value.copy(
            resolveOpen = true,
            resolving = true,
            resolveError = null,
            resolved = null,
            resolvedPreview = "",
            variables = emptyMap(),
        )
        viewModelScope.launch {
            when (val result = repository.resolvePrompt(promptId, emptyMap())) {
                is ApiResult.Success -> {
                    val variables = result.data.detectedVariables.associate { it.name to (it.defaultValue ?: "") }
                    _state.value = _state.value.copy(
                        resolving = false,
                        resolved = result.data,
                        resolvedPreview = result.data.content,
                        variables = variables,
                    )
                    if (variables.isNotEmpty()) {
                        resolveWithVariables(variables)
                    }
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(
                        resolving = false,
                        resolveError = result.message,
                    )
                }
            }
        }
    }

    fun closeResolve() {
        resolveJob?.cancel()
        _state.value = _state.value.copy(resolveOpen = false)
    }

    fun setVariable(name: String, value: String) {
        val variables = _state.value.variables + (name to value)
        _state.value = _state.value.copy(variables = variables)
        resolveJob?.cancel()
        resolveJob = viewModelScope.launch {
            delay(250)
            resolveWithVariables(variables)
        }
    }

    fun recheckWriting() {
        writingJob?.cancel()
        viewModelScope.launch { performWritingCheck() }
    }

    fun ignoreIssue(id: String) {
        _state.value = _state.value.copy(
            issues = _state.value.issues.filterNot { it.id == id },
            writingStatus = if (_state.value.issues.size <= 1) WritingStatus.CLEAN else WritingStatus.ISSUES,
        )
    }

    fun ignoreAllIssues() {
        _state.value = _state.value.copy(issues = emptyList(), writingStatus = WritingStatus.CLEAN)
    }

    fun applyIssue(issue: WritingIssue, replacement: String) {
        val content = _state.value.content
        val start = issue.offset.coerceIn(0, content.length)
        val end = (issue.offset + issue.length).coerceIn(start, content.length)
        if (start == end) return
        val updated = content.replaceRange(start, end, replacement)
        _state.value = _state.value.copy(
            content = updated,
            issues = _state.value.issues.filterNot { it.id == issue.id },
            writingStatus = WritingStatus.IDLE,
        )
        scheduleSave()
        scheduleWritingCheck()
    }

    private fun resolveWithVariables(variables: Map<String, String>) {
        viewModelScope.launch {
            _state.value = _state.value.copy(resolving = true, resolveError = null)
            when (val result = repository.resolvePrompt(promptId, variables)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        resolving = false,
                        resolved = result.data,
                        resolvedPreview = result.data.content,
                    )
                }

                is ApiResult.Failure -> {
                    _state.value = _state.value.copy(resolving = false, resolveError = result.message)
                }
            }
        }
    }

    private fun draft(): Draft = Draft(
        title = _state.value.title,
        content = _state.value.content,
        tags = _state.value.tags,
    )

    private fun scheduleSave() {
        if (_state.value.loading) return
        retryJob?.cancel()
        if (saving) {
            pendingSave = true
            return
        }
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(AUTOSAVE_DELAY)
            saveInternal()
        }
    }

    private suspend fun saveInternal(): Boolean {
        if (saving) return false
        val prompt = _state.value.prompt ?: return true
        val snapshot = draft()
        if (snapshot == lastSaved) {
            _state.value = _state.value.copy(saveStatus = SaveStatus.SAVED)
            return true
        }
        saving = true
        _state.value = _state.value.copy(saveStatus = SaveStatus.SAVING)
        val result = repository.updatePrompt(
            prompt.id,
            UpdatePromptRequest(
                title = snapshot.title.ifBlank { "Untitled prompt" },
                content = snapshot.content,
                tags = snapshot.tags,
            ),
        )
        val ok = when (result) {
            is ApiResult.Success -> {
                lastSaved = snapshot
                _state.value = _state.value.copy(
                    saveStatus = SaveStatus.SAVED,
                    prompt = result.data.copy(favorite = _state.value.prompt?.favorite ?: result.data.favorite),
                )
                true
            }

            is ApiResult.Failure -> {
                _state.value = _state.value.copy(saveStatus = SaveStatus.ERROR)
                if (result.retryable) {
                    retryJob?.cancel()
                    retryJob = viewModelScope.launch {
                        delay(RETRY_DELAY)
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

    private fun scheduleWritingCheck() {
        if (!_state.value.autoCheckWriting) return
        writingJob?.cancel()
        writingJob = viewModelScope.launch {
            delay(WRITING_DELAY)
            performWritingCheck()
        }
    }

    private suspend fun performWritingCheck() {
        val content = _state.value.content
        if (content.isBlank()) {
            _state.value = _state.value.copy(issues = emptyList(), writingStatus = WritingStatus.CLEAN)
            return
        }
        if (content.length > MAX_WRITING_CHARS) {
            _state.value = _state.value.copy(writingStatus = WritingStatus.UNAVAILABLE)
            return
        }
        _state.value = _state.value.copy(writingStatus = WritingStatus.CHECKING)
        when (val result = repository.checkWriting(content, _state.value.writingLanguage)) {
            is ApiResult.Success -> {
                _state.value = _state.value.copy(
                    issues = result.data.issues,
                    writingStatus = if (result.data.issues.isEmpty()) WritingStatus.CLEAN else WritingStatus.ISSUES,
                )
            }

            is ApiResult.Failure -> {
                _state.value = _state.value.copy(
                    writingStatus = WritingStatus.UNAVAILABLE,
                    issues = emptyList(),
                )
            }
        }
    }

    private companion object {
        const val AUTOSAVE_DELAY = 800L
        const val RETRY_DELAY = 2500L
        const val WRITING_DELAY = 800L
        const val MAX_WRITING_CHARS = 50_000
    }
}
