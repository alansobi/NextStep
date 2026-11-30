package com.example.ui.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.TrophyCategory
import com.example.data.local.WishlistCategory
import com.example.data.repository.NextStepRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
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

sealed interface VaultFeedbackEvent {
    data class BookPromoted(val title: String) : VaultFeedbackEvent
    data class YouTubePromoted(val title: String) : VaultFeedbackEvent
    data class ProjectPromoted(val title: String) : VaultFeedbackEvent
    data class ItemMovedToBin(val title: String) : VaultFeedbackEvent
}

class VaultGoalsViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class LocalState(
        val selectedSegment: VaultGoalsSegment = VaultGoalsSegment.TROPHY_ROOM,
        val wishlistFilter: WishlistCategory? = null,
        val addMilestoneModal: AddMilestoneModalState = AddMilestoneModalState(),
        val addWishlistModal: AddWishlistModalState = AddWishlistModalState(),
        val promoteYouTubeModal: PromoteYouTubeModalState = PromoteYouTubeModalState(),
        val promoteProjectModal: PromoteProjectModalState = PromoteProjectModalState(),
    )

    private val localState = MutableStateFlow(LocalState())
    private val _feedbackEvents = MutableSharedFlow<VaultFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<VaultFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<VaultGoalsUiState> = combine(
        repository.trophies,
        repository.wishlistItems,
        localState,
    ) { trophies, wishlistItems, local ->
        val dateFmt = SimpleDateFormat("MMM dd, yyyy", Locale.US)
        val trophyUis = trophies.map { entity ->
            TrophyUi(
                id = entity.id,
                title = entity.title,
                category = TrophyCategory.fromStorage(entity.category),
                completedDateLabel = dateFmt.format(Date(entity.completedAtEpochMs)),
                takeawayNotes = entity.takeawayNotes,
                isAutomated = !entity.sourceRef.isNullOrBlank(),
            )
        }
        val allWishlistUis = wishlistItems.map { entity ->
            WishlistItemUi(
                id = entity.id,
                title = entity.title,
                category = WishlistCategory.fromStorage(entity.category),
                notes = entity.notes,
            )
        }
        val filteredWishlist = allWishlistUis.filter { item ->
            local.wishlistFilter == null || item.category == local.wishlistFilter
        }
        val booksCount = allWishlistUis.count { it.category == WishlistCategory.BOOK }
        val buildCourseCount = allWishlistUis.size - booksCount

        VaultGoalsUiState(
            selectedSegment = local.selectedSegment,
            trophies = trophyUis,
            wishlistFilter = local.wishlistFilter,
            wishlistItems = filteredWishlist,
            totalWishlistCount = allWishlistUis.size,
            wishlistBooksCount = booksCount,
            wishlistBuildAndCourseCount = buildCourseCount,
            addMilestoneModal = local.addMilestoneModal,
            addWishlistModal = local.addWishlistModal,
            promoteYouTubeModal = local.promoteYouTubeModal,
            promoteProjectModal = local.promoteProjectModal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = VaultGoalsUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
        }
    }

    fun selectSegment(segment: VaultGoalsSegment) {
        localState.update { it.copy(selectedSegment = segment) }
    }

    fun selectWishlistFilter(category: WishlistCategory?) {
        localState.update { it.copy(wishlistFilter = category) }
    }

    // Manual Trophy Room Logging
    fun openAddMilestoneModal() {
        localState.update {
            it.copy(
                addMilestoneModal = AddMilestoneModalState(
                    isOpen = true,
                    completedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun closeAddMilestoneModal() {
        localState.update {
            it.copy(addMilestoneModal = it.addMilestoneModal.copy(isOpen = false))
        }
    }

    fun updateMilestoneTitle(value: String) {
        localState.update {
            it.copy(addMilestoneModal = it.addMilestoneModal.copy(title = value))
        }
    }

    fun updateMilestoneCategory(category: TrophyCategory) {
        localState.update {
            it.copy(addMilestoneModal = it.addMilestoneModal.copy(category = category))
        }
    }

    fun updateMilestoneDateMillis(utcSelectedDateMillis: Long) {
        val localMillis = mergeUtcDate(
            baseEpochMs = localState.value.addMilestoneModal.completedAtEpochMs,
            utcSelectedDateMillis = utcSelectedDateMillis,
        )
        localState.update {
            it.copy(addMilestoneModal = it.addMilestoneModal.copy(completedAtEpochMs = localMillis))
        }
    }

    fun updateMilestoneNotes(value: String) {
        localState.update {
            it.copy(addMilestoneModal = it.addMilestoneModal.copy(takeawayNotes = value))
        }
    }

    fun submitMilestone() {
        val modal = localState.value.addMilestoneModal
        val title = modal.title.trim()
        if (title.isEmpty()) return
        localState.update { it.copy(addMilestoneModal = AddMilestoneModalState(isOpen = false)) }
        viewModelScope.launch {
            repository.addTrophy(
                title = title,
                category = modal.category,
                completedAtEpochMs = modal.completedAtEpochMs,
                takeawayNotes = modal.takeawayNotes,
            )
        }
    }

    fun deleteTrophy(id: Int) {
        val title = uiState.value.trophies.firstOrNull { it.id == id }?.title ?: "Milestone"
        viewModelScope.launch {
            repository.deleteTrophy(id)
            _feedbackEvents.tryEmit(VaultFeedbackEvent.ItemMovedToBin(title))
        }
    }

    // Backlog Wishlist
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

    fun closeAddWishlistModal() {
        localState.update {
            it.copy(addWishlistModal = it.addWishlistModal.copy(isOpen = false))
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

    fun updateWishlistNotes(value: String) {
        localState.update {
            it.copy(addWishlistModal = it.addWishlistModal.copy(notes = value))
        }
    }

    fun submitWishlistItem() {
        val modal = localState.value.addWishlistModal
        val title = modal.title.trim()
        if (title.isEmpty()) return
        localState.update { it.copy(addWishlistModal = AddWishlistModalState(isOpen = false)) }
        viewModelScope.launch {
            repository.addWishlistItem(
                title = title,
                category = modal.category,
                notes = modal.notes,
            )
        }
    }

    fun deleteWishlistItem(id: Int) {
        val title = uiState.value.wishlistItems.firstOrNull { it.id == id }?.title ?: "Wishlist item"
        viewModelScope.launch {
            repository.deleteWishlistItem(id)
            _feedbackEvents.tryEmit(VaultFeedbackEvent.ItemMovedToBin(title))
        }
    }

    // One-Tap Promotion Workflows
    fun onPromoteWishlistItemClicked(item: WishlistItemUi) {
        when (item.category) {
            WishlistCategory.BOOK -> {
                viewModelScope.launch {
                    val promotedTitle = repository.promoteBookWishlistItem(item.id)
                    if (promotedTitle != null) {
                        _feedbackEvents.tryEmit(VaultFeedbackEvent.BookPromoted(promotedTitle))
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
                _feedbackEvents.tryEmit(VaultFeedbackEvent.YouTubePromoted(promotedTitle))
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
                _feedbackEvents.tryEmit(VaultFeedbackEvent.ProjectPromoted(promotedTitle))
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
                    return VaultGoalsViewModel(repository) as T
                }
            }
    }
}
