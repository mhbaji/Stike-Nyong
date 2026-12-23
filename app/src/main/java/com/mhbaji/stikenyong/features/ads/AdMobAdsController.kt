package com.mhbaji.stikenyong.features.ads

import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Google Mobile Ads. Every request is tagged as child-directed and limited to a general-audience rating,
 * because toy cars are used by children. Rewarded ads arrive in a later phase.
 */
class AdMobAdsController(context: Context) : AdsController {

    private val appContext = context.applicationContext
    private var started = false

    override fun start() {
        if (started) return
        started = true
        // Flags must be set before the SDK starts.
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build(),
        )
        // Starting the SDK does disk and network work, so keep it off the main thread.
        Thread { MobileAds.initialize(appContext) { } }.start()
    }

    override fun pause() = Unit

    override val rewardReady: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()

    override fun showRewarded(onRewarded: () -> Unit, onUnavailable: () -> Unit) = onUnavailable()
}
