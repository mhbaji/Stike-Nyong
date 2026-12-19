package com.mhbaji.stikenyong.core.protocol

/** Which character is sent for each action. The user can change any of them. */
data class CommandMap(
    val chars: Map<Action, Char> = Action.entries.associateWith { it.defaultChar },
) {
    operator fun get(action: Action): Char = chars.getValue(action)

    fun with(action: Action, char: Char): CommandMap = copy(chars = chars + (action to char))

    /** Characters used by more than one action. Must be empty to save. */
    fun conflicts(): Map<Char, List<Action>> =
        chars.entries
            .groupBy({ it.value }, { it.key })
            .filterValues { it.size > 1 }

    /** Actions whose character is not a visible ASCII character (! to ~). */
    fun invalidActions(): List<Action> =
        chars.filterValues { it !in VALID_RANGE }.keys.toList()

    val isValid: Boolean get() = conflicts().isEmpty() && invalidActions().isEmpty()

    companion object {
        val VALID_RANGE: CharRange = '!'..'~'
    }
}
