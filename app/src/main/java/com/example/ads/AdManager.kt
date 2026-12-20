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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "AdManager"

class AdManager(private val context: Context) {
    private var initialized = false
    private var initializing = false
    private var adsAllowed = false
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var loadingInterstitial = false
    private var loadingRewarded = false
    private var showingRewarded = false
    private var lastInterstitialShownMs = 0L
    private val claimedRewardKeys = mutableSetOf<String>()

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    fun setAdsAllowed(allowed: Boolean) {
        adsAllowed = allowed
        if (allowed) {
            initialize()
        } else {
            interstitialAd = null
            rewardedAd = null
            _rewardedReady.value = false
        }
    }

    fun canRequestAds(): Boolean = adsAllowed

    fun initialize() {
        if (!adsAllowed || initialized || initializing) return
        initializing = true
        try {
            MobileAds.initialize(context.applicationContext) {
                initializing = false
                initialized = true
                Log.d(TAG, "Google Mobile Ads SDK initialized (TEST_MODE=${AdConfig.TEST_MODE}).")
                preloadInterstitial()
                preloadRewarded()
            }
        } catch (e: Exception) {
            initializing = false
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

    fun hasClaimedReward(rewardKey: String): Boolean = synchronized(claimedRewardKeys) {
        claimedRewardKeys.contains(rewardKey)
    }

    fun resetRewardClaim(rewardKey: String) {
        synchronized(claimedRewardKeys) {
            claimedRewardKeys.remove(rewardKey)
        }
    }

    fun preloadInterstitial() {
        if (!adsAllowed || loadingInterstitial || interstitialAd != null || !isNetworkAvailable()) return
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
                    Log.w(TAG, "Interstitial load failed (${error.code}): ${error.message}")
                }
            },
        )
    }

    fun preloadRewarded() {
        if (!adsAllowed || loadingRewarded || rewardedAd != null || !isNetworkAvailable()) return
        loadingRewarded = true
        RewardedAd.load(
            context.applicationContext,
            AdConfig.rewardedAdUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loadingRewarded = false
                    rewardedAd = ad
                    _rewardedReady.value = true
                    Log.d(TAG, "Test rewarded ad loaded.")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingRewarded = false
                    rewardedAd = null
                    _rewardedReady.value = false
                    Log.w(TAG, "Rewarded load failed (${error.code}): ${error.message}")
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
        if (!adsAllowed) {
            onShownOrSkipped(false)
            return
        }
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
     * Strictly grants the reward AT MOST ONCE and ONLY inside Google Mobile Ads'
     * OnUserEarnedRewardListener. Prevents duplicate claims using [rewardKey]
     * and blocks re-entrant calls while a rewarded ad is already showing.
     */
    fun showRewarded(
        activity: Activity,
        rewardKey: String? = null,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit,
        onClosedWithoutReward: () -> Unit = {},
    ) {
        if (rewardKey != null && hasClaimedReward(rewardKey)) {
            onUnavailable("This reward has already been claimed.")
            return
        }
        if (showingRewarded) {
            onUnavailable("A video ad is already open.")
            return
        }
        if (!adsAllowed) {
            onUnavailable("Ad consent is required before playing video ads. Check Settings > Privacy.")
            return
        }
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

        showingRewarded = true
        var rewardGranted = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                showingRewarded = false
                rewardedAd = null
                _rewardedReady.value = false
                preloadRewarded()
                if (!rewardGranted) {
                    onClosedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                showingRewarded = false
                rewardedAd = null
                _rewardedReady.value = false
                preloadRewarded()
                onUnavailable("Video ad could not be displayed right now.")
            }
        }
        try {
            ad.show(activity) { rewardItem ->
                if (!rewardGranted) {
                    if (rewardKey != null && !claimRewardKeyIfAbsent(rewardKey)) {
                        Log.w(TAG, "Duplicate reward blocked for key=$rewardKey")
                        return@show
                    }
                    rewardGranted = true
                    Log.d(TAG, "Reward earned: ${rewardItem.amount} ${rewardItem.type} (key=$rewardKey)")
                    onRewardEarned()
                }
            }
        } catch (e: Exception) {
            showingRewarded = false
            rewardedAd = null
            _rewardedReady.value = false
            Log.e(TAG, "Failed to show rewarded ad", e)
            onUnavailable("Video ad could not be displayed right now.")
        }
    }

    internal fun claimRewardKeyIfAbsent(rewardKey: String): Boolean = synchronized(claimedRewardKeys) {
        claimedRewardKeys.add(rewardKey)
    }

    fun isRewardedReady(): Boolean = adsAllowed && rewardedAd != null && isNetworkAvailable()
}
