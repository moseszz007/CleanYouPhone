package com.gathin.phonehome.data.model

/** State of the manual "check for updates" action in launcher settings. */
sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val current: String) : UpdateUiState
    data class Available(val current: String, val latest: String, val url: String) : UpdateUiState
    data object Error : UpdateUiState
}

/**
 * Pure helpers for the GitHub release check: version normalization/comparison and
 * lightweight extraction from the releases API JSON (JVM-testable, no Android deps).
 */
object UpdateCheck {
    private val tagRegex = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"")
    private val urlRegex = Regex("\"html_url\"\\s*:\\s*\"([^\"]+)\"")

    /** "v1.2.37-compose" -> "1.2.37". */
    fun normalize(version: String): String =
        version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore(" ")
            .trim()

    /** Parses "1.2.37" (or "1.2") into a three-part numeric list, or null if malformed. */
    fun parseVersion(version: String): List<Int>? {
        val core = normalize(version)
        if (core.isEmpty()) return null
        val parts = core.split('.')
        if (parts.size < 2 || parts.size > 3) return null
        val numbers = ArrayList<Int>(3)
        for (part in parts) {
            val value = part.toIntOrNull() ?: return null
            if (value < 0) return null
            numbers += value
        }
        while (numbers.size < 3) numbers += 0
        return numbers
    }

    /** True when [latest] is a strictly newer version than [current]. */
    fun isNewer(current: String, latest: String): Boolean {
        val c = parseVersion(current) ?: return false
        val l = parseVersion(latest) ?: return false
        for (i in 0 until 3) {
            if (l[i] != c[i]) return l[i] > c[i]
        }
        return false
    }

    fun parseTag(json: String): String? = tagRegex.find(json)?.groupValues?.getOrNull(1)

    fun parseUrl(json: String): String? = urlRegex.find(json)?.groupValues?.getOrNull(1)
}
