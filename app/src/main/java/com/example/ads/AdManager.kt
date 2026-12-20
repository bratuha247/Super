package com.example.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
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
private const val MAX_RETRY_ATTEMPTS = 3
private const val BASE_RETRY_DELAY_MS = 15_000L

class AdManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var released = false

    @Volatile
    private var adsAllowed = false

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var loadingInterstitial = false
    private var loadingRewarded = false
    private var showingInterstitial = false
    private var showingRewarded = false
    private var interstitialRetryAttempts = 0
    private var rewardedRetryAttempts = 0
    private var lastInterstitialShownMs = 0L
    private val claimedRewardKeys = mutableSetOf<String>()

    private val interstitialRetryRunnable = Runnable {
        if (!released && adsAllowed && interstitialAd == null && !loadingInterstitial) {
            preloadInterstitial()
        }
    }

    private val rewardedRetryRunnable = Runnable {
        if (!released && adsAllowed && rewardedAd == null && !loadingRewarded) {
            preloadRewarded()
        }
    }

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    private val _sdkReady = MutableStateFlow(sdkInitialized)
    val sdkReady: StateFlow<Boolean> = _sdkReady.asStateFlow()

    private val _isOnline = MutableStateFlow(isNetworkAvailable())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val connectivityManager: ConnectivityManager? =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private var networkCallbackRegistered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
            if (!released && adsAllowed) {
                mainHandler.post {
                    preloadInterstitial()
                    preloadRewarded()
                }
            }
        }

        override fun onLost(network: Network) {
            _isOnline.value = isNetworkAvailable()
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            _isOnline.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }

    init {
        registerNetworkCallback()
    }

    private fun registerNetworkCallback() {
        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "NetworkCallback registration unavailable: ${e.message}")
        }
    }

    companion object {
        private val initLock = Any()

        @Volatile
        private var sdkInitialized = false

        @Volatile
        private var sdkInitializing = false
    }

    fun setAdsAllowed(allowed: Boolean) {
        if (released) return
        adsAllowed = allowed
        if (allowed) {
            initialize()
        } else {
            mainHandler.removeCallbacks(interstitialRetryRunnable)
            mainHandler.removeCallbacks(rewardedRetryRunnable)
            interstitialAd = null
            rewardedAd = null
            _rewardedReady.value = false
        }
    }

    fun canRequestAds(): Boolean = adsAllowed

    /**
     * Guarantees MobileAds.initialize(...) is invoked at most once per app process.
     * Preloads both Interstitial and Rewarded production ads once initialized.
     */
    fun initialize() {
        if (released || !adsAllowed) return
        val shouldInit = synchronized(initLock) {
            when {
                sdkInitialized -> {
                    _sdkReady.value = true
                    preloadInterstitial()
                    preloadRewarded()
                    false
                }
                sdkInitializing -> false
                else -> {
                    sdkInitializing = true
                    true
                }
            }
        }
        if (!shouldInit) return

        try {
            MobileAds.initialize(appContext) { initStatus ->
                synchronized(initLock) {
                    sdkInitializing = false
                    sdkInitialized = true
                }
                _sdkReady.value = true
                Log.d(
                    TAG,
                    "Google Mobile Ads SDK initialized (adapters=${initStatus.adapterStatusMap.keys.size}, testMode=${AdConfig.TEST_MODE})."
                )
                if (!released && adsAllowed) {
                    preloadInterstitial()
                    preloadRewarded()
                }
            }
        } catch (e: Exception) {
            synchronized(initLock) {
                sdkInitializing = false
            }
            Log.e(TAG, "Failed to initialize Mobile Ads SDK", e)
        }
    }

    fun release() {
        released = true
        mainHandler.removeCallbacks(interstitialRetryRunnable)
        mainHandler.removeCallbacks(rewardedRetryRunnable)
        if (networkCallbackRegistered) {
            try {
                connectivityManager?.unregisterNetworkCallback(networkCallback)
            } catch (_: Exception) {
            }
            networkCallbackRegistered = false
        }
        interstitialAd = null
        rewardedAd = null
        _rewardedReady.value = false
    }

    fun isNetworkAvailable(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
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
        if (released || !adsAllowed || loadingInterstitial || interstitialAd != null || !isNetworkAvailable()) return
        mainHandler.removeCallbacks(interstitialRetryRunnable)
        loadingInterstitial = true
        InterstitialAd.load(
            appContext,
            AdConfig.interstitialAdUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    loadingInterstitial = false
                    interstitialRetryAttempts = 0
                    if (released || !adsAllowed) {
                        interstitialAd = null
                        return
                    }
                    interstitialAd = ad
                    Log.d(TAG, "Interstitial ad loaded.")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingInterstitial = false
                    interstitialAd = null
                    Log.w(TAG, "Interstitial load failed (${error.code}): ${error.message}")
                    scheduleInterstitialRetry()
                }
            },
        )
    }

    fun preloadRewarded() {
        if (released || !adsAllowed || loadingRewarded || rewardedAd != null || !isNetworkAvailable()) return
        mainHandler.removeCallbacks(rewardedRetryRunnable)
        loadingRewarded = true
        RewardedAd.load(
            appContext,
            AdConfig.rewardedAdUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loadingRewarded = false
                    rewardedRetryAttempts = 0
                    if (released || !adsAllowed) {
                        rewardedAd = null
                        _rewardedReady.value = false
                        return
                    }
                    rewardedAd = ad
                    _rewardedReady.value = true
                    Log.d(TAG, "Rewarded ad loaded.")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingRewarded = false
                    rewardedAd = null
                    _rewardedReady.value = false
                    Log.w(TAG, "Rewarded load failed (${error.code}): ${error.message}")
                    scheduleRewardedRetry()
                }
            },
        )
    }

    private fun scheduleInterstitialRetry() {
        if (released || !adsAllowed || interstitialRetryAttempts >= MAX_RETRY_ATTEMPTS) return
        val delayMs = BASE_RETRY_DELAY_MS * (1L shl interstitialRetryAttempts)
        interstitialRetryAttempts += 1
        mainHandler.removeCallbacks(interstitialRetryRunnable)
        mainHandler.postDelayed(interstitialRetryRunnable, delayMs)
    }

    private fun scheduleRewardedRetry() {
        if (released || !adsAllowed || rewardedRetryAttempts >= MAX_RETRY_ATTEMPTS) return
        val delayMs = BASE_RETRY_DELAY_MS * (1L shl rewardedRetryAttempts)
        rewardedRetryAttempts += 1
        mainHandler.removeCallbacks(rewardedRetryRunnable)
        mainHandler.postDelayed(rewardedRetryRunnable, delayMs)
    }

    fun maybeShowInterstitial(
        activity: Activity,
        levelsCompletedSinceAd: Int,
        isBossLevel: Boolean,
        onShownOrSkipped: (Boolean) -> Unit,
    ) {
        if (released || !adsAllowed || showingInterstitial || showingRewarded) {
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

        showingInterstitial = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                showingInterstitial = false
                interstitialAd = null
                preloadInterstitial()
                onShownOrSkipped(true)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                showingInterstitial = false
                interstitialAd = null
                Log.w(TAG, "Interstitial show failed (${error.code}): ${error.message}")
                preloadInterstitial()
                onShownOrSkipped(false)
            }
        }
        lastInterstitialShownMs = now
        try {
            ad.show(activity)
        } catch (e: Exception) {
            showingInterstitial = false
            interstitialAd = null
            Log.e(TAG, "Failed to show interstitial ad", e)
            preloadInterstitial()
            onShownOrSkipped(false)
        }
    }

    /**
     * Strictly grants the reward AT MOST ONCE and ONLY inside Google Mobile Ads'
     * OnUserEarnedRewardListener. Prevents duplicate claims using [rewardKey]
     * and blocks re-entrant calls while a full-screen ad is already showing.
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
        if (showingRewarded || showingInterstitial) {
            onUnavailable("A video ad is already open.")
            return
        }
        if (released || !adsAllowed) {
            onUnavailable("Ad consent is required before playing video ads. Check Settings > Privacy.")
            return
        }
        if (!isNetworkAvailable()) {
            onUnavailable("You are offline. Video ads are unavailable right now.")
            return
        }
        val ad = rewardedAd
        if (ad == null) {
            rewardedRetryAttempts = 0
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
                Log.w(TAG, "Rewarded show failed (${error.code}): ${error.message}")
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
            preloadRewarded()
            onUnavailable("Video ad could not be displayed right now.")
        }
    }

    internal fun claimRewardKeyIfAbsent(rewardKey: String): Boolean = synchronized(claimedRewardKeys) {
        claimedRewardKeys.add(rewardKey)
    }

    fun isRewardedReady(): Boolean = !released && adsAllowed && rewardedAd != null && isNetworkAvailable()
}
