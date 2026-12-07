package com.nexusremote.network.webrtc

import com.nexusremote.domain.models.ScreenFrame
import kotlinx.coroutines.flow.Flow

enum class StreamTransportKind(val displayName: String) {
    ADAPTIVE_JPEG_WSS("Adaptive JPEG Stream (WSS Active)"),
    WEBRTC_PEER("WebRTC Video Stream (Pending Desktop Signaling)"),
}

/**
 * Transport abstraction allowing seamless upgrade from Desktop v1.0.0 `screen.capture_frame`
 * JPEG snapshots to Phase B WebRTC H.264/VP8 video tracks once desktop signaling is implemented.
 */
interface ScreenStreamTransport {
    val kind: StreamTransportKind
    fun streamFrames(quality: Int, maxWidth: Int, maxHeight: Int): Flow<Result<ScreenFrame>>
}

/**
 * Phase B Cloud/Remote Signaling contract placeholder.
 * Never fabricates internet connectivity when backend relay / STUN / TURN signaling is absent.
 */
interface RemoteInternetSignaling {
    fun isCloudInfrastructureConfigured(): Boolean = false
    fun connectionCapabilityNotice(): String =
        "Remote internet access (STUN/TURN/WebRTC signaling relay) is reserved for Phase B and not yet active on Desktop Agent v1.0.0."
}
