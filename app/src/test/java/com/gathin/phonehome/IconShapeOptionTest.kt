package com.gathin.phonehome

import com.gathin.phonehome.data.model.IconShapeOption
import org.junit.Assert.assertEquals
import org.junit.Test

class IconShapeOptionTest {

    @Test
    fun fromKeyResolvesKnownKeysAndFallsBackToRounded() {
        assertEquals(IconShapeOption.ROUNDED, IconShapeOption.fromKey("rounded"))
        assertEquals(IconShapeOption.CIRCLE, IconShapeOption.fromKey("circle"))
        assertEquals(IconShapeOption.SQUARE, IconShapeOption.fromKey("square"))
        assertEquals(IconShapeOption.ROUNDED, IconShapeOption.fromKey(null))
        assertEquals(IconShapeOption.ROUNDED, IconShapeOption.fromKey("unknown"))
    }

    @Test
    fun allOptionsHaveUniqueKeys() {
        assertEquals(3, IconShapeOption.ALL.size)
        assertEquals(3, IconShapeOption.ALL.map { it.key }.toSet().size)
        assertEquals(listOf("rounded", "circle", "square"), IconShapeOption.ALL.map { it.key })
    }
}
