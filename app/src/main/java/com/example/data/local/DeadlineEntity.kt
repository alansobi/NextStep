package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DeadlineCategory(val storageValue: String) {
    EXAM("EXAM"),
    ASSIGNMENT("ASSIGNMENT"),
    CERTIFIED_COURSE("CERTIFIED_COURSE");

    companion object {
        fun fromStorage(value: String): DeadlineCategory {
            return entries.firstOrNull { it.storageValue == value } ?: EXAM
        }
    }
}

@Entity(tableName = "deadlines")
data class DeadlineEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String = DeadlineCategory.EXAM.storageValue,
    val courseCode: String = "",
    val dueAtEpochMs: Long,
    val alertLeadTimeDays: Int = 3,
    val isCompleted: Boolean = false,
    val completedAtEpochMs: Long? = null,
)
