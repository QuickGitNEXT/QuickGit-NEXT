package com.quickgit.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.quickgit.app.ui.adaptive.AdaptiveContent
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quickgit.app.ui.components.PullToRefreshBox
import com.quickgit.app.ui.components.FloatingCircleIconButton
import com.quickgit.app.ui.components.isLargePhoneForFloatingNav
import com.quickgit.app.ui.components.BrandLoadingPlaceholder
import com.quickgit.app.ui.components.BrandLoadingIndicator
import com.quickgit.app.ui.components.AppScreenTitle
import com.quickgit.app.ui.util.isDesktopClassAndroid
import com.quickgit.app.viewmodel.FilesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(
    repoPath: String,
    vm: FilesViewModel,
    onBack: (() -> Unit)? = null,
    onOpenFile: (String) -> Unit,
    /** When set (e.g. large-phone flow), History opens from Files instead of repo-detail chrome. */
    onOpenHistory: (() -> Unit)? = null
) {
    LaunchedEffect(repoPath) { vm.init(repoPath) }

    val state by vm.state.collectAsState()
    val largePhone = LocalContext.current.isLargePhoneForFloatingNav()
    val snackbarHostState = remember { SnackbarHostState() }
    var createMenuExpanded by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var entryToDelete by remember { mutableStateOf<com.quickgit.shared.models.RepoEntry?>(null) }
    var entryToRename by remember { mutableStateOf<com.quickgit.shared.models.RepoEntry?>(null) }
    var renameName by remember { mutableStateOf("") }
    var entryToMove by remember { mutableStateOf<com.quickgit.shared.models.RepoEntry?>(null) }
    var moveDestDir by remember { mutableStateOf("") }
    var createFolderMode by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    val context = LocalContext.current
    val desktopClassAndroid = remember(context) {
        context.isDesktopClassAndroid()
    }
    // In-app browser for Lineage x86 / desktop Android (DocumentsUI is often empty).
    var showLocalBrowser by remember { mutableStateOf(false) }

    val importFilesLauncher = rememberLauncherForActivityResult(
        contract = com.quickgit.app.ui.util.OpenMultipleFilesCompat()
    ) { uris -> if (uris.isNotEmpty()) vm.importFiles(uris) }

    val importFolderLauncher = rememberLauncherForActivityResult(
        contract = com.quickgit.app.ui.util.OpenDocumentTreeCompat()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) { /* temporary grant from the picker is still usable */ }
        vm.importFolder(uri)
    }

    LaunchedEffect(state.error, state.statusMessage, state.openAfterCreate) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeMessages()
        }
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeMessages()
        }
        state.openAfterCreate?.let {
            onOpenFile(it)
            vm.consumeOpenAfterCreate()
        }
    }

    // System back / gesture: walk up directories before leaving the Files screen.
    BackHandler(enabled = state.currentDir.isNotBlank()) {
        vm.goUp()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            // Tablet embeds Files without a second header; path/controls live on the parent chrome.
            if (onBack != null) {
                CenterAlignedTopAppBar(
                    title = {
                        AppScreenTitle(
                            pageTitle = "Files",
                            subtitle = if (state.currentDir.isBlank()) "/" else state.currentDir,
                            showLogo = true
                        )
                    },
                    navigationIcon = {
                        FloatingCircleIconButton(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            // Inside a folder, Back goes up one directory (same as the system
                            // back gesture / BackHandler above); at the repo root it leaves Files.
                            onClick = {
                                if (state.currentDir.isNotBlank()) vm.goUp() else onBack()
                            }
                        )
                    },
                    actions = {
                        // Large phones: refresh via pull-to-refresh; hide the top action.
                        if (!largePhone) {
                            IconButton(onClick = { vm.openDir(state.currentDir) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                            }
                        }
                        if (onOpenHistory != null) {
                            FloatingCircleIconButton(
                                imageVector = Icons.Default.History,
                                contentDescription = "History",
                                onClick = onOpenHistory
                            )
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            // All create actions live on the bottom-right FAB menu.
            Box {
                FloatingActionButton(onClick = { createMenuExpanded = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Create")
                }
                DropdownMenu(
                    expanded = createMenuExpanded,
                    onDismissRequest = { createMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("New file") },
                        leadingIcon = { Icon(Icons.Default.InsertDriveFile, contentDescription = null) },
                        onClick = {
                            createMenuExpanded = false
                            createFolderMode = false
                            newName = ""
                            showCreateDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("New folder") },
                        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                        onClick = {
                            createMenuExpanded = false
                            createFolderMode = true
                            newName = ""
                            showCreateDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (desktopClassAndroid) "Browse device files…"
                                else "Add files from device"
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                        onClick = {
                            createMenuExpanded = false
                            if (desktopClassAndroid) {
                                // Lineage x86 / FEATURE_PC: system Files app is often empty —
                                // browse the real filesystem in-app after storage permission.
                                showLocalBrowser = true
                            } else {
                                importFilesLauncher.launch(arrayOf("*/*"))
                            }
                        }
                    )
                    if (desktopClassAndroid) {
                        DropdownMenuItem(
                            text = { Text("System file picker…") },
                            leadingIcon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                            onClick = {
                                createMenuExpanded = false
                                importFilesLauncher.launch(arrayOf("*/*"))
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Add folder from device") },
                        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                        onClick = {
                            createMenuExpanded = false
                            if (desktopClassAndroid) {
                                showLocalBrowser = true
                            } else {
                                importFolderLauncher.launch(null)
                            }
                        }
                    )
                }
            }
        }
    ) { padding ->
        AdaptiveContent(Modifier.padding(padding)) {
        PullToRefreshBox(
            isRefreshing = state.loading,
            onRefresh = { vm.openDir(state.currentDir) },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                state.loading && state.entries.isEmpty() && state.currentDir.isBlank() -> {
                    BrandLoadingPlaceholder(modifier = Modifier.align(Alignment.Center))
                }
                else -> {
                    LazyColumn(Modifier.fillMaxSize()) {
                        // Parent folder — shown above files/folders when not at repo root
                        if (state.currentDir.isNotBlank()) {
                            item(key = "__parent__") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = vm::goUp)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "…",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.size(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("…", fontWeight = FontWeight.Medium)
                                        Text(
                                            "Parent folder",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                        if (!state.loading && state.entries.isEmpty()) {
                            item(key = "__empty__") {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "No files here",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        items(state.entries, key = { it.relativePath }) { entry ->
                            val isDir = entry.isDirectory
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isDir) {
                                            vm.openDir(entry.relativePath)
                                        } else {
                                            onOpenFile(entry.relativePath)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isDir) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                    contentDescription = null
                                )
                                Spacer(Modifier.size(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(entry.name, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (isDir) entry.relativePath else "${entry.sizeBytes} bytes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                    entryToRename = entry
                                    renameName = entry.name
                                }) {
                                    Icon(
                                        Icons.Default.DriveFileRenameOutline,
                                        contentDescription = "Rename"
                                    )
                                }
                                IconButton(onClick = {
                                    entryToMove = entry
                                    moveDestDir = state.currentDir
                                }) {
                                    Icon(
                                        Icons.Default.DriveFileMove,
                                        contentDescription = "Move"
                                    )
                                }
                                IconButton(onClick = { entryToDelete = entry }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                    if (state.loading && state.entries.isEmpty() && state.currentDir.isNotBlank()) {
                        BrandLoadingPlaceholder(modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }
        } // AdaptiveContent
    }


    entryToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text(if (entry.isDirectory) "Delete folder?" else "Delete file?") },
            text = {
                Text(
                    if (entry.isDirectory)
                        "Delete '${entry.name}' and everything inside it from the working tree?"
                    else
                        "Delete '${entry.name}' from the working tree?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteEntry(entry)
                        entryToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) { Text("Cancel") }
            }
        )
    }

    entryToRename?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryToRename = null },
            title = { Text(if (entry.isDirectory) "Rename folder" else "Rename file") },
            text = {
                OutlinedTextField(
                    value = renameName,
                    onValueChange = { renameName = it.filter { c -> c != '/' && c != '\\' } },
                    label = { Text("New name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = renameName.trim()
                        if (name.isNotBlank() && name != entry.name) {
                            vm.renameEntry(entry, name)
                        }
                        entryToRename = null
                    },
                    enabled = renameName.trim().isNotBlank() && renameName.trim() != entry.name
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { entryToRename = null }) { Text("Cancel") }
            }
        )
    }

    
    entryToMove?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryToMove = null },
            title = { Text(if (entry.isDirectory) "Move folder" else "Move file") },
            text = {
                Column {
                    Text(
                        "Moving '${entry.name}'",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Destination: ${moveDestDir.ifBlank { "(repo root)" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    OutlinedTextField(
                        value = moveDestDir,
                        onValueChange = { moveDestDir = it.replace("\\", "/").trimStart('/') },
                        label = { Text("Destination folder (relative path)") },
                        placeholder = { Text("empty = repo root") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Examples: docs, src/main — leave empty for repository root.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val dest = moveDestDir.trim().trimStart('/').replace("\\", "/")
                        val currentParent = entry.relativePath.substringBeforeLast('/', "")
                        if (dest != currentParent) {
                            vm.moveEntry(entry, dest)
                        }
                        entryToMove = null
                    }
                ) { Text("Move here") }
            },
            dismissButton = {
                TextButton(onClick = { entryToMove = null }) { Text("Cancel") }
            }
        )
    }

    if (showLocalBrowser) {
        com.quickgit.app.ui.util.LocalStorageBrowserDialog(
            onDismiss = { showLocalBrowser = false },
            onImportEntries = { entries -> vm.importLocalEntries(entries) },
            onImportCurrentFolder = { folder -> vm.importLocalFolder(folder) }
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(if (createFolderMode) "New folder" else "New file") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(if (createFolderMode) "Folder name" else "File name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = newName.trim()
                        if (createFolderMode) vm.createFolder(name) else vm.createFile(name)
                        showCreateDialog = false
                    },
                    enabled = newName.isNotBlank()
                ) {
                    Text(if (createFolderMode) "Create folder" else "Create file")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    state.importConflict?.let { conflict ->
        AlertDialog(
            onDismissRequest = { vm.cancelImportConflict() },
            title = { Text("Replace existing file?") },
            text = {
                Text("\"${conflict.fileName}\" already exists in this folder. Overwrite it with the file you're adding?")
            },
            confirmButton = {
                Button(onClick = { vm.confirmOverwrite() }) { Text("Overwrite") }
            },
            dismissButton = {
                TextButton(onClick = { vm.cancelImportConflict() }) { Text("Skip") }
            }
        )
    }
}
