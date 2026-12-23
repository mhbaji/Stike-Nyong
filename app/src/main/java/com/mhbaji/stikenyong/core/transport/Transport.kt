package com.mhbaji.stikenyong.core.transport

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ConnectionStatus { DISCONNECTED, CONNECTING, CONNECTED, FAILED }

private val NO_FAILURE: StateFlow<ConnectionFailure?> = MutableStateFlow<ConnectionFailure?>(null).asStateFlow()

/** A way to reach the car: Wi-Fi, Bluetooth Classic, BLE (or a mock for testing). */
interface Transport {
    val status: StateFlow<ConnectionStatus>

    /** Set (before [status] becomes FAILED) when the link failed; null otherwise. */
    val failure: StateFlow<ConnectionFailure?> get() = NO_FAILURE

    fun connect()

    fun disconnect()

    /** Returns false if nothing was sent (for example, not connected). */
    fun send(data: ByteArray): Boolean
}
