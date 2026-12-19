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
}
