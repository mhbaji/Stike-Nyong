package com.mhbaji.stikenyong.core.transport

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionConfigTest {

    @Test
    fun validWifiConfig() {
        assertTrue(ConnectionConfig.Wifi("192.168.4.1", 8888).isValid)
        assertTrue(ConnectionConfig.Wifi("esp.local", 1, WifiProtocol.UDP).isValid)
        assertTrue(ConnectionConfig.Wifi("10.0.0.5", 65535).isValid)
    }

    @Test
    fun invalidWifiConfig() {
        assertFalse(ConnectionConfig.Wifi("", 8888).isValid)
        assertFalse(ConnectionConfig.Wifi("   ", 8888).isValid)
        assertFalse(ConnectionConfig.Wifi("192.168.4.1", 0).isValid)
        assertFalse(ConnectionConfig.Wifi("192.168.4.1", 65536).isValid)
    }

    @Test
    fun bluetoothAddressMustLookLikeAMacAddress() {
        assertTrue(ConnectionConfig.Bluetooth("98:D3:31:FB:12:AB").isValid)
        assertTrue(ConnectionConfig.Bluetooth("aa:bb:cc:dd:ee:ff", "ESP32 Car").isValid)
        assertFalse(ConnectionConfig.Bluetooth("").isValid)
        assertFalse(ConnectionConfig.Bluetooth("98:D3:31:FB:12").isValid)
        assertFalse(ConnectionConfig.Bluetooth("98-D3-31-FB-12-AB").isValid)
        assertFalse(ConnectionConfig.Bluetooth("ZZ:D3:31:FB:12:AB").isValid)
    }
}
