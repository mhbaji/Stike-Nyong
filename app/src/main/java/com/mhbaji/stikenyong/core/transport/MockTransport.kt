package com.mhbaji.stikenyong.core.transport

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Pretends to be a car: "connects" instantly and records what it receives. */
class MockTransport : Transport {

    private val _status = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    override val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _log = MutableStateFlow<List<String>>(emptyList())

    /** Everything sent, oldest first, with line breaks shown as \n and \r. */
    val log: StateFlow<List<String>> = _log.asStateFlow()

    override fun connect() {
        _status.value = ConnectionStatus.CONNECTED
    }

    override fun disconnect() {
        _status.value = ConnectionStatus.DISCONNECTED
    }

    override fun send(data: ByteArray): Boolean {
        if (_status.value != ConnectionStatus.CONNECTED) return false
        val text = data.toString(Charsets.US_ASCII)
            .replace("\r", "\\r")
            .replace("\n", "\\n")
        _log.update { (it + text).takeLast(MAX_LOG_LINES) }
        return true
    }

    fun clearLog() {
        _log.value = emptyList()
    }

    private companion object {
        const val MAX_LOG_LINES = 200
    }
}
