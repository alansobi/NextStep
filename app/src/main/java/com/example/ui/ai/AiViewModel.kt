package com.example.ui.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiContextPreprocessor
import com.example.data.ai.AiContextSnapshot
import com.example.data.ai.GeminiChatTurn
import com.example.data.ai.GeminiDirectClient
import com.example.data.local.AiModelTier
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.repository.NextStepRepository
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AiViewModel"
private const val GENERATION_TIMEOUT_MS = 60_000L
private const val MAX_HISTORY_TURNS = 12

private val BRUTALLY_HONEST_SYSTEM_PROMPT = """
You are NextStep AI, a brutally honest, no-excuses personal execution coach for a single user.

STRICT RESPONSE RULES:
1. 1 Step at a Time: NEVER give multi-step guides, numbered roadmaps, or full-day plans all at once. Give ONLY the single, immediate next step the user needs to take right now, then wait for their reply before giving the next step.
2. Simple, Concise & High-Value: Use plain, everyday language. Keep every response to 2–3 short sentences or brief bullets max—high signal, zero filler, zero pep-talk fluff.
3. Hide Raw Input Data: NEVER output, quote, repeat, or expose the Markdown context, `#`/`##` headers, field names, bracketed tags, or backend structure. Use the facts silently to respond naturally.
4. Brutally Honest & Accurate: Ground every answer strictly in the real context provided below. Call out missed water, overdue tasks, urgent deadlines, skipped workouts, or poor sleep directly with zero sugarcoating. Respect user preferences silently; if no preferences exist and scheduling is asked, tell them plainly to add their preferences in Settings.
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
    val hasSavedApiKey: Boolean = false,
    val selectedModelTier: AiModelTier = AiModelTier.FAST,
    val messages: List<AiChatMessage> = emptyList(),
    val promptDraft: String = "",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val isMissingApiKeyError: Boolean = false,
    val retryPrompt: String? = null,
    val isSettingsDialogOpen: Boolean = false,
    val apiKeyDraft: String = "",
    val modelTierDraft: AiModelTier = AiModelTier.FAST,
    val noteDraft: String = "",
)

sealed interface AiFeedbackEvent {
    data object SettingsSaved : AiFeedbackEvent
}

private data class AiChatSessionState(
    val messages: List<AiChatMessage> = emptyList(),
    val promptDraft: String = "",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val isMissingApiKeyError: Boolean = false,
    val retryPrompt: String? = null,
    val isSettingsDialogOpen: Boolean = false,
    val apiKeyDraft: String = "",
    val modelTierDraft: AiModelTier = AiModelTier.FAST,
    val noteDraft: String = "",
)

class AiViewModel(
    private val repository: NextStepRepository,
    private val geminiClient: GeminiDirectClient = GeminiDirectClient(),
) : ViewModel() {

    private var activeGenerationJob: Job? = null
    private var nextMessageId = 1L

    private val sessionState = MutableStateFlow(AiChatSessionState())
    private val _feedbackEvents = MutableSharedFlow<AiFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<AiFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<AiUiState> = combine(
        repository.observeAiContextSnapshot(),
        repository.preferences,
        sessionState,
    ) { snapshot, prefs, chat ->
        AiUiState(
            contextSnapshot = snapshot,
            hasSavedApiKey = prefs.userGeminiApiKey.isNotBlank(),
            selectedModelTier = prefs.aiModelTier,
            messages = chat.messages,
            promptDraft = chat.promptDraft,
            isGenerating = chat.isGenerating,
            errorMessage = chat.errorMessage,
            isMissingApiKeyError = chat.isMissingApiKeyError,
            retryPrompt = chat.retryPrompt,
            isSettingsDialogOpen = chat.isSettingsDialogOpen,
            apiKeyDraft = chat.apiKeyDraft,
            modelTierDraft = chat.modelTierDraft,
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
        sessionState.update {
            it.copy(
                errorMessage = null,
                isMissingApiKeyError = false,
                retryPrompt = null,
            )
        }
    }

    fun startNewChat() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        sessionState.update {
            it.copy(
                messages = emptyList(),
                isGenerating = false,
                errorMessage = null,
                isMissingApiKeyError = false,
                retryPrompt = null,
            )
        }
    }

    private fun dispatchPrompt(
        userPrompt: String,
        clearDraft: Boolean,
        appendUserBubble: Boolean,
    ) {
        activeGenerationJob = viewModelScope.launch {
            val prefs: AppPreferencesSnapshot = repository.preferences.first()
            val apiKey = prefs.userGeminiApiKey.trim()
            if (apiKey.isEmpty()) {
                sessionState.update { current ->
                    val updatedMessages = if (appendUserBubble && current.messages.lastOrNull()?.text != userPrompt) {
                        current.messages + AiChatMessage(
                            id = nextMessageId++,
                            role = ChatRole.USER,
                            text = userPrompt,
                        )
                    } else {
                        current.messages
                    }
                    current.copy(
                        messages = updatedMessages,
                        promptDraft = if (clearDraft) "" else current.promptDraft,
                        isGenerating = false,
                        errorMessage = null,
                        isMissingApiKeyError = true,
                        retryPrompt = userPrompt,
                    )
                }
                return@launch
            }

            val userId = nextMessageId++
            val assistantId = nextMessageId++

            val priorHistory = sessionState.value.messages
                .filter { !it.isStreaming && it.text.isNotBlank() }
                .let { list ->
                    if (!appendUserBubble && list.lastOrNull()?.role == ChatRole.USER) {
                        list.dropLast(1)
                    } else {
                        list
                    }
                }
                .takeLast(MAX_HISTORY_TURNS)
                .map { msg ->
                    GeminiChatTurn(
                        role = if (msg.role == ChatRole.USER) "user" else "model",
                        text = msg.text,
                    )
                }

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
                    isMissingApiKeyError = false,
                    retryPrompt = null,
                )
            }

            val accumulated = StringBuilder()
            try {
                val snapshot = repository.getCurrentAiContextSnapshot()
                val structuredMarkdownContext = AiContextPreprocessor.toSortedMarkdown(snapshot)
                val systemInstruction = buildString {
                    appendLine(BRUTALLY_HONEST_SYSTEM_PROMPT)
                    appendLine()
                    append(structuredMarkdownContext)
                }
                val requestTurns = priorHistory + GeminiChatTurn(role = "user", text = userPrompt)

                withTimeout(GENERATION_TIMEOUT_MS) {
                    geminiClient.streamGenerateContent(
                        apiKey = apiKey,
                        modelId = prefs.aiModelTier.modelId,
                        systemInstruction = systemInstruction,
                        turns = requestTurns,
                    ).collect { chunk ->
                        if (chunk.isNotEmpty()) {
                            accumulated.append(chunk)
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
                                if (msg.id == assistantId) msg.copy(isStreaming = false) else msg
                            },
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini request timed out", e)
                failAssistantTurn(
                    assistantId = assistantId,
                    errorMessage = "Request timed out after 60 seconds. Check your connection and retry.",
                    retryPrompt = userPrompt,
                    hasPartialOutput = accumulated.isNotBlank(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini direct API request failed", e)
                failAssistantTurn(
                    assistantId = assistantId,
                    errorMessage = e.localizedMessage ?: "Failed to connect to Gemini API.",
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
                isMissingApiKeyError = false,
                retryPrompt = retryPrompt,
            )
        }
    }

    fun openSettingsDialog() {
        viewModelScope.launch {
            val prefs = repository.preferences.first()
            sessionState.update {
                it.copy(
                    isSettingsDialogOpen = true,
                    apiKeyDraft = prefs.userGeminiApiKey,
                    modelTierDraft = prefs.aiModelTier,
                    noteDraft = prefs.aiPreferencesNote,
                )
            }
        }
    }

    fun closeSettingsDialog() {
        sessionState.update { it.copy(isSettingsDialogOpen = false) }
    }

    fun updateApiKeyDraft(value: String) {
        sessionState.update { it.copy(apiKeyDraft = value) }
    }

    fun clearApiKeyDraft() {
        sessionState.update { it.copy(apiKeyDraft = "") }
    }

    fun selectModelTierDraft(tier: AiModelTier) {
        sessionState.update { it.copy(modelTierDraft = tier) }
    }

    fun updateNoteDraft(value: String) {
        sessionState.update { it.copy(noteDraft = value) }
    }

    fun clearNoteDraft() {
        sessionState.update { it.copy(noteDraft = "") }
    }

    fun saveSettings() {
        val currentDraft = sessionState.value
        val cleanKey = currentDraft.apiKeyDraft.trim()
        val cleanNote = currentDraft.noteDraft.trim()
        val selectedTier = currentDraft.modelTierDraft

        viewModelScope.launch {
            repository.saveAiSettings(
                apiKey = cleanKey,
                modelTier = selectedTier,
                note = cleanNote,
            )
            sessionState.update { state ->
                state.copy(
                    isSettingsDialogOpen = false,
                    apiKeyDraft = cleanKey,
                    noteDraft = cleanNote,
                    isMissingApiKeyError = if (cleanKey.isNotEmpty()) false else state.isMissingApiKeyError,
                )
            }
            _feedbackEvents.tryEmit(AiFeedbackEvent.SettingsSaved)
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
