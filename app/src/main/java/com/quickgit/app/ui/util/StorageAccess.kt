package com.quickgit.app.ui.util

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File

/**
 * Storage access + listing helpers for the in-app file browser.
 *
 * On phones/tablets, scoped storage often makes [File.listFiles] under
 * `/storage/emulated/0` return directories only. We merge MediaStore results
 * so files become visible, and still prefer all-files access when granted.
 */

data class StorageEntry(
    val name: String,
    val isDirectory: Boolean,
    val file: File? = null,
    val contentUri: Uri? = null,
    val sizeBytes: Long = 0L
) {
    val key: String
        get() = file?.absolutePath
            ?: contentUri?.toString()
            ?: name
}

fun File.canListEntries(): Boolean {
    if (!exists() || !isDirectory) return false
    return runCatching { listFiles() != null }.getOrDefault(false)
}

fun Context.hasAllFilesAccess(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
}

fun Context.hasBroadStorageReadAccess(): Boolean {
    if (hasAllFilesAccess()) return true
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            return true
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val media = listOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO
        )
        if (media.any {
                ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
            }
        ) {
            return true
        }
    }
    val probes = listOfNotNull(
        runCatching { Environment.getExternalStorageDirectory() }.getOrNull(),
        File("/sdcard"),
        File("/storage/emulated/0")
    )
    return probes.any { it.canListEntries() }
}

fun storageRuntimePermissions(): Array<String> {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
        else -> buildList {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }
}

fun Context.needsStorageRuntimePermission(): Boolean {
    return storageRuntimePermissions().any {
        ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
    }
}

fun Context.intentForManageAllFilesSettings(): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        try {
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:$packageName")
            }
        } catch (_: Exception) {
            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
    }
}

fun Context.localStorageRoots(): List<File> {
    val candidates = linkedSetOf<File>()
    runCatching { Environment.getExternalStorageDirectory() }.getOrNull()?.let { candidates += it }
    candidates += File("/storage/emulated/0")
    candidates += File("/sdcard")
    candidates += File("/storage/sdcard0")
    listOf("Download", "Documents", "DCIM", "Pictures", "Movies", "Music").forEach { name ->
        candidates += File("/storage/emulated/0", name)
        runCatching { Environment.getExternalStoragePublicDirectory(name) }.getOrNull()?.let {
            candidates += it
        }
    }
    getExternalFilesDir(null)?.let { candidates += it }
    getExternalFilesDir(null)?.parentFile?.parentFile?.let { candidates += it }
    File("/storage").listFiles()?.forEach { vol ->
        if (vol.isDirectory && vol.name != "self" && vol.name != "emulated") {
            candidates += vol
        }
    }

    val preferred = candidates.filter { it.exists() && it.isDirectory }
        .distinctBy { file ->
            runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
        }
    if (preferred.isNotEmpty()) return preferred

    return listOf(
        File("/storage/emulated/0"),
        File("/sdcard"),
        getExternalFilesDir(null)
    ).filterNotNull()
}

fun Context.listStorageEntries(dir: File): List<StorageEntry> {
    val byName = linkedMapOf<String, StorageEntry>()

    runCatching { dir.listFiles() }.getOrNull()?.forEach { child ->
        val name = child.name
        if (name == "." || name == "..") return@forEach
        byName[name] = StorageEntry(
            name = name,
            isDirectory = child.isDirectory,
            file = child,
            contentUri = null,
            sizeBytes = if (child.isFile) child.length().coerceAtLeast(0L) else 0L
        )
    }

    queryMediaStoreChildren(dir).forEach { entry ->
        val existing = byName[entry.name]
        when {
            existing == null -> byName[entry.name] = entry
            !existing.isDirectory && existing.contentUri == null && entry.contentUri != null ->
                byName[entry.name] = existing.copy(
                    contentUri = entry.contentUri,
                    sizeBytes = entry.sizeBytes.takeIf { it > 0 } ?: existing.sizeBytes
                )
            else -> Unit
        }
    }

    return byName.values.sortedWith(
        compareBy<StorageEntry> { !it.isDirectory }.thenBy { it.name.lowercase() }
    )
}

private fun Context.queryMediaStoreChildren(dir: File): List<StorageEntry> {
    val abs = runCatching { dir.canonicalPath }.getOrElse { dir.absolutePath }.trimEnd('/')
    if (abs.isBlank()) return emptyList()

    val results = mutableListOf<StorageEntry>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Files.getContentUri("external")
    }

    val projection = mutableListOf(
        MediaStore.Files.FileColumns._ID,
        MediaStore.Files.FileColumns.DISPLAY_NAME,
        MediaStore.Files.FileColumns.SIZE
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        projection += MediaStore.Files.FileColumns.RELATIVE_PATH
    }
    @Suppress("DEPRECATION")
    projection += MediaStore.Files.FileColumns.DATA

    val primaryRoot = runCatching {
        Environment.getExternalStorageDirectory().canonicalPath
    }.getOrElse { "/storage/emulated/0" }.trimEnd('/')

    val relativeParent = when {
        abs == primaryRoot || abs == "/sdcard" || abs == "/storage/emulated/0" -> ""
        abs.startsWith("$primaryRoot/") -> abs.removePrefix("$primaryRoot/").trim('/') + "/"
        abs.startsWith("/sdcard/") -> abs.removePrefix("/sdcard/").trim('/') + "/"
        abs.startsWith("/storage/emulated/0/") ->
            abs.removePrefix("/storage/emulated/0/").trim('/') + "/"
        else -> null
    }

    try {
        contentResolver.query(
            collection,
            projection.toTypedArray(),
            null,
            null,
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
            @Suppress("DEPRECATION")
            val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
            val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
            } else -1

            while (cursor.moveToNext()) {
                val name = cursor.getString(nameCol) ?: continue
                if (name.isBlank() || name == "." || name == "..") continue

                val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                val relPath = if (relCol >= 0) cursor.getString(relCol) else null

                val isDirectChild = when {
                    dataPath != null -> {
                        val parent = File(dataPath).parent?.trimEnd('/')
                        parent == abs ||
                            parent == abs.replace("/storage/emulated/0", "/sdcard") ||
                            parent == abs.replace("/sdcard", "/storage/emulated/0")
                    }
                    relativeParent != null && relPath != null -> {
                        relPath == relativeParent ||
                            (relativeParent == "" && relPath.isNotEmpty() &&
                                !relPath.trimEnd('/').contains('/'))
                    }
                    else -> false
                }
                if (!isDirectChild) continue

                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(collection, id)
                val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                val fileGuess = dataPath?.let { File(it) }

                results += StorageEntry(
                    name = name,
                    isDirectory = fileGuess?.isDirectory == true,
                    file = fileGuess?.takeIf { it.exists() },
                    contentUri = if (fileGuess?.isDirectory == true) null else uri,
                    sizeBytes = size
                )
            }
        }
    } catch (_: SecurityException) {
    } catch (_: Exception) {
    }

    return results.filter { !it.isDirectory }
}

fun File.isUnderPrimarySharedStorage(): Boolean {
    val p = runCatching { canonicalPath }.getOrElse { absolutePath }
    return p.startsWith("/storage/emulated/0") ||
        p.startsWith("/sdcard") ||
        p.startsWith("/storage/sdcard0")
}
