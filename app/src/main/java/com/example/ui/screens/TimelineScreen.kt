package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLogEntity
import com.example.data.LogEventType
import com.example.ui.Formatters
import com.example.ui.MainUiState
import com.example.ui.components.EventTypeBadge
import com.example.ui.components.MetricStatCard
import com.example.ui.components.ServiceSetupBanner
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoBodyStyle
import com.example.ui.theme.MonoLabelStyle

@Composable
fun TimelineScreen(
    uiState: MainUiState,
    onEnableAccessibility: () -> Unit,
    onTogglePause: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onEventTypeSelected: (LogEventType?) -> Unit,
    onClearPackageFilter: () -> Unit,
    onSelectEvent: (ActivityLogEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = LocalTelemetryColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("timeline_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "service_banner") {
            ServiceSetupBanner(
                status = uiState.permissionStatus,
                isPaused = uiState.settings.isPaused,
                onEnableAccessibility = onEnableAccessibility,
                onTogglePause = onTogglePause
            )
        }

        item(key = "metrics_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    label = "Events Today",
                    value = uiState.eventsTodayCount.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = "Apps Seen",
                    value = uiState.uniqueAppsTodayCount.toString(),
                    accent = telemetry.opened,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = "Log Size",
                    value = Formatters.formatBytes(uiState.logFileSnapshot.sizeBytes),
                    accent = telemetry.screen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("timeline_search_input"),
                placeholder = {
                    Text(
                        text = "Search app, package, or screen class…",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChanged("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }

        item(key = "filter_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = uiState.selectedEventType == null,
                    onClick = { onEventTypeSelected(null) },
                    label = { Text("All (${uiState.allLogs.size})", maxLines = 1) },
                    modifier = Modifier.testTag("filter_chip_all")
                )
                LogEventType.entries.forEach { type ->
                    val count = uiState.allLogs.count { it.parsedType == type }
                    val accent = when (type) {
                        LogEventType.OPENED -> telemetry.opened
                        LogEventType.CLOSED -> telemetry.closed
                        LogEventType.SCREEN -> telemetry.screen
                    }
                    FilterChip(
                        selected = uiState.selectedEventType == type,
                        onClick = { onEventTypeSelected(type) },
                        label = { Text("${type.label} ($count)", maxLines = 1) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.16f),
                            selectedLabelColor = accent
                        ),
                        modifier = Modifier.testTag("filter_chip_${type.name.lowercase()}")
                    )
                }
            }
        }

        item(key = "active_package_filter") {
            AnimatedVisibility(
                visible = uiState.selectedPackageFilter != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val pkg = uiState.selectedPackageFilter ?: return@AnimatedVisibility
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = pkg,
                            style = MonoBodyStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onClearPackageFilter,
                            modifier = Modifier.testTag("clear_package_filter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear app filter",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        if (uiState.filteredLogs.isEmpty()) {
            item(key = "empty_state") {
                EmptyTimelineState(
                    hasAnyLogs = uiState.allLogs.isNotEmpty(),
                    isServiceEnabled = uiState.permissionStatus.isAccessibilityEnabled,
                    onResetFilters = {
                        onSearchQueryChanged("")
                        onEventTypeSelected(null)
                        onClearPackageFilter()
                    },
                    onEnableAccessibility = onEnableAccessibility
                )
            }
        } else {
            items(
                items = uiState.filteredLogs,
                key = { it.id }
            ) { entry ->
                TimelineEventRow(
                    entry = entry,
                    onClick = { onSelectEvent(entry) }
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TimelineEventRow(
    entry: ActivityLogEntity,
    onClick: () -> Unit
) {
    val telemetry = LocalTelemetryColors.current
    val accent = when (entry.parsedType) {
        LogEventType.OPENED -> telemetry.opened
        LogEventType.CLOSED -> telemetry.closed
        LogEventType.SCREEN -> telemetry.screen
    }
    val shortClass = Formatters.shortClassName(entry.className)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("log_event_card_${entry.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.appLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    EventTypeBadge(eventType = entry.parsedType)
                }

                Text(
                    text = entry.packageName,
                    style = MonoBodyStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = Formatters.formatClockTime(entry.formattedTime),
                        style = MonoLabelStyle,
                        color = accent,
                        fontWeight = FontWeight.Medium
                    )
                    if (shortClass.isNotBlank()) {
                        Text(
                            text = "· $shortClass",
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTimelineState(
    hasAnyLogs: Boolean,
    isServiceEnabled: Boolean,
    onResetFilters: () -> Unit,
    onEnableAccessibility: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (hasAnyLogs) Icons.Rounded.Search else Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = when {
                    hasAnyLogs -> "No matching events"
                    isServiceEnabled -> "Waiting for window events"
                    else -> "No activity logged yet"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = when {
                    hasAnyLogs -> "Try clearing your search term or switching the event filter."
                    isServiceEnabled -> "Switch between apps on your device to start capturing OPENED, CLOSED, and SCREEN transitions in real time."
                    else -> "Enable AppLogger Activity Service in Accessibility Settings to begin logging window transitions to activity_log.txt."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (hasAnyLogs) {
                TextButton(
                    onClick = onResetFilters,
                    modifier = Modifier.testTag("reset_filters_button")
                ) {
                    Text("Reset Filters")
                }
            } else if (!isServiceEnabled) {
                TextButton(
                    onClick = onEnableAccessibility,
                    modifier = Modifier.testTag("empty_enable_accessibility_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Accessibility Setup")
                }
            }
        }
    }
}
