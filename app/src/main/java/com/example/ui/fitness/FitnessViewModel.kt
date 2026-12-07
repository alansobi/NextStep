package com.example.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.SleepLogEntity
import com.example.data.local.WorkoutExerciseEntity
import com.example.data.local.WorkoutSplitEntity
import com.example.data.repository.NextStepRepository
import com.example.util.WeekdaySchedule
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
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

sealed interface FitnessFeedbackEvent {
    data class SleepLogged(val hoursLabel: String) : FitnessFeedbackEvent
    data class SplitDeleted(val name: String) : FitnessFeedbackEvent
    data object CannotDeleteLastSplit : FitnessFeedbackEvent
    data class ExerciseMovedToBin(val name: String) : FitnessFeedbackEvent
}

class FitnessViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class LocalUiState(
        val activeSubTab: FitnessSubTab = FitnessSubTab.WORKOUT,
        val isAddSplitDialogOpen: Boolean = false,
        val newSplitNameDraft: String = "",
        val newSplitDaysMask: Int = 0,
        val editingSplitId: Int? = null,
        val editSplitNameDraft: String = "",
        val editSplitDaysMask: Int = 0,
        val isPlanDialogOpen: Boolean = false,
        val addExerciseModal: AddExerciseModalState = AddExerciseModalState(),
        val selectedSleepDateKey: String? = null,
        val sleepDraftHours: Float? = null,
    )

    private val localState = MutableStateFlow(LocalUiState())
    private val _feedbackEvents = MutableSharedFlow<FitnessFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<FitnessFeedbackEvent> = _feedbackEvents.asSharedFlow()

    private val fitnessDbFlow = combine(
        repository.workoutSplits,
        repository.workoutExercises,
        repository.sleepLogs,
        repository.preferences,
    ) { splits, exercises, sleepLogs, prefs ->
        DbBundle(
            splits = splits,
            exercises = exercises,
            sleepLogs = sleepLogs,
            prefs = prefs,
        )
    }

    private data class DbBundle(
        val splits: List<WorkoutSplitEntity>,
        val exercises: List<WorkoutExerciseEntity>,
        val sleepLogs: List<SleepLogEntity>,
        val prefs: AppPreferencesSnapshot,
    )

    val uiState: StateFlow<FitnessUiState> = combine(
        fitnessDbFlow,
        localState,
    ) { db, local ->
        buildUiState(db, local)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FitnessUiState(),
    )

    private fun buildUiState(db: DbBundle, local: LocalUiState): FitnessUiState {
        val todayIdx = WeekdaySchedule.todayWeekdayIndex()
        val scheduledTodaySplit = db.splits.firstOrNull {
            WeekdaySchedule.isDayAssigned(it.assignedDaysMask, todayIdx)
        }
        val activeSplit = db.splits.firstOrNull { it.id == db.prefs.activeSplitId }
            ?: scheduledTodaySplit
            ?: db.splits.firstOrNull()
        val activeSplitId = activeSplit?.id ?: -1
        val activeExercises = db.exercises
            .filter { it.splitId == activeSplitId }
            .map { ex ->
                val setList = List(ex.sets.coerceAtLeast(1)) { idx ->
                    (ex.completedSetsMask and (1 shl idx)) != 0
                }
                WorkoutExerciseUi(
                    id = ex.id,
                    name = ex.name,
                    sets = ex.sets,
                    reps = ex.reps,
                    targetWeight = ex.targetWeight,
                    completedSets = setList,
                    completedCount = setList.count { it },
                )
            }

        // Sleep 7-day window
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayLabelFmt = SimpleDateFormat("EEE", Locale.US)
        val selectedTitleFmt = SimpleDateFormat("EEE, MMM dd", Locale.US)
        val todayKey = keyFmt.format(Date())
        val logsByKey = db.sleepLogs.associateBy { it.dateKey }
        val todayLoggedEntry = logsByKey[todayKey]

        val rawDays = (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = keyFmt.format(cal.time)
            val label = dayLabelFmt.format(cal.time).uppercase(Locale.US)
            Triple(key, label, cal.time)
        }
        val validKeys = rawDays.map { it.first }.toSet()
        val effectiveSelectedKey = local.selectedSleepDateKey?.takeIf { it in validKeys } ?: todayKey
        val selectedEntry = logsByKey[effectiveSelectedKey]
        val selectedDayMeta = rawDays.firstOrNull { it.first == effectiveSelectedKey }
        val selectedDateLabel = if (effectiveSelectedKey == todayKey) {
            null
        } else {
            selectedDayMeta?.third?.let { selectedTitleFmt.format(it).uppercase(Locale.US) }
                ?: effectiveSelectedKey
        }

        val bars = rawDays.map { (key, label, _) ->
            SleepDayBarUi(
                dateKey = key,
                dayLabel = label,
                hours = logsByKey[key]?.hours ?: 0f,
                isToday = key == todayKey,
                isSelected = key == effectiveSelectedKey,
            )
        }
        val loggedBars = bars.filter { it.hours > 0f }
        val avgHours = if (loggedBars.isNotEmpty()) {
            loggedBars.map { it.hours.toDouble() }.average()
        } else {
            0.0
        }
        val avgLabel = String.format(Locale.US, "%.1fh", avgHours)
        val sleepDraft = local.sleepDraftHours ?: selectedEntry?.hours ?: 7.5f

        return FitnessUiState(
            activeSubTab = local.activeSubTab,
            splits = db.splits,
            activeSplitId = activeSplitId,
            activeSplitName = activeSplit?.name.orEmpty(),
            todayWeekdayIndex = todayIdx,
            scheduledTodaySplitId = scheduledTodaySplit?.id,
            scheduledTodaySplitName = scheduledTodaySplit?.name,
            isViewingTodaysSplit = scheduledTodaySplit != null && scheduledTodaySplit.id == activeSplitId,
            exercises = activeExercises,
            isAddSplitDialogOpen = local.isAddSplitDialogOpen,
            newSplitNameDraft = local.newSplitNameDraft,
            newSplitDaysMask = local.newSplitDaysMask,
            editingSplitId = local.editingSplitId,
            editSplitNameDraft = local.editSplitNameDraft,
            editSplitDaysMask = local.editSplitDaysMask,
            isPlanDialogOpen = local.isPlanDialogOpen,
            addExerciseModal = local.addExerciseModal,
            sleepDraftHours = sleepDraft,
            sleepTodayLogged = todayLoggedEntry != null,
            selectedSleepDateKey = effectiveSelectedKey,
            selectedSleepDateLabel = selectedDateLabel,
            selectedSleepLogged = selectedEntry != null,
            sleepLast7Days = bars,
            sleepAverageLabel = avgLabel,
        )
    }

    fun selectSubTab(tab: FitnessSubTab) {
        localState.update { it.copy(activeSubTab = tab) }
    }

    // Workout Actions
    fun selectSplit(splitId: Int) {
        viewModelScope.launch {
            repository.selectActiveSplit(splitId)
        }
    }

    fun jumpToTodaysScheduledSplit() {
        viewModelScope.launch {
            repository.syncTodayScheduledSplit(forceSelectToday = true)
        }
    }

    fun openAddSplitDialog() {
        localState.update {
            it.copy(
                isAddSplitDialogOpen = true,
                newSplitNameDraft = "",
                newSplitDaysMask = 0,
            )
        }
    }

    fun closeAddSplitDialog() {
        localState.update {
            it.copy(
                isAddSplitDialogOpen = false,
                newSplitNameDraft = "",
                newSplitDaysMask = 0,
            )
        }
    }

    fun updateNewSplitName(name: String) {
        localState.update { it.copy(newSplitNameDraft = name) }
    }

    fun toggleNewSplitDay(dayIndex: Int) {
        localState.update {
            it.copy(newSplitDaysMask = WeekdaySchedule.toggleDayBit(it.newSplitDaysMask, dayIndex))
        }
    }

    fun submitNewSplit() {
        val name = localState.value.newSplitNameDraft.trim()
        val mask = localState.value.newSplitDaysMask
        if (name.isEmpty()) return
        localState.update {
            it.copy(
                isAddSplitDialogOpen = false,
                newSplitNameDraft = "",
                newSplitDaysMask = 0,
            )
        }
        viewModelScope.launch {
            repository.createSplit(name = name, assignedDaysMask = mask)
        }
    }

    fun openEditSplitDialog(split: WorkoutSplitEntity) {
        localState.update {
            it.copy(
                editingSplitId = split.id,
                editSplitNameDraft = split.name,
                editSplitDaysMask = split.assignedDaysMask,
            )
        }
    }

    fun closeEditSplitDialog() {
        localState.update {
            it.copy(
                editingSplitId = null,
                editSplitNameDraft = "",
                editSplitDaysMask = 0,
            )
        }
    }

    fun updateEditSplitName(name: String) {
        localState.update { it.copy(editSplitNameDraft = name) }
    }

    fun toggleEditSplitDay(dayIndex: Int) {
        localState.update {
            it.copy(editSplitDaysMask = WeekdaySchedule.toggleDayBit(it.editSplitDaysMask, dayIndex))
        }
    }

    fun submitEditSplit() {
        val splitId = localState.value.editingSplitId ?: return
        val name = localState.value.editSplitNameDraft.trim()
        val mask = localState.value.editSplitDaysMask
        if (name.isEmpty()) return
        localState.update {
            it.copy(
                editingSplitId = null,
                editSplitNameDraft = "",
                editSplitDaysMask = 0,
            )
        }
        viewModelScope.launch {
            repository.renameWorkoutSplit(splitId = splitId, newName = name)
            repository.updateSplitSchedule(splitId = splitId, newDaysMask = mask)
        }
    }

    fun openPlanDialog() {
        localState.update { it.copy(isPlanDialogOpen = true) }
    }

    fun closePlanDialog() {
        localState.update { it.copy(isPlanDialogOpen = false) }
    }

    fun assignDayToSplit(dayIndex: Int, targetSplitId: Int?) {
        viewModelScope.launch {
            repository.assignDayToSplit(dayIndex = dayIndex, targetSplitId = targetSplitId)
        }
    }

    fun deleteSplit(splitId: Int) {
        if (uiState.value.splits.size <= 1) {
            _feedbackEvents.tryEmit(FitnessFeedbackEvent.CannotDeleteLastSplit)
            return
        }
        if (localState.value.editingSplitId == splitId) {
            closeEditSplitDialog()
        }
        viewModelScope.launch {
            val deletedName = repository.deleteWorkoutSplit(splitId)
            if (deletedName != null) {
                _feedbackEvents.tryEmit(FitnessFeedbackEvent.SplitDeleted(deletedName))
            } else {
                _feedbackEvents.tryEmit(FitnessFeedbackEvent.CannotDeleteLastSplit)
            }
        }
    }

    fun openAddExerciseModal() {
        if (uiState.value.activeSplitId <= 0) {
            openAddSplitDialog()
            return
        }
        localState.update {
            it.copy(addExerciseModal = AddExerciseModalState(isOpen = true))
        }
    }

    fun openEditExerciseModal(exercise: WorkoutExerciseUi) {
        localState.update {
            it.copy(
                addExerciseModal = AddExerciseModalState(
                    isOpen = true,
                    editingExerciseId = exercise.id,
                    name = exercise.name,
                    sets = exercise.sets.toString(),
                    reps = exercise.reps.toString(),
                    targetWeight = exercise.targetWeight,
                ),
            )
        }
    }

    fun closeAddExerciseModal() {
        localState.update {
            it.copy(addExerciseModal = AddExerciseModalState(isOpen = false))
        }
    }

    fun updateExerciseName(value: String) {
        localState.update { it.copy(addExerciseModal = it.addExerciseModal.copy(name = value)) }
    }

    fun updateExerciseSets(value: String) {
        if (value.length <= 2 && value.all { it.isDigit() }) {
            localState.update { it.copy(addExerciseModal = it.addExerciseModal.copy(sets = value)) }
        }
    }

    fun updateExerciseReps(value: String) {
        if (value.length <= 3 && value.all { it.isDigit() }) {
            localState.update { it.copy(addExerciseModal = it.addExerciseModal.copy(reps = value)) }
        }
    }

    fun updateExerciseWeight(value: String) {
        localState.update { it.copy(addExerciseModal = it.addExerciseModal.copy(targetWeight = value)) }
    }

    fun submitNewExercise() {
        val splitId = uiState.value.activeSplitId
        val modal = localState.value.addExerciseModal
        val name = modal.name.trim()
        val sets = modal.sets.toIntOrNull() ?: 0
        val reps = modal.reps.toIntOrNull() ?: 0
        if (name.isEmpty() || sets <= 0 || reps <= 0) return
        val editingId = modal.editingExerciseId
        if (editingId == null && splitId <= 0) return

        localState.update { it.copy(addExerciseModal = AddExerciseModalState(isOpen = false)) }
        viewModelScope.launch {
            if (editingId != null) {
                repository.updateWorkoutExercise(
                    exerciseId = editingId,
                    name = name,
                    sets = sets,
                    reps = reps,
                    targetWeight = modal.targetWeight,
                )
            } else {
                repository.addExercise(
                    splitId = splitId,
                    name = name,
                    sets = sets,
                    reps = reps,
                    targetWeight = modal.targetWeight,
                )
            }
        }
    }

    fun toggleExerciseSet(exerciseId: Int, setIndex: Int) {
        viewModelScope.launch {
            repository.toggleExerciseSet(exerciseId = exerciseId, setIndex = setIndex)
        }
    }

    fun deleteExercise(exerciseId: Int) {
        val name = uiState.value.exercises.firstOrNull { it.id == exerciseId }?.name.orEmpty()
        viewModelScope.launch {
            repository.deleteExercise(exerciseId)
            if (name.isNotEmpty()) {
                _feedbackEvents.tryEmit(FitnessFeedbackEvent.ExerciseMovedToBin(name))
            }
        }
    }

    fun resetActiveSplitSets() {
        val splitId = uiState.value.activeSplitId
        if (splitId <= 0) return
        viewModelScope.launch {
            repository.resetSplitSets(splitId)
        }
    }

    // Sleep Telemetry
    fun selectSleepDate(dateKey: String) {
        val existingHours = uiState.value.sleepLast7Days
            .firstOrNull { it.dateKey == dateKey }
            ?.hours
            ?.takeIf { it > 0f }
        localState.update {
            it.copy(
                selectedSleepDateKey = dateKey,
                sleepDraftHours = existingHours ?: 7.5f,
            )
        }
    }

    fun stepSleepHours(delta: Float) {
        val current = uiState.value.sleepDraftHours
        val stepped = ((current + delta) * 2f).roundToInt() / 2f
        localState.update { it.copy(sleepDraftHours = stepped.coerceIn(0f, 16f)) }
    }

    fun setSleepHours(hours: Float) {
        localState.update { it.copy(sleepDraftHours = hours.coerceIn(0f, 16f)) }
    }

    fun saveTodaySleep() {
        val hours = uiState.value.sleepDraftHours
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val targetDateKey = uiState.value.selectedSleepDateKey.ifBlank { keyFmt.format(Date()) }
        viewModelScope.launch {
            repository.upsertSleepLog(dateKey = targetDateKey, hours = hours)
            val label = String.format(Locale.US, "%.1fh", hours)
            _feedbackEvents.tryEmit(FitnessFeedbackEvent.SleepLogged(label))
        }
    }

    companion object {
        fun factory(repository: NextStepRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FitnessViewModel(repository) as T
                }
            }
    }
}
