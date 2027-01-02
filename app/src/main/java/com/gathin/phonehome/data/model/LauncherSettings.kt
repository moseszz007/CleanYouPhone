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
    /** Two-finger swipe on home: down = notifications, up = app drawer. */
    val twoFingerGestures: Boolean = false,
    /** Add freshly installed apps to the home screen (undoable from the snackbar). */
    val addNewAppsToHome: Boolean = false,
    /** Remove home-screen gaps left by a removed app (same as the Arrange action). */
    val autoCompactAfterRemoval: Boolean = false,
    /** Rotate the wallpaper from the Random category every 6 hours. */
    val randomWallpaper: Boolean = false,
    val lockDesktop: Boolean = false,
    val ensureDefaultHome: Boolean = true,
    val dockSlots: Int = DockRules.MAX_APPS,
    val homeWidgets: List<String> = listOf(HomeWidgets.CLOCK_WEATHER),
    val gridColumns: Int = 0,
    /** Max rows per home page; 0 = as many as fit the screen. */
    val gridRows: Int = 0,
    val favoriteRows: Int = 2,
    /** Icon columns inside an opened folder; 0 = 3 on phones, 4 on wide windows. */
    val folderColumns: Int = 0,
    /** Home page transition: none (instant), fade or zoom. */
    val pageEffect: String = "none",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dockPackages: List<String> = emptyList(),
    val dockConfigured: Boolean = false,
    val favoritesInitialized: Boolean = false,
    val seasonalBackdrop: Boolean = false,
    val seasonChoice: String = "auto",
    val glassEffect: Boolean = true,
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
    /** Label colour: auto (contrast with the wallpaper), white or black. */
    val labelColorMode: String = "auto",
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

/** Label colour policy for home labels: automatic contrast, always white or always dark. */
object LabelColorModes {
    const val AUTO = "auto"
    const val WHITE = "white"
    const val BLACK = "black"
    val ALL = listOf(AUTO, WHITE, BLACK)

    fun normalize(value: String?): String = if (value in ALL) value!! else AUTO
}

/** Home page transition vocabulary. */
object PageEffects {
    const val NONE = "none"
    const val FADE = "fade"
    const val ZOOM = "zoom"
    val ALL = listOf(NONE, FADE, ZOOM)

    fun normalize(value: String?): String = if (value in ALL) value!! else NONE
}
