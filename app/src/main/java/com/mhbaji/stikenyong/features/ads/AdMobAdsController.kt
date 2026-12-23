package com.mhbaji.stikenyong.features.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Google Mobile Ads. Every request is tagged as child-directed and limited to a general-audience rating,
 * because toy cars are used by children. All calls come from the main thread.
 *
 * A rewarded ad is loaded in advance, but only while no car is connected ([start] / [pause]).
 */
class AdMobAdsController(context: Context) : AdsController {

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    private var started = false
    private var initialized = false
    private var active = false
    private var loading = false
    private var rewardedAd: RewardedAd? = null

    private val _rewardReady = MutableStateFlow(false)
    override val rewardReady: StateFlow<Boolean> = _rewardReady.asStateFlow()

    override fun start() {
        active = true
        if (!started) {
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
            Thread {
                MobileAds.initialize(appContext) {
                    main.post {
                        initialized = true
                        loadReward()
                    }
                }
            }.start()
        } else {
            loadReward()
        }
    }

    /** No new loads while a car is connected. An ad that is already loaded just waits. */
    override fun pause() {
        active = false
    }

    private fun loadReward() {
        if (!active || !initialized || loading || rewardedAd != null) return
        loading = true
        RewardedAd.load(
            appContext,
            AdUnits.GALLERY_REWARD,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loading = false
                    rewardedAd = ad
                    _rewardReady.value = true
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    loading = false
                    rewardedAd = null
                    _rewardReady.value = false
                }
            },
        )
    }

    override fun showRewarded(activity: Activity, onRewarded: () -> Unit, onUnavailable: () -> Unit) {
        val ad = rewardedAd
        if (ad == null || !active) {
            loadReward() // try again for next time
            onUnavailable()
            return
        }
        rewardedAd = null
        _rewardReady.value = false

        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                if (earned) onRewarded()
                loadReward()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                onUnavailable()
                loadReward()
            }
        }
        ad.show(activity, OnUserEarnedRewardListener { earned = true })
    }
}
