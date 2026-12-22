package com.gathin.phonehome.data

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Process
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppShortcut(
    val id: String,
    val label: String,
    val icon: ImageBitmap?
)

class ShortcutRepository(context: Context) {
    private val appContext = context.applicationContext
    private val launcherApps =
        appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps

    suspend fun load(packageName: String): List<AppShortcut> = withContext(Dispatchers.IO) {
        if (!canRead()) return@withContext emptyList()
        try {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            val shortcuts = launcherApps.getShortcuts(query, Process.myUserHandle())
                ?: return@withContext emptyList()
            shortcuts.asSequence()
                .filter { it.isEnabled }
                .map { info ->
                    val label = info.shortLabel?.toString()?.takeIf { it.isNotBlank() }
                        ?: info.longLabel?.toString().orEmpty()
                    val icon = runCatching {
                        launcherApps.getShortcutIconDrawable(
                            info,
                            appContext.resources.displayMetrics.densityDpi
                        )?.toBitmap(48, 48)?.asImageBitmap()
                    }.getOrNull()
                    AppShortcut(info.id, label, icon)
                }
                .filter { it.label.isNotBlank() }
                .take(4)
                .toList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("ShortcutRepo", "load failed", e)
            emptyList()
        }
    }

    fun launch(packageName: String, shortcutId: String): Boolean {
        return runCatching {
            launcherApps.startShortcut(
                packageName,
                shortcutId,
                null,
                null,
                Process.myUserHandle()
            )
            Log.d("ShortcutRepo", "started $packageName/$shortcutId")
            true
        }.onFailure {
            Log.e("ShortcutRepo", "failed $packageName/$shortcutId", it)
        }.getOrDefault(false)
    }

    private fun canRead(): Boolean =
        runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)
}
