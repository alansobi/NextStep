package com.example.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.DeadlineEntity
import com.example.data.local.HabitEntity
import com.example.data.repository.NextStepRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TodayViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private data class DraftState(
        val isAddingHabit: Boolean = false,
        val newHabitDraft: String = "",
    )

    private val draftState = MutableStateFlow(DraftState())

    val uiState: StateFlow<TodayUiState> = combine(
        repository.habits,
        repository.activeDeadlines,
        repository.preferences,
        draftState,
    ) { habits, deadlines, prefs, draft ->
        buildUiState(
            habits = habits,
            deadlines = deadlines,
            prefs = prefs,
            draft = draft,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodayUiState(dateReadout = formatCurrentDate(System.currentTimeMillis())),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
        }
    }

    private fun buildUiState(
        habits: List<HabitEntity>,
        deadlines: List<DeadlineEntity>,
        prefs: AppPreferencesSnapshot,
        draft: DraftState,
    ): TodayUiState {
        val total = habits.size
        val completed = habits.count { it.isCompleted }
        val fraction = if (total > 0) completed.toFloat() / total.toFloat() else 0f
        val percent = (fraction * 100f).roundToInt()

        return TodayUiState(
            dateReadout = formatCurrentDate(System.currentTimeMillis()),
            completedCount = completed,
            totalCount = total,
            completionPercent = percent,
            completionFraction = fraction,
            activeDeadline = deadlines.firstOrNull(),
            isDeadlineCollapsed = prefs.isDeadlineBannerCollapsed,
            habits = habits,
            isAddingHabit = draft.isAddingHabit,
            newHabitDraft = draft.newHabitDraft,
        )
    }

    fun toggleDeadlineBanner() {
        viewModelScope.launch {
            repository.toggleDeadlineBannerCollapsed()
        }
    }

    fun toggleHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repository.toggleHabit(habit)
        }
    }

    fun setAddingHabit(active: Boolean) {
        draftState.update {
            it.copy(
                isAddingHabit = active,
                newHabitDraft = if (active) it.newHabitDraft else "",
            )
        }
    }

    fun updateHabitDraft(value: String) {
        draftState.update { it.copy(newHabitDraft = value) }
    }

    fun submitNewHabit() {
        val title = draftState.value.newHabitDraft.trim()
        if (title.isEmpty()) return
        draftState.update { it.copy(isAddingHabit = false, newHabitDraft = "") }
        viewModelScope.launch {
            repository.addHabit(title)
        }
    }

    fun deleteHabit(habitId: Int) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
        }
    }

    fun resetHabitCycle() {
        viewModelScope.launch {
            repository.resetHabitCycle()
        }
    }

    private fun formatCurrentDate(epochMs: Long): String {
        val formatter = SimpleDateFormat("EEE · MMM dd, yyyy", Locale.US)
        return formatter.format(Date(epochMs)).uppercase(Locale.US)
    }

    companion object {
        fun factory(repository: NextStepRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TodayViewModel(repository) as T
                }
            }
    }
}
