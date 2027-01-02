package com.gathin.phonehome.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.ui.theme.Motion

/**
 * Liquid segmented control: a glass track with a lens pill that slides between equal segments
 * (spring), instead of a stack of radio rows. The lens reads the animated position in the draw phase.
 */
@Composable
fun GlassSegmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val effects = LocalEffectsEnabled.current
    val glassOn = effects && LocalGlassEffect.current
    val haptic = LocalHapticFeedback.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lensColor = if (dark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f)
    val lensRim = if (dark) Color.White.copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.16f)
    val anim = remember { Animatable(selected.toFloat()) }
    // Jelly: after a selection change the lens briefly widens and settles with a small wobble.
    val jelly = remember { Animatable(0f) }
    var firstRun by remember { mutableStateOf(true) }
    LaunchedEffect(selected, effects) {
        if (!effects || !glassOn) {
            anim.snapTo(selected.toFloat())
            jelly.snapTo(0f)
        } else {
            anim.animateTo(selected.toFloat(), spring(dampingRatio = 0.72f, stiffness = 520f))
            if (firstRun) {
                firstRun = false
            } else {
                jelly.snapTo(0f)
                jelly.animateTo(1f, tween(durationMillis = 70))
                jelly.animateTo(0f, spring(dampingRatio = 0.26f, stiffness = 420f))
            }
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .then(
                if (glassOn) {
                    Modifier.iosGlassSurface(cornerRadius = 16.dp)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                }
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val n = options.size
            val segW = size.width / n
            val cx = segW * anim.value + segW / 2f
            val lensW = (segW - 8.dp.toPx()).coerceAtLeast(1f) * (1f + Motion.JellyMax * jelly.value)
            val inset = 4.dp.toPx()
            val lensH = (size.height - inset * 2f).coerceAtLeast(1f)
            drawRoundRect(
                color = lensColor,
                topLeft = Offset(cx - lensW / 2f, inset),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(12.dp.toPx())
            )
            drawRoundRect(
                color = lensRim,
                topLeft = Offset(cx - lensW / 2f, inset),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val active = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(role = Role.RadioButton, onClickLabel = label) {
                            if (effects) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        }
                        .semantics { this.selected = active },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (active) 1f else 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
