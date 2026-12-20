package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdManager
import com.example.ads.ConsentManager
import com.example.ai.AiHubViewModel
import com.example.ai.configureAppCheck
import com.example.audio.AudioManager
import com.example.audio.MusicTrack
import com.example.audio.SfxType
import com.example.data.SkinCatalog
import com.example.data.WorldCatalog
import com.example.gameplay.GameCallbacks
import com.example.gameplay.GameEngine
import com.example.gameplay.GameSurfaceView
import com.example.gameplay.HudSnapshot
import com.example.settings.GameSettings
import com.example.settings.SettingsManager
import com.example.storage.GameDatabase
import com.example.storage.PlayerProfileEntity
import com.example.storage.RunCompletionInput
import com.example.storage.SaveManager
import com.example.ui.AchievementsScreen
import com.example.ui.AiCompanionHubScreen
import com.example.ui.AppScreen
import com.example.ui.CharacterSelectionScreen
import com.example.ui.GameplayScreen
import com.example.ui.LevelSelectionScreen
import com.example.ui.LocalAdsAllowed
import com.example.ui.LocalAdsReady
import com.example.ui.MainMenuScreen
import com.example.ui.SettingsScreen
import com.example.ui.ShopScreen
import com.example.ui.SplashScreen
import com.example.ui.StatisticsScreen
import com.example.ui.WorldSelectionScreen
import com.example.ui.theme.KingdomNight
import com.example.ui.theme.SuperAdventureRunTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var audioManager: AudioManager
    private lateinit var consentManager: ConsentManager
    private lateinit var adManager: AdManager
    private lateinit var saveManager: SaveManager
    private lateinit var settingsManager: SettingsManager
    private lateinit var gameEngine: GameEngine
    private var gameSurfaceView: GameSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch Intent BEFORE any UI or Firebase calls
        configureAppCheck(this, intent)

        // Edge-to-edge immersive landscape fullscreen
        enableEdgeToEdge()
        hideSystemBars()

        val db = GameDatabase.getInstance(this)
        saveManager = SaveManager(db)
        settingsManager = SettingsManager(this)
        audioManager = AudioManager(this)
        consentManager = ConsentManager(this)
        adManager = AdManager(this)
        if (consentManager.canRequestAds.value) {
            adManager.setAdsAllowed(true)
        }
        consentManager.gatherConsent(this) { canRequest ->
            adManager.setAdsAllowed(canRequest)
        }

        val mainScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main)
        mainScope.launch {
            saveManager.ensureInitialized()
        }

        gameEngine = GameEngine(
            callbacks = object : GameCallbacks {
                override fun onPlaySfx(sfx: SfxType) = audioManager.playSfx(sfx)
                override fun onHaptic(heavy: Boolean) = audioManager.triggerHaptic(heavy)
                override fun onBossMusicStart() = audioManager.playMusic(MusicTrack.BOSS)

                override fun onLevelVictory(input: RunCompletionInput, snapshot: HudSnapshot) {
                    audioManager.playMusic(MusicTrack.VICTORY)
                    mainScope.launch {
                        val res = saveManager.recordLevelCompleted(input)
                        if (res.newlyUnlockedAchievements.isNotEmpty()) {
                            audioManager.playSfx(SfxType.ACHIEVEMENT)
                            Toast.makeText(
                                this@MainActivity,
                                "Achievement unlocked! Check Trophies.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }

                override fun onLevelGameOver(snapshot: HudSnapshot) {
                    audioManager.playMusic(MusicTrack.GAME_OVER)
                    mainScope.launch {
                        saveManager.recordRunFailed(
                            durationMs = snapshot.elapsedMs,
                            coinsEarned = snapshot.totalRunCoins,
                            jumps = snapshot.jumps,
                            slides = snapshot.slides,
                            enemiesDefeated = snapshot.enemiesDefeated,
                            perfectLandings = snapshot.perfectLandings,
                        )
                    }
                }
            },
        )

        setContent {
            SuperAdventureRunTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = KingdomNight) {
                    val coroutineScope = rememberCoroutineScope()
                    val profile by saveManager.profile.collectAsStateWithLifecycle(initialValue = PlayerProfileEntity())
                    val levels by saveManager.levels.collectAsStateWithLifecycle(initialValue = emptyList())
                    val skins by saveManager.skins.collectAsStateWithLifecycle(initialValue = emptyList())
                    val achievements by saveManager.achievements.collectAsStateWithLifecycle(initialValue = emptyList())
                    val settings by settingsManager.settings.collectAsStateWithLifecycle(initialValue = GameSettings())
                    val canRequestAds by consentManager.canRequestAds.collectAsStateWithLifecycle()
                    val sdkReady by adManager.sdkReady.collectAsStateWithLifecycle()
                    val isOnline by adManager.isOnline.collectAsStateWithLifecycle()
                    val privacyOptionsRequired by consentManager.privacyOptionsRequired.collectAsStateWithLifecycle()
                    val consentStatusLabel by consentManager.consentStatusLabel.collectAsStateWithLifecycle()
                    val hud by gameEngine.hudState.collectAsStateWithLifecycle()
                    val aiViewModel: AiHubViewModel = viewModel()

                    var currentScreen by remember { mutableStateOf(AppScreen.SPLASH) }
                    var selectedWorldId by remember { mutableIntStateOf(1) }
                    var activeLevelId by remember { mutableIntStateOf(1) }
                    var runSequence by remember { mutableIntStateOf(0) }
                    var shopFeedback by remember { mutableStateOf<String?>(null) }
                    var adFeedback by remember { mutableStateOf<String?>(null) }
                    var bonusTreasureClaimed by remember { mutableStateOf(false) }

                    val unlockedSkinIds = remember(skins) {
                        skins.filter { it.unlocked }.map { it.skinId }.toSet()
                    }
                    val totalStars = remember(levels) { levels.sumOf { it.stars } }
                    val selectedSkin = remember(profile.selectedSkinId) { SkinCatalog.byId(profile.selectedSkinId) }
                    val todayEpoch = System.currentTimeMillis() / 86_400_000L
                    val dailyAvailable = profile.lastDailyClaimEpochDay < todayEpoch

                    LaunchedEffect(settings) {
                        audioManager.updateSettings(settings)
                    }

                    LaunchedEffect(currentScreen, activeLevelId) {
                        when (currentScreen) {
                            AppScreen.SPLASH, AppScreen.MAIN_MENU, AppScreen.WORLD_SELECT,
                            AppScreen.LEVEL_SELECT, AppScreen.ACHIEVEMENTS, AppScreen.SETTINGS,
                            AppScreen.STATISTICS, AppScreen.AI_HUB -> audioManager.playMusic(MusicTrack.MENU)
                            AppScreen.SHOP, AppScreen.CHARACTERS -> audioManager.playMusic(MusicTrack.SHOP)
                            AppScreen.GAMEPLAY -> {
                                val world = WorldCatalog.worldForLevel(activeLevelId)
                                val track = if ((activeLevelId % 20) == 0) MusicTrack.BOSS else when (world.id) {
                                    1 -> MusicTrack.FOREST
                                    2 -> MusicTrack.DESERT
                                    3 -> MusicTrack.FROZEN
                                    4 -> MusicTrack.SKY
                                    else -> MusicTrack.VOLCANO
                                }
                                audioManager.playMusic(track)
                            }
                        }
                    }

                    fun launchLevel(levelId: Int) {
                        audioManager.playSfx(SfxType.BUTTON)
                        activeLevelId = levelId
                        runSequence += 1
                        bonusTreasureClaimed = false
                        adFeedback = null
                        gameEngine.startLevel(levelId, profile.selectedSkinId)
                        currentScreen = AppScreen.GAMEPLAY
                    }

                    CompositionLocalProvider(
                        LocalAdsAllowed provides canRequestAds,
                        LocalAdsReady provides sdkReady,
                    ) {
                    when (currentScreen) {
                        AppScreen.SPLASH -> SplashScreen(
                            onFinished = {
                                selectedWorldId = profile.currentWorldId.coerceIn(1, 5)
                                currentScreen = AppScreen.MAIN_MENU
                            },
                        )

                        AppScreen.MAIN_MENU -> MainMenuScreen(
                            coins = profile.coinBalance,
                            totalStars = totalStars,
                            selectedSkin = selectedSkin,
                            dailyAvailable = dailyAvailable,
                            isOnline = isOnline,
                            onPlay = {
                                val nextPlayable = levels.firstOrNull { it.unlocked && !it.completed }?.levelId ?: 1
                                launchLevel(nextPlayable)
                            },
                            onWorldMap = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.WORLD_SELECT
                            },
                            onShop = {
                                audioManager.playSfx(SfxType.BUTTON)
                                shopFeedback = null
                                currentScreen = AppScreen.SHOP
                            },
                            onCharacters = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.CHARACTERS
                            },
                            onAchievements = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.ACHIEVEMENTS
                            },
                            onStats = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.STATISTICS
                            },
                            onSettings = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.SETTINGS
                            },
                            onAiHub = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.AI_HUB
                            },
                            onClaimDaily = {
                                coroutineScope.launch {
                                    val res = saveManager.claimDailyReward()
                                    if (res.claimed) {
                                        audioManager.playSfx(SfxType.CHEST)
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Daily Gift: +${res.coinsAwarded} coins! (Day ${res.streak})",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            },
                        )

                        AppScreen.WORLD_SELECT -> WorldSelectionScreen(
                            coins = profile.coinBalance,
                            levels = levels,
                            isOnline = isOnline,
                            onSelectWorld = { worldId ->
                                audioManager.playSfx(SfxType.BUTTON)
                                selectedWorldId = worldId
                                coroutineScope.launch { saveManager.setCurrentWorld(worldId) }
                                currentScreen = AppScreen.LEVEL_SELECT
                            },
                            onBack = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.MAIN_MENU
                            },
                        )

                        AppScreen.LEVEL_SELECT -> LevelSelectionScreen(
                            worldId = selectedWorldId,
                            coins = profile.coinBalance,
                            levels = levels,
                            onPlayLevel = { launchLevel(it) },
                            onBack = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.WORLD_SELECT
                            },
                        )

                        AppScreen.GAMEPLAY -> GameplayScreen(
                            engine = gameEngine,
                            hud = hud,
                            musicEnabled = settings.musicEnabled,
                            bonusTreasureClaimed = bonusTreasureClaimed,
                            adFeedbackMessage = adFeedback,
                            onPause = {
                                audioManager.playSfx(SfxType.BUTTON)
                                gameEngine.pause()
                            },
                            onResume = {
                                audioManager.playSfx(SfxType.BUTTON)
                                gameEngine.resume()
                            },
                            onRestart = { launchLevel(activeLevelId) },
                            onNextLevel = {
                                adManager.maybeShowInterstitial(
                                    activity = this@MainActivity,
                                    levelsCompletedSinceAd = profile.levelsCompletedSinceAd,
                                    isBossLevel = (activeLevelId % 20) == 0,
                                ) { shown ->
                                    if (shown) coroutineScope.launch { saveManager.resetAdCounter() }
                                    launchLevel((activeLevelId + 1).coerceAtMost(100))
                                }
                            },
                            onWorldMap = {
                                gameEngine.pause()
                                currentScreen = AppScreen.WORLD_SELECT
                            },
                            onMainMenu = {
                                gameEngine.pause()
                                currentScreen = AppScreen.MAIN_MENU
                            },
                            onToggleMusic = {
                                coroutineScope.launch { settingsManager.setMusicEnabled(!settings.musicEnabled) }
                            },
                            onReviveWatchVideo = {
                                adFeedback = null
                                adManager.showRewarded(
                                    activity = this@MainActivity,
                                    rewardKey = "revive_${activeLevelId}_${runSequence}",
                                    onRewardEarned = {
                                        adFeedback = null
                                        gameEngine.reviveFromCheckpoint()
                                        audioManager.playMusic(
                                            when (WorldCatalog.worldForLevel(activeLevelId).id) {
                                                1 -> MusicTrack.FOREST
                                                2 -> MusicTrack.DESERT
                                                3 -> MusicTrack.FROZEN
                                                4 -> MusicTrack.SKY
                                                else -> MusicTrack.VOLCANO
                                            }
                                        )
                                    },
                                    onUnavailable = { msg -> adFeedback = msg },
                                    onClosedWithoutReward = { adFeedback = "Finish watching the video to revive." },
                                )
                            },
                            onBonusTreasureWatchVideo = {
                                adFeedback = null
                                adManager.showRewarded(
                                    activity = this@MainActivity,
                                    rewardKey = "bonus_${activeLevelId}_${runSequence}",
                                    onRewardEarned = {
                                        bonusTreasureClaimed = true
                                        coroutineScope.launch {
                                            saveManager.grantRewardedCoins(100)
                                            audioManager.playSfx(SfxType.CHEST)
                                            adFeedback = "Bonus Treasure claimed: +100 coins!"
                                        }
                                    },
                                    onUnavailable = { msg -> adFeedback = msg },
                                    onClosedWithoutReward = { adFeedback = "Finish watching the video to claim +100 coins." },
                                )
                            },
                            onMoveLeftChanged = { pressed -> gameEngine.setMoveLeft(pressed) },
                            onMoveRightChanged = { pressed -> gameEngine.setMoveRight(pressed) },
                            onJumpPressed = { gameEngine.onJumpPressed() },
                            onJumpReleased = { gameEngine.onJumpReleased() },
                            onSlidePressed = { gameEngine.onSlideGesture() },
                            onSurfaceViewBound = { view -> gameSurfaceView = view },
                        )

                        AppScreen.SHOP -> ShopScreen(
                            coins = profile.coinBalance,
                            unlockedSkinIds = unlockedSkinIds,
                            selectedSkinId = profile.selectedSkinId,
                            isOnline = isOnline,
                            feedbackMessage = shopFeedback,
                            onBuyOrSelectSkin = { skin ->
                                coroutineScope.launch {
                                    val ok = saveManager.purchaseSkin(skin.id)
                                    if (ok) {
                                        audioManager.playSfx(SfxType.CHEST)
                                        shopFeedback = "${skin.name} equipped!"
                                    } else {
                                        shopFeedback = "Need ${skin.price - profile.coinBalance} more coins."
                                    }
                                }
                            },
                            onWatchRewardedCoins = {
                                adManager.showRewarded(
                                    activity = this@MainActivity,
                                    rewardKey = null,
                                    onRewardEarned = {
                                        coroutineScope.launch {
                                            saveManager.grantRewardedCoins(150)
                                            audioManager.playSfx(SfxType.CHEST)
                                            shopFeedback = "Awesome! +150 bonus coins added."
                                        }
                                    },
                                    onUnavailable = { msg -> shopFeedback = msg },
                                    onClosedWithoutReward = { shopFeedback = "Finish watching the video to earn +150 coins." },
                                )
                            },
                            onBack = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.MAIN_MENU
                            },
                        )

                        AppScreen.CHARACTERS -> CharacterSelectionScreen(
                            coins = profile.coinBalance,
                            unlockedSkinIds = unlockedSkinIds,
                            selectedSkinId = profile.selectedSkinId,
                            onSelectSkin = { skin ->
                                coroutineScope.launch {
                                    saveManager.selectSkin(skin.id)
                                    audioManager.playSfx(SfxType.BUTTON)
                                }
                            },
                            onGoToShop = { currentScreen = AppScreen.SHOP },
                            onBack = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.MAIN_MENU
                            },
                        )

                        AppScreen.ACHIEVEMENTS -> AchievementsScreen(
                            coins = profile.coinBalance,
                            progressList = achievements,
                            isOnline = isOnline,
                            onClaimReward = { achId ->
                                coroutineScope.launch {
                                    val coinsAwarded = saveManager.claimAchievementReward(achId)
                                    if (coinsAwarded > 0) {
                                        audioManager.playSfx(SfxType.ACHIEVEMENT)
                                        Toast.makeText(this@MainActivity, "+$coinsAwarded coins claimed!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onBack = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.MAIN_MENU
                            },
                        )

                        AppScreen.STATISTICS -> StatisticsScreen(
                            profile = profile,
                            levels = levels,
                            unlockedSkinsCount = unlockedSkinIds.size.coerceAtLeast(1),
                            unlockedAchievementsCount = achievements.count { it.unlocked },
                            onBack = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.MAIN_MENU
                            },
                        )

                        AppScreen.SETTINGS -> SettingsScreen(
                            coins = profile.coinBalance,
                            settings = settings,
                            consentStatusLabel = consentStatusLabel,
                            privacyOptionsRequired = privacyOptionsRequired,
                            onOpenPrivacyOptions = {
                                if (privacyOptionsRequired) {
                                    consentManager.showPrivacyOptionsForm(this@MainActivity) { err ->
                                        adManager.setAdsAllowed(consentManager.canRequestAds.value)
                                        val msg = err ?: "Privacy preferences updated."
                                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Consent status: $consentStatusLabel. Core gameplay works fully offline; internet is used only for optional ads & AI Hub.",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            },
                            onMusicToggle = { coroutineScope.launch { settingsManager.setMusicEnabled(it) } },
                            onSfxToggle = { coroutineScope.launch { settingsManager.setSfxEnabled(it) } },
                            onMusicVolume = { coroutineScope.launch { settingsManager.setMusicVolume(it) } },
                            onSfxVolume = { coroutineScope.launch { settingsManager.setSfxVolume(it) } },
                            onHapticsToggle = { coroutineScope.launch { settingsManager.setHapticsEnabled(it) } },
                            onResetProgress = {
                                coroutineScope.launch {
                                    saveManager.resetAllProgress()
                                    Toast.makeText(this@MainActivity, "Progress reset.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onBack = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.MAIN_MENU
                            },
                        )

                        AppScreen.AI_HUB -> AiCompanionHubScreen(
                            coins = profile.coinBalance,
                            currentWorldId = selectedWorldId,
                            currentLevelId = activeLevelId,
                            isOnline = isOnline,
                            aiViewModel = aiViewModel,
                            onBack = {
                                audioManager.playSfx(SfxType.BUTTON)
                                currentScreen = AppScreen.MAIN_MENU
                            },
                        )
                    }
                    }
                }
            }
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        if (::audioManager.isInitialized) audioManager.resume()
        gameSurfaceView?.resumeLoop()
    }

    override fun onPause() {
        gameSurfaceView?.pauseLoop()
        if (::audioManager.isInitialized) audioManager.pause()
        super.onPause()
    }

    override fun onDestroy() {
        if (::adManager.isInitialized) adManager.release()
        if (::audioManager.isInitialized) audioManager.release()
        super.onDestroy()
    }
}
