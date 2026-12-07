package com.nexusremote.features.app_manager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.domain.models.ApprovedApp
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.RunningApp
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.domain.repositories.SystemControlRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppManagerViewModel @Inject constructor(
    private val systemControlRepo: SystemControlRepository,
    private val sessionRepo: RemoteSessionRepository,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = sessionRepo.connectionState

    private val _rawRunning = MutableStateFlow<List<RunningApp>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val runningApps: StateFlow<List<RunningApp>> = combine(_rawRunning, _searchQuery) { list, q ->
        if (q.isBlank()) list
        else list.filter { it.title.contains(q, ignoreCase = true) || it.processName.contains(q, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _approvedApps = MutableStateFlow<List<ApprovedApp>>(emptyList())
    val approvedApps: StateFlow<List<ApprovedApp>> = _approvedApps.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            systemControlRepo.listRunningApps()
                .onSuccess { _rawRunning.value = it }
                .onFailure { _error.value = it.message }
            systemControlRepo.listApprovedApps()
                .onSuccess { _approvedApps.value = it }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun updateSearch(q: String) {
        _searchQuery.value = q
    }

    fun windowAction(hwnd: Long, action: String) {
        viewModelScope.launch {
            systemControlRepo.performWindowAction(hwnd, action)
                .onSuccess {
                    _notice.value = "Sent '$action' to window"
                    refresh()
                }
                .onFailure { _error.value = it.message }
        }
    }

    fun launchApproved(app: ApprovedApp) {
        viewModelScope.launch {
            systemControlRepo.launchApprovedApp(app.id)
                .onSuccess {
                    _notice.value = "Launched ${app.name}"
                    refresh()
                }
                .onFailure { _error.value = it.message }
        }
    }

    fun clearMessages() {
        _error.value = null
        _notice.value = null
    }
}
