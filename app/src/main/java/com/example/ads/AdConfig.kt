package com.example.ads

/**
 * Centralized Google AdMob configuration.
 * Keep TEST_MODE = true during development and testing.
 * Replace the live IDs below only when publishing to production.
 */
object AdConfig {
    const val TEST_MODE = true

    // Official Google Android Test AdMob IDs
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    // Replace with production IDs and set TEST_MODE = false when releasing
    private const val PROD_BANNER_ID = TEST_BANNER_ID
    private const val PROD_INTERSTITIAL_ID = TEST_INTERSTITIAL_ID
    private const val PROD_REWARDED_ID = TEST_REWARDED_ID

    val bannerAdUnitId: String
        get() = if (TEST_MODE) TEST_BANNER_ID else PROD_BANNER_ID

    val interstitialAdUnitId: String
        get() = if (TEST_MODE) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID

    val rewardedAdUnitId: String
        get() = if (TEST_MODE) TEST_REWARDED_ID else PROD_REWARDED_ID

    // Natural break pacing rules
    const val INTERSTITIAL_LEVEL_INTERVAL = 3
    const val INTERSTITIAL_MIN_COOLDOWN_MS = 90_000L
}
