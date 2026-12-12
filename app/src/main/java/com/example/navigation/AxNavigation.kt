package com.example.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.AxChargeViewModel
import com.example.ui.screens.BatteryHealthScreen
import com.example.ui.screens.ChargerAnalyzerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeviceInfoScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LiveMonitorScreen
import com.example.ui.screens.SessionDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalAxThemeTokens

object AxNavRoutes {
    const val HOME = "home"
    const val LIVE = "live"
    const val CHARGER = "charger"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val HEALTH = "battery_health"
    const val DEVICE_INFO = "device_info"
    const val SESSION_DETAIL = "session_detail/{sessionId}"

    fun sessionDetail(sessionId: Long): String = "session_detail/$sessionId"
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(AxNavRoutes.HOME, "Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavItem(AxNavRoutes.LIVE, "Live", Icons.Rounded.ShowChart, Icons.Outlined.ShowChart),
    BottomNavItem(AxNavRoutes.CHARGER, "Charger", Icons.Rounded.Bolt, Icons.Outlined.Bolt),
    BottomNavItem(AxNavRoutes.HISTORY, "Riwayat", Icons.Rounded.History, Icons.Outlined.History),
    BottomNavItem(AxNavRoutes.SETTINGS, "Pengaturan", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun AxChargeAppShell(viewModel: AxChargeViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val tokens = LocalAxThemeTokens.current

    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val samples by viewModel.samples.collectAsStateWithLifecycle()
    val liveStats by viewModel.liveStats.collectAsStateWithLifecycle()
    val estimate by viewModel.chargingEstimate.collectAsStateWithLifecycle()
    val isMonitoringActive by viewModel.isMonitoringActive.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val sessionCount by viewModel.sessionCount.collectAsStateWithLifecycle()
    val pointCount by viewModel.pointCount.collectAsStateWithLifecycle()
    val deviceInfo by viewModel.deviceInfo.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.uiMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val topLevelRoutes = remember { bottomNavItems.map { it.route }.toSet() }
    val showBottomBar = currentDestination?.route in topLevelRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = tokens.navBarBackground,
                    contentColor = tokens.navBarContent,
                    windowInsets = NavigationBarDefaults.windowInsets
                ) {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = tokens.navBarSelected,
                                selectedTextColor = tokens.navBarSelected,
                                unselectedIconColor = tokens.navBarContent,
                                unselectedTextColor = tokens.navBarContent,
                                indicatorColor = tokens.navBarSelected.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier.testTag("nav_${item.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AxNavRoutes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AxNavRoutes.HOME) {
                DashboardScreen(
                    telemetry = telemetry,
                    liveStats = liveStats,
                    estimate = estimate,
                    prefs = prefs,
                    isMonitoringActive = isMonitoringActive,
                    onOpenSettings = { navigateTopLevel(AxNavRoutes.SETTINGS) },
                    onOpenLive = { navigateTopLevel(AxNavRoutes.LIVE) },
                    onOpenHealth = { navController.navigate(AxNavRoutes.HEALTH) },
                    onOpenDeviceInfo = { navController.navigate(AxNavRoutes.DEVICE_INFO) }
                )
            }

            composable(AxNavRoutes.LIVE) {
                LiveMonitorScreen(
                    telemetry = telemetry,
                    samples = samples,
                    stats = liveStats,
                    estimate = estimate,
                    prefs = prefs,
                    isMonitoringActive = isMonitoringActive,
                    onResetBuffer = { viewModel.clearLiveBuffer() }
                )
            }

            composable(AxNavRoutes.CHARGER) {
                ChargerAnalyzerScreen(
                    telemetry = telemetry,
                    samples = samples,
                    stats = liveStats,
                    prefs = prefs,
                    onSaveManualSpec = { viewModel.updateManualChargerSpec(it) }
                )
            }

            composable(AxNavRoutes.HISTORY) {
                HistoryScreen(
                    sessions = sessions,
                    prefs = prefs,
                    onOpenSession = { id -> navController.navigate(AxNavRoutes.sessionDetail(id)) },
                    onDeleteSession = { id -> viewModel.deleteSession(id) },
                    onDeleteAllSessions = { viewModel.deleteAllSessions() },
                    onExportCsv = { uri -> viewModel.exportCsvToUri(uri) },
                    onExportPdf = { uri -> viewModel.exportPdfToUri(uri) }
                )
            }

            composable(AxNavRoutes.SETTINGS) {
                SettingsScreen(
                    prefs = prefs,
                    sessionCount = sessionCount,
                    pointCount = pointCount,
                    onSetTheme = { viewModel.setThemeMode(it) },
                    onSetAnimations = { viewModel.setAnimationsEnabled(it) },
                    onSetMonitoring = { viewModel.setMonitoringEnabled(it) },
                    onSetBackgroundNotification = { viewModel.setBackgroundNotificationEnabled(it) },
                    onSetIntervalMs = { viewModel.setPollingIntervalMs(it) },
                    onSetCurrentUnit = { viewModel.setCurrentUnit(it) },
                    onSetVoltageUnit = { viewModel.setVoltageUnit(it) },
                    onUpdateAlerts = { viewModel.updateAlertSettings(it) },
                    onExportCsv = { uri -> viewModel.exportCsvToUri(uri) },
                    onExportPdf = { uri -> viewModel.exportPdfToUri(uri) },
                    onDeleteAllHistory = { viewModel.deleteAllSessions() },
                    onOpenHealth = { navController.navigate(AxNavRoutes.HEALTH) },
                    onOpenDeviceInfo = { navController.navigate(AxNavRoutes.DEVICE_INFO) }
                )
            }

            composable(AxNavRoutes.HEALTH) {
                BatteryHealthScreen(
                    telemetry = telemetry,
                    samples = samples,
                    stats = liveStats,
                    estimate = estimate,
                    sessions = sessions,
                    prefs = prefs,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AxNavRoutes.DEVICE_INFO) {
                DeviceInfoScreen(
                    deviceInfo = deviceInfo,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = AxNavRoutes.SESSION_DETAIL,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { entry ->
                val sessionId = entry.arguments?.getLong("sessionId") ?: 0L
                val session by viewModel.observeSession(sessionId).collectAsStateWithLifecycle(initialValue = null)
                val points by viewModel.observeSessionPoints(sessionId).collectAsStateWithLifecycle(initialValue = emptyList())
                SessionDetailScreen(
                    session = session,
                    points = points,
                    prefs = prefs,
                    onBack = { navController.popBackStack() },
                    onDeleteSession = { viewModel.deleteSession(it) },
                    onExportSessionPdf = { id, uri -> viewModel.exportSingleSessionPdfToUri(id, uri) }
                )
            }
        }
    }
}
