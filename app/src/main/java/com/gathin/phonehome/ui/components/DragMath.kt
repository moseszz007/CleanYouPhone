package com.gathin.phonehome.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/**
 * Pure geometry for icon drag & drop:
 *  - the grab offset between the finger and the icon CENTER is kept for the whole drag;
 *  - all hit-testing uses the dragged icon CENTER, never the finger;
 *  - folder hit zone is enlarged (1.3x) around the folder bounds.
 */
object DragMath {
    const val FOLDER_HIT_SCALE = 1.3f

    fun grabOffset(pointerRoot: Offset, itemCenterRoot: Offset): Offset = pointerRoot - itemCenterRoot

    fun dragCenter(pointerRoot: Offset, grabOffset: Offset): Offset = pointerRoot - grabOffset

    fun overlayTopLeft(centerRoot: Offset, containerOrigin: Offset, overlaySize: Float): Offset =
        (centerRoot - containerOrigin) - Offset(overlaySize / 2f, overlaySize / 2f)

    fun folderHitRect(rect: Rect, scale: Float = FOLDER_HIT_SCALE): Rect {
        val dx = rect.width * (scale - 1f) / 2f
        val dy = rect.height * (scale - 1f) / 2f
        return Rect(rect.left - dx, rect.top - dy, rect.right + dx, rect.bottom + dy)
    }
}
