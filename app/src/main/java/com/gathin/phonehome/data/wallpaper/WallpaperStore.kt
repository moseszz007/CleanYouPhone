package com.gathin.phonehome.data.wallpaper

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL

class WallpaperStore(context: Context) {
    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "wallpapers").apply { mkdirs() }

    companion object {
        const val MAX_WALLPAPER_BYTES = 30_000_000L
        private const val SYSTEM_WALLPAPER_KEY = "system"
    }
    private val thumbCache = object : LruCache<String, ImageBitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }
    private data class Cached(val path: String, val bitmap: ImageBitmap, val blurRadius: Int = 0)
    @Volatile private var background: Cached? = null
    @Volatile private var blurred: Cached? = null

    suspend fun loadThumb(wallpaper: Wallpaper): ImageBitmap? {
        thumbCache.get(wallpaper.id)?.let { return it }
        val bitmap = withContext(Dispatchers.IO) {
            try {
                decode(download(wallpaper.thumbUrl, 4_000_000L), 360)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("WallpaperStore", "loadThumb failed", e)
                null
            }
        }
        if (bitmap != null) thumbCache.put(wallpaper.id, bitmap)
        return bitmap
    }

    suspend fun apply(wallpaper: Wallpaper): File? = withContext(Dispatchers.IO) {
        try {
            val bytes = download(wallpaper.fullUrl, 30_000_000L)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            val id = wallpaper.id
            if (id.isBlank() || !id.all { it.isLetterOrDigit() }) return@withContext null
            val file = File(dir, "$id.jpg")
            val tmp = File(dir, "$id.jpg.tmp")
            tmp.writeBytes(bytes)
            if (tmp.renameTo(file)) file else { tmp.delete(); null }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("WallpaperStore", "apply failed", e)
            null
        }
    }

    suspend fun saveLocal(uri: Uri): File? = withContext(Dispatchers.IO) {
        try {
            val id = "local-${System.currentTimeMillis()}"
            val file = File(dir, "$id.jpg")
            val tmp = File(dir, "$id.tmp")
            val input = appContext.contentResolver.openInputStream(uri) ?: return@withContext null
            input.use { src ->
                tmp.outputStream().use { dst ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = src.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_WALLPAPER_BYTES) {
                            tmp.delete()
                            return@withContext null
                        }
                        dst.write(buf, 0, n)
                    }
                }
            }
            if (tmp.length() <= 0L) {
                tmp.delete()
                return@withContext null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tmp.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                tmp.delete()
                return@withContext null
            }
            if (tmp.renameTo(file)) file else {
                tmp.delete()
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("WallpaperStore", "saveLocal failed", e)
            null
        }
    }

    suspend fun loadBackground(path: String): ImageBitmap? {
        background?.takeIf { it.path == path }?.let { return it.bitmap }
        val bitmap = withContext(Dispatchers.IO) {
            try {
                val file = File(path)
                if (!isManagedWallpaper(path) || file.length() > MAX_WALLPAPER_BYTES) return@withContext null
                decode(file.readBytes(), 1600)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("WallpaperStore", "loadBackground failed", e)
                null
            }
        }
        if (bitmap != null) background = Cached(path, bitmap)
        return bitmap
    }

    suspend fun loadBlurredBackground(path: String, radius: Int = 10): ImageBitmap? {
        val blurRadius = radius.coerceIn(1, 32)
        blurred?.takeIf { it.path == path && it.blurRadius == blurRadius }?.let { return it.bitmap }
        val bitmap = withContext(Dispatchers.IO) {
            val decodeBlurred: () -> ImageBitmap? = block@{
                val file = File(path)
                if (!isManagedWallpaper(path) || file.length() > MAX_WALLPAPER_BYTES) return@block null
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
                    ?: return@block null
                val targetWidth = 360
                val targetHeight = (decoded.height * targetWidth.toFloat() / decoded.width)
                    .toInt()
                    .coerceIn(1, 1200)
                val scaled = decoded.scale(targetWidth, targetHeight)
                if (scaled !== decoded) decoded.recycle()
                val blurredBitmap = blur(scaled, blurRadius)
                scaled.recycle()
                blurredBitmap.asImageBitmap()
            }
            try {
                decodeBlurred()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("WallpaperStore", "loadBlurredBackground failed", e)
                null
            }
        }
        if (bitmap != null) blurred = Cached(path, bitmap, blurRadius)
        return bitmap
    }

    /** Only files inside filesDir/wallpapers are valid wallpapers (a restored backup may carry any path). */
    fun isManagedWallpaper(path: String): Boolean = runCatching {
        val file = File(path).canonicalFile
        file.parentFile == dir.canonicalFile && file.isFile
    }.getOrDefault(false)

    /**
     * Decodes the current system wallpaper (static wallpaper or a live wallpaper's static preview), downscaled.
     * The launcher shows the system wallpaper as its default background. If the OS denies the read
     * (SecurityException on newer releases), returns null and the window wallpaper behind the
     * transparent launcher window is used instead.
     */
    @SuppressLint("MissingPermission")
    fun loadSystemWallpaper(): ImageBitmap? = try {
        val wm = WallpaperManager.getInstance(appContext)
        val bitmap = (wm.drawable as? BitmapDrawable)?.bitmap
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) {
            null
        } else {
            val maxSide = maxOf(bitmap.width, bitmap.height)
            if (maxSide > 1600) {
                val scale = 1600f / maxSide
                val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
                val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
                bitmap.scale(w, h).asImageBitmap()
            } else {
                bitmap.asImageBitmap()
            }
        }
    } catch (e: SecurityException) {
        null
    } catch (e: Exception) {
        Log.e("WallpaperStore", "loadSystemWallpaper failed", e)
        null
    }

    /** Blurred drawer backdrop for the system wallpaper (built from the decoded background bitmap). */
    fun loadBlurredSystemBackground(source: ImageBitmap?, radius: Int = 10): ImageBitmap? {
        if (source == null) return null
        val blurRadius = radius.coerceIn(1, 32)
        blurred?.takeIf { it.path == SYSTEM_WALLPAPER_KEY && it.blurRadius == blurRadius }?.let { return it.bitmap }
        val result = try {
            val src = source.asAndroidBitmap()
            val targetWidth = 360
            val targetHeight = (src.height * targetWidth.toFloat() / src.width).toInt().coerceIn(1, 1200)
            val scaled = src.scale(targetWidth, targetHeight)
            val blurredBitmap = blur(scaled, blurRadius)
            if (scaled !== src) scaled.recycle()
            blurredBitmap.asImageBitmap()
        } catch (e: Exception) {
            Log.e("WallpaperStore", "loadBlurredSystemBackground failed", e)
            null
        }
        if (result != null) blurred = Cached(SYSTEM_WALLPAPER_KEY, result, blurRadius)
        return result
    }

    /** Mirrors our wallpaper into the system so Recents/lock screen share the same background. */
    fun setSystemWallpaper(file: File): Boolean = runCatching {
        val wm = WallpaperManager.getInstance(appContext)
        FileInputStream(file).use { input ->
            wm.setStream(input, null, true, WallpaperManager.FLAG_SYSTEM)
        }
        true
    }.getOrDefault(false)

    /** Frees bitmaps that are cheap to rebuild (thumbnails, blurred backdrop; main background only on real pressure). */
    fun trimForBackground(dropBackground: Boolean) {
        thumbCache.evictAll()
        blurred = null
        if (dropBackground) background = null
    }

    fun clearCache() {
        thumbCache.evictAll()
        background = null
        blurred = null
    }

    fun luminance(bitmap: ImageBitmap): Float {
        return try {
            val source = bitmap.asAndroidBitmap()
            val w = 32
            val h = 64
            val scaled = source.scale(w, h)
            val pixels = IntArray(w * h)
            scaled.getPixels(pixels, 0, w, 0, 0, w, h)
            if (scaled !== source) scaled.recycle()
            // Home labels live between the top widget and the dock: measure only that band
            // (22%..82% of the height), so a bright sky above or a dark dock below cannot skew the choice.
            val fromRow = (h * 22) / 100
            val toRow = (h * 82) / 100
            var sum = 0.0
            var count = 0
            for (y in fromRow until toRow) {
                val row = y * w
                for (x in 0 until w) {
                    val p = pixels[row + x]
                    val r = ((p shr 16) and 0xFF) / 255.0
                    val g = ((p shr 8) and 0xFF) / 255.0
                    val b = (p and 0xFF) / 255.0
                    sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                    count++
                }
            }
            (sum / count.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
        } catch (e: Exception) {
            0.5f
        }
    }

    fun clearOld(keepId: String?) {
        val removed = mutableSetOf<String>()
        dir.listFiles()?.forEach { file ->
            if (keepId == null || file.name != "$keepId.jpg") {
                if (file.delete()) removed += file.absolutePath
            }
        }
        val cachedBackground = background
        if (cachedBackground != null && cachedBackground.path in removed) background = null
        val cachedBlurred = blurred
        if (cachedBlurred != null && cachedBlurred.path in removed) blurred = null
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
        val result = createBitmap(width, height)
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

    /** Full-size preview bitmap for the crop screen (gallery wallpaper). */
    suspend fun loadPreview(wallpaper: Wallpaper): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            decode(download(wallpaper.fullUrl, MAX_WALLPAPER_BYTES), 1920)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("WallpaperStore", "loadPreview failed", e)
            null
        }
    }

    /** Preview bitmap of a picked local image (before cropping). */
    suspend fun loadLocalPreview(uri: Uri): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            decodeUriBitmap(uri, 1920)?.asImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("WallpaperStore", "loadLocalPreview failed", e)
            null
        }
    }

    /**
     * Downloads [wallpaper], crops it to the screen [aspect] using [spec] (same geometry as the preview)
     * and stores it as "$id.jpg". Falls back to the uncropped image when [aspect] <= 0.
     */
    suspend fun applyCropped(wallpaper: Wallpaper, aspect: Float, spec: WallpaperCropSpec): File? =
        withContext(Dispatchers.IO) {
            if (aspect <= 0f) return@withContext apply(wallpaper)
            try {
                val id = wallpaper.id
                if (id.isBlank() || !id.all { it.isLetterOrDigit() }) return@withContext null
                val bytes = download(wallpaper.fullUrl, MAX_WALLPAPER_BYTES)
                val bitmap = decodeBitmap(bytes, 2560) ?: return@withContext null
                val result = cropToFile(bitmap, aspect, spec, File(dir, "$id.jpg"))
                bitmap.recycle()
                result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("WallpaperStore", "applyCropped failed", e)
                null
            }
        }

    /** Crops a picked local image to the screen [aspect] and stores it as "local-<ts>.jpg". */
    suspend fun saveLocalCropped(uri: Uri, aspect: Float, spec: WallpaperCropSpec): File? =
        withContext(Dispatchers.IO) {
            if (aspect <= 0f) return@withContext saveLocal(uri)
            try {
                val bitmap = decodeUriBitmap(uri, 2560) ?: return@withContext null
                val id = "local-${System.currentTimeMillis()}"
                val result = cropToFile(bitmap, aspect, spec, File(dir, "$id.jpg"))
                bitmap.recycle()
                result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("WallpaperStore", "saveLocalCropped failed", e)
                null
            }
        }

    private fun cropToFile(bitmap: Bitmap, aspect: Float, spec: WallpaperCropSpec, file: File): File? {
        val rect = WallpaperCrop.cropRect(bitmap.width, bitmap.height, aspect, spec)
        val cropped = Bitmap.createBitmap(bitmap, rect.left, rect.top, rect.width, rect.height)
        val tmp = File(file.parentFile, file.name + ".tmp")
        return try {
            tmp.outputStream().use { out ->
                if (!cropped.compress(Bitmap.CompressFormat.JPEG, 92, out)) return null
            }
            if (tmp.renameTo(file)) file else {
                tmp.delete()
                null
            }
        } finally {
            if (cropped !== bitmap) cropped.recycle()
        }
    }

    private fun decodeBitmap(bytes: ByteArray, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSize * 2 || bounds.outHeight / sample > maxSize * 2) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun decodeUriBitmap(uri: Uri, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSize * 2 || bounds.outHeight / sample > maxSize * 2) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return appContext.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private fun download(url: String, maxBytes: Long): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "android:com.gathin.phonehome:v1.0 (by /u/CleanPhoneLauncher)")
        }
        try {
            if (connection.responseCode != 200) error("HTTP ${connection.responseCode}")
            if (connection.contentLengthLong > maxBytes) error("response too large")
            val output = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) error("response too large")
                    output.write(buffer, 0, read)
                }
            }
            return output.toByteArray()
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
