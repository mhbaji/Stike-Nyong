package com.mhbaji.stikenyong.core.protocol

/** Everything the app can send. Each action maps to exactly one character. */
enum class Action(val defaultChar: Char) {
    GAS('F'),
    BRAKE('B'),
    THROTTLE_NEUTRAL('S'),
    LEFT('L'),
    RIGHT('R'),
    STEER_NEUTRAL('C'),
    BUTTON_1('1'),
    BUTTON_2('2'),
    BUTTON_3('3');

    val isButton: Boolean get() = ordinal >= BUTTON_1.ordinal
}

/** Right-hand control position: up = gas, down = brake, centre = neutral. */
enum class Throttle { NEUTRAL, GAS, BRAKE }

/** Left-hand control position. */
enum class Steering { NEUTRAL, LEFT, RIGHT }

enum class SendMode {
    /** Send the current state every interval, continuously. */
    STREAM,

    /** Send only when something changes (press, direction change, release). */
    ON_PRESS,
}

/** Optional text appended after every character. Default is none. */
enum class Terminator(val text: String) {
    NONE(""),
    LF("\n"),
    CRLF("\r\n"),
}

fun Throttle.toAction(): Action = when (this) {
    Throttle.NEUTRAL -> Action.THROTTLE_NEUTRAL
    Throttle.GAS -> Action.GAS
    Throttle.BRAKE -> Action.BRAKE
}

fun Steering.toAction(): Action = when (this) {
    Steering.NEUTRAL -> Action.STEER_NEUTRAL
    Steering.LEFT -> Action.LEFT
    Steering.RIGHT -> Action.RIGHT
}
