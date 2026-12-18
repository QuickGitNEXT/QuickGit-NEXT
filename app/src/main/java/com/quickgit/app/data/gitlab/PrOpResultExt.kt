package com.quickgit.app.data.gitlab

import com.quickgit.shared.models.PrOpResult
import com.quickgit.shared.models.toPrOpResult as sharedToPrOpResult

fun <T> Result<T>.toPrOpResult(host: String = "gitlab.com"): PrOpResult =
    this.sharedToPrOpResult(host)
