
package com.quickgit.gitcore

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlin.coroutines.coroutineContext

/**
 * Cancels the previous [Job] and starts a new one. Used so rapid refresh /
 * navigation does not stack concurrent JGit status/diff work.
 */
fun CoroutineScope.switchJob(previous: Job?, block: suspend CoroutineScope.() -> Unit): Job {
    previous?.cancel()
    return launch(block = block)
}

/** Cooperative cancellation checkpoints for long loops (diff lines, history map). */
suspend fun checkGitCancelled() {
    coroutineContext.ensureActive()
}

suspend fun yieldGitWork(every: Int, index: Int) {
    if (index > 0 && index % every == 0) {
        yield()
        coroutineContext.ensureActive()
    }
}

fun Job?.isRunning(): Boolean = this?.isActive == true
