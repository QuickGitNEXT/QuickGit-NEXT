package com.quickgit.app.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quickgit.app.data.GitProgressNotifier
import com.quickgit.app.data.RepoManager
import com.quickgit.app.data.models.GitOpResult
import com.quickgit.app.data.models.RepoStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RepoDetailUiState(
    val status: RepoStatus? = null,
    val branch: String = "",
    /** True while a git operation (stage, commit, push, pull, discard...) is running — used to disable buttons. */
    val busy: Boolean = false,
    val busyLabel: String = "",
    /** True only while a pull-to-refresh (or the initial load) is in flight — drives the refresh indicator. */
    val refreshing: Boolean = false,
    val commitMessage: String = "",
    /** Suggested GitHub-style message from staged/unstaged changes. */
    val suggestedCommitMessage: String = "",
    val lastResult: GitOpResult? = null,
    val statusMessage: String? = null,
    /** Full multi-line status text shown on a dedicated status sheet (not a snackbar). */
    val statusDetail: String? = null,
    val authorName: String = "",
    val authorEmail: String = "",
    /** Append Signed-off-by trailer on commit (git commit -s). */
    val signOff: Boolean = false,
    /**
     * Extra commit contributors as `Name <email>` (or bare email) strings.
     * Appended as Co-authored-by trailers on commit.
     */
    val coAuthors: List<String> = emptyList(),
    /** Persisted co-authors available in the dropdown. */
    val savedContributors: List<String> = emptyList(),
    /** Amend the previous commit (git commit --amend). */
    val amend: Boolean = false,
    val remoteUrl: String? = null,
    /** True when origin is GitLab (gitlab.com or self-hosted) — use MR/CI/Issues labels. */
    val isGitLabRemote: Boolean = false,
    /** True when origin is a Gerrit host — show "Push for review" in the push menu. */
    val isGerritRemote: Boolean = false,
    val remotes: Map<String, String> = emptyMap(),
    val pushRemote: String = "origin",
    val pushLocalBranch: String = "",
    val pushRemoteBranch: String = ""
)

class RepoDetailViewModel(
    private val repoManager: RepoManager,
    private val app: Application
) : ViewModel() {
    private var statusJob: Job? = null
    private val _state = MutableStateFlow(RepoDetailUiState())
    val state: StateFlow<RepoDetailUiState> = _state.asStateFlow()

    private lateinit var repoPath: String
    private val notifier = GitProgressNotifier(app)

    fun init(repoPath: String) {
        this.repoPath = repoPath
        val draft = loadCommitDraft(repoPath)
        _state.value = _state.value.copy(
            authorName = repoManager.getCommitAuthorName(),
            authorEmail = repoManager.getCommitAuthorEmail(),
            signOff = repoManager.isSignOffEnabled(),
            commitMessage = draft,
            savedContributors = repoManager.getSavedContributors()
        )
        loadStatus(showRefreshing = true)
    }

    private fun draftPrefs() =
        app.getSharedPreferences("quickgitnext_commit_drafts", android.content.Context.MODE_PRIVATE)

    private fun draftKey(path: String) = "draft:" + path.hashCode()

    private fun loadCommitDraft(path: String): String =
        draftPrefs().getString(draftKey(path), "") ?: ""

    private fun saveCommitDraft(path: String, message: String) {
        draftPrefs().edit().putString(draftKey(path), message).apply()
    }

    private fun clearCommitDraft(path: String) {
        draftPrefs().edit().remove(draftKey(path)).apply()
    }

    /** Pull-to-refresh entry point — reloads status and shows the refresh indicator while doing so. */
    fun refresh() = loadStatus(showRefreshing = true)

    private fun loadStatus(showRefreshing: Boolean, forceRefresh: Boolean = showRefreshing) {
        statusJob?.cancel()
        statusJob = viewModelScope.launch {
            if (showRefreshing) _state.value = _state.value.copy(refreshing = true)
            // One IO pass: status + open repo once for branch/remotes + message from status
            // (previously 4 sequential repo opens / 2× git.status — main source of Changes lag).
            // forceRefresh bypasses status cache after mutations / pull-to-refresh.
            val snapshot = withContext(Dispatchers.IO) {
                val status = repoManager.getStatus(repoPath, forceRefresh = forceRefresh)
                val (branch, remoteUrl, remotes) = try {
                    repoManager.openGit(repoPath).use { git ->
                        val b = git.repository.branch
                        val url = git.repository.config.getString("remote", "origin", "url")
                        val cfg = git.repository.config
                        val rem = cfg.getSubsections("remote").associateWith { name ->
                            cfg.getString("remote", name, "url") ?: ""
                        }.filterValues { it.isNotBlank() }
                        Triple(b, url, rem)
                    }
                } catch (_: Exception) {
                    Triple(null, null, emptyMap())
                }
                val suggestion = repoManager.suggestCommitMessageFromStatus(status)
                Snapshot(status, branch, remoteUrl, remotes, suggestion)
            }
            val branchName = snapshot.branch ?: ""
            val remoteUrl = snapshot.remoteUrl
            val remotes = snapshot.remotes
            _state.value = _state.value.copy(
                status = snapshot.status,
                branch = branchName,
                remoteUrl = remoteUrl,
                isGitLabRemote = isGitLabRemoteUrl(remoteUrl),
                isGerritRemote = repoManager.isGerritRemoteUrl(remoteUrl),
                remotes = remotes,
                suggestedCommitMessage = snapshot.suggestion,
                pushLocalBranch = _state.value.pushLocalBranch.ifBlank { branchName },
                pushRemoteBranch = _state.value.pushRemoteBranch.ifBlank { branchName },
                pushRemote = _state.value.pushRemote.ifBlank {
                    if (remotes.containsKey("origin")) "origin" else remotes.keys.firstOrNull() ?: "origin"
                },
                refreshing = if (showRefreshing) false else _state.value.refreshing
            )
        }
    }

    private data class Snapshot(
        val status: RepoStatus,
        val branch: String?,
        val remoteUrl: String?,
        val remotes: Map<String, String>,
        val suggestion: String
    )

    fun toggleStage(filePath: String, currentlyStaged: Boolean) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) {
                if (currentlyStaged) repoManager.unstage(repoPath, listOf(filePath))
                else repoManager.stage(repoPath, listOf(filePath))
            }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            if (result is com.quickgit.shared.models.GitOpResult.Success) loadStatus(showRefreshing = false, forceRefresh = true)
        }
    }

    /** Stage multiple paths in one JGit call, then refresh status (tablet / desktop Changes tab). */
    fun stagePaths(paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.stage(repoPath, paths) }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            if (result is com.quickgit.shared.models.GitOpResult.Success) loadStatus(showRefreshing = false, forceRefresh = true)
        }
    }

    /** Unstage multiple paths in one JGit call, then refresh status. */
    fun unstagePaths(paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.unstage(repoPath, paths) }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            if (result is com.quickgit.shared.models.GitOpResult.Success) loadStatus(showRefreshing = false, forceRefresh = true)
        }
    }

    fun stageAll() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.stageAll(repoPath) }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            if (result is com.quickgit.shared.models.GitOpResult.Success) loadStatus(showRefreshing = false, forceRefresh = true)
        }
    }

    fun unstageAll() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.unstageAll(repoPath) }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            if (result is com.quickgit.shared.models.GitOpResult.Success) loadStatus(showRefreshing = false, forceRefresh = true)
        }
    }

    fun discard(filePath: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) {
                repoManager.discardChanges(repoPath, listOf(filePath))
            }
            // Optimistically drop the path from the in-memory status; full rescan only on stage/push.
            if (result is com.quickgit.shared.models.GitOpResult.Success) {
                val st = _state.value.status
                if (st != null) {
                    _state.value = _state.value.copy(
                        busy = false, busyLabel = "",
                        lastResult = result,
                        status = st.copy(
                            unstaged = st.unstaged.filterNot { it.path == filePath },
                            untracked = st.untracked.filterNot { it.path == filePath }
                        )
                    )
                } else {
                    _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
                }
            } else {
                _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            }
        }
    }

    /** "Revert all" — discards every unstaged/untracked change in one go. */
    fun discardAll() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.discardAll(repoPath) }
            if (result is com.quickgit.shared.models.GitOpResult.Success) {
                val st = _state.value.status
                _state.value = _state.value.copy(
                    busy = false, busyLabel = "",
                    lastResult = result,
                    status = st?.copy(unstaged = emptyList(), untracked = emptyList())
                )
            } else {
                _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            }
        }
    }

    fun setCommitMessage(msg: String) {
        _state.value = _state.value.copy(commitMessage = msg)
        if (::repoPath.isInitialized) saveCommitDraft(repoPath, msg)
    }

    fun applySuggestedCommitMessage() {
        val s = _state.value.suggestedCommitMessage
        if (s.isNotBlank()) setCommitMessage(s)
    }

    fun setAmend(enabled: Boolean) {
        _state.value = _state.value.copy(amend = enabled)
    }

    fun setPushTarget(remote: String, localBranch: String, remoteBranch: String) {
        _state.value = _state.value.copy(
            pushRemote = remote,
            pushLocalBranch = localBranch,
            pushRemoteBranch = remoteBranch
        )
    }

    fun addRemote(name: String, url: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.addOrSetRemote(repoPath, name, url) }
            val remotes = if (result is com.quickgit.shared.models.GitOpResult.Success) {
                withContext(Dispatchers.IO) { repoManager.listRemotes(repoPath) }
            } else _state.value.remotes
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result, remotes = remotes)
        }
    }

    fun removeRemote(name: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.removeRemote(repoPath, name) }
            val remotes = if (result is com.quickgit.shared.models.GitOpResult.Success) {
                withContext(Dispatchers.IO) { repoManager.listRemotes(repoPath) }
            } else _state.value.remotes
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result, remotes = remotes)
        }
    }

    fun setSignOff(enabled: Boolean) {
        repoManager.setSignOffEnabled(enabled)
        _state.value = _state.value.copy(signOff = enabled)
    }

    fun addCoAuthor(name: String, email: String, save: Boolean = true) {
        val n = name.trim()
        val e = email.trim()
        if (e.isEmpty()) return
        val entry = if (n.isEmpty()) e else "$n <$e>"
        addCoAuthorEntry(entry, save = save)
    }

    fun addCoAuthorEntry(entry: String, save: Boolean = false) {
        val e = entry.trim()
        if (e.isEmpty()) return
        val current = _state.value.coAuthors
        if (!current.any { it.equals(e, ignoreCase = true) }) {
            _state.value = _state.value.copy(coAuthors = current + e)
        }
        if (save) {
            repoManager.saveContributor(e)
            _state.value = _state.value.copy(savedContributors = repoManager.getSavedContributors())
        }
    }

    fun removeCoAuthor(entry: String) {
        _state.value = _state.value.copy(coAuthors = _state.value.coAuthors.filterNot { it == entry })
    }

    fun removeSavedContributor(entry: String) {
        repoManager.removeSavedContributor(entry)
        _state.value = _state.value.copy(savedContributors = repoManager.getSavedContributors())
    }

    fun commit() {
        val msg = _state.value.commitMessage
        if (msg.isBlank()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) {
                repoManager.commit(
                    repoPath,
                    msg,
                    _state.value.authorName,
                    _state.value.authorEmail,
                    signOff = _state.value.signOff,
                    amend = _state.value.amend,
                    coAuthors = _state.value.coAuthors
                )
            }
            if (result is com.quickgit.shared.models.GitOpResult.Success) {
                clearCommitDraft(repoPath)
                _state.value = _state.value.copy(
                    busy = false, busyLabel = "",
                    lastResult = result,
                    commitMessage = "",
                    amend = false,
                    coAuthors = emptyList()
                )
                // Commit clears the index; refresh so staged list empties without waiting for a later stage/push.
                loadStatus(showRefreshing = false, forceRefresh = true)
            } else {
                _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            }
        }
    }

    fun push(force: Boolean = false, forceWithLease: Boolean = false) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, busyLabel = "Pushing…")
            notifier.start(GitProgressNotifier.Kind.PUSH, "Pushing…", "Starting…")
            val remote = _state.value.pushRemote.ifBlank { "origin" }
            val lb = _state.value.pushLocalBranch.ifBlank { null }
            val rb = _state.value.pushRemoteBranch.ifBlank { null }
            val result = withContext(Dispatchers.IO) {
                repoManager.push(
                    repoPath,
                    force = force,
                    forceWithLease = forceWithLease,
                    remote = remote,
                    localBranch = lb,
                    remoteBranch = rb
                ) { progress ->
                    val percent = parsePercent(progress)
                    notifier.update(GitProgressNotifier.Kind.PUSH, progress, percent)
                }
            }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            when (result) {
                is com.quickgit.shared.models.GitOpResult.Success -> {
                    notifier.finish(GitProgressNotifier.Kind.PUSH, "Push finished")
                    loadStatus(showRefreshing = false, forceRefresh = true)
                }
                else -> notifier.cancel(GitProgressNotifier.Kind.PUSH)
            }
        }
    }

    /** Gerrit only: push current branch to refs/for/<target> for code review. */
    fun pushForReview() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, busyLabel = "Pushing for review…")
            notifier.start(GitProgressNotifier.Kind.PUSH, "Pushing for review…", "Starting…")
            val remote = _state.value.pushRemote.ifBlank { "origin" }
            val lb = _state.value.pushLocalBranch.ifBlank { null }
            val tb = _state.value.pushRemoteBranch.ifBlank { null }
            val result = withContext(Dispatchers.IO) {
                repoManager.pushForReview(
                    repoPath,
                    remote = remote,
                    localBranch = lb,
                    targetBranch = tb
                ) { progress ->
                    val percent = parsePercent(progress)
                    notifier.update(GitProgressNotifier.Kind.PUSH, progress, percent)
                }
            }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            when (result) {
                is com.quickgit.shared.models.GitOpResult.Success -> {
                    notifier.finish(GitProgressNotifier.Kind.PUSH, "Push for review finished")
                    loadStatus(showRefreshing = false, forceRefresh = true)
                }
                else -> notifier.cancel(GitProgressNotifier.Kind.PUSH)
            }
        }
    }

    /** Rebase onto upstream then push (`git pull --rebase` + `git push`). */
    fun pushRebase() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            notifier.start(GitProgressNotifier.Kind.PUSH, "Push with rebase…", "Starting…")
            val remote = _state.value.pushRemote.ifBlank { "origin" }
            val lb = _state.value.pushLocalBranch.ifBlank { null }
            val rb = _state.value.pushRemoteBranch.ifBlank { null }
            val result = withContext(Dispatchers.IO) {
                repoManager.pushRebase(
                    repoPath,
                    remote = remote,
                    localBranch = lb,
                    remoteBranch = rb
                ) { progress ->
                    val percent = parsePercent(progress)
                    notifier.update(GitProgressNotifier.Kind.PUSH, progress, percent)
                }
            }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            when (result) {
                is com.quickgit.shared.models.GitOpResult.Success, is com.quickgit.shared.models.GitOpResult.UpToDate -> {
                    notifier.finish(GitProgressNotifier.Kind.PUSH, "Push with rebase finished")
                    loadStatus(showRefreshing = false, forceRefresh = true)
                }
                else -> notifier.cancel(GitProgressNotifier.Kind.PUSH)
            }
        }
    }

    fun pull() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, busyLabel = "Pulling…")
            notifier.start(GitProgressNotifier.Kind.PULL, "Pulling…", "Starting…")
            val result = withContext(Dispatchers.IO) {
                repoManager.pull(repoPath) { progress ->
                    val percent = parsePercent(progress)
                    notifier.update(GitProgressNotifier.Kind.PULL, progress, percent)
                }
            }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            when (result) {
                is com.quickgit.shared.models.GitOpResult.Success, is com.quickgit.shared.models.GitOpResult.UpToDate ->
                    notifier.finish(GitProgressNotifier.Kind.PULL, "Pull finished")
                else -> notifier.cancel(GitProgressNotifier.Kind.PULL)
            }
            // No full status rescan — reserved for stage/push (and commit).
        }
    }

    /** Pull with rebase (`git pull --rebase`). */
    fun pullRebase() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            notifier.start(GitProgressNotifier.Kind.PULL, "Pulling with rebase…", "Starting…")
            val result = withContext(Dispatchers.IO) {
                repoManager.pullRebase(repoPath) { progress ->
                    val percent = parsePercent(progress)
                    notifier.update(GitProgressNotifier.Kind.PULL, progress, percent)
                }
            }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            when (result) {
                is com.quickgit.shared.models.GitOpResult.Success, is com.quickgit.shared.models.GitOpResult.UpToDate ->
                    notifier.finish(GitProgressNotifier.Kind.PULL, "Pull --rebase finished")
                else -> notifier.cancel(GitProgressNotifier.Kind.PULL)
            }
        }
    }

    /** Git pull then LFS pull (when supported). */
    fun pullWithLfs() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            notifier.start(GitProgressNotifier.Kind.PULL, "Pulling…", "Starting…")
            val pullResult = withContext(Dispatchers.IO) {
                repoManager.pull(repoPath) { progress ->
                    notifier.update(GitProgressNotifier.Kind.PULL, progress, parsePercent(progress))
                }
            }
            if (pullResult is com.quickgit.shared.models.GitOpResult.Error || pullResult is com.quickgit.shared.models.GitOpResult.AuthRequired || pullResult is com.quickgit.shared.models.GitOpResult.Conflict) {
                _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = pullResult)
                notifier.cancel(GitProgressNotifier.Kind.PULL)
                return@launch
            }
            notifier.update(GitProgressNotifier.Kind.PULL, "Fetching LFS…")
            val lfsResult = withContext(Dispatchers.IO) { repoManager.fetchLfs(repoPath) }
            _state.value = _state.value.copy(
                busy = false, busyLabel = "",
                lastResult = lfsResult,
                statusMessage = when {
                    lfsResult is com.quickgit.shared.models.GitOpResult.Success -> "Pull done · LFS pulled"
                    lfsResult is com.quickgit.shared.models.GitOpResult.Error -> "Pull done · LFS: ${lfsResult.message}"
                    else -> null
                }
            )
            if (lfsResult is com.quickgit.shared.models.GitOpResult.Error) notifier.cancel(GitProgressNotifier.Kind.PULL)
            else notifier.finish(GitProgressNotifier.Kind.PULL, "Pull finished")
        }
    }

    /** Git push then LFS push (LFS upload already runs inside push; this also covers LFS-only leftovers). */
    fun pushWithLfs(force: Boolean = false, forceWithLease: Boolean = false) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            notifier.start(GitProgressNotifier.Kind.PUSH, "Pushing…", "Starting…")
            val pushResult = withContext(Dispatchers.IO) {
                repoManager.push(repoPath, force = force, forceWithLease = forceWithLease) { progress ->
                    notifier.update(GitProgressNotifier.Kind.PUSH, progress, parsePercent(progress))
                }
            }
            if (pushResult is com.quickgit.shared.models.GitOpResult.Error || pushResult is com.quickgit.shared.models.GitOpResult.AuthRequired) {
                _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = pushResult)
                notifier.cancel(GitProgressNotifier.Kind.PUSH)
                return@launch
            }
            notifier.update(GitProgressNotifier.Kind.PUSH, "Uploading LFS…")
            val lfsResult = withContext(Dispatchers.IO) { repoManager.pushLfs(repoPath) }
            _state.value = _state.value.copy(
                busy = false, busyLabel = "",
                lastResult = if (lfsResult is com.quickgit.shared.models.GitOpResult.Error) lfsResult else pushResult,
                statusMessage = when {
                    lfsResult is com.quickgit.shared.models.GitOpResult.Success -> "Push done · LFS pushed"
                    lfsResult is com.quickgit.shared.models.GitOpResult.Error -> "Push done · LFS: ${lfsResult.message}"
                    else -> null
                }
            )
            if (lfsResult is com.quickgit.shared.models.GitOpResult.Error) notifier.cancel(GitProgressNotifier.Kind.PUSH)
            else notifier.finish(GitProgressNotifier.Kind.PUSH, "Push finished")
            if (pushResult is com.quickgit.shared.models.GitOpResult.Success) loadStatus(showRefreshing = false, forceRefresh = true)
        }
    }

    fun gitStatus() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val msg = withContext(Dispatchers.IO) {
                try {
                    repoManager.gitStatusSummary(repoPath)
                } catch (e: Exception) {
                    e.message ?: "Status failed"
                }
            }
            _state.value = _state.value.copy(busy = false, busyLabel = "", statusDetail = msg, lastResult = null)
        }
    }

    /** Combined git + LFS status text. */
    fun fullStatus() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val msg = withContext(Dispatchers.IO) {
                try {
                    repoManager.gitStatusSummary(repoPath)
                } catch (e: Exception) {
                    e.message ?: "Status failed"
                }
            }
            _state.value = _state.value.copy(busy = false, busyLabel = "", statusDetail = msg, lastResult = null)
        }
    }

    fun fetchLfs() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.fetchLfs(repoPath) }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
        }
    }

    fun pushLfs() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.pushLfs(repoPath) }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
            if (result is com.quickgit.shared.models.GitOpResult.Success) loadStatus(showRefreshing = false, forceRefresh = true)
        }
    }

    fun lfsInstall() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.lfsInstall(repoPath) }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
        }
    }

    fun lfsTrack(pattern: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.lfsTrack(repoPath, pattern) }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
        }
    }

    fun lfsUntrack(pattern: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { repoManager.lfsUntrack(repoPath, pattern) }
            _state.value = _state.value.copy(busy = false, busyLabel = "", lastResult = result)
        }
    }

    fun lfsStatus() {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            val (st, result) = withContext(Dispatchers.IO) { repoManager.lfsStatus(repoPath) }
            val msg = st?.message
            _state.value = _state.value.copy(
                busy = false, busyLabel = "",
                lastResult = if (msg != null && result is com.quickgit.shared.models.GitOpResult.Success) {
                    // Surface summary via Success path — UI shows lastResult
                    result
                } else result,
                statusMessage = msg
            )
        }
    }

    fun consumeResult() { _state.value = _state.value.copy(lastResult = null, statusMessage = null, statusDetail = null) }

    fun dismissStatusDetail() { _state.value = _state.value.copy(statusDetail = null) }

    private fun isGitLabRemoteUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val u = url.lowercase()
        // gitlab.com and typical self-hosted hosts (gitlab.example.com)
        return u.contains("gitlab.com") || u.contains("gitlab.")
    }

    private fun parsePercent(text: String): Int? {
        val match = Regex("""(\d{1,3})\s*%""").find(text) ?: return null
        return match.groupValues[1].toIntOrNull()?.coerceIn(0, 100)
    }
}
