package com.mhbaji.stikenyong.core.protocol

import com.mhbaji.stikenyong.core.transport.Transport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Turns control changes into characters on a [Transport].
 * Call everything from one thread (the main thread) and give it a main-thread [scope].
 */
class CommandSender(
    private val scope: CoroutineScope,
    transport: Transport? = null,
) {
    /** The link to the car. Nothing is sent while this is null. */
    var transport: Transport? = transport

    var map: CommandMap = CommandMap()

    var terminator: Terminator = Terminator.NONE

    var mode: SendMode = SendMode.ON_PRESS
        set(value) {
            field = value
            restartStream()
        }

    /** Time between characters in STREAM mode, kept between 20 and 500 ms. */
    var intervalMs: Long = 50L
        set(value) {
            field = value.coerceIn(MIN_INTERVAL_MS, MAX_INTERVAL_MS)
            restartStream()
        }

    private var current = ControlState()
    private var running = false
    private var streamJob: Job? = null

    /** Call when the user's fingers change something. */
    fun update(next: ControlState) {
        val previous = current
        current = next
        if (mode == SendMode.ON_PRESS) {
            send(ControlEncoder.encode(previous, next, SendMode.ON_PRESS))
        }
    }

    /** Begin streaming (only does something in STREAM mode). Call after connecting. */
    fun start() {
        running = true
        restartStream()
    }

    fun stop() {
        running = false
        restartStream()
    }

    /** Safety: forget all input and send both neutral characters right away. */
    fun releaseAll() {
        current = ControlState()
        send(listOf(Action.THROTTLE_NEUTRAL, Action.STEER_NEUTRAL))
    }

    private fun restartStream() {
        streamJob?.cancel()
        streamJob = null
        if (!running || mode != SendMode.STREAM) return
        streamJob = scope.launch {
            while (isActive) {
                send(ControlEncoder.encode(current, current, SendMode.STREAM))
                delay(intervalMs)
            }
        }
    }

    private fun send(actions: List<Action>) {
        if (actions.isEmpty()) return
        val text = actions.joinToString(separator = "") { map[it].toString() + terminator.text }
        transport?.send(text.toByteArray(Charsets.US_ASCII))
    }

    companion object {
        const val MIN_INTERVAL_MS = 20L
        const val MAX_INTERVAL_MS = 500L
    }
}
