package com.gathin.phonehome

import com.gathin.phonehome.data.model.WidgetResize
import com.gathin.phonehome.data.model.WidgetResizeLimits
import com.gathin.phonehome.data.model.WidgetSpan
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetResizeTest {

    private val cellW = 100f
    private val cellH = 100f
    private val gap = 10f

    private fun widthOf(cols: Int) = cols * cellW + (cols - 1) * gap
    private fun heightOf(rows: Int) = rows * cellH + (rows - 1) * gap

    @Test
    fun limitsWithoutProviderConstraint() {
        val l = WidgetResize.limits(cellW, cellH, columns = 4, rows = 3)
        assertEquals(WidgetResizeLimits(1, 1, 4, 3), l)
    }

    @Test
    fun limitsFromMinResizeAndMaxResize() {
        // minResize 250dp -> 3 cols, minHeight 150dp -> 2 rows; max 350x250 -> 4 cols, 3 rows
        val l = WidgetResize.limits(
            cellWidthDp = cellW,
            cellHeightDp = cellH,
            columns = 4,
            rows = 4,
            minWidthDp = 100f,
            minHeightDp = 100f,
            minResizeWidthDp = 250f,
            minResizeHeightDp = 150f,
            maxResizeWidthDp = 350f,
            maxResizeHeightDp = 250f
        )
        assertEquals(WidgetResizeLimits(3, 2, 4, 3), l)
    }

    @Test
    fun limitsFallBackToMinWidthAndGridEdge() {
        val l = WidgetResize.limits(
            cellWidthDp = 82f,
            cellHeightDp = 98f,
            columns = 4,
            rows = 2,
            minWidthDp = 300f,
            minHeightDp = 55f
        )
        assertEquals(4, l.minCols)
        assertEquals(4, l.maxCols)
        assertEquals(1, l.minRows)
        assertEquals(2, l.maxRows)
    }

    @Test
    fun limitsClampWhenMinExceedsMax() {
        val l = WidgetResize.limits(
            cellWidthDp = 100f,
            cellHeightDp = 100f,
            columns = 4,
            rows = 4,
            minResizeWidthDp = 400f,
            maxResizeWidthDp = 150f
        )
        assertEquals(2, l.minCols)
        assertEquals(2, l.maxCols)
    }

    @Test
    fun snapWithoutMovementKeepsStart() {
        val limits = WidgetResizeLimits(1, 1, 4, 4)
        assertEquals(
            WidgetSpan(2, 1),
            WidgetResize.snap(2, 1, widthOf(2), heightOf(1), 0f, 0f, cellW, cellH, gap, limits)
        )
        // Even when the starting span is outside the limits.
        val tight = WidgetResizeLimits(3, 3, 3, 3)
        assertEquals(
            WidgetSpan(1, 1),
            WidgetResize.snap(1, 1, widthOf(1), heightOf(1), 0f, 0f, cellW, cellH, gap, tight)
        )
    }

    @Test
    fun snapGrowsAndShrinksByPitch() {
        val limits = WidgetResizeLimits(1, 1, 4, 4)
        // 2x1 -> drag one column pitch right -> 3x1
        assertEquals(
            WidgetSpan(3, 1),
            WidgetResize.snap(2, 1, widthOf(2), heightOf(1), 110f, 0f, cellW, cellH, gap, limits)
        )
        // 2x1 -> drag one row pitch down -> 2x2
        assertEquals(
            WidgetSpan(2, 2),
            WidgetResize.snap(2, 1, widthOf(2), heightOf(1), 0f, 110f, cellW, cellH, gap, limits)
        )
        // 4x2 -> drag up-left -> 2x1
        assertEquals(
            WidgetSpan(2, 1),
            WidgetResize.snap(4, 2, widthOf(4), heightOf(2), -215f, -110f, cellW, cellH, gap, limits)
        )
    }

    @Test
    fun snapRoundsToNearestCell() {
        val limits = WidgetResizeLimits(1, 1, 4, 4)
        // Half a pitch is not enough to change the span.
        assertEquals(
            WidgetSpan(2, 1),
            WidgetResize.snap(2, 1, widthOf(2), heightOf(1), 50f, 49f, cellW, cellH, gap, limits)
        )
        assertEquals(
            WidgetSpan(3, 1),
            WidgetResize.snap(2, 1, widthOf(2), heightOf(1), 60f, 0f, cellW, cellH, gap, limits)
        )
    }

    @Test
    fun snapRespectsProviderLimits() {
        val limits = WidgetResizeLimits(2, 1, 3, 2)
        // Try to grow past max -> clamped.
        assertEquals(
            WidgetSpan(3, 2),
            WidgetResize.snap(2, 1, widthOf(2), heightOf(1), 500f, 500f, cellW, cellH, gap, limits)
        )
        // Try to shrink below min -> clamped to min.
        assertEquals(
            WidgetSpan(2, 1),
            WidgetResize.snap(3, 2, widthOf(3), heightOf(2), -500f, -500f, cellW, cellH, gap, limits)
        )
    }

    @Test
    fun snapLockedAxisKeepsStart() {
        // resizeMode without horizontal: limits collapsed to the current column span.
        val locked = WidgetResizeLimits(4, 1, 4, 4)
        assertEquals(
            WidgetSpan(4, 2),
            WidgetResize.snap(4, 1, widthOf(4), heightOf(1), -300f, 110f, cellW, cellH, gap, locked)
        )
        assertEquals(
            WidgetSpan(4, 1),
            WidgetResize.snap(4, 1, widthOf(4), heightOf(1), 300f, 0f, cellW, cellH, gap, locked)
        )
    }

    @Test
    fun snapJumpToMinWhenStartBelowMin() {
        val limits = WidgetResizeLimits(3, 1, 4, 4)
        // Starting at 1 col, a first move snaps into the provider range.
        assertEquals(
            WidgetSpan(3, 1),
            WidgetResize.snap(1, 1, widthOf(1), heightOf(1), 60f, 0f, cellW, cellH, gap, limits)
        )
    }
}
