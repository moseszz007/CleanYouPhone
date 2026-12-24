package com.gathin.phonehome.data.model

object GridPaging {
    fun weight(item: HomeItem): Int = if (item is HomeItem.Folder && item.folder.large) 4 else 1

    /** Splits items into pages by occupied grid cells; a large folder takes a 2x2 block (4 cells). */
    fun pageRanges(items: List<HomeItem>, columns: Int, rows: Int): List<IntRange> {
        val capacity = (columns * rows).coerceAtLeast(1)
        if (items.isEmpty()) return emptyList()
        val ranges = mutableListOf<IntRange>()
        var start = 0
        while (start < items.size) {
            var units = 0
            var end = start
            while (end < items.size) {
                val w = weight(items[end])
                if (end > start && units + w > capacity) break
                units += w
                end++
            }
            if (end == start) end = start + 1
            ranges += start until end
            start = end
        }
        return ranges
    }
}
