package com.nexusremote.features.file_manager

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexusremote.core.components.EmptyState
import com.nexusremote.core.components.ErrorState
import com.nexusremote.core.components.GlassButton
import com.nexusremote.core.components.GlassButtonVariant
import com.nexusremote.core.components.GlassCard
import com.nexusremote.core.components.GlassDialog
import com.nexusremote.core.components.GlassFilterChip
import com.nexusremote.core.components.GlassFloatingToolbar
import com.nexusremote.core.components.GlassIconCapsule
import com.nexusremote.core.components.GlassSearchBar
import com.nexusremote.core.components.GlassTier
import com.nexusremote.core.components.NexusLoadingState
import com.nexusremote.core.components.PowerConfirmationDialog
import com.nexusremote.core.components.TransferProgressCard
import com.nexusremote.core.theme.GlassTheme
import com.nexusremote.core.theme.LocalGlassNavBottomPadding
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

    val tokens = GlassTheme.tokens
    val bottomClearance = LocalGlassNavBottomPadding.current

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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassFloatingToolbar(
                title = "Files",
                subtitle = currentPath?.let { if (isReadOnly) "$it (Read-Only)" else it } ?: "Permitted Desktop Roots",
                onBack = if (currentPath != null) ({ viewModel.navigateUp() }) else null,
                actions = {
                    if (currentPath != null && !isReadOnly) {
                        GlassIconCapsule(
                            icon = Icons.Default.CreateNewFolder,
                            contentDescription = "Create Folder",
                            onClick = { showCreateFolderDialog = true },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    GlassIconCapsule(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        onClick = {
                            val cur = currentPath
                            if (cur == null) viewModel.loadRoots() else viewModel.openDirectory(cur, pushHistory = false)
                        },
                    )
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                error?.let { ErrorState(message = it, onRetry = { viewModel.clearNotices() }) }
                notice?.let {
                    GlassCard(
                        tier = GlassTier.SUBTLE,
                        shape = RoundedCornerShape(16.dp),
                        accentGlow = tokens.success,
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Text(it, color = tokens.success, style = MaterialTheme.typography.bodyMedium)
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
                    GlassSearchBar(
                        query = searchQuery,
                        onQueryChange = { viewModel.updateSearch(it) },
                        placeholder = "Search current directory...",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FileSortMode.entries.forEach { mode ->
                            GlassFilterChip(
                                selected = sortMode == mode,
                                onClick = { viewModel.setSortMode(mode) },
                                label = mode.label,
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
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    tier = GlassTier.SECONDARY,
                                    accentGlow = tokens.primaryAccent,
                                    onClick = { viewModel.openDirectory(root.path) },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(tokens.primaryAccent.copy(alpha = 0.16f))
                                                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Default.Folder, contentDescription = null, tint = tokens.primaryAccent)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(root.alias, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                            Text(
                                                root.path,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (root.isReadOnly) {
                                            Text("RO", style = MaterialTheme.typography.labelSmall, color = tokens.warning)
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(bottomClearance)) }
                        }
                    }
                } else if (entries.isEmpty()) {
                    EmptyState("Folder Empty", "No matching items in this directory.", Icons.Default.Folder)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        items(entries, key = { it.path }) { item ->
                            var menuExpanded by remember(item.path) { mutableStateOf(false) }

                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                tier = GlassTier.SECONDARY,
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                onClick = if (item.isDir) ({ viewModel.openDirectory(item.path) }) else null,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                (if (item.isDir) tokens.primaryAccent else tokens.textSecondary).copy(alpha = 0.14f),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (item.isDir) Icons.Default.Folder else Icons.Default.Description,
                                            contentDescription = null,
                                            tint = if (item.isDir) tokens.primaryAccent else tokens.textSecondary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sub = if (item.isDir) "Folder" else "${FormatUtils.formatBytes(item.sizeBytes)} • ${item.modifiedAt.take(10)}"
                                        Text(sub, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                                    }
                                    Box {
                                        IconButton(onClick = { menuExpanded = true }) {
                                            Icon(
                                                Icons.Default.MoreVert,
                                                contentDescription = "More actions for ${item.name}",
                                                tint = tokens.textSecondary,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                            containerColor = tokens.dialogBackdropTint,
                                        ) {
                                            if (!item.isDir) {
                                                DropdownMenuItem(
                                                    text = { Text("Download", color = tokens.textPrimary) },
                                                    leadingIcon = { Icon(Icons.Default.Download, null, tint = tokens.primaryAccent) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        pendingDownloadEntry = item
                                                        downloadLauncher.launch(item.name)
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Details & SHA-256", color = tokens.textPrimary) },
                                                    leadingIcon = { Icon(Icons.Default.Info, null, tint = tokens.secondaryAccent) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        viewModel.inspectMetadata(item.path)
                                                    },
                                                )
                                            }
                                            if (!isReadOnly) {
                                                DropdownMenuItem(
                                                    text = { Text("Rename", color = tokens.textPrimary) },
                                                    leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null, tint = tokens.textSecondary) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        renamingEntry = item
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Delete", color = tokens.error) },
                                                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = tokens.error) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        deletingEntry = item
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(bottomClearance + 68.dp)) }
                    }
                }
            }
        }

        // Floating Liquid Glass Upload Button
        if (currentPath != null && !isReadOnly) {
            GlassButton(
                onClick = { uploadLauncher.launch(arrayOf("*/*")) },
                variant = GlassButtonVariant.PRIMARY,
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = bottomClearance),
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Upload", style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    if (showCreateFolderDialog) {
        var name by remember { mutableStateOf("") }
        GlassDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = "Create New Folder",
            content = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                GlassButton(
                    onClick = {
                        viewModel.createFolder(name)
                        showCreateFolderDialog = false
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel", color = tokens.textSecondary) }
            },
        )
    }

    renamingEntry?.let { entry ->
        var newName by remember(entry.path) { mutableStateOf(entry.name) }
        GlassDialog(
            onDismissRequest = { renamingEntry = null },
            title = "Rename ${entry.name}",
            content = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                GlassButton(
                    onClick = {
                        viewModel.renameItem(entry.path, newName)
                        renamingEntry = null
                    },
                    enabled = newName.isNotBlank(),
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renamingEntry = null }) { Text("Cancel", color = tokens.textSecondary) }
            },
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
        GlassDialog(
            onDismissRequest = { viewModel.dismissMetadata() },
            title = meta.name,
            content = {
                Text("Size: ${FormatUtils.formatBytes(meta.sizeBytes)}", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                Text("Modified: ${meta.modifiedAt}", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                Text("SHA-256: ${meta.sha256 ?: "N/A (>50MB or folder)"}", style = MaterialTheme.typography.labelSmall, color = tokens.primaryAccent)
            },
            confirmButton = {
                GlassButton(onClick = { viewModel.dismissMetadata() }) { Text("Close") }
            },
        )
    }
}
