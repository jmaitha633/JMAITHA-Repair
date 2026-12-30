package com.example.data.catalog

import com.example.data.model.AllowlistedOperation
import com.example.data.model.DriverSource
import com.example.data.model.FirmwareSource
import com.example.data.model.RepairRunbook
import com.example.data.model.RiskLevel

object OfficialCatalog {

    val windowsRunbooks: List<RepairRunbook> = listOf(
        // DIAGNOSTICS (Stage 2)
        RepairRunbook(
            id = "win_sysinfo",
            platform = "WINDOWS",
            category = "DIAGNOSTICS",
            title = "Windows System & Hardware Inventory",
            command = "Get-ComputerInfo | Select-Object CsManufacturer,CsModel,WindowsProductName,WindowsVersion,OsBuildNumber,CsProcessors,CsTotalPhysicalMemory,BiosSMBIOSBIOSVersion",
            purpose = "Gather verified manufacturer, model, Windows edition/build, CPU, RAM, and BIOS version.",
            expectedDuration = "5–15 seconds",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Open Windows Terminal or PowerShell (standard user is sufficient).",
                "Run the read-only inventory command or trigger via the connected Local Bridge.",
                "Record manufacturer, exact model, OS build, and BIOS version into the Repair Job."
            ),
            expectedOutcome = "Structured hardware and OS profile with zero system changes.",
            bridgeEndpoint = "windows/sysinfo"
        ),
        RepairRunbook(
            id = "win_sfc_verify",
            platform = "WINDOWS",
            category = "DIAGNOSTICS",
            title = "System File Checker — Verify Only (SFC)",
            command = "sfc /verifyonly",
            purpose = "Scan protected Windows system files for corruption or tampering without modifying any files.",
            expectedDuration = "5–15 minutes",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = true,
            backupRecommended = false,
            steps = listOf(
                "Confirm the laptop is connected to AC power.",
                "Open Command Prompt or Terminal as Administrator.",
                "Execute sfc /verifyonly and review whether integrity violations are detected.",
                "If violations are found, run DISM CheckHealth/RestoreHealth before SFC /scannow."
            ),
            expectedOutcome = "Reports either 'no integrity violations' or details corrupted system files.",
            bridgeEndpoint = "windows/sfc-verify"
        ),
        RepairRunbook(
            id = "win_dism_check",
            platform = "WINDOWS",
            category = "DIAGNOSTICS",
            title = "DISM Component Store — CheckHealth",
            command = "DISM /Online /Cleanup-Image /CheckHealth",
            purpose = "Quickly check whether the Windows component store is flagged as corrupted.",
            expectedDuration = "10–30 seconds",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = true,
            backupRecommended = false,
            steps = listOf(
                "Open Terminal or Command Prompt as Administrator.",
                "Run DISM CheckHealth.",
                "Proceed to ScanHealth if corruption is reported or suspected."
            ),
            expectedOutcome = "Reports healthy, repairable, or non-repairable component store status.",
            bridgeEndpoint = "windows/dism-check"
        ),
        RepairRunbook(
            id = "win_dism_scan",
            platform = "WINDOWS",
            category = "DIAGNOSTICS",
            title = "DISM Component Store — ScanHealth",
            command = "DISM /Online /Cleanup-Image /ScanHealth",
            purpose = "Perform a thorough scan of the Windows component store to detect deep corruption.",
            expectedDuration = "5–15 minutes",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = true,
            backupRecommended = false,
            steps = listOf(
                "Keep AC power connected to prevent sleep/shutdown mid-scan.",
                "Open Administrator Terminal.",
                "Wait for scan progress to reach 100% and save the output to the repair report."
            ),
            expectedOutcome = "Confirms component store corruption status before running RestoreHealth.",
            bridgeEndpoint = "windows/dism-scan"
        ),
        RepairRunbook(
            id = "win_disk_smart",
            platform = "WINDOWS",
            category = "DIAGNOSTICS",
            title = "Disk Health & SMART Status",
            command = "Get-PhysicalDisk | Select-Object FriendlyName,MediaType,HealthStatus,OperationalStatus,Size",
            purpose = "Inspect physical drives, SSD/HDD media type, operational state, and reported health.",
            expectedDuration = "3–10 seconds",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Run the read-only PowerShell command.",
                "Check HealthStatus for 'Warning' or 'Unhealthy'.",
                "If Warning/Unhealthy appears, IMMEDIATELY back up customer data before any repair."
            ),
            expectedOutcome = "Lists all detected disks and their current SMART/health status.",
            bridgeEndpoint = "windows/disk-health"
        ),
        RepairRunbook(
            id = "win_battery_report",
            platform = "WINDOWS",
            category = "DIAGNOSTICS",
            title = "Laptop Battery Health Report",
            command = "powercfg /batteryreport /output \"\$env:TEMP\\jmaitha-battery-report.html\"",
            purpose = "Generate official Windows report comparing design capacity vs full charge capacity and cycle count.",
            expectedDuration = "5–15 seconds",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Run the command on the Windows laptop.",
                "Open the generated HTML report in a browser.",
                "Compare 'Design Capacity' vs 'Full Charge Capacity' to assess wear percentage."
            ),
            expectedOutcome = "Official battery diagnostics HTML file saved in the TEMP folder.",
            bridgeEndpoint = "windows/battery-report"
        ),
        RepairRunbook(
            id = "win_driver_problems",
            platform = "WINDOWS",
            category = "DIAGNOSTICS",
            title = "Device Manager Problem Detection",
            command = "Get-PnpDevice -PresentOnly | Where-Object { \$_.Status -ne 'OK' } | Select-Object Class,FriendlyName,Status,Problem,InstanceId",
            purpose = "Identify missing drivers, disabled hardware, or devices reporting error codes.",
            expectedDuration = "5–10 seconds",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Run the read-only PnP device query.",
                "Review error codes (e.g., Code 28 = missing driver, Code 43 = device reported problem).",
                "Locate signed OEM drivers via the Driver Centre."
            ),
            expectedOutcome = "Lists only hardware devices with non-OK statuses.",
            bridgeEndpoint = "windows/device-problems"
        ),
        RepairRunbook(
            id = "win_net_diag",
            platform = "WINDOWS",
            category = "DIAGNOSTICS",
            title = "Network Adapter & Connectivity Diagnostics",
            command = "Get-NetAdapter | Select-Object Name,Status,LinkSpeed,MacAddress; ipconfig /all",
            purpose = "Verify adapter state, link speed, DHCP lease, gateway, and DNS configuration.",
            expectedDuration = "5 seconds",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Check whether the adapter shows 'Up' or 'Disconnected'.",
                "Verify valid IPv4 address (not 169.254.x.x APIPA) and DNS servers.",
                "Record findings before attempting any network reset."
            ),
            expectedOutcome = "Complete adapter and IP configuration readout."
        ),
        RepairRunbook(
            id = "win_event_errors",
            platform = "WINDOWS",
            category = "DIAGNOSTICS",
            title = "Recent Critical System Events",
            command = "Get-WinEvent -FilterHashtable @{LogName='System';Level=1,2} -MaxEvents 25 | Select-Object TimeCreated,Id,ProviderName,Message",
            purpose = "Inspect the 25 most recent Critical and Error events (crashes, disk I/O, kernel power).",
            expectedDuration = "5–15 seconds",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Look for Kernel-Power 41 (unexpected shutdown), WHEA-Logger (hardware), or Ntfs/disk errors.",
                "Cross-reference event timestamps with the customer's fault report."
            ),
            expectedOutcome = "Actionable timeline of recent Windows system faults.",
            bridgeEndpoint = "windows/event-errors"
        ),

        // REPAIRS (Stage 4)
        RepairRunbook(
            id = "win_sfc_repair",
            platform = "WINDOWS",
            category = "REPAIR",
            title = "System File Checker — Repair (SFC /scannow)",
            command = "sfc /scannow",
            purpose = "Replace corrupted or missing protected Windows system files from the local component store.",
            expectedDuration = "10–25 minutes",
            riskLevel = RiskLevel.LOW,
            requiresAdmin = true,
            backupRecommended = true,
            steps = listOf(
                "Create a System Restore Point and confirm customer data backup first.",
                "Ensure AC power is plugged in.",
                "Run DISM RestoreHealth beforehand if component store corruption was detected.",
                "Run sfc /scannow in Administrator Terminal and reboot after completion."
            ),
            expectedOutcome = "Repairs corrupted protected OS files and writes details to CBS.log."
        ),
        RepairRunbook(
            id = "win_dism_restore",
            platform = "WINDOWS",
            category = "REPAIR",
            title = "DISM RestoreHealth Component Repair",
            command = "DISM /Online /Cleanup-Image /RestoreHealth",
            purpose = "Repair the Windows component store using Windows Update or a verified WIM/ESD source.",
            expectedDuration = "15–40 minutes",
            riskLevel = RiskLevel.CAUTION,
            requiresAdmin = true,
            backupRecommended = true,
            steps = listOf(
                "Confirm reliable internet connection (or mount verified Windows ISO as source).",
                "Back up important user files and create a restore point.",
                "Do not power off or interrupt while restoring.",
                "Follow up with sfc /scannow and restart."
            ),
            expectedOutcome = "Component store restored so Windows Update and SFC can operate normally."
        ),
        RepairRunbook(
            id = "win_chkdsk_scan",
            platform = "WINDOWS",
            category = "REPAIR",
            title = "File System Check (CHKDSK /scan)",
            command = "chkdsk C: /scan",
            purpose = "Run an online NTFS filesystem check to identify logical errors without immediate reboot.",
            expectedDuration = "5–20 minutes",
            riskLevel = RiskLevel.CAUTION,
            requiresAdmin = true,
            backupRecommended = true,
            steps = listOf(
                "Verify physical SMART disk health is 'Healthy' first — NEVER stress a failing HDD without backing up data.",
                "Run chkdsk C: /scan as Administrator.",
                "Only schedule offline repair (/f) after backing up customer files."
            ),
            expectedOutcome = "Reports filesystem issues and safely fixes minor online NTFS errors."
        ),
        RepairRunbook(
            id = "win_net_reset",
            platform = "WINDOWS",
            category = "REPAIR",
            title = "TCP/IP & Winsock Network Reset",
            command = "ipconfig /flushdns && netsh winsock reset && netsh int ip reset",
            purpose = "Rebuild corrupted Windows networking stack and clear stale DNS cache.",
            expectedDuration = "1–2 minutes + reboot",
            riskLevel = RiskLevel.CAUTION,
            requiresAdmin = true,
            backupRecommended = false,
            steps = listOf(
                "Note any static IP, proxy, or VPN settings before resetting.",
                "Run the commands in Administrator Command Prompt.",
                "Restart the computer to apply Winsock/TCP-IP reset."
            ),
            expectedOutcome = "Restores default TCP/IP and Winsock catalog state."
        ),
        RepairRunbook(
            id = "win_winre_guide",
            platform = "WINDOWS",
            category = "REPAIR",
            title = "Windows Recovery Environment (WinRE) & Startup Repair",
            command = "shutdown /r /o /f /t 0",
            purpose = "Reboot into the official Windows Recovery Environment for Startup Repair, Safe Mode, or System Restore.",
            expectedDuration = "2–15 minutes",
            riskLevel = RiskLevel.CAUTION,
            requiresAdmin = false,
            backupRecommended = true,
            steps = listOf(
                "Ask customer if BitLocker recovery key is available before boot changes.",
                "Save all open documents (command forces immediate restart into WinRE).",
                "Choose Troubleshoot → Advanced options → Startup Repair / System Restore / Startup Settings (Safe Mode)."
            ),
            expectedOutcome = "Accesses official Microsoft recovery menus without wiping user data."
        ),

        // ACCOUNT RECOVERY (OFFICIAL ONLY)
        RepairRunbook(
            id = "win_ms_account_recovery",
            platform = "WINDOWS",
            category = "ACCOUNT_RECOVERY",
            title = "Official Microsoft Account Password Recovery",
            command = "Official Portal: https://account.live.com/password/reset",
            purpose = "Guide the rightful owner through Microsoft's official identity verification and password reset flow.",
            expectedDuration = "5–15 minutes",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Have the device owner use a separate trusted phone or PC to open account.live.com/password/reset.",
                "Verify identity using registered recovery email, phone number, or authenticator app.",
                "Never collect, record, or store the customer's Microsoft password.",
                "Reconnect the laptop to internet so Windows accepts the updated credential."
            ),
            expectedOutcome = "Legitimate owner regains access while keeping encryption and security intact."
        ),
        RepairRunbook(
            id = "win_local_account_recovery",
            platform = "WINDOWS",
            category = "ACCOUNT_RECOVERY",
            title = "Local Account Authorised Recovery Guidance",
            command = "Sign-in screen → Reset password (Security Questions) or Password Reset Disk",
            purpose = "Use built-in Windows recovery methods for local accounts. No password bypasses or hash extraction.",
            expectedDuration = "5–10 minutes",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = true,
            steps = listOf(
                "Enter an incorrect password on the Windows sign-in screen to reveal 'Reset password' if security questions were configured.",
                "If a Password Reset USB disk was previously created by the owner, insert it and follow the wizard.",
                "For organisation-managed laptops, refer the owner to their IT administrator.",
                "If no recovery method exists, discuss authorised data backup (if unencrypted) followed by official Windows reinstall."
            ),
            expectedOutcome = "Compliant recovery without weakening Windows authentication or BitLocker security."
        )
    )

    val androidRunbooks: List<RepairRunbook> = listOf(
        RepairRunbook(
            id = "and_adb_check",
            platform = "ANDROID",
            category = "MAINTENANCE",
            title = "Verify ADB Connection & Authorisation",
            command = "adb devices -l",
            purpose = "List connected Android devices and verify USB debugging RSA authorisation status (via companion PC).",
            expectedDuration = "5 seconds",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Enable Developer Options (Settings → About phone → tap Build number 7 times).",
                "Enable USB Debugging and connect a data-capable USB cable to the workstation.",
                "Tap 'Allow' on the RSA fingerprint prompt on the phone screen.",
                "Distinguish states: 'device' = authorised, 'unauthorized' = awaiting phone tap, 'offline' = cable/driver reset."
            ),
            expectedOutcome = "Confirms exact device state and transport ID.",
            bridgeEndpoint = "android/adb-devices"
        ),
        RepairRunbook(
            id = "and_fastboot_check",
            platform = "ANDROID",
            category = "MAINTENANCE",
            title = "Verify Fastboot / Bootloader Status",
            command = "fastboot devices",
            purpose = "Check if a phone in Bootloader mode is properly detected over USB with official Fastboot drivers.",
            expectedDuration = "5 seconds",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Confirm the device is manually placed in Fastboot/Bootloader mode.",
                "Install signed Google USB Driver / OEM Fastboot driver on Windows if missing.",
                "Verify exact codename and variant before touching any official update package.",
                "NEVER auto-unlock bootloader — unlocking wipes user data and weakens verified boot."
            ),
            expectedOutcome = "Reports detected Fastboot serial or confirms missing USB driver.",
            bridgeEndpoint = "android/fastboot-devices"
        ),
        RepairRunbook(
            id = "and_reboot_modes",
            platform = "ANDROID",
            category = "MAINTENANCE",
            title = "Safe Reboot Modes (System / Recovery / Bootloader)",
            command = "adb reboot | adb reboot recovery | adb reboot bootloader",
            purpose = "Guide safe restarts into normal Android, official Recovery menu, or Bootloader mode.",
            expectedDuration = "1–2 minutes",
            riskLevel = RiskLevel.LOW,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Confirm active repair requires entering Recovery or Bootloader.",
                "Keep battery charge above 40% before rebooting into maintenance menus.",
                "On devices without ADB access, use OEM hardware key combinations (typically Power + Volume Down or Up while powered off)."
            ),
            expectedOutcome = "Device enters requested mode cleanly without altering user partitions."
        ),
        RepairRunbook(
            id = "and_bootloop_triage",
            platform = "ANDROID",
            category = "RECOVERY",
            title = "Bootloop & Stuck-on-Startup Triage",
            command = "Guided Hardware & Software Recovery Decision Flow",
            purpose = "Diagnose whether a bootloop is caused by a stuck power button, low battery, faulty app update, or corrupted OS.",
            expectedDuration = "10–30 minutes",
            riskLevel = RiskLevel.CAUTION,
            requiresAdmin = false,
            backupRecommended = true,
            steps = listOf(
                "Check physical buttons for sticking and inspect battery/charger with a known-good cable.",
                "Try booting into Android Safe Mode to rule out crashing third-party apps.",
                "If device reaches Recovery mode, test 'Wipe cache partition' ONLY (if present — does not erase photos/apps).",
                "Before any factory reset or official firmware rescue, warn the owner that user data will be erased.",
                "Match exact model & region code before using manufacturer official recovery tools."
            ),
            expectedOutcome = "Identifies root cause and follows the least-destructive official recovery path."
        ),
        RepairRunbook(
            id = "and_frp_policy",
            platform = "ANDROID",
            category = "RECOVERY",
            title = "Google Account / FRP / Screen-Lock Policy & Official Recovery",
            command = "Official Portal: https://accounts.google.com/signin/recovery",
            purpose = "Authorised ownership recovery only. JMAITHA Tech Repair strictly refuses FRP, lock-screen, MDM, or anti-theft bypasses.",
            expectedDuration = "5–20 minutes",
            riskLevel = RiskLevel.SAFE,
            requiresAdmin = false,
            backupRecommended = false,
            steps = listOf(
                "Verify customer ownership (proof of purchase / original receipt where applicable).",
                "For forgotten Google account credentials, direct the owner to accounts.google.com/signin/recovery on a trusted device.",
                "For Samsung Find/Account lock, use Samsung official account recovery.",
                "For employer/school MDM-locked devices, contact the organisation's IT administrator.",
                "If locked out of an owned device after official recovery fails, refer to an authorised OEM service centre."
            ),
            expectedOutcome = "Protects device security, complies with law, and helps legitimate owners recover access."
        )
    )

    val firmwareSources: List<FirmwareSource> = listOf(
        FirmwareSource(
            manufacturer = "Google Pixel",
            category = "Official Factory Images & OTA",
            models = "Pixel 4a – Pixel 9 series",
            officialPortalName = "Android Flash Tool & Google Developers",
            officialUrl = "https://developers.google.com/android/images",
            verificationNote = "Verify published SHA-256 checksum on the official download page before use.",
            instructions = "Match exact device codename and carrier build. Use official Android Flash Tool or adb sideload for Full OTA images to preserve data."
        ),
        FirmwareSource(
            manufacturer = "Samsung",
            category = "Official Firmware Update & Recovery",
            models = "Galaxy S, A, M, Z, Tab series",
            officialPortalName = "Samsung Smart Switch",
            officialUrl = "https://www.samsung.com/us/support/owners/app/smart-switch/",
            verificationNote = "Smart Switch automatically verifies exact model, CSC region, and signed packages.",
            instructions = "Use Smart Switch PC/Mac → More → Emergency Software Recovery & Initialization. Never flash mismatched CSC/model binaries."
        ),
        FirmwareSource(
            manufacturer = "Motorola",
            category = "Official Rescue & Software Fix",
            models = "Moto G, Edge, Razr series",
            officialPortalName = "Motorola Software Fix",
            officialUrl = "https://en-us.support.motorola.com/app/softwarefix",
            verificationNote = "Official signed packages fetched by exact IMEI/model verification.",
            instructions = "Back up data first using Software Fix before choosing Rescue mode (Rescue may erase user data)."
        ),
        FirmwareSource(
            manufacturer = "Nokia / HMD",
            category = "Official Support & Updates",
            models = "Nokia / HMD Android smartphones",
            officialPortalName = "HMD Official Device Support",
            officialUrl = "https://www.hmd.com/en_int/support",
            verificationNote = "Use only authorised support portals and built-in Android OTA updates.",
            instructions = "Check official model support page for regional updates or authorised service centre locator."
        ),
        FirmwareSource(
            manufacturer = "Xiaomi / Redmi / POCO",
            category = "Official Firmware & Support",
            models = "Xiaomi, Redmi, POCO Global/Regional",
            officialPortalName = "Xiaomi Official Support",
            officialUrl = "https://www.mi.com/global/support/",
            verificationNote = "Confirm Global vs Regional ROM code (MI/EU/IN/CN) before any update.",
            instructions = "Use built-in MIUI/HyperOS updater or official Xiaomi support tools. Never flash cross-region ROMs onto locked bootloaders."
        ),
        FirmwareSource(
            manufacturer = "Microsoft Windows 11",
            category = "Official OS Installation Media",
            models = "Windows 11 x64 PCs & Laptops",
            officialPortalName = "Microsoft Software Download",
            officialUrl = "https://www.microsoft.com/software-download/windows11",
            verificationNote = "Compare downloaded ISO SHA-256 hash against Microsoft's published 'Verify your download' table.",
            instructions = "Use Media Creation Tool or verified ISO for repair installs and clean USB installation media."
        ),
        FirmwareSource(
            manufacturer = "Microsoft Windows 10",
            category = "Official OS Installation Media",
            models = "Windows 10 x64 / x86 PCs & Laptops",
            officialPortalName = "Microsoft Software Download",
            officialUrl = "https://www.microsoft.com/software-download/windows10",
            verificationNote = "Always verify official ISO checksum before preparing repair media.",
            instructions = "Use for official WinRE startup repair or in-place upgrade repair while preserving files."
        )
    )

    val driverSources: List<DriverSource> = listOf(
        DriverSource(
            vendor = "Google Android",
            category = "ANDROID_USB",
            title = "Google USB Driver & Platform Tools (ADB/Fastboot)",
            officialUrl = "https://developer.android.com/tools/releases/platform-tools",
            note = "Official signed ADB, Fastboot, and Google USB driver guide for Windows."
        ),
        DriverSource(
            vendor = "Samsung",
            category = "ANDROID_USB",
            title = "Samsung Android USB Driver for Windows",
            officialUrl = "https://developer.samsung.com/android-usb-driver",
            note = "Official signed Windows USB driver for Galaxy ADB/MTP servicing."
        ),
        DriverSource(
            vendor = "Intel",
            category = "WINDOWS_CHIPSET",
            title = "Intel Driver & Support Assistant",
            officialUrl = "https://www.intel.com/content/www/us/en/support/detect.html",
            note = "Official utility for signed Intel chipset, Wi-Fi, Bluetooth, and graphics drivers."
        ),
        DriverSource(
            vendor = "AMD",
            category = "WINDOWS_GPU",
            title = "AMD Drivers & Support",
            officialUrl = "https://www.amd.com/en/support",
            note = "Official signed Ryzen chipset and Radeon graphics drivers."
        ),
        DriverSource(
            vendor = "NVIDIA",
            category = "WINDOWS_GPU",
            title = "NVIDIA Official Driver Downloads",
            officialUrl = "https://www.nvidia.com/Download/index.aspx",
            note = "Official WHQL-signed GeForce and RTX workstation drivers."
        ),
        DriverSource(
            vendor = "HP",
            category = "OEM_SUPPORT",
            title = "HP Software & Driver Downloads",
            officialUrl = "https://support.hp.com/drivers",
            note = "Official BIOS, touchpad, audio, and network drivers by laptop serial."
        ),
        DriverSource(
            vendor = "Dell",
            category = "OEM_SUPPORT",
            title = "Dell Support & Drivers",
            officialUrl = "https://www.dell.com/support/home/en-us",
            note = "Official Service Tag driver lookup and BIOS updates."
        ),
        DriverSource(
            vendor = "Lenovo",
            category = "OEM_SUPPORT",
            title = "Lenovo PC Support & Drivers",
            officialUrl = "https://pcsupport.lenovo.com/",
            note = "Official ThinkPad, IdeaPad, and Legion driver downloads."
        )
    )

    val allowlistedOperations: List<AllowlistedOperation> = listOf(
        AllowlistedOperation(
            key = "GET /api/v1/health",
            commandTemplate = "internal-health-check",
            scope = "Localhost Bridge",
            riskLevel = RiskLevel.SAFE,
            reasonAllowed = "Verifies local companion service status, version, and ADB/Fastboot binary availability."
        ),
        AllowlistedOperation(
            key = "GET /api/v1/windows/sysinfo",
            commandTemplate = "Get-ComputerInfo (allowlisted properties)",
            scope = "Windows Read-Only",
            riskLevel = RiskLevel.SAFE,
            reasonAllowed = "Collects manufacturer, model, OS edition/build, CPU, RAM, BIOS — no modification."
        ),
        AllowlistedOperation(
            key = "POST /api/v1/windows/sfc-verify",
            commandTemplate = "execFile('sfc.exe', ['/verifyonly'])",
            scope = "Windows Diagnostics",
            riskLevel = RiskLevel.SAFE,
            reasonAllowed = "Fixed binary + fixed argument array. Zero shell expansion or user-injected flags."
        ),
        AllowlistedOperation(
            key = "POST /api/v1/windows/dism-check",
            commandTemplate = "execFile('DISM.exe', ['/Online','/Cleanup-Image','/CheckHealth'])",
            scope = "Windows Diagnostics",
            riskLevel = RiskLevel.SAFE,
            reasonAllowed = "Read-only component store health verification."
        ),
        AllowlistedOperation(
            key = "POST /api/v1/windows/dism-scan",
            commandTemplate = "execFile('DISM.exe', ['/Online','/Cleanup-Image','/ScanHealth'])",
            scope = "Windows Diagnostics",
            riskLevel = RiskLevel.SAFE,
            reasonAllowed = "Read-only deep component store scan."
        ),
        AllowlistedOperation(
            key = "GET /api/v1/windows/disk-health",
            commandTemplate = "Get-PhysicalDisk (read-only SMART fields)",
            scope = "Windows Diagnostics",
            riskLevel = RiskLevel.SAFE,
            reasonAllowed = "Reads drive operational status and SMART health flags."
        ),
        AllowlistedOperation(
            key = "GET /api/v1/android/adb-devices",
            commandTemplate = "execFile('adb', ['devices', '-l'])",
            scope = "Android Platform Tools",
            riskLevel = RiskLevel.SAFE,
            reasonAllowed = "Enumerates connected ADB devices and RSA authorisation state."
        ),
        AllowlistedOperation(
            key = "GET /api/v1/android/fastboot-devices",
            commandTemplate = "execFile('fastboot', ['devices'])",
            scope = "Android Platform Tools",
            riskLevel = RiskLevel.SAFE,
            reasonAllowed = "Detects devices in Bootloader/Fastboot mode without flashing or unlocking."
        ),
        AllowlistedOperation(
            key = "BLOCKED: *",
            commandTemplate = "Arbitrary shell / cmd / powershell strings",
            scope = "Security Policy",
            riskLevel = RiskLevel.HIGH,
            reasonAllowed = "PERMANENTLY BLOCKED — prevents command injection, FRP bypass, password extraction, and unauthorised wipes."
        )
    )
}
