package com.quickgit.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.quickgit.app.data.AppUpdateConfig
import com.quickgit.app.data.ColorStyle
import com.quickgit.chrome.theme.SharedThemePicker
import com.quickgit.app.data.PhoneNavMode
import com.quickgit.app.data.WideUiMode
import com.quickgit.app.ui.adaptive.AdaptiveContent
import com.quickgit.app.ui.adaptive.LocalWindowSizeClass
import com.quickgit.app.ui.adaptive.isTabletOrWider
import com.quickgit.app.ui.security.isChromebookDevice
import com.quickgit.app.ui.theme.GitGreen
import com.quickgit.app.viewmodel.SettingsViewModel
import com.quickgit.app.ui.components.BrandLoadingIndicator
import com.quickgit.app.ui.components.AppScreenTitle
import com.quickgit.app.ui.components.FloatingCircleIconButton
import com.quickgit.app.ui.components.isLargePhoneForFloatingNav

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    onBack: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> uri?.let { vm.setReposRoot(it) } }

    Scaffold(topBar = {
        CenterAlignedTopAppBar(
            title = { AppScreenTitle("Settings") },
            navigationIcon = {
                FloatingCircleIconButton(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
            }
        )
    }) { padding ->
        AdaptiveContent(Modifier.padding(padding), fillHeight = false) {
        Column(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Text("Repo storage location", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Where local clones live on disk. Point this at a folder you can also reach with " +
                    "your file manager if you need to copy files into a repo from outside the app — " +
                    "on newer Android versions the default folder is private to QuickGitNEXT and isn't " +
                    "reachable from other apps.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                state.reposRootPath,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Row {
                OutlinedButton(onClick = { folderPicker.launch(null) }) {
                    Text("Choose folder…")
                }
                if (state.reposRootIsUserChosen) {
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { vm.resetReposRoot() }) {
                        Text("Use default")
                    }
                }
            }
            Text(
                "Note: existing local repos won't move automatically — clone or re-clone them again " +
                    "after switching.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )


            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Appearance & layout", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Themes and UI chrome live in one place. Open the picker to search colour styles, " +
                    "browse by mood, and choose navigation layout for this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            val wsc = LocalWindowSizeClass.current
            val isWide = wsc.isTabletOrWider
            val isChromebook = context.isChromebookDevice()
            // Phone-class device (smallest width < 600dp). Decided by the device, not the
            // current window, so a phone rotated to landscape (Medium width) still shows the
            // phone options — including the Chromebook one — instead of the tablet list.
            val isPhoneClass = context.resources.configuration.smallestScreenWidthDp < 600
            val layoutSummary = if (isChromebook || (isWide && !isPhoneClass)) {
                when (state.wideUiMode) {
                    WideUiMode.AUTO -> "Auto layout"
                    WideUiMode.MATERIAL -> "Material (floating nav)"
                    WideUiMode.CHROMEBOOK -> "Chromebook chrome"
                }
            } else {
                when (state.phoneNavMode) {
                    PhoneNavMode.AUTO -> "Auto nav"
                    PhoneNavMode.LARGE -> "Material (floating nav)"
                    PhoneNavMode.COMPACT -> "Material Classic (A11)"
                    PhoneNavMode.CHROME -> "Chrome mode"
                }
            }
            var showAppearancePopup by remember { mutableStateOf(false) }
            OutlinedButton(
                onClick = { showAppearancePopup = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Palette, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Themes & layout")
                    Text(
                        "${state.colorStyle.name.replace('_', ' ')} · $layoutSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (showAppearancePopup) {
                ThemesAndLayoutPopup(
                    selectedTheme = state.colorStyle.name,
                    onThemeSelected = { key ->
                        ColorStyle.entries.firstOrNull { it.name == key }?.let(vm::setColorStyle)
                    },
                    isWideLayout = isChromebook || (isWide && !isPhoneClass),
                    wideUiMode = state.wideUiMode,
                    onWideUiMode = vm::setWideUiMode,
                    phoneNavMode = state.phoneNavMode,
                    onPhoneNavMode = vm::setPhoneNavMode,
                    onDismiss = { showAppearancePopup = false }
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Logs", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "App operation logs for troubleshooting clone, push, and auth issues.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onOpenLogs,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Article, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open logs")
            }

            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("About & updates", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Current version ${state.appVersionName} (${state.appVersionCode}). " +
                    "Checks GitHub Releases on ${AppUpdateConfig.OWNER}/${AppUpdateConfig.REPO} " +
                    "for a newer release. Opens your default browser to download — no in-app install.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            if (state.updateAvailable && state.updateLatestName != null) {
                Text(
                    "New version available: ${state.updateLatestName}",
                    color = GitGreen,
                    style = MaterialTheme.typography.bodyMedium
                )
                state.updateNotes?.takeIf { it.isNotBlank() }?.let { notes ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        notes.take(400) + if (notes.length > 400) "…" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { vm.checkForUpdate() },
                    enabled = !state.updateChecking
                ) {
                    if (state.updateChecking) {
                        BrandLoadingIndicator(size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Default.SystemUpdate, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(if (state.updateChecking) "Checking…" else "Check for updates")
                }
                if (state.updateAvailable) {
                    Button(onClick = {
                        val url = vm.openReleasesPageUrl()
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) { }
                        vm.dismissUpdatePrompt()
                    }) {
                        Text("Download update")
                    }
                }
            }

            state.statusMessage?.let { msg ->
                Spacer(Modifier.height(16.dp))
                Text(
                    msg,
                    color = if (state.isError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
        }

        } // AdaptiveContent
    }
}

/**
 * Single popup that holds both the shared theme catalogue and the device layout radios.
 * Keeps SettingsScreen compact while still exposing the full picker.
 */
@Composable
private fun ThemesAndLayoutPopup(
    selectedTheme: String,
    onThemeSelected: (String) -> Unit,
    isWideLayout: Boolean,
    wideUiMode: WideUiMode,
    onWideUiMode: (WideUiMode) -> Unit,
    phoneNavMode: PhoneNavMode,
    onPhoneNavMode: (PhoneNavMode) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.9f),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Themes & layout",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            "Colour styles and navigation chrome in one place",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onDismiss) { Text("Done") }
                }
                HorizontalDivider()
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("Layout", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    if (isWideLayout) {
                        Text(
                            "Choose chrome for tablets and Chromebooks. " +
                                "Material mode uses the M3 Expressive floating bottom navigation (same as phones and desktop); " +
                                "Chromebook mode uses the top ChromeOS-style toolbar and repo tabs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        val wideOptions = listOf(
                            WideUiMode.AUTO to "Auto (Chromebook / Googlebook → Chromebook UI; 12″+ tablet → Chromebook UI; else NEXT)",
                            WideUiMode.MATERIAL to "Material (M3 Expressive floating nav)",
                            WideUiMode.CHROMEBOOK to "Chromebook mode (top chrome + repo tabs)"
                        )
                        wideOptions.forEach { (mode, label) ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onWideUiMode(mode) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = wideUiMode == mode,
                                    onClick = { onWideUiMode(mode) }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(label, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    } else {
                        Text(
                            "Phone navigation style. Auto picks by screen size. " +
                                "Material uses the M3 Expressive floating bar; Material Classic (A11) uses Android 11-style bottom navigation; " +
                                "Chrome uses the top toolbar with repo tabs and a menu, like tablets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        val phoneOptions = listOf(
                            PhoneNavMode.AUTO to "Auto (large phones + 6–8″ tablets → Material)",
                            PhoneNavMode.LARGE to "Material (floating nav, incl. 6–8″ tablets)",
                            PhoneNavMode.COMPACT to "Material Classic (A11)",
                            PhoneNavMode.CHROME to "Chrome mode (top chrome, repo tabs)"
                        )
                        phoneOptions.forEach { (mode, label) ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onPhoneNavMode(mode) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = phoneNavMode == mode,
                                    onClick = { onPhoneNavMode(mode) }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(label, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 20.dp))
                    SharedThemePicker(
                        selectedTheme = selectedTheme,
                        onThemeSelected = onThemeSelected,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}
