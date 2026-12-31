package com.gathin.phonehome

import com.gathin.phonehome.data.wallpaper.WallpaperCrop
import com.gathin.phonehome.data.wallpaper.WallpaperCropSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WallpaperCropTest {

    @Test
    fun coverCropOfWideImageUsesFullHeight() {
        // 4000x2000 (2.0) on a tall phone screen (0.45): full height, width = aspect / imageAspect.
        val fw = WallpaperCrop.fractionWidth(4000, 2000, 0.45f, 1f)
        val fh = WallpaperCrop.fractionHeight(4000, 2000, 0.45f, 1f)
        assertEquals(1f, fh, 1e-4f)
        assertEquals(0.45f / 2f, fw, 1e-4f)
    }

    @Test
    fun coverCropOfTallImageUsesFullWidth() {
        val fw = WallpaperCrop.fractionWidth(1000, 4000, 0.45f, 1f)
        val fh = WallpaperCrop.fractionHeight(1000, 4000, 0.45f, 1f)
        assertEquals(1f, fw, 1e-4f)
        assertEquals(0.25f / 0.45f, fh, 1e-4f)
    }

    @Test
    fun zoomShrinksTheCrop() {
        val base = WallpaperCrop.fractionHeight(4000, 2000, 0.45f, 1f)
        val zoomed = WallpaperCrop.fractionHeight(4000, 2000, 0.45f, 2f)
        assertEquals(base / 2f, zoomed, 1e-4f)
    }

    @Test
    fun cropRectMatchesTargetAspectAndStaysInside() {
        val rect = WallpaperCrop.cropRect(4000, 2000, 0.45f, WallpaperCropSpec(centerX = 0.9f, centerY = 0.9f, zoom = 2f))
        assertTrue(rect.left >= 0 && rect.top >= 0)
        assertTrue(rect.left + rect.width <= 4000)
        assertTrue(rect.top + rect.height <= 2000)
        val aspect = rect.width.toFloat() / rect.height
        assertTrue("aspect $aspect", abs(aspect - 0.45f) < 0.01f)
    }

    @Test
    fun panIsClampedToTheImage() {
        val wide = WallpaperCrop.clamp(WallpaperCropSpec(centerX = 5f, centerY = -5f, zoom = 1f), 4000, 2000, 0.45f)
        assertTrue(wide.centerX in 0f..1f)
        assertTrue(wide.centerY in 0f..1f)
        val rect = WallpaperCrop.cropRect(4000, 2000, 0.45f, WallpaperCropSpec(centerX = 5f, centerY = -5f, zoom = 1f))
        assertEquals(4000, rect.left + rect.width)
        assertEquals(0, rect.top)
        assertEquals(2000, rect.height)
    }

    @Test
    fun zoomIsClampedToRange() {
        assertEquals(WallpaperCrop.MAX_ZOOM, WallpaperCrop.clamp(WallpaperCropSpec(zoom = 99f), 1000, 1000, 0.5f).zoom, 1e-4f)
        assertEquals(WallpaperCrop.MIN_ZOOM, WallpaperCrop.clamp(WallpaperCropSpec(zoom = 0.1f), 1000, 1000, 0.5f).zoom, 1e-4f)
    }
}
