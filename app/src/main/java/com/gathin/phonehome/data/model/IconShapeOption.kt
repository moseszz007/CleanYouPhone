package com.gathin.phonehome.data.model

/** App icon corner style chosen in launcher settings. */
enum class IconShapeOption(val key: String) {
    ROUNDED("rounded"),
    SQUIRCLE("squircle"),
    CIRCLE("circle"),
    SQUARE("square"),
    TEARDROP("teardrop");

    companion object {
        val ALL = listOf(ROUNDED, SQUIRCLE, CIRCLE, SQUARE, TEARDROP)

        fun fromKey(key: String?): IconShapeOption = entries.firstOrNull { it.key == key } ?: ROUNDED
    }
}
