package com.gathin.phonehome.data.model

/** Position of an item inside one home page, measured in grid cells. */
data class GridPlacement(
    val index: Int,
    val column: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int
)

/** Items that fit on one page and the number of source items consumed. */
data class PageLayout(
    val placements: List<GridPlacement>,
    val consumed: Int
)

object GridPaging {
    fun colSpan(item: HomeItem): Int = when (item) {
        is HomeItem.Folder -> if (item.folder.large) 2 else 1
        is HomeItem.AppWidget -> item.widget.colSpan.coerceIn(1, 4)
        else -> 1
    }

    fun rowSpan(item: HomeItem): Int = when (item) {
        is HomeItem.Folder -> if (item.folder.large) 2 else 1
        is HomeItem.AppWidget -> item.widget.rowSpan.coerceIn(1, 4)
        else -> 1
    }

    fun weight(item: HomeItem): Int = colSpan(item) * rowSpan(item)

    /**
     * Packs items into a [columns] x [rows] grid starting at [start].
     * A large folder occupies a real 2x2 block, so regular icons can use the two
     * remaining columns in both rows beside it. If the next item cannot fit in
     * the free space the page ends and that item starts the next page.
     */
    fun layout(items: List<HomeItem>, start: Int, columns: Int, rows: Int): PageLayout {
        val cols = columns.coerceAtLeast(1)
        val rws = rows.coerceAtLeast(1)
        val occupied = BooleanArray(cols * rws)
        val placements = ArrayList<GridPlacement>()
        var index = start
        while (index < items.size) {
            val item = items[index]
            val cs = colSpan(item).coerceAtMost(cols)
            val rs = rowSpan(item).coerceAtMost(rws)
            var foundRow = -1
            var foundCol = -1
            pack@ for (r in 0..(rws - rs)) {
                for (c in 0..(cols - cs)) {
                    var free = true
                    for (rr in r until r + rs) {
                        for (cc in c until c + cs) {
                            if (occupied[rr * cols + cc]) {
                                free = false
                                break
                            }
                        }
                        if (!free) break
                    }
                    if (free) {
                        foundRow = r
                        foundCol = c
                        break@pack
                    }
                }
            }
            if (foundRow < 0) break
            for (rr in foundRow until foundRow + rs) {
                for (cc in foundCol until foundCol + cs) {
                    occupied[rr * cols + cc] = true
                }
            }
            placements += GridPlacement(
                index = index - start,
                column = foundCol,
                row = foundRow,
                colSpan = cs,
                rowSpan = rs
            )
            index++
        }
        return PageLayout(placements, index - start)
    }

    /**
     * How many rows of height [rowStep] fit into [available] height when there is a [gap]
     * between neighbouring rows. Rows are laid out from the top, so the last row needs no gap.
     */
    fun fitRows(available: Float, rowStep: Float, gap: Float): Int {
        if (available <= 0f || rowStep <= 0f) return 1
        val step = rowStep + gap.coerceAtLeast(0f)
        return if (step <= 0f) 1 else ((available + gap.coerceAtLeast(0f)) / step).toInt().coerceAtLeast(1)
    }

    /** Placements for a single page (all [items] are assumed to belong to that page). */
    fun placements(items: List<HomeItem>, columns: Int, rows: Int): List<GridPlacement> =
        layout(items, 0, columns, rows).placements

    /** Splits items into pages by occupied grid cells; a large folder takes a 2x2 block (4 cells). */
    fun pageRanges(items: List<HomeItem>, columns: Int, rows: Int): List<IntRange> =
        pageRanges(items, columns, rows, rows)

    /**
     * Like [pageRanges], but the first page has [firstRows] rows (the built-in clock/weather
     * widget sits above it) while every later page uses the full [otherRows] rows.
     */
    fun pageRanges(
        items: List<HomeItem>,
        columns: Int,
        firstRows: Int,
        otherRows: Int
    ): List<IntRange> {
        if (items.isEmpty()) return emptyList()
        val ranges = mutableListOf<IntRange>()
        var start = 0
        var pageIndex = 0
        while (start < items.size) {
            val page = layout(items, start, columns, if (pageIndex == 0) firstRows else otherRows)
            val consumed = page.consumed.coerceAtLeast(1)
            ranges += start until (start + consumed)
            start += consumed
            pageIndex++
        }
        return ranges
    }
}
