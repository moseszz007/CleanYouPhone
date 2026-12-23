package com.gathin.phonehome.data.wallpaper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WallpaperPage(val items: List<Wallpaper>, val seed: String?, val lastPage: Int)

object WallpaperApi {
    private const val WALLHAVEN_BASE = "https://wallhaven.cc/api/v1/search"
    private const val USER_AGENT = "CleanPhone/1.0 (Android launcher)"

    suspend fun search(
        source: WallpaperSource,
        category: WallpaperCategory,
        page: Int,
        seed: String? = null
    ): WallpaperPage = withContext(Dispatchers.IO) {
        when (source) {
            WallpaperSource.WALLHAVEN -> searchWallhaven(category, page, seed)
            WallpaperSource.UNSPLASH -> searchUnsplash(category, page)
            WallpaperSource.REDDIT -> searchReddit(category, page)
        }
    }

    private fun httpGet(
        url: String,
        userAgent: String = USER_AGENT,
        maxBytes: Long = 8_000_000L,
        connectMs: Int = 15_000,
        readMs: Int = 20_000
    ): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectMs
            readTimeout = readMs
            requestMethod = "GET"
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code != 200) error("HTTP $code")
            if (connection.contentLengthLong > maxBytes) error("response too large")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun searchWallhaven(category: WallpaperCategory, page: Int, seed: String?): WallpaperPage {
        val params = StringBuilder("purity=100&atleast=1920x1080&page=$page")
        if (category == WallpaperCategory.RANDOM) {
            params.append("&sorting=random")
            seed?.let { params.append("&seed=").append(it) }
        } else {
            params.append("&sorting=toplist&topRange=1M")
            category.query?.let { params.append("&q=").append(URLEncoder.encode(it, "UTF-8")) }
            category.categories?.let { params.append("&categories=").append(it) }
        }
        val root = JSONObject(httpGet("$WALLHAVEN_BASE?$params"))
        val meta = root.optJSONObject("meta")
        val seedResult = meta?.optString("seed")?.takeIf { it.isNotBlank() && it != "null" }
        val lastPage = meta?.optInt("last_page", page) ?: page
        val data = root.optJSONArray("data") ?: JSONArray()
        val items = buildList {
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val full = item.optString("path")
                val thumb = item.optJSONObject("thumbs")?.optString("large")?.takeIf { it.isNotBlank() } ?: full
                if (id.isNotBlank() && id.all { it.isLetterOrDigit() } && full.isNotBlank()) {
                    add(Wallpaper(id, thumb, full, item.optJSONArray("colors")?.optString(0)))
                }
            }
        }
        return WallpaperPage(items, seedResult, lastPage)
    }

    private fun searchUnsplash(category: WallpaperCategory, page: Int): WallpaperPage {
        val query = URLEncoder.encode(category.unsplashQuery, "UTF-8")
        val url = "https://unsplash.com/napi/search/photos?query=$query&per_page=24&page=$page&orientation=portrait"
        val root = JSONObject(httpGet(url))
        val results = root.optJSONArray("results") ?: JSONArray()
        val totalPages = root.optInt("total_pages", page).coerceAtLeast(page)
        val items = buildList {
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val rawId = item.optString("id")
                val id = "u" + rawId.filter { it.isLetterOrDigit() }
                val urls = item.optJSONObject("urls") ?: continue
                val full = urls.optString("full").takeIf { it.isNotBlank() }
                    ?: urls.optString("regular").takeIf { it.isNotBlank() }
                    ?: continue
                val thumb = urls.optString("regular").takeIf { it.isNotBlank() } ?: full
                val color = item.optString("color").takeIf { it.isNotBlank() }
                if (id.length > 1 && id.all { it.isLetterOrDigit() }) {
                    add(Wallpaper(id, thumb, full, color))
                }
            }
        }
        return WallpaperPage(items, null, totalPages)
    }

    private fun searchReddit(category: WallpaperCategory, page: Int): WallpaperPage {
        if (page > 1) return WallpaperPage(emptyList(), null, 1)
        val sub = category.redditSub
        val direct = "https://www.reddit.com/r/$sub/top.json?t=month&limit=40&raw_json=1"
        val encoded = URLEncoder.encode(direct, "UTF-8")
        val attempts = listOf(
            direct to "android:com.gathin.phonehome:v1.0 (by /u/CleanPhoneLauncher)",
            "https://api.allorigins.win/raw?url=$encoded" to USER_AGENT,
            "https://api.codetabs.com/v1/proxy?quest=$encoded" to USER_AGENT
        )
        var lastError: Throwable? = null
        var root: JSONObject? = null
        attempts.forEachIndexed { index, (url, agent) ->
            if (root != null) return@forEachIndexed
            val body = try {
                if (index == 0) {
                    httpGet(url, userAgent = agent, connectMs = 8_000, readMs = 10_000)
                } else {
                    httpGet(url, userAgent = agent, connectMs = 4_000, readMs = 6_000)
                }
            } catch (e: Exception) {
                lastError = e
                return@forEachIndexed
            }
            val trimmed = body.trimStart()
            if (!trimmed.startsWith("{")) {
                lastError = IllegalStateException("HTTP ${if (trimmed.startsWith("<")) "blocked" else "error"}")
                return@forEachIndexed
            }
            val parsed = runCatching { JSONObject(trimmed) }.getOrNull()
            if (parsed != null) root = parsed
        }
        val payload = root ?: throw (lastError ?: IllegalStateException("Reddit unavailable"))
        val children = payload.optJSONObject("data")?.optJSONArray("children") ?: JSONArray()
        val seen = mutableSetOf<String>()
        val items = buildList {
            for (i in 0 until children.length()) {
                val d = children.optJSONObject(i)?.optJSONObject("data") ?: continue
                if (d.optBoolean("over_18", false)) continue
                val rawId = d.optString("id")
                val id = "r" + rawId.filter { it.isLetterOrDigit() }
                if (id.length <= 1 || !seen.add(id)) continue
                val preview = d.optJSONObject("preview")
                val images = preview?.optJSONArray("images")
                val image = images?.optJSONObject(0)
                val sourceUrl = image?.optJSONObject("source")?.optString("url")?.replace("&amp;", "&")
                val resolutions = image?.optJSONArray("resolutions")
                var thumb: String? = null
                if (resolutions != null) {
                    var bestWidth = Int.MAX_VALUE
                    for (j in 0 until resolutions.length()) {
                        val res = resolutions.optJSONObject(j) ?: continue
                        val w = res.optInt("width", 0)
                        val u = res.optString("url").replace("&amp;", "&")
                        if (u.isBlank()) continue
                        if (w in 400..800 && w < bestWidth) {
                            bestWidth = w
                            thumb = u
                        }
                    }
                }
                val direct = d.optString("url").replace("&amp;", "&")
                val isImage = d.optString("post_hint") == "image" ||
                    direct.endsWith(".jpg", true) || direct.endsWith(".jpeg", true) || direct.endsWith(".png", true)
                if (!isImage) continue
                val full = sourceUrl?.takeIf { it.isNotBlank() } ?: direct
                if (full.isBlank()) continue
                add(Wallpaper(id, thumb ?: full, full, null))
            }
        }
        return WallpaperPage(items, null, 1)
    }
}
