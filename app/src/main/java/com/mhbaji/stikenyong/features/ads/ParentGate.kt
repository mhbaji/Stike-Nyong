package com.mhbaji.stikenyong.features.ads

import kotlin.random.Random

/**
 * A small multiplication question that a young child is unlikely to answer, shown before a rewarded ad
 * is offered. It is only a speed bump, not security.
 */
class ParentGate(random: Random = Random.Default) {
    val a: Int = random.nextInt(MIN_FACTOR, MAX_FACTOR + 1)
    val b: Int = random.nextInt(MIN_FACTOR, MAX_FACTOR + 1)

    private val answer = a * b

    fun check(input: String): Boolean = input.trim().toIntOrNull() == answer

    private companion object {
        const val MIN_FACTOR = 6
        const val MAX_FACTOR = 9
    }
}
