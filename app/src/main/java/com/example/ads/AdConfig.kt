package com.example.ads

/**
 * Centralized production Google AdMob configuration.
 * All ad unit IDs point directly to the live production placements.
 */
object AdConfig {
    const val TEST_MODE = false

    const val APP_ID = "ca-app-pub-9868489587964333~2729107559"
    const val BANNER_AD_UNIT_ID = "ca-app-pub-9868489587964333/3339802448"
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-9868489587964333/6153347243"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-9868489587964333/2026720775"

    val bannerAdUnitId: String
        get() = BANNER_AD_UNIT_ID

    val interstitialAdUnitId: String
        get() = INTERSTITIAL_AD_UNIT_ID

    val rewardedAdUnitId: String
        get() = REWARDED_AD_UNIT_ID

    // Natural break pacing rules
    const val INTERSTITIAL_LEVEL_INTERVAL = 3
    const val INTERSTITIAL_MIN_COOLDOWN_MS = 90_000L
}
