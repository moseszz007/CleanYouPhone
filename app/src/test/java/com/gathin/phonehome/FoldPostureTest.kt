package com.gathin.phonehome

import com.gathin.phonehome.data.model.FoldPosture
import com.gathin.phonehome.data.model.FoldPostureRules
import org.junit.Assert.assertEquals
import org.junit.Test

class FoldPostureTest {

    @Test
    fun halfOpenedHorizontalIsTabletop() {
        assertEquals(FoldPosture.TABLETOP, FoldPostureRules.classify(2, 1))
    }

    @Test
    fun halfOpenedVerticalIsBook() {
        assertEquals(FoldPosture.BOOK, FoldPostureRules.classify(2, 2))
    }

    @Test
    fun flatOrUnknownIsFlat() {
        assertEquals(FoldPosture.FLAT, FoldPostureRules.classify(1, 1))
        assertEquals(FoldPosture.FLAT, FoldPostureRules.classify(0, 0))
        assertEquals(FoldPosture.FLAT, FoldPostureRules.classify(1, 2))
    }

    @Test
    fun tabletopInsetKeepsContentAboveTheHinge() {
        assertEquals(1200, FoldPostureRules.tabletopBottomInset(2400, 1200))
        assertEquals(0, FoldPostureRules.tabletopBottomInset(2400, 0))
        assertEquals(0, FoldPostureRules.tabletopBottomInset(0, 1200))
        assertEquals(0, FoldPostureRules.tabletopBottomInset(2400, 2400))
        assertEquals(0, FoldPostureRules.tabletopBottomInset(2400, 3000))
    }
}
