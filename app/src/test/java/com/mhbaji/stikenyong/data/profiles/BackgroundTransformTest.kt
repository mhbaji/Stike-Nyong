package com.mhbaji.stikenyong.data.profiles

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class BackgroundTransformTest {

    @Test
    fun zoomMultipliesAndPanAdds() {
        val moved = Background().adjusted(zoom = 2f, panX = 0.1f, panY = -0.2f)
        assertEquals(2f, moved.scale, 0.0001f)
        assertEquals(0.1f, moved.offsetX, 0.0001f)
        assertEquals(-0.2f, moved.offsetY, 0.0001f)
    }

    @Test
    fun zoomAndPanStayWithinLimits() {
        val big = Background().adjusted(zoom = 100f, panX = 50f, panY = -50f)
        assertEquals(Background.MAX_SCALE, big.scale, 0.0001f)
        assertEquals(Background.MAX_OFFSET, big.offsetX, 0.0001f)
        assertEquals(-Background.MAX_OFFSET, big.offsetY, 0.0001f)
        val small = Background().adjusted(zoom = 0.001f, panX = 0f, panY = 0f)
        assertEquals(Background.MIN_SCALE, small.scale, 0.0001f)
    }

    @Test
    fun resetKeepsThePictureButClearsTheMove() {
        val reset = Background(kind = BackgroundKind.IMAGE, image = "a.jpg")
            .adjusted(2f, 0.5f, 0.5f)
            .withPictureReset()
        assertEquals("a.jpg", reset.image)
        assertEquals(1f, reset.scale, 0f)
        assertEquals(0f, reset.offsetX, 0f)
    }

    @Test
    fun savedWithTheProfileAndOldFilesStillLoad() {
        val profile = Profile(
            id = "p1",
            name = "Car",
            background = Background(kind = BackgroundKind.IMAGE, image = "a.jpg", scale = 1.5f, offsetX = 0.25f, offsetY = -0.5f),
        )
        assertEquals(profile, ProfileJson.fromJson(JSONObject(ProfileJson.toJson(profile).toString())))

        val old = ProfileJson.fromJson(JSONObject("""{"id":"x","background":{"kind":"IMAGE","image":"b.jpg"}}"""))!!
        assertEquals(1f, old.background.scale, 0f)
        assertEquals(0f, old.background.offsetX, 0f)
    }
}
