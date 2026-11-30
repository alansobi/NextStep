package com.example.ui.recycle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.RecycleBinEntity
import com.example.data.local.RecycleItemType
import com.example.data.local.RecycleSourceSection
import com.example.data.repository.NextStepRepository
import kotlinx.coroutines.delay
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

sealed interface RecycleFeedbackEvent {
    data class ItemRestored(
        val title: String,
        val itemType: RecycleItemType,
    ) : RecycleFeedbackEvent

    data object BinEmptied : RecycleFeedbackEvent
}

class RecycleBinViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class LocalUiState(
        val activeFilter: RecycleFilter = RecycleFilter.ALL,
        val isEmptyBinDialogOpen: Boolean = false,
    )

    private val localState = MutableStateFlow(LocalUiState())
    private val tickerNowMs = MutableStateFlow(System.currentTimeMillis())
    private val _feedbackEvents = MutableSharedFlow<RecycleFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<RecycleFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<RecycleBinUiState> = combine(
        repository.recycleBinItems,
        localState,
        tickerNowMs,
    ) { entities, local, nowMs ->
        buildUiState(entities = entities, local = local, nowMs = nowMs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = RecycleBinUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
            repository.purgeExpiredRecycleItems()
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                val nowMs = System.currentTimeMillis()
                tickerNowMs.value = nowMs
                repository.purgeExpiredRecycleItems(nowMs)
            }
        }
    }

    private fun buildUiState(
        entities: List<RecycleBinEntity>,
        local: LocalUiState,
        nowMs: Long,
    ): RecycleBinUiState {
        val activeEntities = entities.filter { it.expiresAtEpochMs > nowMs }
        val expiringThresholdMs = 48L * 60L * 60L * 1000L
        val expiringSoonCount = activeEntities.count { (it.expiresAtEpochMs - nowMs) <= expiringThresholdMs }

        val filtered = activeEntities.filter { entity ->
            val targetSection = local.activeFilter.section
            targetSection == null || RecycleSourceSection.fromStorage(entity.sourceSection) == targetSection
        }

        val itemsUi = filtered.map { entity ->
            val type = RecycleItemType.fromStorage(entity.itemType)
            val section = RecycleSourceSection.fromStorage(entity.sourceSection)
            val remainingMs = (entity.expiresAtEpochMs - nowMs).coerceAtLeast(0L)
            val totalHoursLeft = remainingMs / (60L * 60L * 1000L)
            val daysLeft = totalHoursLeft / 24L
            val remHours = totalHoursLeft % 24L
            val expiresLabel = when {
                daysLeft > 0L -> "${daysLeft}d ${remHours}h left"
                totalHoursLeft > 0L -> "${totalHoursLeft}h left"
                else -> "<1h left"
            }

            val elapsedMs = (nowMs - entity.deletedAtEpochMs).coerceAtLeast(0L)
            val elapsedHours = elapsedMs / (60L * 60L * 1000L)
            val elapsedDays = elapsedHours / 24L
            val deletedLabel = when {
                elapsedDays > 0L -> "Deleted ${elapsedDays}d ago"
                elapsedHours > 0L -> "Deleted ${elapsedHours}h ago"
                else -> "Deleted just now"
            }

            RecycleBinItemUi(
                id = entity.id,
                itemType = type,
                sourceSection = section,
                title = entity.title,
                subtitle = entity.subtitle,
                deletedAgoLabel = deletedLabel,
                expiresInLabel = expiresLabel,
                isExpiringSoon = remainingMs <= expiringThresholdMs,
                isProtectedPhysique = type == RecycleItemType.PHYSIQUE_ENTRY,
            )
        }

        return RecycleBinUiState(
            activeFilter = local.activeFilter,
            items = itemsUi,
            totalCount = activeEntities.size,
            expiringSoonCount = expiringSoonCount,
            isEmptyBinDialogOpen = local.isEmptyBinDialogOpen,
        )
    }

    fun selectFilter(filter: RecycleFilter) {
        localState.update { it.copy(activeFilter = filter) }
    }

    fun restoreItem(binId: Int) {
        viewModelScope.launch {
            val outcome = repository.restoreRecycleItem(binId)
            if (outcome != null) {
                _feedbackEvents.tryEmit(
                    RecycleFeedbackEvent.ItemRestored(
                        title = outcome.title,
                        itemType = outcome.itemType,
                    ),
                )
            }
        }
    }

    fun deleteItemForever(binId: Int) {
        viewModelScope.launch {
            repository.permanentlyDeleteRecycleItem(binId)
        }
    }

    fun openEmptyBinDialog() {
        localState.update { it.copy(isEmptyBinDialogOpen = true) }
    }

    fun closeEmptyBinDialog() {
        localState.update { it.copy(isEmptyBinDialogOpen = false) }
    }

    fun confirmEmptyBin() {
        localState.update { it.copy(isEmptyBinDialogOpen = false) }
        viewModelScope.launch {
            repository.emptyRecycleBin()
            _feedbackEvents.tryEmit(RecycleFeedbackEvent.BinEmptied)
        }
    }

    companion object {
        fun factory(repository: NextStepRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RecycleBinViewModel(repository) as T
                }
            }
    }
}
