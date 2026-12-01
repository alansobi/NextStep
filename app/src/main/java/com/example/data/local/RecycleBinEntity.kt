package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class RecycleSourceSection(val storageValue: String) {
    TODAY("TODAY"),
    ACADEMICS("ACADEMICS"),
    FITNESS("FITNESS"),
    VAULT("VAULT");

    companion object {
        fun fromStorage(value: String): RecycleSourceSection {
            return entries.firstOrNull { it.storageValue == value } ?: TODAY
        }
    }
}

enum class RecycleItemType(
    val storageValue: String,
    val section: RecycleSourceSection,
) {
    TASK("TASK", RecycleSourceSection.TODAY),
    DEADLINE("DEADLINE", RecycleSourceSection.ACADEMICS),
    COURSE("COURSE", RecycleSourceSection.ACADEMICS),
    WORKOUT_SPLIT("WORKOUT_SPLIT", RecycleSourceSection.FITNESS),
    WORKOUT_EXERCISE("WORKOUT_EXERCISE", RecycleSourceSection.FITNESS),
    PHYSIQUE_ENTRY("PHYSIQUE_ENTRY", RecycleSourceSection.FITNESS),
    TROPHY("TROPHY", RecycleSourceSection.VAULT),
    WISHLIST_ITEM("WISHLIST_ITEM", RecycleSourceSection.VAULT);

    companion object {
        fun fromStorage(value: String): RecycleItemType {
            if (value == "HABIT") return TASK
            return entries.firstOrNull { it.storageValue == value } ?: TASK
        }
    }
}

@Entity(
    tableName = "recycle_bin_items",
    indices = [Index(value = ["expiresAtEpochMs"])],
)
data class RecycleBinEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val itemType: String,
    val sourceSection: String,
    val title: String,
    val subtitle: String = "",
    val payloadJson: String,
    val deletedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
)
