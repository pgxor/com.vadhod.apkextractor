package com.vadhod.apkextractor

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.vadhod.apkextractor.core.design.theme.VadhodTheme
import com.vadhod.apkextractor.core.design.theme.isDarkTheme
import com.vadhod.apkextractor.core.model.AppEntry
import com.vadhod.apkextractor.core.model.ExportFormat
import com.vadhod.apkextractor.data.extract.DocumentPicker
import com.vadhod.apkextractor.data.extract.MediaStoreApkSink
import com.vadhod.apkextractor.data.extract.SafApkSink
import com.vadhod.apkextractor.data.settings.Settings
import com.vadhod.apkextractor.data.share.Exporters
import com.vadhod.apkextractor.feature.applist.AppListScreen
import com.vadhod.apkextractor.feature.applist.AppListViewModel
import com.vadhod.apkextractor.feature.applist.AppTab
import com.vadhod.apkextractor.feature.applist.ExtractionSheet
import com.vadhod.apkextractor.feature.detail.AppDetailScreen
import com.vadhod.apkextractor.feature.onboarding.OnboardingScreen
import com.vadhod.apkextractor.feature.settings.SettingsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Route { LIST, DETAIL, SETTINGS }

// androidx.activity's own defaults for the three-button navigation-bar scrim, which are internal to
// that library. Repeated verbatim so overriding detectDarkMode does not also change the scrim.
private val NAV_BAR_LIGHT_SCRIM = AndroidColor.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val NAV_BAR_DARK_SCRIM = AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as App).container
        var uiReady = false
        splash.setKeepOnScreenCondition { !uiReady }
        setContent {
            // Start null and hold the splash until settings first load, so returning users never
            // flash the first-run onboarding before onboardingCompleted is known.
            val settings by container.settingsRepository.settings.collectAsState(initial = null)
            val loaded = settings
            LaunchedEffect(loaded) { if (loaded != null) uiReady = true }
            if (loaded != null) {
                // enableEdgeToEdge() above defaults to detecting dark mode from the *system* night
                // setting, so an in-app Light theme on a system-dark device left the status-bar
                // icons white on our cream background (and vice versa), and switching theme in
                // Settings never updated them. Re-apply it against the resolved app theme.
                val dark = isDarkTheme(loaded.themeMode)
                LaunchedEffect(dark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT,
                        ) { dark },
                        navigationBarStyle = SystemBarStyle.auto(
                            NAV_BAR_LIGHT_SCRIM,
                            NAV_BAR_DARK_SCRIM,
                        ) { dark },
                    )
                }
                VadhodTheme(themeMode = loaded.themeMode) {
                    AppRoot(container = container, settings = loaded)
                }
            }
        }
    }
}

@Composable
private fun AppRoot(container: AppContainer, settings: Settings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // First-run onboarding (also replayable from Settings). Takes over the whole screen until the
    // user finishes or skips, then persists the completed flag.
    var replayOnboarding by rememberSaveable { mutableStateOf(false) }
    if (!settings.onboardingCompleted || replayOnboarding) {
        OnboardingScreen(
            onFinish = {
                replayOnboarding = false
                scope.launch { container.settingsRepository.setOnboardingCompleted(true) }
            },
        )
        return
    }

    val vm: AppListViewModel = viewModel(
        factory = viewModelFactory {
            initializer { AppListViewModel(context.applicationContext, container) }
        },
    )
    val state by vm.state.collectAsState()

    // Coming back from the Play Store, a file manager or the uninstall dialog: pick up any apps that
    // were installed, updated or removed meanwhile, without the user having to restart.
    LifecycleResumeEffect(vm) {
        vm.refreshIfPackagesChanged()
        onPauseOrDispose { }
    }

    var route by rememberSaveable { mutableStateOf(Route.LIST) }
    var detailPackage by rememberSaveable { mutableStateOf<String?>(null) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val pending = vm.pendingExtract
        vm.pendingExtract = null
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            scope.launch { container.settingsRepository.setExportTreeUri(uri.toString()) }
            pending?.let { (apps, fmt) -> vm.extract(apps, uri, fmt) }
        }
    }

    val iconPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(Exporters.ICON_MIME),
    ) { uri ->
        val app = vm.pendingIconApp
        vm.pendingIconApp = null
        if (uri != null && app != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { Exporters.exportIconPng(context, app, uri) }
                Toast.makeText(context, if (ok) "Icon exported" else "Icon export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val iconSavedMessage = stringResource(R.string.icon_saved_to_folder, MediaStoreApkSink.FOLDER)
    val iconFailedMessage = stringResource(R.string.icon_export_failed)
    val appInfoFailedMessage = stringResource(R.string.app_settings_unavailable)
    val folderGoneMessage = stringResource(R.string.export_folder_gone)
    val noPickerMessage = stringResource(R.string.no_folder_picker, MediaStoreApkSink.FOLDER)

    /** Opens the folder picker; false when this device has none (e.g. Google TV, issue #3). */
    fun launchFolderPicker(): Boolean {
        if (!DocumentPicker.canPickFolder(context.packageManager)) return false
        return try {
            folderPicker.launch(null)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun exportIcon(app: AppEntry) {
        if (DocumentPicker.canCreateDocument(context.packageManager, Exporters.ICON_MIME)) {
            vm.pendingIconApp = app
            try {
                iconPicker.launch(Exporters.iconFileName(app))
                return
            } catch (_: ActivityNotFoundException) {
                vm.pendingIconApp = null
            }
        }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                Exporters.exportIconPng(context, app, MediaStoreApkSink(context))
            }
            Toast.makeText(context, if (ok) iconSavedMessage else iconFailedMessage, Toast.LENGTH_LONG).show()
        }
    }

    fun ensureFolderAndExtract(apps: List<AppEntry>, format: ExportFormat?) {
        if (apps.isEmpty()) return
        val tree = settings.exportTreeUri?.let(Uri::parse)
        scope.launch {
            val usable = tree != null && withContext(Dispatchers.IO) { SafApkSink.isUsable(context, tree) }
            if (usable) {
                vm.extract(apps, tree, format)
                return@launch
            }
            // No folder yet, or the saved one was deleted, unmounted or revoked: ask for one.
            vm.pendingExtract = apps to format
            if (!launchFolderPicker()) {
                vm.pendingExtract = null
                vm.extract(apps, null, format)
            } else if (tree != null) {
                Toast.makeText(context, folderGoneMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun shareApk(app: AppEntry) {
        scope.launch {
            runCatching {
                val intent = withContext(Dispatchers.IO) { Exporters.buildApkShareIntent(context, app) }
                context.startActivity(Intent.createChooser(intent, "Share APK"))
            }.onFailure {
                Toast.makeText(context, "Share failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun uninstall(app: AppEntry) {
        // Opens the system's own "uninstall this app?" dialog, so nothing is ever removed without the
        // user confirming there. Needs REQUEST_DELETE_PACKAGES (see the manifest) on Android 9+.
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null)))
        }.onFailure {
            Toast.makeText(context, "Couldn't open the uninstaller", Toast.LENGTH_SHORT).show()
        }
    }

    fun openAppInfo(app: AppEntry) {
        runCatching {
            context.startActivity(
                Intent(
                    AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", app.packageName, null),
                ),
            )
        }.onFailure {
            Toast.makeText(context, appInfoFailedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = route != Route.LIST || state.selectionMode) {
        when {
            state.selectionMode -> vm.clearSelection()
            else -> {
                route = Route.LIST
                detailPackage = null
            }
        }
    }

    when (route) {
        Route.SETTINGS -> {
            val canPickFolder = remember { DocumentPicker.canPickFolder(context.packageManager) }
            val exportLabel = settings.exportTreeUri?.let {
                runCatching { DocumentFile.fromTreeUri(context, Uri.parse(it))?.name }.getOrNull()
            } ?: if (canPickFolder) {
                "Not set — you'll be asked when extracting"
            } else {
                stringResource(R.string.export_folder_fallback, MediaStoreApkSink.FOLDER)
            }
            SettingsScreen(
                settings = settings,
                exportFolderLabel = exportLabel,
                canPickFolder = canPickFolder,
                onBack = { route = Route.LIST },
                onThemeMode = { scope.launch { container.settingsRepository.setThemeMode(it) } },
                onBundleToggle = { scope.launch { container.settingsRepository.setBundleSplitsByDefault(it) } },
                onPickFolder = {
                    vm.pendingExtract = null
                    if (!launchFolderPicker()) {
                        Toast.makeText(context, noPickerMessage, Toast.LENGTH_LONG).show()
                    }
                },
                onReplayOnboarding = { route = Route.LIST; replayOnboarding = true },
            )
        }

        Route.DETAIL -> {
            val app = remember(detailPackage, state.userApps, state.systemApps) {
                (state.userApps + state.systemApps).firstOrNull { it.packageName == detailPackage }
            }
            if (app == null) {
                route = Route.LIST
            } else {
                AppDetailScreen(
                    app = app,
                    container = container,
                    onBack = { route = Route.LIST; detailPackage = null },
                    onExtract = { a, fmt -> ensureFolderAndExtract(listOf(a), fmt) },
                    onShare = { shareApk(it) },
                    onExportIcon = { exportIcon(it) },
                    onUninstall = { uninstall(it) },
                    onOpenAppInfo = { openAppInfo(it) },
                )
            }
        }

        Route.LIST -> AppListScreen(
            state = state,
            onQueryChange = vm::onQueryChange,
            onRefresh = vm::refresh,
            onTabSelected = vm::onTabSelected,
            onSortSelected = vm::onSortSelected,
            onToggleSelect = vm::toggleSelection,
            onClearSelection = vm::clearSelection,
            onSelectAllVisible = vm::selectAllVisible,
            onOpenApp = { detailPackage = it.packageName; route = Route.DETAIL },
            onOpenSettings = { route = Route.SETTINGS },
            onExtractSelected = { apps, fmt -> ensureFolderAndExtract(apps, fmt) },
            appsForSelection = vm::appsForSelection,
        )
    }

    // Rendered at the root so the progress / done sheet overlays ANY screen (list or detail).
    state.extraction?.let { extraction ->
        ExtractionSheet(state = extraction, onDismiss = vm::dismissExtraction)
    }
}
