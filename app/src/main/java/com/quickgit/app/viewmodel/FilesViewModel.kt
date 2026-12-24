package com.quickgit.app.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quickgit.app.data.RepoManager
import com.quickgit.shared.models.RepoEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A file picked from local storage that collides with an existing name in the current folder. */
data class PendingImportConflict(val uri: Uri, val fileName: String)

data class FilesUiState(
    val currentDir: String = "",
    val entries: List<RepoEntry> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val statusMessage: String? = null,
    /** Relative path of a file just created — UI can navigate to editor. */
    val openAfterCreate: String? = null,
    /** Non-null while waiting for the user to confirm overwriting a same-named file. */
    val importConflict: PendingImportConflict? = null,
    /** Bumped after create/import/delete/rename/move so Changes can reload status. */
    val treeRevision: Int = 0
)

class FilesViewModel(private val repoManager: RepoManager) : ViewModel() {
    private val _state = MutableStateFlow(FilesUiState())
    val state: StateFlow<FilesUiState> = _state.asStateFlow()
    private lateinit var repoPath: String

    private val importQueue = ArrayDeque<Uri>()
    private var importedCount = 0
    private val importFailures = mutableListOf<String>()

    fun init(repoPath: String) {
        this.repoPath = repoPath
        openDir("")
    }

    private fun bumpTreeRevision() {
        val s = _state.value
        _state.value = s.copy(treeRevision = s.treeRevision + 1)
    }

    fun openDir(relativeDir: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, currentDir = relativeDir)
            try {
                val entries = withContext(Dispatchers.IO) {
                    repoManager.listDirectory(repoPath, relativeDir)
                }
                _state.value = _state.value.copy(entries = entries, loading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Failed to list directory")
            }
        }
    }

    fun goUp() {
        val current = _state.value.currentDir
        if (current.isBlank()) return
        val parent = current.substringBeforeLast('/', missingDelimiterValue = "")
        openDir(parent)
    }

    fun createFile(name: String) {
        val dir = _state.value.currentDir
        val relative = if (dir.isBlank()) name.trim() else "$dir/${name.trim()}"
        viewModelScope.launch {
            try {
                val created = withContext(Dispatchers.IO) {
                    repoManager.createTextFile(repoPath, relative, "")
                }
                _state.value = _state.value.copy(
                    statusMessage = "Created $created",
                    openAfterCreate = created
                )
                bumpTreeRevision()
                openDir(dir)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Could not create file",
                    statusMessage = null
                )
            }
        }
    }

    fun createFolder(name: String) {
        val dir = _state.value.currentDir
        val relative = if (dir.isBlank()) name.trim() else "$dir/${name.trim()}"
        viewModelScope.launch {
            try {
                val created = withContext(Dispatchers.IO) {
                    repoManager.createDirectory(repoPath, relative)
                }
                _state.value = _state.value.copy(statusMessage = "Created folder $created")
                bumpTreeRevision()
                openDir(dir)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    error = e.message ?: "Could not create folder",
                    statusMessage = null
                )
            }
        }
    }

    fun deleteEntry(entry: com.quickgit.shared.models.RepoEntry) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repoManager.deleteWorkingPath(repoPath, entry.relativePath)
                }
                val kind = if (entry.isDirectory) "folder" else "file"
                _state.value = _state.value.copy(statusMessage = "Deleted $kind ${entry.name}")
                bumpTreeRevision()
                bumpTreeRevision()
                openDir(_state.value.currentDir)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Could not delete")
            }
        }
    }

    fun renameEntry(entry: com.quickgit.shared.models.RepoEntry, newName: String) {
        viewModelScope.launch {
            try {
                val newRel = withContext(Dispatchers.IO) {
                    repoManager.renameWorkingPath(repoPath, entry.relativePath, newName)
                }
                val kind = if (entry.isDirectory) "folder" else "file"
                _state.value = _state.value.copy(statusMessage = "Renamed $kind to ${newRel.substringAfterLast('/')}")
                bumpTreeRevision()
                openDir(_state.value.currentDir)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Could not rename")
            }
        }
    }

    /**
     * Move [entry] into [destDirRelative] ("" = repo root). Basename is preserved.
     */
    fun moveEntry(entry: com.quickgit.shared.models.RepoEntry, destDirRelative: String) {
        viewModelScope.launch {
            try {
                val newRel = withContext(Dispatchers.IO) {
                    repoManager.moveWorkingPath(repoPath, entry.relativePath, destDirRelative)
                }
                val kind = if (entry.isDirectory) "folder" else "file"
                val destLabel = destDirRelative.ifBlank { "repo root" }
                _state.value = _state.value.copy(
                    statusMessage = "Moved $kind ${entry.name} → $destLabel"
                )
                bumpTreeRevision()
                openDir(_state.value.currentDir)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Could not move")
            }
        }
    }


    /**
     * Begins importing one or more files picked from local/device storage into the current
     * folder. Files that collide with an existing name are queued for a one-at-a-time overwrite
     * confirmation via [state]'s `importConflict`; the rest are copied in directly.
     */
    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        importQueue.clear()
        importQueue.addAll(uris)
        importedCount = 0
        importFailures.clear()
        processNextImport()
    }

    /**
     * Import a mixed selection from the in-app browser ([com.quickgit.app.ui.util.StorageEntry]).
     * Files may come from the filesystem or MediaStore content URIs (phones/tablets).
     */
    fun importLocalEntries(entries: List<com.quickgit.app.ui.util.StorageEntry>) {
        if (entries.isEmpty()) return
        val dir = _state.value.currentDir
        viewModelScope.launch {
            var filesOk = 0
            var filesOverwritten = 0
            var foldersOk = 0
            var folderFilesCopied = 0
            var folderFilesOverwritten = 0
            val failures = mutableListOf<String>()
            for (entry in entries) {
                try {
                    if (entry.isDirectory) {
                        val folder = entry.file
                            ?: throw IllegalArgumentException("No path for folder ${entry.name}")
                        val result = withContext(Dispatchers.IO) {
                            repoManager.importLocalDirectory(
                                repoPath, dir, folder, overwriteExistingFiles = true
                            )
                        }
                        foldersOk++
                        folderFilesCopied += result.filesCopied
                        folderFilesOverwritten += result.filesOverwritten
                    } else {
                        val existed = withContext(Dispatchers.IO) {
                            repoManager.fileExists(repoPath, dir, entry.name)
                        }
                        // Always allow overwrite so re-adding the same file updates it
                        withContext(Dispatchers.IO) {
                            val readableFile = entry.file?.takeIf { it.isFile }
                            when {
                                readableFile != null ->
                                    repoManager.importLocalFile(
                                        repoPath, dir, readableFile, overwrite = true
                                    )
                                entry.contentUri != null ->
                                    repoManager.importFile(
                                        repoPath, dir, entry.contentUri, entry.name, overwrite = true
                                    )
                                else ->
                                    throw IllegalArgumentException("No readable source for ${entry.name}")
                            }
                        }
                        if (existed) filesOverwritten++ else filesOk++
                    }
                } catch (e: Exception) {
                    failures += "${entry.name}: ${e.message ?: e.javaClass.simpleName}"
                }
            }
            bumpTreeRevision()
            openDir(dir)
            val summary = buildString {
                val parts = mutableListOf<String>()
                if (filesOk > 0) parts += if (filesOk == 1) "1 file" else "$filesOk files"
                if (filesOverwritten > 0) {
                    parts += if (filesOverwritten == 1) "1 file overwritten" else "$filesOverwritten files overwritten"
                }
                if (foldersOk > 0) {
                    val detail = buildString {
                        append(if (foldersOk == 1) "1 folder" else "$foldersOk folders")
                        val inner = mutableListOf<String>()
                        if (folderFilesCopied > 0) inner += "$folderFilesCopied new"
                        if (folderFilesOverwritten > 0) inner += "$folderFilesOverwritten overwritten"
                        if (inner.isNotEmpty()) append(" (${inner.joinToString(", ")})")
                    }
                    parts += detail
                }
                if (parts.isNotEmpty()) append("Added ${parts.joinToString(" + ")}")
                if (failures.isNotEmpty()) {
                    if (isNotEmpty()) append(" — ")
                    append("couldn't add: ${failures.joinToString("; ")}")
                }
            }
            if (summary.isNotBlank()) {
                _state.value = _state.value.copy(statusMessage = summary)
            }
        }
    }

    fun importLocalFolder(folder: java.io.File) {
        importLocalEntries(
            listOf(
                com.quickgit.app.ui.util.StorageEntry(
                    name = folder.name,
                    isDirectory = true,
                    file = folder
                )
            )
        )
    }

    /**
     * Import a folder picked via SAF tree URI into the current directory.
     * Existing same-named folder is merged; existing files are overwritten.
     */
    fun importFolder(treeUri: Uri) {
        val dir = _state.value.currentDir
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    repoManager.importDirectory(repoPath, dir, treeUri, overwriteExistingFiles = true)
                }
                val parts = mutableListOf<String>()
                if (result.filesCopied > 0) parts += "${result.filesCopied} added"
                if (result.filesOverwritten > 0) parts += "${result.filesOverwritten} overwritten"
                if (result.dirsCreated > 0) parts += "${result.dirsCreated} folders"
                val summary = if (parts.isEmpty()) {
                    "Merged folder ${result.folderRelativePath.substringAfterLast('/')} (no file changes)"
                } else {
                    "Imported folder ${result.folderRelativePath.substringAfterLast('/')}: ${parts.joinToString(", ")}"
                }
                bumpTreeRevision()
                openDir(dir)
                _state.value = _state.value.copy(statusMessage = summary)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Could not import folder")
            }
        }
    }


    /** User chose to overwrite the file named in the current `importConflict`. */
    fun confirmOverwrite() {
        val conflict = _state.value.importConflict ?: return
        _state.value = _state.value.copy(importConflict = null)
        importOne(conflict.uri, conflict.fileName, overwrite = true)
    }

    /** User chose not to overwrite — skip this file and continue with the rest of the batch. */
    fun cancelImportConflict() {
        if (_state.value.importConflict == null) return
        _state.value = _state.value.copy(importConflict = null)
        processNextImport()
    }

    private fun processNextImport() {
        val uri = importQueue.removeFirstOrNull()
        if (uri == null) {
            finishImportBatch()
            return
        }
        val dir = _state.value.currentDir
        viewModelScope.launch {
            try {
                val name = withContext(Dispatchers.IO) { repoManager.displayNameFor(uri) }
                val exists = withContext(Dispatchers.IO) { repoManager.fileExists(repoPath, dir, name) }
                if (exists) {
                    _state.value = _state.value.copy(importConflict = PendingImportConflict(uri, name))
                } else {
                    importOne(uri, name, overwrite = false)
                }
            } catch (e: Exception) {
                importFailures += e.message ?: "a selected file"
                processNextImport()
            }
        }
    }

    private fun importOne(uri: Uri, name: String, overwrite: Boolean) {
        val dir = _state.value.currentDir
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repoManager.importFile(repoPath, dir, uri, name, overwrite)
                }
                importedCount++
            } catch (e: Exception) {
                importFailures += name
            }
            processNextImport()
        }
    }

    private fun finishImportBatch() {
        val summary = buildString {
            if (importedCount > 0) append(if (importedCount == 1) "Added 1 file" else "Added $importedCount files")
            if (importFailures.isNotEmpty()) {
                if (isNotEmpty()) append(" — ")
                append("couldn't add: ${importFailures.joinToString(", ")}")
            }
        }
        bumpTreeRevision()
        openDir(_state.value.currentDir)
        if (summary.isNotBlank()) {
            _state.value = _state.value.copy(statusMessage = summary)
        }
    }

    fun consumeOpenAfterCreate() {
        _state.value = _state.value.copy(openAfterCreate = null)
    }

    fun consumeMessages() {
        _state.value = _state.value.copy(error = null, statusMessage = null)
    }
}
