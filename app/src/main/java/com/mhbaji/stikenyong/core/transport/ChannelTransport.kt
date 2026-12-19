package com.mhbaji.stikenyong.core.transport

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Shared behaviour for links that write bytes from a background thread.
 *
 * [send] only puts bytes in a small queue, so it never blocks the screen. A subclass opens the link in
 * [run], calls [markConnected] once it is open, then writes everything from the queue until it is closed.
 * [disconnect] closes the queue: bytes already queued are still written, then the link closes.
 * There is no automatic reconnect: after a failure the user taps Connect again.
 */
abstract class ChannelTransport(private val scope: CoroutineScope) : Transport {

    private val _status = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    override val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private var job: Job? = null
    private var outbox = newOutbox()

    @Volatile
    private var closedByUser = false

    /** Open the link, call [markConnected], then write each item of [box] until it is closed. */
    protected abstract suspend fun run(box: Channel<ByteArray>)

    /** Called when the user disconnects while still connecting; unblock a blocking connect here. */
    protected open fun abortConnecting() {}

    protected fun markConnected() {
        _status.value = ConnectionStatus.CONNECTED
    }

    override fun connect() {
        if (job?.isActive == true) return
        closedByUser = false
        val box = newOutbox()
        outbox = box
        _status.value = ConnectionStatus.CONNECTING
        job = scope.launch(Dispatchers.IO) {
            try {
                run(box)
                _status.value = ConnectionStatus.DISCONNECTED
            } catch (e: CancellationException) {
                _status.value = ConnectionStatus.DISCONNECTED
                throw e
            } catch (e: Exception) {
                _status.value = if (closedByUser) ConnectionStatus.DISCONNECTED else ConnectionStatus.FAILED
            } finally {
                box.close()
            }
        }
    }

    override fun disconnect() {
        outbox.close()
        if (_status.value == ConnectionStatus.CONNECTING) {
            closedByUser = true
            abortConnecting()
            job?.cancel()
        } else if (job?.isActive != true) {
            _status.value = ConnectionStatus.DISCONNECTED
        }
    }

    override fun send(data: ByteArray): Boolean {
        if (_status.value != ConnectionStatus.CONNECTED) return false
        return outbox.trySend(data).isSuccess
    }

    private companion object {
        const val OUTBOX_SIZE = 64

        fun newOutbox() = Channel<ByteArray>(OUTBOX_SIZE, BufferOverflow.DROP_OLDEST)
    }
}
