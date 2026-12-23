package com.mhbaji.stikenyong.features.ads

import com.mhbaji.stikenyong.core.transport.ConnectionStatus.CONNECTED
import com.mhbaji.stikenyong.core.transport.ConnectionStatus.CONNECTING
import com.mhbaji.stikenyong.core.transport.ConnectionStatus.DISCONNECTED
import com.mhbaji.stikenyong.core.transport.ConnectionStatus.FAILED
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdGateTest {

    private var time = 0L
    private val gate = AdGate(now = { time })
    private val ok = AdContext(editing = false, consentReady = true)

    /** Connect at the current time, stay [lengthMs], then the user disconnects. */
    private fun session(lengthMs: Long) {
        gate.onStatus(CONNECTING)
        gate.onStatus(CONNECTED)
        time += lengthMs
        gate.onUserDisconnect()
        gate.onStatus(DISCONNECTED)
    }

    @Test
    fun bannerWaitsForQuietTimeAfterAppStart() {
        time = 59_999
        assertFalse(gate.canShowBanner(ok))
        time = 60_000
        assertTrue(gate.canShowBanner(ok))
    }

    @Test
    fun nothingWhileConnectingOrConnected() {
        time = 120_000
        gate.onStatus(CONNECTING)
        assertFalse(gate.canLoadAds(ok))
        assertFalse(gate.canShowBanner(ok))
        gate.onStatus(CONNECTED)
        assertFalse(gate.canLoadAds(ok))
        assertFalse(gate.canShowBanner(ok))
        assertFalse(gate.canShowCard(ok))
    }

    @Test
    fun bannerWaitsAfterTheLinkEnds() {
        time = 100_000
        gate.onStatus(CONNECTING)
        gate.onStatus(CONNECTED)
        time += 5_000
        gate.onStatus(FAILED)
        assertTrue(gate.canLoadAds(ok))
        assertFalse(gate.canShowBanner(ok))
        time += 14_999
        assertFalse(gate.canShowBanner(ok))
        time += 1
        assertTrue(gate.canShowBanner(ok))
    }

    @Test
    fun noBannerWhileEditingOrBeforeConsent() {
        time = 120_000
        assertFalse(gate.canShowBanner(ok.copy(editing = true)))
        assertFalse(gate.canShowBanner(ok.copy(consentReady = false)))
        assertFalse(gate.canLoadAds(ok.copy(consentReady = false)))
        assertTrue(gate.canShowBanner(ok))
    }

    @Test
    fun cardFollowsAUserDisconnectAfterALongEnoughSession() {
        time = 1_000
        session(lengthMs = 99_000)
        assertTrue(gate.canShowCard(ok))
    }

    @Test
    fun noCardWhenTheLinkFailsOrIsLost() {
        time = 1_000
        gate.onStatus(CONNECTING)
        gate.onStatus(CONNECTED)
        time += 99_000
        gate.onStatus(FAILED)
        assertFalse(gate.canShowCard(ok))
    }

    @Test
    fun noCardAfterAShortSession() {
        time = 70_000
        session(lengthMs = 10_000)
        assertFalse(gate.canShowCard(ok))
    }

    @Test
    fun noCardBeforeTheAppQuietTimeEnds() {
        time = 1_000
        session(lengthMs = 40_000) // ends at 41 s, app opened at 0 s
        assertFalse(gate.canShowCard(ok))
    }

    @Test
    fun noCardWhileEditingWithoutConsentOrWithoutRoom() {
        time = 1_000
        session(lengthMs = 99_000)
        assertFalse(gate.canShowCard(ok.copy(editing = true)))
        assertFalse(gate.canShowCard(ok.copy(consentReady = false)))
        assertFalse(gate.canShowCard(ok.copy(roomForCard = false)))
        assertTrue(gate.canShowCard(ok))
    }

    @Test
    fun theCardShowsOncePerDisconnect() {
        time = 1_000
        session(lengthMs = 99_000)
        gate.onCardShown()
        assertFalse(gate.canShowCard(ok))
    }

    @Test
    fun connectingAgainCancelsAPendingCard() {
        time = 1_000
        session(lengthMs = 99_000)
        gate.onStatus(CONNECTING)
        gate.onStatus(FAILED)
        assertFalse(gate.canShowCard(ok))
    }

    @Test
    fun cardsAreSpacedOutAndLimitedPerAppSession() {
        time = 1_000
        session(lengthMs = 99_000)
        gate.onCardShown() // at 100 s

        time = 110_000
        session(lengthMs = 90_000) // ends at 200 s, only 100 s after the last card
        assertFalse(gate.canShowCard(ok))

        time = 500_000
        session(lengthMs = 100_000) // ends at 600 s, 500 s after the last card
        assertTrue(gate.canShowCard(ok))
        gate.onCardShown()

        time = 1_000_000
        session(lengthMs = 100_000) // long gap, but the limit of two is used up
        assertFalse(gate.canShowCard(ok))
    }
}
