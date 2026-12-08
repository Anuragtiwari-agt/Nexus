package com.nexusremote.features.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.core.utils.Sha256Utils
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.DiscoveredHost
import com.nexusremote.domain.models.PairedComputer
import com.nexusremote.domain.repositories.PairingRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DevicesViewModel @Inject constructor(
    private val pairingRepository: PairingRepository,
    private val sessionRepository: RemoteSessionRepository,
) : ViewModel() {

    val pairedComputers: StateFlow<List<PairedComputer>> = pairingRepository.observePairedComputers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val discoveredHosts: StateFlow<List<DiscoveredHost>> = pairingRepository.discoverLanHosts()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectionState: StateFlow<ConnectionState> = sessionRepository.connectionState

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

    fun pairDiscoveredHost(host: DiscoveredHost, onOpenPairing: () -> Unit) {
        pairingRepository.setPrefillHost(host)
        onOpenPairing()
    }

    fun connect(computerId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _connectionError.value = null
            val target = pairedComputers.value.firstOrNull { it.id == computerId }
            if (target != null) {
                val expectedNorm = Sha256Utils.normalizeFingerprint(target.tlsFingerprintSha256)
                val liveMatch = discoveredHosts.value.firstOrNull { discovered ->
                    expectedNorm.isNotEmpty() &&
                        Sha256Utils.normalizeFingerprint(discovered.tlsFingerprintSha256) == expectedNorm
                }
                if (liveMatch != null && (liveMatch.hostIp != target.host || liveMatch.port != target.port)) {
                    pairingRepository.updateComputerEndpoint(computerId, liveMatch.hostIp, liveMatch.port)
                }
            }
            sessionRepository.connectToComputer(computerId)
                .onSuccess { onSuccess() }
                .onFailure { err ->
                    _connectionError.value = err.message ?: "Unable to initiate connection."
                }
        }
    }

    fun clearError() {
        _connectionError.value = null
    }

    fun disconnect() {
        sessionRepository.disconnect()
    }

    fun rename(computerId: String, newName: String) {
        viewModelScope.launch { pairingRepository.renameComputer(computerId, newName) }
    }

    fun forget(computerId: String) {
        viewModelScope.launch {
            val active = (connectionState.value as? ConnectionState.Connected)?.computerId
            if (active == computerId) sessionRepository.disconnect()
            pairingRepository.forgetComputer(computerId)
        }
    }
}
