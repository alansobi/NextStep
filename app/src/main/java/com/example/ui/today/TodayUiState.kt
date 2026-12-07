package com.example.ui.today

import com.example.data.backup.BackupArchivePreview
import com.example.data.local.DailyTaskEntity
import com.example.data.local.DeadlineCategory

data class CriticalDeadlineAlertUi(
    val id: Int,
    val title: String,
    val category: DeadlineCategory,
    val courseCode: String,
    val countdownLabel: String,
    val isOverdue: Boolean,
)

data class ActiveSplitSummaryUi(
    val splitName: String,
    val completedExercises: Int,
    val totalExercises: Int,
    val completedSets: Int,
    val totalSets: Int,
    val isScheduledToday: Boolean = false,
    val isRestDay: Boolean = false,
) {
    val isSessionComplete: Boolean
        get() = !isRestDay && totalSets > 0 && completedSets >= totalSets
}

data class TodaySleepSummaryUi(
    val hoursLabel: String?,
    val isOptimal: Boolean,
    val isLogged: Boolean,
)

data class DailyTaskUi(
    val entity: DailyTaskEntity,
    val dueDateLabel: String,
) {
    val id: Int get() = entity.id
    val title: String get() = entity.title
    val isCompleted: Boolean get() = entity.isCompleted
}

enum class BackupOperation {
    NONE,
    EXPORTING,
    IMPORTING,
}

data class EditTaskModalState(
    val taskId: Int,
    val titleDraft: String,
    val dueDateKey: String,
)

data class TodayUiState(
    val wishlistCount: Int = 0,
    val recycleBinCount: Int = 0,
    val activeAlerts: List<CriticalDeadlineAlertUi> = emptyList(),
    val isDeadlineCollapsed: Boolean = true,
    val isWaterTrackerEnabled: Boolean = false,
    val activeSplitSummary: ActiveSplitSummaryUi? = null,
    val sleepSummary: TodaySleepSummaryUi = TodaySleepSummaryUi(
        hoursLabel = null,
        isOptimal = false,
        isLogged = false,
    ),
    val waterCheckedMask: Int = 0,
    val pendingTasks: List<DailyTaskUi> = emptyList(),
    val todayTasks: List<DailyTaskUi> = emptyList(),
    val isAddingTask: Boolean = false,
    val newTaskDraft: String = "",
    val editTaskModal: EditTaskModalState? = null,
    val backupOperation: BackupOperation = BackupOperation.NONE,
    val pendingBackupImport: BackupArchivePreview? = null,
) {
    val isBackupBusy: Boolean
        get() = backupOperation != BackupOperation.NONE
}
