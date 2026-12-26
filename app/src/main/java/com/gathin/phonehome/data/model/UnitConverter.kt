package com.gathin.phonehome.data.model

import java.util.Locale
import kotlin.math.roundToLong

/** Pure unit converter for the app drawer search ("100 cm to in", "1 kg in lb", "0 c to f"). */
object UnitConverter {

    private data class UnitDef(
        val dimension: String,
        val toBase: Double,
        val display: String
    )

    private val units: Map<String, UnitDef> = buildMap {
        fun add(dimension: String, factor: Double, display: String, vararg names: String) {
            names.forEach { put(it, UnitDef(dimension, factor, display)) }
        }
        // Length (base: metre)
        add("len", 0.001, "mm", "mm", "мм", "миллиметр")
        add("len", 0.01, "cm", "cm", "см", "сантиметр")
        add("len", 1.0, "m", "m", "м", "метр")
        add("len", 1000.0, "km", "km", "км", "километр")
        add("len", 0.0254, "in", "in", "inch", "inches", "дюйм", "дюймы")
        add("len", 0.3048, "ft", "ft", "foot", "feet", "фут", "футы")
        add("len", 0.9144, "yd", "yd", "yard", "ярд")
        add("len", 1609.344, "mi", "mi", "mile", "miles", "миля", "мили")
        // Mass (base: kilogram)
        add("mass", 0.001, "g", "g", "г", "грамм")
        add("mass", 1.0, "kg", "kg", "кг", "килограмм")
        add("mass", 1000.0, "t", "t", "т", "тонна")
        add("mass", 0.028349523125, "oz", "oz", "унция")
        add("mass", 0.45359237, "lb", "lb", "lbs", "pound", "фунт")
        // Data (base: byte)
        add("data", 1.0, "B", "b", "byte", "байт")
        add("data", 1024.0, "KB", "kb", "кб", "килобайт")
        add("data", 1048576.0, "MB", "mb", "мб", "мегабайт")
        add("data", 1073741824.0, "GB", "gb", "гб", "гигабайт")
        // Temperature (base: Celsius, handled specially)
        add("temp", 1.0, "°C", "c", "°c", "ц", "celsius", "цельсий")
        add("temp", 1.0, "°F", "f", "°f", "ф", "fahrenheit", "фаренгейт")
        add("temp", 1.0, "K", "k", "к", "kelvin", "кельвин")
    }

    private val pattern = Regex(
        "^([+-]?\\d+(?:[.,]\\d+)?)\\s*([a-zа-яё°]+)\\s*(?:to|in|в|->|=>|=)\\s*([a-zа-яё°]+)$",
        RegexOption.IGNORE_CASE
    )

    fun convert(query: String): String? {
        val normalized = query.trim().replace(',', '.').lowercase(Locale.ROOT)
        if (normalized.isEmpty() || normalized.length > 40) return null
        val match = pattern.matchEntire(normalized) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val from = units[match.groupValues[2]] ?: return null
        val to = units[match.groupValues[3]] ?: return null
        if (from.dimension != to.dimension) return null
        val result = when (from.dimension) {
            "temp" -> convertTemperature(value, from.display, to.display)
            else -> value * from.toBase / to.toBase
        }
        return formatNumber(result) + " " + to.display
    }

    private fun convertTemperature(value: Double, from: String, to: String): Double {
        val celsius = when (from) {
            "°F" -> (value - 32.0) * 5.0 / 9.0
            "K" -> value - 273.15
            else -> value
        }
        return when (to) {
            "°F" -> celsius * 9.0 / 5.0 + 32.0
            "K" -> celsius + 273.15
            else -> celsius
        }
    }

    private fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        val abs = kotlin.math.abs(value)
        if (abs >= 1e12 || (abs > 0.0 && abs < 0.0001)) {
            return String.format(Locale.US, "%.3e", value)
        }
        val rounded = (value * 100.0).roundToLong() / 100.0
        val text = String.format(Locale.US, "%.2f", rounded)
        return text.trimEnd('0').trimEnd('.')
    }
}
