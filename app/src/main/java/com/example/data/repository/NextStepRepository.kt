package com.example.data.repository

import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.AppPreferencesStore
import com.example.data.local.DeadlineCategory
import com.example.data.local.DeadlineEntity
import com.example.data.local.HabitEntity
import com.example.data.local.NextStepDao
import com.example.data.local.SelfPacedCourseEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class NextStepRepository(
    private val dao: NextStepDao,
    private val preferencesStore: AppPreferencesStore,
) {
    val habits: Flow<List<HabitEntity>> = dao.observeHabits()
    val activeDeadlines: Flow<List<DeadlineEntity>> = dao.observeActiveDeadlines()
    val activeSelfPacedCourses: Flow<List<SelfPacedCourseEntity>> = dao.observeActiveSelfPacedCourses()
    val preferences: Flow<AppPreferencesSnapshot> = preferencesStore.snapshot

    suspend fun ensureSeededDefaults() {
        val snapshot = preferencesStore.snapshot.first()

        if (!snapshot.hasSeededDefaults) {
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
            preferencesStore.markDefaultsSeeded()
        }

        if (!snapshot.hasSeededAcademics) {
            val nowMs = System.currentTimeMillis()
            val existingCount = dao.getDeadlineCount()
            if (existingCount == 0) {
                dao.insertDeadlines(
                    listOf(
                        DeadlineEntity(
                            title = "Data Structures Midterm",
                            category = DeadlineCategory.EXAM.storageValue,
                            courseCode = "CS 201",
                            dueAtEpochMs = nowMs + 48L * 60L * 60L * 1000L,
                            alertLeadTimeDays = 3,
                        ),
                        DeadlineEntity(
                            title = "Operating Systems Lab 4",
                            category = DeadlineCategory.ASSIGNMENT.storageValue,
                            courseCode = "CS 301",
                            dueAtEpochMs = nowMs + 132L * 60L * 60L * 1000L, // 5d 12h
                            alertLeadTimeDays = 2,
                        ),
                    ),
                )
            } else if (existingCount == 1) {
                dao.insertDeadline(
                    DeadlineEntity(
                        title = "Operating Systems Lab 4",
                        category = DeadlineCategory.ASSIGNMENT.storageValue,
                        courseCode = "CS 301",
                        dueAtEpochMs = nowMs + 132L * 60L * 60L * 1000L,
                        alertLeadTimeDays = 2,
                    ),
                )
            }

            if (dao.getSelfPacedCourseCount() == 0) {
                dao.insertSelfPacedCourse(
                    SelfPacedCourseEntity(
                        title = "MIT 6.824 Distributed Systems",
                        source = "YouTube",
                        totalModules = 32,
                        completedModules = 14,
                        totalLoggedSeconds = (18.5 * 3600).toLong(),
                    ),
                )
            }

            preferencesStore.markAcademicsSeeded()
        }
    }

    // Habits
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

    // Strict Deadlines
    suspend fun addDeadline(
        title: String,
        category: DeadlineCategory,
        courseCode: String,
        dueAtEpochMs: Long,
        alertLeadTimeDays: Int,
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        dao.insertDeadline(
            DeadlineEntity(
                title = trimmedTitle,
                category = category.storageValue,
                courseCode = courseCode.trim(),
                dueAtEpochMs = dueAtEpochMs,
                alertLeadTimeDays = alertLeadTimeDays.coerceIn(1, 30),
                isCompleted = false,
            ),
        )
    }

    suspend fun completeDeadline(deadlineId: Int) {
        dao.markDeadlineCompleted(
            id = deadlineId,
            completedAtEpochMs = System.currentTimeMillis(),
        )
    }

    // Self-Paced Velocity
    suspend fun addSelfPacedCourse(
        title: String,
        source: String,
        totalModules: Int,
        completedModules: Int,
        initialHoursLogged: Double,
    ) {
        val trimmedTitle = title.trim()
        val safeTotal = totalModules.coerceIn(1, 999)
        if (trimmedTitle.isEmpty()) return
        val safeCompleted = completedModules.coerceIn(0, safeTotal)
        val safeSeconds = (initialHoursLogged.coerceAtLeast(0.0) * 3600.0).toLong()
        dao.insertSelfPacedCourse(
            SelfPacedCourseEntity(
                title = trimmedTitle,
                source = source.trim().ifEmpty { "YouTube" },
                totalModules = safeTotal,
                completedModules = safeCompleted,
                totalLoggedSeconds = safeSeconds,
            ),
        )
    }

    suspend fun incrementCourseModule(courseId: Int) {
        val course = dao.getSelfPacedCourseById(courseId) ?: return
        val next = (course.completedModules + 1).coerceAtMost(course.totalModules)
        dao.updateCourseModules(id = courseId, completedModules = next)
    }

    suspend fun toggleCourseStudyTimer(courseId: Int) {
        val nowMs = System.currentTimeMillis()
        val target = dao.getSelfPacedCourseById(courseId) ?: return
        val runningCourses = dao.getRunningStudyCourses()

        // Pause any active study timers first and commit their elapsed seconds
        runningCourses.forEach { running ->
            val startedAt = running.activeStudyStartedEpochMs
            val deltaSeconds = if (startedAt != null && nowMs > startedAt) {
                (nowMs - startedAt) / 1000L
            } else {
                0L
            }
            dao.updateCourseStudyTimer(
                id = running.id,
                totalLoggedSeconds = running.totalLoggedSeconds + deltaSeconds,
                activeStartedMs = null,
            )
        }

        // If target wasn't already running, start it now
        if (target.activeStudyStartedEpochMs == null) {
            dao.updateCourseStudyTimer(
                id = target.id,
                totalLoggedSeconds = target.totalLoggedSeconds,
                activeStartedMs = nowMs,
            )
        }
    }

    suspend fun graduateCourse(courseId: Int) {
        val nowMs = System.currentTimeMillis()
        val course = dao.getSelfPacedCourseById(courseId) ?: return
        val startedAt = course.activeStudyStartedEpochMs
        val deltaSeconds = if (startedAt != null && nowMs > startedAt) {
            (nowMs - startedAt) / 1000L
        } else {
            0L
        }
        dao.graduateCourse(
            id = courseId,
            graduatedAtEpochMs = nowMs,
            totalLoggedSeconds = course.totalLoggedSeconds + deltaSeconds,
        )
    }
}
