package com.example.ui.wishlist

import com.example.data.local.WishlistCategory

data class WishlistItemUi(
    val id: Int,
    val title: String,
    val category: WishlistCategory,
    val notes: String,
    val linkUrl: String = "",
)

data class AddWishlistModalState(
    val isOpen: Boolean = false,
    val editingItemId: Int? = null,
    val title: String = "",
    val category: WishlistCategory = WishlistCategory.BOOK,
    val linkUrl: String = "",
    val notes: String = "",
)

data class PromoteYouTubeModalState(
    val itemId: Int = -1,
    val title: String = "",
    val totalModules: String = "12",
    val initialHours: String = "0",
) {
    val isOpen: Boolean
        get() = itemId > 0
}

data class PromoteProjectModalState(
    val itemId: Int = -1,
    val title: String = "",
    val dueAtEpochMs: Long = System.currentTimeMillis() + 7L * 86_400_000L,
    val alertLeadDays: Int = 3,
) {
    val isOpen: Boolean
        get() = itemId > 0
}

data class WishlistUiState(
    val wishlistFilter: WishlistCategory? = null,
    val wishlistItems: List<WishlistItemUi> = emptyList(),
    val totalWishlistCount: Int = 0,
    val wishlistBooksCount: Int = 0,
    val wishlistBuildAndCourseCount: Int = 0,
    val addWishlistModal: AddWishlistModalState = AddWishlistModalState(),
    val promoteYouTubeModal: PromoteYouTubeModalState = PromoteYouTubeModalState(),
    val promoteProjectModal: PromoteProjectModalState = PromoteProjectModalState(),
)
