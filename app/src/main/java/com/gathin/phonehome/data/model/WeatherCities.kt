package com.gathin.phonehome.data.model

/**
 * Pure helpers for the saved weather cities list: order is stable (as saved), the active
 * city is always present, names are de-duplicated case-insensitively and capped at [MAX].
 */
object WeatherCities {
    const val DEFAULT = "Пенза"
    const val MAX = 6
    private const val SEPARATOR = "|"

    fun normalizeCity(city: String): String = city.trim().ifEmpty { DEFAULT }

    fun normalize(active: String, saved: List<String>): List<String> {
        val a = normalizeCity(active)
        val out = ArrayList<String>()
        fun add(name: String) {
            val value = name.trim()
            if (value.isEmpty()) return
            if (out.none { it.equals(value, ignoreCase = true) }) out += value
        }
        for (c in saved) {
            if (out.size >= MAX) break
            add(c)
        }
        if (out.none { it.equals(a, ignoreCase = true) }) {
            if (out.size >= MAX) out.removeAt(out.size - 1)
            out += a
        }
        if (out.isEmpty()) out += a
        return out
    }

    /** Active city followed by the others in saved order. */
    fun ordered(active: String, saved: List<String>): List<String> = normalize(active, saved)

    /** Next city after [active] in the saved order (wraps around); returns [active] for a single city. */
    fun next(active: String, saved: List<String>): String {
        val list = normalize(active, saved)
        if (list.size <= 1) return list.firstOrNull() ?: normalizeCity(active)
        val index = list.indexOfFirst { it.equals(active.trim(), ignoreCase = true) }.coerceAtLeast(0)
        return list[(index + 1) % list.size]
    }

    fun add(active: String, saved: List<String>, city: String): List<String> {
        val value = city.trim()
        if (value.isEmpty()) return normalize(active, saved)
        return normalize(active, normalize(active, saved) + value)
    }

    /** Removes [city]; the active city falls back to the first remaining one. */
    fun remove(active: String, saved: List<String>, city: String): Pair<String, List<String>> {
        val list = normalize(active, saved)
        val remaining = list.filterNot { it.equals(city.trim(), ignoreCase = true) }
        if (remaining.isEmpty()) {
            val fallback = normalizeCity(active)
            return fallback to listOf(fallback)
        }
        val currentActive = normalizeCity(active)
        val newActive = if (currentActive.equals(city.trim(), ignoreCase = true)) remaining.first() else currentActive
        return newActive to remaining
    }

    fun serialize(cities: List<String>): String = cities.joinToString(SEPARATOR)

    fun parse(raw: String?): List<String> =
        raw?.split(SEPARATOR)?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
}
