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
import com.example.data.local.RecycleBinEntity
import com.example.data.local.RecycleItemType
import com.example.data.local.SelfPacedCourseEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.TrophyCategory
import com.example.data.local.TrophyEntity
import com.example.data.local.TrophyRecyclePayload
import com.example.data.local.WaterLogEntity
import com.example.data.local.LEGACY_PREBUILT_WISHLIST_TAGS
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
import com.example.data.backup.BackupArchiveV1
import com.example.data.backup.BackupCodec
import com.example.data.backup.BackupPreferencesPayload
import com.example.data.backup.toBackup
import com.example.data.backup.toEntity
import com.example.util.AcademicFormatters
import com.example.util.WeekdaySchedule
import java.text.SimpleDateFormat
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
    private val backupMutex = Mutex()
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
    val trophies: Flow<List<TrophyEntity>> = dao.observeTrophies()
    val wishlistItems: Flow<List<WishlistItemEntity>> = dao.observeWishlistItems()
    val recycleBinItems: Flow<List<RecycleBinEntity>> = dao.observeRecycleBinItems()
    val preferences: Flow<AppPreferencesSnapshot> = preferencesStore.snapshot

    @Volatile
    private var defaultsInitialized = false

    suspend fun ensureSeededDefaults() {
        if (defaultsInitialized) return
        seedMutex.withLock {
            if (defaultsInitialized) return@withLock
            preferencesStore.migrateLegacyApiKeysIfNeeded()
            val snapshot = preferencesStore.snapshot.first()
            dao.purgeExpiredRecycleBinItems(System.currentTimeMillis())

            if (!snapshot.hasPurgedTestData) {
                purgeSeededTestData(snapshot)
                preferencesStore.markTestDataPurged()
            }

            if (!snapshot.hasClearedPrebuiltWishlistTags) {
                clearPrebuiltWishlistTagsOnce()
                preferencesStore.markPrebuiltWishlistTagsCleared()
            }

            syncTodayScheduledSplitInternal(forceSelectToday = false)
            defaultsInitialized = true
        }
    }

    private suspend fun clearPrebuiltWishlistTagsOnce() {
        dao.getAllWishlistItemsOnce().forEach { item ->
            if (item.category in LEGACY_PREBUILT_WISHLIST_TAGS) {
                dao.updateWishlistItem(
                    id = item.id,
                    title = item.title,
                    category = "",
                    notes = item.notes,
                    linkUrl = item.linkUrl,
                )
            }
        }
    }

    private suspend fun purgeSeededTestData(snapshot: AppPreferencesSnapshot) {
        val seededTaskTitles = setOf(
            "Deep Reading — 30 mins",
            "Review Today\u0027s Priority Work",
        )
        if (snapshot.hasSeededDefaults) {
            dao.getAllDailyTasksOnce()
                .filter { it.title in seededTaskTitles }
                .forEach { dao.deleteDailyTaskById(it.id) }
        }

        val seededCourseTitle = "MIT 6.824 Distributed Systems"
        if (snapshot.hasSeededAcademics) {
            dao.getAllDeadlinesOnce()
                .filter {
                    (it.title == "Data Structures Midterm" && it.courseCode == "CS 201") ||
                        (it.title == "Operating Systems Lab 4" && it.courseCode == "CS 301")
                }
                .forEach { dao.deleteDeadlineById(it.id) }

            dao.getAllSelfPacedCoursesOnce()
                .filter { it.title == seededCourseTitle && it.source == "YouTube" }
                .forEach { dao.deleteSelfPacedCourseById(it.id) }
        }

        val seededSplitNames = setOf("Push", "Pull", "Legs")
        val seededExerciseNames = setOf(
            "Bench Press",
            "Overhead Press",
            "Incline DB Press",
            "Weighted Pull-Ups",
            "Barbell Row",
            "Face Pulls",
            "Barbell Back Squat",
            "Romanian Deadlift",
            "Leg Press",
        )
        if (snapshot.hasSeededFitness) {
            val allSplits = dao.getAllWorkoutSplitsOnce()
            val seededSplitIds = allSplits
                .filter { it.name in seededSplitNames }
                .map { it.id }
                .toSet()

            if (seededSplitIds.isNotEmpty()) {
                dao.getAllWorkoutExercisesOnce()
                    .filter { it.splitId in seededSplitIds && it.name in seededExerciseNames }
                    .forEach { dao.deleteExerciseById(it.id) }

                val remainingExercises = dao.getAllWorkoutExercisesOnce()
                seededSplitIds.forEach { splitId ->
                    if (remainingExercises.none { it.splitId == splitId }) {
                        dao.deleteWorkoutSplitById(splitId)
                    }
                }
            }

            val remainingSplits = dao.getAllWorkoutSplitsOnce()
            if (remainingSplits.isEmpty()) {
                preferencesStore.clearActiveSplitSelection()
            } else if (remainingSplits.none { it.id == snapshot.activeSplitId }) {
                preferencesStore.setActiveSplitId(remainingSplits.first().id)
            }

            val todayKey = WeekdaySchedule.todayDateKey()
            val seededSleepHours = setOf(6.5f, 7.0f, 7.5f, 8.0f, 8.5f)
            dao.getAllSleepLogsOnce()
                .filter { it.dateKey < todayKey && it.hours in seededSleepHours }
                .forEach { dao.deleteSleepLogByDateKey(it.dateKey) }
        }

        val seededTrophyTitles = setOf(
            "CS50x Introduction to Computer Science",
            "Campus Route Optimizer CLI",
        )
        val seededWishlistTitles = setOf(
            "Designing Data-Intensive Applications",
            "Jetpack Compose Canvas & Shaders",
            "Offline Markdown Note Engine",
        )
        if (snapshot.hasSeededVault) {
            dao.getAllTrophiesOnce()
                .filter { it.title in seededTrophyTitles }
                .forEach { dao.deleteTrophyById(it.id) }

            dao.getAllWishlistItemsOnce()
                .filter { it.title in seededWishlistTitles }
                .forEach { dao.deleteWishlistItemById(it.id) }
        }

        if (snapshot.hasSeededDefaults || snapshot.hasSeededAcademics || snapshot.hasSeededFitness || snapshot.hasSeededVault) {
            val allSeededTitles = seededTaskTitles +
                setOf("Data Structures Midterm", "Operating Systems Lab 4", seededCourseTitle) +
                seededSplitNames +
                seededExerciseNames +
                seededTrophyTitles +
                seededWishlistTitles
            dao.getAllRecycleBinItemsOnce()
                .filter { it.title in allSeededTitles }
                .forEach { dao.deleteRecycleBinItemById(it.id) }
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

    suspend fun setDailyTaskCompleted(id: Int, isCompleted: Boolean) {
        dao.updateDailyTaskCompletion(
            id = id,
            isCompleted = isCompleted,
            completedAtEpochMs = if (isCompleted) System.currentTimeMillis() else null,
        )
    }

    suspend fun updateDailyTask(id: Int, title: String, dueDateKey: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        dao.updateDailyTask(
            id = id,
            title = trimmed,
            dueDateKey = dueDateKey.ifBlank { WeekdaySchedule.todayDateKey() },
        )
    }

    suspend fun getAllDailyTasksOnce(): List<DailyTaskEntity> = dao.getAllDailyTasksOnce()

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

    suspend fun setWaterSlots(dateKey: String, slotCount: Int) {
        val clamped = slotCount.coerceIn(0, 6)
        val mask = if (clamped == 0) 0 else (1 shl clamped) - 1
        dao.upsertWaterLog(
            WaterLogEntity(
                dateKey = dateKey,
                checkedMask = mask,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun setWaterTrackerEnabled(enabled: Boolean) {
        preferencesStore.setWaterTrackerEnabled(enabled)
    }

    suspend fun getWaterLogOnce(dateKey: String): WaterLogEntity? = dao.getWaterLog(dateKey)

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
                courseCode = AcademicFormatters.sanitizeCourseTag(courseCode),
                dueAtEpochMs = dueAtEpochMs,
                alertLeadTimeDays = alertLeadTimeDays.coerceIn(1, 30),
                isCompleted = false,
            ),
        )
    }

    suspend fun updateDeadline(
        deadlineId: Int,
        title: String,
        category: DeadlineCategory,
        courseCode: String,
        dueAtEpochMs: Long,
        alertLeadTimeDays: Int,
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        dao.updateDeadline(
            id = deadlineId,
            title = trimmedTitle,
            category = category.storageValue,
            courseCode = AcademicFormatters.sanitizeCourseTag(courseCode),
            dueAtEpochMs = dueAtEpochMs,
            alertLeadTimeDays = alertLeadTimeDays.coerceIn(1, 30),
        )
    }

    suspend fun getAllDeadlinesOnce(): List<DeadlineEntity> = dao.getAllDeadlinesOnce()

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
                    val cleanTag = AcademicFormatters.sanitizeCourseTag(deadline.courseCode)
                    val note = if (cleanTag.isNotEmpty()) {
                        "Certified course completed · $cleanTag"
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
        val cleanTag = AcademicFormatters.sanitizeCourseTag(deadline.courseCode)
        val subtitle = if (cleanTag.isNotEmpty()) {
            "$categoryLabel · $cleanTag"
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

    suspend fun setCourseCompletedModules(courseId: Int, completedModules: Int) {
        val course = dao.getSelfPacedCourseById(courseId) ?: return
        val next = completedModules.coerceIn(0, course.totalModules)
        dao.updateCourseModules(id = courseId, completedModules = next)
    }

    suspend fun updateSelfPacedCourse(
        courseId: Int,
        title: String,
        source: String,
        totalModules: Int,
        completedModules: Int,
        hoursLogged: Double? = null,
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        val safeTotal = totalModules.coerceIn(1, 999)
        val safeCompleted = completedModules.coerceIn(0, safeTotal)
        val cleanSource = source.trim().ifEmpty { "YouTube" }
        if (hoursLogged != null) {
            val safeSeconds = (hoursLogged.coerceAtLeast(0.0) * 3600.0).toLong()
            dao.updateSelfPacedCourseWithHours(
                id = courseId,
                title = trimmedTitle,
                source = cleanSource,
                totalModules = safeTotal,
                completedModules = safeCompleted,
                totalLoggedSeconds = safeSeconds,
            )
        } else {
            dao.updateSelfPacedCourse(
                id = courseId,
                title = trimmedTitle,
                source = cleanSource,
                totalModules = safeTotal,
                completedModules = safeCompleted,
            )
        }
    }

    suspend fun getAllSelfPacedCoursesOnce(): List<SelfPacedCourseEntity> = dao.getAllSelfPacedCoursesOnce()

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

    suspend fun renameWorkoutSplit(splitId: Int, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        dao.updateWorkoutSplitName(splitId, trimmed)
    }

    suspend fun createSplitReturningId(name: String, assignedDaysMask: Int = 0): Int {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1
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
        return id
    }

    suspend fun getAllWorkoutSplitsOnce(): List<WorkoutSplitEntity> = dao.getAllWorkoutSplitsOnce()

    suspend fun getAllWorkoutExercisesOnce(): List<WorkoutExerciseEntity> = dao.getAllWorkoutExercisesOnce()

    suspend fun deleteWorkoutSplit(splitId: Int, allowLastSplitDelete: Boolean = false): String? {
        val splits = dao.getAllWorkoutSplitsOnce()
        if (!allowLastSplitDelete && splits.size <= 1) return null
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
        } else {
            preferencesStore.clearActiveSplitSelection()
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

    suspend fun updateWorkoutExercise(
        exerciseId: Int,
        name: String,
        sets: Int,
        reps: Int,
        targetWeight: String,
    ) {
        val existing = dao.getExerciseById(exerciseId) ?: return
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val safeSets = sets.coerceIn(1, 12)
        val safeReps = reps.coerceIn(1, 100)
        val safeWeight = targetWeight.trim().ifEmpty { "BW" }
        dao.updateWorkoutExercise(
            id = exerciseId,
            name = trimmed,
            sets = safeSets,
            reps = safeReps,
            targetWeight = safeWeight,
        )
        val validMask = if (safeSets >= 31) Int.MAX_VALUE else (1 shl safeSets) - 1
        val trimmedMask = existing.completedSetsMask and validMask
        if (trimmedMask != existing.completedSetsMask) {
            dao.updateExerciseSetsMask(id = exerciseId, mask = trimmedMask)
        }
    }

    suspend fun setExerciseCompletedSets(exerciseId: Int, completedSetsCount: Int) {
        val existing = dao.getExerciseById(exerciseId) ?: return
        val clamped = completedSetsCount.coerceIn(0, existing.sets)
        val mask = if (clamped == 0) 0 else (1 shl clamped) - 1
        dao.updateExerciseSetsMask(id = exerciseId, mask = mask)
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

    suspend fun updateTrophy(
        id: Int,
        title: String,
        category: TrophyCategory,
        completedAtEpochMs: Long,
        takeawayNotes: String,
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        dao.updateTrophy(
            id = id,
            title = trimmed,
            category = category.storageValue,
            completedAtEpochMs = completedAtEpochMs,
            takeawayNotes = takeawayNotes.trim(),
        )
    }

    suspend fun getAllTrophiesOnce(): List<TrophyEntity> = dao.getAllTrophiesOnce()

    // Wishlist & Promotion Pipelines
    suspend fun addWishlistTag(rawTag: String): String {
        return preferencesStore.addWishlistTag(rawTag)
    }

    suspend fun removeWishlistTag(tag: String) {
        val clean = AcademicFormatters.sanitizeWishlistTag(tag)
        if (clean.isEmpty()) return
        preferencesStore.removeWishlistTag(clean)
        dao.clearWishlistTag(clean)
    }

    suspend fun addWishlistItem(
        title: String,
        tag: String = "",
        notes: String = "",
        linkUrl: String = "",
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val cleanTag = AcademicFormatters.sanitizeWishlistTag(tag)
        val storedTag = if (cleanTag.isNotEmpty()) {
            preferencesStore.addWishlistTag(cleanTag)
        } else {
            ""
        }
        dao.insertWishlistItem(
            WishlistItemEntity(
                title = trimmed,
                category = storedTag,
                notes = notes.trim(),
                linkUrl = linkUrl.trim(),
                createdAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun updateWishlistItem(
        id: Int,
        title: String,
        tag: String,
        notes: String,
        linkUrl: String,
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val cleanTag = AcademicFormatters.sanitizeWishlistTag(tag)
        val storedTag = if (cleanTag.isNotEmpty()) {
            preferencesStore.addWishlistTag(cleanTag)
        } else {
            ""
        }
        dao.updateWishlistItem(
            id = id,
            title = trimmed,
            category = storedTag,
            notes = notes.trim(),
            linkUrl = linkUrl.trim(),
        )
    }

    suspend fun getAllWishlistItemsOnce(): List<WishlistItemEntity> = dao.getAllWishlistItemsOnce()

    suspend fun deleteWishlistItem(id: Int) {
        val item = dao.getWishlistItemById(id) ?: return
        val nowMs = System.currentTimeMillis()
        val cleanTag = AcademicFormatters.sanitizeWishlistTag(item.category)
        val subtitle = if (cleanTag.isNotEmpty()) "Wishlist · $cleanTag" else "Wishlist"
        dao.insertRecycleBinItem(
            RecycleBinEntity(
                itemType = RecycleItemType.WISHLIST_ITEM.storageValue,
                sourceSection = RecycleItemType.WISHLIST_ITEM.section.storageValue,
                title = item.title,
                subtitle = subtitle,
                payloadJson = json.encodeToString(
                    WishlistItemRecyclePayload(
                        title = item.title,
                        category = cleanTag,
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

    suspend fun promoteWishlistItemToTask(itemId: Int): String? {
        val item = dao.getWishlistItemById(itemId) ?: return null
        dao.insertDailyTask(
            DailyTaskEntity(
                title = item.title,
                dueDateKey = WeekdaySchedule.todayDateKey(),
                isCompleted = false,
            ),
        )
        dao.deleteWishlistItemById(itemId)
        return item.title
    }

    suspend fun promoteWishlistItemToCourse(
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

    suspend fun promoteWishlistItemToDeadline(
        itemId: Int,
        dueAtEpochMs: Long,
        alertLeadTimeDays: Int,
    ): String? {
        val item = dao.getWishlistItemById(itemId) ?: return null
        val cleanTag = AcademicFormatters.sanitizeWishlistTag(item.category)
        dao.insertDeadline(
            DeadlineEntity(
                title = item.title,
                category = DeadlineCategory.ASSIGNMENT.storageValue,
                courseCode = cleanTag,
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
                val cleanTag = AcademicFormatters.sanitizeWishlistTag(payload.category)
                val currentTags = preferencesStore.snapshot.first().wishlistTags
                val restoredTag = when {
                    cleanTag.isEmpty() -> ""
                    cleanTag in LEGACY_PREBUILT_WISHLIST_TAGS &&
                        currentTags.none { it.equals(cleanTag, ignoreCase = true) } -> ""
                    else -> preferencesStore.addWishlistTag(cleanTag)
                }
                dao.insertWishlistItem(
                    WishlistItemEntity(
                        title = payload.title,
                        category = restoredTag,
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

    // Unified AI Context Engine & Preferences Note (excludes Recycle Bin)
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
        return combine(
            listOf(
                preferences,
                dailyTasks,
                dao.observeAllWaterLogs(),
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
            @Suppress("UNCHECKED_CAST")
            val waterLogs = values[2] as List<WaterLogEntity>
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
            val waterLog = waterLogs.firstOrNull { it.dateKey == currentDateKey }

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
                    courseCode = AcademicFormatters.sanitizeCourseTag(d.courseCode),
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
                        id = ex.id,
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
                    id = t.id,
                    title = t.title,
                    category = TrophyCategory.fromStorage(t.category),
                    completedDateLabel = AcademicFormatters.formatDueDateShort(t.completedAtEpochMs),
                    takeawayNotes = t.takeawayNotes,
                )
            }

            val wishlistContexts = wishlistList.map { w ->
                AiWishlistContext(
                    id = w.id,
                    title = w.title,
                    tag = AcademicFormatters.sanitizeWishlistTag(w.category),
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
                isWaterTrackerEnabled = prefs.isWaterTrackerEnabled,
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

    suspend fun exportBackupArchive(): BackupArchiveV1 = backupMutex.withLock {
        val nowMs = System.currentTimeMillis()
        dao.purgeExpiredRecycleBinItems(nowMs)
        val prefs = preferencesStore.snapshot.first()
        val exportedCourses = dao.getAllSelfPacedCoursesOnce().map { course ->
            val startedAt = course.activeStudyStartedEpochMs
            val activeDeltaSeconds = if (!course.isGraduated && startedAt != null && nowMs > startedAt) {
                (nowMs - startedAt) / 1000L
            } else {
                0L
            }
            course.toBackup().copy(
                totalLoggedSeconds = course.totalLoggedSeconds + activeDeltaSeconds,
                activeStudyStartedEpochMs = null,
            )
        }
        BackupArchiveV1.create(
            exportedAtEpochMs = nowMs,
            preferences = BackupPreferencesPayload(
                activeSplitId = prefs.activeSplitId,
                isDeadlineBannerCollapsed = prefs.isDeadlineBannerCollapsed,
                isWaterTrackerEnabled = prefs.isWaterTrackerEnabled,
                lastAutoScheduledDateKey = prefs.lastAutoScheduledDateKey,
                wishlistTags = prefs.wishlistTags,
            ),
            dailyTasks = dao.getAllDailyTasksOnce().map { it.toBackup() },
            waterLogs = dao.getAllWaterLogsOnce().map { it.toBackup() },
            deadlines = dao.getAllDeadlinesOnce().map { it.toBackup() },
            selfPacedCourses = exportedCourses,
            workoutSplits = dao.getAllWorkoutSplitsOnce().map { it.toBackup() },
            workoutExercises = dao.getAllWorkoutExercisesOnce().map { it.toBackup() },
            sleepLogs = dao.getAllSleepLogsOnce().map { it.toBackup() },
            trophies = dao.getAllTrophiesOnce().map { it.toBackup() },
            wishlistItems = dao.getAllWishlistItemsOnce().map { it.toBackup() },
            recycleBinItems = dao.getAllRecycleBinItemsOnce().map { it.toBackup() },
        )
    }

    suspend fun importBackupReplaceAll(archive: BackupArchiveV1): Int = backupMutex.withLock {
        val nowMs = System.currentTimeMillis()
        val normalized = BackupCodec.normalizeForImport(archive, nowMs)
        dao.replaceAllTables(
            dailyTasks = normalized.dailyTasks.map { it.toEntity() },
            waterLogs = normalized.waterLogs.map { it.toEntity() },
            deadlines = normalized.deadlines.map { it.toEntity() },
            selfPacedCourses = normalized.selfPacedCourses.map { it.toEntity() },
            workoutSplits = normalized.workoutSplits.map { it.toEntity() },
            workoutExercises = normalized.workoutExercises.map { it.toEntity() },
            sleepLogs = normalized.sleepLogs.map { it.toEntity() },
            trophies = normalized.trophies.map { it.toEntity() },
            wishlistItems = normalized.wishlistItems.map { it.toEntity() },
            recycleBinItems = normalized.recycleBinItems.map { it.toEntity() },
        )
        preferencesStore.restoreNonAiPreferences(
            activeSplitId = normalized.preferences.activeSplitId,
            isDeadlineBannerCollapsed = normalized.preferences.isDeadlineBannerCollapsed,
            isWaterTrackerEnabled = normalized.preferences.isWaterTrackerEnabled,
            lastAutoScheduledDateKey = normalized.preferences.lastAutoScheduledDateKey,
            wishlistTags = normalized.preferences.wishlistTags,
        )
        syncTodayScheduledSplitInternal(forceSelectToday = false)
        defaultsInitialized = true
        normalized.totalRecords
    }

    // Privacy Policy Consent, AI Disclosure Consent & Local Data Deletion
    suspend fun acceptPrivacyPolicy() {
        preferencesStore.acceptPrivacyPolicy()
    }

    suspend fun acceptAiDataDisclosure() {
        preferencesStore.acceptAiDataDisclosure()
    }

    suspend fun clearSavedApiKeys() {
        preferencesStore.clearAllApiKeys()
    }

    suspend fun eraseAllLocalData() = backupMutex.withLock {
        seedMutex.withLock {
            dao.clearAllTables()
            preferencesStore.eraseAllLocalData()
            defaultsInitialized = false
        }
    }
}
