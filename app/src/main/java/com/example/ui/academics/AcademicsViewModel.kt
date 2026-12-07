package com.example.ui.academics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DeadlineCategory
import com.example.data.local.DeadlineEntity
import com.example.data.local.SelfPacedCourseEntity
import com.example.data.repository.NextStepRepository
import com.example.util.AcademicFormatters
import java.util.Calendar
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

sealed interface AcademicFeedbackEvent {
    data class TrophyArchived(val title: String) : AcademicFeedbackEvent
    data class ItemMovedToBin(val title: String) : AcademicFeedbackEvent
}

class AcademicsViewModel(
    private val repository: NextStepRepository,
) : ViewModel() {

    private val selectedSegment = MutableStateFlow(AcademicsSegment.STRICT_DEADLINES)
    private val selectedDeadlineFilter = MutableStateFlow(DeadlineFilter.ALL)
    private val addModalState = MutableStateFlow(AddEntryModalState())
    private val tickerNowMs = MutableStateFlow(System.currentTimeMillis())
    private val _feedbackEvents = MutableSharedFlow<AcademicFeedbackEvent>(extraBufferCapacity = 4)
    val feedbackEvents: SharedFlow<AcademicFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<AcademicsUiState> = combine(
        listOf(
            selectedSegment,
            selectedDeadlineFilter,
            repository.allDeadlines,
            repository.activeSelfPacedCourses,
            addModalState,
            tickerNowMs,
        ),
    ) { args ->
        val segment = args[0] as AcademicsSegment
        val filter = args[1] as DeadlineFilter
        @Suppress("UNCHECKED_CAST")
        val deadlines = args[2] as List<DeadlineEntity>
        @Suppress("UNCHECKED_CAST")
        val courses = args[3] as List<SelfPacedCourseEntity>
        val modal = args[4] as AddEntryModalState
        val nowMs = args[5] as Long
        val hasRunningTimer = courses.any { it.activeStudyStartedEpochMs != null }
        AcademicsUiState(
            selectedSegment = segment,
            deadlineFilter = filter,
            deadlines = deadlines
                .sortedWith(compareBy<DeadlineEntity> { it.isCompleted }.thenBy { it.dueAtEpochMs })
                .map { mapDeadline(it, nowMs) },
            courses = courses.map { mapCourse(it, nowMs) },
            addModal = modal,
        ).also {
            lastTickFast = hasRunningTimer
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AcademicsUiState(),
    )

    @Volatile
    private var lastTickFast: Boolean = false

    init {
        viewModelScope.launch {
            while (true) {
                delay(if (lastTickFast) 1_000L else 30_000L)
                tickerNowMs.value = System.currentTimeMillis()
            }
        }
    }

    private fun mapDeadline(entity: DeadlineEntity, nowMs: Long): StrictDeadlineUi {
        return StrictDeadlineUi(
            id = entity.id,
            title = entity.title,
            category = DeadlineCategory.fromStorage(entity.category),
            courseCode = AcademicFormatters.sanitizeCourseTag(entity.courseCode),
            dueAtEpochMs = entity.dueAtEpochMs,
            dueDateTimeLabel = AcademicFormatters.formatDueDateTime(entity.dueAtEpochMs),
            countdownLabel = AcademicFormatters.formatCountdown(entity.dueAtEpochMs, nowMs),
            alertLeadTimeDays = entity.alertLeadTimeDays,
            urgency = AcademicFormatters.computeUrgency(
                dueAtEpochMs = entity.dueAtEpochMs,
                alertLeadTimeDays = entity.alertLeadTimeDays,
                nowMs = nowMs,
            ),
            isCompleted = entity.isCompleted,
        )
    }

    private fun mapCourse(entity: SelfPacedCourseEntity, nowMs: Long): SelfPacedCourseUi {
        val startedAt = entity.activeStudyStartedEpochMs
        val isRunning = startedAt != null
        val activeSeconds = if (startedAt != null && nowMs > startedAt) {
            (nowMs - startedAt) / 1000L
        } else {
            0L
        }
        val totalSeconds = entity.totalLoggedSeconds + activeSeconds
        val safeTotal = entity.totalModules.coerceAtLeast(1)
        val fraction = (entity.completedModules.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)

        return SelfPacedCourseUi(
            id = entity.id,
            title = entity.title,
            source = entity.source,
            totalModules = entity.totalModules,
            completedModules = entity.completedModules,
            totalLoggedSeconds = totalSeconds,
            progressFraction = fraction,
            ratioLabel = "${entity.completedModules}/${entity.totalModules}",
            hoursLoggedLabel = AcademicFormatters.formatHoursLogged(totalSeconds),
            isStudyTimerRunning = isRunning,
            activeSessionLabel = AcademicFormatters.formatStudySession(activeSeconds),
            isReadyToGraduate = entity.completedModules >= entity.totalModules,
        )
    }

    fun selectSegment(segment: AcademicsSegment) {
        selectedSegment.value = segment
    }

    fun selectDeadlineFilter(filter: DeadlineFilter) {
        selectedDeadlineFilter.value = filter
    }

    fun toggleDeadlineCompleted(deadlineId: Int, currentlyCompleted: Boolean) {
        viewModelScope.launch {
            val archivedTitle = repository.toggleDeadlineCompleted(
                deadlineId = deadlineId,
                targetCompleted = !currentlyCompleted,
            )
            if (archivedTitle != null) {
                _feedbackEvents.tryEmit(AcademicFeedbackEvent.TrophyArchived(archivedTitle))
            }
        }
    }

    fun deleteDeadline(deadlineId: Int) {
        val title = uiState.value.deadlines.firstOrNull { it.id == deadlineId }?.title ?: "Deadline"
        viewModelScope.launch {
            repository.deleteDeadline(deadlineId)
            _feedbackEvents.tryEmit(AcademicFeedbackEvent.ItemMovedToBin(title))
        }
    }

    fun incrementCourseModule(courseId: Int) {
        viewModelScope.launch {
            repository.incrementCourseModule(courseId)
        }
    }

    fun decrementCourseModule(courseId: Int) {
        viewModelScope.launch {
            repository.decrementCourseModule(courseId)
        }
    }

    fun deleteCourse(courseId: Int) {
        val title = uiState.value.courses.firstOrNull { it.id == courseId }?.title ?: "Course"
        viewModelScope.launch {
            repository.deleteSelfPacedCourse(courseId)
            _feedbackEvents.tryEmit(AcademicFeedbackEvent.ItemMovedToBin(title))
        }
    }

    fun toggleCourseStudyTimer(courseId: Int) {
        tickerNowMs.value = System.currentTimeMillis()
        viewModelScope.launch {
            repository.toggleCourseStudyTimer(courseId)
            tickerNowMs.value = System.currentTimeMillis()
        }
    }

    fun graduateCourse(courseId: Int) {
        viewModelScope.launch {
            val graduatedTitle = repository.graduateCourse(courseId)
            if (graduatedTitle != null) {
                _feedbackEvents.tryEmit(AcademicFeedbackEvent.TrophyArchived(graduatedTitle))
            }
        }
    }

    fun openAddModal() {
        val defaultDueMs = System.currentTimeMillis() + 48L * 60L * 60L * 1000L
        addModalState.value = AddEntryModalState(
            isOpen = true,
            deadlineDueAtEpochMs = defaultDueMs,
        )
    }

    fun openEditDeadlineModal(deadline: StrictDeadlineUi) {
        selectedSegment.value = AcademicsSegment.STRICT_DEADLINES
        addModalState.value = AddEntryModalState(
            isOpen = true,
            editingDeadlineId = deadline.id,
            deadlineTitle = deadline.title,
            deadlineCourseCode = deadline.courseCode,
            deadlineCategory = deadline.category,
            deadlineDueAtEpochMs = deadline.dueAtEpochMs,
            deadlineLeadDays = deadline.alertLeadTimeDays,
        )
    }

    fun openEditCourseModal(course: SelfPacedCourseUi) {
        selectedSegment.value = AcademicsSegment.SELF_PACED_VELOCITY
        val hoursValue = course.totalLoggedSeconds.coerceAtLeast(0L).toDouble() / 3600.0
        val hoursText = String.format(java.util.Locale.US, "%.1f", hoursValue)
        addModalState.value = AddEntryModalState(
            isOpen = true,
            editingCourseId = course.id,
            courseTitle = course.title,
            courseSource = course.source,
            courseTotalModules = course.totalModules.toString(),
            courseCompletedModules = course.completedModules.toString(),
            courseHoursLogged = hoursText,
        )
    }

    fun closeAddModal() {
        addModalState.update {
            it.copy(
                isOpen = false,
                editingDeadlineId = null,
                editingCourseId = null,
            )
        }
    }

    fun updateDeadlineTitle(value: String) {
        addModalState.update { it.copy(deadlineTitle = value) }
    }

    fun updateDeadlineCourseCode(value: String) {
        addModalState.update { it.copy(deadlineCourseCode = value) }
    }

    fun updateDeadlineCategory(category: DeadlineCategory) {
        addModalState.update { it.copy(deadlineCategory = category) }
    }

    fun applyQuickDueOffsetHours(hoursFromNow: Long) {
        val targetMs = System.currentTimeMillis() + hoursFromNow * 60L * 60L * 1000L
        addModalState.update { it.copy(deadlineDueAtEpochMs = targetMs) }
    }

    fun updateDeadlineDateMillis(utcSelectedDateMillis: Long) {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcSelectedDateMillis
        }
        val localCal = Calendar.getInstance().apply {
            timeInMillis = addModalState.value.deadlineDueAtEpochMs
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        }
        addModalState.update { it.copy(deadlineDueAtEpochMs = localCal.timeInMillis) }
    }

    fun updateDeadlineTime(hour: Int, minute: Int) {
        val localCal = Calendar.getInstance().apply {
            timeInMillis = addModalState.value.deadlineDueAtEpochMs
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        addModalState.update { it.copy(deadlineDueAtEpochMs = localCal.timeInMillis) }
    }

    fun updateDeadlineLeadDays(days: Int) {
        addModalState.update { it.copy(deadlineLeadDays = days.coerceIn(1, 30)) }
    }

    fun updateCourseTitle(value: String) {
        addModalState.update { it.copy(courseTitle = value) }
    }

    fun updateCourseSource(value: String) {
        addModalState.update { it.copy(courseSource = value) }
    }

    fun updateCourseTotalModules(value: String) {
        if (value.length <= 3 && value.all { it.isDigit() }) {
            addModalState.update { it.copy(courseTotalModules = value) }
        }
    }

    fun updateCourseCompletedModules(value: String) {
        if (value.length <= 3 && value.all { it.isDigit() }) {
            addModalState.update { it.copy(courseCompletedModules = value) }
        }
    }

    fun updateCourseHoursLogged(value: String) {
        if (value.length <= 6 && value.all { it.isDigit() || it == '.' }) {
            addModalState.update { it.copy(courseHoursLogged = value) }
        }
    }

    fun submitAddEntry() {
        val modal = addModalState.value
        val segment = selectedSegment.value

        if (segment == AcademicsSegment.STRICT_DEADLINES) {
            val title = modal.deadlineTitle.trim()
            if (title.isEmpty()) return
            val editingId = modal.editingDeadlineId
            addModalState.update { it.copy(isOpen = false, editingDeadlineId = null) }
            viewModelScope.launch {
                if (editingId != null) {
                    repository.updateDeadline(
                        deadlineId = editingId,
                        title = title,
                        category = modal.deadlineCategory,
                        courseCode = modal.deadlineCourseCode,
                        dueAtEpochMs = modal.deadlineDueAtEpochMs,
                        alertLeadTimeDays = modal.deadlineLeadDays,
                    )
                } else {
                    repository.addDeadline(
                        title = title,
                        category = modal.deadlineCategory,
                        courseCode = modal.deadlineCourseCode,
                        dueAtEpochMs = modal.deadlineDueAtEpochMs,
                        alertLeadTimeDays = modal.deadlineLeadDays,
                    )
                }
            }
        } else {
            val title = modal.courseTitle.trim()
            val total = modal.courseTotalModules.toIntOrNull() ?: 0
            if (title.isEmpty() || total <= 0) return
            val completed = (modal.courseCompletedModules.toIntOrNull() ?: 0).coerceIn(0, total)
            val hours = modal.courseHoursLogged.toDoubleOrNull() ?: 0.0
            val editingId = modal.editingCourseId
            addModalState.update { it.copy(isOpen = false, editingCourseId = null) }
            viewModelScope.launch {
                if (editingId != null) {
                    repository.updateSelfPacedCourse(
                        courseId = editingId,
                        title = title,
                        source = modal.courseSource,
                        totalModules = total,
                        completedModules = completed,
                        hoursLogged = hours,
                    )
                } else {
                    repository.addSelfPacedCourse(
                        title = title,
                        source = modal.courseSource,
                        totalModules = total,
                        completedModules = completed,
                        initialHoursLogged = hours,
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repository: NextStepRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AcademicsViewModel(repository) as T
                }
            }
    }
}
