package com.gathin.phonehome

import com.gathin.phonehome.ui.season.Season
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class SeasonTest {

    @Test
    fun seasonForMonthAndDay() {
        assertEquals(Season.WINTER, Season.seasonFor(Calendar.DECEMBER, 14))
        assertEquals(Season.NEW_YEAR, Season.seasonFor(Calendar.DECEMBER, 15))
        assertEquals(Season.NEW_YEAR, Season.seasonFor(Calendar.JANUARY, 15))
        assertEquals(Season.WINTER, Season.seasonFor(Calendar.JANUARY, 16))
        assertEquals(Season.SPRING, Season.seasonFor(Calendar.MARCH, 1))
        assertEquals(Season.SUMMER, Season.seasonFor(Calendar.JUNE, 1))
        assertEquals(Season.AUTUMN, Season.seasonFor(Calendar.SEPTEMBER, 1))
    }

    @Test
    fun fromKey() {
        assertEquals(Season.WINTER, Season.fromKey("winter"))
        assertEquals(Season.AUTO, Season.fromKey("абракадабра"))
    }

    @Test
    fun currentRespectsExplicitChoice() {
        assertEquals(Season.SUMMER, Season.current(Season.SUMMER))
    }
}
