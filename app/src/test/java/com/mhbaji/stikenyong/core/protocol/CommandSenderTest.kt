package com.mhbaji.stikenyong.core.protocol

import com.mhbaji.stikenyong.core.transport.MockTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.Assert.assertEquals
import org.junit.Test

/** Only on-press behaviour is tested here; the stream timer needs a test dispatcher (later). */
class CommandSenderTest {

    private fun newSender(transport: MockTransport) =
        CommandSender(CoroutineScope(Job()), transport).also { transport.connect() }

    @Test
    fun sendsCharactersFromTheMapWhenPressed() {
        val transport = MockTransport()
        val sender = newSender(transport)
        sender.map = sender.map.with(Action.BRAKE, 'X')

        sender.update(ControlState(throttle = Throttle.BRAKE))
        sender.update(ControlState())

        assertEquals(listOf("X", "S"), transport.log.value)
    }

    @Test
    fun appendsTheTerminatorToEveryCharacter() {
        val transport = MockTransport()
        val sender = newSender(transport)
        sender.terminator = Terminator.LF

        sender.update(ControlState(steering = Steering.LEFT))

        assertEquals(listOf("L\\n"), transport.log.value)
    }

    @Test
    fun releaseAllSendsBothNeutrals() {
        val transport = MockTransport()
        val sender = newSender(transport)

        sender.releaseAll()

        assertEquals(listOf("SC"), transport.log.value)
    }

    @Test
    fun sendsNothingWhileDisconnected() {
        val transport = MockTransport()
        val sender = CommandSender(CoroutineScope(Job()), transport)

        sender.update(ControlState(throttle = Throttle.GAS))

        assertEquals(emptyList<String>(), transport.log.value)
    }
}
