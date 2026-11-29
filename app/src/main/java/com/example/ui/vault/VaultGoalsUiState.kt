package com.example.ui.vault

import com.example.data.local.TrophyCategory
import com.example.data.local.WishlistCategory

enum class VaultGoalsSegment {
    TROPHY_ROOM,
    BACKLOG_WISHLIST,
}

data class TrophyUi(
    val id: Int,
    val title: String,
    val category: TrophyCategory,
    val completedDateLabel: String,
    val takeawayNotes: String,
    val isAutomated: Boolean,
)

data class WishlistItemUi(
    val id: Int,
    val title: String,
    val category: WishlistCategory,
    val notes: String,
)

data class AddMilestoneModalState(
    val isOpen: Boolean = false,
    val title: String = "",
    val category: TrophyCategory = TrophyCategory.ACADEMIC_PROJECT,
    val completedAtEpochMs: Long = System.currentTimeMillis(),
    val takeawayNotes: String = "",
)

data class AddWishlistModalState(
    val isOpen: Boolean = false,
    val title: String = "",
    val category: WishlistCategory = WishlistCategory.BOOK,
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

data class VaultGoalsUiState(
    val selectedSegment: VaultGoalsSegment = VaultGoalsSegment.TROPHY_ROOM,
    val trophies: List<TrophyUi> = emptyList(),
    val wishlistFilter: WishlistCategory? = null,
    val wishlistItems: List<WishlistItemUi> = emptyList(),
    val totalWishlistCount: Int = 0,
    val wishlistBooksCount: Int = 0,
    val wishlistBuildAndCourseCount: Int = 0,
    val addMilestoneModal: AddMilestoneModalState = AddMilestoneModalState(),
    val addWishlistModal: AddWishlistModalState = AddWishlistModalState(),
    val promoteYouTubeModal: PromoteYouTubeModalState = PromoteYouTubeModalState(),
    val promoteProjectModal: PromoteProjectModalState = PromoteProjectModalState(),
)
