package com.gathin.phonehome

import com.gathin.phonehome.data.model.FolderPreview
import com.gathin.phonehome.data.model.FolderPreviewSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPreviewTest {

    @Test
    fun smallFoldersUseTwoColumns() {
        assertEquals(FolderPreviewSpec(2, 1, 1, 0), FolderPreview.spec(1))
        assertEquals(FolderPreviewSpec(2, 1, 2, 0), FolderPreview.spec(2))
        assertEquals(FolderPreviewSpec(2, 2, 3, 0), FolderPreview.spec(3))
        assertEquals(FolderPreviewSpec(2, 2, 4, 0), FolderPreview.spec(4))
    }

    @Test
    fun fiveToNineUseThreeColumns() {
        assertEquals(FolderPreviewSpec(3, 2, 5, 0), FolderPreview.spec(5))
        assertEquals(FolderPreviewSpec(3, 2, 6, 0), FolderPreview.spec(6))
        assertEquals(FolderPreviewSpec(3, 3, 7, 0), FolderPreview.spec(7))
        assertEquals(FolderPreviewSpec(3, 3, 9, 0), FolderPreview.spec(9))
    }

    @Test
    fun ninePlusShowsOverflow() {
        assertEquals(FolderPreviewSpec(3, 3, 9, 1), FolderPreview.spec(10))
        assertEquals(FolderPreviewSpec(3, 3, 9, 3), FolderPreview.spec(12))
        assertEquals(FolderPreviewSpec(3, 3, 9, 21), FolderPreview.spec(30))
    }

    @Test
    fun emptyFolder() {
        assertEquals(FolderPreviewSpec(2, 0, 0, 0), FolderPreview.spec(0))
        assertEquals(FolderPreviewSpec(2, 0, 0, 0), FolderPreview.spec(-5))
    }
}
