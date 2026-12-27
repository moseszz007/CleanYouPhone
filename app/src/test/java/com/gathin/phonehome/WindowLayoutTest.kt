package com.gathin.phonehome

import com.gathin.phonehome.data.model.WindowLayout
import com.gathin.phonehome.data.model.WindowSizeClass
import org.junit.Assert.assertEquals
import org.junit.Test

class WindowLayoutTest {

    @Test
    fun sizeClasses() {
        assertEquals(WindowSizeClass.COMPACT, WindowLayout.sizeClass(599))
        assertEquals(WindowSizeClass.MEDIUM, WindowLayout.sizeClass(600))
        assertEquals(WindowSizeClass.MEDIUM, WindowLayout.sizeClass(839))
        assertEquals(WindowSizeClass.EXPANDED, WindowLayout.sizeClass(840))
    }

    @Test
    fun phonePortraitKeepsCurrentColumns() {
        val grid4 = WindowLayout.home(smallestWidthDp = 400, windowWidthDp = 400f, landscape = false, gridSetting = 0)
        assertEquals(4, grid4.columns)
        assertEquals(0, grid4.sidePanelWidthDp)
        assertEquals(WindowSizeClass.COMPACT, grid4.sizeClass)
        assertEquals(0, grid4.contentMaxWidthDp)
        assertEquals(2, grid4.wallpaperColumns)

        val grid5 = WindowLayout.home(400, 400f, landscape = false, gridSetting = 5)
        assertEquals(5, grid5.columns)
    }

    @Test
    fun phoneLandscapeKeepsCurrentColumns() {
        val grid4 = WindowLayout.home(smallestWidthDp = 400, windowWidthDp = 800f, landscape = true, gridSetting = 4)
        assertEquals(7, grid4.columns)
        assertEquals(260, grid4.sidePanelWidthDp)
        assertEquals(WindowSizeClass.COMPACT, grid4.sizeClass)
        assertEquals(4, grid4.wallpaperColumns)
        assertEquals(0, grid4.contentMaxWidthDp)

        val grid5 = WindowLayout.home(400, 800f, landscape = true, gridSetting = 5)
        assertEquals(8, grid5.columns)
    }

    @Test
    fun tabletPortraitGetsMoreColumnsAndBoundedContent() {
        val spec = WindowLayout.home(smallestWidthDp = 800, windowWidthDp = 800f, landscape = false, gridSetting = 4)
        assertEquals(WindowSizeClass.MEDIUM, spec.sizeClass)
        assertEquals(7, spec.columns)
        assertEquals(0, spec.sidePanelWidthDp)
        assertEquals(7, spec.drawerColumns)
        assertEquals(4, spec.wallpaperColumns)
        assertEquals(720, spec.contentMaxWidthDp)
        assertEquals(820, spec.dashboardMaxWidthDp)

        val grid5 = WindowLayout.home(800, 800f, landscape = false, gridSetting = 5)
        assertEquals(8, grid5.columns)
    }

    @Test
    fun tabletLandscapeUsesWideSidePanelAndAdaptiveColumns() {
        val spec = WindowLayout.home(smallestWidthDp = 800, windowWidthDp = 1280f, landscape = true, gridSetting = 4)
        assertEquals(WindowSizeClass.MEDIUM, spec.sizeClass)
        assertEquals(9, spec.columns)
        assertEquals(320, spec.sidePanelWidthDp)
        assertEquals(8, spec.drawerColumns)
        assertEquals(6, spec.wallpaperColumns)
        assertEquals(720, spec.contentMaxWidthDp)

        val grid5 = WindowLayout.home(800, 1280f, landscape = true, gridSetting = 5)
        assertEquals(10, grid5.columns)
    }

    @Test
    fun largeTabletColumnsAreCapped() {
        val spec = WindowLayout.home(1200, 1600f, landscape = true, gridSetting = 5)
        assertEquals(12, spec.columns)
        assertEquals(WindowSizeClass.EXPANDED, spec.sizeClass)
        assertEquals(320, spec.sidePanelWidthDp)
        assertEquals(6, spec.wallpaperColumns)
    }

    @Test
    fun narrowSplitWindowOnTabletFallsBackToCompactLayout() {
        val spec = WindowLayout.home(smallestWidthDp = 800, windowWidthDp = 400f, landscape = false, gridSetting = 5)
        assertEquals(WindowSizeClass.COMPACT, spec.sizeClass)
        assertEquals(5, spec.columns)
        assertEquals(0, spec.contentMaxWidthDp)
        assertEquals(0, spec.dashboardMaxWidthDp)
    }

    @Test
    fun verySmallWindowIsClamped() {
        val spec = WindowLayout.home(smallestWidthDp = 320, windowWidthDp = 0f, landscape = false, gridSetting = 0)
        assertEquals(4, spec.columns)
        assertEquals(0, spec.sidePanelWidthDp)
        assertEquals(4, spec.drawerColumns)
    }
}
