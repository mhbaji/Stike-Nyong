package com.mhbaji.stikenyong.features.ads

/** Where reward times are kept between launches. Not tied to any profile. */
interface RewardStore {
    var galleryGrantedAtMs: Long
    var galleryExpiresAtMs: Long
}

/** Remembers in memory only; used by tests. */
class InMemoryRewardStore : RewardStore {
    override var galleryGrantedAtMs: Long = 0
    override var galleryExpiresAtMs: Long = 0
}

/**
 * Whether picking a gallery picture as the background is unlocked. Watching one rewarded ad unlocks it
 * for [GALLERY_UNLOCK_MS]. A clock set back before the moment of the reward counts as locked.
 */
class RewardState(
    private val store: RewardStore,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun isGalleryUnlocked(): Boolean {
        val time = now()
        return time >= store.galleryGrantedAtMs && time < store.galleryExpiresAtMs
    }

    fun galleryRemainingMs(): Long =
        if (isGalleryUnlocked()) store.galleryExpiresAtMs - now() else 0

    /** Call only after the SDK reports that the reward was earned. Watching again restarts the 24 hours. */
    fun grantGallery() {
        val time = now()
        store.galleryGrantedAtMs = time
        store.galleryExpiresAtMs = time + GALLERY_UNLOCK_MS
    }

    companion object {
        const val GALLERY_UNLOCK_MS = 24L * 60 * 60 * 1000
    }
}
