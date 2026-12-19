package com.quickgit.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.quickgit.shared.models.GitOpResult
import com.quickgit.app.ui.adaptive.AdaptiveContent
import com.quickgit.app.ui.security.isChromebookDevice
import com.quickgit.app.ui.components.shouldUseChromebookShell
import com.quickgit.app.ui.components.LocalChromeOsShellActive
import com.quickgit.app.ui.components.isTabletInLargeMobileRange
import com.quickgit.app.ui.adaptive.LocalWindowSizeClass
import com.quickgit.app.ui.adaptive.isTabletOrWider
import com.quickgit.app.data.WideUiMode
import androidx.compose.ui.platform.LocalContext
import com.quickgit.app.viewmodel.CloneViewModel
import com.quickgit.app.ui.components.AppScreenTitle
import com.quickgit.app.ui.components.FloatingCircleIconButton
import com.quickgit.app.ui.components.BrandLoadingPlaceholder
import com.quickgit.app.ui.components.ExpressiveTaskOverlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloneScreen(
    vm: CloneViewModel,
    onBack: () -> Unit,
    onCloned: () -> Unit,
    onNeedsAuth: (String) -> Unit,
    onBrowseGitHub: () -> Unit = {}
) {
    var url by remember { mutableStateOf("") }
    val state by vm.state.collectAsState()
    var showBrowseChooser by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isChromebook = context.isChromebookDevice()
    val appPrefs = (context.applicationContext as com.quickgit.app.QuickGitApp).appPreferences
    val wideUiMode by appPrefs.wideUiMode.collectAsState()
    val wsc = LocalWindowSizeClass.current
    val tabletLargeMobile = remember(context) { context.isTabletInLargeMobileRange() }
    // Tablet desktop chrome, real Chromebook, or forced Chromebook mode
    // LocalChromeOsShellActive covers phone Chromebook mode, where the window is Compact.
    val useChromeShell = context.shouldUseChromebookShell(wideUiMode, preferWideChrome = wsc.isTabletOrWider) ||
        LocalChromeOsShellActive.current
    val isTabletChrome = (wsc.isTabletOrWider && !tabletLargeMobile) || useChromeShell || isChromebook

    val destinationPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> uri?.let { vm.onDestinationPicked(it) } }

    // Keep the default destination path in sync with the URL (unless user picked a folder).
    LaunchedEffect(url) {
        vm.previewDefaultDestination(url)
    }

    LaunchedEffect(state.result) {
        when (val r = state.result) {
            is com.quickgit.shared.models.GitOpResult.Success -> { vm.consumeResult(); onCloned() }
            is com.quickgit.shared.models.GitOpResult.AuthRequired -> { vm.consumeResult(); onNeedsAuth(r.remoteUrl) }
            else -> {}
        }
    }

    Scaffold(topBar = {
        CenterAlignedTopAppBar(
            title = { AppScreenTitle("Clone repository") },
            navigationIcon = {
                FloatingCircleIconButton(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
            }
        )
    }) { padding ->
        Box(Modifier.fillMaxSize()) {
        AdaptiveContent(Modifier.padding(padding), fillHeight = false) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
        Column(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("Repository URL") },
                placeholder = { Text("https://github.com/… or https://gerrit…/a/project") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(16.dp))
            Text("Browse repositories", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                if (isTabletChrome)
                    "Pick a repo from GitHub, GitLab, or Gerrit, then come back here to clone."
                else
                    "Browse repos from your connected accounts, then return here to clone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            if (isTabletChrome) {
                // Tablet / Chromebook / Chromebook mode: no "Browse my repos"
                FilledTonalButton(
                    onClick = onBrowseGitHub,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Browse GitHub / GitLab")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { vm.openGerritBrowser() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (state.gerritConnected)
                            "Browse Gerrit projects (${state.gerritHost})"
                        else
                            "Browse Gerrit projects (connect under Credentials)"
                    )
                }
            } else {
                // Phone / large-mobile NEXT only
                FilledTonalButton(
                    onClick = { showBrowseChooser = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Browse my repos")
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Gerrit HTTPS clones use https://host/a/project/path. After you connect under " +
                    "Credentials, QuickGitNEXT applies your HTTP password automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            Text("Clone into", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                if (state.usingDefaultDestination)
                    "Defaults to a folder under your QuickGitNEXT storage location. Optionally pick a different empty folder."
                else
                    "Using the folder you picked. Clear it to fall back to the default location.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            if (state.destinationPath != null) {
                Text(
                    state.destinationPath!!,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
            }
            Row {
                OutlinedButton(onClick = { destinationPicker.launch(null) }) {
                    Text(if (state.usingDefaultDestination) "Choose folder…" else "Choose a different folder…")
                }
                if (!state.usingDefaultDestination) {
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { vm.clearPickedDestination(url) }) {
                        Text("Use default")
                    }
                }
            }
            state.destinationError?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(20.dp))
            Text("History depth", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Shallow clones download less data and use less memory on mobile. Full history is needed for complete git log / blame.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.depth == 1,
                    onClick = { vm.setDepth(1) },
                    label = { Text("Shallow (1)") }
                )
                FilterChip(
                    selected = state.depth == 50,
                    onClick = { vm.setDepth(50) },
                    label = { Text("50 commits") }
                )
                FilterChip(
                    selected = state.depth == 0,
                    onClick = { vm.setDepth(0) },
                    label = { Text("Full history") }
                )
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.clone(url.trim()) },
                enabled = url.isNotBlank() && !state.inProgress,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Clone") }

            val error = state.result as? com.quickgit.shared.models.GitOpResult.Error
            if (error != null) {
                Spacer(Modifier.height(16.dp))
                Text(error.message, color = MaterialTheme.colorScheme.error)
            }
        } // Column
        } // Surface
        } // AdaptiveContent

        ExpressiveTaskOverlay(
            visible = state.inProgress,
            label = state.progressText.ifBlank { "Cloning…" }
        )
        } // Box
    }


    if (showBrowseChooser) {
        AlertDialog(
            onDismissRequest = { showBrowseChooser = false },
            title = { Text("Browse my repos") },
            text = {
                Column {
                    Text(
                        "Choose a host to pick a repository to clone.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = {
                            showBrowseChooser = false
                            onBrowseGitHub()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("GitHub / GitLab") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            showBrowseChooser = false
                            vm.openGerritBrowser()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (state.gerritConnected)
                                "Gerrit (${state.gerritHost})"
                            else
                                "Gerrit (connect under Credentials)"
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBrowseChooser = false }) { Text("Cancel") }
            }
        )
    }

    if (state.showGerritBrowser) {
        AlertDialog(
            onDismissRequest = { vm.closeGerritBrowser() },
            title = { Text("Gerrit projects") },
            text = {
                Column(Modifier.heightIn(max = 420.dp)) {
                    if (state.gerritLoading) {
                        BrandLoadingPlaceholder(
                            label = "Loading projects…",
                            modifier = Modifier.fillMaxWidth().padding(24.dp)
                        )
                    } else if (state.gerritError != null) {
                        Text(state.gerritError!!, color = MaterialTheme.colorScheme.error)
                    } else if (state.gerritProjects.isEmpty()) {
                        Text("No projects found (or none visible to your account).")
                    } else {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            state.gerritProjects.forEach { project ->
                                TextButton(
                                    onClick = {
                                        val cloneUrl = vm.cloneUrlForGerritProject(project.name)
                                        if (cloneUrl != null) {
                                            url = cloneUrl
                                            vm.previewDefaultDestination(cloneUrl)
                                        }
                                        vm.closeGerritBrowser()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(project.name, style = MaterialTheme.typography.bodyLarge)
                                        project.description?.let {
                                            Text(
                                                it,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.closeGerritBrowser() }) { Text("Close") }
            }
        )
    }

}
