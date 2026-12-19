package com.mhbaji.stikenyong.data.profiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlLayoutTest {

    private val box = WidgetLayout(x = 0.2f, y = 0.2f, width = 0.3f, height = 0.4f)

    @Test
    fun movingChangesThePosition() {
        val moved = box.moved(0.1f, -0.1f)
        assertEquals(0.3f, moved.x, 0.0001f)
        assertEquals(0.1f, moved.y, 0.0001f)
        assertEquals(box.width, moved.width, 0.0001f)
    }

    @Test
    fun movingStopsAtTheEdges() {
        assertEquals(WidgetLayout(0f, 0f, 0.3f, 0.4f), box.moved(-5f, -5f))
        val far = box.moved(5f, 5f)
        assertEquals(0.7f, far.x, 0.0001f)
        assertEquals(0.6f, far.y, 0.0001f)
    }

    @Test
    fun resizingKeepsTheTopLeftCornerAndStopsAtTheEdges() {
        val bigger = box.resized(0.1f, 0.1f)
        assertEquals(0.2f, bigger.x, 0.0001f)
        assertEquals(0.4f, bigger.width, 0.0001f)
        assertEquals(0.5f, bigger.height, 0.0001f)

        val huge = box.resized(5f, 5f)
        assertEquals(0.8f, huge.width, 0.0001f)
        assertEquals(0.8f, huge.height, 0.0001f)
        assertEquals(0.2f, huge.x, 0.0001f)
    }

    @Test
    fun resizingNeverGoesBelowTheMinimum() {
        val tiny = box.resized(-5f, -5f)
        assertEquals(WidgetLayout.MIN_WIDTH, tiny.width, 0.0001f)
        assertEquals(WidgetLayout.MIN_HEIGHT, tiny.height, 0.0001f)
    }

    @Test
    fun defaultLayoutHasAllControlsInsideTheArea() {
        val layout = ControlLayout()
        ControlId.entries.forEach { id ->
            val w = layout[id]
            assertTrue("$id inside", w == w.clamped())
        }
    }

    @Test
    fun layoutMovesOneControlAndLeavesTheOthers() {
        val layout = ControlLayout().moved(ControlId.BUTTON_1, 0.05f, 0f)

        assertEquals(0.36f, layout[ControlId.BUTTON_1].x, 0.0001f)
        assertEquals(ControlLayout.DEFAULT_ITEMS.getValue(ControlId.BUTTON_2), layout[ControlId.BUTTON_2])
    }

    @Test
    fun sanitizedReplacesNonFiniteEntries() {
        val broken = ControlLayout(mapOf(ControlId.STEERING to WidgetLayout(Float.NaN, 0f, 0.3f, 0.3f)))
        val fixed = broken.sanitized()

        assertEquals(ControlLayout.DEFAULT_ITEMS.getValue(ControlId.STEERING), fixed[ControlId.STEERING])
        assertFalse(fixed[ControlId.THROTTLE].width.isNaN())
    }
}
