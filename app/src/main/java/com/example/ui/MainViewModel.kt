package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.JmaithaApplication
import com.example.data.local.AppSettings
import com.example.data.local.ChecksumRecordEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DiagnosticLogEntity
import com.example.data.local.RepairJobEntity
import com.example.data.model.BridgeState
import com.example.data.model.ChecksumProgress
import com.example.data.model.HostDiagnostics
import com.example.data.model.NavDestination
import com.example.data.model.RepairRunbook
import com.example.data.model.UsbDeviceInfo
import com.example.service.BridgeCommandResult
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as JmaithaApplication
    private val repository = app.repository
    private val prefs = app.preferences
    private val hostService = app.hostDiagnostics
    private val usbMonitor = app.usbMonitor
    private val bridgeClient = app.bridgeClient
    private val verifier = app.integrityVerifier
    private val exporter = app.reportExporter

    private val _currentDestination = MutableStateFlow(NavDestination.DASHBOARD)
    val currentDestination: StateFlow<NavDestination> = _currentDestination.asStateFlow()

    private val _hostDiagnostics = MutableStateFlow(HostDiagnostics())
    val hostDiagnostics: StateFlow<HostDiagnostics> = _hostDiagnostics.asStateFlow()

    val usbDevices: StateFlow<List<UsbDeviceInfo>> = usbMonitor.devices
    val usbEventMessage: StateFlow<String> = usbMonitor.lastEventMessage

    private val _bridgeState = MutableStateFlow<BridgeState>(BridgeState.NotConfigured)
    val bridgeState: StateFlow<BridgeState> = _bridgeState.asStateFlow()

    private val _lastBridgeOutput = MutableStateFlow<BridgeCommandResult?>(null)
    val lastBridgeOutput: StateFlow<BridgeCommandResult?> = _lastBridgeOutput.asStateFlow()

    private val _isBridgeBusy = MutableStateFlow(false)
    val isBridgeBusy: StateFlow<Boolean> = _isBridgeBusy.asStateFlow()

    private val _checksumProgress = MutableStateFlow(ChecksumProgress())
    val checksumProgress: StateFlow<ChecksumProgress> = _checksumProgress.asStateFlow()

    val settings: StateFlow<AppSettings> = prefs.settings

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val repairJobs: StateFlow<List<RepairJobEntity>> = repository.repairJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diagnosticLogs: StateFlow<List<DiagnosticLogEntity>> = repository.diagnosticLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val checksumRecords: StateFlow<List<ChecksumRecordEntity>> = repository.checksumRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    init {
        refreshHostDiagnostics(logSnapshot = false)
        usbMonitor.startListening()
        if (prefs.settings.value.bridgeBaseUrl.isNotBlank()) {
            checkBridgeStatus(silent = true)
        }
    }

    override fun onCleared() {
        super.onCleared()
        usbMonitor.stopListening()
    }

    fun navigateTo(dest: NavDestination) {
        _currentDestination.value = dest
    }

    fun refreshHostDiagnostics(logSnapshot: Boolean = false) {
        viewModelScope.launch {
            val diag = withContext(Dispatchers.IO) { hostService.capture() }
            _hostDiagnostics.value = diag
            if (logSnapshot) {
                repository.logDiagnostic(
                    DiagnosticLogEntity(
                        source = "ANDROID_HOST",
                        category = "HOST_TELEMETRY",
                        operationName = "Host Hardware & System Snapshot",
                        commandUsed = "Android Build / ActivityManager / StatFs / BatteryManager",
                        status = if (diag.ramLowMemory) "WARNING" else "OK",
                        outputText = buildString {
                            appendLine("Device: ${diag.manufacturer} ${diag.model} (${diag.device})")
                            appendLine("Android: ${diag.androidVersion} (API ${diag.sdkInt}), Patch: ${diag.securityPatch}")
                            appendLine("Battery: ${diag.batteryPercent}% (${diag.batteryHealth}, ${diag.batteryTempCelsius}°C, ${diag.batteryPluggedSource})")
                            appendLine("Network: ${diag.networkStatus}")
                            appendLine("USB Host: ${if (diag.usbHostSupported) "Supported" else "Not Supported"}")
                            append("Sensors: ${diag.sensorCount} | Uptime: ${diag.uptimeMinutes} min")
                        }
                    )
                )
                _snackbarMessage.tryEmit("Host diagnostics refreshed and logged.")
            }
        }
    }

    fun scanUsbBus(logResult: Boolean = true) {
        val found = usbMonitor.scanNow()
        if (logResult) {
            viewModelScope.launch {
                repository.logDiagnostic(
                    DiagnosticLogEntity(
                        source = "USB_SCANNER",
                        category = "USB_ENUMERATION",
                        operationName = "USB Host Bus Scan",
                        commandUsed = "UsbManager.deviceList",
                        status = if (found.isEmpty()) "INFO" else "OK",
                        outputText = if (found.isEmpty()) {
                            "No USB devices detected on host bus."
                        } else {
                            found.joinToString("\n") {
                                "${it.productName} [VID ${it.vendorHex} / PID ${it.productHex}] ADB=${it.hasAdbInterface} Fastboot=${it.hasFastbootInterface} Perm=${it.hasPermission}"
                            }
                        }
                    )
                )
            }
        }
        _snackbarMessage.tryEmit(
            if (found.isEmpty()) "No USB devices currently attached."
            else "${found.size} USB device(s) detected."
        )
    }

    fun requestUsbPermission(deviceName: String) {
        usbMonitor.requestPermission(deviceName)
    }

    fun checkBridgeStatus(silent: Boolean = false) {
        val cfg = prefs.settings.value
        if (cfg.bridgeBaseUrl.isBlank()) {
            _bridgeState.value = BridgeState.NotConfigured
            return
        }
        _bridgeState.value = BridgeState.Checking
        viewModelScope.launch {
            val result = bridgeClient.checkHealth(cfg.bridgeBaseUrl, cfg.bridgeSessionToken)
            _bridgeState.value = result
            if (!silent) {
                when (result) {
                    is BridgeState.Connected ->
                        _snackbarMessage.tryEmit("Local bridge connected (${result.hostOs})")
                    is BridgeState.Offline ->
                        _snackbarMessage.tryEmit("Bridge offline: ${result.reason}")
                    else -> Unit
                }
            }
        }
    }

    fun runBridgeRunbook(runbook: RepairRunbook) {
        val endpoint = runbook.bridgeEndpoint ?: return
        val cfg = prefs.settings.value
        _isBridgeBusy.value = true
        viewModelScope.launch {
            val result = bridgeClient.runAllowlistedEndpoint(
                cfg.bridgeBaseUrl,
                cfg.bridgeSessionToken,
                endpoint
            )
            _lastBridgeOutput.value = result
            _isBridgeBusy.value = false
            repository.logDiagnostic(
                DiagnosticLogEntity(
                    source = "LOCAL_BRIDGE",
                    category = runbook.category,
                    operationName = runbook.title,
                    commandUsed = runbook.command,
                    status = result.status,
                    outputText = result.output.take(4000)
                )
            )
            _snackbarMessage.tryEmit(
                if (result.success) "${runbook.title} completed via bridge."
                else "Bridge operation ${result.status}: see output log."
            )
        }
    }

    fun verifyFileChecksum(
        uri: Uri,
        expectedDigest: String,
        algorithm: String,
        purpose: String
    ) {
        if (_checksumProgress.value.isRunning) return
        _checksumProgress.value = ChecksumProgress(isRunning = true, fileName = "Reading...")
        viewModelScope.launch {
            val res = verifier.computeDigest(uri, algorithm) { read, total, name ->
                _checksumProgress.value = ChecksumProgress(
                    isRunning = true,
                    fileName = name,
                    bytesProcessed = read,
                    totalBytes = total
                )
            }
            _checksumProgress.value = ChecksumProgress(isRunning = false)
            res.onSuccess { digest ->
                val cleanExpected = expectedDigest.trim().lowercase().replace(Regex("\\s+"), "")
                val status = when {
                    cleanExpected.isEmpty() -> "COMPUTED"
                    cleanExpected == digest.digestHex.lowercase() -> "MATCH"
                    else -> "MISMATCH"
                }
                repository.saveChecksumRecord(
                    ChecksumRecordEntity(
                        fileName = digest.fileName,
                        fileSizeBytes = digest.fileSizeBytes,
                        algorithm = digest.algorithm,
                        computedDigest = digest.digestHex,
                        expectedDigest = cleanExpected,
                        status = status,
                        purpose = purpose
                    )
                )
                repository.logDiagnostic(
                    DiagnosticLogEntity(
                        source = "INTEGRITY_CHECK",
                        category = purpose,
                        operationName = "$algorithm Integrity Check: ${digest.fileName}",
                        commandUsed = "MessageDigest($algorithm)",
                        status = when (status) {
                            "MATCH" -> "OK"
                            "MISMATCH" -> "ERROR"
                            else -> "INFO"
                        },
                        outputText = "Digest: ${digest.digestHex}" +
                            if (cleanExpected.isNotEmpty()) "\nExpected: $cleanExpected\nResult: $status" else ""
                    )
                )
                _snackbarMessage.tryEmit(
                    when (status) {
                        "MATCH" -> "Checksum VERIFIED — MATCH!"
                        "MISMATCH" -> "WARNING: Checksum MISMATCH! Do NOT flash or restore."
                        else -> "$algorithm checksum computed & saved."
                    }
                )
            }.onFailure { err ->
                _snackbarMessage.tryEmit("Verification failed: ${err.message ?: "unreadable file"}")
            }
        }
    }

    fun deleteChecksumRecord(record: ChecksumRecordEntity) {
        viewModelScope.launch { repository.deleteChecksumRecord(record) }
    }

    fun addCustomer(fullName: String, phone: String, email: String, notes: String) {
        if (fullName.isBlank() || phone.isBlank()) {
            _snackbarMessage.tryEmit("Customer name and phone are required.")
            return
        }
        viewModelScope.launch {
            repository.addCustomer(
                CustomerEntity(
                    fullName = fullName.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    notes = notes.trim()
                )
            )
            _snackbarMessage.tryEmit("Customer saved locally.")
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            _snackbarMessage.tryEmit("Customer deleted.")
        }
    }

    fun createRepairJob(
        customer: CustomerEntity?,
        customerNameFallback: String,
        deviceType: String,
        manufacturer: String,
        model: String,
        serialOrImei: String,
        intakeCondition: String,
        reportedFault: String,
        laborKes: Double,
        partsKes: Double,
        warrantyNotes: String
    ) {
        if (manufacturer.isBlank() || model.isBlank() || reportedFault.isBlank()) {
            _snackbarMessage.tryEmit("Manufacturer, model, and reported fault are required.")
            return
        }
        viewModelScope.launch {
            val ref = repository.nextJobReference()
            repository.addRepairJob(
                RepairJobEntity(
                    referenceNumber = ref,
                    customerId = customer?.id,
                    customerNameSnapshot = customer?.fullName ?: customerNameFallback.ifBlank { "Walk-in Customer" },
                    deviceType = deviceType,
                    manufacturer = manufacturer.trim(),
                    model = model.trim(),
                    serialOrImei = serialOrImei.trim(),
                    intakeCondition = intakeCondition.trim().ifBlank { "Inspected at intake" },
                    reportedFault = reportedFault.trim(),
                    technicianName = prefs.settings.value.technicianName,
                    status = "INTAKE",
                    laborChargeKes = laborKes,
                    partsChargeKes = partsKes,
                    warrantyNotes = warrantyNotes.trim().ifBlank { "30 days software service warranty" }
                )
            )
            _snackbarMessage.tryEmit("Repair job $ref created.")
        }
    }

    fun updateRepairJob(job: RepairJobEntity) {
        viewModelScope.launch {
            repository.updateRepairJob(job)
            _snackbarMessage.tryEmit("Updated ${job.referenceNumber}.")
        }
    }

    fun deleteRepairJob(job: RepairJobEntity) {
        viewModelScope.launch {
            repository.deleteRepairJob(job)
            _snackbarMessage.tryEmit("Deleted ${job.referenceNumber}.")
        }
    }

    fun exportAllJobsCsv() {
        val list = repairJobs.value
        if (list.isEmpty()) {
            _snackbarMessage.tryEmit("No repair jobs to export yet.")
            return
        }
        viewModelScope.launch {
            runCatching {
                val file = exporter.exportJobsCsv(list, prefs.settings.value)
                exporter.shareFile(file, "text/csv", "Export JMAITHA Repair Jobs CSV")
            }.onFailure { err ->
                _snackbarMessage.tryEmit("CSV export failed: ${err.message}")
            }
        }
    }

    fun exportJobPdf(job: RepairJobEntity) {
        viewModelScope.launch {
            runCatching {
                val file = exporter.exportJobPdf(job, diagnosticLogs.value, prefs.settings.value)
                exporter.shareFile(
                    file,
                    "application/pdf",
                    "JMAITHA Repair Report ${job.referenceNumber}"
                )
            }.onFailure { err ->
                _snackbarMessage.tryEmit("PDF export failed: ${err.message}")
            }
        }
    }

    fun logCustomNote(category: String, title: String, content: String) {
        viewModelScope.launch {
            repository.logDiagnostic(
                DiagnosticLogEntity(
                    source = "ANDROID_HOST",
                    category = category,
                    operationName = title,
                    status = "INFO",
                    outputText = content
                )
            )
            _snackbarMessage.tryEmit("Logged to local repair history.")
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearDiagnosticLogs()
            _snackbarMessage.tryEmit("Diagnostic logs cleared.")
        }
    }

    fun updateSettings(
        technicianName: String,
        shopName: String,
        shopPhone: String,
        maskSensitiveIds: Boolean,
        bridgeBaseUrl: String,
        bridgeSessionToken: String
    ) {
        prefs.update {
            it.copy(
                technicianName = technicianName.ifBlank { "Local Operator" },
                shopName = shopName.ifBlank { "JMAITHA TECH REPAIR" },
                shopPhone = shopPhone,
                maskSensitiveIds = maskSensitiveIds,
                bridgeBaseUrl = bridgeBaseUrl,
                bridgeSessionToken = bridgeSessionToken
            )
        }
        _snackbarMessage.tryEmit("Settings saved locally.")
        checkBridgeStatus(silent = true)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.update { it.copy(themeMode = mode) }
    }

    fun isBridgeEndpointPrivateOrHttps(url: String): Boolean =
        bridgeClient.isLoopbackOrPrivate(url)
}
