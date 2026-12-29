package com.gathin.phonehome.data

import com.gathin.phonehome.data.model.UpdateCheck
import com.gathin.phonehome.data.model.UpdateUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Manual update check against the latest GitHub release of the launcher. */
object UpdateChecker {
    const val RELEASES_URL = "https://github.com/moseszz007/CleanYouPhone/releases/latest"
    private const val API_URL = "https://api.github.com/repos/moseszz007/CleanYouPhone/releases/latest"

    suspend fun check(currentVersion: String): UpdateUiState = withContext(Dispatchers.IO) {
        val current = UpdateCheck.normalize(currentVersion)
        runCatching {
            val connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CleanYouPhone")
            }
            try {
                if (connection.responseCode !in 200..299) return@runCatching UpdateUiState.Error
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val tag = UpdateCheck.parseTag(body) ?: return@runCatching UpdateUiState.Error
                val url = UpdateCheck.parseUrl(body) ?: RELEASES_URL
                val latest = UpdateCheck.normalize(tag)
                if (UpdateCheck.isNewer(current, latest)) {
                    UpdateUiState.Available(current, latest, url)
                } else {
                    UpdateUiState.UpToDate(current)
                }
            } finally {
                runCatching { connection.disconnect() }
            }
        }.getOrElse { UpdateUiState.Error }
    }
}
