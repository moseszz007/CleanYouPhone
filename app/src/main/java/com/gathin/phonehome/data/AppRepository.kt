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
    private val iconCache = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()
    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()
    private var refreshJob: Job? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            if (!pkg.isNullOrBlank()) iconCache.remove(pkg)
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
        ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        refresh(immediate = true)
    }

    fun refresh(immediate: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            if (!immediate) delay(250)
            val loaded = withContext(Dispatchers.IO) { loadApps() }
            _apps.value = loaded
        }
    }

    private fun loadApps(): List<AppInfo> {
        return try {
            val pm = appContext.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = try {
                pm.queryIntentActivities(intent, 0)
            } catch (e: Throwable) {
                Log.e("AppRepository", "queryIntentActivities failed", e)
                emptyList()
            }
            Log.d("AppRepository", "resolved=" + resolved.size)
            val result = ArrayList<AppInfo>(resolved.size)
            for (info in resolved) {
                val activity = info.activityInfo ?: continue
                val pkg = activity.packageName ?: continue
                if (pkg == appContext.packageName) continue
                val label = info.loadLabel(pm).toString()
                val appInfo = activity.applicationInfo
                val system = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                result.add(AppInfo(pkg, activity.name, label, icon(pm, info, pkg), system))
            }
            val collator = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
            result.sortWith { a, b -> collator.compare(a.label, b.label) }
            result
        } catch (e: Throwable) {
            Log.e("AppRepository", "load failed", e)
            emptyList()
        }
    }

    private fun icon(pm: PackageManager, info: android.content.pm.ResolveInfo, pkg: String): ImageBitmap {
        iconCache[pkg]?.let { return it }
        val bitmap = try {
            val drawable = info.loadIcon(pm)
            drawable.toBitmap(128, 128, Bitmap.Config.ARGB_8888).asImageBitmap()
        } catch (e: Throwable) {
            Log.e("AppRepository", "icon failed for $pkg", e)
            val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val color = (0xFF000000.toInt() or (pkg.hashCode() and 0x00FFFFFF))
            canvas.drawColor(color)
            bmp.asImageBitmap()
        }
        iconCache[pkg] = bitmap
        return bitmap
    }

    fun close() {
        refreshJob?.cancel()
        scope.cancel()
        try {
            appContext.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
        }
    }
}