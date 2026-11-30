package com.example.ui.fitness

import com.example.data.local.WorkoutSplitEntity

enum class FitnessSubTab {
    WORKOUT,
    RECOVERY,
    PHYSIQUE_VAULT,
}

data class WorkoutExerciseUi(
    val id: Int,
    val name: String,
    val sets: Int,
    val reps: Int,
    val targetWeight: String,
    val completedSets: List<Boolean>,
    val completedCount: Int,
) {
    val isAllSetsDone: Boolean
        get() = sets > 0 && completedCount >= sets
}

data class SleepDayBarUi(
    val dateKey: String,
    val dayLabel: String,
    val hours: Float,
    val isToday: Boolean,
)

data class PhysiqueEntryUi(
    val id: Int,
    val dateEpochMs: Long,
    val dateLabel: String,
    val weightKg: Float,
    val weightLabel: String,
    val notes: String,
    val photoDataUrl: String,
)

data class AddExerciseModalState(
    val isOpen: Boolean = false,
    val name: String = "",
    val sets: String = "3",
    val reps: String = "10",
    val targetWeight: String = "",
)

data class AddVaultPhotoModalState(
    val isOpen: Boolean = false,
    val dateEpochMs: Long = System.currentTimeMillis(),
    val weightDraft: String = "74.0",
    val notesDraft: String = "",
    val photoDataUrl: String? = null,
)

data class FitnessUiState(
    val activeSubTab: FitnessSubTab = FitnessSubTab.WORKOUT,
    // Workout
    val splits: List<WorkoutSplitEntity> = emptyList(),
    val activeSplitId: Int = -1,
    val activeSplitName: String = "",
    val todayWeekdayIndex: Int = 0,
    val scheduledTodaySplitId: Int? = null,
    val scheduledTodaySplitName: String? = null,
    val isViewingTodaysSplit: Boolean = false,
    val exercises: List<WorkoutExerciseUi> = emptyList(),
    val isAddSplitDialogOpen: Boolean = false,
    val newSplitNameDraft: String = "",
    val newSplitDaysMask: Int = 0,
    val isScheduleSheetOpen: Boolean = false,
    val addExerciseModal: AddExerciseModalState = AddExerciseModalState(),
    // Recovery
    val sleepDraftHours: Float = 7.5f,
    val sleepTodayLogged: Boolean = false,
    val sleepLast7Days: List<SleepDayBarUi> = emptyList(),
    val sleepAverageLabel: String = "0.0h",
    // Physique Vault
    val isVaultUnlocked: Boolean = false,
    val pinInput: String = "",
    val pinError: Boolean = false,
    val isUpdatePinDialogOpen: Boolean = false,
    val newPinDraft: String = "",
    val isCompareMode: Boolean = false,
    val physiqueEntries: List<PhysiqueEntryUi> = emptyList(),
    val leftCompareEntry: PhysiqueEntryUi? = null,
    val rightCompareEntry: PhysiqueEntryUi? = null,
    val weightDeltaLabel: String? = null,
    val weightDeltaPositive: Boolean? = null,
    val addVaultPhotoModal: AddVaultPhotoModalState = AddVaultPhotoModalState(),
)
