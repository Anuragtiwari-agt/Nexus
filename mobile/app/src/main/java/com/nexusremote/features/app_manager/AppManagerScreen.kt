package com.nexusremote.features.app_manager

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusEmptyState
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.components.NexusLoadingState
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.theme.NexusTheme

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

    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            NexusTopBar(
                title = "Application Manager",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            error?.let { NexusErrorBanner(message = it, onRetry = { viewModel.refresh() }) }
            notice?.let {
                NexusCard(modifier = Modifier.fillMaxWidth()) {
                    Text(it, color = NexusTheme.colors.success)
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Running (${running.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Launcher (${approved.size})") })
            }

            if (isLoading) {
                NexusLoadingState("Querying Windows processes...")
            } else if (selectedTab == 0) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { viewModel.updateSearch(it) },
                    label = { Text("Search running windows") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                if (running.isEmpty()) {
                    NexusEmptyState("No Running Windows", "Connect to a paired PC or clear search filter.", Icons.Default.Apps)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(running, key = { it.hwnd }) { app ->
                            NexusCard(modifier = Modifier.fillMaxWidth()) {
                                Text(app.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${app.processName} • PID ${app.pid} • ${app.memoryMb} MB",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexusTheme.colors.secondaryText,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconButton(onClick = { viewModel.windowAction(app.hwnd, "minimize") }) {
                                        Icon(Icons.Default.Minimize, contentDescription = "Minimize")
                                    }
                                    IconButton(onClick = { viewModel.windowAction(app.hwnd, "maximize") }) {
                                        Icon(Icons.Default.OpenInFull, contentDescription = "Maximize")
                                    }
                                    IconButton(onClick = { viewModel.windowAction(app.hwnd, "restore") }) {
                                        Icon(Icons.Default.Restore, contentDescription = "Restore")
                                    }
                                    IconButton(onClick = { viewModel.windowAction(app.hwnd, "close") }) {
                                        Icon(Icons.Default.Close, contentDescription = "Close", tint = NexusTheme.colors.danger)
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(approved, key = { it.id }) { app ->
                        NexusCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.name, style = MaterialTheme.typography.titleMedium)
                                    Text(app.description, style = MaterialTheme.typography.bodyMedium, color = NexusTheme.colors.secondaryText)
                                }
                                Button(onClick = { viewModel.launchApproved(app) }) {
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
