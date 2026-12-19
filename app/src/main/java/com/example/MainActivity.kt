package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.i18n.ProvideAppLocale
import com.example.ui.screens.ConsentLabScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.NetworkLabScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.state.ResearchViewModel
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldSoft
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.StatusPrivacyTheme
import kotlinx.coroutines.launch

private object Routes {
    const val DASHBOARD = "dashboard"
    const val LAB = "lab"
    const val LOGS = "logs"
    const val NETWORK = "network"
    const val REPORT = "report"
}

private data class NavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItem(Routes.DASHBOARD, R.string.nav_dashboard, Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    NavItem(Routes.LAB, R.string.nav_lab, Icons.Rounded.Biotech, Icons.Outlined.Biotech),
    NavItem(Routes.LOGS, R.string.nav_logs, Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen),
    NavItem(Routes.NETWORK, R.string.nav_network, Icons.Rounded.NetworkCheck, Icons.Outlined.NetworkCheck),
    NavItem(Routes.REPORT, R.string.nav_report, Icons.Rounded.Description, Icons.Outlined.Description)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            StatusPrivacyTheme {
                ResearchAppRoot()
            }
        }
    }
}

@Composable
private fun ResearchAppRoot(viewModel: ResearchViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    ProvideAppLocale(languageCode = state.languageCode) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: Routes.DASHBOARD

        val navigateTab: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = CyberVoid,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = CyberSurface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyberEmerald,
                                        selectedTextColor = CyberEmerald,
                                        indicatorColor = CyberEmeraldSoft,
                                        unselectedIconColor = CyberTextSecondary,
                                        unselectedTextColor = CyberTextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_${item.route}")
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
                            containerColor = CyberSurface,
                            contentColor = CyberTextPrimary
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyberEmerald,
                                        selectedTextColor = CyberEmerald,
                                        indicatorColor = CyberEmeraldSoft,
                                        unselectedIconColor = CyberTextSecondary,
                                        unselectedTextColor = CyberTextSecondary
                                    ),
                                    modifier = Modifier.testTag("rail_${item.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.DASHBOARD,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.DASHBOARD) {
                            DashboardScreen(
                                state = state,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onNavigateToLab = { navigateTab(Routes.LAB) },
                                onNavigateToLogs = { navigateTab(Routes.LOGS) },
                                onDeleteEvent = viewModel::deleteEvent
                            )
                        }
                        composable(Routes.LAB) {
                            ConsentLabScreen(
                                state = state,
                                onAddAccount = viewModel::addAccount,
                                onToggleReceipts = viewModel::toggleAccountReceipts,
                                onToggleConsent = viewModel::toggleAccountConsent,
                                onDeleteAccount = viewModel::deleteAccount,
                                onCreatePost = viewModel::createStatusPost,
                                onRecordEvent = viewModel::recordControlledEvent,
                                onRunAbPair = viewModel::runPairedAbComparison
                            )
                        }
                        composable(Routes.LOGS) {
                            LogsScreen(
                                state = state,
                                onUpdateCorrelationWindow = viewModel::updateCorrelationWindow,
                                onRerunEngine = viewModel::rerunEngine,
                                onImportRaw = viewModel::importLogContent,
                                onBuildExportJson = viewModel::buildExportJson,
                                onDeleteEvent = viewModel::deleteEvent,
                                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                        composable(Routes.NETWORK) {
                            NetworkLabScreen(
                                state = state,
                                onRefreshTransport = viewModel::refreshLiveTransport,
                                onSaveSnapshot = viewModel::saveLiveTransportSnapshot,
                                onAddObservation = viewModel::addLabNetworkObservation,
                                onDeleteObservation = viewModel::deleteNetworkObservation
                            )
                        }
                        composable(Routes.REPORT) {
                            ReportScreen(
                                state = state,
                                onSetLanguage = viewModel::setLanguage,
                                onBuildReportMarkdown = viewModel::buildAcademicReportMarkdown,
                                onReloadDemo = viewModel::reloadDemoData,
                                onWipeAllData = viewModel::wipeAllData,
                                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                    }
                }
            }
        }
    }
}
