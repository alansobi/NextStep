package com.example.data.ai

import java.util.Locale

/**
 * Preprocessing pipeline that intercepts raw [AiContextSnapshot] data, cleans and deduplicates
 * entries, strips empty fields/metadata, sorts logically by urgency/category priority, and emits
 * token-efficient Markdown (.md) for the Gemini API.
 */
object AiContextPreprocessor {

    fun toSortedMarkdown(snapshot: AiContextSnapshot): String = buildString {
        appendLine("# NextStep")
        appendLine("- Date: ${snapshot.todayDateKey.trim()} (${snapshot.todayWeekdayName.trim()})")
        val waterText = String.format(
            Locale.US,
            "%.1f/%.1f L (%d/6)",
            snapshot.waterLitersConsumed,
            snapshot.waterTargetLiters,
            snapshot.waterCheckedSlots,
        )
        appendLine("- Hydration: $waterText")

        val cleanNote = snapshot.userPreferencesNote.trim()
        if (cleanNote.isNotEmpty()) {
            appendLine()
            appendLine("## User Preferences")
            cleanNote
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .forEach { line ->
                    appendLine("- $line")
                }
        }

        val cleanedPending = snapshot.pendingTasks
            .mapNotNull { task ->
                val title = task.title.trim()
                if (title.isEmpty() || task.isCompleted) null else task.copy(title = title)
            }
            .distinctBy { it.title.lowercase(Locale.US) to it.dueDateKey }
            .sortedWith(compareBy<AiTaskContext> { it.dueDateKey }.thenBy { it.title.lowercase(Locale.US) })

        val cleanedToday = snapshot.todayTasks
            .mapNotNull { task ->
                val title = task.title.trim()
                if (title.isEmpty()) null else task.copy(title = title)
            }
            .distinctBy { it.title.lowercase(Locale.US) }
            .sortedWith(compareBy<AiTaskContext> { it.isCompleted }.thenBy { it.title.lowercase(Locale.US) })

        if (cleanedPending.isNotEmpty() || cleanedToday.isNotEmpty()) {
            appendLine()
            appendLine("## Tasks")
            cleanedPending.forEach { task ->
                appendLine("- [OPEN · Carryover ${task.dueDateKey}] ${task.title}")
            }
            val openToday = cleanedToday.filter { !it.isCompleted }
            val doneTodayCount = cleanedToday.count { it.isCompleted }
            openToday.forEach { task ->
                appendLine("- [OPEN · Today] ${task.title}")
            }
            if (doneTodayCount > 0) {
                appendLine("- [DONE · Today] $doneTodayCount completed")
            }
        }

        val cleanedDeadlines = snapshot.strictDeadlines
            .mapNotNull { deadline ->
                val title = deadline.title.trim()
                if (title.isEmpty()) null
                else deadline.copy(
                    title = title,
                    courseCode = deadline.courseCode.trim(),
                    dueAtLabel = deadline.dueAtLabel.trim(),
                    countdownLabel = deadline.countdownLabel.trim(),
                )
            }
            .distinctBy { it.title.lowercase(Locale.US) to it.dueAtEpochMs }
            .sortedWith(
                compareByDescending<AiDeadlineContext> { it.isAlertActive }
                    .thenBy { it.dueAtEpochMs }
                    .thenBy { it.title.lowercase(Locale.US) },
            )

        if (cleanedDeadlines.isNotEmpty()) {
            appendLine()
            appendLine("## Deadlines")
            cleanedDeadlines.forEach { d ->
                val prefix = if (d.isAlertActive) "[URGENT] " else ""
                val meta = listOfNotNull(
                    d.courseCode.takeIf { it.isNotEmpty() },
                    d.category.name.lowercase(Locale.US).replace('_', ' '),
                ).joinToString(", ")
                val metaBlock = if (meta.isNotEmpty()) " ($meta)" else ""
                appendLine("- $prefix${d.title}$metaBlock: ${d.dueAtLabel} [${d.countdownLabel}]")
            }
        }

        val cleanedCourses = snapshot.selfPacedCourses
            .mapNotNull { course ->
                val title = course.title.trim()
                if (title.isEmpty()) null
                else course.copy(
                    title = title,
                    source = course.source.trim(),
                    hoursLoggedLabel = course.hoursLoggedLabel.trim(),
                )
            }
            .distinctBy { it.title.lowercase(Locale.US) }
            .sortedWith(
                compareByDescending<AiCourseContext> { it.progressPercent }
                    .thenBy { it.title.lowercase(Locale.US) },
            )

        if (cleanedCourses.isNotEmpty()) {
            appendLine()
            appendLine("## Courses")
            cleanedCourses.forEach { c ->
                val src = if (c.source.isNotEmpty()) " (${c.source})" else ""
                appendLine(
                    "- ${c.title}$src: ${c.completedModules}/${c.totalModules} (${c.progressPercent}%), ${c.hoursLoggedLabel}",
                )
            }
        }

        val todaySplitName = snapshot.todayScheduledSplitName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanedSplits = snapshot.workoutSplits
            .mapNotNull { split ->
                val name = split.name.trim()
                if (name.isEmpty()) null
                else split.copy(
                    name = name,
                    assignedDaysLabel = split.assignedDaysLabel.trim(),
                    exercises = split.exercises
                        .mapNotNull { ex ->
                            val exName = ex.name.trim()
                            if (exName.isEmpty()) null
                            else ex.copy(name = exName, targetWeight = ex.targetWeight.trim())
                        }
                        .distinctBy { it.name.lowercase(Locale.US) }
                        .sortedBy { it.sets > 0 && it.completedSets >= it.sets },
                )
            }
            .distinctBy { it.name.lowercase(Locale.US) }
            .sortedWith(
                compareByDescending<AiSplitContext> { it.isTodayScheduled }
                    .thenByDescending { it.isCurrentlyActive }
                    .thenBy { it.name.lowercase(Locale.US) },
            )

        appendLine()
        appendLine("## Fitness")
        appendLine("- Today Workout: ${todaySplitName ?: "Rest Day"}")
        cleanedSplits
            .filter { it.isTodayScheduled || it.isCurrentlyActive }
            .forEach { split ->
                val remaining = split.exercises.filter { it.sets == 0 || it.completedSets < it.sets }
                val doneCount = split.exercises.size - remaining.size
                if (split.exercises.isEmpty()) {
                    appendLine("- ${split.name}: no exercises logged")
                } else {
                    val summary = if (remaining.isEmpty()) {
                        "all ${split.exercises.size} exercises complete"
                    } else {
                        remaining.joinToString("; ") { ex ->
                            val weight = if (ex.targetWeight.isNotEmpty()) " @ ${ex.targetWeight}" else ""
                            "${ex.name} ${ex.sets}x${ex.reps}$weight (${ex.completedSets}/${ex.sets})"
                        }
                    }
                    appendLine("- ${split.name} ($doneCount/${split.exercises.size} done): $summary")
                }
            }

        val sortedSleep = snapshot.recentSleepLogs
            .distinctBy { it.dateKey }
            .sortedByDescending { it.dateKey }
        val todaySleepStr = snapshot.todaySleepHours?.let { String.format(Locale.US, "%.1fh", it) } ?: "unlogged"
        val avgSleepStr = snapshot.sleepSevenDayAverage?.let { String.format(Locale.US, "%.1fh", it) } ?: "n/a"
        appendLine()
        appendLine("## Sleep")
        appendLine("- Today: $todaySleepStr | 7d Avg: $avgSleepStr")
        if (sortedSleep.isNotEmpty()) {
            val logs = sortedSleep.joinToString(", ") { log ->
                "${log.dateKey.takeLast(5)}: ${String.format(Locale.US, "%.1fh", log.hours)}"
            }
            appendLine("- Recent: $logs")
        }

        val cleanedWishlist = snapshot.wishlistItems
            .mapNotNull { item ->
                val title = item.title.trim()
                if (title.isEmpty()) null
                else item.copy(title = title, notes = item.notes.trim())
            }
            .distinctBy { it.title.lowercase(Locale.US) }
            .sortedWith(compareBy<AiWishlistContext> { it.category.name }.thenBy { it.title.lowercase(Locale.US) })

        val cleanedTrophies = snapshot.trophies
            .mapNotNull { trophy ->
                val title = trophy.title.trim()
                if (title.isEmpty()) null
                else trophy.copy(title = title, takeawayNotes = trophy.takeawayNotes.trim())
            }
            .distinctBy { it.title.lowercase(Locale.US) }
            .sortedWith(compareBy<AiTrophyContext> { it.category.name }.thenBy { it.title.lowercase(Locale.US) })

        if (cleanedWishlist.isNotEmpty() || cleanedTrophies.isNotEmpty()) {
            appendLine()
            appendLine("## Goals & Backlog")
            cleanedWishlist.forEach { w ->
                val notePart = if (w.notes.isNotEmpty()) " — ${w.notes}" else ""
                val cat = w.category.name.lowercase(Locale.US).replace('_', ' ')
                appendLine("- [Wishlist · $cat] ${w.title}$notePart")
            }
            cleanedTrophies.forEach { t ->
                val cat = t.category.name.lowercase(Locale.US).replace('_', ' ')
                appendLine("- [Trophy · $cat] ${t.title} (${t.completedDateLabel.trim()})")
            }
        }
    }.trim()
}
