package com.quickgit.app.ui.components

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.annotation.ColorInt
import androidx.browser.auth.AuthTabColorSchemeParams
import androidx.browser.auth.AuthTabIntent
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.browser.customtabs.CustomTabsSession
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext

/**
 * Manages a Chromium Custom Tabs service connection for warming up the browser
 * process and keeping navigation inside the in-app tab.
 */
class ChromiumTabSessionManager(private val context: Context) {
    private var client: CustomTabsClient? = null
    private var session: CustomTabsSession? = null
    private var boundPackage: String? = null
    private var isBound = false

    private val connection = object : CustomTabsServiceConnection() {
        override fun onCustomTabsServiceConnected(
            name: ComponentName,
            customTabsClient: CustomTabsClient
        ) {
            client = customTabsClient
            customTabsClient.warmup(0L)
            session = customTabsClient.newSession(null)
        }

        override fun onServiceDisconnected(name: ComponentName) {
            client = null
            session = null
        }
    }

    fun bind(preferChrome: Boolean = true) {
        if (isBound) return
        val pkg = ChromiumBrowserHelper.resolveCustomTabsPackage(context, preferChrome) ?: return
        boundPackage = pkg
        isBound = CustomTabsClient.bindCustomTabsService(context, pkg, connection)
    }

    fun unbind() {
        if (!isBound) return
        runCatching { context.unbindService(connection) }
        isBound = false
        client = null
        session = null
        boundPackage = null
    }

    fun prefetch(url: String) {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
        if (uri.scheme != "https" && uri.scheme != "http") return
        session?.mayLaunchUrl(uri, null, null)
    }

    fun getSession(): CustomTabsSession? = session
    fun getPackageName(): String? = boundPackage
}

object ChromiumBrowserHelper {
    private val PREFERRED_CHROMIUM_PACKAGES = listOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.vivaldi.browser"
    )

    /**
     * Resolves a package supporting Custom Tabs.
     * Prefers the user's default browser if it supports Custom Tabs unless
     * preferChrome is true, in which case known Chromium browsers take priority.
     */
    fun resolveCustomTabsPackage(context: Context, preferChrome: Boolean = false): String? {
        val defaultPkg = CustomTabsClient.getPackageName(context, emptyList())
        if (!preferChrome && defaultPkg != null) return defaultPkg

        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com"))
        val candidates = context.packageManager
            .queryIntentActivities(viewIntent, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }

        val orderedCandidates = buildList {
            addAll(PREFERRED_CHROMIUM_PACKAGES.filter { it in candidates })
            addAll(candidates.filterNot { it in PREFERRED_CHROMIUM_PACKAGES })
        }

        return CustomTabsClient.getPackageName(context, orderedCandidates, preferChrome)
            ?: defaultPkg
    }

    /**
     * Opens a URL (such as a GitHub/GitLab Actions runner page) inside a Chromium
     * Custom Tab styled to match the QuickGit-NEXT theme, preserving Chrome cookies,
     * autofill, and third-party password manager passkey support via Credential Manager.
     */
    fun openUrl(
        context: Context,
        url: String,
        @ColorInt toolbarColor: Int,
        @ColorInt navigationBarColor: Int = toolbarColor,
        sessionManager: ChromiumTabSessionManager? = null,
        showShareButton: Boolean = true,
        hideUrlBarOnScroll: Boolean = true,
        preferChrome: Boolean = true
    ) {
        val uri = Uri.parse(url)
        val colorSchemeParams = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(toolbarColor)
            .setSecondaryToolbarColor(toolbarColor)
            .setNavigationBarColor(navigationBarColor)
            .build()

        val builder = if (sessionManager?.getSession() != null) {
            CustomTabsIntent.Builder(sessionManager.getSession())
        } else {
            CustomTabsIntent.Builder()
        }

        val customTabsIntent = builder
            .setDefaultColorSchemeParams(colorSchemeParams)
            .setColorSchemeParams(CustomTabsIntent.COLOR_SCHEME_DARK, colorSchemeParams)
            .setColorSchemeParams(CustomTabsIntent.COLOR_SCHEME_LIGHT, colorSchemeParams)
            .setShowTitle(true)
            .setUrlBarHidingEnabled(hideUrlBarOnScroll)
            .setShareState(
                if (showShareButton) CustomTabsIntent.SHARE_STATE_ON
                else CustomTabsIntent.SHARE_STATE_OFF
            )
            .setSendToExternalDefaultHandlerEnabled(true)
            .build()

        val packageName = sessionManager?.getPackageName()
            ?: resolveCustomTabsPackage(context, preferChrome)

        if (packageName != null) {
            customTabsIntent.intent.setPackage(packageName)
        }

        try {
            customTabsIntent.launchUrl(context, uri)
        } catch (_: ActivityNotFoundException) {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallbackIntent) }
        }
    }

    /**
     * Launches a streamlined Auth Tab (Chrome 137+) for OAuth / SSO authentication
     * with full WebAuthn Conditional UI and passkey support. Automatically falls back
     * to a standard Custom Tab on browsers without Auth Tab support.
     */
    fun buildAuthTabIntent(
        @ColorInt toolbarColor: Int,
        ephemeralBrowsing: Boolean = false
    ): AuthTabIntent {
        val colorSchemeParams = AuthTabColorSchemeParams.Builder()
            .setToolbarColor(toolbarColor)
            .setNavigationBarColor(toolbarColor)
            .build()

        return AuthTabIntent.Builder()
            .setDefaultColorSchemeParams(colorSchemeParams)
            .setEphemeralBrowsingEnabled(ephemeralBrowsing)
            .build()
    }
}

/**
 * Drop-in Compose replacement for the previous WebView-based InAppBrowser.
 * Preserves the exact parameter signature used across QuickGit-NEXT, launches
 * the URL inside a Chromium Custom Tab (full cookie sharing, WebAuthn Conditional UI,
 * and third-party password manager passkey support via Credential Manager), and
 * invokes [onClose] immediately so the caller dismisses its overlay/route.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun InAppBrowser(
    url: String,
    title: String,
    token: String?,
    username: String? = null,
    snackbarHost: SnackbarHostState = remember { SnackbarHostState() },
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val toolbarColor = MaterialTheme.colorScheme.surface.toArgb()
    val sessionManager = remember(context) { ChromiumTabSessionManager(context) }

    DisposableEffect(sessionManager) {
        sessionManager.bind(preferChrome = true)
        onDispose { sessionManager.unbind() }
    }

    LaunchedEffect(url) {
        ChromiumBrowserHelper.openUrl(
            context = context,
            url = url,
            toolbarColor = toolbarColor,
            navigationBarColor = toolbarColor,
            sessionManager = sessionManager,
            showShareButton = true,
            preferChrome = true
        )
        onClose()
    }
}
