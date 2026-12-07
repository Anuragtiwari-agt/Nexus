package com.nexusremote.data.repositories

import android.util.Base64
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.ScreenFrame
import com.nexusremote.domain.repositories.InputAndScreenRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.network.websocket.NexusWebSocketClient
import com.nexusremote.security.permissions.RbacPermissionChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InputAndScreenRepositoryImpl @Inject constructor(
    private val wsClient: NexusWebSocketClient,
    private val sessionRepo: RemoteSessionRepository,
    private val rbacChecker: RbacPermissionChecker,
) : InputAndScreenRepository {

    private fun requirePermission(action: String) {
        val perms = (wsClient.connectionState.value as? ConnectionState.Connected)?.grantedPermissions ?: emptySet()
        if (!rbacChecker.isActionPermitted(perms, action)) {
            throw SecurityException("Missing RBAC permission for $action")
        }
    }

    override fun sendRelativeMouseMove(dx: Int, dy: Int): Boolean {
        if (!sessionRepo.hasPermission(ProtocolConstants.SCOPE_INPUT)) return false
        return wsClient.sendFireAndForget(
            ProtocolConstants.ACTION_INPUT_MOUSE_MOVE,
            buildJsonObject {
                put("mode", "relative")
                put("dx", dx)
                put("dy", dy)
            },
        )
    }

    override fun sendAbsoluteMouseMove(x: Int, y: Int): Boolean {
        if (!sessionRepo.hasPermission(ProtocolConstants.SCOPE_INPUT)) return false
        return wsClient.sendFireAndForget(
            ProtocolConstants.ACTION_INPUT_MOUSE_MOVE,
            buildJsonObject {
                put("mode", "absolute")
                put("x", x)
                put("y", y)
            },
        )
    }

    override suspend fun sendMouseClick(button: String, doubleClick: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_INPUT_MOUSE_CLICK)
            val resp = wsClient.sendCommand(
                ProtocolConstants.ACTION_INPUT_MOUSE_CLICK,
                buildJsonObject {
                    put("button", button)
                    put("double", doubleClick)
                },
            )
            if (resp.status != "success") throw IllegalStateException(resp.error?.message ?: "Mouse click failed")
        }
    }

    override fun sendMousePress(button: String): Boolean {
        if (!sessionRepo.hasPermission(ProtocolConstants.SCOPE_INPUT)) return false
        return wsClient.sendFireAndForget(
            ProtocolConstants.ACTION_INPUT_MOUSE_PRESS,
            buildJsonObject { put("button", button) },
        )
    }

    override fun sendMouseRelease(button: String): Boolean {
        if (!sessionRepo.hasPermission(ProtocolConstants.SCOPE_INPUT)) return false
        return wsClient.sendFireAndForget(
            ProtocolConstants.ACTION_INPUT_MOUSE_RELEASE,
            buildJsonObject { put("button", button) },
        )
    }

    override fun sendMouseScroll(deltaX: Int, deltaY: Int): Boolean {
        if (!sessionRepo.hasPermission(ProtocolConstants.SCOPE_INPUT)) return false
        return wsClient.sendFireAndForget(
            ProtocolConstants.ACTION_INPUT_MOUSE_SCROLL,
            buildJsonObject {
                put("delta_x", deltaX)
                put("delta_y", deltaY)
            },
        )
    }

    override suspend fun sendKeyPress(
        vkCode: Int?,
        keyName: String?,
        modifiers: List<String>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_INPUT_KEY_PRESS)
            val payload = buildJsonObject {
                if (vkCode != null) put("vk_code", vkCode)
                if (!keyName.isNullOrBlank()) put("key", keyName)
                putJsonArray("modifiers") { modifiers.forEach { add(it) } }
            }
            val resp = wsClient.sendCommand(ProtocolConstants.ACTION_INPUT_KEY_PRESS, payload)
            if (resp.status != "success") throw IllegalStateException(resp.error?.message ?: "Key press failed")
            sessionRepo.logActivity("INPUT", ProtocolConstants.ACTION_INPUT_KEY_PRESS, "SUCCESS", keyName ?: "vk:$vkCode")
        }
    }

    override suspend fun sendTypeText(text: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_INPUT_TYPE_TEXT)
            val resp = wsClient.sendCommand(
                ProtocolConstants.ACTION_INPUT_TYPE_TEXT,
                buildJsonObject { put("text", text) },
            )
            if (resp.status != "success") throw IllegalStateException(resp.error?.message ?: "Type text failed")
        }
    }

    override suspend fun captureScreenFrame(
        quality: Int,
        maxWidth: Int,
        maxHeight: Int,
    ): Result<ScreenFrame> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_SCREEN_CAPTURE_FRAME)
            val resp = wsClient.sendCommand(
                ProtocolConstants.ACTION_SCREEN_CAPTURE_FRAME,
                buildJsonObject {
                    put("quality", quality)
                    put("max_width", maxWidth)
                    put("max_height", maxHeight)
                },
                timeoutMs = 15_000L,
            )
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Screen capture failed")
            }
            val d = resp.data
            val b64 = d["image_base64"]?.jsonPrimitive?.content.orEmpty()
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            ScreenFrame(
                width = d["width"]?.jsonPrimitive?.intOrNull ?: 1280,
                height = d["height"]?.jsonPrimitive?.intOrNull ?: 720,
                originalWidth = d["original_width"]?.jsonPrimitive?.intOrNull ?: 1920,
                originalHeight = d["original_height"]?.jsonPrimitive?.intOrNull ?: 1080,
                quality = d["quality"]?.jsonPrimitive?.intOrNull ?: quality,
                sizeBytes = d["size_bytes"]?.jsonPrimitive?.intOrNull ?: bytes.size,
                jpegBytes = bytes,
            )
        }
    }
}
