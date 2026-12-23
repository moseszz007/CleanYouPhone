package com.gathin.phonehome.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class LauncherSettings(
    val favoritePackages: Set<String> = emptySet(),
    val favoriteOrder: List<String> = emptyList(),
    val homeMode: HomeMode = HomeMode.DRAWER,
    val homePages: Int = 1,
    val screenOrder: List<String> = emptyList(),
    val effectsEnabled: Boolean = true,
    val lightMode: Boolean = false,
    val gridColumns: Int = 0,
    val favoriteRows: Int = 2,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dockPackages: List<String> = emptyList(),
    val favoritesInitialized: Boolean = false,
    val seasonalBackdrop: Boolean = false,
    val seasonChoice: String = "auto",
    val glassEffect: Boolean = true,
    val weatherEnabled: Boolean = true,
    val weatherCity: String = "Пенза",
    val hideLabels: Boolean = false,
    val hiddenPackages: Set<String> = emptySet(),
    val folders: List<FolderData> = emptyList(),
    val wallpaperPath: String? = null,
    val wallpaperCategory: String = "nature",
    val senior: SeniorModeConfig = SeniorModeConfig()
)
