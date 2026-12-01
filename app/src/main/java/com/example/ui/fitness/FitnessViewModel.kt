package com.example.ui.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.PhysiqueEntryEntity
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
    data object PinUpdated : FitnessFeedbackEvent
    data class SplitDeleted(val name: String) : FitnessFeedbackEvent
    data object CannotDeleteLastSplit : FitnessFeedbackEvent
    data class ExerciseMovedToBin(val name: String) : FitnessFeedbackEvent
    data object PhysiqueMovedToBin : FitnessFeedbackEvent
}

class FitnessViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class LocalUiState(
        val activeSubTab: FitnessSubTab = FitnessSubTab.WORKOUT,
        val isAddSplitDialogOpen: Boolean = false,
        val newSplitNameDraft: String = "",
        val newSplitDaysMask: Int = 0,
        val isPlanDialogOpen: Boolean = false,
        val addExerciseModal: AddExerciseModalState = AddExerciseModalState(),
        val sleepDraftHours: Float? = null,
        val isVaultUnlocked: Boolean = false,
        val pinInput: String = "",
        val pinError: Boolean = false,
        val isUpdatePinDialogOpen: Boolean = false,
        val newPinDraft: String = "",
        val isCompareMode: Boolean = false,
        val leftCompareId: Int? = null,
        val rightCompareId: Int? = null,
        val addVaultPhotoModal: AddVaultPhotoModalState = AddVaultPhotoModalState(),
    )

    private val localState = MutableStateFlow(LocalUiState())
    private val _feedbackEvents = MutableSharedFlow<FitnessFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<FitnessFeedbackEvent> = _feedbackEvents.asSharedFlow()

    private val fitnessDbFlow = combine(
        repository.workoutSplits,
        repository.workoutExercises,
        repository.sleepLogs,
        repository.physiqueEntries,
        repository.preferences,
    ) { splits, exercises, sleepLogs, physiqueEntries, prefs ->
        DbBundle(
            splits = splits,
            exercises = exercises,
            sleepLogs = sleepLogs,
            physiqueEntries = physiqueEntries,
            prefs = prefs,
        )
    }

    private data class DbBundle(
        val splits: List<WorkoutSplitEntity>,
        val exercises: List<WorkoutExerciseEntity>,
        val sleepLogs: List<SleepLogEntity>,
        val physiqueEntries: List<PhysiqueEntryEntity>,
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

    init {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
        }
    }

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
        val todayKey = keyFmt.format(Date())
        val logsByKey = db.sleepLogs.associateBy { it.dateKey }
        val todayLoggedEntry = logsByKey[todayKey]

        val bars = (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = keyFmt.format(cal.time)
            val label = dayLabelFmt.format(cal.time).uppercase(Locale.US)
            SleepDayBarUi(
                dateKey = key,
                dayLabel = label,
                hours = logsByKey[key]?.hours ?: 0f,
                isToday = key == todayKey,
            )
        }
        val loggedBars = bars.filter { it.hours > 0f }
        val avgHours = if (loggedBars.isNotEmpty()) {
            loggedBars.map { it.hours.toDouble() }.average()
        } else {
            0.0
        }
        val avgLabel = String.format(Locale.US, "%.1fh", avgHours)
        val sleepDraft = local.sleepDraftHours ?: todayLoggedEntry?.hours ?: 7.5f

        // Physique Vault
        val dateDisplayFmt = SimpleDateFormat("MMM dd, yyyy", Locale.US)
        val entriesUi = db.physiqueEntries.map { entry ->
            PhysiqueEntryUi(
                id = entry.id,
                dateEpochMs = entry.dateEpochMs,
                dateLabel = dateDisplayFmt.format(Date(entry.dateEpochMs)),
                weightKg = entry.weightKg,
                weightLabel = String.format(Locale.US, "%.1f kg", entry.weightKg),
                notes = entry.notes,
                photoDataUrl = entry.photoDataUrl,
            )
        }
        val rightEntry = entriesUi.firstOrNull { it.id == local.rightCompareId }
            ?: entriesUi.firstOrNull()
        val leftEntry = entriesUi.firstOrNull { it.id == local.leftCompareId }
            ?: entriesUi.getOrNull(1)
            ?: entriesUi.firstOrNull()

        var deltaLabel: String? = null
        var deltaPositive: Boolean? = null
        if (leftEntry != null && rightEntry != null && entriesUi.size >= 2) {
            val diff = rightEntry.weightKg - leftEntry.weightKg
            val rounded = (diff * 10f).roundToInt() / 10f
            val sign = if (rounded > 0f) "+" else ""
            deltaLabel = String.format(Locale.US, "%s%.1f kg", sign, rounded)
            deltaPositive = rounded > 0f
        }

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
            isPlanDialogOpen = local.isPlanDialogOpen,
            addExerciseModal = local.addExerciseModal,
            sleepDraftHours = sleepDraft,
            sleepTodayLogged = todayLoggedEntry != null,
            sleepLast7Days = bars,
            sleepAverageLabel = avgLabel,
            isVaultUnlocked = local.isVaultUnlocked,
            pinInput = local.pinInput,
            pinError = local.pinError,
            isUpdatePinDialogOpen = local.isUpdatePinDialogOpen,
            newPinDraft = local.newPinDraft,
            isCompareMode = local.isCompareMode,
            physiqueEntries = entriesUi,
            leftCompareEntry = leftEntry,
            rightCompareEntry = rightEntry,
            weightDeltaLabel = deltaLabel,
            weightDeltaPositive = deltaPositive,
            addVaultPhotoModal = local.addVaultPhotoModal,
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

    fun closeAddExerciseModal() {
        localState.update {
            it.copy(addExerciseModal = it.addExerciseModal.copy(isOpen = false))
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
        if (splitId <= 0 || name.isEmpty() || sets <= 0 || reps <= 0) return

        localState.update { it.copy(addExerciseModal = AddExerciseModalState(isOpen = false)) }
        viewModelScope.launch {
            repository.addExercise(
                splitId = splitId,
                name = name,
                sets = sets,
                reps = reps,
                targetWeight = modal.targetWeight,
            )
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
        val todayKey = keyFmt.format(Date())
        viewModelScope.launch {
            repository.upsertSleepLog(dateKey = todayKey, hours = hours)
            val label = String.format(Locale.US, "%.1fh", hours)
            _feedbackEvents.tryEmit(FitnessFeedbackEvent.SleepLogged(label))
        }
    }

    // Private Physique Vault PIN & Entries
    fun appendPinDigit(digit: Char) {
        val current = localState.value.pinInput
        if (current.length >= 4 || !digit.isDigit()) return
        val next = current + digit
        if (next.length < 4) {
            localState.update { it.copy(pinInput = next, pinError = false) }
        } else {
            viewModelScope.launch {
                val expected = repository.preferences.first().vaultPin
                if (next == expected) {
                    localState.update {
                        it.copy(
                            isVaultUnlocked = true,
                            pinInput = "",
                            pinError = false,
                        )
                    }
                } else {
                    localState.update {
                        it.copy(
                            pinInput = "",
                            pinError = true,
                        )
                    }
                }
            }
        }
    }

    fun backspacePinDigit() {
        localState.update {
            it.copy(
                pinInput = it.pinInput.dropLast(1),
                pinError = false,
            )
        }
    }

    fun lockVault() {
        localState.update {
            it.copy(
                isVaultUnlocked = false,
                pinInput = "",
                pinError = false,
                isCompareMode = false,
            )
        }
    }

    fun openUpdatePinDialog() {
        localState.update { it.copy(isUpdatePinDialogOpen = true, newPinDraft = "") }
    }

    fun closeUpdatePinDialog() {
        localState.update { it.copy(isUpdatePinDialogOpen = false, newPinDraft = "") }
    }

    fun updateNewPinDraft(value: String) {
        if (value.length <= 4 && value.all { it.isDigit() }) {
            localState.update { it.copy(newPinDraft = value) }
        }
    }

    fun submitNewPin() {
        val pin = localState.value.newPinDraft
        if (pin.length != 4) return
        localState.update { it.copy(isUpdatePinDialogOpen = false, newPinDraft = "") }
        viewModelScope.launch {
            repository.updateVaultPin(pin)
            _feedbackEvents.tryEmit(FitnessFeedbackEvent.PinUpdated)
        }
    }

    fun toggleCompareMode() {
        localState.update { it.copy(isCompareMode = !it.isCompareMode) }
    }

    fun selectLeftCompareEntry(id: Int) {
        localState.update { it.copy(leftCompareId = id) }
    }

    fun selectRightCompareEntry(id: Int) {
        localState.update { it.copy(rightCompareId = id) }
    }

    fun openAddVaultPhotoModal() {
        localState.update {
            it.copy(
                addVaultPhotoModal = AddVaultPhotoModalState(
                    isOpen = true,
                    dateEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun closeAddVaultPhotoModal() {
        localState.update {
            it.copy(addVaultPhotoModal = it.addVaultPhotoModal.copy(isOpen = false))
        }
    }

    fun updateVaultPhotoDataUrl(dataUrl: String) {
        localState.update {
            it.copy(addVaultPhotoModal = it.addVaultPhotoModal.copy(photoDataUrl = dataUrl))
        }
    }

    fun updateVaultPhotoDateMillis(utcSelectedDateMillis: Long) {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcSelectedDateMillis
        }
        val localCal = Calendar.getInstance().apply {
            timeInMillis = localState.value.addVaultPhotoModal.dateEpochMs
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        }
        localState.update {
            it.copy(addVaultPhotoModal = it.addVaultPhotoModal.copy(dateEpochMs = localCal.timeInMillis))
        }
    }

    fun updateVaultWeightDraft(value: String) {
        if (value.length <= 6 && value.all { it.isDigit() || it == '.' }) {
            localState.update {
                it.copy(addVaultPhotoModal = it.addVaultPhotoModal.copy(weightDraft = value))
            }
        }
    }

    fun updateVaultNotesDraft(value: String) {
        localState.update {
            it.copy(addVaultPhotoModal = it.addVaultPhotoModal.copy(notesDraft = value))
        }
    }

    fun submitVaultPhotoEntry() {
        val modal = localState.value.addVaultPhotoModal
        val dataUrl = modal.photoDataUrl ?: return
        val weight = modal.weightDraft.toFloatOrNull() ?: return
        localState.update {
            it.copy(addVaultPhotoModal = AddVaultPhotoModalState(isOpen = false))
        }
        viewModelScope.launch {
            repository.addPhysiqueEntry(
                dateEpochMs = modal.dateEpochMs,
                weightKg = weight,
                notes = modal.notesDraft,
                photoDataUrl = dataUrl,
            )
        }
    }

    fun deletePhysiqueEntry(id: Int) {
        viewModelScope.launch {
            repository.deletePhysiqueEntry(id)
            _feedbackEvents.tryEmit(FitnessFeedbackEvent.PhysiqueMovedToBin)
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
