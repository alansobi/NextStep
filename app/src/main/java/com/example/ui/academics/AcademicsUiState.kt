package com.example.ui.academics

import com.example.data.local.DeadlineCategory
import com.example.util.DeadlineUrgency

enum class AcademicsSegment {
    STRICT_DEADLINES,
    SELF_PACED_VELOCITY,
}

data class StrictDeadlineUi(
    val id: Int,
    val title: String,
    val category: DeadlineCategory,
    val courseCode: String,
    val dueDateTimeLabel: String,
    val countdownLabel: String,
    val alertLeadTimeDays: Int,
    val urgency: DeadlineUrgency,
    val isCompleted: Boolean,
)

data class SelfPacedCourseUi(
    val id: Int,
    val title: String,
    val source: String,
    val totalModules: Int,
    val completedModules: Int,
    val progressFraction: Float,
    val ratioLabel: String,
    val hoursLoggedLabel: String,
    val isStudyTimerRunning: Boolean,
    val activeSessionLabel: String,
    val isReadyToGraduate: Boolean,
)

data class AddEntryModalState(
    val isOpen: Boolean = false,
    val deadlineTitle: String = "",
    val deadlineCourseCode: String = "",
    val deadlineCategory: DeadlineCategory = DeadlineCategory.EXAM,
    val deadlineDueAtEpochMs: Long = System.currentTimeMillis() + 48L * 60L * 60L * 1000L,
    val deadlineLeadDays: Int = 3,
    val courseTitle: String = "",
    val courseSource: String = "YouTube",
    val courseTotalModules: String = "12",
    val courseCompletedModules: String = "0",
    val courseHoursLogged: String = "0",
)

data class AcademicsUiState(
    val selectedSegment: AcademicsSegment = AcademicsSegment.STRICT_DEADLINES,
    val deadlines: List<StrictDeadlineUi> = emptyList(),
    val courses: List<SelfPacedCourseUi> = emptyList(),
    val addModal: AddEntryModalState = AddEntryModalState(),
)
