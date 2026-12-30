package com.gathin.phonehome.access

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.widget.Toast
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.gathin.phonehome.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
            } catch (e: Exception) {
                android.util.Log.e(TAG, "layout capture failed for $pkg", e)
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

    private data class RawItem(
        val label: String,
        val box: LayoutImportParsing.Box,
        val isFolder: Boolean,
        val folderApps: MutableList<String> = ArrayList(),
        var needOpen: Boolean = false,
        val countHint: Int? = null,
        val folderDesc: String = ""
    ) {
        val centerX: Float get() = box.centerX
        val centerY: Float get() = box.centerY
    }

    private suspend fun captureLayout(stockPackage: String) {
        val dm = resources.displayMetrics
        val sw = dm.widthPixels.toFloat()
        val sh = dm.heightPixels.toFloat()
        val installedLabels = installedAppLabels()
        val pages = ArrayList<LayoutImportPage>()
        val dockLabels = ArrayList<String>()
        val signatures = HashSet<String>()

        // Start from the first page. Some OEM launchers remember the last page even after HOME,
        // so swipe back several times to make sure the capture starts on page 0.
        runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }
        delay(500)
        repeat(5) {
            swipeRight(sw, sh)
            delay(260)
        }
        delay(600)

        for (pageIndex in 0 until 8) {
            runCatching {
                Toast.makeText(
                    applicationContext,
                    getString(com.gathin.phonehome.R.string.layout_import_progress_page, pageIndex + 1),
                    Toast.LENGTH_SHORT
                ).show()
            }
            val root = rootInActiveWindow ?: run {
                android.util.Log.i(TAG, "page ${pageIndex + 1}: no active window, stop")
                null
            } ?: break
            if (root.packageName?.toString() != stockPackage) {
                android.util.Log.i(TAG, "page ${pageIndex + 1}: active window ${root.packageName}, stop")
                break
            }

            // A single bad page or folder must never abort the whole capture: keep what we have
            // and log the failure (capture used to fail silently and drop all pages).
            try {
                val raw = collectPageNodes(root, stockPackage, sw, sh, installedLabels)
                android.util.Log.i(TAG, "page ${pageIndex + 1}: ${raw.size} items")
                if (raw.isEmpty()) break
                val sig = raw.joinToString("|") { item ->
                    item.label + ":" + item.folderApps.sorted().joinToString(",")
                }
                if (sig in signatures) break
                signatures += sig

                val dock = raw.filter { it.centerY > sh * 0.84f }
                val pageGrid = raw.filter { it.centerY <= sh * 0.84f }
                dock.forEach { d ->
                    if (d.label.isNotBlank() && d.label !in dockLabels) dockLabels += d.label
                }

                // Open only folders whose content is not fully exposed in the home preview.
                for (item in pageGrid) {
                    if (!item.isFolder) continue
                    val hint = item.countHint
                    if (item.needOpen || item.folderApps.isEmpty() ||
                        (hint != null && item.folderApps.size < hint)
                    ) {
                        val inside = try {
                            captureFolderApps(item, stockPackage, sw, sh, installedLabels)
                        } catch (e: Exception) {
                            android.util.Log.e(TAG, "folder '${item.label}' failed", e)
                            // Close a possibly opened folder before continuing with the page.
                            runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }
                            delay(400)
                            emptyList()
                        }
                        android.util.Log.i(
                            TAG,
                            "folder '${item.label}': mini=${item.folderApps.size} hint=$hint inside=${inside.size}"
                        )
                        if (inside.isNotEmpty()) {
                            item.folderApps.clear()
                            item.folderApps.addAll(inside)
                        }
                    }
                }

                if (pageGrid.isNotEmpty()) {
                    val parsed = pageGrid.map { item ->
                        LayoutImportParsing.ParsedItem(
                            kind = if (item.isFolder) "folder" else "app",
                            label = item.label,
                            packages = item.folderApps.toList(),
                            box = item.box
                        )
                    }
                    val parsedPage = LayoutImportParsing.buildPage(parsed)
                    if (parsedPage.cells.isNotEmpty()) {
                        pages += LayoutImportPage(
                            rows = parsedPage.rows,
                            cols = parsedPage.cols,
                            items = parsedPage.cells.map { cell ->
                                LayoutImportItem(
                                    kind = cell.kind,
                                    label = cell.label,
                                    packages = cell.packages,
                                    large = cell.large
                                )
                            }
                        )
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e(TAG, "page ${pageIndex + 1} failed", e)
                runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }
                delay(400)
            }
            if (pageIndex < 7) {
                swipeLeft(sw, sh)
                delay(450)
            }
        }

        if (pages.isEmpty()) {
            android.util.Log.i(TAG, "no pages captured, abort")
            LayoutImport.setActive(this, false)
            return
        }
        android.util.Log.i(TAG, "captured ${pages.size} pages, dock=${dockLabels.size}")
        LayoutImport.saveResult(
            this,
            LayoutImportResult(
                stockPackage = stockPackage,
                pages = pages,
                dockLabels = dockLabels.take(5)
            )
        )
        // Bring CleanYouPhone to the front so the imported layout is applied immediately.
        val started = runCatching {
            startActivity(
                Intent(this, MainActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            )
        }
        android.util.Log.i(TAG, "bring launcher to front: ${started.isSuccess}")
    }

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
            .map { LayoutImportParsing.normalizeLabel(it) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    private fun collectPageNodes(
        root: AccessibilityNodeInfo,
        stockPackage: String,
        sw: Float,
        sh: Float,
        installedLabels: Set<String>
    ): List<RawItem> {
        val result = ArrayList<RawItem>()
        val seenKeys = HashSet<String>()
        val rect = Rect()

        fun withinNodeBounds(node: AccessibilityNodeInfo, box: Rect): Boolean {
            // A node counted as a page item must be a leaf-like cell, not a full-screen container.
            val w = box.width().toFloat()
            val h = box.height().toFloat()
            return w in sw * 0.15f..sw * 0.55f && h in sh * 0.06f..sh * 0.30f
        }

        fun folderChildLabels(folderNode: AccessibilityNodeInfo, folderLabel: String): MutableList<String> {
            val apps = LinkedHashSet<String>()
            val folderNorm = LayoutImportParsing.normalizeLabel(folderLabel)
            fun scan(node: AccessibilityNodeInfo, depth: Int) {
                if (depth > 12) return
                if (node.packageName?.toString() != stockPackage) return
                if (!node.isVisibleToUser) return
                val label = LayoutImportParsing.appLabel(
                    node.text?.toString(),
                    node.contentDescription?.toString(),
                    installedLabels
                )
                if (label != null) {
                    val norm = LayoutImportParsing.normalizeLabel(label)
                    if (norm != folderNorm && norm in installedLabels) apps += label
                }
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    scan(child, depth + 1)
                }
            }
            for (i in 0 until folderNode.childCount) {
                val child = folderNode.getChild(i) ?: continue
                scan(child, 0)
            }
            return apps.toMutableList()
        }

        fun visit(node: AccessibilityNodeInfo, depth: Int) {
            if (depth > 40) return
            if (node.packageName?.toString() != stockPackage) return
            if (!node.isVisibleToUser) return
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            val text = node.text?.toString()?.trim().orEmpty()

            if (LayoutImportParsing.isFolderDesc(desc) && node.isClickable) {
                node.getBoundsInScreen(rect)
                if (withinNodeBounds(node, rect)) {
                    val name = LayoutImportParsing.folderName(desc) ?: return
                    val box = LayoutImportParsing.Box(rect.left, rect.top, rect.right, rect.bottom)
                    val key = "F|${box.left / 8}_${box.top / 8}_${box.right / 8}_${box.bottom / 8}"
                    if (seenKeys.add(key)) {
                        val hint = LayoutImportParsing.folderCountHint(desc)
                        val mini = folderChildLabels(node, name)
                        val needsOpen = LayoutImportParsing.folderNeedsOpen(desc) ||
                            mini.isEmpty() || (hint != null && mini.size < hint)
                        result += RawItem(
                            label = name,
                            box = box,
                            isFolder = true,
                            folderApps = mini,
                            needOpen = needsOpen,
                            countHint = hint,
                            folderDesc = desc
                        )
                    }
                }
                // Never descend into a folder: its mini icons are part of the folder, not page icons.
                return
            }

            if (node.isClickable && (desc.isNotEmpty() || text.isNotEmpty())) {
                val label = LayoutImportParsing.appLabel(text, desc, installedLabels)
                if (label != null) {
                    node.getBoundsInScreen(rect)
                    if (withinNodeBounds(node, rect)) {
                        val box = LayoutImportParsing.Box(rect.left, rect.top, rect.right, rect.bottom)
                        val key = "A|${box.left / 8}_${box.top / 8}_${box.right / 8}_${box.bottom / 8}"
                        if (seenKeys.add(key)) {
                            result += RawItem(label = label, box = box, isFolder = false)
                        }
                        return
                    }
                }
            }

            // Skip content of app widgets: their nodes are not clickable labels and can be huge.
            val cls = node.className?.toString().orEmpty()
            if (cls.contains("AppWidgetHostView", ignoreCase = true)) return

            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                visit(child, depth + 1)
            }
        }

        visit(root, 0)
        return result
    }

    private fun findFolderNodeByDesc(
        node: AccessibilityNodeInfo,
        stockPackage: String,
        folderDesc: String,
        depth: Int = 0
    ): AccessibilityNodeInfo? {
        if (depth > 40) return null
        if (node.packageName?.toString() != stockPackage) return null
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        if (desc == folderDesc && node.isClickable && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            findFolderNodeByDesc(child, stockPackage, folderDesc, depth + 1)?.let { return it }
        }
        return null
    }

    /**
     * Finds the visible folder app grid of the opened stock folder view. Requires the node to be
     * visible on screen so hidden/GONE folder containers on the home layout or other pager pages
     * are ignored.
     */
    private fun findFolderContentNode(
        node: AccessibilityNodeInfo,
        stockPackage: String,
        sw: Float,
        sh: Float,
        depth: Int = 0
    ): AccessibilityNodeInfo? {
        if (depth > 40) return null
        if (node.packageName?.toString() != stockPackage) return null
        val id = node.viewIdResourceName.orEmpty()
        if (id.contains("folder_content")) {
            val r = Rect()
            node.getBoundsInScreen(r)
            if (node.isVisibleToUser && r.width() > 0 && r.height() > 0 &&
                r.right > 0 && r.left < sw.toInt() && r.bottom > 0 && r.top < sh.toInt()
            ) {
                return node
            }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            findFolderContentNode(child, stockPackage, sw, sh, depth + 1)?.let { return it }
        }
        return null
    }

    private suspend fun captureFolderApps(
        folder: RawItem,
        stockPackage: String,
        sw: Float,
        sh: Float,
        installedLabels: Set<String>
    ): List<String> {
        // Prefer the accessibility ACTION_CLICK on the folder node: it is reliable regardless of
        // screen coordinates and does not depend on gesture dispatch reaching the stock launcher.
        val before = rootInActiveWindow
        val node = if (before != null && before.packageName?.toString() == stockPackage && folder.folderDesc.isNotEmpty()) {
            findFolderNodeByDesc(before, stockPackage, folder.folderDesc)
        } else {
            null
        }
        var clicked = false
        if (node != null) {
            runCatching { node.refresh() }
            clicked = runCatching { node.performAction(AccessibilityNodeInfo.ACTION_CLICK) }.getOrDefault(false)
        }
        if (!clicked) {
            tap(folder.centerX, folder.centerY)
        }
        delay(950)
        val root = rootInActiveWindow
        if (root == null || root.packageName?.toString() != stockPackage) {
            // A click opened an app instead of the folder; go back and report no content.
            performGlobalAction(GLOBAL_ACTION_BACK)
            delay(450)
            return emptyList()
        }
        // Scan ONLY the visible app grid inside the opened folder view. The accessibility tree
        // may still contain the home page behind it (flagIncludeNotImportantViews); scanning the
        // whole root would pull home icons into the folder. If no folder grid exists, the folder
        // did not open: report nothing.
        val folderRoot = findFolderContentNode(root, stockPackage, sw, sh) ?: return emptyList()
        val apps = LinkedHashSet<String>()
        val folderNorm = LayoutImportParsing.normalizeLabel(folder.label)
        fun collect(scope: AccessibilityNodeInfo) {
            val rect = Rect()
            fun visit(node: AccessibilityNodeInfo, depth: Int) {
                if (depth > 30) return
                if (node.packageName?.toString() != stockPackage) return
                if (!node.isVisibleToUser) return
                // Only nodes actually on screen: other folder pages of the pager may exist
                // off-screen (or the home page behind) and must not be counted as folder apps.
                node.getBoundsInScreen(rect)
                if (rect.width() <= 0 || rect.height() <= 0) return
                if (rect.right <= 0 || rect.left >= sw.toInt() ||
                    rect.bottom <= 0 || rect.top >= sh.toInt()
                ) return
                val label = LayoutImportParsing.appLabel(
                    node.text?.toString(),
                    node.contentDescription?.toString(),
                    installedLabels
                )
                if (label != null) {
                    val norm = LayoutImportParsing.normalizeLabel(label)
                    if (norm != folderNorm && norm in installedLabels) apps += label
                }
                for (i in 0 until node.childCount) {
                    node.getChild(i)?.let { visit(it, depth + 1) }
                }
            }
            visit(scope, 0)
        }
        collect(folderRoot)
        performGlobalAction(GLOBAL_ACTION_BACK)
        delay(500)
        return apps.toList()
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

    private fun swipeRight(sw: Float, sh: Float) {
        val path = Path().apply {
            moveTo(sw * 0.14f, sh * 0.5f)
            lineTo(sw * 0.86f, sh * 0.5f)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 250))
            .build()
        runCatching { dispatchGesture(gesture, null, null) }
    }

    companion object {
        private const val TAG = "CYPImport"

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

        fun openRecents(): Boolean = perform(GLOBAL_ACTION_RECENTS)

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
