package com.gathin.phonehome.data.weather

import android.content.Context
import org.json.JSONArray
import androidx.core.content.edit
import org.json.JSONObject

/** Persists the last successful weather response so it survives process restarts and network failures. */
object WeatherCache {
    private const val PREFS = "weather_cache"
    private const val KEY_PAYLOAD = "payload"

    fun save(context: Context, requestedCity: String, data: WeatherData) {
        runCatching {
            val root = JSONObject()
            root.put("city", data.city)
            root.put("queryCity", requestedCity)
            root.put("temperature", data.temperature)
            root.put("code", data.code)
            root.put("day", data.day)
            root.put("min", data.min)
            root.put("max", data.max)
            data.feelsLike?.let { root.put("feelsLike", it) }
            data.aqi?.let { root.put("aqi", it) }
            val days = JSONArray()
            data.forecast.forEach { day ->
                days.put(
                    JSONObject()
                        .put("date", day.date)
                        .put("code", day.code)
                        .put("min", day.min)
                        .put("max", day.max)
                )
            }
            root.put("forecast", days)
            root.put("savedAt", System.currentTimeMillis())
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit { putString(KEY_PAYLOAD, root.toString()) }
        }
    }

    fun load(context: Context, requestedCity: String): WeatherData? {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PAYLOAD, null)
                ?: return null
            val root = JSONObject(raw)
            val storedQuery = root.optString("queryCity").trim()
            if (!storedQuery.equals(requestedCity.trim(), ignoreCase = true)) return null
            val forecast = mutableListOf<WeatherDay>()
            val days = root.optJSONArray("forecast")
            if (days != null) {
                for (i in 0 until days.length()) {
                    val d = days.optJSONObject(i) ?: continue
                    forecast += WeatherDay(
                        date = d.optString("date"),
                        code = d.optInt("code", 0),
                        min = d.optInt("min", 0),
                        max = d.optInt("max", 0)
                    )
                }
            }
            val feels = if (root.has("feelsLike")) root.optInt("feelsLike") else null
            val aqi = if (root.has("aqi")) root.optInt("aqi") else null
            WeatherData(
                city = root.optString("city"),
                temperature = root.optInt("temperature", 0),
                code = root.optInt("code", 0),
                day = root.optBoolean("day", true),
                min = root.optInt("min", 0),
                max = root.optInt("max", 0),
                forecast = forecast,
                feelsLike = feels,
                aqi = aqi
            )
        }.getOrNull()
    }
}
