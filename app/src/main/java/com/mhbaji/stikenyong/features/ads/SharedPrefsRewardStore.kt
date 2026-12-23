package com.mhbaji.stikenyong.features.ads

import android.content.Context

/** Keeps reward times in the app's private preferences. */
class SharedPrefsRewardStore(context: Context) : RewardStore {

    private val prefs = context.applicationContext.getSharedPreferences("rewards", Context.MODE_PRIVATE)

    override var galleryGrantedAtMs: Long
        get() = prefs.getLong(KEY_GRANTED, 0)
        set(value) = prefs.edit().putLong(KEY_GRANTED, value).apply()

    override var galleryExpiresAtMs: Long
        get() = prefs.getLong(KEY_EXPIRES, 0)
        set(value) = prefs.edit().putLong(KEY_EXPIRES, value).apply()

    private companion object {
        const val KEY_GRANTED = "gallery_granted_at"
        const val KEY_EXPIRES = "gallery_expires_at"
    }
}
