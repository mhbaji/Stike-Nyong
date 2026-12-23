package com.mhbaji.stikenyong.data.profiles

enum class ThemeMode { DARK, LIGHT }

enum class BackgroundKind { NONE, COLOR, IMAGE }

/**
 * [color] is ARGB (0xFFRRGGBB as a Long). [image] is a file name inside the app's background folder.
 * [scale] is the picture's zoom (1 fills the screen); [offsetX] and [offsetY] move it, as fractions of the
 * screen's width and height.
 */
data class Background(
    val kind: BackgroundKind = BackgroundKind.NONE,
    val color: Long = DEFAULT_COLOR,
    val image: String = "",
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    /** Zoom by [zoom] (a factor) and move by [panX], [panY] (fractions of the screen), within sensible limits. */
    fun adjusted(zoom: Float, panX: Float, panY: Float): Background = copy(
        scale = (scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE),
        offsetX = (offsetX + panX).coerceIn(-MAX_OFFSET, MAX_OFFSET),
        offsetY = (offsetY + panY).coerceIn(-MAX_OFFSET, MAX_OFFSET),
    )

    fun withPictureReset(): Background = copy(scale = 1f, offsetX = 0f, offsetY = 0f)

    companion object {
        const val MIN_SCALE = 0.3f
        const val MAX_SCALE = 4f
        const val MAX_OFFSET = 2f

        const val DEFAULT_COLOR = 0xFF0F172AL

        /** Colours offered in the settings: dark ones first, then light ones. */
        val SWATCHES: List<Long> = listOf(
            0xFF0F172AL, 0xFF14281DL, 0xFF3B1F1FL, 0xFF2B2B2BL, 0xFF000000L,
            0xFFE8EEF4L, 0xFFFFF3D6L, 0xFFFFFFFFL,
        )
    }
}
