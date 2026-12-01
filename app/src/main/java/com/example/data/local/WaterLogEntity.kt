package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey val dateKey: String,
    val checkedMask: Int = 0,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)
