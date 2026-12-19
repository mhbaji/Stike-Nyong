package com.mhbaji.stikenyong.features.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter

data class PairedDevice(val name: String, val address: String)

/** Devices already paired in the phone's Bluetooth settings. Needs BLUETOOTH_CONNECT on Android 12+. */
@SuppressLint("MissingPermission")
fun pairedDevices(adapter: BluetoothAdapter?): List<PairedDevice> {
    if (adapter == null) return emptyList()
    return try {
        adapter.bondedDevices
            .map { PairedDevice(name = it.name ?: it.address, address = it.address) }
            .sortedBy { it.name.lowercase() }
    } catch (e: SecurityException) {
        emptyList()
    }
}
