package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String,
    val email: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "repair_jobs",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("customerId"), Index(value = ["referenceNumber"], unique = true)]
)
data class RepairJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val referenceNumber: String,
    val customerId: Long? = null,
    val customerNameSnapshot: String,
    val deviceType: String, // "ANDROID" or "WINDOWS"
    val manufacturer: String,
    val model: String,
    val serialOrImei: String = "",
    val intakeCondition: String,
    val reportedFault: String,
    val technicianName: String,
    val status: String, // "INTAKE", "DIAGNOSING", "AWAITING_APPROVAL", "REPAIRING", "TESTING", "READY", "COLLECTED"
    val repairNotes: String = "",
    val partsUsed: String = "",
    val laborChargeKes: Double = 0.0,
    val partsChargeKes: Double = 0.0,
    val customerApproved: Boolean = false,
    val backupVerified: Boolean = false,
    val warrantyNotes: String = "30 days software service warranty",
    val outcomeSummary: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val totalChargeKes: Double get() = laborChargeKes + partsChargeKes
}

@Entity(tableName = "diagnostic_logs")
data class DiagnosticLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobReference: String = "",
    val source: String, // "ANDROID_HOST", "USB_SCANNER", "LOCAL_BRIDGE", "INTEGRITY_CHECK"
    val category: String,
    val operationName: String,
    val commandUsed: String = "",
    val status: String, // "OK", "WARNING", "ERROR", "INFO"
    val outputText: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "checksum_records")
data class ChecksumRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val fileSizeBytes: Long,
    val algorithm: String, // "SHA-256" or "SHA-1"
    val computedDigest: String,
    val expectedDigest: String = "",
    val status: String, // "MATCH", "MISMATCH", "COMPUTED"
    val purpose: String, // "FIRMWARE", "DRIVER", "BACKUP"
    val timestamp: Long = System.currentTimeMillis()
)
