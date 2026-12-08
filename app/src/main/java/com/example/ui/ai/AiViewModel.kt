package com.example.ui.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ACTION_BLOCK_START
import com.example.data.ai.AiActionExecutor
import com.example.data.ai.AiActionParser
import com.example.data.ai.AiChatTurn
import com.example.data.ai.AiContextPreprocessor
import com.example.data.ai.AiContextSnapshot
import com.example.data.ai.AiModelTier
import com.example.data.ai.AiProvider
import com.example.data.ai.MultiProviderAiClient
import com.example.data.ai.PendingDeleteAction
import com.example.data.ai.PendingDeleteStatus
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.repository.NextStepRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AiViewModel"
private const val GENERATION_TIMEOUT_MS = 60_000L
private const val MAX_HISTORY_TURNS = 16

private val ASSISTANT_SYSTEM_PROMPT = """
You are NextStep AI, a sharp, helpful personal assistant and task execution planner.

CORE BEHAVIOR:
1. Stay on the Active Conversation Topic: Always read the recent chat history FIRST. When the user sends a short or ambiguous follow-up (e.g., "how much did I burn", "why?", "what about that?", "explain"), answer strictly within the topic of the immediately preceding messages. NEVER hijack a general or technical conversation by forcing unrelated task, sleep, or workout data into your answer unless the user asks about them.
2. Natural on Greetings & Meta Questions: Answer pure greetings ("hi", "hello"), test messages, and general questions (including which AI model you are) naturally and directly without forcing action commands or robotic catchphrases.
3. Task-Oriented & Efficient Planning: When the user asks what to work on, checks in on their productivity, asks about academics/fitness, or asks to plan/schedule:
   - Anchor strictly on their real open tasks (overdue items first, then today's open tasks), urgent deadlines, courses, sleep, and scheduled workouts.
   - Hydration check-in rule: ONLY if "Hydration:" appears in the context (meaning Water Tracking is enabled), factor today's hydration progress (`X.X/3.0 L`) into daily check-ins, workout/study plans, and pacing reminders (e.g., noting remaining 0.5 L slots to hit 3.0 L). If "Hydration:" is NOT in the context (Water Tracking is disabled), completely skip hydration/water unless the user specifically asks about it, and never emit set_water/add_water actions unless asked.
   - When asked to plan or schedule, use their current local time, User Preferences, and urgency/impact order (urgent deadlines & overdue tasks -> today's open tasks -> courses, workout, and hydration if enabled) to give a realistic, time-aware plan in 4–6 tight, scannable bullets.
   - When asked for just the immediate next step, give ONLY the 1 highest-priority concrete task to do next.
4. Concise, Plain & Private: Keep non-planning replies to 1–3 short sentences in plain everyday text (avoid unnecessary **bold** markdown clutter). NEVER expose raw context headers (`#`/`##`), `[id:N]` tags, bracketed tags, or internal field names to the user.

5. EXECUTING USER-INTENDED EDITS & ACTIONS:
- ONLY emit an action block when the user explicitly asks or clearly intends to add, edit, complete, log, reschedule, update progress, graduate, promote, or delete data in NextStep. NEVER emit an action block for pure questions, greetings, or advice-only requests.
- Put your brief human-readable reply FIRST (1–3 sentences). Then, ONLY at the very end of the reply, append one block wrapped with exact markers containing a single JSON array (combine multiple requested changes into that one array):
<<<NEXTSTEP_ACTIONS>>>
[{"action":"..."}]
<<<END_NEXTSTEP_ACTIONS>>>
- When modifying/completing/deleting an existing item, pass its exact `id` from `[id:N]` in context (plus `title` or `name`). Never output `[id:N]` in the visible text.
- Allowed actions and fields:
  Tasks:
  - {"action":"add_task","title":"...","due_date":"YYYY-MM-DD | today | tomorrow"}
  - {"action":"complete_task","id":N,"title":"...","completed":true}
  - {"action":"edit_task","id":N,"target_title":"...","title":"new title","due_date":"YYYY-MM-DD | today | tomorrow"}
  - {"action":"delete_task","id":N,"title":"..."}
  Water (0..6 slots, 0.5 L each, max 3.0 L):
  - {"action":"set_water","slots":N,"liters":N.N}
  - {"action":"add_water","slots":N,"liters":N.N}
  Deadlines:
  - {"action":"add_deadline","title":"...","category":"EXAM|ASSIGNMENT|CERTIFIED_COURSE","course_code":"...","due_at":"YYYY-MM-DD HH:mm","alert_days":3}
  - {"action":"edit_deadline","id":N,"target_title":"...","title":"...","category":"...","course_code":"...","due_at":"YYYY-MM-DD HH:mm","alert_days":N}
  - {"action":"complete_deadline","id":N,"title":"...","completed":true}
  - {"action":"delete_deadline","id":N,"title":"..."}
  Self-Paced Courses:
  - {"action":"add_course","title":"...","source":"YouTube","total_modules":10,"completed_modules":0,"hours":0.0}
  - {"action":"edit_course","id":N,"target_title":"...","title":"...","source":"...","total_modules":N,"completed_modules":N}
  - {"action":"update_course_progress","id":N,"title":"...","completed_modules":N,"delta":1}
  - {"action":"graduate_course","id":N,"title":"..."}
  - {"action":"delete_course","id":N,"title":"..."}
  Fitness (Splits, Exercises, Sleep):
  - {"action":"create_split","name":"...","days":["Mon","Thu"]}
  - {"action":"edit_split","id":N,"target_name":"...","name":"...","days":["Mon","Wed","Fri"]}
  - {"action":"delete_split","id":N,"name":"..."}
  - {"action":"add_exercise","split_id":N,"split_name":"...","name":"...","sets":3,"reps":10,"target_weight":"60 kg"}
  - {"action":"edit_exercise","id":N,"target_name":"...","split_name":"...","name":"...","sets":N,"reps":N,"target_weight":"..."}
  - {"action":"log_exercise_sets","id":N,"name":"...","split_name":"...","completed_sets":N,"complete_all":true}
  - {"action":"reset_split_sets","split_id":N,"split_name":"..."}
  - {"action":"delete_exercise","id":N,"name":"...","split_name":"..."}
  - {"action":"log_sleep","hours":7.5,"date":"YYYY-MM-DD | today | yesterday"}
  Wishlist & Trophies:
  - {"action":"add_wishlist_item","title":"...","tag":"optional custom tag or empty","notes":"...","link_url":"..."}
  - {"action":"edit_wishlist_item","id":N,"target_title":"...","title":"...","tag":"...","notes":"...","link_url":"..."}
  - {"action":"promote_wishlist_item","id":N,"title":"...","target":"task|course|deadline","total_modules":10,"due_at":"YYYY-MM-DD HH:mm","alert_days":3}
  - {"action":"delete_wishlist_item","id":N,"title":"..."}
  - {"action":"add_trophy","title":"...","category":"COURSE|ACADEMIC_PROJECT|PHYSIQUE|SKILL","date":"YYYY-MM-DD | today","notes":"..."}
  - {"action":"edit_trophy","id":N,"target_title":"...","title":"...","category":"...","date":"YYYY-MM-DD","notes":"..."}
  - {"action":"delete_trophy","id":N,"title":"..."}
- Confirmation & Privacy Rules:
  - Adds and edits apply immediately. For any delete_* action, the app asks the user to confirm below before moving items to the 7-day Recycle Bin—mention briefly that they can confirm below.
  - NEVER attempt to empty or purge the Recycle Bin. If asked, politely explain that remains manual.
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
    val appliedActions: List<String> = emptyList(),
    val actionWarnings: List<String> = emptyList(),
    val pendingDeletes: List<PendingDeleteAction> = emptyList(),
    val deleteStatus: PendingDeleteStatus = PendingDeleteStatus.PENDING,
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
    val isAiDisclosureDialogOpen: Boolean = false,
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
    val pendingDisclosurePrompt: String? = null,
    val pendingDisclosureFromRetry: Boolean = false,
)

class AiViewModel(
    private val repository: NextStepRepository,
    private val aiClient: MultiProviderAiClient = MultiProviderAiClient(),
    private val actionExecutor: AiActionExecutor = AiActionExecutor(repository),
) : ViewModel() {

    private var activeGenerationJob: Job? = null
    private var nextMessageId = 1L

    private val sessionState = MutableStateFlow(AiChatSessionState())
    private val _feedbackEvents = MutableSharedFlow<AiFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<AiFeedbackEvent> = _feedbackEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.preferences
                .map { it.hasAcceptedPrivacyPolicy }
                .distinctUntilChanged()
                .drop(1)
                .collect { accepted ->
                    if (!accepted) {
                        activeGenerationJob?.cancel()
                        activeGenerationJob = null
                        sessionState.value = AiChatSessionState()
                    }
                }
        }
    }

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
            isAiDisclosureDialogOpen = chat.pendingDisclosurePrompt != null,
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
        viewModelScope.launch {
            val prefs = repository.preferences.first()
            if (!prefs.hasAcceptedAiDataDisclosure) {
                sessionState.update {
                    it.copy(
                        pendingDisclosurePrompt = rawPrompt,
                        pendingDisclosureFromRetry = false,
                    )
                }
            } else {
                dispatchPrompt(userPrompt = rawPrompt, clearDraft = true, appendUserBubble = true)
            }
        }
    }

    fun retryLastFailedMessage() {
        val retryText = sessionState.value.retryPrompt?.trim().orEmpty()
        if (retryText.isEmpty() || sessionState.value.isGenerating) return
        viewModelScope.launch {
            val prefs = repository.preferences.first()
            if (!prefs.hasAcceptedAiDataDisclosure) {
                sessionState.update {
                    it.copy(
                        pendingDisclosurePrompt = retryText,
                        pendingDisclosureFromRetry = true,
                    )
                }
            } else {
                val lastIsSameUserPrompt = sessionState.value.messages.lastOrNull()?.let {
                    it.role == ChatRole.USER && it.text == retryText
                } == true
                dispatchPrompt(
                    userPrompt = retryText,
                    clearDraft = false,
                    appendUserBubble = !lastIsSameUserPrompt,
                )
            }
        }
    }

    fun confirmAiDisclosureAndSend() {
        val pending = sessionState.value.pendingDisclosurePrompt?.trim().orEmpty()
        val fromRetry = sessionState.value.pendingDisclosureFromRetry
        sessionState.update {
            it.copy(
                pendingDisclosurePrompt = null,
                pendingDisclosureFromRetry = false,
            )
        }
        viewModelScope.launch {
            repository.acceptAiDataDisclosure()
            if (pending.isNotEmpty() && !sessionState.value.isGenerating) {
                if (fromRetry) {
                    val lastIsSameUserPrompt = sessionState.value.messages.lastOrNull()?.let {
                        it.role == ChatRole.USER && it.text == pending
                    } == true
                    dispatchPrompt(
                        userPrompt = pending,
                        clearDraft = false,
                        appendUserBubble = !lastIsSameUserPrompt,
                    )
                } else {
                    dispatchPrompt(userPrompt = pending, clearDraft = true, appendUserBubble = true)
                }
            }
        }
    }

    fun dismissAiDisclosureDialog() {
        sessionState.update {
            it.copy(
                pendingDisclosurePrompt = null,
                pendingDisclosureFromRetry = false,
            )
        }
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

    fun confirmPendingDeletes(messageId: Long) {
        val targetMsg = sessionState.value.messages.firstOrNull { it.id == messageId } ?: return
        if (targetMsg.pendingDeletes.isEmpty() || targetMsg.deleteStatus != PendingDeleteStatus.PENDING) return

        sessionState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) msg.copy(deleteStatus = PendingDeleteStatus.CONFIRMED) else msg
                },
            )
        }

        viewModelScope.launch {
            val (deletedSummaries, deleteWarnings) = actionExecutor.executeConfirmedDeletes(
                targetMsg.pendingDeletes,
            )
            sessionState.update { state ->
                state.copy(
                    messages = state.messages.map { msg ->
                        if (msg.id == messageId) {
                            msg.copy(
                                appliedActions = msg.appliedActions + deletedSummaries,
                                actionWarnings = msg.actionWarnings + deleteWarnings,
                                deleteStatus = PendingDeleteStatus.CONFIRMED,
                            )
                        } else {
                            msg
                        }
                    },
                )
            }
        }
    }

    fun cancelPendingDeletes(messageId: Long) {
        sessionState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId && msg.deleteStatus == PendingDeleteStatus.PENDING) {
                        msg.copy(deleteStatus = PendingDeleteStatus.CANCELLED)
                    } else {
                        msg
                    }
                },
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

            val rawResponse = StringBuilder()
            val revealedText = StringBuilder()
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

                val chunkChannel = Channel<String>(Channel.UNLIMITED)
                withTimeout(GENERATION_TIMEOUT_MS) {
                    coroutineScope {
                        val producerJob = launch {
                            try {
                                aiClient.streamGenerateContent(
                                    provider = provider,
                                    apiKey = apiKey,
                                    tier = prefs.aiModelTier,
                                    systemInstruction = systemInstruction,
                                    turns = requestTurns,
                                ).collect { chunk ->
                                    if (chunk.isNotEmpty()) {
                                        chunkChannel.send(chunk)
                                    }
                                }
                                chunkChannel.close()
                            } catch (t: Throwable) {
                                chunkChannel.close(t)
                                throw t
                            }
                        }

                        val revealJob = launch {
                            val pendingBuffer = StringBuilder()
                            var fedSafeIndex = 0
                            var streamFinished = false

                            fun feedSafeVisibleChars() {
                                val visibleLimit = if (streamFinished) {
                                    if (rawResponse.indexOf(ACTION_BLOCK_START) >= 0) {
                                        AiActionParser.safeVisibleLength(rawResponse)
                                    } else {
                                        rawResponse.length
                                    }
                                } else {
                                    AiActionParser.safeVisibleLength(rawResponse)
                                }
                                if (visibleLimit > fedSafeIndex) {
                                    pendingBuffer.append(rawResponse, fedSafeIndex, visibleLimit)
                                    fedSafeIndex = visibleLimit
                                }
                            }

                            while (!streamFinished || pendingBuffer.isNotEmpty()) {
                                while (true) {
                                    val result = chunkChannel.tryReceive()
                                    if (result.isSuccess) {
                                        rawResponse.append(result.getOrThrow())
                                    } else {
                                        if (result.isClosed) {
                                            streamFinished = true
                                        }
                                        break
                                    }
                                }
                                feedSafeVisibleChars()

                                if (pendingBuffer.isEmpty()) {
                                    if (streamFinished) break
                                    val next = chunkChannel.receiveCatching()
                                    if (next.isSuccess) {
                                        rawResponse.append(next.getOrThrow())
                                        feedSafeVisibleChars()
                                        continue
                                    } else {
                                        streamFinished = true
                                        feedSafeVisibleChars()
                                        if (pendingBuffer.isEmpty()) break
                                    }
                                }

                                val wordsPerTick = when {
                                    pendingBuffer.length > 1400 -> 3
                                    pendingBuffer.length > 750 -> 2
                                    else -> 1
                                }
                                val sliceLen = nextWordSliceLength(pendingBuffer, wordsPerTick)
                                var revealedChunk = ""
                                if (sliceLen > 0) {
                                    revealedChunk = pendingBuffer.substring(0, sliceLen)
                                    revealedText.append(revealedChunk)
                                    pendingBuffer.delete(0, sliceLen)
                                    val updatedText = revealedText.toString()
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

                                val trimmedChunk = revealedChunk.trimEnd()
                                val endsWithBreak = trimmedChunk.endsWith('.') ||
                                    trimmedChunk.endsWith('!') ||
                                    trimmedChunk.endsWith('?') ||
                                    revealedChunk.endsWith('\n')
                                val tickDelayMs = when {
                                    pendingBuffer.length > 1400 -> 34L
                                    pendingBuffer.length > 750 -> 46L
                                    endsWithBreak -> 115L
                                    else -> 68L
                                }
                                delay(tickDelayMs)
                            }
                        }

                        producerJob.join()
                        revealJob.join()
                    }
                }

                val parsedReply = AiActionParser.parseFullResponse(rawResponse.toString())
                if (parsedReply.visibleText.isBlank() && parsedReply.actions.isEmpty()) {
                    failAssistantTurn(
                        assistantId = assistantId,
                        errorMessage = "${provider.displayName} returned an empty response.",
                        retryPrompt = userPrompt,
                        hasPartialOutput = false,
                    )
                } else {
                    val batchResult = actionExecutor.executeNonDestructiveBatch(parsedReply.actions)
                    val finalText = when {
                        parsedReply.visibleText.isNotBlank() -> parsedReply.visibleText
                        batchResult.pendingDeletes.isNotEmpty() ->
                            "Confirm below to move the selected item(s) to the Recycle Bin."
                        batchResult.appliedSummaries.isNotEmpty() ->
                            "Done — applied your updates."
                        else ->
                            "I couldn't find matching items to update."
                    }
                    sessionState.update { state ->
                        state.copy(
                            isGenerating = false,
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantId) {
                                    msg.copy(
                                        text = finalText,
                                        isStreaming = false,
                                        appliedActions = batchResult.appliedSummaries,
                                        actionWarnings = batchResult.warnings,
                                        pendingDeletes = batchResult.pendingDeletes,
                                        deleteStatus = PendingDeleteStatus.PENDING,
                                    )
                                } else {
                                    msg
                                }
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
                    hasPartialOutput = revealedText.isNotBlank(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "${provider.displayName} API request failed", e)
                failAssistantTurn(
                    assistantId = assistantId,
                    errorMessage = e.localizedMessage ?: "Failed to connect to ${provider.displayName} API.",
                    retryPrompt = userPrompt,
                    hasPartialOutput = revealedText.isNotBlank(),
                )
            }
        }
    }

    private fun nextWordSliceLength(buffer: CharSequence, wordCount: Int): Int {
        var idx = 0
        var wordsFound = 0
        val len = buffer.length
        while (idx < len && wordsFound < wordCount) {
            while (idx < len && buffer[idx].isWhitespace()) {
                idx++
            }
            if (idx < len) {
                while (idx < len && !buffer[idx].isWhitespace()) {
                    idx++
                }
                while (idx < len && buffer[idx].isWhitespace()) {
                    idx++
                }
                wordsFound++
            }
        }
        return idx.coerceAtLeast(if (len > 0) len.coerceAtMost(12) else 0)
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
