package com.example.storage

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val currentWorldId: Int = 1,
    val coinBalance: Int = 150,
    val totalCoinsCollected: Int = 150,
    val selectedSkinId: String = "classic_hero",
    val totalPlaytimeMs: Long = 0L,
    val totalRuns: Int = 0,
    val totalJumps: Int = 0,
    val totalSlides: Int = 0,
    val enemiesDefeated: Int = 0,
    val bossesDefeated: Int = 0,
    val perfectLandings: Int = 0,
    val secretChestsFound: Int = 0,
    val levelsCompletedSinceAd: Int = 0,
    val lastDailyClaimEpochDay: Long = 0L,
    val dailyStreak: Int = 0,
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelId: Int,
    val worldId: Int,
    val unlocked: Boolean,
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestScore: Int = 0,
    val bestTimeMs: Long = 0L,
    val coinsCollected: Int = 0,
    val secretChestFound: Boolean = false,
)

@Entity(tableName = "skin_ownership")
data class SkinOwnershipEntity(
    @PrimaryKey val skinId: String,
    val unlocked: Boolean,
    val unlockedAtMs: Long = 0L,
)

@Entity(tableName = "achievement_progress")
data class AchievementProgressEntity(
    @PrimaryKey val achievementId: String,
    val currentValue: Int = 0,
    val unlocked: Boolean = false,
    val rewardClaimed: Boolean = false,
    val unlockedAtMs: Long = 0L,
)

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfile(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM level_progress ORDER BY levelId ASC")
    fun observeAllLevels(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress ORDER BY levelId ASC")
    suspend fun getAllLevels(): List<LevelProgressEntity>

    @Query("SELECT * FROM level_progress WHERE levelId = :levelId")
    suspend fun getLevel(levelId: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevel(level: LevelProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLevelsIgnore(levels: List<LevelProgressEntity>)

    @Query("SELECT * FROM skin_ownership")
    fun observeAllSkins(): Flow<List<SkinOwnershipEntity>>

    @Query("SELECT * FROM skin_ownership")
    suspend fun getAllSkins(): List<SkinOwnershipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkin(skin: SkinOwnershipEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSkinsIgnore(skins: List<SkinOwnershipEntity>)

    @Query("SELECT * FROM achievement_progress")
    fun observeAllAchievements(): Flow<List<AchievementProgressEntity>>

    @Query("SELECT * FROM achievement_progress")
    suspend fun getAllAchievements(): List<AchievementProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(achievement: AchievementProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementsIgnore(achievements: List<AchievementProgressEntity>)

    @Query("DELETE FROM level_progress")
    suspend fun clearLevels()

    @Query("DELETE FROM skin_ownership")
    suspend fun clearSkins()

    @Query("DELETE FROM achievement_progress")
    suspend fun clearAchievements()

    @Query("DELETE FROM player_profile")
    suspend fun clearProfile()
}

@Database(
    entities = [
        PlayerProfileEntity::class,
        LevelProgressEntity::class,
        SkinOwnershipEntity::class,
        AchievementProgressEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "super_adventure_run.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
