package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.OfficialCatalog
import com.example.data.model.BridgeState
import com.example.data.model.RepairRunbook
import com.example.service.BridgeCommandResult
import com.example.ui.components.CommandBlock
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LabCard
import com.example.ui.components.PolicyNoticeCard
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLabColors

@Composable
fun WindowsRepairScreen(
    bridgeState: BridgeState,
    isBridgeBusy: Boolean,
    lastBridgeOutput: BridgeCommandResult?,
    onCheckBridge: () -> Unit,
    onRunBridgeRunbook: (RepairRunbook) -> Unit
) {
    val context = LocalContext.current
    val lab = LocalLabColors.current
    var selectedCategory by remember { mutableStateOf("DIAGNOSTICS") }
    var expandedId by remember { mutableStateOf<String?>("win_sysinfo") }
    var confirmRunbook by remember { mutableStateOf<RepairRunbook?>(null) }

    val categories = listOf(
        "DIAGNOSTICS" to "Diagnostics (Stage 2)",
        "REPAIR" to "Guided Repairs",
        "ACCOUNT_RECOVERY" to "Account Recovery"
    )
    val runbooks = OfficialCatalog.windowsRunbooks.filter { it.category == selectedCategory }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Windows 10 / 11 Repair Centre",
                subtitle = "System info, SFC, DISM, SMART disk health, and official recovery"
            )
        }

        // Real Companion Bridge Connection Card
        item {
            LabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Windows Local Companion Bridge",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = when (bridgeState) {
                                is BridgeState.Connected -> "${bridgeState.endpoint} • ${bridgeState.hostOs}"
                                is BridgeState.Offline -> "${bridgeState.endpoint} • ${bridgeState.reason}"
                                BridgeState.Checking -> "Checking localhost/LAN service..."
                                BridgeState.NotConfigured -> "No companion endpoint configured"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = when (bridgeState) {
                            is BridgeState.Connected -> "CONNECTED"
                            BridgeState.Checking -> "CHECKING"
                            else -> "OFFLINE"
                        },
                        containerColor = when (bridgeState) {
                            is BridgeState.Connected -> lab.successContainer
                            BridgeState.Checking -> lab.warningContainer
                            else -> lab.dangerContainer
                        },
                        contentColor = when (bridgeState) {
                            is BridgeState.Connected -> lab.onSuccessContainer
                            BridgeState.Checking -> lab.onWarningContainer
                            else -> lab.onDangerContainer
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onCheckBridge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("windows_check_bridge_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Test Companion Bridge Connection")
                }
            }
        }

        if (lastBridgeOutput != null) {
            item {
                LabCard(containerColor = lab.terminalBg) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BRIDGE OUTPUT • /api/v1/${lastBridgeOutput.endpoint}",
                            style = MaterialTheme.typography.labelSmall,
                            color = lab.terminalText
                        )
                        StatusPill(
                            label = lastBridgeOutput.status,
                            containerColor = if (lastBridgeOutput.success) lab.successContainer else lab.dangerContainer,
                            contentColor = if (lastBridgeOutput.success) lab.onSuccessContainer else lab.onDangerContainer
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = lastBridgeOutput.output.take(1600),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = lab.terminalText
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("windows_tab_${key.lowercase()}")
                    )
                }
            }
        }

        if (selectedCategory == "ACCOUNT_RECOVERY") {
            item {
                PolicyNoticeCard(
                    title = "Official Account Recovery Only",
                    message = "JMAITHA Tech Repair NEVER bypasses Windows passwords, BitLocker encryption, or organisation MDM controls, and NEVER extracts password hashes."
                )
            }
            item {
                OutlinedButton(
                    onClick = { openExternalUrl(context, "https://account.live.com/password/reset") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Official Microsoft Password Reset Portal")
                }
            }
        }

        if (selectedCategory == "REPAIR") {
            item {
                PolicyNoticeCard(
                    title = "Pre-Repair Safety Check",
                    message = "Always confirm AC power is connected, verify disk SMART health is healthy, and create a backup / System Restore Point before running component or filesystem repairs.",
                    isWarning = true
                )
            }
        }

        items(runbooks, key = { it.id }) { runbook ->
            val expanded = expandedId == runbook.id
            LabCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        RiskBadge(riskLevel = runbook.riskLevel)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = runbook.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = runbook.purpose,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { expandedId = if (expanded) null else runbook.id }
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (expanded) "Collapse" else "Expand"
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                CommandBlock(command = runbook.command)

                Spacer(Modifier.height(8.dp))
                KeyValueRow("Expected Duration", runbook.expectedDuration)
                KeyValueRow("Administrator Required", if (runbook.requiresAdmin) "Yes (Elevated)" else "No (Standard)")
                KeyValueRow("Backup Recommended", if (runbook.backupRecommended) "YES — before running" else "Not required")

                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Procedure Steps",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        runbook.steps.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Expected Outcome: ${runbook.expectedOutcome}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (runbook.bridgeEndpoint != null) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { confirmRunbook = runbook },
                        enabled = !isBridgeBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_${runbook.id}")
                    ) {
                        if (isBridgeBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Running...")
                        } else {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run via Connected Bridge")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    confirmRunbook?.let { rb ->
        AlertDialog(
            onDismissRequest = { confirmRunbook = null },
            title = { Text("Confirm Diagnostic Operation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = rb.title,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "This invokes the allowlisted bridge endpoint /api/v1/${rb.bridgeEndpoint} on your configured Windows companion service. Risk: ${rb.riskLevel.label}. Expected duration: ${rb.expectedDuration}.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (bridgeState !is BridgeState.Connected) {
                        Text(
                            text = "Note: Bridge is currently offline, so the request will report an honest connection failure without simulating results.",
                            style = MaterialTheme.typography.bodySmall,
                            color = lab.warning
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRunbook = null
                        onRunBridgeRunbook(rb)
                    }
                ) {
                    Text("Execute Allowlisted Check")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRunbook = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
