package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ActivityLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppLoggerDatabase : RoomDatabase() {

    abstract fun activityLogDao(): ActivityLogDao

    companion object {
        private const val DB_NAME = "applogger_database.db"

        @Volatile
        private var instance: AppLoggerDatabase? = null

        fun getInstance(context: Context): AppLoggerDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppLoggerDatabase::class.java,
                    DB_NAME
                ).build().also { instance = it }
            }
        }
    }
}
