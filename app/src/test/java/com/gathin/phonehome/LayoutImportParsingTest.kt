package com.gathin.phonehome

import com.gathin.phonehome.access.LayoutImportParsing
import com.gathin.phonehome.access.LayoutImportParsing.Box
import com.gathin.phonehome.access.LayoutImportParsing.ParsedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutImportParsingTest {

    private fun installed(vararg labels: String): Set<String> =
        labels.map { LayoutImportParsing.normalizeLabel(it) }.toSet()

    @Test
    fun folderNamesAreParsedFromStockDescriptions() {
        val purchases = "Папка «Покупки» (объектов: 9)"
        assertTrue(LayoutImportParsing.isFolderDesc(purchases))
        assertEquals("Покупки", LayoutImportParsing.folderName(purchases))
        assertEquals(9, LayoutImportParsing.folderCountHint(purchases))
        assertFalse(LayoutImportParsing.folderNeedsOpen(purchases))

        val utilities = "Папка «Утилиты» (объектов: 9 или больше)"
        assertEquals("Утилиты", LayoutImportParsing.folderName(utilities))
        assertTrue(LayoutImportParsing.folderNeedsOpen(utilities))

        assertEquals("Tools", LayoutImportParsing.folderName("Folder: Tools (5)"))
        assertNull(LayoutImportParsing.folderName("OZON"))
        assertFalse(LayoutImportParsing.isFolderDesc("В приложении Haylou Fun 1 уведомление"))
    }

    @Test
    fun appLabelsIgnoreBadgesAndNotificationAnnouncements() {
        val set = installed("Haylou Fun", "Acode", "OZON", "maxim")
        assertEquals(
            "Haylou Fun",
            LayoutImportParsing.appLabel(
                "Haylou Fun",
                "В приложении Haylou Fun 1 уведомление",
                set
            )
        )
        assertEquals("Acode", LayoutImportParsing.appLabel("● Acode   ", "Acode", set))
        assertEquals("OZON", LayoutImportParsing.appLabel("", "OZON", set))
        assertEquals("maxim", LayoutImportParsing.coreLabel("maxim ??"))
        assertEquals(LayoutImportParsing.normalizeLabel("Ёлка"), LayoutImportParsing.normalizeLabel("елка"))
    }

    private fun page1Items(scale: Int = 1): List<ParsedItem> {
        fun box(l: Int, t: Int, r: Int, b: Int) = Box(l * scale, t * scale, r * scale, b * scale)
        return listOf(
            ParsedItem("folder", "Покупки", listOf("OZON"), box(42, 757, 540, 1295)),
            ParsedItem("app", "Nine", box = box(540, 757, 789, 1026)),
            ParsedItem("app", "Aladdin 2FA", box = box(789, 757, 1038, 1026)),
            ParsedItem("app", "Voice", box = box(540, 1026, 789, 1295)),
            ParsedItem("app", "AIMP", box = box(789, 1026, 1038, 1295)),
            ParsedItem("folder", "Банки", listOf("Zank"), box(42, 1295, 291, 1564)),
            ParsedItem("app", "Zank Remote", box = box(291, 1295, 540, 1564)),
            ParsedItem("app", "DeepSeek", box = box(540, 1295, 789, 1564)),
            ParsedItem("app", "MeeTube", box = box(789, 1295, 1038, 1564)),
            ParsedItem("app", "Море карт", box = box(42, 1564, 291, 1833)),
            ParsedItem("app", "MAX", box = box(291, 1564, 540, 1833)),
            ParsedItem("app", "FMPLAY", box = box(540, 1564, 789, 1833))
        )
    }

    @Test
    fun pageWithTwoByTwoFolderAndGapIsReconstructedRowMajor() {
        val page = LayoutImportParsing.buildPage(page1Items())
        assertEquals(4, page.cols)
        assertEquals(4, page.rows)
        assertEquals(13, page.cells.size)
        val first = page.cells[0]
        assertEquals("folder", first.kind)
        assertEquals("Покупки", first.label)
        assertTrue(first.large)
        assertEquals("Nine", page.cells[1].label)
        assertEquals("Aladdin 2FA", page.cells[2].label)
        assertEquals("Voice", page.cells[3].label)
        assertEquals("AIMP", page.cells[4].label)
        val banks = page.cells[5]
        assertEquals("folder", banks.kind)
        assertEquals("Банки", banks.label)
        assertFalse(banks.large)
        // Empty last cell must be preserved as a gap.
        assertEquals("gap", page.cells.last().kind)
        assertEquals(1, page.cells.count { it.kind == "gap" })
    }

    @Test
    fun gridGeometryIsDensityIndependent() {
        val normal = LayoutImportParsing.buildPage(page1Items(scale = 1))
        val scaled = LayoutImportParsing.buildPage(page1Items(scale = 3))
        assertEquals(normal.rows, scaled.rows)
        assertEquals(normal.cols, scaled.cols)
        assertEquals(normal.cells.map { it.kind to it.label }, scaled.cells.map { it.kind to it.label })
        assertEquals(normal.cells.map { it.large }, scaled.cells.map { it.large })
    }

    @Test
    fun pageWithLeadingGapKeepsGapBeforeIcons() {
        // Page 3 style: last row has an empty first cell, then three apps.
        fun app(label: String, l: Int, t: Int) = ParsedItem("app", label, box = Box(l, t, l + 249, t + 269))
        val items = ArrayList<ParsedItem>()
        val lefts = listOf(42, 291, 540, 789)
        for (row in 0 until 5) {
            lefts.forEachIndexed { col, left ->
                items += app("app-$row-$col", left, 219 + row * 269)
            }
        }
        listOf(1, 2, 3).forEach { col ->
            items += app("bottom-$col", lefts[col], 219 + 5 * 269)
        }
        val page = LayoutImportParsing.buildPage(items)
        assertEquals(6, page.rows)
        assertEquals(4, page.cols)
        assertEquals("gap", page.cells[20].kind)
        assertEquals("bottom-1", page.cells[21].label)
        assertEquals("bottom-3", page.cells[23].label)
    }
}
