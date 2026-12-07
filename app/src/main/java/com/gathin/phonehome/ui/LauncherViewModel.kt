package com.gathin.phonehome.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.AppRepository
import com.gathin.phonehome.data.AppShortcut
import com.gathin.phonehome.data.SettingsRepository
import com.gathin.phonehome.data.SettingsBackup
import com.gathin.phonehome.data.ShortcutRepository
import com.gathin.phonehome.data.model.FOLDER_TOKEN_PREFIX
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.GAP_TOKEN_PREFIX
import com.gathin.phonehome.data.model.HomeItem
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.SeniorModeConfig
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.SeniorSize
import com.gathin.phonehome.data.model.ThemeMode
import com.gathin.phonehome.data.wallpaper.Wallpaper
import com.gathin.phonehome.data.wallpaper.WallpaperApi
import com.gathin.phonehome.data.wallpaper.WallpaperCategory
import com.gathin.phonehome.data.wallpaper.WallpaperStore
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.WeatherRepository
import com.gathin.phonehome.util.PackageUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val appRepository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val wallpaperStore = WallpaperStore(application)
    private val weatherRepository = WeatherRepository()
    private val shortcutRepository = ShortcutRepository(application)

    val apps: StateFlow<List<AppInfo>> = appRepository.apps

    val settings: StateFlow<LauncherSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val folders: StateFlow<List<FolderData>> = settings.map { it.folders }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _drawerOpen = MutableStateFlow(false)
    val drawerOpen: StateFlow<Boolean> = _drawerOpen.asStateFlow()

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

    private val _wallpaperBackground = MutableStateFlow<ImageBitmap?>(null)
    val wallpaperBackground: StateFlow<ImageBitmap?> = _wallpaperBackground.asStateFlow()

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

    val filteredApps: StateFlow<List<AppInfo>> = combine(apps, _query, settings) { list, q, s ->
        val visible = list.filter { it.packageName !in s.hiddenPackages }
        if (q.isBlank()) visible else visible.filter { it.label.contains(q, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteApps: StateFlow<List<AppInfo>> = combine(apps, settings) { list, s ->
        if (!s.favoritesInitialized) {
            list.filter { it.packageName !in s.hiddenPackages }.take(12)
        } else {
            val favorites = s.favoritePackages
            val ordered = s.favoriteOrder.mapNotNull { pkg ->
                if (pkg in favorites && pkg !in s.hiddenPackages) {
                    list.firstOrNull { it.packageName == pkg }
                } else {
                    null
                }
            }
            val rest = list.filter {
                it.packageName in favorites &&
                    it.packageName !in s.favoriteOrder &&
                    it.packageName !in s.hiddenPackages
            }
            ordered + rest
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val homeItems: StateFlow<List<HomeItem>> = combine(apps, settings) { list, s ->
        val visible = list.filter { it.packageName !in s.hiddenPackages }
        if (!s.favoritesInitialized) {
            visible.take(12).map { HomeItem.App(it) }
        } else {
            val byPackage = visible.associateBy { it.packageName }
            val byFolder = s.folders.associateBy { it.id }
            val seen = mutableSetOf<String>()
            val items = mutableListOf<HomeItem>()
            s.favoriteOrder.forEach { token ->
                if (!seen.add(token)) return@forEach
                if (token.startsWith(FOLDER_TOKEN_PREFIX)) {
                    val id = token.removePrefix(FOLDER_TOKEN_PREFIX)
                    byFolder[id]?.let { items += HomeItem.Folder(it) }
                } else if (token.startsWith(GAP_TOKEN_PREFIX)) {
                    items += HomeItem.Gap(token.removePrefix(GAP_TOKEN_PREFIX))
                } else if (token in s.favoritePackages) {
                    byPackage[token]?.let { items += HomeItem.App(it) }
                }
            }
            visible
                .filter { it.packageName in s.favoritePackages && it.packageName !in seen }
                .forEach { items += HomeItem.App(it) }
            s.folders
                .filter { FOLDER_TOKEN_PREFIX + it.id !in seen }
                .forEach { items += HomeItem.Folder(it) }
            items
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val seniorApps: StateFlow<List<AppInfo>> = combine(apps, settings) { list, s ->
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

    val dockApps: StateFlow<List<AppInfo>> = combine(apps, settings) { list, s ->
        val dock = if (s.dockPackages.isEmpty()) defaultDockPackages(getApplication()) else s.dockPackages
        dock.mapNotNull { pkg ->
            if (pkg in s.hiddenPackages) null else list.firstOrNull { it.packageName == pkg }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val loaded = apps.first { it.isNotEmpty() }
            val current = settingsRepository.settings.first()
            if (!current.favoritesInitialized) {
                val initial = if (current.favoritePackages.isEmpty()) {
                    loaded.take(12)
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
            settingsRepository.settings.collect { s ->
                _wallpaperBackground.value = s.wallpaperPath?.let { wallpaperStore.loadBackground(it) }
                _drawerBackground.value = s.wallpaperPath?.let { wallpaperStore.loadBlurredBackground(it) }
            }
        }
        viewModelScope.launch {
            settings.map { it.weatherEnabled to it.weatherCity }
                .distinctUntilChanged()
                .collectLatest { (enabled, city) ->
                    if (!enabled) {
                        _weather.value = null
                    } else {
                        while (true) {
                            _weather.value = weatherRepository.load(city)
                            delay(30 * 60_000L)
                        }
                    }
                }
        }
    }

    fun refresh() {
        appRepository.refresh(immediate = true)
    }

    fun openDrawer() {
        _drawerOpen.value = true
    }

    fun closeDrawer() {
        _drawerOpen.value = false
        _query.value = ""
    }

    fun setQuery(value: String) {
        _query.value = value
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
        shortcutRepository.launch(app.packageName, shortcut.id)
    }

    fun openSettings() { _settingsOpen.value = true }
    fun closeSettings() {
        _settingsOpen.value = false
        _reorderMode.value = false
    }

    fun openSeniorSettings() { _seniorSettingsOpen.value = true }
    fun closeSeniorSettings() { _seniorSettingsOpen.value = false }

    private fun updateSenior(transform: (SeniorModeConfig) -> SeniorModeConfig) {
        val updated = transform(settings.value.senior)
        viewModelScope.launch { settingsRepository.setSeniorConfig(updated) }
    }

    fun setSeniorEnabled(enabled: Boolean) = updateSenior { it.copy(enabled = enabled) }

    fun setSeniorSize(size: SeniorSize) = updateSenior { it.copy(size = size) }

    fun setSeniorScheme(scheme: SeniorScheme) = updateSenior { it.copy(scheme = scheme) }

    fun setSeniorPackages(packages: List<String>) =
        updateSenior { it.copy(packages = packages.distinct()) }

    fun setSeniorContact(name: String, number: String) = updateSenior {
        it.copy(
            contactName = name.trim().ifBlank { null },
            contactNumber = number.trim().ifBlank { null }
        )
    }

    fun clearSeniorContact() = updateSenior { it.copy(contactName = null, contactNumber = null) }

    fun setSeniorLockEditing(locked: Boolean) = updateSenior { it.copy(lockEditing = locked) }

    fun setSeniorHideOtherApps(hidden: Boolean) = updateSenior { it.copy(hideOtherApps = hidden) }

    fun goHome() {
        _drawerOpen.value = false
        _query.value = ""
        _settingsOpen.value = false
        _wallpapersOpen.value = false
        _seniorSettingsOpen.value = false
        _reorderMode.value = false
        _selectedApp.value = null
    }
    fun openWallpapers() {
        _wallpapersOpen.value = true
        if (_wallpapers.value.isEmpty()) loadWallpapers(reset = true)
    }
    fun closeWallpapers() { _wallpapersOpen.value = false }
    fun clearFavorites() { viewModelScope.launch { settingsRepository.clearFavorites() } }

    fun startReorder() { _reorderMode.value = true }
    fun finishReorder() { _reorderMode.value = false }

    fun reorderFavorites(packages: List<String>) {
        viewModelScope.launch { settingsRepository.setFavoriteOrder(packages) }
    }

    fun launch(app: AppInfo) {
        getApplication<Application>().startActivity(
            PackageUtils.launchIntent(app.packageName, app.activityName)
        )
    }

    fun openAppInfo(app: AppInfo) {
        PackageUtils.openAppInfo(getApplication(), app.packageName)
    }

    fun requestUninstall(app: AppInfo) {
        PackageUtils.requestUninstall(getApplication(), app.packageName)
    }

    fun toggleFavorite(app: AppInfo) {
        val current = settings.value
        val favorite = current.favoritePackages.contains(app.packageName)
        val order = if (favorite) {
            current.favoriteOrder - app.packageName
        } else {
            current.favoriteOrder + app.packageName
        }
        viewModelScope.launch {
            settingsRepository.setFavorite(app.packageName, !favorite)
            settingsRepository.setFavoriteOrder(order)
        }
    }

    fun createFolder(app: AppInfo) {
        val current = settings.value
        if (current.folders.any { app.packageName in it.packages }) return
        val folder = FolderData(UUID.randomUUID().toString(), "Папка", listOf(app.packageName))
        val token = FOLDER_TOKEN_PREFIX + folder.id
        val order = if (app.packageName in current.favoriteOrder) {
            current.favoriteOrder.map { if (it == app.packageName) token else it }
        } else {
            current.favoriteOrder + token
        }
        viewModelScope.launch {
            settingsRepository.setFolders(current.folders + folder)
            settingsRepository.setFavorite(app.packageName, false)
            settingsRepository.setFavoriteOrder(order)
        }
    }

    fun addToFolder(folderId: String, app: AppInfo) {
        val current = settings.value
        if (current.folders.any { app.packageName in it.packages }) return
        val updated = current.folders.map { folder ->
            if (folder.id == folderId && app.packageName !in folder.packages) {
                folder.copy(packages = folder.packages + app.packageName)
            } else {
                folder
            }
        }
        viewModelScope.launch {
            settingsRepository.setFolders(updated)
            settingsRepository.setFavorite(app.packageName, false)
            settingsRepository.setFavoriteOrder(current.favoriteOrder - app.packageName)
        }
    }

    fun removeFromFolder(folderId: String, packageName: String) {
        val current = settings.value
        val updated = current.folders.mapNotNull { folder ->
            if (folder.id != folderId) folder
            else {
                val packages = folder.packages - packageName
                if (packages.isEmpty()) null else folder.copy(packages = packages)
            }
        }
        val folderToken = FOLDER_TOKEN_PREFIX + folderId
        val base = current.favoriteOrder.filterNot { it == packageName }
        val index = base.indexOf(folderToken)
        val order = if (index >= 0) {
            base.toMutableList().apply { add(index + 1, packageName) }
        } else {
            base + packageName
        }
        viewModelScope.launch {
            settingsRepository.setFolders(updated)
            settingsRepository.setFavorite(packageName, true)
            settingsRepository.setFavoriteOrder(order)
        }
    }

    fun deleteFolder(folderId: String) {
        val current = settings.value
        val folder = current.folders.firstOrNull { it.id == folderId } ?: return
        val folderToken = FOLDER_TOKEN_PREFIX + folderId
        val hadToken = folderToken in current.favoriteOrder
        val expanded = current.favoriteOrder.flatMap { token ->
            if (token == folderToken) folder.packages else listOf(token)
        }
        val order = if (hadToken) {
            expanded.distinct()
        } else {
            (expanded + folder.packages).distinct()
        }
        viewModelScope.launch {
            settingsRepository.setFolders(current.folders.filterNot { it.id == folderId })
            settingsRepository.setFavoriteOrder(order)
            folder.packages.forEach { settingsRepository.setFavorite(it, true) }
        }
    }

    fun renameFolder(folderId: String, name: String) {
        val current = settings.value
        val clean = name.trim().ifBlank { "Папка" }
        val updated = current.folders.map { if (it.id == folderId) it.copy(name = clean) else it }
        viewModelScope.launch { settingsRepository.setFolders(updated) }
    }

    fun compactHome() {
        val current = settings.value
        val order = current.favoriteOrder.filterNot { it.startsWith(GAP_TOKEN_PREFIX) }
        if (order.size == current.favoriteOrder.size) return
        viewModelScope.launch { settingsRepository.setFavoriteOrder(order) }
    }
    fun setGridColumns(columns: Int) {        viewModelScope.launch { settingsRepository.setGridColumns(columns) }
    }

    fun setFavoriteRows(rows: Int) {
        viewModelScope.launch { settingsRepository.setFavoriteRows(rows) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDock(packages: List<String>) {
        viewModelScope.launch { settingsRepository.setDock(packages) }
    }

    fun moveToDock(app: AppInfo) {
        viewModelScope.launch {
            val current = settings.value
            val visible = dockApps.value.map { it.packageName }
            val dock = if (visible.isEmpty()) {
                defaultDockPackages(getApplication())
            } else {
                visible
            }
            val updated = when {
                app.packageName in dock -> dock
                dock.size < 4 -> dock + app.packageName
                else -> dock.dropLast(1) + app.packageName
            }
            settingsRepository.setDock(updated)
            settingsRepository.setFavorite(app.packageName, false)
            settingsRepository.setFavoriteOrder(current.favoriteOrder - app.packageName)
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

    fun setWeatherEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWeatherEnabled(enabled) }
    }

    fun setWeatherCity(city: String) {
        viewModelScope.launch { settingsRepository.setWeatherCity(city) }
    }

    fun setHideLabels(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHideLabels(enabled) }
    }

    fun toggleHidden(app: AppInfo) {
        val hidden = app.packageName in settings.value.hiddenPackages
        viewModelScope.launch { settingsRepository.setHidden(app.packageName, !hidden) }
    }

    fun webSearch(query: String) {
        PackageUtils.openWebSearch(getApplication(), query)
    }

    fun exportSettings(): String = SettingsBackup.toJson(settings.value)

    fun restoreSettings(text: String): Boolean {
        val restored = SettingsBackup.fromJson(text) ?: return false
        viewModelScope.launch { settingsRepository.applyRestore(restored) }
        return true
    }

    fun selectWallpaperCategory(category: WallpaperCategory) {
        _wallpaperCategory.value = category
        loadWallpapers(reset = true)
    }

    fun loadWallpapers(reset: Boolean) {
        if (_wallpaperLoading.value) return
        viewModelScope.launch {
            _wallpaperLoading.value = true
            _wallpaperError.value = null
            val page = if (reset) 1 else wallpaperPage + 1
            val result = runCatching { WallpaperApi.search(_wallpaperCategory.value, page) }
            result.onSuccess { items ->
                _wallpapers.value = if (reset) items else _wallpapers.value + items
                wallpaperPage = page
            }.onFailure { error ->
                _wallpaperError.value = error.message ?: "Не удалось загрузить обои"
            }
            _wallpaperLoading.value = false
        }
    }

    suspend fun wallpaperThumb(wallpaper: Wallpaper): ImageBitmap? = wallpaperStore.loadThumb(wallpaper)

    fun applyWallpaper(wallpaper: Wallpaper) {
        viewModelScope.launch {
            _applyingWallpaper.value = true
            val file = wallpaperStore.apply(wallpaper)
            if (file != null) {
                settingsRepository.setWallpaper(file.absolutePath, _wallpaperCategory.value.key)
                wallpaperStore.clearOld(wallpaper.id)
            } else {
                _wallpaperError.value = "Не удалось скачать обои"
            }
            _applyingWallpaper.value = false
        }
    }

    fun clearWallpaper() {
        viewModelScope.launch {
            settingsRepository.setWallpaper(null, _wallpaperCategory.value.key)
            wallpaperStore.clearOld(null)
            _wallpaperBackground.value = null
            _drawerBackground.value = null
        }
    }

    override fun onCleared() {
        appRepository.close()
        super.onCleared()
    }

    private fun defaultDockPackages(context: Context): List<String> {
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
        return result.toList()
    }
}
