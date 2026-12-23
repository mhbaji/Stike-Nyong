package com.mhbaji.stikenyong.features.ads

import com.mhbaji.stikenyong.BuildConfig

/** Ad unit IDs. Debug builds get Google's test IDs; release builds read yours from local.properties. */
object AdUnits {
    const val SETTINGS_BANNER: String = BuildConfig.AD_BANNER_SETTINGS
    const val SESSION_CARD: String = BuildConfig.AD_BANNER_CARD
    const val GALLERY_REWARD: String = BuildConfig.AD_REWARD_GALLERY
}
