package com.gathin.phonehome.data.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class WallpaperStore(context: Context) {
    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "wallpapers").apply { mkdirs() }
    private val thumbCache = object : LruCache<String, ImageBitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }
    private var backgroundPath: String? = null
    private var backgroundBitmap: ImageBitmap? = null
    private var blurredPath: String? = null
    private var blurredBitmap: ImageBitmap? = null

    suspend fun loadThumb(wallpaper: Wallpaper): ImageBitmap? {
        thumbCache.get(wallpaper.id)?.let { return it }
        val bitmap = withContext(Dispatchers.IO) {
            runCatching { decode(download(wallpaper.thumbUrl), 360) }.getOrNull()
        }
        if (bitmap != null) thumbCache.put(wallpaper.id, bitmap)
        return bitmap
    }

    suspend fun apply(wallpaper: Wallpaper): File? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = download(wallpaper.fullUrl)
            val file = File(dir, "${wallpaper.id}.jpg")
            file.writeBytes(bytes)
            file
        }.getOrNull()
    }

    suspend fun loadBackground(path: String): ImageBitmap? {
        if (backgroundPath == path && backgroundBitmap != null) return backgroundBitmap
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists()) return@runCatching null
                decode(file.readBytes(), 1600)
            }.getOrNull()
        }
        if (bitmap != null) {
            backgroundPath = path
            backgroundBitmap = bitmap
        }
        return bitmap
    }

    suspend fun loadBlurredBackground(path: String): ImageBitmap? {
        if (blurredPath == path && blurredBitmap != null) return blurredBitmap
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists()) return@runCatching null
                val bytes = file.readBytes()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 720 || bounds.outHeight / sample > 720) {
                    sample *= 2
                }
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                    ?: return@runCatching null
                val targetWidth = 360
                val targetHeight = (decoded.height * targetWidth.toFloat() / decoded.width)
                    .toInt()
                    .coerceIn(1, 1200)
                val scaled = Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true)
                if (scaled !== decoded) decoded.recycle()
                val blurred = blur(scaled, 10)
                scaled.recycle()
                blurred.asImageBitmap()
            }.getOrNull()
        }
        if (bitmap != null) {
            blurredPath = path
            blurredBitmap = bitmap
        }
        return bitmap
    }

    fun clearCache() {
        backgroundPath = null
        backgroundBitmap = null
        blurredPath = null
        blurredBitmap = null
    }

    fun clearOld(keepId: String?) {
        dir.listFiles()?.forEach { file ->
            if (keepId == null || file.name != "$keepId.jpg") file.delete()
        }
        if (keepId == null) clearCache()
    }

    private fun blur(source: Bitmap, radius: Int): Bitmap {
        val width = source.width
        val height = source.height
        val input = IntArray(width * height)
        source.getPixels(input, 0, width, 0, 0, width, height)
        var current = input
        repeat(3) {
            current = boxBlurHorizontal(current, width, height, radius)
            current = boxBlurVertical(current, width, height, radius)
        }
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        result.setPixels(current, 0, width, 0, 0, width, height)
        return result
    }

    private fun boxBlurHorizontal(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
        val output = IntArray(pixels.size)
        val diameter = radius * 2 + 1
        for (y in 0 until height) {
            val row = y * width
            var r = 0
            var g = 0
            var b = 0
            for (x in -radius..radius) {
                val px = pixels[row + x.coerceIn(0, width - 1)]
                r += (px shr 16) and 0xFF
                g += (px shr 8) and 0xFF
                b += px and 0xFF
            }
            for (x in 0 until width) {
                output[row + x] = (0xFF shl 24) or ((r / diameter) shl 16) or ((g / diameter) shl 8) or (b / diameter)
                val remove = pixels[row + (x - radius).coerceIn(0, width - 1)]
                val add = pixels[row + (x + radius + 1).coerceIn(0, width - 1)]
                r += ((add shr 16) and 0xFF) - ((remove shr 16) and 0xFF)
                g += ((add shr 8) and 0xFF) - ((remove shr 8) and 0xFF)
                b += (add and 0xFF) - (remove and 0xFF)
            }
        }
        return output
    }

    private fun boxBlurVertical(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
        val output = IntArray(pixels.size)
        val diameter = radius * 2 + 1
        for (x in 0 until width) {
            var r = 0
            var g = 0
            var b = 0
            for (y in -radius..radius) {
                val px = pixels[y.coerceIn(0, height - 1) * width + x]
                r += (px shr 16) and 0xFF
                g += (px shr 8) and 0xFF
                b += px and 0xFF
            }
            for (y in 0 until height) {
                output[y * width + x] = (0xFF shl 24) or ((r / diameter) shl 16) or ((g / diameter) shl 8) or (b / diameter)
                val remove = pixels[(y - radius).coerceIn(0, height - 1) * width + x]
                val add = pixels[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                r += ((add shr 16) and 0xFF) - ((remove shr 16) and 0xFF)
                g += ((add shr 8) and 0xFF) - ((remove shr 8) and 0xFF)
                b += (add and 0xFF) - (remove and 0xFF)
            }
        }
        return output
    }

    private fun download(url: String): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "CleanPhone/1.0 (Android launcher)")
        }
        try {
            if (connection.responseCode != 200) error("HTTP ${connection.responseCode}")
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    private fun decode(bytes: ByteArray, maxSize: Int): ImageBitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxSize * 2 || bounds.outHeight / sample > maxSize * 2) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        return bitmap.asImageBitmap()
    }
}
