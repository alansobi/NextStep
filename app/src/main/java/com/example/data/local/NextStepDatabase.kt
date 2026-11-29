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
    ],
    version = 2,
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

        fun getInstance(context: Context): NextStepDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NextStepDatabase::class.java,
                    "nextstep.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
