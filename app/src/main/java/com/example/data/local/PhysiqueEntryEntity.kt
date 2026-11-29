package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "physique_entries")
data class PhysiqueEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateEpochMs: Long,
    val weightKg: Float,
    val notes: String,
    val photoDataUrl: String,
)
