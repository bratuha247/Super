package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HeroSkin
import com.example.ui.theme.AdventureBlue
import com.example.ui.theme.AdventureBlueDark
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.KingdomNight
import com.example.ui.theme.ScarfOrange
import com.example.ui.theme.ScarfOrangeDark
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.TreasureGold
import com.example.ui.theme.TreasureGoldDark
import com.example.ui.theme.VolcanoMagenta
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
) {
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val steps = 36
        for (i in 1..steps) {
            progress = i / steps.toFloat()
            delay(42L)
        }
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_hero_1797686252644),
            contentDescription = "Super Adventure Run hero artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            KingdomNight.copy(alpha = 0.25f),
                            KingdomNight.copy(alpha = 0.15f),
                            KingdomNight.copy(alpha = 0.72f),
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(
                text = "SUPER ADVENTURE RUN",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                color = TreasureGold,
            )
            Text(
                text = "THE LOST KINGDOM",
                style = MaterialTheme.typography.headlineMedium,
                color = SoftWhite,
                letterSpacing = 3.sp,
            )
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .width(260.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = ScarfOrange,
                trackColor = SoftWhite.copy(alpha = 0.3f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Loading worlds & soundtrack...",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftWhite.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    coins: Int,
    totalStars: Int,
    selectedSkin: HeroSkin,
    dailyAvailable: Boolean,
    isOnline: Boolean,
    onPlay: () -> Unit,
    onWorldMap: () -> Unit,
    onShop: () -> Unit,
    onCharacters: () -> Unit,
    onAchievements: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    onAiHub: () -> Unit,
    onClaimDaily: () -> Unit,
) {
    val floatTransition = rememberInfiniteTransition(label = "logo_float")
    val floatOffset by floatTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "offset_y",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_menu_backdrop_1797686252706),
            contentDescription = "Super Adventure Run kingdoms panorama",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            KingdomNight.copy(alpha = 0.38f),
                            KingdomNight.copy(alpha = 0.14f),
                            KingdomNight.copy(alpha = 0.65f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top bar with Daily Gift, Stars & Coins
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (dailyAvailable) {
                    CartoonButton(
                        text = "Daily Gift",
                        icon = Icons.Filled.CardGiftcard,
                        topColor = ScarfOrange,
                        bottomColor = ScarfOrangeDark,
                        onClick = onClaimDaily,
                        testTag = "daily_reward_button",
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = KingdomNight.copy(alpha = 0.72f),
                        border = BorderStroke(1.5.dp, TreasureGold.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = "★ $totalStars / 300",
                            style = MaterialTheme.typography.labelLarge,
                            color = TreasureGold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                CoinBalancePill(coins = coins)
            }

            // Center hero & title showcase
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Live animated hero mascot on the left
                Box(
                    modifier = Modifier
                        .size(165.dp)
                        .padding(bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(90.dp),
                        color = SoftWhite.copy(alpha = 0.16f),
                        border = BorderStroke(2.dp, TreasureGold.copy(alpha = 0.55f)),
                        modifier = Modifier.size(142.dp),
                    ) {
                        HeroPreviewCanvas(skin = selectedSkin, modifier = Modifier.fillMaxSize())
                    }
                }

                // Logo + Play CTAs
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .offset(y = floatOffset.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "SUPER ADVENTURE RUN",
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                        color = TreasureGold,
                    )
                    Text(
                        text = "THE LOST KINGDOM",
                        style = MaterialTheme.typography.titleLarge,
                        color = SoftWhite,
                        letterSpacing = 2.5.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CartoonButton(
                            text = "PLAY",
                            icon = Icons.Filled.PlayArrow,
                            topColor = ForestEmerald,
                            bottomColor = Color(0xFF12733A),
                            onClick = onPlay,
                            testTag = "play_button",
                            modifier = Modifier.width(168.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        )
                        CartoonButton(
                            text = "WORLDS",
                            topColor = AdventureBlue,
                            bottomColor = AdventureBlueDark,
                            onClick = onWorldMap,
                            testTag = "worlds_button",
                            modifier = Modifier.width(136.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                        )
                    }
                }
            }

            // Secondary menu pill strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CartoonButton(
                    text = "Shop",
                    icon = Icons.Filled.Storefront,
                    topColor = ScarfOrange,
                    bottomColor = ScarfOrangeDark,
                    onClick = onShop,
                    testTag = "shop_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                )
                CartoonButton(
                    text = "Heroes",
                    icon = Icons.Filled.Person,
                    topColor = AdventureBlue,
                    bottomColor = AdventureBlueDark,
                    onClick = onCharacters,
                    testTag = "characters_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                )
                CartoonButton(
                    text = "Trophies",
                    icon = Icons.Filled.EmojiEvents,
                    topColor = TreasureGold,
                    bottomColor = TreasureGoldDark,
                    contentColor = KingdomNight,
                    onClick = onAchievements,
                    testTag = "achievements_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                )
                CartoonButton(
                    text = "Stats",
                    icon = Icons.Filled.BarChart,
                    topColor = Color(0xFF3E6C9E),
                    bottomColor = Color(0xFF234163),
                    onClick = onStats,
                    testTag = "stats_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                )
                CartoonButton(
                    text = "AI Hub",
                    icon = Icons.Filled.AutoAwesome,
                    topColor = VolcanoMagenta,
                    bottomColor = Color(0xFF7B1FA2),
                    onClick = onAiHub,
                    testTag = "ai_hub_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                )
                CartoonButton(
                    text = "Settings",
                    icon = Icons.Filled.Settings,
                    topColor = Color(0xFF4F5D75),
                    bottomColor = Color(0xFF2D3545),
                    onClick = onSettings,
                    testTag = "settings_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                )
            }

            // Bottom anchored AdMob test banner outside interactive controls
            AdMobBannerBar(isOnline = isOnline)
        }
    }
}
