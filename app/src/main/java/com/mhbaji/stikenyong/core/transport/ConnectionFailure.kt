package com.mhbaji.stikenyong.core.transport

/** Why a connection could not be opened or was lost, so the screen can say something useful. */
enum class ConnectionFailure {
    NO_WIFI,
    HOST_NOT_FOUND,
    TIMEOUT,
    REFUSED,
    UNREACHABLE,
    NO_BLUETOOTH,
    BLUETOOTH_OFF,
    BLUETOOTH_PERMISSION,
    BLUETOOTH_CONNECT,
    LINK_LOST,
    UNKNOWN,
}
