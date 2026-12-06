
package com.quickgit.gitcore

import java.util.concurrent.ConcurrentHashMap

/**
 * Short-lived status cache shared by Android and desktop RepoManagers.
 * Avoids repeated expensive `git.status()` when the UI refreshes rapidly
 * (tab switches, recomposition, multi-pane layouts).
 */
class StatusSnapshotCache<T>(
    private val ttlMs: Long = STATUS_CACHE_TTL_MS
) {
    private data class Entry<T>(
        val fingerprint: RepoFingerprint,
        val value: T,
        val storedAtMs: Long
    )

    private val map = ConcurrentHashMap<String, Entry<T>>()

    fun get(fingerprint: RepoFingerprint, nowMs: Long = System.currentTimeMillis()): T? {
        val e = map[fingerprint.repoPath] ?: return null
        if (e.fingerprint != fingerprint) return null
        if (nowMs - e.storedAtMs > ttlMs) return null
        return e.value
    }

    fun put(fingerprint: RepoFingerprint, value: T, nowMs: Long = System.currentTimeMillis()) {
        map[fingerprint.repoPath] = Entry(fingerprint, value, nowMs)
    }

    fun invalidate(repoPath: String) {
        map.remove(repoPath)
    }

    fun clear() = map.clear()
}
