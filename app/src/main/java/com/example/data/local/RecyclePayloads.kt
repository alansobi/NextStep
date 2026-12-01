package com.example.data.local

import kotlinx.serialization.Serializable

@Serializable
data class DailyTaskRecyclePayload(
    val title: String,
    val dueDateKey: String = "",
    val isCompleted: Boolean = false,
    val completedAtEpochMs: Long? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

@Serializable
data class DeadlineRecyclePayload(
    val title: String,
    val category: String,
    val courseCode: String,
    val dueAtEpochMs: Long,
    val alertLeadTimeDays: Int,
    val isCompleted: Boolean,
    val completedAtEpochMs: Long?,
)

@Serializable
data class CourseRecyclePayload(
    val title: String,
    val source: String,
    val totalModules: Int,
    val completedModules: Int,
    val totalLoggedSeconds: Long,
    val isGraduated: Boolean,
    val graduatedAtEpochMs: Long?,
)

@Serializable
data class WorkoutExerciseRecyclePayload(
    val splitId: Int,
    val name: String,
    val sets: Int,
    val reps: Int,
    val targetWeight: String,
    val completedSetsMask: Int,
    val sortOrder: Int,
)

@Serializable
data class WorkoutSplitRecyclePayload(
    val originalSplitId: Int,
    val name: String,
    val sortOrder: Int,
    val assignedDaysMask: Int,
    val exercises: List<WorkoutExerciseRecyclePayload>,
)

@Serializable
data class PhysiqueEntryRecyclePayload(
    val dateEpochMs: Long,
    val weightKg: Float,
    val notes: String,
    val photoDataUrl: String,
)

@Serializable
data class TrophyRecyclePayload(
    val title: String,
    val category: String,
    val completedAtEpochMs: Long,
    val takeawayNotes: String,
    val sourceRef: String?,
)

@Serializable
data class WishlistItemRecyclePayload(
    val title: String,
    val category: String,
    val notes: String,
    val linkUrl: String = "",
    val createdAtEpochMs: Long,
)
