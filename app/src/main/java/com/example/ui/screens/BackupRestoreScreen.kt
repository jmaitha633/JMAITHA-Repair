package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ChecksumRecordEntity
import com.example.data.model.ChecksumProgress
import com.example.data.model.HostDiagnostics
import com.example.data.model.PrivacyFormatter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LabCard
import com.example.ui.components.PolicyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLabColors

@Composable
fun BackupRestoreScreen(
    host: HostDiagnostics,
    checksumProgress: ChecksumProgress,
    records: List<ChecksumRecordEntity>,
    onVerifyBackupFile: (uri: Uri, expectedDigest: String, algorithm: String, purpose: String) -> Unit,
    onDeleteRecord: (ChecksumRecordEntity) -> Unit
) {
    val lab = LocalLabColors.current
    val backupRecords = records.filter { it.purpose == "BACKUP" }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onVerifyBackupFile(uri, "", "SHA-256", "BACKUP")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Backup & Integrity Verification",
                subtitle = "Storage check, pre-repair warnings, and SHA-256 backup manifest"
            )
        }

        item {
            PolicyNoticeCard(
                title = "Before Any High-Impact Repair",
                message = "Factory reset, bootloader unlocking, clean OS reinstall, and firmware flashing can permanently erase user data. Never report a backup as complete until verified readable and checksummed.",
                isWarning = true
            )
        }

        item {
            LabCard {
                Text("Available Host Storage", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                val fraction = if (host.storageTotalBytes > 0) {
                    ((host.storageTotalBytes - host.storageAvailableBytes).toFloat() / host.storageTotalBytes)
                        .coerceIn(0f, 1f)
                } else 0f
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                KeyValueRow("Free Space", PrivacyFormatter.formatBytes(host.storageAvailableBytes))
                KeyValueRow("Total Space", PrivacyFormatter.formatBytes(host.storageTotalBytes))
                Spacer(Modifier.height(10.dp))
                if (checksumProgress.isRunning) {
                    Text("Calculating backup SHA-256 for ${checksumProgress.fileName}...", style = MaterialTheme.typography.bodySmall)
                } else {
                    Button(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_verify_file_button")
                    ) {
                        Text("Select Backup Archive & Record SHA-256")
                    }
                }
            }
        }

        item {
            LabCard {
                Text("Recommended Backup Checklist", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                listOf(
                    "Confirm customer ownership & obtain explicit consent before accessing files.",
                    "Check free destination space exceeds source data size by at least 20%.",
                    "Windows: copy Documents, Desktop, Pictures, Downloads & browser bookmarks (never rely on memory).",
                    "Android: verify Google One / manufacturer cloud backup OR copy accessible media over MTP.",
                    "Record the archive SHA-256 hash below so corruption can be caught before restoring."
                ).forEachIndexed { idx, step ->
                    Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Text("Verified Backup Manifest (${backupRecords.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (backupRecords.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Backup,
                    title = "No Backup Hashes Logged",
                    description = "Select a backup archive above to compute and record its real SHA-256 checksum locally."
                )
            }
        } else {
            items(backupRecords, key = { it.id }) { rec ->
                LabCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.fileName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                PrivacyFormatter.formatBytes(rec.fileSizeBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = "RECORDED",
                            containerColor = lab.successContainer,
                            contentColor = lab.onSuccessContainer
                        )
                        IconButton(onClick = { onDeleteRecord(rec) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete backup hash", modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "SHA-256: ${rec.computedDigest}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
