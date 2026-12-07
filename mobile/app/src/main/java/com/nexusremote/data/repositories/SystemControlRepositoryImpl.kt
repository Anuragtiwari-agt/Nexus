package com.nexusremote.data.repositories

import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.domain.models.ApprovedApp
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.RunningApp
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.domain.repositories.SystemControlRepository
import com.nexusremote.network.websocket.NexusWebSocketClient
import com.nexusremote.security.permissions.RbacPermissionChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SystemControlRepositoryImpl @Inject constructor(
    private val wsClient: NexusWebSocketClient,
    private val sessionRepo: RemoteSessionRepository,
    private val rbacChecker: RbacPermissionChecker,
) : SystemControlRepository {

    private fun requirePermission(action: String) {
        val perms = (wsClient.connectionState.value as? ConnectionState.Connected)?.grantedPermissions ?: emptySet()
        if (!rbacChecker.isActionPermitted(perms, action)) {
            throw SecurityException("Missing RBAC permission for $action")
        }
    }

    override suspend fun lockWorkstation(): Result<Unit> = executeSimple("POWER", ProtocolConstants.ACTION_POWER_LOCK)
    override suspend fun sleepWorkstation(): Result<Unit> = executeSimple("POWER", ProtocolConstants.ACTION_POWER_SLEEP)

    override suspend fun requestPowerChallenge(operation: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val action = if (operation == "restart") {
                ProtocolConstants.ACTION_POWER_REQUEST_RESTART
            } else {
                ProtocolConstants.ACTION_POWER_REQUEST_SHUTDOWN
            }
            requirePermission(action)
            val resp = wsClient.sendCommand(action)
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Challenge request failed")
            }
            resp.data["challenge_token"]?.jsonPrimitive?.content
                ?: throw IllegalStateException("Desktop returned empty challenge_token.")
        }
    }

    override suspend fun confirmPowerOperation(operation: String, challengeToken: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val action = if (operation == "restart") {
                    ProtocolConstants.ACTION_POWER_CONFIRM_RESTART
                } else {
                    ProtocolConstants.ACTION_POWER_CONFIRM_SHUTDOWN
                }
                requirePermission(action)
                val resp = wsClient.sendCommand(action, buildJsonObject { put("challenge_token", challengeToken) })
                if (resp.status != "success") {
                    sessionRepo.logActivity("POWER", action, "FAILED", resp.error?.message.orEmpty())
                    throw IllegalStateException(resp.error?.message ?: "Power command rejected")
                }
                sessionRepo.logActivity("POWER", action, "SUCCESS", "Confirmed via challenge token")
            }
        }

    override suspend fun listRunningApps(): Result<List<RunningApp>> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_APP_LIST_RUNNING)
            val resp = wsClient.sendCommand(ProtocolConstants.ACTION_APP_LIST_RUNNING)
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Failed to fetch running apps")
            }
            resp.data["apps"]?.jsonArray?.map { el ->
                val obj = el.jsonObject
                RunningApp(
                    hwnd = obj["hwnd"]?.jsonPrimitive?.longOrNull ?: 0L,
                    title = obj["title"]?.jsonPrimitive?.content.orEmpty(),
                    processName = obj["process_name"]?.jsonPrimitive?.content.orEmpty(),
                    pid = obj["pid"]?.jsonPrimitive?.intOrNull ?: 0,
                    memoryMb = obj["memory_mb"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                )
            } ?: emptyList()
        }
    }

    override suspend fun listApprovedApps(): Result<List<ApprovedApp>> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_APP_LIST_APPROVED)
            val resp = wsClient.sendCommand(ProtocolConstants.ACTION_APP_LIST_APPROVED)
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Failed to fetch approved apps")
            }
            resp.data["approved_apps"]?.jsonArray?.map { el ->
                val obj = el.jsonObject
                ApprovedApp(
                    id = obj["id"]?.jsonPrimitive?.content.orEmpty(),
                    name = obj["name"]?.jsonPrimitive?.content.orEmpty(),
                    description = obj["description"]?.jsonPrimitive?.content.orEmpty(),
                )
            } ?: emptyList()
        }
    }

    override suspend fun launchApprovedApp(appId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_APP_LAUNCH)
            val resp = wsClient.sendCommand(ProtocolConstants.ACTION_APP_LAUNCH, buildJsonObject { put("app_id", appId) })
            if (resp.status != "success") {
                sessionRepo.logActivity("APP", ProtocolConstants.ACTION_APP_LAUNCH, "FAILED", "$appId: ${resp.error?.message}")
                throw IllegalStateException(resp.error?.message ?: "Launch failed")
            }
            sessionRepo.logActivity("APP", ProtocolConstants.ACTION_APP_LAUNCH, "SUCCESS", appId)
        }
    }

    override suspend fun performWindowAction(hwnd: Long, action: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_APP_WINDOW_ACTION)
            val resp = wsClient.sendCommand(
                ProtocolConstants.ACTION_APP_WINDOW_ACTION,
                buildJsonObject {
                    put("hwnd", hwnd)
                    put("action", action)
                },
            )
            if (resp.status != "success") {
                throw IllegalStateException(resp.error?.message ?: "Window action failed")
            }
            sessionRepo.logActivity("APP", ProtocolConstants.ACTION_APP_WINDOW_ACTION, "SUCCESS", "$action hwnd=$hwnd")
        }
    }

    override suspend fun sendMediaAction(action: String, steps: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(action)
            val payload = buildJsonObject {
                if (action == ProtocolConstants.ACTION_MEDIA_VOLUME_UP || action == ProtocolConstants.ACTION_MEDIA_VOLUME_DOWN) {
                    put("steps", steps)
                }
            }
            val resp = wsClient.sendCommand(action, payload)
            if (resp.status != "success") throw IllegalStateException(resp.error?.message ?: "Media command failed")
            sessionRepo.logActivity("MEDIA", action, "SUCCESS", "")
        }
    }

    override suspend fun getClipboardText(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_CLIPBOARD_GET)
            val resp = wsClient.sendCommand(ProtocolConstants.ACTION_CLIPBOARD_GET)
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Clipboard read failed")
            }
            sessionRepo.logActivity("CLIPBOARD", ProtocolConstants.ACTION_CLIPBOARD_GET, "SUCCESS", "Pulled from PC")
            resp.data["text"]?.jsonPrimitive?.content.orEmpty()
        }
    }

    override suspend fun setClipboardText(text: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(ProtocolConstants.ACTION_CLIPBOARD_SET)
            if (text.toByteArray(Charsets.UTF_8).size > ProtocolConstants.MAX_CLIPBOARD_BYTES) {
                throw IllegalArgumentException("Text exceeds 64 KB desktop clipboard limit.")
            }
            val resp = wsClient.sendCommand(ProtocolConstants.ACTION_CLIPBOARD_SET, buildJsonObject { put("text", text) })
            if (resp.status != "success") throw IllegalStateException(resp.error?.message ?: "Clipboard write failed")
            sessionRepo.logActivity("CLIPBOARD", ProtocolConstants.ACTION_CLIPBOARD_SET, "SUCCESS", "${text.length} chars")
        }
    }

    private suspend fun executeSimple(category: String, action: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(action)
            val resp = wsClient.sendCommand(action)
            if (resp.status != "success") throw IllegalStateException(resp.error?.message ?: "$action failed")
            sessionRepo.logActivity(category, action, "SUCCESS", "")
        }
    }
}
