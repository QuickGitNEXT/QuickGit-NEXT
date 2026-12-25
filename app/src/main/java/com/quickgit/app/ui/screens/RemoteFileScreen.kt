package com.quickgit.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.quickgit.app.ui.components.MarkdownOrigin
import com.quickgit.app.ui.components.MarkdownPreview
import com.quickgit.markdown.PreviewCodeToggle
import com.quickgit.shared.markdown.isMarkdownFile
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quickgit.app.ui.components.SyntaxHighlight
import com.quickgit.app.ui.components.FloatingCircleIconButton
import com.quickgit.app.ui.components.BrandLoadingPlaceholder
import com.quickgit.app.ui.components.BrandLoadingIndicator
import com.quickgit.app.ui.components.AppScreenTitle
import com.quickgit.app.ui.components.rememberSyntaxPalette
import com.quickgit.app.viewmodel.RemoteFileViewModel

/** Read-only view of a single file's content, fetched straight from GitHub — no clone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteFileScreen(
    owner: String,
    repo: String,
    ref: String,
    path: String,
    vm: RemoteFileViewModel,
    onBack: () -> Unit,
    onNeedsAuth: () -> Unit
) {
    LaunchedEffect(owner, repo, ref, path) { vm.load(owner, repo, ref, path) }

    val state by vm.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.authRequired) {
        if (state.authRequired) {
            // Consume first so Back from Credentials does not re-open Settings in a loop.
            vm.consumeAuthRequired()
            onNeedsAuth()
        }
    }

    val isMarkdown = isMarkdownFile(path)
    var preview by rememberSaveable(path) { mutableStateOf(isMarkdown) }

    LaunchedEffect(state.error) {
        state.error?.let { snackbarHostState.showSnackbar(it) }
    }

    val baseColor = MaterialTheme.colorScheme.onSurface
    val language = remember(path) { SyntaxHighlight.languageFromPath(path) }
    val palette = rememberSyntaxPalette(baseColor)
    val highlighted = remember(state.content, language, palette) {
        SyntaxHighlight.highlight(state.content ?: "", language, palette)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { AppScreenTitle(path.substringAfterLast('/')) },
                navigationIcon = {
                    FloatingCircleIconButton(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack
                    )
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                state.loading -> BrandLoadingPlaceholder(modifier = Modifier.align(Alignment.Center))
                state.error != null -> {
                    Text(
                        state.error ?: "Couldn't load this file",
                        modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                else -> Column(Modifier.fillMaxSize()) {
                    if (isMarkdown) {
                        PreviewCodeToggle(preview, { preview = it }, Modifier.padding(horizontal = 16.dp))
                    }
                    if (preview) {
                        MarkdownPreview(
                            state.content ?: "",
                            MarkdownOrigin.Remote(owner, repo, ref, path),
                            Modifier.weight(1f).fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = highlighted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}
