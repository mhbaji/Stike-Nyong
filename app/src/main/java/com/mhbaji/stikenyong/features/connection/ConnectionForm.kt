package com.mhbaji.stikenyong.features.connection

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mhbaji.stikenyong.core.transport.ConnectionConfig
import com.mhbaji.stikenyong.core.transport.WifiProtocol

enum class ConnectionType { WIFI, BLUETOOTH, TEST }

/** What the user has chosen in the connection dialog. Saved per profile in Phase 6. */
@Stable
class ConnectionForm {
    var type by mutableStateOf(ConnectionType.WIFI)

    var host by mutableStateOf("192.168.4.1")
    var port by mutableStateOf("8888")
    var udp by mutableStateOf(false)

    var btAddress by mutableStateOf("")
    var btName by mutableStateOf("")

    /** The connection to open, or null while the choices are not valid. */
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
