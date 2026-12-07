package com.nexusremote

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Speed
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.nexusremote.core.components.ConnectionStatusIndicator
import com.nexusremote.core.components.DeviceStatusCard
import com.nexusremote.core.components.MetricCard
import com.nexusremote.core.components.NexusBottomNavigation
import com.nexusremote.core.components.QuickControlTile
import com.nexusremote.core.navigation.Screen
import com.nexusremote.core.theme.NexusRemoteTheme
import com.nexusremote.core.theme.NexusTheme
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.ConnectionType
import com.nexusremote.features.about.AboutScreen
import com.nexusremote.features.about.ToolsHubScreen
import org.junit.Rule
import org.junit.Test

class ComposeUiScreensTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun aboutScreen_displaysVersionAndProtocol() {
        composeTestRule.setContent {
            NexusRemoteTheme(darkTheme = true) {
                AboutScreen(onBack = {})
            }
        }
        composeTestRule.onNodeWithText("NEXUS Remote — Android Client").assertIsDisplayed()
        composeTestRule.onNodeWithText("Protocol Version: 1.0").assertIsDisplayed()
    }

    @Test
    fun toolsHubScreen_displaysAllExpectedControlTools() {
        composeTestRule.setContent {
            NexusRemoteTheme(darkTheme = true) {
                ToolsHubScreen(onNavigate = {})
            }
        }
        composeTestRule.onNodeWithText("Keyboard").assertIsDisplayed()
        composeTestRule.onNodeWithText("Screen Mirror").assertIsDisplayed()
        composeTestRule.onNodeWithText("Power Control").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clipboard").assertIsDisplayed()
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
    }

    @Test
    fun expressiveComponents_renderHostStatusMetricsAndBottomNav() {
        val connected = ConnectionState.Connected(
            computerId = "pc1",
            computerName = "ANURAG-WORKSTATION",
            host = "192.168.1.50",
            port = 8443,
            sessionId = "sess-123",
            connectionType = ConnectionType.LOCAL_LAN,
            grantedPermissions = setOf("system", "input"),
            lastCommunicationIso = "now",
        )
        composeTestRule.setContent {
            NexusRemoteTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    ConnectionStatusIndicator(state = connected)
                    DeviceStatusCard(
                        computerName = "ANURAG-WORKSTATION",
                        osVersion = "Windows 11 Pro",
                        hostIp = "192.168.1.50",
                        port = 8443,
                        connectionLabel = "Local Wi-Fi (LAN)",
                        uptimeSeconds = 7200L,
                        batteryPercent = 88f,
                        batteryCharging = true,
                        isConnected = true,
                        onActionClick = {},
                    )
                    QuickControlTile(
                        label = "Touchpad",
                        icon = Icons.Default.Mouse,
                        accentColor = NexusTheme.colors.primaryAccent,
                        onClick = {},
                    )
                    MetricCard(
                        title = "CPU USAGE",
                        valueText = "42%",
                        subtitle = "12 active cores",
                        progress = 0.42f,
                        accentColor = NexusTheme.colors.primaryAccent,
                        icon = Icons.Default.Speed,
                    )
                    NexusBottomNavigation(
                        currentRoute = Screen.Dashboard.route,
                        onSelect = {},
                    )
                }
            }
        }
        composeTestRule.onNodeWithContentDescription("Connection status: LAN Active").assertIsDisplayed()
        composeTestRule.onNodeWithText("ANURAG-WORKSTATION").assertIsDisplayed()
        composeTestRule.onNodeWithText("Windows 11 Pro").assertIsDisplayed()
        composeTestRule.onNodeWithText("42%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Touchpad").assertIsDisplayed()
        composeTestRule.onNodeWithText("Controls").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mirror").assertIsDisplayed()
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
    }
}
