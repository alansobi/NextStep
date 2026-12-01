package com.example.data.repository

import com.example.data.ai.AiModelTier
import com.example.data.ai.AiProvider
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.AppPreferencesStore
import com.example.data.local.CourseRecyclePayload
import com.example.data.local.DailyTaskEntity
import com.example.data.local.DailyTaskRecyclePayload
import com.example.data.local.DeadlineCategory
import com.example.data.local.DeadlineEntity
import com.example.data.local.DeadlineRecyclePayload
import com.example.data.local.NextStepDao
import com.example.data.local.PhysiqueEntryEntity
import com.example.data.local.PhysiqueEntryRecyclePayload
import com.example.data.local.RecycleBinEntity
import com.example.data.local.RecycleItemType
import com.example.data.local.SelfPacedCourseEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.TrophyCategory
import com.example.data.local.TrophyEntity
import com.example.data.local.TrophyRecyclePayload
import com.example.data.local.WaterLogEntity
import com.example.data.local.WishlistCategory
import com.example.data.local.WishlistItemEntity
import com.example.data.local.WishlistItemRecyclePayload
import com.example.data.local.WorkoutExerciseEntity
import com.example.data.local.WorkoutExerciseRecyclePayload
import com.example.data.local.WorkoutSplitEntity
import com.example.data.local.WorkoutSplitRecyclePayload
import com.example.data.ai.AiContextSnapshot
import com.example.data.ai.AiCourseContext
import com.example.data.ai.AiDayScheduleContext
import com.example.data.ai.AiDeadlineContext
import com.example.data.ai.AiExerciseContext
import com.example.data.ai.AiSleepContext
import com.example.data.ai.AiSplitContext
import com.example.data.ai.AiTaskContext
import com.example.data.ai.AiTrophyContext
import com.example.data.ai.AiWishlistContext
import com.example.util.AcademicFormatters
import com.example.util.WeekdaySchedule
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class RestoredItemOutcome(
    val title: String,
    val itemType: RecycleItemType,
)

class NextStepRepository(
    private val dao: NextStepDao,
    private val preferencesStore: AppPreferencesStore,
) {
    private val seedMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        const val RECYCLE_RETENTION_DAYS = 7L
        const val RECYCLE_RETENTION_MS = RECYCLE_RETENTION_DAYS * 24L * 60L * 60L * 1000L
    }

    val dailyTasks: Flow<List<DailyTaskEntity>> = dao.observeDailyTasks()
    fun observeWaterLog(dateKey: String): Flow<WaterLogEntity?> = dao.observeWaterLog(dateKey)
    val activeDeadlines: Flow<List<DeadlineEntity>> = dao.observeActiveDeadlines()
    val allDeadlines: Flow<List<DeadlineEntity>> = dao.observeAllDeadlines()
    val activeSelfPacedCourses: Flow<List<SelfPacedCourseEntity>> = dao.observeActiveSelfPacedCourses()
    val workoutSplits: Flow<List<WorkoutSplitEntity>> = dao.observeWorkoutSplits()
    val workoutExercises: Flow<List<WorkoutExerciseEntity>> = dao.observeWorkoutExercises()
    val sleepLogs: Flow<List<SleepLogEntity>> = dao.observeSleepLogs()
    val physiqueEntries: Flow<List<PhysiqueEntryEntity>> = dao.observePhysiqueEntries()
    val trophies: Flow<List<TrophyEntity>> = dao.observeTrophies()
    val wishlistItems: Flow<List<WishlistItemEntity>> = dao.observeWishlistItems()
    val recycleBinItems: Flow<List<RecycleBinEntity>> = dao.observeRecycleBinItems()
    val preferences: Flow<AppPreferencesSnapshot> = preferencesStore.snapshot

    suspend fun ensureSeededDefaults() = seedMutex.withLock {
        val snapshot = preferencesStore.snapshot.first()
        dao.purgeExpiredRecycleBinItems(System.currentTimeMillis())

        if (!snapshot.hasSeededDefaults) {
            if (dao.getDailyTaskCount() == 0) {
                val todayKey = WeekdaySchedule.todayDateKey()
                dao.insertDailyTasks(
                    listOf(
                        DailyTaskEntity(
                            title = "Deep Reading — 30 mins",
                            dueDateKey = todayKey,
                            isCompleted = false,
                        ),
                        DailyTaskEntity(
                            title = "Review Today\u0027s Priority Work",
                            dueDateKey = todayKey,
                            isCompleted = false,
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
                val pushId = dao.insertWorkoutSplit(
                    WorkoutSplitEntity(
                        name = "Push",
                        sortOrder = 0,
                        assignedDaysMask = WeekdaySchedule.defaultPushMask,
                    ),
                ).toInt()
                val pullId = dao.insertWorkoutSplit(
                    WorkoutSplitEntity(
                        name = "Pull",
                        sortOrder = 1,
                        assignedDaysMask = WeekdaySchedule.defaultPullMask,
                    ),
                ).toInt()
                val legsId = dao.insertWorkoutSplit(
                    WorkoutSplitEntity(
                        name = "Legs",
                        sortOrder = 2,
                        assignedDaysMask = WeekdaySchedule.defaultLegsMask,
                    ),
                ).toInt()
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

        syncTodayScheduledSplitInternal(forceSelectToday = false)
    }

    private suspend fun deduplicateSeededRows(currentActiveSplitId: Int) {
        // 1. Deduplicate identical daily tasks on the same date
        val tasks = dao.getAllDailyTasksOnce()
        tasks.groupBy { it.title.trim().lowercase(Locale.US) to it.dueDateKey }.values.forEach { group ->
            if (group.size > 1) {
                val keeper = group.minByOrNull { it.id } ?: return@forEach
                val completedTask = group.firstOrNull { it.isCompleted }
                if (completedTask != null && !keeper.isCompleted) {
                    dao.updateDailyTaskCompletion(
                        id = keeper.id,
                        isCompleted = true,
                        completedAtEpochMs = completedTask.completedAtEpochMs ?: System.currentTimeMillis(),
                    )
                }
                group.filter { it.id != keeper.id }.forEach { dup ->
                    dao.deleteDailyTaskById(dup.id)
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

    // Daily Tasks
    suspend fun toggleDailyTask(task: DailyTaskEntity) {
        val nextCompleted = !task.isCompleted
        dao.updateDailyTaskCompletion(
            id = task.id,
            isCompleted = nextCompleted,
            completedAtEpochMs = if (nextCompleted) System.currentTimeMillis() else null,
        )
    }

    suspend fun addDailyTask(title: String, dueDateKey: String = WeekdaySchedule.todayDateKey()) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        dao.insertDailyTask(
            DailyTaskEntity(
                title = trimmed,
                dueDateKey = dueDateKey.ifBlank { WeekdaySchedule.todayDateKey() },
                isCompleted = false,
            ),
        )
    }

    suspend fun deleteDailyTask(id: Int) {
        val task = dao.getDailyTaskById(id) ?: return
        val nowMs = System.currentTimeMillis()
        dao.insertRecycleBinItem(
            RecycleBinEntity(
                itemType = RecycleItemType.TASK.storageValue,
                sourceSection = RecycleItemType.TASK.section.storageValue,
                title = task.title,
                subtitle = "Task · ${task.dueDateKey}",
                payloadJson = json.encodeToString(
                    DailyTaskRecyclePayload(
                        title = task.title,
                        dueDateKey = task.dueDateKey,
                        isCompleted = task.isCompleted,
                        completedAtEpochMs = task.completedAtEpochMs,
                        createdAtEpochMs = task.createdAtEpochMs,
                    ),
                ),
                deletedAtEpochMs = nowMs,
                expiresAtEpochMs = nowMs + RECYCLE_RETENTION_MS,
            ),
        )
        dao.deleteDailyTaskById(id)
    }

    // Water Hydration (6 x 0.5L checkboxes per day)
    suspend fun toggleWaterCheckbox(dateKey: String, index: Int) {
        if (index !in 0 until 6) return
        val currentMask = dao.getWaterLog(dateKey)?.checkedMask ?: 0
        val nextMask = (currentMask xor (1 shl index)) and 0b111111
        dao.upsertWaterLog(
            WaterLogEntity(
                dateKey = dateKey,
                checkedMask = nextMask,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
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
        val deadline = dao.getDeadlineById(deadlineId) ?: return
        val nowMs = System.currentTimeMillis()
        val categoryLabel = when (DeadlineCategory.fromStorage(deadline.category)) {
            DeadlineCategory.EXAM -> "Exam"
            DeadlineCategory.ASSIGNMENT -> "Assignment"
            DeadlineCategory.CERTIFIED_COURSE -> "Certified Course"
        }
        val subtitle = if (deadline.courseCode.isNotBlank()) {
            "$categoryLabel · ${deadline.courseCode}"
        } else {
            categoryLabel
        }
        dao.insertRecycleBinItem(
            RecycleBinEntity(
                itemType = RecycleItemType.DEADLINE.storageValue,
                sourceSection = RecycleItemType.DEADLINE.section.storageValue,
                title = deadline.title,
                subtitle = subtitle,
                payloadJson = json.encodeToString(
                    DeadlineRecyclePayload(
                        title = deadline.title,
                        category = deadline.category,
                        courseCode = deadline.courseCode,
                        dueAtEpochMs = deadline.dueAtEpochMs,
                        alertLeadTimeDays = deadline.alertLeadTimeDays,
                        isCompleted = deadline.isCompleted,
                        completedAtEpochMs = deadline.completedAtEpochMs,
                    ),
                ),
                deletedAtEpochMs = nowMs,
                expiresAtEpochMs = nowMs + RECYCLE_RETENTION_MS,
            ),
        )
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
        val course = dao.getSelfPacedCourseById(courseId) ?: return
        val nowMs = System.currentTimeMillis()
        val finalSeconds = if (course.activeStudyStartedEpochMs != null && nowMs > course.activeStudyStartedEpochMs) {
            course.totalLoggedSeconds + (nowMs - course.activeStudyStartedEpochMs) / 1000L
        } else {
            course.totalLoggedSeconds
        }
        dao.insertRecycleBinItem(
            RecycleBinEntity(
                itemType = RecycleItemType.COURSE.storageValue,
                sourceSection = RecycleItemType.COURSE.section.storageValue,
                title = course.title,
                subtitle = "${course.completedModules}/${course.totalModules} modules · ${course.source}",
                payloadJson = json.encodeToString(
                    CourseRecyclePayload(
                        title = course.title,
                        source = course.source,
                        totalModules = course.totalModules,
                        completedModules = course.completedModules,
                        totalLoggedSeconds = finalSeconds,
                        isGraduated = course.isGraduated,
                        graduatedAtEpochMs = course.graduatedAtEpochMs,
                    ),
                ),
                deletedAtEpochMs = nowMs,
                expiresAtEpochMs = nowMs + RECYCLE_RETENTION_MS,
            ),
        )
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

    suspend fun createSplit(name: String, assignedDaysMask: Int = 0) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val cleanMask = assignedDaysMask and WeekdaySchedule.ALL_DAYS_MASK
        val sortOrder = dao.getMaxSplitSortOrder() + 1
        if (cleanMask != 0) {
            dao.getAllWorkoutSplitsOnce().forEach { existing ->
                val remaining = existing.assignedDaysMask and cleanMask.inv()
                if (remaining != existing.assignedDaysMask) {
                    dao.updateSplitAssignedDays(existing.id, remaining)
                }
            }
        }
        val id = dao.insertWorkoutSplit(
            WorkoutSplitEntity(
                name = trimmed,
                sortOrder = sortOrder,
                assignedDaysMask = cleanMask,
            ),
        ).toInt()
        preferencesStore.setActiveSplitId(id)
    }

    suspend fun updateSplitSchedule(splitId: Int, newDaysMask: Int) {
        val cleanMask = newDaysMask and WeekdaySchedule.ALL_DAYS_MASK
        val splits = dao.getAllWorkoutSplitsOnce()
        splits.forEach { split ->
            if (split.id == splitId) {
                dao.updateSplitAssignedDays(split.id, cleanMask)
            } else if (cleanMask != 0) {
                val cleared = split.assignedDaysMask and cleanMask.inv()
                if (cleared != split.assignedDaysMask) {
                    dao.updateSplitAssignedDays(split.id, cleared)
                }
            }
        }
        val todayIdx = WeekdaySchedule.todayWeekdayIndex()
        if (WeekdaySchedule.isDayAssigned(cleanMask, todayIdx)) {
            preferencesStore.setActiveSplitForDate(splitId, WeekdaySchedule.todayDateKey())
        }
    }

    suspend fun assignDayToSplit(dayIndex: Int, targetSplitId: Int?) {
        if (dayIndex !in 0 until WeekdaySchedule.ALL_DAYS_COUNT) return
        val bit = 1 shl dayIndex
        val splits = dao.getAllWorkoutSplitsOnce()
        splits.forEach { split ->
            val nextMask = if (targetSplitId != null && split.id == targetSplitId) {
                split.assignedDaysMask or bit
            } else {
                split.assignedDaysMask and bit.inv()
            }
            if (nextMask != split.assignedDaysMask) {
                dao.updateSplitAssignedDays(split.id, nextMask)
            }
        }
        if (targetSplitId != null && dayIndex == WeekdaySchedule.todayWeekdayIndex()) {
            preferencesStore.setActiveSplitForDate(targetSplitId, WeekdaySchedule.todayDateKey())
        }
    }

    suspend fun syncTodayScheduledSplit(forceSelectToday: Boolean = false) {
        syncTodayScheduledSplitInternal(forceSelectToday = forceSelectToday)
    }

    private suspend fun syncTodayScheduledSplitInternal(forceSelectToday: Boolean) {
        val nowMs = System.currentTimeMillis()
        val todayKey = WeekdaySchedule.todayDateKey(nowMs)
        val prefs = preferencesStore.snapshot.first()
        if (!forceSelectToday && prefs.lastAutoScheduledDateKey == todayKey) return

        val todayIdx = WeekdaySchedule.todayWeekdayIndex(nowMs)
        val splits = dao.getAllWorkoutSplitsOnce()
        val scheduledToday = splits.firstOrNull {
            WeekdaySchedule.isDayAssigned(it.assignedDaysMask, todayIdx)
        }
        if (scheduledToday != null) {
            preferencesStore.setActiveSplitForDate(scheduledToday.id, todayKey)
        } else {
            preferencesStore.setLastAutoScheduledDateKey(todayKey)
        }
    }

    suspend fun deleteWorkoutSplit(splitId: Int): String? {
        val splits = dao.getAllWorkoutSplitsOnce()
        if (splits.size <= 1) return null
        val target = splits.firstOrNull { it.id == splitId } ?: return null
        val exercises = dao.getAllWorkoutExercisesOnce().filter { it.splitId == splitId }
        val nowMs = System.currentTimeMillis()
        val scheduleNote = WeekdaySchedule.formatAssignedDays(target.assignedDaysMask)
        dao.insertRecycleBinItem(
            RecycleBinEntity(
                itemType = RecycleItemType.WORKOUT_SPLIT.storageValue,
                sourceSection = RecycleItemType.WORKOUT_SPLIT.section.storageValue,
                title = target.name,
                subtitle = "${exercises.size} exercises · $scheduleNote",
                payloadJson = json.encodeToString(
                    WorkoutSplitRecyclePayload(
                        originalSplitId = target.id,
                        name = target.name,
                        sortOrder = target.sortOrder,
                        assignedDaysMask = target.assignedDaysMask,
                        exercises = exercises.map { ex ->
                            WorkoutExerciseRecyclePayload(
                                splitId = ex.splitId,
                                name = ex.name,
                                sets = ex.sets,
                                reps = ex.reps,
                                targetWeight = ex.targetWeight,
                                completedSetsMask = ex.completedSetsMask,
                                sortOrder = ex.sortOrder,
                            )
                        },
                    ),
                ),
                deletedAtEpochMs = nowMs,
                expiresAtEpochMs = nowMs + RECYCLE_RETENTION_MS,
            ),
        )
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
        val exercise = dao.getExerciseById(exerciseId) ?: return
        val splitName = dao.getWorkoutSplitById(exercise.splitId)?.name ?: "Workout"
        val nowMs = System.currentTimeMillis()
        dao.insertRecycleBinItem(
            RecycleBinEntity(
                itemType = RecycleItemType.WORKOUT_EXERCISE.storageValue,
                sourceSection = RecycleItemType.WORKOUT_EXERCISE.section.storageValue,
                title = exercise.name,
                subtitle = "$splitName · ${exercise.sets}×${exercise.reps} · ${exercise.targetWeight}",
                payloadJson = json.encodeToString(
                    WorkoutExerciseRecyclePayload(
                        splitId = exercise.splitId,
                        name = exercise.name,
                        sets = exercise.sets,
                        reps = exercise.reps,
                        targetWeight = exercise.targetWeight,
                        completedSetsMask = exercise.completedSetsMask,
                        sortOrder = exercise.sortOrder,
                    ),
                ),
                deletedAtEpochMs = nowMs,
                expiresAtEpochMs = nowMs + RECYCLE_RETENTION_MS,
            ),
        )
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
        val entry = dao.getPhysiqueEntryById(id) ?: return
        val nowMs = System.currentTimeMillis()
        val dateLabel = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(entry.dateEpochMs))
        val weightLabel = String.format(Locale.US, "%.1f kg", entry.weightKg)
        dao.insertRecycleBinItem(
            RecycleBinEntity(
                itemType = RecycleItemType.PHYSIQUE_ENTRY.storageValue,
                sourceSection = RecycleItemType.PHYSIQUE_ENTRY.section.storageValue,
                title = "Physique Check-In · $dateLabel",
                subtitle = "$weightLabel · Protected Vault entry",
                payloadJson = json.encodeToString(
                    PhysiqueEntryRecyclePayload(
                        dateEpochMs = entry.dateEpochMs,
                        weightKg = entry.weightKg,
                        notes = entry.notes,
                        photoDataUrl = entry.photoDataUrl,
                    ),
                ),
                deletedAtEpochMs = nowMs,
                expiresAtEpochMs = nowMs + RECYCLE_RETENTION_MS,
            ),
        )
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
        val trophy = dao.getTrophyById(id) ?: return
        val nowMs = System.currentTimeMillis()
        val catLabel = when (TrophyCategory.fromStorage(trophy.category)) {
            TrophyCategory.COURSE -> "Course"
            TrophyCategory.ACADEMIC_PROJECT -> "Academic Project"
            TrophyCategory.PHYSIQUE -> "Physique"
            TrophyCategory.SKILL -> "Skill"
        }
        dao.insertRecycleBinItem(
            RecycleBinEntity(
                itemType = RecycleItemType.TROPHY.storageValue,
                sourceSection = RecycleItemType.TROPHY.section.storageValue,
                title = trophy.title,
                subtitle = "Trophy Room · $catLabel",
                payloadJson = json.encodeToString(
                    TrophyRecyclePayload(
                        title = trophy.title,
                        category = trophy.category,
                        completedAtEpochMs = trophy.completedAtEpochMs,
                        takeawayNotes = trophy.takeawayNotes,
                        sourceRef = trophy.sourceRef,
                    ),
                ),
                deletedAtEpochMs = nowMs,
                expiresAtEpochMs = nowMs + RECYCLE_RETENTION_MS,
            ),
        )
        dao.deleteTrophyById(id)
    }

    // Wishlist & Promotion Pipelines
    suspend fun addWishlistItem(
        title: String,
        category: WishlistCategory,
        notes: String,
        linkUrl: String = "",
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        dao.insertWishlistItem(
            WishlistItemEntity(
                title = trimmed,
                category = category.storageValue,
                notes = notes.trim(),
                linkUrl = linkUrl.trim(),
                createdAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteWishlistItem(id: Int) {
        val item = dao.getWishlistItemById(id) ?: return
        val nowMs = System.currentTimeMillis()
        val catLabel = when (WishlistCategory.fromStorage(item.category)) {
            WishlistCategory.BOOK -> "Book"
            WishlistCategory.YOUTUBE_COURSE -> "YouTube Course"
            WishlistCategory.BUILD_PROJECT -> "Build Project"
        }
        dao.insertRecycleBinItem(
            RecycleBinEntity(
                itemType = RecycleItemType.WISHLIST_ITEM.storageValue,
                sourceSection = RecycleItemType.WISHLIST_ITEM.section.storageValue,
                title = item.title,
                subtitle = "Wishlist · $catLabel",
                payloadJson = json.encodeToString(
                    WishlistItemRecyclePayload(
                        title = item.title,
                        category = item.category,
                        notes = item.notes,
                        linkUrl = item.linkUrl,
                        createdAtEpochMs = item.createdAtEpochMs,
                    ),
                ),
                deletedAtEpochMs = nowMs,
                expiresAtEpochMs = nowMs + RECYCLE_RETENTION_MS,
            ),
        )
        dao.deleteWishlistItemById(id)
    }

    suspend fun promoteBookWishlistItem(itemId: Int): String? {
        val item = dao.getWishlistItemById(itemId) ?: return null
        val taskTitle = "Read: ${item.title}"
        dao.insertDailyTask(
            DailyTaskEntity(
                title = taskTitle,
                dueDateKey = WeekdaySchedule.todayDateKey(),
                isCompleted = false,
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

    // Recycle Bin: Auto-Purge, Restore & Permanent Delete
    suspend fun purgeExpiredRecycleItems(nowMs: Long = System.currentTimeMillis()): Int {
        return dao.purgeExpiredRecycleBinItems(nowMs)
    }

    suspend fun restoreRecycleItem(binId: Int): RestoredItemOutcome? {
        val item = dao.getRecycleBinItemById(binId) ?: return null
        val type = RecycleItemType.fromStorage(item.itemType)
        when (type) {
            RecycleItemType.TASK -> {
                val payload = json.decodeFromString<DailyTaskRecyclePayload>(item.payloadJson)
                val targetDate = payload.dueDateKey.ifBlank { WeekdaySchedule.todayDateKey() }
                dao.insertDailyTask(
                    DailyTaskEntity(
                        title = payload.title,
                        dueDateKey = targetDate,
                        isCompleted = payload.isCompleted,
                        completedAtEpochMs = payload.completedAtEpochMs,
                        createdAtEpochMs = payload.createdAtEpochMs,
                    ),
                )
            }

            RecycleItemType.DEADLINE -> {
                val payload = json.decodeFromString<DeadlineRecyclePayload>(item.payloadJson)
                dao.insertDeadline(
                    DeadlineEntity(
                        title = payload.title,
                        category = payload.category,
                        courseCode = payload.courseCode,
                        dueAtEpochMs = payload.dueAtEpochMs,
                        alertLeadTimeDays = payload.alertLeadTimeDays,
                        isCompleted = payload.isCompleted,
                        completedAtEpochMs = payload.completedAtEpochMs,
                    ),
                )
            }

            RecycleItemType.COURSE -> {
                val payload = json.decodeFromString<CourseRecyclePayload>(item.payloadJson)
                dao.insertSelfPacedCourse(
                    SelfPacedCourseEntity(
                        title = payload.title,
                        source = payload.source,
                        totalModules = payload.totalModules,
                        completedModules = payload.completedModules,
                        totalLoggedSeconds = payload.totalLoggedSeconds,
                        isGraduated = payload.isGraduated,
                        graduatedAtEpochMs = payload.graduatedAtEpochMs,
                    ),
                )
            }

            RecycleItemType.WORKOUT_SPLIT -> {
                val payload = json.decodeFromString<WorkoutSplitRecyclePayload>(item.payloadJson)
                val existingSplits = dao.getAllWorkoutSplitsOnce()
                val claimedDays = existingSplits.fold(0) { acc, split -> acc or split.assignedDaysMask }
                val safeDaysMask = payload.assignedDaysMask and claimedDays.inv()
                val restoredSplitId = dao.insertWorkoutSplit(
                    WorkoutSplitEntity(
                        name = payload.name,
                        sortOrder = payload.sortOrder,
                        assignedDaysMask = safeDaysMask,
                    ),
                ).toInt()
                if (payload.exercises.isNotEmpty()) {
                    dao.insertWorkoutExercises(
                        payload.exercises.map { ex ->
                            WorkoutExerciseEntity(
                                splitId = restoredSplitId,
                                name = ex.name,
                                sets = ex.sets,
                                reps = ex.reps,
                                targetWeight = ex.targetWeight,
                                completedSetsMask = ex.completedSetsMask,
                                sortOrder = ex.sortOrder,
                            )
                        },
                    )
                }
                preferencesStore.setActiveSplitId(restoredSplitId)
            }

            RecycleItemType.WORKOUT_EXERCISE -> {
                val payload = json.decodeFromString<WorkoutExerciseRecyclePayload>(item.payloadJson)
                val existingSplits = dao.getAllWorkoutSplitsOnce()
                val targetSplitId = if (existingSplits.any { it.id == payload.splitId }) {
                    payload.splitId
                } else {
                    val activeId = preferencesStore.snapshot.first().activeSplitId
                    existingSplits.firstOrNull { it.id == activeId }?.id
                        ?: existingSplits.firstOrNull()?.id
                        ?: -1
                }
                if (targetSplitId > 0) {
                    dao.insertWorkoutExercise(
                        WorkoutExerciseEntity(
                            splitId = targetSplitId,
                            name = payload.name,
                            sets = payload.sets,
                            reps = payload.reps,
                            targetWeight = payload.targetWeight,
                            completedSetsMask = payload.completedSetsMask,
                            sortOrder = payload.sortOrder,
                        ),
                    )
                }
            }

            RecycleItemType.PHYSIQUE_ENTRY -> {
                val payload = json.decodeFromString<PhysiqueEntryRecyclePayload>(item.payloadJson)
                dao.insertPhysiqueEntry(
                    PhysiqueEntryEntity(
                        dateEpochMs = payload.dateEpochMs,
                        weightKg = payload.weightKg,
                        notes = payload.notes,
                        photoDataUrl = payload.photoDataUrl,
                    ),
                )
            }

            RecycleItemType.TROPHY -> {
                val payload = json.decodeFromString<TrophyRecyclePayload>(item.payloadJson)
                dao.insertTrophy(
                    TrophyEntity(
                        title = payload.title,
                        category = payload.category,
                        completedAtEpochMs = payload.completedAtEpochMs,
                        takeawayNotes = payload.takeawayNotes,
                        sourceRef = payload.sourceRef,
                    ),
                )
            }

            RecycleItemType.WISHLIST_ITEM -> {
                val payload = json.decodeFromString<WishlistItemRecyclePayload>(item.payloadJson)
                dao.insertWishlistItem(
                    WishlistItemEntity(
                        title = payload.title,
                        category = payload.category,
                        notes = payload.notes,
                        linkUrl = payload.linkUrl,
                        createdAtEpochMs = payload.createdAtEpochMs,
                    ),
                )
            }
        }
        dao.deleteRecycleBinItemById(binId)
        return RestoredItemOutcome(title = item.title, itemType = type)
    }

    suspend fun permanentlyDeleteRecycleItem(binId: Int) {
        dao.deleteRecycleBinItemById(binId)
    }

    suspend fun emptyRecycleBin() {
        dao.emptyRecycleBin()
    }

    // Unified AI Context Engine & Preferences Note (excludes Physique Vault & Recycle Bin)
    suspend fun saveAiPreferencesNote(note: String) {
        preferencesStore.setAiPreferencesNote(note)
    }

    suspend fun saveAiSettings(
        activeProvider: AiProvider,
        providerKeys: Map<AiProvider, String>,
        modelTier: AiModelTier,
        note: String,
    ) {
        preferencesStore.setAiSettings(
            activeProvider = activeProvider,
            providerKeys = providerKeys,
            modelTier = modelTier,
            note = note,
        )
    }

    fun observeAiContextSnapshot(): Flow<AiContextSnapshot> {
        val todayKey = WeekdaySchedule.todayDateKey()
        return combine(
            listOf(
                preferences,
                dailyTasks,
                observeWaterLog(todayKey),
                activeDeadlines,
                activeSelfPacedCourses,
                workoutSplits,
                workoutExercises,
                sleepLogs,
                trophies,
                wishlistItems,
            ),
        ) { values ->
            val prefs = values[0] as AppPreferencesSnapshot
            @Suppress("UNCHECKED_CAST")
            val tasks = values[1] as List<DailyTaskEntity>
            val waterLog = values[2] as WaterLogEntity?
            @Suppress("UNCHECKED_CAST")
            val deadlines = values[3] as List<DeadlineEntity>
            @Suppress("UNCHECKED_CAST")
            val courses = values[4] as List<SelfPacedCourseEntity>
            @Suppress("UNCHECKED_CAST")
            val splits = values[5] as List<WorkoutSplitEntity>
            @Suppress("UNCHECKED_CAST")
            val exercises = values[6] as List<WorkoutExerciseEntity>
            @Suppress("UNCHECKED_CAST")
            val sleeps = values[7] as List<SleepLogEntity>
            @Suppress("UNCHECKED_CAST")
            val trophyList = values[8] as List<TrophyEntity>
            @Suppress("UNCHECKED_CAST")
            val wishlistList = values[9] as List<WishlistItemEntity>

            val nowMs = System.currentTimeMillis()
            val currentDateKey = WeekdaySchedule.todayDateKey(nowMs)
            val todayWeekdayIdx = WeekdaySchedule.todayWeekdayIndex(nowMs)
            val weekdayName = WeekdaySchedule.fullName(todayWeekdayIdx)

            val pendingTasks = tasks
                .filter { !it.isCompleted && it.dueDateKey < currentDateKey }
                .map { task ->
                    AiTaskContext(
                        id = task.id,
                        title = task.title,
                        dueDateKey = task.dueDateKey,
                        isCompleted = task.isCompleted,
                        isPendingCarryover = true,
                    )
                }
            val todayTasks = tasks
                .filter { it.dueDateKey == currentDateKey }
                .map { task ->
                    AiTaskContext(
                        id = task.id,
                        title = task.title,
                        dueDateKey = task.dueDateKey,
                        isCompleted = task.isCompleted,
                        isPendingCarryover = false,
                    )
                }
            val upcomingTasks = tasks
                .filter { !it.isCompleted && it.dueDateKey > currentDateKey }
                .sortedBy { it.dueDateKey }
                .take(12)
                .map { task ->
                    AiTaskContext(
                        id = task.id,
                        title = task.title,
                        dueDateKey = task.dueDateKey,
                        isCompleted = task.isCompleted,
                        isPendingCarryover = false,
                    )
                }

            val waterMask = waterLog?.checkedMask ?: 0
            val waterCheckedSlots = (0 until 6).count { idx -> (waterMask and (1 shl idx)) != 0 }
            val waterLiters = waterCheckedSlots * 0.5f

            val deadlineContexts = deadlines.map { d ->
                AiDeadlineContext(
                    id = d.id,
                    title = d.title,
                    category = DeadlineCategory.fromStorage(d.category),
                    courseCode = d.courseCode,
                    dueAtEpochMs = d.dueAtEpochMs,
                    dueAtLabel = AcademicFormatters.formatDueDateTime(d.dueAtEpochMs),
                    countdownLabel = AcademicFormatters.formatCountdown(d.dueAtEpochMs, nowMs),
                    isAlertActive = AcademicFormatters.isWithinAlertWindow(
                        dueAtEpochMs = d.dueAtEpochMs,
                        alertLeadTimeDays = d.alertLeadTimeDays,
                        nowMs = nowMs,
                    ),
                )
            }

            val courseContexts = courses.map { c ->
                val pct = if (c.totalModules > 0) {
                    ((c.completedModules.toFloat() / c.totalModules.toFloat()) * 100f)
                        .roundToInt()
                        .coerceIn(0, 100)
                } else {
                    0
                }
                val liveExtraSeconds = c.activeStudyStartedEpochMs?.let { started ->
                    ((nowMs - started) / 1000L).coerceAtLeast(0L)
                } ?: 0L
                AiCourseContext(
                    id = c.id,
                    title = c.title,
                    source = c.source,
                    completedModules = c.completedModules,
                    totalModules = c.totalModules,
                    progressPercent = pct,
                    hoursLoggedLabel = AcademicFormatters.formatHoursLogged(
                        c.totalLoggedSeconds + liveExtraSeconds,
                    ),
                )
            }

            val weeklySchedule = (0 until WeekdaySchedule.ALL_DAYS_COUNT).map { dayIdx ->
                val assigned = splits.firstOrNull {
                    WeekdaySchedule.isDayAssigned(it.assignedDaysMask, dayIdx)
                }
                AiDayScheduleContext(
                    weekdayName = WeekdaySchedule.fullName(dayIdx),
                    splitName = assigned?.name,
                    isToday = dayIdx == todayWeekdayIdx,
                )
            }
            val todayScheduledSplit = splits.firstOrNull {
                WeekdaySchedule.isDayAssigned(it.assignedDaysMask, todayWeekdayIdx)
            }

            val exercisesBySplit = exercises.groupBy { it.splitId }
            val splitContexts = splits.map { split ->
                val splitExercises = exercisesBySplit[split.id].orEmpty().map { ex ->
                    val doneSets = (0 until ex.sets).count { idx -> (ex.completedSetsMask and (1 shl idx)) != 0 }
                    AiExerciseContext(
                        name = ex.name,
                        sets = ex.sets,
                        reps = ex.reps,
                        targetWeight = ex.targetWeight,
                        completedSets = doneSets,
                    )
                }
                AiSplitContext(
                    id = split.id,
                    name = split.name,
                    assignedDaysLabel = WeekdaySchedule.formatAssignedDays(split.assignedDaysMask),
                    isTodayScheduled = split.id == todayScheduledSplit?.id,
                    isCurrentlyActive = split.id == prefs.activeSplitId,
                    exercises = splitExercises,
                )
            }

            val recentSleeps = sleeps
                .sortedByDescending { it.dateKey }
                .take(7)
                .sortedBy { it.dateKey }
                .map { log ->
                    AiSleepContext(
                        dateKey = log.dateKey,
                        hours = log.hours,
                        isToday = log.dateKey == currentDateKey,
                    )
                }
            val todaySleepHours = sleeps.firstOrNull { it.dateKey == currentDateKey }?.hours
            val avgSleep = if (recentSleeps.isNotEmpty()) {
                recentSleeps.map { it.hours }.average().toFloat()
            } else {
                null
            }

            val trophyContexts = trophyList.map { t ->
                AiTrophyContext(
                    title = t.title,
                    category = TrophyCategory.fromStorage(t.category),
                    completedDateLabel = AcademicFormatters.formatDueDateShort(t.completedAtEpochMs),
                    takeawayNotes = t.takeawayNotes,
                )
            }

            val wishlistContexts = wishlistList.map { w ->
                AiWishlistContext(
                    title = w.title,
                    category = WishlistCategory.fromStorage(w.category),
                    notes = w.notes,
                    linkUrl = w.linkUrl,
                )
            }

            AiContextSnapshot(
                generatedAtEpochMs = nowMs,
                todayDateKey = currentDateKey,
                todayWeekdayName = weekdayName,
                userPreferencesNote = prefs.aiPreferencesNote,
                pendingTasks = pendingTasks,
                todayTasks = todayTasks,
                upcomingTasks = upcomingTasks,
                waterCheckedSlots = waterCheckedSlots,
                waterLitersConsumed = waterLiters,
                waterTargetLiters = 3.0f,
                strictDeadlines = deadlineContexts,
                selfPacedCourses = courseContexts,
                todayScheduledSplitName = todayScheduledSplit?.name,
                weeklySchedule = weeklySchedule,
                workoutSplits = splitContexts,
                todaySleepHours = todaySleepHours,
                recentSleepLogs = recentSleeps,
                sleepSevenDayAverage = avgSleep,
                trophies = trophyContexts,
                wishlistItems = wishlistContexts,
            )
        }
    }

    suspend fun getCurrentAiContextSnapshot(): AiContextSnapshot {
        return observeAiContextSnapshot().first()
    }
}
