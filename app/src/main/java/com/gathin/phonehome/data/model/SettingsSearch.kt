package com.gathin.phonehome.data.model

import android.provider.Settings
import com.gathin.phonehome.R
import java.util.Locale

/** Built-in "system settings" search results for the app drawer. */
data class SystemSettingsShortcut(
    val id: String,
    val action: String,
    val titleRes: Int,
    val keywords: List<String>
)

object SettingsSearch {

    val ALL: List<SystemSettingsShortcut> = listOf(
        SystemSettingsShortcut(
            "wifi", Settings.ACTION_WIFI_SETTINGS, R.string.settings_search_wifi,
            listOf("wifi", "wi-fi", "вайфай", "интернет", "сеть", "network")
        ),
        SystemSettingsShortcut(
            "bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, R.string.settings_search_bluetooth,
            listOf("bluetooth", "блютуз", "блютус", "гарнитура")
        ),
        SystemSettingsShortcut(
            "battery", Settings.ACTION_BATTERY_SAVER_SETTINGS, R.string.settings_search_battery,
            listOf("battery", "батарея", "зарядка", "энергосбережение", "аккумулятор")
        ),
        SystemSettingsShortcut(
            "sound", Settings.ACTION_SOUND_SETTINGS, R.string.settings_search_sound,
            listOf("sound", "звук", "громкость", "мелодия", "рингтон")
        ),
        SystemSettingsShortcut(
            "display", Settings.ACTION_DISPLAY_SETTINGS, R.string.settings_search_display,
            listOf("display", "экран", "яркость", "шрифт", "темная тема")
        ),
        SystemSettingsShortcut(
            "apps", Settings.ACTION_APPLICATION_SETTINGS, R.string.settings_search_apps,
            listOf("applications", "apps", "приложения", "приложение")
        ),
        SystemSettingsShortcut(
            "location", Settings.ACTION_LOCATION_SOURCE_SETTINGS, R.string.settings_search_location,
            listOf("location", "геолокация", "местоположение", "gps")
        ),
        SystemSettingsShortcut(
            "airplane", Settings.ACTION_AIRPLANE_MODE_SETTINGS, R.string.settings_search_airplane,
            listOf("airplane", "самолет", "полет", "авиарежим")
        ),
        SystemSettingsShortcut(
            "security", Settings.ACTION_SECURITY_SETTINGS, R.string.settings_search_security,
            listOf("security", "безопасность", "блокировка", "пароль")
        ),
        SystemSettingsShortcut(
            "storage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, R.string.settings_search_storage,
            listOf("storage", "память", "хранилище", "накопитель")
        ),
        SystemSettingsShortcut(
            "accessibility", Settings.ACTION_ACCESSIBILITY_SETTINGS, R.string.settings_search_accessibility,
            listOf("accessibility", "доступность", "специальные возможности")
        ),
        SystemSettingsShortcut(
            "home", Settings.ACTION_HOME_SETTINGS, R.string.settings_search_home,
            listOf("home", "лаунчер", "домашний экран", "главный экран")
        ),
        SystemSettingsShortcut(
            "date", Settings.ACTION_DATE_SETTINGS, R.string.settings_search_date,
            listOf("date", "дата", "время", "часы")
        ),
        SystemSettingsShortcut(
            "about", Settings.ACTION_DEVICE_INFO_SETTINGS, R.string.settings_search_about,
            listOf("about", "о телефоне", "устройство", "версия")
        ),
        SystemSettingsShortcut(
            "notifications", Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, R.string.settings_search_notifications,
            listOf("notification access", "доступ к уведомлениям", "уведомления")
        ),
        SystemSettingsShortcut(
            "nfc", Settings.ACTION_NFC_SETTINGS, R.string.settings_search_nfc,
            listOf("nfc")
        )
    )

    fun match(query: String, limit: Int = 3): List<SystemSettingsShortcut> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.length < 2) return emptyList()
        val direct = ALL.filter { shortcut -> shortcut.keywords.any { it.contains(q) } }
        val sorted = direct.sortedBy { shortcut ->
            if (shortcut.keywords.any { it.startsWith(q) || it == q }) 0 else 1
        }
        return sorted.take(limit)
    }
}
