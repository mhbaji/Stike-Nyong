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
        put("theme", profile.theme.name)
        put(
            "background",
            JSONObject().apply {
                put("kind", profile.background.kind.name)
                put("color", profile.background.color)
                put("image", profile.background.image)
                put("scale", profile.background.scale.toDouble())
                put("offsetX", profile.background.offsetX.toDouble())
                put("offsetY", profile.background.offsetY.toDouble())
            },
        )
        put(
            "layout",
            JSONObject().apply {
                ControlId.entries.forEach { id ->
                    val w = profile.layout[id]
                    put(
                        id.name,
                        JSONObject().apply {
                            put("x", w.x.toDouble())
                            put("y", w.y.toDouble())
                            put("width", w.width.toDouble())
                            put("height", w.height.toDouble())
                        },
                    )
                }
            },
        )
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

        val backgroundJson = json.optJSONObject("background")
        val background = if (backgroundJson == null) {
            Background()
        } else {
            Background(
                kind = backgroundJson.optEnum("kind", BackgroundKind.NONE),
                color = backgroundJson.optLong("color", Background.DEFAULT_COLOR),
                image = backgroundJson.optString("image", ""),
                scale = backgroundJson.optDouble("scale", 1.0).toFloat()
                    .coerceIn(Background.MIN_SCALE, Background.MAX_SCALE),
                offsetX = backgroundJson.optDouble("offsetX", 0.0).toFloat()
                    .coerceIn(-Background.MAX_OFFSET, Background.MAX_OFFSET),
                offsetY = backgroundJson.optDouble("offsetY", 0.0).toFloat()
                    .coerceIn(-Background.MAX_OFFSET, Background.MAX_OFFSET),
            )
        }

        val layoutJson = json.optJSONObject("layout")
        val layout = ControlLayout(
            ControlId.entries.associateWith { controlId ->
                val saved = layoutJson?.optJSONObject(controlId.name)
                val fallback = ControlLayout.DEFAULT_ITEMS.getValue(controlId)
                if (saved == null) {
                    fallback
                } else {
                    WidgetLayout(
                        x = saved.optDouble("x", Double.NaN).toFloat(),
                        y = saved.optDouble("y", Double.NaN).toFloat(),
                        width = saved.optDouble("width", Double.NaN).toFloat(),
                        height = saved.optDouble("height", Double.NaN).toFloat(),
                    ).takeIf { it.isFinite }?.clamped() ?: fallback
                }
            },
        )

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
            theme = json.optEnum("theme", ThemeMode.DARK),
            background = background,
            layout = layout,
        )
    }

    private inline fun <reified E : Enum<E>> JSONObject.optEnum(key: String, default: E): E =
        enumValues<E>().firstOrNull { it.name == optString(key) } ?: default
}
