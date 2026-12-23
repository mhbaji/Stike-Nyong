package com.mhbaji.stikenyong.features.ads

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionCardTest {

    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:59", formatDuration(59_999))
        assertEquals("1:05", formatDuration(65_000))
        assertEquals("59:59", formatDuration(3_599_000))
    }

    @Test
    fun formatsHoursFromOneHour() {
        assertEquals("1:00:00", formatDuration(3_600_000))
        assertEquals("2:03:04", formatDuration(2 * 3_600_000 + 3 * 60_000 + 4_000))
    }

    @Test
    fun negativeDurationIsZero() {
        assertEquals("0:00", formatDuration(-5_000))
    }
}
