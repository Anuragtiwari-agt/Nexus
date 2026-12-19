package com.nexusremote.features.app_manager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassIconCapsule
import com.nexusremote.core.components.GlassSearchBar
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.NexusEmptyState
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.components.NexusLoadingState
import com.nexusremote.core.theme.GlassTheme

@Composable
fun AppManagerScreen(
    viewModel: AppManagerViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val running by viewModel.runningApps.collectAsStateWithLifecycle()
    val approved by viewModel.approvedApps.collectAsStateWithLifecycle()
    val search by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()

    val tokens = GlassTheme.tokens
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "Application Manager",
            subtitle = "Windows Processes & Launcher",
            onBack = onBack,
            actions = {
                GlassIconCapsule(
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    onClick = { viewModel.refresh() },
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            error?.let { NexusErrorBanner(message = it, onRetry = { viewModel.refresh() }) }
            notice?.let {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    tier = GlassTier.SUBTLE,
                    accentGlow = tokens.success,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Text(it, color = tokens.success)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.subtleGlass)
                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(18.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("Running (${running.size})", "Launcher (${approved.size})").forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) tokens.primaryAccent.copy(alpha = 0.22f) else tokens.backgroundMain.copy(alpha = 0f))
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) tokens.primaryAccent.copy(alpha = 0.55f) else tokens.backgroundMain.copy(alpha = 0f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { selectedTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) tokens.primaryAccent else tokens.textSecondary,
                        )
                    }
                }
            }

            if (isLoading) {
                NexusLoadingState("Querying Windows processes...")
            } else if (selectedTab == 0) {
                GlassSearchBar(
                    query = search,
                    onQueryChange = { viewModel.updateSearch(it) },
                    placeholder = "Search running windows...",
                )
                if (running.isEmpty()) {
                    NexusEmptyState("No Running Windows", "Connect to a paired PC or clear search filter.", Icons.Default.Apps)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(running, key = { it.hwnd }) { app ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassTier.SECONDARY) {
                                Text(app.title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                Text(
                                    "${app.processName} • PID ${app.pid} • ${app.memoryMb} MB",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassIconCapsule(
                                        icon = Icons.Default.Minimize,
                                        contentDescription = "Minimize",
                                        onClick = { viewModel.windowAction(app.hwnd, "minimize") },
                                    )
                                    GlassIconCapsule(
                                        icon = Icons.Default.OpenInFull,
                                        contentDescription = "Maximize",
                                        onClick = { viewModel.windowAction(app.hwnd, "maximize") },
                                    )
                                    GlassIconCapsule(
                                        icon = Icons.Default.Restore,
                                        contentDescription = "Restore",
                                        onClick = { viewModel.windowAction(app.hwnd, "restore") },
                                    )
                                    GlassIconCapsule(
                                        icon = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = tokens.error,
                                        onClick = { viewModel.windowAction(app.hwnd, "close") },
                                    )
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(approved, key = { it.id }) { app ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            tier = GlassTier.SECONDARY,
                            accentGlow = tokens.primaryAccent,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.name, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                    Text(app.description, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                                }
                                GlassButton(onClick = { viewModel.launchApproved(app) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Text(" Launch")
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
