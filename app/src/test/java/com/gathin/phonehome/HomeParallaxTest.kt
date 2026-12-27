package com.gathin.phonehome

import com.gathin.phonehome.data.model.DrawerBlur
import com.gathin.phonehome.data.model.HomeParallax
import org.junit.Assert.assertEquals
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
        assertEquals(-40f, HomeParallax.translationX(0.5f, 1000f, false), 0.01f)
        assertEquals(0f, HomeParallax.translationX(0f, 1000f, false), 0.01f)
    }

    @Test
    fun translationRtl() {
        assertEquals(40f, HomeParallax.translationX(0.5f, 1000f, true), 0.01f)
    }

    @Test
    fun translationZeroWidth() {
        assertEquals(0f, HomeParallax.translationX(1f, 0f, false), 0.01f)
    }

    @Test
    fun scaleGrows() {
        assertEquals(1.16f, HomeParallax.scale(), 0.001f)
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
