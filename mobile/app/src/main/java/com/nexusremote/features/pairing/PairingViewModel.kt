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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _probedHost = MutableStateFlow<DiscoveredHost?>(null)
    val probedHost: StateFlow<DiscoveredHost?> = _probedHost.asStateFlow()

    private var pollingJob: Job? = null

    fun onQrScannedOrPasted(rawText: String) {
        if (_uiState.value is PairingUiState.PendingDesktopApproval || _uiState.value is PairingUiState.ConfirmQrTarget) return
        when (val parsed = qrParser.parseAndValidate(rawText)) {
            is QrParseResult.Valid -> {
                _uiState.value = PairingUiState.ConfirmQrTarget(parsed.payload)
            }
            is QrParseResult.Expired -> {
                _uiState.value = PairingUiState.Error(
                    "Pairing QR for '${parsed.pcName}' has expired (180s TTL). Click 'Refresh QR Code' on your Windows PC."
                )
            }
            is QrParseResult.Invalid -> {
                _uiState.value = PairingUiState.Error(parsed.reason)
            }
        }
    }

    fun probeHostForManualPairing(host: String, port: Int) {
        viewModelScope.launch {
            pairingRepository.probeHost(host.trim(), port).onSuccess {
                _probedHost.value = it
            }.onFailure { err ->
                _uiState.value = PairingUiState.Error("Discovery probe failed: ${err.message}")
            }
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
        token: String,
        fingerprint: String,
    ) {
        val trimmedHost = host.trim()
        val trimmedPin = pin.trim()
        val trimmedToken = token.trim()
        val trimmedFps = fingerprint.trim()

        if (trimmedHost.isEmpty() || trimmedPin.length != 6 || trimmedToken.isEmpty() || trimmedFps.isEmpty()) {
            _uiState.value = PairingUiState.Error(
                "Enter Host IP, 6-digit PIN, Pairing Token, and probe host for TLS Fingerprint (Desktop Agent v1.0.0 requires both token & PIN)."
            )
            return
        }
        submitManualOrQrPairing(
            host = trimmedHost,
            port = port,
            fingerprint = trimmedFps,
            token = trimmedToken,
            pin = trimmedPin,
            pcName = _probedHost.value?.hostname ?: trimmedHost,
            osVersion = _probedHost.value?.osVersion ?: "Windows 10/11",
        )
    }

    private fun submitManualOrQrPairing(
        host: String,
        port: Int,
        fingerprint: String,
        token: String,
        pin: String,
        pcName: String,
        osVersion: String,
    ) {
        viewModelScope.launch {
            pairingRepository.submitPairingRequest(host, port, fingerprint, token, pin)
                .onSuccess { approvalId ->
                    _uiState.value = PairingUiState.PendingDesktopApproval(pcName, host, approvalId)
                    startApprovalPolling(host, port, fingerprint, approvalId, pcName, osVersion)
                }
                .onFailure { err ->
                    _uiState.value = PairingUiState.Error(err.message ?: "Pairing request rejected.")
                }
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
