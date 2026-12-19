package com.example.data

enum class AchievementCategory {
    EXPLORATION,
    COINS,
    SKILL,
    BOSSES,
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val targetValue: Int,
    val rewardCoins: Int,
)

object AchievementCatalog {
    val all: List<AchievementDef> = listOf(
        // Exploration (10)
        AchievementDef("first_adventure", "First Adventure", "Complete your very first level.", AchievementCategory.EXPLORATION, 1, 50),
        AchievementDef("levels_5", "Trail Blazer", "Complete 5 levels.", AchievementCategory.EXPLORATION, 5, 75),
        AchievementDef("levels_10", "First 10 Levels", "Complete 10 levels across the kingdom.", AchievementCategory.EXPLORATION, 10, 120),
        AchievementDef("forest_explorer", "Forest Explorer", "Clear all 20 Green Dream Forest levels.", AchievementCategory.EXPLORATION, 20, 250),
        AchievementDef("desert_explorer", "Desert Explorer", "Clear all 20 Golden Desert levels.", AchievementCategory.EXPLORATION, 20, 300),
        AchievementDef("ice_explorer", "Ice Explorer", "Clear all 20 Frozen Mountains levels.", AchievementCategory.EXPLORATION, 20, 350),
        AchievementDef("sky_explorer", "Sky Explorer", "Clear all 20 Sky Islands levels.", AchievementCategory.EXPLORATION, 20, 400),
        AchievementDef("crystal_hunter", "Crystal Hunter", "Clear all 20 Crystal Volcano levels.", AchievementCategory.EXPLORATION, 20, 500),
        AchievementDef("levels_50", "50 Levels Completed", "Clear half of The Lost Kingdom.", AchievementCategory.EXPLORATION, 50, 450),
        AchievementDef("levels_100", "100 Levels Completed", "Master every single level in the game!", AchievementCategory.EXPLORATION, 100, 1000),

        // Coins & Treasure (8)
        AchievementDef("coins_100", "First 100 Coins", "Collect 100 total coins.", AchievementCategory.COINS, 100, 50),
        AchievementDef("coins_500", "Pocket of Gold", "Collect 500 total coins.", AchievementCategory.COINS, 500, 100),
        AchievementDef("coins_1500", "Coin Collector", "Collect 1,500 total coins.", AchievementCategory.COINS, 1500, 180),
        AchievementDef("coins_5000", "Treasury Keeper", "Collect 5,000 total coins.", AchievementCategory.COINS, 5000, 320),
        AchievementDef("coins_10000", "Golden Monarch", "Collect 10,000 total coins.", AchievementCategory.COINS, 10000, 600),
        AchievementDef("chests_3", "Treasure Seeker", "Discover 3 hidden secret chests.", AchievementCategory.COINS, 3, 100),
        AchievementDef("chests_15", "Vault Raider", "Discover 15 hidden secret chests.", AchievementCategory.COINS, 15, 250),
        AchievementDef("skins_5", "Fashion Runner", "Unlock 5 hero skins in the shop.", AchievementCategory.COINS, 5, 200),

        // Skill & Mastery (11)
        AchievementDef("jumps_50", "Springy Boots", "Perform 50 jumps.", AchievementCategory.SKILL, 50, 40),
        AchievementDef("jumps_500", "Cloud Hopper", "Perform 500 jumps.", AchievementCategory.SKILL, 500, 120),
        AchievementDef("slides_25", "Low Slider", "Slide beneath hazards 25 times.", AchievementCategory.SKILL, 25, 60),
        AchievementDef("slides_200", "Smooth Operator", "Perform 200 slides or rolls.", AchievementCategory.SKILL, 200, 150),
        AchievementDef("enemies_15", "Creature Bopper", "Defeat 15 enemies.", AchievementCategory.SKILL, 15, 75),
        AchievementDef("enemies_100", "Kingdom Sweeper", "Defeat 100 enemies.", AchievementCategory.SKILL, 100, 220),
        AchievementDef("perfect_landing", "Perfect Landing", "Land 10 crisp enemy stomps or bounces.", AchievementCategory.SKILL, 10, 90),
        AchievementDef("speed_runner", "Speed Runner", "Finish any level with 3 stars.", AchievementCategory.SKILL, 1, 100),
        AchievementDef("stars_30", "Star Gatherer", "Earn 30 total stars.", AchievementCategory.SKILL, 30, 180),
        AchievementDef("stars_150", "Constellation Hero", "Earn 150 total stars.", AchievementCategory.SKILL, 150, 450),
        AchievementDef("stars_300", "Legend of Stars", "Earn all 300 stars across the kingdom.", AchievementCategory.SKILL, 300, 1200),

        // Bosses (5)
        AchievementDef("boss_1", "Grove Guardian Down", "Defeat the Level 20 Forest Boss.", AchievementCategory.BOSSES, 1, 200),
        AchievementDef("boss_2", "Sand Titan Down", "Defeat the Level 40 Desert Boss.", AchievementCategory.BOSSES, 2, 280),
        AchievementDef("boss_3", "Frost Yeti Down", "Defeat the Level 60 Frozen Boss.", AchievementCategory.BOSSES, 3, 360),
        AchievementDef("boss_4", "Sky Warden Down", "Defeat the Level 80 Sky Boss.", AchievementCategory.BOSSES, 4, 440),
        AchievementDef("boss_champion", "Boss Champion", "Defeat all 5 Kingdom Bosses!", AchievementCategory.BOSSES, 5, 750),
    )

    fun byId(id: String): AchievementDef? = all.firstOrNull { it.id == id }
}
