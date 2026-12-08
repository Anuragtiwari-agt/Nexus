package com.nexusremote.features.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.domain.models.DiscoveredHost
import com.nexusremote.domain.models.PairedComputer
import com.nexusremote.domain.repositories.PairingRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.domain.usecases.QrParseResult
import com.nexusremote.domain.usecases.QrPayloadParser
import com.nexusremote.network.protocol.DesktopQrPayload
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class PairingUiState {
    data object Ready : PairingUiState()
    data class ConfirmQrTarget(val qr: DesktopQrPayload) : PairingUiState()
    data class PendingDesktopApproval(
        val pcName: String,
        val host: String,
        val approvalId: String,
        val fingerprint: String = "",
    ) : PairingUiState()
    data class Success(val computer: PairedComputer) : PairingUiState()
    data class Error(val message: String) : PairingUiState()
}

@HiltViewModel
class PairingViewModel @Inject constructor(
    private val pairingRepository: PairingRepository,
    private val sessionRepository: RemoteSessionRepository,
    private val qrParser: QrPayloadParser,
) : ViewModel() {

    private val _uiState = MutableStateFlow<PairingUiState>(PairingUiState.Ready)
    val uiState: StateFlow<PairingUiState> = _uiState.asStateFlow()

    val prefillHost: DiscoveredHost? = pairingRepository.consumePrefillHost()

    private val _probedHost = MutableStateFlow<DiscoveredHost?>(prefillHost)
    val probedHost: StateFlow<DiscoveredHost?> = _probedHost.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    val discoveredHosts: StateFlow<List<DiscoveredHost>> = pairingRepository.discoverLanHosts()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var pollingJob: Job? = null

    fun selectDiscoveredHost(host: DiscoveredHost) {
        _probedHost.value = host
        if (_uiState.value is PairingUiState.Error) {
            _uiState.value = PairingUiState.Ready
        }
    }

    fun onQrScannedOrPasted(rawText: String) {
        if (_uiState.value is PairingUiState.PendingDesktopApproval || _uiState.value is PairingUiState.ConfirmQrTarget) return
        when (val parsed = qrParser.parseAndValidate(rawText)) {
            is QrParseResult.Valid -> {
                _uiState.value = PairingUiState.ConfirmQrTarget(parsed.payload)
            }
            is QrParseResult.Expired -> {
                _uiState.value = PairingUiState.Error(
                    "Pairing QR for '${parsed.pcName}' has expired (180s TTL). Click 'Refresh QR / PIN' on your Windows PC."
                )
            }
            is QrParseResult.Invalid -> {
                _uiState.value = PairingUiState.Error(parsed.reason)
            }
        }
    }

    fun probeHostForManualPairing(host: String, port: Int) {
        val trimmedHost = host.trim()
        if (trimmedHost.isEmpty()) {
            _uiState.value = PairingUiState.Error("Enter your Windows PC LAN IP first.")
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            pairingRepository.probeHost(trimmedHost, port).onSuccess {
                _probedHost.value = it
                if (_uiState.value is PairingUiState.Error) {
                    _uiState.value = PairingUiState.Ready
                }
            }.onFailure { err ->
                _uiState.value = PairingUiState.Error("Could not reach $trimmedHost:$port — check Wi-Fi & Windows Firewall (${err.message}).")
            }
            _isSubmitting.value = false
        }
    }

    fun confirmAndSubmitQrPairing(qr: DesktopQrPayload) {
        submitManualOrQrPairing(
            host = qr.host,
            port = qr.port,
            fingerprint = qr.fingerprint,
            token = qr.token,
            pin = qr.pin,
            pcName = qr.pcName,
            osVersion = _probedHost.value?.osVersion ?: "Windows 10/11",
        )
    }

    fun submitManualPairing(
        host: String,
        port: Int,
        pin: String,
        token: String = "",
        fingerprint: String = "",
    ) {
        val trimmedHost = host.trim()
        val trimmedPin = pin.trim()
        val trimmedToken = token.trim().ifEmpty { null }
        val trimmedFps = fingerprint.trim()

        if (trimmedHost.isEmpty()) {
            _uiState.value = PairingUiState.Error("Select a discovered PC or enter your Windows PC LAN IP.")
            return
        }
        if (trimmedPin.length != 6 || !trimmedPin.all { it.isDigit() }) {
            _uiState.value = PairingUiState.Error("Enter the 6-digit PIN shown on NEXUS Remote Desktop.")
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            var resolvedFps = trimmedFps
            var pcName = _probedHost.value?.hostname ?: trimmedHost
            var osVersion = _probedHost.value?.osVersion ?: "Windows 10/11"

            if (resolvedFps.isEmpty()) {
                val probed = pairingRepository.probeHost(trimmedHost, port).getOrElse { err ->
                    _isSubmitting.value = false
                    _uiState.value = PairingUiState.Error(
                        "Unable to reach $trimmedHost:$port. Ensure Desktop Agent is running on the same Wi-Fi (${err.message})."
                    )
                    return@launch
                }
                _probedHost.value = probed
                resolvedFps = probed.tlsFingerprintSha256
                pcName = probed.hostname
                osVersion = probed.osVersion ?: "Windows 10/11"
            }

            submitManualOrQrPairingInternal(
                host = trimmedHost,
                port = port,
                fingerprint = resolvedFps,
                token = trimmedToken,
                pin = trimmedPin,
                pcName = pcName,
                osVersion = osVersion,
            )
            _isSubmitting.value = false
        }
    }

    private fun submitManualOrQrPairing(
        host: String,
        port: Int,
        fingerprint: String,
        token: String?,
        pin: String,
        pcName: String,
        osVersion: String,
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            submitManualOrQrPairingInternal(host, port, fingerprint, token, pin, pcName, osVersion)
            _isSubmitting.value = false
        }
    }

    private suspend fun submitManualOrQrPairingInternal(
        host: String,
        port: Int,
        fingerprint: String,
        token: String?,
        pin: String,
        pcName: String,
        osVersion: String,
    ) {
        pairingRepository.submitPairingRequest(host, port, fingerprint, token, pin)
            .onSuccess { approvalId ->
                _uiState.value = PairingUiState.PendingDesktopApproval(pcName, host, approvalId, fingerprint)
                startApprovalPolling(host, port, fingerprint, approvalId, pcName, osVersion)
            }
            .onFailure { err ->
                _uiState.value = PairingUiState.Error(err.message ?: "Pairing request rejected.")
            }
    }

    private fun startApprovalPolling(
        host: String,
        port: Int,
        fingerprint: String,
        approvalId: String,
        pcName: String,
        osVersion: String,
    ) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            while (isActive && System.currentTimeMillis() - startMs < 185_000L) {
                delay(1_500L)
                val res = pairingRepository.pollPairingApproval(
                    host = host,
                    port = port,
                    fingerprintSha256 = fingerprint,
                    approvalId = approvalId,
                    fallbackHostname = pcName,
                    osVersion = osVersion,
                )
                res.onSuccess { paired ->
                    if (paired != null) {
                        _uiState.value = PairingUiState.Success(paired)
                        return@launch
                    }
                }.onFailure { err ->
                    _uiState.value = PairingUiState.Error(err.message ?: "Pairing declined or timed out.")
                    return@launch
                }
            }
            _uiState.value = PairingUiState.Error("Approval timed out. Refresh QR on Windows PC and try again.")
        }
    }

    fun renameAndConnect(computer: PairedComputer, customName: String, onConnected: () -> Unit) {
        viewModelScope.launch {
            if (customName.isNotBlank() && customName != computer.displayName) {
                pairingRepository.renameComputer(computer.id, customName)
            }
            sessionRepository.connectToComputer(computer.id)
            onConnected()
        }
    }

    fun resetState() {
        pollingJob?.cancel()
        _uiState.value = PairingUiState.Ready
    }
}
