package com.gathin.phonehome

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gathin.phonehome.data.model.IconShapeOption
import com.gathin.phonehome.data.model.LabelColorModes
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.ThemeMode
import com.gathin.phonehome.ui.LauncherRoot
import com.gathin.phonehome.ui.LauncherViewModel
import com.gathin.phonehome.ui.components.GlassBackdropState
import com.gathin.phonehome.ui.components.LocalEffectsEnabled
import com.gathin.phonehome.ui.components.LocalGlassBackdrop
import com.gathin.phonehome.ui.components.LocalThemedIcons
import com.gathin.phonehome.ui.components.effectiveHomeLuminance
import com.gathin.phonehome.ui.components.LocalIconScale
import com.gathin.phonehome.ui.components.LocalIconShape
import com.gathin.phonehome.ui.components.LocalLabelColor
import com.gathin.phonehome.ui.components.LocalLabelScale
import com.gathin.phonehome.ui.components.LocalLockedPackages
import com.gathin.phonehome.ui.components.LocalTwoLineLabels
import com.gathin.phonehome.ui.components.LocalNotificationBadges
import com.gathin.phonehome.notifications.LauncherNotificationListener
import com.gathin.phonehome.notifications.NotificationBadges
import com.gathin.phonehome.ui.season.Season
import com.gathin.phonehome.ui.season.palette
import com.gathin.phonehome.ui.theme.CleanPhoneTheme
import com.gathin.phonehome.ui.theme.LabelOnLight

class MainActivity : ComponentActivity() {
    private val launcherViewModel: LauncherViewModel by viewModels()
    private var firstResume = true
    private var paused = false
    private var screenTurnedOff = false
    // Set whenever the upcoming resume will be caused by screen-on/unlock; cleared on unlock or
    // when the suppressed resume happens. Handles unlocking after dwelling on the lock screen
    // for any time (the 1200ms timestamps alone missed slow unlocks).
    private var suppressNextReturn = false
    private var lastScreenOnAt = 0L
    private var lastUserPresentAt = 0L
    private var systemAnimationsOn by mutableStateOf(true)

    private fun areSystemAnimationsOn(): Boolean = runCatching {
        android.provider.Settings.Global.getFloat(
            contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }.getOrDefault(true)
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val now = SystemClock.uptimeMillis()
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenTurnedOff = true
                    suppressNextReturn = true
                }
                Intent.ACTION_SCREEN_ON -> lastScreenOnAt = now
                Intent.ACTION_USER_PRESENT -> {
                    lastUserPresentAt = now
                    suppressNextReturn = false
                    launcherViewModel.onScreenUnlocked()
                }
            }
        }
    }

    /**
     * True only when the launcher was really left for another app and the screen stayed on and
     * unlocked. Unlock paths (screen on, keyguard dismissed, coming from the lock screen) must
     * never play the return zoom animation, otherwise icons appear to jump on unlock.
     */
    private fun shouldPlayReturnAnimation(): Boolean {
        val keyguard = getSystemService(KeyguardManager::class.java)
        val power = getSystemService(PowerManager::class.java)
        val now = SystemClock.uptimeMillis()
        val skipped = suppressNextReturn ||
            screenTurnedOff ||
            keyguard?.isKeyguardLocked == true ||
            keyguard?.isDeviceLocked == true ||
            power?.isInteractive == false ||
            now - lastScreenOnAt < 1200L ||
            now - lastUserPresentAt < 1200L
        if (skipped) {
            screenTurnedOff = false
            suppressNextReturn = false
            return false
        }
        return true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyHighRefreshRate()
        systemAnimationsOn = areSystemAnimationsOn()
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        runCatching {
            androidx.core.content.ContextCompat.registerReceiver(
                this,
                screenReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_USER_PRESENT)
                },
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        setContent {
            val settings by launcherViewModel.settings.collectAsStateWithLifecycle()
            val blurredWallpaper by launcherViewModel.drawerBackground.collectAsStateWithLifecycle()
            val wallpaperLuminance by launcherViewModel.wallpaperLuminance.collectAsStateWithLifecycle()
            // Works for the mirrored system wallpaper too (wallpaperPath may be null): luminance is measured
            // on the band where home labels actually sit (22%..82% of the height).
            val backdrop = androidx.compose.runtime.remember { GlassBackdropState() }
            val effectsOn = settings.effectsEnabled && !settings.lightMode && !settings.senior.enabled && systemAnimationsOn
            // Cross-window blur (the compositor blur behind dialogs) can be disabled by the firmware
            // or by the system: track it so glass surfaces fall back to the flat sheet instead of
            // showing a crisp home screen through a light scrim.
            var crossWindowBlur by androidx.compose.runtime.remember { mutableStateOf(Build.VERSION.SDK_INT >= 31) }
            androidx.compose.runtime.DisposableEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 31) {
                    val wm = getSystemService(android.view.WindowManager::class.java)
                    crossWindowBlur = wm.isCrossWindowBlurEnabled()
                    val listener = java.util.function.Consumer<Boolean> { crossWindowBlur = it }
                    wm.addCrossWindowBlurEnabledListener(androidx.core.content.ContextCompat.getMainExecutor(this@MainActivity), listener)
                    onDispose { wm.removeCrossWindowBlurEnabledListener(listener) }
                } else {
                    onDispose { }
                }
            }
            SideEffect {
                backdrop.enabled = effectsOn
                backdrop.image = if (effectsOn) blurredWallpaper else null
                backdrop.windowBlur = crossWindowBlur
            }
            val senior = settings.senior
            val effectiveMode = if (senior.enabled) {
                when (senior.scheme) {
                    SeniorScheme.LIGHT -> ThemeMode.LIGHT
                    SeniorScheme.DARK -> ThemeMode.DARK
                    SeniorScheme.SYSTEM -> ThemeMode.SYSTEM
                }
            } else {
                settings.themeMode
            }
            val systemDark = isSystemInDarkTheme()
            val dark = when (effectiveMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK, ThemeMode.AMOLED -> true
            }
            // Labels must contrast with what is really on screen: the wallpaper plus the theme scrim
            // drawn by LauncherRoot. Measuring the raw wallpaper picked black labels over a bright
            // wallpaper that the dark scrim had already darkened.
            val labelOverride = when (settings.labelColorMode) {
                LabelColorModes.WHITE -> Color.White
                LabelColorModes.BLACK -> LabelOnLight
                else -> if (settings.autoLabelColor && wallpaperLuminance != null) {
                    val effective = effectiveHomeLuminance(wallpaperLuminance ?: 0.5f, dark)
                    if (effective > 0.5f) LabelOnLight else Color.White
                } else {
                    null
                }
            }
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            val seasonPalette = if (settings.seasonalBackdrop) {
                palette(Season.current(Season.fromKey(settings.seasonChoice)))
            } else {
                null
            }
            CleanPhoneTheme(effectiveMode, seasonPalette?.accent, dynamicColor = settings.dynamicColor) {
                val badges by NotificationBadges.badges.collectAsStateWithLifecycle()
                CompositionLocalProvider(
                    LocalEffectsEnabled provides (settings.effectsEnabled && !settings.lightMode && !settings.senior.enabled),
                    LocalThemedIcons provides (settings.themedIcons && Build.VERSION.SDK_INT >= 33),
                    LocalGlassBackdrop provides backdrop,
                    LocalIconScale provides (settings.iconSize / 100f),
                    LocalIconShape provides IconShapeOption.fromKey(settings.iconShape),
                    LocalLabelScale provides (settings.labelSize / 100f),
                    LocalTwoLineLabels provides settings.twoLineLabels,
                    LocalLabelColor provides labelOverride,
                    LocalNotificationBadges provides (if (settings.notificationDots) badges else emptyMap()),
                    LocalLockedPackages provides settings.lockedPackages,
                    com.gathin.phonehome.ui.components.LocalGlassEffect provides settings.glassEffect
                ) {
                    LauncherRoot(launcherViewModel)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        paused = true
        val keyguard = getSystemService(KeyguardManager::class.java)
        val power = getSystemService(PowerManager::class.java)
        // Remember pauses caused by screen off / lock screen so the next resume is not treated
        // as "return from app".
        if (power?.isInteractive == false || keyguard?.isKeyguardLocked == true) {
            screenTurnedOff = true
            suppressNextReturn = true
        }
    }

    override fun onResume() {
        super.onResume()
        // Keep resume light (it runs right before the frame shown when returning home):
        // refresh rate and animator-scale are read once on window creation, not on every resume.
        LauncherNotificationListener.requestRebind(this)
        launcherViewModel.applyImportedLayoutIfAny()
        launcherViewModel.onLauncherVisible()
        if (firstResume) {
            firstResume = false
            paused = false
            screenTurnedOff = false
            suppressNextReturn = false
        } else {
            val wasPaused = paused
            paused = false
            if (wasPaused && shouldPlayReturnAnimation()) {
                // Returned from another app (or from our own settings/wallpaper screens): let the
                // launcher play its smooth zoom/settle animation instead of popping in statically.
                launcherViewModel.onLauncherResumed()
            } else if (wasPaused) {
                // Screen-on / unlock: stock-like soft zoom-out, fade and icon cascade.
                launcherViewModel.onScreenUnlocked()
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        launcherViewModel.onTrimMemory(level)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun applyHighRefreshRate() {
        val currentDisplay = if (Build.VERSION.SDK_INT >= 30) display else windowManager.defaultDisplay
        val maxRate = currentDisplay?.supportedModes?.maxOfOrNull { it.refreshRate } ?: return
        if (maxRate <= 0f) return
        val attrs = window.attributes
        if (attrs.preferredRefreshRate != maxRate) {
            attrs.preferredRefreshRate = maxRate
            window.attributes = attrs
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            val wasPaused = paused
            if (!wasPaused) {
                // HOME while already on the desktop: stock launchers return to the first page.
                launcherViewModel.onHomeKeyPressed()
            } else {
                launcherViewModel.goHome()
            }
            // The HOME intent arrives before onResume during app->home transitions (recent apps,
            // HOME button): start the settle animation right away so it overlaps the system
            // transition instead of playing after it. ViewModel debounces the duplicate onResume.
            if (wasPaused && shouldPlayReturnAnimation()) {
                launcherViewModel.onLauncherResumed()
            }
        }
    }
}
