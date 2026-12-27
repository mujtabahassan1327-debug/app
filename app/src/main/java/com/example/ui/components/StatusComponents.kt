package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.applogger.ServicePermissionStatus
import com.example.data.LogEventType
import com.example.ui.DisclosureKind
import com.example.ui.theme.LocalTelemetryColors
import com.example.ui.theme.MonoLabelStyle

@Composable
fun LiveStatusPill(
    status: ServicePermissionStatus,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val telemetry = LocalTelemetryColors.current
    val isLive = status.isAccessibilityEnabled && !isPaused
    val dotColor by animateColorAsState(
        targetValue = when {
            isLive -> telemetry.opened
            status.isAccessibilityEnabled && isPaused -> telemetry.screen
            else -> telemetry.danger
        },
        label = "status_dot_color"
    )
    val bgColor = when {
        isLive -> telemetry.openedContainer
        status.isAccessibilityEnabled && isPaused -> telemetry.screenContainer
        else -> telemetry.dangerContainer
    }
    val label = when {
        isLive -> "LOGGING"
        status.isAccessibilityEnabled && isPaused -> "PAUSED"
        else -> "INACTIVE"
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(99.dp),
        color = bgColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .scale(if (isLive) pulseScale else 1f)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MonoLabelStyle,
                color = dotColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EventTypeBadge(
    eventType: LogEventType,
    modifier: Modifier = Modifier
) {
    val telemetry = LocalTelemetryColors.current
    val (fg, bg) = when (eventType) {
        LogEventType.OPENED -> telemetry.opened to telemetry.openedContainer
        LogEventType.CLOSED -> telemetry.closed to telemetry.closedContainer
        LogEventType.SCREEN -> telemetry.screen to telemetry.screenContainer
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = eventType.label,
            style = MonoLabelStyle,
            color = fg,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ServiceSetupBanner(
    status: ServicePermissionStatus,
    isPaused: Boolean,
    onEnableAccessibility: () -> Unit,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = LocalTelemetryColors.current
    val enabled = status.isAccessibilityEnabled
    val accent = when {
        enabled && !isPaused -> telemetry.opened
        enabled && isPaused -> telemetry.screen
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled && !isPaused) accent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        enabled && !isPaused -> Icons.Rounded.CheckCircle
                        enabled && isPaused -> Icons.Rounded.PauseCircle
                        else -> Icons.Rounded.AccessibilityNew
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        enabled && !isPaused -> "Activity Service Active"
                        enabled && isPaused -> "Logging Paused"
                        else -> "Enable Activity Service"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        enabled && !isPaused -> "Recording window transitions to activity_log.txt"
                        enabled && isPaused -> "Service connected — resume to continue logging"
                        else -> "Grant Accessibility access to capture app events locally"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (enabled) {
                Button(
                    onClick = onTogglePause,
                    modifier = Modifier.testTag("toggle_pause_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.PauseCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isPaused) "Resume" else "Pause", maxLines = 1)
                }
            } else {
                Button(
                    onClick = onEnableAccessibility,
                    modifier = Modifier.testTag("enable_accessibility_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Enable", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun MetricStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DisclosureDialog(
    kind: DisclosureKind,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    val isAccessibility = kind == DisclosureKind.ACCESSIBILITY
    val title = if (isAccessibility) {
        "Accessibility Service Disclosure"
    } else {
        "Usage Access Disclosure"
    }
    val body = if (isAccessibility) {
        "AppLogger uses Android's AccessibilityService strictly to detect window state changes " +
            "(app package name and screen class name) so it can log OPENED, CLOSED, and SCREEN events.\n\n" +
            "Window content retrieval is disabled. AppLogger never reads screen text, passwords, or keystrokes. " +
            "All logs are stored exclusively on this device in activity_log.txt and are never uploaded."
    } else {
        "AppLogger uses PACKAGE_USAGE_STATS to query Android's on-device UsageStatsManager and display " +
            "how much foreground time you spend in each app over Today, 24h, or 7 Days.\n\n" +
            "Usage statistics stay strictly on this device and are never transmitted or shared."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isAccessibility) Icons.Rounded.Security else Icons.Rounded.BarChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                modifier = Modifier.testTag("disclosure_accept_button")
            ) {
                Text("Continue to Settings")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("disclosure_cancel_button")
            ) {
                Text("Not Now")
            }
        }
    )
}
