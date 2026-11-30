package com.example.ui.today

import com.example.data.local.DeadlineCategory
import com.example.data.local.HabitEntity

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

data class TodayUiState(
    val dateReadout: String = "",
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val completionPercent: Int = 0,
    val completionFraction: Float = 0f,
    val activeAlerts: List<CriticalDeadlineAlertUi> = emptyList(),
    val isDeadlineCollapsed: Boolean = false,
    val activeSplitSummary: ActiveSplitSummaryUi? = null,
    val sleepSummary: TodaySleepSummaryUi = TodaySleepSummaryUi(
        hoursLabel = null,
        isOptimal = false,
        isLogged = false,
    ),
    val habits: List<HabitEntity> = emptyList(),
    val isAddingHabit: Boolean = false,
    val newHabitDraft: String = "",
)
