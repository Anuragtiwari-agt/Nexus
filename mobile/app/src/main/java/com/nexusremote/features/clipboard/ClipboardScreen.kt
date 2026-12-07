package com.nexusremote.features.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nexusremote.core.components.ConnectionStatusPill
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.theme.NexusTheme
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
class ClipboardViewModel @Inject constructor(
    private val systemControlRepo: SystemControlRepository,
    private val sessionRepo: RemoteSessionRepository,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = sessionRepo.connectionState

    private val _pcClipboardText = MutableStateFlow("")
    val pcClipboardText: StateFlow<String> = _pcClipboardText.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun pullFromPc() {
        viewModelScope.launch {
            _error.value = null
            systemControlRepo.getClipboardText()
                .onSuccess {
                    _pcClipboardText.value = it
                    _notice.value = "Pulled ${it.length} characters from Windows clipboard."
                }
                .onFailure { _error.value = it.message }
        }
    }

    fun pushToPc(text: String) {
        viewModelScope.launch {
            _error.value = null
            systemControlRepo.setClipboardText(text)
                .onSuccess { _notice.value = "Sent ${text.length} characters to Windows clipboard." }
                .onFailure { _error.value = it.message }
        }
    }
}

@Composable
fun ClipboardScreen(
    viewModel: ClipboardViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboardManager = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }

    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val pcText by viewModel.pcClipboardText.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    var draftText by remember(pcText) { mutableStateOf(pcText) }

    Scaffold(
        topBar = {
            NexusTopBar(
                title = "Clipboard Sync",
                onBack = onBack,
                actions = { ConnectionStatusPill(state = connState, modifier = Modifier.padding(end = 12.dp)) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = NexusTheme.colors.warning)
                    Text(
                        "Explicit Sync Only: Clipboard contents are never transferred in the background.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NexusTheme.colors.warning,
                    )
                }
            }

            error?.let { NexusErrorBanner(message = it) }
            notice?.let {
                NexusCard(modifier = Modifier.fillMaxWidth()) {
                    Text(it, color = NexusTheme.colors.success)
                }
            }

            OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                label = { Text("Clipboard Text Buffer (Max 64 KB)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { viewModel.pullFromPc() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Pull from PC")
                }
                Button(
                    onClick = { viewModel.pushToPc(draftText) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Push to PC")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val local = clipboardManager.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        draftText = local
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null)
                    Text("  Paste Phone")
                }
                OutlinedButton(
                    onClick = {
                        clipboardManager.setPrimaryClip(ClipData.newPlainText("NEXUS Remote", draftText))
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Text("  Copy to Phone")
                }
            }
        }
    }
}
