package com.quickgit.app.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * In-app WebView browser for GitHub pages (Action runs, jobs, PRs, …).
 *
 * Auth uses the username + token stored in QuickGitNEXT:
 * - [Authorization: Bearer] / [token] on document loads and SPA fetch/XHR
 * - HTTP Basic challenge handler with username + token
 * - CookieManager keeps any session the page establishes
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
    var loading by remember { mutableStateOf(true) }
    var progress by remember { mutableStateOf(0) }
    var pageTitle by remember { mutableStateOf(title) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    val authHeaders = remember(token) {
        if (token.isNullOrBlank()) emptyMap()
        else mapOf(
            "Authorization" to "Bearer $token",
            // Classic PAT style still accepted by some GitHub endpoints
            "X-QuickGit-Auth" to "1"
        )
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
        val script = """
            (function() {
              if (window.__quickgitnextAuthInjected) return;
              window.__quickgitnextAuthInjected = true;
              var token = '$safeToken';
              var basic = '$basic';
              function needsAuth(url) {
                if (!url) return false;
                try {
                  var u = new URL(url, location.href);
                  var h = u.hostname;
                  return h === 'api.github.com' || h === 'github.com' ||
                         h.endsWith('.github.com') || h.endsWith('.githubusercontent.com');
                } catch (e) { return false; }
              }
              function applyHeaders(headers) {
                if (!headers.has('Authorization')) {
                  headers.set('Authorization', 'Bearer ' + token);
                }
              }
              var origFetch = window.fetch;
              window.fetch = function(input, init) {
                init = init || {};
                var url = (typeof input === 'string') ? input : (input && input.url);
                if (needsAuth(url)) {
                  var headers = new Headers(init.headers || {});
                  applyHeaders(headers);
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

    fun loadAuthenticated(view: WebView, target: String) {
        if (authHeaders.isNotEmpty()) view.loadUrl(target, authHeaders)
        else view.loadUrl(target)
    }

    BackHandler {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack() else onClose()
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
                                "Signed in as $username · in-app browser"
                            !token.isNullOrBlank() ->
                                "Using linked GitHub token · in-app browser"
                            else ->
                                "Not signed in · add GitHub credentials in the app"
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
                    IconButton(
                        onClick = {
                            webView?.let { loadAuthenticated(it, url) }
                        }
                    ) {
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
                    "No GitHub username/token in QuickGitNEXT. Add them under Credentials, " +
                        "or sign in once inside this page (cookies are kept for next time).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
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
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.loadsImagesAutomatically = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        settings.userAgentString = settings.userAgentString + " QuickGitNEXT/1.0"
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            settings.safeBrowsingEnabled = true
                        }
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                                loading = newProgress < 100
                            }

                            override fun onReceivedTitle(view: WebView?, t: String?) {
                                if (!t.isNullOrBlank()) pageTitle = t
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
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val next = request?.url?.toString() ?: return false
                                // Keep github navigation inside the in-app browser.
                                if (next.contains("github.com") || next.contains("githubusercontent.com")) {
                                    view?.let { loadAuthenticated(it, next) }
                                    return true
                                }
                                return false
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
                        loadAuthenticated(this, url)
                    }
                },
                modifier = Modifier.fillMaxSize().weight(1f),
                update = { /* keep instance */ }
            )
        }
    }
}
