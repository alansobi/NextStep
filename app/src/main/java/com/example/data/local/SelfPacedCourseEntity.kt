package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "self_paced_courses")
data class SelfPacedCourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val source: String,
    val totalModules: Int,
    val completedModules: Int = 0,
    val totalLoggedSeconds: Long = 0L,
    val activeStudyStartedEpochMs: Long? = null,
    val isGraduated: Boolean = false,
    val graduatedAtEpochMs: Long? = null,
)
