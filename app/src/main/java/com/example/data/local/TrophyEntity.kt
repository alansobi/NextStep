package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TrophyCategory(val storageValue: String) {
    COURSE("COURSE"),
    ACADEMIC_PROJECT("ACADEMIC_PROJECT"),
    PHYSIQUE("PHYSIQUE"),
    SKILL("SKILL");

    companion object {
        fun fromStorage(value: String): TrophyCategory {
            return entries.firstOrNull { it.storageValue == value } ?: COURSE
        }
    }
}

@Entity(
    tableName = "trophies",
    indices = [Index(value = ["sourceRef"])],
)
data class TrophyEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String = TrophyCategory.COURSE.storageValue,
    val completedAtEpochMs: Long,
    val takeawayNotes: String = "",
    val sourceRef: String? = null,
)
