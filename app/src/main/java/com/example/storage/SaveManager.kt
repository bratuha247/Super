package com.example.storage

import androidx.room.withTransaction
import com.example.data.AchievementCatalog
import com.example.data.SkinCatalog
import com.example.data.WorldCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class RunCompletionInput(
    val levelId: Int,
    val score: Int,
    val coinsEarned: Int,
    val stars: Int,
    val durationMs: Long,
    val jumps: Int,
    val slides: Int,
    val enemiesDefeated: Int,
    val perfectLandings: Int,
    val bossDefeated: Boolean,
    val secretChestFound: Boolean,
)

data class RunCompletionResult(
    val newlyUnlockedAchievements: List<String>,
    val nextLevelUnlocked: Int?,
    val totalStars: Int,
)

data class DailyRewardResult(
    val claimed: Boolean,
    val coinsAwarded: Int,
    val streak: Int,
)

class SaveManager(
    private val database: GameDatabase,
) {
    private val dao = database.gameDao()

    val profile: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val levels: Flow<List<LevelProgressEntity>> = dao.observeAllLevels()
    val skins: Flow<List<SkinOwnershipEntity>> = dao.observeAllSkins()
    val achievements: Flow<List<AchievementProgressEntity>> = dao.observeAllAchievements()

    suspend fun ensureInitialized() {
        database.withTransaction {
            if (dao.getProfile() == null) {
                dao.upsertProfile(PlayerProfileEntity())
            }
            val initialLevels = (1..100).map { levelId ->
                LevelProgressEntity(
                    levelId = levelId,
                    worldId = WorldCatalog.worldForLevel(levelId).id,
                    unlocked = levelId == 1,
                )
            }
            dao.insertLevelsIgnore(initialLevels)

            val initialSkins = SkinCatalog.all.map { skin ->
                SkinOwnershipEntity(
                    skinId = skin.id,
                    unlocked = skin.price == 0,
                    unlockedAtMs = if (skin.price == 0) System.currentTimeMillis() else 0L,
                )
            }
            dao.insertSkinsIgnore(initialSkins)

            val initialAchievements = AchievementCatalog.all.map { def ->
                AchievementProgressEntity(achievementId = def.id)
            }
            dao.insertAchievementsIgnore(initialAchievements)
        }
    }

    suspend fun setCurrentWorld(worldId: Int) {
        val current = dao.getProfile() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(currentWorldId = worldId.coerceIn(1, 5)))
    }

    suspend fun recordRunFailed(
        durationMs: Long,
        coinsEarned: Int,
        jumps: Int,
        slides: Int,
        enemiesDefeated: Int,
        perfectLandings: Int,
    ): List<String> {
        return database.withTransaction {
            val current = dao.getProfile() ?: PlayerProfileEntity()
            val updated = current.copy(
                coinBalance = current.coinBalance + coinsEarned.coerceAtLeast(0),
                totalCoinsCollected = current.totalCoinsCollected + coinsEarned.coerceAtLeast(0),
                totalPlaytimeMs = current.totalPlaytimeMs + durationMs.coerceAtLeast(0L),
                totalRuns = current.totalRuns + 1,
                totalJumps = current.totalJumps + jumps.coerceAtLeast(0),
                totalSlides = current.totalSlides + slides.coerceAtLeast(0),
                enemiesDefeated = current.enemiesDefeated + enemiesDefeated.coerceAtLeast(0),
                perfectLandings = current.perfectLandings + perfectLandings.coerceAtLeast(0),
            )
            dao.upsertProfile(updated)
            evaluateAchievementsLocked(updated)
        }
    }

    suspend fun recordLevelCompleted(input: RunCompletionInput): RunCompletionResult {
        return database.withTransaction {
            val current = dao.getProfile() ?: PlayerProfileEntity()
            val existingLevel = dao.getLevel(input.levelId)
                ?: LevelProgressEntity(
                    levelId = input.levelId,
                    worldId = WorldCatalog.worldForLevel(input.levelId).id,
                    unlocked = true,
                )

            val newChestFound = input.secretChestFound && !existingLevel.secretChestFound
            val updatedLevel = existingLevel.copy(
                unlocked = true,
                completed = true,
                stars = maxOf(existingLevel.stars, input.stars.coerceIn(1, 3)),
                bestScore = maxOf(existingLevel.bestScore, input.score),
                bestTimeMs = if (existingLevel.bestTimeMs == 0L) input.durationMs else minOf(existingLevel.bestTimeMs, input.durationMs),
                coinsCollected = maxOf(existingLevel.coinsCollected, input.coinsEarned),
                secretChestFound = existingLevel.secretChestFound || input.secretChestFound,
            )
            dao.upsertLevel(updatedLevel)

            var unlockedNext: Int? = null
            if (input.levelId < 100) {
                val nextId = input.levelId + 1
                val nextLevel = dao.getLevel(nextId)
                if (nextLevel != null && !nextLevel.unlocked) {
                    dao.upsertLevel(nextLevel.copy(unlocked = true))
                    unlockedNext = nextId
                }
            }

            val newBossKill = input.bossDefeated && !existingLevel.completed
            val bossIncrement = if (newBossKill) 1 else 0

            val updatedProfile = current.copy(
                currentWorldId = WorldCatalog.worldForLevel(unlockedNext ?: input.levelId).id,
                coinBalance = current.coinBalance + input.coinsEarned.coerceAtLeast(0),
                totalCoinsCollected = current.totalCoinsCollected + input.coinsEarned.coerceAtLeast(0),
                totalPlaytimeMs = current.totalPlaytimeMs + input.durationMs.coerceAtLeast(0L),
                totalRuns = current.totalRuns + 1,
                totalJumps = current.totalJumps + input.jumps.coerceAtLeast(0),
                totalSlides = current.totalSlides + input.slides.coerceAtLeast(0),
                enemiesDefeated = current.enemiesDefeated + input.enemiesDefeated.coerceAtLeast(0),
                bossesDefeated = current.bossesDefeated + bossIncrement,
                perfectLandings = current.perfectLandings + input.perfectLandings.coerceAtLeast(0),
                secretChestsFound = current.secretChestsFound + if (newChestFound) 1 else 0,
                levelsCompletedSinceAd = current.levelsCompletedSinceAd + 1,
            )
            dao.upsertProfile(updatedProfile)

            val newlyUnlocked = evaluateAchievementsLocked(updatedProfile)
            val totalStars = dao.getAllLevels().sumOf { it.stars }
            RunCompletionResult(
                newlyUnlockedAchievements = newlyUnlocked,
                nextLevelUnlocked = unlockedNext,
                totalStars = totalStars,
            )
        }
    }

    suspend fun grantRewardedCoins(amount: Int): List<String> {
        if (amount <= 0) return emptyList()
        return database.withTransaction {
            val current = dao.getProfile() ?: PlayerProfileEntity()
            val updated = current.copy(
                coinBalance = current.coinBalance + amount,
                totalCoinsCollected = current.totalCoinsCollected + amount,
            )
            dao.upsertProfile(updated)
            evaluateAchievementsLocked(updated)
        }
    }

    suspend fun resetAdCounter() {
        val current = dao.getProfile() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(levelsCompletedSinceAd = 0))
    }

    suspend fun claimDailyReward(): DailyRewardResult {
        val today = System.currentTimeMillis() / 86_400_000L
        return database.withTransaction {
            val current = dao.getProfile() ?: PlayerProfileEntity()
            if (current.lastDailyClaimEpochDay >= today) {
                return@withTransaction DailyRewardResult(
                    claimed = false,
                    coinsAwarded = 0,
                    streak = current.dailyStreak,
                )
            }
            val newStreak = if (current.lastDailyClaimEpochDay == today - 1L) {
                (current.dailyStreak % 7) + 1
            } else {
                1
            }
            val bonus = 60 + (newStreak * 20)
            val updated = current.copy(
                coinBalance = current.coinBalance + bonus,
                totalCoinsCollected = current.totalCoinsCollected + bonus,
                lastDailyClaimEpochDay = today,
                dailyStreak = newStreak,
            )
            dao.upsertProfile(updated)
            evaluateAchievementsLocked(updated)
            DailyRewardResult(
                claimed = true,
                coinsAwarded = bonus,
                streak = newStreak,
            )
        }
    }

    suspend fun purchaseSkin(skinId: String): Boolean {
        val skin = SkinCatalog.all.firstOrNull { it.id == skinId } ?: return false
        return database.withTransaction {
            val current = dao.getProfile() ?: PlayerProfileEntity()
            val existing = dao.getAllSkins().firstOrNull { it.skinId == skinId }
            if (existing?.unlocked == true) {
                dao.upsertProfile(current.copy(selectedSkinId = skinId))
                return@withTransaction true
            }
            if (current.coinBalance < skin.price) {
                return@withTransaction false
            }
            val updated = current.copy(
                coinBalance = current.coinBalance - skin.price,
                selectedSkinId = skinId,
            )
            dao.upsertProfile(updated)
            dao.upsertSkin(
                SkinOwnershipEntity(
                    skinId = skinId,
                    unlocked = true,
                    unlockedAtMs = System.currentTimeMillis(),
                )
            )
            evaluateAchievementsLocked(updated)
            true
        }
    }

    suspend fun selectSkin(skinId: String): Boolean {
        return database.withTransaction {
            val owned = dao.getAllSkins().firstOrNull { it.skinId == skinId }?.unlocked == true
            if (!owned) return@withTransaction false
            val current = dao.getProfile() ?: PlayerProfileEntity()
            dao.upsertProfile(current.copy(selectedSkinId = skinId))
            true
        }
    }

    suspend fun claimAchievementReward(achievementId: String): Int {
        val def = AchievementCatalog.byId(achievementId) ?: return 0
        return database.withTransaction {
            val existing = dao.getAllAchievements().firstOrNull { it.achievementId == achievementId }
                ?: return@withTransaction 0
            if (!existing.unlocked || existing.rewardClaimed) return@withTransaction 0
            dao.upsertAchievement(existing.copy(rewardClaimed = true))
            val current = dao.getProfile() ?: PlayerProfileEntity()
            dao.upsertProfile(
                current.copy(
                    coinBalance = current.coinBalance + def.rewardCoins,
                    totalCoinsCollected = current.totalCoinsCollected + def.rewardCoins,
                )
            )
            def.rewardCoins
        }
    }

    suspend fun resetAllProgress() {
        database.withTransaction {
            dao.clearLevels()
            dao.clearSkins()
            dao.clearAchievements()
            dao.clearProfile()
        }
        ensureInitialized()
    }

    private suspend fun evaluateAchievementsLocked(profile: PlayerProfileEntity): List<String> {
        val allLevels = dao.getAllLevels()
        val allSkins = dao.getAllSkins()
        val existingMap = dao.getAllAchievements().associateBy { it.achievementId }

        val completedLevels = allLevels.count { it.completed }
        val totalStars = allLevels.sumOf { it.stars }
        val threeStarCount = allLevels.count { it.stars == 3 }
        val unlockedSkins = allSkins.count { it.unlocked }
        val worldCleared = (1..5).associateWith { worldId ->
            allLevels.count { it.worldId == worldId && it.completed }
        }
        val bossCleared = listOf(20, 40, 60, 80, 100).count { id ->
            allLevels.firstOrNull { it.levelId == id }?.completed == true
        }
        val bossFlag = { levelId: Int ->
            if (allLevels.firstOrNull { it.levelId == levelId }?.completed == true) 1 else 0
        }

        val newlyUnlocked = mutableListOf<String>()
        val now = System.currentTimeMillis()

        AchievementCatalog.all.forEach { def ->
            val currentProgress = when (def.id) {
                "first_adventure", "levels_5", "levels_10", "levels_50", "levels_100" -> completedLevels
                "forest_explorer" -> worldCleared[1] ?: 0
                "desert_explorer" -> worldCleared[2] ?: 0
                "ice_explorer" -> worldCleared[3] ?: 0
                "sky_explorer" -> worldCleared[4] ?: 0
                "crystal_hunter" -> worldCleared[5] ?: 0
                "coins_100", "coins_500", "coins_1500", "coins_5000", "coins_10000" -> profile.totalCoinsCollected
                "chests_3", "chests_15" -> profile.secretChestsFound
                "skins_5" -> unlockedSkins
                "jumps_50", "jumps_500" -> profile.totalJumps
                "slides_25", "slides_200" -> profile.totalSlides
                "enemies_15", "enemies_100" -> profile.enemiesDefeated
                "perfect_landing" -> profile.perfectLandings
                "speed_runner" -> threeStarCount
                "stars_30", "stars_150", "stars_300" -> totalStars
                "boss_1" -> bossFlag(20)
                "boss_2" -> bossFlag(40) * 2
                "boss_3" -> bossFlag(60) * 3
                "boss_4" -> bossFlag(80) * 4
                "boss_champion" -> bossCleared
                else -> 0
            }.coerceAtLeast(0)

            val prev = existingMap[def.id] ?: AchievementProgressEntity(achievementId = def.id)
            val isNowUnlocked = prev.unlocked || currentProgress >= def.targetValue
            if (isNowUnlocked && !prev.unlocked) {
                newlyUnlocked.add(def.id)
            }
            val nextValue = minOf(maxOf(prev.currentValue, currentProgress), def.targetValue)
            if (nextValue != prev.currentValue || isNowUnlocked != prev.unlocked) {
                dao.upsertAchievement(
                    prev.copy(
                        currentValue = nextValue,
                        unlocked = isNowUnlocked,
                        unlockedAtMs = if (isNowUnlocked && prev.unlockedAtMs == 0L) now else prev.unlockedAtMs,
                    )
                )
            }
        }
        return newlyUnlocked
    }
}
