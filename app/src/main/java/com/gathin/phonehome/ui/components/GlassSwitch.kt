package com.gathin.phonehome.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.ui.theme.Motion

/**
 * Liquid glass switch: a glass pill track with a sliding knob that stretches while pressed.
 * The knob travels between positions with a spring (slight overshoot) and widens by 6 dp under
 * the finger; motion is skipped when effects are disabled (lite / senior mode). The caller owns
 * semantics: pass [onCheckedChange] to make the switch itself toggleable (dialogs, senior cards),
 * or null when a parent row already toggles and forwards its press state via [pressed].
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pressed: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    knobColor: Color = Color.White,
    trackOff: Color? = null
) {
    val effects = LocalEffectsEnabled.current
    val glassOn = effects && LocalGlassEffect.current
    val interaction = remember { MutableInteractionSource() }
    val selfPressed by interaction.collectIsPressedAsState()
    val isPressed = enabled && (pressed || (onCheckedChange != null && selfPressed))
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (effects) spring(dampingRatio = 0.62f, stiffness = 560f) else tween(durationMillis = 0),
        label = "glassSwitchProgress"
    )
    val stretch by animateFloatAsState(
        targetValue = if (isPressed && effects) 1f else 0f,
        animationSpec = tween(durationMillis = Motion.PressMs),
        label = "glassSwitchStretch"
    )
    val p = progress.coerceIn(0f, 1f)
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val offColor = trackOff ?: if (dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f)
    val trackColor = lerp(offColor, accent, p)
    val rimColor = if (dark) {
        lerp(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.42f), p)
    } else {
        lerp(Color.Black.copy(alpha = 0.12f), Color.White.copy(alpha = 0.36f), p)
    }
    val knobW = 20.dp + 4.dp * p + 6.dp * stretch
    val knobH = 20.dp + 4.dp * p
    val knobX = 4.dp + (44.dp - knobW) * p
    val knobY = (32.dp - knobH) * 0.5f
    val toggleModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .then(toggleModifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 32.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(1.dp, rimColor, CircleShape)
        ) {
            if (glassOn) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.White.copy(alpha = 0.20f),
                                    0.5f to Color.Transparent,
                                    1f to Color.White.copy(alpha = 0.05f)
                                )
                            )
                        )
                )
            }
            Box(
                modifier = Modifier
                    .offset(x = knobX, y = knobY)
                    .size(width = knobW, height = knobH)
                    .shadow(2.dp, CircleShape, clip = false)
                    .background(if (checked) knobColor else Color.White, CircleShape)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
            )
        }
    }
}
