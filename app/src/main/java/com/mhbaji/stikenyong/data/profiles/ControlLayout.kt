package com.mhbaji.stikenyong.data.profiles

/** The five things the user can place on the screen. */
enum class ControlId { STEERING, THROTTLE, BUTTON_1, BUTTON_2, BUTTON_3 }

/**
 * Where one control sits, as fractions (0 to 1) of the control area, so it looks the same on any screen.
 * [x] and [y] are the top-left corner.
 */
data class WidgetLayout(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    val isFinite: Boolean get() = x.isFinite() && y.isFinite() && width.isFinite() && height.isFinite()

    /** Moves by a fraction of the area, staying inside it. */
    fun moved(dx: Float, dy: Float): WidgetLayout = copy(x = x + dx, y = y + dy).clamped()

    /** Grows or shrinks from the bottom-right corner; the top-left corner stays put. */
    fun resized(dw: Float, dh: Float): WidgetLayout {
        val maxWidth = (1f - x).coerceAtLeast(MIN_WIDTH)
        val maxHeight = (1f - y).coerceAtLeast(MIN_HEIGHT)
        return copy(
            width = (width + dw).coerceIn(MIN_WIDTH, maxWidth),
            height = (height + dh).coerceIn(MIN_HEIGHT, maxHeight),
        ).clamped()
    }

    /** Never smaller than the minimum size and never outside the area. */
    fun clamped(): WidgetLayout {
        val w = width.coerceIn(MIN_WIDTH, 1f)
        val h = height.coerceIn(MIN_HEIGHT, 1f)
        return WidgetLayout(x.coerceIn(0f, 1f - w), y.coerceIn(0f, 1f - h), w, h)
    }

    companion object {
        const val MIN_WIDTH = 0.08f
        const val MIN_HEIGHT = 0.10f
    }
}

data class ControlLayout(
    val items: Map<ControlId, WidgetLayout> = DEFAULT_ITEMS,
) {
    operator fun get(id: ControlId): WidgetLayout = items[id] ?: DEFAULT_ITEMS.getValue(id)

    fun moved(id: ControlId, dx: Float, dy: Float): ControlLayout =
        copy(items = items + (id to get(id).moved(dx, dy)))

    fun resized(id: ControlId, dw: Float, dh: Float): ControlLayout =
        copy(items = items + (id to get(id).resized(dw, dh)))

    /** Every control present and inside the area. */
    fun sanitized(): ControlLayout =
        ControlLayout(ControlId.entries.associateWith { id -> get(id).takeIf { it.isFinite }?.clamped() ?: DEFAULT_ITEMS.getValue(id) })

    companion object {
        val DEFAULT_ITEMS: Map<ControlId, WidgetLayout> = mapOf(
            ControlId.STEERING to WidgetLayout(x = 0.03f, y = 0.32f, width = 0.34f, height = 0.36f),
            ControlId.THROTTLE to WidgetLayout(x = 0.85f, y = 0.02f, width = 0.12f, height = 0.96f),
            ControlId.BUTTON_1 to WidgetLayout(x = 0.31f, y = 0.04f, width = 0.13f, height = 0.20f),
            ControlId.BUTTON_2 to WidgetLayout(x = 0.46f, y = 0.04f, width = 0.13f, height = 0.20f),
            ControlId.BUTTON_3 to WidgetLayout(x = 0.61f, y = 0.04f, width = 0.13f, height = 0.20f),
        )
    }
}
