package com.gathin.phonehome.data.wallpaper

import com.gathin.phonehome.R

data class Wallpaper(
    val id: String,
    val thumbUrl: String,
    val fullUrl: String,
    val colorHex: String?
)

enum class WallpaperSource(val key: String, val titleRes: Int) {
    WALLHAVEN("wallhaven", R.string.wallpaper_source_wallhaven),
    UNSPLASH("unsplash", R.string.wallpaper_source_unsplash),
    REDDIT("reddit", R.string.wallpaper_source_reddit);

    companion object {
        fun fromKey(key: String): WallpaperSource = entries.firstOrNull { it.key == key } ?: WALLHAVEN
    }
}

enum class WallpaperCategory(
    val key: String,
    val title: String,
    val titleRes: Int,
    val query: String?,
    val categories: String?,
    val unsplashQuery: String,
    val redditSub: String
) {
    NATURE("nature", "Природа", R.string.wallpaper_category_nature, "nature", null, "nature", "EarthPorn"),
    CITY("city", "Город", R.string.wallpaper_category_city, "city", null, "city", "CityPorn"),
    SPACE("space", "Космос", R.string.wallpaper_category_space, "space", null, "space", "spaceporn"),
    ABSTRACT("abstract", "Абстракция", R.string.wallpaper_category_abstract, "abstract", null, "abstract", "AbstractArt"),
    MINIMAL("minimal", "Минимализм", R.string.wallpaper_category_minimal, "minimal", null, "minimal", "MinimalWallpaper"),
    ANIME("anime", "Аниме", R.string.wallpaper_category_anime, null, "010", "anime", "AnimeWallpaper"),
    CARS("cars", "Авто", R.string.wallpaper_category_cars, "car", null, "cars", "carporn"),
    ANIMALS("animals", "Животные", R.string.wallpaper_category_animals, "animal", null, "animals", "aww"),
    RANDOM("random", "Случайные", R.string.wallpaper_category_random, null, null, "wallpaper", "wallpapers");

    companion object {
        fun fromKey(key: String): WallpaperCategory = entries.firstOrNull { it.key == key } ?: NATURE
    }
}
