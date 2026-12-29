package com.gathin.phonehome

import com.gathin.phonehome.data.model.DrawerBlur
import com.gathin.phonehome.data.model.HomeParallax
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeParallaxTest {

    @Test
    fun fractionLtr() {
        assertEquals(0.5f, HomeParallax.fraction(0, -500f, 1000f, false), 0.001f)
        assertEquals(2f, HomeParallax.fraction(2, 0f, 1000f, false), 0.001f)
    }

    @Test
    fun fractionRtl() {
        assertEquals(1.5f, HomeParallax.fraction(1, 500f, 1000f, true), 0.001f)
        assertEquals(1.25f, HomeParallax.fraction(1, 250f, 1000f, true), 0.001f)
    }

    @Test
    fun fractionZeroWidth() {
        assertEquals(3f, HomeParallax.fraction(3, -100f, 0f, false), 0.001f)
    }

    @Test
    fun translationLtr() {
        assertEquals(-25f, HomeParallax.translationX(0.5f, 1000f, false), 0.01f)
        assertEquals(0f, HomeParallax.translationX(0f, 1000f, false), 0.01f)
    }

    @Test
    fun translationRtl() {
        assertEquals(25f, HomeParallax.translationX(0.5f, 1000f, true), 0.01f)
    }

    @Test
    fun translationClampedToZoomMargin() {
        // Zoom margin is FACTOR * width; even a far page or a long drag stays inside it.
        val margin = 1000f * HomeParallax.FACTOR
        assertEquals(-(margin * HomeParallax.MAX_POSITION), HomeParallax.translationX(5f, 1000f, false), 0.01f)
        assertEquals(-(margin * HomeParallax.MAX_POSITION), HomeParallax.translationX(1.8f, 1000f, false), 0.01f)
        assertEquals(margin * HomeParallax.MAX_POSITION, HomeParallax.translationX(3f, 1000f, true), 0.01f)
        assertTrue(kotlin.math.abs(HomeParallax.translationX(9f, 1000f, false)) < margin)
    }

    @Test
    fun translationZeroWidth() {
        assertEquals(0f, HomeParallax.translationX(1f, 0f, false), 0.01f)
    }

    @Test
    fun scaleGrows() {
        assertEquals(1.10f, HomeParallax.scale(), 0.001f)
    }

    @Test
    fun drawerBlurRadius() {
        assertEquals(10, DrawerBlur.radius(50))
        assertEquals(20, DrawerBlur.radius(100))
        assertEquals(6, DrawerBlur.radius(30))
        assertEquals(4, DrawerBlur.radius(5))
        assertEquals(20, DrawerBlur.radius(999))
        assertEquals(20, DrawerBlur.normalize(1))
        assertEquals(50, DrawerBlur.DEFAULT)
    }
}
