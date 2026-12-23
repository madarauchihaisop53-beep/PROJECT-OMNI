package com.omni.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.hilt.navigation.compose.hiltViewModel
import com.omni.core.designsystem.OmniBackground
import com.omni.core.designsystem.OmniColors
import com.omni.feature.assistant.AssistantScreen
import com.omni.feature.assistant.AssistantViewModel
import com.omni.feature.battery.BatteryScreen
import com.omni.feature.battery.BatteryViewModel
import com.omni.feature.dashboard.DashboardScreen
import com.omni.feature.dashboard.DashboardViewModel
import com.omni.feature.device.DeviceScreen
import com.omni.feature.device.DeviceViewModel
import com.omni.feature.performance.PerformanceScreen
import com.omni.feature.performance.PerformanceViewModel
import com.omni.feature.storage.StorageScreen
import com.omni.feature.storage.StorageViewModel

private object Routes {
    const val HOME = "home"
    const val DEVICE = "device"
    const val PERFORMANCE = "performance"
    const val BATTERY = "battery"
    const val ASSISTANT = "assistant"

    /** Secondary detail destination (reached from Home/Device cards). */
    const val STORAGE = "storage"
}

private data class TopDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val TOP_DESTINATIONS = listOf(
    TopDestination(Routes.HOME, "Home", Icons.Filled.Home),
    TopDestination(Routes.DEVICE, "Device", Icons.Filled.PhoneAndroid),
    TopDestination(Routes.PERFORMANCE, "Performance", Icons.Filled.Memory),
    TopDestination(Routes.BATTERY, "Battery", Icons.Filled.BatteryFull),
    TopDestination(Routes.ASSISTANT, "Assistant", Icons.Filled.SmartToy)
)

@Composable
fun OmniApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = OmniColors.Background,
        bottomBar = {
            NavigationBar(
                containerColor = OmniColors.SecondaryBackground,
                tonalElevation = 0.dp
            ) {
                TOP_DESTINATIONS.forEach { destination ->
                    val selected = currentRoute == destination.route ||
                        backStackEntry?.destination?.hierarchy?.any {
                            it.route == destination.route
                        } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (!selected) {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = OmniColors.AccentBlue,
                            selectedTextColor = OmniColors.OnDarkText,
                            unselectedIconColor = OmniColors.SecondaryText,
                            unselectedTextColor = OmniColors.SecondaryText,
                            indicatorColor = OmniColors.GlassSurfaceElevated
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        OmniBackground(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                enterTransition = { androidx.compose.animation.fadeIn() },
                exitTransition = { androidx.compose.animation.fadeOut() },
                popEnterTransition = { androidx.compose.animation.fadeIn() },
                popExitTransition = { androidx.compose.animation.fadeOut() }
            ) {
                composable(Routes.HOME) {
                    DashboardScreen(
                        viewModel = hiltViewModel<DashboardViewModel>(),
                        onOpenDevice = { navController.navigate(Routes.DEVICE) },
                        onOpenPerformance = { navController.navigate(Routes.PERFORMANCE) },
                        onOpenStorage = { navController.navigate(Routes.STORAGE) },
                        onOpenBattery = { navController.navigate(Routes.BATTERY) }
                    )
                }
                composable(Routes.DEVICE) {
                    DeviceScreen(viewModel = hiltViewModel<DeviceViewModel>())
                }
                composable(Routes.PERFORMANCE) {
                    PerformanceScreen(viewModel = hiltViewModel<PerformanceViewModel>())
                }
                composable(Routes.BATTERY) {
                    BatteryScreen(viewModel = hiltViewModel<BatteryViewModel>())
                }
                composable(Routes.ASSISTANT) {
                    AssistantScreen(viewModel = hiltViewModel<AssistantViewModel>())
                }
                composable(Routes.STORAGE) {
                    StorageScreen(viewModel = hiltViewModel<StorageViewModel>())
                }
            }
        }
    }
}
