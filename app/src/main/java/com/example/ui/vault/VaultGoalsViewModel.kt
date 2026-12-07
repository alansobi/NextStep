package com.example.ui.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.TrophyCategory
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
    data class ItemMovedToBin(val title: String) : VaultFeedbackEvent
}

class VaultGoalsViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class LocalState(
        val addMilestoneModal: AddMilestoneModalState = AddMilestoneModalState(),
    )

    private val localState = MutableStateFlow(LocalState())
    private val _feedbackEvents = MutableSharedFlow<VaultFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<VaultFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<VaultGoalsUiState> = combine(
        repository.trophies,
        localState,
    ) { trophies, local ->
        val dateFmt = SimpleDateFormat("MMM dd, yyyy", Locale.US)
        val trophyUis = trophies.map { entity ->
            TrophyUi(
                id = entity.id,
                title = entity.title,
                category = TrophyCategory.fromStorage(entity.category),
                completedAtEpochMs = entity.completedAtEpochMs,
                completedDateLabel = dateFmt.format(Date(entity.completedAtEpochMs)),
                takeawayNotes = entity.takeawayNotes,
                isAutomated = !entity.sourceRef.isNullOrBlank(),
            )
        }

        VaultGoalsUiState(
            trophies = trophyUis,
            addMilestoneModal = local.addMilestoneModal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = VaultGoalsUiState(),
    )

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

    fun openEditMilestoneModal(trophy: TrophyUi) {
        localState.update {
            it.copy(
                addMilestoneModal = AddMilestoneModalState(
                    isOpen = true,
                    editingTrophyId = trophy.id,
                    title = trophy.title,
                    category = trophy.category,
                    completedAtEpochMs = trophy.completedAtEpochMs,
                    takeawayNotes = trophy.takeawayNotes,
                ),
            )
        }
    }

    fun closeAddMilestoneModal() {
        localState.update {
            it.copy(addMilestoneModal = AddMilestoneModalState(isOpen = false))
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
        val editingId = modal.editingTrophyId
        localState.update { it.copy(addMilestoneModal = AddMilestoneModalState(isOpen = false)) }
        viewModelScope.launch {
            if (editingId != null) {
                repository.updateTrophy(
                    id = editingId,
                    title = title,
                    category = modal.category,
                    completedAtEpochMs = modal.completedAtEpochMs,
                    takeawayNotes = modal.takeawayNotes,
                )
            } else {
                repository.addTrophy(
                    title = title,
                    category = modal.category,
                    completedAtEpochMs = modal.completedAtEpochMs,
                    takeawayNotes = modal.takeawayNotes,
                )
            }
        }
    }

    fun deleteTrophy(id: Int) {
        val title = uiState.value.trophies.firstOrNull { it.id == id }?.title ?: "Milestone"
        viewModelScope.launch {
            repository.deleteTrophy(id)
            _feedbackEvents.tryEmit(VaultFeedbackEvent.ItemMovedToBin(title))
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
