package com.gathin.phonehome.data.model

/** Posture of a foldable / dual-screen window (mirrors Jetpack WindowManager FoldingFeature values). */
enum class FoldPosture { FLAT, TABLETOP, BOOK }

/**
 * Pure posture rules: HALF_OPENED + horizontal hinge = tabletop (content belongs to the top half),
 * HALF_OPENED + vertical hinge = book (two panes), anything else = flat.
 */
object FoldPostureRules {
    const val STATE_FLAT = 1
    const val STATE_HALF_OPENED = 2
    const val ORIENTATION_HORIZONTAL = 1
    const val ORIENTATION_VERTICAL = 2

    fun classify(state: Int, orientation: Int): FoldPosture = when {
        state != STATE_HALF_OPENED -> FoldPosture.FLAT
        orientation == ORIENTATION_HORIZONTAL -> FoldPosture.TABLETOP
        orientation == ORIENTATION_VERTICAL -> FoldPosture.BOOK
        else -> FoldPosture.FLAT
    }

    /** Bottom inset (px) that keeps content above a horizontal hinge: window height minus the hinge top. */
    fun tabletopBottomInset(windowHeightPx: Int, hingeTopPx: Int): Int =
        if (windowHeightPx <= 0 || hingeTopPx <= 0) 0 else (windowHeightPx - hingeTopPx).coerceIn(0, windowHeightPx)
}
