package com.gathin.phonehome.access

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Shared state for "copy the layout from the stock launcher" (accessibility based).
 * The accessibility service records pages/folders into filesDir/layout_import.json; the
 * launcher consumes the file on its next resume and applies the layout.
 */
data class LayoutImportItem(
    val kind: String, // "app" | "folder" | "gap"
    val label: String = "",
    val packages: List<String> = emptyList(),
    val large: Boolean = false
)

data class LayoutImportPage(
    val rows: Int,
    val cols: Int,
    val items: List<LayoutImportItem>
)

data class LayoutImportResult(
    val stockPackage: String,
    val pages: List<LayoutImportPage>,
    val dockLabels: List<String>
) {
    fun toJson(): String {
        val root = JSONObject()
        root.put("stockPackage", stockPackage)
        root.put("dock", JSONArray(dockLabels))
        val pagesJson = JSONArray()
        pages.forEach { page ->
            val p = JSONObject()
            p.put("rows", page.rows)
            p.put("cols", page.cols)
            val items = JSONArray()
            page.items.forEach { item ->
                val o = JSONObject()
                o.put("kind", item.kind)
                o.put("label", item.label)
                o.put("packages", JSONArray(item.packages))
                o.put("large", item.large)
                items.put(o)
            }
            p.put("items", items)
            pagesJson.put(p)
        }
        root.put("pages", pagesJson)
        return root.toString()
    }

    companion object {
        fun fromJson(text: String): LayoutImportResult? = runCatching {
            val root = JSONObject(text)
            val pagesJson = root.optJSONArray("pages") ?: return@runCatching null
            val pages = ArrayList<LayoutImportPage>()
            for (i in 0 until pagesJson.length()) {
                val p = pagesJson.optJSONObject(i) ?: continue
                val itemsJson = p.optJSONArray("items") ?: JSONArray()
                val items = ArrayList<LayoutImportItem>()
                for (j in 0 until itemsJson.length()) {
                    val o = itemsJson.optJSONObject(j) ?: continue
                    val pkgs = o.optJSONArray("packages")
                    val list = ArrayList<String>()
                    if (pkgs != null) {
                        for (k in 0 until pkgs.length()) {
                            val s = pkgs.optString(k)
                            if (s.isNotBlank()) list += s
                        }
                    }
                    items += LayoutImportItem(
                        kind = o.optString("kind", "gap"),
                        label = o.optString("label", ""),
                        packages = list,
                        large = o.optBoolean("large", false)
                    )
                }
                pages += LayoutImportPage(
                    rows = p.optInt("rows", 1),
                    cols = p.optInt("cols", 4),
                    items = items
                )
            }
            val dockJson = root.optJSONArray("dock") ?: JSONArray()
            val dock = ArrayList<String>()
            for (i in 0 until dockJson.length()) {
                val s = dockJson.optString(i)
                if (s.isNotBlank()) dock += s
            }
            LayoutImportResult(
                stockPackage = root.optString("stockPackage", ""),
                pages = pages,
                dockLabels = dock
            )
        }.getOrNull()
    }
}

object LayoutImport {
    private const val PREFS = "layout_import"
    private const val KEY_ACTIVE = "active"
    private const val RESULT_FILE = "layout_import.json"

    fun isActive(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ACTIVE, false)

    fun setActive(context: Context, active: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { putBoolean(KEY_ACTIVE, active) }
    }

    fun saveResult(context: Context, result: LayoutImportResult) {
        val json = result.toJson()
        runCatching {
            File(context.applicationContext.filesDir, RESULT_FILE).writeText(json, Charsets.UTF_8)
        }
        // Debug builds keep a copy for diagnostics (readable with `run-as`).
        if ((context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            runCatching {
                File(context.applicationContext.filesDir, "layout_import_debug.json")
                    .writeText(json, Charsets.UTF_8)
            }
        }
        setActive(context, false)
    }

    fun hasResult(context: Context): Boolean =
        File(context.applicationContext.filesDir, RESULT_FILE).exists()

    /** Returns the saved import result (and deletes the file) or null. */
    fun takeResult(context: Context): LayoutImportResult? {
        val result = peekResult(context)
        clearResult(context)
        return result
    }

    /** Reads the saved import result WITHOUT deleting it (so a not-yet-ready launcher can retry). */
    fun peekResult(context: Context): LayoutImportResult? {
        val file = File(context.applicationContext.filesDir, RESULT_FILE)
        if (!file.exists()) return null
        val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return null
        return LayoutImportResult.fromJson(text)
    }

    fun clearResult(context: Context) {
        runCatching { File(context.applicationContext.filesDir, RESULT_FILE).delete() }
    }

    fun discardResult(context: Context) {
        runCatching { File(context.applicationContext.filesDir, RESULT_FILE).delete() }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val expected = ComponentName(
            context,
            LockAccessibilityService::class.java
        ).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) } ||
            enabled.contains(context.packageName, ignoreCase = true)
    }

    /** Installed home launcher packages except CleanYouPhone (stock candidates for capture). */
    fun otherHomePackages(context: Context): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            context.packageManager.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())
        return resolved.mapNotNull { it.activityInfo?.packageName }
            .filter { it != context.packageName }
            .toSet()
    }
}
