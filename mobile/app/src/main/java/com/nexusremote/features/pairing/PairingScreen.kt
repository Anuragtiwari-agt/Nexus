package com.nexusremote.features.pairing

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.TextButton
import com.nexusremote.domain.models.DiscoveredHost
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.theme.NexusTheme
import java.util.concurrent.Executors

@Composable
fun DevicePairingScreen(
    viewModel: PairingViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onPairedAndConnected: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val probedHost by viewModel.probedHost.collectAsStateWithLifecycle()
    val discoveredHosts by viewModel.discoveredHosts.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(if (viewModel.prefillHost != null) 1 else 0) }

    Scaffold(
        topBar = { NexusTopBar(title = "Pair Windows PC", onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
        ) {
            when (val state = uiState) {
                is PairingUiState.ConfirmQrTarget -> {
                    val qr = state.qr
                    NexusCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Verify Host Identity", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("PC Hostname: ${qr.pcName}", style = MaterialTheme.typography.titleMedium)
                        Text("LAN Address: ${qr.host}:${qr.port}", style = MaterialTheme.typography.bodyMedium, color = NexusTheme.colors.secondaryText)
                        Text("Pairing PIN: ${qr.pin}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Pinned TLS SHA-256 Fingerprint:", style = MaterialTheme.typography.labelMedium, color = NexusTheme.colors.secondaryText)
                        Text(qr.fingerprint, style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { viewModel.resetState() }, modifier = Modifier.weight(1f)) {
                                Text("Cancel")
                            }
                            Button(onClick = { viewModel.confirmAndSubmitQrPairing(qr) }, modifier = Modifier.weight(1f)) {
                                Text("Send Request")
                            }
                        }
                    }
                }

                is PairingUiState.PendingDesktopApproval -> {
                    NexusCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Awaiting Desktop Approval", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Click 'Approve' on ${state.pcName} (${state.host}).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NexusTheme.colors.secondaryText,
                            )
                            if (state.fingerprint.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "Verify SHA-256 Fingerprint: ${state.fingerprint.take(26)}...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(onClick = { viewModel.resetState() }) { Text("Cancel") }
                        }
                    }
                }

                is PairingUiState.Success -> {
                    var deviceAlias by remember(state.computer.id) { mutableStateOf(state.computer.displayName) }
                    NexusCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexusTheme.colors.success, modifier = Modifier.size(32.dp))
                            Text("Device Paired Successfully!", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Credentials stored securely via Android Keystore.", style = MaterialTheme.typography.bodyMedium, color = NexusTheme.colors.secondaryText)
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = deviceAlias,
                            onValueChange = { deviceAlias = it },
                            label = { Text("Computer Display Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.renameAndConnect(state.computer, deviceAlias, onPairedAndConnected) },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Text("Connect & Open Dashboard")
                        }
                    }
                }

                else -> {
                    if (state is PairingUiState.Error) {
                        NexusErrorBanner(message = state.message, onRetry = { viewModel.resetState() })
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Scan QR Code") })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("LAN / PIN") })
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    if (selectedTab == 0) {
                        QrScannerSection(
                            onQrDetected = { viewModel.onQrScannedOrPasted(it) },
                        )
                    } else {
                        ManualPairingSection(
                            discoveredHosts = discoveredHosts,
                            probedHost = probedHost,
                            isSubmitting = isSubmitting,
                            onSelectDiscovered = { viewModel.selectDiscoveredHost(it) },
                            onProbe = { h, p -> viewModel.probeHostForManualPairing(h, p) },
                            onSubmitManual = { h, p, pin, tok, fps -> viewModel.submitManualPairing(h, p, pin, tok, fps) },
                            onPasteQrJson = { viewModel.onQrScannedOrPasted(it) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QrScannerSection(
    onQrDetected: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasCameraPermission = it
    }

    if (!hasCameraPermission) {
        NexusCard(modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Camera Permission Required", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Grant Camera access to scan the temporary QR code shown on NEXUS Desktop -> Device Pairing.",
                style = MaterialTheme.typography.bodyMedium,
                color = NexusTheme.colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                Text("Grant Camera Access")
            }
        }
        return
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }
    DisposableEffect(Unit) {
        onDispose {
            analyzerExecutor.shutdown()
            scanner.close()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener(
                        {
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().apply {
                                surfaceProvider = previewView.surfaceProvider
                            }
                            @Suppress("DEPRECATION")
                            val analysis = ImageAnalysis.Builder()
                                .setTargetResolution(Size(1280, 720))
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                                val mediaImage = imageProxy.image
                                if (mediaImage != null) {
                                    val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                    scanner.process(input)
                                        .addOnSuccessListener { barcodes ->
                                            barcodes.firstOrNull()?.rawValue?.let { raw ->
                                                onQrDetected(raw)
                                            }
                                        }
                                        .addOnCompleteListener { imageProxy.close() }
                                } else {
                                    imageProxy.close()
                                }
                            }
                            runCatching {
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis,
                                )
                            }
                        },
                        ContextCompat.getMainExecutor(ctx),
                    )
                    previewView
                },
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Point camera at the QR code on NEXUS Remote Desktop -> Device Pairing.",
            style = MaterialTheme.typography.bodyMedium,
            color = NexusTheme.colors.secondaryText,
        )
    }
}

@Composable
private fun ManualPairingSection(
    discoveredHosts: List<DiscoveredHost>,
    probedHost: DiscoveredHost?,
    isSubmitting: Boolean,
    onSelectDiscovered: (DiscoveredHost) -> Unit,
    onProbe: (String, Int) -> Unit,
    onSubmitManual: (String, Int, String, String, String) -> Unit,
    onPasteQrJson: (String) -> Unit,
) {
    var host by remember(probedHost?.hostIp) {
        mutableStateOf(probedHost?.hostIp ?: "")
    }
    var port by remember(probedHost?.port) {
        mutableStateOf((probedHost?.port ?: 8443).toString())
    }
    var pin by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var fingerprint by remember(probedHost?.tlsFingerprintSha256) {
        mutableStateOf(probedHost?.tlsFingerprintSha256.orEmpty())
    }
    var showAdvanced by remember { mutableStateOf(false) }
    var qrJsonText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (discoveredHosts.isNotEmpty()) {
            NexusCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.WifiFind, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Discovered PCs on Wi-Fi (Tap to Select)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    discoveredHosts.forEach { item ->
                        val selected = item.hostIp == host && item.port.toString() == port
                        OutlinedButton(
                            onClick = {
                                host = item.hostIp
                                port = item.port.toString()
                                fingerprint = item.tlsFingerprintSha256
                                onSelectDiscovered(item)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Computer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selected) "Selected: ${item.hostname} (${item.hostIp})" else "${item.hostname} • ${item.hostIp}:${item.port}",
                            )
                        }
                    }
                }
            }
        }

        NexusCard(modifier = Modifier.fillMaxWidth()) {
            Text("Quick Pair with 6-Digit PIN", style = MaterialTheme.typography.titleMedium)
            Text(
                "Tap your PC above or enter its LAN IP + the 6-digit PIN from NEXUS Desktop.",
                style = MaterialTheme.typography.bodyMedium,
                color = NexusTheme.colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("PC LAN IP") },
                    placeholder = { Text("e.g. 192.168.1.42") },
                    modifier = Modifier.weight(2f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it.filter { c -> c.isDigit() } },
                    label = { Text("Port") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 6) pin = it.filter { c -> c.isDigit() } },
                label = { Text("6-Digit PIN") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            if (fingerprint.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "TLS Fingerprint Ready: ${fingerprint.take(26)}...",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onSubmitManual(host, port.toIntOrNull() ?: 8443, pin, token, fingerprint) },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connecting...")
                } else {
                    Text("Pair Computer")
                }
            }

            TextButton(
                onClick = { showAdvanced = !showAdvanced },
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(if (showAdvanced) "Hide Advanced" else "Advanced (Probe / Optional Token)")
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onProbe(host, port.toIntOrNull() ?: 8443) },
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Probe Host & Verify Fingerprint")
                    }
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("Optional Ephemeral Token (v1.0.0 compat)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }
            }
        }

        NexusCard(modifier = Modifier.fillMaxWidth()) {
            Text("Paste Copied Pairing Payload", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = qrJsonText,
                onValueChange = { qrJsonText = it },
                label = { Text("QR JSON String (from Desktop 'Copy Code')") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onPasteQrJson(qrJsonText) },
                enabled = qrJsonText.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Parse & Pair")
            }
        }
    }
}
