package com.mhbaji.stikenyong.core.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException
import java.util.UUID

/**
 * Sends bytes over Bluetooth Classic (Serial Port Profile): HC-05, HC-06, or an ESP32 using BluetoothSerial.
 * The device must already be paired in the phone's Bluetooth settings.
 * Android 12 and newer need the BLUETOOTH_CONNECT permission before [connect] (the UI asks for it).
 */
class BluetoothTransport(
    scope: CoroutineScope,
    private val config: ConnectionConfig.Bluetooth,
    private val adapter: BluetoothAdapter?,
) : ChannelTransport(scope) {

    @Volatile
    private var rfcommSocket: BluetoothSocket? = null

    @SuppressLint("MissingPermission")
    override suspend fun run(box: Channel<ByteArray>) {
        val bluetooth = adapter ?: throw IOException("This phone has no Bluetooth")
        val device = bluetooth.getRemoteDevice(config.address)
        val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
        rfcommSocket = socket
        socket.use {
            it.connect()
            currentCoroutineContext().ensureActive()
            val out = it.outputStream
            markConnected()
            for (data in box) {
                out.write(data)
                out.flush()
            }
        }
    }

    override fun classify(error: Exception): ConnectionFailure = when {
        adapter == null -> ConnectionFailure.NO_BLUETOOTH
        error is SecurityException -> ConnectionFailure.BLUETOOTH_PERMISSION
        !adapter.isEnabled -> ConnectionFailure.BLUETOOTH_OFF
        else -> ConnectionFailure.BLUETOOTH_CONNECT
    }

    /** Closing the socket makes a blocking connect() stop at once. */
    override fun abortConnecting() {
        runCatching { rfcommSocket?.close() }
    }

    private companion object {
        /** The standard Serial Port Profile id used by HC-05, HC-06 and ESP32 BluetoothSerial. */
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
