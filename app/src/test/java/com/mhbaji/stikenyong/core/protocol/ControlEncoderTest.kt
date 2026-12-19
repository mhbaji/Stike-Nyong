package com.mhbaji.stikenyong.core.protocol

import org.junit.Assert.assertEquals
import org.junit.Test

class ControlEncoderTest {

    private val idle = ControlState()

    @Test
    fun onPressSendsNothingWhenNothingChanged() {
        assertEquals(emptyList<Action>(), ControlEncoder.encode(idle, idle, SendMode.ON_PRESS))
    }

    @Test
    fun onPressSendsGasThenNeutralOnRelease() {
        val gas = idle.copy(throttle = Throttle.GAS)
        assertEquals(listOf(Action.GAS), ControlEncoder.encode(idle, gas, SendMode.ON_PRESS))
        assertEquals(listOf(Action.THROTTLE_NEUTRAL), ControlEncoder.encode(gas, idle, SendMode.ON_PRESS))
    }

    @Test
    fun onPressSwitchingGasToBrakeSendsBrake() {
        val gas = idle.copy(throttle = Throttle.GAS)
        val brake = idle.copy(throttle = Throttle.BRAKE)
        assertEquals(listOf(Action.BRAKE), ControlEncoder.encode(gas, brake, SendMode.ON_PRESS))
    }

    @Test
    fun onPressSteeringIsIndependentOfThrottle() {
        val driving = idle.copy(throttle = Throttle.GAS)
        val drivingLeft = driving.copy(steering = Steering.LEFT)
        assertEquals(listOf(Action.LEFT), ControlEncoder.encode(driving, drivingLeft, SendMode.ON_PRESS))
    }

    @Test
    fun onPressButtonsSendOnlyWhenNewlyPressed() {
        val b1 = idle.copy(pressedButtons = setOf(Action.BUTTON_1))
        val b1b2 = idle.copy(pressedButtons = setOf(Action.BUTTON_1, Action.BUTTON_2))
        assertEquals(listOf(Action.BUTTON_1), ControlEncoder.encode(idle, b1, SendMode.ON_PRESS))
        assertEquals(listOf(Action.BUTTON_2), ControlEncoder.encode(b1, b1b2, SendMode.ON_PRESS))
        assertEquals(emptyList<Action>(), ControlEncoder.encode(b1b2, b1, SendMode.ON_PRESS))
    }

    @Test
    fun streamAlwaysSendsBothAxesAndHeldButtons() {
        assertEquals(
            listOf(Action.THROTTLE_NEUTRAL, Action.STEER_NEUTRAL),
            ControlEncoder.encode(idle, idle, SendMode.STREAM),
        )
        val state = ControlState(Throttle.BRAKE, Steering.RIGHT, setOf(Action.BUTTON_3, Action.BUTTON_1))
        assertEquals(
            listOf(Action.BRAKE, Action.RIGHT, Action.BUTTON_1, Action.BUTTON_3),
            ControlEncoder.encode(state, state, SendMode.STREAM),
        )
    }
}
