package com.nexusremote.features.file_manager

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.EmptyState
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.NexusCard
import com.nexusremote.core.components.NexusLoadingState
import com.nexusremote.core.components.NexusTopBar
import com.nexusremote.core.components.PowerConfirmationDialog
import com.nexusremote.core.components.TransferProgressCard
import com.nexusremote.core.theme.NexusTheme
import com.nexusremote.core.utils.FormatUtils
import com.nexusremote.domain.models.RemoteFileEntry

@Composable
fun FileManagerScreen(
    viewModel: FileManagerViewModel = hiltViewModel(),
) {
    val roots by viewModel.roots.collectAsStateWithLifecycle()
    val currentPath by viewModel.currentPath.collectAsStateWithLifecycle()
    val isReadOnly by viewModel.isReadOnly.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val transfer by viewModel.transfer.collectAsStateWithLifecycle()
    val metadata by viewModel.selectedMetadata.collectAsStateWithLifecycle()

    val colors = NexusTheme.colors

    var pendingDownloadEntry by remember { mutableStateOf<RemoteFileEntry?>(null) }
    var deletingEntry by remember { mutableStateOf<RemoteFileEntry?>(null) }
    var renamingEntry by remember { mutableStateOf<RemoteFileEntry?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }

    val uploadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.uploadFromUri(uri)
    }
    val downloadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val entry = pendingDownloadEntry
        pendingDownloadEntry = null
        if (uri != null && entry != null) {
            viewModel.downloadToUri(entry, uri)
        }
    }

    BackHandler(enabled = currentPath != null) {
        viewModel.navigateUp()
    }

    Scaffold(
        topBar = {
            NexusTopBar(
                title = "Files",
                subtitle = currentPath?.let { if (isReadOnly) "$it (Read-Only)" else it } ?: "Permitted Desktop Roots",
                onBack = if (currentPath != null) ({ viewModel.navigateUp() }) else null,
                actions = {
                    if (currentPath != null && !isReadOnly) {
                        IconButton(onClick = { showCreateFolderDialog = true }) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = "Create Folder")
                        }
                        IconButton(onClick = { uploadLauncher.launch(arrayOf("*/*")) }) {
                            Icon(Icons.Default.UploadFile, contentDescription = "Upload File")
                        }
                    }
                    IconButton(onClick = {
                        val cur = currentPath
                        if (cur == null) viewModel.loadRoots() else viewModel.openDirectory(cur, pushHistory = false)
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            error?.let { ErrorState(message = it, onRetry = { viewModel.clearNotices() }) }
            notice?.let {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.success.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Text(it, color = colors.success, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }
            transfer?.let { t ->
                TransferProgressCard(
                    fileName = t.fileName,
                    isUpload = t.isUpload,
                    bytesTransferred = t.bytesTransferred,
                    totalBytes = t.totalBytes,
                    onCancel = { viewModel.cancelTransfer() },
                )
            }

            if (currentPath != null) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearch(it) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Search current directory") },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FileSortMode.entries.forEach { mode ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { viewModel.setSortMode(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }
            }

            if (isLoading) {
                NexusLoadingState("Fetching permitted PC directories...")
            } else if (currentPath == null) {
                if (roots.isEmpty()) {
                    EmptyState(
                        title = "No Permitted Folders",
                        subtitle = "Connect to a paired Windows host or whitelist folders in NEXUS Desktop.",
                        icon = Icons.Default.Folder,
                        actionLabel = "Reload Roots",
                        onAction = { viewModel.loadRoots() },
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(roots, key = { it.id }) { root ->
                            NexusCard(modifier = Modifier.fillMaxWidth(), onClick = { viewModel.openDirectory(root.path) }) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = colors.primaryAccent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(root.alias, style = MaterialTheme.typography.titleMedium)
                                        Text(root.path, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                                    }
                                    if (root.isReadOnly) {
                                        Text("RO", style = MaterialTheme.typography.labelSmall, color = colors.warning)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (entries.isEmpty()) {
                EmptyState("Folder Empty", "No matching items in this directory.", Icons.Default.Folder)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries, key = { it.path }) { item ->
                        var menuExpanded by remember(item.path) { mutableStateOf(false) }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp)),
                            shape = RoundedCornerShape(18.dp),
                            color = colors.cardBackground,
                        ) {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = colors.cardBackground),
                                modifier = Modifier.clip(RoundedCornerShape(18.dp)),
                                leadingContent = {
                                    Icon(
                                        imageVector = if (item.isDir) Icons.Default.Folder else Icons.Default.Description,
                                        contentDescription = null,
                                        tint = if (item.isDir) colors.primaryAccent else colors.secondaryText,
                                    )
                                },
                                headlineContent = { Text(item.name, style = MaterialTheme.typography.titleMedium) },
                                supportingContent = {
                                    val sub = if (item.isDir) "Folder" else "${FormatUtils.formatBytes(item.sizeBytes)} • ${item.modifiedAt.take(10)}"
                                    Text(sub, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                                },
                                trailingContent = {
                                    Row {
                                        if (item.isDir) {
                                            TextButton(onClick = { viewModel.openDirectory(item.path) }) { Text("Open") }
                                        }
                                        Box {
                                            IconButton(onClick = { menuExpanded = true }) {
                                                Icon(Icons.Default.MoreVert, contentDescription = "More actions for ${item.name}")
                                            }
                                            DropdownMenu(
                                                expanded = menuExpanded,
                                                onDismissRequest = { menuExpanded = false },
                                            ) {
                                                if (!item.isDir) {
                                                    DropdownMenuItem(
                                                        text = { Text("Download") },
                                                        leadingIcon = { Icon(Icons.Default.Download, null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            pendingDownloadEntry = item
                                                            downloadLauncher.launch(item.name)
                                                        },
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Details & SHA-256") },
                                                        leadingIcon = { Icon(Icons.Default.Info, null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            viewModel.inspectMetadata(item.path)
                                                        },
                                                    )
                                                }
                                                if (!isReadOnly) {
                                                    DropdownMenuItem(
                                                        text = { Text("Rename") },
                                                        leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            renamingEntry = item
                                                        },
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Delete", color = colors.danger) },
                                                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = colors.danger) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            deletingEntry = item
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            containerColor = colors.elevatedSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Create New Folder") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Folder Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    viewModel.createFolder(name)
                    showCreateFolderDialog = false
                }, enabled = name.isNotBlank()) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") } },
        )
    }

    renamingEntry?.let { entry ->
        var newName by remember(entry.path) { mutableStateOf(entry.name) }
        AlertDialog(
            onDismissRequest = { renamingEntry = null },
            containerColor = colors.elevatedSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Rename ${entry.name}") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("New Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameItem(entry.path, newName)
                    renamingEntry = null
                }, enabled = newName.isNotBlank()) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renamingEntry = null }) { Text("Cancel") } },
        )
    }

    deletingEntry?.let { entry ->
        PowerConfirmationDialog(
            title = "Delete '${entry.name}'?",
            message = "This permanently deletes '${entry.name}' on the Windows PC.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteItem(entry.path)
                deletingEntry = null
            },
            onDismiss = { deletingEntry = null },
        )
    }

    metadata?.let { meta ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissMetadata() },
            containerColor = colors.elevatedSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text(meta.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Size: ${FormatUtils.formatBytes(meta.sizeBytes)}")
                    Text("Modified: ${meta.modifiedAt}")
                    Text("SHA-256: ${meta.sha256 ?: "N/A (>50MB or folder)"}")
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.dismissMetadata() }) { Text("Close") } },
        )
    }
}
