package com.gathin.phonehome

import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.GridPaging
import com.gathin.phonehome.data.model.GridPlacement
import com.gathin.phonehome.data.model.HomeAppWidget
import com.gathin.phonehome.data.model.HomeItem
import org.junit.Assert.assertEquals
import org.junit.Test

class GridPagingTest {

    private fun gap(i: Int) = HomeItem.Gap("gap-$i")
    private fun largeFolder() = HomeItem.Folder(FolderData("f1", "Папка", listOf("a", "b"), large = true))
    private fun smallFolder() = HomeItem.Folder(FolderData("f2", "Папка", listOf("a")))

    @Test
    fun largeFolderConsumesFourCells() {
        assertEquals(4, GridPaging.weight(largeFolder()))
        assertEquals(1, GridPaging.weight(smallFolder()))
        assertEquals(1, GridPaging.weight(gap(0)))
    }

    private fun widget(id: Int, cols: Int, rows: Int) =
        HomeItem.AppWidget(HomeAppWidget(id, "pkg/.Provider", cols, rows))

    @Test
    fun widgetSpansConsumeCells() {
        assertEquals(4, GridPaging.weight(widget(1, 2, 2)))
        assertEquals(4, GridPaging.weight(widget(2, 4, 1)))
        assertEquals(8, GridPaging.weight(widget(3, 4, 2)))
    }

    @Test
    fun halfWidthWidgetSharesRowWithTwoIcons() {
        val items = listOf(gap(0), gap(1), widget(1, 2, 1), gap(2), gap(3))
        val placements = GridPaging.placements(items, columns = 4, rows = 2)
        val w = placements.first { it.index == 2 }
        assertEquals(2, w.column)
        assertEquals(0, w.row)
        assertEquals(2, w.colSpan)
        assertEquals(1, w.rowSpan)
        val after = placements.first { it.index == 3 }
        assertEquals(0, after.column)
        assertEquals(1, after.row)
    }

    @Test
    fun tallWidgetMovesToNextPageWhenNoRoom() {
        val fullPage = (0 until 4).map { gap(it) } + (10 until 16).map { gap(it) } + widget(2, 4, 2)
        val ranges = GridPaging.pageRanges(fullPage, columns = 4, rows = 4)
        assertEquals(2, ranges.size)
        assertEquals(0..9, ranges[0])
        assertEquals(10..10, ranges[1])
    }

    @Test
    fun packsRegularItemsIntoPages() {
        val items = (0 until 8).map { gap(it) }
        val ranges = GridPaging.pageRanges(items, columns = 4, rows = 2)
        assertEquals(1, ranges.size)
        assertEquals(0..7, ranges[0])
    }

    @Test
    fun largeFolderPushedToNextPageWhenNoRoom() {
        val items = (0 until 6).map { gap(it) } + largeFolder()
        val ranges = GridPaging.pageRanges(items, columns = 4, rows = 2)
        assertEquals(2, ranges.size)
        assertEquals(0..5, ranges[0])
        assertEquals(6..6, ranges[1])
    }

    @Test
    fun largeFolderAfterFullRowMovesToNextPage() {
        val items = (0 until 4).map { gap(it) } + largeFolder() + (10 until 14).map { gap(it) }
        val ranges = GridPaging.pageRanges(items, columns = 4, rows = 2)
        assertEquals(2, ranges.size)
        assertEquals(0..3, ranges[0])
        assertEquals(4..8, ranges[1])
    }

    @Test
    fun fourAppsFitInTwoRowsBesideLargeFolder() {
        val items = listOf(largeFolder()) + (0 until 4).map { gap(it) }
        val ranges = GridPaging.pageRanges(items, columns = 4, rows = 2)
        assertEquals(1, ranges.size)
        assertEquals(0..4, ranges[0])
        val placements = GridPaging.placements(items, columns = 4, rows = 2)
        assertEquals(
            listOf(
                GridPlacement(index = 0, column = 0, row = 0, colSpan = 2, rowSpan = 2),
                GridPlacement(index = 1, column = 2, row = 0, colSpan = 1, rowSpan = 1),
                GridPlacement(index = 2, column = 3, row = 0, colSpan = 1, rowSpan = 1),
                GridPlacement(index = 3, column = 2, row = 1, colSpan = 1, rowSpan = 1),
                GridPlacement(index = 4, column = 3, row = 1, colSpan = 1, rowSpan = 1)
            ),
            placements
        )
    }

    @Test
    fun largeFolderUsesFreeTwoByTwoAreaBetweenApps() {
        val items = listOf(gap(0), gap(1), largeFolder(), gap(2), gap(3))
        val placements = GridPaging.placements(items, columns = 4, rows = 2)
        assertEquals(5, placements.size)
        assertEquals(GridPlacement(0, 0, 0, 1, 1), placements[0])
        assertEquals(GridPlacement(1, 1, 0, 1, 1), placements[1])
        assertEquals(GridPlacement(2, 2, 0, 2, 2), placements[2])
        assertEquals(GridPlacement(3, 0, 1, 1, 1), placements[3])
        assertEquals(GridPlacement(4, 1, 1, 1, 1), placements[4])
    }

    @Test
    fun largeFolderFallsBackToOneCellOnTinyGrid() {
        val placements = GridPaging.placements(listOf(largeFolder()), columns = 1, rows = 1)
        assertEquals(listOf(GridPlacement(0, 0, 0, 1, 1)), placements)
    }

    @Test
    fun laterPagesUseFullRowsWhenFirstPageHasWidget() {
        // First page: 4 columns x 2 rows = 8 cells; later pages: 4 x 4 = 16 cells.
        val items = (0 until 26).map { gap(it) }
        val ranges = GridPaging.pageRanges(items, columns = 4, firstRows = 2, otherRows = 4)
        assertEquals(3, ranges.size)
        assertEquals(0..7, ranges[0])
        assertEquals(8..23, ranges[1])
        assertEquals(24..25, ranges[2])
    }

    @Test
    fun sameRowsKeepsOldPagingBehaviour() {
        val items = (0 until 20).map { gap(it) }
        assertEquals(
            GridPaging.pageRanges(items, columns = 4, rows = 3),
            GridPaging.pageRanges(items, columns = 4, firstRows = 3, otherRows = 3)
        )
    }

    @Test
    fun fitRowsCountsGapsBetweenRows() {
        // Five 98dp rows with 8dp gaps need 522dp, so 489dp only fits four rows.
        assertEquals(4, GridPaging.fitRows(489f, 98f, 8f))
        assertEquals(1, GridPaging.fitRows(98f, 98f, 8f))
        assertEquals(2, GridPaging.fitRows(204f, 98f, 8f))
        assertEquals(6, GridPaging.fitRows(679f, 98f, 8f))
        assertEquals(1, GridPaging.fitRows(1f, 98f, 8f))
    }

    @Test
    fun largeFolderOnLaterPageUsesFullRows() {
        // First page (2 rows x 4 cols) takes 6 icons, next page starts with a 2x2 folder that
        // only fits because later pages have 4 rows.
        val items = (0 until 6).map { gap(it) } + largeFolder() + (10 until 20).map { gap(it) }
        val ranges = GridPaging.pageRanges(items, columns = 4, firstRows = 2, otherRows = 4)
        assertEquals(0..5, ranges[0])
        assertEquals(6, ranges[1].first)
    }
}
