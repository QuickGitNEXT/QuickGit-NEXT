package com.quickgit.app.ui.components

import android.os.Build
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quickgit.app.ui.theme.GitGreen
import com.quickgit.chrome.NextFloatingNavBar
import com.quickgit.chrome.NextNavItem

enum class RepoDetailBottomTab {
    Files, Branches, PullRequests, Actions, Releases
}

/**
 * Repo-section floating bar for Material mode (Android large phones / tablets).
 * Visual chrome is the shared [NextFloatingNavBar] used on desktop NEXT as well.
 */
@Composable
fun RepoDetailBottomBar(
    selected: RepoDetailBottomTab?,
    onFiles: () -> Unit,
    onBranches: () -> Unit,
    onPullRequests: () -> Unit,
    onActions: () -> Unit,
    onReleases: () -> Unit,
    prLabel: String = "PRs",
    actionsLabel: String = "Actions",
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NextNavItem(
            icon = Icons.Default.FolderOpen,
            label = "Files",
            selected = selected == RepoDetailBottomTab.Files,
            onClick = onFiles
        ),
        NextNavItem(
            icon = Icons.Default.AccountTree,
            label = "Branches",
            selected = selected == RepoDetailBottomTab.Branches,
            onClick = onBranches
        ),
        NextNavItem(
            icon = Icons.Default.CallMerge,
            label = prLabel,
            selected = selected == RepoDetailBottomTab.PullRequests,
            onClick = onPullRequests
        ),
        NextNavItem(
            icon = Icons.Default.PlayCircle,
            label = actionsLabel,
            selected = selected == RepoDetailBottomTab.Actions,
            onClick = onActions
        ),
        NextNavItem(
            icon = Icons.Default.NewReleases,
            label = "Releases",
            selected = selected == RepoDetailBottomTab.Releases,
            onClick = onReleases
        ),
    )
    NextFloatingNavBar(
        items = items,
        accent = GitGreen,
        modifier = modifier,
        useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        insets = WindowInsets.navigationBars.asPaddingValues()
    )
}
