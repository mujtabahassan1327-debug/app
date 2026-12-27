package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applogger.AppLabelResolver
import com.example.applogger.AppLoggerService
import com.example.applogger.LogFileManager
import com.example.applogger.LogFileSnapshot
import com.example.applogger.LoggerPreferences
import com.example.applogger.LoggerSettings
import com.example.applogger.PermissionStatusHelper
import com.example.applogger.ServicePermissionStatus
import com.example.applogger.ThemeMode
import com.example.data.ActivityLogEntity
import com.example.data.ActivityLogRepository
import com.example.data.AppEventCount
import com.example.data.AppLoggerDatabase
import com.example.data.LogEventType
import com.example.data.UsageRange
import com.example.data.UsageStatsRepository
import com.example.data.UsageSummary
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.OutputStream

enum class AppDestination(val label: String) {
    TIMELINE("Timeline"),
    USAGE("Usage"),
    RAW_LOG("Log File")
}

enum class DisclosureKind {
    ACCESSIBILITY,
    USAGE_ACCESS
}

data class MainUiState(
    val permissionStatus: ServicePermissionStatus = ServicePermissionStatus(),
    val settings: LoggerSettings = LoggerSettings(),
    val allLogs: List<ActivityLogEntity> = emptyList(),
    val filteredLogs: List<ActivityLogEntity> = emptyList(),
    val latestEvent: ActivityLogEntity? = null,
    val eventsTodayCount: Int = 0,
    val uniqueAppsTodayCount: Int = 0,
    val appEventCounts: Map<String, Int> = emptyMap(),
    val searchQuery: String = "",
    val selectedEventType: LogEventType? = null,
    val selectedPackageFilter: String? = null,
    val usageRange: UsageRange = UsageRange.TODAY,
    val usageSummary: UsageSummary = UsageSummary(),
    val isLoadingUsage: Boolean = false,
    val logFileSnapshot: LogFileSnapshot = LogFileSnapshot(),
    val isLoadingFile: Boolean = false,
    val selectedEvent: ActivityLogEntity? = null,
    val showSettingsSheet: Boolean = false,
    val showClearConfirmDialog: Boolean = false,
    val pendingDisclosure: DisclosureKind? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = LoggerPreferences.getInstance(appContext)
    private val fileManager = LogFileManager(appContext)
    private val labelResolver = AppLabelResolver(appContext)
    private val db = AppLoggerDatabase.getInstance(appContext)
    private val logRepository = ActivityLogRepository(db.activityLogDao(), fileManager, prefs)
    private val usageRepository = UsageStatsRepository(appContext, labelResolver)

    private val startOfToday = UsageStatsRepository.startOfTodayMillis()

    private val _permissionStatus = MutableStateFlow(PermissionStatusHelper.checkStatus(appContext))
    private val _searchQuery = MutableStateFlow("")
    private val _selectedEventType = MutableStateFlow<LogEventType?>(null)
    private val _selectedPackageFilter = MutableStateFlow<String?>(null)
    private val _usageRange = MutableStateFlow(UsageRange.TODAY)
    private val _usageSummary = MutableStateFlow(UsageSummary())
    private val _isLoadingUsage = MutableStateFlow(false)
    private val _logFileSnapshot = MutableStateFlow(LogFileSnapshot(path = logRepository.getLogFilePath()))
    private val _isLoadingFile = MutableStateFlow(false)
    private val _selectedEvent = MutableStateFlow<ActivityLogEntity?>(null)
    private val _showSettingsSheet = MutableStateFlow(false)
    private val _showClearConfirmDialog = MutableStateFlow(false)
    private val _pendingDisclosure = MutableStateFlow<DisclosureKind?>(null)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private data class FilterState(
        val searchQuery: String,
        val eventType: LogEventType?,
        val packageFilter: String?,
        val usageRange: UsageRange
    )

    private data class ModalState(
        val selectedEvent: ActivityLogEntity?,
        val showSettingsSheet: Boolean,
        val showClearConfirm: Boolean,
        val pendingDisclosure: DisclosureKind?
    )

    private data class TelemetryState(
        val logs: List<ActivityLogEntity>,
        val latestEvent: ActivityLogEntity?,
        val eventsToday: Int,
        val uniqueAppsToday: Int,
        val appCounts: List<AppEventCount>
    )

    private val filterFlow = combine(
        _searchQuery,
        _selectedEventType,
        _selectedPackageFilter,
        _usageRange
    ) { query, eventType, pkg, range ->
        FilterState(query, eventType, pkg, range)
    }

    private val modalFlow = combine(
        _selectedEvent,
        _showSettingsSheet,
        _showClearConfirmDialog,
        _pendingDisclosure
    ) { event, settings, clear, disclosure ->
        ModalState(event, settings, clear, disclosure)
    }

    private val telemetryFlow = combine(
        logRepository.recentLogs,
        logRepository.latestEvent,
        logRepository.observeCountSince(startOfToday),
        logRepository.observeUniqueAppsSince(startOfToday),
        logRepository.observeAppCountsSince(startOfToday)
    ) { logs, latest, countToday, uniqueToday, appCounts ->
        TelemetryState(logs, latest, countToday, uniqueToday, appCounts)
    }

    private val usageAndFileFlow = combine(
        _usageSummary,
        _isLoadingUsage,
        _logFileSnapshot,
        _isLoadingFile
    ) { usage, loadingUsage, snapshot, loadingFile ->
        UsageAndFileState(usage, loadingUsage, snapshot, loadingFile)
    }

    private data class UsageAndFileState(
        val usageSummary: UsageSummary,
        val isLoadingUsage: Boolean,
        val logFileSnapshot: LogFileSnapshot,
        val isLoadingFile: Boolean
    )

    val uiState: StateFlow<MainUiState> = combine(
        _permissionStatus,
        prefs.settings,
        telemetryFlow,
        filterFlow,
        combine(usageAndFileFlow, modalFlow) { uaf, modal -> uaf to modal }
    ) { permissions, settings, telemetry, filter, (uaf, modal) ->
        val filtered = filterLogs(
            logs = telemetry.logs,
            query = filter.searchQuery,
            eventType = filter.eventType,
            packageFilter = filter.packageFilter
        )
        MainUiState(
            permissionStatus = permissions,
            settings = settings,
            allLogs = telemetry.logs,
            filteredLogs = filtered,
            latestEvent = telemetry.latestEvent,
            eventsTodayCount = telemetry.eventsToday,
            uniqueAppsTodayCount = telemetry.uniqueAppsToday,
            appEventCounts = telemetry.appCounts.associate { it.packageName to it.count },
            searchQuery = filter.searchQuery,
            selectedEventType = filter.eventType,
            selectedPackageFilter = filter.packageFilter,
            usageRange = filter.usageRange,
            usageSummary = uaf.usageSummary,
            isLoadingUsage = uaf.isLoadingUsage,
            logFileSnapshot = uaf.logFileSnapshot,
            isLoadingFile = uaf.isLoadingFile,
            selectedEvent = modal.selectedEvent,
            showSettingsSheet = modal.showSettingsSheet,
            showClearConfirmDialog = modal.showClearConfirm,
            pendingDisclosure = modal.pendingDisclosure
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState(
            permissionStatus = PermissionStatusHelper.checkStatus(appContext),
            settings = prefs.snapshot(),
            logFileSnapshot = LogFileSnapshot(path = logRepository.getLogFilePath())
        )
    )

    init {
        viewModelScope.launch {
            AppLoggerService.isRunning.collect {
                _permissionStatus.value = PermissionStatusHelper.checkStatus(appContext)
            }
        }
        viewModelScope.launch {
            AppLoggerService.lastEventMillis.collect {
                if (it > 0L) {
                    refreshLogFileSnapshot(showSpinner = false)
                }
            }
        }
        refreshAll()
    }

    fun refreshAll() {
        refreshPermissions()
        refreshUsageStats()
        refreshLogFileSnapshot()
    }

    fun refreshPermissions() {
        _permissionStatus.value = PermissionStatusHelper.checkStatus(appContext)
    }

    fun refreshUsageStats(range: UsageRange = _usageRange.value) {
        viewModelScope.launch {
            _isLoadingUsage.value = true
            _usageSummary.value = usageRepository.queryUsageSummary(range)
            _isLoadingUsage.value = false
        }
    }

    fun refreshLogFileSnapshot(showSpinner: Boolean = true) {
        viewModelScope.launch {
            if (showSpinner) _isLoadingFile.value = true
            _logFileSnapshot.value = logRepository.readLogFileSnapshot()
            if (showSpinner) _isLoadingFile.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onEventTypeSelected(type: LogEventType?) {
        _selectedEventType.value = if (_selectedEventType.value == type) null else type
    }

    fun filterByPackage(packageName: String?) {
        _selectedPackageFilter.value = packageName
        _selectedEvent.value = null
    }

    fun onUsageRangeSelected(range: UsageRange) {
        if (_usageRange.value == range) return
        _usageRange.value = range
        refreshUsageStats(range)
    }

    fun onSelectEvent(event: ActivityLogEntity?) {
        _selectedEvent.value = event
    }

    fun onToggleSettingsSheet(show: Boolean) {
        _showSettingsSheet.value = show
    }

    fun onToggleClearDialog(show: Boolean) {
        _showClearConfirmDialog.value = show
    }

    fun requestEnableAccessibility() {
        if (prefs.snapshot().accessibilityConsentAccepted) {
            launchAccessibilitySettings()
        } else {
            _pendingDisclosure.value = DisclosureKind.ACCESSIBILITY
        }
    }

    fun requestGrantUsageAccess() {
        if (prefs.snapshot().usageConsentAccepted) {
            launchUsageAccessSettings()
        } else {
            _pendingDisclosure.value = DisclosureKind.USAGE_ACCESS
        }
    }

    fun dismissDisclosure() {
        _pendingDisclosure.value = null
    }

    fun acceptDisclosure(kind: DisclosureKind) {
        _pendingDisclosure.value = null
        when (kind) {
            DisclosureKind.ACCESSIBILITY -> {
                prefs.setAccessibilityConsentAccepted(true)
                launchAccessibilitySettings()
            }
            DisclosureKind.USAGE_ACCESS -> {
                prefs.setUsageConsentAccepted(true)
                launchUsageAccessSettings()
            }
        }
    }

    fun togglePaused() {
        val next = !prefs.snapshot().isPaused
        prefs.setPaused(next)
        emitMessage(if (next) "Logging paused" else "Logging resumed")
    }

    fun setLogScreenTransitions(enabled: Boolean) {
        prefs.setLogScreenTransitions(enabled)
    }

    fun setIgnoreSystemNoise(enabled: Boolean) {
        prefs.setIgnoreSystemNoise(enabled)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.setThemeMode(mode)
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            logRepository.deleteEntryById(id)
            _selectedEvent.value = null
            emitMessage("Event removed from timeline")
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            logRepository.clearAllLogs()
            _showClearConfirmDialog.value = false
            _selectedEvent.value = null
            refreshLogFileSnapshot(showSpinner = false)
            emitMessage("Cleared activity_log.txt and timeline")
        }
    }

    fun exportLogToStream(outputStream: OutputStream) {
        viewModelScope.launch {
            val ok = logRepository.exportLogFile(outputStream)
            emitMessage(if (ok) "Exported activity_log.txt" else "Export failed")
        }
    }

    suspend fun getFullLogText(): String = logRepository.readFullLogText()

    fun buildShareIntent(): Intent? = logRepository.buildShareIntent()

    fun emitMessage(message: String) {
        _messages.tryEmit(message)
    }

    private fun launchAccessibilitySettings() {
        runCatching {
            appContext.startActivity(PermissionStatusHelper.createAccessibilitySettingsIntent())
        }.onFailure {
            emitMessage("Unable to open Accessibility settings")
        }
    }

    private fun launchUsageAccessSettings() {
        runCatching {
            appContext.startActivity(PermissionStatusHelper.createUsageAccessSettingsIntent(appContext))
        }.onFailure {
            runCatching {
                appContext.startActivity(PermissionStatusHelper.createUsageAccessFallbackIntent())
            }.onFailure {
                emitMessage("Unable to open Usage Access settings")
            }
        }
    }

    private fun filterLogs(
        logs: List<ActivityLogEntity>,
        query: String,
        eventType: LogEventType?,
        packageFilter: String?
    ): List<ActivityLogEntity> {
        val trimmed = query.trim().lowercase()
        return logs.filter { item ->
            val matchesType = eventType == null || item.parsedType == eventType
            val matchesPkg = packageFilter == null || item.packageName == packageFilter
            val matchesQuery = trimmed.isEmpty() ||
                item.appLabel.lowercase().contains(trimmed) ||
                item.packageName.lowercase().contains(trimmed) ||
                item.className.lowercase().contains(trimmed) ||
                item.eventType.lowercase().contains(trimmed)
            matchesType && matchesPkg && matchesQuery
        }
    }
}
