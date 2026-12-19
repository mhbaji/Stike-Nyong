package com.mhbaji.stikenyong.core.transport

enum class WifiProtocol { TCP, UDP }

/** Where and how to connect. Bluetooth variants are added in Phase 4. */
sealed interface ConnectionConfig {

    /** A pretend car for testing: connects instantly and sends nowhere. */
    data object Mock : ConnectionConfig

    data class Wifi(
        val host: String,
        val port: Int,
        val protocol: WifiProtocol = WifiProtocol.TCP,
    ) : ConnectionConfig {
        val isValid: Boolean get() = host.isNotBlank() && port in 1..65535
    }
}
