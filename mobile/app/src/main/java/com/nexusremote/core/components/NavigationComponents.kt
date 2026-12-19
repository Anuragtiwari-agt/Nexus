package com.nexusremote.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nexusremote.core.navigation.Screen
import com.nexusremote.core.theme.GlassTheme

data class PrimaryNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

val PrimaryNavDestinations = listOf(
    PrimaryNavDestination(Screen.Dashboard.route, "Dashboard", Icons.Default.Dashboard),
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
    GlassNavigationBar(
        destinations = PrimaryNavDestinations,
        currentRoute = currentRoute,
        onSelect = onSelect,
        modifier = modifier,
    )
}

@Composable
fun NexusNavigationRail(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GlassTheme.tokens
    val haptics = rememberHapticTrigger()
    val railShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)

    NavigationRail(
        modifier = modifier
            .padding(vertical = 8.dp)
            .clip(railShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(tokens.floatingBarTint, tokens.backgroundMain.copy(alpha = 0.90f)),
                ),
            )
            .border(1.dp, tokens.borderSubtle, railShape),
        containerColor = Color.Transparent,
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
                    indicatorColor = tokens.primaryAccent.copy(alpha = 0.20f),
                    selectedIconColor = tokens.primaryAccent,
                    selectedTextColor = tokens.primaryAccent,
                    unselectedIconColor = tokens.textMuted,
                    unselectedTextColor = tokens.textSecondary,
                ),
            )
        }
    }
}
