package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LaptopWindows
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.NavDestination
import com.example.ui.MainViewModel
import com.example.ui.screens.AndroidRepairScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeviceDetectionScreen
import com.example.ui.screens.DriverCentreScreen
import com.example.ui.screens.FirmwareCentreScreen
import com.example.ui.screens.RepairHistoryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WindowsRepairScreen
import com.example.ui.theme.JmaithaRepairTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            JmaithaRepairTheme(themeMode = settings.themeMode) {
                JmaithaApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JmaithaApp(viewModel: MainViewModel) {
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val host by viewModel.hostDiagnostics.collectAsStateWithLifecycle()
    val usbDevices by viewModel.usbDevices.collectAsStateWithLifecycle()
    val usbEvent by viewModel.usbEventMessage.collectAsStateWithLifecycle()
    val bridgeState by viewModel.bridgeState.collectAsStateWithLifecycle()
    val bridgeBusy by viewModel.isBridgeBusy.collectAsStateWithLifecycle()
    val lastBridgeOutput by viewModel.lastBridgeOutput.collectAsStateWithLifecycle()
    val checksumProgress by viewModel.checksumProgress.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val repairJobs by viewModel.repairJobs.collectAsStateWithLifecycle()
    val logs by viewModel.diagnosticLogs.collectAsStateWithLifecycle()
    val checksums by viewModel.checksumRecords.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back handler returns to Dashboard from any secondary screen
    BackHandler(enabled = destination != NavDestination.DASHBOARD || drawerState.isOpen) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.navigateTo(NavDestination.DASHBOARD)
        }
    }

    val primaryTabs = listOf(
        NavDestination.DASHBOARD,
        NavDestination.WINDOWS_REPAIR,
        NavDestination.ANDROID_REPAIR,
        NavDestination.DEVICE_SCAN,
        NavDestination.CUSTOMERS
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "JMAITHA TECH REPAIR",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Windows & Android Diagnostics Toolkit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    NavDestination.entries.forEach { nav ->
                        NavigationDrawerItem(
                            icon = { Icon(navIcon(nav), contentDescription = null) },
                            label = { Text(nav.title) },
                            selected = destination == nav,
                            onClick = {
                                viewModel.navigateTo(nav)
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("drawer_${nav.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Menu,
                                    contentDescription = "Open navigation menu"
                                )
                            }
                        },
                        title = {
                            Text(
                                text = if (destination == NavDestination.DASHBOARD) {
                                    "JMAITHA Repair"
                                } else {
                                    destination.title
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.navigateTo(NavDestination.SETTINGS) },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Settings and security allowlist"
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            primaryTabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = destination == tab,
                                    onClick = { viewModel.navigateTo(tab) },
                                    icon = { Icon(navIcon(tab), contentDescription = tab.title) },
                                    label = {
                                        Text(
                                            tab.shortLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("bottom_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            primaryTabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = destination == tab,
                                    onClick = { viewModel.navigateTo(tab) },
                                    icon = { Icon(navIcon(tab), contentDescription = tab.title) },
                                    label = { Text(tab.shortLabel) }
                                )
                            }
                        }
                    }

                    when (destination) {
                        NavDestination.DASHBOARD -> DashboardScreen(
                            host = host,
                            usbDevices = usbDevices,
                            bridgeState = bridgeState,
                            jobs = repairJobs,
                            logs = logs,
                            checksums = checksums,
                            onRefreshHost = { viewModel.refreshHostDiagnostics(logSnapshot = true) },
                            onCheckBridge = { viewModel.checkBridgeStatus() },
                            onNavigate = { viewModel.navigateTo(it) }
                        )
                        NavDestination.DEVICE_SCAN -> DeviceDetectionScreen(
                            host = host,
                            devices = usbDevices,
                            lastEventMessage = usbEvent,
                            maskSensitiveIds = settings.maskSensitiveIds,
                            onRescan = { viewModel.scanUsbBus() },
                            onRequestPermission = { viewModel.requestUsbPermission(it) }
                        )
                        NavDestination.WINDOWS_REPAIR -> WindowsRepairScreen(
                            bridgeState = bridgeState,
                            isBridgeBusy = bridgeBusy,
                            lastBridgeOutput = lastBridgeOutput,
                            onCheckBridge = { viewModel.checkBridgeStatus() },
                            onRunBridgeRunbook = { viewModel.runBridgeRunbook(it) }
                        )
                        NavDestination.ANDROID_REPAIR -> AndroidRepairScreen(
                            host = host,
                            usbDevices = usbDevices,
                            onRunBridgeRunbook = { viewModel.runBridgeRunbook(it) }
                        )
                        NavDestination.FIRMWARE_CENTRE -> FirmwareCentreScreen(
                            checksumProgress = checksumProgress,
                            records = checksums,
                            onVerifyFile = { uri, expected, alg, purpose ->
                                viewModel.verifyFileChecksum(uri, expected, alg, purpose)
                            },
                            onDeleteRecord = { viewModel.deleteChecksumRecord(it) }
                        )
                        NavDestination.DRIVER_CENTRE -> DriverCentreScreen()
                        NavDestination.BACKUP_RESTORE -> BackupRestoreScreen(
                            host = host,
                            checksumProgress = checksumProgress,
                            records = checksums,
                            onVerifyBackupFile = { uri, expected, alg, purpose ->
                                viewModel.verifyFileChecksum(uri, expected, alg, purpose)
                            },
                            onDeleteRecord = { viewModel.deleteChecksumRecord(it) }
                        )
                        NavDestination.CUSTOMERS -> CustomersScreen(
                            customers = customers,
                            onAddCustomer = { name, phone, email, notes ->
                                viewModel.addCustomer(name, phone, email, notes)
                            },
                            onDeleteCustomer = { viewModel.deleteCustomer(it) },
                            onCreateJob = { cust, fallback, type, mfg, model, serial, cond, fault, labor, parts, warranty ->
                                viewModel.createRepairJob(
                                    cust, fallback, type, mfg, model, serial, cond, fault, labor, parts, warranty
                                )
                            }
                        )
                        NavDestination.REPAIR_HISTORY -> RepairHistoryScreen(
                            jobs = repairJobs,
                            maskSensitiveIds = settings.maskSensitiveIds,
                            onUpdateJob = { viewModel.updateRepairJob(it) },
                            onDeleteJob = { viewModel.deleteRepairJob(it) },
                            onExportPdf = { viewModel.exportJobPdf(it) }
                        )
                        NavDestination.REPORTS -> ReportsScreen(
                            jobs = repairJobs,
                            logs = logs,
                            onExportAllCsv = { viewModel.exportAllJobsCsv() },
                            onExportJobPdf = { viewModel.exportJobPdf(it) },
                            onClearLogs = { viewModel.clearLogs() }
                        )
                        NavDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            isEndpointPrivate = { viewModel.isBridgeEndpointPrivateOrHttps(it) },
                            onSaveSettings = { t, s, p, m, url, tok ->
                                viewModel.updateSettings(t, s, p, m, url, tok)
                            },
                            onSetTheme = { viewModel.setThemeMode(it) }
                        )
                    }
                }
            }
        }
    }
}

private fun navIcon(nav: NavDestination): ImageVector = when (nav) {
    NavDestination.DASHBOARD -> Icons.Outlined.Dashboard
    NavDestination.DEVICE_SCAN -> Icons.Outlined.Usb
    NavDestination.WINDOWS_REPAIR -> Icons.Outlined.LaptopWindows
    NavDestination.ANDROID_REPAIR -> Icons.Outlined.PhoneAndroid
    NavDestination.FIRMWARE_CENTRE -> Icons.Outlined.SystemUpdateAlt
    NavDestination.DRIVER_CENTRE -> Icons.Outlined.Memory
    NavDestination.BACKUP_RESTORE -> Icons.Outlined.Backup
    NavDestination.CUSTOMERS -> Icons.Outlined.People
    NavDestination.REPAIR_HISTORY -> Icons.Outlined.History
    NavDestination.REPORTS -> Icons.Outlined.Assessment
    NavDestination.SETTINGS -> Icons.Outlined.Settings
}
