package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_exercises",
    indices = [Index(value = ["splitId"])],
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val splitId: Int,
    val name: String,
    val sets: Int,
    val reps: Int,
    val targetWeight: String,
    val completedSetsMask: Int = 0,
    val sortOrder: Int = 0,
)
