package com.gathin.phonehome.data.model

/**
 * Pure ranking of app launch counts for the "Frequently used" section in the app drawer.
 * Stored as a compact string in DataStore: "pkg=count;pkg=count".
 */
object LaunchFrequency {
    const val MAX_TRACKED = 40
    const val MIN_LAUNCHES = 2
    const val SECTION_SIZE = 8
    const val MAX_COUNT = 9999

    fun parse(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, Int>()
        raw.split(';').forEach { entry ->
            val idx = entry.lastIndexOf('=')
            if (idx <= 0) return@forEach
            val pkg = entry.substring(0, idx)
            val count = entry.substring(idx + 1).toIntOrNull() ?: return@forEach
            if (pkg.isNotBlank() && count > 0) result[pkg] = count.coerceAtMost(MAX_COUNT)
        }
        return result
    }

    fun serialize(counts: Map<String, Int>): String =
        counts.entries
            .filter { it.key.isNotBlank() && it.value > 0 }
            .joinToString(";") { "${it.key}=${it.value.coerceAtMost(MAX_COUNT)}" }

    /** Increments the counter, keeping at most [MAX_TRACKED] packages (the least used one is dropped). */
    fun record(counts: Map<String, Int>, packageName: String): Map<String, Int> {
        if (packageName.isBlank()) return counts
        val next = LinkedHashMap(counts)
        next[packageName] = ((next[packageName] ?: 0) + 1).coerceAtMost(MAX_COUNT)
        if (next.size > MAX_TRACKED) {
            val victim = next.entries.filter { it.key != packageName }.minByOrNull { it.value }?.key
            if (victim != null) next.remove(victim)
        }
        return next
    }

    /** Packages with at least [minLaunches] launches, most used first, without [exclude], max [limit]. */
    fun top(
        counts: Map<String, Int>,
        exclude: Set<String> = emptySet(),
        limit: Int = SECTION_SIZE,
        minLaunches: Int = MIN_LAUNCHES
    ): List<String> = counts.entries
        .filter { it.value >= minLaunches && it.key !in exclude }
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(limit.coerceAtLeast(0))
        .map { it.key }
}
