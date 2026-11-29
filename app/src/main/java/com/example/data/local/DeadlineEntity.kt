package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "deadlines")
data class DeadlineEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val dueLabel: String,
    val courseCode: String,
    val severity: String = "CRITICAL",
    val dueAtEpochMs: Long = System.currentTimeMillis() + 48L * 60L * 60L * 1000L,
    val isDismissed: Boolean = false,
)
