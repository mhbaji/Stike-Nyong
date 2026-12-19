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
    fun intervalAndUnknownValuesAreCleanedUp() {
        val json = ProfileJson.toJson(custom)
        json.put("streamIntervalMs", 5)
        json.put("sendMode", "SOMETHING_NEW")
        val profile = ProfileJson.fromJson(json)!!
        assertEquals(Profile.MIN_INTERVAL_MS, profile.streamIntervalMs)
        assertEquals(SendMode.ON_PRESS, profile.sendMode)
    }
}
