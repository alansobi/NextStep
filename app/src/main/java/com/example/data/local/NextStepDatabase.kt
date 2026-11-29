package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HabitEntity::class,
        DeadlineEntity::class,
        SelfPacedCourseEntity::class,
        WorkoutSplitEntity::class,
        WorkoutExerciseEntity::class,
        SleepLogEntity::class,
        PhysiqueEntryEntity::class,
        TrophyEntity::class,
        WishlistItemEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class NextStepDatabase : RoomDatabase() {
    abstract fun nextStepDao(): NextStepDao

    companion object {
        @Volatile
        private var instance: NextStepDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS deadlines_v2 (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        courseCode TEXT NOT NULL,
                        dueAtEpochMs INTEGER NOT NULL,
                        alertLeadTimeDays INTEGER NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        completedAtEpochMs INTEGER
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO deadlines_v2 (
                        id, title, category, courseCode, dueAtEpochMs,
                        alertLeadTimeDays, isCompleted, completedAtEpochMs
                    )
                    SELECT
                        id,
                        title,
                        'EXAM',
                        courseCode,
                        dueAtEpochMs,
                        3,
                        isDismissed,
                        NULL
                    FROM deadlines
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE deadlines")
                db.execSQL("ALTER TABLE deadlines_v2 RENAME TO deadlines")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS self_paced_courses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        source TEXT NOT NULL,
                        totalModules INTEGER NOT NULL,
                        completedModules INTEGER NOT NULL,
                        totalLoggedSeconds INTEGER NOT NULL,
                        activeStudyStartedEpochMs INTEGER,
                        isGraduated INTEGER NOT NULL,
                        graduatedAtEpochMs INTEGER
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workout_splits (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workout_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        splitId INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        sets INTEGER NOT NULL,
                        reps INTEGER NOT NULL,
                        targetWeight TEXT NOT NULL,
                        completedSetsMask INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS index_workout_exercises_splitId
                    ON workout_exercises(splitId)
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sleep_logs (
                        dateKey TEXT NOT NULL PRIMARY KEY,
                        hours REAL NOT NULL,
                        loggedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS physique_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        dateEpochMs INTEGER NOT NULL,
                        weightKg REAL NOT NULL,
                        notes TEXT NOT NULL,
                        photoDataUrl TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trophies (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        completedAtEpochMs INTEGER NOT NULL,
                        takeawayNotes TEXT NOT NULL,
                        sourceRef TEXT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS index_trophies_sourceRef
                    ON trophies(sourceRef)
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wishlist_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): NextStepDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NextStepDatabase::class.java,
                    "nextstep.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
