package com.mhbaji.stikenyong.features.control

import android.bluetooth.BluetoothAdapter
import android.net.ConnectivityManager
import com.mhbaji.stikenyong.core.protocol.Action
import com.mhbaji.stikenyong.core.protocol.CommandSender
import com.mhbaji.stikenyong.core.protocol.ControlState
import com.mhbaji.stikenyong.core.protocol.Steering
import com.mhbaji.stikenyong.core.protocol.Throttle
import com.mhbaji.stikenyong.core.transport.BluetoothTransport
import com.mhbaji.stikenyong.core.transport.ConnectionConfig
import com.mhbaji.stikenyong.core.transport.ConnectionFailure
import com.mhbaji.stikenyong.core.transport.ConnectionStatus
import com.mhbaji.stikenyong.core.transport.LoggingTransport
import com.mhbaji.stikenyong.core.transport.MockTransport
import com.mhbaji.stikenyong.core.transport.SendLog
import com.mhbaji.stikenyong.core.transport.Transport
import com.mhbaji.stikenyong.core.transport.WifiTransport
import com.mhbaji.stikenyong.data.profiles.Profile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Holds the current controls and the connection, and feeds the controls to the sender. */
class ControlSession(
    private val scope: CoroutineScope,
    private val connectivityManager: ConnectivityManager? = null,
    private val bluetoothAdapter: BluetoothAdapter? = null,
) {
    val log = SendLog()

    private val sender = CommandSender(scope)

    private val _status = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _failure = MutableStateFlow<ConnectionFailure?>(null)
    val failure: StateFlow<ConnectionFailure?> = _failure.asStateFlow()

    private val _state = MutableStateFlow(ControlState())
    val state: StateFlow<ControlState> = _state.asStateFlow()

    private var transport: Transport? = null
    private var statusJob: Job? = null

    fun connect(config: ConnectionConfig) {
        statusJob?.cancel()
        transport?.disconnect()
        log.clear()

        val inner: Transport = when (config) {
            ConnectionConfig.Mock -> MockTransport()
            is ConnectionConfig.Wifi -> WifiTransport(scope, config, connectivityManager)
            is ConnectionConfig.Bluetooth -> BluetoothTransport(scope, config, bluetoothAdapter)
        }
        val link = LoggingTransport(inner, log)
        transport = link
        sender.transport = link

        statusJob = scope.launch {
            link.status.collect { status ->
                _failure.value = if (status == ConnectionStatus.FAILED) link.failure.value else null
                _status.value = status
                when (status) {
                    ConnectionStatus.CONNECTED -> sender.start()
                    ConnectionStatus.DISCONNECTED, ConnectionStatus.FAILED -> linkLost()
                    ConnectionStatus.CONNECTING -> Unit
                }
            }
        }
        link.connect()
    }

    /** Sends the neutral characters, then closes the connection. */
    fun disconnect() {
        sender.releaseAll()
        sender.stop()
        transport?.disconnect()
    }

    /** Let go of everything and send the neutral characters (used when the app leaves the screen). */
    fun releaseControls() {
        _state.value = ControlState()
        sender.releaseAll()
    }

    /** Use this profile's characters, terminator, send mode and interval. Takes effect immediately. */
    fun applyProfile(profile: Profile) {
        sender.map = profile.commands
        sender.terminator = profile.terminator
        sender.intervalMs = profile.streamIntervalMs
        sender.mode = profile.sendMode
    }

    fun setThrottle(throttle: Throttle) = change { it.copy(throttle = throttle) }

    fun setSteering(steering: Steering) = change { it.copy(steering = steering) }

    fun setButton(button: Action, pressed: Boolean) = change {
        it.copy(pressedButtons = if (pressed) it.pressedButtons + button else it.pressedButtons - button)
    }

    /** The link is gone (closed or failed): stop streaming and forget the controls. */
    private fun linkLost() {
        sender.stop()
        _state.value = ControlState()
    }

    private fun change(transform: (ControlState) -> ControlState) {
        _state.value = transform(_state.value)
        sender.update(_state.value)
    }
}
