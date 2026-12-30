package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.LaptopWindows
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChecksumRecordEntity
import com.example.data.local.DiagnosticLogEntity
import com.example.data.local.RepairJobEntity
import com.example.data.model.BridgeState
import com.example.data.model.HostDiagnostics
import com.example.data.model.NavDestination
import com.example.data.model.PrivacyFormatter
import com.example.data.model.UsbDeviceInfo
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LabCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLabColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    host: HostDiagnostics,
    usbDevices: List<UsbDeviceInfo>,
    bridgeState: BridgeState,
    jobs: List<RepairJobEntity>,
    logs: List<DiagnosticLogEntity>,
    checksums: List<ChecksumRecordEntity>,
    onRefreshHost: () -> Unit,
    onCheckBridge: () -> Unit,
    onNavigate: (NavDestination) -> Unit
) {
    val lab = LocalLabColors.current
    val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                Image(
                    painter = painterResource(R.drawable.hero_diagnostics_banner_1798633524102),
                    contentDescription = "JMAITHA Tech Repair diagnostics workbench",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xF00A101D),
                                    Color(0xCC0D1723),
                                    Color(0x660A101D)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = "TOOLKIT v1.0 • STAGE 1+2",
                            containerColor = Color(0xCC073A3D),
                            contentColor = Color(0xFF7AF2EB)
                        )
                        StatusPill(
                            label = if (host.networkStatus.startsWith("Offline")) "OFFLINE MODE" else "ONLINE",
                            containerColor = if (host.networkStatus.startsWith("Offline")) {
                                Color(0xCC3E2908)
                            } else {
                                Color(0xCC0A3327)
                            },
                            contentColor = if (host.networkStatus.startsWith("Offline")) {
                                Color(0xFFFDE68A)
                            } else {
                                Color(0xFFA7F3D0)
                            }
                        )
                    }
                    Column {
                        Text(
                            text = "JMAITHA TECH REPAIR",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Real host telemetry, USB scanner, Windows & Android servicing runbooks, and verified checksums.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD0DCEB),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Live Service Status Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Usb,
                    title = "USB Devices",
                    value = "${usbDevices.size}",
                    subtitle = if (host.usbHostSupported) "OTG Host Ready" else "Host Unsupported",
                    accentColor = if (usbDevices.isNotEmpty()) lab.success else lab.info,
                    onClick = { onNavigate(NavDestination.DEVICE_SCAN) }
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.LaptopWindows,
                    title = "PC Bridge",
                    value = when (bridgeState) {
                        is BridgeState.Connected -> "Online"
                        BridgeState.Checking -> "Checking"
                        else -> "Offline"
                    },
                    subtitle = when (bridgeState) {
                        is BridgeState.Connected -> bridgeState.hostOs
                        is BridgeState.Offline -> "Tap to retry"
                        BridgeState.Checking -> "Connecting..."
                        BridgeState.NotConfigured -> "Not configured"
                    },
                    accentColor = when (bridgeState) {
                        is BridgeState.Connected -> lab.success
                        BridgeState.Checking -> lab.warning
                        else -> lab.danger
                    },
                    onClick = { onCheckBridge() }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.PhoneAndroid,
                    title = "Active Jobs",
                    value = "${jobs.count { it.status != "COLLECTED" }}",
                    subtitle = "${jobs.size} total logged",
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onNavigate(NavDestination.REPAIR_HISTORY) }
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.VerifiedUser,
                    title = "Verified Files",
                    value = "${checksums.count { it.status == "MATCH" }}",
                    subtitle = "${checksums.size} checksums",
                    accentColor = lab.warning,
                    onClick = { onNavigate(NavDestination.FIRMWARE_CENTRE) }
                )
            }
        }

        // Real Host Android Device Snapshot
        item {
            SectionHeader(
                title = "Live Host Device Telemetry",
                subtitle = if (host.capturedAtMillis > 0) {
                    "Captured at ${timeFmt.format(Date(host.capturedAtMillis))} • real OS readouts"
                } else {
                    "Reading device hardware sensors..."
                },
                trailing = {
                    OutlinedButton(
                        onClick = onRefreshHost,
                        modifier = Modifier.testTag("dashboard_refresh_host_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh telemetry",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Scan")
                    }
                }
            )
        }

        item {
            LabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${host.manufacturer.uppercase()} ${host.model}".trim()
                                .ifBlank { "Android Host" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Android ${host.androidVersion} (API ${host.sdkInt}) • Patch ${host.securityPatch}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = if (host.adbEnabled) "ADB ON" else "ADB OFF",
                        containerColor = if (host.adbEnabled) lab.warningContainer else lab.successContainer,
                        contentColor = if (host.adbEnabled) lab.onWarningContainer else lab.onSuccessContainer
                    )
                }

                Spacer(Modifier.height(14.dp))

                // RAM Progress
                val ramUsed = (host.ramTotalBytes - host.ramAvailableBytes).coerceAtLeast(0L)
                val ramFraction = if (host.ramTotalBytes > 0) {
                    (ramUsed.toFloat() / host.ramTotalBytes.toFloat()).coerceIn(0f, 1f)
                } else 0f
                UsageBarRow(
                    icon = Icons.Outlined.Memory,
                    label = "RAM Memory",
                    detail = "${PrivacyFormatter.formatBytes(host.ramAvailableBytes)} free of ${PrivacyFormatter.formatBytes(host.ramTotalBytes)}",
                    fraction = ramFraction,
                    tint = if (ramFraction > 0.85f) lab.danger else MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.height(10.dp))

                // Storage Progress
                val stUsed = (host.storageTotalBytes - host.storageAvailableBytes).coerceAtLeast(0L)
                val stFraction = if (host.storageTotalBytes > 0) {
                    (stUsed.toFloat() / host.storageTotalBytes.toFloat()).coerceIn(0f, 1f)
                } else 0f
                UsageBarRow(
                    icon = Icons.Rounded.Storage,
                    label = "Internal Storage",
                    detail = "${PrivacyFormatter.formatBytes(host.storageAvailableBytes)} free of ${PrivacyFormatter.formatBytes(host.storageTotalBytes)}",
                    fraction = stFraction,
                    tint = if (stFraction > 0.88f) lab.warning else lab.info
                )

                Spacer(Modifier.height(12.dp))

                KeyValueRow("Battery", if (host.batteryPercent >= 0) "${host.batteryPercent}% • ${host.batteryHealth} • ${host.batteryTempCelsius}°C (${host.batteryPluggedSource})" else "Unavailable")
                KeyValueRow("Network", "${host.networkStatus}${if (host.networkMetered) " (Metered)" else ""}")
                KeyValueRow("Display", "${host.displayResolution} @ ${host.displayRefreshHz.toInt()} Hz (${host.displayDensityDpi} dpi)")
                KeyValueRow("CPU ABIs / Sensors", "${host.supportedAbis} • ${host.sensorCount} sensors")
                KeyValueRow("System Uptime", "${host.uptimeMinutes / 60}h ${host.uptimeMinutes % 60}m")
                KeyValueRow("Build ID", host.buildId, monoValue = true)
            }
        }

        // Quick Launch Toolkit Grid
        item {
            SectionHeader(
                title = "Repair Centres & Tools",
                subtitle = "Navigate directly to servicing modules"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.LaptopWindows,
                        title = "Windows Centre",
                        subtitle = "SFC, DISM, SMART & WinRE",
                        onClick = { onNavigate(NavDestination.WINDOWS_REPAIR) }
                    )
                    QuickModuleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.PhoneAndroid,
                        title = "Android Centre",
                        subtitle = "ADB, Fastboot & recovery",
                        onClick = { onNavigate(NavDestination.ANDROID_REPAIR) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.SystemUpdateAlt,
                        title = "Firmware & Hash",
                        subtitle = "Official links & SHA-256",
                        onClick = { onNavigate(NavDestination.FIRMWARE_CENTRE) }
                    )
                    QuickModuleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.Backup,
                        title = "Backup & Verify",
                        subtitle = "Check space & integrity",
                        onClick = { onNavigate(NavDestination.BACKUP_RESTORE) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickModuleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.People,
                        title = "Customers (KES)",
                        subtitle = "Intake & job tickets",
                        onClick = { onNavigate(NavDestination.CUSTOMERS) }
                    )
                    QuickModuleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Outlined.Usb,
                        title = "USB Scanner",
                        subtitle = "Live OTG bus monitor",
                        onClick = { onNavigate(NavDestination.DEVICE_SCAN) }
                    )
                }
            }
        }

        // Recent Real Logs
        item {
            SectionHeader(
                title = "Recent Diagnostic Activity",
                subtitle = "Real persisted SQLite operation logs",
                trailing = {
                    if (logs.isNotEmpty()) {
                        FilledTonalButton(onClick = { onNavigate(NavDestination.REPORTS) }) {
                            Text("Reports")
                        }
                    }
                }
            )
        }

        if (logs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Build,
                    title = "No Diagnostic Logs Yet",
                    description = "Tap Scan above to record your first real hardware snapshot, or connect a USB device or local Windows bridge.",
                    action = {
                        Button(
                            onClick = onRefreshHost,
                            modifier = Modifier.testTag("empty_logs_scan_button")
                        ) {
                            Text("Run Host Snapshot")
                        }
                    }
                )
            }
        } else {
            items(logs.take(4).size) { idx ->
                val log = logs[idx]
                LabCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (log.status == "OK") Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = log.status,
                                tint = when (log.status) {
                                    "OK" -> lab.success
                                    "WARNING" -> lab.warning
                                    "ERROR" -> lab.danger
                                    else -> lab.info
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = log.operationName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = timeFmt.format(Date(log.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = log.outputText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Honest Bridge Architecture Footer
        item {
            LabCard(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Windows Companion Bridge",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Android runs host diagnostics, USB scanning, checksum verification, and repair tracking natively. To run SFC/DISM or ADB remotely on a Windows PC, connect the included localhost Node.js companion service in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onNavigate(NavDestination.SETTINGS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Configure Bridge & Security Allowlist")
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, LocalLabColors.current.hairline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UsageBarRow(
    icon: ImageVector,
    label: String,
    detail: String,
    fraction: Float,
    tint: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
                Text(text = label, style = MaterialTheme.typography.labelLarge)
            }
            Text(
                text = "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = tint,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickModuleCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, LocalLabColors.current.hairline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
