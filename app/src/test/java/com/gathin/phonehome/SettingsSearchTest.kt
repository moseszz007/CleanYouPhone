package com.gathin.phonehome

import com.gathin.phonehome.data.model.SettingsSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {

    @Test
    fun matchesByLatinKeywords() {
        assertTrue(SettingsSearch.match("wifi").any { it.id == "wifi" })
        assertTrue(SettingsSearch.match("bluetooth").any { it.id == "bluetooth" })
        assertTrue(SettingsSearch.match("gps").any { it.id == "location" })
        assertTrue(SettingsSearch.match("nfc").any { it.id == "nfc" })
    }

    @Test
    fun matchesByRussianKeywords() {
        assertTrue(SettingsSearch.match("батарея").any { it.id == "battery" })
        assertTrue(SettingsSearch.match("экран").any { it.id == "display" })
        assertTrue(SettingsSearch.match("лаунчер").any { it.id == "home" })
        assertTrue(SettingsSearch.match("память").any { it.id == "storage" })
    }

    @Test
    fun limitsAndEmptyQueries() {
        assertTrue(SettingsSearch.match("zzzz").isEmpty())
        assertTrue(SettingsSearch.match("a").isEmpty())
        assertTrue(SettingsSearch.match("").isEmpty())
        assertTrue(SettingsSearch.match("о").isEmpty())
        assertEquals(1, SettingsSearch.match("wifi", limit = 1).size)
    }
}
