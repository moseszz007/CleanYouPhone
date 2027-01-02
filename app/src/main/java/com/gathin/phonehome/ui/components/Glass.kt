package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.MatteGlassBorderDark
import com.gathin.phonehome.ui.theme.MatteGlassBorderLight
import com.gathin.phonehome.ui.theme.MatteGlassDarkBottom
import com.gathin.phonehome.ui.theme.MatteGlassDarkTop
import com.gathin.phonehome.ui.theme.MatteGlassLightBottom
import com.gathin.phonehome.ui.theme.MatteGlassLightTop
import com.gathin.phonehome.ui.theme.GlassBorderDark
import com.gathin.phonehome.ui.theme.GlassFallbackLightBottom
import com.gathin.phonehome.ui.theme.GlassFallbackLightTop
import com.gathin.phonehome.ui.theme.GlassFallbackDarkBottom
import com.gathin.phonehome.ui.theme.GlassFallbackDarkTop
import com.gathin.phonehome.ui.theme.GlassFallbackStrongDarkBottom
import com.gathin.phonehome.ui.theme.GlassFallbackStrongDarkTop
import com.gathin.phonehome.ui.theme.GlassLightBottom
import com.gathin.phonehome.ui.theme.GlassLightTop
import com.gathin.phonehome.ui.theme.GlassDarkBottom
import com.gathin.phonehome.ui.theme.GlassDarkTop
import com.gathin.phonehome.ui.theme.GlassStrongDarkBottom
import com.gathin.phonehome.ui.theme.GlassStrongDarkTop
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.annotation.RequiresApi
import android.graphics.RuntimeShader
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.gathin.phonehome.data.model.HomeParallax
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
    val top = if (darkGlass) Color.White.copy(alpha = 0.54f) else Color.White.copy(alpha = 0.82f)
    val mid = if (darkGlass) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.30f)
    val echo = if (darkGlass) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f)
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
    backdropEnabled: Boolean = true,
    lens: Boolean = false
): Modifier {
    val effects = LocalEffectsEnabled.current
    // One app-wide switch: "Эффект стекла" off (or effects off: lite / senior mode) falls back to neutral matte plates.
    val glassOn = effects && LocalGlassEffect.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val backdrop = LocalGlassBackdrop.current
    // Live glass: on the home screen the wallpaper drifts with page swipes (HomeParallax); glass follows it.
    val parallax = LocalHomePageParallax.current
    val rtlLayout = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = RoundedCornerShape(cornerRadius)
    val bounds = remember { mutableStateOf(Rect.Zero) }
    val trackBounds = glassOn && backdropEnabled
    val darkGlass = dark || strong
    val shadowModifier = if (glassOn && strong) {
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
            if (!glassOn) {
                // Neutral matte glass: flat translucent tint + thin rim, no backdrop, lens, sheen or highlights.
                val baseTop = if (darkGlass) MatteGlassDarkTop else MatteGlassLightTop
                val baseBottom = if (darkGlass) MatteGlassDarkBottom else MatteGlassLightBottom
                val boost = if (strong) 0.08f else 0f
                val matteFill = Brush.verticalGradient(
                    colors = listOf(
                        baseTop.copy(alpha = (baseTop.alpha + boost).coerceAtMost(1f)),
                        baseBottom.copy(alpha = (baseBottom.alpha + boost).coerceAtMost(1f))
                    ),
                    startY = 0f,
                    endY = size.height
                )
                val matteBorder = if (darkGlass) MatteGlassBorderDark else MatteGlassBorderLight
                val matteCorner = CornerRadius(radius)
                onDrawBehind {
                    drawRoundRect(brush = matteFill, cornerRadius = matteCorner)
                    drawRoundRect(
                        color = matteBorder,
                        cornerRadius = matteCorner,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    if (accent != null) {
                        drawRoundRect(
                            color = accent.copy(alpha = 0.30f),
                            cornerRadius = matteCorner,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            } else {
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
                    computeBackdropCrop(backdropImage, rootSize, card, HomeParallax.scale(), 0f)
                } else {
                    null
                }
                val useBackdrop = crop != null
                // Variant M: AGSL lens over the blurred backdrop (API 33+), magnifies the glass near the rim.
                val lensHandle = if (lens && crop != null && backdropImage != null && Build.VERSION.SDK_INT >= 33) {
                    createLensShader(
                        backdropImage,
                        crop,
                        size.width.roundToInt().coerceAtLeast(1),
                        size.height.roundToInt().coerceAtLeast(1),
                        radius
                    )
                } else {
                    null
                }
                // Glass 2.0: specular light rim from the rounded-rect gradient (API 33+), like liquid glass.
                val specShader = if (Build.VERSION.SDK_INT >= 33) {
                    createSpecularShader(
                        size.width.roundToInt().coerceAtLeast(1),
                        size.height.roundToInt().coerceAtLeast(1),
                        radius,
                        Math.toRadians(45.0).toFloat(),
                        4.0f,
                        if (darkGlass) 0.34f else 0.30f
                    )
                } else {
                    null
                }
                val baseTop: Color
                val baseBottom: Color
                if (useBackdrop) {
                    when {
                        strong -> {
                            baseTop = GlassStrongDarkTop
                            baseBottom = GlassStrongDarkBottom
                        }
                        darkGlass -> {
                            baseTop = GlassDarkTop
                            baseBottom = GlassDarkBottom
                        }
                        else -> {
                            baseTop = GlassLightTop
                            baseBottom = GlassLightBottom
                        }
                    }
                } else {
                    when {
                        strong -> {
                            baseTop = GlassFallbackStrongDarkTop
                            baseBottom = GlassFallbackStrongDarkBottom
                        }
                        darkGlass -> {
                            baseTop = GlassFallbackDarkTop
                            baseBottom = GlassFallbackDarkBottom
                        }
                        else -> {
                            baseTop = GlassFallbackLightTop
                            baseBottom = GlassFallbackLightBottom
                        }
                    }
                }
                val fillBrush = Brush.verticalGradient(
                    colors = listOf(baseTop, baseBottom),
                    startY = 0f,
                    endY = size.height
                )
                val borderColor = if (darkGlass) {
                    Color.White.copy(alpha = 0.10f)
                } else {
                    GlassBorderDark
                }
                onDrawBehind {
                    if (lensHandle != null) {
                        // Live parallax: the wallpaper shift is a shader uniform, read in the draw phase only.
                        val liveTx = if (rootSize.width > 0) {
                            HomeParallax.translationX(parallax.position, rootSize.width.toFloat(), rtlLayout)
                        } else {
                            0f
                        }
                        if (Build.VERSION.SDK_INT >= 33) lensHandle.setParallax(liveTx)
                        val lensShader = if (Build.VERSION.SDK_INT >= 33) lensHandle.shader else null
                        drawIntoCanvas { canvas ->
                            val paint = android.graphics.Paint().apply {
                                shader = lensShader
                                isAntiAlias = true
                            }
                            canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
                        }
                    } else if (crop != null && backdropImage != null) {
                        val liveTx = if (rootSize.width > 0) {
                            HomeParallax.translationX(parallax.position, rootSize.width.toFloat(), rtlLayout)
                        } else {
                            0f
                        }
                        val liveCrop = computeBackdropCrop(
                            backdropImage,
                            rootSize,
                            bounds.value,
                            HomeParallax.scale(),
                            liveTx
                        ) ?: crop
                        drawImage(
                            image = backdropImage,
                            srcOffset = IntOffset(liveCrop.left, liveCrop.top),
                            srcSize = IntSize(liveCrop.width, liveCrop.height),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                            colorFilter = glassBackdropSaturation,
                            filterQuality = FilterQuality.Low
                        )
                    }
                    drawRoundRect(brush = fillBrush, cornerRadius = CornerRadius(radius))
                    drawRoundRect(
                        color = borderColor,
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    if (accent != null) {
                        drawRoundRect(
                            color = accent.copy(alpha = 0.16f),
                            cornerRadius = CornerRadius(radius),
                            style = Stroke(width = 1.0.dp.toPx())
                        )
                    }
                    // Liquid top sheen: soft light across the upper part, then the lit rim.
                    val sheenTop = Color.White.copy(alpha = if (darkGlass) 0.20f else 0.36f)
                    val sheenBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to sheenTop,
                            0.32f to sheenTop.copy(alpha = sheenTop.alpha * 0.42f),
                            0.62f to Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.62f
                    )
                    drawRoundRect(brush = sheenBrush, cornerRadius = CornerRadius(radius))
                    // Soft inner shade at the bottom: gentle depth instead of a hard lower edge.
                    val shadeBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.58f to Color.Transparent,
                            1.00f to Color.Black.copy(alpha = if (darkGlass) 0.10f else 0.04f)
                        ),
                        startY = 0f,
                        endY = size.height
                    )
                    drawRoundRect(brush = shadeBrush, cornerRadius = CornerRadius(radius))
                    // Film grain over the tint (like frosted glass grain), cached 96x96 noise tile.
                    glassGrainBrush?.let { grain ->
                        drawRoundRect(
                            brush = grain,
                            cornerRadius = CornerRadius(radius),
                            alpha = if (darkGlass) 0.03f else 0.022f
                        )
                    }
                    drawLiquidRim(radiusPx = radius, darkGlass = darkGlass, strokeWidthPx = 1.4.dp.toPx())
                    if (specShader != null) {
                        drawIntoCanvas { canvas ->
                            val paint = android.graphics.Paint().apply {
                                shader = specShader
                                isAntiAlias = true
                            }
                            canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
                        }
                    }
                }
            }
        }
}

/**
 * AGSL "liquid lens" (variant M): samples the blurred wallpaper crop and gently magnifies it near the
 * card rim, with a small chromatic split. Returns null if the shader cannot be created, so callers
 * fall back to the plain backdrop draw.
 */
/** RuntimeShader handle of the liquid lens; [setParallax] shifts the sampled wallpaper live. */
@RequiresApi(33)
private class LensHandle(private val runtime: RuntimeShader) {
    val shader: android.graphics.Shader get() = runtime

    @RequiresApi(33)
    fun setParallax(dxPx: Float) {
        runCatching { runtime.setFloatUniform("parallaxX", dxPx) }
    }
}

@RequiresApi(33)
private fun createLensShader(
    image: ImageBitmap,
    crop: IntRect,
    widthPx: Int,
    heightPx: Int,
    radiusPx: Float
): LensHandle? {
    return try {
        val bitmap = image.asAndroidBitmap()
        val bitmapShader = android.graphics.BitmapShader(
            bitmap,
            android.graphics.Shader.TileMode.CLAMP,
            android.graphics.Shader.TileMode.CLAMP
        )
        val sx = widthPx.toFloat() / crop.width.coerceAtLeast(1)
        val sy = heightPx.toFloat() / crop.height.coerceAtLeast(1)
        val matrix = android.graphics.Matrix()
        matrix.setScale(sx, sy)
        matrix.postTranslate(crop.left.toFloat(), crop.top.toFloat())
        bitmapShader.setLocalMatrix(matrix)
        val shader = RuntimeShader(LENS_AGSL)
        shader.setInputShader("image", bitmapShader)
        shader.setFloatUniform("cardSize", widthPx.toFloat(), heightPx.toFloat())
        shader.setFloatUniform("radius", radiusPx)
        shader.setFloatUniform("band", (minOf(widthPx, heightPx) * 0.24f).coerceAtLeast(1f))
        shader.setFloatUniform("parallaxX", 0f)
        LensHandle(shader)
    } catch (e: Throwable) {
        null
    }
}

private const val LENS_AGSL = """
uniform shader image;
uniform float2 cardSize;
uniform float radius;
uniform float band;
uniform float parallaxX;
half3 saturateBoost(half3 c) {
    half l = dot(c, half3(0.2126, 0.7152, 0.0722));
    return clamp(mix(half3(l), c, 1.40), half3(0.0), half3(1.0));
}
float2 edgeNormal(float2 p, float2 halfSize, float r) {
    float2 corner = abs(p) - (halfSize - float2(r));
    float2 dir;
    if (corner.x >= 0.0 || corner.y >= 0.0) {
        dir = normalize(max(corner, float2(0.0001)));
    } else {
        float gx = step(corner.y, corner.x);
        dir = float2(gx, 1.0 - gx);
    }
    float2 sgn = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    return sgn * dir;
}
half4 main(float2 coord) {
    float2 halfSize = cardSize * 0.5;
    float2 p = coord - halfSize;
    float2 q = abs(p) - (halfSize - float2(radius));
    float sd = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    float2 off = float2(parallaxX, 0.0);
    half4 base = image.eval(coord - off);
    if (sd > -band) {
        // Liquid bevel: bend the sample inward near the rim with a touch of colour dispersion.
        float d = clamp(1.0 + sd / band, 0.0, 1.0);
        float bevel = (1.0 - sqrt(max(1.0 - d * d, 0.0))) * band * 0.95;
        float gr = min(radius * 1.5, min(halfSize.x, halfSize.y));
        float2 radial = normalize(p + float2(0.0001, 0.0001));
        float2 g = normalize(edgeNormal(p, halfSize, gr) + radial * 0.30);
        float2 pR = coord - g * (bevel * 1.05) - off;
        float2 pG = coord - g * bevel - off;
        float2 pB = coord - g * (bevel * 0.95) - off;
        half4 c = half4(image.eval(pR).r, image.eval(pG).g, image.eval(pB).b, base.a);
        c.rgb = saturateBoost(c.rgb);
        return c;
    }
    base.rgb = saturateBoost(base.rgb);
    return base;
}
"""

private val glassBackdropSaturation: ColorFilter by lazy {
    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.40f) })
}

/** 96x96 film grain tile, tiled over glass tints (cached once). */
private val glassGrainBrush: ShaderBrush? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    runCatching {
        val size = 96
        val px = IntArray(size * size)
        val rnd = java.util.Random(7L)
        for (i in px.indices) {
            val v = rnd.nextInt(256)
            px[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val bmp = android.graphics.Bitmap.createBitmap(px, size, size, android.graphics.Bitmap.Config.ARGB_8888)
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }.getOrNull()
}

/**
 * AGSL specular rim for liquid glass: brightness comes from the rounded-rect SDF gradient dotted with a
 * light direction (45 degrees from the top-left), raised to a falloff power. Returns null if the shader
 * cannot be built, so callers keep the plain gradient rim.
 */
@RequiresApi(33)
private fun createSpecularShader(
    widthPx: Int,
    heightPx: Int,
    radiusPx: Float,
    angleRad: Float,
    falloff: Float,
    strength: Float
): android.graphics.Shader? {
    return try {
        val shader = RuntimeShader(SPECULAR_AGSL)
        shader.setFloatUniform("size", widthPx.toFloat(), heightPx.toFloat())
        shader.setFloatUniform("radius", radiusPx)
        shader.setFloatUniform("angle", angleRad)
        shader.setFloatUniform("falloff", falloff)
        shader.setFloatUniform("strength", strength)
        shader.setFloatUniform("band", (minOf(widthPx, heightPx) * 0.30f).coerceAtLeast(1f))
        shader
    } catch (e: Throwable) {
        null
    }
}

private const val SPECULAR_AGSL = """
uniform float2 size;
uniform float radius;
uniform float angle;
uniform float falloff;
uniform float strength;
uniform float band;
half4 main(float2 coord) {
    float2 hs = size * 0.5;
    float2 p = coord - hs;
    float r = min(radius * 1.5, min(hs.x, hs.y));
    float2 corner = abs(p) - (hs - float2(r));
    float2 q = abs(p) - (hs - float2(radius));
    float sd = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    // Rim mask: 1 at the very edge, fades to 0 inside the glass so only the border catches light.
    float rim = clamp(1.0 + sd / band, 0.0, 1.0);
    rim = rim * rim;
    if (rim <= 0.001) {
        return half4(0.0);
    }
    float2 dir;
    if (corner.x >= 0.0 || corner.y >= 0.0) {
        dir = normalize(max(corner, float2(0.0001)));
    } else {
        float gx = step(corner.y, corner.x);
        dir = float2(gx, 1.0 - gx);
    }
    float2 sgn = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    float2 g = normalize(sgn * dir);
    float2 light = float2(cos(angle), sin(angle));
    float d = dot(g, light);
    float pos = max(d, 0.0);
    float neg = max(-d, 0.0);
    float i = (pow(pos, falloff) + pow(neg, falloff) * 0.30) * rim * strength;
    return half4(i, i, i, i);
}
"""

internal fun computeBackdropCrop(
    image: ImageBitmap,
    rootSize: IntSize,
    card: Rect,
    zoom: Float = 1f,
    translateX: Float = 0f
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
    // The home wallpaper is zoomed and shifted by page parallax; map the card back into that space.
    val z = zoom.coerceAtLeast(1f)
    val cx = sw / 2f
    val cy = sh / 2f
    val srcLeft = (card.left - translateX - cx) / z + cx
    val srcRight = (card.right - translateX - cx) / z + cx
    val srcTop = (card.top - cy) / z + cy
    val srcBottom = (card.bottom - cy) / z + cy
    val left = floor((srcLeft - offX) / scale).toInt()
    val top = floor((srcTop - offY) / scale).toInt()
    val right = ceil((srcRight - offX) / scale).toInt()
    val bottom = ceil((srcBottom - offY) / scale).toInt()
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
 * Skipped entirely when the device disables cross-window blur (GlassBackdropState.windowBlur = false).
 */
@Composable
fun Modifier.dialogBlur(radius: Dp = 38.dp): Modifier {
    val effects = LocalEffectsEnabled.current
    val windowBlur = LocalGlassBackdrop.current.windowBlur
    val view = LocalView.current
    val density = LocalDensity.current
    if (!effects || !windowBlur) return this
    DisposableEffect(view, windowBlur) {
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
