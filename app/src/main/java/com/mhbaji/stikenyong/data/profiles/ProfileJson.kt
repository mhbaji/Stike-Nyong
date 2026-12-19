package com.mhbaji.stikenyong.data.profiles

import com.mhbaji.stikenyong.core.protocol.Action
import com.mhbaji.stikenyong.core.protocol.CommandMap
import com.mhbaji.stikenyong.core.protocol.SendMode
import com.mhbaji.stikenyong.core.protocol.Terminator
import com.mhbaji.stikenyong.data.settings.ConnectionSettings
import com.mhbaji.stikenyong.data.settings.ConnectionType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads and writes a [Profile] as JSON. Reading is forgiving: anything missing or invalid falls back to
 * the default, so files from older or newer versions of the app still open.
 */
object ProfileJson {
    const val SCHEMA_VERSION = 1

    fun toJson(profile: Profile): JSONObject = JSONObject().apply {
        put("schemaVersion", SCHEMA_VERSION)
        put("id", profile.id)
        put("name", profile.name)
        put(
            "connection",
            JSONObject().apply {
                put("type", profile.connection.type.name)
                put("host", profile.connection.host)
                put("port", profile.connection.port)
                put("udp", profile.connection.udp)
                put("btAddress", profile.connection.btAddress)
                put("btName", profile.connection.btName)
            },
        )
        put("sendMode", profile.sendMode.name)
        put("streamIntervalMs", profile.streamIntervalMs)
        put("terminator", profile.terminator.name)
        put(
            "commands",
            JSONObject().apply {
                Action.entries.forEach { put(it.name, profile.commands[it].toString()) }
            },
        )
        put("buttonLabels", JSONArray(profile.buttonLabels))
    }

    /** Returns null only when there is no usable id. */
    fun fromJson(json: JSONObject): Profile? {
        val id = json.optString("id").trim()
        if (id.isEmpty()) return null

        val defaults = ConnectionSettings()
        val c = json.optJSONObject("connection")
        val connection = if (c == null) {
            defaults
        } else {
            ConnectionSettings(
                type = c.optEnum("type", defaults.type),
                host = c.optString("host", defaults.host),
                port = c.optString("port", defaults.port),
                udp = c.optBoolean("udp", defaults.udp),
                btAddress = c.optString("btAddress", ""),
                btName = c.optString("btName", ""),
            )
        }

        var commands = CommandMap()
        json.optJSONObject("commands")?.let { saved ->
            Action.entries.forEach { action ->
                val text = saved.optString(action.name, "")
                if (text.length == 1) commands = commands.with(action, text[0])
            }
            if (!commands.isValid) commands = CommandMap()
        }

        val labels = json.optJSONArray("buttonLabels")
        val buttonLabels = List(Profile.BUTTON_COUNT) { i ->
            labels?.optString(i, "").orEmpty().take(Profile.MAX_BUTTON_LABEL_LENGTH).trimEnd()
        }

        return Profile(
            id = id,
            name = json.optString("name").trim().take(Profile.MAX_NAME_LENGTH).ifBlank { "Profile" },
            connection = connection,
            sendMode = json.optEnum("sendMode", SendMode.ON_PRESS),
            streamIntervalMs = json.optLong("streamIntervalMs", Profile.DEFAULT_INTERVAL_MS)
                .coerceIn(Profile.MIN_INTERVAL_MS, Profile.MAX_INTERVAL_MS),
            terminator = json.optEnum("terminator", Terminator.NONE),
            commands = commands,
            buttonLabels = buttonLabels,
        )
    }

    private inline fun <reified E : Enum<E>> JSONObject.optEnum(key: String, default: E): E =
        enumValues<E>().firstOrNull { it.name == optString(key) } ?: default
}
