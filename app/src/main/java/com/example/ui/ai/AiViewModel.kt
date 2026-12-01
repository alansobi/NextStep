package com.example.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiContextSnapshot
import com.example.data.repository.NextStepRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AiContextSectionId {
    PREFERENCES_NOTE,
    TODAY_HYDRATION,
    ACADEMICS,
    FITNESS_SLEEP,
    VAULT_WISHLIST,
}

data class AiUiState(
    val contextSnapshot: AiContextSnapshot = AiContextSnapshot(),
    val isNoteDialogOpen: Boolean = false,
    val noteDraft: String = "",
    val expandedSections: Set<AiContextSectionId> = AiContextSectionId.entries.toSet(),
    val showRawPayload: Boolean = false,
)

sealed interface AiFeedbackEvent {
    data object NoteSaved : AiFeedbackEvent
    data object NoteCleared : AiFeedbackEvent
    data object ContextCopied : AiFeedbackEvent
}

private data class AiDraftState(
    val isNoteDialogOpen: Boolean = false,
    val noteDraft: String = "",
    val expandedSections: Set<AiContextSectionId> = AiContextSectionId.entries.toSet(),
    val showRawPayload: Boolean = false,
)

class AiViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private val draftState = MutableStateFlow(AiDraftState())
    private val _feedbackEvents = MutableSharedFlow<AiFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<AiFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<AiUiState> = combine(
        repository.observeAiContextSnapshot(),
        draftState,
    ) { snapshot, draft ->
        AiUiState(
            contextSnapshot = snapshot,
            isNoteDialogOpen = draft.isNoteDialogOpen,
            noteDraft = draft.noteDraft,
            expandedSections = draft.expandedSections,
            showRawPayload = draft.showRawPayload,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AiUiState(),
    )

    fun openNoteDialog() {
        val currentNote = uiState.value.contextSnapshot.userPreferencesNote
        draftState.update {
            it.copy(
                isNoteDialogOpen = true,
                noteDraft = currentNote,
            )
        }
    }

    fun closeNoteDialog() {
        draftState.update { it.copy(isNoteDialogOpen = false) }
    }

    fun updateNoteDraft(value: String) {
        draftState.update { it.copy(noteDraft = value) }
    }

    fun saveNote() {
        val textToSave = draftState.value.noteDraft.trim()
        viewModelScope.launch {
            repository.saveAiPreferencesNote(textToSave)
            draftState.update { it.copy(isNoteDialogOpen = false) }
            _feedbackEvents.tryEmit(
                if (textToSave.isEmpty()) AiFeedbackEvent.NoteCleared else AiFeedbackEvent.NoteSaved,
            )
        }
    }

    fun clearSavedNote() {
        viewModelScope.launch {
            repository.saveAiPreferencesNote("")
            draftState.update {
                it.copy(
                    isNoteDialogOpen = false,
                    noteDraft = "",
                )
            }
            _feedbackEvents.tryEmit(AiFeedbackEvent.NoteCleared)
        }
    }

    fun toggleSection(sectionId: AiContextSectionId) {
        draftState.update { state ->
            val updated = if (sectionId in state.expandedSections) {
                state.expandedSections - sectionId
            } else {
                state.expandedSections + sectionId
            }
            state.copy(expandedSections = updated)
        }
    }

    fun toggleRawPayload() {
        draftState.update { it.copy(showRawPayload = !it.showRawPayload) }
    }

    fun notifyContextCopied() {
        _feedbackEvents.tryEmit(AiFeedbackEvent.ContextCopied)
    }

    companion object {
        fun factory(repository: NextStepRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AiViewModel(repository) as T
                }
            }
    }
}
