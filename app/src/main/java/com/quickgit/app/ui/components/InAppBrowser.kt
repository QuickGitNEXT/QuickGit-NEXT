package com.quickgit.app.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.util.Base64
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.viewinterop.AndroidView

/**
 * In-app WebView browser for GitHub pages (Action runs, jobs, login, …).
 *
 * Authentication helpers:
 * - Linked QuickGitNEXT username/token (Bearer on API/XHR, HTTP Basic)
 * - **Android Autofill** so password managers (Google Password Manager, Proton Pass,
 *   Bitwarden, 1Password, etc.) can fill username/password fields
 * - **Passkeys / WebAuthn** via the system WebView + Credential Manager (Android 14+
 *   / current System WebView recommended)
 * - Cookies kept for subsequent visits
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

    // Initial document load can send the app token; subsequent navigations stay
    // in-WebView so login forms, password managers, and passkey ceremonies work.
    val initialAuthHeaders = remember(token) {
        if (token.isNullOrBlank()) emptyMap()
        else mapOf("Authorization" to "Bearer $token")
    }

    fun injectAuthScript(view: WebView?) {
        if (view == null || token.isNullOrBlank()) return
        val safeToken = token
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", "")
            .replace("\r", "")
        val safeUser = (username ?: "x-access-token")
            .replace("\\", "\\\\")
            .replace("'", "\\'")
        val basic = Base64.encodeToString(
            "$safeUser:$safeToken".toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP
        )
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
                  return h === 'api.github.com' ||
                         h.endsWith('.githubusercontent.com');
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
                // Re-evaluate structure after SPA/login DOM updates
                afm.notifyValueChanged(view)
                afm.requestAutofill(view)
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
                                "Signed in as $username · passwords & passkeys OK"
                            !token.isNullOrBlank() ->
                                "Token linked · passwords & passkeys OK"
                            else ->
                                "Password managers & passkeys supported"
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
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (token.isNullOrBlank()) {
                Text(
                    "No GitHub token in the app. Sign in on this page with a password manager " +
                        "(Google, Proton Pass, …) or a passkey. Cookies are kept for next time.",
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
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.loadsImagesAutomatically = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        // Required for many passkey / OAuth popup-style flows
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(true)
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        @Suppress("DEPRECATION")
                        settings.saveFormData = true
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
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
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

                            /** Camera/mic if a site requests them during auth. */
                            override fun onPermissionRequest(request: PermissionRequest?) {
                                if (request == null) return
                                try {
                                    request.grant(request.resources)
                                } catch (_: Exception) {
                                    request.deny()
                                }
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
                                loading = true
                                injectAuthScript(view)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                loading = false
                                injectAuthScript(view)
                                CookieManager.getInstance().flush()
                                // After login DOM is ready, nudge Autofill / password managers
                                view?.postDelayed({ notifyAutofill(view) }, 400)
                            }

                            /**
                             * Stay in-WebView for http(s) navigations.
                             * Do **not** re-load with custom headers — that breaks form POST,
                             * password managers, and WebAuthn/passkey redirects.
                             */
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val next = request?.url?.toString() ?: return false
                                val scheme = request.url?.scheme?.lowercase()
                                if (scheme == "http" || scheme == "https") {
                                    return false // let WebView handle it normally
                                }
                                // Ignore non-http schemes (intent:, market:, …) for safety
                                return true
                            }

                            override fun onReceivedHttpAuthRequest(
                                view: WebView?,
                                handler: HttpAuthHandler?,
                                host: String?,
                                realm: String?
                            ) {
                                if (!token.isNullOrBlank() && handler != null) {
                                    handler.proceed(
                                        username?.ifBlank { null } ?: "x-access-token",
                                        token
                                    )
                                } else {
                                    handler?.cancel()
                                }
                            }
                        }

                        webView = this
                        // First load may include token header for private pages
                        if (initialAuthHeaders.isNotEmpty()) {
                            loadUrl(url, initialAuthHeaders)
                        } else {
                            loadUrl(url)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize().weight(1f),
                update = { /* keep instance */ }
            )
        }
    }
}
