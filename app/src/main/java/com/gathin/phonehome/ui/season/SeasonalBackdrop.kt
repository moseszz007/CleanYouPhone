package com.gathin.phonehome.ui.season

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

@Composable
fun SeasonalBackdrop(season: Season, modifier: Modifier = Modifier) {
    val p = palette(season)
    Canvas(modifier = modifier) {
        drawRect(brush = Brush.verticalGradient(listOf(p.skyTop, p.skyBottom)))
        val glowCenter = Offset(size.width * 0.5f, size.height * 0.78f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(p.glow.copy(alpha = 0.28f), Color.Transparent),
                center = glowCenter,
                radius = size.minDimension * 0.85f
            ),
            radius = size.minDimension * 0.85f,
            center = glowCenter
        )
        val coolCenter = Offset(size.width * 0.16f, size.height * 0.2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(p.accent.copy(alpha = 0.18f), Color.Transparent),
                center = coolCenter,
                radius = size.minDimension * 0.6f
            ),
            radius = size.minDimension * 0.6f,
            center = coolCenter
        )
        val random = Random(season.ordinal * 31 + 7)
        repeat(26) {
            drawCircle(
                color = p.ornament.copy(alpha = 0.18f + random.nextFloat() * 0.35f),
                radius = (1f + random.nextFloat() * 1.6f) * density,
                center = Offset(
                    random.nextFloat() * size.width,
                    random.nextFloat() * size.height * 0.9f
                )
            )
        }
    }
}