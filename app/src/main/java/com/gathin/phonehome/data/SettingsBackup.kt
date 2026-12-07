package com.gathin.phonehome.data

import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

object SettingsBackup {
    fun toJson(settings: LauncherSettings): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("favorites", JSONArray(settings.favoritePackages.toList()))
        root.put("favoriteOrder", JSONArray(settings.favoriteOrder))
        root.put("dock", JSONArray(settings.dockPackages))
        root.put("gridColumns", settings.gridColumns)
        root.put("favoriteRows", settings.favoriteRows)
        root.put("themeMode", settings.themeMode.name)
        root.put("seasonalBackdrop", settings.seasonalBackdrop)
        root.put("seasonChoice", settings.seasonChoice)
        root.put("glassEffect", settings.glassEffect)
        root.put("weatherEnabled", settings.weatherEnabled)
        root.put("weatherCity", settings.weatherCity)
        root.put("hideLabels", settings.hideLabels)
        root.put("hidden", JSONArray(settings.hiddenPackages.toList()))
        root.put("wallpaperCategory", settings.wallpaperCategory)
        return root.toString(2)
    }

    fun fromJson(text: String): LauncherSettings? = runCatching {
        val root = JSONObject(text)
        if (root.optInt("version", 0) < 1) return@runCatching null
        LauncherSettings(
            favoritePackages = root.optJSONArray("favorites").toStringList().toSet(),
            favoriteOrder = root.optJSONArray("favoriteOrder").toStringList(),
            dockPackages = root.optJSONArray("dock").toStringList(),
            gridColumns = root.optInt("gridColumns", 0),
            favoriteRows = root.optInt("favoriteRows", 2),
            themeMode = runCatching {
                ThemeMode.valueOf(root.optString("themeMode", ThemeMode.DARK.name))
            }.getOrDefault(ThemeMode.DARK),
            seasonalBackdrop = root.optBoolean("seasonalBackdrop", false),
            seasonChoice = root.optString("seasonChoice", "auto"),
            glassEffect = root.optBoolean("glassEffect", true),
            weatherEnabled = root.optBoolean("weatherEnabled", true),
            weatherCity = root.optString("weatherCity", "Пенза"),
            hideLabels = root.optBoolean("hideLabels", false),
            hiddenPackages = root.optJSONArray("hidden").toStringList().toSet(),
            wallpaperCategory = root.optString("wallpaperCategory", "nature")
        )
    }.getOrNull()

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                val value = optString(index)
                if (value.isNotBlank()) add(value)
            }
        }
    }
}
