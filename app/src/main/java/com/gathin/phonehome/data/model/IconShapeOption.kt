package com.gathin.phonehome.data.model

/** App icon corner style chosen in launcher settings. */
enum class IconShapeOption(val key: String) {
    ROUNDED("rounded"),
    CIRCLE("circle"),
    SQUARE("square");

    companion object {
        val ALL = listOf(ROUNDED, CIRCLE, SQUARE)

        fun fromKey(key: String?): IconShapeOption = entries.firstOrNull { it.key == key } ?: ROUNDED
    }
}
