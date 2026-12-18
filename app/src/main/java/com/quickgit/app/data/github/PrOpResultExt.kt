package com.quickgit.app.data.github

import com.quickgit.shared.models.PrOpResult
import com.quickgit.shared.models.toPrOpResult as sharedToPrOpResult

fun <T> Result<T>.toPrOpResult(host: String = "github.com"): PrOpResult =
    this.sharedToPrOpResult(host)
