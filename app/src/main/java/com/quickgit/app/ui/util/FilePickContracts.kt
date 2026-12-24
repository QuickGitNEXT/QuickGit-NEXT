package com.quickgit.app.ui.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import com.quickgit.app.ui.security.isChromebookDevice

/**
 * File / folder pickers that work on phones *and* desktop-class Android
 * (Lineage OS x86_64, Android-x86, ChromeOS / Googlebook ARC).
 *
 * [ActivityResultContracts.OpenMultipleDocuments] uses [Intent.ACTION_OPEN_DOCUMENT],
 * which depends on DocumentsUI storage providers. On many x86 / Lineage desktop images
 * those providers list nothing (empty "Files" / DocumentsUI). [Intent.ACTION_GET_CONTENT]
 * is what most third-party and AOSP file managers actually implement, so imports work.
 *
 * Folder import still needs [Intent.ACTION_OPEN_DOCUMENT_TREE]; we only add flags that
 * help desktop builds surface local volumes when the provider exists.
 */

/** True for PC-style Android (x86 images, ARC, FEATURE_PC). */
fun Context.isDesktopClassAndroid(): Boolean {
    val pm = packageManager
    return isChromebookDevice() ||
        pm.hasSystemFeature(PackageManager.FEATURE_PC) ||
        Build.SUPPORTED_ABIS.any { it.contains("x86", ignoreCase = true) }
}

/**
 * Multi-file picker. Desktop-class hosts use GET_CONTENT; others use OPEN_DOCUMENT
 * (better for persistable grants on stock phone DocumentsUI).
 */
class OpenMultipleFilesCompat : ActivityResultContract<Array<String>, List<Uri>>() {
    override fun createIntent(context: Context, input: Array<String>): Intent {
        val mimeTypes = input.ifEmpty { arrayOf("*/*") }
        val primaryType = if (mimeTypes.size == 1) mimeTypes[0] else "*/*"
        val preferGetContent = context.isDesktopClassAndroid()

        val intent = if (preferGetContent) {
            Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = primaryType
                putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                // Prefer local volumes when the picker supports it (AOSP DocumentsUI).
                putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            }
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = primaryType
                putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            }
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // Always offer a chooser so Lineage users can pick a working file manager
        // when the default DocumentsUI is empty.
        return Intent.createChooser(intent, "Select files")
    }

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
        val clip = intent.clipData
        if (clip != null && clip.itemCount > 0) {
            return buildList {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let { add(it) }
                }
            }
        }
        return listOfNotNull(intent.data)
    }
}

/**
 * Folder tree picker with desktop-friendly extras.
 * Falls back to the stock [ActivityResultContracts.OpenDocumentTree] behaviour.
 */
class OpenDocumentTreeCompat : ActivityResultContract<Uri?, Uri?>() {
    override fun createIntent(context: Context, input: Uri?): Intent {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Hint DocumentsUI at primary storage when a starting URI is given.
                val start = input ?: runCatching {
                    DocumentsContract.buildRootUri(
                        "com.android.externalstorage.documents",
                        "primary"
                    )
                }.getOrNull()
                if (start != null) {
                    putExtra(DocumentsContract.EXTRA_INITIAL_URI, start)
                }
            }
        }
        return Intent.createChooser(intent, "Select folder")
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        if (resultCode != Activity.RESULT_OK) return null
        return intent?.data
    }
}
