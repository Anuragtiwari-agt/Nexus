package com.nexusremote.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.data.local.UserSettingsDataStore
import com.nexusremote.domain.models.ActivityLogEntry
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.TelemetryMetrics
import com.nexusremote.domain.repositories.PairingRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.domain.repositories.SystemControlRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val sessionRepository: RemoteSessionRepository,
    private val pairingRepository: PairingRepository,
    private val systemControlRepository: SystemControlRepository,
    private val settingsDataStore: UserSettingsDataStore,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = sessionRepository.connectionState

    private val _telemetry = MutableStateFlow(TelemetryMetrics())
    val telemetry: StateFlow<TelemetryMetrics> = _telemetry.asStateFlow()

    private val _hasTelemetrySample = MutableStateFlow(false)
    val hasTelemetrySample: StateFlow<Boolean> = _hasTelemetrySample.asStateFlow()

    private val _cpuHistory = MutableStateFlow<List<Float>>(emptyList())
    val cpuHistory: StateFlow<List<Float>> = _cpuHistory.asStateFlow()

    private val _ramHistory = MutableStateFlow<List<Float>>(emptyList())
    val ramHistory: StateFlow<List<Float>> = _ramHistory.asStateFlow()

    private val _netHistory = MutableStateFlow<List<Float>>(emptyList())
    val netHistory: StateFlow<List<Float>> = _netHistory.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _metricsError = MutableStateFlow<String?>(null)
    val metricsError: StateFlow<String?> = _metricsError.asStateFlow()

    val recentLogs: StateFlow<List<ActivityLogEntry>> = sessionRepository.observeActivityLogs()
        .map { it.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pairedCount: StateFlow<Int> = pairingRepository.observePairedComputers()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    @Volatile
    private var lastPushAtMs: Long = 0L

    init {
        viewModelScope.launch {
            sessionRepository.telemetryEvents.collect { metrics ->
                lastPushAtMs = System.currentTimeMillis()
                recordMetrics(metrics)
            }
        }

        // Adaptive polling fallback (Gap G-01 mitigation)
        viewModelScope.launch {
            while (isActive) {
                val state = connectionState.value
                if (state is ConnectionState.Connected) {
                    if (System.currentTimeMillis() - lastPushAtMs > 2000L) {
                        sessionRepository.fetchMetricsSnapshot()
                            .onSuccess {
                                _metricsError.value = null
                                recordMetrics(it)
                            }
                            .onFailure { _metricsError.value = it.message }
                    }
                } else {
                    _metricsError.value = null
                    _hasTelemetrySample.value = false
                }
                delay(1500L)
            }
        }
    }

    private fun recordMetrics(m: TelemetryMetrics) {
        _telemetry.value = m
        _hasTelemetrySample.value = true
        _cpuHistory.value = (_cpuHistory.value + m.cpuPercent).takeLast(30)
        _ramHistory.value = (_ramHistory.value + m.ramPercent).takeLast(30)
        _netHistory.value = (_netHistory.value + (m.netSentKbps + m.netRecvKbps).toFloat()).takeLast(30)
    }

    fun refreshNow() {
        viewModelScope.launch {
            _isRefreshing.value = true
            sessionRepository.fetchMetricsSnapshot()
                .onSuccess {
                    _metricsError.value = null
                    recordMetrics(it)
                }
                .onFailure { _metricsError.value = it.message }
            _isRefreshing.value = false
        }
    }

    fun sendMediaCommand(action: String, steps: Int = 1) {
        viewModelScope.launch {
            systemControlRepository.sendMediaAction(action, steps)
                .onFailure { _metricsError.value = it.message }
        }
    }

    fun reconnectLastOrDefault() {
        viewModelScope.launch {
            val prefs = settingsDataStore.preferencesFlow.first()
            val computers = pairingRepository.getPairedComputers()
            val target = computers.firstOrNull { it.id == prefs.defaultComputerId } ?: computers.firstOrNull()
            if (target != null) {
                sessionRepository.connectToComputer(target.id)
            }
        }
    }

    fun disconnect() {
        sessionRepository.disconnect()
    }
}
