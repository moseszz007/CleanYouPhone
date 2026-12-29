package com.gathin.phonehome.access

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.gathin.phonehome.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Accessibility service:
 *  - "double tap on empty home area to lock screen" (global actions);
 *  - "copy layout from the stock launcher": while import is requested and another home
 *    launcher is in the foreground, reads its accessibility tree page by page (with automatic
 *    swipes and folder opening), stores the result and brings CleanYouPhone back to apply it.
 */
class LockAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var capturing = false
    private var lastCaptureAttemptAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (capturing) return
        if (pkg == packageName) return
        if (!LayoutImport.isActive(this)) return
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastCaptureAttemptAt < 1200L) return
        val homes = LayoutImport.otherHomePackages(this)
        if (pkg !in homes) return
        lastCaptureAttemptAt = now
        capturing = true
        scope.launch {
            try {
                captureLayout(pkg)
            } catch (_: Exception) {
                LayoutImport.setActive(this@LockAccessibilityService, false)
            } finally {
                capturing = false
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun captureLayout(stockPackage: String) {
        val dm = resources.displayMetrics
        val sw = dm.widthPixels.toFloat()
        val sh = dm.heightPixels.toFloat()
        val installedLabels = installedAppLabels()
        val pages = ArrayList<LayoutImportPage>()
        val dockLabels = ArrayList<String>()
        val signatures = HashSet<String>()

        for (pageIndex in 0 until 8) {
            delay(700)
            val root = rootInActiveWindow ?: break
            if (root.packageName?.toString() != stockPackage) break

            val raw = collectPageNodes(root, stockPackage, sw, sh, installedLabels)
            if (raw.isEmpty()) break
            val sig = raw.map { it.label }.sorted().joinToString("|")
            if (sig in signatures) break
            signatures += sig

            // Read folder contents by opening each candidate folder briefly.
            for (item in raw) {
                if (!item.isFolder) continue
                val inside = captureFolderApps(item, stockPackage, sw, sh, installedLabels)
                if (inside.isNotEmpty()) {
                    item.folderApps.addAll(inside)
                } else {
                    item.isFolder = false
                }
            }

            raw.filter { it.centerY > sh * 0.84f }.forEach { d ->
                if (d.label.isNotBlank() && d.label !in dockLabels) dockLabels += d.label
            }
            val grid = raw.filter { it.centerY <= sh * 0.84f }
            if (grid.isNotEmpty()) {
                pages += buildPage(grid, sw, sh, installedLabels)
            }
            if (pageIndex < 7) {
                swipeLeft(sw, sh)
            }
        }

        if (pages.isEmpty()) {
            LayoutImport.setActive(this, false)
            return
        }
        LayoutImport.saveResult(
            this,
            LayoutImportResult(
                stockPackage = stockPackage,
                pages = pages,
                dockLabels = dockLabels.take(5)
            )
        )
        // Bring CleanYouPhone to the front so the imported layout is applied immediately.
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            )
        }
    }

    private data class RawItem(
        val label: String,
        val cx: Float,
        val cy: Float,
        val centerY: Float,
        val width: Float,
        var isFolder: Boolean,
        val bounds: Rect,
        val folderApps: MutableList<String> = ArrayList()
    )

    private fun installedAppLabels(): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pm = packageManager
        val list = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())
        return list.mapNotNull { runCatching { it.loadLabel(pm).toString() }.getOrNull() }
            .map { normalizeLabel(it) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    private fun normalizeLabel(value: String): String =
        value.lowercase().replace('ё', 'е').replace(Regex("\\s+"), " ").trim()

    private fun collectPageNodes(
        root: AccessibilityNodeInfo,
        stockPackage: String,
        sw: Float,
        sh: Float,
        installedLabels: Set<String>
    ): List<RawItem> {
        val result = LinkedHashMap<String, RawItem>()
        val rect = Rect()
        fun visit(node: AccessibilityNodeInfo, depth: Int) {
            if (depth > 30) return
            if (node.packageName?.toString() == stockPackage) {
                val label = (node.contentDescription?.toString()?.trim().orEmpty().ifEmpty {
                    node.text?.toString()?.trim().orEmpty()
                })
                if (label.isNotEmpty() && (node.isClickable || node.isLongClickable)) {
                    node.getBoundsInScreen(rect)
                    val w = rect.width().toFloat()
                    val h = rect.height().toFloat()
                    if (w in sw * 0.075f..sw * 0.6f && h in sh * 0.03f..sh * 0.25f) {
                        val cx = rect.exactCenterX()
                        val cy = rect.exactCenterY()
                        val key = "${(rect.left / 12)}_${(rect.top / 12)}_${(rect.right / 12)}_${(rect.bottom / 12)}"
                        if (key !in result) {
                            val norm = normalizeLabel(stripFolderSuffix(label))
                            val lower = label.lowercase()
                            val isFolder = lower.contains("папк") || lower.contains("folder") ||
                                norm !in installedLabels
                            result[key] = RawItem(
                                label = stripFolderSuffix(label),
                                cx = cx,
                                cy = cy,
                                centerY = cy,
                                width = w,
                                isFolder = isFolder,
                                bounds = Rect(rect)
                            )
                        }
                    }
                }
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                visit(child, depth + 1)
            }
        }
        visit(root, 0)
        return result.values.toList()
    }

    private fun stripFolderSuffix(raw: String): String {
        var s = raw.trim()
        s = s.replace(Regex("(?i)^(папка|folder|folder:)[:\\s-]+"), "")
        s = s.replace(Regex("(?i),?\\s*(приложений|apps?|items?)\\s*[:\\-]?\\s*\\d+.*$"), "")
        s = s.replace(Regex("^[«\"']+|[»\"']+$"), "")
        return s.trim().ifEmpty { raw.trim() }
    }

    private suspend fun captureFolderApps(
        folder: RawItem,
        stockPackage: String,
        sw: Float,
        sh: Float,
        installedLabels: Set<String>
    ): List<String> {
        tap(folder.cx, folder.cy)
        delay(750)
        val root = rootInActiveWindow
        val apps = LinkedHashSet<String>()
        if (root != null) {
            val rect = Rect()
            fun visit(node: AccessibilityNodeInfo, depth: Int) {
                if (depth > 30) return
                if (node.packageName?.toString() == stockPackage) {
                    val label = (node.contentDescription?.toString()?.trim().orEmpty().ifEmpty {
                        node.text?.toString()?.trim().orEmpty()
                    })
                    if (label.isNotEmpty() && (node.isClickable || node.isLongClickable)) {
                        node.getBoundsInScreen(rect)
                        val w = rect.width().toFloat()
                        val h = rect.height().toFloat()
                        if (w in sw * 0.04f..sw * 0.4f && h in sh * 0.02f..sh * 0.18f) {
                            val norm = normalizeLabel(label)
                            if (norm != normalizeLabel(folder.label) &&
                                norm in installedLabels && label.length < 80
                            ) {
                                apps += label
                            }
                        }
                    }
                }
                for (i in 0 until node.childCount) {
                    node.getChild(i)?.let { visit(it, depth + 1) }
                }
            }
            visit(root, 0)
        }
        performGlobalAction(GLOBAL_ACTION_BACK)
        delay(500)
        return apps.toList()
    }

    private fun buildPage(
        items: List<RawItem>,
        sw: Float,
        sh: Float,
        installedLabels: Set<String>
    ): LayoutImportPage {
        val medianW = items.map { it.width }.sorted().let { it[it.size / 2] }.coerceAtLeast(1f)
        val colTol = sw * 0.05f
        val rowTol = sh * 0.035f
        val xs = clusterCenters(items.map { it.cx }, colTol)
        val ys = clusterCenters(items.map { it.cy }, rowTol)
        val cols = xs.size.coerceIn(1, 6)
        val rows = ys.size.coerceIn(1, 8)
        fun nearest(list: List<Float>, value: Float): Int {
            var best = 0
            var bestDist = Float.MAX_VALUE
            for (i in list.indices) {
                val d = abs(list[i] - value)
                if (d < bestDist) {
                    bestDist = d
                    best = i
                }
            }
            return best
        }
        data class Cell(val row: Int, val col: Int, val item: RawItem)
        val cells = ArrayList<Cell>()
        for (item in items) {
            val col = nearest(xs, item.cx).coerceIn(0, cols - 1)
            val row = nearest(ys, item.cy).coerceIn(0, rows - 1)
            item.isFolder = item.isFolder && item.folderApps.isNotEmpty()
            val large = item.isFolder && item.width > medianW * 1.45f
            cells += Cell(row, col, item)
        }
        val snapshot = cells.map { Triple(it.row, it.col, it.item.isFolder && it.item.width > medianW * 1.45f) }
        val occupied = Array(rows) { BooleanArray(cols) }
        val origin = Array(rows) { arrayOfNulls<RawItem>(cols) }
        for ((row, col, isLarge) in snapshot) {
            val item = cells.firstOrNull { it.row == row && it.col == col }?.item ?: continue
            if (occupied[row][col]) continue
            origin[row][col] = item
            occupied[row][col] = true
            if (isLarge) {
                if (col + 1 < cols && !occupied[row][col + 1]) occupied[row][col + 1] = true
                if (row + 1 < rows && !occupied[row + 1][col]) occupied[row + 1][col] = true
                if (row + 1 < rows && col + 1 < cols && !occupied[row + 1][col + 1]) occupied[row + 1][col + 1] = true
            }
        }
        val tokens = ArrayList<LayoutImportItem>()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val item = origin[r][c]
                if (item != null) {
                    val large = item.isFolder && item.width > medianW * 1.45f
                    if (item.isFolder && item.folderApps.isNotEmpty()) {
                        tokens += LayoutImportItem(
                            kind = "folder",
                            label = item.label,
                            packages = item.folderApps.toList(),
                            large = large
                        )
                    } else {
                        tokens += LayoutImportItem(kind = "app", label = item.label)
                    }
                } else if (!occupied[r][c]) {
                    tokens += LayoutImportItem(kind = "gap")
                }
            }
        }
        return LayoutImportPage(rows = rows, cols = cols, items = tokens)
    }

    private fun clusterCenters(values: List<Float>, tolerance: Float): List<Float> {
        if (values.isEmpty()) return emptyList()
        val sorted = values.sorted()
        val result = ArrayList<Float>()
        var sum = sorted[0]
        var count = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] - (sum / count) <= tolerance) {
                sum += sorted[i]
                count++
            } else {
                result += sum / count
                sum = sorted[i]
                count = 1
            }
        }
        result += sum / count
        return result.sorted().distinctBy { (it / tolerance).toInt() }
            .let { centroids ->
                // merge centroids closer than tolerance again after averaging
                val merged = ArrayList<Float>()
                for (c in centroids) {
                    if (merged.isNotEmpty() && abs(merged.last() - c) <= tolerance) {
                        merged[merged.size - 1] = (merged.last() + c) / 2f
                    } else {
                        merged += c
                    }
                }
                merged
            }
    }

    private fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 60))
            .build()
        runCatching { dispatchGesture(gesture, null, null) }
    }

    private fun swipeLeft(sw: Float, sh: Float) {
        val path = Path().apply {
            moveTo(sw * 0.86f, sh * 0.5f)
            lineTo(sw * 0.14f, sh * 0.5f)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 250))
            .build()
        runCatching { dispatchGesture(gesture, null, null) }
    }

    companion object {
        @Volatile
        private var instance: LockAccessibilityService? = null

        fun isConnected(): Boolean = instance != null

        fun lockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < 28) return false
            val service = instance ?: return false
            return try {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } catch (e: Exception) {
                false
            }
        }

        fun expandNotifications(): Boolean = perform(GLOBAL_ACTION_NOTIFICATIONS)

        fun expandQuickSettings(): Boolean = perform(GLOBAL_ACTION_QUICK_SETTINGS)

        private fun perform(action: Int): Boolean {
            val service = instance ?: return false
            return try {
                service.performGlobalAction(action)
            } catch (e: Exception) {
                false
            }
        }
    }
}
