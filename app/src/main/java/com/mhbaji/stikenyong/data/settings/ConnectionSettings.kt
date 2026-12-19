package com.mhbaji.stikenyong.data.settings

import com.mhbaji.stikenyong.core.transport.ConnectionConfig
import com.mhbaji.stikenyong.core.transport.WifiProtocol

enum class ConnectionType { WIFI, BLUETOOTH, TEST }

/** How a profile connects. Kept as plain text fields so they can be edited as typed. */
data class ConnectionSettings(
    val type: ConnectionType = ConnectionType.WIFI,
    val host: String = "192.168.4.1",
    val port: String = "8888",
    val udp: Boolean = false,
    val btAddress: String = "",
    val btName: String = "",
) {
    /** The connection to open, or null while the choices are incomplete or invalid. */
    fun toConfig(): ConnectionConfig? = when (type) {
        ConnectionType.TEST -> ConnectionConfig.Mock

        ConnectionType.BLUETOOTH ->
            ConnectionConfig.Bluetooth(btAddress, btName.ifBlank { btAddress }).takeIf { it.isValid }

        ConnectionType.WIFI -> {
            val portNumber = port.trim().toIntOrNull()
            if (portNumber == null) {
                null
            } else {
                ConnectionConfig.Wifi(
                    host = host.trim(),
                    port = portNumber,
                    protocol = if (udp) WifiProtocol.UDP else WifiProtocol.TCP,
                ).takeIf { it.isValid }
            }
        }
    }
}
