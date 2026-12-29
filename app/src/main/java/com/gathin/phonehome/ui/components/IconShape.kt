package com.gathin.phonehome.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.gathin.phonehome.data.model.IconShapeOption

/** Current app icon shape from settings; provided once in MainActivity. */
val LocalIconShape = compositionLocalOf { IconShapeOption.ROUNDED }

/** Shape for an app icon of the given [size]: rounded (18/56), circle, or subtly squared. */
fun iconShapeFor(option: IconShapeOption, size: Dp): Shape = when (option) {
    IconShapeOption.ROUNDED -> RoundedCornerShape(size * 0.32f)
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.SQUARE -> RoundedCornerShape(size * 0.07f)
}
