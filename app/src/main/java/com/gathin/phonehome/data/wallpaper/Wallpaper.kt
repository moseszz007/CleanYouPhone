package com.gathin.phonehome.data.wallpaper

data class Wallpaper(
    val id: String,
    val thumbUrl: String,
    val fullUrl: String,
    val colorHex: String?
)

enum class WallpaperCategory(
    val key: String,
    val title: String,
    val query: String?,
    val categories: String?
) {
    NATURE("nature", "Природа", "nature", null),
    CITY("city", "Город", "city", null),
    SPACE("space", "Космос", "space", null),
    ABSTRACT("abstract", "Абстракция", "abstract", null),
    MINIMAL("minimal", "Минимализм", "minimal", null),
    ANIME("anime", "Аниме", null, "010"),
    CARS("cars", "Авто", "car", null),
    ANIMALS("animals", "Животные", "animal", null),
    RANDOM("random", "Случайные", null, null);

    companion object {
        fun fromKey(key: String): WallpaperCategory = entries.firstOrNull { it.key == key } ?: NATURE
    }
}
