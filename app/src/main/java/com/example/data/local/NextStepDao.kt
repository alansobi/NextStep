package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NextStepDao {
    // Habits
    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun getHabitCount(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM habits")
    suspend fun getMaxHabitSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity)

    @Query("UPDATE habits SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateHabitCompletion(id: Int, isCompleted: Boolean)

    @Query("UPDATE habits SET isCompleted = 0")
    suspend fun resetAllHabits()

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Int)

    // Strict Deadlines
    @Query("SELECT * FROM deadlines WHERE isCompleted = 0 ORDER BY dueAtEpochMs ASC")
    fun observeActiveDeadlines(): Flow<List<DeadlineEntity>>

    @Query("SELECT COUNT(*) FROM deadlines")
    suspend fun getDeadlineCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeadlines(deadlines: List<DeadlineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeadline(deadline: DeadlineEntity)

    @Query("UPDATE deadlines SET isCompleted = 1, completedAtEpochMs = :completedAtEpochMs WHERE id = :id")
    suspend fun markDeadlineCompleted(id: Int, completedAtEpochMs: Long)

    // Self-Paced Velocity Courses
    @Query("SELECT * FROM self_paced_courses WHERE isGraduated = 0 ORDER BY id ASC")
    fun observeActiveSelfPacedCourses(): Flow<List<SelfPacedCourseEntity>>

    @Query("SELECT * FROM self_paced_courses WHERE activeStudyStartedEpochMs IS NOT NULL")
    suspend fun getRunningStudyCourses(): List<SelfPacedCourseEntity>

    @Query("SELECT * FROM self_paced_courses WHERE id = :id LIMIT 1")
    suspend fun getSelfPacedCourseById(id: Int): SelfPacedCourseEntity?

    @Query("SELECT COUNT(*) FROM self_paced_courses")
    suspend fun getSelfPacedCourseCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSelfPacedCourse(course: SelfPacedCourseEntity)

    @Query("UPDATE self_paced_courses SET completedModules = :completedModules WHERE id = :id")
    suspend fun updateCourseModules(id: Int, completedModules: Int)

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
}
