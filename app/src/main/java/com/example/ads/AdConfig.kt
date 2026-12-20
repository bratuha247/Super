package com.example.ads

import com.example.BuildConfig

/**
 * Variant-aware Google AdMob configuration.
 * - DEBUG builds receive official Google test IDs from BuildConfig.
 * - RELEASE builds receive the live production AdMob IDs from BuildConfig.
 */
object AdConfig {
    val TEST_MODE: Boolean
        get() = BuildConfig.ADMOB_TEST_MODE

    val APP_ID: String
        get() = BuildConfig.ADMOB_APP_ID

    val bannerAdUnitId: String
        get() = BuildConfig.ADMOB_BANNER_ID

    val interstitialAdUnitId: String
        get() = BuildConfig.ADMOB_INTERSTITIAL_ID

    val rewardedAdUnitId: String
        get() = BuildConfig.ADMOB_REWARDED_ID

    // Natural break pacing rules
    const val INTERSTITIAL_LEVEL_INTERVAL = 3
    const val INTERSTITIAL_MIN_COOLDOWN_MS = 90_000L
}
