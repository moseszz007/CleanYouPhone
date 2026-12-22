package com.gathin.phonehome.ui.season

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

fun palette(season: Season): SeasonPalette = when (season) {
    Season.SPRING -> SeasonPalette(
        Color(0xFF17301F), Color(0xFF08100B), Color(0xFF9CD87A), Color(0xFF58B99A), Color(0xFFF2C6D4)
    )
    Season.SUMMER -> SeasonPalette(
        Color(0xFF152B2A), Color(0xFF0A0E0E), Color(0xFFFFB45C), Color(0xFF4E9A88), Color(0xFFFFF3D0)
    )
    Season.WINTER -> SeasonPalette(
        Color(0xFF1B2638), Color(0xFF070A12), Color(0xFF9CC4F0), Color(0xFF6E88C8), Color(0xFFDCEBFA)
    )
    Season.NEW_YEAR -> SeasonPalette(
        Color(0xFF0C201A), Color(0xFF060B09), Color(0xFFFFC46A), Color(0xFF4E8FA8), Color(0xFFEAF3FF)
    )
    Season.AUTUMN -> SeasonPalette(
        Color(0xFF30141A), Color(0xFF0C090A), Color(0xFFD9703A), Color(0xFF8A5C7A), Color(0xFFE8A471)
    )
    else -> SeasonPalette(
        Color(0xFF1D1915), Color(0xFF0A0908), Color(0xFFC9A87A), Color(0xFF6A7890), Color(0xFFC9A87A)
    )
}