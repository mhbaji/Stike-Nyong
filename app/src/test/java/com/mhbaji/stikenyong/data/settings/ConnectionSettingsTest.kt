package com.mhbaji.stikenyong.data.settings

import com.mhbaji.stikenyong.core.transport.ConnectionConfig
import com.mhbaji.stikenyong.core.transport.WifiProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConnectionSettingsTest {

    @Test
    fun defaultsPointAtAnEspAccessPoint() {
        assertEquals(
            ConnectionConfig.Wifi("192.168.4.1", 8888, WifiProtocol.TCP),
            ConnectionSettings().toConfig(),
        )
    }

    @Test
    fun wifiTrimsTextAndPicksUdp() {
        val settings = ConnectionSettings(host = " 10.0.0.7 ", port = " 9000 ", udp = true)
        assertEquals(ConnectionConfig.Wifi("10.0.0.7", 9000, WifiProtocol.UDP), settings.toConfig())
    }

    @Test
    fun badWifiValuesGiveNoConfig() {
        assertNull(ConnectionSettings(port = "").toConfig())
        assertNull(ConnectionSettings(port = "70000").toConfig())
        assertNull(ConnectionSettings(host = "  ").toConfig())
    }

    @Test
    fun bluetoothNeedsAPickedDevice() {
        val type = ConnectionType.BLUETOOTH
        assertNull(ConnectionSettings(type = type).toConfig())
        assertEquals(
            ConnectionConfig.Bluetooth("98:D3:31:FB:12:AB", "HC-05"),
            ConnectionSettings(type = type, btAddress = "98:D3:31:FB:12:AB", btName = "HC-05").toConfig(),
        )
    }

    @Test
    fun testTypeAlwaysWorks() {
        assertEquals(ConnectionConfig.Mock, ConnectionSettings(type = ConnectionType.TEST, port = "x").toConfig())
    }
}
