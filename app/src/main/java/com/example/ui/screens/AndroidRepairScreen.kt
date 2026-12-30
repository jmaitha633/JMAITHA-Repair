package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.OfficialCatalog
import com.example.data.model.HostDiagnostics
import com.example.data.model.RepairRunbook
import com.example.data.model.UsbDeviceInfo
import com.example.ui.components.CommandBlock
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LabCard
import com.example.ui.components.PolicyNoticeCard
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.openExternalUrl

@Composable
fun AndroidRepairScreen(
    host: HostDiagnostics,
    usbDevices: List<UsbDeviceInfo>,
    onRunBridgeRunbook: (RepairRunbook) -> Unit
) {
    val context = LocalContext.current
    val adbUsbCount = usbDevices.count { it.hasAdbInterface }
    val fastbootUsbCount = usbDevices.count { it.hasFastbootInterface }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Android Repair & Recovery Centre",
                subtitle = "ADB/Fastboot detection, safe maintenance, and official recovery"
            )
        }

        // Live Android Connection Summary
        item {
            LabCard {
                Text("Live Host & USB Status", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                KeyValueRow("Host Model", "${host.manufacturer} ${host.model}")
                KeyValueRow("Android Version", "${host.androidVersion} (API ${host.sdkInt})")
                KeyValueRow("Developer Options", if (host.developerOptionsEnabled) "Enabled" else "Disabled")
                KeyValueRow("USB Debugging (ADB)", if (host.adbEnabled) "Enabled on host" else "Disabled on host")
                KeyValueRow("USB ADB Devices Detected", "$adbUsbCount")
                KeyValueRow("USB Fastboot Devices Detected", "$fastbootUsbCount")
            }
        }

        // Direct Real Android System Shortcuts
        item {
            LabCard {
                Text("Quick Official System Actions", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { openSystemSettings(context, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("android_open_dev_settings")
                    ) {
                        Icon(Icons.Outlined.DeveloperMode, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dev Options")
                    }
                    FilledTonalButton(
                        onClick = { openSystemSettings(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Storage")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { openSystemSettings(context, Settings.ACTION_DEVICE_INFO_SETTINGS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open About Device & Software Update")
                }
            }
        }

        item {
            PolicyNoticeCard(
                title = "Security & Anti-Theft Policy",
                message = "This toolkit strictly prohibits FRP bypass, Google/Samsung account lock bypass, screen-lock bypass, MDM bypass, and automatic bootloader unlocking. Only official recovery portals are provided.",
                isWarning = true
            )
        }

        items(OfficialCatalog.androidRunbooks, key = { it.id }) { rb ->
            LabCard {
                RiskBadge(riskLevel = rb.riskLevel)
                Spacer(Modifier.height(6.dp))
                Text(rb.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    rb.purpose,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                CommandBlock(command = rb.command)
                Spacer(Modifier.height(10.dp))
                rb.steps.forEachIndexed { i, step ->
                    Text(
                        "${i + 1}. $step",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (rb.bridgeEndpoint != null) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onRunBridgeRunbook(rb) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Query via Companion Bridge")
                    }
                }
                if (rb.id == "and_frp_policy") {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { openExternalUrl(context, "https://accounts.google.com/signin/recovery") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Google Account Recovery")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

private fun openSystemSettings(context: Context, action: String) {
    runCatching {
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
