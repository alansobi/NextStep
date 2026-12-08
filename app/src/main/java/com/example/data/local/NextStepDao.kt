package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NextStepDao {
    // Daily Tasks
    @Query("SELECT * FROM daily_tasks ORDER BY isCompleted ASC, dueDateKey ASC, id ASC")
    fun observeDailyTasks(): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks ORDER BY id ASC")
    suspend fun getAllDailyTasksOnce(): List<DailyTaskEntity>

    @Query("SELECT * FROM daily_tasks WHERE id = :id LIMIT 1")
    suspend fun getDailyTaskById(id: Int): DailyTaskEntity?

    @Query("SELECT COUNT(*) FROM daily_tasks")
    suspend fun getDailyTaskCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyTasks(tasks: List<DailyTaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyTask(task: DailyTaskEntity)

    @Query("UPDATE daily_tasks SET isCompleted = :isCompleted, completedAtEpochMs = :completedAtEpochMs WHERE id = :id")
    suspend fun updateDailyTaskCompletion(id: Int, isCompleted: Boolean, completedAtEpochMs: Long?)

    @Query("UPDATE daily_tasks SET title = :title, dueDateKey = :dueDateKey WHERE id = :id")
    suspend fun updateDailyTask(id: Int, title: String, dueDateKey: String)

    @Query("DELETE FROM daily_tasks WHERE id = :id")
    suspend fun deleteDailyTaskById(id: Int)

    // Water Hydration Logs
    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey LIMIT 1")
    fun observeWaterLog(dateKey: String): Flow<WaterLogEntity?>

    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getWaterLog(dateKey: String): WaterLogEntity?

    @Query("SELECT * FROM water_logs ORDER BY dateKey ASC")
    fun observeAllWaterLogs(): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY dateKey ASC")
    suspend fun getAllWaterLogsOnce(): List<WaterLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterLog(log: WaterLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLogs(logs: List<WaterLogEntity>)

    // Strict Deadlines
    @Query("SELECT * FROM deadlines WHERE isCompleted = 0 ORDER BY dueAtEpochMs ASC")
    fun observeActiveDeadlines(): Flow<List<DeadlineEntity>>

    @Query("SELECT * FROM deadlines ORDER BY isCompleted ASC, dueAtEpochMs ASC")
    fun observeAllDeadlines(): Flow<List<DeadlineEntity>>

    @Query("SELECT COUNT(*) FROM deadlines")
    suspend fun getDeadlineCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeadlines(deadlines: List<DeadlineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeadline(deadline: DeadlineEntity)

    @Query("SELECT * FROM deadlines ORDER BY id ASC")
    suspend fun getAllDeadlinesOnce(): List<DeadlineEntity>

    @Query("SELECT * FROM deadlines WHERE id = :id LIMIT 1")
    suspend fun getDeadlineById(id: Int): DeadlineEntity?

    @Query("UPDATE deadlines SET isCompleted = :isCompleted, completedAtEpochMs = :completedAtEpochMs WHERE id = :id")
    suspend fun setDeadlineCompleted(id: Int, isCompleted: Boolean, completedAtEpochMs: Long?)

    @Query(
        "UPDATE deadlines SET title = :title, category = :category, courseCode = :courseCode, " +
            "dueAtEpochMs = :dueAtEpochMs, alertLeadTimeDays = :alertLeadTimeDays WHERE id = :id",
    )
    suspend fun updateDeadline(
        id: Int,
        title: String,
        category: String,
        courseCode: String,
        dueAtEpochMs: Long,
        alertLeadTimeDays: Int,
    )

    @Query("DELETE FROM deadlines WHERE id = :id")
    suspend fun deleteDeadlineById(id: Int)

    // Self-Paced Velocity Courses
    @Query("SELECT * FROM self_paced_courses WHERE isGraduated = 0 ORDER BY id ASC")
    fun observeActiveSelfPacedCourses(): Flow<List<SelfPacedCourseEntity>>

    @Query("SELECT * FROM self_paced_courses WHERE activeStudyStartedEpochMs IS NOT NULL")
    suspend fun getRunningStudyCourses(): List<SelfPacedCourseEntity>

    @Query("SELECT * FROM self_paced_courses WHERE id = :id LIMIT 1")
    suspend fun getSelfPacedCourseById(id: Int): SelfPacedCourseEntity?

    @Query("SELECT * FROM self_paced_courses ORDER BY id ASC")
    suspend fun getAllSelfPacedCoursesOnce(): List<SelfPacedCourseEntity>

    @Query("SELECT COUNT(*) FROM self_paced_courses")
    suspend fun getSelfPacedCourseCount(): Int

    @Query("DELETE FROM self_paced_courses WHERE id = :id")
    suspend fun deleteSelfPacedCourseById(id: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSelfPacedCourse(course: SelfPacedCourseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSelfPacedCourses(courses: List<SelfPacedCourseEntity>)

    @Query("UPDATE self_paced_courses SET completedModules = :completedModules WHERE id = :id")
    suspend fun updateCourseModules(id: Int, completedModules: Int)

    @Query(
        "UPDATE self_paced_courses SET title = :title, source = :source, " +
            "totalModules = :totalModules, completedModules = :completedModules WHERE id = :id",
    )
    suspend fun updateSelfPacedCourse(
        id: Int,
        title: String,
        source: String,
        totalModules: Int,
        completedModules: Int,
    )

    @Query(
        "UPDATE self_paced_courses SET title = :title, source = :source, " +
            "totalModules = :totalModules, completedModules = :completedModules, " +
            "totalLoggedSeconds = :totalLoggedSeconds, activeStudyStartedEpochMs = NULL WHERE id = :id",
    )
    suspend fun updateSelfPacedCourseWithHours(
        id: Int,
        title: String,
        source: String,
        totalModules: Int,
        completedModules: Int,
        totalLoggedSeconds: Long,
    )

    @Query(
        "UPDATE self_paced_courses " +
            "SET totalLoggedSeconds = :totalLoggedSeconds, activeStudyStartedEpochMs = :activeStartedMs " +
            "WHERE id = :id",
    )
    suspend fun updateCourseStudyTimer(
        id: Int,
        totalLoggedSeconds: Long,
        activeStartedMs: Long?,
    )

    @Query(
        "UPDATE self_paced_courses " +
            "SET isGraduated = 1, graduatedAtEpochMs = :graduatedAtEpochMs, " +
            "totalLoggedSeconds = :totalLoggedSeconds, activeStudyStartedEpochMs = NULL " +
            "WHERE id = :id",
    )
    suspend fun graduateCourse(
        id: Int,
        graduatedAtEpochMs: Long,
        totalLoggedSeconds: Long,
    )

    // Workout Splits & Exercises
    @Query("SELECT * FROM workout_splits ORDER BY sortOrder ASC, id ASC")
    fun observeWorkoutSplits(): Flow<List<WorkoutSplitEntity>>

    @Query("SELECT * FROM workout_exercises ORDER BY sortOrder ASC, id ASC")
    fun observeWorkoutExercises(): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT COUNT(*) FROM workout_splits")
    suspend fun getWorkoutSplitCount(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM workout_splits")
    suspend fun getMaxSplitSortOrder(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM workout_exercises WHERE splitId = :splitId")
    suspend fun getMaxExerciseSortOrder(splitId: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSplit(split: WorkoutSplitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSplits(splits: List<WorkoutSplitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutExercises(exercises: List<WorkoutExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutExercise(exercise: WorkoutExerciseEntity)

    @Query("SELECT * FROM workout_exercises WHERE id = :id LIMIT 1")
    suspend fun getExerciseById(id: Int): WorkoutExerciseEntity?

    @Query("UPDATE workout_exercises SET completedSetsMask = :mask WHERE id = :id")
    suspend fun updateExerciseSetsMask(id: Int, mask: Int)

    @Query("UPDATE workout_exercises SET completedSetsMask = 0 WHERE splitId = :splitId")
    suspend fun resetSplitSets(splitId: Int)

    @Query("SELECT * FROM workout_splits ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllWorkoutSplitsOnce(): List<WorkoutSplitEntity>

    @Query("SELECT * FROM workout_exercises ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllWorkoutExercisesOnce(): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_splits WHERE id = :id LIMIT 1")
    suspend fun getWorkoutSplitById(id: Int): WorkoutSplitEntity?

    @Query("UPDATE workout_splits SET assignedDaysMask = :assignedDaysMask WHERE id = :id")
    suspend fun updateSplitAssignedDays(id: Int, assignedDaysMask: Int)

    @Query("UPDATE workout_splits SET name = :name WHERE id = :id")
    suspend fun updateWorkoutSplitName(id: Int, name: String)

    @Query("DELETE FROM workout_splits WHERE id = :id")
    suspend fun deleteWorkoutSplitById(id: Int)

    @Query("UPDATE workout_exercises SET splitId = :newSplitId WHERE id = :exerciseId")
    suspend fun reassignExerciseSplit(exerciseId: Int, newSplitId: Int)

    @Query(
        "UPDATE workout_exercises SET name = :name, sets = :sets, reps = :reps, targetWeight = :targetWeight WHERE id = :id",
    )
    suspend fun updateWorkoutExercise(
        id: Int,
        name: String,
        sets: Int,
        reps: Int,
        targetWeight: String,
    )

    @Query("DELETE FROM workout_exercises WHERE id = :id")
    suspend fun deleteExerciseById(id: Int)

    // Sleep Telemetry
    @Query("SELECT * FROM sleep_logs ORDER BY dateKey ASC")
    fun observeSleepLogs(): Flow<List<SleepLogEntity>>

    @Query("SELECT * FROM sleep_logs ORDER BY dateKey ASC")
    suspend fun getAllSleepLogsOnce(): List<SleepLogEntity>

    @Query("SELECT COUNT(*) FROM sleep_logs")
    suspend fun getSleepLogCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSleepLog(log: SleepLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleepLogs(logs: List<SleepLogEntity>)

    @Query("DELETE FROM sleep_logs WHERE dateKey = :dateKey")
    suspend fun deleteSleepLogByDateKey(dateKey: String)

    // Trophy Room
    @Query("SELECT * FROM trophies ORDER BY completedAtEpochMs DESC, id DESC")
    fun observeTrophies(): Flow<List<TrophyEntity>>

    @Query("SELECT * FROM trophies ORDER BY id ASC")
    suspend fun getAllTrophiesOnce(): List<TrophyEntity>

    @Query("SELECT COUNT(*) FROM trophies")
    suspend fun getTrophyCount(): Int

    @Query("SELECT * FROM trophies WHERE sourceRef = :sourceRef LIMIT 1")
    suspend fun getTrophyBySourceRef(sourceRef: String): TrophyEntity?

    @Query("SELECT * FROM trophies WHERE id = :id LIMIT 1")
    suspend fun getTrophyById(id: Int): TrophyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrophy(trophy: TrophyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrophies(trophies: List<TrophyEntity>)

    @Query(
        "UPDATE trophies SET title = :title, category = :category, " +
            "completedAtEpochMs = :completedAtEpochMs, takeawayNotes = :takeawayNotes WHERE id = :id",
    )
    suspend fun updateTrophy(
        id: Int,
        title: String,
        category: String,
        completedAtEpochMs: Long,
        takeawayNotes: String,
    )

    @Query("DELETE FROM trophies WHERE id = :id")
    suspend fun deleteTrophyById(id: Int)

    // Backlog Wishlist
    @Query("SELECT * FROM wishlist_items ORDER BY createdAtEpochMs DESC, id DESC")
    fun observeWishlistItems(): Flow<List<WishlistItemEntity>>

    @Query("SELECT * FROM wishlist_items ORDER BY id ASC")
    suspend fun getAllWishlistItemsOnce(): List<WishlistItemEntity>

    @Query("SELECT COUNT(*) FROM wishlist_items")
    suspend fun getWishlistCount(): Int

    @Query("SELECT * FROM wishlist_items WHERE id = :id LIMIT 1")
    suspend fun getWishlistItemById(id: Int): WishlistItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItem(item: WishlistItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItems(items: List<WishlistItemEntity>)

    @Query(
        "UPDATE wishlist_items SET title = :title, category = :category, notes = :notes, linkUrl = :linkUrl WHERE id = :id",
    )
    suspend fun updateWishlistItem(
        id: Int,
        title: String,
        category: String,
        notes: String,
        linkUrl: String,
    )

    @Query("DELETE FROM wishlist_items WHERE id = :id")
    suspend fun deleteWishlistItemById(id: Int)

    @Query("UPDATE wishlist_items SET category = '' WHERE LOWER(category) = LOWER(:tag)")
    suspend fun clearWishlistTag(tag: String)

    // Recycle Bin (7-day recoverable archive)
    @Query("SELECT * FROM recycle_bin_items ORDER BY deletedAtEpochMs DESC, id DESC")
    fun observeRecycleBinItems(): Flow<List<RecycleBinEntity>>

    @Query("SELECT * FROM recycle_bin_items ORDER BY id ASC")
    suspend fun getAllRecycleBinItemsOnce(): List<RecycleBinEntity>

    @Query("SELECT * FROM recycle_bin_items WHERE id = :id LIMIT 1")
    suspend fun getRecycleBinItemById(id: Int): RecycleBinEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecycleBinItem(item: RecycleBinEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecycleBinItems(items: List<RecycleBinEntity>)

    @Query("DELETE FROM recycle_bin_items WHERE id = :id")
    suspend fun deleteRecycleBinItemById(id: Int)

    @Query("DELETE FROM recycle_bin_items WHERE expiresAtEpochMs <= :nowMs")
    suspend fun purgeExpiredRecycleBinItems(nowMs: Long): Int

    @Query("DELETE FROM recycle_bin_items")
    suspend fun emptyRecycleBin()

    @Query("DELETE FROM daily_tasks")
    suspend fun clearAllDailyTasks()

    @Query("DELETE FROM water_logs")
    suspend fun clearAllWaterLogs()

    @Query("DELETE FROM deadlines")
    suspend fun clearAllDeadlines()

    @Query("DELETE FROM self_paced_courses")
    suspend fun clearAllSelfPacedCourses()

    @Query("DELETE FROM workout_splits")
    suspend fun clearAllWorkoutSplits()

    @Query("DELETE FROM workout_exercises")
    suspend fun clearAllWorkoutExercises()

    @Query("DELETE FROM sleep_logs")
    suspend fun clearAllSleepLogs()

    @Query("DELETE FROM trophies")
    suspend fun clearAllTrophies()

    @Query("DELETE FROM wishlist_items")
    suspend fun clearAllWishlistItems()

    @Transaction
    suspend fun replaceAllTables(
        dailyTasks: List<DailyTaskEntity>,
        waterLogs: List<WaterLogEntity>,
        deadlines: List<DeadlineEntity>,
        selfPacedCourses: List<SelfPacedCourseEntity>,
        workoutSplits: List<WorkoutSplitEntity>,
        workoutExercises: List<WorkoutExerciseEntity>,
        sleepLogs: List<SleepLogEntity>,
        trophies: List<TrophyEntity>,
        wishlistItems: List<WishlistItemEntity>,
        recycleBinItems: List<RecycleBinEntity>,
    ) {
        clearAllDailyTasks()
        clearAllWaterLogs()
        clearAllDeadlines()
        clearAllSelfPacedCourses()
        clearAllWorkoutSplits()
        clearAllWorkoutExercises()
        clearAllSleepLogs()
        clearAllTrophies()
        clearAllWishlistItems()
        emptyRecycleBin()

        if (dailyTasks.isNotEmpty()) insertDailyTasks(dailyTasks)
        if (waterLogs.isNotEmpty()) insertWaterLogs(waterLogs)
        if (deadlines.isNotEmpty()) insertDeadlines(deadlines)
        if (selfPacedCourses.isNotEmpty()) insertSelfPacedCourses(selfPacedCourses)
        if (workoutSplits.isNotEmpty()) insertWorkoutSplits(workoutSplits)
        if (workoutExercises.isNotEmpty()) insertWorkoutExercises(workoutExercises)
        if (sleepLogs.isNotEmpty()) insertSleepLogs(sleepLogs)
        if (trophies.isNotEmpty()) insertTrophies(trophies)
        if (wishlistItems.isNotEmpty()) insertWishlistItems(wishlistItems)
        if (recycleBinItems.isNotEmpty()) insertRecycleBinItems(recycleBinItems)
    }

    @Transaction
    suspend fun clearAllTables() {
        clearAllDailyTasks()
        clearAllWaterLogs()
        clearAllDeadlines()
        clearAllSelfPacedCourses()
        clearAllWorkoutSplits()
        clearAllWorkoutExercises()
        clearAllSleepLogs()
        clearAllTrophies()
        clearAllWishlistItems()
        emptyRecycleBin()
    }
}
