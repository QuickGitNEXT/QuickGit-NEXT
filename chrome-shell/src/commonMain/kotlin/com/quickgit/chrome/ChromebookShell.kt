package com.quickgit.chrome

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Browser-style tab. [path] is null on the repository list. */
data class ChromeTab(
    val id: Long,
    val title: String,
    val path: String? = null
)

data class ChromeDestination(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit
)

data class ChromeSectionItem(
    val icon: ImageVector,
    val label: String
)

/** Shared repo-section selection (Changes / Files / …). */
class ChromeRepoSectionController {
    val selectedIndex = mutableIntStateOf(0)
    val active = mutableStateOf(false)
    val items = mutableStateOf<List<ChromeSectionItem>>(emptyList())

    fun activate(sections: List<ChromeSectionItem>, index: Int = selectedIndex.intValue) {
        items.value = sections
        selectedIndex.intValue = index.coerceIn(0, (sections.size - 1).coerceAtLeast(0))
        active.value = true
    }

    fun deactivate() {
        active.value = false
    }
}

val LocalChromeRepoSection = staticCompositionLocalOf { ChromeRepoSectionController() }

/** Optional page header (workflow run, etc.) on the title line. */
class ChromePageHeaderController {
    val active = mutableStateOf(false)
    val title = mutableStateOf("")
    val subtitle = mutableStateOf<String?>(null)
    val endActions = mutableStateOf<(@Composable () -> Unit)?>(null)
    /** Closes the promoted page; the host draws a back arrow when set. */
    val onBack = mutableStateOf<(() -> Unit)?>(null)

    fun show(
        title: String,
        subtitle: String? = null,
        endActions: (@Composable () -> Unit)? = null,
        onBack: (() -> Unit)? = null
    ) {
        this.title.value = title
        this.subtitle.value = subtitle
        this.endActions.value = endActions
        this.onBack.value = onBack
        active.value = true
    }

    fun clear() {
        active.value = false
        title.value = ""
        subtitle.value = null
        endActions.value = null
        onBack.value = null
    }
}

val LocalChromePageHeader = staticCompositionLocalOf { ChromePageHeaderController() }

/** True while Chromebook shell is active — hosts hide inline brand logos. */
val LocalChromeShellActive = staticCompositionLocalOf { false }

/**
 * True while the shell is running with `phoneLayout = true` (phone-class screens).
 * Hosted screens read this to swap text buttons for icon-only ones, since labels like
 * "Stage all" / "Git Actions" don't fit side by side at ~360dp.
 */
val LocalChromePhoneLayout = staticCompositionLocalOf { false }

/**
 * Shared Chromebook shell (Android Chromebook / Googlebook, tablet Chromebook mode,
 * desktop Chromebook mode).
 *
 * Chrome-browser layout only:
 * - Single title bar = tab strip + Home + ☰ + window controls
 * - No destination / section toolbar row — all of those live in the hamburger menu
 * - ☰ sits immediately left of the window min/max/close cluster
 *
 * [compactLayout] is kept for API compatibility; the chip toolbar is never shown.
 */
@Composable
fun ChromebookShell(
    tabs: List<ChromeTab>,
    activeTabId: Long?,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    destinations: List<ChromeDestination>,
    sectionItems: List<ChromeSectionItem>,
    sectionIndex: Int,
    onSectionIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** Kept for call-site compatibility; destination chip toolbar is removed. */
    compactLayout: Boolean = true,
    onHome: (() -> Unit)? = null,
    /**
     * Phone-class screens: narrower tab chips (so more than one tab is visible at ~360dp)
     * and tighter chip padding.
     */
    phoneLayout: Boolean = false,
    onWindowMinimize: (() -> Unit)? = null,
    onWindowMaximize: (() -> Unit)? = null,
    onWindowClose: (() -> Unit)? = null,
    /**
     * Undecorated window drag (desktop). Prefer start/move over delta-based drag:
     * moving the window under the cursor makes Compose deltas oscillate ("seizure").
     */
    onWindowDragStart: (() -> Unit)? = null,
    onWindowDragMove: (() -> Unit)? = null,
    onWindowDragEnd: (() -> Unit)? = null,
    /** Optional soft watermark drawn above [content]. */
    watermark: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val inRepoMenus = sectionItems.isNotEmpty()
    val hasWindowControls =
        onWindowMinimize != null || onWindowMaximize != null || onWindowClose != null

    CompositionLocalProvider(LocalChromePhoneLayout provides phoneLayout) {
        Column(modifier.fillMaxSize()) {
            // ── Unified Chrome-style title bar: tabs + Home + ☰ (+ window buttons) ──
            // On Googlebook ARC the OS may still draw min/max/close; TaskDescription
            // uses surfaceContainer so that band and this strip read as one bar.
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onWindowDragStart != null && onWindowDragMove != null) {
                            Modifier.pointerInput(onWindowDragStart, onWindowDragMove, onWindowDragEnd) {
                                detectDragGestures(
                                    onDragStart = { onWindowDragStart.invoke() },
                                    onDragEnd = { onWindowDragEnd?.invoke() },
                                    onDragCancel = { onWindowDragEnd?.invoke() },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        onWindowDragMove.invoke()
                                    }
                                )
                            }
                        } else Modifier
                    )
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            // Flush top: this row is the title bar (tabs + menu).
                            .height(40.dp)
                            .padding(start = 6.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tabs (title bar content)
                        Row(
                            Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            tabs.forEach { tab ->
                                ChromeTabChip(
                                    title = tab.title,
                                    selected = tab.id == activeTabId,
                                    onSelect = { onSelectTab(tab.id) },
                                    onClose = { onCloseTab(tab.id) },
                                    dense = phoneLayout
                                )
                            }
                            IconButton(onClick = onNewTab, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "New tab",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Right cluster: Home → ☰ → window controls (☰ left of window buttons)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            if (onHome != null) {
                                IconButton(onClick = onHome, modifier = Modifier.size(40.dp)) {
                                    Icon(
                                        Icons.Default.Home,
                                        contentDescription = "Repositories",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { menuOpen = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Menu,
                                        contentDescription = "Menu",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    // Inside a repository: only section items (Changes, Files, …).
                                    // App destinations (Repos, Clone, Browse, …) are home/app screens only.
                                    if (inRepoMenus) {
                                        Text(
                                            "Repository",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                        sectionItems.forEachIndexed { i, item ->
                                            val selected = sectionIndex == i
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        item.label,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (selected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        item.icon,
                                                        contentDescription = null,
                                                        tint = if (selected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                },
                                                onClick = {
                                                    onSectionIndex(i)
                                                    menuOpen = false
                                                }
                                            )
                                        }
                                    } else if (destinations.isNotEmpty()) {
                                        Text(
                                            "App",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                        destinations.forEach { dest ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        dest.label,
                                                        fontWeight = if (dest.selected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (dest.selected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        dest.icon,
                                                        contentDescription = null,
                                                        tint = if (dest.selected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                },
                                                onClick = {
                                                    dest.onClick()
                                                    menuOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (hasWindowControls) {
                                Spacer(Modifier.width(4.dp))
                                onWindowMinimize?.let {
                                    IconButton(onClick = it, modifier = Modifier.size(36.dp)) {
                                        Icon(
                                            Icons.Default.Minimize,
                                            contentDescription = "Minimize",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                onWindowMaximize?.let {
                                    IconButton(onClick = it, modifier = Modifier.size(36.dp)) {
                                        Icon(
                                            Icons.Default.CropSquare,
                                            contentDescription = "Maximize",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                onWindowClose?.let {
                                    IconButton(onClick = it, modifier = Modifier.size(36.dp)) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Close",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // M3 accent edge under the title bar (matches Windows Fluent chrome).
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                content()
                watermark?.invoke(this)
            }
        }
    }
}

@Composable
private fun ChromeTabChip(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    dense: Boolean = false
) {
    val shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
    val bg = if (selected) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
    }
    val fg = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        Modifier
            .widthIn(min = if (dense) 96.dp else 120.dp, max = if (dense) 150.dp else 220.dp)
            .clip(shape)
            .background(bg)
            .clickable(onClick = onSelect)
            .padding(
                start = if (dense) 10.dp else 12.dp,
                end = 4.dp,
                top = if (dense) 6.dp else 8.dp,
                bottom = if (dense) 6.dp else 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close tab", modifier = Modifier.size(16.dp), tint = fg)
        }
    }
}

/** Content host with optional watermark drawn above [content]. */
@Composable
fun ChromeContentWithWatermark(
    showWatermark: Boolean,
    modifier: Modifier = Modifier,
    watermark: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.fillMaxSize()) {
        content()
        if (showWatermark) {
            watermark()
        }
    }
}
