package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.catalog.OfficialCatalog
import com.example.data.local.AppSettings
import com.example.ui.components.CommandBlock
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LabCard
import com.example.ui.components.PolicyNoticeCard
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    settings: AppSettings,
    isEndpointPrivate: (String) -> Boolean,
    onSaveSettings: (
        technicianName: String,
        shopName: String,
        shopPhone: String,
        maskSensitiveIds: Boolean,
        bridgeBaseUrl: String,
        bridgeSessionToken: String
    ) -> Unit,
    onSetTheme: (ThemeMode) -> Unit
) {
    var techName by remember(settings.technicianName) { mutableStateOf(settings.technicianName) }
    var shopName by remember(settings.shopName) { mutableStateOf(settings.shopName) }
    var shopPhone by remember(settings.shopPhone) { mutableStateOf(settings.shopPhone) }
    var maskIds by remember(settings.maskSensitiveIds) { mutableStateOf(settings.maskSensitiveIds) }
    var bridgeUrl by remember(settings.bridgeBaseUrl) { mutableStateOf(settings.bridgeBaseUrl) }
    var bridgeToken by remember(settings.bridgeSessionToken) { mutableStateOf(settings.bridgeSessionToken) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Settings, Bridge & Security",
                subtitle = "Local preferences, command allowlist & USB portable deployment notes"
            )
        }

        // Theme Selector
        item {
            LabCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.DARK to "Dark Lab",
                        ThemeMode.LIGHT to "Light Lab",
                        ThemeMode.SYSTEM to "System"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetTheme(mode) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Operator & Shop Profile
        item {
            LabCard {
                Text("Technician & Shop Profile (Receipts)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("Workshop Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = techName,
                    onValueChange = { techName = it },
                    label = { Text("Technician / Operator ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = shopPhone,
                    onValueChange = { shopPhone = it },
                    label = { Text("Shop Contact Phone (shown on PDF receipts)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Mask serial / IMEI in UI & reports",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = maskIds, onCheckedChange = { maskIds = it })
                }
            }
        }

        // Companion Bridge Settings
        item {
            LabCard {
                Text("Local Companion Bridge (Optional)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Connect to the included desktop-companion Node.js service (port 4720) running locally on a Windows PC to run allowlisted SFC, DISM, and ADB checks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = bridgeUrl,
                    onValueChange = { bridgeUrl = it },
                    label = { Text("Bridge Base URL") },
                    placeholder = { Text("http://127.0.0.1:4720") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bridgeToken,
                    onValueChange = { bridgeToken = it },
                    label = { Text("Session Bearer Token") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (bridgeUrl.isNotBlank() && !isEndpointPrivate(bridgeUrl)) {
                    Spacer(Modifier.height(8.dp))
                    PolicyNoticeCard(
                        title = "Non-Private HTTP Warning",
                        message = "Never expose the repair service to the public internet. Use http://127.0.0.1:4720, private LAN, or HTTPS.",
                        isWarning = true
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveSettings(techName, shopName, shopPhone, maskIds, bridgeUrl, bridgeToken)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_save_button")
                ) {
                    Text("Save Settings & Re-Check Bridge")
                }
            }
        }

        // Security Allowlist Viewer
        item {
            SectionHeader(
                title = "Security Command Allowlist",
                subtitle = "Zero arbitrary shell execution permitted"
            )
        }

        items(OfficialCatalog.allowlistedOperations, key = { it.key }) { op ->
            LabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(op.scope, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    RiskBadge(riskLevel = op.riskLevel)
                }
                Spacer(Modifier.height(4.dp))
                Text(op.key, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                CommandBlock(command = op.commandTemplate, label = "EXECUTION TEMPLATE")
                Spacer(Modifier.height(6.dp))
                Text(
                    op.reasonAllowed,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Portable USB Structure Reference
        item {
            LabCard {
                Text("Portable USB Folder Layout (Windows Companion)", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                CommandBlock(
                    command = """
JMAITHA-TECH-REPAIR/
├── JmaithaTechRepair.exe
├── app/  (Electron UI + preload)
├── service/ (localhost:4720 Node.js API)
├── android-platform-tools/ (adb, fastboot)
├── drivers/  firmware/  backups/
├── reports/  logs/  config/
                    """.trimIndent(),
                    label = "USB PORTABLE STRUCTURE"
                )
                Spacer(Modifier.height(8.dp))
                KeyValueRow("Native Android Storage", "SQLite (Room) — offline-first")
                KeyValueRow("Default Currency", "KES (Kenyan Shilling)")
                KeyValueRow("Pass/FRP Bypass", "Permanently Disabled")
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
