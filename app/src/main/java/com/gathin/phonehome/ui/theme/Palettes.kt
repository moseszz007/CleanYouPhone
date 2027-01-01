package com.gathin.phonehome.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Themed palettes live next to the core palette: ui/theme is the single place with raw colour values,
 * the rest of the UI references these objects (enforced by DesignRulesTest.noNewUiFileUsesRawHexColors).
 */
object SeasonPalettes {
    // Order: skyTop, skyBottom, glow, accent, ornament.
    val Spring = listOf(Color(0xFF17301F), Color(0xFF08100B), Color(0xFF9CD87A), Color(0xFF58B99A), Color(0xFFF2C6D4))
    val Summer = listOf(Color(0xFF152B2A), Color(0xFF0A0E0E), Color(0xFFFFB45C), Color(0xFF4E9A88), Color(0xFFFFF3D0))
    val Winter = listOf(Color(0xFF1B2638), Color(0xFF070A12), Color(0xFF9CC4F0), Color(0xFF6E88C8), Color(0xFFDCEBFA))
    val NewYear = listOf(Color(0xFF0C201A), Color(0xFF060B09), Color(0xFFFFC46A), Color(0xFF4E8FA8), Color(0xFFEAF3FF))
    val Autumn = listOf(Color(0xFF30141A), Color(0xFF0C090A), Color(0xFFD9703A), Color(0xFF8A5C7A), Color(0xFFE8A471))
    val Base = listOf(Color(0xFF1D1915), Color(0xFF0A0908), Color(0xFFC9A87A), Color(0xFF6A7890), Color(0xFFC9A87A))
}

object SeniorPaletteColors {
    val DarkBackground = Color(0xFF000000)
    val DarkCard = Color(0xFF121212)
    val DarkBorder = Color(0xFFFFD60A)
    val DarkText = Color(0xFFFFFFFF)
    val DarkAccent = Color(0xFFFFD60A)
    val DarkAccentText = Color(0xFF000000)
    val LightBackground = Color(0xFFFFFFFF)
    val LightCard = Color(0xFFFFFFFF)
    val LightBorder = Color(0xFF000000)
    val LightText = Color(0xFF000000)
    val LightAccent = Color(0xFF0A57C2)
    val LightAccentText = Color(0xFFFFFFFF)
    val SosRed = Color(0xFFC62828)
}

object WidgetColors {
    val ClockTileGlow = Color(0xFF7C8CFF)
    val ClockFaceCenter = Color(0xFFFFFFFF)
    val ClockFaceEdgeDark = Color(0xFFE4E5EC)
    val ClockFaceEdgeLight = Color(0xFFE9EAF0)
    val ClockInk = Color(0xFF1C1C1E)
    val ClockAccent = Color(0xFFFF9F0A)
    val ClockPivot = Color(0xFFFFFFFF)
}

/** Weather gradients by WMO code: 2-stop for the dashboard card, 3-stop for the built-in weather tile. */
object WeatherGradients {
    fun sky(code: Int, day: Boolean): List<Color> {
        if (!day) {
            return when {
                code >= 95 -> listOf(Color(0xFF35285F), Color(0xFF171029))
                code in 50..67 || code in 80..84 -> listOf(Color(0xFF243B57), Color(0xFF0F1B2B))
                else -> listOf(Color(0xFF1D2A4A), Color(0xFF0D1324))
            }
        }
        return when {
            code == 0 -> listOf(Color(0xFF3E9BEA), Color(0xFF1D5DA8))
            code == 1 || code == 2 -> listOf(Color(0xFF4E8FC6), Color(0xFF295A86))
            code == 3 -> listOf(Color(0xFF667585), Color(0xFF3A4653))
            code == 45 || code == 48 -> listOf(Color(0xFF77808A), Color(0xFF4A545E))
            code in 50..67 || code in 80..84 -> listOf(Color(0xFF2F6391), Color(0xFF16324F))
            code in 68..79 || code in 85..90 -> listOf(Color(0xFF86AED0), Color(0xFF4C7396))
            code >= 95 -> listOf(Color(0xFF4B3C86), Color(0xFF1D1740))
            else -> listOf(Color(0xFF667585), Color(0xFF3A4653))
        }
    }

    fun widget(code: Int, day: Boolean): List<Color> {
        if (!day) {
            return when {
                code >= 95 -> listOf(Color(0xFF4B3F8C), Color(0xFF2A2260), Color(0xFF141136))
                code in 50..67 || code in 80..84 -> listOf(Color(0xFF39557A), Color(0xFF223B5C), Color(0xFF11213A))
                code == 0 -> listOf(Color(0xFF263A6E), Color(0xFF16244C), Color(0xFF0B132E))
                else -> listOf(Color(0xFF33456A), Color(0xFF1F2D4E), Color(0xFF0F1830))
            }
        }
        return when {
            code == 0 -> listOf(Color(0xFF57B0F7), Color(0xFF2E7AD8), Color(0xFF1A4BA8))
            code == 1 || code == 2 -> listOf(Color(0xFF74BCF0), Color(0xFF4188D2), Color(0xFF225CA6))
            code == 3 -> listOf(Color(0xFFA9B8C6), Color(0xFF71849A), Color(0xFF465A70))
            code == 45 || code == 48 -> listOf(Color(0xFFBFC8D0), Color(0xFF8A98A6), Color(0xFF5D6A77))
            code in 50..67 || code in 80..84 -> listOf(Color(0xFF6B9DD0), Color(0xFF3A6FA8), Color(0xFF1F4478))
            code in 68..79 || code in 85..90 -> listOf(Color(0xFFC2DDF2), Color(0xFF8FB6DA), Color(0xFF5B84AC))
            code >= 95 -> listOf(Color(0xFF7A68C0), Color(0xFF49388C), Color(0xFF241B58))
            else -> listOf(Color(0xFFA9B8C6), Color(0xFF71849A), Color(0xFF465A70))
        }
    }

    /** Warm/cool highlight for the weather tile corner glow (sun, moon, storm violet). */
    fun widgetGlow(code: Int, day: Boolean): Color = when {
        !day -> if (code >= 95) Color(0xFFB7A6FF) else Color(0xFF9FB8FF)
        code == 0 || code == 1 || code == 2 -> Color(0xFFFFE08A)
        code in 68..79 || code in 85..90 -> Color(0xFFEAF4FF)
        code >= 95 -> Color(0xFFD3C4FF)
        else -> Color(0xFFDFEBF7)
    }
}
