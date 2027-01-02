package com.gathin.phonehome

import androidx.compose.ui.graphics.Color
import com.gathin.phonehome.ui.theme.Accent
import com.gathin.phonehome.ui.theme.AccentLight
import com.gathin.phonehome.ui.theme.Ink
import com.gathin.phonehome.ui.theme.InkSurface
import com.gathin.phonehome.ui.theme.LightBackground
import com.gathin.phonehome.ui.theme.LightSurface
import com.gathin.phonehome.ui.theme.OnInk
import com.gathin.phonehome.ui.theme.OnInkMuted
import com.gathin.phonehome.ui.theme.OnLight
import com.gathin.phonehome.ui.theme.OnLightMuted
import com.gathin.phonehome.ui.theme.ErrorSoft
import com.gathin.phonehome.ui.theme.WeatherGradients
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/** WCAG 2.x contrast guards for the palette and the weather gradients (white text on tiles/sky). */
class ContrastTokensTest {

    private fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(c: Color): Double =
        0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun assertAa(name: String, fg: Color, bg: Color, min: Double = 4.5) {
        val r = ratio(fg, bg)
        assertTrue("$name contrast %.2f < $min".format(r), r >= min)
    }

    @Test
    fun primaryTextPassesInBothThemes() {
        assertAa("accent light on LightBackground", AccentLight, LightBackground)
        assertAa("accent light on LightSurface", AccentLight, LightSurface)
        assertAa("accent dark on Ink", Accent, Ink)
        assertAa("accent dark on InkSurface", Accent, InkSurface)
        assertAa("white on accent light (button)", Color.White, AccentLight)
    }

    @Test
    fun bodyAndMutedTextPassInBothThemes() {
        assertAa("OnInk on Ink", OnInk, Ink)
        assertAa("OnInkMuted on Ink", OnInkMuted, Ink)
        assertAa("OnInk on InkSurface", OnInk, InkSurface)
        assertAa("OnInkMuted on InkSurface", OnInkMuted, InkSurface)
        assertAa("OnLight on LightBackground", OnLight, LightBackground)
        assertAa("OnLightMuted on LightBackground", OnLightMuted, LightBackground)
        assertAa("OnLight on LightSurface", OnLight, LightSurface)
        assertAa("ErrorSoft on Ink", ErrorSoft, Ink)
    }

    @Test
    fun weatherGradientsKeepWhiteTextReadable() {
        val feels = Color(0xFFF2F6FA)
        val codes = listOf(0, 1, 2, 3, 45, 48, 51, 61, 71, 73, 80, 85, 95)
        for (code in codes) {
            for (day in listOf(true, false)) {
                WeatherGradients.tile(code, day).forEachIndexed { i, c ->
                    assertAa("tile($code, day=$day)[$i] white", Color.White, c)
                    assertAa("tile($code, day=$day)[$i] feels", feels, c)
                }
                if (day) {
                    WeatherGradients.sky(code, true).forEachIndexed { i, c ->
                        assertAa("sky($code)[$i] white", Color.White, c)
                    }
                }
            }
        }
    }
}
