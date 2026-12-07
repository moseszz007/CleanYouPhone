package com.gathin.phonehome.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.SeniorModeConfig
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.SeniorSize
import com.gathin.phonehome.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.launcherDataStore by preferencesDataStore(name = "launcher_settings")

class SettingsRepository(context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val favorites = stringSetPreferencesKey("favorites")
        val favoriteOrder = stringPreferencesKey("favorite_order")
        val columns = intPreferencesKey("grid_columns")
        val rows = intPreferencesKey("favorite_rows")
        val theme = stringPreferencesKey("theme_mode")
        val dock = stringPreferencesKey("dock_packages")
        val favoritesInitialized = booleanPreferencesKey("favorites_initialized")
        val seasonal = booleanPreferencesKey("seasonal_backdrop")
        val season = stringPreferencesKey("season_choice")
        val glass = booleanPreferencesKey("glass_effect")
        val weatherEnabled = booleanPreferencesKey("weather_enabled")
        val weatherCity = stringPreferencesKey("weather_city")
        val hideLabels = booleanPreferencesKey("hide_labels")
        val hiddenPackages = stringSetPreferencesKey("hidden_packages")
        val wallpaperPath = stringPreferencesKey("wallpaper_path")
        val wallpaperCategory = stringPreferencesKey("wallpaper_category")
        val folders = stringPreferencesKey("folders_json")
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
                gridColumns = prefs[Keys.columns] ?: 0,
                favoriteRows = prefs[Keys.rows] ?: 2,
                themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.theme] ?: ThemeMode.DARK.name) }
                    .getOrDefault(ThemeMode.DARK),
                dockPackages = prefs[Keys.dock]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: emptyList(),
                favoritesInitialized = prefs[Keys.favoritesInitialized] ?: false,
                seasonalBackdrop = prefs[Keys.seasonal] ?: false,
                seasonChoice = prefs[Keys.season] ?: "auto",
                glassEffect = prefs[Keys.glass] ?: true,
                weatherEnabled = prefs[Keys.weatherEnabled] ?: true,
                weatherCity = prefs[Keys.weatherCity] ?: "Пенза",
                hideLabels = prefs[Keys.hideLabels] ?: false,
                hiddenPackages = prefs[Keys.hiddenPackages] ?: emptySet(),
                folders = parseFolders(prefs[Keys.folders]),
                wallpaperPath = prefs[Keys.wallpaperPath],
                wallpaperCategory = prefs[Keys.wallpaperCategory] ?: "nature",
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

    suspend fun setFavoritesInitialized(value: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.favoritesInitialized] = value }
    }

    suspend fun setGridColumns(columns: Int) {
        appContext.launcherDataStore.edit { it[Keys.columns] = columns }
    }

    suspend fun setFavoriteRows(rows: Int) {
        appContext.launcherDataStore.edit { it[Keys.rows] = rows }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.launcherDataStore.edit { it[Keys.theme] = mode.name }
    }

    suspend fun setDock(packages: List<String>) {
        appContext.launcherDataStore.edit { it[Keys.dock] = packages.joinToString(",") }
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

    suspend fun setWeatherEnabled(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.weatherEnabled] = enabled }
    }

    suspend fun setWeatherCity(city: String) {
        appContext.launcherDataStore.edit { it[Keys.weatherCity] = city.trim() }
    }

    suspend fun setHideLabels(enabled: Boolean) {
        appContext.launcherDataStore.edit { it[Keys.hideLabels] = enabled }
    }

    suspend fun setHidden(packageName: String, hidden: Boolean) {
        appContext.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.hiddenPackages] ?: emptySet()
            prefs[Keys.hiddenPackages] = if (hidden) current + packageName else current - packageName
        }
    }

    suspend fun setWallpaper(path: String?, category: String) {
        appContext.launcherDataStore.edit { prefs ->
            prefs[Keys.wallpaperCategory] = category
            if (path == null) prefs.remove(Keys.wallpaperPath) else prefs[Keys.wallpaperPath] = path
        }
    }

    suspend fun setFolders(folders: List<FolderData>) {
        appContext.launcherDataStore.edit { prefs ->
            prefs[Keys.folders] = foldersToJson(folders)
        }
    }

    suspend fun setSeniorConfig(config: SeniorModeConfig) {
        appContext.launcherDataStore.edit { prefs ->
            prefs[Keys.senior] = seniorToJson(config)
        }
    }

    suspend fun applyRestore(settings: LauncherSettings) {
        appContext.launcherDataStore.edit { prefs ->
            prefs[Keys.favorites] = settings.favoritePackages
            prefs[Keys.favoriteOrder] = settings.favoriteOrder.joinToString(",")
            prefs[Keys.columns] = settings.gridColumns
            prefs[Keys.rows] = settings.favoriteRows
            prefs[Keys.theme] = settings.themeMode.name
            prefs[Keys.dock] = settings.dockPackages.joinToString(",")
            prefs[Keys.favoritesInitialized] = true
            prefs[Keys.seasonal] = settings.seasonalBackdrop
            prefs[Keys.season] = settings.seasonChoice
            prefs[Keys.glass] = settings.glassEffect
            prefs[Keys.weatherEnabled] = settings.weatherEnabled
            prefs[Keys.weatherCity] = settings.weatherCity
            prefs[Keys.hideLabels] = settings.hideLabels
            prefs[Keys.hiddenPackages] = settings.hiddenPackages
            prefs[Keys.wallpaperCategory] = settings.wallpaperCategory
            prefs[Keys.senior] = seniorToJson(settings.senior)
        }
    }

    private fun parseFolders(raw: String?): List<FolderData> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val packages = item.optJSONArray("packages")
                    val list = buildList {
                        if (packages != null) {
                            for (j in 0 until packages.length()) {
                                val pkg = packages.optString(j)
                                if (pkg.isNotBlank()) add(pkg)
                            }
                        }
                    }
                    add(
                        FolderData(
                            id = item.optString("id"),
                            name = item.optString("name", "Папка"),
                            packages = list
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun foldersToJson(folders: List<FolderData>): String {
        val array = org.json.JSONArray()
        folders.forEach { folder ->
            val item = org.json.JSONObject()
            item.put("id", folder.id)
            item.put("name", folder.name)
            item.put("packages", org.json.JSONArray(folder.packages))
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
                        if (pkg.isNotBlank()) add(pkg)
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
                contactName = json.optString("contactName").takeIf { it.isNotBlank() },
                contactNumber = json.optString("contactNumber").takeIf { it.isNotBlank() },
                lockEditing = json.optBoolean("lockEditing", false),
                hideOtherApps = json.optBoolean("hideOtherApps", false)
            )
        }.getOrDefault(SeniorModeConfig())
    }

    private fun seniorToJson(config: SeniorModeConfig): String {
        val json = org.json.JSONObject()
        json.put("enabled", config.enabled)
        json.put("size", config.size.name)
        json.put("scheme", config.scheme.name)
        json.put("packages", org.json.JSONArray(config.packages))
        json.put("contactName", config.contactName ?: "")
        json.put("contactNumber", config.contactNumber ?: "")
        json.put("lockEditing", config.lockEditing)
        json.put("hideOtherApps", config.hideOtherApps)
        return json.toString()
    }
}
