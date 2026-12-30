package com.example.service

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import com.example.data.model.HostDiagnostics

class HostDiagnosticsService(private val context: Context) {

    fun capture(): HostDiagnostics {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val storageTotal = statFs?.totalBytes ?: 0L
        val storageAvailable = statFs?.availableBytes ?: 0L

        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = when (batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Charger"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB Port"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "On Battery"
        }
        val health = when (batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Unknown"
        }
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tech = batteryIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Unknown"

        val (netStatus, isMetered) = readNetworkStatus()

        val displayManager = context.getSystemService(DisplayManager::class.java)
        val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = context.resources.displayMetrics
        val resolution = "${metrics.widthPixels} × ${metrics.heightPixels}"
        val refreshRate = defaultDisplay?.refreshRate ?: 60f

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensorCount = sensorManager?.getSensorList(Sensor.TYPE_ALL)?.size ?: 0

        val usbHost = context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        val devEnabled = runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0
            ) == 1
        }.getOrDefault(false)
        val adbEnabled = runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.ADB_ENABLED,
                0
            ) == 1
        }.getOrDefault(false)

        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH
        } else {
            "N/A"
        }

        return HostDiagnostics(
            capturedAtMillis = System.currentTimeMillis(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            board = Build.BOARD.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            buildId = Build.DISPLAY.orEmpty(),
            securityPatch = securityPatch,
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            ramTotalBytes = memInfo.totalMem,
            ramAvailableBytes = memInfo.availMem,
            ramLowMemory = memInfo.lowMemory,
            storageTotalBytes = storageTotal,
            storageAvailableBytes = storageAvailable,
            batteryPercent = batteryPct,
            batteryCharging = isCharging,
            batteryPluggedSource = plugged,
            batteryHealth = health,
            batteryTempCelsius = tempTenths / 10f,
            batteryVoltageMv = voltageMv,
            batteryTech = tech,
            networkStatus = netStatus,
            networkMetered = isMetered,
            displayResolution = resolution,
            displayDensityDpi = metrics.densityDpi,
            displayRefreshHz = refreshRate,
            sensorCount = sensorCount,
            usbHostSupported = usbHost,
            uptimeMinutes = SystemClock.elapsedRealtime() / 60_000L,
            developerOptionsEnabled = devEnabled,
            adbEnabled = adbEnabled
        )
    }

    private fun readNetworkStatus(): Pair<String, Boolean> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "Unavailable" to false
        val network = cm.activeNetwork ?: return "Offline (Local Mode)" to false
        val caps = cm.getNetworkCapabilities(network) ?: return "Offline (Local Mode)" to false
        val label = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN Connected"
            else -> "Connected"
        }
        return label to cm.isActiveNetworkMetered
    }
}
