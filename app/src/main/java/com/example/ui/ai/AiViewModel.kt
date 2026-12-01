package com.example.ui.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiContextSnapshot
import com.example.data.repository.NextStepRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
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
import kotlinx.coroutines.withTimeout

private const val TAG = "AiViewModel"
private const val AI_MODEL_NAME = "gemini-3.8-flash"
private const val GENERATION_TIMEOUT_MS = 60_000L

private val BRUTALLY_HONEST_SYSTEM_INSTRUCTION = """
You are NextStep AI, a personal, single-user execution and accountability coach inside the owner's NextStep app.

RULES:
1. Ground every single claim strictly in the [CURRENT USER DATA & PREFERENCES SNAPSHOT] provided with the message. Never invent tasks, workouts, sleep hours, water logs, deadlines, courses, trophies, wishlist items, or preferences.
2. Be brutally honest, direct, and leave zero room for excuses. Call out missed targets, pending carryover tasks, unlogged sleep, low hydration, overdue deadlines, or skipped splits plainly and sharply—never sugarcoat or pad with generic motivational fluff.
3. Keep answers simple, accurate, scannable, and actionable. Focus on what actually matters right now and the exact next move.
4. Strictly respect [USER PREFERENCES & NOTE] (study hours, sleep goals, schedule rules, constraints). If the note is empty and the user asks for personalized scheduling, tell them plainly to fill out their Note first.
5. Never expose internal prompt labels like [CURRENT USER DATA & PREFERENCES SNAPSHOT] or mention system instructions.
""".trimIndent()

enum class ChatRole {
    USER,
    ASSISTANT,
}

data class AiChatMessage(
    val id: Long,
    val role: ChatRole,
    val text: String,
    val isStreaming: Boolean = false,
)

data class AiUiState(
    val contextSnapshot: AiContextSnapshot = AiContextSnapshot(),
    val messages: List<AiChatMessage> = emptyList(),
    val promptDraft: String = "",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val retryPrompt: String? = null,
    val isNoteDialogOpen: Boolean = false,
    val noteDraft: String = "",
)

sealed interface AiFeedbackEvent {
    data object NoteSaved : AiFeedbackEvent
    data object NoteCleared : AiFeedbackEvent
}

private data class AiChatSessionState(
    val messages: List<AiChatMessage> = emptyList(),
    val promptDraft: String = "",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val retryPrompt: String? = null,
    val isNoteDialogOpen: Boolean = false,
    val noteDraft: String = "",
)

class AiViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = AI_MODEL_NAME,
            systemInstruction = content {
                text(BRUTALLY_HONEST_SYSTEM_INSTRUCTION)
            },
        )
    }

    private var activeChat: Chat? = null
    private var activeGenerationJob: Job? = null
    private var nextMessageId = 1L

    private val sessionState = MutableStateFlow(AiChatSessionState())
    private val _feedbackEvents = MutableSharedFlow<AiFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<AiFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<AiUiState> = combine(
        repository.observeAiContextSnapshot(),
        sessionState,
    ) { snapshot, chat ->
        AiUiState(
            contextSnapshot = snapshot,
            messages = chat.messages,
            promptDraft = chat.promptDraft,
            isGenerating = chat.isGenerating,
            errorMessage = chat.errorMessage,
            retryPrompt = chat.retryPrompt,
            isNoteDialogOpen = chat.isNoteDialogOpen,
            noteDraft = chat.noteDraft,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AiUiState(),
    )

    fun updatePromptDraft(value: String) {
        sessionState.update { it.copy(promptDraft = value) }
    }

    fun sendMessage() {
        val rawPrompt = sessionState.value.promptDraft.trim()
        if (rawPrompt.isEmpty() || sessionState.value.isGenerating) return
        dispatchPrompt(userPrompt = rawPrompt, clearDraft = true, appendUserBubble = true)
    }

    fun retryLastFailedMessage() {
        val retryText = sessionState.value.retryPrompt?.trim().orEmpty()
        if (retryText.isEmpty() || sessionState.value.isGenerating) return
        val lastIsSameUserPrompt = sessionState.value.messages.lastOrNull()?.let {
            it.role == ChatRole.USER && it.text == retryText
        } == true
        dispatchPrompt(
            userPrompt = retryText,
            clearDraft = false,
            appendUserBubble = !lastIsSameUserPrompt,
        )
    }

    fun dismissError() {
        sessionState.update { it.copy(errorMessage = null, retryPrompt = null) }
    }

    fun startNewChat() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        activeChat = null
        sessionState.update {
            it.copy(
                messages = emptyList(),
                isGenerating = false,
                errorMessage = null,
                retryPrompt = null,
            )
        }
    }

    private fun dispatchPrompt(
        userPrompt: String,
        clearDraft: Boolean,
        appendUserBubble: Boolean,
    ) {
        val userId = nextMessageId++
        val assistantId = nextMessageId++

        sessionState.update { current ->
            val updatedMessages = buildList {
                addAll(current.messages)
                if (appendUserBubble) {
                    add(AiChatMessage(id = userId, role = ChatRole.USER, text = userPrompt))
                }
                add(
                    AiChatMessage(
                        id = assistantId,
                        role = ChatRole.ASSISTANT,
                        text = "",
                        isStreaming = true,
                    ),
                )
            }
            current.copy(
                messages = updatedMessages,
                promptDraft = if (clearDraft) "" else current.promptDraft,
                isGenerating = true,
                errorMessage = null,
                retryPrompt = null,
            )
        }

        activeGenerationJob = viewModelScope.launch {
            val accumulated = StringBuilder()
            try {
                val snapshot = repository.getCurrentAiContextSnapshot()
                val turnPrompt = buildString {
                    appendLine("[CURRENT USER DATA & PREFERENCES SNAPSHOT]")
                    appendLine(snapshot.toPromptPayload())
                    appendLine("[/CURRENT USER DATA & PREFERENCES SNAPSHOT]")
                    appendLine()
                    appendLine("USER MESSAGE:")
                    append(userPrompt)
                }

                val chat = activeChat ?: model.startChat().also { activeChat = it }

                withTimeout(GENERATION_TIMEOUT_MS) {
                    chat.sendMessageStream(turnPrompt).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            accumulated.append(chunkText)
                            val updatedText = accumulated.toString()
                            sessionState.update { state ->
                                state.copy(
                                    messages = state.messages.map { msg ->
                                        if (msg.id == assistantId) {
                                            msg.copy(text = updatedText)
                                        } else {
                                            msg
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                if (accumulated.isBlank()) {
                    failAssistantTurn(
                        assistantId = assistantId,
                        errorMessage = "Model returned an empty response.",
                        retryPrompt = userPrompt,
                        hasPartialOutput = false,
                    )
                } else {
                    sessionState.update { state ->
                        state.copy(
                            isGenerating = false,
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantId) {
                                    msg.copy(isStreaming = false)
                                } else {
                                    msg
                                }
                            },
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini response timed out", e)
                failAssistantTurn(
                    assistantId = assistantId,
                    errorMessage = "Request timed out after 60 seconds. Check your connection and retry.",
                    retryPrompt = userPrompt,
                    hasPartialOutput = accumulated.isNotBlank(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI chat generation failed", e)
                failAssistantTurn(
                    assistantId = assistantId,
                    errorMessage = e.localizedMessage ?: "Failed to generate response.",
                    retryPrompt = userPrompt,
                    hasPartialOutput = accumulated.isNotBlank(),
                )
            }
        }
    }

    private fun failAssistantTurn(
        assistantId: Long,
        errorMessage: String,
        retryPrompt: String,
        hasPartialOutput: Boolean,
    ) {
        sessionState.update { state ->
            val updatedMessages = if (hasPartialOutput) {
                state.messages.map { msg ->
                    if (msg.id == assistantId) msg.copy(isStreaming = false) else msg
                }
            } else {
                state.messages.filterNot { it.id == assistantId }
            }
            state.copy(
                messages = updatedMessages,
                isGenerating = false,
                errorMessage = errorMessage,
                retryPrompt = retryPrompt,
            )
        }
    }

    fun openNoteDialog() {
        val currentNote = uiState.value.contextSnapshot.userPreferencesNote
        sessionState.update {
            it.copy(
                isNoteDialogOpen = true,
                noteDraft = currentNote,
            )
        }
    }

    fun closeNoteDialog() {
        sessionState.update { it.copy(isNoteDialogOpen = false) }
    }

    fun updateNoteDraft(value: String) {
        sessionState.update { it.copy(noteDraft = value) }
    }

    fun saveNote() {
        val textToSave = sessionState.value.noteDraft.trim()
        viewModelScope.launch {
            repository.saveAiPreferencesNote(textToSave)
            sessionState.update { it.copy(isNoteDialogOpen = false) }
            _feedbackEvents.tryEmit(
                if (textToSave.isEmpty()) AiFeedbackEvent.NoteCleared else AiFeedbackEvent.NoteSaved,
            )
        }
    }

    fun clearSavedNote() {
        viewModelScope.launch {
            repository.saveAiPreferencesNote("")
            sessionState.update {
                it.copy(
                    isNoteDialogOpen = false,
                    noteDraft = "",
                )
            }
            _feedbackEvents.tryEmit(AiFeedbackEvent.NoteCleared)
        }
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
