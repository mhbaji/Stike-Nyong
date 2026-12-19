package com.mhbaji.stikenyong.core.transport

import kotlinx.coroutines.flow.StateFlow

enum class ConnectionStatus { DISCONNECTED, CONNECTING, CONNECTED, FAILED }

/** A way to reach the car: Wi-Fi, Bluetooth Classic, BLE (or a mock for testing). */
interface Transport {
    val status: StateFlow<ConnectionStatus>

    fun connect()

    fun disconnect()

    /** Returns false if nothing was sent (for example, not connected). */
    fun send(data: ByteArray): Boolean
}
