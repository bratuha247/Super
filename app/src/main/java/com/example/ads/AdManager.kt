package com.example.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

private const val TAG = "AdManager"

class AdManager(private val context: Context) {
    private var initialized = false
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var loadingInterstitial = false
    private var loadingRewarded = false
    private var lastInterstitialShownMs = 0L

    fun initialize() {
        if (initialized) return
        try {
            MobileAds.initialize(context.applicationContext) {
                initialized = true
                preloadInterstitial()
                preloadRewarded()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Mobile Ads SDK", e)
        }
    }

    fun isNetworkAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun preloadInterstitial() {
        if (loadingInterstitial || interstitialAd != null || !isNetworkAvailable()) return
        loadingInterstitial = true
        InterstitialAd.load(
            context.applicationContext,
            AdConfig.interstitialAdUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    loadingInterstitial = false
                    interstitialAd = ad
                    Log.d(TAG, "Test interstitial loaded.")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingInterstitial = false
                    interstitialAd = null
                    Log.w(TAG, "Interstitial load failed: ${error.message}")
                }
            },
        )
    }

    fun preloadRewarded() {
        if (loadingRewarded || rewardedAd != null || !isNetworkAvailable()) return
        loadingRewarded = true
        RewardedAd.load(
            context.applicationContext,
            AdConfig.rewardedAdUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loadingRewarded = false
                    rewardedAd = ad
                    Log.d(TAG, "Test rewarded ad loaded.")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingRewarded = false
                    rewardedAd = null
                    Log.w(TAG, "Rewarded load failed: ${error.message}")
                }
            },
        )
    }

    fun maybeShowInterstitial(
        activity: Activity,
        levelsCompletedSinceAd: Int,
        isBossLevel: Boolean,
        onShownOrSkipped: (Boolean) -> Unit,
    ) {
        val now = System.currentTimeMillis()
        val cooldownMet = (now - lastInterstitialShownMs) >= AdConfig.INTERSTITIAL_MIN_COOLDOWN_MS
        val intervalMet = levelsCompletedSinceAd >= AdConfig.INTERSTITIAL_LEVEL_INTERVAL
        val ad = interstitialAd
        if (isBossLevel || !intervalMet || !cooldownMet || ad == null) {
            preloadInterstitial()
            onShownOrSkipped(false)
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                preloadInterstitial()
                onShownOrSkipped(true)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                preloadInterstitial()
                onShownOrSkipped(false)
            }
        }
        lastInterstitialShownMs = now
        ad.show(activity)
    }

    /**
     * Strictly grants the reward ONLY inside Google Mobile Ads' OnUserEarnedRewardListener.
     * Never grants a reward on load failure or dismissal without earning.
     */
    fun showRewarded(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit,
        onClosedWithoutReward: () -> Unit = {},
    ) {
        if (!isNetworkAvailable()) {
            onUnavailable("You are offline. Video ads are unavailable right now.")
            return
        }
        val ad = rewardedAd
        if (ad == null) {
            preloadRewarded()
            onUnavailable("Video ad is still loading. Please try again shortly.")
            return
        }

        var rewardGranted = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                preloadRewarded()
                if (!rewardGranted) {
                    onClosedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                preloadRewarded()
                onUnavailable("Video ad could not be displayed right now.")
            }
        }
        ad.show(activity) { _ ->
            rewardGranted = true
            onRewardEarned()
        }
    }

    fun isRewardedReady(): Boolean = rewardedAd != null && isNetworkAvailable()
}
