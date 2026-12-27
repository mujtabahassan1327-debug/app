package com.example.applogger

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

data class LogFileSnapshot(
    val path: String = "",
    val exists: Boolean = false,
    val sizeBytes: Long = 0L,
    val lineCount: Int = 0,
    val lines: List<String> = emptyList(),
    val lastModifiedMillis: Long = 0L,
    val isTruncated: Boolean = false
)

class LogFileManager(context: Context) {

    private val appContext = context.applicationContext

    fun getLogFile(): File {
        val dir = appContext.getExternalFilesDir(null) ?: appContext.filesDir
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, LOG_FILE_NAME)
    }

    fun appendLineSync(text: String) {
        synchronized(fileLock) {
            runCatching {
                val file = getLogFile()
                file.appendText(text)
            }
        }
    }

    suspend fun readSnapshot(maxLines: Int = DEFAULT_MAX_LINES): LogFileSnapshot =
        withContext(Dispatchers.IO) {
            synchronized(fileLock) {
                val file = getLogFile()
                if (!file.exists()) {
                    return@withContext LogFileSnapshot(
                        path = file.absolutePath,
                        exists = false
                    )
                }
                val size = file.length()
                val modified = file.lastModified()
                val allLines = runCatching {
                    file.readLines().filter { it.isNotEmpty() }
                }.getOrDefault(emptyList())
                val truncated = allLines.size > maxLines
                val visible = if (truncated) allLines.takeLast(maxLines) else allLines
                LogFileSnapshot(
                    path = file.absolutePath,
                    exists = true,
                    sizeBytes = size,
                    lineCount = allLines.size,
                    lines = visible,
                    lastModifiedMillis = modified,
                    isTruncated = truncated
                )
            }
        }

    suspend fun readFullText(): String = withContext(Dispatchers.IO) {
        synchronized(fileLock) {
            val file = getLogFile()
            if (!file.exists()) "" else runCatching { file.readText() }.getOrDefault("")
        }
    }

    suspend fun clearLogFile() = withContext(Dispatchers.IO) {
        synchronized(fileLock) {
            val file = getLogFile()
            if (file.exists()) {
                runCatching { file.writeText("") }
            }
        }
    }

    suspend fun copyToOutputStream(outputStream: OutputStream): Boolean =
        withContext(Dispatchers.IO) {
            synchronized(fileLock) {
                runCatching {
                    val file = getLogFile()
                    if (file.exists()) {
                        file.inputStream().use { input -> input.copyTo(outputStream) }
                    } else {
                        outputStream.write(ByteArray(0))
                    }
                    true
                }.getOrDefault(false)
            }
        }

    fun buildShareIntent(): Intent? {
        val file = getLogFile()
        if (!file.exists() || file.length() == 0L) return null
        val authority = "${appContext.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(appContext, authority, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, LOG_FILE_NAME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    companion object {
        const val LOG_FILE_NAME = "activity_log.txt"
        private const val DEFAULT_MAX_LINES = 1000
        private val fileLock = Any()
    }
}
