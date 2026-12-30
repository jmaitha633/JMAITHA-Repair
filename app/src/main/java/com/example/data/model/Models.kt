package com.example.data.model

enum class NavDestination(val title: String, val shortLabel: String) {
    DASHBOARD("Dashboard", "Home"),
    DEVICE_SCAN("Device Detection", "USB"),
    WINDOWS_REPAIR("Windows Repair", "Windows"),
    ANDROID_REPAIR("Android Repair", "Android"),
    FIRMWARE_CENTRE("Firmware Centre", "Firmware"),
    DRIVER_CENTRE("Driver Centre", "Drivers"),
    BACKUP_RESTORE("Backup & Restore", "Backup"),
    CUSTOMERS("Customer Management", "Customers"),
    REPAIR_HISTORY("Repair History", "History"),
    REPORTS("Reports & Export", "Reports"),
    SETTINGS("Settings & Security", "Settings")
}

enum class RiskLevel(val label: String) {
    SAFE("Read-Only / Safe"),
    LOW("Low Impact"),
    CAUTION("Caution — Restart / Reset"),
    HIGH("High Impact — Backup Required")
}

data class HostDiagnostics(
    val capturedAtMillis: Long = 0L,
    val manufacturer: String = "",
    val brand: String = "",
    val model: String = "",
    val device: String = "",
    val hardware: String = "",
    val board: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val buildId: String = "",
    val securityPatch: String = "",
    val supportedAbis: String = "",
    val ramTotalBytes: Long = 0L,
    val ramAvailableBytes: Long = 0L,
    val ramLowMemory: Boolean = false,
    val storageTotalBytes: Long = 0L,
    val storageAvailableBytes: Long = 0L,
    val batteryPercent: Int = -1,
    val batteryCharging: Boolean = false,
    val batteryPluggedSource: String = "Unknown",
    val batteryHealth: String = "Unknown",
    val batteryTempCelsius: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val batteryTech: String = "Unknown",
    val networkStatus: String = "Offline",
    val networkMetered: Boolean = false,
    val displayResolution: String = "",
    val displayDensityDpi: Int = 0,
    val displayRefreshHz: Float = 0f,
    val sensorCount: Int = 0,
    val usbHostSupported: Boolean = false,
    val uptimeMinutes: Long = 0L,
    val developerOptionsEnabled: Boolean = false,
    val adbEnabled: Boolean = false
)

data class UsbDeviceInfo(
    val deviceName: String,
    val vendorId: Int,
    val productId: Int,
    val manufacturerName: String,
    val productName: String,
    val serialNumber: String,
    val deviceClassLabel: String,
    val interfaceCount: Int,
    val hasAdbInterface: Boolean,
    val hasFastbootInterface: Boolean,
    val hasMassStorageInterface: Boolean,
    val hasPermission: Boolean,
    val vendorHex: String,
    val productHex: String
)

sealed interface BridgeState {
    data object NotConfigured : BridgeState
    data object Checking : BridgeState
    data class Connected(
        val endpoint: String,
        val serverVersion: String,
        val hostOs: String,
        val adbAvailable: Boolean,
        val fastbootAvailable: Boolean,
        val rawSummary: String,
        val checkedAtMillis: Long
    ) : BridgeState

    data class Offline(
        val endpoint: String,
        val reason: String,
        val checkedAtMillis: Long
    ) : BridgeState
}

data class RepairRunbook(
    val id: String,
    val platform: String, // "WINDOWS" or "ANDROID"
    val category: String, // "DIAGNOSTICS", "REPAIR", "ACCOUNT_RECOVERY", "MAINTENANCE", "RECOVERY"
    val title: String,
    val command: String,
    val purpose: String,
    val expectedDuration: String,
    val riskLevel: RiskLevel,
    val requiresAdmin: Boolean,
    val backupRecommended: Boolean,
    val steps: List<String>,
    val expectedOutcome: String,
    val bridgeEndpoint: String? = null // optional allowlisted bridge action key
)

data class FirmwareSource(
    val manufacturer: String,
    val category: String,
    val models: String,
    val officialPortalName: String,
    val officialUrl: String,
    val verificationNote: String,
    val instructions: String
)

data class DriverSource(
    val vendor: String,
    val category: String, // "ANDROID_USB", "WINDOWS_CHIPSET", "WINDOWS_GPU", "OEM_SUPPORT"
    val title: String,
    val officialUrl: String,
    val note: String
)

data class AllowlistedOperation(
    val key: String,
    val commandTemplate: String,
    val scope: String,
    val riskLevel: RiskLevel,
    val reasonAllowed: String
)

data class ChecksumProgress(
    val isRunning: Boolean = false,
    val fileName: String = "",
    val bytesProcessed: Long = 0L,
    val totalBytes: Long = 0L
)

enum class RepairJobStatus(val label: String) {
    INTAKE("Intake"),
    DIAGNOSING("Diagnosing"),
    AWAITING_APPROVAL("Awaiting Approval"),
    REPAIRING("Repairing"),
    TESTING("Testing"),
    READY("Ready for Collection"),
    COLLECTED("Collected")
}

object PrivacyFormatter {
    fun maskId(raw: String, shouldMask: Boolean): String {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return "Not provided"
        if (!shouldMask || cleaned.length <= 4) return cleaned
        val keepEnd = cleaned.takeLast(4)
        val hiddenCount = (cleaned.length - 4).coerceAtMost(8)
        return "*".repeat(hiddenCount) + keepEnd
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(java.util.Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(java.util.Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(java.util.Locale.US, "%.1f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatKes(amount: Double): String {
        return String.format(java.util.Locale.US, "KES %,.2f", amount)
    }
}
