package com.mhbaji.stikenyong.core.protocol

/**
 * Turns a joystick position (-1..1) into a discrete state.
 * Vertical: +1 = up (gas), -1 = down (brake).
 * Horizontal: +1 = right, -1 = left.
 * Anything inside the dead zone counts as neutral.
 */
object AxisMapping {
    const val THRESHOLD = 0.3f

    fun throttle(value: Float): Throttle = when {
        value >= THRESHOLD -> Throttle.GAS
        value <= -THRESHOLD -> Throttle.BRAKE
        else -> Throttle.NEUTRAL
    }

    fun steering(value: Float): Steering = when {
        value >= THRESHOLD -> Steering.RIGHT
        value <= -THRESHOLD -> Steering.LEFT
        else -> Steering.NEUTRAL
    }
}
