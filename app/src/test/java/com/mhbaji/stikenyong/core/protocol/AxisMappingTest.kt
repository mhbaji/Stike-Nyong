package com.mhbaji.stikenyong.core.protocol

import org.junit.Assert.assertEquals
import org.junit.Test

class AxisMappingTest {

    @Test
    fun centreAndSmallMovesAreNeutral() {
        assertEquals(Throttle.NEUTRAL, AxisMapping.throttle(0f))
        assertEquals(Throttle.NEUTRAL, AxisMapping.throttle(0.29f))
        assertEquals(Throttle.NEUTRAL, AxisMapping.throttle(-0.29f))
        assertEquals(Steering.NEUTRAL, AxisMapping.steering(0.1f))
    }

    @Test
    fun upIsGasAndDownIsBrake() {
        assertEquals(Throttle.GAS, AxisMapping.throttle(0.3f))
        assertEquals(Throttle.GAS, AxisMapping.throttle(1f))
        assertEquals(Throttle.BRAKE, AxisMapping.throttle(-0.3f))
        assertEquals(Throttle.BRAKE, AxisMapping.throttle(-1f))
    }

    @Test
    fun rightIsPositiveAndLeftIsNegative() {
        assertEquals(Steering.RIGHT, AxisMapping.steering(0.8f))
        assertEquals(Steering.LEFT, AxisMapping.steering(-0.8f))
    }
}
