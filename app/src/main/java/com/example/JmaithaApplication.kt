package com.example

import android.app.Application
import com.example.data.local.JmaithaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.RepairRepository
import com.example.service.HostDiagnosticsService
import com.example.service.IntegrityVerifier
import com.example.service.LocalBridgeClient
import com.example.service.ReportExporter
import com.example.service.UsbDeviceMonitor

class JmaithaApplication : Application() {
    lateinit var database: JmaithaDatabase
        private set
    lateinit var repository: RepairRepository
        private set
    lateinit var preferences: PreferencesManager
        private set
    lateinit var hostDiagnostics: HostDiagnosticsService
        private set
    lateinit var usbMonitor: UsbDeviceMonitor
        private set
    lateinit var bridgeClient: LocalBridgeClient
        private set
    lateinit var integrityVerifier: IntegrityVerifier
        private set
    lateinit var reportExporter: ReportExporter
        private set

    override fun onCreate() {
        super.onCreate()
        database = JmaithaDatabase.getInstance(this)
        repository = RepairRepository(
            customerDao = database.customerDao(),
            repairJobDao = database.repairJobDao(),
            diagnosticLogDao = database.diagnosticLogDao(),
            checksumRecordDao = database.checksumRecordDao()
        )
        preferences = PreferencesManager(this)
        hostDiagnostics = HostDiagnosticsService(this)
        usbMonitor = UsbDeviceMonitor(this)
        bridgeClient = LocalBridgeClient()
        integrityVerifier = IntegrityVerifier(this)
        reportExporter = ReportExporter(this)
    }
}
