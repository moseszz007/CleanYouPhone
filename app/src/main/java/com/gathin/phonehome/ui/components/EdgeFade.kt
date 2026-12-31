package com.gathin.phonehome.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Soft fades at the top and bottom edges of a scrolling surface: content dissolves into whatever is
 * behind it instead of being cut by a hard line. One offscreen layer + DstIn gradient; skipped in lite mode.
 */
fun Modifier.edgeFade(enabled: Boolean = true, top: Dp = 28.dp, bottom: Dp = 32.dp): Modifier {
    if (!enabled) return this
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val h = size.height
            if (h <= 0f) return@drawWithContent
            val topPx = top.toPx().coerceIn(0f, h / 2f)
            val bottomPx = bottom.toPx().coerceIn(0f, h / 2f)
            val stops: Array<Pair<Float, Color>> = if (topPx > 0f && bottomPx > 0f && h > topPx + bottomPx) {
                arrayOf(
                    0f to Color.Transparent,
                    topPx / h to Color.Black,
                    (h - bottomPx) / h to Color.Black,
                    1f to Color.Transparent
                )
            } else {
                arrayOf(0f to Color.Transparent, 0.5f to Color.Black, 1f to Color.Transparent)
            }
            drawRect(
                brush = Brush.verticalGradient(colorStops = stops, startY = 0f, endY = h),
                blendMode = BlendMode.DstIn
            )
        }
}
