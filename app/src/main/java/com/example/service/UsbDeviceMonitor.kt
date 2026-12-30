package com.example.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.UsbDeviceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class UsbDeviceMonitor(private val context: Context) {
    private val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager

    private val _devices = MutableStateFlow<List<UsbDeviceInfo>>(emptyList())
    val devices: StateFlow<List<UsbDeviceInfo>> = _devices.asStateFlow()

    private val _lastEventMessage = MutableStateFlow("Ready to scan USB Host bus")
    val lastEventMessage: StateFlow<String> = _lastEventMessage.asStateFlow()

    private val permissionAction = "${context.packageName}.USB_PERMISSION"

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    _lastEventMessage.value = "USB device attached — bus rescanned"
                    scanNow()
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    _lastEventMessage.value = "USB device disconnected — bus rescanned"
                    scanNow()
                }
                permissionAction -> {
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    _lastEventMessage.value = if (granted) {
                        "USB device permission granted by user"
                    } else {
                        "USB device permission declined"
                    }
                    scanNow()
                }
            }
        }
    }

    private var registered = false

    fun startListening() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(permissionAction)
        }
        ContextCompat.registerReceiver(
            context,
            usbReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        registered = true
        scanNow()
    }

    fun stopListening() {
        if (!registered) return
        runCatching { context.unregisterReceiver(usbReceiver) }
        registered = false
    }

    fun scanNow(): List<UsbDeviceInfo> {
        val manager = usbManager
        if (manager == null) {
            _devices.value = emptyList()
            _lastEventMessage.value = "USB Host service unavailable on this device"
            return emptyList()
        }

        val mapped = runCatching {
            manager.deviceList.values.map { device -> device.toInfo(manager) }
        }.getOrElse { err ->
            _lastEventMessage.value = "USB scan error: ${err.message ?: "unknown"}"
            emptyList()
        }
        _devices.value = mapped
        return mapped
    }

    fun requestPermission(deviceName: String) {
        val manager = usbManager ?: return
        val device = manager.deviceList[deviceName] ?: return
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pi = PendingIntent.getBroadcast(
            context,
            device.deviceId,
            Intent(permissionAction).setPackage(context.packageName),
            flags
        )
        manager.requestPermission(device, pi)
    }

    private fun UsbDevice.toInfo(manager: UsbManager): UsbDeviceInfo {
        val hasPerm = manager.hasPermission(this)
        var adb = false
        var fastboot = false
        var massStorage = false
        for (i in 0 until interfaceCount) {
            val intf = getInterface(i)
            // Standard Android ADB interface signature: Class 0xFF, Subclass 0x42, Protocol 0x01
            if (intf.interfaceClass == 0xFF && intf.interfaceSubclass == 0x42) {
                if (intf.interfaceProtocol == 0x01) adb = true
                if (intf.interfaceProtocol == 0x03) fastboot = true
            }
            if (intf.interfaceClass == UsbConstants.USB_CLASS_MASS_STORAGE) {
                massStorage = true
            }
        }
        val mfg = if (hasPerm) runCatching { manufacturerName.orEmpty() }.getOrDefault("") else ""
        val prod = if (hasPerm) runCatching { productName.orEmpty() }.getOrDefault("") else ""
        val serial = if (hasPerm) runCatching { serialNumber.orEmpty() }.getOrDefault("") else ""

        return UsbDeviceInfo(
            deviceName = deviceName,
            vendorId = vendorId,
            productId = productId,
            manufacturerName = mfg.ifBlank { "Grant USB permission to read" },
            productName = prod.ifBlank { "USB Device ($deviceClassLabel)" },
            serialNumber = serial,
            deviceClassLabel = deviceClassLabel,
            interfaceCount = interfaceCount,
            hasAdbInterface = adb,
            hasFastbootInterface = fastboot,
            hasMassStorageInterface = massStorage,
            hasPermission = hasPerm,
            vendorHex = String.format(Locale.US, "0x%04X", vendorId),
            productHex = String.format(Locale.US, "0x%04X", productId)
        )
    }

    private val UsbDevice.deviceClassLabel: String
        get() = when (deviceClass) {
            UsbConstants.USB_CLASS_MASS_STORAGE -> "Mass Storage"
            UsbConstants.USB_CLASS_HUB -> "USB Hub"
            UsbConstants.USB_CLASS_COMM -> "Communications / CDC"
            UsbConstants.USB_CLASS_HID -> "Human Interface (HID)"
            UsbConstants.USB_CLASS_VENDOR_SPEC -> "Vendor Specific"
            UsbConstants.USB_CLASS_PER_INTERFACE -> "Composite Device"
            UsbConstants.USB_CLASS_AUDIO -> "Audio"
            UsbConstants.USB_CLASS_VIDEO -> "Video"
            else -> "Class $deviceClass"
        }
}
