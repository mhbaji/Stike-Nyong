package com.mhbaji.stikenyong.features.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardStateTest {

    private var time = 1_000_000L
    private val state = RewardState(InMemoryRewardStore(), now = { time })
    private val day = RewardState.GALLERY_UNLOCK_MS

    @Test
    fun lockedByDefault() {
        assertFalse(state.isGalleryUnlocked())
        assertEquals(0L, state.galleryRemainingMs())
    }

    @Test
    fun unlockedForExactlyTwentyFourHours() {
        state.grantGallery()
        assertTrue(state.isGalleryUnlocked())
        assertEquals(day, state.galleryRemainingMs())

        time += day - 1
        assertTrue(state.isGalleryUnlocked())

        time += 1
        assertFalse(state.isGalleryUnlocked())
        assertEquals(0L, state.galleryRemainingMs())
    }

    @Test
    fun watchingAgainRestartsTheTwentyFourHours() {
        state.grantGallery()
        time += day / 2
        state.grantGallery()
        assertEquals(day, state.galleryRemainingMs())
    }

    @Test
    fun aClockSetBackBeforeTheRewardCountsAsLocked() {
        state.grantGallery()
        time -= 1
        assertFalse(state.isGalleryUnlocked())
    }

    @Test
    fun keepsTheStateInTheStore() {
        val store = InMemoryRewardStore()
        RewardState(store, now = { time }).grantGallery()
        assertTrue(RewardState(store, now = { time + 1 }).isGalleryUnlocked())
    }
}
