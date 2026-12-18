package com.quickgit.desktop.data.github

typealias GitHubApi = com.quickgit.shared.github.GitHubApi

// Nested types are not visible through a typealias — re-export them.
typealias OwnerRepo = com.quickgit.shared.github.GitHubApi.OwnerRepo
typealias GitHubUser = com.quickgit.shared.github.GitHubApi.GitHubUser
typealias GitHubUserSummary = com.quickgit.shared.github.GitHubApi.GitHubUserSummary
typealias RemoteEntry = com.quickgit.shared.github.GitHubApi.RemoteEntry
typealias RemoteCommit = com.quickgit.shared.github.GitHubApi.RemoteCommit
typealias HttpStatusException = com.quickgit.shared.github.GitHubApi.HttpStatusException
