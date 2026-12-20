package com.example

import com.example.ads.AdConfig
import com.example.data.AchievementCatalog
import com.example.data.SkinCatalog
import com.example.data.WorldCatalog
import com.example.entities.Player
import com.example.gameplay.CollisionManager
import com.example.levels.HazardDef
import com.example.levels.HazardType
import com.example.levels.LevelManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SuperAdventureRunTest {

    @Test
    fun allHundredLevelsAreUniqueAndValid() {
        val names = mutableSetOf<String>()
        val bossLevels = listOf(20, 40, 60, 80, 100)
        for (id in 1..100) {
            val level = LevelManager.getLevel(id)
            assertEquals(id, level.levelId)
            assertTrue("Level $id must have platforms", level.platforms.isNotEmpty())
            assertTrue("Level $id must have coins", level.coins.isNotEmpty())
            assertTrue("Level $id must have chests", level.chests.isNotEmpty())
            assertTrue("Level $id goal must be ahead of start", level.goalX > 500f)
            assertTrue("Unique name expected for level $id (${level.name})", names.add(level.name))
            if (id in bossLevels) {
                assertTrue("Level $id should be boss level", level.isBossLevel)
                assertNotNull(level.bossConfig)
            } else {
                assertFalse("Level $id should not be boss level", level.isBossLevel)
            }
        }
        assertEquals(5, WorldCatalog.all.size)
        assertEquals(15, SkinCatalog.all.size)
        assertTrue(AchievementCatalog.all.size >= 30)
    }

    @Test
    fun adConfigMatchesActiveBuildVariant() {
        assertEquals(BuildConfig.DEBUG, AdConfig.TEST_MODE)
        assertEquals(BuildConfig.ADMOB_APP_ID, AdConfig.APP_ID)
        assertEquals(BuildConfig.ADMOB_BANNER_ID, AdConfig.bannerAdUnitId)
        assertEquals(BuildConfig.ADMOB_INTERSTITIAL_ID, AdConfig.interstitialAdUnitId)
        assertEquals(BuildConfig.ADMOB_REWARDED_ID, AdConfig.rewardedAdUnitId)
        if (BuildConfig.DEBUG) {
            assertEquals("ca-app-pub-3940256099942544~3347511713", AdConfig.APP_ID)
            assertEquals("ca-app-pub-3940256099942544/9214589741", AdConfig.bannerAdUnitId)
            assertEquals("ca-app-pub-3940256099942544/1033173712", AdConfig.interstitialAdUnitId)
            assertEquals("ca-app-pub-3940256099942544/5224354917", AdConfig.rewardedAdUnitId)
        } else {
            assertEquals("ca-app-pub-9868489587964333~2729107559", AdConfig.APP_ID)
            assertEquals("ca-app-pub-9868489587964333/3339802448", AdConfig.bannerAdUnitId)
            assertEquals("ca-app-pub-9868489587964333/6153347243", AdConfig.interstitialAdUnitId)
            assertEquals("ca-app-pub-9868489587964333/2026720775", AdConfig.rewardedAdUnitId)
        }
    }

    @Test
    fun slidingClearsLowGateHazard() {
        val cm = CollisionManager()
        val player = Player().apply {
            x = 200f
            y = 540f - standingHeight
            isSliding = false
        }
        val gate = HazardDef(
            id = 1,
            x = 190f,
            y = 540f - 165f,
            width = 96f,
            height = 108f,
            type = HazardType.LOW_GATE_SLIDE,
        )
        assertTrue("Standing hero should collide with low gate", cm.hitsHazard(player, gate, 0f))
        player.isSliding = true
        assertFalse("Sliding hero should clear low gate safely", cm.hitsHazard(player, gate, 0f))
    }

    @Test
    fun manualMovementButtonsControlHeroAndFacing() {
        val engine = com.example.gameplay.GameEngine(
            callbacks = object : com.example.gameplay.GameCallbacks {
                override fun onPlaySfx(sfx: com.example.audio.SfxType) = Unit
                override fun onHaptic(heavy: Boolean) = Unit
                override fun onLevelVictory(
                    input: com.example.storage.RunCompletionInput,
                    snapshot: com.example.gameplay.HudSnapshot,
                ) = Unit
                override fun onLevelGameOver(snapshot: com.example.gameplay.HudSnapshot) = Unit
                override fun onBossMusicStart() = Unit
            }
        )
        engine.startLevel(levelId = 1, skinId = "classic_hero")
        val startX = engine.heroX

        // Hero does not auto-run when no button is pressed
        repeat(20) { engine.update(0.016f) }
        assertEquals(startX, engine.heroX, 0.01f)
        assertEquals(0f, engine.heroVx, 0.01f)

        // Pressing Right moves hero forward and faces right
        engine.setMoveRight(true)
        repeat(25) { engine.update(0.016f) }
        assertTrue("Hero should move right when Right button is held", engine.heroX > startX + 30f)
        assertEquals(1f, engine.heroFacingDir, 0.01f)
        val afterRightX = engine.heroX

        // Releasing stops hero smoothly
        engine.setMoveRight(false)
        repeat(40) { engine.update(0.016f) }
        assertEquals(0f, engine.heroVx, 0.1f)

        // Pressing Left moves hero backward and flips facing direction to left
        engine.setMoveLeft(true)
        repeat(25) { engine.update(0.016f) }
        assertTrue("Hero should move left when Left button is held", engine.heroX < afterRightX)
        assertEquals(-1f, engine.heroFacingDir, 0.01f)

        // Pause clears held inputs
        engine.pause()
        engine.resume()
        repeat(40) { engine.update(0.016f) }
        assertEquals(0f, engine.heroVx, 0.1f)
    }

    @Test
    fun rewardedAdPreventsDuplicateClaimsAndHonorsConsentGate() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val manager = com.example.ads.AdManager(context)
        val activity = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup().get()

        // Consent not granted yet -> never requests or rewards
        var earned = false
        var unavailableMsg: String? = null
        manager.showRewarded(
            activity = activity,
            rewardKey = "bonus_1_1",
            onRewardEarned = { earned = true },
            onUnavailable = { unavailableMsg = it },
        )
        assertFalse(earned)
        assertNotNull(unavailableMsg)
        assertFalse(manager.isRewardedReady())

        // Duplicate reward key deduplication
        assertTrue(manager.claimRewardKeyIfAbsent("bonus_1_1"))
        assertFalse(manager.claimRewardKeyIfAbsent("bonus_1_1"))
        assertTrue(manager.hasClaimedReward("bonus_1_1"))

        earned = false
        unavailableMsg = null
        manager.showRewarded(
            activity = activity,
            rewardKey = "bonus_1_1",
            onRewardEarned = { earned = true },
            onUnavailable = { unavailableMsg = it },
        )
        assertFalse(earned)
        assertEquals("This reward has already been claimed.", unavailableMsg)

        manager.resetRewardClaim("bonus_1_1")
        assertFalse(manager.hasClaimedReward("bonus_1_1"))
    }

    @Test
    fun consentManagerIsOfflineSafe() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val consent = com.example.ads.ConsentManager(context)
        assertNotNull(consent.consentStatusLabel.value)
        assertFalse(consent.privacyOptionsRequired.value)
    }
}
