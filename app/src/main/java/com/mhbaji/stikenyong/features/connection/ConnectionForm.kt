package com.mhbaji.stikenyong.features.connection

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mhbaji.stikenyong.core.transport.ConnectionConfig
import com.mhbaji.stikenyong.core.transport.WifiProtocol

/** What the user has typed in the connection dialog. Saved per profile in Phase 6. */
@Stable
class ConnectionForm {
    var useWifi by mutableStateOf(true)
    var host by mutableStateOf("192.168.4.1")
    var port by mutableStateOf("8888")
    var udp by mutableStateOf(false)

    /** The connection to open, or null while the fields are not valid. */
    fun toConfig(): ConnectionConfig? {
        if (!useWifi) return ConnectionConfig.Mock
        val portNumber = port.trim().toIntOrNull() ?: return null
        val config = ConnectionConfig.Wifi(
            host = host.trim(),
            port = portNumber,
            protocol = if (udp) WifiProtocol.UDP else WifiProtocol.TCP,
        )
        return config.takeIf { it.isValid }
    }
}
