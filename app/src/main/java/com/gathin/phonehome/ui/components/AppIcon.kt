package com.gathin.phonehome.ui.components

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.util.LruCache
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import com.gathin.phonehome.data.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Bounded icon cache. Icons are decoded only when a composable actually shows them and the
 * oldest ones are evicted once the cache exceeds [MAX_BYTES], so paging through the whole app
 * list ("all apps on screens" mode) does not keep every icon bitmap in memory.
 */
object AppIconCache {
    private const val MAX_BYTES = 8 * 1024 * 1024
    private const val LITE_MAX_BYTES = 4 * 1024 * 1024
    @Volatile
    private var cache: LruCache<String, ImageBitmap> = newCache(MAX_BYTES)

    private fun newCache(limit: Int) = object : LruCache<String, ImageBitmap>(limit) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    /** Lite mode (weak devices, senior mode, manual light mode) keeps the icon cache at 4 MB instead of 8 MB. */
    fun setLiteMode(lite: Boolean) {
        val limit = if (lite) LITE_MAX_BYTES else MAX_BYTES
        val current = cache
        if (current.maxSize() == limit) return
        current.evictAll()
        cache = newCache(limit)
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, value: ImageBitmap) {
        cache.put(key, value)
    }

    /** Cache key for the icon of [packageName]/[activityName]; themed entries are tinted per theme colour. */
    fun keyOf(packageName: String, activityName: String, themed: Boolean = false, tint: Int = 0): String =
        if (themed) "$packageName/$activityName#themed-" + java.lang.Integer.toHexString(tint) else "$packageName/$activityName"

    fun evictPackage(packageName: String) {
        val prefix = "$packageName/"
        cache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { cache.remove(it) }
    }

    fun clear() {
        cache.evictAll()
    }

    /** Keeps at most [maxBytes] of icons in memory (used by onTrimMemory while in background). */
    fun trimTo(maxBytes: Int) {
        cache.trimToSize(maxBytes.coerceAtLeast(0))
    }

    /**
     * Loads the icon bitmap. With [themed] = true (Android 13+) the monochrome layer of the adaptive
     * icon is drawn tinted with [tint]; apps without a monochrome layer keep their colour icon.
     */
    fun load(
        context: Context,
        packageName: String,
        activityName: String,
        themed: Boolean = false,
        tint: Int = 0
    ): ImageBitmap? {
        val key = keyOf(packageName, activityName, themed, tint)
        cache.get(key)?.let { return it }
        val bitmap = if (themed && Build.VERSION.SDK_INT >= 33) {
            themedBitmap(context, packageName, activityName, tint)
                ?: loadColored(context, packageName, activityName)
        } else {
            loadColored(context, packageName, activityName)
        }
        if (bitmap != null) cache.put(key, bitmap)
        return bitmap
    }

    private fun loadColored(context: Context, packageName: String, activityName: String): ImageBitmap? {
        val pm = context.packageManager
        return try {
            pm.getActivityIcon(ComponentName(packageName, activityName))
                .toBitmap(128, 128, Bitmap.Config.ARGB_8888)
                .asImageBitmap()
        } catch (e: Exception) {
            try {
                pm.getApplicationIcon(packageName)
                    .toBitmap(128, 128, Bitmap.Config.ARGB_8888)
                    .asImageBitmap()
            } catch (e2: Exception) {
                null
            }
        }
    }

    @RequiresApi(33)
    private fun themedBitmap(context: Context, packageName: String, activityName: String, tint: Int): ImageBitmap? {
        val pm = context.packageManager
        val drawable = try {
            pm.getActivityIcon(ComponentName(packageName, activityName))
        } catch (e: Exception) {
            try {
                pm.getApplicationIcon(packageName)
            } catch (e2: Exception) {
                null
            }
        } ?: return null
        val mono = (drawable as? AdaptiveIconDrawable)?.monochrome ?: return null
        return try {
            // Same bounds/scaling as the regular foreground layer, so themed icons line up with colour ones.
            val themed = AdaptiveIconDrawable(null, mono)
            themed.colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN)
            themed.toBitmap(128, 128, Bitmap.Config.ARGB_8888).asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Draws an app icon, loading/decoding it on demand on the IO dispatcher. While the bitmap is
 * being resolved a soft placeholder keeps the layout stable.
 */
@Composable
fun AppIcon(
    app: AppInfo,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit
) {
    val context = LocalContext.current
    val themed = LocalThemedIcons.current
    val tint = MaterialTheme.colorScheme.onSurface.toArgb()
    val key = AppIconCache.keyOf(app.packageName, app.activityName, themed, tint)
    var bitmap by remember(key) { mutableStateOf(AppIconCache.get(key)) }
    LaunchedEffect(key) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.IO) {
                AppIconCache.load(context, app.packageName, app.activityName, themed = themed, tint = tint)
            }
        }
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
            )
        }
    }
}
