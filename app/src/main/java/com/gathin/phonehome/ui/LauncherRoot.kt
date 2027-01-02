package com.gathin.phonehome.ui

import com.gathin.phonehome.ui.components.LauncherSnackbar
import com.gathin.phonehome.ui.theme.ScrimSoft
import com.gathin.phonehome.ui.components.homeWallpaperScrim
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.AppShortcut
import com.gathin.phonehome.access.LockAccessibilityService
import com.gathin.phonehome.data.model.AppLock
import com.gathin.phonehome.data.model.PinThrottle
import com.gathin.phonehome.data.model.DockRules
import com.gathin.phonehome.data.model.GestureActions
import com.gathin.phonehome.data.model.HomeAppWidget
import com.gathin.phonehome.data.model.HomeMode
import com.gathin.phonehome.data.model.HomeParallax
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.UpdateUiState
import com.gathin.phonehome.data.model.WindowLayout
import com.gathin.phonehome.ui.components.AppActionsDialog
import com.gathin.phonehome.ui.components.AppDrawer
import com.gathin.phonehome.ui.components.FolderPickerPopup
import com.gathin.phonehome.ui.components.HomePageParallaxState
import com.gathin.phonehome.ui.components.HomeWidgetPickerDialog
import com.gathin.phonehome.ui.components.HomeQuickActions
import com.gathin.phonehome.ui.components.LaunchRevealState
import com.gathin.phonehome.ui.components.LocalGlassBackdrop
import com.gathin.phonehome.ui.components.LocalHomeQuickActions
import com.gathin.phonehome.ui.components.LocalLaunchReveal
import com.gathin.phonehome.ui.components.LocalHomePageParallax
import com.gathin.phonehome.ui.components.PinDialog
import com.gathin.phonehome.ui.components.RenameAppDialog
import com.gathin.phonehome.ui.components.WeatherDetailDialog
import com.gathin.phonehome.ui.components.rememberWindowWidthDp
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.ui.dashboard.DashboardScreen
import com.gathin.phonehome.ui.home.HomeScreen
import com.gathin.phonehome.ui.onboarding.OnboardingScreen
import com.gathin.phonehome.ui.season.Season
import com.gathin.phonehome.ui.season.SeasonalBackdrop
import com.gathin.phonehome.ui.season.palette
import com.gathin.phonehome.ui.senior.SeniorHomeScreen
import com.gathin.phonehome.ui.senior.SeniorSettingsScreen
import com.gathin.phonehome.ui.settings.LauncherSettingsScreen
import com.gathin.phonehome.ui.wallpapers.WallpaperScreen
import com.gathin.phonehome.util.StatusBarUtils
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LauncherRoot(viewModel: LauncherViewModel) {
    val homeItems by viewModel.homeItems.collectAsStateWithLifecycle()
    val seniorApps by viewModel.seniorApps.collectAsStateWithLifecycle()
    val seniorSettingsOpen by viewModel.seniorSettingsOpen.collectAsStateWithLifecycle()
    val dockApps by viewModel.dockApps.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val drawerOpen by viewModel.drawerOpen.collectAsStateWithLifecycle()
    val searchFocus by viewModel.searchFocus.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val filteredApps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val recentPackages by viewModel.recentPackages.collectAsStateWithLifecycle()
    val frequentPackages by viewModel.frequentPackages.collectAsStateWithLifecycle()
    val selected by viewModel.selectedApp.collectAsStateWithLifecycle()
    val selectedAnchor by viewModel.selectedAnchor.collectAsStateWithLifecycle()
    val settingsOpen by viewModel.settingsOpen.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val allApps by viewModel.displayApps.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val wallpaper by viewModel.wallpaperBackground.collectAsStateWithLifecycle()
    val drawerBackground by viewModel.drawerBackground.collectAsStateWithLifecycle()
    val wallpapersOpen by viewModel.wallpapersOpen.collectAsStateWithLifecycle()
    val wallpapers by viewModel.wallpapers.collectAsStateWithLifecycle()
    val wallpaperLoading by viewModel.wallpaperLoading.collectAsStateWithLifecycle()
    val wallpaperError by viewModel.wallpaperError.collectAsStateWithLifecycle()
    val applyingWallpaper by viewModel.applyingWallpaper.collectAsStateWithLifecycle()
    val wallpaperCategory by viewModel.wallpaperCategory.collectAsStateWithLifecycle()
    val wallpaperSource by viewModel.wallpaperSource.collectAsStateWithLifecycle()
    val wallpaperLuminance by viewModel.wallpaperLuminance.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val reorderMode by viewModel.reorderMode.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val folderPickerApp by viewModel.folderPickerApp.collectAsStateWithLifecycle()
    val homeEpoch by viewModel.homeEpoch.collectAsStateWithLifecycle()
    val launchError by viewModel.launchError.collectAsStateWithLifecycle()
    val wallpaperHasMore by viewModel.wallpaperHasMore.collectAsStateWithLifecycle()
    val undo by viewModel.undo.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val resources = LocalResources.current
    val configuration = LocalConfiguration.current
    val composeDensity = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val lockNeedAccessibilityText = stringResource(R.string.lock_need_accessibility)
    val widgetBindFailedText = stringResource(R.string.dashboard_widgets_bind_failed)
    val notificationsExpandFailedText = stringResource(R.string.home_notifications_expand_failed_hint)
    val recentsAccessibilityNeededText = stringResource(R.string.recents_accessibility_needed)
    val undoActionText = stringResource(R.string.undo_action)
    val pinErrorWrongText = stringResource(R.string.pin_error_wrong)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dashSign = if (rtl) -1f else 1f
    val landscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val windowWidthDp = rememberWindowWidthDp().takeIf { it > 0f } ?: 360f
    val layoutSpec = remember(configuration.smallestScreenWidthDp, windowWidthDp, landscape, settings.gridColumns) {
        WindowLayout.home(
            smallestWidthDp = configuration.smallestScreenWidthDp,
            windowWidthDp = windowWidthDp,
            landscape = landscape,
            gridSetting = settings.gridColumns
        )
    }
    val columns = layoutSpec.columns
    val allAppsMode = settings.homeMode == HomeMode.ALL_APPS
    val desktopLocked = settings.senior.lockEditing || settings.lockDesktop
    val doubleTapCallback: (() -> Unit)? = if (settings.doubleTapLock) {
        {
            val locked = Build.VERSION.SDK_INT >= 28 && LockAccessibilityService.lockScreen()
            if (!locked) {
                Toast.makeText(context, lockNeedAccessibilityText, Toast.LENGTH_SHORT).show()
            }
        }
    } else {
        null
    }
    val effectiveDock = remember(settings.dockPackages, dockApps) {
        if (settings.dockPackages.isEmpty()) {
            dockApps.map { it.packageName }
        } else {
            settings.dockPackages.take(DockRules.MAX_APPS)
        }
    }
    val settingsForScreen = remember(settings, effectiveDock) { settings.copy(dockPackages = effectiveDock) }
    val season = Season.current(Season.fromKey(settings.seasonChoice))
    val accent = if (settings.seasonalBackdrop) palette(season).accent else null
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    // Respect the system "Remove animations" setting (animator duration scale = 0) like stock.
    val systemAnimationsOn = runCatching {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }.getOrDefault(true)
    val effectsOn = settings.effectsEnabled && !settings.lightMode && !settings.senior.enabled && systemAnimationsOn
    val currentWallpaper = wallpaper
    val pageParallax = remember { HomePageParallaxState() }
    var rootWidthPx by remember { mutableFloatStateOf(0f) }
    val appWidgetHost = remember { AppWidgetHost(context, HOME_APPWIDGET_HOST_ID) }
    DisposableEffect(appWidgetHost) {
        runCatching { appWidgetHost.startListening() }
        onDispose { runCatching { appWidgetHost.stopListening() } }
    }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var weatherDetailOpen by remember { mutableStateOf(false) }
    var pendingWidget by remember { mutableStateOf<HomeAppWidget?>(null) }
    var pendingWidgetConfigure by remember { mutableStateOf<ComponentName?>(null) }
    val configureWidgetLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val pending = pendingWidget
        pendingWidget = null
        pendingWidgetConfigure = null
        if (pending != null) {
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                viewModel.addHomeWidget(pending)
            } else {
                runCatching { appWidgetHost.deleteAppWidgetId(pending.id) }
            }
        }
    }
    fun launchWidgetConfigure(meta: HomeAppWidget, configure: ComponentName?) {
        if (configure == null) {
            viewModel.addHomeWidget(meta)
            return
        }
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configure
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, meta.id)
        }
        pendingWidget = meta
        pendingWidgetConfigure = configure
        runCatching { configureWidgetLauncher.launch(intent) }.onFailure {
            runCatching { appWidgetHost.deleteAppWidgetId(meta.id) }
            pendingWidget = null
            pendingWidgetConfigure = null
            Toast.makeText(context, widgetBindFailedText, Toast.LENGTH_SHORT).show()
        }
    }
    val bindWidgetLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val pending = pendingWidget
        val configure = pendingWidgetConfigure
        pendingWidget = null
        pendingWidgetConfigure = null
        if (pending != null) {
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                launchWidgetConfigure(pending, configure)
            } else {
                runCatching { appWidgetHost.deleteAppWidgetId(pending.id) }
            }
        }
    }
    fun addWidgetProvider(provider: AppWidgetProviderInfo) {
        val id = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrNull() ?: return
        val cols = columns.coerceAtLeast(1)
        val widthDp = with(composeDensity) { windowInfo.containerSize.width.toDp().value }
        val panelDp = if (landscape) layoutSpec.sidePanelWidthDp + 16f else 0f
        val cellW = ((widthDp - 40f - panelDp - 8f * (cols - 1)) / cols).coerceAtLeast(40f)
        val cellH = if (settings.hideLabels) 78f else 98f
        val density = configuration.densityDpi / 160f
        val minWidthDp = provider.minWidth / density
        val minHeightDp = provider.minHeight / density
        val needCols = if (minWidthDp > 0f) kotlin.math.ceil(minWidthDp / cellW).toInt() else 2
        val needRows = if (minHeightDp > 0f) kotlin.math.ceil(minHeightDp / cellH).toInt() else 1
        val meta = HomeAppWidget(
            id = id,
            provider = provider.provider.flattenToString(),
            colSpan = needCols.coerceIn(1, cols),
            rowSpan = needRows.coerceIn(1, 4)
        )
        val manager = AppWidgetManager.getInstance(context)
        val allowed = runCatching { manager.bindAppWidgetIdIfAllowed(id, provider.provider) }.getOrDefault(false)
        if (allowed) {
            launchWidgetConfigure(meta, provider.configure)
        } else {
            pendingWidget = meta
            pendingWidgetConfigure = provider.configure
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            }
            runCatching { bindWidgetLauncher.launch(intent) }.onFailure {
                runCatching { appWidgetHost.deleteAppWidgetId(id) }
                pendingWidget = null
                pendingWidgetConfigure = null
                Toast.makeText(context, widgetBindFailedText, Toast.LENGTH_SHORT).show()
            }
        }
    }
    var dashboardOpen by remember { mutableStateOf(false) }
    var dashboardVisible by remember { mutableStateOf(false) }
    var dashboardPrepared by remember { mutableStateOf(false) }
    val dashboardProgress = remember { Animatable(0f) }
    var dashDragProgress by remember { mutableFloatStateOf(0f) }
    var dashDragging by remember { mutableStateOf(false) }
    var dashJob by remember { mutableStateOf<Job?>(null) }
    var dashRootWidth by remember { mutableFloatStateOf(0f) }
    val dashScope = rememberCoroutineScope()
    var drawerMounted by remember { mutableStateOf(false) }
    var drawerPrepared by remember { mutableStateOf(false) }
    val drawerAnim = remember { Animatable(0f) }
    val ready by viewModel.ready.collectAsStateWithLifecycle()
    // Home AppWidgetHost hygiene: delete orphan ids (not referenced by settings) and widgets whose provider is gone.
    // `ready` guards the sweep: before settings are loaded appWidgets is empty and live ids must not be deleted.
    LaunchedEffect(ready, settings.appWidgets) {
        if (!ready) return@LaunchedEffect
        val known = settings.appWidgets.map { it.id }.toSet()
        val liveIds: IntArray? = runCatching { appWidgetHost.appWidgetIds }.getOrNull()
        if (liveIds != null) {
            for (id in liveIds) {
                if (id !in known) runCatching { appWidgetHost.deleteAppWidgetId(id) }
            }
        }
        if (settings.appWidgets.isEmpty()) return@LaunchedEffect
        val manager = AppWidgetManager.getInstance(context)
        val invalid = settings.appWidgets.filter { w ->
            runCatching { manager.getAppWidgetInfo(w.id) == null }.getOrDefault(false)
        }
        invalid.forEach { w ->
            runCatching { appWidgetHost.deleteAppWidgetId(w.id) }
            viewModel.removeHomeWidget(w.id)
        }
    }
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    // Returning from another app (MainActivity.onResume after the first launch): play a
    // noticeable zoom/fade settle so the home screen appears smoothly instead of popping in.
    val resumeTick by viewModel.launcherResumeTick.collectAsStateWithLifecycle()
    val unlockTick by viewModel.unlockTick.collectAsStateWithLifecycle()
    val homePressTick by viewModel.homePressTick.collectAsStateWithLifecycle()
    // Default-home watchdog: if another launcher became default (e.g. after an OEM update),
    // ask the system to make CleanYouPhone home again (unless a stock-layout import is active).
    val homeRoleManager = remember {
        if (Build.VERSION.SDK_INT >= 29) context.getSystemService(android.app.role.RoleManager::class.java) else null
    }
    val homeRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    fun isDefaultHomeNow(): Boolean = runCatching {
        val rm = homeRoleManager
        if (Build.VERSION.SDK_INT >= 29 && rm != null &&
            rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)
        ) {
            rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
        } else {
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            context.packageManager.resolveActivity(i, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName == context.packageName
        }
    }.getOrDefault(false)
    fun requestDefaultHome() {
        val rm = homeRoleManager
        val launched = Build.VERSION.SDK_INT >= 29 && rm != null &&
            rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) && runCatching {
            homeRoleLauncher.launch(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME))
            true
        }.getOrDefault(false)
        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
    var lastRolePromptAt by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    LaunchedEffect(ready, resumeTick, settings.onboardingDone, settings.ensureDefaultHome) {
        if (!ready || !settings.onboardingDone || !settings.ensureDefaultHome) return@LaunchedEffect
        if (com.gathin.phonehome.access.LayoutImport.isActive(context) ||
            com.gathin.phonehome.access.LayoutImport.hasResult(context)
        ) return@LaunchedEffect
        // RoleManager binder check off the main thread so it never delays the return frame.
        val defaultHomeNow = withContext(Dispatchers.IO) { isDefaultHomeNow() }
        if (defaultHomeNow) return@LaunchedEffect
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastRolePromptAt < 90_000L) return@LaunchedEffect
        lastRolePromptAt = now
        requestDefaultHome()
    }
    // No zoom/fade "settle" animation on returning from an app: stock launchers show the home
    // screen immediately, and the full-screen scale layer was causing a dropped frame right at
    // resume (Macrobenchmark returnHomeFrames P99 23 ms). The screen now appears instantly.
    LaunchedEffect(ready) {
        // Compose the app drawer offscreen once home has settled (after the entrance
        // animation), so opening it only moves an existing layer instead of composing the
        // whole grid mid-gesture.
        if (!ready) return@LaunchedEffect
        delay(420L)
        drawerPrepared = true
    }
    LaunchedEffect(drawerOpen, allAppsMode, drawerPrepared, effectsOn) {
        // In ALL_APPS mode the same drawer is used as a modal app search opened from the home menu.
        val open = drawerOpen
        if (open) {
            drawerMounted = true
            drawerAnim.animateTo(1f, tween(durationMillis = if (effectsOn) 200 else 0))
        } else if (drawerMounted) {
            drawerAnim.animateTo(0f, tween(durationMillis = if (effectsOn) 180 else 0))
            drawerMounted = false
        }
    }
    var settingsMounted by remember { mutableStateOf(false) }
    var settingsPrepared by remember { mutableStateOf(false) }
    val settingsAnim = remember { Animatable(0f) }
    LaunchedEffect(ready) {
        // Pre-compose the settings screen offscreen after the entrance animation and the
        // other previews, so the launcher never builds several screens in one frame.
        if (!ready) return@LaunchedEffect
        delay(1100L)
        settingsPrepared = true
    }
    // Modal screens (wallpapers / onboarding / senior settings) are drawn above the settings
    // layer, so settings stay mounted when one of them opens on top of it.
    val settingsVisible = settingsOpen && settings.onboardingDone
    LaunchedEffect(settingsVisible, settingsPrepared, effectsOn) {
        if (settingsVisible) {
            settingsMounted = true
            settingsAnim.animateTo(1f, tween(durationMillis = if (effectsOn) 180 else 0))
        } else if (settingsMounted) {
            settingsAnim.animateTo(0f, tween(durationMillis = if (effectsOn) 150 else 0))
            settingsMounted = false
        }
    }
    fun openDashboard() {
        if (dashboardOpen && !dashDragging) return
        dashJob?.cancel()
        dashDragging = false
        dashboardOpen = true
        dashboardVisible = true
        dashJob = dashScope.launch {
            dashboardProgress.animateTo(1f, tween(durationMillis = if (effectsOn) 260 else 0, easing = FastOutSlowInEasing))
            dashJob = null
        }
    }
    fun closeDashboard() {
        if (!dashboardOpen && !dashboardVisible) return
        dashJob?.cancel()
        dashDragging = false
        dashboardOpen = false
        dashJob = dashScope.launch {
            dashboardProgress.animateTo(0f, tween(durationMillis = if (effectsOn) 260 else 0, easing = FastOutSlowInEasing))
            dashboardVisible = false
            dashJob = null
        }
    }
    fun onDashboardDrag(progress: Float) {
        dashJob?.cancel()
        dashJob = null
        if (!dashDragging) {
            dashDragging = true
            dashboardVisible = true
        }
        dashDragProgress = progress.coerceIn(0f, 1f)
    }
    fun onDashboardDragEnd(commit: Boolean? = null) {
        if (!dashDragging) return
        val shouldOpen = commit ?: (dashDragProgress > 0.85f)
        val start = dashDragProgress
        dashDragging = false
        dashboardOpen = shouldOpen
        dashJob?.cancel()
        dashJob = dashScope.launch {
            dashboardProgress.snapTo(start)
            dashboardProgress.animateTo(
                if (shouldOpen) 1f else 0f,
                tween(durationMillis = if (effectsOn) 240 else 0, easing = FastOutSlowInEasing)
            )
            if (!shouldOpen) dashboardVisible = false
            dashJob = null
        }
    }
    var unlockApp by remember { mutableStateOf<AppInfo?>(null) }
    var unlockShortcut by remember { mutableStateOf<AppShortcut?>(null) }
    var unlockError by remember { mutableStateOf<String?>(null) }
    var renameApp by remember { mutableStateOf<AppInfo?>(null) }
    var pinSetupForLock by remember { mutableStateOf<AppInfo?>(null) }
    fun launchApp(app: AppInfo, shortcut: AppShortcut? = null) {
        val locked = app.packageName in settings.lockedPackages && settings.appLockPinHash.isNotEmpty()
        if (locked) {
            unlockApp = app
            unlockShortcut = shortcut
            unlockError = null
        } else if (shortcut != null) {
            viewModel.launchShortcut(app, shortcut)
        } else {
            viewModel.launch(app)
        }
    }
    fun performGesture(action: String) {
        if (allAppsMode && (action == GestureActions.DRAWER || action == GestureActions.SEARCH)) return
        when (action) {
            GestureActions.DRAWER -> viewModel.openDrawer()
            GestureActions.SEARCH -> viewModel.openSearch()
            GestureActions.NOTIFICATIONS -> {
                if (!StatusBarUtils.expandNotifications(context)) {
                    Toast.makeText(context, notificationsExpandFailedText, Toast.LENGTH_LONG).show()
                }
            }
            GestureActions.RECENTS -> {
                if (!com.gathin.phonehome.access.LockAccessibilityService.openRecents()) {
                    Toast.makeText(context, recentsAccessibilityNeededText, Toast.LENGTH_LONG).show()
                }
            }
            else -> Unit
        }
    }
    val wallpaperScrim = remember(wallpaperLuminance, darkTheme) {
        homeWallpaperScrim(wallpaperLuminance ?: 0.5f, darkTheme)
    }

    BackHandler {
        when {
            dashboardOpen -> closeDashboard()
            reorderMode -> viewModel.finishReorder()
            wallpapersOpen -> viewModel.closeWallpapers()
            seniorSettingsOpen -> viewModel.closeSeniorSettings()
            settingsOpen -> viewModel.closeSettings()
            drawerOpen -> viewModel.closeDrawer()
            else -> { /* Home игнорирует Back */ }
        }
    }

    LaunchedEffect(homeEpoch) {
        dashJob?.cancel()
        dashJob = null
        dashDragging = false
        dashDragProgress = 0f
        dashboardOpen = false
        dashboardVisible = false
        dashboardProgress.snapTo(0f)
    }

    LaunchedEffect(ready) {
        // Compose the dashboard offscreen once the home entrance animation is done, so the
        // first swipe only moves an existing layer instead of composing it mid-gesture.
        if (!ready) return@LaunchedEffect
        delay(760L)
        dashboardPrepared = true
    }

    LaunchedEffect(allAppsMode) {
        if (allAppsMode) viewModel.closeDrawer()
    }

    LaunchedEffect(launchError) {
        if (launchError != null) {
            Toast.makeText(context, launchError, Toast.LENGTH_SHORT).show()
            viewModel.clearLaunchError()
        }
    }

    LaunchedEffect(undo?.id) {
        val action = undo ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(
            message = action.label,
            actionLabel = undoActionText,
            duration = if (action.label.length > 32) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoLastAction()
        } else {
            viewModel.dismissUndo(action.id)
        }
    }

    LaunchedEffect(homeEpoch, settingsOpen, wallpapersOpen) {
        viewModel.dismissUndo()
    }

    LaunchedEffect(settingsOpen, wallpapersOpen, seniorSettingsOpen, settings.senior.enabled, settings.onboardingDone) {
        if (settingsOpen || wallpapersOpen || seniorSettingsOpen || settings.senior.enabled || !settings.onboardingDone) {
            pageParallax.position = 0f
        }
    }

    val glassBackdrop = LocalGlassBackdrop.current
    // The Widgets page cards use the live glass backdrop: build the blurred wallpaper when it opens.
    LaunchedEffect(dashboardOpen) {
        if (dashboardOpen) viewModel.ensureGlassBackdrop()
    }
    // Wait for stored settings + the first app scan before composing the home screen: this
    // avoids flashing onboarding/empty grid. Then play a stock-like launch animation: wallpaper
    // and content fade in quickly while the widget, home tiles and dock icons appear with a
    // staggered scale/fade cascade (drawn in graphicsLayer lambdas, no per-frame recomposition).
    val appear = remember { Animatable(0f) }
    val launchReveal = remember { LaunchRevealState() }
    val returnSettle = remember { Animatable(1f) }
    var returnSettling by remember { mutableStateOf(false) }
    var lastReturnTick by remember { mutableIntStateOf(resumeTick) }
    val unlockSettle = remember { Animatable(1f) }
    var unlockAnimating by remember { mutableStateOf(false) }
    var lastUnlockTick by remember { mutableIntStateOf(unlockTick) }
    val homeQuickActions = remember {
        HomeQuickActions(onAppInfo = viewModel::openAppInfo, onUninstall = viewModel::requestUninstall)
    }
    var enterDone by remember { mutableStateOf(false) }
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        // Never play the entrance cascade while the keyguard is up: if the system restarted the
        // launcher behind the lock screen, unlocking must show a static home without icons
        // jumping/moving vertically.
        val keyguard = context.getSystemService(android.app.KeyguardManager::class.java)
        val locked = keyguard?.isKeyguardLocked == true || keyguard?.isDeviceLocked == true
        if (effectsOn && !locked) {
            appear.snapTo(0f)
            launchReveal.progress = 0f
            coroutineScope {
                launch {
                    appear.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    animate(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 660, easing = FastOutSlowInEasing)
                    ) { value, _ ->
                        launchReveal.progress = value
                    }
                }
            }
            launchReveal.progress = 1f
            appear.snapTo(1f)
        } else {
            launchReveal.progress = 1f
            appear.snapTo(1f)
        }
        // Drop the full-screen fade layer once the entrance is finished so the GPU buffer it
        // allocated is released instead of staying alive for the whole session.
        enterDone = true
    }
    // Return-from-app settle: subtle fade (0.90 -> 1) + 1.5% scale over 190 ms. Fires only when
    // MainActivity decided this resume is a real return from another app (never on unlock/screen-on),
    // only with effects on, and only when the home screen is actually visible. The temporary
    // graphicsLayer is dropped right after the settle so no full-screen buffer stays allocated.
    LaunchedEffect(resumeTick, enterDone) {
        if (resumeTick == lastReturnTick) return@LaunchedEffect
        lastReturnTick = resumeTick
        if (!enterDone || !effectsOn || settings.senior.enabled || !settings.onboardingDone) return@LaunchedEffect
        returnSettle.snapTo(0f)
        returnSettling = true
        try {
            returnSettle.animateTo(1f, tween(durationMillis = 190, easing = FastOutSlowInEasing))
        } finally {
            returnSettling = false
        }
    }
    // Unlock reveal (stock-like): the home layer settles from a slight zoom-out with a fade, while the
    // tiles and dock icons replay their short staggered cascade. Never fires in lite mode, senior mode,
    // during onboarding or when another launcher screen is in front.
    LaunchedEffect(unlockTick, enterDone) {
        if (unlockTick == lastUnlockTick) return@LaunchedEffect
        lastUnlockTick = unlockTick
        if (!enterDone || !effectsOn || settings.senior.enabled || !settings.onboardingDone) return@LaunchedEffect
        if (drawerOpen || settingsOpen || wallpapersOpen || seniorSettingsOpen) return@LaunchedEffect
        unlockSettle.snapTo(0f)
        launchReveal.progress = 0f
        unlockAnimating = true
        try {
            coroutineScope {
                launch {
                    unlockSettle.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    animate(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
                    ) { value, _ ->
                        launchReveal.progress = value
                    }
                }
            }
        } finally {
            launchReveal.progress = 1f
            unlockSettle.snapTo(1f)
            unlockAnimating = false
        }
    }
    var showWhatsNewAuto by remember { mutableStateOf(false) }
    val appVersionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    LaunchedEffect(ready, settings.onboardingDone) {
        if (!ready || !settings.onboardingDone || appVersionName.isEmpty()) return@LaunchedEffect
        val prefs = context.getSharedPreferences("ui_hints", android.content.Context.MODE_PRIVATE)
        val seen = prefs.getString("whats_new_seen", null)
        if (seen != appVersionName) {
            prefs.edit { putString("whats_new_seen", appVersionName) }
            showWhatsNewAuto = true
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (currentWallpaper == null && !settings.seasonalBackdrop) Color.Transparent
                else MaterialTheme.colorScheme.background
            )
            .onGloballyPositioned { coords ->
                val size = coords.size
                if (glassBackdrop.rootSize != size) glassBackdrop.rootSize = size
                if (rootWidthPx != size.width.toFloat()) rootWidthPx = size.width.toFloat()
            }
    ) {
        if (showWhatsNewAuto) {
            com.gathin.phonehome.ui.components.WhatsNewDialog(onDismiss = { showWhatsNewAuto = false })
        }
        val previewSummary = importPreview
        if (previewSummary != null) {
            val previewHint = stringResource(R.string.layout_import_preview_hint)
            com.gathin.phonehome.ui.components.GlassDialog(
                onDismissRequest = viewModel::cancelImportedLayout,
                title = stringResource(R.string.layout_import_preview_title),
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = viewModel::confirmImportedLayout) {
                        androidx.compose.material3.Text(stringResource(R.string.layout_import_apply))
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = viewModel::cancelImportedLayout) {
                        androidx.compose.material3.Text(stringResource(R.string.settings_cancel))
                    }
                },
                text = {
                    androidx.compose.material3.Text(
                        text = previewSummary + "\n\n" + previewHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            )
        }
        if (ready) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!enterDone || returnSettling || unlockAnimating) {
                        Modifier.graphicsLayer {
                            val enter = if (enterDone) 1f else appear.value
                            val settle = if (returnSettling) returnSettle.value else 1f
                            val unlock = if (unlockAnimating) unlockSettle.value else 1f
                            alpha = enter * (0.90f + 0.10f * settle) * (0.55f + 0.45f * unlock)
                            val s = (0.985f + 0.015f * settle) * (1f + 0.045f * (1f - unlock))
                            scaleX = s
                            scaleY = s
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
        val lockedDesktopHintText = stringResource(R.string.desktop_locked_hint)
        val lockedDesktopHint: () -> Unit = remember(context, lockedDesktopHintText) {
            { Toast.makeText(context, lockedDesktopHintText, Toast.LENGTH_SHORT).show() }
        }
        CompositionLocalProvider(
            LocalLaunchReveal provides launchReveal,
            LocalHomeQuickActions provides homeQuickActions,
            com.gathin.phonehome.ui.components.LocalHomePinchEdit provides viewModel::startReorder,
            com.gathin.phonehome.ui.components.LocalUndoAction provides viewModel::undoLastAction,
            com.gathin.phonehome.ui.components.LocalLockedDesktopHint provides lockedDesktopHint
        ) {
        when {
            currentWallpaper != null -> {
                Image(
                    bitmap = currentWallpaper,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val zoom = HomeParallax.scale()
                            scaleX = zoom
                            scaleY = zoom
                            translationX = HomeParallax.translationX(
                                position = pageParallax.position,
                                widthPx = rootWidthPx,
                                rtl = rtl
                            )
                        },
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            MaterialTheme.colorScheme.background.copy(
                                alpha = wallpaperScrim
                            )
                        )
                )
                if (effectsOn) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val vignette = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.55f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.35f)
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.maxDimension * 0.72f
                                )
                                onDrawBehind { drawRect(brush = vignette) }
                            }
                    )
                }
            }
            settings.seasonalBackdrop -> {
                SeasonalBackdrop(season = season, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            MaterialTheme.colorScheme.background.copy(
                                alpha = if (darkTheme) 0.15f else 0.55f
                            )
                        )
                )
            }
        }

        // Winter home effect (MeeTube HomeEffect idea): light snowfall over the wallpaper, under the icons.
        if (settings.seasonalBackdrop && (season == Season.WINTER || season == Season.NEW_YEAR) && effectsOn) {
            com.gathin.phonehome.ui.components.SnowfallLayer(modifier = Modifier.fillMaxSize())
        }

        if (!wallpapersOpen && !seniorSettingsOpen && settings.onboardingDone) {
            if (settings.senior.enabled) {
                SeniorHomeScreen(
                    config = settings.senior,
                    apps = seniorApps,
                    allApps = allApps,
                    weather = weather,
                    onLaunch = { launchApp(it) },
                    onOpenSettings = viewModel::openSeniorSettings
                )
            } else {
                CompositionLocalProvider(LocalHomePageParallax provides pageParallax) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { dashRootWidth = it.size.width.toFloat() }
                    ) {
                    if (dashboardPrepared || dashboardVisible) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val p = if (dashDragging) dashDragProgress else dashboardProgress.value
                                    val shown = dashboardVisible || p > 0f
                                    translationX = if (shown) {
                                        (p - 1f) * dashRootWidth * dashSign
                                    } else {
                                        -dashRootWidth * dashSign
                                    }
                                    alpha = if (shown) 1f else 0f
                                }
                        ) {
                            DashboardLayer(
                                weather = weather,
                                note = settings.quickNote,
                                onNoteChange = viewModel::setQuickNote,
                                onDragProgress = remember { { p: Float -> onDashboardDrag(p) } },
                                onDragEnd = remember { { onDashboardDragEnd() } }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = if (dashDragging) dashDragProgress else dashboardProgress.value
                                translationX = p * dashRootWidth * dashSign
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = if (drawerOpen) 0f else 1f }
                        ) {
                        HomeScreen(
                    homeItems = homeItems,
                    dockApps = dockApps,
                    columns = columns,
                    sidePanelWidth = layoutSpec.sidePanelWidthDp.dp,
                    landscape = landscape,
                    accent = accent,
                    weather = weather,
                    showLabels = !settings.hideLabels,
                    reorderMode = reorderMode,
                    onReorder = viewModel::reorderHome,
                    onDoneReorder = viewModel::finishReorder,
                    onLaunch = { launchApp(it) },
                    onLongPress = { app, rect -> viewModel.selectApp(app, rect) },
                    onRemove = viewModel::removeFromHome,
                    allApps = allApps,
                    onRemoveFromFolder = { folder, app -> viewModel.removeFromFolder(folder.id, app.packageName) },
                    onDeleteFolder = { folder -> viewModel.deleteFolder(folder.id) },
                    onRenameFolder = { folder, name -> viewModel.renameFolder(folder.id, name) },
                    onAddToFolder = { folder, app -> viewModel.addToFolder(folder.id, app) },
                    onReorderFolder = viewModel::reorderFolderApps,
                    onToggleFolderLarge = viewModel::setFolderLarge,
                    onDropToFolder = { folder, app -> viewModel.addToFolder(folder.id, app) },
                    onCombineToFolder = viewModel::combineToFolder,
                    onMoveToDock = viewModel::moveToDock,
                    allAppsMode = allAppsMode,
                    homePages = settings.homePages,
                    homeWidgets = settings.homeWidgets,
                    onHomeWidgets = viewModel::setHomeWidgets,
                    onSetHomePages = viewModel::setHomePages,
                    onOpenDashboard = { openDashboard() },
                    onOpenLeftDragProgress = { onDashboardDrag(it) },
                    onOpenLeftDragEnd = { commit -> onDashboardDragEnd(commit) },
                    onOpenDrawer = { performGesture(settings.swipeUpAction) },
                    onExpandNotifications = { performGesture(settings.swipeDownAction) },
                    onOpenSettings = viewModel::openSettings,
                    onOpenWallpapers = viewModel::openWallpapers,
                    onOpenSearch = if (allAppsMode) ({ viewModel.openSearch() }) else null,
                    onRefresh = viewModel::refresh,
                    onCompactHome = viewModel::compactHome,
                    onEditScreen = viewModel::startReorder,
                    onAutoFolders = viewModel::autoSortIntoFolders,
                    onAutoArrange = viewModel::autoArrangeHome,
                    editingLocked = desktopLocked,
                    homeEpoch = homeEpoch,
                    homePressTick = homePressTick,
                    appWidgetHost = appWidgetHost,
                    onAddWidget = { showWidgetPicker = true },
                    onDeleteWidget = { widget ->
                        runCatching { appWidgetHost.deleteAppWidgetId(widget.id) }
                        viewModel.removeHomeWidget(widget.id)
                    },
                    onWidgetResize = { widget, cols, rows ->
                        viewModel.updateHomeWidgetSize(widget.id, cols, rows)
                    },
                    onDoubleTapEmpty = doubleTapCallback,
                    onClockClick = viewModel::openClock,
                    onWeatherClick = if (settings.weatherEnabled) {
                        { weatherDetailOpen = true }
                    } else {
                        null
                    },
                    showPageIndicator = settings.showPageIndicator,
                    onFolderOpen = viewModel::ensureGlassBackdrop,
                    gridRows = settings.gridRows,
                    folderColumns = settings.folderColumns,
                    twoFingerGestures = settings.twoFingerGestures,
                    onTwoFingerSwipeUp = { performGesture(GestureActions.DRAWER) },
                    onTwoFingerSwipeDown = { performGesture(GestureActions.NOTIFICATIONS) },
                    pageEffect = settings.pageEffect
                )
                        }
                if ((drawerPrepared || drawerMounted) && (!allAppsMode || drawerOpen || drawerMounted)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = if (drawerMounted) drawerAnim.value else 0f
                                translationY = (1f - p) * size.height
                                alpha = if (p > 0f || drawerMounted) 1f else 0f
                            }
                    ) {
                        AppDrawer(
                            query = query,
                            apps = filteredApps,
                            recentApps = remember(recentPackages, allApps, settings.showRecentInDrawer) {
                                if (!settings.showRecentInDrawer) emptyList()
                                else recentPackages.mapNotNull { pkg ->
                                    allApps.firstOrNull { it.packageName == pkg && it.packageName !in settings.hiddenPackages }
                                }
                            },
                            frequentApps = remember(frequentPackages, allApps, recentPackages, settings.showFrequentInDrawer) {
                                if (!settings.showFrequentInDrawer) emptyList()
                                else {
                                    val exclude = recentPackages.toSet()
                                    frequentPackages.mapNotNull { pkg ->
                                        if (pkg in exclude) null
                                        else allApps.firstOrNull { it.packageName == pkg && it.packageName !in settings.hiddenPackages }
                                    }
                                }
                            },
                            columns = layoutSpec.drawerColumns,
                            background = if (effectsOn) drawerBackground else null,
                            showLabels = !settings.hideLabels,
                            onQueryChange = viewModel::setQuery,
                            onLaunch = { app ->
                                if (query.isNotBlank()) viewModel.recordSearch(query)
                                launchApp(app)
                            },
                            onLongPress = { app, rect -> viewModel.selectApp(app, rect) },
                            onWebSearch = { q ->
                                if (query.isNotBlank()) viewModel.recordSearch(query)
                                viewModel.webSearch(q)
                            },
                            onOpenSettings = {
                                viewModel.closeDrawer()
                                viewModel.openSettings()
                            },
                            onOpenWallpapers = {
                                viewModel.closeDrawer()
                                viewModel.openWallpapers()
                            },
                            searchHistory = searchHistory,
                            onHistoryPick = viewModel::setQuery,
                            onClearHistory = viewModel::clearSearchHistory,
                            focusSearchKey = searchFocus,
                            onClose = viewModel::closeDrawer
                        )
                    }
                }
                    }
                    }
                }
            }
        }
        // Small, unobtrusive indicator that the desktop editing lock is on.
        if (desktopLocked && !settingsVisible && !wallpapersOpen && !reorderMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 12.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(ScrimSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = stringResource(R.string.settings_lock_desktop),
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        if (settingsPrepared || settingsMounted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = if (settingsMounted) settingsAnim.value else 0f
                        translationX = (1f - p) * size.width * dashSign
                        alpha = if (p > 0f || settingsMounted) 1f else 0f
                    }
            ) {
                LauncherSettingsLayer(
                    viewModel = viewModel,
                    settings = settingsForScreen,
                    apps = allApps,
                    updateState = updateState,
                    active = settingsVisible && !wallpapersOpen && !seniorSettingsOpen
                )
            }
        }
        when {
            wallpapersOpen -> WallpaperScreen(
                wallpapers = wallpapers,
                category = wallpaperCategory,
                source = wallpaperSource,
                columns = layoutSpec.wallpaperColumns,
                loading = wallpaperLoading,
                error = wallpaperError,
                applying = applyingWallpaper,
                hasWallpaper = settings.wallpaperPath != null,
                hasMore = wallpaperHasMore,
                onBack = viewModel::closeWallpapers,
                onCategory = viewModel::selectWallpaperCategory,
                onSource = viewModel::selectWallpaperSource,
                onLoadMore = { viewModel.loadWallpapers(reset = false) },
                onRetry = { viewModel.loadWallpapers(reset = true) },
                onApply = viewModel::applyWallpaper,
                onApplyLocal = viewModel::applyLocalWallpaper,
                onClear = viewModel::clearWallpaper,
                loadThumb = { wallpaperItem -> viewModel.wallpaperThumb(wallpaperItem) },
                loadPreview = { wallpaperItem -> viewModel.wallpaperPreview(wallpaperItem) },
                loadLocalPreview = { uri -> viewModel.localWallpaperPreview(uri) }
            )
            !settings.onboardingDone -> OnboardingScreen(
                settings = settings,
                onMode = viewModel::setHomeMode,
                onOpenWallpapers = viewModel::openWallpapers,
                onFinish = { viewModel.setOnboardingDone(true) }
            )
            seniorSettingsOpen -> SeniorSettingsScreen(
                config = settings.senior,
                apps = allApps,
                onBack = viewModel::closeSeniorSettings,
                onEnabled = viewModel::setSeniorEnabled,
                onSize = viewModel::setSeniorSize,
                onScheme = viewModel::setSeniorScheme,
                onPackages = viewModel::setSeniorPackages,
                onAddContact = viewModel::addSeniorContact,
                onRemoveContact = viewModel::removeSeniorContact,
                onSetPin = viewModel::setSeniorSettingsPin,
                onClearPin = viewModel::clearSeniorSettingsPin,
                onLockEditing = viewModel::setSeniorLockEditing,
                onHideOtherApps = viewModel::setSeniorHideOtherApps,
                onSosEnabled = viewModel::setSeniorSosEnabled
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 96.dp)
        ) { data ->
            LauncherSnackbar(data)
        }
        }
        }
        }
    }

    selected?.let { app ->
        AppActionsDialog(
            app = app,
            favorite = settings.favoritePackages.contains(app.packageName),
            canUninstall = !app.isSystem,
            shortcuts = shortcuts,
            onShortcut = { shortcut ->
                launchApp(app, shortcut)
                viewModel.selectApp(null)
            },
            onMove = if (!desktopLocked && (allAppsMode || settings.favoritePackages.contains(app.packageName))) {
                {
                    viewModel.selectApp(null)
                    viewModel.startReorder()
                }
            } else {
                null
            },
            showFavoriteToggle = !allAppsMode,
            onRename = {
                viewModel.selectApp(null)
                renameApp = app
            },
            onCreateFolder = if (
                (allAppsMode || settings.favoritePackages.contains(app.packageName)) &&
                folders.none { app.packageName in it.packages }
            ) {
                {
                    viewModel.createFolder(app)
                    viewModel.selectApp(null)
                }
            } else {
                null
            },
            onAddToFolder = if (
                folders.isNotEmpty() &&
                folders.none { app.packageName in it.packages }
            ) {
                {
                    viewModel.openFolderPicker(app)
                    viewModel.selectApp(null)
                }
            } else {
                null
            },
            onHide = {
                viewModel.toggleHidden(app)
                viewModel.selectApp(null)
            },
            onRemoveHome = if (!allAppsMode && settings.favoritePackages.contains(app.packageName)) {
                {
                    viewModel.toggleFavorite(app)
                    viewModel.selectApp(null)
                }
            } else {
                null
            },
            onAddToDock = if (
                app.packageName !in effectiveDock &&
                dockApps.size < DockRules.MAX_APPS
            ) {
                {
                    viewModel.moveToDock(app)
                    viewModel.selectApp(null)
                }
            } else {
                null
            },
            onRemoveFromDock = if (app.packageName in effectiveDock) {
                {
                    viewModel.removeFromDock(app)
                    viewModel.selectApp(null)
                }
            } else {
                null
            },
            onLockApp = if (!desktopLocked && app.packageName !in settings.lockedPackages) {
                {
                    viewModel.selectApp(null)
                    if (settings.appLockPinHash.isEmpty()) {
                        pinSetupForLock = app
                    } else {
                        viewModel.setAppLocked(app, true)
                    }
                }
            } else {
                null
            },
            onUnlockApp = if (app.packageName in settings.lockedPackages) {
                {
                    viewModel.setAppLocked(app, false)
                    viewModel.selectApp(null)
                }
            } else {
                null
            },
            anchor = selectedAnchor,
            onDismiss = { viewModel.selectApp(null) },
            onOpen = {
                launchApp(app)
                viewModel.selectApp(null)
            },
            onToggleFavorite = {
                viewModel.toggleFavorite(app)
                viewModel.selectApp(null)
            },
            onInfo = {
                viewModel.openAppInfo(app)
                viewModel.selectApp(null)
            },
            onUninstall = {
                viewModel.requestUninstall(app)
                viewModel.selectApp(null)
            }
        )
    }

    if (weatherDetailOpen) {
        WeatherDetailDialog(
            weather = weather,
            cities = settings.weatherCities,
            activeCity = settings.weatherCity,
            onSelectCity = { viewModel.setWeatherCity(it) },
            onDismiss = { weatherDetailOpen = false }
        )
    }

    renameApp?.let { app ->
        RenameAppDialog(
            appLabel = app.label,
            hasCustom = app.packageName in settings.customLabels,
            onConfirm = { label ->
                viewModel.setCustomLabel(app.packageName, label)
                renameApp = null
            },
            onDismiss = { renameApp = null }
        )
    }

    if (showWidgetPicker) {
        HomeWidgetPickerDialog(
            onPick = { provider ->
                showWidgetPicker = false
                addWidgetProvider(provider)
            },
            onDismiss = { showWidgetPicker = false }
        )
    }

    folderPickerApp?.let { app ->
        FolderPickerPopup(
            folders = folders,
            onPick = { folder ->
                viewModel.addToFolder(folder.id, app)
                viewModel.closeFolderPicker()
            },
            onDismiss = { viewModel.closeFolderPicker() }
        )
    }

    unlockApp?.let { app ->
        PinDialog(
            title = stringResource(R.string.pin_title_enter),
            confirmLabel = stringResource(R.string.settings_open),
            message = stringResource(R.string.pin_message_enter),
            error = unlockError,
            onDismiss = {
                unlockApp = null
                unlockShortcut = null
                unlockError = null
            },
            onConfirm = { pin ->
                val now = System.currentTimeMillis()
                val waitMs = PinThrottle.remainingLockMs(now)
                if (waitMs > 0) {
                    unlockError = resources.getString(R.string.pin_error_throttled, ((waitMs + 999) / 1000).toInt())
                } else if (AppLock.matches(pin, settings.appLockPinHash)) {
                    PinThrottle.recordSuccess()
                    viewModel.upgradeLegacyPin(pin)
                    val shortcut = unlockShortcut
                    unlockApp = null
                    unlockShortcut = null
                    unlockError = null
                    if (shortcut != null) viewModel.launchShortcut(app, shortcut) else viewModel.launch(app)
                } else {
                    val penalty = PinThrottle.recordFailure(now)
                    unlockError = if (penalty > 0) {
                        resources.getString(R.string.pin_error_throttled, (penalty / 1000).toInt())
                    } else {
                        pinErrorWrongText
                    }
                }
            }
        )
    }

    pinSetupForLock?.let { app ->
        PinDialog(
            title = stringResource(R.string.pin_title_set),
            confirmLabel = stringResource(R.string.settings_save),
            message = stringResource(R.string.pin_message_lock),
            onDismiss = { pinSetupForLock = null },
            onConfirm = { pin ->
                viewModel.setAppLockPinAndLock(pin, app)
                pinSetupForLock = null
            }
        )
    }
}

@Composable
private fun LauncherSettingsLayer(
    viewModel: LauncherViewModel,
    settings: LauncherSettings,
    apps: List<AppInfo>,
    updateState: UpdateUiState,
    active: Boolean
) {
    LauncherSettingsScreen(
        settings = settings,
        apps = apps,
        onBack = viewModel::closeSettings,
        onTheme = viewModel::setThemeMode,
        onColumns = viewModel::setGridColumns,
        onRows = viewModel::setFavoriteRows,
        onGridRows = viewModel::setGridRows,
        onFolderColumns = viewModel::setFolderColumns,
        onTwoFingerGestures = viewModel::setTwoFingerGestures,
        onLabelColorMode = viewModel::setLabelColorMode,
        onPageEffect = viewModel::setPageEffect,
        onAddNewApps = viewModel::setAddNewAppsToHome,
        onAutoCompact = viewModel::setAutoCompactRemoval,
        onRandomWallpaper = viewModel::setRandomWallpaper,
        onHomeMode = viewModel::setHomeMode,
        onHomePages = viewModel::setHomePages,
        onPageIndicator = viewModel::setShowPageIndicator,
        onShowRecentInDrawer = viewModel::setShowRecentInDrawer,
        onShowFrequentInDrawer = viewModel::setShowFrequentInDrawer,
        onClearLaunchHistory = viewModel::clearLaunchHistory,
        onEffects = viewModel::setEffectsEnabled,
        onLightMode = viewModel::setLightMode,
        onIconSize = viewModel::setIconSize,
        onIconShape = viewModel::setIconShape,
        onLabelSize = viewModel::setLabelSize,
        onNotificationDots = viewModel::setNotificationDots,
        onSwipeUp = viewModel::setSwipeUpAction,
        onSwipeDown = viewModel::setSwipeDownAction,
        onDoubleTapLock = viewModel::setDoubleTapLock,
        onLockDesktop = viewModel::setLockDesktop,
        onHomeWidgets = viewModel::setHomeWidgets,
        onDock = viewModel::setDock,
        onClearFavorites = viewModel::clearFavorites,
        onSeasonal = viewModel::setSeasonalBackdrop,
        onSeason = viewModel::setSeasonChoice,
        onGlass = viewModel::setGlassEffect,
        onDynamicColor = viewModel::setDynamicColor,
        onThemedIcons = viewModel::setThemedIcons,
        onEnsureDefaultHome = viewModel::setEnsureDefaultHome,
        onDrawerBlur = viewModel::setDrawerBlur,
        onWeather = viewModel::setWeatherEnabled,
        onWeatherCity = viewModel::setWeatherCity,
        onWeatherCities = viewModel::saveWeatherCities,
        onHideLabels = viewModel::setHideLabels,
        onTwoLineLabels = viewModel::setTwoLineLabels,
        onAutoLabelColor = viewModel::setAutoLabelColor,
        onToggleHidden = viewModel::toggleHidden,
        onSetAppLockPin = viewModel::setAppLockPin,
        onClearAppLock = viewModel::clearAppLock,
        onToggleLocked = { app -> viewModel.setAppLocked(app, app.packageName !in settings.lockedPackages) },
        onExport = viewModel::exportSettings,
        onRestore = viewModel::restoreSettings,
        onRestoreAutoBackup = viewModel::restoreAutoBackup,
        onOpenWallpapers = viewModel::openWallpapers,
        onClearWallpaper = viewModel::clearWallpaper,
        onOpenSeniorSettings = viewModel::openSeniorSettings,
        onOpenOnboarding = {
            viewModel.closeSettings()
            viewModel.setOnboardingDone(false)
        },
        updateState = updateState,
        onCheckUpdates = viewModel::checkForUpdates,
        onAutoCheckUpdates = viewModel::checkForUpdatesIfStale,
        active = active
    )
}

@Composable
private fun DashboardLayer(
    weather: WeatherData?,
    note: String,
    onNoteChange: (String) -> Unit,
    onDragProgress: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noteNow = rememberUpdatedState(onNoteChange)
    val progressNow = rememberUpdatedState(onDragProgress)
    val endNow = rememberUpdatedState(onDragEnd)
    val noteCallback = remember { { value: String -> noteNow.value(value) } }
    val dragCallback = remember { { value: Float -> progressNow.value(value) } }
    val endCallback = remember { { endNow.value() } }
    DashboardScreen(
        weather = weather,
        note = note,
        onNoteChange = noteCallback,
        onDragProgress = dragCallback,
        onDragEnd = endCallback,
        modifier = modifier
    )
}

private const val HOME_APPWIDGET_HOST_ID = 20001