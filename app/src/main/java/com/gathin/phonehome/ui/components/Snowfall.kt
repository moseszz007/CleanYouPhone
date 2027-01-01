package com.gathin.phonehome.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import java.util.Random
import kotlin.math.sin

private data class Flake(
    val x: Float,
    val y: Float,
    val speed: Float,
    val sway: Float,
    val swaySpeed: Float,
    val phase: Float,
    val radius: Float,
    val alpha: Float
)

/**
 * Home snowfall (MeeTube's HomeEffect idea): a light layer of flakes drifting over the wallpaper,
 * under the icons. Draw-phase animation (time is read in Canvas), switched off with effects.
 */
@Composable
fun SnowfallLayer(modifier: Modifier = Modifier, count: Int = 44) {
    val effects = LocalEffectsEnabled.current
    if (!effects) return
    val flakes = remember(count) {
        val rnd = Random(17L)
        List(count) { i ->
            val size = 1.4f + rnd.nextFloat() * 2.0f
            Flake(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                speed = 0.035f + size * 0.018f + rnd.nextFloat() * 0.02f,
                sway = 10f + rnd.nextFloat() * 22f,
                swaySpeed = 0.5f + rnd.nextFloat() * 0.9f,
                phase = i * 0.7f + rnd.nextFloat() * 3f,
                radius = size,
                alpha = 0.35f + rnd.nextFloat() * 0.45f
            )
        }
    }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                time += dt
            }
        }
    }
    Canvas(modifier) {
        val t = time
        val w = size.width
        val h = size.height
        for (f in flakes) {
            val y = ((f.y + t * f.speed) % 1.12f - 0.06f) * h
            val x = ((f.x * w + sin(t * f.swaySpeed + f.phase) * f.sway) % (w + 40f)) - 20f
            drawCircle(
                color = Color.White.copy(alpha = f.alpha),
                radius = f.radius,
                center = Offset(x, y.coerceIn(-20f, h + 20f))
            )
        }
    }
}
