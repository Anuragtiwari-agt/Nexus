package com.nexusremote.features.media_control

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.domain.repositories.SystemControlRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MediaControlViewModel @Inject constructor(
    private val systemControlRepo: SystemControlRepository,
    private val sessionRepo: RemoteSessionRepository,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = sessionRepo.connectionState

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun sendMedia(action: String, steps: Int = 1) {
        viewModelScope.launch {
            systemControlRepo.sendMediaAction(action, steps)
                .onSuccess { _error.value = null }
                .onFailure { _error.value = it.message }
        }
    }
}
