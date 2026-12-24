package com.gathin.phonehome

import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.GridPaging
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
    fun largeFolderFitsWithFourItemsOnPage() {
        val items = (0 until 4).map { gap(it) } + largeFolder() + (10 until 14).map { gap(it) }
        val ranges = GridPaging.pageRanges(items, columns = 4, rows = 2)
        assertEquals(2, ranges.size)
        assertEquals(0..4, ranges[0])
        assertEquals(5..8, ranges[1])
    }
}
