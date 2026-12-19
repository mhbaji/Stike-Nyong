package com.mhbaji.stikenyong.features.control

import com.mhbaji.stikenyong.core.protocol.Action
import com.mhbaji.stikenyong.core.protocol.CommandSender
import com.mhbaji.stikenyong.core.protocol.ControlState
import com.mhbaji.stikenyong.core.protocol.SendMode
import com.mhbaji.stikenyong.core.protocol.Steering
import com.mhbaji.stikenyong.core.protocol.Throttle
import com.mhbaji.stikenyong.core.transport.MockTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Holds the current controls and feeds them to the sender. Phase 1 uses a mock car. */
class ControlSession(scope: CoroutineScope) {

    val transport = MockTransport()
    private val sender = CommandSender(scope, transport)

    private val _state = MutableStateFlow(ControlState())
    val state: StateFlow<ControlState> = _state.asStateFlow()

    fun connect() {
        transport.connect()
        sender.start()
    }

    fun disconnect() {
        sender.releaseAll()
        sender.stop()
        transport.disconnect()
        _state.value = ControlState()
    }

    /** Let go of everything and send the neutral characters (used when the app leaves the screen). */
    fun releaseControls() {
        _state.value = ControlState()
        sender.releaseAll()
    }

    fun setMode(mode: SendMode) {
        sender.mode = mode
    }

    fun setThrottle(throttle: Throttle) = change { it.copy(throttle = throttle) }

    fun setSteering(steering: Steering) = change { it.copy(steering = steering) }

    fun setButton(button: Action, pressed: Boolean) = change {
        it.copy(pressedButtons = if (pressed) it.pressedButtons + button else it.pressedButtons - button)
    }

    private fun change(transform: (ControlState) -> ControlState) {
        _state.value = transform(_state.value)
        sender.update(_state.value)
    }
}
