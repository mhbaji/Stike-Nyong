package com.mhbaji.stikenyong.data.profiles

import com.mhbaji.stikenyong.core.protocol.CommandMap
import com.mhbaji.stikenyong.core.protocol.SendMode
import com.mhbaji.stikenyong.core.protocol.Terminator
import com.mhbaji.stikenyong.data.settings.ConnectionSettings

/** Everything one person has set up: how to connect, what to send, and how the buttons are named. */
data class Profile(
    val id: String,
    val name: String,
    val connection: ConnectionSettings = ConnectionSettings(),
    val sendMode: SendMode = SendMode.ON_PRESS,
    val streamIntervalMs: Long = DEFAULT_INTERVAL_MS,
    val terminator: Terminator = Terminator.NONE,
    val commands: CommandMap = CommandMap(),
    /** Names of the three custom buttons. Blank means the default name ("Button 1"). */
    val buttonLabels: List<String> = List(BUTTON_COUNT) { "" },
    val theme: ThemeMode = ThemeMode.DARK,
    val background: Background = Background(),
    /** Where each control sits and how big it is. */
    val layout: ControlLayout = ControlLayout(),
) {
    companion object {
        const val BUTTON_COUNT = 3
        const val MAX_NAME_LENGTH = 24
        const val MAX_BUTTON_LABEL_LENGTH = 12
        const val MIN_INTERVAL_MS = 20L
        const val MAX_INTERVAL_MS = 500L
        const val DEFAULT_INTERVAL_MS = 50L
    }
}
