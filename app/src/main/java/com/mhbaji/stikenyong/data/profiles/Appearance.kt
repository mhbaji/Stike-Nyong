package com.mhbaji.stikenyong.data.profiles

enum class ThemeMode { DARK, LIGHT }

enum class BackgroundKind { NONE, COLOR, IMAGE }

/** [color] is ARGB (0xFFRRGGBB as a Long). [image] is a file name inside the app's background folder. */
data class Background(
    val kind: BackgroundKind = BackgroundKind.NONE,
    val color: Long = DEFAULT_COLOR,
    val image: String = "",
) {
    companion object {
        const val DEFAULT_COLOR = 0xFF0F172AL

        /** Colours offered in the settings: dark ones first, then light ones. */
        val SWATCHES: List<Long> = listOf(
            0xFF0F172AL, 0xFF14281DL, 0xFF3B1F1FL, 0xFF2B2B2BL, 0xFF000000L,
            0xFFE8EEF4L, 0xFFFFF3D6L, 0xFFFFFFFFL,
        )
    }
}
