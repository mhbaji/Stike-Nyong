package com.mhbaji.stikenyong.core.protocol

/** Decides which actions to send. Pure logic, no Android or I/O. */
object ControlEncoder {

    fun encode(previous: ControlState, current: ControlState, mode: SendMode): List<Action> =
        when (mode) {
            // Everything that is active right now, every time.
            SendMode.STREAM -> buildList {
                add(current.throttle.toAction())
                add(current.steering.toAction())
                addAll(current.pressedButtons.sorted())
            }

            // Only what changed since the previous state.
            SendMode.ON_PRESS -> buildList {
                if (current.throttle != previous.throttle) add(current.throttle.toAction())
                if (current.steering != previous.steering) add(current.steering.toAction())
                addAll((current.pressedButtons - previous.pressedButtons).sorted())
            }
        }
}
