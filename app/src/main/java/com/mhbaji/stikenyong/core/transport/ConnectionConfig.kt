package com.mhbaji.stikenyong.core.transport

enum class WifiProtocol { TCP, UDP }

/** Where and how to connect. */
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

    /** Bluetooth Classic to a device that is already paired. [address] looks like AA:BB:CC:DD:EE:FF. */
    data class Bluetooth(
        val address: String,
        val name: String = address,
    ) : ConnectionConfig {
        val isValid: Boolean get() = ADDRESS_PATTERN.matches(address)

        private companion object {
            val ADDRESS_PATTERN = Regex("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$")
        }
    }
}
