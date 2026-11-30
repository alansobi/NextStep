package com.example.ui.today

import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.DeadlineCategory
import com.example.data.local.DeadlineEntity
import com.example.data.local.HabitEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.WorkoutExerciseEntity
import com.example.data.local.WorkoutSplitEntity
import com.example.data.repository.NextStepRepository
import com.example.util.AcademicFormatters
import com.example.util.WeekdaySchedule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

sealed interface TodayFeedbackEvent {
    data class HabitMovedToBin(val title: String) : TodayFeedbackEvent
}

class TodayViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class DraftState(
        val isAddingHabit: Boolean = false,
        val newHabitDraft: String = "",
    )

    private data class FitnessSnapshot(
        val splits: List<WorkoutSplitEntity>,
        val exercises: List<WorkoutExerciseEntity>,
        val sleepLogs: List<SleepLogEntity>,
    )

    private val draftState = MutableStateFlow(DraftState())
    private val tickerNowMs = MutableStateFlow(System.currentTimeMillis())
    private val _feedbackEvents = MutableSharedFlow<TodayFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<TodayFeedbackEvent> = _feedbackEvents.asSharedFlow()

    private val fitnessSnapshotFlow = combine(
        repository.workoutSplits,
        repository.workoutExercises,
        repository.sleepLogs,
    ) { splits, exercises, sleepLogs ->
        FitnessSnapshot(splits = splits, exercises = exercises, sleepLogs = sleepLogs)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        repository.habits,
        repository.activeDeadlines,
        repository.preferences,
        fitnessSnapshotFlow,
        draftState,
        tickerNowMs,
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val habits = args[0] as List<HabitEntity>
        @Suppress("UNCHECKED_CAST")
        val deadlines = args[1] as List<DeadlineEntity>
        val prefs = args[2] as AppPreferencesSnapshot
        val fitness = args[3] as FitnessSnapshot
        val draft = args[4] as DraftState
        val nowMs = args[5] as Long

        buildUiState(
            habits = habits,
            deadlines = deadlines,
            prefs = prefs,
            fitness = fitness,
            draft = draft,
            nowMs = nowMs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodayUiState(dateReadout = formatCurrentDate(System.currentTimeMillis())),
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
        habits: List<HabitEntity>,
        deadlines: List<DeadlineEntity>,
        prefs: AppPreferencesSnapshot,
        fitness: FitnessSnapshot,
        draft: DraftState,
        nowMs: Long,
    ): TodayUiState {
        val total = habits.size
        val completed = habits.count { it.isCompleted }
        val fraction = if (total > 0) completed.toFloat() / total.toFloat() else 0f
        val percent = (fraction * 100f).roundToInt()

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
                    courseCode = deadline.courseCode,
                    countdownLabel = AcademicFormatters.formatCountdown(deadline.dueAtEpochMs, nowMs),
                    isOverdue = deadline.dueAtEpochMs <= nowMs,
                )
            }

        val todayIdx = WeekdaySchedule.todayWeekdayIndex(nowMs)
        val scheduledToday = fitness.splits.firstOrNull {
            WeekdaySchedule.isDayAssigned(it.assignedDaysMask, todayIdx)
        }
        val hasAnySchedule = fitness.splits.any { it.assignedDaysMask != 0 }

        val splitSummary = when {
            scheduledToday != null -> {
                buildSplitSummary(
                    split = scheduledToday,
                    allExercises = fitness.exercises,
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
                val fallback = fitness.splits.firstOrNull { it.id == prefs.activeSplitId }
                    ?: fitness.splits.firstOrNull()
                fallback?.let {
                    buildSplitSummary(
                        split = it,
                        allExercises = fitness.exercises,
                        isScheduledToday = false,
                    )
                }
            }
        }

        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
        val todaySleep = fitness.sleepLogs.firstOrNull { it.dateKey == todayKey }
        val sleepSummary = TodaySleepSummaryUi(
            hoursLabel = todaySleep?.let { String.format(Locale.US, "%.1fh", it.hours) },
            isOptimal = (todaySleep?.hours ?: 0f) >= 8.0f,
            isLogged = todaySleep != null,
        )

        return TodayUiState(
            dateReadout = formatCurrentDate(nowMs),
            completedCount = completed,
            totalCount = total,
            completionPercent = percent,
            completionFraction = fraction,
            activeAlerts = activeAlerts,
            isDeadlineCollapsed = prefs.isDeadlineBannerCollapsed,
            activeSplitSummary = splitSummary,
            sleepSummary = sleepSummary,
            habits = habits,
            isAddingHabit = draft.isAddingHabit,
            newHabitDraft = draft.newHabitDraft,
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

    fun toggleDeadlineBanner() {
        viewModelScope.launch {
            repository.toggleDeadlineBannerCollapsed()
        }
    }

    fun toggleHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repository.toggleHabit(habit)
        }
    }

    fun setAddingHabit(active: Boolean) {
        draftState.update {
            it.copy(
                isAddingHabit = active,
                newHabitDraft = if (active) it.newHabitDraft else "",
            )
        }
    }

    fun updateHabitDraft(value: String) {
        draftState.update { it.copy(newHabitDraft = value) }
    }

    fun submitNewHabit() {
        val title = draftState.value.newHabitDraft.trim()
        if (title.isEmpty()) return
        draftState.update { it.copy(isAddingHabit = false, newHabitDraft = "") }
        viewModelScope.launch {
            repository.addHabit(title)
        }
    }

    fun deleteHabit(habitId: Int) {
        val title = uiState.value.habits.firstOrNull { it.id == habitId }?.title ?: return
        viewModelScope.launch {
            repository.deleteHabit(habitId)
            _feedbackEvents.tryEmit(TodayFeedbackEvent.HabitMovedToBin(title))
        }
    }

    fun resetHabitCycle() {
        viewModelScope.launch {
            repository.resetHabitCycle()
        }
    }

    private fun formatCurrentDate(epochMs: Long): String {
        val formatter = SimpleDateFormat("EEE · MMM dd, yyyy", Locale.US)
        return formatter.format(Date(epochMs)).uppercase(Locale.US)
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
