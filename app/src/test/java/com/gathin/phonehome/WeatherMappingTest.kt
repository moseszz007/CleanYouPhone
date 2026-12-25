package com.gathin.phonehome

import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.condition
import com.gathin.phonehome.data.weather.formatWeatherTemperature
import com.gathin.phonehome.data.weather.iconRes
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherMappingTest {

    private fun weather(code: Int, day: Boolean = true) =
        WeatherData("Город", 20, code, day, 15, 25)

    @Test
    fun conditionMapping() {
        val expected = mapOf(
            0 to "Ясно",
            2 to "Переменная облачность",
            3 to "Облачно",
            45 to "Туман",
            50 to "Дождь",
            67 to "Дождь",
            68 to "Снег",
            79 to "Снег",
            80 to "Дождь",
            84 to "Дождь",
            85 to "Снег",
            90 to "Снег",
            95 to "Гроза",
            99 to "Гроза",
            100 to "Гроза",
            44 to "Облачно"
        )
        expected.forEach { (code, text) ->
            assertEquals("code=$code", text, weather(code).condition())
        }
    }

    @Test
    fun feelsLikeTemperatureFormatting() {
        assertEquals("+5°", formatWeatherTemperature(5))
        assertEquals("0°", formatWeatherTemperature(0))
        assertEquals("-10°", formatWeatherTemperature(-10))
    }

    @Test
    fun iconResMapping() {
        assertEquals(R.drawable.ic_weather_sun, weather(0, day = true).iconRes())
        assertEquals(R.drawable.ic_weather_moon, weather(0, day = false).iconRes())
        assertEquals(R.drawable.ic_weather_thunder, weather(95).iconRes())
        assertEquals(R.drawable.ic_weather_snow, weather(79).iconRes())
        assertEquals(R.drawable.ic_weather_rain, weather(50).iconRes())
    }
}
