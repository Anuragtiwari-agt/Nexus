package com.nexusremote.core.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexusremote.core.navigation.Screen
import com.nexusremote.core.theme.NexusTheme

data class PrimaryNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

val PrimaryNavDestinations = listOf(
    PrimaryNavDestination(Screen.Dashboard.route, "Home", Icons.Default.Dashboard),
    PrimaryNavDestination(Screen.RemoteMouse.route, "Controls", Icons.Default.Gamepad),
    PrimaryNavDestination(Screen.ScreenMirroring.route, "Mirror", Icons.Default.Cast),
    PrimaryNavDestination(Screen.FileManager.route, "Files", Icons.Default.Folder),
    PrimaryNavDestination(Screen.ConnectedDevices.route, "Devices", Icons.Default.Computer),
    PrimaryNavDestination(Screen.Settings.route, "Settings", Icons.Default.Settings),
)

@Composable
fun NexusBottomNavigation(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NexusTheme.colors
    val haptics = rememberHapticTrigger()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(26.dp),
        color = colors.secondaryBackground,
        tonalElevation = 6.dp,
    ) {
        NavigationBar(
            modifier = Modifier.height(68.dp),
            containerColor = colors.secondaryBackground,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            PrimaryNavDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val iconTint by animateColorAsState(
                    targetValue = if (selected) colors.primaryAccent else colors.mutedText,
                    animationSpec = tween(220),
                    label = "nav_tint",
                )
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        haptics()
                        onSelect(dest.route)
                    },
                    icon = { Icon(dest.icon, contentDescription = dest.label, tint = iconTint) },
                    label = {
                        Text(
                            text = dest.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = colors.primaryAccent.copy(alpha = 0.16f),
                        selectedTextColor = colors.primaryAccent,
                        unselectedTextColor = colors.mutedText,
                    ),
                )
            }
        }
    }
}

@Composable
fun NexusNavigationRail(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NexusTheme.colors
    val haptics = rememberHapticTrigger()
    NavigationRail(
        modifier = modifier,
        containerColor = colors.secondaryBackground,
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        PrimaryNavDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationRailItem(
                selected = selected,
                onClick = {
                    haptics()
                    onSelect(dest.route)
                },
                icon = { Icon(dest.icon, contentDescription = dest.label) },
                label = { Text(dest.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    indicatorColor = colors.primaryAccent.copy(alpha = 0.16f),
                    selectedIconColor = colors.primaryAccent,
                    selectedTextColor = colors.primaryAccent,
                    unselectedIconColor = colors.mutedText,
                    unselectedTextColor = colors.mutedText,
                ),
            )
        }
    }
}
