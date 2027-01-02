package com.gathin.phonehome.data.weather

import com.gathin.phonehome.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WeatherDay(
    val date: String,
    val code: Int,
    val min: Int,
    val max: Int
)

data class WeatherData(
    val city: String,
    val temperature: Int,
    val code: Int,
    val day: Boolean,
    val min: Int,
    val max: Int,
    val forecast: List<WeatherDay> = emptyList(),
    val feelsLike: Int? = null,
    /** European AQI from Open-Meteo air quality (null when unavailable). */
    val aqi: Int? = null
)

class WeatherRepository {
    private var cached: WeatherData? = null
    private var cachedCity: String? = null
    private var cachedAt: Long = 0
    private val geoCache = java.util.concurrent.ConcurrentHashMap<String, Triple<Double, Double, String>>()

    suspend fun load(city: String, force: Boolean = false): WeatherData? = withContext(Dispatchers.IO) {
        val name = city.trim()
        if (name.isEmpty()) return@withContext null
        val now = System.currentTimeMillis()
        val current = cached
        if (!force && cachedCity == name && current != null && now - cachedAt < 30 * 60_000L) {
            return@withContext current
        }
        val fetched = runCatching { withTimeout(45_000L) { fetch(name) } }.getOrNull()
        if (fetched != null) {
            cached = fetched
            cachedCity = name
            cachedAt = System.currentTimeMillis()
            fetched
        } else {
            if (cachedCity == name) current else null
        }
    }

    private fun fetch(city: String): WeatherData {
        val cachedGeo = geoCache[city]
        val lat: Double
        val lon: Double
        val resolvedCity: String
        if (cachedGeo != null) {
            lat = cachedGeo.first
            lon = cachedGeo.second
            resolvedCity = cachedGeo.third
        } else {
            val query = URLEncoder.encode(city, "UTF-8")
            val geo = JSONObject(
                request("https://geocoding-api.open-meteo.com/v1/search?name=$query&count=1&language=ru&format=json")
            )
            val results = geo.optJSONArray("results") ?: error("city not found")
            if (results.length() == 0) error("city not found")
            val place = results.getJSONObject(0)
            lat = place.getDouble("latitude")
            lon = place.getDouble("longitude")
            resolvedCity = place.optString("name").ifBlank { city }
            geoCache[city] = Triple(lat, lon, resolvedCity)
        }
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,apparent_temperature,weather_code,is_day" +
            "&daily=temperature_2m_max,temperature_2m_min,weather_code&timezone=auto&forecast_days=7"
        val root = JSONObject(request(url))
        val current = root.optJSONObject("current") ?: error("no current weather")
        val temperature = Math.round(current.optDouble("temperature_2m", 0.0)).toInt()
        val feelsRaw = current.optDouble("apparent_temperature", Double.NaN)
        val feelsLike = if (feelsRaw.isNaN()) null else Math.round(feelsRaw).toInt()
        val code = current.optInt("weather_code", 0)
        val day = current.optInt("is_day", 1) == 1
        var min = temperature
        var max = temperature
        val forecast = mutableListOf<WeatherDay>()
        root.optJSONObject("daily")?.let { daily ->
            val minArray = daily.optJSONArray("temperature_2m_min")
            val maxArray = daily.optJSONArray("temperature_2m_max")
            val codeArray = daily.optJSONArray("weather_code")
            val timeArray = daily.optJSONArray("time")
            if (minArray != null && minArray.length() > 0) {
                min = Math.round(minArray.optDouble(0, temperature.toDouble())).toInt()
            }
            if (maxArray != null && maxArray.length() > 0) {
                max = Math.round(maxArray.optDouble(0, temperature.toDouble())).toInt()
            }
            val count = minOf(
                timeArray?.length() ?: 0,
                minArray?.length() ?: 0,
                maxArray?.length() ?: 0
            )
            for (i in 0 until count) {
                forecast += WeatherDay(
                    date = timeArray?.optString(i).orEmpty(),
                    code = codeArray?.optInt(i, 0) ?: 0,
                    min = Math.round(minArray?.optDouble(i, 0.0) ?: 0.0).toInt(),
                    max = Math.round(maxArray?.optDouble(i, 0.0) ?: 0.0).toInt()
                )
            }
        }
        val aqi = runCatching {
            val air = JSONObject(
                request("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon&current=european_aqi")
            )
            val raw = air.optJSONObject("current")?.optDouble("european_aqi", Double.NaN) ?: Double.NaN
            if (raw.isNaN()) null else Math.round(raw).toInt()
        }.getOrNull()
        return WeatherData(resolvedCity, temperature, code, day, min, max, forecast, feelsLike, aqi)
    }

    private fun request(address: String): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "CleanPhone/1.0 (Android launcher)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode >= 400) error("HTTP ${connection.responseCode}")
            if (connection.contentLengthLong > 4_000_000) error("response too large")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

fun weatherCondition(code: Int): String = when {
    code == 0 -> "Ясно"
    code == 1 || code == 2 -> "Переменная облачность"
    code == 3 -> "Облачно"
    code == 45 || code == 48 -> "Туман"
    code in 50..67 || code in 80..84 -> "Дождь"
    code in 68..79 || code in 85..90 -> "Снег"
    code >= 95 -> "Гроза"
    else -> "Облачно"
}

fun WeatherData.condition(): String = weatherCondition(code)

fun weatherConditionRes(code: Int): Int = when {
    code == 0 -> R.string.weather_clear
    code == 1 || code == 2 -> R.string.weather_partly
    code == 3 -> R.string.weather_cloudy
    code == 45 || code == 48 -> R.string.weather_fog
    code in 50..67 || code in 80..84 -> R.string.weather_rain
    code in 68..79 || code in 85..90 -> R.string.weather_snow
    code >= 95 -> R.string.weather_thunder
    else -> R.string.weather_cloudy
}

fun WeatherData.conditionRes(): Int = weatherConditionRes(code)

fun weatherIconRes(code: Int, day: Boolean): Int = when {
    code == 0 -> if (day) R.drawable.ic_weather_sun else R.drawable.ic_weather_moon
    code == 1 || code == 2 -> if (day) R.drawable.ic_weather_partly else R.drawable.ic_weather_cloud
    code == 3 -> R.drawable.ic_weather_cloud
    code == 45 || code == 48 -> R.drawable.ic_weather_fog
    code in 50..67 || code in 80..84 -> R.drawable.ic_weather_rain
    code in 68..79 || code in 85..90 -> R.drawable.ic_weather_snow
    code >= 95 -> R.drawable.ic_weather_thunder
    else -> R.drawable.ic_weather_cloud
}

fun WeatherData.iconRes(): Int = weatherIconRes(code, day)

fun formatWeatherTemperature(value: Int): String = (if (value > 0) "+" else "") + value + "°"
