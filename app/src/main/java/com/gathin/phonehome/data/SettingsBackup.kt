package com.gathin.phonehome.data

import com.gathin.phonehome.data.model.DrawerBlur
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.GestureActions
import com.gathin.phonehome.data.model.HomeAppWidget
import com.gathin.phonehome.data.model.HomeMode
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.SeniorContact
import com.gathin.phonehome.data.model.SeniorModeConfig
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.SeniorSize
import com.gathin.phonehome.data.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val favoritePackages: Set<String>? = null,
    val favoriteOrder: List<String>? = null,
    val homeMode: HomeMode? = null,
    val homePages: Int? = null,
    val screenOrder: List<String>? = null,
    val effectsEnabled: Boolean? = null,
    val lightMode: Boolean? = null,
    val iconSize: Int? = null,
    val labelSize: Int? = null,
    val notificationDots: Boolean? = null,
    val swipeUpAction: String? = null,
    val swipeDownAction: String? = null,
    val doubleTapLock: Boolean? = null,
    val twoFingerGestures: Boolean? = null,
    val addNewAppsToHome: Boolean? = null,
    val autoCompactAfterRemoval: Boolean? = null,
    val randomWallpaper: Boolean? = null,
    val lockDesktop: Boolean? = null,
    val dynamicColor: Boolean? = null,
    val themedIcons: Boolean? = null,
    val ensureDefaultHome: Boolean? = null,
    val dockSlots: Int? = null,
    val homeWidgets: List<String>? = null,
    val dockPackages: List<String>? = null,
    val dockConfigured: Boolean? = null,
    val gridColumns: Int? = null,
    val gridRows: Int? = null,
    val favoriteRows: Int? = null,
    val folderColumns: Int? = null,
    val pageEffect: String? = null,
    val themeMode: ThemeMode? = null,
    val seasonalBackdrop: Boolean? = null,
    val seasonChoice: String? = null,
    val glassEffect: Boolean? = null,
    val drawerBlur: Int? = null,
    val showPageIndicator: Boolean? = null,
    val showRecentInDrawer: Boolean? = null,
    val showFrequentInDrawer: Boolean? = null,
    val iconShape: String? = null,
    val weatherEnabled: Boolean? = null,
    val weatherCity: String? = null,
    val weatherCities: List<String>? = null,
    val quickNote: String? = null,
    val hideLabels: Boolean? = null,
    val twoLineLabels: Boolean? = null,
    val autoLabelColor: Boolean? = null,
    val labelColorMode: String? = null,
    val hiddenPackages: Set<String>? = null,
    val lockedPackages: Set<String>? = null,
    val appLockPinHash: String? = null,
    val folders: List<FolderData>? = null,
    val autoFolderOverrides: Map<String, String>? = null,
    val appWidgets: List<HomeAppWidget>? = null,
    val customLabels: Map<String, String>? = null,
    val wallpaperPath: String? = null,
    val wallpaperPathPresent: Boolean = false,
    val wallpaperCategory: String? = null,
    val senior: SeniorModeConfig? = null
)

object SettingsBackup {
    const val VERSION = 2
    private const val MAX_LIST_ITEMS = 400
    private const val MAX_VALUE_CHARS = 1024
    private const val MAX_LABEL_CHARS = 128
    private const val MAX_FOLDERS = 100
    private const val MAX_FOLDER_APPS = 240
    private const val MAX_APP_WIDGETS = 64
    private const val MAX_WEATHER_CITIES = 20

    fun toJson(settings: LauncherSettings): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("favorites", JSONArray(settings.favoritePackages.toList()))
        root.put("favoriteOrder", JSONArray(settings.favoriteOrder))
        root.put("homeMode", settings.homeMode.name)
        root.put("homePages", settings.homePages)
        root.put("screenOrder", JSONArray(settings.screenOrder))
        root.put("effectsEnabled", settings.effectsEnabled)
        root.put("lightMode", settings.lightMode)
        root.put("iconSize", settings.iconSize)
        root.put("labelSize", settings.labelSize)
        root.put("notificationDots", settings.notificationDots)
        root.put("swipeUpAction", settings.swipeUpAction)
        root.put("swipeDownAction", settings.swipeDownAction)
        root.put("doubleTapLock", settings.doubleTapLock)
        root.put("lockDesktop", settings.lockDesktop)
        if (!settings.dynamicColor) root.put("dynamicColor", false)
        if (settings.themedIcons) root.put("themedIcons", true)
        if (!settings.ensureDefaultHome) root.put("ensureDefaultHome", false)
        root.put("dockSlots", settings.dockSlots)
        root.put("homeWidgets", JSONArray(settings.homeWidgets))
        root.put("dock", JSONArray(settings.dockPackages))
        root.put("dockConfigured", settings.dockConfigured)
        root.put("gridColumns", settings.gridColumns)
        if (settings.gridRows != 0) root.put("gridRows", settings.gridRows)
        root.put("favoriteRows", settings.favoriteRows)
        if (settings.folderColumns != 0) root.put("folderColumns", settings.folderColumns)
        root.put("themeMode", settings.themeMode.name)
        root.put("seasonalBackdrop", settings.seasonalBackdrop)
        root.put("seasonChoice", settings.seasonChoice)
        root.put("glassEffect", settings.glassEffect)
        if (settings.drawerBlur != DrawerBlur.DEFAULT) root.put("drawerBlur", settings.drawerBlur)
        if (!settings.showPageIndicator) root.put("showPageIndicator", false)
        if (!settings.showRecentInDrawer) root.put("showRecentInDrawer", false)
        if (!settings.showFrequentInDrawer) root.put("showFrequentInDrawer", false)
        root.put("iconShape", settings.iconShape)
        root.put("weatherEnabled", settings.weatherEnabled)
        root.put("weatherCity", settings.weatherCity)
        root.put("weatherCities", JSONArray(settings.weatherCities))
        root.put("quickNote", settings.quickNote)
        root.put("hideLabels", settings.hideLabels)
        if (settings.twoLineLabels) root.put("twoLineLabels", true)
        if (!settings.autoLabelColor) root.put("autoLabelColor", false)
        if (settings.labelColorMode != com.gathin.phonehome.data.model.LabelColorModes.AUTO) {
            root.put("labelColorMode", settings.labelColorMode)
        }
        if (settings.twoFingerGestures) root.put("twoFingerGestures", true)
        if (settings.addNewAppsToHome) root.put("addNewAppsToHome", true)
        if (settings.autoCompactAfterRemoval) root.put("autoCompactAfterRemoval", true)
        if (settings.randomWallpaper) root.put("randomWallpaper", true)
        if (settings.pageEffect != com.gathin.phonehome.data.model.PageEffects.NONE) {
            root.put("pageEffect", settings.pageEffect)
        }
        root.put("hidden", JSONArray(settings.hiddenPackages.toList()))
        root.put("locked", JSONArray(settings.lockedPackages.toList()))
        // PIN hashes are device-local secrets: never export them (v2+).
        root.put("appLockPinSet", settings.appLockPinHash.isNotEmpty())
        root.put("wallpaperCategory", settings.wallpaperCategory)
        root.put("folders", foldersToJson(settings.folders))
        if (settings.autoFolderOverrides.isNotEmpty()) {
            root.put("autoFolderOverrides", JSONObject(settings.autoFolderOverrides))
        }
        root.put("appWidgets", appWidgetsToJson(settings.appWidgets))
        root.put("customLabels", JSONObject(settings.customLabels))
        root.put("wallpaperPath", settings.wallpaperPath ?: JSONObject.NULL)
        root.put("senior", seniorToJson(settings.senior))
        return root.toString(2)
    }

    fun fromJson(text: String): BackupPayload? = runCatching {
        val root = JSONObject(text)
        if (root.optInt("version", 0) < 1) return@runCatching null
        val wallpaperPresent = root.has("wallpaperPath")
        BackupPayload(
            favoritePackages = if (root.has("favorites")) {
                root.optJSONArray("favorites").toStringList().toSet()
            } else null,
            favoriteOrder = if (root.has("favoriteOrder")) {
                root.optJSONArray("favoriteOrder").toStringList()
            } else null,
            homeMode = if (root.has("homeMode")) {
                runCatching { HomeMode.valueOf(root.optString("homeMode")) }.getOrNull()
            } else null,
            homePages = if (root.has("homePages")) {
                root.optInt("homePages").takeIf { it in 1..6 }
            } else null,
            screenOrder = if (root.has("screenOrder")) {
                root.optJSONArray("screenOrder").toStringList()
            } else null,
            effectsEnabled = if (root.has("effectsEnabled")) {
                root.optBoolean("effectsEnabled", true)
            } else null,
            lightMode = if (root.has("lightMode")) {
                root.optBoolean("lightMode", false)
            } else null,
            iconSize = if (root.has("iconSize")) {
                root.optInt("iconSize", 100).takeIf { it in 80..120 }
            } else null,
            labelSize = if (root.has("labelSize")) {
                root.optInt("labelSize", 100).takeIf { it in 80..120 }
            } else null,
            notificationDots = if (root.has("notificationDots")) {
                root.optBoolean("notificationDots", true)
            } else null,
            swipeUpAction = if (root.has("swipeUpAction")) {
                GestureActions.normalize(root.optString("swipeUpAction"), GestureActions.DRAWER)
            } else null,
            swipeDownAction = if (root.has("swipeDownAction")) {
                GestureActions.normalize(root.optString("swipeDownAction"), GestureActions.NOTIFICATIONS)
            } else null,
            doubleTapLock = if (root.has("doubleTapLock")) {
                root.optBoolean("doubleTapLock", false)
            } else null,
            lockDesktop = if (root.has("lockDesktop")) {
                root.optBoolean("lockDesktop", false)
            } else null,
            dynamicColor = if (root.has("dynamicColor")) {
                root.optBoolean("dynamicColor", true)
            } else null,
            themedIcons = if (root.has("themedIcons")) {
                root.optBoolean("themedIcons", false)
            } else null,
            ensureDefaultHome = if (root.has("ensureDefaultHome")) {
                root.optBoolean("ensureDefaultHome", true)
            } else null,
            dockSlots = if (root.has("dockSlots")) {
                root.optInt("dockSlots", com.gathin.phonehome.data.model.DockRules.MAX_APPS).takeIf { it in 4..5 }
            } else null,
            homeWidgets = if (root.has("homeWidgets")) {
                root.optJSONArray("homeWidgets").toStringList()
            } else null,
            dockPackages = if (root.has("dock")) {
                root.optJSONArray("dock").toStringList()
            } else null,
            dockConfigured = if (root.has("dockConfigured")) {
                root.optBoolean("dockConfigured", false)
            } else null,
            gridColumns = if (root.has("gridColumns")) {
                root.optInt("gridColumns").takeIf { it in 0..8 }
            } else null,
            gridRows = if (root.has("gridRows")) {
                root.optInt("gridRows").takeIf { it in 0..8 }
            } else null,
            favoriteRows = if (root.has("favoriteRows")) {
                root.optInt("favoriteRows").coerceIn(2, 6)
            } else null,
            folderColumns = if (root.has("folderColumns")) {
                root.optInt("folderColumns").takeIf { it in 0..5 }
            } else null,
            pageEffect = if (root.has("pageEffect")) {
                com.gathin.phonehome.data.model.PageEffects.normalize(root.optString("pageEffect"))
            } else null,
            themeMode = if (root.has("themeMode")) {
                runCatching { ThemeMode.valueOf(root.optString("themeMode")) }.getOrNull()
            } else null,
            seasonalBackdrop = if (root.has("seasonalBackdrop")) {
                root.optBoolean("seasonalBackdrop", false)
            } else null,
            seasonChoice = if (root.has("seasonChoice")) root.optString("seasonChoice") else null,
            glassEffect = if (root.has("glassEffect")) {
                root.optBoolean("glassEffect", true)
            } else null,
            drawerBlur = if (root.has("drawerBlur")) {
                root.optInt("drawerBlur", DrawerBlur.DEFAULT)
                    .takeIf { it in DrawerBlur.MIN..DrawerBlur.MAX }
            } else null,
            showPageIndicator = if (root.has("showPageIndicator")) {
                root.optBoolean("showPageIndicator", true)
            } else null,
            showRecentInDrawer = if (root.has("showRecentInDrawer")) {
                root.optBoolean("showRecentInDrawer", true)
            } else null,
            showFrequentInDrawer = if (root.has("showFrequentInDrawer")) {
                root.optBoolean("showFrequentInDrawer", true)
            } else null,
            iconShape = if (root.has("iconShape")) {
                root.optString("iconShape").takeIf { value ->
                    com.gathin.phonehome.data.model.IconShapeOption.ALL.any { it.key == value }
                }
            } else null,
            weatherEnabled = if (root.has("weatherEnabled")) {
                root.optBoolean("weatherEnabled", true)
            } else null,
            weatherCity = if (root.has("weatherCity")) {
                root.optString("weatherCity").trim().take(64).takeIf { it.isNotEmpty() }
            } else null,
            weatherCities = if (root.has("weatherCities")) {
                val array = root.optJSONArray("weatherCities") ?: JSONArray()
                ArrayList<String>().apply {
                    for (i in 0 until array.length()) {
                        if (size >= MAX_WEATHER_CITIES) break
                        val city = array.optString(i).trim().take(64)
                        if (city.isNotEmpty()) add(city)
                    }
                }
            } else null,
            quickNote = if (root.has("quickNote")) root.optString("quickNote").take(2000) else null,
            hideLabels = if (root.has("hideLabels")) root.optBoolean("hideLabels", false) else null,
            twoLineLabels = if (root.has("twoLineLabels")) root.optBoolean("twoLineLabels", false) else null,
            autoLabelColor = if (root.has("autoLabelColor")) root.optBoolean("autoLabelColor", true) else null,
            labelColorMode = if (root.has("labelColorMode")) {
                com.gathin.phonehome.data.model.LabelColorModes.normalize(root.optString("labelColorMode"))
            } else if (root.has("autoLabelColor") && !root.optBoolean("autoLabelColor", true)) {
                com.gathin.phonehome.data.model.LabelColorModes.WHITE
            } else null,
            twoFingerGestures = if (root.has("twoFingerGestures")) root.optBoolean("twoFingerGestures", false) else null,
            addNewAppsToHome = if (root.has("addNewAppsToHome")) root.optBoolean("addNewAppsToHome", false) else null,
            autoCompactAfterRemoval = if (root.has("autoCompactAfterRemoval")) root.optBoolean("autoCompactAfterRemoval", false) else null,
            randomWallpaper = if (root.has("randomWallpaper")) root.optBoolean("randomWallpaper", false) else null,
            hiddenPackages = if (root.has("hidden")) {
                root.optJSONArray("hidden").toStringList().toSet()
            } else null,
            lockedPackages = if (root.has("locked")) {
                root.optJSONArray("locked").toStringList().toSet()
            } else null,
            appLockPinHash = null, // PIN is device-local: never restored from a backup (v2+)
            folders = if (root.has("folders")) parseFolders(root.optJSONArray("folders")) else null,
            autoFolderOverrides = if (root.has("autoFolderOverrides")) {
                parseAutoFolderOverrides(root.optJSONObject("autoFolderOverrides"))
            } else null,
            appWidgets = if (root.has("appWidgets")) {
                parseAppWidgets(root.optJSONArray("appWidgets")).takeIf { it.isNotEmpty() }
            } else null,
            customLabels = if (root.has("customLabels")) {
                parseCustomLabels(root.optJSONObject("customLabels")).takeIf { it.isNotEmpty() }
            } else null,
            wallpaperPathPresent = wallpaperPresent,
            wallpaperPath = if (wallpaperPresent && !root.isNull("wallpaperPath")) {
                root.optString("wallpaperPath")
            } else null,
            wallpaperCategory = if (root.has("wallpaperCategory")) {
                root.optString("wallpaperCategory")
            } else null,
            senior = if (root.has("senior")) {
                root.optJSONObject("senior")?.let { parseSenior(it) }
            } else null
        )
    }.getOrNull()

    private fun parseFolders(array: JSONArray?): List<FolderData> {
        if (array == null) return emptyList()
        val seen = mutableSetOf<String>()
        return buildList {
            for (i in 0 until array.length()) {
                if (size >= MAX_FOLDERS) break
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                if (id.isBlank() || id.contains(',') || id.contains(':')) continue
                if (!seen.add(id)) continue
                val packagesJson = item.optJSONArray("packages")
                val packages = buildList {
                    if (packagesJson != null) {
                        for (j in 0 until packagesJson.length()) {
                            if (size >= MAX_FOLDER_APPS) break
                            val pkg = packagesJson.optString(j)
                            if (pkg.isNotBlank() && pkg != "null") add(pkg.take(MAX_VALUE_CHARS))
                        }
                    }
                }
                add(
                    FolderData(
                        id = id,
                        name = item.optString("name", "Папка").take(MAX_LABEL_CHARS),
                        packages = packages,
                        large = item.optBoolean("large", false)
                    )
                )
            }
        }
    }

    private fun foldersToJson(folders: List<FolderData>): JSONArray {
        val array = JSONArray()
        folders.forEach { folder ->
            val item = JSONObject()
            item.put("id", folder.id)
            item.put("name", folder.name)
            item.put("packages", JSONArray(folder.packages))
            item.put("large", folder.large)
            array.put(item)
        }
        return array
    }

    private fun parseAppWidgets(array: JSONArray?): List<HomeAppWidget> {
        if (array == null) return emptyList()
        val seen = mutableSetOf<Int>()
        return buildList {
            for (i in 0 until array.length()) {
                if (size >= MAX_APP_WIDGETS) break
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

    private fun appWidgetsToJson(widgets: List<HomeAppWidget>): JSONArray {
        val array = JSONArray()
        widgets.forEach { widget ->
            val item = JSONObject()
            item.put("id", widget.id)
            item.put("provider", widget.provider)
            item.put("colSpan", widget.colSpan.coerceIn(1, 4))
            item.put("rowSpan", widget.rowSpan.coerceIn(1, 4))
            array.put(item)
        }
        return array
    }

    private fun parseAutoFolderOverrides(json: JSONObject?): Map<String, String> {
        if (json == null) return emptyMap()
        val result = LinkedHashMap<String, String>()
        json.keys().forEach { pkg ->
            if (pkg.isNotBlank() && result.size < 5000) {
                val value = json.optString(pkg).trim()
                if (value.isNotEmpty()) result[pkg] = value
            }
        }
        return result
    }

    private fun parseCustomLabels(json: JSONObject?): Map<String, String> {
        if (json == null) return emptyMap()
        val result = LinkedHashMap<String, String>()
        json.keys().forEach { pkg ->
            if (pkg.isNotBlank() && result.size < 200) {
                val label = json.optString(pkg).trim()
                if (label.isNotEmpty()) result[pkg] = label.take(40)
            }
        }
        return result
    }

    private fun parseSenior(json: JSONObject): SeniorModeConfig {
        val packagesJson = json.optJSONArray("packages")
        val packages = buildList {
            if (packagesJson != null) {
                for (i in 0 until packagesJson.length()) {
                    val pkg = packagesJson.optString(i)
                    if (pkg.isNotBlank() && pkg != "null") add(pkg)
                }
            }
        }
        return SeniorModeConfig(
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
            settingsPinHash = "" // PIN is device-local: never restored from a backup (v2+)
        )
    }

    private fun parseSeniorContacts(json: JSONObject): List<SeniorContact> {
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

    private fun seniorToJson(config: SeniorModeConfig): JSONObject {
        val json = JSONObject()
        json.put("enabled", config.enabled)
        json.put("size", config.size.name)
        json.put("scheme", config.scheme.name)
        json.put("packages", JSONArray(config.packages))
        val contacts = JSONArray()
        config.contacts.forEach { contact ->
            val item = JSONObject()
            item.put("name", contact.name ?: "")
            item.put("number", contact.number)
            contacts.put(item)
        }
        json.put("contacts", contacts)
        json.put("settingsPinSet", config.settingsPinRequired)
        // Legacy single-contact mirror so older builds can still read the first contact.
        val first = config.contacts.firstOrNull()
        json.put("contactName", first?.name ?: "")
        json.put("contactNumber", first?.number ?: "")
        json.put("lockEditing", config.lockEditing)
        json.put("hideOtherApps", config.hideOtherApps)
        json.put("sosEnabled", config.sosEnabled)
        return json
    }

    private fun JSONArray?.toStringList(limit: Int = MAX_LIST_ITEMS): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                if (size >= limit) break
                val value = optString(index)
                if (value.isNotBlank()) add(value.take(MAX_VALUE_CHARS))
            }
        }
    }
}
