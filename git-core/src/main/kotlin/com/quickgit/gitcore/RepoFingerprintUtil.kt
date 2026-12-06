
package com.quickgit.gitcore

import java.io.File

/**
 * Best-effort fingerprint from `.git/index` mtime and HEAD contents.
 * Used only for cache keys — not a substitute for full status.
 */
fun File.repoFingerprint(): RepoFingerprint {
    val git = resolve(".git")
    val index = if (git.isFile) {
        // worktree gitfile — fall back to path only
        File(git.parentFile, "index")
    } else {
        File(git, "index")
    }
    val head = if (git.isDirectory) File(git, "HEAD") else File(git.parentFile, "HEAD")
    val indexMtime = if (index.isFile) index.lastModified() else 0L
    val headId = try {
        if (head.isFile) head.readText().trim().take(64) else ""
    } catch (_: Exception) {
        ""
    }
    return RepoFingerprint(
        repoPath = absolutePath,
        indexMtimeMs = indexMtime,
        headId = headId
    )
}
