package com.quickgit.app.ui.util

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.File

/**
 * In-app filesystem browser for desktop-class Android (Lineage x86, etc.).
 *
 * Multi-select supports **files and full folders**. Checkbox toggles selection;
 * tapping a folder name opens it. Selected folders are imported recursively
 * (entire tree) by the host via [onImportEntries].
 */
@Composable
fun LocalStorageBrowserDialog(
    onDismiss: () -> Unit,
    onImportEntries: (List<File>) -> Unit,
    /** Import the *current* directory as one recursive folder upload. */
    onImportCurrentFolder: ((File) -> Unit)? = null
) {
    val context = LocalContext.current
    var roots by remember { mutableStateOf(context.localStorageRoots()) }
    var currentDir by remember {
        mutableStateOf(roots.firstOrNull() ?: File("/sdcard"))
    }
    var entries by remember { mutableStateOf<List<File>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }
    var canBrowse by remember { mutableStateOf(true) }

    fun refreshAccessState() {
        roots = context.localStorageRoots()
        canBrowse = context.hasBroadStorageReadAccess() ||
            currentDir.canListEntries() ||
            roots.any { it.canListEntries() }
    }

    val manageAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshAccessState()
        val best = context.localStorageRoots().firstOrNull()
        if (best != null && !currentDir.canListEntries()) {
            currentDir = best
        }
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshAccessState()
        val best = context.localStorageRoots().firstOrNull()
        if (best != null && !currentDir.canListEntries()) {
            currentDir = best
        }
    }

    fun reload() {
        refreshAccessState()
        val list = runCatching {
            // listFiles() can return null on permission failure; empty array means truly empty.
            currentDir.listFiles()
        }.getOrElse {
            error = it.message ?: "Cannot list ${currentDir.absolutePath}"
            null
        }
        if (list == null) {
            entries = emptyList()
            error = "No permission to read ${currentDir.absolutePath}."
        } else {
            // Show files and folders. Only skip "." / ".." — keep normal and most dotfiles
            // visible so the user can pick them (e.g. .env, README).
            entries = list
                .asSequence()
                .filter { it.name != "." && it.name != ".." }
                .filter { it.isFile || it.isDirectory }
                .sortedWith(
                    compareBy<File> { !it.isDirectory } // folders first, then files
                        .thenBy { it.name.lowercase() }
                )
                .toList()
            error = null
            if (entries.isEmpty() && !currentDir.canListEntries()) {
                error = "No permission to read ${currentDir.absolutePath}."
            }
        }
        selected = selected.filter { path ->
            val f = File(path)
            f.exists() && (f.isFile || f.isDirectory)
        }.toSet()
    }

    fun toggleSelection(file: File) {
        val path = file.absolutePath
        selected = if (selected.contains(path)) selected - path else selected + path
    }

    fun selectAllVisible() {
        selected = selected + entries.map { it.absolutePath }
    }

    LaunchedEffect(currentDir) { reload() }

    LaunchedEffect(Unit) {
        if (context.needsStorageRuntimePermission()) {
            runtimePermLauncher.launch(storageRuntimePermissions())
        } else {
            refreshAccessState()
        }
    }

    val selectedFiles = selected.count { File(it).isFile }
    val selectedFolders = selected.count { File(it).isDirectory }
    val selectedCount = selected.size
    val selectedLabel = when {
        selectedCount == 0 -> "Add"
        else -> buildString {
            append("Add $selectedCount")
            val parts = mutableListOf<String>()
            if (selectedFiles > 0) parts += if (selectedFiles == 1) "1 file" else "$selectedFiles files"
            if (selectedFolders > 0) {
                parts += if (selectedFolders == 1) "1 folder" else "$selectedFolders folders"
            }
            if (parts.isNotEmpty()) append(" (${parts.joinToString(", ")})")
        }
    }

    val showGrantHelp = !canBrowse || error?.contains("permission", ignoreCase = true) == true

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Browse device files") },
        text = {
            // Fixed height so LazyColumn gets a real viewport and can scroll to files
            // listed below folders (fillMaxHeight() inside an unbounded Column hid files).
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(480.dp)
            ) {
                if (showGrantHelp) {
                    Text(
                        "Storage access is needed to list device files. " +
                            "Grant the permission below, then browse and select files or whole folders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (context.needsStorageRuntimePermission()) {
                            TextButton(
                                onClick = {
                                    runtimePermLauncher.launch(storageRuntimePermissions())
                                }
                            ) {
                                Text("Allow storage")
                            }
                        }
                        TextButton(
                            onClick = {
                                manageAccessLauncher.launch(context.intentForManageAllFilesSettings())
                            }
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("All files access")
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                }

                Text(
                    "Check files and/or folders. Scroll the list to see files under folders. " +
                        "Tap a folder name to open it; folders upload with all nested files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))

                if (roots.size > 1) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        roots.take(4).forEach { root ->
                            TextButton(
                                onClick = {
                                    currentDir = root
                                    error = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.SdStorage, null, Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    root.name.ifBlank { root.absolutePath },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val parent = currentDir.parentFile
                            if (parent != null) {
                                currentDir = parent
                                error = null
                            }
                        },
                        enabled = currentDir.parentFile != null
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Up")
                    }
                    Text(
                        currentDir.absolutePath,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (entries.isNotEmpty()) {
                        IconButton(onClick = { selectAllVisible() }) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Select all")
                        }
                    }
                }
                val folderCount = entries.count { it.isDirectory }
                val fileCount = entries.count { it.isFile }
                if (entries.isNotEmpty()) {
                    Text(
                        "$folderCount folder${if (folderCount == 1) "" else "s"} · $fileCount file${if (fileCount == 1) "" else "s"} — scroll for files",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                }

                HorizontalDivider()
                // weight(1f) bounds the list so files under folders are reachable by scroll.
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    items(entries, key = { it.absolutePath }) { file ->
                        val isDir = file.isDirectory
                        val isSelected = selected.contains(file.absolutePath)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { toggleSelection(file) }
                            )
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (isDir) {
                                            currentDir = file
                                            error = null
                                        } else {
                                            toggleSelection(file)
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isDir) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                    contentDescription = null,
                                    tint = if (isDir) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        file.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isDir) FontWeight.Medium else FontWeight.Normal
                                    )
                                    if (!isDir && file.length() >= 0) {
                                        Text(
                                            formatSize(file.length()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else if (isDir) {
                                        Text(
                                            "Folder — check to upload fully, or tap to open",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isDir) {
                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = "Open folder",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (entries.isEmpty()) {
                        item {
                            Text(
                                if (error != null) "Cannot list this folder."
                                else "This folder is empty.",
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                if (onImportCurrentFolder != null) {
                    TextButton(
                        onClick = {
                            onImportCurrentFolder(currentDir)
                            onDismiss()
                        },
                        enabled = currentDir.isDirectory
                    ) { Text("Upload this folder") }
                }
                TextButton(
                    onClick = {
                        val items = selected.mapNotNull { path ->
                            File(path).takeIf {
                                it.exists() && (it.isFile || it.isDirectory)
                            }
                        }
                        if (items.isNotEmpty()) {
                            onImportEntries(items)
                            onDismiss()
                        }
                    },
                    enabled = selected.isNotEmpty()
                ) {
                    Text(selectedLabel)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    return "%.1f GB".format(mb / 1024.0)
}
