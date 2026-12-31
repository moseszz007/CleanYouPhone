package com.gathin.phonehome.ui.season

import com.gathin.phonehome.ui.theme.SeasonPalettes
import androidx.compose.ui.graphics.Color
import com.gathin.phonehome.R
import java.util.Calendar

enum class Season(val key: String, val title: String, val titleRes: Int) {
    AUTO("auto", "Авто", R.string.season_auto),
    WINTER("winter", "Зима", R.string.season_winter),
    SPRING("spring", "Весна", R.string.season_spring),
    SUMMER("summer", "Лето", R.string.season_summer),
    AUTUMN("autumn", "Осень", R.string.season_autumn),
    NEW_YEAR("new_year", "Новый год", R.string.season_new_year),
    BASE("base", "Нейтральный", R.string.season_base);

    companion object {
        fun fromKey(key: String): Season = entries.firstOrNull { it.key == key } ?: AUTO

        fun seasonFor(month: Int, day: Int): Season {
            if ((month == Calendar.DECEMBER && day >= 15) || (month == Calendar.JANUARY && day <= 15)) return NEW_YEAR
            return when (month) {
                Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY -> WINTER
                Calendar.MARCH, Calendar.APRIL, Calendar.MAY -> SPRING
                Calendar.JUNE, Calendar.JULY, Calendar.AUGUST -> SUMMER
                else -> AUTUMN
            }
        }

        fun current(choice: Season): Season {
            if (choice != AUTO) return choice
            val now = Calendar.getInstance()
            return seasonFor(now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH))
        }
    }
}

data class SeasonPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val glow: Color,
    val accent: Color,
    val ornament: Color
)

fun palette(season: Season): SeasonPalette {
    val c = when (season) {
        Season.SPRING -> SeasonPalettes.Spring
        Season.SUMMER -> SeasonPalettes.Summer
        Season.WINTER -> SeasonPalettes.Winter
        Season.NEW_YEAR -> SeasonPalettes.NewYear
        Season.AUTUMN -> SeasonPalettes.Autumn
        else -> SeasonPalettes.Base
    }
    return SeasonPalette(c[0], c[1], c[2], c[3], c[4])
}