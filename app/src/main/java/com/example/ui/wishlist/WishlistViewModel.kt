package com.example.ui.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.NextStepRepository
import com.example.util.AcademicFormatters
import java.util.Calendar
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

sealed interface WishlistFeedbackEvent {
    data class PromotedToToday(val title: String) : WishlistFeedbackEvent
    data class PromotedToCourse(val title: String) : WishlistFeedbackEvent
    data class PromotedToDeadline(val title: String) : WishlistFeedbackEvent
    data class ItemMovedToBin(val title: String) : WishlistFeedbackEvent
}

class WishlistViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class LocalState(
        val wishlistFilter: String? = null,
        val addWishlistModal: AddWishlistModalState = AddWishlistModalState(),
        val addTagDialog: AddWishlistTagDialogState = AddWishlistTagDialogState(),
        val tagToDelete: String? = null,
        val promoteChooserItem: WishlistItemUi? = null,
        val promoteCourseModal: PromoteCourseModalState = PromoteCourseModalState(),
        val promoteDeadlineModal: PromoteDeadlineModalState = PromoteDeadlineModalState(),
    )

    private val localState = MutableStateFlow(LocalState())
    private val _feedbackEvents = MutableSharedFlow<WishlistFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<WishlistFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<WishlistUiState> = combine(
        repository.wishlistItems,
        repository.preferences,
        localState,
    ) { wishlistItems, prefs, local ->
        val allWishlistUis = wishlistItems.map { entity ->
            WishlistItemUi(
                id = entity.id,
                title = entity.title,
                tag = AcademicFormatters.sanitizeWishlistTag(entity.category),
                notes = entity.notes,
                linkUrl = entity.linkUrl,
            )
        }

        val mergedTags = buildList {
            val seen = HashSet<String>()
            prefs.wishlistTags.forEach { raw ->
                val clean = AcademicFormatters.sanitizeWishlistTag(raw)
                if (clean.isNotEmpty() && seen.add(clean.lowercase(Locale.US))) {
                    add(clean)
                }
            }
            allWishlistUis.forEach { item ->
                if (item.tag.isNotEmpty() && seen.add(item.tag.lowercase(Locale.US))) {
                    add(item.tag)
                }
            }
        }

        val activeFilter = local.wishlistFilter?.let { filter ->
            mergedTags.firstOrNull { it.equals(filter, ignoreCase = true) }
        }
        val filteredWishlist = if (activeFilter == null) {
            allWishlistUis
        } else {
            allWishlistUis.filter { it.tag.equals(activeFilter, ignoreCase = true) }
        }
        val taggedCount = allWishlistUis.count { it.tag.isNotEmpty() }

        WishlistUiState(
            wishlistFilter = activeFilter,
            availableTags = mergedTags,
            wishlistItems = filteredWishlist,
            totalWishlistCount = allWishlistUis.size,
            taggedCount = taggedCount,
            tagCount = mergedTags.size,
            addWishlistModal = local.addWishlistModal,
            addTagDialog = local.addTagDialog,
            tagToDelete = local.tagToDelete,
            promoteChooserItem = local.promoteChooserItem,
            promoteCourseModal = local.promoteCourseModal,
            promoteDeadlineModal = local.promoteDeadlineModal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = WishlistUiState(),
    )

    fun selectWishlistFilter(tag: String?) {
        val clean = AcademicFormatters.sanitizeWishlistTag(tag).ifEmpty { null }
        localState.update { it.copy(wishlistFilter = clean) }
    }

    fun openAddTagDialog() {
        localState.update {
            it.copy(addTagDialog = AddWishlistTagDialogState(isOpen = true, tagName = ""))
        }
    }

    fun closeAddTagDialog() {
        localState.update {
            it.copy(addTagDialog = AddWishlistTagDialogState(isOpen = false, tagName = ""))
        }
    }

    fun updateNewTagName(value: String) {
        if (value.length <= 32) {
            localState.update {
                it.copy(addTagDialog = it.addTagDialog.copy(tagName = value))
            }
        }
    }

    fun submitNewTag() {
        val clean = AcademicFormatters.sanitizeWishlistTag(localState.value.addTagDialog.tagName)
        if (clean.isEmpty()) return
        localState.update {
            it.copy(addTagDialog = AddWishlistTagDialogState(isOpen = false, tagName = ""))
        }
        viewModelScope.launch {
            repository.addWishlistTag(clean)
        }
    }

    fun requestDeleteTag(tag: String) {
        val clean = AcademicFormatters.sanitizeWishlistTag(tag)
        if (clean.isEmpty()) return
        localState.update { it.copy(tagToDelete = clean) }
    }

    fun dismissDeleteTagDialog() {
        localState.update { it.copy(tagToDelete = null) }
    }

    fun confirmDeleteTag() {
        val target = localState.value.tagToDelete ?: return
        localState.update { state ->
            val clearFilter = state.wishlistFilter?.equals(target, ignoreCase = true) == true
            val clearModalTag = state.addWishlistModal.tag.equals(target, ignoreCase = true)
            state.copy(
                tagToDelete = null,
                wishlistFilter = if (clearFilter) null else state.wishlistFilter,
                addWishlistModal = if (clearModalTag) {
                    state.addWishlistModal.copy(tag = "")
                } else {
                    state.addWishlistModal
                },
            )
        }
        viewModelScope.launch {
            repository.removeWishlistTag(target)
        }
    }

    fun openAddWishlistModal() {
        localState.update { state ->
            itCopyModal(
                state = state,
                modal = AddWishlistModalState(
                    isOpen = true,
                    tag = state.wishlistFilter.orEmpty(),
                ),
            )
        }
    }

    private fun itCopyModal(state: LocalState, modal: AddWishlistModalState): LocalState =
        state.copy(addWishlistModal = modal)

    fun openEditWishlistModal(item: WishlistItemUi) {
        localState.update {
            it.copy(
                addWishlistModal = AddWishlistModalState(
                    isOpen = true,
                    editingItemId = item.id,
                    title = item.title,
                    tag = item.tag,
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

    fun selectWishlistModalTag(tag: String) {
        val clean = AcademicFormatters.sanitizeWishlistTag(tag)
        localState.update { state ->
            val current = state.addWishlistModal.tag
            val next = if (clean.isNotEmpty() && current.equals(clean, ignoreCase = true)) {
                ""
            } else {
                clean
            }
            state.copy(addWishlistModal = state.addWishlistModal.copy(tag = next))
        }
    }

    fun toggleInlineAddTag(open: Boolean) {
        localState.update {
            it.copy(
                addWishlistModal = it.addWishlistModal.copy(
                    isAddingInlineTag = open,
                    inlineTagDraft = if (open) it.addWishlistModal.inlineTagDraft else "",
                ),
            )
        }
    }

    fun updateInlineTagDraft(value: String) {
        if (value.length <= 32) {
            localState.update {
                it.copy(addWishlistModal = it.addWishlistModal.copy(inlineTagDraft = value))
            }
        }
    }

    fun submitInlineTag() {
        val clean = AcademicFormatters.sanitizeWishlistTag(localState.value.addWishlistModal.inlineTagDraft)
        if (clean.isEmpty()) return
        localState.update {
            it.copy(
                addWishlistModal = it.addWishlistModal.copy(
                    tag = clean,
                    isAddingInlineTag = false,
                    inlineTagDraft = "",
                ),
            )
        }
        viewModelScope.launch {
            repository.addWishlistTag(clean)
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
        val resolvedTag = if (modal.isAddingInlineTag && modal.inlineTagDraft.isNotBlank()) {
            AcademicFormatters.sanitizeWishlistTag(modal.inlineTagDraft)
        } else {
            AcademicFormatters.sanitizeWishlistTag(modal.tag)
        }
        localState.update { it.copy(addWishlistModal = AddWishlistModalState(isOpen = false)) }
        viewModelScope.launch {
            if (editingId != null) {
                repository.updateWishlistItem(
                    id = editingId,
                    title = title,
                    tag = resolvedTag,
                    notes = modal.notes,
                    linkUrl = modal.linkUrl,
                )
            } else {
                repository.addWishlistItem(
                    title = title,
                    tag = resolvedTag,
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
        localState.update { it.copy(promoteChooserItem = item) }
    }

    fun dismissPromoteChooser() {
        localState.update { it.copy(promoteChooserItem = null) }
    }

    fun promoteChooserToToday() {
        val item = localState.value.promoteChooserItem ?: return
        localState.update { it.copy(promoteChooserItem = null) }
        viewModelScope.launch {
            val promotedTitle = repository.promoteWishlistItemToTask(item.id)
            if (promotedTitle != null) {
                _feedbackEvents.tryEmit(WishlistFeedbackEvent.PromotedToToday(promotedTitle))
            }
        }
    }

    fun promoteChooserToCourse() {
        val item = localState.value.promoteChooserItem ?: return
        localState.update {
            it.copy(
                promoteChooserItem = null,
                promoteCourseModal = PromoteCourseModalState(
                    itemId = item.id,
                    title = item.title,
                    totalModules = "12",
                    initialHours = "0",
                ),
            )
        }
    }

    fun promoteChooserToDeadline() {
        val item = localState.value.promoteChooserItem ?: return
        localState.update {
            it.copy(
                promoteChooserItem = null,
                promoteDeadlineModal = PromoteDeadlineModalState(
                    itemId = item.id,
                    title = item.title,
                    dueAtEpochMs = System.currentTimeMillis() + 7L * 86_400_000L,
                    alertLeadDays = 3,
                ),
            )
        }
    }

    fun closePromoteCourseModal() {
        localState.update { it.copy(promoteCourseModal = PromoteCourseModalState()) }
    }

    fun updatePromoteCourseModules(value: String) {
        if (value.length <= 3 && value.all { it.isDigit() }) {
            localState.update {
                it.copy(promoteCourseModal = it.promoteCourseModal.copy(totalModules = value))
            }
        }
    }

    fun updatePromoteCourseHours(value: String) {
        if (value.length <= 6 && value.all { it.isDigit() || it == '.' }) {
            localState.update {
                it.copy(promoteCourseModal = it.promoteCourseModal.copy(initialHours = value))
            }
        }
    }

    fun submitPromoteCourse() {
        val modal = localState.value.promoteCourseModal
        val total = modal.totalModules.toIntOrNull() ?: 0
        if (!modal.isOpen || total <= 0) return
        val hours = modal.initialHours.toDoubleOrNull() ?: 0.0
        localState.update { it.copy(promoteCourseModal = PromoteCourseModalState()) }
        viewModelScope.launch {
            val promotedTitle = repository.promoteWishlistItemToCourse(
                itemId = modal.itemId,
                totalModules = total,
                initialHoursLogged = hours,
            )
            if (promotedTitle != null) {
                _feedbackEvents.tryEmit(WishlistFeedbackEvent.PromotedToCourse(promotedTitle))
            }
        }
    }

    fun closePromoteDeadlineModal() {
        localState.update { it.copy(promoteDeadlineModal = PromoteDeadlineModalState()) }
    }

    fun applyPromoteDeadlineOffsetDays(days: Long) {
        val targetMs = System.currentTimeMillis() + days * 86_400_000L
        localState.update {
            it.copy(promoteDeadlineModal = it.promoteDeadlineModal.copy(dueAtEpochMs = targetMs))
        }
    }

    fun updatePromoteDeadlineDateMillis(utcSelectedDateMillis: Long) {
        val merged = mergeUtcDate(
            baseEpochMs = localState.value.promoteDeadlineModal.dueAtEpochMs,
            utcSelectedDateMillis = utcSelectedDateMillis,
        )
        localState.update {
            it.copy(promoteDeadlineModal = it.promoteDeadlineModal.copy(dueAtEpochMs = merged))
        }
    }

    fun updatePromoteDeadlineTime(hour: Int, minute: Int) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = localState.value.promoteDeadlineModal.dueAtEpochMs
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        localState.update {
            it.copy(promoteDeadlineModal = it.promoteDeadlineModal.copy(dueAtEpochMs = cal.timeInMillis))
        }
    }

    fun updatePromoteDeadlineLeadDays(days: Int) {
        localState.update {
            it.copy(promoteDeadlineModal = it.promoteDeadlineModal.copy(alertLeadDays = days.coerceIn(1, 30)))
        }
    }

    fun submitPromoteDeadline() {
        val modal = localState.value.promoteDeadlineModal
        if (!modal.isOpen) return
        localState.update { it.copy(promoteDeadlineModal = PromoteDeadlineModalState()) }
        viewModelScope.launch {
            val promotedTitle = repository.promoteWishlistItemToDeadline(
                itemId = modal.itemId,
                dueAtEpochMs = modal.dueAtEpochMs,
                alertLeadTimeDays = modal.alertLeadDays,
            )
            if (promotedTitle != null) {
                _feedbackEvents.tryEmit(WishlistFeedbackEvent.PromotedToDeadline(promotedTitle))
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
