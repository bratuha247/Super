package com.example.ui

import android.graphics.Paint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ads.AdConfig
import com.example.data.HeroSkin
import com.example.rendering.HeroRenderer
import com.example.ui.theme.KingdomNight
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.TreasureGold
import com.example.ui.theme.TreasureGoldDark
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.delay

@Composable
fun CartoonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    topColor: Color = MaterialTheme.colorScheme.primary,
    bottomColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = SoftWhite,
    testTag: String = "cartoon_button",
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btn_scale",
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            .shadow(if (pressed) 2.dp else 8.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = SoftWhite.copy(alpha = 0.35f)),
                onClick = onClick,
            )
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(2.dp, if (enabled) SoftWhite.copy(alpha = 0.4f) else Color.Gray.copy(alpha = 0.4f)),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        if (enabled) listOf(topColor, bottomColor)
                        else listOf(Color(0xFF5A6578), Color(0xFF3F4858))
                    )
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun CoinBalancePill(
    coins: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(24.dp),
        color = KingdomNight.copy(alpha = 0.86f),
        border = BorderStroke(2.dp, TreasureGold),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = "Coins",
                tint = TreasureGold,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "%,d".format(coins),
                style = MaterialTheme.typography.titleMedium,
                color = TreasureGold,
            )
        }
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    coins: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = KingdomNight.copy(alpha = 0.85f),
            border = BorderStroke(2.dp, SoftWhite.copy(alpha = 0.45f)),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = SoftWhite,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = SoftWhite,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
            Spacer(Modifier.width(10.dp))
        }
        CoinBalancePill(coins = coins)
    }
}

@Composable
fun StarRow(
    stars: Int,
    maxStars: Int = 3,
    starSizeDp: Int = 20,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..maxStars) {
            val filled = i <= stars
            Icon(
                imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = if (filled) "Star earned" else "Star locked",
                tint = if (filled) TreasureGold else SoftWhite.copy(alpha = 0.45f),
                modifier = Modifier.size(starSizeDp.dp),
            )
        }
    }
}

@Composable
fun HeroPreviewCanvas(
    skin: HeroSkin,
    modifier: Modifier = Modifier,
) {
    val renderer = remember { HeroRenderer() }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(skin.id) {
        while (true) {
            delay(16L)
            animTime += 0.016f
        }
    }

    Canvas(modifier = modifier) {
        renderer.drawPreview(drawContext.canvas.nativeCanvas, size.width, size.height, skin, animTime)
    }
}

/**
 * Tracks whether Google UMP consent allows requesting AdMob ads in the current session.
 */
val LocalAdsAllowed = compositionLocalOf { false }

/**
 * Tracks whether MobileAds.initialize() has completed so AdView.loadAd() never races SDK init.
 */
val LocalAdsReady = compositionLocalOf { false }

private const val BANNER_TAG = "AdMobBannerBar"
private const val BANNER_MAX_RETRIES = 3
private const val BANNER_BASE_RETRY_DELAY_MS = 15_000L

private fun adErrorCodeName(code: Int): String = when (code) {
    AdRequest.ERROR_CODE_INTERNAL_ERROR -> "ERROR_CODE_INTERNAL_ERROR"
    AdRequest.ERROR_CODE_INVALID_REQUEST -> "ERROR_CODE_INVALID_REQUEST"
    AdRequest.ERROR_CODE_NETWORK_ERROR -> "ERROR_CODE_NETWORK_ERROR"
    AdRequest.ERROR_CODE_NO_FILL -> "ERROR_CODE_NO_FILL"
    else -> "ERROR_CODE_$code"
}

/**
 * Google AdMob Banner using the variant's Banner Ad Unit ID.
 * Waits for network availability, UMP consent, and MobileAds.initialize() completion;
 * defers initial loadAd() until attached to the window; logs all AdListener callbacks
 * including NO_FILL and retries transient failures with bounded exponential backoff.
 */
@Composable
fun AdMobBannerBar(
    isOnline: Boolean,
    modifier: Modifier = Modifier,
) {
    val adsAllowed = LocalAdsAllowed.current
    val adsReady = LocalAdsReady.current
    if (!isOnline || !adsAllowed || !adsReady) {
        LaunchedEffect(isOnline, adsAllowed, adsReady) {
            Log.d(
                BANNER_TAG,
                "Banner waiting: isOnline=$isOnline, adsAllowed=$adsAllowed, sdkReady=$adsReady"
            )
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val adView = remember(context) {
        AdView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            visibility = View.VISIBLE
            setAdSize(AdSize.BANNER)
            adUnitId = AdConfig.bannerAdUnitId
        }
    }

    DisposableEffect(lifecycleOwner, adView) {
        val retryHandler = Handler(Looper.getMainLooper())
        var disposed = false
        var retryAttempts = 0
        var isLoaded = false
        var isLoading = false

        lateinit var retryRunnable: Runnable
        retryRunnable = Runnable {
            if (!disposed && !isLoaded && !isLoading) {
                isLoading = true
                Log.d(BANNER_TAG, "Retrying banner load (attempt ${retryAttempts}/${BANNER_MAX_RETRIES}) unit=${AdConfig.bannerAdUnitId}")
                adView.loadAd(AdRequest.Builder().build())
            }
        }

        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                isLoading = false
                isLoaded = true
                retryAttempts = 0
                retryHandler.removeCallbacks(retryRunnable)
                adView.visibility = View.VISIBLE
                Log.d(BANNER_TAG, "Banner ad loaded successfully (unit=${AdConfig.bannerAdUnitId}).")
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                isLoading = false
                isLoaded = false
                val codeName = adErrorCodeName(error.code)
                val responseId = error.responseInfo?.responseId ?: "none"
                Log.e(
                    BANNER_TAG,
                    "Banner failed to load: code=${error.code} ($codeName), domain=${error.domain}, message=${error.message}, responseId=$responseId"
                )
                if (error.code == AdRequest.ERROR_CODE_NO_FILL) {
                    Log.w(BANNER_TAG, "Banner received NO_FILL for unit=${AdConfig.bannerAdUnitId}. Verify ad unit status/fill in AdMob Console.")
                }
                if (!disposed &&
                    retryAttempts < BANNER_MAX_RETRIES &&
                    error.code != AdRequest.ERROR_CODE_INVALID_REQUEST
                ) {
                    val delayMs = BANNER_BASE_RETRY_DELAY_MS * (1L shl retryAttempts)
                    retryAttempts += 1
                    retryHandler.removeCallbacks(retryRunnable)
                    retryHandler.postDelayed(retryRunnable, delayMs)
                }
            }

            override fun onAdImpression() {
                Log.d(BANNER_TAG, "Banner ad impression recorded (unit=${AdConfig.bannerAdUnitId}).")
            }

            override fun onAdOpened() {
                Log.d(BANNER_TAG, "Banner ad opened.")
            }

            override fun onAdClicked() {
                Log.d(BANNER_TAG, "Banner ad clicked.")
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    adView.resume()
                    if (!disposed && !isLoaded && !isLoading && adView.isAttachedToWindow && retryAttempts < BANNER_MAX_RETRIES) {
                        isLoading = true
                        Log.d(BANNER_TAG, "Resuming banner load (unit=${AdConfig.bannerAdUnitId})")
                        adView.loadAd(AdRequest.Builder().build())
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    retryHandler.removeCallbacks(retryRunnable)
                    adView.pause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        // Defer initial loadAd() until AdView is attached/laid out
        adView.post {
            if (!disposed && !isLoaded && !isLoading) {
                isLoading = true
                Log.d(BANNER_TAG, "Requesting banner ad (unit=${AdConfig.bannerAdUnitId}, size=BANNER 320x50)")
                adView.loadAd(AdRequest.Builder().build())
            }
        }

        onDispose {
            disposed = true
            retryHandler.removeCallbacks(retryRunnable)
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView.destroy()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .background(KingdomNight.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { adView },
            modifier = Modifier.wrapContentSize(Alignment.Center),
        )
    }
}

@Composable
fun DifficultyDots(difficulty: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        for (i in 1..5) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (i <= difficulty) TreasureGold else SoftWhite.copy(alpha = 0.25f))
            )
        }
    }
}
