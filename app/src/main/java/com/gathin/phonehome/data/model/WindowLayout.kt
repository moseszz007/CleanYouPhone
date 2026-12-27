package com.gathin.phonehome.data.model

/** Android window size classes (material3 adaptive thresholds). */
enum class WindowSizeClass { COMPACT, MEDIUM, EXPANDED }

/** Responsive layout parameters for the home screen, app drawer and auxiliary screens. */
data class HomeLayoutSpec(
    val sizeClass: WindowSizeClass,
    /** Grid columns of the home screen for the current orientation and window width. */
    val columns: Int,
    /** Width (dp) of the clock/weather/dock side panel in landscape; 0 in portrait. */
    val sidePanelWidthDp: Int,
    /** Grid columns of the app drawer. */
    val drawerColumns: Int,
    /** Columns of the wallpaper gallery. */
    val wallpaperColumns: Int,
    /** Max content width (dp) for list-like screens (settings, onboarding, senior mode); 0 = unbounded. */
    val contentMaxWidthDp: Int,
    /** Max content width (dp) for the dashboard; 0 = unbounded. */
    val dashboardMaxWidthDp: Int
)

/**
 * Pure adaptive layout math: picks grid columns, side panel width and content max widths from
 * the window size (not from a manual device mode), so phones, tablets, foldables and multi-window
 * all get a sensible layout. [smallestWidthDp] is `Configuration.smallestScreenWidthDp`,
 * [windowWidthDp] is the current window width in dp.
 */
object WindowLayout {
    const val MEDIUM_MIN_WIDTH_DP = 600
    const val EXPANDED_MIN_WIDTH_DP = 840

    fun sizeClass(widthDp: Int): WindowSizeClass = when {
        widthDp >= EXPANDED_MIN_WIDTH_DP -> WindowSizeClass.EXPANDED
        widthDp >= MEDIUM_MIN_WIDTH_DP -> WindowSizeClass.MEDIUM
        else -> WindowSizeClass.COMPACT
    }

    fun home(
        smallestWidthDp: Int,
        windowWidthDp: Float,
        landscape: Boolean,
        gridSetting: Int
    ): HomeLayoutSpec {
        val width = windowWidthDp.coerceAtLeast(240f)
        // Effective class is the smaller of the device class and the current window class
        // (a phone stays compact in landscape; a tablet in a narrow split window behaves compact).
        val deviceClass = sizeClass(smallestWidthDp)
        val windowClass = sizeClass(width.toInt())
        val effective = if (windowClass.ordinal < deviceClass.ordinal) windowClass else deviceClass
        val tablet = effective != WindowSizeClass.COMPACT
        val wideSetting = gridSetting == 5

        val sidePanel = when {
            !landscape -> 0
            tablet -> 320
            else -> 260
        }
        val columns = if (landscape) {
            val available = (width - sidePanel - 56f).coerceAtLeast(240f)
            val base = (available / 100f).toInt().coerceIn(7, 11)
            if (wideSetting) (base + 1).coerceAtMost(12) else base
        } else {
            if (!tablet) {
                if (gridSetting in 4..5) gridSetting else 4
            } else {
                val base = ((width - 40f) / 100f).toInt().coerceIn(5, 8)
                if (wideSetting) (base + 1).coerceAtMost(9) else base
            }
        }
        val drawerColumns = ((width - 40f) / 96f).toInt().coerceIn(4, 8)
        val wallpaperColumns = when {
            width >= 1000f -> 6
            landscape -> if (tablet) 5 else 4
            tablet -> 4
            else -> 2
        }
        val contentMaxWidth = if (tablet) 720 else 0
        val dashboardMaxWidth = if (tablet) 820 else 0
        return HomeLayoutSpec(
            sizeClass = effective,
            columns = columns,
            sidePanelWidthDp = sidePanel,
            drawerColumns = drawerColumns,
            wallpaperColumns = wallpaperColumns,
            contentMaxWidthDp = contentMaxWidth,
            dashboardMaxWidthDp = dashboardMaxWidth
        )
    }
}
