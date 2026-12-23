package com.gathin.phonehome.data.model

/**
 * Pure rules for the bottom dock: up to [MAX_APPS] apps, stable insert/replace behaviour.
 */
object DockRules {
    const val MAX_APPS = 5

    data class InsertResult(
        val dock: List<String>,
        val displaced: List<String>,
        val changed: Boolean
    )

    /**
     * Inserts [packageName] into the dock.
     * - [index] == null appends (used by "Move to dock" / quick add). Fails quietly when the dock is full.
     * - [index] != null inserts at that slot (drag & drop). When the dock is full, the last app is displaced.
     * - Re-inserting an app already in the dock without an index is a no-op.
     */
    fun insert(current: List<String>, packageName: String, index: Int? = null): InsertResult {
        val base = current.filter { it.isNotBlank() }
        val existed = packageName in base
        if (existed && index == null) return InsertResult(base, emptyList(), false)
        if (!existed && index == null && base.size >= MAX_APPS) {
            return InsertResult(base, emptyList(), false)
        }
        val dock = base.filterNot { it == packageName }.toMutableList()
        val target = (index ?: dock.size).coerceIn(0, dock.size)
        dock.add(target, packageName)
        val displaced = mutableListOf<String>()
        while (dock.size > MAX_APPS) displaced += dock.removeAt(dock.lastIndex)
        return InsertResult(dock, displaced, dock != base || displaced.isNotEmpty())
    }
}
