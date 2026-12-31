package com.gathin.phonehome.ui.components

import android.os.Build
import android.view.View
import android.view.ViewParent
import android.view.Window
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun Modifier.glassSurface(
    cornerRadius: Dp = 20.dp,
    accent: Color? = null,
    showGlow: Boolean = false
): Modifier {
    val effects = LocalEffectsEnabled.current
    if (!effects) {
        val shape = RoundedCornerShape(cornerRadius)
        return this
            .clip(shape)
            .drawWithCache {
                val radius = cornerRadius.toPx()
                onDrawBehind {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.12f),
                        cornerRadius = CornerRadius(radius)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.28f),
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
    }
    return this.drawWithCache {
        val radius = cornerRadius.toPx()
        val glowInset = if (showGlow && accent != null) 6.dp.toPx() else 0f
        val rect = Rect(
            glowInset,
            glowInset,
            (size.width - glowInset).coerceAtLeast(glowInset),
            (size.height - glowInset).coerceAtLeast(glowInset)
        )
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
}

private fun lifted(color: Color): Color = Color(
    red = color.red * 0.34f + 0.66f,
    green = color.green * 0.34f + 0.66f,
    blue = color.blue * 0.34f + 0.66f,
    alpha = 0.90f
)

/**
 * Liquid-glass rim (variant S, no shader, no extra layer): one 1.2 dp stroke lit from the top-left
 * with a soft echo at the bottom-right, drawn inside the existing drawWithCache pass.
 */
internal fun DrawScope.drawLiquidRim(radiusPx: Float, darkGlass: Boolean, strokeWidthPx: Float) {
    if (size.width <= strokeWidthPx || size.height <= strokeWidthPx) return
    val inset = strokeWidthPx / 2f
    val top = if (darkGlass) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.90f)
    val mid = if (darkGlass) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.35f)
    val echo = if (darkGlass) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
    val brush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to top,
            0.28f to mid,
            0.55f to Color.Transparent,
            0.78f to Color.Transparent,
            1.00f to echo
        ),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    drawRoundRect(
        brush = brush,
        topLeft = Offset(inset, inset),
        size = Size((size.width - strokeWidthPx).coerceAtLeast(0f), (size.height - strokeWidthPx).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((radiusPx - inset).coerceAtLeast(0f)),
        style = Stroke(width = strokeWidthPx)
    )
}

@Composable
fun Modifier.iosGlassSurface(
    cornerRadius: Dp = 24.dp,
    strong: Boolean = false,
    accent: Color? = null,
    backdropEnabled: Boolean = true
): Modifier {
    val effects = LocalEffectsEnabled.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val backdrop = LocalGlassBackdrop.current
    val shape = RoundedCornerShape(cornerRadius)
    val bounds = remember { mutableStateOf(Rect.Zero) }
    val trackBounds = backdropEnabled && effects
    val darkGlass = dark || strong
    val shadowModifier = if (effects && strong) {
        Modifier.shadow(
            elevation = 2.dp,
            shape = shape,
            clip = false
        )
    } else {
        Modifier
    }
    val boundsModifier = if (trackBounds) {
        Modifier.onGloballyPositioned { bounds.value = it.boundsInRoot() }
    } else {
        Modifier
    }
    return this
        .then(shadowModifier)
        .then(boundsModifier)
        .clip(shape)
        .drawWithCache {
            val radius = cornerRadius.toPx()
            val image = backdrop.image
            val rootSize = backdrop.rootSize
            val backdropImage = image.takeIf {
                trackBounds &&
                    backdrop.enabled &&
                    rootSize.width > 0 &&
                    rootSize.height > 0
            }
            val card = if (backdropImage != null) bounds.value else Rect.Zero
            val crop = if (backdropImage != null && card.width > 0f && card.height > 0f) {
                computeBackdropCrop(backdropImage, rootSize, card)
            } else {
                null
            }
            val useBackdrop = crop != null
            val baseTop: Color
            val baseBottom: Color
            if (useBackdrop) {
                when {
                    strong -> {
                        baseTop = Color(0xE02A2D36)
                        baseBottom = Color(0xDC292C34)
                    }
                    darkGlass -> {
                        baseTop = Color(0xA8343742)
                        baseBottom = Color(0xA2343640)
                    }
                    else -> {
                        baseTop = Color(0xCCFFFFFF)
                        baseBottom = Color(0xC8FFFFFF)
                    }
                }
            } else {
                when {
                    strong -> {
                        baseTop = Color(0xF0373B48)
                        baseBottom = Color(0xEA363A46)
                    }
                    darkGlass -> {
                        baseTop = Color(0xCF3B3F4A)
                        baseBottom = Color(0xC9363A45)
                    }
                    else -> {
                        baseTop = Color(0xE6F7F8FB)
                        baseBottom = Color(0xE3F4F6FA)
                    }
                }
            }
            val fillBrush = if (effects) {
                Brush.verticalGradient(
                    colors = listOf(baseTop, baseBottom),
                    startY = 0f,
                    endY = size.height
                )
            } else {
                null
            }
            val borderColor = if (darkGlass) {
                Color.White.copy(alpha = 0.16f)
            } else {
                Color(0x1A000000)
            }
            onDrawBehind {
                if (crop != null && backdropImage != null) {
                    drawImage(
                        image = backdropImage,
                        srcOffset = IntOffset(crop.left, crop.top),
                        srcSize = IntSize(crop.width, crop.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                        filterQuality = FilterQuality.Low
                    )
                }
                if (fillBrush != null) {
                    drawRoundRect(brush = fillBrush, cornerRadius = CornerRadius(radius))
                    drawRoundRect(
                        color = borderColor,
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    if (accent != null) {
                        drawRoundRect(
                            color = accent.copy(alpha = 0.30f),
                            cornerRadius = CornerRadius(radius),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                } else {
                    drawRoundRect(color = baseTop, cornerRadius = CornerRadius(radius))
                    drawRoundRect(
                        color = borderColor,
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    if (accent != null) {
                        drawRoundRect(
                            color = accent.copy(alpha = 0.35f),
                            cornerRadius = CornerRadius(radius),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
                if (effects) {
                    // Liquid top sheen: soft light across the upper part, then the lit rim.
                    val sheenBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (darkGlass) 0.16f else 0.32f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.38f
                    )
                    clipRect(0f, 0f, size.width, size.height * 0.38f) {
                        drawRoundRect(brush = sheenBrush, cornerRadius = CornerRadius(radius))
                    }
                    drawLiquidRim(radiusPx = radius, darkGlass = darkGlass, strokeWidthPx = 1.2.dp.toPx())
                }
            }
        }
}

@Composable
fun Modifier.shadeGlassSurface(
    cornerRadius: Dp = 24.dp,
    accent: Color? = null
): Modifier {
    val backdrop = LocalGlassBackdrop.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(cornerRadius)
    val bounds = remember { mutableStateOf(Rect.Zero) }
    return this
        .onGloballyPositioned { bounds.value = it.boundsInRoot() }
        .clip(shape)
        .drawWithCache {
            val radius = cornerRadius.toPx()
            val image = backdrop.image
            val rootSize = backdrop.rootSize
            val crop = if (backdrop.enabled && image != null && rootSize.width > 0 && rootSize.height > 0) {
                computeBackdropCrop(image, rootSize, bounds.value)
            } else {
                null
            }
            // TECNO-style smoky glass: on dark themes the glass darkens the blurred wallpaper
            // (deep charcoal tint + soft top highlight) instead of washing it out with white.
            val fill = if (dark) {
                Brush.verticalGradient(
                    colors = listOf(Color(0x99141820), Color(0x7710141C)),
                    startY = 0f,
                    endY = size.height
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(Color(0xB8FFFFFF), Color(0x8CFFFFFF)),
                    startY = 0f,
                    endY = size.height
                )
            }
            val sheen = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (dark) 0.12f else 0.40f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.42f
            )
            val rim = if (dark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.08f)
            onDrawBehind {
                if (crop != null && image != null) {
                    drawImage(
                        image = image,
                        srcOffset = IntOffset(crop.left, crop.top),
                        srcSize = IntSize(crop.width, crop.height),
                        dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                        filterQuality = FilterQuality.Low
                    )
                }
                drawRoundRect(brush = fill, cornerRadius = CornerRadius(radius))
                clipRect(0f, 0f, size.width, size.height * 0.42f) {
                    drawRoundRect(brush = sheen, cornerRadius = CornerRadius(radius))
                }
                drawRoundRect(
                    color = rim,
                    cornerRadius = CornerRadius(radius),
                    style = Stroke(width = 1.0.dp.toPx())
                )
                drawLiquidRim(radiusPx = radius, darkGlass = dark, strokeWidthPx = 1.3.dp.toPx())
                if (accent != null) {
                    drawRoundRect(
                        color = accent.copy(alpha = if (dark) 0.30f else 0.35f),
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }
}

internal fun computeBackdropCrop(
    image: ImageBitmap,
    rootSize: IntSize,
    card: Rect
): IntRect? {
    if (image.width <= 0 || image.height <= 0) return null
    if (rootSize.width <= 0 || rootSize.height <= 0) return null
    if (card.width <= 0f || card.height <= 0f) return null
    val sw = rootSize.width.toFloat()
    val sh = rootSize.height.toFloat()
    val iw = image.width.toFloat()
    val ih = image.height.toFloat()
    val scale = maxOf(sw / iw, sh / ih)
    val drawnW = iw * scale
    val drawnH = ih * scale
    val offX = (sw - drawnW) / 2f
    val offY = (sh - drawnH) / 2f
    val left = floor((card.left - offX) / scale).toInt()
    val top = floor((card.top - offY) / scale).toInt()
    val right = ceil((card.right - offX) / scale).toInt()
    val bottom = ceil((card.bottom - offY) / scale).toInt()
    val l = left.coerceIn(0, image.width - 1)
    val t = top.coerceIn(0, image.height - 1)
    val r = right.coerceIn(l + 1, image.width)
    val b = bottom.coerceIn(t + 1, image.height)
    if (r <= l || b <= t) return null
    return IntRect(l, t, r, b)
}

/**
 * Applies system background blur (Android 12+) to a Compose Dialog window.
 * Cheap: the blur is done by the compositor, nothing per-frame in the app process.
 */
@Composable
fun Modifier.dialogBlur(radius: Dp = 38.dp): Modifier {
    val effects = LocalEffectsEnabled.current
    val view = LocalView.current
    val density = LocalDensity.current
    if (!effects) return this
    DisposableEffect(view) {
        val window = findDialogWindow(view)
        if (window != null && Build.VERSION.SDK_INT >= 31) {
            val px = with(density) { radius.roundToPx() }
            runCatching { window.setBackgroundBlurRadius(px) }
        }
        onDispose {
            if (window != null && Build.VERSION.SDK_INT >= 31) {
                runCatching { window.setBackgroundBlurRadius(0) }
            }
        }
    }
    return this
}

private fun findDialogWindow(view: View): Window? {
    var parent: ViewParent? = view.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) return parent.window
        parent = (parent as? View)?.parent
    }
    return null
}
