package com.example.data.ai

import com.example.data.local.DeadlineCategory
import com.example.data.local.TrophyCategory
import com.example.data.local.WishlistCategory
import com.example.util.AcademicFormatters
import java.util.Locale

data class AiTaskContext(
    val id: Int,
    val title: String,
    val dueDateKey: String,
    val isCompleted: Boolean,
    val isPendingCarryover: Boolean,
)

data class AiDeadlineContext(
    val id: Int,
    val title: String,
    val category: DeadlineCategory,
    val courseCode: String,
    val dueAtLabel: String,
    val countdownLabel: String,
    val isAlertActive: Boolean,
)

data class AiCourseContext(
    val id: Int,
    val title: String,
    val source: String,
    val completedModules: Int,
    val totalModules: Int,
    val progressPercent: Int,
    val hoursLoggedLabel: String,
)

data class AiExerciseContext(
    val name: String,
    val sets: Int,
    val reps: Int,
    val targetWeight: String,
    val completedSets: Int,
)

data class AiSplitContext(
    val id: Int,
    val name: String,
    val assignedDaysLabel: String,
    val isTodayScheduled: Boolean,
    val isCurrentlyActive: Boolean,
    val exercises: List<AiExerciseContext>,
)

data class AiDayScheduleContext(
    val weekdayName: String,
    val splitName: String?,
    val isToday: Boolean,
)

data class AiSleepContext(
    val dateKey: String,
    val hours: Float,
    val isToday: Boolean,
)

data class AiTrophyContext(
    val title: String,
    val category: TrophyCategory,
    val completedDateLabel: String,
    val takeawayNotes: String,
)

data class AiWishlistContext(
    val title: String,
    val category: WishlistCategory,
    val notes: String,
    val linkUrl: String,
)

data class AiContextSnapshot(
    val generatedAtEpochMs: Long = 0L,
    val todayDateKey: String = "",
    val todayWeekdayName: String = "",
    val userPreferencesNote: String = "",
    val pendingTasks: List<AiTaskContext> = emptyList(),
    val todayTasks: List<AiTaskContext> = emptyList(),
    val waterCheckedSlots: Int = 0,
    val waterLitersConsumed: Float = 0f,
    val waterTargetLiters: Float = 3.0f,
    val strictDeadlines: List<AiDeadlineContext> = emptyList(),
    val selfPacedCourses: List<AiCourseContext> = emptyList(),
    val todayScheduledSplitName: String? = null,
    val weeklySchedule: List<AiDayScheduleContext> = emptyList(),
    val workoutSplits: List<AiSplitContext> = emptyList(),
    val todaySleepHours: Float? = null,
    val recentSleepLogs: List<AiSleepContext> = emptyList(),
    val sleepSevenDayAverage: Float? = null,
    val trophies: List<AiTrophyContext> = emptyList(),
    val wishlistItems: List<AiWishlistContext> = emptyList(),
) {
    val activeRecordCount: Int
        get() = pendingTasks.size +
            todayTasks.size +
            strictDeadlines.size +
            selfPacedCourses.size +
            workoutSplits.sumOf { it.exercises.size } +
            recentSleepLogs.size +
            trophies.size +
            wishlistItems.size

    fun toPromptPayload(): String = buildString {
        appendLine("=== NEXTSTEP USER CONTEXT ===")
        appendLine("Date: $todayDateKey ($todayWeekdayName)")
        appendLine()

        appendLine("[USER PREFERENCES & NOTE]")
        if (userPreferencesNote.isBlank()) {
            appendLine("(No preferences note provided yet)")
        } else {
            appendLine(userPreferencesNote.trim())
        }
        appendLine()

        appendLine("[TODAY & HYDRATION]")
        appendLine(
            "Water Intake: ${String.format(Locale.US, "%.1f", waterLitersConsumed)} / " +
                "${String.format(Locale.US, "%.1f", waterTargetLiters)} L ($waterCheckedSlots/6 glasses)",
        )
        if (pendingTasks.isEmpty()) {
            appendLine("Pending Carryover Tasks: None")
        } else {
            appendLine("Pending Carryover Tasks (${pendingTasks.size}):")
            pendingTasks.forEach { task ->
                val status = if (task.isCompleted) "done" else "open"
                appendLine("- [$status] ${task.title} (from ${task.dueDateKey})")
            }
        }
        if (todayTasks.isEmpty()) {
            appendLine("Today's Tasks: None")
        } else {
            appendLine("Today's Tasks (${todayTasks.size}):")
            todayTasks.forEach { task ->
                val status = if (task.isCompleted) "done" else "open"
                appendLine("- [$status] ${task.title}")
            }
        }
        appendLine()

        appendLine("[ACADEMICS]")
        if (strictDeadlines.isEmpty()) {
            appendLine("Active Deadlines: None")
        } else {
            appendLine("Active Deadlines (${strictDeadlines.size}):")
            strictDeadlines.forEach { d ->
                val course = if (d.courseCode.isNotBlank()) " [${d.courseCode}]" else ""
                val alert = if (d.isAlertActive) " | ALERT ACTIVE" else ""
                appendLine("- ${d.title}$course (${d.category.name}) — ${d.dueAtLabel} (${d.countdownLabel})$alert")
            }
        }
        if (selfPacedCourses.isEmpty()) {
            appendLine("Self-Paced Courses: None")
        } else {
            appendLine("Self-Paced Courses (${selfPacedCourses.size}):")
            selfPacedCourses.forEach { c ->
                appendLine(
                    "- ${c.title} (${c.source}): ${c.completedModules}/${c.totalModules} modules " +
                        "(${c.progressPercent}%), ${c.hoursLoggedLabel} logged",
                )
            }
        }
        appendLine()

        appendLine("[FITNESS & SLEEP]")
        appendLine("Today's Scheduled Split: ${todayScheduledSplitName ?: "Rest Day"}")
        if (weeklySchedule.isNotEmpty()) {
            val schedSummary = weeklySchedule.joinToString(", ") { day ->
                val tag = if (day.isToday) "*" else ""
                "${day.weekdayName.take(3)}$tag=${day.splitName ?: "Rest"}"
            }
            appendLine("Weekly Plan: $schedSummary")
        }
        workoutSplits.forEach { split ->
            val markers = buildList {
                if (split.isTodayScheduled) add("Today")
                if (split.isCurrentlyActive) add("Active")
            }.joinToString("/")
            val tag = if (markers.isNotEmpty()) " [$markers]" else ""
            appendLine("Split: ${split.name}$tag (${split.assignedDaysLabel})")
            if (split.exercises.isEmpty()) {
                appendLine("  (No exercises)")
            } else {
                split.exercises.forEach { ex ->
                    val weight = if (ex.targetWeight.isNotBlank()) " @ ${ex.targetWeight}" else ""
                    appendLine("  - ${ex.name}: ${ex.sets}x${ex.reps}$weight (${ex.completedSets}/${ex.sets} sets done)")
                }
            }
        }
        val todaySleepLabel = todaySleepHours?.let { String.format(Locale.US, "%.1fh", it) } ?: "Not logged yet"
        val avgSleepLabel = sleepSevenDayAverage?.let { String.format(Locale.US, "%.1fh", it) } ?: "N/A"
        appendLine("Today's Sleep: $todaySleepLabel | 7-Day Average: $avgSleepLabel")
        if (recentSleepLogs.isNotEmpty()) {
            val sleepHistory = recentSleepLogs.joinToString(", ") { log ->
                "${log.dateKey}: ${String.format(Locale.US, "%.1fh", log.hours)}"
            }
            appendLine("Recent Sleep Logs: $sleepHistory")
        }
        appendLine()

        appendLine("[VAULT TROPHIES & WISHLIST]")
        if (trophies.isEmpty()) {
            appendLine("Trophy Milestones: None")
        } else {
            appendLine("Trophy Milestones (${trophies.size}):")
            trophies.forEach { t ->
                val notes = if (t.takeawayNotes.isNotBlank()) " — ${t.takeawayNotes}" else ""
                appendLine("- ${t.title} (${t.category.name}, ${t.completedDateLabel})$notes")
            }
        }
        if (wishlistItems.isEmpty()) {
            appendLine("Wishlist Queue: None")
        } else {
            appendLine("Wishlist Queue (${wishlistItems.size}):")
            wishlistItems.forEach { w ->
                val notes = if (w.notes.isNotBlank()) " — ${w.notes}" else ""
                val link = if (w.linkUrl.isNotBlank()) " [${w.linkUrl}]" else ""
                appendLine("- ${w.title} (${w.category.name})$notes$link")
            }
        }
        appendLine()
        append("Privacy Scope: Active data only (Physique Vault and Recycle Bin excluded).")
    }.trim()
}
