package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.applogger.LogFileManager
import com.example.ui.Formatters
import com.example.ui.MainUiState
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoBodyStyle
import com.example.ui.theme.MonoLabelStyle
import kotlinx.coroutines.launch

@Composable
fun RawLogScreen(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onCopyAll: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onRequestClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = LocalTelemetryColors.current
    val snapshot = uiState.logFileSnapshot
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // File header metadata card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = LogFileManager.LOG_FILE_NAME,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = snapshot.path,
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_log_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh file"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "${snapshot.lineCount} lines",
                        style = MonoLabelStyle,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = Formatters.formatBytes(snapshot.sizeBytes),
                        style = MonoLabelStyle,
                        color = telemetry.screen,
                        fontWeight = FontWeight.Bold
                    )
                    if (snapshot.isTruncated) {
                        Text(
                            text = "Showing last ${snapshot.lines.size}",
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Action row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCopyAll,
                enabled = snapshot.lines.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("copy_all_log_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy", maxLines = 1)
            }
            OutlinedButton(
                onClick = onShare,
                enabled = snapshot.lines.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("share_log_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", maxLines = 1)
            }
            OutlinedButton(
                onClick = onExport,
                enabled = snapshot.lines.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("export_log_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SaveAlt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save As", maxLines = 1)
            }
            OutlinedButton(
                onClick = onRequestClear,
                enabled = snapshot.lines.isNotEmpty() || uiState.allLogs.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, telemetry.danger.copy(alpha = 0.5f)),
                modifier = Modifier.testTag("clear_log_file_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    tint = telemetry.danger,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clear", color = telemetry.danger, maxLines = 1)
            }
        }

        // Terminal log viewer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = MaterialTheme.shapes.large,
            color = telemetry.terminalSurface,
            border = BorderStroke(1.dp, telemetry.terminalBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.isLoadingFile -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    snapshot.lines.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "$ tail -f activity_log.txt",
                                style = MonoBodyStyle,
                                color = telemetry.opened
                            )
                            Text(
                                text = "# File is currently empty. Events will append here automatically when Accessibility Service is active.",
                                style = MonoLabelStyle,
                                color = telemetry.closed
                            )
                        }
                    }
                    else -> {
                        val hScroll = rememberScrollState()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(hScroll)
                                .padding(12.dp)
                                .testTag("raw_log_viewer_list"),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            itemsIndexed(snapshot.lines) { index, line ->
                                val lineNumber = (snapshot.lineCount - snapshot.lines.size) + index + 1
                                SyntaxLogLine(
                                    lineNumber = lineNumber,
                                    line = line,
                                    openedColor = telemetry.opened,
                                    closedColor = telemetry.closed,
                                    screenColor = telemetry.screen,
                                    timestampColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            item { Spacer(modifier = Modifier.height(48.dp)) }
                        }

                        IconButton(
                            onClick = {
                                scope.launch {
                                    if (snapshot.lines.isNotEmpty()) {
                                        listState.animateScrollToItem(snapshot.lines.lastIndex)
                                    }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .testTag("jump_to_latest_log_button")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Jump to latest log line",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyntaxLogLine(
    lineNumber: Int,
    line: String,
    openedColor: Color,
    closedColor: Color,
    screenColor: Color,
    timestampColor: Color
) {
    val lineColor = when {
        line.contains("] OPENED:") -> openedColor
        line.contains("] CLOSED:") -> closedColor
        line.contains("] SCREEN:") -> screenColor
        else -> Color(0xFFD1DBE6)
    }

    val closingBracket = line.indexOf(']')
    val annotated = buildAnnotatedString {
        withStyle(SpanStyle(color = closedColor.copy(alpha = 0.55f))) {
            append(lineNumber.toString().padStart(4, ' '))
            append("  ")
        }
        if (line.startsWith('[') && closingBracket > 0) {
            withStyle(SpanStyle(color = timestampColor.copy(alpha = 0.85f))) {
                append(line.substring(0, closingBracket + 1))
            }
            withStyle(SpanStyle(color = lineColor)) {
                append(line.substring(closingBracket + 1))
            }
        } else {
            withStyle(SpanStyle(color = lineColor)) {
                append(line)
            }
        }
    }

    Text(
        text = annotated,
        style = MonoBodyStyle,
        softWrap = false
    )
}
