package com.mhbaji.stikenyong.data.profiles

import org.junit.Assert.assertEquals
import org.junit.Test

class BackgroundStorageTest {

    @Test
    fun smallPicturesAreNotShrunk() {
        assertEquals(1, BackgroundStorage.sampleSize(1280, 720, 1920))
        assertEquals(1, BackgroundStorage.sampleSize(1920, 1080, 1920))
    }

    @Test
    fun bigPicturesShrinkByPowersOfTwoButStayAtLeastTheTargetSize() {
        assertEquals(1, BackgroundStorage.sampleSize(3000, 2000, 1920))
        assertEquals(2, BackgroundStorage.sampleSize(4000, 3000, 1920))
        assertEquals(4, BackgroundStorage.sampleSize(8000, 6000, 1920))
    }

    @Test
    fun theLongestSideDecides() {
        assertEquals(2, BackgroundStorage.sampleSize(3000, 4000, 1920))
    }
}
