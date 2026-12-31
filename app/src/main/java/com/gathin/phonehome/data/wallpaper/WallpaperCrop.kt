package com.gathin.phonehome.data.wallpaper

/** Normalized crop of a wallpaper: centre (0..1 of the source image) and zoom (1 = cover the target aspect). */
data class WallpaperCropSpec(
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val zoom: Float = 1f
)

/** Integer crop rectangle in source pixels. */
data class WallpaperCropRect(val left: Int, val top: Int, val width: Int, val height: Int)

/**
 * Pure crop geometry shared by the preview and by the file that is actually applied, so the preview is
 * WYSIWYG (DESIGN.md component wallpaper-crop-preview; docs/design/ROUTER.md).
 */
object WallpaperCrop {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 4f

    private fun imageAspect(imageWidth: Int, imageHeight: Int): Float =
        if (imageWidth <= 0 || imageHeight <= 0) 1f else imageWidth.toFloat() / imageHeight

    /** Fraction of the image width visible at [zoom] for a target [aspect] (width / height). */
    fun fractionWidth(imageWidth: Int, imageHeight: Int, aspect: Float, zoom: Float): Float {
        if (aspect <= 0f) return 1f
        val img = imageAspect(imageWidth, imageHeight)
        val base = if (img >= aspect) aspect / img else 1f
        return (base / zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)).coerceIn(0.02f, 1f)
    }

    /** Fraction of the image height visible at [zoom] for a target [aspect] (width / height). */
    fun fractionHeight(imageWidth: Int, imageHeight: Int, aspect: Float, zoom: Float): Float {
        if (aspect <= 0f) return 1f
        val img = imageAspect(imageWidth, imageHeight)
        val base = if (img >= aspect) 1f else img / aspect
        return (base / zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)).coerceIn(0.02f, 1f)
    }

    /** Clamps zoom and centre so the crop window always stays inside the image. */
    fun clamp(spec: WallpaperCropSpec, imageWidth: Int, imageHeight: Int, aspect: Float): WallpaperCropSpec {
        val zoom = spec.zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val fw = fractionWidth(imageWidth, imageHeight, aspect, zoom)
        val fh = fractionHeight(imageWidth, imageHeight, aspect, zoom)
        val cx = spec.centerX.coerceIn(fw / 2f, 1f - fw / 2f)
        val cy = spec.centerY.coerceIn(fh / 2f, 1f - fh / 2f)
        return WallpaperCropSpec(cx, cy, zoom)
    }

    fun cropRect(imageWidth: Int, imageHeight: Int, aspect: Float, spec: WallpaperCropSpec): WallpaperCropRect {
        val w0 = imageWidth.coerceAtLeast(1)
        val h0 = imageHeight.coerceAtLeast(1)
        val a = if (aspect > 0f) aspect else w0.toFloat() / h0
        val safe = clamp(spec, w0, h0, a)
        val w = (w0 * fractionWidth(w0, h0, a, safe.zoom)).toInt().coerceIn(1, w0)
        val h = (h0 * fractionHeight(w0, h0, a, safe.zoom)).toInt().coerceIn(1, h0)
        val left = (safe.centerX * w0 - w / 2f).toInt().coerceIn(0, w0 - w)
        val top = (safe.centerY * h0 - h / 2f).toInt().coerceIn(0, h0 - h)
        return WallpaperCropRect(left, top, w, h)
    }
}
