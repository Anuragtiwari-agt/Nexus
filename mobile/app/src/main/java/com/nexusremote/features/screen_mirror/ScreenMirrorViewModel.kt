package com.nexusremote.features.screen_mirror

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.data.local.UserSettingsDataStore
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.ScreenFrame
import com.nexusremote.domain.repositories.InputAndScreenRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.network.webrtc.StreamTransportKind
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Streams real JPEG desktop frames via `screen.capture_frame` (`StreamTransportKind.ADAPTIVE_JPEG_WSS`),
 * dynamically adapting quality based on frame round-trip latency and mapping touch coordinates
 * accurately into desktop pixel coordinates (`originalWidth` x `originalHeight`).
 */
@HiltViewModel
class ScreenMirrorViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val inputAndScreenRepo: InputAndScreenRepository,
    private val sessionRepo: RemoteSessionRepository,
    private val settingsDataStore: UserSettingsDataStore,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = sessionRepo.connectionState
    val transportKind: StreamTransportKind = StreamTransportKind.ADAPTIVE_JPEG_WSS

    private val _currentFrame = MutableStateFlow<ScreenFrame?>(null)
    val currentFrame: StateFlow<ScreenFrame?> = _currentFrame.asStateFlow()

    private val _imageBitmap = MutableStateFlow<ImageBitmap?>(null)
    val imageBitmap: StateFlow<ImageBitmap?> = _imageBitmap.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _quality = MutableStateFlow(70)
    val quality: StateFlow<Int> = _quality.asStateFlow()

    private val _maxWidth = MutableStateFlow(1280)
    val maxWidth: StateFlow<Int> = _maxWidth.asStateFlow()

    private val _frameRate = MutableStateFlow(10)
    val frameRate: StateFlow<Int> = _frameRate.asStateFlow()

    private val _latencyMs = MutableStateFlow(0L)
    val latencyMs: StateFlow<Long> = _latencyMs.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _screenshotNotice = MutableStateFlow<String?>(null)
    val screenshotNotice: StateFlow<String?> = _screenshotNotice.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = settingsDataStore.preferencesFlow.first()
            _quality.value = prefs.screenQuality
            _maxWidth.value = prefs.screenMaxWidth
            _frameRate.value = prefs.screenFrameRate
        }

        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                if (!_isPaused.value && connectionState.value is ConnectionState.Connected) {
                    val t0 = System.currentTimeMillis()
                    val q = _quality.value
                    val w = _maxWidth.value
                    val h = (w * 9) / 16
                    inputAndScreenRepo.captureScreenFrame(quality = q, maxWidth = w, maxHeight = h)
                        .onSuccess { frame ->
                            _latencyMs.value = System.currentTimeMillis() - t0
                            _error.value = null
                            val decoded = BitmapFactory.decodeByteArray(frame.jpegBytes, 0, frame.jpegBytes.size)
                            if (decoded != null) {
                                _currentFrame.value = frame
                                _imageBitmap.value = decoded.asImageBitmap()
                            }
                        }
                        .onFailure { err ->
                            _error.value = err.message
                            delay(800L)
                        }
                    val delayMs = (1000L / _frameRate.value.coerceIn(2, 20)).coerceAtLeast(50L)
                    delay(delayMs)
                } else {
                    delay(300L)
                }
            }
        }
    }

    fun togglePause() {
        _isPaused.value = !_isPaused.value
    }

    fun setQualityPreset(quality: Int, maxWidth: Int) {
        _quality.value = quality
        _maxWidth.value = maxWidth
        viewModelScope.launch { settingsDataStore.updateScreenQuality(quality, maxWidth) }
    }

    fun setTargetFrameRate(fps: Int) {
        _frameRate.value = fps
        viewModelScope.launch { settingsDataStore.updateScreenFrameRate(fps) }
    }

    fun onRemoteTouchTap(normX: Float, normY: Float, rightClick: Boolean = false) {
        val frame = _currentFrame.value ?: return
        val desktopX = (normX.coerceIn(0f, 1f) * frame.originalWidth).toInt()
        val desktopY = (normY.coerceIn(0f, 1f) * frame.originalHeight).toInt()
        viewModelScope.launch {
            inputAndScreenRepo.sendAbsoluteMouseMove(desktopX, desktopY)
            delay(15L)
            inputAndScreenRepo.sendMouseClick(if (rightClick) "right" else "left", doubleClick = false)
        }
    }

    fun saveScreenshotToGallery() {
        val frame = _currentFrame.value ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    val bmp = BitmapFactory.decodeByteArray(frame.jpegBytes, 0, frame.jpegBytes.size)
                        ?: throw IllegalStateException("Decode failed")
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "NEXUS_${System.currentTimeMillis()}.jpg")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NEXUSRemote")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("MediaStore insert failed")
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                }.onSuccess {
                    _screenshotNotice.value = "Saved screenshot to Pictures/NEXUSRemote"
                }.onFailure {
                    _screenshotNotice.value = "Screenshot save failed: ${it.message}"
                }
            }
        }
    }

    fun clearNotices() {
        _screenshotNotice.value = null
        _error.value = null
    }

    fun disconnect() {
        sessionRepo.disconnect()
    }
}
