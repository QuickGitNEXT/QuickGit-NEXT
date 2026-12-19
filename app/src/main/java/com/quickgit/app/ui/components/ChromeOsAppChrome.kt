package com.quickgit.app.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.quickgit.chrome.ChromeContentWithWatermark
import com.quickgit.chrome.ChromeDestination
import com.quickgit.chrome.ChromePageHeaderController
import com.quickgit.chrome.ChromeRepoSectionController
import com.quickgit.chrome.ChromeSectionItem
import com.quickgit.chrome.ChromeTab
import com.quickgit.chrome.ChromebookShell
import com.quickgit.chrome.LocalChromePageHeader
import com.quickgit.chrome.LocalChromePhoneLayout
import com.quickgit.chrome.LocalChromeRepoSection
import com.quickgit.chrome.LocalChromeShellActive

/** @see ChromeTab */
typealias ChromeOsRepoTab = ChromeTab

/** @see ChromeDestination */
typealias ChromeOsDestItem = ChromeDestination

/** @see ChromeSectionItem */
typealias ChromeOsSectionItem = ChromeSectionItem

/** @see ChromeRepoSectionController */
typealias ChromeOsRepoSectionController = ChromeRepoSectionController

/** @see ChromePageHeaderController */
typealias ChromeOsPageHeaderController = ChromePageHeaderController

val LocalChromeOsRepoSection = LocalChromeRepoSection
val LocalChromeOsPageHeader = LocalChromePageHeader
val LocalChromeOsShellActive = LocalChromeShellActive

/** True when the shell runs in phone layout — use icon-only buttons instead of labels. */
val LocalChromeOsPhoneLayout = LocalChromePhoneLayout

/**
 * Android host for the shared [ChromebookShell]
 * (hardware Chromebook + tablet Chromebook mode).
 */
@Composable
fun ChromeOsAppChrome(
    destinations: List<ChromeOsDestItem>,
    repoTabs: List<ChromeOsRepoTab>,
    activeTabId: Long,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    modifier: Modifier = Modifier,
    compactForTablet: Boolean = false,
    phoneLayout: Boolean = false,
    onHome: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val section = LocalChromeOsRepoSection.current
    val sectionActive = section.active.value
    val sectionItems = if (sectionActive) section.items.value else emptyList()
    val sectionIndex = section.selectedIndex.intValue

    ChromebookShell(
        tabs = repoTabs,
        activeTabId = activeTabId,
        onSelectTab = onSelectTab,
        onCloseTab = onCloseTab,
        onNewTab = onNewTab,
        destinations = destinations,
        sectionItems = sectionItems,
        sectionIndex = sectionIndex,
        onSectionIndex = { section.selectedIndex.intValue = it },
        modifier = modifier,
        compactLayout = compactForTablet,
        phoneLayout = phoneLayout,
        onHome = onHome,
        watermark = { ChromeOsWatermark(compactForTablet = compactForTablet) },
        content = content
    )
}

/** Soft brand watermark for Chromebook pages. */
@Composable
fun BoxScope.ChromeOsWatermark(compactForTablet: Boolean = false) {
    AppBrandLogo(
        size = if (compactForTablet) 100.dp else 120.dp,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = if (compactForTablet) 20.dp else 32.dp)
            .alpha(0.12f)
    )
}

@Composable
fun ChromeOsContentWithWatermark(
    showWatermark: Boolean,
    modifier: Modifier = Modifier,
    compactForTablet: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    ChromeContentWithWatermark(
        showWatermark = showWatermark,
        modifier = modifier,
        watermark = { ChromeOsWatermark(compactForTablet = compactForTablet) },
        content = content
    )
}

fun chromeOsDefaultDestinations(
    selectedRoute: String?,
    onRepos: () -> Unit,
    onClone: () -> Unit,
    onBrowse: () -> Unit,
    onSearch: () -> Unit,
    onProfiles: () -> Unit,
    onSettings: () -> Unit
): List<ChromeOsDestItem> {
    fun sel(prefix: String) = selectedRoute?.startsWith(prefix) == true || selectedRoute == prefix
    return listOf(
        ChromeOsDestItem(Icons.Default.FolderOpen, "Repos", sel("repo_list") || selectedRoute == null, onRepos),
        ChromeOsDestItem(Icons.Default.CloudDownload, "Clone", sel("clone"), onClone),
        ChromeOsDestItem(Icons.Default.TravelExplore, "Browse", sel("browse"), onBrowse),
        ChromeOsDestItem(Icons.Default.Search, "Search", sel("user_search"), onSearch),
        ChromeOsDestItem(Icons.Default.Person, "Profiles", sel("profile"), onProfiles),
        ChromeOsDestItem(Icons.Default.Settings, "Settings", sel("settings"), onSettings),
    )
}
