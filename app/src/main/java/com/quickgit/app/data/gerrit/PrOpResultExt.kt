package com.quickgit.app.data.gerrit

import com.quickgit.shared.models.PrOpResult
import com.quickgit.shared.models.toPrOpResult as sharedToPrOpResult

fun <T> Result<T>.toPrOpResult(host: String = "gerrit"): PrOpResult =
    this.sharedToPrOpResult(host)
