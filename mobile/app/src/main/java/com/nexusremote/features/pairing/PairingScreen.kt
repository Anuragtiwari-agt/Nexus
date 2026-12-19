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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.NexusErrorBanner
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.domain.models.DiscoveredHost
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
    val tokens = GlassTheme.tokens

    Column(modifier = Modifier.fillMaxSize()) {
        GlassFloatingToolbar(
            title = "Pair Windows PC",
            subtitle = "Zero-Trust LAN Key Exchange",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            when (val state = uiState) {
                is PairingUiState.ConfirmQrTarget -> {
                    val qr = state.qr
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = GlassTier.PRIMARY,
                        accentGlow = tokens.primaryAccent,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = tokens.primaryAccent)
                            Text("Verify Host Identity", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("PC Hostname: ${qr.pcName}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text("LAN Address: ${qr.host}:${qr.port}", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                        Text("Pairing PIN: ${qr.pin}", style = MaterialTheme.typography.bodyMedium, color = tokens.primaryAccent)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Pinned TLS SHA-256 Fingerprint:", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                        Text(qr.fingerprint, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlassButton(
                                onClick = { viewModel.resetState() },
                                variant = GlassButtonVariant.OUTLINE,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Cancel")
                            }
                            GlassButton(
                                onClick = { viewModel.confirmAndSubmitQrPairing(qr) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Send Request")
                            }
                        }
                    }
                }

                is PairingUiState.PendingDesktopApproval -> {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = GlassTier.PRIMARY,
                        accentGlow = tokens.primaryAccent,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(color = tokens.primaryAccent)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Awaiting Desktop Approval", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Click 'Approve' on ${state.pcName} (${state.host}).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                            )
                            if (state.fingerprint.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "Verify SHA-256 Fingerprint: ${state.fingerprint.take(26)}...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = tokens.primaryAccent,
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            GlassButton(
                                onClick = { viewModel.resetState() },
                                variant = GlassButtonVariant.OUTLINE,
                            ) { Text("Cancel") }
                        }
                    }
                }

                is PairingUiState.Success -> {
                    var deviceAlias by remember(state.computer.id) { mutableStateOf(state.computer.displayName) }
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = GlassTier.PRIMARY,
                        accentGlow = tokens.success,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = tokens.success, modifier = Modifier.size(32.dp))
                            Text("Device Paired Successfully!", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Credentials stored securely via Android Keystore.", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = deviceAlias,
                            onValueChange = { deviceAlias = it },
                            label = { Text("Computer Display Name") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        GlassButton(
                            onClick = { viewModel.renameAndConnect(state.computer, deviceAlias, onPairedAndConnected) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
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

                    // Glass segmented mode selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(tokens.subtleGlass)
                            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(18.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("Scan QR Code", "LAN / PIN").forEachIndexed { index, label ->
                            val selected = selectedTab == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) tokens.primaryAccent.copy(alpha = 0.22f) else tokens.backgroundMain.copy(alpha = 0f))
                                    .border(
                                        width = if (selected) 1.dp else 0.dp,
                                        color = if (selected) tokens.primaryAccent.copy(alpha = 0.55f) else tokens.backgroundMain.copy(alpha = 0f),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable { selectedTab = index }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) tokens.primaryAccent else tokens.textSecondary,
                                )
                            }
                        }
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
    val tokens = GlassTheme.tokens
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasCameraPermission = it
    }

    if (!hasCameraPermission) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            tier = GlassTier.PRIMARY,
            accentGlow = tokens.primaryAccent,
        ) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Camera Permission Required", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Grant Camera access to scan the temporary QR code shown on NEXUS Desktop -> Device Pairing.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
            )
            Spacer(modifier = Modifier.height(14.dp))
            GlassButton(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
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
                .clip(RoundedCornerShape(24.dp))
                .border(1.5.dp, tokens.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .background(tokens.backgroundSecondary),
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
            color = tokens.textSecondary,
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
    val tokens = GlassTheme.tokens
    var host by remember(probedHost?.hostIp) { mutableStateOf(probedHost?.hostIp ?: "") }
    var port by remember(probedHost?.port) { mutableStateOf((probedHost?.port ?: 8443).toString()) }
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
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassTier.SECONDARY,
                accentGlow = tokens.secondaryAccent,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.WifiFind, contentDescription = null, tint = tokens.secondaryAccent)
                    Text("Discovered PCs on Wi-Fi (Tap to Select)", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    discoveredHosts.forEach { item ->
                        val selected = item.hostIp == host && item.port.toString() == port
                        GlassButton(
                            onClick = {
                                host = item.hostIp
                                port = item.port.toString()
                                fingerprint = item.tlsFingerprintSha256
                                onSelectDiscovered(item)
                            },
                            variant = if (selected) GlassButtonVariant.SECONDARY else GlassButtonVariant.OUTLINE,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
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

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            tier = GlassTier.PRIMARY,
            accentGlow = tokens.primaryAccent,
        ) {
            Text("Quick Pair with 6-Digit PIN", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Text(
                "Tap your PC above or enter its LAN IP + the 6-digit PIN from NEXUS Desktop.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("PC LAN IP") },
                    placeholder = { Text("e.g. 192.168.1.45") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(2f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it.filter { c -> c.isDigit() } },
                    label = { Text("Port") },
                    shape = RoundedCornerShape(14.dp),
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
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            if (fingerprint.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "TLS Fingerprint Ready: ${fingerprint.take(26)}...",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = tokens.primaryAccent,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            GlassButton(
                onClick = { onSubmitManual(host, port.toIntOrNull() ?: 8443, pin, token, fingerprint) },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = tokens.textPrimary,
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
                Text(if (showAdvanced) "Hide Advanced" else "Advanced (Probe / Optional Token)", color = tokens.primaryAccent)
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        onClick = { onProbe(host, port.toIntOrNull() ?: 8443) },
                        enabled = !isSubmitting,
                        variant = GlassButtonVariant.OUTLINE,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Probe Host & Verify Fingerprint")
                    }
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("Optional Ephemeral Token (v1.0.0 compat)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }
            }
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            tier = GlassTier.SUBTLE,
        ) {
            Text("Paste Copied Pairing Payload", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = qrJsonText,
                onValueChange = { qrJsonText = it },
                label = { Text("QR JSON String (from Desktop 'Copy Code')") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlassButton(
                onClick = { onPasteQrJson(qrJsonText) },
                enabled = qrJsonText.isNotBlank(),
                variant = GlassButtonVariant.OUTLINE,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Parse & Pair")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
