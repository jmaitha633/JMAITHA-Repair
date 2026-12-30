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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.data.local.ChecksumRecordEntity
import com.example.data.model.ChecksumProgress
import com.example.data.model.PrivacyFormatter
import com.example.ui.components.LabCard
import com.example.ui.components.PolicyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLabColors

@Composable
fun FirmwareCentreScreen(
    checksumProgress: ChecksumProgress,
    records: List<ChecksumRecordEntity>,
    onVerifyFile: (uri: Uri, expectedDigest: String, algorithm: String, purpose: String) -> Unit,
    onDeleteRecord: (ChecksumRecordEntity) -> Unit
) {
    val context = LocalContext.current
    val lab = LocalLabColors.current
    var query by remember { mutableStateOf("") }
    var expectedHash by remember { mutableStateOf("") }
    var algorithm by remember { mutableStateOf("SHA-256") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onVerifyFile(uri, expectedHash, algorithm, "FIRMWARE")
        }
    }

    val filtered = OfficialCatalog.firmwareSources.filter {
        query.isBlank() ||
            it.manufacturer.contains(query, ignoreCase = true) ||
            it.models.contains(query, ignoreCase = true) ||
            it.category.contains(query, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Official Firmware Centre",
                subtitle = "Verified manufacturer portals & real SHA-256 file integrity checker"
            )
        }

        // Real On-Device Checksum Verifier
        item {
            LabCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("Firmware File Integrity Verifier", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Pick any downloaded firmware, OTA zip, or Windows ISO using Android's zero-permission file picker to compute its real cryptographic hash locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SHA-256", "SHA-1").forEach { alg ->
                        FilterChip(
                            selected = algorithm == alg,
                            onClick = { algorithm = alg },
                            label = { Text(alg) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = expectedHash,
                    onValueChange = { expectedHash = it },
                    label = { Text("Expected Official Checksum (optional)") },
                    placeholder = { Text("Paste published $algorithm hex...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (checksumProgress.isRunning) {
                    val progress = if (checksumProgress.totalBytes > 0) {
                        (checksumProgress.bytesProcessed.toFloat() / checksumProgress.totalBytes).coerceIn(0f, 1f)
                    } else 0f
                    Text(
                        "Hashing ${checksumProgress.fileName} (${PrivacyFormatter.formatBytes(checksumProgress.bytesProcessed)})",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Button(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("firmware_pick_and_verify_button")
                    ) {
                        Text("Select File & Verify $algorithm")
                    }
                }
            }
        }

        if (records.any { it.purpose == "FIRMWARE" }) {
            item {
                Text("Recent Firmware Verification History", style = MaterialTheme.typography.titleSmall)
            }
            items(records.filter { it.purpose == "FIRMWARE" }.take(5), key = { it.id }) { rec ->
                LabCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.fileName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${rec.algorithm} • ${PrivacyFormatter.formatBytes(rec.fileSizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = rec.status,
                            containerColor = when (rec.status) {
                                "MATCH" -> lab.successContainer
                                "MISMATCH" -> lab.dangerContainer
                                else -> lab.infoContainer
                            },
                            contentColor = when (rec.status) {
                                "MATCH" -> lab.onSuccessContainer
                                "MISMATCH" -> lab.onDangerContainer
                                else -> lab.onInfoContainer
                            }
                        )
                        IconButton(onClick = { onDeleteRecord(rec) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete record", modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        rec.computedDigest,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            PolicyNoticeCard(
                title = "Official Sources Only",
                message = "No unofficial mirrors or fabricated download URLs. Never flash a firmware package unless exact model, hardware variant, and published checksum match."
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search manufacturer or model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.officialUrl }) { src ->
            LabCard {
                Text(src.manufacturer, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${src.category} • ${src.models}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(src.instructions, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    src.verificationNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { openExternalUrl(context, src.officialUrl) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open ${src.officialPortalName}")
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
