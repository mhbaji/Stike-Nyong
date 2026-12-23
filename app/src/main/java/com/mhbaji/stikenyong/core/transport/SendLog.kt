package com.mhbaji.stikenyong.core.transport

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The most recent things sent, oldest first, with line breaks shown as \n and \r. */
class SendLog(private val maxLines: Int = 200) {

    private val _lines = MutableStateFlow<List<String>>(emptyList())
    val lines: StateFlow<List<String>> = _lines.asStateFlow()

    /** How many writes were accepted since the last [clear]. */
    @Volatile
    var total: Int = 0
        private set

    fun add(data: ByteArray) {
        total++
        val text = data.toString(Charsets.US_ASCII)
            .replace("\r", "\\r")
            .replace("\n", "\\n")
        _lines.update { (it + text).takeLast(maxLines) }
    }

    fun clear() {
        total = 0
        _lines.value = emptyList()
    }
}

/** Passes everything to [inner] and records what was actually accepted for sending. */
class LoggingTransport(
    private val inner: Transport,
    private val log: SendLog,
) : Transport by inner {

    override fun send(data: ByteArray): Boolean {
        val sent = inner.send(data)
        if (sent) log.add(data)
        return sent
    }
}
