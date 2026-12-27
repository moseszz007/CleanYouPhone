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
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import com.gathin.phonehome.data.model.AppAliasPolicy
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
            val preferred = preferredAliases(pm)
            val entries = resolved.mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                val pkg = activity.packageName ?: return@mapNotNull null
                if (pkg == appContext.packageName) return@mapNotNull null
                Entry(pkg, activity.name, info)
            }
            val chosen = AppAliasPolicy.pickOnePerPackage(
                items = entries,
                packageName = { it.packageName },
                activityName = { it.activityName },
                preferredActivity = preferred
            )
            val result = ArrayList<AppInfo>(chosen.size)
            for (entry in chosen) {
                val info = entry.info
                val label = info.loadLabel(pm).toString()
                val appInfo = info.activityInfo?.applicationInfo
                val system = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                result.add(
                    AppInfo(
                        entry.packageName,
                        entry.activityName,
                        label,
                        icon(pm, info, "${entry.packageName}/${entry.activityName}"),
                        system
                    )
                )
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

    private data class Entry(
        val packageName: String,
        val activityName: String,
        val info: android.content.pm.ResolveInfo
    )

    /**
     * When a package exports several launcher aliases (e.g. Phone and Contacts in the
     * same APK), prefer the alias that handles the default dial intent so the Phone
     * icon keeps its handset icon and label instead of being replaced by Contacts.
     */
    private fun preferredAliases(pm: PackageManager): Map<String, Set<String>> {
        return try {
            val dial = Intent(Intent.ACTION_DIAL)
            val resolver = pm.resolveActivity(dial, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
            val pkg = resolver?.packageName ?: return emptyMap()
            val names = linkedSetOf<String>()
            resolver.name?.let { if (it.isNotBlank()) names += it }
            pm.queryIntentActivities(dial, PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { it.activityInfo }
                .filter { it.packageName == pkg }
                .forEach { ai -> if (ai.name.isNotBlank()) names += ai.name }
            if (names.isEmpty()) emptyMap() else mapOf(pkg to names)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AppRepository", "dialer alias lookup failed", e)
            emptyMap()
        }
    }

    private fun icon(pm: PackageManager, info: android.content.pm.ResolveInfo, key: String): ImageBitmap {
        iconCache.get(key)?.let { return it }
        val bitmap = try {
            val drawable = info.loadIcon(pm)
            drawable.toBitmap(128, 128, Bitmap.Config.ARGB_8888).asImageBitmap()
        } catch (e: Exception) {
            Log.e("AppRepository", "icon failed for $key", e)
            val bmp = createBitmap(96, 96)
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