package com.mhbaji.stikenyong.data.profiles

import com.mhbaji.stikenyong.core.protocol.Action
import com.mhbaji.stikenyong.core.protocol.CommandMap
import com.mhbaji.stikenyong.core.protocol.SendMode
import com.mhbaji.stikenyong.core.protocol.Terminator
import com.mhbaji.stikenyong.data.settings.ConnectionSettings
import com.mhbaji.stikenyong.data.settings.ConnectionType
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileJsonTest {

    private val custom = Profile(
        id = "abc-123",
        name = "Budi",
        connection = ConnectionSettings(
            type = ConnectionType.BLUETOOTH,
            host = "10.0.0.2",
            port = "9000",
            udp = true,
            btAddress = "98:D3:31:FB:12:AB",
            btName = "HC-05",
        ),
        sendMode = SendMode.STREAM,
        streamIntervalMs = 100,
        terminator = Terminator.CRLF,
        commands = CommandMap().with(Action.BRAKE, 'X').with(Action.BUTTON_1, 'h'),
        buttonLabels = listOf("Horn", "", "Lights"),
        theme = ThemeMode.LIGHT,
        background = Background(BackgroundKind.IMAGE, 0xFFFFF3D6L, "photo.jpg"),
        layout = ControlLayout().moved(ControlId.STEERING, 0.1f, -0.1f).resized(ControlId.THROTTLE, -0.02f, -0.3f),
    )

    @Test
    fun writingThenReadingGivesTheSameProfile() {
        val text = ProfileJson.toJson(custom).toString()
        assertEquals(custom, ProfileJson.fromJson(JSONObject(text)))
    }

    @Test
    fun missingFieldsFallBackToDefaults() {
        val profile = ProfileJson.fromJson(JSONObject("""{"id":"x1"}"""))!!
        assertEquals(Profile(id = "x1", name = "Profile"), profile)
    }

    @Test
    fun noIdMeansNoProfile() {
        assertNull(ProfileJson.fromJson(JSONObject("""{"name":"Nobody"}""")))
    }

    @Test
    fun conflictingCharactersFallBackToTheDefaultMap() {
        val json = ProfileJson.toJson(custom)
        json.getJSONObject("commands").put("BRAKE", "F") // same as GAS
        assertEquals(CommandMap(), ProfileJson.fromJson(json)!!.commands)
    }

    @Test
    fun brokenLayoutEntriesFallBackToTheirDefaults() {
        val json = ProfileJson.toJson(custom)
        val layout = json.getJSONObject("layout")
        layout.put("STEERING", JSONObject("""{"x":"oops"}"""))
        layout.put("BUTTON_1", JSONObject("""{"x":5,"y":5,"width":0.2,"height":0.2}"""))
        layout.remove("BUTTON_2")

        val parsed = ProfileJson.fromJson(json)!!.layout

        assertEquals(ControlLayout.DEFAULT_ITEMS.getValue(ControlId.STEERING), parsed[ControlId.STEERING])
        assertEquals(ControlLayout.DEFAULT_ITEMS.getValue(ControlId.BUTTON_2), parsed[ControlId.BUTTON_2])
        val button = parsed[ControlId.BUTTON_1]
        assertEquals(0.8f, button.x, 0.0001f)
        assertEquals(0.8f, button.y, 0.0001f)
        assertEquals(0.2f, button.width, 0.0001f)
        assertEquals(0.2f, button.height, 0.0001f)
    }

    @Test
    fun intervalAndUnknownValuesAreCleanedUp() {
        val json = ProfileJson.toJson(custom)
        json.put("streamIntervalMs", 5)
        json.put("sendMode", "SOMETHING_NEW")
        json.put("theme", "NEON")
        val profile = ProfileJson.fromJson(json)!!
        assertEquals(Profile.MIN_INTERVAL_MS, profile.streamIntervalMs)
        assertEquals(SendMode.ON_PRESS, profile.sendMode)
        assertEquals(ThemeMode.DARK, profile.theme)
    }
}
