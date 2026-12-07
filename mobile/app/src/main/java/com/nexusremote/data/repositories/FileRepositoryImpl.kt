package com.nexusremote.data.repositories

import android.content.Context
import android.net.Uri
import com.nexusremote.core.constants.ProtocolConstants
import com.nexusremote.core.utils.Sha256Utils
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.FileRoot
import com.nexusremote.domain.models.RemoteFileEntry
import com.nexusremote.domain.models.RemoteFileMetadata
import com.nexusremote.domain.repositories.FileRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import com.nexusremote.network.api.HostClientFactory
import com.nexusremote.network.websocket.NexusWebSocketClient
import com.nexusremote.security.device_identity.DeviceIdentityManager
import com.nexusremote.security.permissions.RbacPermissionChecker
import com.nexusremote.security.secure_storage.SecureCredentialStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FileRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val wsClient: NexusWebSocketClient,
    private val hostClientFactory: HostClientFactory,
    private val sessionRepo: RemoteSessionRepository,
    private val credentialStore: SecureCredentialStore,
    private val deviceIdentityManager: DeviceIdentityManager,
    private val rbacChecker: RbacPermissionChecker,
) : FileRepository {

    private val transferCancelled = AtomicBoolean(false)

    private fun requireFilePermission(action: String): ConnectionState.Connected {
        val state = wsClient.connectionState.value as? ConnectionState.Connected
            ?: throw IllegalStateException("Not connected to desktop host.")
        if (!rbacChecker.isActionPermitted(state.grantedPermissions, action)) {
            throw SecurityException("Device lacks 'files' permission.")
        }
        return state
    }

    override suspend fun listRoots(): Result<List<FileRoot>> = withContext(Dispatchers.IO) {
        runCatching {
            requireFilePermission(ProtocolConstants.ACTION_FILE_LIST_ROOTS)
            val resp = wsClient.sendCommand(ProtocolConstants.ACTION_FILE_LIST_ROOTS)
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Failed to list file roots")
            }
            resp.data["roots"]?.jsonArray?.map { el ->
                val obj = el.jsonObject
                FileRoot(
                    id = obj["id"]?.jsonPrimitive?.intOrNull ?: 0,
                    alias = obj["alias"]?.jsonPrimitive?.content.orEmpty(),
                    path = obj["path"]?.jsonPrimitive?.content.orEmpty(),
                    isReadOnly = obj["is_read_only"]?.jsonPrimitive?.booleanOrNull ?: false,
                )
            } ?: emptyList()
        }
    }

    override suspend fun listDirectory(path: String): Result<Pair<Boolean, List<RemoteFileEntry>>> = withContext(Dispatchers.IO) {
        runCatching {
            requireFilePermission(ProtocolConstants.ACTION_FILE_LIST_DIRECTORY)
            val resp = wsClient.sendCommand(
                ProtocolConstants.ACTION_FILE_LIST_DIRECTORY,
                buildJsonObject { put("path", path) },
            )
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Failed to list directory")
            }
            val isReadOnly = resp.data["is_read_only"]?.jsonPrimitive?.booleanOrNull ?: false
            val entries = resp.data["entries"]?.jsonArray?.map { el ->
                val obj = el.jsonObject
                RemoteFileEntry(
                    name = obj["name"]?.jsonPrimitive?.content.orEmpty(),
                    path = obj["path"]?.jsonPrimitive?.content.orEmpty(),
                    isDir = obj["is_dir"]?.jsonPrimitive?.booleanOrNull ?: false,
                    sizeBytes = obj["size_bytes"]?.jsonPrimitive?.longOrNull ?: 0L,
                    modifiedAt = obj["modified_at"]?.jsonPrimitive?.content.orEmpty(),
                )
            } ?: emptyList()
            isReadOnly to entries
        }
    }

    override suspend fun getMetadata(path: String): Result<RemoteFileMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            requireFilePermission(ProtocolConstants.ACTION_FILE_GET_METADATA)
            val resp = wsClient.sendCommand(
                ProtocolConstants.ACTION_FILE_GET_METADATA,
                buildJsonObject { put("path", path) },
                timeoutMs = 25_000L,
            )
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Failed to read metadata")
            }
            val d = resp.data
            RemoteFileMetadata(
                name = d["name"]?.jsonPrimitive?.content.orEmpty(),
                path = d["path"]?.jsonPrimitive?.content.orEmpty(),
                isDir = d["is_dir"]?.jsonPrimitive?.booleanOrNull ?: false,
                sizeBytes = d["size_bytes"]?.jsonPrimitive?.longOrNull ?: 0L,
                createdAt = d["created_at"]?.jsonPrimitive?.content.orEmpty(),
                modifiedAt = d["modified_at"]?.jsonPrimitive?.content.orEmpty(),
                extension = d["extension"]?.jsonPrimitive?.content.orEmpty(),
                sha256 = d["sha256"]?.jsonPrimitive?.content?.takeIf { it != "null" },
            )
        }
    }

    override suspend fun createFolder(parentPath: String, folderName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requireFilePermission(ProtocolConstants.ACTION_FILE_CREATE_FOLDER)
            val resp = wsClient.sendCommand(
                ProtocolConstants.ACTION_FILE_CREATE_FOLDER,
                buildJsonObject {
                    put("parent_path", parentPath)
                    put("folder_name", folderName)
                },
            )
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Create folder failed")
            }
            val path = resp.data["path"]?.jsonPrimitive?.content.orEmpty()
            sessionRepo.logActivity("FILE", ProtocolConstants.ACTION_FILE_CREATE_FOLDER, "SUCCESS", path)
            path
        }
    }

    override suspend fun renameItem(path: String, newName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requireFilePermission(ProtocolConstants.ACTION_FILE_RENAME_ITEM)
            val resp = wsClient.sendCommand(
                ProtocolConstants.ACTION_FILE_RENAME_ITEM,
                buildJsonObject {
                    put("path", path)
                    put("new_name", newName)
                },
            )
            if (resp.status != "success" || resp.data == null) {
                throw IllegalStateException(resp.error?.message ?: "Rename failed")
            }
            val newPath = resp.data["new_path"]?.jsonPrimitive?.content.orEmpty()
            sessionRepo.logActivity("FILE", ProtocolConstants.ACTION_FILE_RENAME_ITEM, "SUCCESS", newPath)
            newPath
        }
    }

    override suspend fun deleteItem(path: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireFilePermission(ProtocolConstants.ACTION_FILE_DELETE_ITEM)
            val resp = wsClient.sendCommand(
                ProtocolConstants.ACTION_FILE_DELETE_ITEM,
                buildJsonObject {
                    put("path", path)
                    put("confirm", true)
                },
            )
            if (resp.status != "success") {
                throw IllegalStateException(resp.error?.message ?: "Delete failed")
            }
            sessionRepo.logActivity("FILE", ProtocolConstants.ACTION_FILE_DELETE_ITEM, "SUCCESS", path)
        }
    }

    override suspend fun downloadFile(
        remotePath: String,
        outputStream: OutputStream,
        onProgress: (Long, Long) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        transferCancelled.set(false)
        runCatching {
            val state = requireFilePermission(ProtocolConstants.ACTION_FILE_GET_METADATA)
            val secret = credentialStore.getDeviceSecret(state.computerId)
                ?: throw IllegalStateException("Missing device secret.")
            val fps = credentialStore.getPinnedFingerprint(state.computerId)
                ?: throw IllegalStateException("Missing pinned fingerprint.")
            val clientId = deviceIdentityManager.getOrCreateClientId()

            val api = hostClientFactory.createPinnedApi(state.host, state.port, fps)
            val response = api.downloadFile(remotePath, clientId, secret)
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed: HTTP ${response.code()}")
            }
            val body = response.body() ?: throw IllegalStateException("Empty download body.")
            val total = body.contentLength()
            val md = java.security.MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            val buf = ByteArray(64 * 1024)

            body.byteStream().use { input ->
                outputStream.use { out ->
                    while (true) {
                        if (transferCancelled.get()) throw IllegalStateException("Transfer cancelled by user.")
                        val read = input.read(buf)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        md.update(buf, 0, read)
                        downloaded += read
                        onProgress(downloaded, total)
                    }
                    out.flush()
                }
            }
            val hash = md.digest().joinToString("") { "%02x".format(it) }
            sessionRepo.logActivity("FILE", "file.download", "SUCCESS", "$remotePath ($downloaded B)")
            hash
        }
    }

    override suspend fun uploadFile(
        targetDir: String,
        fileUri: Uri,
        displayName: String,
        onProgress: (Long, Long) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        transferCancelled.set(false)
        runCatching {
            val state = requireFilePermission(ProtocolConstants.ACTION_FILE_CREATE_FOLDER)
            val secret = credentialStore.getDeviceSecret(state.computerId)
                ?: throw IllegalStateException("Missing device secret.")
            val fps = credentialStore.getPinnedFingerprint(state.computerId)
                ?: throw IllegalStateException("Missing pinned fingerprint.")
            val clientId = deviceIdentityManager.getOrCreateClientId()

            val (expectedSha256, totalSize) = context.contentResolver.openInputStream(fileUri)?.use {
                Sha256Utils.sha256Stream(it)
            } ?: throw IllegalStateException("Unable to read selected file.")

            val streamingBody = object : RequestBody() {
                override fun contentType() = "application/octet-stream".toMediaType()
                override fun contentLength(): Long = totalSize
                override fun writeTo(sink: BufferedSink) {
                    val input = context.contentResolver.openInputStream(fileUri)
                        ?: throw IllegalStateException("File stream unavailable.")
                    input.use { stream ->
                        val buf = ByteArray(64 * 1024)
                        var sent = 0L
                        while (true) {
                            if (transferCancelled.get()) throw IllegalStateException("Upload cancelled by user.")
                            val read = stream.read(buf)
                            if (read <= 0) break
                            sink.write(buf, 0, read)
                            sent += read
                            onProgress(sent, totalSize)
                        }
                    }
                }
            }

            val part = MultipartBody.Part.createFormData("file", displayName, streamingBody)
            val api = hostClientFactory.createPinnedApi(state.host, state.port, fps)
            val resp = api.uploadFile(targetDir, expectedSha256, clientId, secret, part)
            val uploadedPath = resp.data?.path ?: "$targetDir\\$displayName"
            sessionRepo.logActivity("FILE", "file.upload", "SUCCESS", "$uploadedPath (sha256 verified)")
            uploadedPath
        }
    }

    override fun cancelActiveTransfer() {
        transferCancelled.set(true)
    }
}
