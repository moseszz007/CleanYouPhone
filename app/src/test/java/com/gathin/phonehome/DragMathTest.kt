package com.gathin.phonehome

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.gathin.phonehome.ui.components.DragMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DragMathTest {

    @Test
    fun grabOffsetKeepsIconUnderTheSameFingerPoint() {
        val iconCenter = Offset(300f, 500f)
        val finger = Offset(320f, 540f)
        val grab = DragMath.grabOffset(finger, iconCenter)
        assertEquals(Offset(20f, 40f), grab)

        // Finger moves by (100, -80): the icon center moves by exactly the same delta.
        val movedFinger = finger + Offset(100f, -80f)
        val movedCenter = DragMath.dragCenter(movedFinger, grab)
        assertEquals(Offset(400f, 420f), movedCenter)
        assertEquals(Offset(100f, -80f), movedCenter - iconCenter)
    }

    @Test
    fun overlayTopLeftIsCenteredOnTheDragCenter() {
        val topLeft = DragMath.overlayTopLeft(
            centerRoot = Offset(150f, 170f),
            containerOrigin = Offset(10f, 20f),
            overlaySize = 80f
        )
        assertEquals(Offset(100f, 110f), topLeft)
        // Adding half the overlay size (in root coordinates) gives the center back.
        assertEquals(Offset(150f, 170f), topLeft + Offset(10f, 20f) + Offset(40f, 40f))
    }

    @Test
    fun folderHitZoneIsEnlargedAroundBounds() {
        val folder = Rect(0f, 0f, 100f, 200f)
        val hit = DragMath.folderHitRect(folder)
        assertEquals(-15f, hit.left, 0.02f)
        assertEquals(-30f, hit.top, 0.02f)
        assertEquals(115f, hit.right, 0.02f)
        assertEquals(230f, hit.bottom, 0.02f)
        // Just outside the folder bounds is still inside the enlarged (1.3x) hit zone.
        assertFalse(folder.contains(Offset(110f, 100f)))
        assertTrue(hit.contains(Offset(110f, 100f)))
        assertTrue(hit.contains(Offset(50f, 225f)))
        assertFalse(hit.contains(Offset(120f, 100f)))
    }
}
