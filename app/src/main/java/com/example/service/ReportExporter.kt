package com.example.service

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.AppSettings
import com.example.data.local.DiagnosticLogEntity
import com.example.data.local.RepairJobEntity
import com.example.data.model.PrivacyFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportExporter(private val context: Context) {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    suspend fun exportJobsCsv(
        jobs: List<RepairJobEntity>,
        settings: AppSettings
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "jmaitha_repair_jobs_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.appendLine("Reference,Date,Customer,DeviceType,Manufacturer,Model,Serial/IMEI,Fault,Status,Technician,LaborKES,PartsKES,TotalKES,BackupVerified,Approved,Warranty,Outcome")
        for (j in jobs) {
            val maskedSerial = PrivacyFormatter.maskId(j.serialOrImei, settings.maskSensitiveIds)
            sb.appendLine(
                listOf(
                    j.referenceNumber,
                    dateFmt.format(Date(j.createdAt)),
                    j.customerNameSnapshot,
                    j.deviceType,
                    j.manufacturer,
                    j.model,
                    maskedSerial,
                    j.reportedFault,
                    j.status,
                    j.technicianName,
                    String.format(Locale.US, "%.2f", j.laborChargeKes),
                    String.format(Locale.US, "%.2f", j.partsChargeKes),
                    String.format(Locale.US, "%.2f", j.totalChargeKes),
                    if (j.backupVerified) "Yes" else "No",
                    if (j.customerApproved) "Yes" else "No",
                    j.warrantyNotes,
                    j.outcomeSummary
                ).joinToString(",") { csvEscape(it) }
            )
        }
        file.writeText(sb.toString())
        file
    }

    suspend fun exportJobPdf(
        job: RepairJobEntity,
        logs: List<DiagnosticLogEntity>,
        settings: AppSettings
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeRef = job.referenceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "JMAITHA_Report_$safeRef.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 portrait
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.rgb(13, 23, 35) }
        val accentPaint = Paint().apply { color = Color.rgb(0, 194, 184) }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(159, 176, 199)
            textSize = 10f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(0, 122, 116)
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }

        // Header Banner
        canvas.drawRect(0f, 0f, 595f, 84f, headerBg)
        canvas.drawRect(0f, 84f, 595f, 88f, accentPaint)
        canvas.drawText(settings.shopName.ifBlank { "JMAITHA TECH REPAIR" }, 32f, 38f, titlePaint)
        canvas.drawText("Universal Windows & Android Device Repair Report / Receipt", 32f, 56f, subtitlePaint)
        if (settings.shopPhone.isNotBlank()) {
            canvas.drawText("Contact: ${settings.shopPhone}", 32f, 72f, subtitlePaint)
        }
        canvas.drawText("REF: ${job.referenceNumber}", 420f, 38f, titlePaint.apply { textSize = 12f })
        canvas.drawText(dateFmt.format(Date(job.updatedAt)), 420f, 56f, subtitlePaint)

        var y = 120f
        fun drawRow(label: String, value: String) {
            canvas.drawText(label, 32f, y, labelPaint)
            canvas.drawText(value.take(70), 170f, y, bodyPaint)
            y += 18f
        }

        canvas.drawText("DEVICE & CUSTOMER SUMMARY", 32f, y, sectionPaint)
        y += 8f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 18f

        drawRow("Customer:", job.customerNameSnapshot)
        drawRow("Device Type:", job.deviceType)
        drawRow("Make & Model:", "${job.manufacturer} ${job.model}")
        drawRow(
            "Serial / IMEI:",
            PrivacyFormatter.maskId(job.serialOrImei, settings.maskSensitiveIds)
        )
        drawRow("Status:", job.status)
        drawRow("Technician:", job.technicianName)
        drawRow("Intake Condition:", job.intakeCondition)
        drawRow("Reported Fault:", job.reportedFault)

        y += 12f
        canvas.drawText("SAFETY & VERIFICATION", 32f, y, sectionPaint)
        y += 8f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 18f
        drawRow("Customer Approved:", if (job.customerApproved) "Yes" else "Pending")
        drawRow("Backup Verified:", if (job.backupVerified) "Yes" else "No / Not Performed")
        drawRow("Parts Used:", job.partsUsed.ifBlank { "None" })
        drawRow("Repair Notes:", job.repairNotes.ifBlank { "No notes recorded" })
        drawRow("Outcome:", job.outcomeSummary.ifBlank { "In progress" })
        drawRow("Warranty:", job.warrantyNotes)

        y += 12f
        canvas.drawText("SERVICE CHARGES (KES)", 32f, y, sectionPaint)
        y += 8f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 18f
        drawRow("Labour Charge:", PrivacyFormatter.formatKes(job.laborChargeKes))
        drawRow("Parts Charge:", PrivacyFormatter.formatKes(job.partsChargeKes))
        canvas.drawLine(32f, y - 8f, 340f, y - 8f, linePaint)
        canvas.drawText("TOTAL DUE:", 32f, y + 6f, sectionPaint)
        canvas.drawText(
            PrivacyFormatter.formatKes(job.totalChargeKes),
            170f,
            y + 6f,
            sectionPaint
        )
        y += 28f

        if (logs.isNotEmpty()) {
            canvas.drawText("ATTACHED DIAGNOSTIC LOGS", 32f, y, sectionPaint)
            y += 8f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 16f
            val related = logs.filter { it.jobReference == job.referenceNumber }.take(8)
            val showLogs = if (related.isNotEmpty()) related else logs.take(5)
            for (log in showLogs) {
                if (y > 790f) break
                val line = "[${log.status}] ${log.operationName} (${dateFmt.format(Date(log.timestamp))})"
                canvas.drawText(line.take(88), 32f, y, bodyPaint.apply { textSize = 9.5f })
                y += 14f
            }
        }

        // Footer
        canvas.drawLine(32f, 804f, 563f, 804f, linePaint)
        canvas.drawText(
            "Generated locally by JMAITHA Tech Repair Toolkit. No account passwords or private user data collected.",
            32f,
            820f,
            subtitlePaint.apply { color = Color.rgb(100, 116, 139) }
        )

        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        file
    }

    fun shareFile(file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
