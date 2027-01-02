package com.gathin.phonehome.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.gathin.phonehome.data.model.IconShapeOption
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Current app icon shape from settings; provided once in MainActivity. */
val LocalIconShape = compositionLocalOf { IconShapeOption.ROUNDED }

/** Shape for an app icon of the given [size]: rounded, squircle, circle, square or teardrop. */
fun iconShapeFor(option: IconShapeOption, size: Dp): Shape = when (option) {
    IconShapeOption.ROUNDED -> RoundedCornerShape(size * 0.32f)
    IconShapeOption.SQUIRCLE -> squircleShape()
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.SQUARE -> RoundedCornerShape(size * 0.07f)
    IconShapeOption.TEARDROP -> teardropShape()
}

/** iOS-like superellipse (exponent ~4.6) built as a smooth closed path. */
private fun squircleShape(): Shape = GenericShape { s, _ ->
    val n = 4.6f
    val steps = 48
    val a = s.width / 2f
    val b = s.height / 2f
    for (i in 0 until steps) {
        val t = (i.toFloat() / steps) * 6.2831855f
        val ct = cos(t)
        val st = sin(t)
        val x = a + a * kotlin.math.sign(ct) * abs(ct).pow(2f / n)
        val y = b + b * kotlin.math.sign(st) * abs(st).pow(2f / n)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Water-drop shape: pointed apex at the top, round body filling the square. */
private fun teardropShape(): Shape = GenericShape { s, _ ->
    val w = s.width
    val h = s.height
    val r = w * 0.40f
    val cx = w / 2f
    val cy = h - r
    moveTo(cx, 0f)
    cubicTo(cx + w * 0.06f, h * 0.20f, cx + r, cy - r * 0.55f, cx + r, cy)
    arcTo(Rect(cx - r, cy - r, cx + r, cy + r), 0f, 180f, false)
    cubicTo(cx - r, cy - r * 0.55f, cx - w * 0.06f, h * 0.20f, cx, 0f)
    close()
}
