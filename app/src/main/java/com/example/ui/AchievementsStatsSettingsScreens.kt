package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ads.AdConfig
import com.example.data.AchievementCatalog
import com.example.data.AchievementCategory
import com.example.settings.GameSettings
import com.example.storage.AchievementProgressEntity
import com.example.storage.LevelProgressEntity
import com.example.storage.PlayerProfileEntity
import com.example.ui.theme.AdventureBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.KingdomCardDark
import com.example.ui.theme.KingdomNight
import com.example.ui.theme.ScarfOrange
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.TreasureGold
import com.example.ui.theme.TreasureGoldDark

@Composable
fun AchievementsScreen(
    coins: Int,
    progressList: List<AchievementProgressEntity>,
    isOnline: Boolean,
    onClaimReward: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var selectedCategory by remember { mutableStateOf<AchievementCategory?>(null) }
    val progressMap = progressList.associateBy { it.achievementId }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == null) AchievementCatalog.all
        else AchievementCatalog.all.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1F3860), KingdomNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val unlockedCount = progressList.count { it.unlocked }
        ScreenTopBar(
            title = "Trophies ($unlockedCount/${AchievementCatalog.all.size})",
            coins = coins,
            onBack = onBack,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val chips = listOf(null to "All") + AchievementCategory.entries.map { it to it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }
            chips.forEach { (cat, label) ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TreasureGold,
                        selectedLabelColor = KingdomNight,
                    ),
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filtered, key = { it.id }) { def ->
                val prog = progressMap[def.id]
                val cur = prog?.currentValue ?: 0
                val unlocked = prog?.unlocked == true
                val claimed = prog?.rewardClaimed == true
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = KingdomCardDark,
                    border = BorderStroke(
                        width = if (unlocked && !claimed) 2.dp else 1.2.dp,
                        color = if (unlocked) TreasureGold else SoftWhite.copy(alpha = 0.2f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (claimed) Icons.Filled.CheckCircle else Icons.Filled.EmojiEvents,
                            contentDescription = def.title,
                            tint = if (unlocked) TreasureGold else SoftWhite.copy(alpha = 0.35f),
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(def.title, style = MaterialTheme.typography.titleMedium, color = SoftWhite, maxLines = 1)
                            Text(def.description, style = MaterialTheme.typography.labelSmall, color = SoftWhite.copy(alpha = 0.72f), maxLines = 1)
                            Spacer(Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { (cur.toFloat() / def.targetValue.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = if (unlocked) ForestEmerald else AdventureBlue,
                                trackColor = KingdomNight,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        if (unlocked && !claimed) {
                            CartoonButton(
                                text = "+${def.rewardCoins}",
                                topColor = TreasureGold,
                                bottomColor = TreasureGoldDark,
                                contentColor = KingdomNight,
                                onClick = { onClaimReward(def.id) },
                                testTag = "claim_ach_${def.id}",
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            )
                        } else {
                            Text(
                                text = if (claimed) "DONE" else "$cur/${def.targetValue}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (claimed) ForestEmerald else SoftWhite.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }

        AdMobBannerBar(isOnline = isOnline)
    }
}

@Composable
fun StatisticsScreen(
    profile: PlayerProfileEntity,
    levels: List<LevelProgressEntity>,
    unlockedSkinsCount: Int,
    unlockedAchievementsCount: Int,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val cleared = levels.count { it.completed }
    val totalStars = levels.sumOf { it.stars }
    val minutes = profile.totalPlaytimeMs / 60_000L
    val seconds = (profile.totalPlaytimeMs / 1_000L) % 60L

    val stats = listOf(
        "Levels Cleared" to "$cleared / 100",
        "Total Stars" to "$totalStars / 300",
        "Lifetime Coins" to "%,d".format(profile.totalCoinsCollected),
        "Total Playtime" to "${minutes}m ${seconds}s",
        "Bosses Defeated" to "${profile.bossesDefeated} / 5",
        "Secret Chests" to "${profile.secretChestsFound}",
        "Heroes Unlocked" to "$unlockedSkinsCount / 15",
        "Trophies Earned" to "$unlockedAchievementsCount / ${AchievementCatalog.all.size}",
        "Total Jumps" to "${profile.totalJumps}",
        "Slides & Rolls" to "${profile.totalSlides}",
        "Enemies Defeated" to "${profile.enemiesDefeated}",
        "Total Runs" to "${profile.totalRuns}",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A365D), KingdomNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ScreenTopBar(title = "Kingdom Statistics", coins = profile.coinBalance, onBack = onBack)
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(stats) { (label, value) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = KingdomCardDark,
                    border = BorderStroke(1.5.dp, SoftWhite.copy(alpha = 0.22f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(value, style = MaterialTheme.typography.headlineMedium, color = TreasureGold)
                        Spacer(Modifier.height(4.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall, color = SoftWhite.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    coins: Int,
    settings: GameSettings,
    consentStatusLabel: String = "Pending",
    privacyOptionsRequired: Boolean = false,
    onOpenPrivacyOptions: () -> Unit = {},
    onMusicToggle: (Boolean) -> Unit,
    onSfxToggle: (Boolean) -> Unit,
    onMusicVolume: (Float) -> Unit,
    onSfxVolume: (Float) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF23324D), KingdomNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ScreenTopBar(title = "Settings", coins = coins, onBack = onBack)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1.3f),
                shape = RoundedCornerShape(22.dp),
                color = KingdomCardDark,
                border = BorderStroke(1.5.dp, SoftWhite.copy(alpha = 0.2f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = TreasureGold)
                        Spacer(Modifier.width(8.dp))
                        Text("Music", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Switch(checked = settings.musicEnabled, onCheckedChange = onMusicToggle)
                    }
                    Slider(
                        value = settings.musicVolume,
                        onValueChange = onMusicVolume,
                        enabled = settings.musicEnabled,
                        colors = SliderDefaults.colors(thumbColor = TreasureGold, activeTrackColor = ScarfOrange),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = TreasureGold)
                        Spacer(Modifier.width(8.dp))
                        Text("Sound Effects", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Switch(checked = settings.sfxEnabled, onCheckedChange = onSfxToggle)
                    }
                    Slider(
                        value = settings.sfxVolume,
                        onValueChange = onSfxVolume,
                        enabled = settings.sfxEnabled,
                        colors = SliderDefaults.colors(thumbColor = TreasureGold, activeTrackColor = AdventureBlue),
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(22.dp),
                color = KingdomCardDark,
                border = BorderStroke(1.5.dp, SoftWhite.copy(alpha = 0.2f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Vibration, contentDescription = null, tint = TreasureGold)
                        Spacer(Modifier.width(8.dp))
                        Text("Haptics", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Switch(checked = settings.hapticsEnabled, onCheckedChange = onHapticsToggle)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (AdConfig.TEST_MODE) {
                            "AdMob Test Mode (Debug)\nConsent: $consentStatusLabel"
                        } else {
                            "Ads & Privacy\nConsent: $consentStatusLabel"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftWhite.copy(alpha = 0.78f),
                    )
                    Spacer(Modifier.height(8.dp))
                    CartoonButton(
                        text = if (privacyOptionsRequired) "MANAGE AD CONSENT" else "PRIVACY & ADS INFO",
                        icon = Icons.Filled.PrivacyTip,
                        topColor = AdventureBlue,
                        bottomColor = Color(0xFF1A4FA3),
                        onClick = onOpenPrivacyOptions,
                        testTag = "privacy_options_button",
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    CartoonButton(
                        text = "RESET PROGRESS",
                        topColor = DangerRed,
                        bottomColor = Color(0xFF9C1B1B),
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset all saved progress?") },
            text = { Text("This clears unlocked levels, coins, purchased skins, and achievements on this device.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetProgress()
                }) {
                    Text("Reset", color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            },
        )
    }
}
