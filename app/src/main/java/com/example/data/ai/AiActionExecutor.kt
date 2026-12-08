package com.example.data.ai

import com.example.data.local.DailyTaskEntity
import com.example.data.local.DeadlineEntity
import com.example.data.local.SelfPacedCourseEntity
import com.example.data.local.TrophyEntity
import com.example.data.local.WishlistItemEntity
import com.example.data.local.WorkoutExerciseEntity
import com.example.data.local.WorkoutSplitEntity
import com.example.data.repository.NextStepRepository
import com.example.util.AcademicFormatters
import com.example.util.WeekdaySchedule
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

class AiActionExecutor(
    private val repository: NextStepRepository,
) {
    suspend fun executeNonDestructiveBatch(actions: List<AiActionCommand>): AiActionBatchResult {
        if (actions.isEmpty()) return AiActionBatchResult()

        val applied = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val pendingDeletes = mutableListOf<PendingDeleteAction>()

        for (action in actions) {
            when (action) {
                is AiActionCommand.DeleteAction -> {
                    resolveDeleteAction(action)?.let(pendingDeletes::add)
                        ?: warnings.add("Could not find item to delete: ${describeDeleteTarget(action)}")
                }

                is AiActionCommand.AddTask -> {
                    val dateKey = parseDateKey(action.dueDate)
                    repository.addDailyTask(title = action.title, dueDateKey = dateKey)
                    applied.add("Added task: ${action.title}")
                }

                is AiActionCommand.CompleteTask -> {
                    val task = resolveTask(id = action.id, title = action.title, preferOpen = action.completed)
                    if (task != null) {
                        repository.setDailyTaskCompleted(task.id, action.completed)
                        val verb = if (action.completed) "Completed" else "Reopened"
                        applied.add("$verb task: ${task.title}")
                    } else {
                        warnings.add("Task not found: ${action.title ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.EditTask -> {
                    val task = resolveTask(
                        id = action.id,
                        title = action.targetTitle ?: action.newTitle,
                        preferOpen = true,
                    )
                    if (task != null) {
                        val updatedTitle = action.newTitle?.trim()?.takeIf { it.isNotEmpty() } ?: task.title
                        val updatedDate = action.dueDate?.let { parseDateKey(it) } ?: task.dueDateKey
                        repository.updateDailyTask(task.id, updatedTitle, updatedDate)
                        applied.add("Updated task: $updatedTitle")
                    } else {
                        warnings.add("Task not found: ${action.targetTitle ?: action.newTitle ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.SetWater -> {
                    val todayKey = WeekdaySchedule.todayDateKey()
                    val targetSlots = when {
                        action.slots != null -> action.slots.coerceIn(0, 6)
                        action.liters != null -> (action.liters / 0.5f).roundToInt().coerceIn(0, 6)
                        else -> null
                    }
                    if (targetSlots != null) {
                        if (!repository.preferences.first().isWaterTrackerEnabled) {
                            repository.setWaterTrackerEnabled(true)
                        }
                        repository.setWaterSlots(todayKey, targetSlots)
                        val litersText = String.format(Locale.US, "%.1f", targetSlots * 0.5f)
                        applied.add("Water set to $litersText L")
                    }
                }

                is AiActionCommand.AddWater -> {
                    val todayKey = WeekdaySchedule.todayDateKey()
                    if (!repository.preferences.first().isWaterTrackerEnabled) {
                        repository.setWaterTrackerEnabled(true)
                    }
                    val currentMask = repository.getWaterLogOnce(todayKey)?.checkedMask ?: 0
                    val currentSlots = (0 until 6).count { idx -> (currentMask and (1 shl idx)) != 0 }
                    val deltaSlots = when {
                        action.slots != null -> action.slots
                        action.liters != null -> (action.liters / 0.5f).roundToInt()
                        else -> 1
                    }
                    val targetSlots = (currentSlots + deltaSlots).coerceIn(0, 6)
                    repository.setWaterSlots(todayKey, targetSlots)
                    val litersText = String.format(Locale.US, "%.1f", targetSlots * 0.5f)
                    applied.add("Water updated to $litersText L")
                }

                is AiActionCommand.AddDeadline -> {
                    val dueMs = parseDueDateTimeMs(action.dueAt) ?: defaultDeadlineDueMs()
                    repository.addDeadline(
                        title = action.title,
                        category = action.category,
                        courseCode = action.courseCode,
                        dueAtEpochMs = dueMs,
                        alertLeadTimeDays = action.alertDays,
                    )
                    applied.add("Added deadline: ${action.title}")
                }

                is AiActionCommand.EditDeadline -> {
                    val existing = resolveDeadline(id = action.id, title = action.targetTitle ?: action.newTitle)
                    if (existing != null) {
                        val updatedTitle = action.newTitle?.trim()?.takeIf { it.isNotEmpty() } ?: existing.title
                        val updatedCategory = action.category ?: com.example.data.local.DeadlineCategory.fromStorage(existing.category)
                        val updatedCode = action.courseCode?.let { AcademicFormatters.sanitizeCourseTag(it) }
                            ?: AcademicFormatters.sanitizeCourseTag(existing.courseCode)
                        val updatedDue = action.dueAt?.let { parseDueDateTimeMs(it) } ?: existing.dueAtEpochMs
                        val updatedAlert = action.alertDays?.coerceIn(1, 30) ?: existing.alertLeadTimeDays
                        repository.updateDeadline(
                            deadlineId = existing.id,
                            title = updatedTitle,
                            category = updatedCategory,
                            courseCode = updatedCode,
                            dueAtEpochMs = updatedDue,
                            alertLeadTimeDays = updatedAlert,
                        )
                        applied.add("Updated deadline: $updatedTitle")
                    } else {
                        warnings.add("Deadline not found: ${action.targetTitle ?: action.newTitle ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.CompleteDeadline -> {
                    val existing = resolveDeadline(id = action.id, title = action.title)
                    if (existing != null) {
                        val archived = repository.toggleDeadlineCompleted(existing.id, action.completed)
                        if (archived != null) {
                            applied.add("Completed & archived to Trophy Room: $archived")
                        } else {
                            val verb = if (action.completed) "Completed" else "Reopened"
                            applied.add("$verb deadline: ${existing.title}")
                        }
                    } else {
                        warnings.add("Deadline not found: ${action.title ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.AddCourse -> {
                    repository.addSelfPacedCourse(
                        title = action.title,
                        source = action.source,
                        totalModules = action.totalModules,
                        completedModules = action.completedModules,
                        initialHoursLogged = action.hours,
                    )
                    applied.add("Added course: ${action.title}")
                }

                is AiActionCommand.EditCourse -> {
                    val existing = resolveCourse(id = action.id, title = action.targetTitle ?: action.newTitle)
                    if (existing != null) {
                        val total = action.totalModules?.coerceIn(1, 999) ?: existing.totalModules
                        val completed = (action.completedModules ?: existing.completedModules).coerceIn(0, total)
                        val title = action.newTitle?.trim()?.takeIf { it.isNotEmpty() } ?: existing.title
                        val source = action.source?.trim()?.takeIf { it.isNotEmpty() } ?: existing.source
                        repository.updateSelfPacedCourse(
                            courseId = existing.id,
                            title = title,
                            source = source,
                            totalModules = total,
                            completedModules = completed,
                        )
                        applied.add("Updated course: $title ($completed/$total)")
                    } else {
                        warnings.add("Course not found: ${action.targetTitle ?: action.newTitle ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.UpdateCourseProgress -> {
                    val existing = resolveCourse(id = action.id, title = action.title)
                    if (existing != null) {
                        val nextCompleted = when {
                            action.completedModules != null -> action.completedModules
                            action.delta != null -> existing.completedModules + action.delta
                            else -> existing.completedModules + 1
                        }.coerceIn(0, existing.totalModules)
                        repository.setCourseCompletedModules(existing.id, nextCompleted)
                        applied.add("Updated ${existing.title} to $nextCompleted/${existing.totalModules} modules")
                    } else {
                        warnings.add("Course not found: ${action.title ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.GraduateCourse -> {
                    val existing = resolveCourse(id = action.id, title = action.title)
                    if (existing != null) {
                        val title = repository.graduateCourse(existing.id) ?: existing.title
                        applied.add("Graduated to Trophy Room: $title")
                    } else {
                        warnings.add("Course not found: ${action.title ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.CreateSplit -> {
                    val mask = parseWeekdaysMask(action.days)
                    repository.createSplitReturningId(action.name, mask)
                    applied.add("Created split: ${action.name}")
                }

                is AiActionCommand.EditSplit -> {
                    val existing = resolveSplit(id = action.id, name = action.targetName ?: action.newName)
                    if (existing != null) {
                        val finalName = action.newName?.trim()?.takeIf { it.isNotEmpty() } ?: existing.name
                        if (finalName != existing.name) {
                            repository.renameWorkoutSplit(existing.id, finalName)
                        }
                        if (action.days != null) {
                            repository.updateSplitSchedule(existing.id, parseWeekdaysMask(action.days))
                        }
                        applied.add("Updated split: $finalName")
                    } else {
                        warnings.add("Workout split not found: ${action.targetName ?: action.newName ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.AddExercise -> {
                    var targetSplit = resolveSplit(id = action.splitId, name = action.splitName)
                    if (targetSplit == null && !action.splitName.isNullOrBlank()) {
                        val createdId = repository.createSplitReturningId(action.splitName.trim(), 0)
                        targetSplit = repository.getAllWorkoutSplitsOnce().firstOrNull { it.id == createdId }
                        if (targetSplit != null) {
                            applied.add("Created split: ${targetSplit.name}")
                        }
                    }
                    if (targetSplit == null) {
                        targetSplit = resolveDefaultSplit()
                    }
                    if (targetSplit != null) {
                        repository.addExercise(
                            splitId = targetSplit.id,
                            name = action.name,
                            sets = action.sets,
                            reps = action.reps,
                            targetWeight = action.targetWeight,
                        )
                        applied.add("Added ${action.name} (${action.sets}×${action.reps}) to ${targetSplit.name}")
                    } else {
                        warnings.add("No workout split available for ${action.name}. Create a split first.")
                    }
                }

                is AiActionCommand.EditExercise -> {
                    val existing = resolveExercise(
                        id = action.id,
                        name = action.targetName ?: action.newName,
                        splitName = action.splitName,
                    )
                    if (existing != null) {
                        val name = action.newName?.trim()?.takeIf { it.isNotEmpty() } ?: existing.name
                        val sets = action.sets?.coerceIn(1, 12) ?: existing.sets
                        val reps = action.reps?.coerceIn(1, 100) ?: existing.reps
                        val weight = action.targetWeight?.trim()?.takeIf { it.isNotEmpty() } ?: existing.targetWeight
                        repository.updateWorkoutExercise(existing.id, name, sets, reps, weight)
                        applied.add("Updated exercise: $name ($sets×$reps @ $weight)")
                    } else {
                        warnings.add("Exercise not found: ${action.targetName ?: action.newName ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.LogExerciseSets -> {
                    val existing = resolveExercise(
                        id = action.id,
                        name = action.name,
                        splitName = action.splitName,
                    )
                    if (existing != null) {
                        val targetCount = if (action.completeAll) {
                            existing.sets
                        } else {
                            (action.completedSets ?: existing.sets).coerceIn(0, existing.sets)
                        }
                        repository.setExerciseCompletedSets(existing.id, targetCount)
                        applied.add("Logged $targetCount/${existing.sets} sets for ${existing.name}")
                    } else {
                        warnings.add("Exercise not found: ${action.name ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.ResetSplitSets -> {
                    val split = resolveSplit(id = action.splitId, name = action.splitName) ?: resolveDefaultSplit()
                    if (split != null) {
                        repository.resetSplitSets(split.id)
                        applied.add("Reset sets for ${split.name}")
                    } else {
                        warnings.add("Workout split not found: ${action.splitName ?: "#${action.splitId}"}")
                    }
                }

                is AiActionCommand.LogSleep -> {
                    val dateKey = parseDateKey(action.date)
                    val safeHours = action.hours.coerceIn(0f, 16f)
                    repository.upsertSleepLog(dateKey, safeHours)
                    val hoursText = String.format(Locale.US, "%.1fh", safeHours)
                    applied.add("Logged $hoursText sleep ($dateKey)")
                }

                is AiActionCommand.AddWishlistItem -> {
                    repository.addWishlistItem(
                        title = action.title,
                        tag = action.tag,
                        notes = action.notes,
                        linkUrl = action.linkUrl,
                    )
                    applied.add("Added to Wishlist: ${action.title}")
                }

                is AiActionCommand.EditWishlistItem -> {
                    val existing = resolveWishlistItem(id = action.id, title = action.targetTitle ?: action.newTitle)
                    if (existing != null) {
                        val title = action.newTitle?.trim()?.takeIf { it.isNotEmpty() } ?: existing.title
                        val tag = action.tag ?: existing.category
                        val notes = action.notes?.trim() ?: existing.notes
                        val link = action.linkUrl?.trim() ?: existing.linkUrl
                        repository.updateWishlistItem(existing.id, title, tag, notes, link)
                        applied.add("Updated Wishlist item: $title")
                    } else {
                        warnings.add("Wishlist item not found: ${action.targetTitle ?: action.newTitle ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.PromoteWishlistItem -> {
                    val existing = resolveWishlistItem(id = action.id, title = action.title)
                    if (existing != null) {
                        val targetNorm = action.target?.trim()?.lowercase(Locale.US)
                        when {
                            targetNorm in setOf("course", "velocity", "youtube", "self_paced") ||
                                (targetNorm == null && action.totalModules != null) -> {
                                repository.promoteWishlistItemToCourse(
                                    itemId = existing.id,
                                    totalModules = action.totalModules ?: 10,
                                    initialHoursLogged = 0.0,
                                )
                                applied.add("Promoted to Self-Paced Velocity: ${existing.title}")
                            }

                            targetNorm in setOf("deadline", "strict_deadline", "deadlines", "project") ||
                                (targetNorm == null && !action.dueAt.isNullOrBlank()) -> {
                                val dueMs = parseDueDateTimeMs(action.dueAt) ?: defaultDeadlineDueMs(daysAhead = 14)
                                repository.promoteWishlistItemToDeadline(
                                    itemId = existing.id,
                                    dueAtEpochMs = dueMs,
                                    alertLeadTimeDays = action.alertDays,
                                )
                                applied.add("Scheduled in Strict Deadlines: ${existing.title}")
                            }

                            else -> {
                                repository.promoteWishlistItemToTask(existing.id)
                                applied.add("Promoted to Today's Tasks: ${existing.title}")
                            }
                        }
                    } else {
                        warnings.add("Wishlist item not found: ${action.title ?: "#${action.id}"}")
                    }
                }

                is AiActionCommand.AddTrophy -> {
                    val dateMs = parseDateMiddayMs(action.date) ?: System.currentTimeMillis()
                    repository.addTrophy(
                        title = action.title,
                        category = action.category,
                        completedAtEpochMs = dateMs,
                        takeawayNotes = action.notes,
                    )
                    applied.add("Logged milestone: ${action.title}")
                }

                is AiActionCommand.EditTrophy -> {
                    val existing = resolveTrophy(id = action.id, title = action.targetTitle ?: action.newTitle)
                    if (existing != null) {
                        val title = action.newTitle?.trim()?.takeIf { it.isNotEmpty() } ?: existing.title
                        val cat = action.category ?: com.example.data.local.TrophyCategory.fromStorage(existing.category)
                        val dateMs = action.date?.let { parseDateMiddayMs(it) } ?: existing.completedAtEpochMs
                        val notes = action.notes?.trim() ?: existing.takeawayNotes
                        repository.updateTrophy(existing.id, title, cat, dateMs, notes)
                        applied.add("Updated milestone: $title")
                    } else {
                        warnings.add("Trophy not found: ${action.targetTitle ?: action.newTitle ?: "#${action.id}"}")
                    }
                }
            }
        }

        return AiActionBatchResult(
            appliedSummaries = applied,
            warnings = warnings,
            pendingDeletes = pendingDeletes,
        )
    }

    suspend fun executeConfirmedDeletes(
        pendingDeletes: List<PendingDeleteAction>,
    ): Pair<List<String>, List<String>> {
        val deleted = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        for (pending in pendingDeletes) {
            when (pending.action) {
                is AiActionCommand.DeleteAction.DeleteTask -> {
                    val exists = repository.getAllDailyTasksOnce().any { it.id == pending.resolvedId }
                    if (exists) {
                        repository.deleteDailyTask(pending.resolvedId)
                        deleted.add("Moved task to Recycle Bin: ${pending.displayLabel}")
                    } else {
                        warnings.add("Task already removed: ${pending.displayLabel}")
                    }
                }

                is AiActionCommand.DeleteAction.DeleteDeadline -> {
                    val exists = repository.getAllDeadlinesOnce().any { it.id == pending.resolvedId }
                    if (exists) {
                        repository.deleteDeadline(pending.resolvedId)
                        deleted.add("Moved deadline to Recycle Bin: ${pending.displayLabel}")
                    } else {
                        warnings.add("Deadline already removed: ${pending.displayLabel}")
                    }
                }

                is AiActionCommand.DeleteAction.DeleteCourse -> {
                    val exists = repository.getAllSelfPacedCoursesOnce().any { it.id == pending.resolvedId && !it.isGraduated }
                    if (exists) {
                        repository.deleteSelfPacedCourse(pending.resolvedId)
                        deleted.add("Moved course to Recycle Bin: ${pending.displayLabel}")
                    } else {
                        warnings.add("Course already removed: ${pending.displayLabel}")
                    }
                }

                is AiActionCommand.DeleteAction.DeleteSplit -> {
                    val name = repository.deleteWorkoutSplit(pending.resolvedId, allowLastSplitDelete = true)
                    if (name != null) {
                        deleted.add("Moved split to Recycle Bin: $name")
                    } else {
                        warnings.add("Split already removed: ${pending.displayLabel}")
                    }
                }

                is AiActionCommand.DeleteAction.DeleteExercise -> {
                    val exists = repository.getAllWorkoutExercisesOnce().any { it.id == pending.resolvedId }
                    if (exists) {
                        repository.deleteExercise(pending.resolvedId)
                        deleted.add("Moved exercise to Recycle Bin: ${pending.displayLabel}")
                    } else {
                        warnings.add("Exercise already removed: ${pending.displayLabel}")
                    }
                }

                is AiActionCommand.DeleteAction.DeleteWishlistItem -> {
                    val exists = repository.getAllWishlistItemsOnce().any { it.id == pending.resolvedId }
                    if (exists) {
                        repository.deleteWishlistItem(pending.resolvedId)
                        deleted.add("Moved wishlist item to Recycle Bin: ${pending.displayLabel}")
                    } else {
                        warnings.add("Wishlist item already removed: ${pending.displayLabel}")
                    }
                }

                is AiActionCommand.DeleteAction.DeleteTrophy -> {
                    val exists = repository.getAllTrophiesOnce().any { it.id == pending.resolvedId }
                    if (exists) {
                        repository.deleteTrophy(pending.resolvedId)
                        deleted.add("Moved milestone to Recycle Bin: ${pending.displayLabel}")
                    } else {
                        warnings.add("Milestone already removed: ${pending.displayLabel}")
                    }
                }
            }
        }
        return deleted to warnings
    }

    private suspend fun resolveDeleteAction(action: AiActionCommand.DeleteAction): PendingDeleteAction? {
        return when (action) {
            is AiActionCommand.DeleteAction.DeleteTask -> {
                val task = resolveTask(id = action.id, title = action.title, preferOpen = true) ?: return null
                PendingDeleteAction(
                    action = action,
                    resolvedId = task.id,
                    displayLabel = task.title,
                    sectionLabel = "Task",
                )
            }

            is AiActionCommand.DeleteAction.DeleteDeadline -> {
                val deadline = resolveDeadline(id = action.id, title = action.title) ?: return null
                PendingDeleteAction(
                    action = action,
                    resolvedId = deadline.id,
                    displayLabel = deadline.title,
                    sectionLabel = "Deadline",
                )
            }

            is AiActionCommand.DeleteAction.DeleteCourse -> {
                val course = resolveCourse(id = action.id, title = action.title) ?: return null
                PendingDeleteAction(
                    action = action,
                    resolvedId = course.id,
                    displayLabel = course.title,
                    sectionLabel = "Course",
                )
            }

            is AiActionCommand.DeleteAction.DeleteSplit -> {
                val split = resolveSplit(id = action.id, name = action.name) ?: return null
                PendingDeleteAction(
                    action = action,
                    resolvedId = split.id,
                    displayLabel = split.name,
                    sectionLabel = "Workout Split",
                )
            }

            is AiActionCommand.DeleteAction.DeleteExercise -> {
                val exercise = resolveExercise(id = action.id, name = action.name, splitName = action.splitName)
                    ?: return null
                PendingDeleteAction(
                    action = action,
                    resolvedId = exercise.id,
                    displayLabel = exercise.name,
                    sectionLabel = "Exercise",
                )
            }

            is AiActionCommand.DeleteAction.DeleteWishlistItem -> {
                val item = resolveWishlistItem(id = action.id, title = action.title) ?: return null
                PendingDeleteAction(
                    action = action,
                    resolvedId = item.id,
                    displayLabel = item.title,
                    sectionLabel = "Wishlist",
                )
            }

            is AiActionCommand.DeleteAction.DeleteTrophy -> {
                val trophy = resolveTrophy(id = action.id, title = action.title) ?: return null
                PendingDeleteAction(
                    action = action,
                    resolvedId = trophy.id,
                    displayLabel = trophy.title,
                    sectionLabel = "Trophy",
                )
            }
        }
    }

    private fun describeDeleteTarget(action: AiActionCommand.DeleteAction): String = when (action) {
        is AiActionCommand.DeleteAction.DeleteTask -> action.title ?: "#${action.id}"
        is AiActionCommand.DeleteAction.DeleteDeadline -> action.title ?: "#${action.id}"
        is AiActionCommand.DeleteAction.DeleteCourse -> action.title ?: "#${action.id}"
        is AiActionCommand.DeleteAction.DeleteSplit -> action.name ?: "#${action.id}"
        is AiActionCommand.DeleteAction.DeleteExercise -> action.name ?: "#${action.id}"
        is AiActionCommand.DeleteAction.DeleteWishlistItem -> action.title ?: "#${action.id}"
        is AiActionCommand.DeleteAction.DeleteTrophy -> action.title ?: "#${action.id}"
    }

    private suspend fun resolveTask(id: Int?, title: String?, preferOpen: Boolean): DailyTaskEntity? {
        val all = repository.getAllDailyTasksOnce()
        if (id != null && id > 0) {
            all.firstOrNull { it.id == id }?.let { return it }
        }
        val query = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val sorted = if (preferOpen) all.sortedBy { it.isCompleted } else all
        return matchByTitle(sorted, query) { it.title }
    }

    private suspend fun resolveDeadline(id: Int?, title: String?): DeadlineEntity? {
        val all = repository.getAllDeadlinesOnce()
        if (id != null && id > 0) {
            all.firstOrNull { it.id == id }?.let { return it }
        }
        val query = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return matchByTitle(all.sortedBy { it.isCompleted }, query) { it.title }
    }

    private suspend fun resolveCourse(id: Int?, title: String?): SelfPacedCourseEntity? {
        val all = repository.getAllSelfPacedCoursesOnce().filter { !it.isGraduated }
        if (id != null && id > 0) {
            all.firstOrNull { it.id == id }?.let { return it }
        }
        val query = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return matchByTitle(all, query) { it.title }
    }

    private suspend fun resolveSplit(id: Int?, name: String?): WorkoutSplitEntity? {
        val all = repository.getAllWorkoutSplitsOnce()
        if (id != null && id > 0) {
            all.firstOrNull { it.id == id }?.let { return it }
        }
        val query = name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return matchByTitle(all, query) { it.name }
    }

    private suspend fun resolveDefaultSplit(): WorkoutSplitEntity? {
        val splits = repository.getAllWorkoutSplitsOnce()
        if (splits.isEmpty()) return null
        val prefs = repository.preferences.first()
        val todayIdx = WeekdaySchedule.todayWeekdayIndex()
        return splits.firstOrNull { it.id == prefs.activeSplitId }
            ?: splits.firstOrNull { WeekdaySchedule.isDayAssigned(it.assignedDaysMask, todayIdx) }
            ?: splits.firstOrNull()
    }

    private suspend fun resolveExercise(
        id: Int?,
        name: String?,
        splitName: String?,
    ): WorkoutExerciseEntity? {
        val allExercises = repository.getAllWorkoutExercisesOnce()
        if (id != null && id > 0) {
            allExercises.firstOrNull { it.id == id }?.let { return it }
        }
        val query = name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val scoped = if (!splitName.isNullOrBlank()) {
            val split = resolveSplit(id = null, name = splitName)
            if (split != null) {
                allExercises.filter { it.splitId == split.id }.ifEmpty { allExercises }
            } else {
                allExercises
            }
        } else {
            allExercises
        }
        return matchByTitle(scoped, query) { it.name }
    }

    private suspend fun resolveWishlistItem(id: Int?, title: String?): WishlistItemEntity? {
        val all = repository.getAllWishlistItemsOnce()
        if (id != null && id > 0) {
            all.firstOrNull { it.id == id }?.let { return it }
        }
        val query = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return matchByTitle(all, query) { it.title }
    }

    private suspend fun resolveTrophy(id: Int?, title: String?): TrophyEntity? {
        val all = repository.getAllTrophiesOnce()
        if (id != null && id > 0) {
            all.firstOrNull { it.id == id }?.let { return it }
        }
        val query = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return matchByTitle(all, query) { it.title }
    }

    private fun <T> matchByTitle(items: List<T>, query: String, selector: (T) -> String): T? {
        val normalizedQuery = query.trim().lowercase(Locale.US)
        items.firstOrNull { selector(it).trim().lowercase(Locale.US) == normalizedQuery }?.let { return it }
        val partialMatches = items.filter {
            val candidate = selector(it).trim().lowercase(Locale.US)
            candidate.contains(normalizedQuery) || normalizedQuery.contains(candidate)
        }
        return partialMatches.firstOrNull()
    }

    private fun parseDateKey(raw: String?): String {
        val clean = raw?.trim()?.lowercase(Locale.US).orEmpty()
        val cal = Calendar.getInstance()
        return when (clean) {
            "", "today" -> WeekdaySchedule.todayDateKey(cal.timeInMillis)
            "tomorrow" -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                WeekdaySchedule.todayDateKey(cal.timeInMillis)
            }
            "yesterday" -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                WeekdaySchedule.todayDateKey(cal.timeInMillis)
            }
            else -> {
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
                val parsed = runCatching { parser.parse(clean) }.getOrNull()
                if (parsed != null) SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
                else WeekdaySchedule.todayDateKey(cal.timeInMillis)
            }
        }
    }

    private fun parseDateMiddayMs(raw: String?): Long? {
        val clean = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val key = parseDateKey(clean)
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = runCatching { parser.parse(key) }.getOrNull() ?: return null
        return Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun parseDueDateTimeMs(raw: String?): Long? {
        val clean = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val lower = clean.lowercase(Locale.US)
        if (lower == "today") {
            return Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        if (lower == "tomorrow") {
            return defaultDeadlineDueMs(daysAhead = 1)
        }
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd hh:mm a",
        )
        for (pattern in patterns) {
            val parser = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            val parsed = runCatching { parser.parse(clean) }.getOrNull()
            if (parsed != null) return parsed.time
        }
        val dateOnly = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsedDate = runCatching { dateOnly.parse(clean) }.getOrNull()
        if (parsedDate != null) {
            return Calendar.getInstance().apply {
                time = parsedDate
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        return null
    }

    private fun defaultDeadlineDueMs(daysAhead: Int = 1): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysAhead)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun parseWeekdaysMask(days: List<String>): Int {
        var mask = 0
        for (token in days) {
            val normalized = token.trim().lowercase(Locale.US)
            val idx = when {
                normalized.startsWith("mon") || normalized == "m" -> WeekdaySchedule.MONDAY
                normalized.startsWith("tue") -> WeekdaySchedule.TUESDAY
                normalized.startsWith("wed") || normalized == "w" -> WeekdaySchedule.WEDNESDAY
                normalized.startsWith("thu") -> WeekdaySchedule.THURSDAY
                normalized.startsWith("fri") || normalized == "f" -> WeekdaySchedule.FRIDAY
                normalized.startsWith("sat") -> WeekdaySchedule.SATURDAY
                normalized.startsWith("sun") -> WeekdaySchedule.SUNDAY
                else -> -1
            }
            if (idx >= 0) {
                mask = mask or (1 shl idx)
            }
        }
        return mask
    }
}
