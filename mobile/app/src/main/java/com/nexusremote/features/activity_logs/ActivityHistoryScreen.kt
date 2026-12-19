package com.nexusremote.features.activity_logs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFilterChip
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassIconCapsule
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.NexusEmptyState
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.domain.models.ActivityLogEntry
import com.nexusremote.domain.repositories.RemoteSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class ActivityHistoryViewModel @Inject constructor(
    private val sessionRepo: RemoteSessionRepository,
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow("ALL")
    val selectedCategory: StateFlow<String> = _selectedCategory

    val logs: StateFlow<List<ActivityLogEntry>> = combine(
        sessionRepo.observeActivityLogs(),
        _selectedCategory,
    ) { items, category ->
        if (category == "ALL") items else items.filter { it.category.equals(category, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectCategory(cat: String) {
        _selectedCategory.value = cat
    }

    fun clearLogs() {
        viewModelScope.launch { sessionRepo.clearActivityLogs() }
    }
}

@Composable
fun ActivityHistoryScreen(
    viewModel: ActivityHistoryViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val category by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val tokens = GlassTheme.tokens

    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "Activity History",
            subtitle = "Authenticated Command Trail",
            onBack = onBack,
            actions = {
                GlassIconCapsule(
                    icon = Icons.Default.DeleteSweep,
                    contentDescription = "Clear Local History",
                    onClick = { viewModel.clearLogs() },
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SUBTLE,
                contentPadding = PaddingValues(14.dp),
            ) {
                Text(
                    "Showing authenticated command results recorded from real desktop host responses. Full remote Windows `audit_logs` sync awaits a future Desktop `audit.list` endpoint.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "AUTH", "INPUT", "FILE", "POWER", "APP", "MEDIA", "CLIPBOARD")) { cat ->
                    GlassFilterChip(
                        selected = category == cat,
                        onClick = { viewModel.selectCategory(cat) },
                        label = cat,
                    )
                }
            }

            if (logs.isEmpty()) {
                NexusEmptyState("No Activity Recorded", "Executed commands and sessions will appear here.", Icons.Default.History)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(logs, key = { it.id }) { item ->
                        val statusColor = when (item.status.uppercase()) {
                            "SUCCESS" -> tokens.success
                            "FAILED", "DENIED" -> tokens.error
                            else -> tokens.warning
                        }
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            tier = GlassTier.SECONDARY,
                            accentGlow = statusColor,
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${item.category} • ${item.action}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                Text(item.status, style = MaterialTheme.typography.labelMedium, color = statusColor)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            val time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(item.timestampMs))
                            Text(
                                "${item.computerName} • ${item.connectionType} • $time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                            )
                            if (item.details.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(item.details, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
