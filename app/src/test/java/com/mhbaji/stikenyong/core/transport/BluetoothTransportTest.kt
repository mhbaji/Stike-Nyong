package com.mhbaji.stikenyong.core.transport

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Test

/** The real Bluetooth link needs a phone and a paired device; only the no-Bluetooth case runs here. */
class BluetoothTransportTest {

    @Test
    fun phoneWithoutBluetoothFailsInsteadOfCrashing() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val transport = BluetoothTransport(scope, ConnectionConfig.Bluetooth("98:D3:31:FB:12:AB"), null)

        transport.connect()

        withTimeout(5000) { transport.status.first { it == ConnectionStatus.FAILED } }
        assertFalse(transport.send("F".toByteArray()))
        org.junit.Assert.assertEquals(ConnectionFailure.NO_BLUETOOTH, transport.failure.value)
        scope.cancel()
    }
}
