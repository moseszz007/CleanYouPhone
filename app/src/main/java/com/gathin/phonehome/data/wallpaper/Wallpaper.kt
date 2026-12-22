package com.gathin.phonehome.data.wallpaper

import com.gathin.phonehome.R

data class Wallpaper(
    val id: String,
    val thumbUrl: String,
    val fullUrl: String,
    val colorHex: String?
)

enum class WallpaperCategory(
    val key: String,
    val title: String,
    val titleRes: Int,
    val query: String?,
    val categories: String?
) {
    NATURE("nature", "Природа", R.string.wallpaper_category_nature, "nature", null),
    CITY("city", "Город", R.string.wallpaper_category_city, "city", null),
    SPACE("space", "Космос", R.string.wallpaper_category_space, "space", null),
    ABSTRACT("abstract", "Абстракция", R.string.wallpaper_category_abstract, "abstract", null),
    MINIMAL("minimal", "Минимализм", R.string.wallpaper_category_minimal, "minimal", null),
    ANIME("anime", "Аниме", R.string.wallpaper_category_anime, null, "010"),
    CARS("cars", "Авто", R.string.wallpaper_category_cars, "car", null),
    ANIMALS("animals", "Животные", R.string.wallpaper_category_animals, "animal", null),
    RANDOM("random", "Случайные", R.string.wallpaper_category_random, null, null);

    companion object {
        fun fromKey(key: String): WallpaperCategory = entries.firstOrNull { it.key == key } ?: NATURE
    }
}
