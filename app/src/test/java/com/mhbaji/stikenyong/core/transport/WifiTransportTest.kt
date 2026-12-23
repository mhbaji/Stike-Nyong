package com.mhbaji.stikenyong.core.transport

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.ServerSocket

/** Real sockets on localhost; no Android network involved (connectivity manager is null). */
class WifiTransportTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() {
        scope.cancel()
    }

    private suspend fun WifiTransport.waitFor(expected: ConnectionStatus) {
        withTimeout(5000) { status.first { it == expected } }
    }

    @Test
    fun tcpSendsQueuedBytesThenCloses() = runBlocking {
        ServerSocket(0).use { server ->
            server.soTimeout = 5000
            val transport = WifiTransport(scope, ConnectionConfig.Wifi("127.0.0.1", server.localPort), null)

            transport.connect()
            val client = server.accept()
            transport.waitFor(ConnectionStatus.CONNECTED)

            assertTrue(transport.send("F".toByteArray()))
            assertTrue(transport.send("S".toByteArray()))
            transport.disconnect()

            client.soTimeout = 5000
            assertEquals("FS", String(client.getInputStream().readBytes()))
            transport.waitFor(ConnectionStatus.DISCONNECTED)
            assertFalse(transport.send("X".toByteArray()))
        }
    }

    @Test
    fun refusedConnectionSaysWhy() = runBlocking {
        val closedPort = ServerSocket(0).use { it.localPort }
        val transport = WifiTransport(scope, ConnectionConfig.Wifi("127.0.0.1", closedPort), null)

        transport.connect()
        transport.waitFor(ConnectionStatus.FAILED)

        assertEquals(ConnectionFailure.REFUSED, transport.failure.value)
    }

    @Test
    fun udpSendsOneDatagramPerWrite() = runBlocking {
        DatagramSocket(0).use { server ->
            server.soTimeout = 5000
            val config = ConnectionConfig.Wifi("127.0.0.1", server.localPort, WifiProtocol.UDP)
            val transport = WifiTransport(scope, config, null)

            transport.connect()
            transport.waitFor(ConnectionStatus.CONNECTED)
            assertTrue(transport.send("L".toByteArray()))

            val buffer = ByteArray(16)
            val packet = DatagramPacket(buffer, buffer.size)
            server.receive(packet)
            assertEquals("L", String(packet.data, 0, packet.length))
            transport.disconnect()
        }
    }

    @Test
    fun connectionRefusedBecomesFailed() = runBlocking {
        val closedPort = ServerSocket(0).use { it.localPort }
        val transport = WifiTransport(scope, ConnectionConfig.Wifi("127.0.0.1", closedPort), null)

        transport.connect()

        transport.waitFor(ConnectionStatus.FAILED)
        assertFalse(transport.send("F".toByteArray()))
    }
}
