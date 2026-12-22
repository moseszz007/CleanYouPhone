package com.gathin.phonehome.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

class AppRepository(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val iconCache = object : android.util.LruCache<String, ImageBitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }
    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()
    private var refreshJob: Job? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            if (intent?.getBooleanExtra(Intent.EXTRA_REPLACING, false) == true) return
            if (!pkg.isNullOrBlank()) {
                iconCache.snapshot().keys.filter { it.startsWith("$pkg/") }.forEach { iconCache.remove(it) }
            }
            refresh()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refresh(immediate = true)
    }

    fun refresh(immediate: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            if (!immediate) delay(250)
            val loaded = withContext(Dispatchers.IO) { loadApps() }
            if (loaded.isNotEmpty() || _apps.value.isEmpty()) {
                _apps.value = loaded
            }
        }
    }

    private fun loadApps(): List<AppInfo> {
        return try {
            val pm = appContext.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = try {
                pm.queryIntentActivities(intent, 0)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AppRepository", "queryIntentActivities failed", e)
                emptyList()
            }
            val result = ArrayList<AppInfo>(resolved.size)
            for (info in resolved) {
                val activity = info.activityInfo ?: continue
                val pkg = activity.packageName ?: continue
                if (pkg == appContext.packageName) continue
                val label = info.loadLabel(pm).toString()
                val appInfo = activity.applicationInfo
                val system = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                result.add(AppInfo(pkg, activity.name, label, icon(pm, info, "$pkg/${activity.name}"), system))
            }
            val collator = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
            result.sortWith { a, b -> collator.compare(a.label, b.label) }
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AppRepository", "load failed", e)
            emptyList()
        }
    }

    private fun icon(pm: PackageManager, info: android.content.pm.ResolveInfo, key: String): ImageBitmap {
        iconCache.get(key)?.let { return it }
        val bitmap = try {
            val drawable = info.loadIcon(pm)
            drawable.toBitmap(128, 128, Bitmap.Config.ARGB_8888).asImageBitmap()
        } catch (e: Exception) {
            Log.e("AppRepository", "icon failed for $key", e)
            val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val color = (0xFF000000.toInt() or (key.hashCode() and 0x00FFFFFF))
            canvas.drawColor(color)
            bmp.asImageBitmap()
        }
        iconCache.put(key, bitmap)
        return bitmap
    }

    fun close() {
        refreshJob?.cancel()
        scope.cancel()
        iconCache.evictAll()
        try {
            appContext.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
        }
    }
}