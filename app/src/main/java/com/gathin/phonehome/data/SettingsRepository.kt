package com.gathin.phonehome.data

import com.gathin.phonehome.data.model.LaunchFrequency
import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gathin.phonehome.data.model.DrawerBlur
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.GestureActions
import com.gathin.phonehome.data.model.HomeAppWidget
import com.gathin.phonehome.data.model.HomeMode
import com.gathin.phonehome.data.model.IconShapeOption
import com.gathin.phonehome.data.model.LabelColorModes
import com.gathin.phonehome.data.model.PageEffects
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.SeniorContact
import com.gathin.phonehome.data.model.SeniorModeConfig
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.SeniorSize
import com.gathin.phonehome.data.model.ThemeMode
import com.gathin.phonehome.data.model.WeatherCities
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.launcherDataStore by preferencesDataStore(
    name = "launcher_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class SettingsRepository(context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val favorites = stringSetPreferencesKey("favorites")
        val favoriteOrder = stringPreferencesKey("favorite_order")
        val homeMode = stringPreferencesKey("home_mode")
        val homePages = intPreferencesKey("home_pages")
        val pageIndicator = booleanPreferencesKey("page_indicator")
        val showRecentInDrawer = booleanPreferencesKey("drawer_recent_enabled")
        val showFrequentInDrawer = booleanPreferencesKey("drawer_frequent_enabled")
        val screenOrder = stringPreferencesKey("screen_order")
        val effectsEnabled = booleanPreferencesKey("effects_enabled")
        val lightMode = booleanPreferencesKey("light_mode")
        val iconSize = intPreferencesKey("icon_size")
        val iconShape = stringPreferencesKey("icon_shape")
        val labelSize = intPreferencesKey("label_size")
        val notificationDots = booleanPreferencesKey("notification_dots")
        val swipeUpAction = stringPreferencesKey("swipe_up_action")
        val swipeDownAction = stringPreferencesKey("swipe_down_action")
        val doubleTapLock = booleanPreferencesKey("double_tap_lock")
        val lockDesktop = booleanPreferencesKey("lock_desktop")
        val dockSlots = intPreferencesKey("dock_slots")
        val homeWidgets = stringPreferencesKey("home_widgets")
        val columns = intPreferencesKey("grid_columns")
        val pageRows = intPreferencesKey("grid_rows")
        val folderColumns = intPreferencesKey("folder_columns")
        val rows = intPreferencesKey("favorite_rows")
        val labelColorMode = stringPreferencesKey("label_color_mode")
        val twoFingerGestures = booleanPreferencesKey("two_finger_gestures")
        val pageEffect = stringPreferencesKey("page_effect")
        val addNewAppsToHome = booleanPreferencesKey("add_new_apps_to_home")
        val autoCompactRemoval = booleanPreferencesKey("auto_compact_removal")
        val randomWallpaper = booleanPreferencesKey("random_wallpaper")
        val theme = stringPreferencesKey("theme_mode")
        val dock = stringPreferencesKey("dock_packages")
        val dockConfigured = booleanPreferencesKey("dock_configured")
        val favoritesInitialized = booleanPreferencesKey("favorites_initialized")
        val seasonal = booleanPreferencesKey("seasonal_backdrop")
        val season = stringPreferencesKey("season_choice")
        val glass = booleanPreferencesKey("glass_effect")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val themedIcons = booleanPreferencesKey("themed_icons")
        val ensureDefaultHome = booleanPreferencesKey("ensure_default_home")
        val drawerBlur = intPreferencesKey("drawer_blur")
        val launchCounts = stringPreferencesKey("launch_counts")
        val weatherEnabled = booleanPreferencesKey("weather_enabled")
        val weatherCity = stringPreferencesKey("weather_city")
        val weatherCities = stringPreferencesKey("weather_cities")
        val quickNote = stringPreferencesKey("quick_note")
        val hideLabels = booleanPreferencesKey("hide_labels")
        val twoLineLabels = booleanPreferencesKey("two_line_labels")
        val autoLabelColor = booleanPreferencesKey("auto_label_color")
        val customLabels = stringPreferencesKey("custom_labels_json")
        val hiddenPackages = stringSetPreferencesKey("hidden_packages")
        val lockedPackages = stringSetPreferencesKey("locked_packages")
        val appLockPinHash = stringPreferencesKey("app_lock_pin_hash")
        val wallpaperPath = stringPreferencesKey("wallpaper_path")
        val wallpaperCategory = stringPreferencesKey("wallpaper_category")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val folders = stringPreferencesKey("folders_json")
        val autoFolderOverrides = stringSetPreferencesKey("auto_folder_overrides")
        val appWidgets = stringPreferencesKey("app_widgets_json")
        val senior = stringPreferencesKey("senior_json")
    }

    val settings: Flow<LauncherSettings> = appContext.launcherDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            LauncherSettings(
                favoritePackages = prefs[Keys.favorites] ?: emptySet(),
                favoriteOrder = prefs[Keys.favoriteOrder]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: emptyList(),
                homeMode = HomeMode.fromKey(prefs[Keys.homeMode]),
                homePages = (prefs[Keys.homePages] ?: 1).coerceIn(1, 6),
                showPageIndicator = prefs[Keys.pageIndicator] ?: true,
                showRecentInDrawer = prefs[Keys.showRecentInDrawer] ?: true,
                showFrequentInDrawer = prefs[Keys.showFrequentInDrawer] ?: true,
                screenOrder = prefs[Keys.screenOrder]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: emptyList(),
                effectsEnabled = prefs[Keys.effectsEnabled] ?: true,
                lightMode = prefs[Keys.lightMode] ?: false,
                iconSize = (prefs[Keys.iconSize] ?: 100).coerceIn(80, 120),
                iconShape = IconShapeOption.fromKey(prefs[Keys.iconShape]).key,
                labelSize = (prefs[Keys.labelSize] ?: 100).coerceIn(80, 120),
                notificationDots = prefs[Keys.notificationDots] ?: true,
                swipeUpAction = GestureActions.normalize(prefs[Keys.swipeUpAction], GestureActions.DRAWER),
                swipeDownAction = GestureActions.normalize(prefs[Keys.swipeDownAction], GestureActions.NOTIFICATIONS),
                doubleTapLock = prefs[Keys.doubleTapLock] ?: false,
                twoFingerGestures = prefs[Keys.twoFingerGestures] ?: false,
                addNewAppsToHome = prefs[Keys.addNewAppsToHome] ?: false,
                autoCompactAfterRemoval = prefs[Keys.autoCompactRemoval] ?: false,
                randomWallpaper = prefs[Keys.randomWallpaper] ?: false,
                lockDesktop = prefs[Keys.lockDesktop] ?: false,
                dockSlots = (prefs[Keys.dockSlots] ?: com.gathin.phonehome.data.model.DockRules.MAX_APPS).coerceIn(4, 5),
                homeWidgets = prefs[Keys.homeWidgets]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: listOf(com.gathin.phonehome.data.model.HomeWidgets.CLOCK_WEATHER),
                gridColumns = prefs[Keys.columns] ?: 0,
                gridRows = (prefs[Keys.pageRows] ?: 0).coerceIn(0, 8),
                favoriteRows = prefs[Keys.rows] ?: 2,
                folderColumns = (prefs[Keys.folderColumns] ?: 0).coerceIn(0, 5),
                pageEffect = PageEffects.normalize(prefs[Keys.pageEffect]),
                themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.theme] ?: ThemeMode.DARK.name) }
                    .getOrDefault(ThemeMode.DARK),
                dockPackages = prefs[Keys.dock]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: emptyList(),
                dockConfigured = prefs[Keys.dockConfigured] ?: false,
                favoritesInitialized = prefs[Keys.favoritesInitialized] ?: false,
                seasonalBackdrop = prefs[Keys.seasonal] ?: false,
                seasonChoice = prefs[Keys.season] ?: "auto",
                glassEffect = prefs[Keys.glass] ?: true,
                    dynamicColor = prefs[Keys.dynamicColor] ?: true,
                themedIcons = prefs[Keys.themedIcons] ?: false,
                ensureDefaultHome = prefs[Keys.ensureDefaultHome] ?: true,
                drawerBlur = DrawerBlur.normalize(prefs[Keys.drawerBlur] ?: DrawerBlur.DEFAULT),
                weatherEnabled = prefs[Keys.weatherEnabled] ?: true,
                weatherCity = prefs[Keys.weatherCity] ?: "Пенза",
                weatherCities = WeatherCities.normalize(
                    prefs[Keys.weatherCity] ?: "Пенза",
                    WeatherCities.parse(prefs[Keys.weatherCities])
                ),
                quickNote = prefs[Keys.quickNote] ?: "",
                hideLabels = prefs[Keys.hideLabels] ?: false,
                twoLineLabels = prefs[Keys.twoLineLabels] ?: false,
                autoLabelColor = prefs[Keys.autoLabelColor] ?: true,
                labelColorMode = LabelColorModes.normalize(
                    prefs[Keys.labelColorMode]
                        ?: if (prefs[Keys.autoLabelColor] == false) LabelColorModes.WHITE else LabelColorModes.AUTO
                ),
                customLabels = parseCustomLabels(prefs[Keys.customLabels]),
                hiddenPackages = prefs[Keys.hiddenPackages] ?: emptySet(),
                lockedPackages = prefs[Keys.lockedPackages] ?: emptySet(),
                appLockPinHash = prefs[Keys.appLockPinHash] ?: "",
                folders = parseFolders(prefs[Keys.folders]),
                autoFolderOverrides = parseAutoFolderOverrides(prefs[Keys.autoFolderOverrides]),
                appWidgets = parseAppWidgets(prefs[Keys.appWidgets]),
                wallpaperPath = prefs[Keys.wallpaperPath],
                wallpaperCategory = prefs[Keys.wallpaperCategory] ?: "nature",
                onboardingDone = prefs[Keys.onboardingDone] ?: false,
                senior = parseSenior(prefs[Keys.senior])
            )
        }

    suspend fun setFavorite(packageName: String, favorite: Boolean) {
        appContext.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.favorites] ?: emptySet()
            prefs[Keys.favorites] = if (favorite) current + packageName else current - packageName
        }
    }

    suspend fun setFavoriteOrder(packages: List<String>) {
        appContext.launcherDataStore.edit { it[Keys.favoriteOrder] = packages.joinToString(",") }
    }

    suspend fun setFavorites(packages: Set<String>) {
        appContext.launcherDataStore.edit { it[Keys.favorites] = packages }
    }

    suspend fun setHomeMode(mode: HomeMode) {
        appContext.launcherDataStore.edit { it[Keys.homeMode] = mode.key }
    }

    suspend fun setHomePages(pages: Int) {
        appContext.launcherDataStore.edit { it[Keys.homePages] = pages.coerceIn(1, 6) }
    }

    suspend fun setShowPageIndicator(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.pageIndicator] = enabled }
    }

    suspend fun setShowRecentInDrawer(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.showRecentInDrawer] = enabled }
    }

    suspend fun setShowFrequentInDrawer(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.showFrequentInDrawer] = enabled }
    }

    /** Forgets launch counts and the session's Recent list (privacy). */
    suspend fun clearLaunchCounts() {
        appContext.launcherDataStore.edit { it.remove(Keys.launchCounts) }
    }

    suspend fun setScreenOrder(packages: List<String>) {
        appContext.launcherDataStore.edit { it[Keys.screenOrder] = packages.joinToString(",") }
    }

    suspend fun setEffectsEnabled(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.effectsEnabled] = enabled }
    }

    suspend fun setEnsureDefaultHome(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.ensureDefaultHome] = enabled }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.dynamicColor] = enabled }
    }

    suspend fun setThemedIcons(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.themedIcons] = enabled }
    }

    suspend fun setLightMode(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.lightMode] = enabled }
    }

    suspend fun setIconSize(size: Int) {
        appContext.launcherDataStore.edit { it[Keys.iconSize] = size.coerceIn(80, 120) }
    }

    suspend fun setIconShape(value: String) {
        appContext.launcherDataStore.edit { it[Keys.iconShape] = IconShapeOption.fromKey(value).key }
    }

    suspend fun setLabelSize(size: Int) {
        appContext.launcherDataStore.edit { it[Keys.labelSize] = size.coerceIn(80, 120) }
    }

    suspend fun setNotificationDots(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.notificationDots] = enabled }
    }

    suspend fun setSwipeUpAction(action: String) {
        appContext.launcherDataStore.edit { it[Keys.swipeUpAction] = GestureActions.normalize(action, GestureActions.DRAWER) }
    }

    suspend fun setSwipeDownAction(action: String) {
        appContext.launcherDataStore.edit { it[Keys.swipeDownAction] = GestureActions.normalize(action, GestureActions.NOTIFICATIONS) }
    }

    suspend fun setDoubleTapLock(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.doubleTapLock] = enabled }
    }

    suspend fun setLockDesktop(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.lockDesktop] = enabled }
    }

    suspend fun setDockSlots(slots: Int) {
        appContext.launcherDataStore.edit { it[Keys.dockSlots] = slots.coerceIn(4, 5) }
    }

    suspend fun setHomeWidgets(widgets: List<String>) {
        appContext.launcherDataStore.edit { it[Keys.homeWidgets] = widgets.joinToString(",") }
    }

    suspend fun setFavoritesInitialized(value: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.favoritesInitialized] = value }
    }

    suspend fun setGridColumns(columns: Int) {
        appContext.launcherDataStore.edit { it[Keys.columns] = columns.coerceIn(0, 8) }
    }

    suspend fun setFavoriteRows(rows: Int) {
        appContext.launcherDataStore.edit { it[Keys.rows] = rows.coerceIn(2, 6) }
    }

    suspend fun setGridRows(rows: Int) {
        appContext.launcherDataStore.edit { it[Keys.pageRows] = rows.coerceIn(0, 8) }
    }

    suspend fun setFolderColumns(columns: Int) {
        appContext.launcherDataStore.edit { it[Keys.folderColumns] = columns.coerceIn(0, 5) }
    }

    suspend fun setTwoFingerGestures(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.twoFingerGestures] = enabled }
    }

    suspend fun setLabelColorMode(mode: String) {
        val value = LabelColorModes.normalize(mode)
        appContext.launcherDataStore.edit {
            it[Keys.labelColorMode] = value
            it[Keys.autoLabelColor] = value == LabelColorModes.AUTO
        }
    }

    suspend fun setPageEffect(effect: String) {
        appContext.launcherDataStore.edit { it[Keys.pageEffect] = PageEffects.normalize(effect) }
    }

    suspend fun setAddNewAppsToHome(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.addNewAppsToHome] = enabled }
    }

    suspend fun setAutoCompactRemoval(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.autoCompactRemoval] = enabled }
    }

    suspend fun setRandomWallpaper(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.randomWallpaper] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.launcherDataStore.edit { it[Keys.theme] = mode.name }
    }

    suspend fun setDock(packages: List<String>) {
        appContext.launcherDataStore.edit {
            it[Keys.dock] = packages.joinToString(",")
            it[Keys.dockConfigured] = true
        }
    }

    suspend fun clearFavorites() {
        appContext.launcherDataStore.edit { prefs ->
            prefs[Keys.favorites] = emptySet()
            prefs[Keys.favoriteOrder] = ""
            prefs[Keys.favoritesInitialized] = true
        }
    }

    suspend fun setSeasonalBackdrop(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.seasonal] = enabled }
    }

    suspend fun setSeasonChoice(value: String) {
        appContext.launcherDataStore.edit { it[Keys.season] = value }
    }

    suspend fun setGlassEffect(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.glass] = enabled }
    }

    suspend fun setDrawerBlur(value: Int) {
        appContext.launcherDataStore.edit { it[Keys.drawerBlur] = DrawerBlur.normalize(value) }
    }

    suspend fun setWeatherEnabled(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.weatherEnabled] = enabled }
    }

    suspend fun setWeatherCity(city: String) {
        val value = city.trim().take(64)
        if (value.isEmpty()) return
        appContext.launcherDataStore.edit { prefs ->
            val list = WeatherCities.add(value, WeatherCities.parse(prefs[Keys.weatherCities]), value)
            prefs[Keys.weatherCity] = value
            prefs[Keys.weatherCities] = WeatherCities.serialize(list)
        }
    }

    suspend fun saveWeatherCities(active: String, cities: List<String>) {
        appContext.launcherDataStore.edit { prefs ->
            val list = WeatherCities.normalize(active, cities)
            val realActive = list.firstOrNull { it.equals(active.trim(), ignoreCase = true) } ?: list.first()
            prefs[Keys.weatherCity] = realActive.take(64)
            prefs[Keys.weatherCities] = WeatherCities.serialize(list)
        }
    }

    suspend fun setQuickNote(note: String) {
        appContext.launcherDataStore.edit { it[Keys.quickNote] = note.take(2000) }
    }

    suspend fun setHideLabels(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.hideLabels] = enabled }
    }

    suspend fun setTwoLineLabels(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.twoLineLabels] = enabled }
    }

    suspend fun setAutoLabelColor(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.autoLabelColor] = enabled }
    }

    suspend fun setHidden(packageName: String, hidden: Boolean) {
        appContext.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.hiddenPackages] ?: emptySet()
            prefs[Keys.hiddenPackages] = if (hidden) current + packageName else current - packageName
        }
    }

    suspend fun setLocked(packageName: String, locked: Boolean) {
        appContext.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.lockedPackages] ?: emptySet()
            prefs[Keys.lockedPackages] = if (locked) current + packageName else current - packageName
        }
    }

    suspend fun setAppLockPinHash(hash: String) {
        appContext.launcherDataStore.edit { prefs ->
            prefs[Keys.appLockPinHash] = hash
            if (hash.isEmpty()) prefs[Keys.lockedPackages] = emptySet()
        }
    }

    /** packageName -> launch count, persisted for the "Frequently used" drawer section. */
    val launchCounts: Flow<Map<String, Int>> = appContext.launcherDataStore.data
        .map { LaunchFrequency.parse(it[Keys.launchCounts]) }

    suspend fun recordLaunch(packageName: String) {
        if (packageName.isBlank()) return
        appContext.launcherDataStore.edit { prefs ->
            val next = LaunchFrequency.record(LaunchFrequency.parse(prefs[Keys.launchCounts]), packageName)
            prefs[Keys.launchCounts] = LaunchFrequency.serialize(next)
        }
    }

    suspend fun setWallpaper(path: String?, category: String) {
        appContext.launcherDataStore.edit { prefs ->
            prefs[Keys.wallpaperCategory] = category
            if (path == null) prefs.remove(Keys.wallpaperPath) else prefs[Keys.wallpaperPath] = path
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.onboardingDone] = done }
    }

    suspend fun setFolders(folders: List<FolderData>) {
        appContext.launcherDataStore.edit { prefs ->
            prefs[Keys.folders] = foldersToJson(folders)
        }
    }

    /** Sets or clears (value == null) a learned auto-sort choice for [packageName]. */
    suspend fun setAutoFolderOverride(packageName: String, value: String?) {
        if (packageName.isBlank()) return
        appContext.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.autoFolderOverrides] ?: emptySet()
            val cleaned = current.filterNot { it.startsWith("$packageName=") }
            prefs[Keys.autoFolderOverrides] = if (value == null) {
                cleaned.toSet()
            } else {
                (cleaned + "$packageName=$value").toSet()
            }
        }
    }

    private fun parseAutoFolderOverrides(raw: Set<String>?): Map<String, String> {
        if (raw.isNullOrEmpty()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (entry in raw) {
            val idx = entry.indexOf('=')
            if (idx <= 0 || idx == entry.length - 1) continue
            val pkg = entry.substring(0, idx).trim()
            val value = entry.substring(idx + 1).trim()
            if (pkg.isNotEmpty() && value.isNotEmpty() && result.size < 5000) {
                result[pkg] = value
            }
        }
        return result
    }

    suspend fun setSeniorConfig(config: SeniorModeConfig) {
        appContext.launcherDataStore.edit { prefs ->
            prefs[Keys.senior] = seniorToJson(config)
        }
    }

    suspend fun applyRestore(payload: BackupPayload) {
        appContext.launcherDataStore.edit { prefs ->
            payload.favoritePackages?.let { prefs[Keys.favorites] = it }
            payload.favoriteOrder?.let { prefs[Keys.favoriteOrder] = it.joinToString(",") }
            payload.homeMode?.let { prefs[Keys.homeMode] = it.key }
            payload.homePages?.let { prefs[Keys.homePages] = it }
            payload.screenOrder?.let { prefs[Keys.screenOrder] = it.joinToString(",") }
            payload.effectsEnabled?.let { prefs[Keys.effectsEnabled] = it }
            payload.lightMode?.let { prefs[Keys.lightMode] = it }
            payload.iconSize?.let { prefs[Keys.iconSize] = it }
            payload.labelSize?.let { prefs[Keys.labelSize] = it }
            payload.notificationDots?.let { prefs[Keys.notificationDots] = it }
            payload.swipeUpAction?.let { prefs[Keys.swipeUpAction] = GestureActions.normalize(it, GestureActions.DRAWER) }
            payload.swipeDownAction?.let { prefs[Keys.swipeDownAction] = GestureActions.normalize(it, GestureActions.NOTIFICATIONS) }
            payload.doubleTapLock?.let { prefs[Keys.doubleTapLock] = it }
            payload.lockDesktop?.let { prefs[Keys.lockDesktop] = it }
            payload.dynamicColor?.let { prefs[Keys.dynamicColor] = it }
            payload.themedIcons?.let { prefs[Keys.themedIcons] = it }
            payload.ensureDefaultHome?.let { prefs[Keys.ensureDefaultHome] = it }
            payload.dockSlots?.let { prefs[Keys.dockSlots] = it }
            payload.homeWidgets?.let { prefs[Keys.homeWidgets] = it.joinToString(",") }
            payload.gridColumns?.let { prefs[Keys.columns] = it }
            payload.gridRows?.let { prefs[Keys.pageRows] = it.coerceIn(0, 8) }
            payload.folderColumns?.let { prefs[Keys.folderColumns] = it.coerceIn(0, 5) }
            payload.favoriteRows?.let { prefs[Keys.rows] = it }
            payload.twoFingerGestures?.let { prefs[Keys.twoFingerGestures] = it }
            payload.pageEffect?.let { prefs[Keys.pageEffect] = PageEffects.normalize(it) }
            payload.addNewAppsToHome?.let { prefs[Keys.addNewAppsToHome] = it }
            payload.autoCompactAfterRemoval?.let { prefs[Keys.autoCompactRemoval] = it }
            payload.randomWallpaper?.let { prefs[Keys.randomWallpaper] = it }
            payload.themeMode?.let { prefs[Keys.theme] = it.name }
            payload.dockPackages?.let { prefs[Keys.dock] = it.joinToString(",") }
            payload.dockConfigured?.let { prefs[Keys.dockConfigured] = it }
                ?: payload.dockPackages?.let { if (it.isNotEmpty()) prefs[Keys.dockConfigured] = true }
            if (payload.favoritePackages != null || payload.favoriteOrder != null) {
                prefs[Keys.favoritesInitialized] = true
            }
            payload.seasonalBackdrop?.let { prefs[Keys.seasonal] = it }
            payload.seasonChoice?.let { prefs[Keys.season] = it }
            payload.glassEffect?.let { prefs[Keys.glass] = it }
            payload.drawerBlur?.let { prefs[Keys.drawerBlur] = DrawerBlur.normalize(it) }
            payload.showPageIndicator?.let { prefs[Keys.pageIndicator] = it }
            payload.showRecentInDrawer?.let { prefs[Keys.showRecentInDrawer] = it }
            payload.showFrequentInDrawer?.let { prefs[Keys.showFrequentInDrawer] = it }
            payload.iconShape?.let { prefs[Keys.iconShape] = IconShapeOption.fromKey(it).key }
            payload.weatherEnabled?.let { prefs[Keys.weatherEnabled] = it }
            payload.weatherCity?.let { prefs[Keys.weatherCity] = it }
            payload.weatherCities?.let {
                val active = payload.weatherCity ?: prefs[Keys.weatherCity] ?: WeatherCities.DEFAULT
                prefs[Keys.weatherCities] = WeatherCities.serialize(WeatherCities.normalize(active, it))
            }
            payload.quickNote?.let { prefs[Keys.quickNote] = it }
            payload.hideLabels?.let { prefs[Keys.hideLabels] = it }
            payload.twoLineLabels?.let { prefs[Keys.twoLineLabels] = it }
            payload.labelColorMode?.let {
                val value = LabelColorModes.normalize(it)
                prefs[Keys.labelColorMode] = value
                prefs[Keys.autoLabelColor] = value == LabelColorModes.AUTO
            } ?: payload.autoLabelColor?.let {
                prefs[Keys.autoLabelColor] = it
                prefs[Keys.labelColorMode] = if (it) LabelColorModes.AUTO else LabelColorModes.WHITE
            }
            payload.hiddenPackages?.let { prefs[Keys.hiddenPackages] = it }
            payload.lockedPackages?.let { prefs[Keys.lockedPackages] = it }
            payload.appLockPinHash?.let { prefs[Keys.appLockPinHash] = it }
            payload.folders?.let { prefs[Keys.folders] = foldersToJson(it) }
            payload.autoFolderOverrides?.let { overrides ->
                prefs[Keys.autoFolderOverrides] = overrides.map { (k, v) -> "$k=$v" }.toSet()
            }
            payload.appWidgets?.let { prefs[Keys.appWidgets] = appWidgetsToJson(it) }
            payload.customLabels?.let { prefs[Keys.customLabels] = customLabelsToJson(it) }
            if (payload.wallpaperPathPresent) {
                val path = payload.wallpaperPath
                if (path == null) prefs.remove(Keys.wallpaperPath) else prefs[Keys.wallpaperPath] = path
            }
            payload.wallpaperCategory?.let { prefs[Keys.wallpaperCategory] = it }
            payload.senior?.let { prefs[Keys.senior] = seniorToJson(it) }
        }
    }

    private fun parseFolders(raw: String?): List<FolderData> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { org.json.JSONArray(raw) }.getOrNull() ?: return emptyList()
        val seen = mutableSetOf<String>()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                if (id.isBlank() || id.contains(',') || id.contains(':')) continue
                if (!seen.add(id)) continue
                val packages = item.optJSONArray("packages")
                val list = buildList {
                    if (packages != null) {
                        for (j in 0 until packages.length()) {
                            val pkg = packages.optString(j)
                            if (pkg.isNotBlank() && pkg != "null") add(pkg)
                        }
                    }
                }
                add(
                    FolderData(
                        id = id,
                        name = item.optString("name", appContext.getString(com.gathin.phonehome.R.string.folder_default_name)),
                        packages = list,
                        large = item.optBoolean("large", false)
                    )
                )
            }
        }
    }

    private fun foldersToJson(folders: List<FolderData>): String {
        val array = org.json.JSONArray()
        folders.forEach { folder ->
            val item = org.json.JSONObject()
            item.put("id", folder.id)
            item.put("name", folder.name)
            item.put("packages", org.json.JSONArray(folder.packages))
            item.put("large", folder.large)
            array.put(item)
        }
        return array.toString()
    }

    suspend fun setAppWidgets(widgets: List<HomeAppWidget>) {
        appContext.launcherDataStore.edit { it[Keys.appWidgets] = appWidgetsToJson(widgets) }
    }

    suspend fun setCustomLabels(labels: Map<String, String>) {
        appContext.launcherDataStore.edit { it[Keys.customLabels] = customLabelsToJson(labels) }
    }

    private fun parseCustomLabels(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val json = runCatching { org.json.JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val result = LinkedHashMap<String, String>()
        json.keys().forEach { pkg ->
            if (pkg.isNotBlank() && result.size < 200) {
                val label = json.optString(pkg).trim()
                if (label.isNotEmpty()) result[pkg] = label.take(40)
            }
        }
        return result
    }

    private fun customLabelsToJson(labels: Map<String, String>): String {
        val json = org.json.JSONObject()
        labels.forEach { (pkg, label) ->
            if (pkg.isNotBlank() && label.isNotBlank()) json.put(pkg, label.trim().take(40))
        }
        return json.toString()
    }

    private fun parseAppWidgets(raw: String?): List<HomeAppWidget> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { org.json.JSONArray(raw) }.getOrNull() ?: return emptyList()
        val seen = mutableSetOf<Int>()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optInt("id", -1)
                val provider = item.optString("provider")
                if (id < 0 || provider.isBlank() || !seen.add(id)) continue
                add(
                    HomeAppWidget(
                        id = id,
                        provider = provider,
                        colSpan = item.optInt("colSpan", 2).coerceIn(1, 4),
                        rowSpan = item.optInt("rowSpan", 1).coerceIn(1, 4)
                    )
                )
            }
        }
    }

    private fun appWidgetsToJson(widgets: List<HomeAppWidget>): String {
        val array = org.json.JSONArray()
        widgets.forEach { widget ->
            val item = org.json.JSONObject()
            item.put("id", widget.id)
            item.put("provider", widget.provider)
            item.put("colSpan", widget.colSpan.coerceIn(1, 4))
            item.put("rowSpan", widget.rowSpan.coerceIn(1, 4))
            array.put(item)
        }
        return array.toString()
    }

    private fun parseSenior(raw: String?): SeniorModeConfig {
        if (raw.isNullOrBlank()) return SeniorModeConfig()
        return runCatching {
            val json = org.json.JSONObject(raw)
            val packagesJson = json.optJSONArray("packages")
            val packages = buildList {
                if (packagesJson != null) {
                    for (i in 0 until packagesJson.length()) {
                        val pkg = packagesJson.optString(i)
                        if (pkg.isNotBlank() && pkg != "null") add(pkg)
                    }
                }
            }
            SeniorModeConfig(
                enabled = json.optBoolean("enabled", false),
                size = runCatching {
                    SeniorSize.valueOf(json.optString("size", SeniorSize.LARGE.name))
                }.getOrDefault(SeniorSize.LARGE),
                scheme = runCatching {
                    SeniorScheme.valueOf(json.optString("scheme", SeniorScheme.SYSTEM.name))
                }.getOrDefault(SeniorScheme.SYSTEM),
                packages = packages,
                contacts = parseSeniorContacts(json),
                lockEditing = json.optBoolean("lockEditing", false),
                hideOtherApps = json.optBoolean("hideOtherApps", false),
                sosEnabled = json.optBoolean("sosEnabled", false),
                settingsPinHash = json.optString("settingsPinHash").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            )
        }.getOrDefault(SeniorModeConfig())
    }

    private fun parseSeniorContacts(json: org.json.JSONObject): List<SeniorContact> {
        val array = json.optJSONArray("contacts")
        val result = ArrayList<SeniorContact>()
        if (array != null) {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val number = SeniorModeConfig.normalizeContactNumber(item.optString("number"))
                if (number.isBlank()) continue
                val name = item.optString("name").takeIf { it.isNotBlank() && it != "null" }
                if (result.none { SeniorModeConfig.normalizeContactNumber(it.number) == number }) {
                    result += SeniorContact(name = name, number = number)
                }
            }
        }
        if (result.isEmpty()) {
            // Backward compatibility: single contact saved by older versions.
            val legacyNumber = SeniorModeConfig.normalizeContactNumber(json.optString("contactNumber"))
            if (legacyNumber.isNotBlank()) {
                val legacyName = json.optString("contactName").takeIf { it.isNotBlank() && it != "null" }
                result += SeniorContact(name = legacyName, number = legacyNumber)
            }
        }
        return result.take(SeniorModeConfig.MAX_CONTACTS)
    }

    private fun seniorToJson(config: SeniorModeConfig): String {
        val json = org.json.JSONObject()
        json.put("enabled", config.enabled)
        json.put("size", config.size.name)
        json.put("scheme", config.scheme.name)
        json.put("packages", org.json.JSONArray(config.packages))
        val contacts = org.json.JSONArray()
        config.contacts.forEach { contact ->
            val item = org.json.JSONObject()
            item.put("name", contact.name ?: "")
            item.put("number", contact.number)
            contacts.put(item)
        }
        json.put("contacts", contacts)
        json.put("settingsPinHash", config.settingsPinHash)
        // Legacy single-contact mirror so older builds can still read the first contact.
        val first = config.contacts.firstOrNull()
        json.put("contactName", first?.name ?: "")
        json.put("contactNumber", first?.number ?: "")
        json.put("lockEditing", config.lockEditing)
        json.put("hideOtherApps", config.hideOtherApps)
        json.put("sosEnabled", config.sosEnabled)
        return json.toString()
    }
}
