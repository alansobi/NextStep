package com.example.ui.today

import com.example.data.local.DeadlineEntity
import com.example.data.local.HabitEntity

data class TodayUiState(
    val dateReadout: String = "",
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val completionPercent: Int = 0,
    val completionFraction: Float = 0f,
    val activeDeadline: DeadlineEntity? = null,
    val isDeadlineCollapsed: Boolean = false,
    val habits: List<HabitEntity> = emptyList(),
    val isAddingHabit: Boolean = false,
    val newHabitDraft: String = "",
)
