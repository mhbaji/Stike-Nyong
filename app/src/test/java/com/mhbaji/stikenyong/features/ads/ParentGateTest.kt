package com.mhbaji.stikenyong.features.ads

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ParentGateTest {

    @Test
    fun acceptsTheRightProduct() {
        val gate = ParentGate(Random(1))
        assertTrue(gate.check((gate.a * gate.b).toString()))
        assertTrue(gate.check("  ${gate.a * gate.b} "))
    }

    @Test
    fun rejectsWrongOrEmptyAnswers() {
        val gate = ParentGate(Random(1))
        assertFalse(gate.check((gate.a * gate.b + 1).toString()))
        assertFalse(gate.check(""))
        assertFalse(gate.check("abc"))
        assertFalse(gate.check((gate.a + gate.b).toString()))
    }

    @Test
    fun factorsStayInTheExpectedRange() {
        repeat(200) { seed ->
            val gate = ParentGate(Random(seed))
            assertTrue(gate.a in 6..9)
            assertTrue(gate.b in 6..9)
        }
    }
}
