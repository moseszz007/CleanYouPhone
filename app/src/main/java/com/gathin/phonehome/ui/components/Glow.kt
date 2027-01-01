package com.gathin.phonehome.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.ui.theme.SiriAmber
import com.gathin.phonehome.ui.theme.SiriBlue
import com.gathin.phonehome.ui.theme.SiriPink
import com.gathin.phonehome.ui.theme.SiriViolet

/**
 * Siri-like glow ring: a slowly rotating rainbow sweep around the rounded shape (only the gradient
 * rotates, never the outline). Draw-only animation: the angle is read in the draw phase.
 * Switched off together with effects or the glass toggle.
 */
@Composable
fun Modifier.siriGlow(cornerRadius: Dp, active: Boolean = true): Modifier {
    val effects = LocalEffectsEnabled.current
    val glass = LocalGlassEffect.current
    if (!effects || !glass || !active) return this
    val transition = rememberInfiniteTransition(label = "siriGlow")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2800, easing = LinearEasing)),
        label = "siriGlowAngle"
    )
    val colors = listOf(SiriBlue, SiriViolet, SiriPink, SiriAmber, SiriBlue, SiriViolet)
    return this.drawWithCache {
        val r = cornerRadius.toPx()
        val outer = 7.dp.toPx()
        val inner = 2.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val sweep = android.graphics.SweepGradient(
            cx,
            cy,
            IntArray(colors.size) { colors[it].toArgb() },
            null
        )
        val brush = ShaderBrush(sweep)
        onDrawBehind {
            val matrix = android.graphics.Matrix()
            matrix.setRotate(angle, cx, cy)
            sweep.setLocalMatrix(matrix)
            drawRoundRect(
                brush = brush,
                topLeft = Offset(-outer / 2f, -outer / 2f),
                size = Size(size.width + outer, size.height + outer),
                cornerRadius = CornerRadius(r + outer / 2f),
                alpha = 0.30f,
                style = Stroke(width = outer)
            )
            drawRoundRect(
                brush = brush,
                topLeft = Offset(-inner / 2f, -inner / 2f),
                size = Size(size.width + inner, size.height + inner),
                cornerRadius = CornerRadius(r + inner / 2f),
                style = Stroke(width = inner)
            )
        }
    }
}
