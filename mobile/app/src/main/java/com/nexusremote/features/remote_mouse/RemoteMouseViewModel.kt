package com.nexusremote.features.remote_mouse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.data.local.UserSettingsDataStore
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.repositories.InputAndScreenRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Coalesces touchpad drag deltas and flushes at 50 Hz (20 ms ticks) so mouse control
 * remains silky smooth while staying well below the Windows agent's 120/sec rate limit.
 */
@HiltViewModel
class RemoteMouseViewModel @Inject constructor(
    private val inputRepo: InputAndScreenRepository,
    private val sessionRepo: RemoteSessionRepository,
    private val settingsDataStore: UserSettingsDataStore,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = sessionRepo.connectionState

    val sensitivity: StateFlow<Float> = settingsDataStore.preferencesFlow
        .map { it.mouseSensitivity }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.5f)

    private val _dragLocked = MutableStateFlow(false)
    val dragLocked: StateFlow<Boolean> = _dragLocked.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val pendingDx = AtomicInteger(0)
    private val pendingDy = AtomicInteger(0)

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(20L) // 50 Hz flush loop
                val dx = pendingDx.getAndSet(0)
                val dy = pendingDy.getAndSet(0)
                if (dx != 0 || dy != 0) {
                    inputRepo.sendRelativeMouseMove(dx, dy)
                }
            }
        }
    }

    fun onTouchpadDelta(rawDx: Float, rawDy: Float) {
        val sens = sensitivity.value
        pendingDx.addAndGet((rawDx * sens).roundToInt())
        pendingDy.addAndGet((rawDy * sens).roundToInt())
    }

    fun onScrollDelta(rawDx: Float, rawDy: Float) {
        // Windows WHEEL_DELTA = 120 units per notch
        val wheelY = (rawDy * 2.0f).roundToInt()
        val wheelX = (rawDx * 2.0f).roundToInt()
        if (wheelY != 0 || wheelX != 0) {
            inputRepo.sendMouseScroll(deltaX = wheelX, deltaY = wheelY)
        }
    }

    fun click(button: String = "left", doubleClick: Boolean = false) {
        viewModelScope.launch {
            inputRepo.sendMouseClick(button, doubleClick).onFailure {
                _statusMessage.value = it.message
            }
        }
    }

    fun toggleDragLock() {
        val next = !_dragLocked.value
        _dragLocked.value = next
        if (next) inputRepo.sendMousePress("left") else inputRepo.sendMouseRelease("left")
    }

    fun updateSensitivity(value: Float) {
        viewModelScope.launch { settingsDataStore.updateMouseSensitivity(value) }
    }

    fun clearStatus() {
        _statusMessage.value = null
    }
}
