package com.example.ui.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.WishlistCategory
import com.example.data.repository.NextStepRepository
import java.util.Calendar
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WishlistFeedbackEvent {
    data class BookPromoted(val title: String) : WishlistFeedbackEvent
    data class YouTubePromoted(val title: String) : WishlistFeedbackEvent
    data class ProjectPromoted(val title: String) : WishlistFeedbackEvent
    data class ItemMovedToBin(val title: String) : WishlistFeedbackEvent
}

class WishlistViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class LocalState(
        val wishlistFilter: WishlistCategory? = null,
        val addWishlistModal: AddWishlistModalState = AddWishlistModalState(),
        val promoteYouTubeModal: PromoteYouTubeModalState = PromoteYouTubeModalState(),
        val promoteProjectModal: PromoteProjectModalState = PromoteProjectModalState(),
    )

    private val localState = MutableStateFlow(LocalState())
    private val _feedbackEvents = MutableSharedFlow<WishlistFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<WishlistFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<WishlistUiState> = combine(
        repository.wishlistItems,
        localState,
    ) { wishlistItems, local ->
        val allWishlistUis = wishlistItems.map { entity ->
            WishlistItemUi(
                id = entity.id,
                title = entity.title,
                category = WishlistCategory.fromStorage(entity.category),
                notes = entity.notes,
                linkUrl = entity.linkUrl,
            )
        }
        val filteredWishlist = allWishlistUis.filter { item ->
            local.wishlistFilter == null || item.category == local.wishlistFilter
        }
        val booksCount = allWishlistUis.count { it.category == WishlistCategory.BOOK }
        val buildCourseCount = allWishlistUis.size - booksCount

        WishlistUiState(
            wishlistFilter = local.wishlistFilter,
            wishlistItems = filteredWishlist,
            totalWishlistCount = allWishlistUis.size,
            wishlistBooksCount = booksCount,
            wishlistBuildAndCourseCount = buildCourseCount,
            addWishlistModal = local.addWishlistModal,
            promoteYouTubeModal = local.promoteYouTubeModal,
            promoteProjectModal = local.promoteProjectModal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = WishlistUiState(),
    )

    fun selectWishlistFilter(category: WishlistCategory?) {
        localState.update { it.copy(wishlistFilter = category) }
    }

    fun openAddWishlistModal() {
        localState.update {
            it.copy(
                addWishlistModal = AddWishlistModalState(
                    isOpen = true,
                    category = localState.value.wishlistFilter ?: WishlistCategory.BOOK,
                ),
            )
        }
    }

    fun openEditWishlistModal(item: WishlistItemUi) {
        localState.update {
            it.copy(
                addWishlistModal = AddWishlistModalState(
                    isOpen = true,
                    editingItemId = item.id,
                    title = item.title,
                    category = item.category,
                    linkUrl = item.linkUrl,
                    notes = item.notes,
                ),
            )
        }
    }

    fun closeAddWishlistModal() {
        localState.update {
            it.copy(addWishlistModal = AddWishlistModalState(isOpen = false))
        }
    }

    fun updateWishlistTitle(value: String) {
        localState.update {
            it.copy(addWishlistModal = it.addWishlistModal.copy(title = value))
        }
    }

    fun updateWishlistCategory(category: WishlistCategory) {
        localState.update {
            it.copy(addWishlistModal = it.addWishlistModal.copy(category = category))
        }
    }

    fun updateWishlistLinkUrl(value: String) {
        localState.update {
            it.copy(addWishlistModal = it.addWishlistModal.copy(linkUrl = value))
        }
    }

    fun updateWishlistNotes(value: String) {
        localState.update {
            it.copy(addWishlistModal = it.addWishlistModal.copy(notes = value))
        }
    }

    fun submitWishlistItem() {
        val modal = localState.value.addWishlistModal
        val title = modal.title.trim()
        if (title.isEmpty()) return
        val editingId = modal.editingItemId
        localState.update { it.copy(addWishlistModal = AddWishlistModalState(isOpen = false)) }
        viewModelScope.launch {
            if (editingId != null) {
                repository.updateWishlistItem(
                    id = editingId,
                    title = title,
                    category = modal.category,
                    notes = modal.notes,
                    linkUrl = modal.linkUrl,
                )
            } else {
                repository.addWishlistItem(
                    title = title,
                    category = modal.category,
                    notes = modal.notes,
                    linkUrl = modal.linkUrl,
                )
            }
        }
    }

    fun deleteWishlistItem(id: Int) {
        val title = uiState.value.wishlistItems.firstOrNull { it.id == id }?.title ?: "Wishlist item"
        viewModelScope.launch {
            repository.deleteWishlistItem(id)
            _feedbackEvents.tryEmit(WishlistFeedbackEvent.ItemMovedToBin(title))
        }
    }

    fun onPromoteWishlistItemClicked(item: WishlistItemUi) {
        when (item.category) {
            WishlistCategory.BOOK -> {
                viewModelScope.launch {
                    val promotedTitle = repository.promoteBookWishlistItem(item.id)
                    if (promotedTitle != null) {
                        _feedbackEvents.tryEmit(WishlistFeedbackEvent.BookPromoted(promotedTitle))
                    }
                }
            }

            WishlistCategory.YOUTUBE_COURSE -> {
                localState.update {
                    it.copy(
                        promoteYouTubeModal = PromoteYouTubeModalState(
                            itemId = item.id,
                            title = item.title,
                            totalModules = "12",
                            initialHours = "0",
                        ),
                    )
                }
            }

            WishlistCategory.BUILD_PROJECT -> {
                localState.update {
                    it.copy(
                        promoteProjectModal = PromoteProjectModalState(
                            itemId = item.id,
                            title = item.title,
                            dueAtEpochMs = System.currentTimeMillis() + 7L * 86_400_000L,
                            alertLeadDays = 3,
                        ),
                    )
                }
            }
        }
    }

    fun closePromoteYouTubeModal() {
        localState.update { it.copy(promoteYouTubeModal = PromoteYouTubeModalState()) }
    }

    fun updatePromoteYouTubeModules(value: String) {
        if (value.length <= 3 && value.all { it.isDigit() }) {
            localState.update {
                it.copy(promoteYouTubeModal = it.promoteYouTubeModal.copy(totalModules = value))
            }
        }
    }

    fun updatePromoteYouTubeHours(value: String) {
        if (value.length <= 6 && value.all { it.isDigit() || it == '.' }) {
            localState.update {
                it.copy(promoteYouTubeModal = it.promoteYouTubeModal.copy(initialHours = value))
            }
        }
    }

    fun submitPromoteYouTube() {
        val modal = localState.value.promoteYouTubeModal
        val total = modal.totalModules.toIntOrNull() ?: 0
        if (!modal.isOpen || total <= 0) return
        val hours = modal.initialHours.toDoubleOrNull() ?: 0.0
        localState.update { it.copy(promoteYouTubeModal = PromoteYouTubeModalState()) }
        viewModelScope.launch {
            val promotedTitle = repository.promoteYouTubeWishlistItem(
                itemId = modal.itemId,
                totalModules = total,
                initialHoursLogged = hours,
            )
            if (promotedTitle != null) {
                _feedbackEvents.tryEmit(WishlistFeedbackEvent.YouTubePromoted(promotedTitle))
            }
        }
    }

    fun closePromoteProjectModal() {
        localState.update { it.copy(promoteProjectModal = PromoteProjectModalState()) }
    }

    fun applyPromoteProjectOffsetDays(days: Long) {
        val targetMs = System.currentTimeMillis() + days * 86_400_000L
        localState.update {
            it.copy(promoteProjectModal = it.promoteProjectModal.copy(dueAtEpochMs = targetMs))
        }
    }

    fun updatePromoteProjectDateMillis(utcSelectedDateMillis: Long) {
        val merged = mergeUtcDate(
            baseEpochMs = localState.value.promoteProjectModal.dueAtEpochMs,
            utcSelectedDateMillis = utcSelectedDateMillis,
        )
        localState.update {
            it.copy(promoteProjectModal = it.promoteProjectModal.copy(dueAtEpochMs = merged))
        }
    }

    fun updatePromoteProjectTime(hour: Int, minute: Int) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = localState.value.promoteProjectModal.dueAtEpochMs
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        localState.update {
            it.copy(promoteProjectModal = it.promoteProjectModal.copy(dueAtEpochMs = cal.timeInMillis))
        }
    }

    fun updatePromoteProjectLeadDays(days: Int) {
        localState.update {
            it.copy(promoteProjectModal = it.promoteProjectModal.copy(alertLeadDays = days.coerceIn(1, 30)))
        }
    }

    fun submitPromoteProject() {
        val modal = localState.value.promoteProjectModal
        if (!modal.isOpen) return
        localState.update { it.copy(promoteProjectModal = PromoteProjectModalState()) }
        viewModelScope.launch {
            val promotedTitle = repository.promoteBuildProjectWishlistItem(
                itemId = modal.itemId,
                dueAtEpochMs = modal.dueAtEpochMs,
                alertLeadTimeDays = modal.alertLeadDays,
            )
            if (promotedTitle != null) {
                _feedbackEvents.tryEmit(WishlistFeedbackEvent.ProjectPromoted(promotedTitle))
            }
        }
    }

    private fun mergeUtcDate(baseEpochMs: Long, utcSelectedDateMillis: Long): Long {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcSelectedDateMillis
        }
        val localCal = Calendar.getInstance().apply {
            timeInMillis = baseEpochMs
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        }
        return localCal.timeInMillis
    }

    companion object {
        fun factory(repository: NextStepRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WishlistViewModel(repository) as T
                }
            }
    }
}
