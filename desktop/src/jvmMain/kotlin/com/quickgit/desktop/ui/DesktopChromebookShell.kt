package com.quickgit.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class DesktopBrowserTab(
    val id: Long,
    val title: String,
    val path: String? = null
)

data class DesktopChromeDest(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit
)

data class DesktopSectionItem(
    val icon: ImageVector,
    val label: String
)

/**
 * Chromebook shell for desktop — matches Android **tablet Chromebook mode**:
 * - No top destination chips
 * - Browser tabs + New tab
 * - Home (left of ☰) returns to Repositories
 * - ☰ at end of tab row: Repository sections when in a repo, App destinations otherwise
 * - Bottom watermark over content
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
    /** Frameless Chrome window controls (minimize / maximize / close). */
    onWindowMinimize: (() -> Unit)? = null,
    onWindowMaximize: (() -> Unit)? = null,
    onWindowClose: (() -> Unit)? = null,
    onWindowDrag: ((dx: Float, dy: Float) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val inRepoMenus = sectionItems.isNotEmpty()
    val watermarkPainter = painterResource("icon.png")

    Column(modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth()) {
                // Tab strip + Home + hamburger (Android tablet Chromebook layout)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (onWindowDrag != null) {
                                Modifier.pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        onWindowDrag(dragAmount.x, dragAmount.y)
                                    }
                                }
                            } else Modifier
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEach { tab ->
                            val selected = tab.id == activeTabId
                            DesktopBrowserTabChip(
                                title = tab.title,
                                selected = selected,
                                onSelect = { onSelectTab(tab.id) },
                                onClose = { onCloseTab(tab.id) }
                            )
                        }
                        IconButton(
                            onClick = onNewTab,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "New tab",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Home left of hamburger — back to repositories list
                    if (onHome != null) {
                        IconButton(
                            onClick = onHome,
                            modifier = Modifier.size(40.dp)
                        ) {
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
                        if (menuOpen) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            if (inRepoMenus) {
                                // Repository sections only (no app destinations) — Android tablet Chromebook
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
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                item.icon,
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = {
                                            onSectionIndex(i)
                                            menuOpen = false
                                        }
                                    )
                                }
                            } else {
                                // Outside a repo: app destinations only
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
                                                color = if (dest.selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                dest.icon,
                                                contentDescription = null,
                                                tint = if (dest.selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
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
                        } // if (menuOpen)
                    }

                    // Optional frameless window controls
                    if (onWindowMinimize != null || onWindowMaximize != null || onWindowClose != null) {
                        Spacer(Modifier.width(4.dp))
                        onWindowMinimize?.let {
                            IconButton(onClick = it, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Minimize, contentDescription = "Minimize", modifier = Modifier.size(18.dp))
                            }
                        }
                        onWindowMaximize?.let {
                            IconButton(onClick = it, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.CropSquare, contentDescription = "Maximize", modifier = Modifier.size(18.dp))
                            }
                        }
                        onWindowClose?.let {
                            IconButton(onClick = it, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            content()
            // App logo watermark — graphicsLayer alpha is cheaper on Skia/Windows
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
        }
    }
}

@Composable
private fun DesktopBrowserTabChip(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit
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
            .widthIn(min = 120.dp, max = 220.dp)
            .clip(shape)
            .background(bg)
            .clickable(onClick = onSelect)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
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
