package com.example.applogger

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.example.data.ActivityLogEntity
import com.example.data.AppLoggerDatabase
import com.example.data.LogEventType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppLoggerService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var prefs: LoggerPreferences
    private lateinit var fileManager: LogFileManager
    private lateinit var labelResolver: AppLabelResolver
    private lateinit var logDao: com.example.data.ActivityLogDao

    private var lastPackage: String = ""

    override fun onCreate() {
        super.onCreate()
        prefs = LoggerPreferences.getInstance(applicationContext)
        fileManager = LogFileManager(applicationContext)
        labelResolver = AppLabelResolver(applicationContext)
        logDao = AppLoggerDatabase.getInstance(applicationContext).activityLogDao()
        lastPackage = prefs.getLastPackage()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isRunning.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val settings = prefs.snapshot()
        if (settings.isPaused) return

        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        val cls = event.className?.toString().orEmpty()

        if (settings.ignoreSystemNoise && pkg in SYSTEM_NOISE_PACKAGES) {
            return
        }

        val now = System.currentTimeMillis()
        val time = formatTimestamp(now)

        val isPackageSwitch = pkg != lastPackage
        if (!isPackageSwitch && !settings.logScreenTransitions) {
            return
        }

        val previousPkg = lastPackage
        if (isPackageSwitch) {
            lastPackage = pkg
            prefs.setLastPackage(pkg)
        }

        serviceScope.launch {
            val fileBuffer = StringBuilder()
            val entities = mutableListOf<ActivityLogEntity>()

            if (isPackageSwitch) {
                if (previousPkg.isNotEmpty()) {
                    val closeLine = "[$time] CLOSED: $previousPkg"
                    fileBuffer.append(closeLine).append('\n')
                    entities.add(
                        ActivityLogEntity(
                            timestampMillis = now,
                            formattedTime = time,
                            eventType = LogEventType.CLOSED.name,
                            packageName = previousPkg,
                            className = "",
                            appLabel = labelResolver.resolveLabel(previousPkg),
                            rawLine = closeLine
                        )
                    )
                }

                val openLine = "[$time] OPENED: $pkg ($cls)"
                fileBuffer.append(openLine).append('\n')
                entities.add(
                    ActivityLogEntity(
                        timestampMillis = now,
                        formattedTime = time,
                        eventType = LogEventType.OPENED.name,
                        packageName = pkg,
                        className = cls,
                        appLabel = labelResolver.resolveLabel(pkg),
                        rawLine = openLine
                    )
                )
            } else {
                val screenLine = "[$time] SCREEN: $pkg -> $cls"
                fileBuffer.append(screenLine).append('\n')
                entities.add(
                    ActivityLogEntity(
                        timestampMillis = now,
                        formattedTime = time,
                        eventType = LogEventType.SCREEN.name,
                        packageName = pkg,
                        className = cls,
                        appLabel = labelResolver.resolveLabel(pkg),
                        rawLine = screenLine
                    )
                )
            }

            fileManager.appendLineSync(fileBuffer.toString())
            runCatching { logDao.insertAll(entities) }
            _lastEventMillis.value = now
        }
    }

    override fun onInterrupt() {
        // No continuous feedback to interrupt.
    }

    override fun onDestroy() {
        _isRunning.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun formatTimestamp(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    companion object {
        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _lastEventMillis = MutableStateFlow(0L)
        val lastEventMillis: StateFlow<Long> = _lastEventMillis.asStateFlow()

        private val SYSTEM_NOISE_PACKAGES = setOf(
            "com.android.systemui",
            "android",
            "com.google.android.inputmethod.latin",
            "com.samsung.android.honeyboard",
            "com.android.inputmethod.latin"
        )
    }
}
