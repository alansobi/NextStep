package com.example.data.repository

import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.AppPreferencesStore
import com.example.data.local.DeadlineEntity
import com.example.data.local.HabitEntity
import com.example.data.local.NextStepDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class NextStepRepository(
    private val dao: NextStepDao,
    private val preferencesStore: AppPreferencesStore,
) {
    val habits: Flow<List<HabitEntity>> = dao.observeHabits()
    val activeDeadlines: Flow<List<DeadlineEntity>> = dao.observeActiveDeadlines()
    val preferences: Flow<AppPreferencesSnapshot> = preferencesStore.snapshot

    suspend fun ensureSeededDefaults() {
        val snapshot = preferencesStore.snapshot.first()
        if (snapshot.hasSeededDefaults) return

        if (dao.getHabitCount() == 0) {
            dao.insertHabits(
                listOf(
                    HabitEntity(
                        title = "Deep Reading — 30 mins",
                        isCompleted = false,
                        sortOrder = 0,
                    ),
                    HabitEntity(
                        title = "8h Sleep Window",
                        isCompleted = false,
                        sortOrder = 1,
                    ),
                    HabitEntity(
                        title = "Hydration — 3L",
                        isCompleted = false,
                        sortOrder = 2,
                    ),
                ),
            )
        }

        if (dao.getDeadlineCount() == 0) {
            dao.insertDeadlines(
                listOf(
                    DeadlineEntity(
                        title = "Data Structures Midterm",
                        dueLabel = "Due in 48h",
                        courseCode = "CS 201",
                        severity = "CRITICAL",
                        dueAtEpochMs = System.currentTimeMillis() + 48L * 60L * 60L * 1000L,
                    ),
                ),
            )
        }

        preferencesStore.markDefaultsSeeded()
    }

    suspend fun toggleHabit(habit: HabitEntity) {
        dao.updateHabitCompletion(id = habit.id, isCompleted = !habit.isCompleted)
    }

    suspend fun addHabit(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val nextSortOrder = dao.getMaxHabitSortOrder() + 1
        dao.insertHabit(
            HabitEntity(
                title = trimmed,
                isCompleted = false,
                sortOrder = nextSortOrder,
            ),
        )
    }

    suspend fun deleteHabit(id: Int) {
        dao.deleteHabitById(id)
    }

    suspend fun resetHabitCycle() {
        dao.resetAllHabits()
    }

    suspend fun toggleDeadlineBannerCollapsed() {
        preferencesStore.toggleDeadlineBannerCollapsed()
    }
}
