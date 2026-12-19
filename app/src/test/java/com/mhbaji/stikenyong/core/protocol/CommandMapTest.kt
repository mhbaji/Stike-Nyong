package com.mhbaji.stikenyong.core.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandMapTest {

    @Test
    fun defaultsMatchTheSpec() {
        val map = CommandMap()
        assertEquals('F', map[Action.GAS])
        assertEquals('B', map[Action.BRAKE])
        assertEquals('S', map[Action.THROTTLE_NEUTRAL])
        assertEquals('L', map[Action.LEFT])
        assertEquals('R', map[Action.RIGHT])
        assertEquals('C', map[Action.STEER_NEUTRAL])
        assertEquals('1', map[Action.BUTTON_1])
        assertTrue(map.isValid)
    }

    @Test
    fun brakeCharacterCanBeChanged() {
        val map = CommandMap().with(Action.BRAKE, 'X')
        assertEquals('X', map[Action.BRAKE])
        assertTrue(map.isValid)
    }

    @Test
    fun duplicateCharacterIsReportedAsConflict() {
        val map = CommandMap().with(Action.BRAKE, 'F')
        assertFalse(map.isValid)
        assertEquals(setOf(Action.GAS, Action.BRAKE), map.conflicts().getValue('F').toSet())
    }

    @Test
    fun spaceAndNonAsciiAreInvalid() {
        assertFalse(CommandMap().with(Action.GAS, ' ').isValid)
        assertFalse(CommandMap().with(Action.GAS, 'é').isValid)
        assertEquals(listOf(Action.GAS), CommandMap().with(Action.GAS, ' ').invalidActions())
    }
}
