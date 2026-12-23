package com.mhbaji.stikenyong.features.ads

import com.mhbaji.stikenyong.core.transport.ConnectionStatus

/** Numbers that decide when an ad may appear. Kept in one place so they are easy to tune and to test. */
data class AdGateConfig(
    /** Quiet time after the app is opened. */
    val quietAfterAppStartMs: Long = 60_000,
    /** Quiet time after the link ends (banner only). */
    val quietAfterLinkLostMs: Long = 15_000,
    /** The card only follows a session that lasted at least this long. */
    val minSessionForCardMs: Long = 30_000,
    /** Gap between two cards. */
    val minGapBetweenCardsMs: Long = 5 * 60_000,
    /** Cards per app session (from opening the app until it is closed). */
    val maxCardsPerAppSession: Int = 2,
)

/** What the screen looks like right now, as far as ads care. */
data class AdContext(
    /** True while the profile is being edited (Edit mode or layout mode). */
    val editing: Boolean,
    /** True once consent is settled, or when none is required. */
    val consentReady: Boolean,
    /** True when the screen is tall enough to show the card without squeezing it. */
    val roomForCard: Boolean = true,
)

/**
 * The only place that decides whether an ad may be loaded or shown.
 * Plain Kotlin with an injected clock, so every rule can be unit tested.
 *
 * Feed it the connection status ([onStatus]) and the moment the user taps Disconnect ([onUserDisconnect]).
 * Never allows anything while the car is connected or connecting.
 */
class AdGate(
    private val config: AdGateConfig = AdGateConfig(),
    private val now: () -> Long,
) {
    private val startedAt = now()

    private var status = ConnectionStatus.DISCONNECTED
    private var connectedAt: Long? = null
    private var linkEndedAt: Long? = null
    private var lastSessionMs = 0L
    private var userEnding = false
    private var cardPending = false
    private var lastCardAt: Long? = null
    private var cardsShown = 0

    fun onStatus(new: ConnectionStatus) {
        if (new == status) return
        val time = now()
        when (new) {
            ConnectionStatus.CONNECTING -> {
                cardPending = false
                userEnding = false
            }

            ConnectionStatus.CONNECTED -> connectedAt = time

            ConnectionStatus.DISCONNECTED, ConnectionStatus.FAILED -> {
                if (status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING) {
                    linkEndedAt = time
                }
                connectedAt?.let { lastSessionMs = time - it }
                connectedAt = null
                // Only a session the user ended by tapping Disconnect, and that lasted a while, earns a card.
                cardPending = new == ConnectionStatus.DISCONNECTED &&
                    userEnding &&
                    lastSessionMs >= config.minSessionForCardMs
                userEnding = false
            }
        }
        status = new
    }

    /** The user tapped Disconnect (call before or together with the disconnect itself). */
    fun onUserDisconnect() {
        if (status == ConnectionStatus.CONNECTED) userEnding = true
    }

    /** Ads may be fetched in the background only while no link is open. */
    fun canLoadAds(context: AdContext): Boolean = idle() && context.consentReady

    fun canShowBanner(context: AdContext): Boolean =
        canLoadAds(context) &&
            !context.editing &&
            quietSinceStart() &&
            (linkEndedAt?.let { now() - it >= config.quietAfterLinkLostMs } ?: true)

    fun canShowCard(context: AdContext): Boolean =
        status == ConnectionStatus.DISCONNECTED &&
            cardPending &&
            context.consentReady &&
            context.roomForCard &&
            !context.editing &&
            quietSinceStart() &&
            cardsShown < config.maxCardsPerAppSession &&
            (lastCardAt?.let { now() - it >= config.minGapBetweenCardsMs } ?: true)

    /** Call when the card is actually on screen. */
    fun onCardShown() {
        cardsShown++
        lastCardAt = now()
        cardPending = false
    }

    private fun idle() = status == ConnectionStatus.DISCONNECTED || status == ConnectionStatus.FAILED

    private fun quietSinceStart() = now() - startedAt >= config.quietAfterAppStartMs
}
