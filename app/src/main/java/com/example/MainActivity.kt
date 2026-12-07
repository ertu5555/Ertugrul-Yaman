package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.EntityDetailSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.WebPanelScreen
import com.example.ui.theme.HasWaveTheme
import com.example.viewmodel.HasWaveTab
import com.example.viewmodel.HasWaveUiState
import com.example.viewmodel.HasWaveViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: HasWaveViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            HasWaveTheme(darkTheme = uiState.config.darkTheme) {
                HasWaveAppRoot(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

private data class NavItem(
    val tab: HasWaveTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
private fun HasWaveAppRoot(
    uiState: HasWaveUiState,
    viewModel: HasWaveViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (uiState.isLoadingConfig) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    // First-launch setup flow matching KURULUM.md
    if (!uiState.config.isConfigured) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            SetupScreen(
                initialConfig = uiState.config,
                isTestingConnection = uiState.isTestingConnection,
                testSummary = uiState.testSummary,
                onTestConnection = { local, remote, token ->
                    viewModel.testConnection(local, remote, token)
                },
                onSaveAndStart = { local, remote, token ->
                    viewModel.saveAndConnect(
                        localUrl = local,
                        remoteUrl = remote,
                        apiToken = token,
                        navigateToDashboard = true
                    )
                }
            )
        }
        return
    }

    // Return to Dashboard when pressing back from secondary tabs
    BackHandler(enabled = uiState.selectedTab != HasWaveTab.DASHBOARD) {
        viewModel.selectTab(HasWaveTab.DASHBOARD)
    }

    val navItems = remember {
        listOf(
            NavItem(
                tab = HasWaveTab.DASHBOARD,
                labelRes = R.string.nav_dashboard,
                selectedIcon = Icons.Filled.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard,
                tag = "nav_dashboard"
            ),
            NavItem(
                tab = HasWaveTab.DEVICES,
                labelRes = R.string.nav_devices,
                selectedIcon = Icons.Filled.Devices,
                unselectedIcon = Icons.Outlined.Devices,
                tag = "nav_devices"
            ),
            NavItem(
                tab = HasWaveTab.WEB_PANEL,
                labelRes = R.string.nav_web_panel,
                selectedIcon = Icons.Filled.Language,
                unselectedIcon = Icons.Outlined.Language,
                tag = "nav_web_panel"
            ),
            NavItem(
                tab = HasWaveTab.SETTINGS,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                tag = "nav_settings"
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.tag)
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (uiState.selectedTab) {
                        HasWaveTab.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            onRefresh = { viewModel.connectAndSync(forceResolve = true) },
                            onOpenSettings = { viewModel.selectTab(HasWaveTab.SETTINGS) },
                            onToggleEntity = { viewModel.toggleEntity(it) },
                            onInspectEntity = { viewModel.inspectEntity(it.entityId) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) }
                        )
                        HasWaveTab.DEVICES -> DevicesScreen(
                            uiState = uiState,
                            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                            onCategorySelected = { viewModel.selectCategory(it) },
                            onToggleEntity = { viewModel.toggleEntity(it) },
                            onInspectEntity = { viewModel.inspectEntity(it.entityId) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onRefresh = { viewModel.connectAndSync(forceResolve = false) }
                        )
                        HasWaveTab.WEB_PANEL -> WebPanelScreen(
                            uiState = uiState,
                            onRefreshConnection = { viewModel.connectAndSync(forceResolve = true) },
                            onOpenSettings = { viewModel.selectTab(HasWaveTab.SETTINGS) }
                        )
                        HasWaveTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onTestConnection = { local, remote, token ->
                                viewModel.testConnection(local, remote, token)
                            },
                            onSaveConnection = { local, remote, token ->
                                viewModel.saveAndConnect(
                                    localUrl = local,
                                    remoteUrl = remote,
                                    apiToken = token,
                                    navigateToDashboard = false
                                )
                            },
                            onUpdateRouting = { viewModel.updateRoutingPreference(it) },
                            onUpdateRefreshInterval = { viewModel.updateRefreshInterval(it) },
                            onToggleDarkTheme = { viewModel.toggleDarkTheme(it) },
                            onResetConfig = { viewModel.resetConfiguration() }
                        )
                    }
                }
            }
        }
    }

    // Fine-grained control bottom sheet
    uiState.inspectedEntity?.let { entity ->
        EntityDetailSheet(
            entity = entity,
            isFavorite = entity.entityId in uiState.config.favoriteEntityIds,
            onDismiss = { viewModel.inspectEntity(null) },
            onToggleFavorite = { viewModel.toggleFavorite(entity.entityId) },
            onToggle = { viewModel.toggleEntity(entity) },
            onSetBrightness = { viewModel.setLightBrightness(entity.entityId, it) },
            onSetColorTemp = { viewModel.setLightColorTemp(entity.entityId, it) },
            onSetClimateTemp = { viewModel.setClimateTemperature(entity.entityId, it) },
            onSetClimateMode = { viewModel.setClimateHvacMode(entity.entityId, it) },
            onControlCover = { viewModel.controlCover(entity.entityId, it) },
            onControlMedia = { viewModel.controlMedia(entity.entityId, it) },
            onSetMediaVolume = { viewModel.setMediaVolume(entity.entityId, it) },
            onSetFanPercentage = { viewModel.setFanPercentage(entity.entityId, it) }
        )
    }
}
