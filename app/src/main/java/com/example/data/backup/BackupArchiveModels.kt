package com.example.data.backup

import com.example.data.local.DailyTaskEntity
import com.example.data.local.DeadlineEntity
import com.example.data.local.PhysiqueEntryEntity
import com.example.data.local.RecycleBinEntity
import com.example.data.local.SelfPacedCourseEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.TrophyEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WishlistItemEntity
import com.example.data.local.WorkoutExerciseEntity
import com.example.data.local.WorkoutSplitEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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
    val formatMarker: String = BACKUP_FORMAT_MARKER,
    val schemaVersion: Int = CURRENT_BACKUP_SCHEMA_VERSION,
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
)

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
        get() = taskCount + deadlineCount + courseCount + splitCount + exerciseCount +
            sleepLogCount + waterLogCount + physiquePhotoCount + trophyCount +
            wishlistCount + recycleBinCount
}

object BackupCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    fun encode(archive: BackupArchiveV1): String {
        return json.encodeToString(archive)
    }

    fun decodeAndValidate(rawJson: String): BackupArchivePreview {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Selected backup file is empty." }
        val archive = runCatching { json.decodeFromString<BackupArchiveV1>(trimmed) }.getOrElse {
            throw IllegalArgumentException("This file is not a valid NextStep backup.")
        }
        require(archive.formatMarker == BACKUP_FORMAT_MARKER) {
            "Unrecognized backup format. Please choose a NextStep backup file."
        }
        require(archive.schemaVersion in 1..CURRENT_BACKUP_SCHEMA_VERSION) {
            "Backup version ${archive.schemaVersion} is newer than this app supports."
        }
        return BackupArchivePreview(
            archive = archive,
            exportedAtEpochMs = archive.exportedAtEpochMs,
            taskCount = archive.dailyTasks.size,
            deadlineCount = archive.deadlines.size,
            courseCount = archive.selfPacedCourses.size,
            splitCount = archive.workoutSplits.size,
            exerciseCount = archive.workoutExercises.size,
            sleepLogCount = archive.sleepLogs.size,
            waterLogCount = archive.waterLogs.size,
            physiquePhotoCount = archive.physiqueEntries.size,
            trophyCount = archive.trophies.size,
            wishlistCount = archive.wishlistItems.size,
            recycleBinCount = archive.recycleBinItems.size,
        )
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
