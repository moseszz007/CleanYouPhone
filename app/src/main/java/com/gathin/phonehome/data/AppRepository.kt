package com.gathin.phonehome.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.gathin.phonehome.data.model.AppAliasPolicy
import com.gathin.phonehome.ui.components.AppIconCache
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
    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    /** True once the first package scan finished (an empty list is still a finished scan). */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()
    private var refreshJob: Job? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            if (intent?.getBooleanExtra(Intent.EXTRA_REPLACING, false) == true) return
            if (!pkg.isNullOrBlank()) {
                AppIconCache.evictPackage(pkg)
            }
            refresh()
        }
    }

    private val localeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_LOCALE_CHANGED) refresh(immediate = true)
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
        // App labels (loadLabel) are snapshotted at scan time: rescan when the system language changes.
        ContextCompat.registerReceiver(
            appContext, localeReceiver,
            IntentFilter(Intent.ACTION_LOCALE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED
        )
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
            _loaded.value = true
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
                        packageName = entry.packageName,
                        activityName = entry.activityName,
                        label = label,
                        isSystem = system,
                        category = appInfo?.category ?: 0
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

    fun close() {
        refreshJob?.cancel()
        scope.cancel()
        AppIconCache.clear()
        try {
            appContext.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
        }
        try {
            appContext.unregisterReceiver(localeReceiver)
        } catch (_: IllegalArgumentException) {
        }
    }
}