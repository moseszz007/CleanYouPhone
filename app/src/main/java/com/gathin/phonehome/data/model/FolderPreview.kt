package com.gathin.phonehome.data.model

/** Grid layout of the folder tile preview: up to 4 apps use a 2-column grid, more use a 3x3 grid. */
data class FolderPreviewSpec(
    val columns: Int,
    val rows: Int,
    val visibleCount: Int,
    val overflow: Int
)

object FolderPreview {
    const val MAX_VISIBLE = 9

    fun spec(appCount: Int): FolderPreviewSpec {
        val count = appCount.coerceAtLeast(0)
        val visible = count.coerceAtMost(MAX_VISIBLE)
        val columns = if (count <= 4) 2 else 3
        val rows = if (visible == 0) 0 else ((visible + columns - 1) / columns).coerceIn(1, 3)
        val overflow = (count - MAX_VISIBLE).coerceAtLeast(0)
        return FolderPreviewSpec(
            columns = columns,
            rows = rows,
            visibleCount = visible,
            overflow = overflow
        )
    }
}
