package com.quickgit.app.ui.util

import android.content.Intent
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
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.SdStorage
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
 * Bypasses DocumentsUI, which often shows no files on those builds.
 *
 * [onImportFiles] receives selected regular files (not directories).
 * [onImportFolder] receives a single directory the user chose as a folder import.
 */
@Composable
fun LocalStorageBrowserDialog(
    onDismiss: () -> Unit,
    onImportFiles: (List<File>) -> Unit,
    onImportFolder: ((File) -> Unit)? = null
) {
    val context = LocalContext.current
    val roots = remember(context) { context.localStorageRoots() }
    var currentDir by remember {
        mutableStateOf(roots.firstOrNull() ?: File("/"))
    }
    var entries by remember { mutableStateOf<List<File>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }
    var hasAccess by remember { mutableStateOf(context.hasBroadStorageReadAccess()) }

    val manageAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        hasAccess = context.hasBroadStorageReadAccess()
    }

    fun reload() {
        hasAccess = context.hasBroadStorageReadAccess()
        val list = runCatching {
            currentDir.listFiles()?.toList().orEmpty()
        }.getOrElse {
            error = it.message ?: "Cannot list ${currentDir.absolutePath}"
            emptyList()
        }
        entries = list
            .filter { !it.name.startsWith(".") }
            .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
        if (entries.isEmpty() && !currentDir.canRead()) {
            error = "No permission to read ${currentDir.absolutePath}. Grant All files access."
        } else if (error?.startsWith("No permission") == true && currentDir.canRead()) {
            error = null
        }
        // Drop selections that are no longer visible
        selected = selected.filter { path -> entries.any { it.absolutePath == path && it.isFile } }.toSet()
    }

    LaunchedEffect(currentDir, hasAccess) { reload() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Browse device files") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 480.dp)
            ) {
                if (!hasAccess) {
                    Text(
                        "Storage permission is required to list files on Lineage / desktop Android. " +
                            "DocumentsUI often shows an empty list without it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            manageAccessLauncher.launch(context.intentForManageAllFilesSettings())
                        }
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Grant all files access")
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                }

                // Roots
                if (roots.size > 1) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        roots.take(4).forEach { root ->
                            TextButton(
                                onClick = {
                                    currentDir = root
                                    selected = emptySet()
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

                // Path + up
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val parent = currentDir.parentFile
                            if (parent != null && parent.canRead()) {
                                currentDir = parent
                                selected = emptySet()
                                error = null
                            }
                        },
                        enabled = currentDir.parentFile?.canRead() == true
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
                }

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                }

                HorizontalDivider()
                LazyColumn(Modifier.fillMaxHeight()) {
                    items(entries, key = { it.absolutePath }) { file ->
                        val isDir = file.isDirectory
                        val isSelected = selected.contains(file.absolutePath)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isDir) {
                                        currentDir = file
                                        selected = emptySet()
                                        error = null
                                    } else {
                                        selected = if (isSelected) {
                                            selected - file.absolutePath
                                        } else {
                                            selected + file.absolutePath
                                        }
                                    }
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isDir) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selected = if (checked) {
                                            selected + file.absolutePath
                                        } else {
                                            selected - file.absolutePath
                                        }
                                    }
                                )
                            } else {
                                Spacer(Modifier.width(48.dp))
                            }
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
                                }
                            }
                        }
                    }
                    if (entries.isEmpty()) {
                        item {
                            Text(
                                if (hasAccess) "This folder is empty or unreadable."
                                else "Grant storage access to list files.",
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
                if (onImportFolder != null) {
                    TextButton(
                        onClick = {
                            onImportFolder(currentDir)
                            onDismiss()
                        },
                        enabled = currentDir.isDirectory && currentDir.canRead()
                    ) { Text("Import this folder") }
                }
                TextButton(
                    onClick = {
                        val files = selected.mapNotNull { path ->
                            File(path).takeIf { it.isFile && it.canRead() }
                        }
                        if (files.isNotEmpty()) {
                            onImportFiles(files)
                            onDismiss()
                        }
                    },
                    enabled = selected.isNotEmpty()
                ) {
                    Text(
                        if (selected.isEmpty()) "Add files"
                        else "Add ${selected.size} file${if (selected.size == 1) "" else "s"}"
                    )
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
