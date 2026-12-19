package com.nexusremote.core.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nexusremote.core.components.NexusBottomNavigation
import com.nexusremote.core.components.NexusNavigationRail
import com.nexusremote.core.components.PrimaryNavDestinations
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.theme.LocalGlassNavBottomPadding
import com.nexusremote.core.theme.NexusGlassBackground
import com.nexusremote.features.about.AboutScreen
import com.nexusremote.features.about.ToolsHubScreen
import com.nexusremote.features.activity_logs.ActivityHistoryScreen
import com.nexusremote.features.app_manager.AppManagerScreen
import com.nexusremote.features.clipboard.ClipboardScreen
import com.nexusremote.features.dashboard.DashboardScreen
import com.nexusremote.features.devices.DeviceSelectionScreen
import com.nexusremote.features.file_manager.FileManagerScreen
import com.nexusremote.features.keyboard.KeyboardScreen
import com.nexusremote.features.media_control.MediaControlScreen
import com.nexusremote.features.onboarding.OnboardingScreen
import com.nexusremote.features.onboarding.SplashScreen
import com.nexusremote.features.pairing.DevicePairingScreen
import com.nexusremote.features.permissions.PermissionsScreen
import com.nexusremote.features.power_control.PowerControlScreen
import com.nexusremote.features.remote_mouse.RemoteMouseScreen
import com.nexusremote.features.screen_mirror.ScreenMirrorScreen
import com.nexusremote.features.settings.SettingsScreen
import com.nexusremote.features.system_monitor.SystemMonitorScreen

@Composable
fun NexusNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val tokens = GlassTheme.tokens

    val showPrimaryNav = PrimaryNavDestinations.any { it.route == currentRoute }

    val navigatePrimary: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Screen.Dashboard.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NexusGlassBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val floatingBottomClearance = if (showPrimaryNav && !useRail) {
                88.dp + navBarInset
            } else {
                navBarInset + 16.dp
            }

            CompositionLocalProvider(LocalGlassNavBottomPadding provides floatingBottomClearance) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (showPrimaryNav && useRail) {
                            NexusNavigationRail(currentRoute = currentRoute, onSelect = navigatePrimary)
                        }

                        NavHost(
                            navController = navController,
                            startDestination = Screen.Splash.route,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            enterTransition = {
                                fadeIn(animationSpec = tween(if (tokens.reduceMotion) 0 else 220))
                            },
                            exitTransition = {
                                fadeOut(animationSpec = tween(if (tokens.reduceMotion) 0 else 180))
                            },
                        ) {
                            composable(Screen.Splash.route) {
                                SplashScreen(
                                    onNavigateOnboarding = {
                                        navController.navigate(Screen.Onboarding.route) {
                                            popUpTo(Screen.Splash.route) { inclusive = true }
                                        }
                                    },
                                    onNavigateDeviceSelection = {
                                        navController.navigate(Screen.DeviceSelection.route) {
                                            popUpTo(Screen.Splash.route) { inclusive = true }
                                        }
                                    },
                                )
                            }
                            composable(Screen.Onboarding.route) {
                                OnboardingScreen(
                                    onPairComputer = { navController.navigate(Screen.DevicePairing.route) },
                                    onConnectExisting = {
                                        navController.navigate(Screen.DeviceSelection.route) {
                                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                                        }
                                    },
                                )
                            }
                            composable(Screen.DevicePairing.route) {
                                DevicePairingScreen(
                                    onBack = { navController.popBackStack() },
                                    onPairedAndConnected = {
                                        navController.navigate(Screen.Dashboard.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    },
                                )
                            }
                            composable(Screen.DeviceSelection.route) {
                                DeviceSelectionScreen(
                                    title = "Select Computer",
                                    onBack = null,
                                    onAddComputer = { navController.navigate(Screen.DevicePairing.route) },
                                    onOpenDashboard = {
                                        navController.navigate(Screen.Dashboard.route) {
                                            launchSingleTop = true
                                        }
                                    },
                                )
                            }
                            composable(Screen.Dashboard.route) {
                                DashboardScreen(onNavigate = { route -> navController.navigate(route) })
                            }
                            composable(Screen.RemoteMouse.route) {
                                RemoteMouseScreen(
                                    onOpenKeyboard = { navController.navigate(Screen.Keyboard.route) },
                                    onOpenScreenMirror = { navController.navigate(Screen.ScreenMirroring.route) },
                                )
                            }
                            composable(Screen.Keyboard.route) {
                                KeyboardScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Screen.ScreenMirroring.route) {
                                ScreenMirrorScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Screen.FileManager.route) {
                                FileManagerScreen()
                            }
                            composable(Screen.ToolsHub.route) {
                                ToolsHubScreen(onNavigate = { route -> navController.navigate(route) })
                            }
                            composable(Screen.SystemMonitor.route) {
                                SystemMonitorScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Screen.PowerManagement.route) {
                                PowerControlScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Screen.AppManager.route) {
                                AppManagerScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Screen.MediaController.route) {
                                MediaControlScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Screen.Clipboard.route) {
                                ClipboardScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Screen.ConnectedDevices.route) {
                                DeviceSelectionScreen(
                                    title = "Connected Devices",
                                    onBack = null,
                                    onAddComputer = { navController.navigate(Screen.DevicePairing.route) },
                                    onOpenDashboard = { navigatePrimary(Screen.Dashboard.route) },
                                )
                            }
                            composable(Screen.ActivityHistory.route) {
                                ActivityHistoryScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Screen.Permissions.route) {
                                PermissionsScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Screen.Settings.route) {
                                SettingsScreen(
                                    onBack = null,
                                    onManageComputers = { navigatePrimary(Screen.ConnectedDevices.route) },
                                    onOpenAbout = { navController.navigate(Screen.About.route) },
                                )
                            }
                            composable(Screen.About.route) {
                                AboutScreen(onBack = { navController.popBackStack() })
                            }
                        }
                    }

                    // Floating Liquid Glass bottom navigation pill overlaid over the active screen
                    AnimatedVisibility(
                        visible = showPrimaryNav && !useRail,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 2 }),
                        exit = fadeOut(tween(150)) + slideOutVertically(targetOffsetY = { it / 2 }),
                    ) {
                        NexusBottomNavigation(
                            currentRoute = currentRoute,
                            onSelect = navigatePrimary,
                        )
                    }
                }
            }
        }
    }
}
