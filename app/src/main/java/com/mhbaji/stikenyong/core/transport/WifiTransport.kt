package com.mhbaji.stikenyong.core.transport

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Sends bytes to an ESP/Arduino over Wi-Fi with TCP or UDP.
 *
 * Writes go through a small queue handled on a background thread, so [send] never blocks the screen.
 * If a Wi-Fi network exists, the connection is bound to it even when that network has no internet
 * (an ESP in access-point mode), because Android would otherwise route traffic over mobile data.
 * There is no automatic reconnect: after a failure the user taps Connect again.
 */
class WifiTransport(
    private val scope: CoroutineScope,
    private val config: ConnectionConfig.Wifi,
    private val connectivityManager: ConnectivityManager?,
) : Transport {

    private val _status = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    override val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private var job: Job? = null
    private var outbox = newOutbox()

    override fun connect() {
        if (job?.isActive == true) return
        val box = newOutbox()
        outbox = box
        _status.value = ConnectionStatus.CONNECTING
        job = scope.launch(Dispatchers.IO) {
            try {
                when (config.protocol) {
                    WifiProtocol.TCP -> runTcp(box)
                    WifiProtocol.UDP -> runUdp(box)
                }
                _status.value = ConnectionStatus.DISCONNECTED
            } catch (e: CancellationException) {
                _status.value = ConnectionStatus.DISCONNECTED
                throw e
            } catch (e: Exception) {
                _status.value = ConnectionStatus.FAILED
            } finally {
                box.close()
            }
        }
    }

    /** Whatever is already queued is still sent, then the connection closes. */
    override fun disconnect() {
        outbox.close()
        if (_status.value == ConnectionStatus.CONNECTING) {
            job?.cancel()
        } else if (job?.isActive != true) {
            _status.value = ConnectionStatus.DISCONNECTED
        }
    }

    override fun send(data: ByteArray): Boolean {
        if (_status.value != ConnectionStatus.CONNECTED) return false
        return outbox.trySend(data).isSuccess
    }

    private suspend fun runTcp(box: Channel<ByteArray>) {
        val network = wifiNetwork()
        val address = resolve(network)
        val socket = network?.socketFactory?.createSocket() ?: Socket()
        socket.use {
            it.tcpNoDelay = true
            it.connect(InetSocketAddress(address, config.port), CONNECT_TIMEOUT_MS)
            currentCoroutineContext().ensureActive()
            val out = it.getOutputStream()
            _status.value = ConnectionStatus.CONNECTED
            for (data in box) {
                out.write(data)
                out.flush()
            }
        }
    }

    private suspend fun runUdp(box: Channel<ByteArray>) {
        val network = wifiNetwork()
        val address = resolve(network)
        DatagramSocket().use { socket ->
            network?.bindSocket(socket)
            currentCoroutineContext().ensureActive()
            _status.value = ConnectionStatus.CONNECTED
            for (data in box) {
                socket.send(DatagramPacket(data, data.size, address, config.port))
            }
        }
    }

    private fun resolve(network: Network?): InetAddress =
        network?.getByName(config.host) ?: InetAddress.getByName(config.host)

    @Suppress("DEPRECATION")
    private fun wifiNetwork(): Network? {
        val cm = connectivityManager ?: return null
        return cm.allNetworks.firstOrNull { network ->
            cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 5000
        const val OUTBOX_SIZE = 64

        fun newOutbox() = Channel<ByteArray>(OUTBOX_SIZE, BufferOverflow.DROP_OLDEST)
    }
}
