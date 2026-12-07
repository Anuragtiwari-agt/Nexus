package com.nexusremote.features.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.DiscoveredHost
import com.nexusremote.domain.models.PairedComputer
import com.nexusremote.domain.repositories.PairingRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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

    fun connect(computerId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            sessionRepository.connectToComputer(computerId)
            onSuccess()
        }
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
