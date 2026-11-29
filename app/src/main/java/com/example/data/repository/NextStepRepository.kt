package com.example.data.repository

import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.AppPreferencesStore
import com.example.data.local.DeadlineCategory
import com.example.data.local.DeadlineEntity
import com.example.data.local.HabitEntity
import com.example.data.local.NextStepDao
import com.example.data.local.PhysiqueEntryEntity
import com.example.data.local.SelfPacedCourseEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.TrophyCategory
import com.example.data.local.TrophyEntity
import com.example.data.local.WishlistCategory
import com.example.data.local.WishlistItemEntity
import com.example.data.local.WorkoutExerciseEntity
import com.example.data.local.WorkoutSplitEntity
import com.example.util.AcademicFormatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class NextStepRepository(
    private val dao: NextStepDao,
    private val preferencesStore: AppPreferencesStore,
) {
    private val seedMutex = Mutex()
    val habits: Flow<List<HabitEntity>> = dao.observeHabits()
    val activeDeadlines: Flow<List<DeadlineEntity>> = dao.observeActiveDeadlines()
    val allDeadlines: Flow<List<DeadlineEntity>> = dao.observeAllDeadlines()
    val activeSelfPacedCourses: Flow<List<SelfPacedCourseEntity>> = dao.observeActiveSelfPacedCourses()
    val workoutSplits: Flow<List<WorkoutSplitEntity>> = dao.observeWorkoutSplits()
    val workoutExercises: Flow<List<WorkoutExerciseEntity>> = dao.observeWorkoutExercises()
    val sleepLogs: Flow<List<SleepLogEntity>> = dao.observeSleepLogs()
    val physiqueEntries: Flow<List<PhysiqueEntryEntity>> = dao.observePhysiqueEntries()
    val trophies: Flow<List<TrophyEntity>> = dao.observeTrophies()
    val wishlistItems: Flow<List<WishlistItemEntity>> = dao.observeWishlistItems()
    val preferences: Flow<AppPreferencesSnapshot> = preferencesStore.snapshot

    suspend fun ensureSeededDefaults() = seedMutex.withLock {
        val snapshot = preferencesStore.snapshot.first()

        if (!snapshot.hasSeededDefaults) {
            if (dao.getHabitCount() == 0) {
                dao.insertHabits(
                    listOf(
                        HabitEntity(
                            title = "Deep Reading — 30 mins",
                            isCompleted = false,
                            sortOrder = 0,
                        ),
                        HabitEntity(
                            title = "8h Sleep Window",
                            isCompleted = false,
                            sortOrder = 1,
                        ),
                        HabitEntity(
                            title = "Hydration — 3L",
                            isCompleted = false,
                            sortOrder = 2,
                        ),
                    ),
                )
            }
            preferencesStore.markDefaultsSeeded()
        }

        if (!snapshot.hasSeededAcademics) {
            val nowMs = System.currentTimeMillis()
            val existingCount = dao.getDeadlineCount()
            if (existingCount == 0) {
                dao.insertDeadlines(
                    listOf(
                        DeadlineEntity(
                            title = "Data Structures Midterm",
                            category = DeadlineCategory.EXAM.storageValue,
                            courseCode = "CS 201",
                            dueAtEpochMs = nowMs + 48L * 60L * 60L * 1000L,
                            alertLeadTimeDays = 3,
                        ),
                        DeadlineEntity(
                            title = "Operating Systems Lab 4",
                            category = DeadlineCategory.ASSIGNMENT.storageValue,
                            courseCode = "CS 301",
                            dueAtEpochMs = nowMs + 132L * 60L * 60L * 1000L,
                            alertLeadTimeDays = 2,
                        ),
                    ),
                )
            } else if (existingCount == 1) {
                dao.insertDeadline(
                    DeadlineEntity(
                        title = "Operating Systems Lab 4",
                        category = DeadlineCategory.ASSIGNMENT.storageValue,
                        courseCode = "CS 301",
                        dueAtEpochMs = nowMs + 132L * 60L * 60L * 1000L,
                        alertLeadTimeDays = 2,
                    ),
                )
            }

            if (dao.getSelfPacedCourseCount() == 0) {
                dao.insertSelfPacedCourse(
                    SelfPacedCourseEntity(
                        title = "MIT 6.824 Distributed Systems",
                        source = "YouTube",
                        totalModules = 32,
                        completedModules = 14,
                        totalLoggedSeconds = (18.5 * 3600).toLong(),
                    ),
                )
            }

            preferencesStore.markAcademicsSeeded()
        }

        if (!snapshot.hasSeededFitness) {
            var defaultSplitId = -1
            if (dao.getWorkoutSplitCount() == 0) {
                val pushId = dao.insertWorkoutSplit(WorkoutSplitEntity(name = "Push", sortOrder = 0)).toInt()
                val pullId = dao.insertWorkoutSplit(WorkoutSplitEntity(name = "Pull", sortOrder = 1)).toInt()
                val legsId = dao.insertWorkoutSplit(WorkoutSplitEntity(name = "Legs", sortOrder = 2)).toInt()
                defaultSplitId = pushId

                dao.insertWorkoutExercises(
                    listOf(
                        WorkoutExerciseEntity(
                            splitId = pushId,
                            name = "Bench Press",
                            sets = 4,
                            reps = 8,
                            targetWeight = "80 kg",
                            sortOrder = 0,
                        ),
                        WorkoutExerciseEntity(
                            splitId = pushId,
                            name = "Overhead Press",
                            sets = 3,
                            reps = 10,
                            targetWeight = "45 kg",
                            sortOrder = 1,
                        ),
                        WorkoutExerciseEntity(
                            splitId = pushId,
                            name = "Incline DB Press",
                            sets = 3,
                            reps = 12,
                            targetWeight = "26 kg",
                            sortOrder = 2,
                        ),
                        WorkoutExerciseEntity(
                            splitId = pullId,
                            name = "Weighted Pull-Ups",
                            sets = 4,
                            reps = 8,
                            targetWeight = "BW + 10 kg",
                            sortOrder = 0,
                        ),
                        WorkoutExerciseEntity(
                            splitId = pullId,
                            name = "Barbell Row",
                            sets = 4,
                            reps = 10,
                            targetWeight = "70 kg",
                            sortOrder = 1,
                        ),
                        WorkoutExerciseEntity(
                            splitId = pullId,
                            name = "Face Pulls",
                            sets = 3,
                            reps = 15,
                            targetWeight = "22 kg",
                            sortOrder = 2,
                        ),
                        WorkoutExerciseEntity(
                            splitId = legsId,
                            name = "Barbell Back Squat",
                            sets = 4,
                            reps = 6,
                            targetWeight = "105 kg",
                            sortOrder = 0,
                        ),
                        WorkoutExerciseEntity(
                            splitId = legsId,
                            name = "Romanian Deadlift",
                            sets = 3,
                            reps = 10,
                            targetWeight = "85 kg",
                            sortOrder = 1,
                        ),
                        WorkoutExerciseEntity(
                            splitId = legsId,
                            name = "Leg Press",
                            sets = 3,
                            reps = 12,
                            targetWeight = "160 kg",
                            sortOrder = 2,
                        ),
                    ),
                )
            }

            if (dao.getSleepLogCount() == 0) {
                val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val sampleHours = listOf(7.5f, 8.0f, 6.5f, 8.5f, 7.0f, 8.0f)
                val seededLogs = sampleHours.mapIndexed { index, hours ->
                    val cal = Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, -(6 - index))
                    }
                    SleepLogEntity(
                        dateKey = dateFmt.format(cal.time),
                        hours = hours,
                        loggedAtEpochMs = cal.timeInMillis,
                    )
                }
                dao.insertSleepLogs(seededLogs)
            }

            preferencesStore.markFitnessSeeded(defaultSplitId)
        }

        if (!snapshot.hasSeededVault) {
            val nowMs = System.currentTimeMillis()
            if (dao.getTrophyCount() == 0) {
                dao.insertTrophies(
                    listOf(
                        TrophyEntity(
                            title = "CS50x Introduction to Computer Science",
                            category = TrophyCategory.COURSE.storageValue,
                            completedAtEpochMs = nowMs - 24L * 86_400_000L,
                            takeawayNotes = "Completed C memory management, SQL indexing, and backend architecture.",
                        ),
                        TrophyEntity(
                            title = "Campus Route Optimizer CLI",
                            category = TrophyCategory.ACADEMIC_PROJECT.storageValue,
                            completedAtEpochMs = nowMs - 11L * 86_400_000L,
                            takeawayNotes = "Built Dijkstra pathfinding over campus graph in Kotlin with <4ms lookup.",
                        ),
                    ),
                )
            }
            if (dao.getWishlistCount() == 0) {
                dao.insertWishlistItems(
                    listOf(
                        WishlistItemEntity(
                            title = "Designing Data-Intensive Applications",
                            category = WishlistCategory.BOOK.storageValue,
                            notes = "Replication, partitioning, and distributed consensus fundamentals.",
                            createdAtEpochMs = nowMs - 3L * 3_600_000L,
                        ),
                        WishlistItemEntity(
                            title = "Jetpack Compose Canvas & Shaders",
                            category = WishlistCategory.YOUTUBE_COURSE.storageValue,
                            notes = "Custom DrawScope telemetry graphs and spring micro-interactions.",
                            createdAtEpochMs = nowMs - 2L * 3_600_000L,
                        ),
                        WishlistItemEntity(
                            title = "Offline Markdown Note Engine",
                            category = WishlistCategory.BUILD_PROJECT.storageValue,
                            notes = "Local-first AST parser with bidirectional wiki-links.",
                            createdAtEpochMs = nowMs - 1L * 3_600_000L,
                        ),
                    ),
                )
            }
            preferencesStore.markVaultSeeded()
        }

        if (!snapshot.hasCleanedDuplicateSeeds) {
            deduplicateSeededRows(snapshot.activeSplitId)
            preferencesStore.markDuplicateSeedsCleaned()
        }
    }

    private suspend fun deduplicateSeededRows(currentActiveSplitId: Int) {
        // 1. Deduplicate identical habits
        val habits = dao.getAllHabitsOnce()
        habits.groupBy { it.title.trim().lowercase(Locale.US) }.values.forEach { group ->
            if (group.size > 1) {
                val keeper = group.minByOrNull { it.id } ?: return@forEach
                val anyCompleted = group.any { it.isCompleted }
                if (anyCompleted && !keeper.isCompleted) {
                    dao.updateHabitCompletion(id = keeper.id, isCompleted = true)
                }
                group.filter { it.id != keeper.id }.forEach { dup ->
                    dao.deleteHabitById(dup.id)
                }
            }
        }

        // 2. Deduplicate identical deadlines
        val deadlines = dao.getAllDeadlinesOnce()
        deadlines.groupBy {
            Triple(
                it.title.trim().lowercase(Locale.US),
                it.category,
                it.courseCode.trim().lowercase(Locale.US),
            )
        }.values.forEach { group ->
            if (group.size > 1) {
                val keeper = group.minByOrNull { it.id } ?: return@forEach
                val anyCompleted = group.any { it.isCompleted }
                if (anyCompleted && !keeper.isCompleted) {
                    dao.setDeadlineCompleted(
                        id = keeper.id,
                        isCompleted = true,
                        completedAtEpochMs = group.firstNotNullOfOrNull { it.completedAtEpochMs }
                            ?: System.currentTimeMillis(),
                    )
                }
                group.filter { it.id != keeper.id }.forEach { dup ->
                    dao.deleteDeadlineById(dup.id)
                }
            }
        }

        // 3. Deduplicate identical ungraduated self-paced courses
        val courses = dao.getAllSelfPacedCoursesOnce()
        courses.filter { !it.isGraduated }
            .groupBy { it.title.trim().lowercase(Locale.US) to it.source.trim().lowercase(Locale.US) }
            .values
            .forEach { group ->
                if (group.size > 1) {
                    val keeper = group.maxWithOrNull(
                        compareBy<SelfPacedCourseEntity> { it.completedModules }
                            .thenBy { it.totalLoggedSeconds }
                            .thenByDescending { it.id },
                    ) ?: return@forEach
                    group.filter { it.id != keeper.id }.forEach { dup ->
                        dao.deleteSelfPacedCourseById(dup.id)
                    }
                }
            }

        // 4. Deduplicate workout splits and their exercises
        val splits = dao.getAllWorkoutSplitsOnce()
        splits.groupBy { it.name.trim().lowercase(Locale.US) }.values.forEach { group ->
            if (group.size > 1) {
                val keeper = group.firstOrNull { it.id == currentActiveSplitId }
                    ?: group.minByOrNull { it.id }
                    ?: return@forEach
                val allExercises = dao.getAllWorkoutExercisesOnce()
                val keeperExerciseNames = allExercises
                    .filter { it.splitId == keeper.id }
                    .map { it.name.trim().lowercase(Locale.US) }
                    .toMutableSet()

                group.filter { it.id != keeper.id }.forEach { dupSplit ->
                    allExercises
                        .filter { it.splitId == dupSplit.id }
                        .forEach { ex ->
                            val normName = ex.name.trim().lowercase(Locale.US)
                            if (keeperExerciseNames.contains(normName)) {
                                dao.deleteExerciseById(ex.id)
                            } else {
                                dao.reassignExerciseSplit(ex.id, keeper.id)
                                keeperExerciseNames.add(normName)
                            }
                        }
                    dao.deleteWorkoutSplitById(dupSplit.id)
                }
            }
        }

        // Also deduplicate exercises with identical (splitId, name)
        val remainingExercises = dao.getAllWorkoutExercisesOnce()
        remainingExercises
            .groupBy { it.splitId to it.name.trim().lowercase(Locale.US) }
            .values
            .forEach { group ->
                if (group.size > 1) {
                    val keeper = group.maxWithOrNull(
                        compareBy<WorkoutExerciseEntity> { it.completedSetsMask != 0 }
                            .thenByDescending { it.id },
                    ) ?: return@forEach
                    group.filter { it.id != keeper.id }.forEach { dup ->
                        dao.deleteExerciseById(dup.id)
                    }
                }
            }

        // Ensure activeSplitId points to a valid remaining split
        val remainingSplits = dao.getAllWorkoutSplitsOnce()
        if (remainingSplits.isNotEmpty() && remainingSplits.none { it.id == currentActiveSplitId }) {
            preferencesStore.setActiveSplitId(remainingSplits.first().id)
        }
    }

    // Habits
    suspend fun toggleHabit(habit: HabitEntity) {
        dao.updateHabitCompletion(id = habit.id, isCompleted = !habit.isCompleted)
    }

    suspend fun addHabit(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val nextSortOrder = dao.getMaxHabitSortOrder() + 1
        dao.insertHabit(
            HabitEntity(
                title = trimmed,
                isCompleted = false,
                sortOrder = nextSortOrder,
            ),
        )
    }

    suspend fun deleteHabit(id: Int) {
        dao.deleteHabitById(id)
    }

    suspend fun resetHabitCycle() {
        dao.resetAllHabits()
    }

    suspend fun toggleDeadlineBannerCollapsed() {
        preferencesStore.toggleDeadlineBannerCollapsed()
    }

    // Strict Deadlines
    suspend fun addDeadline(
        title: String,
        category: DeadlineCategory,
        courseCode: String,
        dueAtEpochMs: Long,
        alertLeadTimeDays: Int,
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        dao.insertDeadline(
            DeadlineEntity(
                title = trimmedTitle,
                category = category.storageValue,
                courseCode = courseCode.trim(),
                dueAtEpochMs = dueAtEpochMs,
                alertLeadTimeDays = alertLeadTimeDays.coerceIn(1, 30),
                isCompleted = false,
            ),
        )
    }

    suspend fun toggleDeadlineCompleted(deadlineId: Int, targetCompleted: Boolean): String? {
        val nowMs = System.currentTimeMillis()
        dao.setDeadlineCompleted(
            id = deadlineId,
            isCompleted = targetCompleted,
            completedAtEpochMs = if (targetCompleted) nowMs else null,
        )

        if (targetCompleted) {
            val deadline = dao.getDeadlineById(deadlineId) ?: return null
            if (DeadlineCategory.fromStorage(deadline.category) == DeadlineCategory.CERTIFIED_COURSE) {
                val sourceRef = "deadline_$deadlineId"
                if (dao.getTrophyBySourceRef(sourceRef) == null) {
                    val note = if (deadline.courseCode.isNotBlank()) {
                        "Certified course completed · ${deadline.courseCode}"
                    } else {
                        "Certified course completed"
                    }
                    dao.insertTrophy(
                        TrophyEntity(
                            title = deadline.title,
                            category = TrophyCategory.COURSE.storageValue,
                            completedAtEpochMs = nowMs,
                            takeawayNotes = note,
                            sourceRef = sourceRef,
                        ),
                    )
                    return deadline.title
                }
            }
        }
        return null
    }

    suspend fun deleteDeadline(deadlineId: Int) {
        dao.deleteDeadlineById(deadlineId)
    }

    // Self-Paced Velocity
    suspend fun addSelfPacedCourse(
        title: String,
        source: String,
        totalModules: Int,
        completedModules: Int,
        initialHoursLogged: Double,
    ) {
        val trimmedTitle = title.trim()
        val safeTotal = totalModules.coerceIn(1, 999)
        if (trimmedTitle.isEmpty()) return
        val safeCompleted = completedModules.coerceIn(0, safeTotal)
        val safeSeconds = (initialHoursLogged.coerceAtLeast(0.0) * 3600.0).toLong()
        dao.insertSelfPacedCourse(
            SelfPacedCourseEntity(
                title = trimmedTitle,
                source = source.trim().ifEmpty { "YouTube" },
                totalModules = safeTotal,
                completedModules = safeCompleted,
                totalLoggedSeconds = safeSeconds,
            ),
        )
    }

    suspend fun incrementCourseModule(courseId: Int) {
        val course = dao.getSelfPacedCourseById(courseId) ?: return
        val next = (course.completedModules + 1).coerceAtMost(course.totalModules)
        dao.updateCourseModules(id = courseId, completedModules = next)
    }

    suspend fun decrementCourseModule(courseId: Int) {
        val course = dao.getSelfPacedCourseById(courseId) ?: return
        val next = (course.completedModules - 1).coerceAtLeast(0)
        dao.updateCourseModules(id = courseId, completedModules = next)
    }

    suspend fun deleteSelfPacedCourse(courseId: Int) {
        dao.deleteSelfPacedCourseById(courseId)
    }

    suspend fun toggleCourseStudyTimer(courseId: Int) {
        val nowMs = System.currentTimeMillis()
        val target = dao.getSelfPacedCourseById(courseId) ?: return
        val runningCourses = dao.getRunningStudyCourses()

        runningCourses.forEach { running ->
            val startedAt = running.activeStudyStartedEpochMs
            val deltaSeconds = if (startedAt != null && nowMs > startedAt) {
                (nowMs - startedAt) / 1000L
            } else {
                0L
            }
            dao.updateCourseStudyTimer(
                id = running.id,
                totalLoggedSeconds = running.totalLoggedSeconds + deltaSeconds,
                activeStartedMs = null,
            )
        }

        if (target.activeStudyStartedEpochMs == null) {
            dao.updateCourseStudyTimer(
                id = target.id,
                totalLoggedSeconds = target.totalLoggedSeconds,
                activeStartedMs = nowMs,
            )
        }
    }

    suspend fun graduateCourse(courseId: Int): String? {
        val nowMs = System.currentTimeMillis()
        val course = dao.getSelfPacedCourseById(courseId) ?: return null
        val startedAt = course.activeStudyStartedEpochMs
        val deltaSeconds = if (startedAt != null && nowMs > startedAt) {
            (nowMs - startedAt) / 1000L
        } else {
            0L
        }
        val finalSeconds = course.totalLoggedSeconds + deltaSeconds
        dao.graduateCourse(
            id = courseId,
            graduatedAtEpochMs = nowMs,
            totalLoggedSeconds = finalSeconds,
        )

        val sourceRef = "course_$courseId"
        if (dao.getTrophyBySourceRef(sourceRef) == null) {
            val hoursLabel = AcademicFormatters.formatHoursLogged(finalSeconds)
            val note = "${course.completedModules}/${course.totalModules} modules · $hoursLabel (${course.source})"
            dao.insertTrophy(
                TrophyEntity(
                    title = course.title,
                    category = TrophyCategory.COURSE.storageValue,
                    completedAtEpochMs = nowMs,
                    takeawayNotes = note,
                    sourceRef = sourceRef,
                ),
            )
        }
        return course.title
    }

    // Fitness: Splits & Exercises
    suspend fun selectActiveSplit(splitId: Int) {
        preferencesStore.setActiveSplitId(splitId)
    }

    suspend fun createSplit(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val sortOrder = dao.getMaxSplitSortOrder() + 1
        val id = dao.insertWorkoutSplit(
            WorkoutSplitEntity(name = trimmed, sortOrder = sortOrder),
        ).toInt()
        preferencesStore.setActiveSplitId(id)
    }

    suspend fun deleteWorkoutSplit(splitId: Int): String? {
        val splits = dao.getAllWorkoutSplitsOnce()
        if (splits.size <= 1) return null
        val target = splits.firstOrNull { it.id == splitId } ?: return null
        val exercises = dao.getAllWorkoutExercisesOnce().filter { it.splitId == splitId }
        exercises.forEach { dao.deleteExerciseById(it.id) }
        dao.deleteWorkoutSplitById(splitId)
        val fallback = splits.firstOrNull { it.id != splitId }
        if (fallback != null) {
            preferencesStore.setActiveSplitId(fallback.id)
        }
        return target.name
    }

    suspend fun addExercise(
        splitId: Int,
        name: String,
        sets: Int,
        reps: Int,
        targetWeight: String,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || splitId <= 0) return
        val sortOrder = dao.getMaxExerciseSortOrder(splitId) + 1
        dao.insertWorkoutExercise(
            WorkoutExerciseEntity(
                splitId = splitId,
                name = trimmedName,
                sets = sets.coerceIn(1, 12),
                reps = reps.coerceIn(1, 100),
                targetWeight = targetWeight.trim().ifEmpty { "BW" },
                completedSetsMask = 0,
                sortOrder = sortOrder,
            ),
        )
    }

    suspend fun deleteExercise(exerciseId: Int) {
        dao.deleteExerciseById(exerciseId)
    }

    suspend fun toggleExerciseSet(exerciseId: Int, setIndex: Int) {
        val exercise = dao.getExerciseById(exerciseId) ?: return
        if (setIndex !in 0 until exercise.sets) return
        val bit = 1 shl setIndex
        val newMask = exercise.completedSetsMask xor bit
        dao.updateExerciseSetsMask(id = exerciseId, mask = newMask)
    }

    suspend fun resetSplitSets(splitId: Int) {
        dao.resetSplitSets(splitId)
    }

    // Fitness: Sleep Telemetry
    suspend fun upsertSleepLog(dateKey: String, hours: Float) {
        val safeHours = hours.coerceIn(0f, 16f)
        dao.upsertSleepLog(
            SleepLogEntity(
                dateKey = dateKey,
                hours = safeHours,
                loggedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    // Fitness: Physique Vault
    suspend fun addPhysiqueEntry(
        dateEpochMs: Long,
        weightKg: Float,
        notes: String,
        photoDataUrl: String,
    ) {
        if (photoDataUrl.isBlank()) return
        dao.insertPhysiqueEntry(
            PhysiqueEntryEntity(
                dateEpochMs = dateEpochMs,
                weightKg = weightKg.coerceIn(20f, 350f),
                notes = notes.trim(),
                photoDataUrl = photoDataUrl,
            ),
        )
    }

    suspend fun deletePhysiqueEntry(id: Int) {
        dao.deletePhysiqueEntryById(id)
    }

    suspend fun updateVaultPin(newPin: String) {
        preferencesStore.setVaultPin(newPin)
    }

    // Vault & Goals: Trophy Room
    suspend fun addTrophy(
        title: String,
        category: TrophyCategory,
        completedAtEpochMs: Long,
        takeawayNotes: String,
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        dao.insertTrophy(
            TrophyEntity(
                title = trimmed,
                category = category.storageValue,
                completedAtEpochMs = completedAtEpochMs,
                takeawayNotes = takeawayNotes.trim(),
            ),
        )
    }

    suspend fun deleteTrophy(id: Int) {
        dao.deleteTrophyById(id)
    }

    // Vault & Goals: Backlog Wishlist & Promotion Pipelines
    suspend fun addWishlistItem(
        title: String,
        category: WishlistCategory,
        notes: String,
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        dao.insertWishlistItem(
            WishlistItemEntity(
                title = trimmed,
                category = category.storageValue,
                notes = notes.trim(),
                createdAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteWishlistItem(id: Int) {
        dao.deleteWishlistItemById(id)
    }

    suspend fun promoteBookWishlistItem(itemId: Int): String? {
        val item = dao.getWishlistItemById(itemId) ?: return null
        val habitTitle = "Read: ${item.title}"
        val nextSortOrder = dao.getMaxHabitSortOrder() + 1
        dao.insertHabit(
            HabitEntity(
                title = habitTitle,
                isCompleted = false,
                sortOrder = nextSortOrder,
            ),
        )
        dao.deleteWishlistItemById(itemId)
        return item.title
    }

    suspend fun promoteYouTubeWishlistItem(
        itemId: Int,
        totalModules: Int,
        initialHoursLogged: Double,
    ): String? {
        val item = dao.getWishlistItemById(itemId) ?: return null
        val safeTotal = totalModules.coerceIn(1, 999)
        val safeSeconds = (initialHoursLogged.coerceAtLeast(0.0) * 3600.0).toLong()
        dao.insertSelfPacedCourse(
            SelfPacedCourseEntity(
                title = item.title,
                source = "YouTube",
                totalModules = safeTotal,
                completedModules = 0,
                totalLoggedSeconds = safeSeconds,
            ),
        )
        dao.deleteWishlistItemById(itemId)
        return item.title
    }

    suspend fun promoteBuildProjectWishlistItem(
        itemId: Int,
        dueAtEpochMs: Long,
        alertLeadTimeDays: Int,
    ): String? {
        val item = dao.getWishlistItemById(itemId) ?: return null
        dao.insertDeadline(
            DeadlineEntity(
                title = item.title,
                category = DeadlineCategory.ASSIGNMENT.storageValue,
                courseCode = "Project",
                dueAtEpochMs = dueAtEpochMs,
                alertLeadTimeDays = alertLeadTimeDays.coerceIn(1, 30),
                isCompleted = false,
            ),
        )
        dao.deleteWishlistItemById(itemId)
        return item.title
    }
}
