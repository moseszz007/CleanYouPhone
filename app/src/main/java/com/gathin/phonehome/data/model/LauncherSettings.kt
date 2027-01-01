package com.gathin.phonehome.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class LauncherSettings(
    val favoritePackages: Set<String> = emptySet(),
    val favoriteOrder: List<String> = emptyList(),
    val homeMode: HomeMode = HomeMode.DRAWER,
    val homePages: Int = 1,
    val showPageIndicator: Boolean = true,
    /** Privacy: show the Recent / Frequently used rows above the alphabet in the app drawer. */
    val showRecentInDrawer: Boolean = true,
    val showFrequentInDrawer: Boolean = true,
    val screenOrder: List<String> = emptyList(),
    val effectsEnabled: Boolean = true,
    val lightMode: Boolean = false,
    val iconSize: Int = 100,
    val iconShape: String = IconShapeOption.ROUNDED.key,
    val labelSize: Int = 100,
    val notificationDots: Boolean = true,
    val swipeUpAction: String = GestureActions.DRAWER,
    val swipeDownAction: String = GestureActions.NOTIFICATIONS,
    val doubleTapLock: Boolean = false,
    val lockDesktop: Boolean = false,
    val ensureDefaultHome: Boolean = true,
    val dockSlots: Int = DockRules.MAX_APPS,
    val homeWidgets: List<String> = listOf(HomeWidgets.CLOCK_WEATHER),
    val gridColumns: Int = 0,
    val favoriteRows: Int = 2,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dockPackages: List<String> = emptyList(),
    val dockConfigured: Boolean = false,
    val favoritesInitialized: Boolean = false,
    val seasonalBackdrop: Boolean = false,
    val seasonChoice: String = "auto",
    val glassEffect: Boolean = true,
    val shadeGlass: Boolean = false,
    val dynamicColor: Boolean = true,
    /** Android 13+ themed icons: monochrome app icons tinted with the theme colour. */
    val themedIcons: Boolean = false,
    val drawerBlur: Int = DrawerBlur.DEFAULT,
    val weatherEnabled: Boolean = true,
    val weatherCity: String = "Пенза",
    val weatherCities: List<String> = listOf("Пенза"),
    val quickNote: String = "",
    val hideLabels: Boolean = false,
    val twoLineLabels: Boolean = false,
    val autoLabelColor: Boolean = true,
    val customLabels: Map<String, String> = emptyMap(),
    val hiddenPackages: Set<String> = emptySet(),
    val lockedPackages: Set<String> = emptySet(),
    val appLockPinHash: String = "",
    val folders: List<FolderData> = emptyList(),
    /** packageName -> folder kind key for the auto-sort, or "none" to keep the app loose. */
    val autoFolderOverrides: Map<String, String> = emptyMap(),
    val appWidgets: List<HomeAppWidget> = emptyList(),
    val wallpaperPath: String? = null,
    val wallpaperCategory: String = "nature",
    val onboardingDone: Boolean = false,
    val senior: SeniorModeConfig = SeniorModeConfig()
)

object HomeWidgets {
    const val CLOCK_WEATHER = "clock_weather"
    const val CLOCK_TILE = "clock_tile"
    const val CLOCK_DIGITAL = "clock_digital"
    const val WEATHER_TILE = "weather_tile"
    const val WEATHER_FORECAST = "weather_forecast"
    val ALL = listOf(CLOCK_WEATHER, CLOCK_TILE, CLOCK_DIGITAL, WEATHER_TILE, WEATHER_FORECAST)
}
