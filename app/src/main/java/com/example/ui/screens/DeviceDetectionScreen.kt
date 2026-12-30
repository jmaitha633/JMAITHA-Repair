package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.HostDiagnostics
import com.example.data.model.PrivacyFormatter
import com.example.data.model.UsbDeviceInfo
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LabCard
import com.example.ui.components.PolicyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLabColors

@Composable
fun DeviceDetectionScreen(
    host: HostDiagnostics,
    devices: List<UsbDeviceInfo>,
    lastEventMessage: String,
    maskSensitiveIds: Boolean,
    onRescan: () -> Unit,
    onRequestPermission: (String) -> Unit
) {
    val lab = LocalLabColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Live USB Host Scanner",
                subtitle = "Genuine Android UsbManager bus enumeration",
                trailing = {
                    Button(
                        onClick = onRescan,
                        modifier = Modifier.testTag("usb_rescan_button")
                    ) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "Rescan USB bus",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Rescan")
                    }
                }
            )
        }

        item {
            LabCard {
                KeyValueRow(
                    "USB Host (OTG)",
                    if (host.usbHostSupported) "Supported by hardware" else "Not supported on this device"
                )
                KeyValueRow("Attached Devices", "${devices.size}")
                KeyValueRow("Last Bus Event", lastEventMessage)
            }
        }

        if (!host.usbHostSupported) {
            item {
                PolicyNoticeCard(
                    title = "USB Host Feature Unavailable",
                    message = "This Android device or emulator does not expose android.hardware.usb.host. Use a physical OTG-capable Android phone/tablet or connect the Windows Desktop Companion Service.",
                    isWarning = true
                )
            }
        }

        item {
            PolicyNoticeCard(
                title = "Real Detection Guarantee",
                message = "Devices appear here ONLY when physically detected on the Android USB bus. ADB interface (Class 0xFF / Subclass 0x42 / Protocol 0x01) and Fastboot (Protocol 0x03) are identified automatically."
            )
        }

        if (devices.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Usb,
                    title = "No USB Devices Attached",
                    description = "Connect a smartphone, USB flash drive, or hub via an OTG adapter to inspect its real Vendor ID, Product ID, interface classes, and ADB/Fastboot capability.",
                    action = {
                        OutlinedButton(onClick = onRescan) {
                            Text("Check USB Bus Again")
                        }
                    }
                )
            }
        } else {
            items(devices, key = { it.deviceName }) { dev ->
                LabCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dev.productName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = dev.manufacturerName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = when {
                                dev.hasAdbInterface -> "ADB MODE"
                                dev.hasFastbootInterface -> "FASTBOOT"
                                dev.hasMassStorageInterface -> "STORAGE"
                                else -> dev.deviceClassLabel.uppercase()
                            },
                            containerColor = when {
                                dev.hasAdbInterface -> lab.successContainer
                                dev.hasFastbootInterface -> lab.warningContainer
                                else -> lab.infoContainer
                            },
                            contentColor = when {
                                dev.hasAdbInterface -> lab.onSuccessContainer
                                dev.hasFastbootInterface -> lab.onWarningContainer
                                else -> lab.onInfoContainer
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    KeyValueRow("VID / PID", "${dev.vendorHex} / ${dev.productHex}", monoValue = true)
                    KeyValueRow("Device Path", dev.deviceName, monoValue = true)
                    KeyValueRow("Interfaces", "${dev.interfaceCount}")
                    KeyValueRow(
                        "Serial Number",
                        if (dev.hasPermission) PrivacyFormatter.maskId(dev.serialNumber, maskSensitiveIds)
                        else "Hidden until USB permission granted",
                        monoValue = true
                    )

                    if (!dev.hasPermission) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onRequestPermission(dev.deviceName) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Request USB Permission")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
