package com.gathin.phonehome

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gathin.phonehome.data.model.IconShapeOption
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.ThemeMode
import com.gathin.phonehome.ui.LauncherRoot
import com.gathin.phonehome.ui.LauncherViewModel
import com.gathin.phonehome.ui.components.GlassBackdropState
import com.gathin.phonehome.ui.components.LocalEffectsEnabled
import com.gathin.phonehome.ui.components.LocalGlassBackdrop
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

class MainActivity : ComponentActivity() {
    private val launcherViewModel: LauncherViewModel by viewModels()
    private var firstResume = true
    private var paused = false
    private var screenTurnedOff = false
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) screenTurnedOff = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyHighRefreshRate()
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        runCatching {
            androidx.core.content.ContextCompat.registerReceiver(
                this,
                screenReceiver,
                IntentFilter(Intent.ACTION_SCREEN_OFF),
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        setContent {
            val settings by launcherViewModel.settings.collectAsStateWithLifecycle()
            val blurredWallpaper by launcherViewModel.drawerBackground.collectAsStateWithLifecycle()
            val wallpaperLuminance by launcherViewModel.wallpaperLuminance.collectAsStateWithLifecycle()
            val labelOverride = if (settings.autoLabelColor && settings.wallpaperPath != null && wallpaperLuminance != null) {
                if ((wallpaperLuminance ?: 0f) > 0.5f) Color(0xFF15171C) else Color.White
            } else {
                null
            }
            val backdrop = androidx.compose.runtime.remember { GlassBackdropState() }
            val effectsOn = settings.effectsEnabled && !settings.lightMode
            SideEffect {
                backdrop.enabled = effectsOn
                backdrop.image = if (effectsOn) blurredWallpaper else null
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
            CleanPhoneTheme(effectiveMode, seasonPalette?.accent) {
                val badges by NotificationBadges.badges.collectAsStateWithLifecycle()
                CompositionLocalProvider(
                    LocalEffectsEnabled provides (settings.effectsEnabled && !settings.lightMode),
                    LocalGlassBackdrop provides backdrop,
                    LocalIconScale provides (settings.iconSize / 100f),
                    LocalIconShape provides IconShapeOption.fromKey(settings.iconShape),
                    LocalLabelScale provides (settings.labelSize / 100f),
                    LocalTwoLineLabels provides settings.twoLineLabels,
                    LocalLabelColor provides labelOverride,
                    LocalNotificationBadges provides (if (settings.notificationDots) badges else emptyMap()),
                    LocalLockedPackages provides settings.lockedPackages
                ) {
                    LauncherRoot(launcherViewModel)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        paused = true
    }

    override fun onResume() {
        super.onResume()
        applyHighRefreshRate()
        LauncherNotificationListener.requestRebind(this)
        // Unlocking the phone (screen was off / keyguard was showing) must NOT play the
        // return-from-app zoom: it made icons "jump" on every unlock.
        val keyguard = getSystemService(KeyguardManager::class.java)
        val unlocking = screenTurnedOff || keyguard?.isKeyguardLocked == true
        screenTurnedOff = false
        if (firstResume) {
            firstResume = false
            paused = false
        } else {
            val wasPaused = paused
            paused = false
            if (!unlocking && wasPaused) {
                // Returned from another app (or from our own settings/wallpaper screens): let the
                // launcher play its smooth zoom/settle animation instead of popping in statically.
                launcherViewModel.onLauncherResumed()
            }
        }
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
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            launcherViewModel.goHome()
            // The HOME intent arrives before onResume during app->home transitions (recent apps,
            // HOME button): start the settle animation right away so it overlaps the system
            // transition instead of playing after it. ViewModel debounces the duplicate onResume.
            val keyguard = getSystemService(KeyguardManager::class.java)
            if (paused && !screenTurnedOff && keyguard?.isKeyguardLocked != true) {
                launcherViewModel.onLauncherResumed()
            }
        }
    }
}
