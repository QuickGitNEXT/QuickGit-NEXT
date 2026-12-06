
package com.quickgit.gitcore

/**
 * Shared git-domain helpers for Android + desktop (JVM).
 * Platform managers (JGit) map to these types / use the cache and budgets.
 */

/** Default page size for commit history lists. */
const val HISTORY_PAGE_SIZE: Int = 100

/** Soft cap on unified-diff text lines returned to the UI (prevents OOM on huge files). */
const val DIFF_MAX_LINES: Int = 4_000

/** Max characters of a single diff payload before truncating. */
const val DIFF_MAX_CHARS: Int = 512_000

/** Status cache TTL when index/HEAD fingerprint is unavailable. */
const val STATUS_CACHE_TTL_MS: Long = 2_500L

data class HistoryPageRequest(
    val maxCount: Int = HISTORY_PAGE_SIZE,
    val skip: Int = 0,
    val startRef: String? = null
)

/**
 * Fingerprint of on-disk git state used to validate cached status.
 * [indexMtimeMs] / [headId] change when the index or HEAD moves.
 */
data class RepoFingerprint(
    val repoPath: String,
    val indexMtimeMs: Long,
    val headId: String
)

/**
 * Truncate unified diff text for UI. Returns [text] and whether truncation occurred.
 */
fun limitDiffText(text: String, maxLines: Int = DIFF_MAX_LINES, maxChars: Int = DIFF_MAX_CHARS): Pair<String, Boolean> {
    if (text.length <= maxChars && text.count { it == '\n' } < maxLines) {
        return text to false
    }
    val lines = text.lineSequence().take(maxLines).toList()
    var body = lines.joinToString("\n")
    var truncated = lines.size >= maxLines || text.length > maxChars
    if (body.length > maxChars) {
        body = body.take(maxChars)
        truncated = true
    }
    if (truncated) {
        body += "\n\n… diff truncated for performance (open in external tool for full file)"
    }
    return body to truncated
}
