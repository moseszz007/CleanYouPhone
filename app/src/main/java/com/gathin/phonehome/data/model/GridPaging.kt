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
    fun weight(item: HomeItem): Int = if (item is HomeItem.Folder && item.folder.large) 4 else 1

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
            val large = item is HomeItem.Folder && item.folder.large
            val colSpan = if (large && cols >= 2) 2 else 1
            val rowSpan = if (large && rws >= 2) 2 else 1
            var foundRow = -1
            var foundCol = -1
            pack@ for (r in 0..(rws - rowSpan)) {
                for (c in 0..(cols - colSpan)) {
                    var free = true
                    for (rr in r until r + rowSpan) {
                        for (cc in c until c + colSpan) {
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
            for (rr in foundRow until foundRow + rowSpan) {
                for (cc in foundCol until foundCol + colSpan) {
                    occupied[rr * cols + cc] = true
                }
            }
            placements += GridPlacement(
                index = index - start,
                column = foundCol,
                row = foundRow,
                colSpan = colSpan,
                rowSpan = rowSpan
            )
            index++
        }
        return PageLayout(placements, index - start)
    }

    /** Placements for a single page (all [items] are assumed to belong to that page). */
    fun placements(items: List<HomeItem>, columns: Int, rows: Int): List<GridPlacement> =
        layout(items, 0, columns, rows).placements

    /** Splits items into pages by occupied grid cells; a large folder takes a 2x2 block (4 cells). */
    fun pageRanges(items: List<HomeItem>, columns: Int, rows: Int): List<IntRange> {
        if (items.isEmpty()) return emptyList()
        val ranges = mutableListOf<IntRange>()
        var start = 0
        while (start < items.size) {
            val page = layout(items, start, columns, rows)
            val consumed = page.consumed.coerceAtLeast(1)
            ranges += start until (start + consumed)
            start += consumed
        }
        return ranges
    }
}
