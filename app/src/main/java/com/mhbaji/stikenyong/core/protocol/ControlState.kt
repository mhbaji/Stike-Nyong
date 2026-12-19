package com.mhbaji.stikenyong.core.protocol

/** What the user is doing with their fingers right now. */
data class ControlState(
    val throttle: Throttle = Throttle.NEUTRAL,
    val steering: Steering = Steering.NEUTRAL,
    /** Subset of BUTTON_1..BUTTON_3 currently held down. */
    val pressedButtons: Set<Action> = emptySet(),
)
