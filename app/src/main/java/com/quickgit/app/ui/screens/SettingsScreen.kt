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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.quickgit.app.data.AppUpdateConfig
import com.quickgit.app.data.ColorStyle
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
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Themes apply to Classic, NEXT, Chrome, and Chromebook. " +
                    "Accent follows Material You. Named themes use their light/dark pair from system setting. " +
                    "AMOLED stays pure black.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            val themeOptions = listOf(
                ColorStyle.ACCENT to "Accent colour (Material You / system)",
                ColorStyle.AMOLED to "AMOLED black",
                ColorStyle.BLUE to "Blue",
                ColorStyle.SOLARIZED to "Solarized",
                ColorStyle.NORD to "Nord",
                ColorStyle.DRACULA to "Dracula",
                ColorStyle.CATPPUCCIN to "Catppuccin",
                ColorStyle.GRUVBOX to "Gruvbox",
                ColorStyle.TOKYO_NIGHT to "Tokyo Night",
                ColorStyle.ONE_DARK to "One Dark",
                ColorStyle.ROSE_PINE to "Rosé Pine",
                ColorStyle.EVERFOREST to "Everforest",
                ColorStyle.KANAGAWA to "Kanagawa",
                ColorStyle.MONOKAI to "Monokai",
                ColorStyle.GITHUB to "GitHub",
                ColorStyle.AYU to "Ayu",
                ColorStyle.NIGHT_OWL to "Night Owl",
                ColorStyle.SYNTHWAVE to "Synthwave '84",
                ColorStyle.PALENIGHT to "Material Palenight",
                ColorStyle.COBALT2 to "Cobalt2",
                ColorStyle.HORIZON to "Horizon",
                ColorStyle.ZENBURN to "Zenburn",
                ColorStyle.ICEBERG to "Iceberg",
                ColorStyle.POIMANDRES to "Poimandres",
                ColorStyle.OXOCARBON to "Oxocarbon",
                ColorStyle.FLEXOKI to "Flexoki",
                ColorStyle.TOMORROW to "Tomorrow",
                ColorStyle.SHADES_OF_PURPLE to "Shades of Purple"
            )
            var themeMenuOpen by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { themeMenuOpen = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        themeOptions.firstOrNull { it.first == state.colorStyle }?.second ?: "Theme",
                        Modifier.weight(1f)
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose theme")
                }
                DropdownMenu(
                    expanded = themeMenuOpen,
                    onDismissRequest = { themeMenuOpen = false }
                ) {
                    themeOptions.forEach { (style, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                themeMenuOpen = false
                                vm.setColorStyle(style)
                            },
                            trailingIcon = if (style == state.colorStyle) {
                                { Icon(Icons.Default.Check, contentDescription = "Selected") }
                            } else null
                        )
                    }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Layout", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            val wsc = LocalWindowSizeClass.current
            val isWide = wsc.isTabletOrWider
            val isChromebook = context.isChromebookDevice()
            // Phone-class device (smallest width < 600dp). Decided by the device, not the
            // current window, so a phone rotated to landscape (Medium width) still shows the
            // phone options — including the Chromebook one — instead of the tablet list.
            val isPhoneClass = context.resources.configuration.smallestScreenWidthDp < 600
            if (isChromebook || (isWide && !isPhoneClass)) {
                Text(
                    "Choose chrome for tablets and Chromebooks. " +
                        "NEXT mode uses the floating bottom navigation (same as phones and desktop); " +
                        "Chromebook mode uses the top ChromeOS-style toolbar and repo tabs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                val wideOptions = listOf(
                    WideUiMode.AUTO to "Auto (Chromebook / Googlebook → Chromebook UI; 12″+ tablet → Chromebook UI; else NEXT)",
                    WideUiMode.NEXT to "NEXT mode (floating nav)",
                    WideUiMode.CHROMEBOOK to "Chromebook mode (top chrome + repo tabs)"
                )
                wideOptions.forEach { (mode, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.setWideUiMode(mode) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.wideUiMode == mode,
                            onClick = { vm.setWideUiMode(mode) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            } else {
                Text(
                    "Phone navigation style. Auto picks by screen size. " +
                        "NEXT uses the floating bottom bar; Classic uses the original phone chrome; " +
                        "Chrome uses the top toolbar with repo tabs and a menu, like tablets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                val phoneOptions = listOf(
                    PhoneNavMode.AUTO to "Auto (large phones + 6–8″ tablets → NEXT)",
                    PhoneNavMode.LARGE to "NEXT (floating nav, incl. 6–8″ tablets)",
                    PhoneNavMode.COMPACT to "Classic",
                    PhoneNavMode.CHROME to "Chrome mode (top chrome, repo tabs)"
                )
                phoneOptions.forEach { (mode, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.setPhoneNavMode(mode) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.phoneNavMode == mode,
                            onClick = { vm.setPhoneNavMode(mode) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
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
