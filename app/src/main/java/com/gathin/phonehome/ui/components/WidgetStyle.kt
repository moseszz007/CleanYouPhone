package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.WidgetGlowSoft
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/**
 * Modern glass sheen for widgets: a soft radial glow in the top-end corner plus a thin
 * light sheen from the top edge, drawn once per size (cached, static — no per-frame cost).
 * Apply after a clipped background (glass surface or gradient).
 */
@Composable
fun Modifier.widgetSheen(
    cornerRadius: Dp,
    glow: Color? = null,
    glowAlpha: Float = 0.30f,
    sheenAlpha: Float = 0.20f
): Modifier {
    val effects = LocalEffectsEnabled.current
    if (!effects || !LocalGlassEffect.current) return this
    return this.drawWithCache {
        val radius = CornerRadius(cornerRadius.toPx())
        val glowColor = glow ?: WidgetGlowSoft
        val glowBrush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = glowAlpha), glowColor.copy(alpha = 0f)),
            center = Offset(size.width * 0.88f, size.height * 0.06f),
            radius = size.maxDimension * 0.78f
        )
        val sheenBrush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = sheenAlpha), Color.Transparent),
            startY = 0f,
            endY = size.height * 0.42f
        )
        onDrawBehind {
            drawRoundRect(brush = glowBrush, cornerRadius = radius)
            drawRoundRect(brush = sheenBrush, cornerRadius = radius)
        }
    }
}
