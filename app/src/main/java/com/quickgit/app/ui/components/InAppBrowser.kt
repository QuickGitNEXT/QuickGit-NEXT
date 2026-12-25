package com.quickgit.app.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import android.view.View
import android.view.autofill.AutofillManager
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Password
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import android.net.Uri
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewFeature
import androidx.webkit.WebSettingsCompat

/**
 * In-app WebView browser for GitHub pages (Action runs, jobs, login, …).
 *
 * Login support:
 * - Android Autofill Framework integration for compatible password managers
 *   (Google Password Manager, Bitwarden, 1Password, Proton Pass, etc.). The selected
 *   system Autofill provider fills login forms and can offer to save credentials.
 * - Passkey/WebAuthn flows are delegated to the installed Android System WebView and
 *   the credential provider; support depends on Android/WebView/provider versions.
 * - First-party cookies persist between visits.
 */
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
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
    var loading by remember { mutableStateOf(true) }
    var progress by remember { mutableStateOf(0) }
    var pageTitle by remember { mutableStateOf(title) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(url) }
    var showBrowserMenu by remember { mutableStateOf(false) }
    var showFind by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var passkeyStatus by remember { mutableStateOf("Checking WebView support…") }
    val trustedInitialHost = remember(url) {
        runCatching { Uri.parse(url).host?.lowercase() }.getOrNull()
    }

    fun openExternalBrowser() {
        val parsed = runCatching { Uri.parse(currentUrl) }.getOrNull() ?: return
        if (parsed.scheme != "https" || parsed.host.isNullOrBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, parsed))
        }.onFailure {
            snackbarHost.currentSnackbarData?.dismiss()
        }
    }

    fun openAutofillSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }.onFailure {
            Toast.makeText(context, "Open Android Settings → Passwords & accounts → Autofill service", Toast.LENGTH_LONG).show()
        }
    }

    // Never attach an app token to a top-level page request: redirects can cross origins.
    // The GitHub API helper below is restricted to the exact GitHub web origin.

    fun injectAuthScript(view: WebView?) {
        if (view == null || token.isNullOrBlank()) return
        val pageHost = runCatching { Uri.parse(view.url ?: "").host?.lowercase() }.getOrNull()
        if (trustedInitialHost != "github.com" || pageHost != trustedInitialHost) return
        val safeToken = token
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", "")
            .replace("\r", "")
        // Only attach Bearer to API-ish hosts; do not touch credential form posts.
        val script = """
            (function() {
              if (window.__quickgitnextAuthInjected) return;
              window.__quickgitnextAuthInjected = true;
              var token = '$safeToken';
              function needsAuth(url) {
                if (!url) return false;
                try {
                  var u = new URL(url, location.href);
                  var h = u.hostname;
                  // Prefer API hosts so login HTML / passkey endpoints stay untouched
                  return h === 'api.github.com';
                } catch (e) { return false; }
              }
              var origFetch = window.fetch;
              window.fetch = function(input, init) {
                init = init || {};
                var url = (typeof input === 'string') ? input : (input && input.url);
                if (needsAuth(url)) {
                  var headers = new Headers(init.headers || {});
                  if (!headers.has('Authorization')) {
                    headers.set('Authorization', 'Bearer ' + token);
                  }
                  init = Object.assign({}, init, { headers: headers, credentials: init.credentials || 'include' });
                }
                return origFetch.call(this, input, init);
              };
              var origOpen = XMLHttpRequest.prototype.open;
              var origSend = XMLHttpRequest.prototype.send;
              XMLHttpRequest.prototype.open = function(method, url) {
                this.__qgUrl = url;
                return origOpen.apply(this, arguments);
              };
              XMLHttpRequest.prototype.send = function(body) {
                try {
                  if (needsAuth(this.__qgUrl) && this.setRequestHeader) {
                    this.setRequestHeader('Authorization', 'Bearer ' + token);
                  }
                } catch (e) {}
                return origSend.apply(this, arguments);
              };
            })();
        """.trimIndent()
        view.evaluateJavascript(script, null)
    }

    fun notifyAutofill(view: WebView?) {
        if (view == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val afm = context.getSystemService(AutofillManager::class.java) ?: return
            if (afm.isEnabled) {
                // Notify the active Autofill service when the page's virtual form tree changes.
                // Explicit fill requests are exposed as a user-initiated browser action below.
                afm.notifyValueChanged(view)
            }
        } catch (_: Exception) {
        }
    }

    BackHandler {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack() else onClose()
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.apply {
                stopLoading()
                destroy()
            }
            webView = null
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    AppScreenTitle(
                        pageTitle = pageTitle.ifBlank { title },
                        subtitle = when {
                            !token.isNullOrBlank() && !username.isNullOrBlank() ->
                                "Signed in as $username · $passkeyStatus"
                            !token.isNullOrBlank() ->
                                "Token linked · $passkeyStatus"
                            else -> passkeyStatus
                        },
                        showLogo = false
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        val wv = webView
                        if (wv != null && wv.canGoBack()) wv.goBack() else onClose()
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { webView?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload")
                    }
                    IconButton(onClick = { showBrowserMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Browser options")
                    }
                    DropdownMenu(
                        expanded = showBrowserMenu,
                        onDismissRequest = { showBrowserMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Fill or save password") },
                            leadingIcon = { Icon(Icons.Default.Password, null) },
                            onClick = {
                                showBrowserMenu = false
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    val autofill = context.getSystemService(AutofillManager::class.java)
                                    val view = webView
                                    if (autofill?.isEnabled == true && view != null) {
                                        autofill.requestAutofill(view)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Enable a password manager as Android's Autofill service first",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        openAutofillSettings()
                                    }
                                } else {
                                    Toast.makeText(context, "Android Autofill requires Android 8 or later", Toast.LENGTH_LONG).show()
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Password manager settings") },
                            leadingIcon = { Icon(Icons.Default.Password, null) },
                            onClick = { showBrowserMenu = false; openAutofillSettings() }
                        )
                        DropdownMenuItem(
                            text = { Text("Find in page") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            onClick = { showBrowserMenu = false; showFind = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy page link") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                            onClick = {
                                showBrowserMenu = false
                                (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? ClipboardManager)
                                    ?.setPrimaryClip(ClipData.newPlainText("Page link", currentUrl))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open in system browser") },
                            leadingIcon = { Icon(Icons.Default.OpenInBrowser, null) },
                            onClick = { showBrowserMenu = false; openExternalBrowser() }
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    text = currentUrl,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { openExternalBrowser() }) { Text("Open") }
            }
            if (showFind) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = { findQuery = it; webView?.findAllAsync(it) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("Find on page") }
                    )
                    TextButton(onClick = { webView?.findNext(true) }) { Text("Next") }
                    TextButton(onClick = {
                        webView?.clearMatches()
                        findQuery = ""
                        showFind = false
                    }) { Text("Done") }
                }
            }
            if (token.isNullOrBlank()) {
                Text(
                    "Use Android Autofill for saved passwords. WebAuthn passkeys are enabled when the installed " +
                        "WebView supports them; a website must also associate its domain with this app using " +
                        "Digital Asset Links. For other sites, use Open in system browser for passkey sign-in. " +
                        "Cookies are kept for next time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            if (loading || progress in 1..99) {
                LinearProgressIndicator(
                    progress = { (progress.coerceIn(0, 100) / 100f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        // --- Password managers (Autofill Framework) ---
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_YES
                        }
                        // Let accessibility services / managers read the form tree
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES

                        settings.javaScriptEnabled = true
                        // Enable the platform WebAuthn bridge when the installed WebView supports it.
                        // APP mode is intentionally used: BROWSER mode is reserved for privileged browsers.
                        passkeyStatus = if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_AUTHENTICATION)) {
                            runCatching {
                                WebSettingsCompat.setWebAuthenticationSupport(
                                    settings,
                                    WebSettingsCompat.WEB_AUTHENTICATION_SUPPORT_FOR_APP
                                )
                                "Passkeys enabled for linked sites"
                            }.getOrElse { "Passkeys unavailable in this WebView" }
                        } else {
                            "Update Android System WebView for passkeys"
                        }
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.loadsImagesAutomatically = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        // Required for many passkey / OAuth popup-style flows
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(true)
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.mediaPlaybackRequiresUserGesture = true
                        // Prefer a modern UA so GitHub enables passkey UI
                        settings.userAgentString =
                            settings.userAgentString
                                .replace("; wv)", ")")
                                .let { if (it.contains("Chrome/")) it else "$it Chrome/120.0.0.0" } +
                                " QuickGitNEXT/1.0"
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            settings.safeBrowsingEnabled = true
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                        }
                        CookieManager.getInstance().setAcceptCookie(true)

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                                loading = newProgress < 100
                            }

                            override fun onReceivedTitle(view: WebView?, t: String?) {
                                if (!t.isNullOrBlank()) pageTitle = t
                            }

                            /** Never grant camera/microphone to a web page without an explicit app flow. */
                            override fun onPermissionRequest(request: PermissionRequest?) {
                                request?.deny()
                            }

                            /**
                             * Keep target=_blank / passkey helper windows inside this WebView
                             * so the flow is not handed off to an external browser.
                             */
                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: android.os.Message?
                            ): Boolean {
                                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                transport.webView = view
                                resultMsg.sendToTarget()
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                if (!url.isNullOrBlank()) currentUrl = url
                                loading = true
                                injectAuthScript(view)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) currentUrl = url
                                loading = false
                                injectAuthScript(view)
                                CookieManager.getInstance().flush()
                                // After login DOM is ready, nudge Autofill / password managers
                                view?.postDelayed({ notifyAutofill(view) }, 400)
                            }

                            /**
                             * Stay in-WebView for HTTPS navigations.
                             * Do **not** re-load with custom headers — that breaks form POST,
                             * password managers, and WebAuthn/passkey redirects.
                             */
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val requestedUri = request?.url ?: return false
                                val scheme = requestedUri.scheme?.lowercase()
                                if (scheme == "https") {
                                    return false // secure pages stay in-WebView
                                }
                                // Block cleartext and non-web schemes (intent:, market:, …).
                                return true
                            }

                            override fun onReceivedHttpAuthRequest(
                                view: WebView?,
                                handler: HttpAuthHandler?,
                                host: String?,
                                realm: String?
                            ) {
                                // Never send a stored token to a host reached through a redirect.
                                if (!token.isNullOrBlank() && handler != null &&
                                    !host.isNullOrBlank() && host.equals(trustedInitialHost, ignoreCase = true)
                                ) {
                                    handler.proceed(username?.ifBlank { null } ?: "x-access-token", token)
                                } else {
                                    handler?.cancel()
                                }
                            }
                        }

                        webView = this
                        val initialUri = runCatching { Uri.parse(url) }.getOrNull()
                        if (initialUri?.scheme == "https" && !initialUri.host.isNullOrBlank()) {
                            loadUrl(url)
                        } else {
                            Toast.makeText(ctx, "Only secure HTTPS pages can be opened here", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize().weight(1f),
                update = { /* keep instance */ }
            )
        }
    }
}
