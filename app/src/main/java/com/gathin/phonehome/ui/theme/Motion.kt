package com.gathin.phonehome.ui.theme

/**
 * One motion vocabulary for the launcher (emil: duration by distance/consequence, strong ease-out).
 * Press feedback 100-160 ms, routine state change 150-250 ms, overlay/view transition 200-260 ms.
 */
object Motion {
    const val PressMs = 110
    const val FastMs = 180
    const val BaseMs = 200
    const val OverlayMs = 220

    /** Enter scale start: never scale(0), a deflated glass still has a shape. */
    const val EnterScale = 0.96f
    const val PressScale = 0.94f
}
