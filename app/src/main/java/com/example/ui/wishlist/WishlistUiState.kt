package com.example.ui.wishlist

data class WishlistItemUi(
    val id: Int,
    val title: String,
    val tag: String,
    val notes: String,
    val linkUrl: String = "",
)

data class AddWishlistModalState(
    val isOpen: Boolean = false,
    val editingItemId: Int? = null,
    val title: String = "",
    val tag: String = "",
    val isAddingInlineTag: Boolean = false,
    val inlineTagDraft: String = "",
    val linkUrl: String = "",
    val notes: String = "",
)

data class AddWishlistTagDialogState(
    val isOpen: Boolean = false,
    val tagName: String = "",
)

data class PromoteCourseModalState(
    val itemId: Int = -1,
    val title: String = "",
    val totalModules: String = "12",
    val initialHours: String = "0",
) {
    val isOpen: Boolean
        get() = itemId > 0
}

data class PromoteDeadlineModalState(
    val itemId: Int = -1,
    val title: String = "",
    val dueAtEpochMs: Long = System.currentTimeMillis() + 7L * 86_400_000L,
    val alertLeadDays: Int = 3,
) {
    val isOpen: Boolean
        get() = itemId > 0
}

data class WishlistUiState(
    val wishlistFilter: String? = null,
    val availableTags: List<String> = emptyList(),
    val wishlistItems: List<WishlistItemUi> = emptyList(),
    val totalWishlistCount: Int = 0,
    val taggedCount: Int = 0,
    val tagCount: Int = 0,
    val addWishlistModal: AddWishlistModalState = AddWishlistModalState(),
    val addTagDialog: AddWishlistTagDialogState = AddWishlistTagDialogState(),
    val tagToDelete: String? = null,
    val promoteChooserItem: WishlistItemUi? = null,
    val promoteCourseModal: PromoteCourseModalState = PromoteCourseModalState(),
    val promoteDeadlineModal: PromoteDeadlineModalState = PromoteDeadlineModalState(),
)
