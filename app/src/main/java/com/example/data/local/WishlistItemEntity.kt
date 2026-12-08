package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

val LEGACY_PREBUILT_WISHLIST_TAGS = setOf("BOOK", "YOUTUBE_COURSE", "BUILD_PROJECT")

@Entity(tableName = "wishlist_items")
data class WishlistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String = "",
    val notes: String = "",
    val linkUrl: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
