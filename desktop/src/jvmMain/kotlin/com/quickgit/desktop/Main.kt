package com.quickgit.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.quickgit.desktop.data.AppLog
import com.quickgit.shared.log.SharedLog
import com.quickgit.shared.log.SharedLogHub
import com.quickgit.desktop.data.DesktopAppUpdateConfig
import com.quickgit.desktop.data.DesktopAppUpdateManager
import com.quickgit.desktop.data.DesktopCredentialStore
import com.quickgit.desktop.data.DesktopRepoManager
import com.quickgit.desktop.data.DesktopUpdateCheckResult
import com.quickgit.desktop.data.DesktopInstallResult
import com.quickgit.desktop.ui.DesktopScreen
import com.quickgit.desktop.ui.QuickGitDesktopApp
import com.quickgit.desktop.data.DesktopAppearancePrefs
import com.quickgit.desktop.data.DesktopColorStyle
import com.quickgit.desktop.ui.theme.QuickGitTheme
import com.quickgit.desktop.ui.theme.detectSystemAccentColor
import com.quickgit.desktop.data.DesktopUiPrefs
import com.quickgit.desktop.ui.theme.detectSystemDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.awt.Dimension
import java.awt.GraphicsConfiguration
import java.awt.GraphicsEnvironment
import java.awt.MouseInfo
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.AWTEvent
import java.awt.event.AWTEventListener
import java.awt.event.MouseEvent
import java.net.URI

/**
 * Real application bootstrap. Invoked from the top-level [QuickGitNEXT] entry
 * so the process / WM_CLASS name is QuickGitNEXT on Linux.
 */

/**
 * Windows auto-hide taskbar needs the screen edge free. Undecorated
 * [WindowPlacement.Maximized] often covers the full display and blocks the taskbar.
 * Fit the window to the monitor work area and leave a 2px bottom gap instead.
 */
private fun toggleWindowsWorkAreaMaximize(
    window: java.awt.Window,
    restored: Array<Rectangle?>
) {
    val work = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    val gap = 2
    val nearlyMax =
        window.x <= work.x + 4 &&
            window.y <= work.y + 4 &&
            window.width >= work.width - 8 &&
            window.height >= work.height - gap - 8
    if (nearlyMax) {
        val prev = restored[0]
        if (prev != null && prev.width > 100 && prev.height > 100) {
            window.bounds = prev
        } else {
            window.setSize(1024, 680)
            window.setLocationRelativeTo(null)
        }
        restored[0] = null
    } else {
        restored[0] = Rectangle(window.bounds)
        // Leave bottom pixels so the auto-hide taskbar can receive edge mouse events
        window.bounds = Rectangle(
            work.x,
            work.y,
            work.width,
            (work.height - gap).coerceAtLeast(400)
        )
    }
}



/** Work area for the monitor containing [anchor] (mouse or window center). */
private fun workAreaFor(anchor: java.awt.Point): java.awt.Rectangle {
    val ge = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
    val device = ge.screenDevices.firstOrNull { sd ->
        sd.defaultConfiguration.bounds.contains(anchor)
    } ?: ge.defaultScreenDevice
    val gc = device.defaultConfiguration
    val b = gc.bounds
    val insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(gc)
    // Some Linux WMs report zero insets; fall back to maximumWindowBounds when needed.
    var x = b.x + insets.left
    var y = b.y + insets.top
    var w = b.width - insets.left - insets.right
    var h = b.height - insets.top - insets.bottom
    if (w < 200 || h < 200) {
        val max = ge.maximumWindowBounds
        x = max.x
        y = max.y
        w = max.width
        h = max.height
    }
    return java.awt.Rectangle(x, y, w.coerceAtLeast(400), h.coerceAtLeast(300))
}

private fun workAreaAtPointer(): java.awt.Rectangle =
    workAreaFor(java.awt.MouseInfo.getPointerInfo().location)

private fun workAreaForWindow(window: java.awt.Window): java.awt.Rectangle {
    val cx = window.x + window.width / 2
    val cy = window.y + window.height / 2
    return workAreaFor(java.awt.Point(cx, cy))
}

/** True when the window already fills half/full of a work area (snapped or max). */
private fun isWindowSnapped(window: java.awt.Window, work: java.awt.Rectangle = workAreaForWindow(window)): Boolean {
    fun near(a: Int, b: Int, tol: Int) = kotlin.math.abs(a - b) <= tol
    val halfW = work.width / 2
    val halfH = work.height / 2
    val fillsWidth = near(window.width, work.width, 24) || near(window.width, halfW, 24)
    val fillsHeight = near(window.height, work.height, 24) || near(window.height, halfH, 24)
    return fillsWidth && fillsHeight
}


/**
 * Snap undecorated window using window edges vs work area.
 * Corners use a *tight* threshold; left/right halves use a wider one so a
 * normal top-of-screen window dragged left becomes a half, not a quarter.
 */
private fun snapUndecoratedWindow(window: java.awt.Window, edgePx: Int = 56) {
    val work = workAreaForWindow(window)
    val mouse = java.awt.MouseInfo.getPointerInfo().location
    val wx = window.x
    val wy = window.y
    val wr = wx + window.width
    val wb = wy + window.height
    val cornerPx = 28 // only true corners → quarters

    fun nearLeft(tol: Int) = wx <= work.x + tol || mouse.x <= work.x + tol
    fun nearRight(tol: Int) = wr >= work.x + work.width - tol || mouse.x >= work.x + work.width - tol
    fun nearTop(tol: Int) = wy <= work.y + tol || mouse.y <= work.y + tol
    fun nearBottom(tol: Int) = wb >= work.y + work.height - tol || mouse.y >= work.y + work.height - tol

    val gap = 2
    fun apply(x: Int, y: Int, w: Int, h: Int) {
        window.bounds = java.awt.Rectangle(
            x, y,
            w.coerceAtLeast(320),
            h.coerceAtLeast(240)
        )
    }

    val leftEdge = nearLeft(edgePx)
    val rightEdge = nearRight(edgePx)
    val topEdge = nearTop(edgePx)
    val bottomEdge = nearBottom(edgePx)
    // Corners are decided by the pointer alone. Using the window edge here made any
    // title-bar drag near the top of the screen count as a top corner, which turned a
    // left/right half snap into a quarter snap.
    val leftCorner = mouse.x <= work.x + cornerPx
    val rightCorner = mouse.x >= work.x + work.width - cornerPx
    val topCorner = mouse.y <= work.y + cornerPx
    val bottomCorner = mouse.y >= work.y + work.height - cornerPx

    when {
        // Tight corners only
        topCorner && leftCorner ->
            apply(work.x, work.y, work.width / 2, work.height / 2)
        topCorner && rightCorner ->
            apply(work.x + work.width / 2, work.y, work.width / 2, work.height / 2)
        bottomCorner && leftCorner ->
            apply(work.x, work.y + work.height / 2, work.width / 2, (work.height / 2 - gap).coerceAtLeast(240))
        bottomCorner && rightCorner ->
            apply(
                work.x + work.width / 2,
                work.y + work.height / 2,
                work.width / 2,
                (work.height / 2 - gap).coerceAtLeast(240)
            )
        // Halves before top-maximize so "near top of screen + left" still snaps left
        leftEdge && !rightEdge ->
            apply(work.x, work.y, work.width / 2, (work.height - gap).coerceAtLeast(300))
        rightEdge && !leftEdge ->
            apply(work.x + work.width / 2, work.y, work.width / 2, (work.height - gap).coerceAtLeast(300))
        topEdge && !bottomEdge ->
            apply(work.x, work.y, work.width, (work.height - gap).coerceAtLeast(300))
        else -> Unit
    }
}

fun bootstrap(args: Array<String> = emptyArray()) {
    SharedLogHub.impl = object : SharedLog {
        override fun d(tag: String, message: String) = AppLog.i(tag, message)
        override fun i(tag: String, message: String) = AppLog.i(tag, message)
        override fun w(tag: String, message: String) = AppLog.w(tag, message)
        override fun e(tag: String, message: String, throwable: Throwable?) =
            AppLog.e(tag, message, throwable)
    }
    System.setProperty("awt.application.name", "QuickGitNEXT")
    System.setProperty("compose.application.name", "QuickGitNEXT")
    System.setProperty("apple.awt.application.name", "QuickGitNEXT")
    // Let Skiko pick the backend. Forcing DIRECT3D caused flicker on some Windows GPUs.
    runCatching {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        if (os.contains("win") && System.getProperty("skiko.vsyncEnabled") == null) {
            System.setProperty("skiko.vsyncEnabled", "true")
        }
    }
    applyLinuxAppClassName("QuickGitNEXT")
    application {
        System.getProperty("quickgitnext.version")?.let {
            DesktopAppUpdateConfig.currentVersionName = it
        }

        // Default ~full laptop window; freely resizable down to half/quarter screen
        
        // Match Windows (and other OS) system Look and Feel so Swing-based
        // theme probes and native chrome align with OS coloring.
        runCatching {
            javax.swing.UIManager.setLookAndFeel(
                javax.swing.UIManager.getSystemLookAndFeelClassName()
            )
        }

        val windowState = rememberWindowState(
            width = 1024.dp,
            height = 680.dp,
            placement = WindowPlacement.Floating
        )
        var menuScreen by remember { mutableStateOf<DesktopScreen?>(null) }
        val appIcon = painterResource("icon.png")
        val isLinux = remember {
            System.getProperty("os.name").orEmpty().lowercase().contains("linux")
        }
        val isWindows = remember {
            System.getProperty("os.name").orEmpty().lowercase().contains("win")
        }
        val chromebookMode = remember { DesktopUiPrefs.isChromebookMode() }
        val nextMode = remember { DesktopUiPrefs.isNextMode() }
        // Custom (undecorated) chrome: the Chromebook tab strip is the title bar.
        //  - Windows always (Fluent title bar, or Chromebook shell when chrome mode is on)
        //  - Linux in Chrome mode: drop the native WM title bar so tabs + Home + ☰ +
        //    window controls share one row (edge snap is handled by snapUndecoratedWindow)
        //  - Real ChromeOS/Crostini hosts always
        val useCustomChrome = isWindows ||
            chromebookMode ||
            DesktopUiPrefs.detectChromeOsHost()

        Window(
            onCloseRequest = ::exitApplication,
            title = "QuickGitNEXT",
            state = windowState,
            icon = appIcon,
            undecorated = useCustomChrome,
            transparent = false
        ) {
            // Resizable + Aero Snap friendly. Do not fight OS placement in a LaunchedEffect
            // (that caused flicker and broke half-screen snap on Windows).
            window.minimumSize = Dimension(480, 360)
            window.isResizable = true
            window.isAlwaysOnTop = false
            // Clear any bogus max size so the OS can tile/snap freely
            runCatching { window.maximumSize = Dimension(Short.MAX_VALUE.toInt(), Short.MAX_VALUE.toInt()) }

            val windowsRestoredBounds = remember { arrayOf<Rectangle?>(null) }
            // Global AWT drag (works even when the cursor leaves the title bar / window).
            val winDragOrigin = remember { intArrayOf(0, 0, 0, 0) } // winX, winY, mouseX, mouseY
            val floatingBounds = remember { arrayOf<Rectangle?>(null) }
            val winDragActive = remember { booleanArrayOf(false) }
            // Keep a stable listener reference for remove
            val activeDragListener = remember { arrayOf<AWTEventListener?>(null) }
            val endWinDrag: () -> Unit = {
                runCatching {
                    if (winDragActive[0]) {
                        winDragActive[0] = false
                        activeDragListener[0]?.let { listener ->
                            Toolkit.getDefaultToolkit().removeAWTEventListener(listener)
                        }
                        activeDragListener[0] = null
                        snapUndecoratedWindow(window)
                    }
                }
            }
            val moveWinDrag: () -> Unit = {
                // Fallback while cursor is still over Compose chrome
                if (winDragActive[0]) {
                    runCatching {
                        val m = MouseInfo.getPointerInfo().location
                        window.setLocation(
                            winDragOrigin[0] + (m.x - winDragOrigin[2]),
                            winDragOrigin[1] + (m.y - winDragOrigin[3])
                        )
                    }
                }
            }
            val beginWinDrag: () -> Unit = {
                runCatching {
                    val m = MouseInfo.getPointerInfo().location
                    val work = workAreaAtPointer()
                    if (isWindowSnapped(window, work)) {
                        val fb = floatingBounds[0] ?: windowsRestoredBounds[0]
                            ?: Rectangle(0, 0, 1024, 680)
                        val w = fb.width.coerceIn(480, work.width)
                        val h = fb.height.coerceIn(360, work.height)
                        val x = (m.x - w / 2).coerceIn(work.x - w / 3, work.x + work.width - w / 2)
                        val y = (m.y - 24).coerceIn(work.y - 40, work.y + work.height - h / 2)
                        window.bounds = Rectangle(x, y, w, h)
                    } else {
                        floatingBounds[0] = Rectangle(window.bounds)
                        if (windowsRestoredBounds[0] == null) {
                            windowsRestoredBounds[0] = Rectangle(window.bounds)
                        }
                    }
                    winDragOrigin[0] = window.x
                    winDragOrigin[1] = window.y
                    winDragOrigin[2] = m.x
                    winDragOrigin[3] = m.y
                    if (!winDragActive[0]) {
                        winDragActive[0] = true
                        val listener = AWTEventListener { event ->
                            if (!winDragActive[0]) return@AWTEventListener
                            when (event.id) {
                                MouseEvent.MOUSE_DRAGGED, MouseEvent.MOUSE_MOVED -> {
                                    if (event is MouseEvent && event.modifiersEx and MouseEvent.BUTTON1_DOWN_MASK == 0) {
                                        endWinDrag()
                                        return@AWTEventListener
                                    }
                                    runCatching {
                                        val pos = MouseInfo.getPointerInfo().location
                                        window.setLocation(
                                            winDragOrigin[0] + (pos.x - winDragOrigin[2]),
                                            winDragOrigin[1] + (pos.y - winDragOrigin[3])
                                        )
                                    }
                                }
                                MouseEvent.MOUSE_RELEASED -> endWinDrag()
                            }
                        }
                        activeDragListener[0] = listener
                        Toolkit.getDefaultToolkit().addAWTEventListener(
                            listener,
                            AWTEvent.MOUSE_EVENT_MASK or AWTEvent.MOUSE_MOTION_EVENT_MASK
                        )
                    }
                }
            }
            val toggleWinMax: () -> Unit = {
                // Undecorated chrome (Windows or Linux Chromebook): work-area bounds, not OS Maximized.
                if (useCustomChrome) {
                    toggleWindowsWorkAreaMaximize(window, windowsRestoredBounds)
                } else {
                    windowState.placement =
                        if (windowState.placement == WindowPlacement.Maximized)
                            WindowPlacement.Floating
                        else WindowPlacement.Maximized
                }
            }
            // Ensure we start floating at the remembered size, not maximized.
            LaunchedEffect(Unit) {
                windowState.placement = WindowPlacement.Floating
                runCatching {
                    if (window.width > 0 && window.height > 0) {
                        window.setLocationRelativeTo(null)
                    }
                }
                runCatching {
                    val stream = object {}.javaClass.getResourceAsStream("/icon.png")
                        ?: Thread.currentThread().contextClassLoader.getResourceAsStream("icon.png")
                    if (stream != null) {
                        stream.use { input ->
                            val base = javax.imageio.ImageIO.read(input)
                            if (base != null) {
                                val sizes = listOf(16, 24, 32, 48, 64, 128, 256)
                                window.iconImages = sizes.map { s ->
                                    val scaled = java.awt.image.BufferedImage(
                                        s, s, java.awt.image.BufferedImage.TYPE_INT_ARGB
                                    )
                                    val g = scaled.createGraphics()
                                    g.setRenderingHint(
                                        java.awt.RenderingHints.KEY_INTERPOLATION,
                                        java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR
                                    )
                                    g.drawImage(base, 0, 0, s, s, null)
                                    g.dispose()
                                    scaled
                                }
                            }
                        }
                    }
                }
            }

            // Native MenuBar is not themeable — only use it on macOS (and similar).
            // Linux + Windows get an in-app Material/Fluent menu bar instead.
            // NEXT mode uses the floating bottom nav for destinations — no menu bar.
            if (!isLinux && !isWindows && !chromebookMode && !nextMode) {
                MenuBar {
                    Menu("File", mnemonic = 'F') {
                        Item("Quit", onClick = ::exitApplication, shortcut = KeyShortcut(Key.Q, ctrl = true))
                    }
                    Menu("Repositories", mnemonic = 'R') {
                        Item(
                            "All repositories",
                            onClick = { menuScreen = DesktopScreen.RepoList },
                            shortcut = KeyShortcut(Key.One, ctrl = true)
                        )
                        Separator()
                        Item(
                            "Clone…",
                            onClick = { menuScreen = DesktopScreen.Clone },
                            shortcut = KeyShortcut(Key.N, ctrl = true)
                        )
                        Item("Browse…", onClick = { menuScreen = DesktopScreen.BrowseAccount })
                        Item(
                            "Search…",
                            onClick = { menuScreen = DesktopScreen.UserSearch },
                            shortcut = KeyShortcut(Key.F, ctrl = true)
                        )
                    }
                    Menu("Identity", mnemonic = 'I') {
                        Item("Profiles", onClick = { menuScreen = DesktopScreen.Profile })
                        Item("Credentials…", onClick = { menuScreen = DesktopScreen.Credentials })
                    }
                    Menu("Options", mnemonic = 'O') {
                        Item(
                            "Settings…",
                            onClick = { menuScreen = DesktopScreen.Settings },
                            shortcut = KeyShortcut(Key.Comma, ctrl = true)
                        )
                        Item("Logs", onClick = { menuScreen = DesktopScreen.Logs })
                    }
                    Menu("Help", mnemonic = 'H') {
                        Item(
                            "GitHub repository",
                            onClick = {
                                runCatching {
                                    Desktop.getDesktop().browse(URI("https://github.com/QuickGitNEXT/QuickGit-NEXT"))
                                }
                            }
                        )
                        Item(
                            "Report an issue",
                            onClick = {
                                runCatching {
                                    Desktop.getDesktop().browse(URI("https://github.com/QuickGitNEXT/QuickGit-NEXT/issues"))
                                }
                            }
                        )
                    }
                }
            }

            LaunchedEffect(Unit) {
                AppLog.i("Main", "QuickGitNEXT desktop started (v" + DesktopAppUpdateConfig.currentVersionName + ")")
            }
            val credentialStore = remember { DesktopCredentialStore() }
            val repoManager = remember { DesktopRepoManager(credentialStore) }
            val updateManager = remember { DesktopAppUpdateManager(credentialStore) }

            var darkTheme by remember { mutableStateOf(detectSystemDarkTheme()) }
            var colorStyle by remember { mutableStateOf(DesktopAppearancePrefs.getColorStyle()) }
            var amoled by remember { mutableStateOf(colorStyle == DesktopColorStyle.AMOLED) }
            DisposableEffect(Unit) {
                val listener: (DesktopColorStyle) -> Unit = { style ->
                    colorStyle = style
                    amoled = style == DesktopColorStyle.AMOLED
                }
                DesktopAppearancePrefs.addListener(listener)
                onDispose { DesktopAppearancePrefs.removeListener(listener) }
            }
            var accentKey by remember { mutableStateOf(detectSystemAccentColor()?.value ?: 0u) }
            SideEffect {
                System.setProperty("quickgitnext.runtime.dark", darkTheme.toString())
            }
            // Re-probe immediately after first composition (registry + system L&F)
            LaunchedEffect(Unit) {
                darkTheme = detectSystemDarkTheme()
                accentKey = detectSystemAccentColor()?.value ?: 0u
                while (true) {
                    kotlinx.coroutines.delay(600)
                    val next = detectSystemDarkTheme()
                    if (next != darkTheme) darkTheme = next
                    val nextAccent = detectSystemAccentColor()?.value ?: 0u
                    if (nextAccent != accentKey) accentKey = nextAccent
                }
            }
            key(darkTheme, accentKey, amoled) {
                QuickGitTheme(
                    amoled = amoled,
                    chromeBrowserTheme = chromebookMode,
                    darkTheme = darkTheme
                ) {
                    val bg = MaterialTheme.colorScheme.background
                    LaunchedEffect(bg) {
                        runCatching {
                            val rgb = bg.toArgb()
                            // Compose Window is AWT, not JComponent — only set background colors
                            window.background = java.awt.Color(rgb, true)
                            window.contentPane?.background = java.awt.Color(rgb, true)
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = bg
                    ) {
                        var updatePrompt by remember { mutableStateOf<DesktopUpdateCheckResult.Available?>(null) }

                        LaunchedEffect(Unit) {
                            if (updateManager.isAutoPromptSuppressed()) return@LaunchedEffect
                            val result = withContext(Dispatchers.IO) { updateManager.checkForUpdate() }
                            if (result is DesktopUpdateCheckResult.Available) {
                                updatePrompt = result
                            }
                        }

                        Column(Modifier.fillMaxSize()) {
                            if (isWindows && !chromebookMode) {
                                WindowsFluentTitleBar(
                                    title = "QuickGitNEXT",
                                    onMinimize = { windowState.isMinimized = true },
                                    onMaximize = toggleWinMax,
                                    onClose = ::exitApplication,
                                    onDragStart = beginWinDrag,
                                    onDrag = { _, _ -> moveWinDrag() },
                                    onDragEnd = endWinDrag,
                                )
                            }
                            // NEXT: destinations live in NextFloatingNavBar — hide File/Repos/… menu strip.
                            if ((isLinux || isWindows) && !chromebookMode && !nextMode) {
                                LinuxThemedMenuBar(
                                    onNavigate = { menuScreen = it },
                                    onQuit = ::exitApplication
                                )
                            }
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                QuickGitDesktopApp(
                                    repoManager = repoManager,
                                    credentialStore = credentialStore,
                                    updateManager = updateManager,
                                    externalScreen = menuScreen,
                                    onWindowMinimize = if (useCustomChrome) ({ windowState.isMinimized = true }) else null,
                                    onWindowMaximize = if (useCustomChrome) toggleWinMax else null,
                                    onWindowClose = if (useCustomChrome) ({ exitApplication() }) else null,
                                    onWindowDragStart = if (useCustomChrome) beginWinDrag else null,
                                    onWindowDragMove = if (useCustomChrome) moveWinDrag else null,
                                    onWindowDragEnd = if (useCustomChrome) endWinDrag else null,
                                    onScreenChanged = { menuScreen = it }
                                )
                                updatePrompt?.let { available ->
                                    UpdateAvailableDialog(
                                        available = available,
                                        updateManager = updateManager,
                                        onDismiss = { updatePrompt = null }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * In-app menu strip for Linux. The platform [MenuBar] does not follow Material
 * dark/light colors; this bar uses surfaceContainer + onSurface instead.
 */
@Composable
private fun LinuxThemedMenuBar(
    onNavigate: (DesktopScreen) -> Unit,
    onQuit: () -> Unit
) {
    // Always drive from MaterialTheme so light/dark + system accent stay in sync
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainer,
        contentColor = scheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            MenuDropdown("File") {
                DropdownMenuItem(
                    text = { Text("Quit") },
                    onClick = { it(); onQuit() },
                    trailingIcon = { Text("Ctrl+Q", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                )
            }
            MenuDropdown("Repositories") {
                DropdownMenuItem(
                    text = { Text("All repositories") },
                    onClick = { it(); onNavigate(DesktopScreen.RepoList) }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Clone…") },
                    onClick = { it(); onNavigate(DesktopScreen.Clone) }
                )
                DropdownMenuItem(
                    text = { Text("Browse…") },
                    onClick = { it(); onNavigate(DesktopScreen.BrowseAccount) }
                )
                DropdownMenuItem(
                    text = { Text("Search…") },
                    onClick = { it(); onNavigate(DesktopScreen.UserSearch) }
                )
            }
            MenuDropdown("Identity") {
                DropdownMenuItem(
                    text = { Text("Profiles") },
                    onClick = { it(); onNavigate(DesktopScreen.Profile) }
                )
                DropdownMenuItem(
                    text = { Text("Credentials…") },
                    onClick = { it(); onNavigate(DesktopScreen.Credentials) }
                )
            }
            MenuDropdown("Options") {
                DropdownMenuItem(
                    text = { Text("Settings…") },
                    onClick = { it(); onNavigate(DesktopScreen.Settings) }
                )
                DropdownMenuItem(
                    text = { Text("Logs") },
                    onClick = { it(); onNavigate(DesktopScreen.Logs) }
                )
            }
            MenuDropdown("Help") {
                DropdownMenuItem(
                    text = { Text("GitHub repository") },
                    onClick = {
                        it()
                        runCatching {
                            Desktop.getDesktop().browse(URI("https://github.com/QuickGitNEXT/QuickGit-NEXT"))
                        }
                    }
                )
                DropdownMenuItem(
                    text = { Text("Report an issue") },
                    onClick = {
                        it()
                        runCatching {
                            Desktop.getDesktop().browse(URI("https://github.com/QuickGitNEXT/QuickGit-NEXT/issues"))
                        }
                    }
                )
            }
        }
        // Accent stripe under the menu (Fluent / system primary)
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
        )
        }
    }
}

@Composable
private fun MenuDropdown(
    label: String,
    content: @Composable (dismiss: () -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    Box {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (expanded) primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .background(
                    if (expanded) primary.copy(alpha = 0.12f) else Color.Transparent,
                    RoundedCornerShape(4.dp)
                )
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 8.dp)
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                RoundedCornerShape(6.dp)
            )
        ) {
            content { expanded = false }
        }
    }
}

/**
 * Fluent-style custom title bar for Windows (undecorated window).
 * Uses platform header colors and a primary accent edge.
 */
@Composable
private fun WindowsFluentTitleBar(
    title: String,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit = {}
) {
    // Bind strictly to MaterialTheme so dark mode + accent apply immediately
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(scheme.surfaceContainer)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { onDragStart() },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    )
                }
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(14.dp)
                    .background(scheme.primary, RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.width(10.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            TitleBarButton(onClick = onMinimize) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = "Minimize",
                    tint = scheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
            TitleBarButton(onClick = onMaximize) {
                Icon(
                    Icons.Default.CropSquare,
                    contentDescription = "Maximize",
                    tint = scheme.onSurface,
                    modifier = Modifier.size(14.dp)
                )
            }
            TitleBarButton(onClick = onClose, danger = true) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = scheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(scheme.primary)
        )
    }
}

@Composable
private fun TitleBarButton(
    onClick: () -> Unit,
    danger: Boolean = false,
    content: @Composable () -> Unit
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        Modifier
            .size(width = 46.dp, height = 32.dp)
            .background(
                when {
                    hovered && danger -> Color(0xFFE81123)
                    hovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    else -> Color.Transparent
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** Set AWT X11/Wayland app class so dock/taskbar do not show MainKt. */
private fun applyLinuxAppClassName(name: String) {
    runCatching {
        val toolkit = java.awt.Toolkit.getDefaultToolkit()
        val field = toolkit.javaClass.getDeclaredField("awtAppClassName")
        field.trySetAccessible()
        field.set(toolkit, name)
    }
}

@Composable
private fun UpdateAvailableDialog(
    available: DesktopUpdateCheckResult.Available,
    updateManager: DesktopAppUpdateManager,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(-1) }
    var status by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Update available") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "QuickGitNEXT " + available.latest.versionName + " is available " +
                        "(you have " + available.current.versionName + ")."
                )
                Text(
                    "Package: " + available.format.label + " — " + available.assetName.ifBlank { available.format.suffix },
                    style = MaterialTheme.typography.bodySmall
                )
                if (available.releaseNotes.isNotBlank()) {
                    Text(
                        available.releaseNotes.take(400),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                status?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
                if (progress in 0..100) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (available.downloadUrl.isBlank()) {
                        updateManager.openReleasePage()
                        onDismiss()
                        return@Button
                    }
                    scope.launch {
                        busy = true
                        status = "Downloading…"
                        progress = 0
                        val result = withContext(Dispatchers.IO) {
                            updateManager.downloadAndInstall(available) { p -> progress = p }
                        }
                        busy = false
                        progress = -1
                        when (result) {
                            is DesktopInstallResult.Success -> {
                                status = result.message
                            }
                            is DesktopInstallResult.Error -> {
                                status = result.message
                            }
                        }
                    }
                },
                enabled = !busy
            ) {
                Text(
                    when {
                        busy && progress in 0..99 -> "Downloading $progress%"
                        busy -> "Installing…"
                        available.downloadUrl.isBlank() -> "Open Releases"
                        else -> "Download & install"
                    }
                )
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        updateManager.snoozeForDays(7)
                        onDismiss()
                    },
                    enabled = !busy
                ) { Text("Later") }
                TextButton(
                    onClick = onDismiss,
                    enabled = !busy
                ) { Text(if (status != null && !busy) "Close" else "Cancel") }
            }
        }
    )
}
