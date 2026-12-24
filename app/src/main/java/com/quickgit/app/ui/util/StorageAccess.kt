package com.quickgit.app.ui.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File

/**
 * Storage access helpers for desktop-class Android (Lineage x86, Android-x86, etc.)
 * where the system Files / DocumentsUI picker often shows an empty list even though
 * the filesystem is readable with the right permission.
 */

/** True if [dir] exists and [File.listFiles] returns a non-null array (may be empty). */
fun File.canListEntries(): Boolean {
    if (!exists() || !isDirectory) return false
    return runCatching { listFiles() != null }.getOrDefault(false)
}

/**
 * Whether the app can practically list shared storage.
 *
 * Prefer real filesystem probes over declared permissions alone: on many Lineage x86
 * images `File.listFiles()` works after a classic READ grant (or even without
 * MANAGE_EXTERNAL_STORAGE), while [Environment.isExternalStorageManager] stays false.
 * Treating that as “no access” broke browsing that previously worked.
 */
fun Context.hasBroadStorageReadAccess(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        if (Environment.isExternalStorageManager()) return true
    }
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            return true
        }
    }
    // Practical probe — works when the platform allows reading /sdcard without MANAGE.
    val probes = listOfNotNull(
        runCatching { Environment.getExternalStorageDirectory() }.getOrNull(),
        File("/sdcard"),
        File("/storage/emulated/0")
    )
    if (probes.any { it.canListEntries() }) return true
    return false
}

/** Runtime storage permissions to request (API ≤ 32). Empty on API 33+. */
fun storageRuntimePermissions(): Array<String> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return emptyArray()
    return buildList {
        add(Manifest.permission.READ_EXTERNAL_STORAGE)
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }.toTypedArray()
}

fun Context.needsStorageRuntimePermission(): Boolean {
    val perms = storageRuntimePermissions()
    if (perms.isEmpty()) return false
    return perms.any {
        ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
    }
}

/** Open the system screen to grant “All files access” (MANAGE_EXTERNAL_STORAGE). */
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

/**
 * Candidate roots for the in-app browser.
 * Prefer roots that can actually be listed; fall back to common paths so the UI
 * still opens and the user can grant access.
 */
fun Context.localStorageRoots(): List<File> {
    val candidates = linkedSetOf<File>()
    runCatching { Environment.getExternalStorageDirectory() }.getOrNull()?.let { candidates += it }
    candidates += File("/sdcard")
    candidates += File("/storage/emulated/0")
    candidates += File("/storage/sdcard0")
    // App external dirs are always readable — useful fallback when shared storage is locked.
    getExternalFilesDir(null)?.let { candidates += it }
    getExternalFilesDir(null)?.parentFile?.parentFile?.let { candidates += it }
    File("/storage").listFiles()?.forEach { vol ->
        if (vol.isDirectory && vol.name != "self" && vol.name != "emulated") {
            candidates += vol
        }
    }

    val readable = candidates.filter { it.exists() && it.isDirectory && it.canListEntries() }
        .distinctBy { file ->
            runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
        }
    if (readable.isNotEmpty()) return readable

    // Nothing listable yet — still return preferred paths so the dialog can show grant UI.
    return listOf(
        File("/sdcard"),
        File("/storage/emulated/0"),
        getExternalFilesDir(null)
    ).filterNotNull().filter { it.exists() || it.path == "/sdcard" }
}
