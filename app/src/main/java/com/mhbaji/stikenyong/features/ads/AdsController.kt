package com.mhbaji.stikenyong.features.ads

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The only thing the rest of the app knows about ads. The real implementation (Google Mobile Ads)
 * comes in a later phase; until then, and whenever ads are off, [NoOpAdsController] is used.
 */
interface AdsController {
    /** Begin preparing ads. Only called while [AdGate.canLoadAds] is true. Safe to call repeatedly. */
    fun start()

    /** Stop loading and hide any ad. Called when a connection begins. */
    fun pause()

    /** True when a rewarded ad is loaded and ready to show. */
    val rewardReady: StateFlow<Boolean>

    /**
     * Show a rewarded ad. [onRewarded] runs only after the reward is earned and the ad is closed;
     * [onUnavailable] runs when no ad could be shown. Only call this while no car is connected.
     */
    fun showRewarded(activity: Activity, onRewarded: () -> Unit, onUnavailable: () -> Unit)
}

/** No ads at all: the app behaves exactly as if the feature did not exist. */
class NoOpAdsController : AdsController {
    override fun start() = Unit

    override fun pause() = Unit

    override val rewardReady: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()

    override fun showRewarded(activity: Activity, onRewarded: () -> Unit, onUnavailable: () -> Unit) = onUnavailable()
}
