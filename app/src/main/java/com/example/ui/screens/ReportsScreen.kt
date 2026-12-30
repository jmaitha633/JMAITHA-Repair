package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DiagnosticLogEntity
import com.example.data.local.RepairJobEntity
import com.example.data.model.PrivacyFormatter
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
fun ReportsScreen(
    jobs: List<RepairJobEntity>,
    logs: List<DiagnosticLogEntity>,
    onExportAllCsv: () -> Unit,
    onExportJobPdf: (RepairJobEntity) -> Unit,
    onClearLogs: () -> Unit
) {
    val lab = LocalLabColors.current
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    val totalRevenueKes = jobs.sumOf { it.totalChargeKes }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Reports & Export",
                subtitle = "Privacy-masked CSV exports & printable A4 PDF repair receipts"
            )
        }

        item {
            LabCard {
                Text("Shop Summary", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                KeyValueRow("Total Repair Jobs", "${jobs.size}")
                KeyValueRow("Completed / Ready", "${jobs.count { it.status == "READY" || it.status == "COLLECTED" }}")
                KeyValueRow("Diagnostic Logs", "${logs.size}")
                KeyValueRow("Total Billed (KES)", PrivacyFormatter.formatKes(totalRevenueKes))
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onExportAllCsv,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reports_export_csv_button")
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export All Repair Jobs to CSV")
                }
            }
        }

        if (jobs.isNotEmpty()) {
            item {
                Text("Per-Job Printable PDF Reports", style = MaterialTheme.typography.titleSmall)
            }
            items(jobs.take(5), key = { "pdf_${it.id}" }) { job ->
                LabCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${job.referenceNumber} • ${job.manufacturer} ${job.model}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { onExportJobPdf(job) }) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Local Diagnostic Log Archive",
                subtitle = "${logs.size} recorded entries",
                trailing = {
                    if (logs.isNotEmpty()) {
                        IconButton(onClick = onClearLogs) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear diagnostic logs")
                        }
                    }
                }
            )
        }

        if (logs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Assessment,
                    title = "No Diagnostic Reports Recorded",
                    description = "Run a host scan, USB check, SHA-256 verification, or companion bridge diagnostic to build your report log."
                )
            }
        } else {
            items(logs.take(25), key = { "log_${it.id}" }) { log ->
                LabCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(log.operationName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(
                            label = log.status,
                            containerColor = when (log.status) {
                                "OK" -> lab.successContainer
                                "WARNING" -> lab.warningContainer
                                "ERROR" -> lab.dangerContainer
                                else -> lab.infoContainer
                            },
                            contentColor = when (log.status) {
                                "OK" -> lab.onSuccessContainer
                                "WARNING" -> lab.onWarningContainer
                                "ERROR" -> lab.onDangerContainer
                                else -> lab.onInfoContainer
                            }
                        )
                    }
                    Text(
                        "${log.source} • ${fmt.format(Date(log.timestamp))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        log.outputText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
