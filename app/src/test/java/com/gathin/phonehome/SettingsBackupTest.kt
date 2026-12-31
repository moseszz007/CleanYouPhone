package com.gathin.phonehome

import com.gathin.phonehome.data.BackupPayload
import com.gathin.phonehome.data.SettingsBackup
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {

    @Test
    fun roundTrip() {
        val senior = SeniorModeConfig(
            enabled = true,
            size = SeniorSize.MAXIMUM,
            scheme = SeniorScheme.DARK,
            packages = listOf("com.x"),
            contacts = listOf(
                SeniorContact(name = "Мама", number = "+79001234567"),
                SeniorContact(name = null, number = "112")
            ),
            lockEditing = true,
            hideOtherApps = true,
            settingsPinHash = "pin-hash-senior"
        )
        val folders = listOf(FolderData("id1", "Папка", listOf("com.a", "com.b")))
        val settings = LauncherSettings(
            favoritePackages = setOf("com.a", "com.b"),
            favoriteOrder = listOf("com.b", "com.a"),
            homeMode = HomeMode.ALL_APPS,
            homePages = 3,
            showPageIndicator = false,
            screenOrder = listOf("com.a", "folder:id1", "com.c"),
            effectsEnabled = false,
            lightMode = true,
            iconSize = 110,
            iconShape = "circle",
            labelSize = 95,
            notificationDots = false,
            swipeUpAction = GestureActions.SEARCH,
            swipeDownAction = GestureActions.NONE,
            doubleTapLock = true,
            lockDesktop = true,
            shadeGlass = true,
            ensureDefaultHome = false,
            dockSlots = 5,
            homeWidgets = listOf("clock_tile", "weather_tile"),
            dockPackages = listOf("com.dock"),
            dockConfigured = true,
            gridColumns = 5,
            favoriteRows = 3,
            themeMode = ThemeMode.AMOLED,
            seasonalBackdrop = true,
            seasonChoice = "winter",
            glassEffect = false,
            drawerBlur = 30,
            weatherEnabled = false,
            weatherCity = "Пенза",
            weatherCities = listOf("Пенза", "Москва"),
            quickNote = "Заметка",
            hideLabels = true,
            hiddenPackages = setOf("com.hidden"),
            lockedPackages = setOf("com.locked"),
            appLockPinHash = "pin-hash",
            folders = folders,
            wallpaperPath = "/data/f.jpg",
            wallpaperCategory = "nature",
            senior = senior
        )

        val json = SettingsBackup.toJson(settings)
        val parsed = SettingsBackup.fromJson(json)
        assertNotNull(parsed)
        val payload = requireNotNull(parsed)

        val expected = BackupPayload(
            favoritePackages = setOf("com.a", "com.b"),
            favoriteOrder = listOf("com.b", "com.a"),
            homeMode = HomeMode.ALL_APPS,
            homePages = 3,
            showPageIndicator = false,
            screenOrder = listOf("com.a", "folder:id1", "com.c"),
            effectsEnabled = false,
            lightMode = true,
            iconSize = 110,
            iconShape = "circle",
            labelSize = 95,
            notificationDots = false,
            swipeUpAction = GestureActions.SEARCH,
            swipeDownAction = GestureActions.NONE,
            doubleTapLock = true,
            lockDesktop = true,
            shadeGlass = true,
            ensureDefaultHome = false,
            dockSlots = 5,
            homeWidgets = listOf("clock_tile", "weather_tile"),
            dockPackages = listOf("com.dock"),
            dockConfigured = true,
            gridColumns = 5,
            favoriteRows = 3,
            themeMode = ThemeMode.AMOLED,
            seasonalBackdrop = true,
            seasonChoice = "winter",
            glassEffect = false,
            drawerBlur = 30,
            weatherEnabled = false,
            weatherCity = "Пенза",
            weatherCities = listOf("Пенза", "Москва"),
            quickNote = "Заметка",
            hideLabels = true,
            hiddenPackages = setOf("com.hidden"),
            lockedPackages = setOf("com.locked"),
            appLockPinHash = null,
            folders = folders,
            wallpaperPath = "/data/f.jpg",
            wallpaperPathPresent = true,
            wallpaperCategory = "nature",
            senior = senior.copy(settingsPinHash = "")
        )
        assertEquals(expected, payload)
        assertEquals(folders, payload.folders)
        assertEquals(senior.copy(settingsPinHash = ""), payload.senior)
        assertTrue(payload.wallpaperPathPresent)
    }

    @Test
    fun emptyConfiguredDockRoundTrip() {
        val settings = LauncherSettings(dockPackages = emptyList(), dockConfigured = true)
        val payload = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(settings)))
        assertEquals(emptyList<String>(), payload.dockPackages)
        assertEquals(true, payload.dockConfigured)
    }

    @Test
    fun themedIconsRoundTrip() {
        val settings = LauncherSettings(themedIcons = true)
        val payload = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(settings)))
        assertEquals(true, payload.themedIcons)
        val off = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(LauncherSettings())))
        assertNull(off.themedIcons)
    }

    @Test
    fun drawerHistoryTogglesRoundTrip() {
        val off = LauncherSettings(showRecentInDrawer = false, showFrequentInDrawer = false)
        val payload = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(off)))
        assertEquals(false, payload.showRecentInDrawer)
        assertEquals(false, payload.showFrequentInDrawer)
        val defaults = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(LauncherSettings())))
        assertNull(defaults.showRecentInDrawer)
        assertNull(defaults.showFrequentInDrawer)
    }

    @Test
    fun gestureActionsNormalize() {
        assertEquals(GestureActions.SEARCH, GestureActions.normalize("search", GestureActions.DRAWER))
        assertEquals(GestureActions.DRAWER, GestureActions.normalize("bad", GestureActions.DRAWER))
        assertEquals(GestureActions.NOTIFICATIONS, GestureActions.normalize(null, GestureActions.NOTIFICATIONS))
    }

    @Test
    fun v2BackupDoesNotExportPinHashes() {
        val settings = LauncherSettings(
            appLockPinHash = "pbkdf2\$120000\$aa\$bb",
            senior = SeniorModeConfig(settingsPinHash = "pbkdf2\$120000\$cc\$dd")
        )
        val json = SettingsBackup.toJson(settings)
        assertFalse(json.contains("appLockPinHash"))
        assertFalse(json.contains("settingsPinHash"))
        assertTrue(json.contains("appLockPinSet"))
        val payload = requireNotNull(SettingsBackup.fromJson(json))
        assertNull(payload.appLockPinHash)
        assertEquals("", payload.senior?.settingsPinHash)
    }

    @Test
    fun legacyBackupPinHashIsNotRestored() {
        val json = """{"version":1,"appLockPinHash":"legacy-hash","senior":{"enabled":true,"settingsPinHash":"legacy-senior"}}"""
        val payload = requireNotNull(SettingsBackup.fromJson(json))
        assertNull(payload.appLockPinHash)
        assertEquals("", payload.senior?.settingsPinHash)
    }

    @Test
    fun hugeListsAreCapped() {
        val favorites = (1..5000).joinToString(",") { "\"p.$it\"" }
        val json = """{"version":2,"favorites":[$favorites]}"""
        val payload = requireNotNull(SettingsBackup.fromJson(json))
        assertTrue((payload.favoritePackages?.size ?: 0) <= 400)
    }

    @Test
    fun legacySeniorSingleContactParsesToContacts() {
        val json = """{"version":2,"senior":{"enabled":true,"size":"LARGE","scheme":"SYSTEM","packages":[],"contactName":"Мама","contactNumber":"+7 900 123-45-67","lockEditing":false,"hideOtherApps":false}}"""
        val senior = requireNotNull(SettingsBackup.fromJson(json)?.senior)
        assertEquals(listOf(SeniorContact("Мама", "+79001234567")), senior.contacts)
        assertFalse(senior.settingsPinRequired)
    }

    @Test
    fun oldFormat() {
        val payload = requireNotNull(
            SettingsBackup.fromJson("""{"version":1,"favorites":["com.a"],"weatherCity":"Пенза"}""")
        )
        assertNull(payload.folders)
        assertNull(payload.senior)
        assertFalse(payload.wallpaperPathPresent)
        assertEquals(setOf("com.a"), payload.favoritePackages)
    }

    @Test
    fun badVersion() {
        assertNull(SettingsBackup.fromJson("""{"version":0}"""))
        assertNull(SettingsBackup.fromJson("не json"))
    }

    @Test
    fun brokenFolder() {
        val payload = requireNotNull(
            SettingsBackup.fromJson(
                """{"version":1,"folders":[{"id":"ok","name":"A","packages":["com.a"]},"мусор",{"id":"","name":"B","packages":[]},{"id":"ok","name":"dup","packages":[]}]}"""
            )
        )
        val folders = requireNotNull(payload.folders)
        assertEquals(1, folders.size)
        assertEquals("ok", folders[0].id)
        assertEquals("A", folders[0].name)
        assertEquals(listOf("com.a"), folders[0].packages)
    }

    @Test
    fun gridColumnsOutOfRange() {
        val payload = requireNotNull(SettingsBackup.fromJson("""{"version":1,"gridColumns":99}"""))
        assertNull(payload.gridColumns)
    }

    @Test
    fun twoLineLabelsBackup() {
        val on = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(LauncherSettings(twoLineLabels = true))))
        assertEquals(true, on.twoLineLabels)
        val off = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(LauncherSettings())))
        assertNull(off.twoLineLabels)
    }

    @Test
    fun customLabelsRoundTrip() {
        val labels = mapOf("com.a" to "Мой браузер", "com.b" to "Chat 2")
        val json = SettingsBackup.toJson(LauncherSettings(customLabels = labels))
        val payload = requireNotNull(SettingsBackup.fromJson(json))
        assertEquals(labels, payload.customLabels)
        val empty = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(LauncherSettings())))
        assertNull(empty.customLabels)
    }

    @Test
    fun drawerBlurBackup() {
        val strong = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(LauncherSettings(drawerBlur = 100))))
        assertEquals(100, strong.drawerBlur)
        val default = requireNotNull(SettingsBackup.fromJson(SettingsBackup.toJson(LauncherSettings())))
        assertNull(default.drawerBlur)
        val outOfRange = requireNotNull(SettingsBackup.fromJson("""{"version":1,"drawerBlur":999}"""))
        assertNull(outOfRange.drawerBlur)
    }

    @Test
    fun appWidgetsRoundTrip() {
        val widgets = listOf(
            HomeAppWidget(7, "com.a/.Widget", 4, 1),
            HomeAppWidget(8, "com.b/.Wide", 2, 2)
        )
        val json = SettingsBackup.toJson(
            LauncherSettings(
                appWidgets = widgets,
                favoriteOrder = listOf("com.x", "widget:7")
            )
        )
        val payload = requireNotNull(SettingsBackup.fromJson(json))
        assertEquals(widgets, payload.appWidgets)
        assertEquals(listOf("com.x", "widget:7"), payload.favoriteOrder)
    }
}
