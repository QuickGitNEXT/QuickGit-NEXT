package com.quickgit.shared.models

/**
 * Map a [Result] from a REST call into [PrOpResult] for account managers / UI.
 */
fun <T> Result<T>.toPrOpResult(host: String = "github.com"): PrOpResult {
    val e = exceptionOrNull() ?: return PrOpResult.Success
    val msg = e.message.orEmpty()
    // GitHubApi.HttpStatusException is nested; avoid hard dependency cycle — match by name/code text
    val is401 = "401" in msg || "Unauthorized" in msg ||
        (e.javaClass.simpleName == "HttpStatusException" && msg.contains("401"))
    if (is401) return PrOpResult.AuthRequired(host)
    return PrOpResult.Error(msg.ifBlank { e.toString() }, e)
}
