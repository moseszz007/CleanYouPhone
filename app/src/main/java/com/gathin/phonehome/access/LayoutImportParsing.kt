package com.gathin.phonehome.access

import kotlin.math.roundToInt

/**
 * Pure parsing/geometry helpers for copying a layout from another launcher through the
 * accessibility tree. Kept free of Android classes so it can be covered by JVM unit tests.
 */
object LayoutImportParsing {

    data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
        val centerX: Float get() = (left + right) / 2f
        val centerY: Float get() = (top + bottom) / 2f
    }

    /** A top-level item found on a stock launcher page (app, folder or dock icon). */
    data class ParsedItem(
        val kind: String, // "app" | "folder"
        val label: String,
        val packages: List<String> = emptyList(),
        val box: Box
    )

    /** A cell in the reconstructed grid, in row-major order; empty cells are "gap". */
    data class ParsedCell(
        val kind: String, // "app" | "folder" | "gap"
        val label: String = "",
        val packages: List<String> = emptyList(),
        val large: Boolean = false
    )

    data class ParsedPage(
        val rows: Int,
        val cols: Int,
        val cells: List<ParsedCell>
    )

    fun normalizeLabel(value: String): String =
        value.lowercase().replace('ё', 'е').replace(Regex("\\s+"), " ").trim()

    /** Letters and digits only (used as a fallback for labels with emoji/bullets). */
    fun coreLabel(value: String): String {
        val n = normalizeLabel(value)
        val sb = StringBuilder(n.length)
        var i = 0
        while (i < n.length) {
            val cp = n.codePointAt(i)
            if (Character.isLetterOrDigit(cp)) sb.appendCodePoint(cp)
            i += Character.charCount(cp)
        }
        return sb.toString()
    }

    /** Removes leading decorative symbols (notification counters, dots) and normalizes spaces. */
    fun cleanDisplay(value: String): String {
        var s = value.replace(Regex("[\\u00A0\\u2007\\u202F]"), " ").replace(Regex("\\s+"), " ").trim()
        if (s.isEmpty()) return ""
        // Strip a leading bullet / unread marker like "● Acode".
        var start = 0
        while (start < s.length) {
            val cp = s.codePointAt(start)
            if (Character.isLetterOrDigit(cp)) break
            start += Character.charCount(cp)
        }
        if (start > 0 && start < s.length) s = s.substring(start).trim()
        return s
    }

    /**
     * Extracts the app name from a notification announcement such as
     * "В приложении Haylou Fun 1 уведомление" / "In Haylou Fun 1 notification".
     */
    fun appNameFromNotificationText(value: String): String? {
        val patterns = listOf(
            Regex("(?i)^в приложении\\s+(.+?),?\\s+\\d+\\s+уведомлени"),
            Regex("(?i)^in\\s+(.+?),?\\s+\\d+\\s+notifications?"),
            Regex("(?i)^(.+?)\\s*[:\\-]\\s*\\d+\\s+уведомлени"),
            Regex("(?i)^(.+?)\\s*[:\\-]\\s*\\d+\\s+notifications?")
        )
        for (p in patterns) {
            val m = p.find(value.trim()) ?: continue
            val name = cleanDisplay(m.groupValues[1])
            if (name.isNotEmpty()) return name
        }
        return null
    }

    /**
     * Chooses the most reliable visible label of an accessibility node: prefer text/description
     * that matches an installed app label, handling badges and notification announcements.
     */
    fun appLabel(text: String?, desc: String?, installed: Set<String>): String? {
        val rawText = text?.trim().orEmpty()
        val rawDesc = desc?.trim().orEmpty()
        val fromNotification = appNameFromNotificationText(rawDesc)
        val candidates = ArrayList<String>(3)
        if (rawText.isNotEmpty()) candidates += rawText
        if (fromNotification != null) candidates += fromNotification
        if (rawDesc.isNotEmpty()) candidates += rawDesc
        for (candidate in candidates) {
            val cleaned = cleanDisplay(candidate)
            if (cleaned.isEmpty()) continue
            val norm = normalizeLabel(cleaned)
            if (norm in installed) return cleaned
            // Some launchers append a count/badge in the same description.
            val beforeCount = normalizeLabel(cleaned.replace(Regex("\\s*[·•]\\s*\\d+\\s*$"), ""))
            if (beforeCount in installed) return cleanDisplay(beforeCount)
        }
        for (candidate in candidates) {
            val cleaned = cleanDisplay(candidate)
            if (cleaned.length in 1..80) return cleaned
        }
        return null
    }

    /** True when the content description describes a launcher folder. */
    fun isFolderDesc(desc: String?): Boolean {
        val d = desc?.trim().orEmpty()
        if (d.isEmpty()) return false
        if (Regex("(?i)^(папка|folder)\\b").containsMatchIn(d)) return true
        if (Regex("(?i)\\((объектов|объекта|приложений|apps?|items?)\\s*[:\\-]?\\s*\\d").containsMatchIn(d)) return true
        return false
    }

    private val QUOTED = Regex("[«\"“]([^»\"”]+)[»\"”]")

    /** Folder title from "Папка «Покупки» (объектов: 9)" or "Folder: Tools (5)". */
    fun folderName(desc: String?): String? {
        val d = desc?.trim().orEmpty()
        if (!isFolderDesc(d)) return null
        QUOTED.find(d)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        var s = d.replace(Regex("(?i)^(папка|folder)\\s*[:\\-]?\\s*"), "")
        s = s.replace(Regex("(?i)\\s*\\((?:объектов|объекта|приложений|apps?|items?)[^)]*\\)\\s*$"), "")
        s = s.replace(Regex("(?i)\\s*\\(\\s*\\d+\\s*(?:apps?|items?)?\\s*\\)\\s*$"), "")
        s = s.replace(Regex("(?i)\\s*[:\\-]?\\s*\\d+\\s*(приложений|apps?|items?)\\s*$"), "")
        s = s.trim().trim('«', '»', '"', '\'')
        return s.ifEmpty { null }
    }

    /** True when the stock folder view must be opened to see all apps (e.g. "9 или больше"). */
    fun folderNeedsOpen(desc: String?): Boolean {
        val d = desc?.trim().orEmpty()
        return d.contains("или больше", ignoreCase = true) ||
            d.contains("or more", ignoreCase = true) ||
            Regex("\\d+\\s*\\+").containsMatchIn(d)
    }

    /** Number of apps announced in the folder description, if any. */
    fun folderCountHint(desc: String?): Int? {
        val d = desc?.trim().orEmpty()
        val m = Regex("(?i)(?:объектов|объекта|приложений|apps?|items?)\\s*[:\\-]?\\s*(\\d+)").find(d)
        if (m != null) return m.groupValues.getOrNull(1)?.toIntOrNull()
        return Regex("\\([^)]*?(\\d+)[^)]*\\)").find(d)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    /**
     * Reconstructs a page grid from top-level item bounds using cell edges (not centers, since a
     * 2x2 folder's center lies between columns/rows). Returns cells in row-major order with
     * explicit "gap" cells for empty positions and a single "folder" cell for large folders
     * (the home grid places 2x2 folders automatically, so covered cells are skipped).
     */
    fun buildPage(items: List<ParsedItem>): ParsedPage {
        if (items.isEmpty()) return ParsedPage(rows = 1, cols = 1, cells = emptyList())
        val valid = items.filter { it.box.width > 0 && it.box.height > 0 }
        if (valid.isEmpty()) return ParsedPage(rows = 1, cols = 1, cells = emptyList())
        val cellW = valid.minOf { it.box.width }.coerceAtLeast(1)
        val cellH = valid.minOf { it.box.height }.coerceAtLeast(1)
        val gridLeft = valid.minOf { it.box.left }
        val gridTop = valid.minOf { it.box.top }
        val gridRight = valid.maxOf { it.box.right }
        val gridBottom = valid.maxOf { it.box.bottom }
        val cols = ((gridRight - gridLeft).toFloat() / cellW).roundToInt().coerceIn(1, 8)
        val rows = ((gridBottom - gridTop).toFloat() / cellH).roundToInt().coerceIn(1, 12)

        data class Origin(val item: ParsedItem, val colSpan: Int, val rowSpan: Int)
        val origin = arrayOfNulls<Origin>(rows * cols)
        val occupied = BooleanArray(rows * cols)

        // Place larger blocks (2x2 folders) first so they reserve their zone, then single cells.
        val ordered = valid.sortedByDescending { it.box.width.toLong() * it.box.height }
        for (item in ordered) {
            val c0 = ((item.box.left - gridLeft).toFloat() / cellW).roundToInt().coerceIn(0, cols - 1)
            val r0 = ((item.box.top - gridTop).toFloat() / cellH).roundToInt().coerceIn(0, rows - 1)
            val isFolder = item.kind == "folder"
            val sc = if (isFolder) {
                (item.box.width.toFloat() / cellW).roundToInt().coerceIn(1, cols - c0)
            } else 1
            val sr = if (isFolder) {
                (item.box.height.toFloat() / cellH).roundToInt().coerceIn(1, rows - r0)
            } else 1
            if (origin[r0 * cols + c0] != null) continue
            var free = true
            for (rr in r0 until r0 + sr) for (cc in c0 until c0 + sc) {
                if (occupied[rr * cols + cc]) free = false
            }
            if (!free) continue
            // Only folders can span; never let a huge non-folder widget sneak in as a multi-cell app.
            val scFinal = if (isFolder) sc else 1
            val srFinal = if (isFolder) sr else 1
            origin[r0 * cols + c0] = Origin(item, scFinal, srFinal)
            for (rr in r0 until r0 + srFinal) for (cc in c0 until c0 + scFinal) {
                occupied[rr * cols + cc] = true
            }
        }

        val cells = ArrayList<ParsedCell>()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val o = origin[r * cols + c]
                if (o != null) {
                    val large = o.item.kind == "folder" && (o.colSpan >= 2 || o.rowSpan >= 2)
                    cells += ParsedCell(
                        kind = o.item.kind,
                        label = o.item.label,
                        packages = o.item.packages,
                        large = large
                    )
                } else if (!occupied[r * cols + c]) {
                    cells += ParsedCell(kind = "gap")
                }
            }
        }
        return ParsedPage(rows = rows, cols = cols, cells = cells)
    }
}
