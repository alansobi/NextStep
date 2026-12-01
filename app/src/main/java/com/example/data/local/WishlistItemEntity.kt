package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WishlistCategory(val storageValue: String) {
    BOOK("BOOK"),
    YOUTUBE_COURSE("YOUTUBE_COURSE"),
    BUILD_PROJECT("BUILD_PROJECT");

    companion object {
        fun fromStorage(value: String): WishlistCategory {
            return entries.firstOrNull { it.storageValue == value } ?: BOOK
        }
    }
}

@Entity(tableName = "wishlist_items")
data class WishlistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String = WishlistCategory.BOOK.storageValue,
    val notes: String = "",
    val linkUrl: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
