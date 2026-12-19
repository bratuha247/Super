package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HeroSkin
import com.example.data.SkinCatalog
import com.example.ui.theme.AdventureBlue
import com.example.ui.theme.AdventureBlueDark
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.KingdomCardDark
import com.example.ui.theme.KingdomNight
import com.example.ui.theme.ScarfOrange
import com.example.ui.theme.ScarfOrangeDark
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.TreasureGold
import com.example.ui.theme.TreasureGoldDark

@Composable
fun ShopScreen(
    coins: Int,
    unlockedSkinIds: Set<String>,
    selectedSkinId: String,
    isOnline: Boolean,
    feedbackMessage: String?,
    onBuyOrSelectSkin: (HeroSkin) -> Unit,
    onWatchRewardedCoins: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF282055), KingdomNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ScreenTopBar(
            title = "Hero Shop",
            coins = coins,
            onBack = onBack,
            trailing = {
                CartoonButton(
                    text = "WATCH VIDEO (+150)",
                    icon = Icons.Filled.VideoLibrary,
                    topColor = ForestEmerald,
                    bottomColor = Color(0xFF12733A),
                    onClick = onWatchRewardedCoins,
                    testTag = "shop_watch_video_button",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                )
            },
        )

        if (feedbackMessage != null) {
            Text(
                text = feedbackMessage,
                style = MaterialTheme.typography.labelLarge,
                color = TreasureGold,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        LazyRow(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(SkinCatalog.all, key = { it.id }) { skin ->
                val owned = unlockedSkinIds.contains(skin.id) || skin.price == 0
                val selected = skin.id == selectedSkinId
                SkinShopCard(
                    skin = skin,
                    owned = owned,
                    selected = selected,
                    canAfford = coins >= skin.price,
                    onClick = { onBuyOrSelectSkin(skin) },
                )
            }
        }

        AdMobBannerBar(isOnline = isOnline)
    }
}

@Composable
fun CharacterSelectionScreen(
    coins: Int,
    unlockedSkinIds: Set<String>,
    selectedSkinId: String,
    onSelectSkin: (HeroSkin) -> Unit,
    onGoToShop: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val selected = SkinCatalog.byId(selectedSkinId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A3A6E), KingdomNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ScreenTopBar(
            title = "Heroes",
            coins = coins,
            onBack = onBack,
            trailing = {
                CartoonButton(
                    text = "Open Shop",
                    topColor = ScarfOrange,
                    bottomColor = ScarfOrangeDark,
                    onClick = onGoToShop,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                )
            },
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Left animated spotlight
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = KingdomCardDark,
                border = BorderStroke(2.5.dp, TreasureGold),
                modifier = Modifier
                    .width(230.dp)
                    .fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(selected.name, style = MaterialTheme.typography.headlineMedium, color = TreasureGold)
                    HeroPreviewCanvas(
                        skin = selected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                    Text(
                        text = selected.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftWhite.copy(alpha = 0.85f),
                        maxLines = 3,
                    )
                }
            }

            // Right selectable carousel
            LazyRow(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(SkinCatalog.all, key = { it.id }) { skin ->
                    val owned = unlockedSkinIds.contains(skin.id) || skin.price == 0
                    val isSelected = skin.id == selectedSkinId
                    SkinShopCard(
                        skin = skin,
                        owned = owned,
                        selected = isSelected,
                        canAfford = false,
                        showLockWhenUnowned = true,
                        onClick = { if (owned) onSelectSkin(skin) else onGoToShop() },
                    )
                }
            }
        }
    }
}

@Composable
private fun SkinShopCard(
    skin: HeroSkin,
    owned: Boolean,
    selected: Boolean,
    canAfford: Boolean,
    showLockWhenUnowned: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(188.dp)
            .height(250.dp),
        shape = RoundedCornerShape(22.dp),
        color = KingdomCardDark,
        border = BorderStroke(
            width = if (selected) 3.dp else 1.8.dp,
            color = when {
                selected -> TreasureGold
                owned -> ForestEmerald
                else -> SoftWhite.copy(alpha = 0.25f)
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .background(Color(skin.jacketShade).copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                HeroPreviewCanvas(skin = skin, modifier = Modifier.fillMaxSize())
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = skin.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = SoftWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = skin.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftWhite.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            when {
                selected -> {
                    CartoonButton(
                        text = "EQUIPPED",
                        icon = Icons.Filled.CheckCircle,
                        topColor = TreasureGold,
                        bottomColor = TreasureGoldDark,
                        contentColor = KingdomNight,
                        onClick = onClick,
                        testTag = "skin_btn_${skin.id}",
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
                owned -> {
                    CartoonButton(
                        text = "SELECT",
                        topColor = AdventureBlue,
                        bottomColor = AdventureBlueDark,
                        onClick = onClick,
                        testTag = "skin_btn_${skin.id}",
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
                showLockWhenUnowned -> {
                    CartoonButton(
                        text = "SHOP (${skin.price})",
                        icon = Icons.Filled.Lock,
                        topColor = ScarfOrange,
                        bottomColor = ScarfOrangeDark,
                        onClick = onClick,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
                else -> {
                    CartoonButton(
                        text = "${skin.price} COINS",
                        topColor = if (canAfford) ForestEmerald else Color(0xFF5A6578),
                        bottomColor = if (canAfford) Color(0xFF12733A) else Color(0xFF3F4858),
                        enabled = canAfford,
                        onClick = onClick,
                        testTag = "skin_btn_${skin.id}",
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
