package com.example.ui.today

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupArchivePreview
import com.example.data.backup.LocalBackupStorage
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.DailyTaskEntity
import com.example.data.local.DeadlineCategory
import com.example.data.local.DeadlineEntity
import com.example.data.local.RecycleBinEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WorkoutExerciseEntity
import com.example.data.local.WorkoutSplitEntity
import com.example.data.repository.NextStepRepository
import com.example.util.AcademicFormatters
import com.example.util.WeekdaySchedule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TodayFeedbackEvent {
    data class TaskMovedToBin(val title: String) : TodayFeedbackEvent
    data class BackupExported(val totalRecords: Int) : TodayFeedbackEvent
    data class BackupImported(val totalRecords: Int) : TodayFeedbackEvent
    data class BackupError(val message: String) : TodayFeedbackEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class DraftState(
        val isAddingTask: Boolean = false,
        val newTaskDraft: String = "",
        val editTaskModal: EditTaskModalState? = null,
        val backupOperation: BackupOperation = BackupOperation.NONE,
        val pendingBackupImport: BackupArchivePreview? = null,
    )

    private data class TelemetrySnapshot(
        val splits: List<WorkoutSplitEntity>,
        val exercises: List<WorkoutExerciseEntity>,
        val sleepLogs: List<SleepLogEntity>,
        val wishlistCount: Int,
        val recycleBinItems: List<RecycleBinEntity>,
        val waterLog: WaterLogEntity?,
    )

    private val draftState = MutableStateFlow(DraftState())
    private val tickerNowMs = MutableStateFlow(System.currentTimeMillis())
    private val _feedbackEvents = Channel<TodayFeedbackEvent>(Channel.BUFFERED)
    val feedbackEvents: Flow<TodayFeedbackEvent> = _feedbackEvents.receiveAsFlow()

    private val waterLogFlow = tickerNowMs
        .map { WeekdaySchedule.todayDateKey(it) }
        .distinctUntilChanged()
        .flatMapLatest { todayKey ->
            repository.observeWaterLog(todayKey)
        }

    private val fitnessTelemetryFlow = combine(
        repository.workoutSplits,
        repository.workoutExercises,
        repository.sleepLogs,
        repository.wishlistItems,
        repository.recycleBinItems,
    ) { splits, exercises, sleepLogs, wishlistItems, recycleItems ->
        TelemetryBase(
            splits = splits,
            exercises = exercises,
            sleepLogs = sleepLogs,
            wishlistCount = wishlistItems.size,
            recycleBinItems = recycleItems,
        )
    }

    private data class TelemetryBase(
        val splits: List<WorkoutSplitEntity>,
        val exercises: List<WorkoutExerciseEntity>,
        val sleepLogs: List<SleepLogEntity>,
        val wishlistCount: Int,
        val recycleBinItems: List<RecycleBinEntity>,
    )

    private val telemetrySnapshotFlow = combine(
        fitnessTelemetryFlow,
        waterLogFlow,
    ) { base, waterLog ->
        TelemetrySnapshot(
            splits = base.splits,
            exercises = base.exercises,
            sleepLogs = base.sleepLogs,
            wishlistCount = base.wishlistCount,
            recycleBinItems = base.recycleBinItems,
            waterLog = waterLog,
        )
    }

    val uiState: StateFlow<TodayUiState> = combine(
        repository.dailyTasks,
        repository.activeDeadlines,
        repository.preferences,
        telemetrySnapshotFlow,
        draftState,
        tickerNowMs,
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val tasks = args[0] as List<DailyTaskEntity>
        @Suppress("UNCHECKED_CAST")
        val deadlines = args[1] as List<DeadlineEntity>
        val prefs = args[2] as AppPreferencesSnapshot
        val snapshot = args[3] as TelemetrySnapshot
        val draft = args[4] as DraftState
        val nowMs = args[5] as Long

        buildUiState(
            tasks = tasks,
            deadlines = deadlines,
            prefs = prefs,
            snapshot = snapshot,
            draft = draft,
            nowMs = nowMs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodayUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
        }
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                tickerNowMs.value = System.currentTimeMillis()
                repository.syncTodayScheduledSplit(forceSelectToday = false)
            }
        }
    }

    private fun buildUiState(
        tasks: List<DailyTaskEntity>,
        deadlines: List<DeadlineEntity>,
        prefs: AppPreferencesSnapshot,
        snapshot: TelemetrySnapshot,
        draft: DraftState,
        nowMs: Long,
    ): TodayUiState {
        val todayKey = WeekdaySchedule.todayDateKey(nowMs)
        val pendingTasks = tasks
            .filter { !it.isCompleted && it.dueDateKey < todayKey }
            .sortedWith(compareBy<DailyTaskEntity> { it.dueDateKey }.thenBy { it.id })
            .map { task ->
                DailyTaskUi(
                    entity = task,
                    dueDateLabel = formatShortDateKey(task.dueDateKey),
                )
            }

        val todayTasks = tasks
            .filter { task ->
                val completedDateKey = task.completedAtEpochMs?.let { WeekdaySchedule.todayDateKey(it) }
                task.dueDateKey == todayKey ||
                    (task.isCompleted && task.dueDateKey < todayKey && completedDateKey == todayKey)
            }
            .sortedWith(compareBy<DailyTaskEntity> { it.isCompleted }.thenBy { it.id })
            .map { task ->
                DailyTaskUi(
                    entity = task,
                    dueDateLabel = "",
                )
            }

        val activeAlerts = deadlines
            .filter { deadline ->
                !deadline.isCompleted &&
                    AcademicFormatters.isWithinAlertWindow(
                        dueAtEpochMs = deadline.dueAtEpochMs,
                        alertLeadTimeDays = deadline.alertLeadTimeDays,
                        nowMs = nowMs,
                    )
            }
            .sortedBy { it.dueAtEpochMs }
            .map { deadline ->
                CriticalDeadlineAlertUi(
                    id = deadline.id,
                    title = deadline.title,
                    category = DeadlineCategory.fromStorage(deadline.category),
                    courseCode = AcademicFormatters.sanitizeCourseTag(deadline.courseCode),
                    countdownLabel = AcademicFormatters.formatCountdown(deadline.dueAtEpochMs, nowMs),
                    isOverdue = deadline.dueAtEpochMs <= nowMs,
                )
            }

        val todayIdx = WeekdaySchedule.todayWeekdayIndex(nowMs)
        val scheduledToday = snapshot.splits.firstOrNull {
            WeekdaySchedule.isDayAssigned(it.assignedDaysMask, todayIdx)
        }
        val hasAnySchedule = snapshot.splits.any { it.assignedDaysMask != 0 }

        val splitSummary = when {
            scheduledToday != null -> {
                buildSplitSummary(
                    split = scheduledToday,
                    allExercises = snapshot.exercises,
                    isScheduledToday = true,
                )
            }

            hasAnySchedule -> {
                ActiveSplitSummaryUi(
                    splitName = "",
                    completedExercises = 0,
                    totalExercises = 0,
                    completedSets = 0,
                    totalSets = 0,
                    isScheduledToday = false,
                    isRestDay = true,
                )
            }

            else -> {
                val fallback = snapshot.splits.firstOrNull { it.id == prefs.activeSplitId }
                    ?: snapshot.splits.firstOrNull()
                fallback?.let {
                    buildSplitSummary(
                        split = it,
                        allExercises = snapshot.exercises,
                        isScheduledToday = false,
                    )
                }
            }
        }

        val todaySleep = snapshot.sleepLogs.firstOrNull { it.dateKey == todayKey }
        val sleepSummary = TodaySleepSummaryUi(
            hoursLabel = todaySleep?.let { String.format(Locale.US, "%.1fh", it.hours) },
            isOptimal = (todaySleep?.hours ?: 0f) >= 8.0f,
            isLogged = todaySleep != null,
        )

        val activeRecycleCount = snapshot.recycleBinItems.count { it.expiresAtEpochMs > nowMs }

        return TodayUiState(
            wishlistCount = snapshot.wishlistCount,
            recycleBinCount = activeRecycleCount,
            activeAlerts = activeAlerts,
            isDeadlineCollapsed = prefs.isDeadlineBannerCollapsed,
            isWaterTrackerEnabled = prefs.isWaterTrackerEnabled,
            activeSplitSummary = splitSummary,
            sleepSummary = sleepSummary,
            waterCheckedMask = snapshot.waterLog?.checkedMask ?: 0,
            pendingTasks = pendingTasks,
            todayTasks = todayTasks,
            isAddingTask = draft.isAddingTask,
            newTaskDraft = draft.newTaskDraft,
            editTaskModal = draft.editTaskModal,
            backupOperation = draft.backupOperation,
            pendingBackupImport = draft.pendingBackupImport,
        )
    }

    private fun buildSplitSummary(
        split: WorkoutSplitEntity,
        allExercises: List<WorkoutExerciseEntity>,
        isScheduledToday: Boolean,
    ): ActiveSplitSummaryUi {
        val splitExercises = allExercises.filter { it.splitId == split.id }
        val totalExercises = splitExercises.size
        val completedExercises = splitExercises.count { ex ->
            val fullMask = if (ex.sets >= 31) Int.MAX_VALUE else (1 shl ex.sets) - 1
            ex.sets > 0 && (ex.completedSetsMask and fullMask) == fullMask
        }
        val totalSets = splitExercises.sumOf { it.sets }
        val completedSets = splitExercises.sumOf { ex ->
            var count = 0
            for (i in 0 until ex.sets) {
                if ((ex.completedSetsMask and (1 shl i)) != 0) count++
            }
            count
        }
        return ActiveSplitSummaryUi(
            splitName = split.name,
            completedExercises = completedExercises,
            totalExercises = totalExercises,
            completedSets = completedSets,
            totalSets = totalSets,
            isScheduledToday = isScheduledToday,
            isRestDay = false,
        )
    }

    private fun formatShortDateKey(dateKey: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("MMM dd", Locale.US)
            val parsed = parser.parse(dateKey)
            if (parsed != null) formatter.format(parsed) else dateKey
        } catch (_: Exception) {
            dateKey
        }
    }

    fun toggleDeadlineBanner() {
        viewModelScope.launch {
            repository.toggleDeadlineBannerCollapsed()
        }
    }

    fun toggleWaterSlot(index: Int) {
        val todayKey = WeekdaySchedule.todayDateKey()
        viewModelScope.launch {
            repository.toggleWaterCheckbox(todayKey, index)
        }
    }

    fun setWaterTrackerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setWaterTrackerEnabled(enabled)
        }
    }

    fun toggleTask(task: DailyTaskUi) {
        viewModelScope.launch {
            repository.toggleDailyTask(task.entity)
        }
    }

    fun setAddingTask(active: Boolean) {
        draftState.update {
            it.copy(
                isAddingTask = active,
                newTaskDraft = if (active) it.newTaskDraft else "",
            )
        }
    }

    fun updateTaskDraft(value: String) {
        draftState.update { it.copy(newTaskDraft = value) }
    }

    fun submitNewTask() {
        val title = draftState.value.newTaskDraft.trim()
        if (title.isEmpty()) return
        draftState.update { it.copy(isAddingTask = false, newTaskDraft = "") }
        viewModelScope.launch {
            repository.addDailyTask(
                title = title,
                dueDateKey = WeekdaySchedule.todayDateKey(),
            )
        }
    }

    fun openEditTaskModal(task: DailyTaskUi) {
        draftState.update {
            it.copy(
                editTaskModal = EditTaskModalState(
                    taskId = task.id,
                    titleDraft = task.title,
                    dueDateKey = task.entity.dueDateKey,
                ),
            )
        }
    }

    fun closeEditTaskModal() {
        draftState.update { it.copy(editTaskModal = null) }
    }

    fun updateEditTaskTitle(title: String) {
        draftState.update { state ->
            val current = state.editTaskModal ?: return@update state
            state.copy(editTaskModal = current.copy(titleDraft = title))
        }
    }

    fun updateEditTaskDateKey(dateKey: String) {
        draftState.update { state ->
            val current = state.editTaskModal ?: return@update state
            state.copy(editTaskModal = current.copy(dueDateKey = dateKey))
        }
    }

    fun submitEditTask() {
        val modal = draftState.value.editTaskModal ?: return
        val trimmedTitle = modal.titleDraft.trim()
        if (trimmedTitle.isEmpty()) return
        draftState.update { it.copy(editTaskModal = null) }
        viewModelScope.launch {
            repository.updateDailyTask(
                id = modal.taskId,
                title = trimmedTitle,
                dueDateKey = modal.dueDateKey,
            )
        }
    }

    fun deleteTask(taskId: Int) {
        val title = uiState.value.pendingTasks.firstOrNull { it.id == taskId }?.title
            ?: uiState.value.todayTasks.firstOrNull { it.id == taskId }?.title
            ?: return
        viewModelScope.launch {
            repository.deleteDailyTask(taskId)
            _feedbackEvents.trySend(TodayFeedbackEvent.TaskMovedToBin(title))
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        if (draftState.value.backupOperation != BackupOperation.NONE) return
        val appContext = context.applicationContext
        draftState.update { it.copy(backupOperation = BackupOperation.EXPORTING) }
        viewModelScope.launch {
            try {
                val archive = repository.exportBackupArchive()
                LocalBackupStorage.writeBackupToUri(appContext, uri, archive)
                _feedbackEvents.trySend(TodayFeedbackEvent.BackupExported(archive.totalRecords))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LocalBackupStorage.deleteDanglingDocument(appContext, uri)
                _feedbackEvents.trySend(
                    TodayFeedbackEvent.BackupError(
                        e.localizedMessage ?: "Failed to export backup file.",
                    ),
                )
            } finally {
                draftState.update { it.copy(backupOperation = BackupOperation.NONE) }
            }
        }
    }

    fun prepareBackupImportFromUri(context: Context, uri: Uri) {
        if (draftState.value.backupOperation != BackupOperation.NONE) return
        val appContext = context.applicationContext
        draftState.update { it.copy(backupOperation = BackupOperation.IMPORTING) }
        viewModelScope.launch {
            try {
                val preview = LocalBackupStorage.readAndValidateBackupFromUri(appContext, uri)
                draftState.update { it.copy(pendingBackupImport = preview) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _feedbackEvents.trySend(
                    TodayFeedbackEvent.BackupError(
                        e.localizedMessage ?: "Selected file is not a valid NextStep backup.",
                    ),
                )
            } finally {
                draftState.update { it.copy(backupOperation = BackupOperation.NONE) }
            }
        }
    }

    fun confirmPendingBackupImport() {
        val pending = draftState.value.pendingBackupImport ?: return
        if (draftState.value.backupOperation != BackupOperation.NONE) return
        draftState.update {
            it.copy(
                backupOperation = BackupOperation.IMPORTING,
                pendingBackupImport = null,
            )
        }
        viewModelScope.launch {
            try {
                val restoredCount = repository.importBackupReplaceAll(pending.archive)
                _feedbackEvents.trySend(TodayFeedbackEvent.BackupImported(restoredCount))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _feedbackEvents.trySend(
                    TodayFeedbackEvent.BackupError(
                        e.localizedMessage ?: "Failed to restore backup data.",
                    ),
                )
            } finally {
                draftState.update { it.copy(backupOperation = BackupOperation.NONE) }
            }
        }
    }

    fun dismissPendingBackupImport() {
        draftState.update { it.copy(pendingBackupImport = null) }
    }

    companion object {
        fun factory(repository: NextStepRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TodayViewModel(repository) as T
                }
            }
    }
}
