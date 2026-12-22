package com.gathin.phonehome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.glassSurface(
    cornerRadius: Dp = 20.dp,
    accent: Color? = null,
    showGlow: Boolean = false
): Modifier = drawWithCache {
    val radius = cornerRadius.toPx()
    val glowInset = if (showGlow && accent != null) 6.dp.toPx() else 0f
    val rect = Rect(glowInset, glowInset, (size.width - glowInset).coerceAtLeast(glowInset), (size.height - glowInset).coerceAtLeast(glowInset))
    val fill = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.07f)),
        startY = rect.top,
        endY = rect.bottom
    )
    val sheen = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
        startY = rect.top,
        endY = rect.top + rect.height * 0.45f
    )
    val rim = accent?.let { lifted(it) } ?: Color.White.copy(alpha = 0.80f)
    onDrawBehind {
        if (showGlow && accent != null) {
            repeat(3) { index ->
                val offset = glowInset * (index + 1) / 3f
                drawRoundRect(
                    color = accent.copy(alpha = 0.12f - index * 0.03f),
                    topLeft = Offset(rect.left - offset, rect.top - offset),
                    size = Size(rect.width + offset * 2, rect.height + offset * 2),
                    cornerRadius = CornerRadius(radius + offset),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        drawRoundRect(
            brush = fill,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(radius)
        )
        clipRect(rect.left, rect.top, rect.right, rect.top + rect.height * 0.45f) {
            drawRoundRect(
                brush = sheen,
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = CornerRadius(radius)
            )
        }
        drawRoundRect(
            color = rim,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(radius),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

private fun lifted(color: Color): Color = Color(
    red = color.red * 0.34f + 0.66f,
    green = color.green * 0.34f + 0.66f,
    blue = color.blue * 0.34f + 0.66f,
    alpha = 0.90f
)

@Composable
fun Modifier.iosGlassSurface(
    cornerRadius: Dp = 24.dp,
    strong: Boolean = false,
    accent: Color? = null
): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(cornerRadius)
    val fill = when {
        strong -> Color(0xEB1C1C1E)
        dark -> Color(0xB81C1C1E)
        else -> Color(0xD9FFFFFF)
    }
    val rim = if (dark || strong) Color(0x1FFFFFFF) else Color(0x1A000000)
    var base = this.clip(shape).background(fill).border(1.dp, rim, shape)
    if (accent != null) base = base.border(1.dp, accent.copy(alpha = 0.35f), shape)
    return base
}