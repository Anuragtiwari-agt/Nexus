package com.nexusremote.features.power_control

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.domain.repositories.SystemControlRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class PowerUiState {
    data object Idle : PowerUiState()
    data class Executing(val action: String) : PowerUiState()
    data class ChallengePending(
        val operation: String,
        val token: String,
        val pcName: String,
        val remainingSeconds: Int,
    ) : PowerUiState()
    data class ResultMessage(val message: String, val isError: Boolean) : PowerUiState()
}

@HiltViewModel
class PowerControlViewModel @Inject constructor(
    private val systemControlRepo: SystemControlRepository,
    private val sessionRepo: RemoteSessionRepository,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = sessionRepo.connectionState

    private val _uiState = MutableStateFlow<PowerUiState>(PowerUiState.Idle)
    val uiState: StateFlow<PowerUiState> = _uiState.asStateFlow()

    fun lockWorkstation() {
        viewModelScope.launch {
            _uiState.value = PowerUiState.Executing("Locking workstation...")
            systemControlRepo.lockWorkstation()
                .onSuccess { _uiState.value = PowerUiState.ResultMessage("Workstation locked.", isError = false) }
                .onFailure { _uiState.value = PowerUiState.ResultMessage(it.message ?: "Lock failed", isError = true) }
        }
    }

    fun sleepWorkstation() {
        viewModelScope.launch {
            _uiState.value = PowerUiState.Executing("Suspending PC to sleep...")
            systemControlRepo.sleepWorkstation()
                .onSuccess { _uiState.value = PowerUiState.ResultMessage("Sleep command acknowledged by host.", isError = false) }
                .onFailure { _uiState.value = PowerUiState.ResultMessage(it.message ?: "Sleep failed", isError = true) }
        }
    }

    fun requestDestructivePower(operation: String) {
        val pcName = (connectionState.value as? ConnectionState.Connected)?.computerName ?: "Connected PC"
        viewModelScope.launch {
            _uiState.value = PowerUiState.Executing("Requesting security challenge token...")
            systemControlRepo.requestPowerChallenge(operation)
                .onSuccess { token ->
                    for (sec in 15 downTo 1) {
                        val cur = _uiState.value
                        if (sec < 15 && cur !is PowerUiState.ChallengePending) return@launch
                        _uiState.value = PowerUiState.ChallengePending(operation, token, pcName, sec)
                        delay(1000L)
                    }
                    if (_uiState.value is PowerUiState.ChallengePending) {
                        _uiState.value = PowerUiState.ResultMessage("Challenge token expired.", isError = true)
                    }
                }
                .onFailure { _uiState.value = PowerUiState.ResultMessage(it.message ?: "Failed to request challenge", isError = true) }
        }
    }

    fun confirmChallenge(operation: String, token: String) {
        viewModelScope.launch {
            _uiState.value = PowerUiState.Executing("Executing $operation on Windows host...")
            systemControlRepo.confirmPowerOperation(operation, token)
                .onSuccess { _uiState.value = PowerUiState.ResultMessage("$operation confirmed and executed.", isError = false) }
                .onFailure { _uiState.value = PowerUiState.ResultMessage(it.message ?: "Confirmation rejected", isError = true) }
        }
    }

    fun dismissDialog() {
        _uiState.value = PowerUiState.Idle
    }
}
