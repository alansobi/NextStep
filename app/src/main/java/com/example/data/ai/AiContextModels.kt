package com.example.data.ai

import com.example.data.local.DeadlineCategory
import com.example.data.local.TrophyCategory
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
    val dueAtEpochMs: Long = 0L,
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
    val id: Int = 0,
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
    val id: Int = 0,
    val title: String,
    val category: TrophyCategory,
    val completedDateLabel: String,
    val takeawayNotes: String,
)

data class AiWishlistContext(
    val id: Int = 0,
    val title: String,
    val tag: String = "",
    val notes: String = "",
    val linkUrl: String = "",
)

data class AiContextSnapshot(
    val generatedAtEpochMs: Long = 0L,
    val todayDateKey: String = "",
    val todayWeekdayName: String = "",
    val userPreferencesNote: String = "",
    val pendingTasks: List<AiTaskContext> = emptyList(),
    val todayTasks: List<AiTaskContext> = emptyList(),
    val upcomingTasks: List<AiTaskContext> = emptyList(),
    val isWaterTrackerEnabled: Boolean = false,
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
    /**
     * Dense, low-token serialization preserving 100% of active facts while stripping verbose
     * labels and empty boilerplate. Physique Vault and Recycle Bin are never included.
     */
    fun toCompactPromptPayload(): String = buildString {
        appendLine("DATE:$todayDateKey($todayWeekdayName)")
        if (userPreferencesNote.isNotBlank()) {
            appendLine("NOTE:${userPreferencesNote.trim()}")
        } else {
            appendLine("NOTE:none")
        }

        if (isWaterTrackerEnabled) {
            val waterStr = String.format(Locale.US, "%.1f/%.1fL(%d/6)", waterLitersConsumed, waterTargetLiters, waterCheckedSlots)
            appendLine("WATER:$waterStr")
        }

        if (pendingTasks.isNotEmpty()) {
            val pendingStr = pendingTasks.joinToString(";") {
                "${if (it.isCompleted) "x" else "_"}:${it.title}@${it.dueDateKey}"
            }
            appendLine("PENDING:$pendingStr")
        }
        if (todayTasks.isNotEmpty()) {
            val todayStr = todayTasks.joinToString(";") {
                "${if (it.isCompleted) "x" else "_"}:${it.title}"
            }
            appendLine("TODAY_TASKS:$todayStr")
        } else {
            appendLine("TODAY_TASKS:none")
        }

        if (strictDeadlines.isNotEmpty()) {
            val dlStr = strictDeadlines.joinToString(";") { d ->
                val code = if (d.courseCode.isNotBlank()) "(${d.courseCode})" else ""
                val alert = if (d.isAlertActive) "!" else ""
                "$alert${d.title}$code[${d.category.name}|${d.dueAtLabel}|${d.countdownLabel}]"
            }
            appendLine("DEADLINES:$dlStr")
        }
        if (selfPacedCourses.isNotEmpty()) {
            val cStr = selfPacedCourses.joinToString(";") { c ->
                "${c.title}(${c.source}):${c.completedModules}/${c.totalModules}=${c.progressPercent}%,${c.hoursLoggedLabel}"
            }
            appendLine("COURSES:$cStr")
        }

        appendLine("TODAY_WORKOUT:${todayScheduledSplitName ?: "Rest"}")
        if (weeklySchedule.isNotEmpty()) {
            val wk = weeklySchedule.joinToString(",") {
                "${it.weekdayName.take(3)}${if (it.isToday) "*" else ""}=${it.splitName ?: "Rest"}"
            }
            appendLine("WEEK_PLAN:$wk")
        }
        if (workoutSplits.isNotEmpty()) {
            workoutSplits.forEach { split ->
                val tag = buildString {
                    if (split.isTodayScheduled) append("T")
                    if (split.isCurrentlyActive) append("A")
                }
                val exStr = if (split.exercises.isEmpty()) {
                    "empty"
                } else {
                    split.exercises.joinToString(",") { ex ->
                        val w = if (ex.targetWeight.isNotBlank()) "@${ex.targetWeight}" else ""
                        "${ex.name} ${ex.sets}x${ex.reps}$w(${ex.completedSets}/${ex.sets})"
                    }
                }
                val tagPart = if (tag.isNotEmpty()) "[$tag]" else ""
                appendLine("SPLIT:${split.name}$tagPart(${split.assignedDaysLabel}):$exStr")
            }
        }

        val tSleep = todaySleepHours?.let { String.format(Locale.US, "%.1fh", it) } ?: "unlogged"
        val aSleep = sleepSevenDayAverage?.let { String.format(Locale.US, "%.1fh", it) } ?: "n/a"
        val logs = if (recentSleepLogs.isNotEmpty()) {
            recentSleepLogs.joinToString(",") { "${it.dateKey.takeLast(5)}:${String.format(Locale.US, "%.1f", it.hours)}" }
        } else {
            "none"
        }
        appendLine("SLEEP:today=$tSleep,7dAvg=$aSleep,logs=[$logs]")

        if (trophies.isNotEmpty()) {
            val trStr = trophies.joinToString(";") { t ->
                val n = if (t.takeawayNotes.isNotBlank()) "(${t.takeawayNotes})" else ""
                "${t.title}[${t.category.name},${t.completedDateLabel}]$n"
            }
            appendLine("TROPHIES:$trStr")
        }
        if (wishlistItems.isNotEmpty()) {
            val wlStr = wishlistItems.joinToString(";") { w ->
                val tagPart = if (w.tag.isNotBlank()) "[${w.tag}]" else ""
                val n = if (w.notes.isNotBlank()) "(${w.notes})" else ""
                "${w.title}$tagPart$n"
            }
            appendLine("WISHLIST:$wlStr")
        }
    }.trim()
}
