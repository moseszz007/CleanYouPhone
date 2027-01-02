package com.gathin.phonehome.ui

import androidx.core.content.edit
import com.gathin.phonehome.data.model.DeviceTier
import android.os.Build
import android.app.ActivityManager
import com.gathin.phonehome.data.model.LaunchFrequency
import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.net.Uri
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.AppRepository
import com.gathin.phonehome.data.AppShortcut
import com.gathin.phonehome.data.AutoBackup
import com.gathin.phonehome.data.SettingsRepository
import com.gathin.phonehome.data.SettingsBackup
import com.gathin.phonehome.data.ShortcutRepository
import com.gathin.phonehome.data.UpdateChecker
import com.gathin.phonehome.data.model.AppLock
import com.gathin.phonehome.data.model.AutoFolderApp
import com.gathin.phonehome.data.model.AutoFolderKind
import com.gathin.phonehome.data.model.AutoFolders
import com.gathin.phonehome.data.model.DockRules
import com.gathin.phonehome.data.model.DrawerBlur
import com.gathin.phonehome.data.model.FOLDER_TOKEN_PREFIX
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.GAP_TOKEN_PREFIX
import com.gathin.phonehome.data.model.HomeAppWidget
import com.gathin.phonehome.data.model.WIDGET_TOKEN_PREFIX
import com.gathin.phonehome.data.model.HomeItem
import com.gathin.phonehome.data.model.HomeMode
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.PageEffects
import com.gathin.phonehome.data.model.SeniorModeConfig
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.SeniorSize
import com.gathin.phonehome.data.model.ThemeMode
import com.gathin.phonehome.data.model.UpdateUiState
import com.gathin.phonehome.data.model.WeatherCities
import com.gathin.phonehome.data.wallpaper.Wallpaper
import com.gathin.phonehome.data.wallpaper.WallpaperApi
import com.gathin.phonehome.data.wallpaper.WallpaperCategory
import com.gathin.phonehome.data.wallpaper.WallpaperCropSpec
import com.gathin.phonehome.data.wallpaper.WallpaperSource
import com.gathin.phonehome.data.wallpaper.WallpaperStore
import com.gathin.phonehome.data.weather.WeatherCache
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.WeatherRepository
import com.gathin.phonehome.ui.components.AppIconCache
import com.gathin.phonehome.util.PackageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val appRepository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val wallpaperStore = WallpaperStore(application)
    private val backgroundReload = MutableStateFlow(0)
    private val systemWallpaperReload = MutableStateFlow(0)
    private val wallpaperChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_WALLPAPER_CHANGED) systemWallpaperReload.value += 1
        }
    }
    private val weatherRepository = WeatherRepository()
    private val shortcutRepository = ShortcutRepository(application)

    /** Exact package -> folder catalog loaded from the bundled F-Droid index asset. */
    @Volatile
    private var catalogKnown: Map<String, AutoFolderKind> = emptyMap()

    val apps: StateFlow<List<AppInfo>> = appRepository.apps

    private val _settingsLoaded = MutableStateFlow(false)
    private val _iconsWarmed = MutableStateFlow(false)

    /** True once stored settings, the first app scan and the first-screen icons are ready. */
    val ready: StateFlow<Boolean> = combine(appRepository.loaded, _settingsLoaded) { appsLoaded, settingsLoaded ->
        appsLoaded && settingsLoaded
    }.combine(_iconsWarmed) { base, iconsReady ->
        base && iconsReady
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val settings: StateFlow<LauncherSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    /** Apps with user-defined names applied; used everywhere the launcher shows labels. */
    val displayApps: StateFlow<List<AppInfo>> = combine(apps, settings) { list, s ->
        if (s.customLabels.isEmpty()) {
            list
        } else {
            list.map { app ->
                val custom = s.customLabels[app.packageName]
                if (custom != null && custom != app.label) app.copy(label = custom) else app
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<FolderData>> = settings.map { it.folders }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _drawerOpen = MutableStateFlow(false)
    val drawerOpen: StateFlow<Boolean> = _drawerOpen.asStateFlow()
    private val _searchFocus = MutableStateFlow(0)
    val searchFocus: StateFlow<Int> = _searchFocus.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<String>>(emptyList())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _undo = MutableStateFlow<UndoSnapshot?>(null)
    val undo: StateFlow<UndoSnapshot?> = _undo.asStateFlow()

    private val _selectedApp = MutableStateFlow<AppInfo?>(null)
    val selectedApp: StateFlow<AppInfo?> = _selectedApp.asStateFlow()
    private val _selectedAnchor = MutableStateFlow<Rect?>(null)
    val selectedAnchor: StateFlow<Rect?> = _selectedAnchor.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    private val _reorderMode = MutableStateFlow(false)
    val reorderMode: StateFlow<Boolean> = _reorderMode.asStateFlow()

    private val _wallpapersOpen = MutableStateFlow(false)
    val wallpapersOpen: StateFlow<Boolean> = _wallpapersOpen.asStateFlow()

    private val _seniorSettingsOpen = MutableStateFlow(false)
    val seniorSettingsOpen: StateFlow<Boolean> = _seniorSettingsOpen.asStateFlow()

    private val _wallpapers = MutableStateFlow<List<Wallpaper>>(emptyList())
    val wallpapers: StateFlow<List<Wallpaper>> = _wallpapers.asStateFlow()

    private val _wallpaperLoading = MutableStateFlow(false)
    val wallpaperLoading: StateFlow<Boolean> = _wallpaperLoading.asStateFlow()

    private val _wallpaperError = MutableStateFlow<String?>(null)
    val wallpaperError: StateFlow<String?> = _wallpaperError.asStateFlow()

    private val _wallpaperCategory = MutableStateFlow(WallpaperCategory.NATURE)
    val wallpaperCategory: StateFlow<WallpaperCategory> = _wallpaperCategory.asStateFlow()

    private val _wallpaperSource = MutableStateFlow(WallpaperSource.WALLHAVEN)
    val wallpaperSource: StateFlow<WallpaperSource> = _wallpaperSource.asStateFlow()

    private val _wallpaperBackground = MutableStateFlow<ImageBitmap?>(null)
    val wallpaperBackground: StateFlow<ImageBitmap?> = _wallpaperBackground.asStateFlow()

    private val _wallpaperLuminance = MutableStateFlow<Float?>(null)
    val wallpaperLuminance: StateFlow<Float?> = _wallpaperLuminance.asStateFlow()

    private val _drawerBackground = MutableStateFlow<ImageBitmap?>(null)
    val drawerBackground: StateFlow<ImageBitmap?> = _drawerBackground.asStateFlow()

    private val _applyingWallpaper = MutableStateFlow(false)
    val applyingWallpaper: StateFlow<Boolean> = _applyingWallpaper.asStateFlow()

    private val _weather = MutableStateFlow<WeatherData?>(null)
    val weather: StateFlow<WeatherData?> = _weather.asStateFlow()

    private val _shortcuts = MutableStateFlow<List<AppShortcut>>(emptyList())
    val shortcuts: StateFlow<List<AppShortcut>> = _shortcuts.asStateFlow()
    private var shortcutsJob: Job? = null

    private var wallpaperPage = 0
    private var wallpaperJob: Job? = null
    private var wallpaperSeed: String? = null
    private val _wallpaperHasMore = MutableStateFlow(false)
    val wallpaperHasMore: StateFlow<Boolean> = _wallpaperHasMore.asStateFlow()

    private val settingsMutex = Mutex()
    private var defaultDockCache: List<String>? = null
    private val _homeEpoch = MutableStateFlow(0)
    val homeEpoch: StateFlow<Int> = _homeEpoch.asStateFlow()
    private val _launcherResumeTick = MutableStateFlow(0)
    val launcherResumeTick: StateFlow<Int> = _launcherResumeTick.asStateFlow()
    private val _unlockTick = MutableStateFlow(0)
    val unlockTick: StateFlow<Int> = _unlockTick.asStateFlow()
    private var lastUnlockTickAt = 0L

    private val _homePressTick = MutableStateFlow(0)
    val homePressTick: StateFlow<Int> = _homePressTick.asStateFlow()

    /** HOME pressed while the launcher is already in front: close overlays and return to page 0. */
    fun onHomeKeyPressed() {
        goHome()
        _homeEpoch.value += 1
        _homePressTick.value += 1
    }

    private var lastLauncherResumeAt = 0L

    /**
     * Called from MainActivity on return from another app (onNewIntent HOME and/or onResume).
     * Debounced so the two callbacks of one transition produce a single animation.
     */
    /** Keyguard dismissed / screen unlocked: plays the soft unlock reveal on the home screen. */
    fun onScreenUnlocked() {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastUnlockTickAt < 450L) return
        lastUnlockTickAt = now
        _unlockTick.value += 1
    }

    fun onLauncherResumed() {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastLauncherResumeAt < 500L) return
        lastLauncherResumeAt = now
        _launcherResumeTick.value += 1
    }
    private val _folderPickerApp = MutableStateFlow<AppInfo?>(null)
    val folderPickerApp: StateFlow<AppInfo?> = _folderPickerApp.asStateFlow()
    private val _launchError = MutableStateFlow<String?>(null)
    val launchError: StateFlow<String?> = _launchError.asStateFlow()
    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    private val _recentPackages = MutableStateFlow<List<String>>(emptyList())
    val recentPackages: StateFlow<List<String>> = _recentPackages.asStateFlow()
    private val _frequentPackages = MutableStateFlow<List<String>>(emptyList())
    val frequentPackages: StateFlow<List<String>> = _frequentPackages.asStateFlow()
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()
    fun openFolderPicker(app: AppInfo) { _folderPickerApp.value = app }
    fun closeFolderPicker() { _folderPickerApp.value = null }
    fun clearLaunchError() { _launchError.value = null }
    private var lastUpdateCheckAt = 0L

    fun checkForUpdates() {
        launchUpdateCheck()
    }

    /** Quiet check when settings open: repeats network request at most once per 30 minutes. */
    fun checkForUpdatesIfStale() {
        val state = _updateState.value
        if (state == UpdateUiState.Checking) return
        val fresh = state is UpdateUiState.UpToDate || state is UpdateUiState.Available
        if (fresh && System.currentTimeMillis() - lastUpdateCheckAt < 30 * 60_000L) return
        launchUpdateCheck()
    }

    private fun launchUpdateCheck() {
        if (_updateState.value == UpdateUiState.Checking) return
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch {
            val app = getApplication<Application>()
            val current = runCatching {
                @Suppress("DEPRECATION")
                app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: ""
            }.getOrDefault("")
            _updateState.value = UpdateChecker.check(current)
            lastUpdateCheckAt = System.currentTimeMillis()
        }
    }

    val filteredApps: StateFlow<List<AppInfo>> = combine(displayApps, _query, settings) { list, q, s ->
        val visible = list.filter { it.packageName !in s.hiddenPackages }
        if (q.isBlank()) visible else visible.filter { it.label.contains(q, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val homeItems: StateFlow<List<HomeItem>> = combine(displayApps, settings) { list, s ->
        val visible = list.filter { it.packageName !in s.hiddenPackages }.distinctBy { it.packageName }
        val byPackage = visible.associateBy { it.packageName }
        val byFolder = s.folders.associateBy { it.id }
        val byWidget = s.appWidgets.associateBy { it.id }
        val inFolders = s.folders.flatMap { it.packages }.toSet()
        val dockPackages = dockForSettings(s).toSet()
        if (s.homeMode == HomeMode.ALL_APPS) {
            val seen = mutableSetOf<String>()
            val items = mutableListOf<HomeItem>()
            s.screenOrder.forEach { token ->
                if (!seen.add(token)) return@forEach
                if (token.startsWith(FOLDER_TOKEN_PREFIX)) {
                    val id = token.removePrefix(FOLDER_TOKEN_PREFIX)
                    byFolder[id]?.let { items += HomeItem.Folder(it) }
                } else if (token.startsWith(GAP_TOKEN_PREFIX)) {
                    items += HomeItem.Gap(token.removePrefix(GAP_TOKEN_PREFIX))
                } else if (token.startsWith(WIDGET_TOKEN_PREFIX)) {
                    val id = token.removePrefix(WIDGET_TOKEN_PREFIX).toIntOrNull()
                    byWidget[id]?.let { items += HomeItem.AppWidget(it) }
                } else if (token in byPackage && token !in inFolders && token !in dockPackages) {
                    items += HomeItem.App(byPackage.getValue(token))
                }
            }
            visible
                .filter { it.packageName !in inFolders && it.packageName !in dockPackages && seen.add(it.packageName) }
                .forEach { items += HomeItem.App(it) }
            s.folders
                .filter { FOLDER_TOKEN_PREFIX + it.id !in seen }
                .forEach { items += HomeItem.Folder(it) }
            s.appWidgets
                .filter { WIDGET_TOKEN_PREFIX + it.id !in seen }
                .forEach { items += HomeItem.AppWidget(it) }
            items
        } else if (!s.favoritesInitialized) {
            visible.filter { it.packageName !in dockPackages }.take(12).map { HomeItem.App(it) }
        } else {
            val seen = mutableSetOf<String>()
            val items = mutableListOf<HomeItem>()
            s.favoriteOrder.forEach { token ->
                if (!seen.add(token)) return@forEach
                if (token.startsWith(FOLDER_TOKEN_PREFIX)) {
                    val id = token.removePrefix(FOLDER_TOKEN_PREFIX)
                    byFolder[id]?.let { items += HomeItem.Folder(it) }
                } else if (token.startsWith(GAP_TOKEN_PREFIX)) {
                    items += HomeItem.Gap(token.removePrefix(GAP_TOKEN_PREFIX))
                } else if (token.startsWith(WIDGET_TOKEN_PREFIX)) {
                    val id = token.removePrefix(WIDGET_TOKEN_PREFIX).toIntOrNull()
                    byWidget[id]?.let { items += HomeItem.AppWidget(it) }
                } else if (token in s.favoritePackages && token !in dockPackages && token !in inFolders) {
                    byPackage[token]?.let { items += HomeItem.App(it) }
                }
            }
            visible
                .filter {
                    it.packageName in s.favoritePackages &&
                        it.packageName !in dockPackages &&
                        it.packageName !in inFolders &&
                        it.packageName !in seen
                }
                .forEach { items += HomeItem.App(it) }
            s.folders
                .filter { FOLDER_TOKEN_PREFIX + it.id !in seen }
                .forEach { items += HomeItem.Folder(it) }
            s.appWidgets
                .filter { WIDGET_TOKEN_PREFIX + it.id !in seen }
                .forEach { items += HomeItem.AppWidget(it) }
            items
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val seniorApps: StateFlow<List<AppInfo>> = combine(displayApps, settings) { list, s ->
        val visible = list.filter { it.packageName !in s.hiddenPackages }
        val byPackage = visible.associateBy { it.packageName }
        val configured = s.senior.packages.mapNotNull { byPackage[it] }
        if (configured.isNotEmpty()) {
            configured
        } else {
            val favorites = s.favoriteOrder.mapNotNull { token ->
                if (token.startsWith(FOLDER_TOKEN_PREFIX) || token.startsWith(GAP_TOKEN_PREFIX)) {
                    null
                } else {
                    byPackage[token]
                }
            }
            if (favorites.isNotEmpty()) favorites.take(8) else visible.take(8)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dockApps: StateFlow<List<AppInfo>> = combine(displayApps, settings) { list, s ->
        val dock = dockForSettings(s)
        dock.asSequence()
            .filter { it !in s.hiddenPackages }
            .distinct()
            .mapNotNull { pkg -> list.firstOrNull { it.packageName == pkg } }
            .take(DockRules.MAX_APPS)
            .toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        _searchHistory.value = loadSearchHistory()
        // Newly installed apps -> home screen (opt-in, undoable from the snackbar).
        viewModelScope.launch {
            var known: Set<String>? = null
            apps.collect { list ->
                val pkgs = list.map { it.packageName }.toSet()
                val previous = known
                if (previous == null) {
                    if (list.isNotEmpty()) known = pkgs
                    return@collect
                }
                known = pkgs
                val added = pkgs - previous
                if (added.isEmpty()) return@collect
                settingsMutex.withLock {
                    val current = settingsRepository.settings.first()
                    if (!current.addNewAppsToHome || current.homeMode == HomeMode.ALL_APPS) return@withLock
                    val targets = added.filter { pkg ->
                        pkg !in current.hiddenPackages && pkg !in current.favoritePackages &&
                            current.folders.none { pkg in it.packages }
                    }
                    if (targets.isEmpty()) return@withLock
                    val label = list.firstOrNull { it.packageName == targets.first() }?.label ?: targets.first()
                    recordUndoWithLabel(
                        getApplication<Application>().getString(R.string.undo_new_app_added, label),
                        current
                    )
                    targets.forEach { settingsRepository.setFavorite(it, true) }
                    settingsRepository.setFavoriteOrder((current.favoriteOrder + targets).distinct())
                }
            }
        }
        // Weak device (low-RAM, <= 2 GB or Android 8-9): switch the lite mode on once per device.
        applyAutoLightModeIfNeeded()
        // Icon cache budget follows lite mode (weak devices, senior mode and manual light mode: 4 MB).
        viewModelScope.launch {
            settingsRepository.settings.collect { s -> AppIconCache.setLiteMode(s.lightMode || s.senior.enabled) }
        }
        // "Frequently used" row: persisted launch counts minus what is already shown in "Recent".
        viewModelScope.launch {
            combine(settingsRepository.launchCounts, _recentPackages) { counts, recent ->
                LaunchFrequency.top(counts, exclude = recent.toSet())
            }.collect { list -> _frequentPackages.value = list }
        }
        // System wallpaper changed (Settings, another launcher, our own mirroring) -> reload the mirrored background.
        ContextCompat.registerReceiver(
            application, wallpaperChangedReceiver,
            IntentFilter(Intent.ACTION_WALLPAPER_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        viewModelScope.launch {
            settingsRepository.settings.first()
            _settingsLoaded.value = true
        }
        viewModelScope.launch {
            // Warm the icon cache for the dock and the first screen before the home appears, so
            // a cold start (e.g. right after unlocking a long-idle phone) shows finished icons
            // instead of grey placeholders that pop in one by one.
            val firstSettings = settingsRepository.settings.first()
            appRepository.loaded.first { it }
            val list = apps.value
            withContext(Dispatchers.IO) {
                val byPkg = list.associateBy { it.packageName }
                val dock = dockForSettings(firstSettings).mapNotNull { byPkg[it] }
                val home = if (firstSettings.homeMode == HomeMode.ALL_APPS) {
                    (firstSettings.screenOrder + list.map { it.packageName })
                        .distinct()
                        .mapNotNull { byPkg[it] }
                } else {
                    val primary = if (firstSettings.favoriteOrder.isNotEmpty()) {
                        firstSettings.favoriteOrder
                    } else if (firstSettings.favoritePackages.isNotEmpty()) {
                        list.filter { it.packageName in firstSettings.favoritePackages }.map { it.packageName }
                    } else {
                        list.map { it.packageName }
                    }
                    primary.mapNotNull { byPkg[it] }
                }
                val targets = (dock + home).distinctBy { it.packageName }.take(24)
                val ctx = getApplication<Application>()
                coroutineScope {
                    targets.forEach { app ->
                        launch { com.gathin.phonehome.ui.components.AppIconCache.load(ctx, app.packageName, app.activityName) }
                    }
                }
            }
            _iconsWarmed.value = true
        }
        viewModelScope.launch {
            // Bundled package -> folder catalog (built from the open F-Droid index); tiny text
            // asset, parsed off the main thread once and kept for exact package lookups.
            val ctx = getApplication<Application>()
            catalogKnown = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.assets.open("auto_folders_fdroid.txt").bufferedReader().useLines { lines ->
                        AutoFolders.parseCatalog(lines)
                    }
                }.getOrDefault(emptyMap())
            }
        }
        viewModelScope.launch {
            val loaded = apps.first { it.isNotEmpty() }
            val current = settingsRepository.settings.first()
            if (!current.favoritesInitialized) {
                val dockPackages = dockForSettings(current).toSet()
                val initial = if (current.favoritePackages.isEmpty()) {
                    loaded.filter { it.packageName !in dockPackages }.take(12)
                } else {
                    loaded.filter { it.packageName in current.favoritePackages }
                }
                initial.forEach { settingsRepository.setFavorite(it.packageName, true) }
                settingsRepository.setFavoriteOrder(initial.map { it.packageName })
                settingsRepository.setFavoritesInitialized(true)
            }
            _wallpaperCategory.value = WallpaperCategory.fromKey(current.wallpaperCategory)
        }
        viewModelScope.launch {
            combine(
                settingsRepository.settings
                    .map { Triple(it.wallpaperPath, it.lightMode, it.drawerBlur) }
                    .distinctUntilChanged(),
                combine(backgroundReload, systemWallpaperReload) { a, b -> a + b }
            ) { spec, _ -> spec }
                .collect { (path, light, drawerBlur) ->
                    // No custom launcher wallpaper -> mirror the system wallpaper, so the launcher,
                    // Recents and the lock screen always show the same background.
                    val managedPath = path?.takeIf { wallpaperStore.isManagedWallpaper(it) }
                    val background = when {
                        managedPath != null -> wallpaperStore.loadBackground(managedPath)
                        path == null -> withContext(Dispatchers.IO) { wallpaperStore.loadSystemWallpaper() }
                        else -> null
                    }
                    _wallpaperBackground.value = background
                    _wallpaperLuminance.value = background?.let { wallpaperStore.luminance(it) }
                    // The blurred drawer backdrop is a full-screen bitmap: build it only when
                    // the drawer is actually opened (in "all apps on screens" mode it is never
                    // needed, so it must not sit in memory or slow down startup).
                    drawerBgSpec = if (light) null else DrawerBgSpec(managedPath, DrawerBlur.radius(drawerBlur))
                    if (drawerBgSpec == null) {
                        drawerBgLoadedFor = null
                        _drawerBackground.value = null
                    } else if (_drawerOpen.value) {
                        loadDrawerBackground()
                    }
                }
        }
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            settings.map { it.weatherEnabled to it.weatherCity }
                .distinctUntilChanged()
                .collectLatest { (enabled, city) ->
                    if (!enabled) {
                        _weather.value = null
                    } else {
                        _weather.value = WeatherCache.load(appContext, city)
                        while (isActive) {
                            val fresh = try {
                                weatherRepository.load(city)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                null
                            }
                            if (fresh != null) {
                                _weather.value = fresh
                                WeatherCache.save(appContext, city, fresh)
                                delay(30 * 60_000L)
                            } else {
                                delay(2 * 60_000L)
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            apps.collect { defaultDockCache = null }
        }
        // Keep a debounced JSON snapshot of the settings for quick recovery ("auto backup").
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            settingsRepository.settings
                .distinctUntilChanged()
                .collectLatest { current ->
                    delay(1_500)
                    if (current.onboardingDone) {
                        val json = SettingsBackup.toJson(current)
                        withContext(Dispatchers.IO) { AutoBackup.save(appContext, json) }
                    }
                }
        }
    }

    fun refresh() {
        appRepository.refresh(immediate = true)
    }

    private data class DrawerBgSpec(val path: String?, val blur: Int)
    private var drawerBgSpec: DrawerBgSpec? = null
    private var drawerBgLoadedFor: DrawerBgSpec? = null

    private fun loadDrawerBackground() {
        val spec = drawerBgSpec ?: return
        if (drawerBgLoadedFor == spec && _drawerBackground.value != null) return
        drawerBgLoadedFor = spec
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                if (spec.path != null) {
                    wallpaperStore.loadBlurredBackground(spec.path, spec.blur)
                } else {
                    wallpaperStore.loadBlurredSystemBackground(_wallpaperBackground.value, spec.blur)
                }
            }
            if (drawerBgSpec == spec) {
                _drawerBackground.value = bmp
            } else {
                drawerBgLoadedFor = null
            }
        }
    }

    /**
     * First launch on a device (or after a device change): enable the lite mode on weak hardware.
     * The decision is recorded per device, so the user's later choice in Settings is never overridden.
     */
    private fun applyAutoLightModeIfNeeded() {
        val app = getApplication<Application>()
        val prefs = app.getSharedPreferences("ui_hints", Context.MODE_PRIVATE)
        val fingerprint = DeviceTier.fingerprint(Build.MANUFACTURER, Build.MODEL, Build.DEVICE)
        if (prefs.getString("auto_light_device", null) == fingerprint) return
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val weak = DeviceTier.isWeakDevice(
            isLowRamDevice = am?.isLowRamDevice == true,
            totalMemBytes = info.totalMem,
            sdkInt = Build.VERSION.SDK_INT
        )
        prefs.edit { putString("auto_light_device", fingerprint) }
        if (weak) {
            viewModelScope.launch {
                settingsMutex.withLock { settingsRepository.setLightMode(true) }
            }
        }
    }

    private fun isLiteMode(): Boolean {
        val s = settings.value
        return s.lightMode || s.senior.enabled
    }

    /** Activity.onTrimMemory: drop rebuildable caches so the process survives in background (no cold start on return). */
    fun onTrimMemory(level: Int) {
        when (level) {
            ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                AppIconCache.trimTo(if (isLiteMode()) 2 * 1024 * 1024 else 3 * 1024 * 1024)
                wallpaperStore.trimForBackground(dropBackground = false)
                _drawerBackground.value = null
                drawerBgLoadedFor = null
            }
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE,
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW,
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL,
            ComponentCallbacks2.TRIM_MEMORY_BACKGROUND,
            ComponentCallbacks2.TRIM_MEMORY_MODERATE,
            ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> {
                AppIconCache.trimTo(if (isLiteMode()) 1024 * 1024 else 1536 * 1024)
                wallpaperStore.trimForBackground(dropBackground = true)
                _drawerBackground.value = null
                drawerBgLoadedFor = null
                _wallpaperBackground.value = null
                _wallpaperLuminance.value = null
            }
        }
    }

    /** MainActivity.onResume: re-decode the mirrored/custom background if a trim dropped it. */
    fun onLauncherVisible() {
        if (_wallpaperBackground.value == null) backgroundReload.value += 1
        maybeRotateRandomWallpaper()
    }

    private var lastRandomWallpaperCheck = 0L

    /** Random wallpaper rotation (opt-in): at most once per 6 hours, checked on launcher resume. */
    private fun maybeRotateRandomWallpaper() {
        val now = System.currentTimeMillis()
        if (now - lastRandomWallpaperCheck < 60_000L) return
        lastRandomWallpaperCheck = now
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            if (!current.randomWallpaper) return@launch
            val app = getApplication<Application>()
            val prefs = app.getSharedPreferences("wallpaper_auto", Context.MODE_PRIVATE)
            val last = prefs.getLong("last_random_at", 0L)
            if (now - last < 6 * 3600_000L) return@launch
            val page = (1..8).random()
            val wp = runCatching {
                WallpaperApi.search(_wallpaperSource.value, WallpaperCategory.RANDOM, page, null).items.firstOrNull()
            }.getOrNull() ?: return@launch
            val file = runCatching { wallpaperStore.apply(wp) }.getOrNull() ?: return@launch
            prefs.edit { putLong("last_random_at", now) }
            settingsRepository.setWallpaper(file.absolutePath, WallpaperCategory.RANDOM.key)
            withContext(Dispatchers.IO) {
                wallpaperStore.setSystemWallpaper(file)
                wallpaperStore.clearOld(wp.id)
            }
        }
    }

    fun openDrawer() {
        _drawerOpen.value = true
        loadDrawerBackground()
    }

    /**
     * Builds the blurred wallpaper backdrop on demand: the folder popup background and the
     * Widgets page glass cards need it without opening the app drawer first.
     */
    fun ensureGlassBackdrop() {
        loadDrawerBackground()
    }

    fun openSearch() {
        _query.value = ""
        _drawerOpen.value = true
        _searchFocus.value += 1
        loadDrawerBackground()
    }

    fun closeDrawer() {
        _drawerOpen.value = false
        _query.value = ""
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    private fun searchHistoryPrefs() =
        getApplication<Application>().getSharedPreferences("search_history", Context.MODE_PRIVATE)

    private fun loadSearchHistory(): List<String> =
        searchHistoryPrefs().getString("items", "").orEmpty()
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(5)

    /** Remembers a drawer query once an app or a web search is launched from the results. */
    fun recordSearch(raw: String) {
        val value = raw.trim().take(64)
        if (value.length < 2) return
        val next = (listOf(value) + loadSearchHistory().filterNot { it.equals(value, ignoreCase = true) }).take(5)
        _searchHistory.value = next
        searchHistoryPrefs().edit { putString("items", next.joinToString("\n")) }
    }

    fun clearSearchHistory() {
        _searchHistory.value = emptyList()
        searchHistoryPrefs().edit { remove("items") }
    }

    fun selectApp(app: AppInfo?, anchor: Rect? = null) {
        _selectedApp.value = app
        _selectedAnchor.value = if (app == null) null else anchor
        shortcutsJob?.cancel()
        _shortcuts.value = emptyList()
        if (app != null) {
            shortcutsJob = viewModelScope.launch {
                _shortcuts.value = shortcutRepository.load(app.packageName)
            }
        }
    }

    fun launchShortcut(app: AppInfo, shortcut: AppShortcut) {
        rememberRecent(app.packageName)
        if (!shortcutRepository.launch(app.packageName, shortcut.id)) {
            _launchError.value = getApplication<Application>().getString(R.string.vm_shortcut_unavailable)
        }
    }

    fun openSettings() { _settingsOpen.value = true }
    fun closeSettings() {
        _settingsOpen.value = false
        _reorderMode.value = false
    }

    fun openSeniorSettings() { _seniorSettingsOpen.value = true }
    fun closeSeniorSettings() { _seniorSettingsOpen.value = false }

    private fun updateSenior(transform: (SeniorModeConfig) -> SeniorModeConfig) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                settingsRepository.setSeniorConfig(transform(current.senior))
            }
        }
    }

    fun setSeniorEnabled(enabled: Boolean) = updateSenior { it.copy(enabled = enabled) }

    fun setSeniorSize(size: SeniorSize) = updateSenior { it.copy(size = size) }

    fun setSeniorScheme(scheme: SeniorScheme) = updateSenior { it.copy(scheme = scheme) }

    fun setSeniorPackages(packages: List<String>) =
        updateSenior { it.copy(packages = packages.distinct()) }

    fun addSeniorContact(name: String, number: String) = updateSenior { it.withContact(name, number) }

    fun removeSeniorContact(number: String) = updateSenior { it.withoutContact(number) }

    fun setSeniorSettingsPin(pin: String) {
        if (!AppLock.isValidPin(pin)) return
        val hash = AppLock.hashPin(pin, AppLock.newSaltHex())
        updateSenior { it.copy(settingsPinHash = hash) }
    }

    fun clearSeniorSettingsPin() = updateSenior { it.copy(settingsPinHash = "") }

    fun setSeniorLockEditing(locked: Boolean) = updateSenior { it.copy(lockEditing = locked) }

    fun setSeniorHideOtherApps(hidden: Boolean) = updateSenior { it.copy(hideOtherApps = hidden) }

    fun setSeniorSosEnabled(enabled: Boolean) = updateSenior { it.copy(sosEnabled = enabled) }

    fun goHome() {
        var changed = false
        if (_drawerOpen.value) { _drawerOpen.value = false; changed = true }
        if (_query.value.isNotEmpty()) { _query.value = ""; changed = true }
        if (_settingsOpen.value) { _settingsOpen.value = false; changed = true }
        if (_wallpapersOpen.value) { _wallpapersOpen.value = false; changed = true }
        if (_seniorSettingsOpen.value) { _seniorSettingsOpen.value = false; changed = true }
        if (_reorderMode.value) { _reorderMode.value = false; changed = true }
        if (selectedApp.value != null) { selectApp(null); changed = true }
        if (_folderPickerApp.value != null) { _folderPickerApp.value = null; changed = true }
        // Only ask the home screen to reset transient state when something was actually open,
        // so returning from an app does not recompose the whole launcher.
        if (changed) _homeEpoch.value++
    }
    fun openWallpapers() {
        _wallpapersOpen.value = true
        if (_wallpapers.value.isEmpty()) loadWallpapers(reset = true)
    }
    fun closeWallpapers() { _wallpapersOpen.value = false; _wallpaperError.value = null }
    fun clearFavorites() { viewModelScope.launch { settingsRepository.clearFavorites() } }

    fun startReorder() {
        _drawerOpen.value = false
        _query.value = ""
        _reorderMode.value = true
    }
    fun finishReorder() { _reorderMode.value = false }

    fun reorderHome(packages: List<String>) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val isAll = current.homeMode == HomeMode.ALL_APPS
                val oldOrder = if (isAll) current.screenOrder else current.favoriteOrder
                if (oldOrder == packages) return@withLock
                // Drag/reorder can be undone from the snackbar, including moves in edit mode.
                recordUndo(R.string.undo_moved, current)
                if (isAll) {
                    settingsRepository.setScreenOrder(packages)
                } else {
                    settingsRepository.setFavoriteOrder(packages)
                }
            }
        }
    }

    fun setHomeMode(mode: HomeMode) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setHomeMode(mode)
            }
        }
    }

    fun setHomePages(pages: Int) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setHomePages(pages)
            }
        }
    }

    fun setShowPageIndicator(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setShowPageIndicator(enabled)
            }
        }
    }

    fun setShowRecentInDrawer(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock { settingsRepository.setShowRecentInDrawer(enabled) }
        }
    }

    fun setShowFrequentInDrawer(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock { settingsRepository.setShowFrequentInDrawer(enabled) }
        }
    }

    fun clearLaunchHistory() {
        _recentPackages.value = emptyList()
        viewModelScope.launch {
            settingsMutex.withLock { settingsRepository.clearLaunchCounts() }
        }
    }

    fun setEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setEffectsEnabled(enabled)
            }
        }
    }

    fun setEnsureDefaultHome(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setEnsureDefaultHome(enabled) }
    }

    /**
     * Applies a layout captured from the stock launcher (by accessibility service): pages,
     * row/column order, folders and dock. Called on every launcher resume; no-op when no
     * captured result file exists.
     */
    private var layoutImportInProgress = false

    private data class PendingImportPlan(
        val tokens: List<String>,
        val folders: List<FolderData>,
        val favoritePackages: Set<String>,
        val dockPackages: List<String>,
        val installed: List<AppInfo>,
        val summary: String
    )

    private var pendingImportPlan: PendingImportPlan? = null

    // Non-null while the "Import layout" preview dialog is shown; holds the report text.
    private val _importPreview = MutableStateFlow<String?>(null)
    val importPreview: StateFlow<String?> = _importPreview.asStateFlow()

    /**
     * Builds a preview of the layout captured from the stock launcher (pages, folders, apps,
     * skipped labels). Nothing is written to settings until the user confirms the preview via
     * [confirmImportedLayout]. Called on every launcher resume; no-op when no captured result
     * file exists or a preview is already pending.
     */
    fun applyImportedLayoutIfAny() {
        if (layoutImportInProgress || pendingImportPlan != null) return
        layoutImportInProgress = true
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            try {
                // Filesystem check/read off the main thread: this runs on every resume right
                // before the frame shown when returning home.
                val result = withContext(Dispatchers.IO) {
                    if (!com.gathin.phonehome.access.LayoutImport.hasResult(ctx)) null
                    else com.gathin.phonehome.access.LayoutImport.peekResult(ctx)
                } ?: return@launch
                // The app list may still be loading (e.g. the accessibility service started the
                // activity in a fresh process after copying the stock layout). Wait for it instead
                // of consuming and silently dropping the captured layout.
                val installed = if (apps.value.isNotEmpty()) {
                    apps.value
                } else {
                    withTimeoutOrNull(8000L) { apps.first { it.isNotEmpty() } } ?: emptyList()
                }
                if (installed.isEmpty()) return@launch
                val plan = settingsMutex.withLock {
                    val current = settingsRepository.settings.first()
                    fun norm(s: String): String = com.gathin.phonehome.access.LayoutImportParsing.normalizeLabel(s)
                    fun core(s: String): String = com.gathin.phonehome.access.LayoutImportParsing.coreLabel(s)
                    val byLabel = installed.groupBy { norm(it.label) }
                    val byCore = installed.groupBy { core(it.label) }
                    fun match(label: String): AppInfo? {
                        val n = norm(label)
                        if (n.isEmpty()) return null
                        byLabel[n]?.firstOrNull()?.let { return it }
                        val c = core(label)
                        if (c.isNotEmpty()) {
                            val byCoreMatch = byCore[c].orEmpty().distinctBy { it.packageName }
                            if (byCoreMatch.size == 1) return byCoreMatch.first()
                        }
                        val fuzzy = installed.filter {
                            val l = norm(it.label)
                            l.isNotEmpty() && minOf(l.length, n.length) >= 4 && (l.startsWith(n) || n.startsWith(l))
                        }.distinctBy { it.packageName }
                        return if (fuzzy.size == 1) fuzzy.first() else null
                    }
                    val tokens = ArrayList<String>()
                    val newFolders = ArrayList<FolderData>()
                    val favApps = LinkedHashSet<String>()
                    val skippedLabels = LinkedHashSet<String>()
                    fun gap() { tokens += GAP_TOKEN_PREFIX + UUID.randomUUID().toString() }
                    for (page in result.pages) {
                        for (item in page.items) {
                            when (item.kind) {
                                "app" -> {
                                    val app = match(item.label)
                                    if (app == null) {
                                        // Keep the position of an app that is no longer installed.
                                        item.label.takeIf { it.isNotBlank() }?.let { skippedLabels += it }
                                        gap()
                                    } else if (favApps.add(app.packageName)) {
                                        tokens += app.packageName
                                    } else {
                                        gap()
                                    }
                                }
                                "folder" -> {
                                    val matchedPkgs = ArrayList<String>()
                                    item.packages.forEach { label ->
                                        val matched = match(label)
                                        if (matched == null) {
                                            label.takeIf { it.isNotBlank() }?.let { skippedLabels += it }
                                        } else {
                                            matchedPkgs += matched.packageName
                                        }
                                    }
                                    val pkgs = matchedPkgs.distinct()
                                    if (pkgs.isEmpty()) {
                                        gap()
                                    } else {
                                        val folder = FolderData(
                                            id = UUID.randomUUID().toString(),
                                            name = item.label.ifBlank { ctx.getString(R.string.folder_default_name) },
                                            packages = pkgs,
                                            large = item.large
                                        )
                                        newFolders += folder
                                        tokens += FOLDER_TOKEN_PREFIX + folder.id
                                    }
                                }
                                else -> gap()
                            }
                        }
                    }
                    if (favApps.isEmpty() && newFolders.isEmpty()) {
                        // Nothing usable in the captured layout: discard the result file.
                        withContext(Dispatchers.IO) { com.gathin.phonehome.access.LayoutImport.clearResult(ctx) }
                        return@withLock null
                    }
                    val dockPkgs = result.dockLabels.mapNotNull { match(it)?.packageName }
                        .distinct().take(DockRules.MAX_APPS)
                    val folderApps = newFolders.flatMap { it.packages }.toSet()
                    val matchedCount = (favApps + folderApps).size
                    val summary = buildString {
                        append(
                            ctx.getString(
                                R.string.layout_import_report_base,
                                result.pages.size,
                                newFolders.size,
                                matchedCount
                            )
                        )
                        if (skippedLabels.isNotEmpty()) {
                            append(". ")
                            append(ctx.getString(R.string.layout_import_report_skipped, skippedLabels.joinToString(", ")))
                        }
                        append(". ")
                        append(ctx.getString(R.string.layout_import_no_widgets))
                    }
                    // Keep `current` untouched: it is only read again when the user confirms.
                    PendingImportPlan(
                        tokens = tokens,
                        folders = newFolders,
                        favoritePackages = favApps,
                        dockPackages = dockPkgs,
                        installed = installed,
                        summary = summary
                    )
                } ?: return@launch
                pendingImportPlan = plan
                _importPreview.value = plan.summary
            } finally {
                layoutImportInProgress = false
            }
        }
    }

    /** Applies the previewed stock layout (user pressed "Применить"), keeping Undo available. */
    fun confirmImportedLayout() {
        val plan = pendingImportPlan ?: return
        val ctx = getApplication<Application>()
        pendingImportPlan = null
        _importPreview.value = null
        viewModelScope.launch {
            try {
                settingsMutex.withLock {
                    val current = settingsRepository.settings.first()
                    recordUndoWithLabel(plan.summary, current)
                    settingsRepository.setFolders(plan.folders)
                    // The imported pages/folders are stored for both modes. The user's current home
                    // mode is preserved: in "all apps on screens" the remaining installed apps are
                    // appended after the copied stock pages as extra pages instead of dumping them
                    // into the imported pages.
                    settingsRepository.setFavorites(plan.favoritePackages)
                    settingsRepository.setFavoriteOrder(plan.tokens)
                    settingsRepository.setFavoritesInitialized(true)
                    if (current.homeMode == HomeMode.ALL_APPS) {
                        val installedVisible = plan.installed
                            .map { it.packageName }
                            .filter { it !in current.hiddenPackages }
                            .distinct()
                        val folderApps = plan.folders.flatMap { it.packages }.toSet()
                        val importedApps = plan.favoritePackages + folderApps + plan.dockPackages
                        val labelByPkg = plan.installed.associate { it.packageName to it.label }
                        val order = com.gathin.phonehome.access.LayoutImportPlan.allAppsOrder(
                            importedTokens = plan.tokens,
                            gapPrefix = GAP_TOKEN_PREFIX,
                            installedVisible = installedVisible,
                            importedPackages = importedApps,
                            labelOf = { pkg -> labelByPkg[pkg].orEmpty() }
                        )
                        settingsRepository.setScreenOrder(order)
                    }
                    if (plan.dockPackages.isNotEmpty()) settingsRepository.setDock(plan.dockPackages)
                    _launcherResumeTick.value += 1
                }
                // Consumed only after the layout was actually applied.
                withContext(Dispatchers.IO) { com.gathin.phonehome.access.LayoutImport.clearResult(ctx) }
            } catch (_: Throwable) {
                // Nothing applied: keep the captured result file so the next resume can retry.
            }
        }
    }

    /** Discards the previewed layout (user pressed "Отмена"). */
    fun cancelImportedLayout() {
        val ctx = getApplication<Application>()
        pendingImportPlan = null
        _importPreview.value = null
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { com.gathin.phonehome.access.LayoutImport.clearResult(ctx) }
            }
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock { settingsRepository.setDynamicColor(enabled) }
        }
    }

    fun setThemedIcons(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock { settingsRepository.setThemedIcons(enabled) }
        }
    }

    fun setLightMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setLightMode(enabled)
            }
        }
    }

    fun setIconSize(size: Int) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setIconSize(size)
            }
        }
    }

    fun setIconShape(shape: String) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setIconShape(shape)
            }
        }
    }

    fun setLabelSize(size: Int) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setLabelSize(size)
            }
        }
    }

    fun setNotificationDots(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setNotificationDots(enabled)
            }
        }
    }

    fun setSwipeUpAction(action: String) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setSwipeUpAction(action)
            }
        }
    }

    fun setSwipeDownAction(action: String) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setSwipeDownAction(action)
            }
        }
    }

    fun setDoubleTapLock(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setDoubleTapLock(enabled)
            }
        }
    }

    fun setLockDesktop(enabled: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setLockDesktop(enabled)
            }
        }
    }

    fun setDockSlots(slots: Int) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setDockSlots(slots)
            }
        }
    }

    fun setHomeWidgets(widgets: List<String>) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setHomeWidgets(widgets)
            }
        }
    }

    /** Most-recently-launched apps first (in-memory, max 8): powers the "Recent" row in the drawer. */
    private fun rememberRecent(packageName: String) {
        _recentPackages.value = (listOf(packageName) + _recentPackages.value.filterNot { it == packageName }).take(8)
        viewModelScope.launch { settingsRepository.recordLaunch(packageName) }
    }

    fun launch(app: AppInfo) {
        // Settle the drawer before leaving, so coming back home shows a ready screen.
        if (_drawerOpen.value) _drawerOpen.value = false
        if (_query.value.isNotEmpty()) _query.value = ""
        rememberRecent(app.packageName)
        val context = getApplication<Application>()
        val ok = runCatching {
            context.startActivity(PackageUtils.launchIntent(app.packageName, app.activityName))
        }.isSuccess
        if (!ok) {
            val fallback = PackageUtils.launchIntentFor(context, app.packageName)
            val ok2 = fallback != null && runCatching { context.startActivity(fallback) }.isSuccess
            if (!ok2) {
                appRepository.refresh(immediate = true)
                _launchError.value = getApplication<Application>().getString(R.string.vm_app_unavailable)
            }
        }
    }

    /** Opens the system clock/alarm app (alarms list, falling back to alarm editor). */
    fun openClock() {
        val ctx = getApplication<Application>()
        val intents = listOf(
            Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS),
            Intent("android.intent.action.SHOW_ALARMS"),
            Intent(android.provider.AlarmClock.ACTION_SET_ALARM)
        )
        for (intent in intents) {
            val ok = runCatching {
                ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
            if (ok) return
        }
        _launchError.value = ctx.getString(R.string.clock_unavailable)
    }

    fun openAppInfo(app: AppInfo) {
        PackageUtils.openAppInfo(getApplication(), app.packageName)
    }

    fun requestUninstall(app: AppInfo) {
        PackageUtils.requestUninstall(getApplication(), app.packageName)
    }

    private var undoCounter = 0L

    private fun recordUndo(labelRes: Int, current: LauncherSettings) {
        recordUndoWithLabel(getApplication<Application>().getString(labelRes), current)
    }

    private fun recordUndoWithLabel(label: String, current: LauncherSettings) {
        undoCounter += 1
        _undo.value = UndoSnapshot(
            id = undoCounter,
            label = label,
            favoritePackages = current.favoritePackages,
            favoriteOrder = current.favoriteOrder,
            screenOrder = current.screenOrder,
            folders = current.folders,
            homeMode = current.homeMode,
            dockPackages = current.dockPackages
        )
    }

    fun dismissUndo(id: Long? = null) {
        val current = _undo.value ?: return
        if (id == null || current.id == id) _undo.value = null
    }

    fun undoLastAction() {
        val snapshot = _undo.value ?: return
        _undo.value = null
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                (current.favoritePackages - snapshot.favoritePackages).forEach {
                    settingsRepository.setFavorite(it, false)
                }
                (snapshot.favoritePackages - current.favoritePackages).forEach {
                    settingsRepository.setFavorite(it, true)
                }
                settingsRepository.setFolders(snapshot.folders)
                settingsRepository.setFavoriteOrder(snapshot.favoriteOrder)
                settingsRepository.setScreenOrder(snapshot.screenOrder)
                snapshot.homeMode?.let { if (it != current.homeMode) settingsRepository.setHomeMode(it) }
                if (snapshot.dockPackages != current.dockPackages) {
                    settingsRepository.setDock(snapshot.dockPackages)
                }
            }
        }
    }

    fun removeFromHome(app: AppInfo) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                if (current.homeMode == HomeMode.ALL_APPS) return@withLock
                if (app.packageName !in current.favoritePackages) return@withLock
                recordUndo(R.string.undo_removed_from_home, current)
                settingsRepository.setFavorite(app.packageName, false)
                val order = (current.favoriteOrder - app.packageName).let { list ->
                    if (current.autoCompactAfterRemoval) list.filterNot { it.startsWith(GAP_TOKEN_PREFIX) } else list
                }
                settingsRepository.setFavoriteOrder(order)
            }
        }
    }

    fun toggleFavorite(app: AppInfo) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                if (current.homeMode == HomeMode.ALL_APPS) return@withLock
                val favorite = current.favoritePackages.contains(app.packageName)
                val order = if (favorite) current.favoriteOrder - app.packageName else current.favoriteOrder + app.packageName
                settingsRepository.setFavorite(app.packageName, !favorite)
                settingsRepository.setFavoriteOrder(order)
            }
        }
    }

    fun createFolder(app: AppInfo) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                if (current.folders.any { app.packageName in it.packages }) return@withLock
                val folder = FolderData(UUID.randomUUID().toString(), getApplication<Application>().getString(R.string.folder_default_name), listOf(app.packageName))
                val token = FOLDER_TOKEN_PREFIX + folder.id
                val allMode = current.homeMode == HomeMode.ALL_APPS
                val base = if (allMode) current.screenOrder else current.favoriteOrder
                val order = if (app.packageName in base) {
                    base.map { if (it == app.packageName) token else it }
                } else {
                    base + token
                }
                settingsRepository.setFolders(current.folders + folder)
                if (allMode) {
                    settingsRepository.setScreenOrder(order)
                } else {
                    settingsRepository.setFavorite(app.packageName, false)
                    settingsRepository.setFavoriteOrder(order)
                }
                val dock = dockForSettings(current)
                if (app.packageName in dock) settingsRepository.setDock(dock - app.packageName)
            }
        }
    }

    fun combineToFolder(first: AppInfo, second: AppInfo) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                if (first.packageName == second.packageName) return@withLock
                if (current.folders.any { first.packageName in it.packages || second.packageName in it.packages }) return@withLock
                val folder = FolderData(
                    UUID.randomUUID().toString(),
                    getApplication<Application>().getString(R.string.folder_default_name),
                    listOf(first.packageName, second.packageName)
                )
                val token = FOLDER_TOKEN_PREFIX + folder.id
                val allMode = current.homeMode == HomeMode.ALL_APPS
                val base = if (allMode) current.screenOrder else current.favoriteOrder
                val order = base.mapNotNull { t ->
                    when (t) {
                        second.packageName -> null
                        first.packageName -> token
                        else -> t
                    }
                }.let { list -> if (token in list) list else list + token }
                settingsRepository.setFolders(current.folders + folder)
                if (allMode) {
                    settingsRepository.setScreenOrder(order)
                } else {
                    settingsRepository.setFavorite(first.packageName, false)
                    settingsRepository.setFavorite(second.packageName, false)
                    settingsRepository.setFavoriteOrder(order)
                }
                val dock = dockForSettings(current)
                val updatedDock = dock.filterNot { it == first.packageName || it == second.packageName }
                if (updatedDock.size != dock.size) settingsRepository.setDock(updatedDock)
            }
        }
    }

    /**
     * Rearranges home icons alphabetically and compacts them, like the stock launcher:
     * loose apps are sorted by label (respecting custom names) and folders go after them
     * (sorted by name). Works for both "all apps on screens" and classic favorite modes.
     */
    fun autoArrangeHome() {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val app = getApplication<Application>()
                val byPkg = apps.value.associateBy { it.packageName }
                val hidden = current.hiddenPackages
                val dock = dockForSettings(current).toSet()
                val inFolders = current.folders.flatMap { it.packages }.toSet()
                val collator = java.text.Collator.getInstance(java.util.Locale.getDefault()).apply {
                    strength = java.text.Collator.PRIMARY
                }
                fun labelOf(pkg: String): String =
                    current.customLabels[pkg] ?: byPkg[pkg]?.label ?: pkg
                val folderTokens = current.folders
                    .sortedWith { a, b -> collator.compare(a.name, b.name) }
                    .map { FOLDER_TOKEN_PREFIX + it.id }
                recordUndo(R.string.dialog_menu_auto_arrange, current)
                // Folders are sorted together with apps by their visible name, like the stock launcher.
                fun buildOrdered(loose: List<String>): List<String> {
                    val entries = ArrayList<Pair<String, String>>(loose.size + current.folders.size)
                    loose.forEach { entries += labelOf(it) to it }
                    current.folders.forEach { entries += it.name to (FOLDER_TOKEN_PREFIX + it.id) }
                    return entries.sortedWith { a, b -> collator.compare(a.first, b.first) }.map { it.second }
                }
                if (current.homeMode == HomeMode.ALL_APPS) {
                    val loose = (current.screenOrder + apps.value.map { it.packageName })
                        .filter { it in byPkg && it !in inFolders && it !in dock && it !in hidden }
                        .distinct()
                    settingsRepository.setScreenOrder(buildOrdered(loose))
                } else {
                    val source = current.favoritePackages + current.favoriteOrder +
                        apps.value.filter { it.packageName in current.favoritePackages }.map { it.packageName }
                    val loose = source
                        .filter { it in byPkg && it !in inFolders && it !in dock && it !in hidden }
                        .distinct()
                    settingsRepository.setFavoriteOrder(buildOrdered(loose))
                }
                if (app.packageName.isEmpty()) return@withLock
            }
        }
    }

    /**
     * Sorts loose apps on the home screen into themed folders (Финансы, Магазины, Игры ...)
     * using [AutoFolders]. Folders created by a previous run of this action (recognised by
     * their generated names) are re-sorted instead of being duplicated, so tapping it again
     * repairs/refreshes the auto folders. User folders and the dock are never touched; apps
     * that match nothing stay on the screens. Revertible from the snackbar (Undo).
     */
    fun autoSortIntoFolders() {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val app = getApplication<Application>()
                val allMode = current.homeMode == HomeMode.ALL_APPS
                val dock = dockForSettings(current).toSet()
                val hidden = current.hiddenPackages
                val byPackage = apps.value.associateBy { it.packageName }
                val autoNames = AutoFolderKind.values().associateWith { app.getString(autoFolderNameRes(it)) }
                val autoNameSet = autoNames.values.toSet()
                val previousAuto = current.folders.filter { it.name in autoNameSet }
                val userFolders = current.folders.filter { it.name !in autoNameSet }
                val inUserFolders = userFolders.flatMap { it.packages }.toSet()
                val previousAutoPackages = previousAuto.flatMap { it.packages }
                val looseApps = homeItems.value
                    .filterIsInstance<HomeItem.App>()
                    .map { it.app }
                val candidates = (looseApps + previousAutoPackages.mapNotNull { byPackage[it] })
                    .filter { it.packageName !in inUserFolders && it.packageName !in dock && it.packageName !in hidden }
                    .distinctBy { it.packageName }
                    .map { AutoFolderApp(it.packageName, it.label, it.category) }
                val groups = AutoFolders.group(
                    apps = candidates,
                    known = catalogKnown,
                    overrides = current.autoFolderOverrides
                )
                if (groups.isEmpty() && previousAuto.isEmpty()) return@withLock
                val newFolders = groups.map { (kind, packages) ->
                    FolderData(
                        id = UUID.randomUUID().toString(),
                        name = autoNames.getValue(kind),
                        packages = packages,
                        large = false
                    )
                }
                val tokens = newFolders.map { FOLDER_TOKEN_PREFIX + it.id }
                val moved = groups.values.flatten().toSet()
                val oldAutoTokens = previousAuto.map { FOLDER_TOKEN_PREFIX + it.id }.toSet()
                // Apps released from a dissolved auto folder that no longer match anything come back.
                val restored = previousAutoPackages.filter {
                    it !in moved && it !in inUserFolders && it !in dock && it !in hidden
                }
                recordUndo(R.string.undo_auto_folder, current)
                settingsRepository.setFolders(userFolders + newFolders)
                if (allMode) {
                    val order = current.screenOrder
                        .filterNot { it in moved || it in oldAutoTokens } + tokens
                    settingsRepository.setScreenOrder(order)
                } else {
                    val favorites = (current.favoritePackages - moved) + restored
                    val order = current.favoriteOrder
                        .filterNot { it in moved || it in oldAutoTokens } + tokens + restored
                    settingsRepository.setFavorites(favorites)
                    settingsRepository.setFavoriteOrder(order)
                }
            }
        }
    }

    private fun autoFolderNameRes(kind: AutoFolderKind): Int = when (kind) {
        AutoFolderKind.FINANCE -> R.string.auto_folder_finance
        AutoFolderKind.SHOPPING -> R.string.auto_folder_shopping
        AutoFolderKind.SOCIAL -> R.string.auto_folder_social
        AutoFolderKind.GAMES -> R.string.auto_folder_games
        AutoFolderKind.MAPS -> R.string.auto_folder_maps
        AutoFolderKind.HEALTH -> R.string.auto_folder_health
        AutoFolderKind.FOOD -> R.string.auto_folder_food
        AutoFolderKind.TRAVEL -> R.string.auto_folder_travel
        AutoFolderKind.MUSIC -> R.string.auto_folder_music
        AutoFolderKind.PHOTO -> R.string.auto_folder_photo
        AutoFolderKind.AI -> R.string.auto_folder_ai
        AutoFolderKind.WORK -> R.string.auto_folder_work
        AutoFolderKind.INTERNET -> R.string.auto_folder_internet
        AutoFolderKind.UTILITIES -> R.string.auto_folder_utilities
    }

    fun reorderFolderApps(folderId: String, packages: List<String>) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val updated = current.folders.map { folder ->
                    if (folder.id != folderId) folder
                    else {
                        val valid = packages.filter { it in folder.packages }.distinct()
                        folder.copy(packages = valid + folder.packages.filterNot { it in valid })
                    }
                }
                settingsRepository.setFolders(updated)
            }
        }
    }

    /** Folder kinds recognised by the generated auto-folder names (e.g. «Игры», «Финансы»). */
    private fun autoKindForFolderName(name: String): AutoFolderKind? {
        val app = getApplication<Application>()
        return AutoFolderKind.entries.firstOrNull { app.getString(autoFolderNameRes(it)) == name }
    }

    fun addToFolder(folderId: String, app: AppInfo) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                if (current.folders.any { app.packageName in it.packages }) return@withLock
                val targetName = current.folders.firstOrNull { it.id == folderId }?.name
                val updated = current.folders.map { folder ->
                    if (folder.id == folderId && app.packageName !in folder.packages) {
                        folder.copy(packages = folder.packages + app.packageName)
                    } else {
                        folder
                    }
                }
                settingsRepository.setFolders(updated)
                // Remember the user's manual choice for future auto-sorts: moving an app into a
                // themed auto-folder pins it there, into a custom folder keeps it out of auto-sort.
                val kind = targetName?.let { autoKindForFolderName(it) }
                settingsRepository.setAutoFolderOverride(
                    app.packageName,
                    kind?.key ?: AutoFolders.OVERRIDE_NONE
                )
                if (current.homeMode == HomeMode.ALL_APPS) {
                    settingsRepository.setScreenOrder(current.screenOrder - app.packageName)
                } else {
                    settingsRepository.setFavorite(app.packageName, false)
                    settingsRepository.setFavoriteOrder(current.favoriteOrder - app.packageName)
                }
                val dock = dockForSettings(current)
                if (app.packageName in dock) settingsRepository.setDock(dock - app.packageName)
            }
        }
    }

    fun removeFromFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                recordUndo(R.string.undo_removed_from_folder, current)
                val updated = current.folders.mapNotNull { folder ->
                    if (folder.id != folderId) folder
                    else {
                        val packages = folder.packages - packageName
                        if (packages.isEmpty()) null else folder.copy(packages = packages)
                    }
                }
                val folderRemoved = updated.none { it.id == folderId }
                val folderToken = FOLDER_TOKEN_PREFIX + folderId
                // Pulling an app out of a themed auto-folder means "keep it loose" for auto-sort.
                val sourceName = current.folders.firstOrNull { it.id == folderId }?.name
                if (sourceName != null && autoKindForFolderName(sourceName) != null) {
                    settingsRepository.setAutoFolderOverride(packageName, AutoFolders.OVERRIDE_NONE)
                }
                if (current.homeMode == HomeMode.ALL_APPS) {
                    val base = current.screenOrder.filterNot { it == packageName || (folderRemoved && it == folderToken) }
                    val order = if (folderRemoved) {
                        base + packageName
                    } else {
                        val index = base.indexOf(folderToken)
                        if (index >= 0) base.toMutableList().apply { add(index + 1, packageName) } else base + packageName
                    }
                    settingsRepository.setFolders(updated)
                    settingsRepository.setScreenOrder(order)
                } else {
                    val base = current.favoriteOrder.filterNot { it == packageName || (folderRemoved && it == folderToken) }
                    val order = if (folderRemoved) {
                        base + packageName
                    } else {
                        val index = base.indexOf(folderToken)
                        if (index >= 0) base.toMutableList().apply { add(index + 1, packageName) } else base + packageName
                    }
                    settingsRepository.setFolders(updated)
                    settingsRepository.setFavorite(packageName, true)
                    settingsRepository.setFavoriteOrder(order)
                }
            }
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val folder = current.folders.firstOrNull { it.id == folderId } ?: return@withLock
                recordUndo(R.string.undo_folder_deleted, current)
                // Deleting a themed auto-folder means the user does not want it recreated.
                if (autoKindForFolderName(folder.name) != null) {
                    folder.packages.forEach { pkg ->
                        settingsRepository.setAutoFolderOverride(pkg, AutoFolders.OVERRIDE_NONE)
                    }
                }
                val folderToken = FOLDER_TOKEN_PREFIX + folderId
                if (current.homeMode == HomeMode.ALL_APPS) {
                    val hadToken = folderToken in current.screenOrder
                    val expanded = current.screenOrder.flatMap { token ->
                        if (token == folderToken) folder.packages else listOf(token)
                    }
                    val order = if (hadToken) {
                        expanded.distinct()
                    } else {
                        (expanded + folder.packages).distinct()
                    }
                    settingsRepository.setFolders(current.folders.filterNot { it.id == folderId })
                    settingsRepository.setScreenOrder(order)
                } else {
                    val hadToken = folderToken in current.favoriteOrder
                    val expanded = current.favoriteOrder.flatMap { token ->
                        if (token == folderToken) folder.packages else listOf(token)
                    }
                    val order = if (hadToken) {
                        expanded.distinct()
                    } else {
                        (expanded + folder.packages).distinct()
                    }
                    settingsRepository.setFolders(current.folders.filterNot { it.id == folderId })
                    settingsRepository.setFavoriteOrder(order)
                    folder.packages.forEach { settingsRepository.setFavorite(it, true) }
                }
            }
        }
    }

    fun setFolderLarge(folderId: String, large: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val updated = current.folders.map { folder ->
                    if (folder.id == folderId) folder.copy(large = large) else folder
                }
                settingsRepository.setFolders(updated)
            }
        }
    }

    fun renameFolder(folderId: String, name: String) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val clean = name.trim().ifBlank { getApplication<Application>().getString(R.string.folder_default_name) }
                val updated = current.folders.map { if (it.id == folderId) it.copy(name = clean) else it }
                settingsRepository.setFolders(updated)
            }
        }
    }

    fun compactHome() {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                if (current.homeMode == HomeMode.ALL_APPS) {
                    val order = current.screenOrder.filterNot { it.startsWith(GAP_TOKEN_PREFIX) }
                    if (order.size == current.screenOrder.size) return@withLock
                    settingsRepository.setScreenOrder(order)
                } else {
                    val order = current.favoriteOrder.filterNot { it.startsWith(GAP_TOKEN_PREFIX) }
                    if (order.size == current.favoriteOrder.size) return@withLock
                    settingsRepository.setFavoriteOrder(order)
                }
            }
        }
    }
    fun setGridColumns(columns: Int) {        viewModelScope.launch { settingsRepository.setGridColumns(columns) }
    }

    fun setFavoriteRows(rows: Int) {
        viewModelScope.launch { settingsRepository.setFavoriteRows(rows) }
    }

    fun setGridRows(rows: Int) {
        viewModelScope.launch { settingsRepository.setGridRows(rows) }
    }

    fun setFolderColumns(columns: Int) {
        viewModelScope.launch { settingsRepository.setFolderColumns(columns) }
    }

    fun setTwoFingerGestures(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setTwoFingerGestures(enabled) }
    }

    fun setLabelColorMode(mode: String) {
        viewModelScope.launch { settingsRepository.setLabelColorMode(mode) }
    }

    fun setPageEffect(effect: String) {
        viewModelScope.launch { settingsRepository.setPageEffect(effect) }
    }

    fun setAddNewAppsToHome(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAddNewAppsToHome(enabled) }
    }

    fun setAutoCompactRemoval(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoCompactRemoval(enabled) }
    }

    fun setRandomWallpaper(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setRandomWallpaper(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDock(packages: List<String>) {
        viewModelScope.launch { settingsRepository.setDock(packages) }
    }

    fun moveToDock(app: AppInfo, dockIndex: Int? = null) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val rawBase = dockForSettings(current)
                val installed = apps.value.map { it.packageName }.toSet()
                val base = rawBase
                    .filter { it !in current.hiddenPackages && (installed.isEmpty() || it in installed) }
                    .distinct()
                    .take(DockRules.MAX_APPS)
                val wasInDock = app.packageName in base
                val result = DockRules.insert(base, app.packageName, dockIndex)
                if (!result.changed) return@withLock
                if (result.dock != base) settingsRepository.setDock(result.dock)
                if (result.dock.size >= DockRules.MAX_APPS && current.dockSlots < DockRules.MAX_APPS) {
                    settingsRepository.setDockSlots(DockRules.MAX_APPS)
                }
                val displaced = result.displaced
                if (current.homeMode == HomeMode.ALL_APPS) {
                    val order = current.screenOrder.filterNot { it == app.packageName }
                    if (displaced.isNotEmpty()) {
                        settingsRepository.setScreenOrder((order + displaced).distinct())
                    } else if (order.size != current.screenOrder.size) {
                        settingsRepository.setScreenOrder(order)
                    }
                } else {
                    val order = current.favoriteOrder.filterNot { it == app.packageName }
                    if (!wasInDock) settingsRepository.setFavorite(app.packageName, false)
                    if (displaced.isNotEmpty()) {
                        displaced.forEach { pkg -> settingsRepository.setFavorite(pkg, true) }
                        settingsRepository.setFavoriteOrder((order + displaced).distinct())
                    } else if (order.size != current.favoriteOrder.size) {
                        settingsRepository.setFavoriteOrder(order)
                    }
                }
            }
        }
    }

    fun addHomeWidget(widget: HomeAppWidget) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val token = WIDGET_TOKEN_PREFIX + widget.id
                settingsRepository.setAppWidgets(current.appWidgets.filterNot { it.id == widget.id } + widget)
                if (current.homeMode == HomeMode.ALL_APPS) {
                    settingsRepository.setScreenOrder((current.screenOrder + token).distinct())
                } else {
                    settingsRepository.setFavoriteOrder((current.favoriteOrder + token).distinct())
                    if (!current.favoritesInitialized) settingsRepository.setFavoritesInitialized(true)
                }
            }
        }
    }

    fun setCustomLabel(packageName: String, label: String?) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val clean = label?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
                val updated = if (clean == null) {
                    current.customLabels - packageName
                } else {
                    current.customLabels + (packageName to clean)
                }
                if (updated != current.customLabels) settingsRepository.setCustomLabels(updated)
            }
        }
    }

    fun updateHomeWidgetSize(id: Int, colSpan: Int, rowSpan: Int) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val updated = current.appWidgets.map { w ->
                    if (w.id == id) {
                        w.copy(
                            colSpan = colSpan.coerceIn(1, 4),
                            rowSpan = rowSpan.coerceIn(1, 4)
                        )
                    } else {
                        w
                    }
                }
                if (updated != current.appWidgets) settingsRepository.setAppWidgets(updated)
            }
        }
    }

    fun removeHomeWidget(id: Int) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val token = WIDGET_TOKEN_PREFIX + id
                settingsRepository.setAppWidgets(current.appWidgets.filterNot { it.id == id })
                if (token in current.favoriteOrder) {
                    settingsRepository.setFavoriteOrder(current.favoriteOrder - token)
                }
                if (token in current.screenOrder) {
                    settingsRepository.setScreenOrder(current.screenOrder - token)
                }
            }
        }
    }

    fun removeFromDock(app: AppInfo) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val base = dockForSettings(current)
                if (app.packageName !in base) return@withLock
                settingsRepository.setDock(base.filterNot { it == app.packageName })
                if (current.homeMode == HomeMode.ALL_APPS) {
                    if (app.packageName !in current.screenOrder) {
                        settingsRepository.setScreenOrder(current.screenOrder + app.packageName)
                    }
                } else if (app.packageName !in current.favoritePackages) {
                    settingsRepository.setFavorite(app.packageName, true)
                    if (app.packageName !in current.favoriteOrder) {
                        settingsRepository.setFavoriteOrder(current.favoriteOrder + app.packageName)
                    }
                }
            }
        }
    }

    fun setSeasonalBackdrop(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSeasonalBackdrop(enabled) }
    }

    fun setSeasonChoice(value: String) {
        viewModelScope.launch { settingsRepository.setSeasonChoice(value) }
    }

    fun setGlassEffect(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setGlassEffect(enabled) }
    }

    fun setDrawerBlur(value: Int) {
        viewModelScope.launch { settingsRepository.setDrawerBlur(value) }
    }

    fun setWeatherEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWeatherEnabled(enabled) }
    }

    fun setWeatherCity(city: String) {
        viewModelScope.launch { settingsRepository.setWeatherCity(city) }
    }

    fun saveWeatherCities(active: String, cities: List<String>) {
        viewModelScope.launch { settingsRepository.saveWeatherCities(active, cities) }
    }

    fun cycleWeatherCity() {
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            val next = WeatherCities.next(current.weatherCity, current.weatherCities)
            if (next != current.weatherCity) {
                settingsRepository.saveWeatherCities(next, current.weatherCities)
            }
        }
    }

    private var quickNoteJob: Job? = null

    fun setQuickNote(note: String) {
        quickNoteJob?.cancel()
        quickNoteJob = viewModelScope.launch {
            delay(350)
            settingsMutex.withLock {
                settingsRepository.setQuickNote(note)
            }
        }
    }

    fun setAppLocked(app: AppInfo, locked: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setLocked(app.packageName, locked)
            }
        }
    }

    fun setAppLockPin(pin: String) {
        if (!AppLock.isValidPin(pin)) return
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setAppLockPinHash(AppLock.hashPin(pin, AppLock.newSaltHex()))
            }
        }
    }

    fun clearAppLock() {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setAppLockPinHash("")
            }
        }
    }

    fun setOnboardingDone(done: Boolean) {
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setOnboardingDone(done)
            }
        }
    }

    fun setAppLockPinAndLock(pin: String, app: AppInfo) {
        if (!AppLock.isValidPin(pin)) return
        viewModelScope.launch {
            settingsMutex.withLock {
                settingsRepository.setAppLockPinHash(AppLock.hashPin(pin, AppLock.newSaltHex()))
                settingsRepository.setLocked(app.packageName, true)
            }
        }
    }

    /** After a successful unlock: rehash legacy v1 SHA-256 PIN hashes with the current PBKDF2 format. */
    fun upgradeLegacyPin(pin: String) {
        val s = settings.value
        if (AppLock.isLegacy(s.appLockPinHash) && AppLock.matches(pin, s.appLockPinHash)) {
            val hash = AppLock.hashPin(pin, AppLock.newSaltHex())
            viewModelScope.launch {
                settingsMutex.withLock { settingsRepository.setAppLockPinHash(hash) }
            }
        }
        if (AppLock.isLegacy(s.senior.settingsPinHash) && AppLock.matches(pin, s.senior.settingsPinHash)) {
            val hash = AppLock.hashPin(pin, AppLock.newSaltHex())
            updateSenior { it.copy(settingsPinHash = hash) }
        }
    }

    fun setHideLabels(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHideLabels(enabled) }
    }

    fun setTwoLineLabels(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setTwoLineLabels(enabled) }
    }

    fun setAutoLabelColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoLabelColor(enabled) }
    }

    fun toggleHidden(app: AppInfo) {
        viewModelScope.launch {
            settingsMutex.withLock {
                val current = settingsRepository.settings.first()
                val hidden = app.packageName in current.hiddenPackages
                settingsRepository.setHidden(app.packageName, !hidden)
            }
        }
    }

    fun webSearch(query: String) {
        if (_drawerOpen.value) _drawerOpen.value = false
        if (_query.value.isNotEmpty()) _query.value = ""
        PackageUtils.openWebSearch(getApplication(), query)
    }

    fun exportSettings(): String = SettingsBackup.toJson(settings.value)

    fun restoreSettings(text: String): Boolean {
        val restored = SettingsBackup.fromJson(text) ?: return false
        viewModelScope.launch {
            settingsMutex.withLock { settingsRepository.applyRestore(restored) }
        }
        return true
    }

    /** Restores the settings from the last automatic snapshot; false when it is missing or broken. */
    fun restoreAutoBackup(): Boolean {
        val app = getApplication<Application>()
        val text = AutoBackup.load(app) ?: return false
        val restored = SettingsBackup.fromJson(text) ?: return false
        viewModelScope.launch {
            settingsMutex.withLock { settingsRepository.applyRestore(restored) }
        }
        return true
    }

    fun selectWallpaperCategory(category: WallpaperCategory) {
        _wallpaperCategory.value = category
        wallpaperSeed = null
        loadWallpapers(reset = true)
    }

    fun selectWallpaperSource(source: WallpaperSource) {
        if (_wallpaperSource.value == source) return
        _wallpaperSource.value = source
        wallpaperSeed = null
        wallpaperPage = 0
        loadWallpapers(reset = true)
    }

    fun loadWallpapers(reset: Boolean) {
        wallpaperJob?.cancel()
        wallpaperJob = viewModelScope.launch {
            _wallpaperLoading.value = true
            _wallpaperError.value = null
            if (reset) {
                wallpaperSeed = null
                _wallpapers.value = emptyList()
            }
            try {
                val page = if (reset) 1 else wallpaperPage + 1
                val category = _wallpaperCategory.value
                val source = _wallpaperSource.value
                val result = runCatching { WallpaperApi.search(source, category, page, wallpaperSeed) }
                result.onSuccess { wp ->
                    _wallpapers.value = if (reset) wp.items else (_wallpapers.value + wp.items).distinctBy { it.id }
                    wallpaperPage = page
                    wallpaperSeed = wp.seed
                    _wallpaperHasMore.value = page < wp.lastPage
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    val app = getApplication<Application>()
                    _wallpaperError.value = if (source == WallpaperSource.REDDIT) {
                        app.getString(R.string.vm_wallpaper_reddit_blocked)
                    } else {
                        error.message ?: app.getString(R.string.vm_wallpaper_load_failed)
                    }
                }
            } finally {
                if (isActive) _wallpaperLoading.value = false
            }
        }
    }

    suspend fun wallpaperThumb(wallpaper: Wallpaper): ImageBitmap? = wallpaperStore.loadThumb(wallpaper)

    suspend fun wallpaperPreview(wallpaper: Wallpaper): ImageBitmap? = wallpaperStore.loadPreview(wallpaper)

    suspend fun localWallpaperPreview(uri: Uri): ImageBitmap? = wallpaperStore.loadLocalPreview(uri)

    fun applyWallpaper(
        wallpaper: Wallpaper,
        crop: WallpaperCropSpec = WallpaperCropSpec(),
        aspect: Float = 0f
    ) {
        viewModelScope.launch {
            _applyingWallpaper.value = true
            try {
                val file = if (aspect > 0f) wallpaperStore.applyCropped(wallpaper, aspect, crop) else wallpaperStore.apply(wallpaper)
                if (file != null) {
                    settingsRepository.setWallpaper(file.absolutePath, _wallpaperCategory.value.key)
                    // Mirror to the system wallpaper: Recents and the lock screen show the same picture.
                    withContext(Dispatchers.IO) {
                        wallpaperStore.setSystemWallpaper(file)
                        wallpaperStore.clearOld(wallpaper.id)
                    }
                } else {
                    _wallpaperError.value = getApplication<Application>().getString(R.string.vm_wallpaper_download_failed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _wallpaperError.value = getApplication<Application>().getString(R.string.vm_wallpaper_apply_failed)
            } finally {
                _applyingWallpaper.value = false
            }
        }
    }

    fun applyLocalWallpaper(
        uri: Uri,
        crop: WallpaperCropSpec = WallpaperCropSpec(),
        aspect: Float = 0f
    ) {
        viewModelScope.launch {
            _applyingWallpaper.value = true
            try {
                val file = if (aspect > 0f) wallpaperStore.saveLocalCropped(uri, aspect, crop) else wallpaperStore.saveLocal(uri)
                if (file != null) {
                    settingsRepository.setWallpaper(file.absolutePath, _wallpaperCategory.value.key)
                    withContext(Dispatchers.IO) {
                        wallpaperStore.setSystemWallpaper(file)
                        wallpaperStore.clearOld(file.nameWithoutExtension)
                    }
                } else {
                    _wallpaperError.value = getApplication<Application>().getString(R.string.vm_wallpaper_apply_failed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _wallpaperError.value = getApplication<Application>().getString(R.string.vm_wallpaper_apply_failed)
            } finally {
                _applyingWallpaper.value = false
            }
        }
    }

    /** Switches the launcher back to the system wallpaper (the launcher mirrors whatever the system shows). */
    fun clearWallpaper() {
        viewModelScope.launch {
            settingsRepository.setWallpaper(null, settings.value.wallpaperCategory)
            withContext(Dispatchers.IO) { wallpaperStore.clearOld(null) }
            _wallpaperBackground.value = null
            _wallpaperLuminance.value = null
            _drawerBackground.value = null
            backgroundReload.value += 1
        }
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(wallpaperChangedReceiver) }
        appRepository.close()
    }

    private fun dockForSettings(s: LauncherSettings): List<String> =
        if (s.dockPackages.isEmpty() && !s.dockConfigured) defaultDockPackages(getApplication()) else s.dockPackages

    private fun defaultDockPackages(context: Context): List<String> {
        defaultDockCache?.let { return it }
        val pm = context.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        )
        val result = LinkedHashSet<String>()
        for (intent in intents) {
            val resolved = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            val pkg = resolved?.activityInfo?.packageName
            if (!pkg.isNullOrBlank() && pkg != context.packageName) result.add(pkg)
        }
        defaultDockCache = result.toList()
        return result.toList()
    }
}

data class UndoSnapshot(
    val id: Long,
    val label: String,
    val favoritePackages: Set<String>,
    val favoriteOrder: List<String>,
    val screenOrder: List<String>,
    val folders: List<FolderData>,
    val homeMode: HomeMode? = null,
    val dockPackages: List<String> = emptyList()
)
