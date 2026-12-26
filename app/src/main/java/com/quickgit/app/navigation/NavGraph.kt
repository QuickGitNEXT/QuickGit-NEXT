package com.quickgit.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.quickgit.app.QuickGitApp
import com.quickgit.app.data.PhoneNavMode
import com.quickgit.app.data.WideUiMode
import com.quickgit.shared.models.RepoInfo
import com.quickgit.app.ui.adaptive.LocalWindowSizeClass
import com.quickgit.app.ui.adaptive.isTabletOrWider
import androidx.compose.runtime.CompositionLocalProvider
import com.quickgit.app.ui.components.shouldUseChromebookShell
import com.quickgit.app.ui.components.ChromeOsAppChrome
import com.quickgit.app.ui.components.ChromeOsContentWithWatermark
import com.quickgit.app.ui.components.AppScreenWatermark
import com.quickgit.app.ui.components.ChromeOsPageHeaderController
import com.quickgit.app.ui.components.ChromeOsRepoSectionController
import com.quickgit.app.ui.components.ChromeOsRepoTab
import com.quickgit.app.ui.components.FloatingNavItem
import com.quickgit.app.ui.components.FloatingTabletNavBar
import com.quickgit.chrome.LocalMaterialModeActive
import com.quickgit.chrome.LocalClassicModeActive
import com.quickgit.chrome.ClassicA11BottomNav
import com.quickgit.chrome.classicA11ContentBottomPadding
import com.quickgit.app.ui.components.LocalChromeOsPageHeader
import com.quickgit.app.ui.components.LocalChromeOsShellActive
import com.quickgit.app.ui.components.LocalChromeOsRepoSection
import com.quickgit.app.ui.components.RepoDetailBottomBar
import com.quickgit.app.ui.components.RepoDetailBottomTab
import com.quickgit.app.ui.components.chromeOsDefaultDestinations
import com.quickgit.app.ui.components.isLargePhoneForFloatingNav
import com.quickgit.app.ui.components.usesLargeMobileNextUi
import com.quickgit.app.ui.components.isTabletInLargeMobileRange
import com.quickgit.app.ui.screens.*
import com.quickgit.app.ui.security.isChromebookDevice
import com.quickgit.app.viewmodel.*
import androidx.compose.runtime.collectAsState
import java.io.File

/**
 * Root navigation graph.
 *
 * Navigation chrome:
 * - Chromebook: left [NavigationRail]
 * - Tablet / large phone (> 6.3″ diagonal): floating blurred bottom bar (all destinations)
 * - Smaller phones (≤ 6.3″): original in-screen layout
 *
 * Phone size: [PhoneNavMode]. Tablet/Chromebook chrome: [WideUiMode] (Settings → Layout).
 */
@Composable
fun QuickGitNavGraph() {
    val context = LocalContext.current
    val factory = ViewModelFactory(context.applicationContext as android.app.Application)
    // Shared across Settings + Credentials so the first open pays init cost once and
    // subsequent navigations are instant (no multi-second re-verify on every open).
    val activity = context as ComponentActivity
    val settingsVm: SettingsViewModel = viewModel(viewModelStoreOwner = activity, factory = factory)
    val wsc = LocalWindowSizeClass.current
    val app = context.applicationContext as QuickGitApp
    val phoneNavMode by app.appPreferences.phoneNavMode.collectAsState()
    val wideUiMode by app.appPreferences.wideUiMode.collectAsState()
    val isChromebook = remember(context) { context.isChromebookDevice() }
    // Explicit Chromebook mode on a tablet: always use the ChromeOS top shell (tabs +
    // hamburger menu), never the NEXT floating bottom bar — even for 6–8″ tablets.
    val forceChromeShellOnTablet = wideUiMode == WideUiMode.CHROMEBOOK && wsc.isTabletOrWider
    // Phones + 6–8″ tablets: NEXT floating nav. Larger tablets keep wide chrome.
    val tabletLargeMobile = remember(context, forceChromeShellOnTablet) {
        !forceChromeShellOnTablet && context.isTabletInLargeMobileRange()
    }
    // Phone Chrome mode: phone-class *device* (smallest width < 600dp), not window size.
    // A large phone in landscape reports Medium width, and must not flip back to NEXT /
    // wide chrome just because it was rotated.
    val phoneChromeMode = phoneNavMode == PhoneNavMode.CHROME &&
        context.resources.configuration.smallestScreenWidthDp < 600
    val isLargePhone = when {
        forceChromeShellOnTablet -> false
        phoneChromeMode -> false
        else -> when (phoneNavMode) {
            PhoneNavMode.LARGE -> tabletLargeMobile || !wsc.isTabletOrWider
            PhoneNavMode.COMPACT -> false
            // Only reaches here on a tablet-class device (phone case handled above):
            // tablets pick their chrome through WideUiMode, so this is a no-op.
            PhoneNavMode.CHROME -> false
            PhoneNavMode.AUTO -> tabletLargeMobile || context.usesLargeMobileNextUi()
        }
    }
    // Wide tablet / Chromebook chrome — not for 6–8″ tablets (they use NEXT)
    val preferWideChrome = wsc.isTabletOrWider && !tabletLargeMobile && !isLargePhone
    // Wide UI: tablet floating vs Chromebook top chrome
    // AUTO: Chromebook / Googlebook hardware always → Chromebook shell (tabs = title chrome),
    //       even in a narrow freeform window; tablets ~12″+ also get the shell.
    // Forced CHROMEBOOK mode always uses the shell; forced NEXT opts out.
    val useChromeOsShell = when {
        wideUiMode == WideUiMode.MATERIAL -> false
        wideUiMode == WideUiMode.CHROMEBOOK -> true
        // Hardware Chromebook / Googlebook: always top chrome (never NEXT floating nav).
        isChromebook -> true
        // Phone Chrome mode: same top shell, regardless of window size class.
        phoneChromeMode -> true
        else -> context.shouldUseChromebookShell(wideUiMode, preferWideChrome)
    }
    val useRail = false
    // Floating navbar: large phones; tablets when not using ChromeOS shell
    val useFloatingBar =
        !useRail && !useChromeOsShell && (isLargePhone || (preferWideChrome && !useChromeOsShell))
    val floatingBarCompact = isLargePhone
    val isDesktopLayout = preferWideChrome || useChromeOsShell
    // Browser-style tabs: each starts on the repo list; + opens another list tab
    var chromeNextTabId by remember { mutableLongStateOf(2L) }
    val chromeRepoTabs = remember {
        mutableStateListOf(ChromeOsRepoTab(id = 1L, title = "Repos", path = null))
    }
    var chromeActiveTabId by remember { mutableLongStateOf(1L) }
    val chromeRepoSection = remember { ChromeOsRepoSectionController() }
    val chromePageHeader = remember { ChromeOsPageHeaderController() }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    // Chromebook tab strip: show "Repos" when the active tab is on the repository list.
    androidx.compose.runtime.LaunchedEffect(currentRoute, chromeActiveTabId) {
        if (currentRoute == Dest.REPO_LIST) {
            val idx = chromeRepoTabs.indexOfFirst { it.id == chromeActiveTabId }
            if (idx >= 0 && chromeRepoTabs[idx].path == null && chromeRepoTabs[idx].title != "Repos") {
                chromeRepoTabs[idx] = chromeRepoTabs[idx].copy(title = "Repos")
            }
        }
    }
    // Tablets: hide app nav on repo detail. Large phones: hide on detail + Files/Branches/PRs/Actions
    // and show the compact repo sub-nav bar instead.
    val onRepoDetailRoute = currentRoute?.startsWith("repo_detail") == true
    val largePhoneRepoSubRoute = isLargePhone && currentRoute != null && (
        currentRoute.startsWith("repo_detail/") ||
        currentRoute.startsWith("files/") ||
        currentRoute.startsWith("branches/") ||
        currentRoute.startsWith("issues/") ||
        currentRoute.startsWith("pull_requests/") ||
        currentRoute.startsWith("workflows/") ||
        currentRoute.startsWith("releases/")
    )
    val hideFloatingBarOnRepoDetail =
        useFloatingBar && (largePhoneRepoSubRoute || (onRepoDetailRoute && !isLargePhone))

    fun repoPathFromCurrentRoute(): String? {
        // Use nav arguments — destination.route is the template (e.g. files/{repoPath}),
        // not the concrete path, which caused RepositoryNotFoundException: /{repoPath}.
        val encoded = navBackStackEntry?.arguments?.getString("repoPath") ?: return null
        if (encoded.isBlank() || '{' in encoded || '}' in encoded) return null
        return Dest.decode(encoded)
    }

    fun openRepoInChromeTab(path: String, title: String? = null) {
        val name = title ?: File(path).name.ifBlank { path.substringAfterLast('/') }
        val idx = chromeRepoTabs.indexOfFirst { it.id == chromeActiveTabId }
        if (idx >= 0) {
            chromeRepoTabs[idx] = chromeRepoTabs[idx].copy(path = path, title = name)
        } else {
            val id = chromeNextTabId
            chromeNextTabId = id + 1
            chromeRepoTabs.add(ChromeOsRepoTab(id = id, title = name, path = path))
            chromeActiveTabId = id
        }
        navController.navigate(Dest.repoDetail(path)) {
            launchSingleTop = true
        }
    }

    fun selectChromeBrowserTab(tabId: Long) {
        val tab = chromeRepoTabs.find { it.id == tabId } ?: return
        chromeActiveTabId = tabId
        chromeRepoSection.deactivate()
        chromePageHeader.clear()
        val tabPath = tab.path
        if (tabPath != null) {
            navController.navigate(Dest.repoDetail(tabPath)) {
                launchSingleTop = true
                popUpTo(Dest.REPO_LIST) { inclusive = false }
            }
        } else {
            navController.navigate(Dest.REPO_LIST) {
                launchSingleTop = true
                popUpTo(Dest.REPO_LIST) { inclusive = false }
            }
        }
    }

    fun newChromeBrowserTab() {
        val id = chromeNextTabId
        chromeNextTabId = id + 1
        chromeRepoTabs.add(ChromeOsRepoTab(id = id, title = "Repos", path = null))
        chromeActiveTabId = id
        chromeRepoSection.deactivate()
        chromePageHeader.clear()
        navController.navigate(Dest.REPO_LIST) {
            launchSingleTop = true
            popUpTo(Dest.REPO_LIST) { inclusive = false }
        }
    }

    fun closeChromeBrowserTab(tabId: Long) {
        val idx = chromeRepoTabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        // Keep at least one tab
        if (chromeRepoTabs.size <= 1) {
            chromeRepoTabs[0] = chromeRepoTabs[0].copy(title = "Repos", path = null)
            chromeActiveTabId = chromeRepoTabs[0].id
            chromeRepoSection.deactivate()
            navController.popBackStack(Dest.REPO_LIST, inclusive = false)
            return
        }
        chromeRepoTabs.removeAt(idx)
        if (chromeActiveTabId == tabId) {
            val next = chromeRepoTabs.getOrNull(idx) ?: chromeRepoTabs.getOrNull(idx - 1)
            if (next != null) {
                selectChromeBrowserTab(next.id)
            }
        }
    }

    fun closeChromeRepoTab(path: String) {
        val tab = chromeRepoTabs.find { it.path == path } ?: return
        closeChromeBrowserTab(tab.id)
    }

    fun selectedRepoTab(): RepoDetailBottomTab? = when {
        currentRoute?.startsWith("files/") == true -> RepoDetailBottomTab.Files
        currentRoute?.startsWith("branches/") == true -> RepoDetailBottomTab.Branches
        currentRoute?.startsWith("pull_requests/") == true -> RepoDetailBottomTab.PullRequests
        currentRoute?.startsWith("workflows/") == true -> RepoDetailBottomTab.Actions
        currentRoute?.startsWith("releases/") == true -> RepoDetailBottomTab.Releases
        else -> null // repo_detail / issues
    }

    fun isSelected(prefix: String): Boolean {
        return currentRoute == prefix || currentRoute?.startsWith(prefix) == true
    }

    @Composable
    fun NavContent() {
        NavHost(
            navController = navController,
            startDestination = Dest.REPO_LIST,
            modifier = Modifier.fillMaxSize(),
            // Snappy tab switches for the floating bottom bar (phones ≥ 6.3" / tablets).
            enterTransition = { fadeIn(animationSpec = tween(80)) },
            exitTransition = { fadeOut(animationSpec = tween(60)) },
            popEnterTransition = { fadeIn(animationSpec = tween(80)) },
            popExitTransition = { fadeOut(animationSpec = tween(60)) }
        ) {

        composable(Dest.REPO_LIST) {
            val vm: RepoListViewModel = viewModel(factory = factory)
            RepoListScreen(
                vm = vm,
                onOpenRepo = { repo: RepoInfo ->
                    if (useChromeOsShell) openRepoInChromeTab(repo.localPath, repo.name)
                    else navController.navigate(Dest.repoDetail(repo.localPath))
                },
                onClone = { navController.navigate(Dest.CLONE) },
                onBrowseGitHub = { navController.navigate(Dest.BROWSE_GITHUB) },
                onOpenProfile = { navController.navigate(Dest.profile()) },
                onSearchPeople = { navController.navigate(Dest.USER_SEARCH) },
                onSettings = { navController.navigate(Dest.SETTINGS) { launchSingleTop = true } },
                onCredentials = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } },
                isDesktopLayout = isDesktopLayout,
                useFloatingNav = useFloatingBar,
                isChromebookLayout = useChromeOsShell
            )
        }





        composable(Dest.USER_SEARCH) {
            val vm: UserSearchViewModel = viewModel(factory = factory)
            UserSearchScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onUserClick = { login -> navController.navigate(Dest.profile(login)) },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } }
            )
        }

        composable(Dest.PROFILE_SELF) {
            val vm: ProfileViewModel = viewModel(factory = factory)
            ProfileScreen(
                vm = vm,
                login = null,
                onBack = { navController.popBackStack() },
                onOpenUser = { login -> navController.navigate(Dest.profile(login)) },
                onCloneRepo = { navController.navigate(Dest.CLONE) },
                onOpenRepo = { repo ->
                    navController.navigate(Dest.remoteBrowse(repo.ownerLogin, repo.name, repo.defaultBranch))
                },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } },
                onOpenCredentials = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } },
                // Search lives on the main floating nav bar, not under Profile.
                onSearchPeople = null
            )
        }

        composable(
            Dest.PROFILE_USER,
            arguments = listOf(navArgument("login") { type = NavType.StringType })
        ) { backStackEntry ->
            val login = Dest.decode(backStackEntry.arguments!!.getString("login")!!)
            val vm: ProfileViewModel = viewModel(factory = factory)
            ProfileScreen(
                vm = vm,
                login = login,
                onBack = { navController.popBackStack() },
                onOpenUser = { other -> navController.navigate(Dest.profile(other)) },
                onCloneRepo = { navController.navigate(Dest.CLONE) },
                onOpenRepo = { repo ->
                    navController.navigate(Dest.remoteBrowse(repo.ownerLogin, repo.name, repo.defaultBranch))
                },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } }
            )
        }

        composable(
            Dest.REMOTE_BROWSE,
            arguments = listOf(
                navArgument("owner") { type = NavType.StringType },
                navArgument("repo") { type = NavType.StringType },
                navArgument("ref") { type = NavType.StringType },
                navArgument("path") {
                    type = NavType.StringType
                    defaultValue = ""
                    nullable = true
                }
            )
        ) { backStackEntry ->
            val owner = Dest.decode(backStackEntry.arguments!!.getString("owner")!!)
            val repo = Dest.decode(backStackEntry.arguments!!.getString("repo")!!)
            val ref = Dest.decode(backStackEntry.arguments!!.getString("ref")!!)
            val path = Dest.decode(backStackEntry.arguments?.getString("path").orEmpty())
            val vm: RemoteBrowseViewModel = viewModel(factory = factory)
            RemoteBrowseScreen(
                owner = owner,
                repo = repo,
                ref = ref,
                path = path,
                vm = vm,
                onBack = { navController.popBackStack() },
                // Open the file at whatever branch / commit the browser is currently on.
                onOpenFile = { filePath, currentRef ->
                    navController.navigate(Dest.remoteFile(owner, repo, currentRef, filePath))
                },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } }
            )
        }

        composable(
            Dest.REMOTE_FILE,
            arguments = listOf(
                navArgument("owner") { type = NavType.StringType },
                navArgument("repo") { type = NavType.StringType },
                navArgument("ref") { type = NavType.StringType },
                navArgument("path") {
                    type = NavType.StringType
                    defaultValue = ""
                    nullable = true
                }
            )
        ) { backStackEntry ->
            val owner = Dest.decode(backStackEntry.arguments!!.getString("owner")!!)
            val repo = Dest.decode(backStackEntry.arguments!!.getString("repo")!!)
            val ref = Dest.decode(backStackEntry.arguments!!.getString("ref")!!)
            val path = Dest.decode(backStackEntry.arguments?.getString("path").orEmpty())
            val vm: RemoteFileViewModel = viewModel(factory = factory)
            RemoteFileScreen(
                owner = owner,
                repo = repo,
                ref = ref,
                path = path,
                vm = vm,
                onBack = { navController.popBackStack() },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } }
            )
        }

        composable(Dest.LOGS) {
            val vm: LogsViewModel = viewModel(factory = factory)
            LogsScreen(vm = vm, onBack = { navController.popBackStack() })
        }

        composable(Dest.CLONE) {
            val vm: CloneViewModel = viewModel(factory = factory)
            CloneScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onCloned = { navController.popBackStack() },
                onNeedsAuth = { url -> navController.navigate(Dest.SETTINGS) { launchSingleTop = true } },
                onBrowseGitHub = { navController.navigate(Dest.BROWSE_GITHUB) }
            )
        }

        composable(Dest.BROWSE_GITHUB) {
            val vm: BrowseGitHubViewModel = viewModel(factory = factory)
            BrowseGitHubScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onCloned = {
                    navController.popBackStack(Dest.REPO_LIST, inclusive = false)
                },
                // Search results can be opened read-only (branch / commit picker included).
                onOpenCode = { repo ->
                    navController.navigate(Dest.remoteBrowse(repo.ownerLogin, repo.name, repo.defaultBranch))
                },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } }
            )
        }

        composable(Dest.SETTINGS) {
            // Reuse activity-scoped SettingsViewModel (same as Credentials) so opening
            // Settings does not re-run encrypted-store init and freeze the UI ~2s.
            SettingsScreen(
                vm = settingsVm,
                onBack = { navController.popBackStack() },
                onOpenLogs = { navController.navigate(Dest.LOGS) { launchSingleTop = true } }
            )
        }

        composable(Dest.CREDENTIALS) {
            val vm = settingsVm
            CredentialsScreen(vm = vm, onBack = { navController.popBackStack() })
        }

        composable(
            Dest.REPO_DETAIL,
            arguments = listOf(navArgument("repoPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val vm: RepoDetailViewModel = viewModel(factory = factory)
            androidx.compose.runtime.LaunchedEffect(repoPath) { vm.init(repoPath) }
            RepoDetailScreen(
                repoPath = repoPath,
                repoName = repoPath.substringAfterLast('/'),
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenDiff = { filePath, mode -> navController.navigate(Dest.diff(repoPath, filePath, mode)) },
                onOpenFile = { filePath -> navController.navigate(Dest.editor(repoPath, filePath)) },
                onOpenHistory = { navController.navigate(Dest.history(repoPath)) },
                onOpenBranches = { navController.navigate(Dest.branches(repoPath)) },
                onOpenFiles = { navController.navigate(Dest.files(repoPath)) },
                onOpenPullRequests = { navController.navigate(Dest.pullRequests(repoPath)) },
                onOpenIssues = { navController.navigate(Dest.issues(repoPath)) },
                onOpenWorkflows = { navController.navigate(Dest.workflows(repoPath)) },
                onOpenReleases = { navController.navigate(Dest.releases(repoPath)) },
                onConflicts = { navController.navigate(Dest.merge(repoPath)) },
                onNeedsAuth = { _ -> navController.navigate(Dest.SETTINGS) { launchSingleTop = true } }
            )
        }





        composable(
            Dest.HISTORY,
            arguments = listOf(navArgument("repoPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val vm: HistoryViewModel = viewModel(factory = factory)
            HistoryScreen(
                repoPath = repoPath,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenCommitDiff = { filePath, commitId ->
                    navController.navigate(Dest.diff(repoPath, filePath, "commit:$commitId"))
                },
                onBrowseTreeAtCommit = { commitId ->
                    navController.navigate(Dest.commitTree(repoPath, commitId))
                },
                onBrowseTreeBefore = { parentId ->
                    navController.navigate(Dest.commitTree(repoPath, parentId))
                }
            )
        }

        composable(
            Dest.BRANCHES,
            arguments = listOf(navArgument("repoPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val vm: BranchesViewModel = viewModel(factory = factory)
            BranchesScreen(
                repoPath = repoPath,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenIssues = { navController.navigate(Dest.issues(repoPath)) { launchSingleTop = true } }
            )
        }

        composable(
            Dest.FILES,
            arguments = listOf(navArgument("repoPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val vm: FilesViewModel = viewModel(factory = factory)
            FilesScreen(
                repoPath = repoPath,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenFile = { filePath -> navController.navigate(Dest.editor(repoPath, filePath)) },
                onOpenHistory = { navController.navigate(Dest.history(repoPath)) }
            )
        }

        composable(
            Dest.EDITOR,
            arguments = listOf(
                navArgument("repoPath") { type = NavType.StringType },
                navArgument("filePath") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val filePath = Dest.decode(backStackEntry.arguments!!.getString("filePath")!!)
            val vm: EditorViewModel = viewModel(factory = factory)
            EditorScreen(
                repoPath = repoPath,
                relativePath = filePath,
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            Dest.DIFF,
            arguments = listOf(
                navArgument("repoPath") { type = NavType.StringType },
                navArgument("filePath") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val filePath = Dest.decode(backStackEntry.arguments!!.getString("filePath")!!)
            val mode = Dest.decode(backStackEntry.arguments!!.getString("mode")!!)
            val vm: DiffViewModel = viewModel(factory = factory)
            DiffScreen(repoPath = repoPath, filePath = filePath, mode = mode, vm = vm, onBack = { navController.popBackStack() })
        }

        composable(
            Dest.COMMIT_TREE,
            arguments = listOf(
                navArgument("repoPath") { type = NavType.StringType },
                navArgument("commitId") { type = NavType.StringType },
                navArgument("path") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val commitId = Dest.decode(backStackEntry.arguments!!.getString("commitId")!!)
            val path = Dest.decode(backStackEntry.arguments?.getString("path") ?: "")
            val vm: CommitTreeViewModel = viewModel(factory = factory)
            CommitTreeScreen(
                repoPath = repoPath,
                commitId = commitId,
                initialPath = path,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenFile = { filePath ->
                    navController.navigate(Dest.commitFile(repoPath, commitId, filePath))
                },
                onNavigateDir = { dirPath ->
                    navController.navigate(Dest.commitTree(repoPath, commitId, dirPath)) {
                        // Replace so back stack doesn't grow unboundedly for deep trees
                        popUpTo(Dest.COMMIT_TREE) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            Dest.COMMIT_FILE,
            arguments = listOf(
                navArgument("repoPath") { type = NavType.StringType },
                navArgument("commitId") { type = NavType.StringType },
                navArgument("path") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val commitId = Dest.decode(backStackEntry.arguments!!.getString("commitId")!!)
            val filePath = Dest.decode(backStackEntry.arguments?.getString("path") ?: "")
            val vm: CommitFileViewModel = viewModel(factory = factory)
            CommitFileScreen(
                repoPath = repoPath,
                commitId = commitId,
                filePath = filePath,
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            Dest.MERGE,
            arguments = listOf(navArgument("repoPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val vm: MergeViewModel = viewModel(factory = factory)
            MergeScreen(
                repoPath = repoPath,
                vm = vm,
                onBack = { navController.popBackStack() },
                onFinished = { navController.popBackStack() }
            )
        }

        composable(
            Dest.ISSUES,
            arguments = listOf(navArgument("repoPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val vm: IssuesViewModel = viewModel(factory = factory)
            androidx.compose.runtime.LaunchedEffect(repoPath) { vm.init(repoPath) }
            IssuesScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } }
            )
        }

        composable(
            Dest.WORKFLOWS,
            arguments = listOf(navArgument("repoPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val vm: WorkflowsViewModel = viewModel(factory = factory)
            androidx.compose.runtime.LaunchedEffect(repoPath) { vm.init(repoPath) }
            WorkflowsScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } },
                repoPath = repoPath,
                showReleasesTab = false,
                onOpenIssues = { navController.navigate(Dest.issues(repoPath)) { launchSingleTop = true } }
            )
        }

        composable(
            Dest.RELEASES,
            arguments = listOf(navArgument("repoPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val vm: ReleasesViewModel = viewModel(factory = factory)
            androidx.compose.runtime.LaunchedEffect(repoPath) { vm.init(repoPath) }
            ReleasesScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } },
                onOpenIssues = { navController.navigate(Dest.issues(repoPath)) { launchSingleTop = true } }
            )
        }

        composable(
            Dest.PULL_REQUESTS,
            arguments = listOf(navArgument("repoPath") { type = NavType.StringType })
        ) { backStackEntry ->
            val repoPath = Dest.decode(backStackEntry.arguments!!.getString("repoPath")!!)
            val vm: PullRequestsViewModel = viewModel(factory = factory)
            androidx.compose.runtime.LaunchedEffect(repoPath) { vm.init(repoPath) }
            PullRequestsScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onNeedsAuth = { navController.navigate(Dest.CREDENTIALS) { launchSingleTop = true } },
                onOpenIssues = { navController.navigate(Dest.issues(repoPath)) { launchSingleTop = true } }
            )
        }


        }
    }

    /** Bottom-bar style navigate: reuse back stack entries and avoid deep stacks. */
    fun tabNavigate(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
            popUpTo(Dest.REPO_LIST) {
                saveState = true
            }
        }
    }

        fun navItems(
        includeBrowse: Boolean = true,
        includeUsers: Boolean = true,
        includeCreds: Boolean = true
    ): List<FloatingNavItem> {
        val items = mutableListOf(
            FloatingNavItem(
                icon = Icons.Default.Folder,
                label = "Repos",
                selected = isSelected(Dest.REPO_LIST) ||
                    isSelected("repo_detail") || isSelected("history") ||
                    isSelected("branches") || isSelected("diff") ||
                    isSelected("merge") || isSelected("files") ||
                    isSelected("editor") || isSelected("pull_requests") ||
                    isSelected("issues") || isSelected("workflows") ||
                    isSelected("releases")
            ) {
                tabNavigate(Dest.REPO_LIST)
            },
            FloatingNavItem(
                icon = Icons.Default.CloudDownload,
                label = "Clone",
                // Clone stays selected when browsing was opened from Clone on large phones.
                selected = isSelected(Dest.CLONE) ||
                    (!includeBrowse && (isSelected(Dest.BROWSE_GITHUB) ||
                        isSelected("remote_browse") || isSelected("remote_file")))
            ) {
                tabNavigate(Dest.CLONE)
            },
        )
        if (includeBrowse) {
            items += FloatingNavItem(
                icon = Icons.Default.TravelExplore,
                label = "Browse",
                selected = isSelected(Dest.BROWSE_GITHUB) ||
                    isSelected("remote_browse") || isSelected("remote_file")
            ) {
                tabNavigate(Dest.BROWSE_GITHUB)
            }
        }
        items += FloatingNavItem(
            icon = Icons.Default.Person,
            label = "Profiles",
            selected = isSelected(Dest.PROFILE_SELF) || isSelected("profile/")
        ) {
            tabNavigate(Dest.profile())
        }
        if (includeUsers) {
            items += FloatingNavItem(
                icon = Icons.Default.Search,
                label = "Search",
                selected = isSelected(Dest.USER_SEARCH)
            ) {
                tabNavigate(Dest.USER_SEARCH)
            }
        }
        if (includeCreds) {
            items += FloatingNavItem(
                icon = Icons.Default.Key,
                label = "Creds",
                selected = isSelected(Dest.CREDENTIALS)
            ) {
                tabNavigate(Dest.CREDENTIALS)
            }
        }
        items += FloatingNavItem(
            icon = Icons.Default.Settings,
            label = "Settings",
            // Logs is a sub-page of Settings.
            selected = isSelected(Dest.SETTINGS) || isSelected(Dest.LOGS)
        ) {
            tabNavigate(Dest.SETTINGS)
        }
        return items
    }

    when {
        // Chromebook shell: real Chromebook / Googlebook hardware, or tablet Chromebook mode.
        // Always use compact chrome: the tab strip is the title bar; Home + ☰ sit on the right;
        // app destinations live in the hamburger (no separate chip row under a title band).
        useChromeOsShell -> {
            val compactChromeForTablet = true
            CompositionLocalProvider(
                LocalChromeOsRepoSection provides chromeRepoSection,
                LocalChromeOsPageHeader provides chromePageHeader,
                LocalChromeOsShellActive provides true
            ) {
                // Googlebook / hardware Chromebook: no top safe-drawing inset so the
                // tab strip sits flush as the unified title bar (Chrome-style). System
                // caption color is matched in Theme via TaskDescription background.
                // Tablets / phone chrome still pad under multi-window pills / notches.
                val chromeRootMod = Modifier.fillMaxSize().then(
                    when {
                        isChromebook -> Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                        )
                        phoneChromeMode -> Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal +
                                    WindowInsetsSides.Bottom
                            )
                        )
                        else -> Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                            )
                        )
                    }
                )
                Box(chromeRootMod) {
                    ChromeOsAppChrome(
                        destinations = chromeOsDefaultDestinations(
                            selectedRoute = currentRoute,
                            onRepos = {
                                chromeRepoSection.deactivate()
                                chromePageHeader.clear()
                                val idx = chromeRepoTabs.indexOfFirst { it.id == chromeActiveTabId }
                                if (idx >= 0) {
                                    chromeRepoTabs[idx] = chromeRepoTabs[idx].copy(title = "Repos", path = null)
                                }
                                navController.navigate(Dest.REPO_LIST) {
                                    launchSingleTop = true
                                    popUpTo(Dest.REPO_LIST) { inclusive = false }
                                }
                            },
                            onClone = {
                                chromeRepoSection.deactivate()
                                navController.navigate(Dest.CLONE) { launchSingleTop = true }
                            },
                            onBrowse = {
                                chromeRepoSection.deactivate()
                                navController.navigate(Dest.BROWSE_GITHUB) { launchSingleTop = true }
                            },
                            onSearch = {
                                chromeRepoSection.deactivate()
                                navController.navigate(Dest.USER_SEARCH) { launchSingleTop = true }
                            },
                            onProfiles = {
                                chromeRepoSection.deactivate()
                                navController.navigate(Dest.profile()) { launchSingleTop = true }
                            },
                            onSettings = {
                                chromeRepoSection.deactivate()
                                navController.navigate(Dest.SETTINGS) { launchSingleTop = true }
                            }
                        ),
                        repoTabs = chromeRepoTabs.toList(),
                        activeTabId = chromeActiveTabId,
                        onSelectTab = { id -> selectChromeBrowserTab(id) },
                        onCloseTab = { id -> closeChromeBrowserTab(id) },
                        onNewTab = { newChromeBrowserTab() },
                        compactForTablet = compactChromeForTablet,
                        phoneLayout = phoneChromeMode,
                        onHome = {
                            chromeRepoSection.deactivate()
                            chromePageHeader.clear()
                            val idx = chromeRepoTabs.indexOfFirst { it.id == chromeActiveTabId }
                            if (idx >= 0) {
                                chromeRepoTabs[idx] = chromeRepoTabs[idx].copy(
                                    title = "Repos",
                                    path = null
                                )
                            }
                            navController.navigate(Dest.REPO_LIST) {
                                launchSingleTop = true
                                popUpTo(Dest.REPO_LIST) { inclusive = false }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        NavContent()
                    }
                }
            }
        }
        // Optional left NavigationRail (disabled by default).
        useRail -> {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                    val items = navItems(includeBrowse = true, includeUsers = true)
                    val bottomLabels = setOf("Creds", "Settings")
                    items.filter { it.label !in bottomLabels }.forEach { item ->
                        RailItem(item.icon, item.label, item.selected, item.onClick)
                    }
                    Spacer(Modifier.weight(1f))
                    items.filter { it.label in bottomLabels }.forEach { item ->
                        RailItem(item.icon, item.label, item.selected, item.onClick)
                    }
                }
                VerticalDivider()
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    NavContent()
                    AppScreenWatermark()
                }
            }
        }
        // Android tablets / large phones: Material (M3 Expressive) floating bottom bar.
        useFloatingBar -> {
            // Tablets: clear status / caption bar (multi-window pill). Large phones: keep edge-to-edge.
            val floatingRootMod = Modifier.fillMaxSize().then(
                if (!isLargePhone) {
                    Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                } else {
                    Modifier
                }
            )
            CompositionLocalProvider(LocalMaterialModeActive provides true) {
            Box(floatingRootMod) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(
                            bottom = when {
                                largePhoneRepoSubRoute -> 88.dp
                                hideFloatingBarOnRepoDetail -> 0.dp
                                else -> 88.dp // Material M3E bar height
                            }
                        )
                ) {
                    NavContent()
                }
                if (!hideFloatingBarOnRepoDetail) {
                    FloatingTabletNavBar(
                        // Large phones: drop Browse from the bar.
                        // Search is always on the main floating bar (Repos, Clone, Profiles, Settings, Search).
                        // Always compact so size matches RepoDetailBottomBar.
                        items = navItems(
                            includeBrowse = !isLargePhone,
                            includeUsers = true,
                            // Large phones: credentials live under Profile only.
                            includeCreds = !isLargePhone
                        ),
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .wrapContentHeight()
                    )
                } else if (largePhoneRepoSubRoute) {
                    val path = repoPathFromCurrentRoute()
                    if (path != null) {
                        RepoDetailBottomBar(
                            selected = selectedRepoTab(),
                            onFiles = {
                                navController.navigate(Dest.files(path)) {
                                    launchSingleTop = true
                                    popUpTo(Dest.repoDetail(path)) { inclusive = false }
                                }
                            },
                            onBranches = {
                                navController.navigate(Dest.branches(path)) {
                                    launchSingleTop = true
                                    popUpTo(Dest.repoDetail(path)) { inclusive = false }
                                }
                            },
                            onPullRequests = {
                                navController.navigate(Dest.pullRequests(path)) {
                                    launchSingleTop = true
                                    popUpTo(Dest.repoDetail(path)) { inclusive = false }
                                }
                            },
                            onActions = {
                                navController.navigate(Dest.workflows(path)) {
                                    launchSingleTop = true
                                    popUpTo(Dest.repoDetail(path)) { inclusive = false }
                                }
                            },
                            onReleases = {
                                navController.navigate(Dest.releases(path)) {
                                    launchSingleTop = true
                                    popUpTo(Dest.repoDetail(path)) { inclusive = false }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .wrapContentHeight()
                        )
                    }
                }
                AppScreenWatermark()
            }
            } // Material mode CompositionLocalProvider
        }
        else -> {
            // Material Classic (A11): Android 11-style fixed bottom navigation on phones.
            // Tablets/desktop without floating bar keep content-only chrome.
            val classicPhone = context.resources.configuration.smallestScreenWidthDp < 600
            if (classicPhone) {
                CompositionLocalProvider(LocalClassicModeActive provides true) {
                    val contentBottom = classicA11ContentBottomPadding()
                    Box(Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(bottom = contentBottom)
                        ) {
                            NavContent()
                        }
                        // Surface extends into the nav-bar inset; tabs sit above it.
                        ClassicA11BottomNav(
                            items = navItems(
                                includeBrowse = false,
                                includeUsers = false,
                                includeCreds = false
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        )
                        AppScreenWatermark()
                    }
                }
            } else {
                Box(Modifier.fillMaxSize()) {
                    NavContent()
                    AppScreenWatermark()
                }
            }
        }
    }
}


@Composable
private fun RailItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label) }
    )
}
