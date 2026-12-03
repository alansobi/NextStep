package com.example.data.backup

import com.example.data.local.DailyTaskEntity
import com.example.data.local.DeadlineCategory
import com.example.data.local.DeadlineEntity
import com.example.data.local.PhysiqueEntryEntity
import com.example.data.local.RecycleBinEntity
import com.example.data.local.RecycleItemType
import com.example.data.local.SelfPacedCourseEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.TrophyCategory
import com.example.data.local.TrophyEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WishlistCategory
import com.example.data.local.WishlistItemEntity
import com.example.data.local.WorkoutExerciseEntity
import com.example.data.local.WorkoutSplitEntity
import com.example.util.WeekdaySchedule
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream

const val BACKUP_FORMAT_MARKER = "nextstep_local_backup"
const val CURRENT_BACKUP_SCHEMA_VERSION = 1

@Serializable
data class BackupPreferencesPayload(
    val vaultPin: String = "1234",
    val activeSplitId: Int = -1,
    val isDeadlineBannerCollapsed: Boolean = true,
    val lastAutoScheduledDateKey: String = "",
)

@Serializable
data class BackupDailyTask(
    val id: Int,
    val title: String,
    val dueDateKey: String,
    val isCompleted: Boolean,
    val completedAtEpochMs: Long? = null,
    val createdAtEpochMs: Long,
)

@Serializable
data class BackupWaterLog(
    val dateKey: String,
    val checkedMask: Int,
    val updatedAtEpochMs: Long,
)

@Serializable
data class BackupDeadline(
    val id: Int,
    val title: String,
    val category: String,
    val courseCode: String,
    val dueAtEpochMs: Long,
    val alertLeadTimeDays: Int,
    val isCompleted: Boolean,
    val completedAtEpochMs: Long? = null,
)

@Serializable
data class BackupSelfPacedCourse(
    val id: Int,
    val title: String,
    val source: String,
    val totalModules: Int,
    val completedModules: Int,
    val totalLoggedSeconds: Long,
    val activeStudyStartedEpochMs: Long? = null,
    val isGraduated: Boolean,
    val graduatedAtEpochMs: Long? = null,
)

@Serializable
data class BackupWorkoutSplit(
    val id: Int,
    val name: String,
    val sortOrder: Int,
    val assignedDaysMask: Int = 0,
)

@Serializable
data class BackupWorkoutExercise(
    val id: Int,
    val splitId: Int,
    val name: String,
    val sets: Int,
    val reps: Int,
    val targetWeight: String,
    val completedSetsMask: Int,
    val sortOrder: Int,
)

@Serializable
data class BackupSleepLog(
    val dateKey: String,
    val hours: Float,
    val loggedAtEpochMs: Long,
)

@Serializable
data class BackupPhysiqueEntry(
    val id: Int,
    val dateEpochMs: Long,
    val weightKg: Float,
    val notes: String,
    val photoDataUrl: String,
)

@Serializable
data class BackupTrophy(
    val id: Int,
    val title: String,
    val category: String,
    val completedAtEpochMs: Long,
    val takeawayNotes: String,
    val sourceRef: String? = null,
)

@Serializable
data class BackupWishlistItem(
    val id: Int,
    val title: String,
    val category: String,
    val notes: String,
    val linkUrl: String = "",
    val createdAtEpochMs: Long,
)

@Serializable
data class BackupRecycleBinItem(
    val id: Int,
    val itemType: String,
    val sourceSection: String,
    val title: String,
    val subtitle: String,
    val payloadJson: String,
    val deletedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
)

@Serializable
data class BackupArchiveV1(
    val formatMarker: String,
    val schemaVersion: Int,
    val appName: String = "NextStep",
    val exportedAtEpochMs: Long = 0L,
    val preferences: BackupPreferencesPayload = BackupPreferencesPayload(),
    val dailyTasks: List<BackupDailyTask> = emptyList(),
    val waterLogs: List<BackupWaterLog> = emptyList(),
    val deadlines: List<BackupDeadline> = emptyList(),
    val selfPacedCourses: List<BackupSelfPacedCourse> = emptyList(),
    val workoutSplits: List<BackupWorkoutSplit> = emptyList(),
    val workoutExercises: List<BackupWorkoutExercise> = emptyList(),
    val sleepLogs: List<BackupSleepLog> = emptyList(),
    val physiqueEntries: List<BackupPhysiqueEntry> = emptyList(),
    val trophies: List<BackupTrophy> = emptyList(),
    val wishlistItems: List<BackupWishlistItem> = emptyList(),
    val recycleBinItems: List<BackupRecycleBinItem> = emptyList(),
) {
    val totalRecords: Int
        get() = dailyTasks.size +
            waterLogs.size +
            deadlines.size +
            selfPacedCourses.size +
            workoutSplits.size +
            workoutExercises.size +
            sleepLogs.size +
            physiqueEntries.size +
            trophies.size +
            wishlistItems.size +
            recycleBinItems.size

    companion object {
        fun create(
            exportedAtEpochMs: Long = System.currentTimeMillis(),
            preferences: BackupPreferencesPayload = BackupPreferencesPayload(),
            dailyTasks: List<BackupDailyTask> = emptyList(),
            waterLogs: List<BackupWaterLog> = emptyList(),
            deadlines: List<BackupDeadline> = emptyList(),
            selfPacedCourses: List<BackupSelfPacedCourse> = emptyList(),
            workoutSplits: List<BackupWorkoutSplit> = emptyList(),
            workoutExercises: List<BackupWorkoutExercise> = emptyList(),
            sleepLogs: List<BackupSleepLog> = emptyList(),
            physiqueEntries: List<BackupPhysiqueEntry> = emptyList(),
            trophies: List<BackupTrophy> = emptyList(),
            wishlistItems: List<BackupWishlistItem> = emptyList(),
            recycleBinItems: List<BackupRecycleBinItem> = emptyList(),
        ): BackupArchiveV1 = BackupArchiveV1(
            formatMarker = BACKUP_FORMAT_MARKER,
            schemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
            appName = "NextStep",
            exportedAtEpochMs = exportedAtEpochMs,
            preferences = preferences,
            dailyTasks = dailyTasks,
            waterLogs = waterLogs,
            deadlines = deadlines,
            selfPacedCourses = selfPacedCourses,
            workoutSplits = workoutSplits,
            workoutExercises = workoutExercises,
            sleepLogs = sleepLogs,
            physiqueEntries = physiqueEntries,
            trophies = trophies,
            wishlistItems = wishlistItems,
            recycleBinItems = recycleBinItems,
        )
    }
}

data class BackupArchivePreview(
    val archive: BackupArchiveV1,
    val exportedAtEpochMs: Long,
    val taskCount: Int,
    val deadlineCount: Int,
    val courseCount: Int,
    val splitCount: Int,
    val exerciseCount: Int,
    val sleepLogCount: Int,
    val waterLogCount: Int,
    val physiquePhotoCount: Int,
    val trophyCount: Int,
    val wishlistCount: Int,
    val recycleBinCount: Int,
) {
    val totalRecords: Int
        get() = archive.totalRecords
}

@OptIn(ExperimentalSerializationApi::class)
object BackupCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    fun encode(archive: BackupArchiveV1): String {
        return json.encodeToString(archive)
    }

    fun encodeToStream(archive: BackupArchiveV1, outputStream: OutputStream) {
        json.encodeToStream(archive, outputStream)
    }

    fun decodeAndValidate(
        rawJson: String,
        nowMs: Long = System.currentTimeMillis(),
    ): BackupArchivePreview {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        require(trimmed.isNotEmpty()) { "Selected backup file is empty." }
        val rawArchive = runCatching { json.decodeFromString<BackupArchiveV1>(trimmed) }.getOrElse {
            throw IllegalArgumentException("This file is not a valid NextStep backup.")
        }
        return validateAndBuildPreview(rawArchive, nowMs)
    }

    fun decodeAndValidateFromStream(
        inputStream: InputStream,
        nowMs: Long = System.currentTimeMillis(),
    ): BackupArchivePreview {
        val buffered = if (inputStream is java.io.BufferedInputStream) {
            inputStream
        } else {
            java.io.BufferedInputStream(inputStream)
        }
        buffered.mark(4)
        val b1 = buffered.read()
        val b2 = buffered.read()
        val b3 = buffered.read()
        if (b1 != 0xEF || b2 != 0xBB || b3 != 0xBF) {
            buffered.reset()
        }
        val rawArchive = runCatching { json.decodeFromStream<BackupArchiveV1>(buffered) }.getOrElse {
            throw IllegalArgumentException("This file is not a valid NextStep backup.")
        }
        return validateAndBuildPreview(rawArchive, nowMs)
    }

    private fun validateAndBuildPreview(
        rawArchive: BackupArchiveV1,
        nowMs: Long,
    ): BackupArchivePreview {
        require(rawArchive.formatMarker == BACKUP_FORMAT_MARKER) {
            "Unrecognized backup format. Please choose a NextStep backup file."
        }
        require(rawArchive.schemaVersion in 1..CURRENT_BACKUP_SCHEMA_VERSION) {
            "Backup version ${rawArchive.schemaVersion} is newer than this app supports."
        }
        val normalized = normalizeForImport(rawArchive, nowMs)
        return BackupArchivePreview(
            archive = normalized,
            exportedAtEpochMs = normalized.exportedAtEpochMs,
            taskCount = normalized.dailyTasks.size,
            deadlineCount = normalized.deadlines.size,
            courseCount = normalized.selfPacedCourses.size,
            splitCount = normalized.workoutSplits.size,
            exerciseCount = normalized.workoutExercises.size,
            sleepLogCount = normalized.sleepLogs.size,
            waterLogCount = normalized.waterLogs.size,
            physiquePhotoCount = normalized.physiqueEntries.size,
            trophyCount = normalized.trophies.size,
            wishlistCount = normalized.wishlistItems.size,
            recycleBinCount = normalized.recycleBinItems.size,
        )
    }

    fun normalizeForImport(
        raw: BackupArchiveV1,
        nowMs: Long = System.currentTimeMillis(),
    ): BackupArchiveV1 {
        val fallbackDateKey = WeekdaySchedule.todayDateKey(nowMs)

        val cleanTasks = reassignUniquePositiveIds(
            items = raw.dailyTasks.mapNotNull { task ->
                val title = task.title.trim()
                if (title.isEmpty()) return@mapNotNull null
                task.copy(
                    title = title,
                    dueDateKey = task.dueDateKey.trim().ifEmpty { fallbackDateKey },
                    createdAtEpochMs = task.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
                )
            },
            getId = { it.id },
            setId = { item, id -> item.copy(id = id) },
        )

        val cleanWaterLogs = raw.waterLogs
            .mapNotNull { log ->
                val key = log.dateKey.trim()
                if (key.isEmpty()) return@mapNotNull null
                log.copy(
                    dateKey = key,
                    checkedMask = log.checkedMask and 0b111111,
                    updatedAtEpochMs = log.updatedAtEpochMs.takeIf { it > 0L } ?: nowMs,
                )
            }
            .sortedByDescending { it.updatedAtEpochMs }
            .distinctBy { it.dateKey }
            .sortedBy { it.dateKey }

        val cleanDeadlines = reassignUniquePositiveIds(
            items = raw.deadlines.mapNotNull { deadline ->
                val title = deadline.title.trim()
                if (title.isEmpty()) return@mapNotNull null
                deadline.copy(
                    title = title,
                    category = DeadlineCategory.fromStorage(deadline.category).storageValue,
                    courseCode = deadline.courseCode.trim(),
                    alertLeadTimeDays = deadline.alertLeadTimeDays.coerceIn(1, 30),
                )
            },
            getId = { it.id },
            setId = { item, id -> item.copy(id = id) },
        )

        val cleanCourses = reassignUniquePositiveIds(
            items = raw.selfPacedCourses.mapNotNull { course ->
                val title = course.title.trim()
                if (title.isEmpty()) return@mapNotNull null
                val safeTotal = course.totalModules.coerceIn(1, 999)
                val safeCompleted = course.completedModules.coerceIn(0, safeTotal)
                val startedAt = course.activeStudyStartedEpochMs
                val refEndMs = raw.exportedAtEpochMs.takeIf { it > 0L } ?: nowMs
                val activeDeltaSeconds = if (!course.isGraduated && startedAt != null && refEndMs > startedAt) {
                    (refEndMs - startedAt) / 1000L
                } else {
                    0L
                }
                course.copy(
                    title = title,
                    source = course.source.trim().ifEmpty { "YouTube" },
                    totalModules = safeTotal,
                    completedModules = safeCompleted,
                    totalLoggedSeconds = (course.totalLoggedSeconds.coerceAtLeast(0L) + activeDeltaSeconds),
                    activeStudyStartedEpochMs = null,
                )
            },
            getId = { it.id },
            setId = { item, id -> item.copy(id = id) },
        )

        val rawValidSplits = raw.workoutSplits.mapNotNull { split ->
            val name = split.name.trim()
            if (name.isEmpty()) return@mapNotNull null
            split.copy(
                name = name,
                assignedDaysMask = split.assignedDaysMask and WeekdaySchedule.ALL_DAYS_MASK,
            )
        }
        val splitIdRemap = LinkedHashMap<Int, Int>(rawValidSplits.size)
        val usedSplitIds = HashSet<Int>(rawValidSplits.size)
        var nextSplitId = (rawValidSplits.maxOfOrNull { it.id } ?: 0).coerceAtLeast(0) + 1
        val cleanSplits = rawValidSplits.map { split ->
            val assignedId = if (split.id > 0 && usedSplitIds.add(split.id)) {
                split.id
            } else {
                while (!usedSplitIds.add(nextSplitId)) {
                    nextSplitId++
                }
                nextSplitId++
            }
            if (split.id > 0 && !splitIdRemap.containsKey(split.id)) {
                splitIdRemap[split.id] = assignedId
            }
            split.copy(id = assignedId)
        }
        val validSplitIdSet = cleanSplits.map { it.id }.toSet()

        val cleanExercises = reassignUniquePositiveIds(
            items = raw.workoutExercises.mapNotNull { exercise ->
                val name = exercise.name.trim()
                if (name.isEmpty()) return@mapNotNull null
                val mappedSplitId = splitIdRemap[exercise.splitId] ?: exercise.splitId
                if (mappedSplitId !in validSplitIdSet) return@mapNotNull null
                val safeSets = exercise.sets.coerceIn(1, 12)
                val validMask = (1 shl safeSets) - 1
                exercise.copy(
                    splitId = mappedSplitId,
                    name = name,
                    sets = safeSets,
                    reps = exercise.reps.coerceIn(1, 100),
                    targetWeight = exercise.targetWeight.trim().ifEmpty { "BW" },
                    completedSetsMask = exercise.completedSetsMask and validMask,
                )
            },
            getId = { it.id },
            setId = { item, id -> item.copy(id = id) },
        )

        val cleanSleepLogs = raw.sleepLogs
            .mapNotNull { log ->
                val key = log.dateKey.trim()
                if (key.isEmpty()) return@mapNotNull null
                val safeHours = if (log.hours.isFinite()) log.hours.coerceIn(0f, 16f) else 0f
                log.copy(
                    dateKey = key,
                    hours = safeHours,
                    loggedAtEpochMs = log.loggedAtEpochMs.takeIf { it > 0L } ?: nowMs,
                )
            }
            .sortedByDescending { it.loggedAtEpochMs }
            .distinctBy { it.dateKey }
            .sortedBy { it.dateKey }

        val cleanPhysiqueEntries = reassignUniquePositiveIds(
            items = raw.physiqueEntries.mapNotNull { entry ->
                val photo = entry.photoDataUrl.trim()
                if (photo.isEmpty()) return@mapNotNull null
                val safeWeight = if (entry.weightKg.isFinite()) entry.weightKg.coerceIn(20f, 350f) else 70f
                entry.copy(
                    weightKg = safeWeight,
                    notes = entry.notes.trim(),
                    photoDataUrl = photo,
                )
            },
            getId = { it.id },
            setId = { item, id -> item.copy(id = id) },
        )

        val cleanTrophies = reassignUniquePositiveIds(
            items = raw.trophies.mapNotNull { trophy ->
                val title = trophy.title.trim()
                if (title.isEmpty()) return@mapNotNull null
                trophy.copy(
                    title = title,
                    category = TrophyCategory.fromStorage(trophy.category).storageValue,
                    takeawayNotes = trophy.takeawayNotes.trim(),
                    sourceRef = trophy.sourceRef?.trim()?.takeIf { it.isNotEmpty() },
                )
            },
            getId = { it.id },
            setId = { item, id -> item.copy(id = id) },
        )

        val cleanWishlistItems = reassignUniquePositiveIds(
            items = raw.wishlistItems.mapNotNull { item ->
                val title = item.title.trim()
                if (title.isEmpty()) return@mapNotNull null
                item.copy(
                    title = title,
                    category = WishlistCategory.fromStorage(item.category).storageValue,
                    notes = item.notes.trim(),
                    linkUrl = item.linkUrl.trim(),
                    createdAtEpochMs = item.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
                )
            },
            getId = { it.id },
            setId = { item, id -> item.copy(id = id) },
        )

        val cleanRecycleBin = reassignUniquePositiveIds(
            items = raw.recycleBinItems.mapNotNull { bin ->
                val title = bin.title.trim()
                if (title.isEmpty() || bin.payloadJson.isBlank()) return@mapNotNull null
                if (bin.expiresAtEpochMs <= nowMs) return@mapNotNull null
                val resolvedType = RecycleItemType.fromStorage(bin.itemType)
                bin.copy(
                    itemType = resolvedType.storageValue,
                    sourceSection = resolvedType.section.storageValue,
                    title = title,
                    subtitle = bin.subtitle.trim(),
                )
            },
            getId = { it.id },
            setId = { item, id -> item.copy(id = id) },
        )

        val safePin = raw.preferences.vaultPin.trim().let { pin ->
            if (pin.length == 4 && pin.all { it.isDigit() }) pin else "1234"
        }
        val remappedActiveSplit = splitIdRemap[raw.preferences.activeSplitId] ?: raw.preferences.activeSplitId
        val safeActiveSplitId = when {
            cleanSplits.isEmpty() -> -1
            remappedActiveSplit in validSplitIdSet -> remappedActiveSplit
            else -> cleanSplits.first().id
        }

        return BackupArchiveV1(
            formatMarker = BACKUP_FORMAT_MARKER,
            schemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
            appName = "NextStep",
            exportedAtEpochMs = raw.exportedAtEpochMs,
            preferences = BackupPreferencesPayload(
                vaultPin = safePin,
                activeSplitId = safeActiveSplitId,
                isDeadlineBannerCollapsed = raw.preferences.isDeadlineBannerCollapsed,
                lastAutoScheduledDateKey = raw.preferences.lastAutoScheduledDateKey.trim(),
            ),
            dailyTasks = cleanTasks,
            waterLogs = cleanWaterLogs,
            deadlines = cleanDeadlines,
            selfPacedCourses = cleanCourses,
            workoutSplits = cleanSplits,
            workoutExercises = cleanExercises,
            sleepLogs = cleanSleepLogs,
            physiqueEntries = cleanPhysiqueEntries,
            trophies = cleanTrophies,
            wishlistItems = cleanWishlistItems,
            recycleBinItems = cleanRecycleBin,
        )
    }

    private inline fun <T> reassignUniquePositiveIds(
        items: List<T>,
        getId: (T) -> Int,
        setId: (T, Int) -> T,
    ): List<T> {
        if (items.isEmpty()) return emptyList()
        val seen = HashSet<Int>(items.size)
        var nextId = (items.maxOfOrNull { getId(it) } ?: 0).coerceAtLeast(0) + 1
        return items.map { item ->
            val currentId = getId(item)
            if (currentId > 0 && seen.add(currentId)) {
                item
            } else {
                while (!seen.add(nextId)) {
                    nextId++
                }
                setId(item, nextId++)
            }
        }
    }
}

fun DailyTaskEntity.toBackup() = BackupDailyTask(
    id = id,
    title = title,
    dueDateKey = dueDateKey,
    isCompleted = isCompleted,
    completedAtEpochMs = completedAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
)

fun BackupDailyTask.toEntity() = DailyTaskEntity(
    id = id,
    title = title,
    dueDateKey = dueDateKey,
    isCompleted = isCompleted,
    completedAtEpochMs = completedAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
)

fun WaterLogEntity.toBackup() = BackupWaterLog(
    dateKey = dateKey,
    checkedMask = checkedMask,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun BackupWaterLog.toEntity() = WaterLogEntity(
    dateKey = dateKey,
    checkedMask = checkedMask,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun DeadlineEntity.toBackup() = BackupDeadline(
    id = id,
    title = title,
    category = category,
    courseCode = courseCode,
    dueAtEpochMs = dueAtEpochMs,
    alertLeadTimeDays = alertLeadTimeDays,
    isCompleted = isCompleted,
    completedAtEpochMs = completedAtEpochMs,
)

fun BackupDeadline.toEntity() = DeadlineEntity(
    id = id,
    title = title,
    category = category,
    courseCode = courseCode,
    dueAtEpochMs = dueAtEpochMs,
    alertLeadTimeDays = alertLeadTimeDays,
    isCompleted = isCompleted,
    completedAtEpochMs = completedAtEpochMs,
)

fun SelfPacedCourseEntity.toBackup() = BackupSelfPacedCourse(
    id = id,
    title = title,
    source = source,
    totalModules = totalModules,
    completedModules = completedModules,
    totalLoggedSeconds = totalLoggedSeconds,
    activeStudyStartedEpochMs = activeStudyStartedEpochMs,
    isGraduated = isGraduated,
    graduatedAtEpochMs = graduatedAtEpochMs,
)

fun BackupSelfPacedCourse.toEntity() = SelfPacedCourseEntity(
    id = id,
    title = title,
    source = source,
    totalModules = totalModules,
    completedModules = completedModules,
    totalLoggedSeconds = totalLoggedSeconds,
    activeStudyStartedEpochMs = activeStudyStartedEpochMs,
    isGraduated = isGraduated,
    graduatedAtEpochMs = graduatedAtEpochMs,
)

fun WorkoutSplitEntity.toBackup() = BackupWorkoutSplit(
    id = id,
    name = name,
    sortOrder = sortOrder,
    assignedDaysMask = assignedDaysMask,
)

fun BackupWorkoutSplit.toEntity() = WorkoutSplitEntity(
    id = id,
    name = name,
    sortOrder = sortOrder,
    assignedDaysMask = assignedDaysMask,
)

fun WorkoutExerciseEntity.toBackup() = BackupWorkoutExercise(
    id = id,
    splitId = splitId,
    name = name,
    sets = sets,
    reps = reps,
    targetWeight = targetWeight,
    completedSetsMask = completedSetsMask,
    sortOrder = sortOrder,
)

fun BackupWorkoutExercise.toEntity() = WorkoutExerciseEntity(
    id = id,
    splitId = splitId,
    name = name,
    sets = sets,
    reps = reps,
    targetWeight = targetWeight,
    completedSetsMask = completedSetsMask,
    sortOrder = sortOrder,
)

fun SleepLogEntity.toBackup() = BackupSleepLog(
    dateKey = dateKey,
    hours = hours,
    loggedAtEpochMs = loggedAtEpochMs,
)

fun BackupSleepLog.toEntity() = SleepLogEntity(
    dateKey = dateKey,
    hours = hours,
    loggedAtEpochMs = loggedAtEpochMs,
)

fun PhysiqueEntryEntity.toBackup() = BackupPhysiqueEntry(
    id = id,
    dateEpochMs = dateEpochMs,
    weightKg = weightKg,
    notes = notes,
    photoDataUrl = photoDataUrl,
)

fun BackupPhysiqueEntry.toEntity() = PhysiqueEntryEntity(
    id = id,
    dateEpochMs = dateEpochMs,
    weightKg = weightKg,
    notes = notes,
    photoDataUrl = photoDataUrl,
)

fun TrophyEntity.toBackup() = BackupTrophy(
    id = id,
    title = title,
    category = category,
    completedAtEpochMs = completedAtEpochMs,
    takeawayNotes = takeawayNotes,
    sourceRef = sourceRef,
)

fun BackupTrophy.toEntity() = TrophyEntity(
    id = id,
    title = title,
    category = category,
    completedAtEpochMs = completedAtEpochMs,
    takeawayNotes = takeawayNotes,
    sourceRef = sourceRef,
)

fun WishlistItemEntity.toBackup() = BackupWishlistItem(
    id = id,
    title = title,
    category = category,
    notes = notes,
    linkUrl = linkUrl,
    createdAtEpochMs = createdAtEpochMs,
)

fun BackupWishlistItem.toEntity() = WishlistItemEntity(
    id = id,
    title = title,
    category = category,
    notes = notes,
    linkUrl = linkUrl,
    createdAtEpochMs = createdAtEpochMs,
)

fun RecycleBinEntity.toBackup() = BackupRecycleBinItem(
    id = id,
    itemType = itemType,
    sourceSection = sourceSection,
    title = title,
    subtitle = subtitle,
    payloadJson = payloadJson,
    deletedAtEpochMs = deletedAtEpochMs,
    expiresAtEpochMs = expiresAtEpochMs,
)

fun BackupRecycleBinItem.toEntity() = RecycleBinEntity(
    id = id,
    itemType = itemType,
    sourceSection = sourceSection,
    title = title,
    subtitle = subtitle,
    payloadJson = payloadJson,
    deletedAtEpochMs = deletedAtEpochMs,
    expiresAtEpochMs = expiresAtEpochMs,
)
