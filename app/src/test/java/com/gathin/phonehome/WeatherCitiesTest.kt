package com.gathin.phonehome

import com.gathin.phonehome.data.model.WeatherCities
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherCitiesTest {

    @Test
    fun normalizeKeepsOrderAndEnsuresActive() {
        assertEquals(listOf("Пенза"), WeatherCities.normalize("Пенза", emptyList()))
        assertEquals(listOf("пенза", "Москва"), WeatherCities.normalize("Москва", listOf("пенза", "Пенза", " ")))
        assertEquals(listOf("Пенза", "Москва"), WeatherCities.normalize("Пенза", listOf("Пенза", "Москва")))
        assertEquals(listOf("Пенза"), WeatherCities.normalize("  ", emptyList()))
    }

    @Test
    fun normalizeCapsListSizeAndKeepsActive() {
        val saved = (1..10).map { "Город $it" }
        val list = WeatherCities.normalize("Пенза", saved)
        assertEquals(WeatherCities.MAX, list.size)
        assertEquals("Пенза", list.last())
    }

    @Test
    fun nextCyclesThroughSavedOrderAndWraps() {
        val saved = listOf("Пенза", "Москва", "Казань")
        assertEquals("Москва", WeatherCities.next("Пенза", saved))
        assertEquals("Казань", WeatherCities.next("Москва", saved))
        assertEquals("Пенза", WeatherCities.next("Казань", saved))
        assertEquals("Пенза", WeatherCities.next("Пенза", listOf("Пенза")))
        assertEquals("Пенза", WeatherCities.next("Пенза", emptyList()))
    }

    @Test
    fun addAppendsNewCityAndIgnoresDuplicates() {
        assertEquals(listOf("Пенза", "Москва"), WeatherCities.add("Пенза", listOf("Пенза"), "Москва"))
        assertEquals(listOf("Пенза", "Москва"), WeatherCities.add("Пенза", listOf("Пенза", "Москва"), "москва"))
        assertEquals(listOf("Пенза"), WeatherCities.add("Пенза", listOf("Пенза"), "  "))
    }

    @Test
    fun removeKeepsAtLeastOneCityAndMovesActive() {
        val (active, list) = WeatherCities.remove("Москва", listOf("Пенза", "Москва", "Казань"), "Москва")
        assertEquals("Пенза", active)
        assertEquals(listOf("Пенза", "Казань"), list)
        val (active2, list2) = WeatherCities.remove("Пенза", listOf("Пенза", "Казань"), "Казань")
        assertEquals("Пенза", active2)
        assertEquals(listOf("Пенза"), list2)
        val (active3, list3) = WeatherCities.remove("Пенза", listOf("Пенза"), "Пенза")
        assertEquals("Пенза", active3)
        assertEquals(listOf("Пенза"), list3)
    }

    @Test
    fun serializeAndParseRoundTrip() {
        val cities = listOf("Пенза", "Нижний Новгород", "Москва")
        assertEquals(cities, WeatherCities.parse(WeatherCities.serialize(cities)))
        assertEquals(emptyList<String>(), WeatherCities.parse(null))
        assertEquals(emptyList<String>(), WeatherCities.parse(" || "))
    }
}
