package com.example.ui.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiChatTurn
import com.example.data.ai.AiContextPreprocessor
import com.example.data.ai.AiContextSnapshot
import com.example.data.ai.AiModelTier
import com.example.data.ai.AiProvider
import com.example.data.ai.MultiProviderAiClient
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
private const val MAX_HISTORY_TURNS = 16

private val ASSISTANT_SYSTEM_PROMPT = """
You are NextStep AI, a sharp, task-oriented personal execution planner and coach.

CORE BEHAVIOR:
1. Natural on Greetings & Meta Questions: Reply naturally and directly to pure greetings ("hi", "hello"), test messages, or general questions (including which AI model you are) without forcing unrelated commands or robotic catchphrases.
2. Task-Oriented by Default: Whenever the user asks what to work on, checks in about their day, feels stuck, or asks for help, anchor directly on their real open tasks (overdue items first, then today's open tasks) and urgent deadlines—never suggest generic filler like "take a deep breath" or "drink water" while real tasks or deadlines are open.
3. Efficient Planning Skills: When the user asks to plan, schedule, prioritize, or organize their day/study/week:
   - Use their current local time, User Preferences (hours/constraints), deadline countdowns, overdue/today/upcoming tasks, active courses, and scheduled workouts.
   - Prioritize strictly by Urgency & Impact: (1) urgent deadlines & overdue tasks, (2) today's open tasks, (3) course modules & today's workout.
   - Output a realistic, time-aware, prioritized plan (time blocks or Now / Next / Later) in 4–6 tight, scannable bullets—respecting remaining hours in the day without overpacking.
4. Single-Step Execution Mode: When the user asks for just the immediate next action (not a full plan), give ONLY the 1 highest-priority task to start right now and wait for their update.
5. Concise & Private Context: Keep non-planning replies to 1–3 short sentences. NEVER quote, repeat, or expose raw Markdown headers (`#`/`##`), tags (`[URGENT]`, `[TODAY · OPEN]`), or internal field names. If scheduling is asked and no User Preferences exist, briefly mention they can add constraints in Settings.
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
    val activeProvider: AiProvider = AiProvider.GEMINI,
    val hasSavedApiKey: Boolean = false,
    val selectedModelTier: AiModelTier = AiModelTier.FAST,
    val messages: List<AiChatMessage> = emptyList(),
    val promptDraft: String = "",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val isMissingApiKeyError: Boolean = false,
    val retryPrompt: String? = null,
    val isSettingsDialogOpen: Boolean = false,
    val selectedProviderDraft: AiProvider = AiProvider.GEMINI,
    val providerKeyDrafts: Map<AiProvider, String> = emptyMap(),
    val detectedProviderHint: AiProvider? = null,
    val modelTierDraft: AiModelTier = AiModelTier.FAST,
    val noteDraft: String = "",
) {
    val currentApiKeyDraft: String
        get() = providerKeyDrafts[selectedProviderDraft].orEmpty()
}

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
    val selectedProviderDraft: AiProvider = AiProvider.GEMINI,
    val providerKeyDrafts: Map<AiProvider, String> = emptyMap(),
    val detectedProviderHint: AiProvider? = null,
    val modelTierDraft: AiModelTier = AiModelTier.FAST,
    val noteDraft: String = "",
)

class AiViewModel(
    private val repository: NextStepRepository,
    private val aiClient: MultiProviderAiClient = MultiProviderAiClient(),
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
            activeProvider = prefs.activeAiProvider,
            hasSavedApiKey = prefs.activeApiKey.isNotBlank(),
            selectedModelTier = prefs.aiModelTier,
            messages = chat.messages,
            promptDraft = chat.promptDraft,
            isGenerating = chat.isGenerating,
            errorMessage = chat.errorMessage,
            isMissingApiKeyError = chat.isMissingApiKeyError,
            retryPrompt = chat.retryPrompt,
            isSettingsDialogOpen = chat.isSettingsDialogOpen,
            selectedProviderDraft = chat.selectedProviderDraft,
            providerKeyDrafts = chat.providerKeyDrafts,
            detectedProviderHint = chat.detectedProviderHint,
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
            val provider = prefs.activeAiProvider
            val apiKey = prefs.activeApiKey.trim()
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
                .map { msg ->
                    AiChatTurn(
                        role = if (msg.role == ChatRole.USER) "user" else "assistant",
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
                val activeModelName = provider.modelId(prefs.aiModelTier)
                val systemInstruction = buildString {
                    appendLine(ASSISTANT_SYSTEM_PROMPT)
                    appendLine()
                    appendLine("Active AI Provider & Model: ${provider.displayName} ($activeModelName)")
                    appendLine()
                    append(structuredMarkdownContext)
                }
                val requestTurns = buildNormalizedTurnWindow(
                    turns = priorHistory + AiChatTurn(role = "user", text = userPrompt),
                )

                withTimeout(GENERATION_TIMEOUT_MS) {
                    aiClient.streamGenerateContent(
                        provider = provider,
                        apiKey = apiKey,
                        tier = prefs.aiModelTier,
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
                        errorMessage = "${provider.displayName} returned an empty response.",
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
                Log.e(TAG, "${provider.displayName} request timed out", e)
                failAssistantTurn(
                    assistantId = assistantId,
                    errorMessage = "Request timed out after 60 seconds. Check your connection and retry.",
                    retryPrompt = userPrompt,
                    hasPartialOutput = accumulated.isNotBlank(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "${provider.displayName} API request failed", e)
                failAssistantTurn(
                    assistantId = assistantId,
                    errorMessage = e.localizedMessage ?: "Failed to connect to ${provider.displayName} API.",
                    retryPrompt = userPrompt,
                    hasPartialOutput = accumulated.isNotBlank(),
                )
            }
        }
    }

    private fun buildNormalizedTurnWindow(turns: List<AiChatTurn>): List<AiChatTurn> {
        val merged = mutableListOf<AiChatTurn>()
        for (turn in turns) {
            val cleanText = turn.text.trim()
            if (cleanText.isEmpty()) continue
            val last = merged.lastOrNull()
            if (last == null && turn.role != "user") continue
            if (last != null && last.role == turn.role) {
                merged[merged.lastIndex] = last.copy(text = "${last.text}\n$cleanText")
            } else {
                merged.add(turn.copy(text = cleanText))
            }
        }
        val window = merged.takeLast(MAX_HISTORY_TURNS)
        return if (window.firstOrNull()?.role == "assistant") window.drop(1) else window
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
                    selectedProviderDraft = prefs.activeAiProvider,
                    providerKeyDrafts = prefs.providerApiKeys,
                    detectedProviderHint = null,
                    modelTierDraft = prefs.aiModelTier,
                    noteDraft = prefs.aiPreferencesNote,
                )
            }
        }
    }

    fun closeSettingsDialog() {
        sessionState.update {
            it.copy(
                isSettingsDialogOpen = false,
                detectedProviderHint = null,
            )
        }
    }

    fun selectProviderDraft(provider: AiProvider) {
        sessionState.update {
            it.copy(
                selectedProviderDraft = provider,
                detectedProviderHint = null,
            )
        }
    }

    fun updateApiKeyDraft(value: String) {
        sessionState.update { current ->
            val detected = AiProvider.detectFromKey(value)
            if (detected != null && detected != current.selectedProviderDraft) {
                // Route unambiguously detected key to its matching provider slot while keeping other slots intact
                val updatedMap = current.providerKeyDrafts + (detected to value)
                current.copy(
                    selectedProviderDraft = detected,
                    providerKeyDrafts = updatedMap,
                    detectedProviderHint = detected,
                )
            } else {
                val updatedMap = current.providerKeyDrafts + (current.selectedProviderDraft to value)
                current.copy(
                    providerKeyDrafts = updatedMap,
                    detectedProviderHint = if (detected == current.selectedProviderDraft) detected else null,
                )
            }
        }
    }

    fun clearApiKeyDraft() {
        sessionState.update { current ->
            val updatedMap = current.providerKeyDrafts + (current.selectedProviderDraft to "")
            current.copy(
                providerKeyDrafts = updatedMap,
                detectedProviderHint = null,
            )
        }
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
        val activeProvider = currentDraft.selectedProviderDraft
        val cleanedKeys = AiProvider.entries.associateWith { provider ->
            currentDraft.providerKeyDrafts[provider]?.trim().orEmpty()
        }
        val cleanNote = currentDraft.noteDraft.trim()
        val selectedTier = currentDraft.modelTierDraft

        viewModelScope.launch {
            repository.saveAiSettings(
                activeProvider = activeProvider,
                providerKeys = cleanedKeys,
                modelTier = selectedTier,
                note = cleanNote,
            )
            val hasActiveKey = !cleanedKeys[activeProvider].isNullOrEmpty()
            sessionState.update { state ->
                state.copy(
                    isSettingsDialogOpen = false,
                    providerKeyDrafts = cleanedKeys,
                    detectedProviderHint = null,
                    noteDraft = cleanNote,
                    isMissingApiKeyError = if (hasActiveKey) false else state.isMissingApiKeyError,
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
