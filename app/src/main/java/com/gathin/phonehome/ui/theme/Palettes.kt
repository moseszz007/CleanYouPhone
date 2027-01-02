package com.gathin.phonehome.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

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
    val DialFill = Color(0xFF0F2033)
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
        // Day palettes keep white text at WCAG AA (>= 4.5:1) across the whole gradient.
        return when {
            code == 0 -> listOf(Color(0xFF2A66B8), Color(0xFF143463))
            code == 1 || code == 2 -> listOf(Color(0xFF33639C), Color(0xFF16304F))
            code == 3 -> listOf(Color(0xFF3F4E5D), Color(0xFF1F2A35))
            code == 45 || code == 48 -> listOf(Color(0xFF4B5560), Color(0xFF2A323B))
            code in 50..67 || code in 80..84 -> listOf(Color(0xFF2C5886), Color(0xFF122840))
            code in 68..79 || code in 85..90 -> listOf(Color(0xFF42617F), Color(0xFF1E3349))
            code >= 95 -> listOf(Color(0xFF44367F), Color(0xFF1D1740))
            else -> listOf(Color(0xFF3F4E5D), Color(0xFF1F2A35))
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
        // Day palettes keep white text at WCAG AA (>= 4.5:1) across the whole gradient.
        return when {
            code == 0 -> listOf(Color(0xFF3C86D6), Color(0xFF2A66B8), Color(0xFF183F82))
            code == 1 || code == 2 -> listOf(Color(0xFF4A86C0), Color(0xFF32649E), Color(0xFF1E3F6B))
            code == 3 -> listOf(Color(0xFF4E5F72), Color(0xFF3A4B5C), Color(0xFF273646))
            code == 45 || code == 48 -> listOf(Color(0xFF5A6672), Color(0xFF47525E), Color(0xFF333D47))
            code in 50..67 || code in 80..84 -> listOf(Color(0xFF3A6A9C), Color(0xFF2B5788), Color(0xFF1B3B63))
            code in 68..79 || code in 85..90 -> listOf(Color(0xFF5E7FA3), Color(0xFF47688C), Color(0xFF314F72))
            code >= 95 -> listOf(Color(0xFF4B3C86), Color(0xFF3A2E6C), Color(0xFF241B58))
            else -> listOf(Color(0xFF4E5F72), Color(0xFF3A4B5C), Color(0xFF273646))
        }
    }

    /** Vertical sky gradient for the weather tiles: every stop keeps white text at WCAG AA. */
    fun tile(code: Int, day: Boolean): List<Color> {
        val g = widget(code, day)
        return if (day) {
            listOf(lerp(g[1], g[2], 0.35f), g[1], g[2])
        } else {
            listOf(g[2], g[1], g[0])
        }
    }
}
