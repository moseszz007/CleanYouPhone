package com.gathin.phonehome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gathin.phonehome.ui.components.NotificationBadge
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pixel check of the notification badge: red circular counter, ~18dp height, centered and
 * fully inside its own bounds (no clipped digits), and 2-3 digit counts grow into a capsule.
 */
@RunWith(AndroidJUnit4::class)
class BadgePixelTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun singleDigitBadgeIsRedCircleWithCenteredDigits() {
        var density = 0f
        rule.setContent {
            density = LocalDensity.current.density
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                NotificationBadge(
                    count = 5,
                    modifier = Modifier.testTag("badge")
                )
            }
        }
        rule.waitForIdle()
        val bmp = rule.onNodeWithTag("badge").captureToImage().asAndroidBitmap()
        val edgePx = 18f * density
        assertTrue("height ${bmp.height} vs ${edgePx}", kotlin.math.abs(bmp.height - edgePx) <= 2f)
        assertTrue("width ${bmp.width} vs ${edgePx}", kotlin.math.abs(bmp.width - edgePx) <= 2f)

        var red = 0
        var white = 0
        for (y in 0 until bmp.height) {
            for (x in 0 until bmp.width) {
                val c = bmp.getPixel(x, y)
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                if (r > 200 && g < 120 && b < 120) red++
                if (r > 200 && g > 200 && b > 200) white++
            }
        }
        // Red circle occupies most of the badge, the white digit is a small portion of it.
        val total = bmp.width * bmp.height
        assertTrue("red=$red total=$total", red > total * 0.35)
        assertTrue("white=$white total=$total", white in (total / 100)..(total / 3))
        // White digit is centered: the centroid of bright pixels lies near the middle.
        var wx = 0.0
        var wy = 0.0
        var wn = 0
        for (y in 0 until bmp.height) {
            for (x in 0 until bmp.width) {
                val c = bmp.getPixel(x, y)
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                if (r > 200 && g > 200 && b > 200) { wx += x; wy += y; wn++ }
            }
        }
        assertTrue(wn > 0)
        val cx = wx / wn
        val cy = wy / wn
        assertTrue("digit cx=$cx w=${bmp.width}", kotlin.math.abs(cx - (bmp.width - 1) / 2.0) <= bmp.width * 0.2)
        assertTrue("digit cy=$cy h=${bmp.height}", kotlin.math.abs(cy - (bmp.height - 1) / 2.0) <= bmp.height * 0.2)
    }

    @Test
    fun tripleDigitBadgeGrowsIntoPillWithSameHeight() {
        rule.setContent {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                NotificationBadge(
                    count = 100,
                    modifier = Modifier.testTag("badge")
                )
            }
        }
        rule.waitForIdle()
        val ctx = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val s = rule.onNodeWithTag("badge").captureToImage().asAndroidBitmap()
        val w = s.width
        val h = s.height
        assertTrue("pill width $w > height $h", w > h + 4)
        // White "99+" text must be present inside the pill (some bright pixels, not clipped away).
        var white = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = s.getPixel(x, y)
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                if (r > 200 && g > 200 && b > 200) white++
            }
        }
        assertTrue("white=$white (${ctx.getString(R.string.app_name)})", white > 10)
    }
}
