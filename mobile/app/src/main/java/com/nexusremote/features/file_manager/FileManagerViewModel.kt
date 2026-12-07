package com.nexusremote.features.file_manager

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexusremote.domain.models.ConnectionState
import com.nexusremote.domain.models.FileRoot
import com.nexusremote.domain.models.RemoteFileEntry
import com.nexusremote.domain.models.RemoteFileMetadata
import com.nexusremote.domain.repositories.FileRepository
import com.nexusremote.domain.repositories.RemoteSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FileSortMode(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    DATE("Date"),
}

data class TransferProgress(
    val fileName: String,
    val isUpload: Boolean,
    val bytesTransferred: Long,
    val totalBytes: Long,
)

@HiltViewModel
class FileManagerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepo: FileRepository,
    private val sessionRepo: RemoteSessionRepository,
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = sessionRepo.connectionState

    private val _roots = MutableStateFlow<List<FileRoot>>(emptyList())
    val roots: StateFlow<List<FileRoot>> = _roots.asStateFlow()

    private val _currentPath = MutableStateFlow<String?>(null)
    val currentPath: StateFlow<String?> = _currentPath.asStateFlow()

    private val _isReadOnly = MutableStateFlow(false)
    val isReadOnly: StateFlow<Boolean> = _isReadOnly.asStateFlow()

    private val _rawEntries = MutableStateFlow<List<RemoteFileEntry>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortMode = MutableStateFlow(FileSortMode.NAME)
    val sortMode: StateFlow<FileSortMode> = _sortMode.asStateFlow()

    val entries: StateFlow<List<RemoteFileEntry>> = combine(_rawEntries, _searchQuery, _sortMode) { list, query, sort ->
        val filtered = if (query.isBlank()) list else list.filter { it.name.contains(query, ignoreCase = true) }
        val sorted = when (sort) {
            FileSortMode.NAME -> filtered.sortedWith(compareByDescending<RemoteFileEntry> { it.isDir }.thenBy { it.name.lowercase() })
            FileSortMode.SIZE -> filtered.sortedWith(compareByDescending<RemoteFileEntry> { it.isDir }.thenByDescending { it.sizeBytes })
            FileSortMode.DATE -> filtered.sortedWith(compareByDescending<RemoteFileEntry> { it.isDir }.thenByDescending { it.modifiedAt })
        }
        sorted
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private val _transfer = MutableStateFlow<TransferProgress?>(null)
    val transfer: StateFlow<TransferProgress?> = _transfer.asStateFlow()

    private val _selectedMetadata = MutableStateFlow<RemoteFileMetadata?>(null)
    val selectedMetadata: StateFlow<RemoteFileMetadata?> = _selectedMetadata.asStateFlow()

    private val pathStack = ArrayDeque<String>()

    init {
        loadRoots()
    }

    fun loadRoots() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            fileRepo.listRoots()
                .onSuccess { list ->
                    _roots.value = list
                    _currentPath.value = null
                    pathStack.clear()
                }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun openDirectory(path: String, pushHistory: Boolean = true) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            fileRepo.listDirectory(path)
                .onSuccess { (ro, list) ->
                    if (pushHistory) {
                        _currentPath.value?.let { pathStack.addLast(it) }
                    }
                    _currentPath.value = path
                    _isReadOnly.value = ro
                    _rawEntries.value = list
                }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    fun navigateUp(): Boolean {
        if (_currentPath.value == null) return false
        val prev = pathStack.removeLastOrNull()
        if (prev == null) {
            _currentPath.value = null
            _rawEntries.value = emptyList()
        } else {
            openDirectory(prev, pushHistory = false)
        }
        return true
    }

    fun updateSearch(q: String) {
        _searchQuery.value = q
    }

    fun setSortMode(mode: FileSortMode) {
        _sortMode.value = mode
    }

    fun inspectMetadata(path: String) {
        viewModelScope.launch {
            fileRepo.getMetadata(path)
                .onSuccess { _selectedMetadata.value = it }
                .onFailure { _error.value = it.message }
        }
    }

    fun dismissMetadata() {
        _selectedMetadata.value = null
    }

    fun createFolder(name: String) {
        val parent = _currentPath.value ?: return
        viewModelScope.launch {
            fileRepo.createFolder(parent, name.trim())
                .onSuccess {
                    _notice.value = "Created folder '$name'"
                    openDirectory(parent, pushHistory = false)
                }
                .onFailure { _error.value = it.message }
        }
    }

    fun renameItem(path: String, newName: String) {
        val parent = _currentPath.value ?: return
        viewModelScope.launch {
            fileRepo.renameItem(path, newName.trim())
                .onSuccess {
                    _notice.value = "Renamed to '$newName'"
                    openDirectory(parent, pushHistory = false)
                }
                .onFailure { _error.value = it.message }
        }
    }

    fun deleteItem(path: String) {
        val parent = _currentPath.value ?: return
        viewModelScope.launch {
            fileRepo.deleteItem(path)
                .onSuccess {
                    _notice.value = "Deleted item"
                    openDirectory(parent, pushHistory = false)
                }
                .onFailure { _error.value = it.message }
        }
    }

    fun downloadToUri(entry: RemoteFileEntry, destinationUri: Uri) {
        viewModelScope.launch {
            val outStream = context.contentResolver.openOutputStream(destinationUri)
            if (outStream == null) {
                _error.value = "Unable to open destination file."
                return@launch
            }
            _transfer.value = TransferProgress(entry.name, isUpload = false, 0L, entry.sizeBytes)
            fileRepo.downloadFile(entry.path, outStream) { read, total ->
                _transfer.value = TransferProgress(entry.name, isUpload = false, read, total.coerceAtLeast(1L))
            }.onSuccess { sha ->
                _transfer.value = null
                _notice.value = "Downloaded ${entry.name} (SHA-256: ${sha.take(12)}...)"
            }.onFailure { err ->
                _transfer.value = null
                _error.value = err.message
            }
        }
    }

    fun uploadFromUri(sourceUri: Uri) {
        val targetDir = _currentPath.value ?: return
        val displayName = resolveDisplayName(sourceUri) ?: "upload_${System.currentTimeMillis()}"
        viewModelScope.launch {
            _transfer.value = TransferProgress(displayName, isUpload = true, 0L, 1L)
            fileRepo.uploadFile(targetDir, sourceUri, displayName) { sent, total ->
                _transfer.value = TransferProgress(displayName, isUpload = true, sent, total.coerceAtLeast(1L))
            }.onSuccess {
                _transfer.value = null
                _notice.value = "Uploaded $displayName (SHA-256 verified)"
                openDirectory(targetDir, pushHistory = false)
            }.onFailure { err ->
                _transfer.value = null
                _error.value = err.message
            }
        }
    }

    fun cancelTransfer() {
        fileRepo.cancelActiveTransfer()
        _transfer.value = null
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun clearNotices() {
        _error.value = null
        _notice.value = null
    }
}
