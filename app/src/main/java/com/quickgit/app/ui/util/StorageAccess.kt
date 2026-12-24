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

fun Context.hasBroadStorageReadAccess(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        if (Environment.isExternalStorageManager()) return true
    }
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
    // API 33+ without MANAGE_EXTERNAL_STORAGE: only media is granted via READ_MEDIA_*.
    // General files still need all-files access or SAF; treat as no broad access.
    return false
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
 * Candidate roots for the in-app browser. Skips unreadable / missing paths.
 * Order: emulated primary, legacy /sdcard, external files dirs, common mounts.
 */
fun Context.localStorageRoots(): List<File> {
    val candidates = linkedSetOf<File>()
    runCatching { Environment.getExternalStorageDirectory() }.getOrNull()?.let { candidates += it }
    candidates += File("/sdcard")
    candidates += File("/storage/emulated/0")
    candidates += File("/storage/sdcard0")
    getExternalFilesDir(null)?.parentFile?.parentFile?.let { candidates += it } // …/Android
    getExternalFilesDir(null)?.let { candidates += it }
    // Other volumes under /storage (USB, secondary sdcard)
    File("/storage").listFiles()?.forEach { vol ->
        if (vol.isDirectory && vol.canRead() && vol.name != "self" && vol.name != "emulated") {
            candidates += vol
        }
    }
    return candidates.filter { it.exists() && it.isDirectory && it.canRead() }
        .distinctBy { file ->
            // Result.getOrElse { it -> ... } binds it to the Throwable, not the File.
            runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
        }
}
