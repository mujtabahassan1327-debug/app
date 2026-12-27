package com.example.data

import android.content.Intent
import com.example.applogger.LogFileManager
import com.example.applogger.LogFileSnapshot
import com.example.applogger.LoggerPreferences
import kotlinx.coroutines.flow.Flow
import java.io.OutputStream

class ActivityLogRepository(
    private val dao: ActivityLogDao,
    private val fileManager: LogFileManager,
    private val prefs: LoggerPreferences
) {
    val recentLogs: Flow<List<ActivityLogEntity>> = dao.observeRecentLogs()
    val latestEvent: Flow<ActivityLogEntity?> = dao.observeLatestEvent()

    fun observeCountSince(startOfDayMillis: Long): Flow<Int> =
        dao.observeCountSince(startOfDayMillis)

    fun observeUniqueAppsSince(startOfDayMillis: Long): Flow<Int> =
        dao.observeUniqueAppsSince(startOfDayMillis)

    fun observeAppCountsSince(startOfDayMillis: Long): Flow<List<AppEventCount>> =
        dao.observeAppCountsSince(startOfDayMillis)

    suspend fun readLogFileSnapshot(): LogFileSnapshot = fileManager.readSnapshot()

    suspend fun readFullLogText(): String = fileManager.readFullText()

    suspend fun deleteEntryById(id: Long) = dao.deleteById(id)

    suspend fun clearAllLogs() {
        dao.clearAll()
        fileManager.clearLogFile()
        prefs.clearLastPackage()
    }

    suspend fun exportLogFile(outputStream: OutputStream): Boolean =
        fileManager.copyToOutputStream(outputStream)

    fun buildShareIntent(): Intent? = fileManager.buildShareIntent()

    fun getLogFilePath(): String = fileManager.getLogFile().absolutePath
}
