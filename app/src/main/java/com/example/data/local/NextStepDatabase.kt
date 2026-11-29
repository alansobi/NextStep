package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HabitEntity::class, DeadlineEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NextStepDatabase : RoomDatabase() {
    abstract fun nextStepDao(): NextStepDao

    companion object {
        @Volatile
        private var instance: NextStepDatabase? = null

        fun getInstance(context: Context): NextStepDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NextStepDatabase::class.java,
                    "nextstep.db",
                ).build().also { instance = it }
            }
        }
    }
}
