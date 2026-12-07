package com.nexusremote.features.keyboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.repositories.InputAndScreenRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class KeyboardViewModel @Inject constructor(
    private val inputRepo: InputAndScreenRepository,
    private val sessionRepo: RemoteSessionRepository,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = sessionRepo.connectionState

    private val _activeModifiers = MutableStateFlow<Set<String>>(emptySet())
    val activeModifiers: StateFlow<Set<String>> = _activeModifiers.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun toggleModifier(mod: String) {
        val current = _activeModifiers.value.toMutableSet()
        if (!current.add(mod)) current.remove(mod)
        _activeModifiers.value = current
    }

    fun sendTypedText(text: String, sendEnter: Boolean = false) {
        if (text.isEmpty() && !sendEnter) return
        viewModelScope.launch {
            if (text.isNotEmpty()) {
                inputRepo.sendTypeText(text).onFailure { _feedback.value = it.message }
            }
            if (sendEnter) {
                inputRepo.sendKeyPress(keyName = "enter", modifiers = _activeModifiers.value.toList())
                    .onFailure { _feedback.value = it.message }
            }
        }
    }

    fun sendNamedKey(keyName: String) {
        val mods = _activeModifiers.value.toList()
        viewModelScope.launch {
            if (mods.isEmpty() && keyName.length == 1) {
                inputRepo.sendTypeText(keyName).onFailure { _feedback.value = it.message }
            } else {
                val vk = keyNameToVk(keyName)
                inputRepo.sendKeyPress(
                    vkCode = vk,
                    keyName = if (vk == null) keyName else null,
                    modifiers = mods,
                ).onFailure { _feedback.value = it.message }
            }
            if (mods.isNotEmpty()) _activeModifiers.value = emptySet()
        }
    }

    fun sendVirtualKey(vkCode: Int, modifiers: List<String> = emptyList()) {
        viewModelScope.launch {
            inputRepo.sendKeyPress(vkCode = vkCode, modifiers = modifiers)
                .onFailure { _feedback.value = it.message }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    companion object {
        // Matches Win32 VK codes for alphanumeric + F1..F12 + navigation
        fun keyNameToVk(name: String): Int? = when (name.lowercase()) {
            "backspace" -> 0x08
            "tab" -> 0x09
            "enter" -> 0x0D
            "esc", "escape" -> 0x1B
            "space" -> 0x20
            "pageup" -> 0x21
            "pagedown" -> 0x22
            "end" -> 0x23
            "home" -> 0x24
            "left" -> 0x25
            "up" -> 0x26
            "right" -> 0x27
            "down" -> 0x28
            "delete" -> 0x2E
            "f1" -> 0x70
            "f2" -> 0x71
            "f3" -> 0x72
            "f4" -> 0x73
            "f5" -> 0x74
            "f6" -> 0x75
            "f7" -> 0x76
            "f8" -> 0x77
            "f9" -> 0x78
            "f10" -> 0x79
            "f11" -> 0x7A
            "f12" -> 0x7B
            else -> {
                val upper = name.uppercase()
                if (upper.length == 1 && upper[0] in 'A'..'Z') upper[0].code
                else if (upper.length == 1 && upper[0] in '0'..'9') upper[0].code
                else null
            }
        }
    }
}
