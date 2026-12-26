package com.quickgit.app.ui.util

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import com.quickgit.app.ui.components.LocalChromeOsShellActive
import com.quickgit.chrome.ChromeButton
import com.quickgit.chrome.ChromeOutlinedButton
import com.quickgit.chrome.ChromeTextButton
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

@Composable
fun LocalStorageBrowserDialog(
    onDismiss: () -> Unit,
    onImportEntries: (List<StorageEntry>) -> Unit,
    onImportCurrentFolder: ((File) -> Unit)? = null
) {
    val context = LocalContext.current
    var roots by remember { mutableStateOf(context.localStorageRoots()) }
    var currentDir by remember {
        mutableStateOf(
            roots.firstOrNull { it.absolutePath.contains("emulated/0") }
                ?: roots.firstOrNull()
                ?: File("/storage/emulated/0")
        )
    }
    var entries by remember { mutableStateOf<List<StorageEntry>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }
    var hasAllFiles by remember { mutableStateOf(context.hasAllFilesAccess()) }

    fun refreshAccessState() {
        roots = context.localStorageRoots()
        hasAllFiles = context.hasAllFilesAccess()
    }

    fun reload() {
        refreshAccessState()
        val listed = runCatching { context.listStorageEntries(currentDir) }.getOrElse {
            error = it.message ?: "Cannot list ${currentDir.absolutePath}"
            emptyList()
        }
        entries = listed
        val fileCount = listed.count { !it.isDirectory }
        error = when {
            listed.isEmpty() && !context.hasBroadStorageReadAccess() ->
                "No permission to read ${currentDir.absolutePath}."
            fileCount == 0 && currentDir.isUnderPrimarySharedStorage() && !hasAllFiles ->
                "Folders show up, but files need All files access (or media permission). Use the button above, then reopen this folder."
            else -> null
        }
        selected = selected.filter { key -> entries.any { it.key == key } }.toSet()
    }

    val manageAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { reload() }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { reload() }

    fun toggleSelection(entry: StorageEntry) {
        val key = entry.key
        selected = if (selected.contains(key)) selected - key else selected + key
    }

    LaunchedEffect(currentDir) { reload() }
    LaunchedEffect(Unit) {
        if (context.needsStorageRuntimePermission()) {
            runtimePermLauncher.launch(storageRuntimePermissions())
        } else {
            reload()
        }
    }

    val selectedEntries = entries.filter { selected.contains(it.key) }
    val selectedFiles = selectedEntries.count { !it.isDirectory }
    val selectedFolders = selectedEntries.count { it.isDirectory }
    val selectedLabel = when {
        selected.isEmpty() -> "Add selected"
        else -> buildString {
            append("Add ${selected.size}")
            val parts = mutableListOf<String>()
            if (selectedFiles > 0) parts += if (selectedFiles == 1) "1 file" else "$selectedFiles files"
            if (selectedFolders > 0) parts += if (selectedFolders == 1) "1 folder" else "$selectedFolders folders"
            if (parts.isNotEmpty()) append(" (${parts.joinToString(", ")})")
        }
    }
    val selectedLabelCompact = when {
        selected.isEmpty() -> "Add selected"
        selectedFiles > 0 && selectedFolders > 0 -> "Add ${selected.size}"
        selectedFiles > 0 -> if (selectedFiles == 1) "Add 1 file" else "Add $selectedFiles files"
        else -> if (selectedFolders == 1) "Add 1 folder" else "Add $selectedFolders folders"
    }
    val chromeShell = LocalChromeOsShellActive.current
    val narrow = LocalConfiguration.current.screenWidthDp < 600
    // Phone Chrome mode (and any narrow phone): stack actions full-width so they fit.
    val stackActions = chromeShell || narrow

    val showGrantHelp = !hasAllFiles || error?.contains("access", ignoreCase = true) == true ||
        error?.contains("permission", ignoreCase = true) == true

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Browse device files") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = if (stackActions) 420.dp else 480.dp)
            ) {
                if (showGrantHelp) {
                    Text(
                        "On phones and tablets, Android hides files under /storage/emulated/0 from apps. " +
                            "Grant All files access to see and import files (not only folders).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (context.needsStorageRuntimePermission()) {
                            TextButton(onClick = {
                                runtimePermLauncher.launch(storageRuntimePermissions())
                            }) { Text("Allow media") }
                        }
                        TextButton(onClick = {
                            manageAccessLauncher.launch(context.intentForManageAllFilesSettings())
                        }) {
                            Icon(Icons.Default.Settings, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("All files access")
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                }

                Text(
                    "Check files and folders. Scroll to see files. Tap a folder name to open it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))

                if (roots.size > 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        roots.take(4).forEach { root ->
                            TextButton(
                                onClick = { currentDir = root; error = null },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.SdStorage, null, Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    root.name.ifBlank { "storage" },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { currentDir.parentFile?.let { currentDir = it } },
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
                        IconButton(onClick = {
                            selected = selected + entries.map { it.key }
                        }) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Select all")
                        }
                    }
                }

                val folderCount = entries.count { it.isDirectory }
                val fileCount = entries.count { !it.isDirectory }
                Text(
                    "$folderCount folder${if (folderCount == 1) "" else "s"} · $fileCount file${if (fileCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                }

                HorizontalDivider()
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    items(entries, key = { it.key }) { entry ->
                        val isDir = entry.isDirectory
                        val isSelected = selected.contains(entry.key)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = {
                                    selected = if (isSelected) selected - entry.key else selected + entry.key
                                }
                            )
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (isDir) {
                                            currentDir = entry.file ?: File(currentDir, entry.name)
                                            error = null
                                        } else {
                                            selected = if (isSelected) selected - entry.key else selected + entry.key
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
                                        entry.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isDir) FontWeight.Medium else FontWeight.Normal
                                    )
                                    if (!isDir && entry.sizeBytes > 0) {
                                        Text(
                                            formatSize(entry.sizeBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else if (isDir) {
                                        Text(
                                            "Folder — tap to open",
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
                                if (error != null) "Cannot list this folder." else "This folder is empty.",
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val addAction = {
                val items = entries.filter { selected.contains(it.key) }
                if (items.isNotEmpty()) {
                    onImportEntries(items)
                    onDismiss()
                }
            }
            val folderAction = {
                onImportCurrentFolder?.invoke(currentDir)
                onDismiss()
            }
            if (stackActions) {
                // Full-width Chrome-style stack: primary Add, optional folder, Cancel.
                // Avoids AlertDialog's single-row button strip overflowing on phones.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChromeButton(
                        onClick = addAction,
                        enabled = selected.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(selectedLabelCompact, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (onImportCurrentFolder != null) {
                        ChromeOutlinedButton(
                            onClick = folderAction,
                            enabled = currentDir.isDirectory,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add this folder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    ChromeTextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel")
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onImportCurrentFolder != null) {
                        ChromeOutlinedButton(
                            onClick = folderAction,
                            enabled = currentDir.isDirectory
                        ) { Text("Add this folder") }
                    }
                    ChromeButton(
                        onClick = addAction,
                        enabled = selected.isNotEmpty()
                    ) { Text(selectedLabelCompact) }
                }
            }
        },
        dismissButton = {
            if (!stackActions) {
                ChromeTextButton(onClick = onDismiss) { Text("Cancel") }
            }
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
