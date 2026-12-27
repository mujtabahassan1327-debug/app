package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.applogger.LogFileManager
import com.example.ui.components.DisclosureDialog
import com.example.ui.components.EventDetailSheet
import com.example.ui.components.LiveStatusPill
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.RawLogScreen
import com.example.ui.screens.TimelineScreen
import com.example.ui.screens.UsageScreen
import com.example.ui.theme.LocalTelemetryColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLoggerApp(
    viewModel: MainViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.TIMELINE) }

    // Return to Timeline tab on back press from secondary tabs
    BackHandler(enabled = currentDestination != AppDestination.TIMELINE) {
        currentDestination = AppDestination.TIMELINE
    }

    // Refresh permissions, usage stats, and log file whenever the user returns from Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAll()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    viewModel.exportLogToStream(stream)
                } ?: viewModel.emitMessage("Could not open destination file")
            }.onFailure {
                viewModel.emitMessage("Export failed")
            }
        }
    }

    fun copyToClipboard(label: String, text: String, feedback: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        viewModel.emitMessage(feedback)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (currentDestination) {
                                AppDestination.TIMELINE -> "AppLogger"
                                AppDestination.USAGE -> "App Usage"
                                AppDestination.RAW_LOG -> "Log File"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        LiveStatusPill(
                            status = uiState.permissionStatus,
                            isPaused = uiState.settings.isPaused,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        IconButton(
                            onClick = { viewModel.onToggleSettingsSheet(true) },
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Logger settings"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentDestination = dest
                                    if (dest == AppDestination.RAW_LOG) viewModel.refreshLogFileSnapshot()
                                    if (dest == AppDestination.USAGE) viewModel.refreshUsageStats()
                                },
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentDestination = dest
                                    if (dest == AppDestination.RAW_LOG) viewModel.refreshLogFileSnapshot()
                                    if (dest == AppDestination.USAGE) viewModel.refreshUsageStats()
                                },
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${dest.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    when (currentDestination) {
                        AppDestination.TIMELINE -> TimelineScreen(
                            uiState = uiState,
                            onEnableAccessibility = viewModel::requestEnableAccessibility,
                            onTogglePause = viewModel::togglePaused,
                            onSearchQueryChanged = viewModel::onSearchQueryChanged,
                            onEventTypeSelected = viewModel::onEventTypeSelected,
                            onClearPackageFilter = { viewModel.filterByPackage(null) },
                            onSelectEvent = viewModel::onSelectEvent,
                            modifier = contentModifier
                        )
                        AppDestination.USAGE -> UsageScreen(
                            uiState = uiState,
                            onRangeSelected = viewModel::onUsageRangeSelected,
                            onGrantUsageAccess = viewModel::requestGrantUsageAccess,
                            onRefresh = { viewModel.refreshUsageStats() },
                            onFilterTimelineByPackage = { pkg ->
                                viewModel.filterByPackage(pkg)
                                currentDestination = AppDestination.TIMELINE
                            },
                            modifier = contentModifier
                        )
                        AppDestination.RAW_LOG -> RawLogScreen(
                            uiState = uiState,
                            onRefresh = { viewModel.refreshLogFileSnapshot() },
                            onCopyAll = {
                                scope.launch {
                                    val text = viewModel.getFullLogText()
                                    if (text.isNotEmpty()) {
                                        copyToClipboard(LogFileManager.LOG_FILE_NAME, text, "Copied activity_log.txt")
                                    } else {
                                        viewModel.emitMessage("Log file is empty")
                                    }
                                }
                            },
                            onShare = {
                                val intent = viewModel.buildShareIntent()
                                if (intent != null) {
                                    runCatching {
                                        context.startActivity(Intent.createChooser(intent, "Share activity_log.txt"))
                                    }.onFailure {
                                        viewModel.emitMessage("No app available to share file")
                                    }
                                } else {
                                    viewModel.emitMessage("Log file is empty")
                                }
                            },
                            onExport = {
                                exportLauncher.launch(LogFileManager.LOG_FILE_NAME)
                            },
                            onRequestClear = { viewModel.onToggleClearDialog(true) },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    // Event Detail Bottom Sheet
    uiState.selectedEvent?.let { event ->
        EventDetailSheet(
            event = event,
            onDismiss = { viewModel.onSelectEvent(null) },
            onCopyRawLine = { line ->
                copyToClipboard("Log Line", line, "Copied log line")
                viewModel.onSelectEvent(null)
            },
            onFilterByPackage = { pkg ->
                viewModel.filterByPackage(pkg)
                currentDestination = AppDestination.TIMELINE
            },
            onDelete = viewModel::deleteEntry
        )
    }

    // Settings Bottom Sheet
    if (uiState.showSettingsSheet) {
        SettingsSheet(
            status = uiState.permissionStatus,
            settings = uiState.settings,
            logFilePath = uiState.logFileSnapshot.path,
            onDismiss = { viewModel.onToggleSettingsSheet(false) },
            onEnableAccessibility = viewModel::requestEnableAccessibility,
            onGrantUsageAccess = viewModel::requestGrantUsageAccess,
            onTogglePaused = viewModel::togglePaused,
            onToggleScreenTransitions = viewModel::setLogScreenTransitions,
            onToggleIgnoreSystemNoise = viewModel::setIgnoreSystemNoise,
            onSelectTheme = viewModel::setThemeMode,
            onCopyFilePath = { path ->
                copyToClipboard("Log File Path", path, "Copied file path")
            },
            onRequestClearAll = { viewModel.onToggleClearDialog(true) }
        )
    }

    // Prominent Disclosure Dialog
    uiState.pendingDisclosure?.let { kind ->
        DisclosureDialog(
            kind = kind,
            onAccept = { viewModel.acceptDisclosure(kind) },
            onDismiss = viewModel::dismissDisclosure
        )
    }

    // Clear Logs Confirmation Dialog
    if (uiState.showClearConfirmDialog) {
        val telemetry = LocalTelemetryColors.current
        AlertDialog(
            onDismissRequest = { viewModel.onToggleClearDialog(false) },
            title = { Text("Clear all activity logs?") },
            text = {
                Text("This permanently clears both the in-app timeline and the activity_log.txt file on this device.")
            },
            confirmButton = {
                Button(
                    onClick = viewModel::clearAllLogs,
                    colors = ButtonDefaults.buttonColors(containerColor = telemetry.danger),
                    modifier = Modifier.testTag("confirm_clear_logs_button")
                ) {
                    Text("Clear Logs")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.onToggleClearDialog(false) },
                    modifier = Modifier.testTag("cancel_clear_logs_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun destinationIcon(dest: AppDestination, selected: Boolean): ImageVector {
    return when (dest) {
        AppDestination.TIMELINE -> if (selected) Icons.Rounded.Timeline else Icons.Outlined.Timeline
        AppDestination.USAGE -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
        AppDestination.RAW_LOG -> if (selected) Icons.Rounded.Description else Icons.Outlined.Description
    }
}
