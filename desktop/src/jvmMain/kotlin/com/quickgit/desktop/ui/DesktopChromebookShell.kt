package com.quickgit.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.quickgit.chrome.ChromeDestination
import com.quickgit.chrome.ChromeSectionItem
import com.quickgit.chrome.ChromeTab
import com.quickgit.chrome.ChromebookShell

/** @see ChromeTab */
typealias DesktopBrowserTab = ChromeTab

/** @see ChromeDestination */
typealias DesktopChromeDest = ChromeDestination

/** @see ChromeSectionItem */
typealias DesktopSectionItem = ChromeSectionItem

/**
 * Desktop host for the shared [ChromebookShell] (tablet Chromebook layout).
 */
@Composable
fun DesktopChromebookShell(
    tabs: List<DesktopBrowserTab>,
    activeTabId: Long?,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    destinations: List<DesktopChromeDest>,
    sectionItems: List<DesktopSectionItem>,
    sectionIndex: Int,
    onSectionIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onHome: (() -> Unit)? = null,
    onWindowMinimize: (() -> Unit)? = null,
    onWindowMaximize: (() -> Unit)? = null,
    onWindowClose: (() -> Unit)? = null,
    onWindowDragStart: (() -> Unit)? = null,
    onWindowDragMove: (() -> Unit)? = null,
    onWindowDragEnd: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val watermarkPainter = painterResource("icon.png")
    ChromebookShell(
        tabs = tabs,
        activeTabId = activeTabId,
        onSelectTab = onSelectTab,
        onCloseTab = onCloseTab,
        onNewTab = onNewTab,
        destinations = destinations,
        sectionItems = sectionItems,
        sectionIndex = sectionIndex,
        onSectionIndex = onSectionIndex,
        modifier = modifier.fillMaxSize(),
        compactLayout = true,
        onHome = onHome,
        onWindowMinimize = onWindowMinimize,
        onWindowMaximize = onWindowMaximize,
        onWindowClose = onWindowClose,
        onWindowDragStart = onWindowDragStart,
        onWindowDragMove = onWindowDragMove,
        onWindowDragEnd = onWindowDragEnd,
        watermark = {
            Image(
                painter = watermarkPainter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .size(96.dp)
                    .graphicsLayer { alpha = 0.10f }
            )
        },
        content = content
    )
}
