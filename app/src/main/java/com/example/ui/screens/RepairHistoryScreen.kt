package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.RepairJobEntity
import com.example.data.model.PrivacyFormatter
import com.example.data.model.RepairJobStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LabCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLabColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RepairHistoryScreen(
    jobs: List<RepairJobEntity>,
    maskSensitiveIds: Boolean,
    onUpdateJob: (RepairJobEntity) -> Unit,
    onDeleteJob: (RepairJobEntity) -> Unit,
    onExportPdf: (RepairJobEntity) -> Unit
) {
    val lab = LocalLabColors.current
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    var editingJob by remember { mutableStateOf<RepairJobEntity?>(null) }
    var filterStatus by remember { mutableStateOf("ALL") }

    val filtered = if (filterStatus == "ALL") jobs else jobs.filter { it.status == filterStatus }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Repair Session History",
                subtitle = "Tracked repair tickets with KES billing & PDF receipts"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterStatus == "ALL",
                        onClick = { filterStatus = "ALL" },
                        label = { Text("All (${jobs.size})") }
                    )
                }
                items(RepairJobStatus.entries) { st ->
                    FilterChip(
                        selected = filterStatus == st.name,
                        onClick = { filterStatus = st.name },
                        label = { Text(st.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.History,
                    title = "No Repair Sessions Logged",
                    description = "Open Customer Management to register a device intake and track diagnostics, parts, KES billing, and collection."
                )
            }
        } else {
            items(filtered, key = { it.id }) { job ->
                LabCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.referenceNumber, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text("${job.manufacturer} ${job.model} (${job.deviceType})", style = MaterialTheme.typography.titleSmall)
                        }
                        StatusPill(
                            label = job.status.replace("_", " "),
                            containerColor = when (job.status) {
                                "READY", "COLLECTED" -> lab.successContainer
                                "AWAITING_APPROVAL" -> lab.warningContainer
                                else -> lab.infoContainer
                            },
                            contentColor = when (job.status) {
                                "READY", "COLLECTED" -> lab.onSuccessContainer
                                "AWAITING_APPROVAL" -> lab.onWarningContainer
                                else -> lab.onInfoContainer
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    KeyValueRow("Customer", job.customerNameSnapshot)
                    KeyValueRow("Serial / IMEI", PrivacyFormatter.maskId(job.serialOrImei, maskSensitiveIds), monoValue = true)
                    KeyValueRow("Reported Fault", job.reportedFault)
                    KeyValueRow("Updated", fmt.format(Date(job.updatedAt)))
                    KeyValueRow("Total Charge", PrivacyFormatter.formatKes(job.totalChargeKes))
                    KeyValueRow(
                        "Safety Flags",
                        "Backup: ${if (job.backupVerified) "Verified" else "No"} • Approved: ${if (job.customerApproved) "Yes" else "Pending"}"
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { editingJob = job },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Update")
                        }
                        Button(
                            onClick = { onExportPdf(job) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF")
                        }
                        IconButton(onClick = { onDeleteJob(job) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete job", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    editingJob?.let { current ->
        EditJobDialog(
            job = current,
            onDismiss = { editingJob = null },
            onSave = { updated ->
                onUpdateJob(updated)
                editingJob = null
            }
        )
    }
}

@Composable
private fun EditJobDialog(
    job: RepairJobEntity,
    onDismiss: () -> Unit,
    onSave: (RepairJobEntity) -> Unit
) {
    var status by remember { mutableStateOf(job.status) }
    var notes by remember { mutableStateOf(job.repairNotes) }
    var parts by remember { mutableStateOf(job.partsUsed) }
    var outcome by remember { mutableStateOf(job.outcomeSummary) }
    var approved by remember { mutableStateOf(job.customerApproved) }
    var backupOk by remember { mutableStateOf(job.backupVerified) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update ${job.referenceNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Status", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RepairJobStatus.entries) { st ->
                        FilterChip(
                            selected = status == st.name,
                            onClick = { status = st.name },
                            label = { Text(st.label) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = approved, onCheckedChange = { approved = it })
                    Text("Customer approved repair & charges", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = backupOk, onCheckedChange = { backupOk = it })
                    Text("Backup completed & verified", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Repair Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = parts,
                    onValueChange = { parts = it },
                    label = { Text("Parts Used") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = outcome,
                    onValueChange = { outcome = it },
                    label = { Text("Outcome / Follow-up Recommendations") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        job.copy(
                            status = status,
                            repairNotes = notes,
                            partsUsed = parts,
                            outcomeSummary = outcome,
                            customerApproved = approved,
                            backupVerified = backupOk
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
