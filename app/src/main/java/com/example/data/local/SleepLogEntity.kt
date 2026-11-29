package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sleep_logs")
data class SleepLogEntity(
    @PrimaryKey val dateKey: String,
    val hours: Float,
    val loggedAtEpochMs: Long = System.currentTimeMillis(),
)
