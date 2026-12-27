package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class LogEventType(val label: String) {
    OPENED("OPENED"),
    CLOSED("CLOSED"),
    SCREEN("SCREEN")
}

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val formattedTime: String,
    val eventType: String,
    val packageName: String,
    val className: String,
    val appLabel: String,
    val rawLine: String
) {
    val parsedType: LogEventType
        get() = runCatching { LogEventType.valueOf(eventType) }.getOrDefault(LogEventType.SCREEN)
}

data class AppEventCount(
    val packageName: String,
    val appLabel: String,
    val count: Int
)
