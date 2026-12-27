package com.gathin.phonehome.data.model

import kotlin.math.ceil
import kotlin.math.roundToInt

/** Widget spans in grid cells. */
data class WidgetSpan(val cols: Int, val rows: Int)

/** Resize limits (grid cells) derived from the provider info and the grid size. */
data class WidgetResizeLimits(
    val minCols: Int,
    val minRows: Int,
    val maxCols: Int,
    val maxRows: Int
)

/**
 * Pure math for resizing a home widget by dragging its bottom-end corner handle.
 * Sizes come from [android.appwidget.AppWidgetProviderInfo] values converted to dp by the caller.
 */
object WidgetResize {
    /**
     * Converts provider minimums / maximums (dp) into grid-cell limits.
     * [minResizeWidthDp]/[minResizeHeightDp] win over [minWidthDp]/[minHeightDp] when positive;
     * a non-positive maximum means "up to the grid edge" (columns / rows).
     */
    fun limits(
        cellWidthDp: Float,
        cellHeightDp: Float,
        columns: Int,
        rows: Int,
        minWidthDp: Float = 0f,
        minHeightDp: Float = 0f,
        minResizeWidthDp: Float = 0f,
        minResizeHeightDp: Float = 0f,
        maxResizeWidthDp: Float = 0f,
        maxResizeHeightDp: Float = 0f
    ): WidgetResizeLimits {
        val cols = columns.coerceIn(1, 4)
        val rws = rows.coerceIn(1, 4)
        val cw = cellWidthDp.coerceAtLeast(1f)
        val ch = cellHeightDp.coerceAtLeast(1f)
        val minW = if (minResizeWidthDp > 0f) minResizeWidthDp else minWidthDp
        val minH = if (minResizeHeightDp > 0f) minResizeHeightDp else minHeightDp
        var minCols = if (minW > 0f) ceil(minW / cw).toInt().coerceIn(1, cols) else 1
        var maxCols = if (maxResizeWidthDp > 0f) {
            ceil(maxResizeWidthDp / cw).toInt().coerceIn(1, cols)
        } else {
            cols
        }
        var minRows = if (minH > 0f) ceil(minH / ch).toInt().coerceIn(1, rws) else 1
        var maxRows = if (maxResizeHeightDp > 0f) {
            ceil(maxResizeHeightDp / ch).toInt().coerceIn(1, rws)
        } else {
            rws
        }
        if (minCols > maxCols) minCols = maxCols
        if (minRows > maxRows) minRows = maxRows
        return WidgetResizeLimits(
            minCols = minCols.coerceAtLeast(1),
            minRows = minRows.coerceAtLeast(1),
            maxCols = maxCols.coerceAtLeast(1),
            maxRows = maxRows.coerceAtLeast(1)
        )
    }

    /**
     * Snaps a corner drag to whole cells. [startWidthPx]/[startHeightPx] are the widget's current
     * zone size on screen, [cellWidthPx]/[cellHeightPx] the single-cell pitch without [gapPx].
     * Dragging the bottom-end corner changes both spans; the result never leaves [limits],
     * except that the starting span itself is always kept (a press without movement is a no-op).
     */
    fun snap(
        startCols: Int,
        startRows: Int,
        startWidthPx: Float,
        startHeightPx: Float,
        dragX: Float,
        dragY: Float,
        cellWidthPx: Float,
        cellHeightPx: Float,
        gapPx: Float,
        limits: WidgetResizeLimits
    ): WidgetSpan {
        val startC = startCols.coerceAtLeast(1)
        val startR = startRows.coerceAtLeast(1)
        val colPitch = (cellWidthPx + gapPx).coerceAtLeast(1f)
        val rowPitch = (cellHeightPx + gapPx).coerceAtLeast(1f)
        val rawCols = ((startWidthPx + dragX + gapPx) / colPitch).roundToInt()
        val rawRows = ((startHeightPx + dragY + gapPx) / rowPitch).roundToInt()
        val lowCols = minOf(limits.minCols, limits.maxCols).coerceAtLeast(1)
        val highCols = maxOf(limits.minCols, limits.maxCols).coerceAtLeast(lowCols)
        val lowRows = minOf(limits.minRows, limits.maxRows).coerceAtLeast(1)
        val highRows = maxOf(limits.minRows, limits.maxRows).coerceAtLeast(lowRows)
        val cols = if (rawCols == startC) startC else rawCols.coerceIn(lowCols, highCols)
        val rows = if (rawRows == startR) startR else rawRows.coerceIn(lowRows, highRows)
        return WidgetSpan(cols, rows)
    }
}
