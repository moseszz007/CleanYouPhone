package com.gathin.phonehome.ui.components

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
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
    private const val MAX_BYTES = 12 * 1024 * 1024
    private val cache = object : LruCache<String, ImageBitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, value: ImageBitmap) {
        cache.put(key, value)
    }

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

    fun load(context: Context, packageName: String, activityName: String): ImageBitmap? {
        val key = "$packageName/$activityName"
        cache.get(key)?.let { return it }
        val pm = context.packageManager
        val bitmap = try {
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
        if (bitmap != null) cache.put(key, bitmap)
        return bitmap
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
    val key = app.key
    var bitmap by remember(key) { mutableStateOf(AppIconCache.get(key)) }
    LaunchedEffect(key) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.IO) {
                AppIconCache.load(context, app.packageName, app.activityName)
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
