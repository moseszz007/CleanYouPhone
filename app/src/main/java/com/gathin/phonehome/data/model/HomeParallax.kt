package com.gathin.phonehome.data.model

/**
 * Pure math for the wallpaper parallax on home page swipes.
 * position = fractional page index (page + drag progress, RTL-agnostic: increases towards the next page).
 */
object HomeParallax {
    /** Wallpaper travel per full page swipe as a fraction of the screen width. */
    const val FACTOR = 0.05f

    /** The zoom margin covers ±FACTOR of the width; keep a safety gap so edges never show black. */
    const val MAX_POSITION = 0.9f

    /** Wallpaper zoom, so the shifted image never reveals blank edges. */
    fun scale(factor: Float = FACTOR): Float = 1f + 2f * factor

    /** Fractional page position from the current page index and raw horizontal drag in px. */
    fun fraction(page: Int, dragPx: Float, widthPx: Float, rtl: Boolean): Float {
        if (widthPx <= 0f) return page.toFloat()
        val sign = if (rtl) -1f else 1f
        return page + (-dragPx) / (widthPx * sign)
    }

    /**
     * Horizontal wallpaper translation in px for a fractional page position.
     * The position is clamped to ±[MAX_POSITION]: the zoom margin is ±FACTOR * width, so the
     * wallpaper never moves past its own edge (no black background on far pages or long drags).
     */
    fun translationX(position: Float, widthPx: Float, rtl: Boolean, factor: Float = FACTOR): Float {
        if (widthPx <= 0f) return 0f
        val sign = if (rtl) -1f else 1f
        val clamped = position.coerceIn(-MAX_POSITION, MAX_POSITION)
        return -clamped * widthPx * factor * sign
    }
}

object DrawerBlur {
    const val MIN = 20
    const val DEFAULT = 50
    const val MAX = 100

    fun normalize(value: Int): Int = value.coerceIn(MIN, MAX)

    /** Box-blur radius (source px) for the drawer wallpaper, 50 -> 10 (previous fixed value), 100 -> 20. */
    fun radius(strength: Int): Int = ((normalize(strength) * 20) / MAX).coerceAtLeast(1)
}
