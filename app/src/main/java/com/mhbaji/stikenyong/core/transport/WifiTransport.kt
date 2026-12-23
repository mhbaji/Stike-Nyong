package com.mhbaji.stikenyong.core.transport

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Sends bytes to an ESP/Arduino over Wi-Fi with TCP or UDP.
 *
 * If a Wi-Fi network exists, the connection is bound to it even when that network has no internet
 * (an ESP in access-point mode), because Android would otherwise route traffic over mobile data.
 */
class WifiTransport(
    scope: CoroutineScope,
    private val config: ConnectionConfig.Wifi,
    private val connectivityManager: ConnectivityManager?,
) : ChannelTransport(scope) {

    override suspend fun run(box: Channel<ByteArray>) {
        when (config.protocol) {
            WifiProtocol.TCP -> runTcp(box)
            WifiProtocol.UDP -> runUdp(box)
        }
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
            markConnected()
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
            markConnected()
            for (data in box) {
                socket.send(DatagramPacket(data, data.size, address, config.port))
            }
        }
    }

    override fun classify(error: Exception): ConnectionFailure {
        val reason = super.classify(error)
        val noRoute = reason == ConnectionFailure.TIMEOUT ||
            reason == ConnectionFailure.UNREACHABLE ||
            reason == ConnectionFailure.HOST_NOT_FOUND
        // With a connectivity manager, no Wi-Fi network at all is the most likely cause.
        return if (noRoute && connectivityManager != null && wifiNetwork() == null) ConnectionFailure.NO_WIFI else reason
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
    }
}
