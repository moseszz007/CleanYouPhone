package com.gathin.phonehome.ui.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize

/**
 * Global visual-effects switch: false when the user disables effects or enables Lite mode.
 * Used to skip glass gradients, shadows, item animations, scale feedback etc.
 */
val LocalEffectsEnabled = compositionLocalOf { true }

/** Current foldable posture (flat / tabletop / book); FLAT on regular phones and tablets. */
val LocalFoldPosture = compositionLocalOf { com.gathin.phonehome.data.model.FoldPosture.FLAT }

/** Alpha of the theme scrim drawn over the home wallpaper (also used to judge label contrast). */
fun homeWallpaperScrim(luminance: Float, darkTheme: Boolean): Float =
    if (darkTheme) (0.46f + luminance * 0.42f).coerceIn(0.46f, 0.86f)
    else (0.62f + luminance * 0.30f).coerceIn(0.62f, 0.90f)

/** Luminance of what the user actually sees on the home backdrop: the wallpaper under the theme scrim. */
fun effectiveHomeLuminance(luminance: Float, darkTheme: Boolean): Float {
    val scrim = homeWallpaperScrim(luminance, darkTheme)
    return if (darkTheme) luminance * (1f - scrim) else luminance + (1f - luminance) * scrim
}

/** Themed (monochrome) app icons; true only on Android 13+ when the user turned the toggle on. */
val LocalThemedIcons = compositionLocalOf { false }

/**
 * Pre-blurred wallpaper + root size, used by glass surfaces to paint a blurred backdrop crop
 * behind each card (cheap "frosted glass" without per-frame backdrop blur).
 */
class GlassBackdropState {
    var image by mutableStateOf<ImageBitmap?>(null)
    var rootSize by mutableStateOf(IntSize.Zero)
    var enabled by mutableStateOf(true)
}

val LocalGlassBackdrop = compositionLocalOf { GlassBackdropState() }

/**
 * Fractional home page position for the wallpaper parallax (page index + drag progress, RTL-agnostic).
 * Written during gestures; read only inside graphicsLayer lambdas so swipes do not recompose the root.
 */
class HomePageParallaxState {
    var position by mutableFloatStateOf(0f)
}

val LocalHomePageParallax = compositionLocalOf { HomePageParallaxState() }

/** Icon scale multiplier (0.8..1.2), derived from the "icon size" setting. */
val LocalIconScale = compositionLocalOf { 1f }

/** Label scale multiplier (0.8..1.2), derived from the "label size" setting. */
val LocalLabelScale = compositionLocalOf { 1f }

/** Whether home screen labels may wrap to a second line. */
val LocalTwoLineLabels = compositionLocalOf { false }

/** Optional override for home screen label colour (automatic contrast over the wallpaper). */
val LocalLabelColor = compositionLocalOf<androidx.compose.ui.graphics.Color?> { null }

/** packageName -> active notification count. Empty when dots are disabled or no access. */
val LocalNotificationBadges = compositionLocalOf { emptyMap<String, Int>() }
val LocalLockedPackages = compositionLocalOf { emptySet<String>() }

/**
 * Launch reveal animation (0..1). Tiles, dock icons and the widget block compute their staggered
 * eased progress via [fraction] inside graphicsLayer lambdas, so the entrance animation costs
 * no recompositions per frame. `progress == 1f` means "no animation" (steady state).
 */
class LaunchRevealState {
    var progress by mutableFloatStateOf(1f)

    fun fraction(delay: Float, duration: Float): Float {
        val p = progress
        if (p >= 1f) return 1f
        val raw = ((p - delay) / duration.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
        val inv = 1f - raw
        return 1f - inv * inv * inv
    }
}

val LocalLaunchReveal = compositionLocalOf<LaunchRevealState?> { null }

/** Optional brighter "frosted shade" glass for folders and the dock (like TECNO notification shade). */
val LocalShadeGlass = compositionLocalOf { false }

/** Extra app actions available while dragging an icon (shown as drop targets at the top). */
data class HomeQuickActions(
    val onAppInfo: (com.gathin.phonehome.data.AppInfo) -> Unit = {},
    val onUninstall: (com.gathin.phonehome.data.AppInfo) -> Unit = {}
)

val LocalHomeQuickActions = compositionLocalOf { HomeQuickActions() }

/** Two-finger pinch-in on the home screen opens edit mode (like stock HiOS/TECNO). */
val LocalHomePinchEdit = compositionLocalOf<(() -> Unit)?> { null }

/** Global "undo last action" callback (used to show Undo inside full-screen dialogs). */
val LocalUndoAction = compositionLocalOf<(() -> Unit)?> { null }

/** Shows a hint when the user tries to drag while "Защита рабочего стола" is enabled. */
val LocalLockedDesktopHint = compositionLocalOf<(() -> Unit)?> { null }

/**
 * Edit-mode multi-select of home icons: selected package names and tap-to-toggle callback.
 * Null (default) means selection is not available; HomeGrid then ignores taps in edit mode.
 */
class EditSelectionState(
    val selected: Set<String> = emptySet(),
    val toggle: (com.gathin.phonehome.data.AppInfo) -> Unit = {}
)

val LocalEditSelection = compositionLocalOf<EditSelectionState?> { null }

/**
 * Height of the page-0 widget block (px). Page 0's grid layer is translated down by this value
 * (animated inside graphicsLayer, no layout changes) while the widget overlay fades/slides.
 */
val LocalHomeWidgetShiftPx = compositionLocalOf { androidx.compose.runtime.mutableFloatStateOf(0f) }
