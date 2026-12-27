package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppUsageEntry
import com.example.data.UsageRange
import com.example.ui.Formatters
import com.example.ui.MainUiState
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoBodyStyle
import com.example.ui.theme.MonoLabelStyle

@Composable
fun UsageScreen(
    uiState: MainUiState,
    onRangeSelected: (UsageRange) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onRefresh: () -> Unit,
    onFilterTimelineByPackage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = LocalTelemetryColors.current
    val summary = uiState.usageSummary

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("usage_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "range_selector") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    UsageRange.entries.forEachIndexed { index, range ->
                        SegmentedButton(
                            selected = uiState.usageRange == range,
                            onClick = { onRangeSelected(range) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = UsageRange.entries.size
                            ),
                            modifier = Modifier.testTag("usage_range_${range.name.lowercase()}")
                        ) {
                            Text(range.label, maxLines = 1)
                        }
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_usage_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh usage stats",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!uiState.permissionStatus.isUsageAccessGranted) {
            item(key = "usage_permission_card") {
                UsagePermissionEmptyState(onGrantUsageAccess = onGrantUsageAccess)
            }
        } else if (uiState.isLoadingUsage) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            item(key = "hero_total") {
                UsageHeroCard(
                    rangeLabel = summary.range.label,
                    totalMillis = summary.totalForegroundMillis,
                    topEntries = summary.entries.take(5),
                    palette = telemetry.chartPalette
                )
            }

            if (summary.entries.isEmpty()) {
                item(key = "empty_usage") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "No foreground usage recorded",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try selecting 24h or 7 Days, or use a few apps and refresh.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                item(key = "ranking_header") {
                    Text(
                        text = "APPS BY FOREGROUND TIME (${summary.entries.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                itemsIndexed(
                    items = summary.entries,
                    key = { _, item -> item.packageName }
                ) { index, item ->
                    val color = telemetry.chartPalette[index % telemetry.chartPalette.size]
                    val loggedCount = uiState.appEventCounts[item.packageName] ?: 0
                    UsageAppRow(
                        rank = index + 1,
                        entry = item,
                        loggedEventCount = loggedCount,
                        accent = color,
                        onClick = { onFilterTimelineByPackage(item.packageName) }
                    )
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun UsageHeroCard(
    rangeLabel: String,
    totalMillis: Long,
    topEntries: List<AppUsageEntry>,
    palette: List<Color>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL SCREEN TIME · ${rangeLabel.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${topEntries.size} TOP APPS",
                    style = MonoLabelStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = Formatters.formatDuration(totalMillis),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Stacked horizontal distribution bar rendered with Canvas
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(99.dp))
            ) {
                drawRoundRect(
                    color = trackColor,
                    size = size,
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                var xOffset = 0f
                val gap = 2.dp.toPx()
                topEntries.forEachIndexed { idx, entry ->
                    val segWidth = (size.width * entry.shareFraction).coerceAtLeast(0f)
                    if (segWidth > 0f && xOffset < size.width) {
                        val clampedWidth = (segWidth - gap).coerceAtLeast(2f)
                            .coerceAtMost(size.width - xOffset)
                        drawRect(
                            color = palette[idx % palette.size],
                            topLeft = Offset(xOffset, 0f),
                            size = Size(clampedWidth, size.height)
                        )
                        xOffset += segWidth
                    }
                }
            }

            if (topEntries.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    topEntries.take(3).forEachIndexed { idx, entry ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(palette[idx % palette.size])
                            )
                            Text(
                                text = entry.appLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageAppRow(
    rank: Int,
    entry: AppUsageEntry,
    loggedEventCount: Int,
    accent: Color,
    onClick: () -> Unit
) {
    val pct = (entry.shareFraction * 100f).toInt().coerceIn(0, 100)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("usage_row_$rank"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "#$rank",
                        style = MonoLabelStyle,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.appLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.packageName,
                        style = MonoBodyStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatShortDuration(entry.foregroundTimeMillis),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$pct%",
                        style = MonoLabelStyle,
                        color = accent
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
            ) {
                drawRoundRect(
                    color = trackColor,
                    size = size,
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                val fillW = (size.width * entry.shareFraction).coerceIn(4f, size.width)
                drawRoundRect(
                    color = accent,
                    size = Size(fillW, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last used ${Formatters.formatRelativeTime(entry.lastTimeUsedMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (loggedEventCount > 0) {
                    Text(
                        text = "$loggedEventCount logged events",
                        style = MonoLabelStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun UsagePermissionEmptyState(
    onGrantUsageAccess: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = "Usage Access Needed",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Allow PACKAGE_USAGE_STATS so AppLogger can show your device's real foreground time per app over Today, 24h, and 7 Days. Everything stays strictly on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Button(
                onClick = onGrantUsageAccess,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .testTag("grant_usage_access_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Grant Usage Access")
            }
        }
    }
}
