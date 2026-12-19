package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.gameplay.GamePhase
import com.example.gameplay.GameSurfaceView
import com.example.gameplay.HudSnapshot
import com.example.ui.theme.AdventureBlue
import com.example.ui.theme.AdventureBlueDark
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.KingdomCardDark
import com.example.ui.theme.KingdomNight
import com.example.ui.theme.ScarfOrange
import com.example.ui.theme.ScarfOrangeDark
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.TreasureGold
import com.example.ui.theme.TreasureGoldDark

@Composable
fun GameplayScreen(
    engine: com.example.gameplay.GameEngine,
    hud: HudSnapshot,
    musicEnabled: Boolean,
    bonusTreasureClaimed: Boolean,
    adFeedbackMessage: String?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onWorldMap: () -> Unit,
    onMainMenu: () -> Unit,
    onToggleMusic: () -> Unit,
    onReviveWatchVideo: () -> Unit,
    onBonusTreasureWatchVideo: () -> Unit,
    onMoveLeftChanged: (Boolean) -> Unit,
    onMoveRightChanged: (Boolean) -> Unit,
    onJumpPressed: () -> Unit,
    onJumpReleased: () -> Unit,
    onSlidePressed: () -> Unit,
    onSurfaceViewBound: (GameSurfaceView?) -> Unit = {},
) {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var activeSurfaceView by remember { mutableStateOf<GameSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner, activeSurfaceView) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> activeSurfaceView?.resumeLoop()
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> activeSurfaceView?.pauseLoop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onMoveLeftChanged(false)
            onMoveRightChanged(false)
            onJumpReleased()
            activeSurfaceView?.pauseLoop()
            onSurfaceViewBound(null)
        }
    }

    BackHandler {
        if (hud.phase == GamePhase.RUNNING || hud.phase == GamePhase.BOSS_INTRO) {
            onPause()
        } else {
            onWorldMap()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dedicated 60 FPS SurfaceView created fresh for this gameplay session
        AndroidView(
            factory = { ctx ->
                GameSurfaceView(ctx, engine).also { view ->
                    activeSurfaceView = view
                    onSurfaceViewBound(view)
                }
            },
            onRelease = { view ->
                view.pauseLoop()
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Minimal, crisp active HUD (NO banners over active gameplay)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hearts
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KingdomNight.copy(alpha = 0.72f),
                    border = BorderStroke(1.5.dp, SoftWhite.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (i in 1..hud.maxHearts) {
                            Icon(
                                imageVector = if (i <= hud.hearts) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Heart",
                                tint = if (i <= hud.hearts) DangerRed else SoftWhite.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Level / Boss Progress
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (hud.isBossLevel) "BOSS: ${hud.bossName}" else "LV ${hud.levelId}  •  ${hud.levelName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SoftWhite,
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = {
                            if (hud.isBossLevel && hud.bossMaxHp > 0) {
                                (hud.bossHp.toFloat() / hud.bossMaxHp.toFloat()).coerceIn(0f, 1f)
                            } else hud.progressFraction
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(9.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = if (hud.isBossLevel) DangerRed else TreasureGold,
                        trackColor = KingdomNight.copy(alpha = 0.65f),
                    )
                }

                // Coins & Score
                CoinBalancePill(coins = hud.totalRunCoins)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KingdomNight.copy(alpha = 0.75f),
                ) {
                    Text(
                        text = "${hud.score} pts",
                        style = MaterialTheme.typography.labelLarge,
                        color = SoftWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }

                // Pause Button (>=48dp touch target)
                Surface(
                    shape = CircleShape,
                    color = KingdomNight.copy(alpha = 0.8f),
                    border = BorderStroke(2.dp, SoftWhite.copy(alpha = 0.4f)),
                ) {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier.testTag("pause_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "Pause game",
                            tint = SoftWhite,
                        )
                    }
                }
            }

            // Event Toast Banner (Checkpoint, Secret Chest, Boss Defeated)
            AnimatedVisibility(
                visible = hud.statusBanner != null,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ScarfOrange.copy(alpha = 0.94f),
                    border = BorderStroke(2.dp, TreasureGold),
                ) {
                    Text(
                        text = hud.statusBanner.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = SoftWhite,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }

            // Multi-touch on-screen controls: Left/Right (left side), Slide/Jump (right side)
            if (hud.phase == GamePhase.RUNNING || hud.phase == GamePhase.BOSS_INTRO) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        GameHoldControlButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Move left",
                            activeColor = AdventureBlue,
                            testTag = "move_left_button",
                            onPressChanged = onMoveLeftChanged,
                        )
                        GameHoldControlButton(
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Move right",
                            activeColor = AdventureBlue,
                            testTag = "move_right_button",
                            onPressChanged = onMoveRightChanged,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        GameHoldControlButton(
                            icon = Icons.Filled.ArrowDownward,
                            contentDescription = "Slide",
                            activeColor = ScarfOrange,
                            testTag = "slide_button",
                            sizeDp = 64,
                            onPressChanged = { pressed -> if (pressed) onSlidePressed() },
                        )
                        GameHoldControlButton(
                            icon = Icons.Filled.ArrowUpward,
                            contentDescription = "Jump",
                            activeColor = ForestEmerald,
                            testTag = "jump_button",
                            sizeDp = 76,
                            onPressChanged = { pressed ->
                                if (pressed) onJumpPressed() else onJumpReleased()
                            },
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }
        }

        // PAUSE MODAL
        if (hud.phase == GamePhase.PAUSED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KingdomNight.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = KingdomCardDark,
                    border = BorderStroke(3.dp, TreasureGold),
                    modifier = Modifier.width(380.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.displayMedium, color = TreasureGold)
                        Text(hud.levelName, style = MaterialTheme.typography.titleMedium, color = SoftWhite.copy(alpha = 0.85f))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CartoonButton(
                                text = "RESUME",
                                icon = Icons.Filled.PlayArrow,
                                topColor = ForestEmerald,
                                bottomColor = Color(0xFF12733A),
                                onClick = onResume,
                                testTag = "resume_button",
                                modifier = Modifier.weight(1f),
                            )
                            CartoonButton(
                                text = "RESTART",
                                icon = Icons.Filled.Refresh,
                                topColor = ScarfOrange,
                                bottomColor = ScarfOrangeDark,
                                onClick = onRestart,
                                testTag = "restart_button",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CartoonButton(
                                text = if (musicEnabled) "Music ON" else "Music OFF",
                                icon = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                                topColor = AdventureBlue,
                                bottomColor = AdventureBlueDark,
                                onClick = onToggleMusic,
                                modifier = Modifier.weight(1f),
                            )
                            CartoonButton(
                                text = "MENU",
                                icon = Icons.Filled.Home,
                                topColor = Color(0xFF4F5D75),
                                bottomColor = Color(0xFF2D3545),
                                onClick = onMainMenu,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // GAME OVER + REWARDED REVIVE MODAL
        if (hud.phase == GamePhase.GAME_OVER) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KingdomNight.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = KingdomCardDark,
                    border = BorderStroke(3.dp, DangerRed),
                    modifier = Modifier.width(420.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("GAME OVER", style = MaterialTheme.typography.displayMedium, color = DangerRed)
                        Text(
                            text = "Coins Collected: ${hud.totalRunCoins}  •  Score: ${hud.score}",
                            style = MaterialTheme.typography.titleMedium,
                            color = SoftWhite,
                        )
                        if (adFeedbackMessage != null) {
                            Text(
                                text = adFeedbackMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TreasureGold,
                            )
                        }
                        if (!hud.reviveUsed) {
                            CartoonButton(
                                text = "REVIVE — WATCH VIDEO",
                                icon = Icons.Filled.VideoLibrary,
                                topColor = ForestEmerald,
                                bottomColor = Color(0xFF12733A),
                                onClick = onReviveWatchVideo,
                                testTag = "revive_button",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CartoonButton(
                                text = "TRY AGAIN",
                                icon = Icons.Filled.Refresh,
                                topColor = ScarfOrange,
                                bottomColor = ScarfOrangeDark,
                                onClick = onRestart,
                                testTag = "try_again_button",
                                modifier = Modifier.weight(1f),
                            )
                            CartoonButton(
                                text = "MAIN MENU",
                                icon = Icons.Filled.Home,
                                topColor = AdventureBlue,
                                bottomColor = AdventureBlueDark,
                                onClick = onMainMenu,
                                testTag = "gameover_menu_button",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // LEVEL COMPLETE MODAL
        if (hud.phase == GamePhase.VICTORY) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KingdomNight.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = KingdomCardDark,
                    border = BorderStroke(3.dp, TreasureGold),
                    modifier = Modifier.width(440.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (hud.isBossLevel) "BOSS DEFEATED!" else "LEVEL COMPLETE!",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TreasureGold,
                        )
                        StarRow(stars = hud.starsEarned, starSizeDp = 34)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("B: ${hud.bronzeCoins}", color = Color(0xFFD8844A), fontWeight = FontWeight.Bold)
                            Text("S: ${hud.silverCoins}", color = Color(0xFFD7E2F0), fontWeight = FontWeight.Bold)
                            Text("G: ${hud.goldCoins}", color = TreasureGold, fontWeight = FontWeight.Bold)
                            Text("• ${hud.score} pts", color = SoftWhite, fontWeight = FontWeight.Bold)
                        }
                        if (hud.secretChestFound) {
                            Text("Secret Chest Discovered! (+${hud.chestBonusCoins})", color = TreasureGold, style = MaterialTheme.typography.labelLarge)
                        }
                        if (adFeedbackMessage != null) {
                            Text(adFeedbackMessage, color = TreasureGold, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (!bonusTreasureClaimed) {
                            CartoonButton(
                                text = "BONUS TREASURE (+100 VIDEO)",
                                icon = Icons.Filled.CardGiftcard,
                                topColor = TreasureGold,
                                bottomColor = TreasureGoldDark,
                                contentColor = KingdomNight,
                                onClick = onBonusTreasureWatchVideo,
                                testTag = "bonus_treasure_button",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CartoonButton(
                                text = "REPLAY",
                                icon = Icons.Filled.Refresh,
                                topColor = AdventureBlue,
                                bottomColor = AdventureBlueDark,
                                onClick = onRestart,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            )
                            if (hud.levelId < 100) {
                                CartoonButton(
                                    text = "NEXT LEVEL",
                                    icon = Icons.Filled.PlayArrow,
                                    topColor = ForestEmerald,
                                    bottomColor = Color(0xFF12733A),
                                    onClick = onNextLevel,
                                    testTag = "next_level_button",
                                    modifier = Modifier.weight(1.3f),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                )
                            } else {
                                CartoonButton(
                                    text = "WORLDS",
                                    topColor = ForestEmerald,
                                    bottomColor = Color(0xFF12733A),
                                    onClick = onWorldMap,
                                    modifier = Modifier.weight(1.3f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameHoldControlButton(
    icon: ImageVector,
    contentDescription: String,
    activeColor: Color,
    testTag: String,
    sizeDp: Int = 72,
    onPressChanged: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .size(sizeDp.dp)
            .scale(if (pressed) 0.90f else 1f)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChanged(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                        onPressChanged(false)
                    }
                }
            }
            .testTag(testTag),
        shape = CircleShape,
        color = if (pressed) activeColor.copy(alpha = 0.88f) else KingdomNight.copy(alpha = 0.58f),
        border = BorderStroke(
            width = if (pressed) 3.dp else 2.2.dp,
            color = if (pressed) TreasureGold else SoftWhite.copy(alpha = 0.65f),
        ),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = SoftWhite,
                modifier = Modifier.size((sizeDp * 0.46f).dp),
            )
        }
    }
}
