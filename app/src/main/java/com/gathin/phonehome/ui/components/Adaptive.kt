package com.gathin.phonehome.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Current window width in dp (multi-window aware). Returns 0 before the first layout pass. */
@Composable
fun rememberWindowWidthDp(): Float {
    val info = LocalWindowInfo.current
    val density = LocalDensity.current
    return if (info.containerSize.width > 0) {
        with(density) { info.containerSize.width.toDp().value }
    } else {
        0f
    }
}

/** True when the current window is at least medium width (>= 600 dp): tablet, unfolded foldable, wide split window. */
@Composable
fun rememberWideWindow(): Boolean = rememberWindowWidthDp() >= 600f

/**
 * Horizontal padding that keeps list-like content within [maxContentDp] centered on windows
 * >= 600 dp wide; on narrower windows it is just [minPaddingDp] (same as before on phones).
 */
@Composable
fun rememberContentPadding(maxContentDp: Int = 720, minPaddingDp: Int = 20): Dp {
    val width = rememberWindowWidthDp()
    return if (width >= 600f) {
        ((width - maxContentDp) / 2f).coerceAtLeast(minPaddingDp.toFloat()).dp
    } else {
        minPaddingDp.dp
    }
}
