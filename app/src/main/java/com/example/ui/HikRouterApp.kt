package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.FloatingScrubNavBar
import com.example.ui.components.FloatingScrubPreviewOverlay
import com.example.ui.components.NavTabItem
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.InternetScreen
import com.example.ui.screens.RouterConnectionGateScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.WifiScreen
import com.example.ui.theme.HikRouterTheme

object RouterRoutes {
  const val DASHBOARD = "dashboard"
  const val DEVICES = "devices"
  const val WIFI = "wifi"
  const val INTERNET = "internet"
  const val TOOLS = "tools"
}

private val RouterTabs =
  listOf(
    NavTabItem(RouterRoutes.DASHBOARD, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavTabItem(RouterRoutes.DEVICES, "Devices", Icons.Filled.Devices, Icons.Outlined.Devices),
    NavTabItem(RouterRoutes.WIFI, "Wi-Fi", Icons.Filled.Wifi, Icons.Outlined.Wifi),
    NavTabItem(RouterRoutes.INTERNET, "Internet", Icons.Filled.Language, Icons.Outlined.Language),
    NavTabItem(RouterRoutes.TOOLS, "Tools", Icons.Filled.Build, Icons.Outlined.Build),
  )

private fun routeIndex(route: String?): Int {
  val idx = RouterTabs.indexOfFirst { it.route == route }
  return if (idx >= 0) idx else 0
}

@Composable
fun HikRouterApp(
  viewModel: RouterViewModel,
  pendingRoute: String? = null,
  onConsumePendingRoute: () -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.snackbarEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  HikRouterTheme(darkTheme = uiState.userPrefs.darkTheme) {
    Crossfade(
      targetState = uiState.isAuthenticated,
      animationSpec = tween(durationMillis = 260),
      label = "startup_auth_crossfade",
    ) { authenticated ->
    if (!authenticated) {
      RouterConnectionGateScreen(
        uiState = uiState,
        onLogin = viewModel::login,
        onRetryAutoConnect = viewModel::retryAutoConnect,
        onOpenManualSetup = viewModel::openManualPasswordSetup,
      )
    } else {
      val navController = rememberNavController()
      val backStackEntry by navController.currentBackStackEntryAsState()
      val currentRoute = backStackEntry?.destination?.route ?: RouterRoutes.DASHBOARD

      val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
          popUpTo(navController.graph.findStartDestination().id) { saveState = true }
          launchSingleTop = true
          restoreState = true
        }
      }

      LaunchedEffect(pendingRoute, uiState.isAuthenticated) {
        if (uiState.isAuthenticated && !pendingRoute.isNullOrBlank()) {
          val validRoute =
            when (pendingRoute) {
              RouterRoutes.DEVICES -> RouterRoutes.DEVICES
              RouterRoutes.TOOLS -> RouterRoutes.TOOLS
              RouterRoutes.WIFI -> RouterRoutes.WIFI
              RouterRoutes.INTERNET -> RouterRoutes.INTERNET
              else -> RouterRoutes.DASHBOARD
            }
          navigateToTab(validRoute)
          onConsumePendingRoute()
        }
      }

      val currentTabIndex = routeIndex(currentRoute)
      var isScrubbingNav by remember { mutableStateOf(false) }
      var scrubPreviewIndex by remember { mutableIntStateOf(currentTabIndex) }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Box(modifier = Modifier.fillMaxSize()) {
          Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
              SnackbarHost(
                hostState = snackbarHostState,
                modifier = if (!useRail) Modifier.padding(bottom = 84.dp) else Modifier,
              )
            },
          ) { innerPadding ->
            val contentBottomPadding =
              if (!useRail) innerPadding.calculateBottomPadding() + 82.dp
              else innerPadding.calculateBottomPadding()

            Row(
              modifier =
                Modifier
                  .fillMaxSize()
                  .padding(
                    top = innerPadding.calculateTopPadding(),
                    bottom = contentBottomPadding,
                  ),
            ) {
              if (useRail) {
                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                  RouterTabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationRailItem(
                      selected = selected,
                      onClick = { navigateToTab(tab.route) },
                      icon = {
                        Icon(
                          imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                          contentDescription = tab.label,
                        )
                      },
                      label = {
                        Text(
                          text = tab.label,
                          maxLines = 1,
                          softWrap = false,
                          overflow = TextOverflow.Ellipsis,
                        )
                      },
                      modifier = Modifier.testTag("nav_rail_${tab.route}"),
                    )
                  }
                }
              }

              Box(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentAlignment = Alignment.TopCenter,
              ) {
                Column(
                  modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
                ) {
                  NavHost(
                    navController = navController,
                    startDestination = RouterRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f),
                    enterTransition = {
                      val forward =
                        routeIndex(targetState.destination.route) >=
                          routeIndex(initialState.destination.route)
                      slideInHorizontally(
                        animationSpec = tween(durationMillis = 390, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> (if (forward) 1 else -1) * (fullWidth / 8) },
                      ) + fadeIn(animationSpec = tween(durationMillis = 320))
                    },
                    exitTransition = {
                      val forward =
                        routeIndex(targetState.destination.route) >=
                          routeIndex(initialState.destination.route)
                      slideOutHorizontally(
                        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> (if (forward) -1 else 1) * (fullWidth / 10) },
                      ) + fadeOut(animationSpec = tween(durationMillis = 240))
                    },
                    popEnterTransition = {
                      val forward =
                        routeIndex(targetState.destination.route) >=
                          routeIndex(initialState.destination.route)
                      slideInHorizontally(
                        animationSpec = tween(durationMillis = 390, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> (if (forward) 1 else -1) * (fullWidth / 8) },
                      ) + fadeIn(animationSpec = tween(durationMillis = 320))
                    },
                    popExitTransition = {
                      val forward =
                        routeIndex(targetState.destination.route) >=
                          routeIndex(initialState.destination.route)
                      slideOutHorizontally(
                        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> (if (forward) -1 else 1) * (fullWidth / 10) },
                      ) + fadeOut(animationSpec = tween(durationMillis = 240))
                    },
                  ) {
                  composable(RouterRoutes.DASHBOARD) {
                    DashboardScreen(
                      uiState = uiState,
                      onRefresh = viewModel::refreshAllData,
                      onToggleTheme = viewModel::toggleDarkTheme,
                      onNavigateDevices = { navigateToTab(RouterRoutes.DEVICES) },
                      onNavigateWifi = { navigateToTab(RouterRoutes.WIFI) },
                      onNavigateSpeedTest = { navigateToTab(RouterRoutes.INTERNET) },
                      onToggleLedStatus = viewModel::toggleLedStatusQuick,
                      onRebootRouter = viewModel::rebootRouter,
                      onCycleThroughputAnimation = viewModel::cycleThroughputAnimation,
                      onCheckFirmware = viewModel::checkFirmwareAndSystem,
                    )
                  }
                  composable(RouterRoutes.DEVICES) {
                    DevicesScreen(
                      uiState = uiState,
                      onSearchChange = viewModel::updateDeviceSearch,
                      onFilterChange = viewModel::updateDeviceFilter,
                      onRefresh = viewModel::refreshDevices,
                      onSaveDeviceQos = viewModel::saveDeviceQos,
                      onAddBlacklistMac = viewModel::addBlacklistMac,
                      onUnblockBlacklisted = viewModel::unblockBlacklistedMac,
                      onAddWhitelistMac = viewModel::addWhitelistMac,
                      onRemoveWhitelistMac = viewModel::removeWhitelistMac,
                      onSwitchMacFilterMode = viewModel::switchMacFilterMode,
                      onSetDeviceIcon = viewModel::setDeviceIcon,
                      onTrustAlert = viewModel::trustIntruderAlert,
                      onBlockAlert = viewModel::blockIntruderAlert,
                    )
                  }
                  composable(RouterRoutes.WIFI) {
                    WifiScreen(
                      uiState = uiState,
                      onSaveBasicAndAdv = { basic, adv, power ->
                        viewModel.saveWifiBasicAndAdv(basic, adv, power)
                      },
                      onSaveGuest = viewModel::saveGuestWifi,
                      onSaveHardware = viewModel::saveWifiHardware,
                      onTriggerWpsPbc = viewModel::triggerWpsPbc,
                    )
                  }
                  composable(RouterRoutes.INTERNET) {
                    InternetScreen(
                      uiState = uiState,
                      onStartSpeedTest = viewModel::startSpeedTest,
                      onStopSpeedTest = viewModel::stopSpeedTest,
                      onSaveWan = viewModel::saveWanSettings,
                      onSaveWanAdvanced = viewModel::saveWanAdvancedSettings,
                      onSaveLan = viewModel::saveLanSettings,
                      onAddStaticBinding = viewModel::addStaticIpBinding,
                      onRemoveStaticBinding = viewModel::removeStaticIpBinding,
                    )
                  }
                  composable(RouterRoutes.TOOLS) {
                    ToolsScreen(
                      uiState = uiState,
                      onToggleIntruderMonitor = viewModel::setIntruderMonitorEnabled,
                      onIntruderIntervalChange = viewModel::setIntruderPollInterval,
                      onTrustIntruderAlert = viewModel::trustIntruderAlert,
                      onBlockIntruderAlert = viewModel::blockIntruderAlert,
                      onClearIntruderAlerts = viewModel::clearIntruderAlerts,
                      onNotificationPermissionDenied = viewModel::onNotificationPermissionDenied,
                      onToggleAutoMaintenance = viewModel::toggleAutoMaintenance,
                      onPollingIntervalChange = viewModel::updatePollingInterval,
                      onChangePassword = viewModel::changeAdminPassword,
                      onEditSavedCredentials = viewModel::openManualPasswordSetup,
                      onExportConfig = viewModel::exportConfigToUri,
                      onImportConfig = viewModel::prepareRestoreFromUri,
                      onConfirmRestoreBackup = viewModel::confirmRestoreBackup,
                      onDismissRestorePreview = viewModel::dismissRestorePreview,
                      onConfirmNativeRestore = viewModel::confirmNativeRestore,
                      onDismissNativeRestore = viewModel::dismissNativeRestore,
                    )
                  }
                }
              }
            }
          }
          }

          if (!useRail) {
            FloatingScrubPreviewOverlay(
              visible = isScrubbingNav,
              previewTab = RouterTabs.getOrNull(scrubPreviewIndex),
              isDarkTheme = uiState.userPrefs.darkTheme,
            )
            FloatingScrubNavBar(
              tabs = RouterTabs,
              selectedIndex = currentTabIndex,
              onSelectTab = { route ->
                if (route != currentRoute) {
                  navigateToTab(route)
                }
              },
              onScrubStateChange = { scrubbing, idx ->
                isScrubbingNav = scrubbing
                scrubPreviewIndex = idx
              },
              modifier = Modifier.align(Alignment.BottomCenter),
            )
          }
        }

        uiState.rebootCountdownSec?.let { remaining ->
          AlertDialog(
            onDismissRequest = {},
            title = { Text("Router Rebooting...") },
            text = {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator()
                Text(
                  text = "Reconnecting in ${remaining}s",
                  style = MaterialTheme.typography.titleMedium,
                )
              }
            },
            confirmButton = {},
          )
        }
      }
    }
    }
  }
}
