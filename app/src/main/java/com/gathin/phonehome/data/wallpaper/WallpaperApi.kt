package com.gathin.phonehome.data.wallpaper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WallpaperPage(val items: List<Wallpaper>, val seed: String?, val lastPage: Int)

object WallpaperApi {
    private const val BASE = "https://wallhaven.cc/api/v1/search"

    suspend fun search(category: WallpaperCategory, page: Int, seed: String? = null): WallpaperPage = withContext(Dispatchers.IO) {
        val params = StringBuilder("purity=100&atleast=1920x1080&page=$page")
        if (category == WallpaperCategory.RANDOM) {
            params.append("&sorting=random")
            seed?.let { params.append("&seed=").append(it) }
        } else {
            params.append("&sorting=toplist&topRange=1M")
            category.query?.let { params.append("&q=").append(URLEncoder.encode(it, "UTF-8")) }
            category.categories?.let { params.append("&categories=").append(it) }
        }
        val connection = (URL("$BASE?$params").openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "CleanPhone/1.0 (Android launcher)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code != 200) error("Wallhaven HTTP $code")
            if (connection.contentLengthLong > 8_000_000) error("response too large")
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            val meta = root.optJSONObject("meta")
            val seedResult = meta?.optString("seed")?.takeIf { it.isNotBlank() && it != "null" }
            val lastPage = meta?.optInt("last_page", page) ?: page
            val data = root.getJSONArray("data")
            val items = buildList {
                for (i in 0 until data.length()) {
                    val item = data.getJSONObject(i)
                    val id = item.optString("id")
                    val full = item.optString("path")
                    val thumb = item.optJSONObject("thumbs")?.optString("large")?.takeIf { it.isNotBlank() } ?: full
                    if (id.isNotBlank() && id.all { it.isLetterOrDigit() } && full.isNotBlank()) {
                        add(Wallpaper(id, thumb, full, item.optJSONArray("colors")?.optString(0)))
                    }
                }
            }
            WallpaperPage(items, seedResult, lastPage)
        } finally {
            connection.disconnect()
        }
    }
}
